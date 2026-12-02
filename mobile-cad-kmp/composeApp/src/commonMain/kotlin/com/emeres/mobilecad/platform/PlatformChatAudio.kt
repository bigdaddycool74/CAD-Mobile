package com.emeres.mobilecad.platform

expect object PlatformChatAudio {
    fun playUrgentChime()
    fun playDispatchAlert(priority: Int = 1)
    fun startDictation(
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    )
    fun stopDictation()
    fun startAudioRecording(onError: (String) -> Unit): Boolean
    fun stopAudioRecording(cancel: Boolean): Pair<String, Int>?
    fun playAudioNote(filePath: String, onFinished: () -> Unit)
    fun stopAudioPlayback()
}
