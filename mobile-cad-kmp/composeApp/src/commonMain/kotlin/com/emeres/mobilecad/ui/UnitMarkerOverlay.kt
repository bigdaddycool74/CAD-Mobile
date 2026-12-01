package com.emeres.mobilecad.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mobilecad_kmp.composeapp.generated.resources.Res
import mobilecad_kmp.composeapp.generated.resources.marker_ambulance
import mobilecad_kmp.composeapp.generated.resources.marker_fire
import mobilecad_kmp.composeapp.generated.resources.marker_police
import org.jetbrains.compose.resources.DrawableResource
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

enum class UnitMarkerKind(val iosAssetName: String) {
    AMBULANCE("marker_ambulance"),
    POLICE("marker_police"),
    FIRE("marker_fire")
}

fun resolveUnitAgency(unitId: String): UnitAgency {
    val upper = unitId.trim().uppercase()
    return when {
        upper.startsWith("POL") || upper.startsWith("CAR") || upper.startsWith("PD") ||
            upper.startsWith("SQ") || upper.startsWith("PATROL") -> UnitAgency.POLICE
        upper.startsWith("FIRE") || upper.startsWith("ENG") || upper.startsWith("LAD") ||
            upper.startsWith("POMP") || upper.startsWith("CHEF") || upper.startsWith("RES") ||
            upper.startsWith("TRK") || upper.startsWith("BATT") -> UnitAgency.FIRE
        else -> UnitAgency.EMS
    }
}

fun resolveUnitMarkerKind(agency: UnitAgency): UnitMarkerKind = when (agency) {
    UnitAgency.EMS -> UnitMarkerKind.AMBULANCE
    UnitAgency.POLICE -> UnitMarkerKind.POLICE
    UnitAgency.FIRE -> UnitMarkerKind.FIRE
}

fun resolveUnitMarkerKind(unitId: String): UnitMarkerKind =
    resolveUnitMarkerKind(resolveUnitAgency(unitId))

fun resolveUnitMarkerAssetName(agency: UnitAgency): String =
    resolveUnitMarkerKind(agency).iosAssetName

fun resolveUnitMarkerAssetName(unitId: String): String =
    resolveUnitMarkerKind(unitId).iosAssetName

fun resolveUnitMarkerDrawable(agency: UnitAgency): DrawableResource = when (resolveUnitMarkerKind(agency)) {
    UnitMarkerKind.AMBULANCE -> Res.drawable.marker_ambulance
    UnitMarkerKind.POLICE -> Res.drawable.marker_police
    UnitMarkerKind.FIRE -> Res.drawable.marker_fire
}

fun resolveUnitMarkerDrawable(unitId: String): DrawableResource =
    resolveUnitMarkerDrawable(resolveUnitAgency(unitId))

fun computeBearingDegrees(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
    val phi1 = lat1 * PI / 180.0
    val phi2 = lat2 * PI / 180.0
    val dLambda = (lng2 - lng1) * PI / 180.0
    val y = sin(dLambda) * cos(phi2)
    val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
    val theta = atan2(y, x) * 180.0 / PI
    return (((theta % 360.0) + 360.0) % 360.0).toFloat()
}

object UnitMarkerMetrics {
    const val OWNSHIP_BASE_SIZE_PT = 60.0
    const val FLEET_BASE_SIZE_PT = 50.0
    const val OWNSHIP_VEHICLE_SIZE_PT = 48.0
    const val FLEET_VEHICLE_SIZE_PT = 44.0
    const val SOS_VEHICLE_SIZE_PT = 46.0
    const val MIN_TOUCH_TARGET_PT = 48.0
    // Road-contact / undercarriage anchor fraction inside the 512x512 3D isometric PNGs (all facing ~45 deg NE)
    const val ROAD_CONTACT_ANCHOR_Y_FRACTION = 0.70
    const val BEARING_ANIMATION_MS = 350
    const val BEARING_ANIMATION_SEC = 0.35
    const val PITCH_GROUNDING_THRESHOLD_DEG = 20.0

    fun shortestAngleDeltaDegrees(fromDegrees: Float, toDegrees: Float): Float {
        return (((toDegrees - fromDegrees + 540f) % 360f) + 360f) % 360f - 180f
    }

    fun ownshipScaleForCameraDistance(
        cameraDistanceMeters: Double,
        isNavigating: Boolean
    ): Double {
        val dist = cameraDistanceMeters.coerceAtLeast(100.0)
        val baseZoomScale = when {
            dist <= 650.0 -> 1.20
            dist <= 2200.0 -> {
                val t = (dist - 650.0) / (2200.0 - 650.0)
                1.20 - t * 0.16
            }
            dist <= 6000.0 -> {
                val t = (dist - 2200.0) / (6000.0 - 2200.0)
                1.04 - t * 0.14
            }
            else -> {
                val t = ((dist - 6000.0) / 14000.0).coerceIn(0.0, 1.0)
                0.90 - t * 0.12
            }
        }
        return if (isNavigating) baseZoomScale.coerceAtLeast(1.18) else baseZoomScale
    }

    fun ownshipScaleForZoomLevel(
        zoomLevel: Int,
        isNavigating: Boolean
    ): Float {
        val base = when {
            zoomLevel >= 16 -> 1.20f
            zoomLevel == 15 -> 1.16f
            zoomLevel == 14 -> 1.08f
            zoomLevel == 13 -> 1.00f
            zoomLevel == 12 -> 0.93f
            zoomLevel == 11 -> 0.86f
            else -> 0.80f
        }
        return if (isNavigating) base.coerceAtLeast(1.18f) else base
    }

    fun fleetScaleForLatDelta(
        latDelta: Double,
        isAssignedToActiveIncident: Boolean
    ): Double {
        val d = latDelta.coerceAtLeast(0.001)
        val routineScale = when {
            d <= 0.004 -> 1.15
            d <= 0.010 -> {
                val t = (d - 0.004) / (0.010 - 0.004)
                1.15 - t * 0.17
            }
            d <= 0.020 -> {
                val t = (d - 0.010) / (0.020 - 0.010)
                0.98 - t * 0.22
            }
            else -> 0.72
        }
        return if (isAssignedToActiveIncident) {
            (routineScale + 0.12).coerceIn(0.92, 1.20)
        } else {
            routineScale
        }
    }

    fun roadPlaneScaleY(pitchDegrees: Double): Double {
        if (pitchDegrees <= PITCH_GROUNDING_THRESHOLD_DEG) return 1.0
        val tiltFraction = ((pitchDegrees - PITCH_GROUNDING_THRESHOLD_DEG) / 55.0).coerceIn(0.0, 1.0)
        return 1.0 - tiltFraction * 0.26
    }

    fun roadPlaneGroundingIntensity(pitchDegrees: Double): Double {
        if (pitchDegrees <= PITCH_GROUNDING_THRESHOLD_DEG) return 0.0
        return ((pitchDegrees - PITCH_GROUNDING_THRESHOLD_DEG) / 30.0).coerceIn(0.0, 1.0)
    }
}

@Composable
fun UnitMarkerWithGlassPill(
    unitId: String,
    bearingDegrees: Float,
    unitAgency: UnitAgency = resolveUnitAgency(unitId),
    zoomLevel: Int = 13,
    isNavigating: Boolean = false,
    cameraPitchDegrees: Float = 0f,
    nightMode: Boolean = true,
    modifier: Modifier = Modifier
) {
    val agency = unitAgency
    var continuousBearing by remember { mutableStateOf(bearingDegrees) }
    LaunchedEffect(bearingDegrees) {
        continuousBearing += UnitMarkerMetrics.shortestAngleDeltaDegrees(continuousBearing, bearingDegrees)
    }
    val animatedBearing by animateFloatAsState(
        targetValue = continuousBearing,
        animationSpec = tween(durationMillis = UnitMarkerMetrics.BEARING_ANIMATION_MS, easing = FastOutSlowInEasing)
    )

    val targetScale = UnitMarkerMetrics.ownshipScaleForZoomLevel(zoomLevel, isNavigating)
    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
    )

    val targetRoadScaleY = UnitMarkerMetrics.roadPlaneScaleY(cameraPitchDegrees.toDouble()).toFloat()
    val animatedRoadScaleY by animateFloatAsState(
        targetValue = targetRoadScaleY,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
    )

    val targetGrounding = UnitMarkerMetrics.roadPlaneGroundingIntensity(cameraPitchDegrees.toDouble()).toFloat()
    val animatedGrounding by animateFloatAsState(
        targetValue = targetGrounding,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
    )

    val markerRes = resolveUnitMarkerDrawable(agency)

    val (glassTop, glassBottom, rimColor, iconTint, iconVector) = when (agency) {
        UnitAgency.EMS -> Tuple5(
            if (nightMode) Color(0xE86A1016) else Color(0xF53B090D),
            if (nightMode) Color(0xF52B0609) else Color(0xFA1B0406),
            Color(0xD9FF6B6B),
            Color(0xFFFF7A7A),
            Icons.Rounded.Favorite
        )
        UnitAgency.POLICE -> Tuple5(
            if (nightMode) Color(0xE80E2D66) else Color(0xF50B1F47),
            if (nightMode) Color(0xF5061433) else Color(0xFA051026),
            Color(0xD960A5FA),
            Color(0xFF7DD3FC),
            Icons.Rounded.Shield
        )
        UnitAgency.FIRE -> Tuple5(
            if (nightMode) Color(0xE878141A) else Color(0xF5470B0E),
            if (nightMode) Color(0xF5330608) else Color(0xFA240406),
            Color(0xD9FB7185),
            Color(0xFFFB923C),
            Icons.Rounded.LocalFireDepartment
        )
    }

    val haloAccent = when (agency) {
        UnitAgency.EMS -> Color(0xFFEF4444)
        UnitAgency.POLICE -> Color(0xFF3B82F6)
        UnitAgency.FIRE -> Color(0xFFF97316)
    }

    Column(
        modifier = modifier.sizeIn(
            minWidth = UnitMarkerMetrics.MIN_TOUCH_TARGET_PT.dp,
            minHeight = UnitMarkerMetrics.MIN_TOUCH_TARGET_PT.dp
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Road-contact stage: undercarriage sits at the anchor center (y ~= 40.dp) rather than the roof center
        Box(
            modifier = Modifier.size(width = 72.dp, height = 58.dp),
            contentAlignment = Alignment.Center
        ) {
            // Soft road-plane ground contact shadow anchored directly beneath the tires
            Canvas(
                modifier = Modifier
                    .size(56.dp)
                    .offset(y = (11f + animatedGrounding * 2.5f).dp)
                    .graphicsLayer {
                        scaleX = animatedScale * (0.96f + animatedGrounding * 0.12f)
                        scaleY = animatedScale * animatedRoadScaleY * (0.58f - animatedGrounding * 0.08f)
                    }
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f
                val shadowAlpha = 0.28f + animatedGrounding * 0.32f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = shadowAlpha),
                            haloAccent.copy(alpha = 0.14f + animatedGrounding * 0.16f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }

            // Road-plane directional ring + forward heading chevron: rotates smoothly to travel bearing
            // while foreshortening onto the road plane beneath the vehicle undercarriage
            Box(
                modifier = Modifier
                    .size(UnitMarkerMetrics.OWNSHIP_BASE_SIZE_PT.dp)
                    .offset(y = 10.dp)
                    .graphicsLayer {
                        scaleX = animatedScale
                        scaleY = animatedScale * animatedRoadScaleY * 0.72f
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(UnitMarkerMetrics.OWNSHIP_BASE_SIZE_PT.dp)
                        .rotate(animatedBearing)
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val ringRadius = size.minDimension * 0.36f
                    drawCircle(
                        color = haloAccent.copy(alpha = 0.84f),
                        radius = ringRadius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.2.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.50f),
                        radius = ringRadius - 1.1.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 0.8.dp.toPx())
                    )
                    // Forward 12-o'clock directional heading chevron
                    val tipY = cy - ringRadius - 5.5.dp.toPx()
                    val baseY = cy - ringRadius + 1.5.dp.toPx()
                    val halfW = 5.dp.toPx()
                    val chevron = Path().apply {
                        moveTo(cx, tipY)
                        lineTo(cx + halfW, baseY)
                        lineTo(cx, baseY - 2.dp.toPx())
                        lineTo(cx - halfW, baseY)
                        close()
                    }
                    drawPath(path = chevron, color = haloAccent)
                    drawPath(
                        path = chevron,
                        color = Color.White.copy(alpha = 0.90f),
                        style = Stroke(
                            width = 0.9.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            // Upright 3D isometric vehicle (facing ~45 deg NE) grounded at its undercarriage contact point
            val vehicleSizeDp = UnitMarkerMetrics.OWNSHIP_VEHICLE_SIZE_PT.dp
            Image(
                painter = painterResource(markerRes),
                contentDescription = unitId,
                modifier = Modifier
                    .size(vehicleSizeDp)
                    .offset(y = (-1).dp)
                    .graphicsLayer {
                        scaleX = animatedScale
                        scaleY = animatedScale
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(
                            0.5f,
                            UnitMarkerMetrics.ROAD_CONTACT_ANCHOR_Y_FRACTION.toFloat()
                        )
                    }
            )
        }

        // Upright, horizontal, decoupled callsign pill underneath the vehicle tires
        val pillShape = RoundedCornerShape(50)
        Box(
            modifier = Modifier
                .offset(y = (-2).dp)
                .shadow(elevation = 6.dp, shape = pillShape)
                .clip(pillShape)
                .background(Brush.verticalGradient(listOf(glassTop, glassBottom)))
                .border(
                    width = 1.5.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.60f),
                            rimColor,
                            Color.White.copy(alpha = 0.24f)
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
