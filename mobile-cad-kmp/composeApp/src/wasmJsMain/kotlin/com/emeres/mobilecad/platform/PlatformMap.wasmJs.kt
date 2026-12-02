package com.emeres.mobilecad.platform

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.emeres.mobilecad.model.FleetUnitMarker
import com.emeres.mobilecad.model.HospitalFacility
import com.emeres.mobilecad.model.NavigationPreference
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.model.RouteStepInfo
import com.emeres.mobilecad.model.SosAlert
import com.emeres.mobilecad.model.TacticalLayerConfig
import com.emeres.mobilecad.theme.LocalCadPalette
import com.emeres.mobilecad.ui.UnitAgency
import com.emeres.mobilecad.ui.UnitMarkerWithGlassPill
import kotlinx.browser.window
import kotlinx.coroutines.await
import kotlinx.coroutines.launch
import org.jetbrains.skia.Image
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Int8Array
import org.khronos.webgl.get
import org.w3c.fetch.Response
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tan

private fun lonToPixelX(lon: Double, zoom: Int): Double {
    val n = 2.0.pow(zoom)
    return ((lon + 180.0) / 360.0) * n * 256.0
}

private fun latToPixelY(lat: Double, zoom: Int): Double {
    val latRad = lat * PI / 180.0
    val n = 2.0.pow(zoom)
    return (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n * 256.0
}

private suspend fun fetchTileBitmap(url: String): ImageBitmap? {
    return try {
        val response: Response = window.fetch(url).await()
        if (!response.ok) return null
        val buffer: ArrayBuffer = response.arrayBuffer().await()
        val int8 = Int8Array(buffer)
        val bytes = ByteArray(int8.length) { i -> int8[i] }
        Image.makeFromEncoded(bytes).toComposeImageBitmap()
    } catch (_: Throwable) {
        null
    }
}

@Composable
actual fun PlatformMapView(
    incidents: List<ResponseIncident>,
    activeSosAlerts: List<SosAlert>,
    fleetUnits: List<FleetUnitMarker>,
    layerConfig: TacticalLayerConfig,
    unitId: String,
    unitAgency: UnitAgency,
    unitLat: Double,
    unitLng: Double,
    unitBearingDegrees: Float,
    zoomLevel: Int,
    centerTrigger: Int,
    focusSosTrigger: Int,
    focusSosTarget: SosAlert?,
    nightMode: Boolean,
    showPolygons: Boolean,
    bestRouteActive: Boolean,
    routeWaypoints: List<Pair<Double, Double>>,
    is3dCameraEnabled: Boolean,
    chaseCameraActive: Boolean,
    isOverviewMode: Boolean,
    routeOverviewTrigger: Int,
    rerouteTrigger: Int,
    onIncidentPinSelected: (ResponseIncident) -> Unit,
    onSosBeaconSelected: (SosAlert) -> Unit,
    onFleetUnitSelected: (FleetUnitMarker) -> Unit,
    onHospitalSelected: (HospitalFacility) -> Unit,
    onOffscreenSosChanged: (List<SosAlert>) -> Unit,
    onRouteCalculated: (
        steps: List<RouteStepInfo>,
        totalDistanceMeters: Double,
        totalDurationSeconds: Double,
        routePolyline: List<Pair<Double, Double>>
    ) -> Unit,
    modifier: Modifier
) {
    val palette = LocalCadPalette.current
    val tileCache = remember { mutableStateMapOf<String, ImageBitmap>() }
    val requestedTiles = remember { mutableSetOf<String>() }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(Size(430f, 700f)) }

    LaunchedEffect(centerTrigger) {
        panOffset = Offset.Zero
    }

    LaunchedEffect(bestRouteActive, routeWaypoints, rerouteTrigger) {
        if (bestRouteActive && routeWaypoints.size >= 2) {
            onRouteCalculated(
                listOf(
                    RouteStepInfo(
                        instruction = "Proceed to destination",
                        distanceMeters = 2520.0,
                        endCoordinate = routeWaypoints.lastOrNull()
                    )
                ),
                2520.0,
                360.0,
                routeWaypoints
            )
        }
    }

    val tileUrlBase = "https://a.tile.openstreetmap.fr/hot"
    val centerWorldX = lonToPixelX(unitLng, zoomLevel) - panOffset.x
    val centerWorldY = latToPixelY(unitLat, zoomLevel) - panOffset.y

    val minTileX = floor((centerWorldX - canvasSize.width / 2.0) / 256.0).toInt()
    val maxTileX = floor((centerWorldX + canvasSize.width / 2.0) / 256.0).toInt()
    val minTileY = floor((centerWorldY - canvasSize.height / 2.0) / 256.0).toInt()
    val maxTileY = floor((centerWorldY + canvasSize.height / 2.0) / 256.0).toInt()
    val maxIdx = (1 shl zoomLevel) - 1

    LaunchedEffect(minTileX, maxTileX, minTileY, maxTileY, zoomLevel) {
        for (tx in minTileX..maxTileX) {
            for (ty in minTileY..maxTileY) {
                if (tx in 0..maxIdx && ty in 0..maxIdx) {
                    val key = "$zoomLevel/$tx/$ty"
                    if (key !in tileCache && requestedTiles.add(key)) {
                        launch {
                            val bmp = fetchTileBitmap("$tileUrlBase/$key.png")
                            if (bmp != null) {
                                tileCache[key] = bmp
                            } else {
                                requestedTiles.remove(key)
                            }
                        }
                    }
                }
            }
        }
    }

    val nightTileFilter = remember(nightMode) {
        if (!nightMode) null else ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.82f, 0f, 0f, 0f, 225f,
                    0f, -0.80f, 0f, 0f, 230f,
                    0f, 0f, -0.72f, 0f, 245f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    fun project(lat: Double, lng: Double): Offset {
        val wx = lonToPixelX(lng, zoomLevel)
        val wy = latToPixelY(lat, zoomLevel)
        val sx = (canvasSize.width / 2.0 + (wx - centerWorldX)).toFloat()
        val sy = (canvasSize.height / 2.0 + (wy - centerWorldY)).toFloat()
        return Offset(sx, sy)
    }

    Box(modifier = modifier) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(if (nightMode) Color(0xFF0F172A) else Color(0xFFE2E8F0))
            .pointerInput(incidents, zoomLevel, panOffset) {
                detectTapGestures { tapOffset ->
                    val hit = incidents.firstOrNull { inc ->
                        val pt = project(inc.lat, inc.lng)
                        hypot(tapOffset.x - pt.x, tapOffset.y - pt.y) <= 28f
                    }
                    if (hit != null) {
                        onIncidentPinSelected(hit)
                    }
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    panOffset += dragAmount
                }
            }
    ) {
        canvasSize = size

        for (tx in minTileX..maxTileX) {
            for (ty in minTileY..maxTileY) {
                if (tx in 0..maxIdx && ty in 0..maxIdx) {
                    val key = "$zoomLevel/$tx/$ty"
                    val bmp = tileCache[key]
                    val dx = (size.width / 2.0 + (tx * 256.0 - centerWorldX)).roundToInt()
                    val dy = (size.height / 2.0 + (ty * 256.0 - centerWorldY)).roundToInt()
                    if (bmp != null) {
                        drawImage(
                            image = bmp,
                            dstOffset = IntOffset(dx, dy),
                            dstSize = IntSize(257, 257),
                            colorFilter = nightTileFilter
                        )
                    } else {
                        drawRect(
                            color = if (nightMode) Color(0xFF1E293B) else Color(0xFFEDF2F7),
                            topLeft = Offset(dx.toFloat(), dy.toFloat()),
                            size = Size(256f, 256f)
                        )
                    }
                }
            }
        }

        if (showPolygons) {
            val p1 = project(45.588, -73.698)
            val p2 = project(45.592, -73.675)
            val p3 = project(45.576, -73.672)
            val p4 = project(45.574, -73.694)
            val poly = Path().apply {
                moveTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); lineTo(p4.x, p4.y); close()
            }
            drawPath(poly, color = palette.mapPolygonFill)
            drawPath(poly, color = palette.mapPolygonStroke, style = Stroke(width = 3f))
        }

        if (bestRouteActive && routeWaypoints.size >= 2) {
            val routePath = Path()
            val first = project(routeWaypoints.first().first, routeWaypoints.first().second)
            routePath.moveTo(first.x, first.y)
            routeWaypoints.drop(1).forEach { (lat, lng) ->
                val pt = project(lat, lng)
                routePath.lineTo(pt.x, pt.y)
            }
            drawPath(
                path = routePath,
                color = palette.mapRoute,
                style = Stroke(width = 7f, cap = StrokeCap.Round)
            )
        }

        incidents.forEach { inc ->
            val pt = project(inc.lat, inc.lng)
            val pinColor = when {
                inc.isActive -> palette.sosRed
                inc.priority == 1 -> palette.assignOrange
                else -> palette.statusAmber
            }
            drawCircle(color = Color.White, radius = 14f, center = pt)
            drawCircle(color = pinColor, radius = 10f, center = pt)
        }
    }

        val unitPt = project(unitLat, unitLng)
        UnitMarkerWithGlassPill(
            unitId = unitId,
            bearingDegrees = unitBearingDegrees,
            unitAgency = unitAgency,
            zoomLevel = zoomLevel,
            isNavigating = bestRouteActive && !isOverviewMode,
            cameraPitchDegrees = if (is3dCameraEnabled) 45f else 0f,
            nightMode = nightMode,
            modifier = Modifier.offset {
                IntOffset(
                    x = (unitPt.x - 40f).roundToInt(),
                    y = (unitPt.y - 40f).roundToInt()
                )
            }
        )
    }
}

actual fun openExternalNavigation(url: String) {
    window.open(url, "_blank")
}

actual fun getPlatformDefaultNavApp(): NavigationPreference = NavigationPreference.OSM_IN_APP
