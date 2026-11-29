package com.emeres.mobilecad.platform

import androidx.compose.ui.graphics.ImageBitmap

actual object PlatformPhotoPicker {
    actual fun pickPhoto(
        fromCamera: Boolean,
        onPhotoPicked: (filePath: String) -> Unit,
        onError: (String) -> Unit
    ) {
        val tag = if (fromCamera) "camera" else "library"
        onPhotoPicked("sim://${tag}_scene_${System.currentTimeMillis()}.jpg")
    }

    actual fun loadImageBitmap(filePath: String): ImageBitmap? = null
}
