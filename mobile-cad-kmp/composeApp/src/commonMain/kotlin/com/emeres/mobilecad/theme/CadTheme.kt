package com.emeres.mobilecad.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class CadPalette(
    val isNightMode: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val topBarBg: Color,
    val topBarText: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val assignOrange: Color,
    val sosRed: Color,
    val statusGreen: Color,
    val statusAmber: Color,
    val statusBlue: Color,
    val statusGray: Color,
    val mapRoad: Color,
    val mapBlock: Color,
    val mapPark: Color,
    val mapRoute: Color,
    val mapPolygonFill: Color,
    val mapPolygonStroke: Color
)

val DaylightPalette = CadPalette(
    isNightMode = false,
    background = Color(0xFFF4F6F9),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF8FAFC),
    surfaceBorder = Color(0xFFE2E8F0),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF64748B),
    topBarBg = Color(0xFF0F172A),
    topBarText = Color(0xFFF8FAFC),
    primaryAccent = Color(0xFF2563EB),
    secondaryAccent = Color(0xFF0284C7),
    assignOrange = Color(0xFFEA580C),
    sosRed = Color(0xFFDC2626),
    statusGreen = Color(0xFF16A34A),
    statusAmber = Color(0xFFD97706),
    statusBlue = Color(0xFF2563EB),
    statusGray = Color(0xFF64748B),
    mapRoad = Color(0xFFFFFFFF),
    mapBlock = Color(0xFFE5E9F0),
    mapPark = Color(0xFFD1FAE5),
    mapRoute = Color(0xFF2563EB),
    mapPolygonFill = Color(0x33EF4444),
    mapPolygonStroke = Color(0xFFDC2626)
)

val TacticalNightPalette = CadPalette(
    isNightMode = true,
    background = Color(0xFF0B1120),
    surface = Color(0xFF1E293B),
    surfaceElevated = Color(0xFF273549),
    surfaceBorder = Color(0xFF334155),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    topBarBg = Color(0xFF070B14),
    topBarText = Color(0xFFF8FAFC),
    primaryAccent = Color(0xFF38BDF8),
    secondaryAccent = Color(0xFF60A5FA),
    assignOrange = Color(0xFFF97316),
    sosRed = Color(0xFFEF4444),
    statusGreen = Color(0xFF22C55E),
    statusAmber = Color(0xFFF59E0B),
    statusBlue = Color(0xFF3B82F6),
    statusGray = Color(0xFF64748B),
    mapRoad = Color(0xFF334155),
    mapBlock = Color(0xFF1A202C),
    mapPark = Color(0xFF14332B),
    mapRoute = Color(0xFF38BDF8),
    mapPolygonFill = Color(0x44EF4444),
    mapPolygonStroke = Color(0xFFF87171)
)

val LocalCadPalette = staticCompositionLocalOf { DaylightPalette }

private val CadTypography = Typography(
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun MobileCadTheme(
    nightMode: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (nightMode) TacticalNightPalette else DaylightPalette
    val colorScheme = if (nightMode) {
        darkColorScheme(
            primary = palette.primaryAccent,
            secondary = palette.secondaryAccent,
            background = palette.background,
            surface = palette.surface,
            surfaceVariant = palette.surfaceElevated,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            error = palette.sosRed
        )
    } else {
        lightColorScheme(
            primary = palette.primaryAccent,
            secondary = palette.secondaryAccent,
            background = palette.background,
            surface = palette.surface,
            surfaceVariant = palette.surfaceElevated,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            error = palette.sosRed
        )
    }

    CompositionLocalProvider(LocalCadPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CadTypography,
            content = content
        )
    }
}
