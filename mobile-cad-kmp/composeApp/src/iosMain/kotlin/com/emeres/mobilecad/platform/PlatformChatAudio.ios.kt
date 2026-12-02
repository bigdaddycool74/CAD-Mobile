package com.emeres.mobilecad.platform

import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioRecorder
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionDefaultToSpeaker
import platform.AVFAudio.AVAudioSessionCategoryPlayAndRecord
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVEncoderAudioQualityKey
import platform.AVFAudio.AVFormatIDKey
import platform.AVFAudio.AVNumberOfChannelsKey
import platform.AVFAudio.AVSampleRateKey
import platform.AVFAudio.setActive
import platform.AudioToolbox.AudioServicesPlaySystemSound
import platform.AudioToolbox.kSystemSoundID_Vibrate
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType
import platform.Foundation.NSDate
import platform.Foundation.NSLocale
import platform.Foundation.NSNumber
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.preferredLanguages
import platform.Foundation.timeIntervalSince1970
import platform.Speech.SFSpeechAudioBufferRecognitionRequest
import platform.Speech.SFSpeechRecognitionTask
import platform.Speech.SFSpeechRecognizer
import platform.Speech.SFSpeechRecognizerAuthorizationStatus
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.NSEC_PER_SEC
import platform.darwin.dispatch_after
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_time

@OptIn(ExperimentalForeignApi::class)
actual object PlatformChatAudio {
    private var audioEngine: AVAudioEngine? = null
    private var recognitionRequest: SFSpeechAudioBufferRecognitionRequest? = null
    private var recognitionTask: SFSpeechRecognitionTask? = null
    private var lastTranscript: String = ""
    private var dictationFinalCallback: ((String) -> Unit)? = null

    private var audioRecorder: AVAudioRecorder? = null
    private var recordingPath: String? = null
    private var recordingStartSec: Double = 0.0

    private var audioPlayer: AVAudioPlayer? = null

    actual fun playUrgentChime() {
        try {
            // 1005 = iOS urgent alarm/priority alert chime
            AudioServicesPlaySystemSound(1005u)
        } catch (_: Throwable) {
        }
    }

    actual fun playDispatchAlert(priority: Int) {
        dispatch_async(dispatch_get_main_queue()) {
            try {
                // 1005 = urgent alarm chime (P1/P2), 1007 = tri-tone dispatch alert (P3/P4)
                val soundId = if (priority <= 2) 1005u else 1007u
                AudioServicesPlaySystemSound(soundId)
                AudioServicesPlaySystemSound(kSystemSoundID_Vibrate)
                val feedback = UINotificationFeedbackGenerator()
                feedback.prepare()
                feedback.notificationOccurred(
                    if (priority <= 2) UINotificationFeedbackType.UINotificationFeedbackTypeWarning
                    else UINotificationFeedbackType.UINotificationFeedbackTypeSuccess
                )
            } catch (_: Throwable) {
            }
        }
    }

    actual fun startDictation(
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopDictation()
        lastTranscript = ""
        dictationFinalCallback = onFinalResult

        SFSpeechRecognizer.requestAuthorization { authStatus ->
            dispatch_async(dispatch_get_main_queue()) {
                if (authStatus != SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusAuthorized) {
                    onError("Speech recognition permission required")
                    return@dispatch_async
                }
                AVAudioSession.sharedInstance().requestRecordPermission { micGranted ->
                    dispatch_async(dispatch_get_main_queue()) {
                        if (!micGranted) {
                            onError("Microphone permission required")
                            return@dispatch_async
                        }
                        beginIosDictationSession(onPartialResult, onFinalResult, onError)
                    }
                }
            }
        }
    }

    private fun beginIosDictationSession(
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            val session = AVAudioSession.sharedInstance()
            session.setCategory(
                AVAudioSessionCategoryPlayAndRecord,
                withOptions = AVAudioSessionCategoryOptionDefaultToSpeaker,
                error = null
            )
            session.setActive(true, error = null)

            val preferredLang = NSLocale.preferredLanguages.firstOrNull()?.toString() ?: "en-CA"
            val locale = NSLocale(localeIdentifier = preferredLang)
            val recognizer = SFSpeechRecognizer(locale = locale) ?: SFSpeechRecognizer()
            if (recognizer == null || !recognizer.isAvailable()) {
                onError("Speech recognizer unavailable")
                return
            }

            val request = SFSpeechAudioBufferRecognitionRequest().apply {
                shouldReportPartialResults = true
            }
            recognitionRequest = request

            val engine = AVAudioEngine()
            audioEngine = engine
            val inputNode = engine.inputNode
            val recordingFormat = inputNode.outputFormatForBus(0u)
            inputNode.installTapOnBus(
                bus = 0u,
                bufferSize = 1024u,
                format = recordingFormat
            ) { buffer, _ ->
                if (buffer != null) {
                    request.appendAudioPCMBuffer(buffer)
                }
            }

            engine.prepare()
            engine.startAndReturnError(null)

            recognitionTask = recognizer.recognitionTaskWithRequest(request) { result, error ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (result != null) {
                        val text = result.bestTranscription.formattedString
                        lastTranscript = text
                        if (result.isFinal()) {
                            stopDictationInternal(deliverFinal = false)
                            onFinalResult(text)
                        } else {
                            onPartialResult(text)
                        }
                    } else if (error != null) {
                        val fallback = lastTranscript
                        stopDictationInternal(deliverFinal = false)
                        if (fallback.isNotBlank()) {
                            onFinalResult(fallback)
                        } else {
                            onError("Dictation ended")
                        }
                    }
                }
            }
        } catch (t: Throwable) {
            stopDictationInternal(deliverFinal = false)
            onError(t.message ?: "Dictation failed")
        }
    }

    actual fun stopDictation() {
        stopDictationInternal(deliverFinal = true)
    }

    private fun stopDictationInternal(deliverFinal: Boolean) {
        try {
            audioEngine?.stop()
            audioEngine?.inputNode?.removeTapOnBus(0u)
            recognitionRequest?.endAudio()
            recognitionTask?.cancel()
        } catch (_: Throwable) {
        }
        audioEngine = null
        recognitionRequest = null
        recognitionTask = null
        val cb = dictationFinalCallback
        val transcript = lastTranscript
        dictationFinalCallback = null
        if (deliverFinal && transcript.isNotBlank()) {
            cb?.invoke(transcript)
        }
    }

    actual fun startAudioRecording(onError: (String) -> Unit): Boolean {
        stopDictationInternal(deliverFinal = false)
        stopAudioPlayback()
        return try {
            val session = AVAudioSession.sharedInstance()
            session.setCategory(
                AVAudioSessionCategoryPlayAndRecord,
                withOptions = AVAudioSessionCategoryOptionDefaultToSpeaker,
                error = null
            )
            session.setActive(true, error = null)

            val stamp = (NSDate().timeIntervalSince1970 * 1000.0).toLong()
            val path = "${NSTemporaryDirectory()}cad_voice_$stamp.m4a"
            val url = NSURL.fileURLWithPath(path)

            // kAudioFormatMPEG4AAC = 1633772320
            val settings: Map<Any?, Any?> = mapOf(
                AVFormatIDKey to NSNumber(unsignedInt = 1633772320u),
                AVSampleRateKey to NSNumber(double = 22050.0),
                AVNumberOfChannelsKey to NSNumber(int = 1),
                AVEncoderAudioQualityKey to NSNumber(int = 64)
            )

            val recorder = AVAudioRecorder(uRL = url, settings = settings, error = null)
            recorder.prepareToRecord()
            val started = recorder.record()
            if (started) {
                audioRecorder = recorder
                recordingPath = path
                recordingStartSec = NSDate().timeIntervalSince1970
                true
            } else {
                onError("Unable to start audio recorder")
                false
            }
        } catch (t: Throwable) {
            onError(t.message ?: "Audio recording failed")
            false
        }
    }

    actual fun stopAudioRecording(cancel: Boolean): Pair<String, Int>? {
        val recorder = audioRecorder ?: return null
        val path = recordingPath
        val elapsed = (NSDate().timeIntervalSince1970 - recordingStartSec).toInt().coerceAtLeast(1)
        try {
            recorder.stop()
            if (cancel) {
                recorder.deleteRecording()
            }
        } catch (_: Throwable) {
        }
        audioRecorder = null
        recordingPath = null
        return if (!cancel && !path.isNullOrBlank()) Pair(path, elapsed) else null
    }

    actual fun playAudioNote(filePath: String, onFinished: () -> Unit) {
        stopAudioPlayback()
        try {
            val session = AVAudioSession.sharedInstance()
            session.setCategory(AVAudioSessionCategoryPlayback, error = null)
            session.setActive(true, error = null)

            val url = NSURL.fileURLWithPath(filePath)
            val player = AVAudioPlayer(contentsOfURL = url, error = null)
            audioPlayer = player
            player.prepareToPlay()
            player.play()
            val durSec = player.duration.coerceAtLeast(0.5)
            val delayNs = (durSec * NSEC_PER_SEC.toDouble()).toLong()
            dispatch_after(dispatch_time(DISPATCH_TIME_NOW, delayNs), dispatch_get_main_queue()) {
                if (audioPlayer === player) {
                    audioPlayer = null
                    onFinished()
                }
            }
        } catch (_: Throwable) {
            onFinished()
        }
    }

    actual fun stopAudioPlayback() {
        try {
            audioPlayer?.stop()
        } catch (_: Throwable) {
        }
        audioPlayer = null
    }
}
