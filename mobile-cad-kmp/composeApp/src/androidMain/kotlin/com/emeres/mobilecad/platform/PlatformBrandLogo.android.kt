package com.emeres.mobilecad.platform

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import mobilecad_kmp.composeapp.generated.resources.Res
import mobilecad_kmp.composeapp.generated.resources.cirrus_logo_duo_color
import mobilecad_kmp.composeapp.generated.resources.emeres_logo
import mobilecad_kmp.composeapp.generated.resources.emeres_logo_dark
import mobilecad_kmp.composeapp.generated.resources.logo_strata
import mobilecad_kmp.composeapp.generated.resources.logo_strata_dark
import org.jetbrains.compose.resources.painterResource

@Composable
actual fun PlatformBrandLogo(
    asset: BrandLogoAsset,
    contentDescription: String,
    modifier: Modifier
) {
    val drawable = when (asset) {
        BrandLogoAsset.EMERES_LIGHT -> Res.drawable.emeres_logo
        BrandLogoAsset.EMERES_DARK -> Res.drawable.emeres_logo_dark
        BrandLogoAsset.STRATA_LIGHT -> Res.drawable.logo_strata
        BrandLogoAsset.STRATA_DARK -> Res.drawable.logo_strata_dark
        BrandLogoAsset.CIRRUS -> Res.drawable.cirrus_logo_duo_color
    }
    Image(
        painter = painterResource(drawable),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}
