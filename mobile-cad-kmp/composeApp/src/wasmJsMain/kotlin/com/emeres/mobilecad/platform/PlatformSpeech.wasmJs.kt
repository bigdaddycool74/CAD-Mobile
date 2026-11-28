package com.emeres.mobilecad.platform

import com.emeres.mobilecad.model.VoiceGuidanceMode
import kotlinx.browser.window

actual object PlatformVoiceGuidance {
    actual fun isFrenchActive(mode: VoiceGuidanceMode): Boolean {
        return when (mode) {
            VoiceGuidanceMode.FRENCH -> true
            VoiceGuidanceMode.ENGLISH -> false
            VoiceGuidanceMode.AUTO_DEVICE -> window.navigator.language.lowercase().startsWith("fr")
            VoiceGuidanceMode.OFF -> false
        }
    }

    actual fun speak(text: String, mode: VoiceGuidanceMode) {
        if (mode == VoiceGuidanceMode.OFF || text.isBlank()) return
        // Web Speech API optional in browser simulator
    }

    actual fun stop() {}
}
