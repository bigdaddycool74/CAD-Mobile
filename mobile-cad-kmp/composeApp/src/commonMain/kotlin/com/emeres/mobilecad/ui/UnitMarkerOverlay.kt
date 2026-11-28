package com.emeres.mobilecad.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mobilecad_kmp.composeapp.generated.resources.Res
import mobilecad_kmp.composeapp.generated.resources.marker_ambulance
import mobilecad_kmp.composeapp.generated.resources.marker_fire
import mobilecad_kmp.composeapp.generated.resources.marker_police
import org.jetbrains.compose.resources.painterResource
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

enum class UnitAgency {
    EMS,
    POLICE,
    FIRE
}

fun resolveUnitAgency(unitId: String): UnitAgency {
    val upper = unitId.trim().uppercase()
    return when {
        upper.startsWith("POL") || upper.startsWith("CAR") -> UnitAgency.POLICE
        upper.startsWith("FIRE") || upper.startsWith("ENG") || upper.startsWith("LAD") -> UnitAgency.FIRE
        else -> UnitAgency.EMS
    }
}

fun computeBearingDegrees(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
    val phi1 = lat1 * PI / 180.0
    val phi2 = lat2 * PI / 180.0
    val dLambda = (lng2 - lng1) * PI / 180.0
    val y = sin(dLambda) * cos(phi2)
    val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
    val theta = atan2(y, x) * 180.0 / PI
    return (((theta % 360.0) + 360.0) % 360.0).toFloat()
}

@Composable
fun UnitMarkerWithGlassPill(
    unitId: String,
    bearingDegrees: Float,
    unitAgency: UnitAgency = resolveUnitAgency(unitId),
    modifier: Modifier = Modifier
) {
    val agency = unitAgency
    val animatedBearing by animateFloatAsState(
        targetValue = bearingDegrees,
        animationSpec = tween(durationMillis = 350)
    )

    val markerRes = when (agency) {
        UnitAgency.EMS -> Res.drawable.marker_ambulance
        UnitAgency.POLICE -> Res.drawable.marker_police
        UnitAgency.FIRE -> Res.drawable.marker_fire
    }

    val (glassTop, glassBottom, rimColor, iconTint, iconVector) = when (agency) {
        UnitAgency.EMS -> Tuple5(
            Color(0xD96A1016),
            Color(0xEE2B0609),
            Color(0xB3FF6B6B),
            Color(0xFFFF7A7A),
            Icons.Rounded.Favorite
        )
        UnitAgency.POLICE -> Tuple5(
            Color(0xD90E2D66),
            Color(0xEE061433),
            Color(0xB360A5FA),
            Color(0xFF7DD3FC),
            Icons.Rounded.Shield
        )
        UnitAgency.FIRE -> Tuple5(
            Color(0xD978141A),
            Color(0xEE330608),
            Color(0xB3FB7185),
            Color(0xFFFB923C),
            Icons.Rounded.LocalFireDepartment
        )
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(markerRes),
            contentDescription = unitId,
            modifier = Modifier
                .size(64.dp)
                .rotate(animatedBearing)
        )

        val pillShape = RoundedCornerShape(50)
        Box(
            modifier = Modifier
                .offset(y = (-6).dp)
                .shadow(elevation = 6.dp, shape = pillShape)
                .clip(pillShape)
                .background(Brush.verticalGradient(listOf(glassTop, glassBottom)))
                .border(
                    width = 1.5.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.55f),
                            rimColor,
                            Color.White.copy(alpha = 0.22f)
                        )
                    ),
                    shape = pillShape
                )
        ) {
            // Top inner glossy reflection
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.28f), Color.Transparent)
                            )
                        )
                )
            }

            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = unitId,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

private data class Tuple5<A, B, C, D, E>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val e: E
)
