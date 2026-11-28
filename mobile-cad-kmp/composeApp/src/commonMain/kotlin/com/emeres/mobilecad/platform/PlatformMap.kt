package com.emeres.mobilecad.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emeres.mobilecad.model.NavigationPreference
import com.emeres.mobilecad.model.ResponseIncident

@Composable
expect fun PlatformMapView(
    incidents: List<ResponseIncident>,
    unitLat: Double,
    unitLng: Double,
    zoomLevel: Int,
    centerTrigger: Int,
    nightMode: Boolean,
    showPolygons: Boolean,
    bestRouteActive: Boolean,
    routeWaypoints: List<Pair<Double, Double>>,
    modifier: Modifier = Modifier
)

expect fun openExternalNavigation(url: String)

expect fun getPlatformDefaultNavApp(): NavigationPreference

fun resolveNavigationApp(pref: NavigationPreference): NavigationPreference =
    if (pref == NavigationPreference.PLATFORM_DEFAULT) getPlatformDefaultNavApp() else pref
