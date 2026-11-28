package com.emeres.mobilecad.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import com.emeres.mobilecad.model.NavigationPreference
import com.emeres.mobilecad.model.ResponseIncident
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.Foundation.NSURL
import platform.MapKit.MKCoordinateRegionMakeWithDistance
import platform.MapKit.MKMapView
import platform.MapKit.MKPointAnnotation
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun PlatformMapView(
    incidents: List<ResponseIncident>,
    unitLat: Double,
    unitLng: Double,
    zoomLevel: Int,
    centerTrigger: Int,
    nightMode: Boolean,
    showPolygons: Boolean,
    bestRouteActive: Boolean,
    routeWaypoints: List<Pair<Double, Double>>,
    modifier: Modifier
) {
    UIKitView(
        modifier = modifier,
        factory = {
            MKMapView().apply {
                showsUserLocation = true
                showsCompass = true
                showsScale = true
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
            }
        },
        update = { mapView ->
            mapView.overrideUserInterfaceStyle = if (nightMode) {
                UIUserInterfaceStyle.UIUserInterfaceStyleDark
            } else {
                UIUserInterfaceStyle.UIUserInterfaceStyleLight
            }
            mapView.removeAnnotations(mapView.annotations)

            // Unit AVL marker
            val unitPin = MKPointAnnotation().apply {
                setCoordinate(CLLocationCoordinate2DMake(unitLat, unitLng))
                setTitle("Responder Unit (AVL)")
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
    UIApplication.sharedApplication.openURL(nsUrl)
}

actual fun getPlatformDefaultNavApp(): NavigationPreference = NavigationPreference.APPLE_MAPS
