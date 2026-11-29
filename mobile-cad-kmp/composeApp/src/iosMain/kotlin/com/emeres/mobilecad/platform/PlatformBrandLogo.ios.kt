package com.emeres.mobilecad.platform

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.Image as SkiaImage
import platform.UIKit.UIImage
import platform.UIKit.UIImagePNGRepresentation
import platform.posix.memcpy

private val iosLogoBitmapCache = mutableMapOf<String, ImageBitmap>()

@OptIn(ExperimentalForeignApi::class)
private fun loadIosAssetBitmap(assetName: String): ImageBitmap? {
    iosLogoBitmapCache[assetName]?.let { return it }
    return runCatching {
        val uiImage = UIImage.imageNamed(assetName) ?: return null
        val pngData = UIImagePNGRepresentation(uiImage) ?: return null
        val length = pngData.length.toInt()
        if (length <= 0) return null
        val bytes = ByteArray(length)
        val ptr = pngData.bytes ?: return null
        bytes.usePinned { pinned ->
            memcpy(pinned.addressOf(0), ptr, pngData.length)
        }
        val bitmap = SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
        iosLogoBitmapCache[assetName] = bitmap
        bitmap
    }.getOrNull()
}

@Composable
actual fun PlatformBrandLogo(
    asset: BrandLogoAsset,
    contentDescription: String,
    modifier: Modifier
) {
    val bitmap = remember(asset) { loadIosAssetBitmap(asset.assetName) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier)
    }
}
