package com.emeres.mobilecad.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

enum class BrandLogoAsset(val assetName: String) {
    EMERES_LIGHT("emeres_logo"),
    EMERES_DARK("emeres_logo_dark"),
    STRATA_LIGHT("logo_strata"),
    STRATA_DARK("logo_strata_dark"),
    CIRRUS("cirrus_logo_duo_color")
}

@Composable
expect fun PlatformBrandLogo(
    asset: BrandLogoAsset,
    contentDescription: String,
    modifier: Modifier = Modifier
)
