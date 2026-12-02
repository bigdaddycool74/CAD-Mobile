package com.emeres.mobilecad.platform

actual object PlatformChatAudio {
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

    actual fun startAudioRecording(onError: (String) -> Unit): Boolean = true

    actual fun stopAudioRecording(cancel: Boolean): Pair<String, Int>? {
        return if (cancel) null else Pair("web_voice_note.m4a", 3)
    }

    actual fun playAudioNote(filePath: String, onFinished: () -> Unit) {
        onFinished()
    }

    actual fun stopAudioPlayback() {}
}
