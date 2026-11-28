package com.emeres.mobilecad.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import com.emeres.mobilecad.model.NavigationPreference
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.model.RouteStepInfo
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.Foundation.NSURL
import platform.MapKit.*
import platform.UIKit.UIApplication
import platform.UIKit.UIColor
import platform.UIKit.UIEdgeInsetsMake
import platform.UIKit.UIUserInterfaceStyle
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun PlatformMapView(
    incidents: List<ResponseIncident>,
    unitId: String,
    unitLat: Double,
    unitLng: Double,
    zoomLevel: Int,
    centerTrigger: Int,
    nightMode: Boolean,
    showPolygons: Boolean,
    bestRouteActive: Boolean,
    routeWaypoints: List<Pair<Double, Double>>,
    onIncidentPinSelected: (ResponseIncident) -> Unit,
    onRouteCalculated: (steps: List<RouteStepInfo>, totalDistanceMeters: Double, totalDurationSeconds: Double) -> Unit,
    modifier: Modifier
) {
    var mapViewRef by remember { mutableStateOf<MKMapView?>(null) }
    var activePolyline by remember { mutableStateOf<MKPolyline?>(null) }

    val delegate = remember(incidents) {
        object : NSObject(), MKMapViewDelegateProtocol {
            override fun mapView(mapView: MKMapView, didSelectAnnotationView: MKAnnotationView) {
                val title = didSelectAnnotationView.annotation?.title ?: return
                val match = incidents.firstOrNull { title.contains(it.sequenceNumber) }
                if (match != null) {
                    onIncidentPinSelected(match)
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

    // Calculate real Apple MapKit street route & turn-by-turn steps when bestRouteActive is true
    LaunchedEffect(bestRouteActive, routeWaypoints) {
        val mv = mapViewRef ?: return@LaunchedEffect
        val prev = activePolyline
        if (prev != null) {
            mv.removeOverlay(prev)
        }
        activePolyline = null

        if (bestRouteActive && routeWaypoints.size >= 2) {
            val start = routeWaypoints.first()
            val end = routeWaypoints.last()
            val request = MKDirectionsRequest().apply {
                source = MKMapItem(placemark = MKPlacemark(coordinate = CLLocationCoordinate2DMake(start.first, start.second)))
                destination = MKMapItem(placemark = MKPlacemark(coordinate = CLLocationCoordinate2DMake(end.first, end.second)))
                transportType = MKDirectionsTransportTypeAutomobile
            }
            MKDirections(request = request).calculateDirectionsWithCompletionHandler { response, _ ->
                dispatch_async(dispatch_get_main_queue()) {
                    val route = response?.routes?.firstOrNull() as? MKRoute
                    if (route != null) {
                        val poly = route.polyline
                        activePolyline = poly
                        mv.addOverlay(poly)
                        mv.setVisibleMapRect(
                            poly.boundingMapRect,
                            edgePadding = UIEdgeInsetsMake(130.0, 40.0, 230.0, 40.0),
                            animated = true
                        )
                        val parsedSteps = route.steps.mapNotNull { raw ->
                            val step = raw as? MKRouteStep
                            val instr = step?.instructions?.trim().orEmpty()
                            if (instr.isNotEmpty()) {
                                RouteStepInfo(instruction = instr, distanceMeters = step?.distance ?: 0.0)
                            } else null
                        }
                        onRouteCalculated(parsedSteps, route.distance, route.expectedTravelTime)
                    } else {
                        onRouteCalculated(
                            listOf(RouteStepInfo("Proceed toward destination", 500.0)),
                            500.0,
                            120.0
                        )
                    }
                }
            }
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
            val currentAnnotations = mapView.annotations.filterIsInstance<MKPointAnnotation>()
            mapView.removeAnnotations(currentAnnotations)

            // Unit AVL marker with actual unitId (e.g., "AMB1")
            val unitPin = MKPointAnnotation().apply {
                setCoordinate(CLLocationCoordinate2DMake(unitLat, unitLng))
                setTitle(unitId)
            }
            mapView.addAnnotation(unitPin)

            // Incident pins
            incidents.forEach { inc ->
                val pin = MKPointAnnotation().apply {
                    setCoordinate(CLLocationCoordinate2DMake(inc.lat, inc.lng))
                    setTitle("P${inc.priority} • ${inc.sequenceNumber}")
                    setSubtitle("${inc.responseType} — ${inc.address}")
                }
                mapView.addAnnotation(pin)
            }

            if (centerTrigger > 0) {
                val region = MKCoordinateRegionMakeWithDistance(
                    CLLocationCoordinate2DMake(unitLat, unitLng),
                    4500.0,
                    4500.0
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
