package com.emeres.mobilecad.platform

import com.emeres.mobilecad.model.VoiceGuidanceMode
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionDuckOthers
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechUtterance
import platform.AVFAudio.AVSpeechUtteranceDefaultSpeechRate
import platform.AVFAudio.setActive
import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

@OptIn(ExperimentalForeignApi::class)
actual object PlatformVoiceGuidance {
    private val synthesizer by lazy { AVSpeechSynthesizer() }
    private var audioConfigured = false

    private fun ensureAudioSession() {
        if (audioConfigured) return
        try {
            val session = AVAudioSession.sharedInstance()
            session.setCategory(
                AVAudioSessionCategoryPlayback,
                withOptions = AVAudioSessionCategoryOptionDuckOthers,
                error = null
            )
            session.setActive(true, error = null)
            audioConfigured = true
        } catch (_: Throwable) {
        }
    }

    private fun resolveLanguageTag(mode: VoiceGuidanceMode): String {
        return when (mode) {
            VoiceGuidanceMode.ENGLISH -> "en-CA"
            VoiceGuidanceMode.FRENCH -> "fr-CA"
            VoiceGuidanceMode.AUTO_DEVICE -> {
                val pref = NSLocale.preferredLanguages.firstOrNull()?.toString()?.lowercase().orEmpty()
                if (pref.startsWith("fr")) "fr-CA" else "en-CA"
            }
            VoiceGuidanceMode.OFF -> "en-CA"
        }
    }

    actual fun isFrenchActive(mode: VoiceGuidanceMode): Boolean =
        resolveLanguageTag(mode).startsWith("fr")

    actual fun speak(text: String, mode: VoiceGuidanceMode) {
        if (mode == VoiceGuidanceMode.OFF || text.isBlank()) return
        try {
            ensureAudioSession()
            if (synthesizer.isSpeaking()) {
                synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
            }
            val langTag = resolveLanguageTag(mode)
            val utterance = AVSpeechUtterance(string = text).apply {
                voice = AVSpeechSynthesisVoice.voiceWithLanguage(langTag)
                rate = AVSpeechUtteranceDefaultSpeechRate
            }
            synthesizer.speakUtterance(utterance)
        } catch (_: Throwable) {
        }
    }

    actual fun stop() {
        try {
            if (synthesizer.isSpeaking()) {
                synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
            }
        } catch (_: Throwable) {
        }
    }
}
