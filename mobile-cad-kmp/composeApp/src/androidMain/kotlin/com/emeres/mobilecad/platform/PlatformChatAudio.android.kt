package com.emeres.mobilecad.platform

actual object PlatformChatAudio {
    private var recordingStartMs: Long = 0L

    actual fun playUrgentChime() {}

    actual fun playDispatchAlert(priority: Int) {
        playUrgentChime()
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
        return Pair("android_voice_note_$recordingStartMs.m4a", elapsed)
    }

    actual fun playAudioNote(filePath: String, onFinished: () -> Unit) {
        onFinished()
    }

    actual fun stopAudioPlayback() {}
}
