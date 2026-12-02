package com.emeres.mobilecad.platform

import java.awt.Toolkit
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin

actual object PlatformChatAudio {
    private var recordingStartMs: Long = 0L

    actual fun playUrgentChime() {
        try {
            Toolkit.getDefaultToolkit().beep()
        } catch (_: Throwable) {
        }
    }

    actual fun playDispatchAlert(priority: Int) {
        thread(isDaemon = true, name = "cad-dispatch-tone") {
            try {
                val sampleRate = 22050f
                val format = AudioFormat(sampleRate, 8, 1, true, false)
                val line = AudioSystem.getSourceDataLine(format)
                line.open(format)
                line.start()
                val tones = if (priority <= 2) {
                    listOf(980.0 to 150, 0.0 to 70, 1240.0 to 180, 0.0 to 70, 980.0 to 150)
                } else {
                    listOf(780.0 to 140, 0.0 to 60, 960.0 to 160)
                }
                for ((freq, durationMs) in tones) {
                    val sampleCount = ((sampleRate * durationMs) / 1000f).toInt()
                    val buf = ByteArray(sampleCount)
                    if (freq > 0.0) {
                        for (i in 0 until sampleCount) {
                            val angle = 2.0 * PI * i * freq / sampleRate
                            buf[i] = (sin(angle) * 70.0).toInt().toByte()
                        }
                    }
                    line.write(buf, 0, buf.size)
                }
                line.drain()
                line.close()
            } catch (_: Throwable) {
                playUrgentChime()
            }
        }
    }

    actual fun startDictation(
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        onFinalResult("Copy, en route to scene")
    }

    actual fun stopDictation() {}

    actual fun startAudioRecording(onError: (String) -> Unit): Boolean {
        recordingStartMs = System.currentTimeMillis()
        return true
    }

    actual fun stopAudioRecording(cancel: Boolean): Pair<String, Int>? {
        if (cancel) return null
        val elapsed = ((System.currentTimeMillis() - recordingStartMs) / 1000L).toInt().coerceAtLeast(1)
        return Pair("sim_voice_note_$recordingStartMs.m4a", elapsed)
    }

    actual fun playAudioNote(filePath: String, onFinished: () -> Unit) {
        onFinished()
    }

    actual fun stopAudioPlayback() {}
}
