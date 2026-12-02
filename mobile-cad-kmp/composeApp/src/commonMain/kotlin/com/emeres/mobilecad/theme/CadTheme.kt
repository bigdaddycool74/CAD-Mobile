package com.emeres.mobilecad.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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

// Single Strata Brand Blue (#2563EB) with zero cyan accents
// Day: Page #F1F5F9, Card #FFFFFF, BorderStroke(1.dp, #CBD5E1)
val DaylightPalette = CadPalette(
    isNightMode = false,
    background = Color(0xFFF1F5F9),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF8FAFC),
    surfaceBorder = Color(0xFFCBD5E1),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    topBarBg = Color(0xFF0F172A),
    topBarText = Color(0xFFF8FAFC),
    primaryAccent = Color(0xFF2563EB),
    secondaryAccent = Color(0xFF1D4ED8),
    assignOrange = Color(0xFFD97706),
    sosRed = Color(0xFFDC2626),
    statusGreen = Color(0xFF15803D),
    statusAmber = Color(0xFFF59E0B),
    statusBlue = Color(0xFF2563EB),
    statusGray = Color(0xFF475569),
    mapRoad = Color(0xFFFFFFFF),
    mapBlock = Color(0xFFE5E9F0),
    mapPark = Color(0xFFD1FAE5),
    mapRoute = Color(0xFF2563EB),
    mapPolygonFill = Color(0x33EF4444),
    mapPolygonStroke = Color(0xFFDC2626)
)

// Night: Page #0B1220, Card #141B2D (~6% lighter), BorderStroke(1.dp, #3B4A63)
val TacticalNightPalette = CadPalette(
    isNightMode = true,
    background = Color(0xFF0B1220),
    surface = Color(0xFF141B2D),
    surfaceElevated = Color(0xFF1E293B),
    surfaceBorder = Color(0xFF3B4A63),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    topBarBg = Color(0xFF070B14),
    topBarText = Color(0xFFF8FAFC),
    primaryAccent = Color(0xFF2563EB),
    secondaryAccent = Color(0xFF3B82F6),
    assignOrange = Color(0xFFF59E0B),
    sosRed = Color(0xFFDC2626),
    statusGreen = Color(0xFF22C55E),
    statusAmber = Color(0xFFF59E0B),
    statusBlue = Color(0xFF2563EB),
    statusGray = Color(0xFF94A3B8),
    mapRoad = Color(0xFF334155),
    mapBlock = Color(0xFF1A202C),
    mapPark = Color(0xFF14332B),
    mapRoute = Color(0xFF2563EB),
    mapPolygonFill = Color(0x44EF4444),
    mapPolygonStroke = Color(0xFFF87171)
)

val LocalCadPalette = staticCompositionLocalOf { DaylightPalette }

// Unified section header token (15.sp SemiBold) and 12.sp secondary floor (11.sp overline only)
val CadSectionTitleStyle = TextStyle(
    fontSize = 15.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.sp
)

val CadOverlineStyle = TextStyle(
    fontSize = 11.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = 0.6.sp
)

private val CadTypography = Typography(
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleMedium = CadSectionTitleStyle,
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = CadOverlineStyle
)

// Unified Chip & Badge Spec: 6.dp radius, consistent padding, >= 12.sp label size
private val CadChipShape = RoundedCornerShape(6.dp)

@Composable
fun CadPriorityBadge(
    priority: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalCadPalette.current
    val bg = when (priority) {
        1 -> palette.sosRed
        2 -> Color(0xFFF59E0B)
        3 -> palette.primaryAccent
        else -> palette.statusGray
    }
    // P2 amber fill uses #1A1A1A dark charcoal text for >= 4.5:1 outdoor sunlight contrast
    val fg = if (priority == 2) Color(0xFF1A1A1A) else Color.White
    Surface(
        color = bg,
        shape = CadChipShape,
        modifier = modifier
    ) {
        Text(
            text = "P$priority",
            color = fg,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun CadStatePill(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalCadPalette.current
    Surface(
        color = accent.copy(alpha = if (palette.isNightMode) 0.20f else 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        shape = CadChipShape,
        modifier = modifier
    ) {
        Text(
            text = label,
            color = accent,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun CadMetaPill(
    text: String,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalCadPalette.current
    Surface(
        color = palette.surfaceElevated,
        shape = CadChipShape,
        border = BorderStroke(1.dp, palette.surfaceBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint ?: palette.textSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                color = palette.textSecondary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Formats elapsed duration safely past 60 minutes (`h:mm:ss` when >= 1 hour, `m:ss` under 1 hour).
 * Pair with `fontFeatureSettings = "tnum"` on the rendering [Text].
 */
fun formatElapsedDuration(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val seconds = safe % 60
    val mm = minutes.toString().padStart(2, '0')
    val ss = seconds.toString().padStart(2, '0')
    return if (hours > 0) "$hours:$mm:$ss" else "$minutes:$ss"
}

/**
 * Normalizes raw ALL-CAPS CAD street addresses and inconsistent abbreviations
 * (e.g., `Boul.`/`Bd` -> `Boulevard`, `Av.` -> `Avenue`, `Ru`/`R.` -> `Rue`)
 * into clean Title Case while keeping public-safety acronyms & compass points uppercase.
 */
fun formatDisplayAddress(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return trimmed

    val streetAbbrevMap = mapOf(
        "BOUL" to "Boulevard",
        "BD" to "Boulevard",
        "BLVD" to "Boulevard",
        "AV" to "Avenue",
        "AVE" to "Avenue",
        "RU" to "Rue",
        "R" to "Rue",
        "CH" to "Chemin",
        "RTE" to "Route",
        "PL" to "Place",
        "ST" to "Saint",
        "STE" to "Sainte"
    )
    val lowerWords = setOf("de", "du", "des", "la", "le", "les", "et", "d", "l", "of")
    val keepUpper = setOf(
        "MTL", "LAV", "QC", "PMR", "SDDH", "PTV",
        "N", "S", "E", "O", "W", "NE", "NO", "SE", "SO"
    )

    return trimmed.split(Regex("\\s+")).mapIndexed { idx, token ->
        val core = token.trimEnd(',', '.', ';', ':').uppercase()
        val trailingPunct = token.dropWhile { it.isLetterOrDigit() || it == '-' }
        when {
            core in streetAbbrevMap -> streetAbbrevMap.getValue(core) + trailingPunct.removePrefix(".")
            core in keepUpper -> core + trailingPunct
            idx > 0 && core.lowercase() in lowerWords -> core.lowercase() + trailingPunct
            '-' in token -> token.split('-').joinToString("-") { part ->
                val partUpper = part.trimEnd(',', '.', ';', ':').uppercase()
                when {
                    partUpper in streetAbbrevMap -> streetAbbrevMap.getValue(partUpper)
                    partUpper in keepUpper -> part.uppercase()
                    else -> part.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                }
            }
            else -> token.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }.joinToString(" ")
}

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
            outline = palette.surfaceBorder,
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
            outline = palette.surfaceBorder,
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