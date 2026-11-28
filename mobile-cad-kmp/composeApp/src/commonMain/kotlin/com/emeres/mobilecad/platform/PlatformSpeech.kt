package com.emeres.mobilecad.platform

import com.emeres.mobilecad.model.VoiceGuidanceMode

expect object PlatformVoiceGuidance {
    fun speak(text: String, mode: VoiceGuidanceMode)
    fun stop()
    fun isFrenchActive(mode: VoiceGuidanceMode): Boolean
}
