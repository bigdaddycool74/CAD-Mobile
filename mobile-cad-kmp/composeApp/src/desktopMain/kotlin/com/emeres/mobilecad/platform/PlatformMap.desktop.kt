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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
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
import java.awt.Desktop
import java.net.URI
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt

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
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(Size(430f, 700f)) }
    val zoomFactor = 2.0.pow((zoomLevel - 13).toDouble()).toFloat()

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

    fun project(lat: Double, lng: Double, size: Size): Offset {
        val baseLat = unitLat
        val baseLng = unitLng
        val scale = 4200f * zoomFactor
        val x = size.width / 2f + ((lng - baseLng).toFloat() * scale) + panOffset.x
        val y = size.height / 2f - ((lat - baseLat).toFloat() * scale * 1.35f) + panOffset.y
        return Offset(x, y)
    }

    Box(modifier = modifier) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.mapBlock)
            .pointerInput(incidents, zoomLevel, panOffset) {
                detectTapGestures { tapOffset ->
                    val hit = incidents.firstOrNull { inc ->
                        val pt = project(inc.lat, inc.lng, canvasSize)
                        hypot(tapOffset.x - pt.x, tapOffset.y - pt.y) <= 28f
                    }
                    if (hit != null) onIncidentPinSelected(hit)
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
        val step = 72f * zoomFactor
        var gx = (panOffset.x % step)
        while (gx < size.width) {
            drawLine(palette.mapRoad, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 5f)
            gx += step
        }
        var gy = (panOffset.y % step)
        while (gy < size.height) {
            drawLine(palette.mapRoad, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 5f)
            gy += step
        }

        if (showPolygons) {
            val p1 = project(45.588, -73.698, size)
            val p2 = project(45.592, -73.675, size)
            val p3 = project(45.576, -73.672, size)
            val p4 = project(45.574, -73.694, size)
            val poly = Path().apply {
                moveTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); lineTo(p4.x, p4.y); close()
            }
            drawPath(poly, color = palette.mapPolygonFill)
            drawPath(poly, color = palette.mapPolygonStroke, style = Stroke(width = 3f))
        }

        if (bestRouteActive && routeWaypoints.size >= 2) {
            val routePath = Path()
            val first = project(routeWaypoints.first().first, routeWaypoints.first().second, size)
            routePath.moveTo(first.x, first.y)
            routeWaypoints.drop(1).forEach { (lat, lng) ->
                val pt = project(lat, lng, size)
                routePath.lineTo(pt.x, pt.y)
            }
            drawPath(routePath, color = palette.mapRoute, style = Stroke(width = 7f, cap = StrokeCap.Round))
        }

        incidents.forEach { inc ->
            val pt = project(inc.lat, inc.lng, size)
            val pinColor = if (inc.isActive) palette.sosRed else palette.assignOrange
            drawCircle(color = Color.White, radius = 14f, center = pt)
            drawCircle(color = pinColor, radius = 10f, center = pt)
        }
    }

        val unitPt = project(unitLat, unitLng, canvasSize)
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
    try {
        if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().browse(URI(url))
        }
    } catch (_: Throwable) {
    }
}

actual fun getPlatformDefaultNavApp(): NavigationPreference = NavigationPreference.OSM_IN_APP
