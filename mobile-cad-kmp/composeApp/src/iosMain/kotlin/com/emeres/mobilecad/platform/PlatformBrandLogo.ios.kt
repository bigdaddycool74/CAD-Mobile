package com.emeres.mobilecad.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIColor
import platform.UIKit.UIImage
import platform.UIKit.UIImageView
import platform.UIKit.UIViewContentMode

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun PlatformBrandLogo(
    asset: BrandLogoAsset,
    contentDescription: String,
    modifier: Modifier
) {
    UIKitView(
        modifier = modifier,
        factory = {
            UIImageView().apply {
                backgroundColor = UIColor.clearColor
                opaque = false
                userInteractionEnabled = false
                contentMode = UIViewContentMode.UIViewContentModeScaleAspectFit
                image = UIImage.imageNamed(asset.assetName)
            }
        },
        update = { imageView ->
            imageView.image = UIImage.imageNamed(asset.assetName)
        }
    )
}
