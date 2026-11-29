package com.emeres.mobilecad.platform

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Image
import java.io.File

actual object PlatformPhotoPicker {
    actual fun pickPhoto(
        fromCamera: Boolean,
        onPhotoPicked: (filePath: String) -> Unit,
        onError: (String) -> Unit
    ) {
        val tag = if (fromCamera) "camera" else "library"
        onPhotoPicked("sim://${tag}_scene_${System.currentTimeMillis()}.jpg")
    }

    actual fun loadImageBitmap(filePath: String): ImageBitmap? {
        if (filePath.startsWith("sim://")) return null
        return try {
            val file = File(filePath)
            if (!file.exists()) return null
            Image.makeFromEncoded(file.readBytes()).toComposeImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }
}
