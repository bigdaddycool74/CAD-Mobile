package com.emeres.mobilecad.platform

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.emeres.mobilecad.model.NavigationPreference
import com.emeres.mobilecad.model.ResponseIncident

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
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text("Android MapView / MapLibre Host")
    }
}

actual fun openExternalNavigation(url: String) {
    // Invoked with Android Context via Intent.ACTION_VIEW in Android host
}

actual fun getPlatformDefaultNavApp(): NavigationPreference = NavigationPreference.GOOGLE_MAPS
