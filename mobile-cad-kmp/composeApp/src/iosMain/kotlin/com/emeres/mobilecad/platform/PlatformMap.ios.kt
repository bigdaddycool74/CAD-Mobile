package com.emeres.mobilecad.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import com.emeres.mobilecad.model.NavigationPreference
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.model.RouteStepInfo
import com.emeres.mobilecad.model.TurnDirection
import com.emeres.mobilecad.model.extractStreetName
import com.emeres.mobilecad.model.parseTurnDirection
import com.emeres.mobilecad.ui.UnitAgency
import com.emeres.mobilecad.ui.resolveUnitAgency
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.readValue
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGAffineTransformMakeRotation
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRectMake
import platform.CoreLocation.CLLocationCoordinate2D
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.Foundation.NSMakeRange
import platform.Foundation.NSURL
import platform.MapKit.*
import platform.QuartzCore.CAGradientLayer
import platform.UIKit.*
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun PlatformMapView(
    incidents: List<ResponseIncident>,
    unitId: String,
    unitAgency: UnitAgency,
    unitLat: Double,
    unitLng: Double,
    unitBearingDegrees: Float,
    zoomLevel: Int,
    centerTrigger: Int,
    nightMode: Boolean,
    showPolygons: Boolean,
    bestRouteActive: Boolean,
    routeWaypoints: List<Pair<Double, Double>>,
    chaseCameraActive: Boolean,
    isOverviewMode: Boolean,
    rerouteTrigger: Int,
    onIncidentPinSelected: (ResponseIncident) -> Unit,
    onRouteCalculated: (
        steps: List<RouteStepInfo>,
        totalDistanceMeters: Double,
        totalDurationSeconds: Double,
        routePolyline: List<Pair<Double, Double>>
    ) -> Unit,
    modifier: Modifier
) {
    var mapViewRef by remember { mutableStateOf<MKMapView?>(null) }
    var activePolyline by remember { mutableStateOf<MKPolyline?>(null) }
    var activeDirections by remember { mutableStateOf<MKDirections?>(null) }

    val currentIncidents by rememberUpdatedState(incidents)
    val currentUnitId by rememberUpdatedState(unitId)
    val currentUnitAgency by rememberUpdatedState(unitAgency)
    val currentBearing by rememberUpdatedState(unitBearingDegrees)
    val currentOnIncidentPinSelected by rememberUpdatedState(onIncidentPinSelected)
    val currentOnRouteCalculated by rememberUpdatedState(onRouteCalculated)

    val unitAnnotation = remember { MKPointAnnotation() }
    var lastRenderedIncidents by remember { mutableStateOf<List<ResponseIncident>>(emptyList()) }
    var lastZoomLevel by remember { mutableStateOf(zoomLevel) }
    var lastCenterTrigger by remember { mutableStateOf(centerTrigger) }
    var lastRenderedUnitKey by remember { mutableStateOf("") }
    var lastAppliedBearing by remember { mutableStateOf(-999f) }

    fun buildUnitAnnotationView(annotation: MKAnnotationProtocol): MKAnnotationView {
        val view = MKAnnotationView(annotation = annotation, reuseIdentifier = "UnitMarker3D").apply {
            canShowCallout = false
            setFrame(CGRectMake(0.0, 0.0, 120.0, 102.0))
            setCenterOffset(CGPointMake(0.0, 12.0))
            backgroundColor = UIColor.clearColor
        }

        val agency = currentUnitAgency
        val assetName = when (agency) {
            UnitAgency.EMS -> "marker_ambulance"
            UnitAgency.POLICE -> "marker_police"
            UnitAgency.FIRE -> "marker_fire"
        }

        val vehicleImageView = UIImageView(frame = CGRectMake(28.0, 0.0, 64.0, 64.0)).apply {
            tag = 1001L
            image = UIImage.imageNamed(assetName)
            contentMode = UIViewContentMode.UIViewContentModeScaleAspectFit
            setTransform(CGAffineTransformMakeRotation(currentBearing.toDouble() * PI / 180.0))
        }
        view.addSubview(vehicleImageView)

        val pillWidth = (currentUnitId.length * 9.0 + 42.0).coerceIn(76.0, 118.0)
        val pillX = (120.0 - pillWidth) / 2.0
        val pillView = UIView(frame = CGRectMake(pillX, 58.0, pillWidth, 26.0)).apply {
            tag = 1002L
            layer.cornerRadius = 13.0
            layer.borderWidth = 1.5
            layer.shadowColor = UIColor.blackColor.CGColor
            layer.shadowOpacity = 0.45f
            layer.shadowRadius = 4.0
            layer.masksToBounds = false
        }

        val (topColor, bottomColor, rimColor, symbolName, symbolTint) = when (agency) {
            UnitAgency.EMS -> listOf(
                UIColor.colorWithRed(0.42, 0.06, 0.09, 0.86),
                UIColor.colorWithRed(0.17, 0.02, 0.04, 0.94),
                UIColor.colorWithRed(1.0, 0.42, 0.42, 0.72),
                "heart.fill",
                UIColor.colorWithRed(1.0, 0.48, 0.48, 1.0)
            )
            UnitAgency.POLICE -> listOf(
                UIColor.colorWithRed(0.05, 0.18, 0.40, 0.86),
                UIColor.colorWithRed(0.02, 0.08, 0.20, 0.94),
                UIColor.colorWithRed(0.38, 0.65, 0.98, 0.72),
                "shield.fill",
                UIColor.colorWithRed(0.49, 0.83, 0.99, 1.0)
            )
            UnitAgency.FIRE -> listOf(
                UIColor.colorWithRed(0.47, 0.08, 0.10, 0.86),
                UIColor.colorWithRed(0.20, 0.02, 0.03, 0.94),
                UIColor.colorWithRed(0.98, 0.44, 0.52, 0.72),
                "flame.fill",
                UIColor.colorWithRed(0.98, 0.57, 0.24, 1.0)
            )
        }

        pillView.layer.borderColor = (rimColor as UIColor).CGColor
        val bgLayer = CAGradientLayer().apply {
            setFrame(CGRectMake(0.0, 0.0, pillWidth, 26.0))
            cornerRadius = 13.0
            colors = listOf((topColor as UIColor).CGColor, (bottomColor as UIColor).CGColor)
        }
        pillView.layer.insertSublayer(bgLayer, atIndex = 0u)

        val glossLayer = CAGradientLayer().apply {
            setFrame(CGRectMake(3.0, 1.0, pillWidth - 6.0, 10.0))
            cornerRadius = 5.0
            colors = listOf(
                UIColor.whiteColor.colorWithAlphaComponent(0.30).CGColor,
                UIColor.clearColor.CGColor
            )
        }
        pillView.layer.addSublayer(glossLayer)

        val iconView = UIImageView(frame = CGRectMake(9.0, 6.0, 14.0, 14.0)).apply {
            image = UIImage.systemImageNamed(symbolName as String)
            tintColor = symbolTint as UIColor
            contentMode = UIViewContentMode.UIViewContentModeScaleAspectFit
        }
        pillView.addSubview(iconView)

        val label = UILabel(frame = CGRectMake(26.0, 2.0, pillWidth - 32.0, 22.0)).apply {
            text = currentUnitId
            textColor = UIColor.whiteColor
            font = UIFont.boldSystemFontOfSize(12.0)
            textAlignment = NSTextAlignmentLeft
            adjustsFontSizeToFitWidth = true
            minimumScaleFactor = 0.75
        }
        pillView.addSubview(label)

        view.addSubview(pillView)
        return view
    }

    val delegate = remember {
        object : NSObject(), MKMapViewDelegateProtocol {
            override fun mapView(mapView: MKMapView, viewForAnnotation: MKAnnotationProtocol): MKAnnotationView? {
                if (viewForAnnotation is MKUserLocation) return null
                if (viewForAnnotation === unitAnnotation || viewForAnnotation.title == currentUnitId) {
                    return buildUnitAnnotationView(viewForAnnotation)
                }
                return null
            }

            override fun mapView(mapView: MKMapView, didSelectAnnotationView: MKAnnotationView) {
                val title = didSelectAnnotationView.annotation?.title ?: return
                val match = currentIncidents.firstOrNull { title.contains(it.sequenceNumber) }
                if (match != null) {
                    currentOnIncidentPinSelected(match)
                }
            }

            override fun mapView(mapView: MKMapView, rendererForOverlay: MKOverlayProtocol): MKOverlayRenderer {
                return if (rendererForOverlay is MKPolyline) {
                    MKPolylineRenderer(polyline = rendererForOverlay).apply {
                        strokeColor = UIColor.colorWithRed(0.05, green = 0.45, blue = 0.98, alpha = 1.0)
                        lineWidth = 6.0
                    }
                } else {
                    MKOverlayRenderer(overlay = rendererForOverlay)
                }
            }
        }
    }

    fun extractPolylinePoints(poly: MKPolyline?): List<Pair<Double, Double>> {
        if (poly == null) return emptyList()
        return try {
            val count = poly.pointCount.toInt()
            if (count <= 0) return emptyList()
            val result = ArrayList<Pair<Double, Double>>(count)
            memScoped {
                val coords = allocArray<CLLocationCoordinate2D>(count)
                poly.getCoordinates(coords, range = NSMakeRange(0u, count.toULong()))
                for (i in 0 until count) {
                    result.add(coords[i].latitude to coords[i].longitude)
                }
            }
            result
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun applyFallbackRoute(
        start: Pair<Double, Double>,
        end: Pair<Double, Double>
    ) {
        val dLat = (end.first - start.first) * PI / 180.0
        val dLng = (end.second - start.second) * PI / 180.0
        val lat1 = start.first * PI / 180.0
        val lat2 = end.first * PI / 180.0
        val a = sin(dLat / 2.0) * sin(dLat / 2.0) + cos(lat1) * cos(lat2) * sin(dLng / 2.0) * sin(dLng / 2.0)
        val totalMeters = (6371000.0 * 2.0 * atan2(sqrt(a), sqrt(1.0 - a))).coerceAtLeast(400.0)
        val totalSeconds = (totalMeters / 11.5).coerceAtLeast(60.0)
        val steps = listOf(
            RouteStepInfo(
                instruction = "Proceed to destination",
                distanceMeters = totalMeters,
                direction = TurnDirection.STRAIGHT,
                streetName = "",
                polylinePoints = emptyList(),
                endCoordinate = end
            )
        )
        currentOnRouteCalculated(steps, totalMeters, totalSeconds, emptyList())
    }

    // Calculate real Apple MapKit street route & turn-by-turn steps when bestRouteActive is true
    LaunchedEffect(bestRouteActive, routeWaypoints, rerouteTrigger, mapViewRef) {
        val mv = mapViewRef ?: return@LaunchedEffect
        try {
            activeDirections?.cancel()
            activeDirections = null
            mv.removeOverlays(mv.overlays)
            activePolyline = null
        } catch (_: Throwable) {
            activePolyline = null
        }

        if (bestRouteActive && routeWaypoints.size >= 2) {
            val start = if (rerouteTrigger > 0) (unitLat to unitLng) else routeWaypoints.first()
            val end = routeWaypoints.last()
            try {
                val request = MKDirectionsRequest().apply {
                    source = MKMapItem(placemark = MKPlacemark(coordinate = CLLocationCoordinate2DMake(start.first, start.second)))
                    destination = MKMapItem(placemark = MKPlacemark(coordinate = CLLocationCoordinate2DMake(end.first, end.second)))
                    transportType = MKDirectionsTransportTypeAutomobile
                }
                val directions = MKDirections(request = request)
                activeDirections = directions
                directions.calculateDirectionsWithCompletionHandler { response, error ->
                    dispatch_async(dispatch_get_main_queue()) {
                        val route = try {
                            response?.routes?.firstOrNull() as? MKRoute
                        } catch (_: Throwable) {
                            null
                        }
                        if (route != null) {
                            val poly = route.polyline
                            try {
                                mv.removeOverlays(mv.overlays)
                                activePolyline = poly
                                mv.delegate = delegate
                                mv.addOverlay(poly)
                            } catch (_: Throwable) {
                            }

                            val masterPoints = mutableListOf<Pair<Double, Double>>()
                            val parsedSteps = mutableListOf<RouteStepInfo>()
                            try {
                                val rawSteps = route.steps
                                val totalRaw = rawSteps.size
                                for (idx in 0 until totalRaw) {
                                    val step = rawSteps[idx] as? MKRouteStep ?: continue
                                    val instr = runCatching { (step.instructions as? String)?.trim().orEmpty() }.getOrDefault("")
                                    val stepPts = extractPolylinePoints(step.polyline)
                                    if (stepPts.isNotEmpty()) {
                                        masterPoints.addAll(stepPts)
                                    }
                                    if (instr.isEmpty()) continue
                                    val dir = if (idx == totalRaw - 1 && instr.lowercase().let {
                                            "arrive" in it || "destination" in it || "arrivé" in it
                                        }
                                    ) {
                                        TurnDirection.ARRIVE
                                    } else {
                                        parseTurnDirection(instr)
                                    }
                                    parsedSteps.add(
                                        RouteStepInfo(
                                            instruction = instr,
                                            distanceMeters = step.distance,
                                            direction = dir,
                                            streetName = extractStreetName(instr),
                                            polylinePoints = stepPts,
                                            endCoordinate = stepPts.lastOrNull()
                                        )
                                    )
                                }
                            } catch (_: Throwable) {
                            }

                            val polyPoints = extractPolylinePoints(poly)
                            val fullPoints = when {
                                polyPoints.size >= 2 -> polyPoints
                                masterPoints.size >= 2 -> masterPoints
                                else -> listOf(start, end)
                            }

                            val finalSteps = if (parsedSteps.isNotEmpty()) {
                                parsedSteps
                            } else {
                                val routeName = runCatching { (route.name as? String)?.trim().orEmpty() }.getOrDefault("")
                                listOf(
                                    RouteStepInfo(
                                        instruction = if (routeName.isNotEmpty()) "Continue on $routeName" else "Proceed to destination",
                                        distanceMeters = route.distance,
                                        direction = TurnDirection.STRAIGHT,
                                        streetName = routeName,
                                        polylinePoints = fullPoints,
                                        endCoordinate = fullPoints.lastOrNull()
                                    )
                                )
                            }

                            try {
                                if (!isOverviewMode && chaseCameraActive) {
                                    val cam = MKMapCamera.cameraLookingAtCenterCoordinate(
                                        centerCoordinate = CLLocationCoordinate2DMake(unitLat, unitLng),
                                        fromDistance = 400.0,
                                        pitch = 45.0,
                                        heading = unitBearingDegrees.toDouble()
                                    )
                                    mv.setCamera(cam, animated = true)
                                } else {
                                    val midLat = (start.first + end.first) / 2.0
                                    val midLng = (start.second + end.second) / 2.0
                                    val region = MKCoordinateRegionMakeWithDistance(
                                        CLLocationCoordinate2DMake(midLat, midLng),
                                        5500.0,
                                        5500.0
                                    )
                                    mv.setRegion(region, animated = true)
                                }
                            } catch (_: Throwable) {
                            }

                            currentOnRouteCalculated(finalSteps, route.distance, route.expectedTravelTime, fullPoints)
                        } else {
                            applyFallbackRoute(start, end)
                        }
                    }
                }
            } catch (_: Throwable) {
                applyFallbackRoute(start, end)
            }
        }
    }

    // Close-up 3D chase camera follow during Live Drive / Simulate Drive, or Overview zoom-out
    LaunchedEffect(bestRouteActive, isOverviewMode, chaseCameraActive, unitLat, unitLng, unitBearingDegrees) {
        val mv = mapViewRef ?: return@LaunchedEffect
        if (!bestRouteActive) return@LaunchedEffect
        try {
            if (isOverviewMode && routeWaypoints.size >= 2) {
                val start = routeWaypoints.first()
                val end = routeWaypoints.last()
                val midLat = (start.first + end.first) / 2.0
                val midLng = (start.second + end.second) / 2.0
                val cam = MKMapCamera.cameraLookingAtCenterCoordinate(
                    centerCoordinate = CLLocationCoordinate2DMake(midLat, midLng),
                    fromDistance = 6500.0,
                    pitch = 0.0,
                    heading = 0.0
                )
                mv.setCamera(cam, animated = true)
            } else if (chaseCameraActive) {
                val cam = MKMapCamera.cameraLookingAtCenterCoordinate(
                    centerCoordinate = CLLocationCoordinate2DMake(unitLat, unitLng),
                    fromDistance = 400.0,
                    pitch = 45.0,
                    heading = unitBearingDegrees.toDouble()
                )
                mv.setCamera(cam, animated = false)
            }
        } catch (_: Throwable) {
        }
    }

    UIKitView(
        modifier = modifier,
        factory = {
            MKMapView().apply {
                showsUserLocation = true
                showsCompass = true
                showsScale = true
                this.delegate = delegate
                overrideUserInterfaceStyle = if (nightMode) {
                    UIUserInterfaceStyle.UIUserInterfaceStyleDark
                } else {
                    UIUserInterfaceStyle.UIUserInterfaceStyleLight
                }
                val region = MKCoordinateRegionMakeWithDistance(
                    CLLocationCoordinate2DMake(unitLat, unitLng),
                    4500.0,
                    4500.0
                )
                setRegion(region, animated = false)
                mapViewRef = this
            }
        },
        update = { mapView ->
            mapView.delegate = delegate
            mapView.overrideUserInterfaceStyle = if (nightMode) {
                UIUserInterfaceStyle.UIUserInterfaceStyleDark
            } else {
                UIUserInterfaceStyle.UIUserInterfaceStyleLight
            }

            // Update unit annotation coordinate & smooth 350ms bearing rotation; rebuild view if agency/unit changed
            val unitKey = "$unitId|${unitAgency.name}"
            unitAnnotation.setCoordinate(CLLocationCoordinate2DMake(unitLat, unitLng))
            unitAnnotation.setTitle(unitId)
            if (lastRenderedUnitKey != unitKey) {
                mapView.removeAnnotation(unitAnnotation)
                mapView.addAnnotation(unitAnnotation)
                lastRenderedUnitKey = unitKey
            } else if (mapView.annotations.none { it === unitAnnotation }) {
                mapView.addAnnotation(unitAnnotation)
            }
            val unitView = mapView.viewForAnnotation(unitAnnotation)
            val vehicleImg = unitView?.viewWithTag(1001L)
            if (vehicleImg != null && kotlin.math.abs(unitBearingDegrees - lastAppliedBearing) >= 1.0f) {
                lastAppliedBearing = unitBearingDegrees
                val radians = unitBearingDegrees.toDouble() * PI / 180.0
                if (chaseCameraActive) {
                    vehicleImg.setTransform(CGAffineTransformMakeRotation(radians))
                } else {
                    UIView.animateWithDuration(0.20) {
                        vehicleImg.setTransform(CGAffineTransformMakeRotation(radians))
                    }
                }
            }

            // Refresh incident pins only when incident list changes
            if (lastRenderedIncidents != incidents) {
                val oldIncidents = mapView.annotations.filterIsInstance<MKPointAnnotation>().filter { it !== unitAnnotation }
                mapView.removeAnnotations(oldIncidents)
                incidents.forEach { inc ->
                    val pin = MKPointAnnotation().apply {
                        setCoordinate(CLLocationCoordinate2DMake(inc.lat, inc.lng))
                        setTitle("P${inc.priority} • ${inc.sequenceNumber}")
                        setSubtitle("${inc.responseType} — ${inc.address}")
                    }
                    mapView.addAnnotation(pin)
                }
                lastRenderedIncidents = incidents
            }

            if (zoomLevel != lastZoomLevel) {
                val zoomIn = zoomLevel > lastZoomLevel
                lastZoomLevel = zoomLevel
                val factor = if (zoomIn) 0.5 else 2.0
                val currentRegion = mapView.region.useContents {
                    val latDelta = (span.latitudeDelta * factor).coerceIn(0.0012, 2.5)
                    val lngDelta = (span.longitudeDelta * factor).coerceIn(0.0012, 2.5)
                    MKCoordinateRegionMake(
                        CLLocationCoordinate2DMake(center.latitude, center.longitude),
                        MKCoordinateSpanMake(latDelta, lngDelta)
                    )
                }
                mapView.setRegion(currentRegion, animated = true)
            }

            if (centerTrigger != lastCenterTrigger) {
                lastCenterTrigger = centerTrigger
                val region = MKCoordinateRegionMakeWithDistance(
                    CLLocationCoordinate2DMake(unitLat, unitLng),
                    3500.0,
                    3500.0
                )
                mapView.setRegion(region, animated = true)
            }
        }
    )
}

actual fun openExternalNavigation(url: String) {
    val nsUrl = NSURL.URLWithString(url) ?: return
    UIApplication.sharedApplication.openURL(
        nsUrl,
        options = emptyMap<Any?, Any?>(),
        completionHandler = null
    )
}

actual fun getPlatformDefaultNavApp(): NavigationPreference = NavigationPreference.APPLE_MAPS
