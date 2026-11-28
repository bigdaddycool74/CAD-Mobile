package com.emeres.mobilecad.platform

import com.emeres.mobilecad.model.VoiceGuidanceMode
import java.util.Locale

actual object PlatformVoiceGuidance {
    actual fun isFrenchActive(mode: VoiceGuidanceMode): Boolean {
        return when (mode) {
            VoiceGuidanceMode.FRENCH -> true
            VoiceGuidanceMode.ENGLISH -> false
            VoiceGuidanceMode.AUTO_DEVICE -> Locale.getDefault().language.lowercase().startsWith("fr")
            VoiceGuidanceMode.OFF -> false
        }
    }

    actual fun speak(text: String, mode: VoiceGuidanceMode) {
        // Handled by android.speech.tts.TextToSpeech when Android Activity host is attached
    }

    actual fun stop() {}
}
