package com.emeres.mobilecad.platform

import androidx.compose.ui.graphics.ImageBitmap

expect object PlatformPhotoPicker {
    fun pickPhoto(
        fromCamera: Boolean,
        onPhotoPicked: (filePath: String) -> Unit,
        onError: (String) -> Unit
    )
    fun loadImageBitmap(filePath: String): ImageBitmap?
}
