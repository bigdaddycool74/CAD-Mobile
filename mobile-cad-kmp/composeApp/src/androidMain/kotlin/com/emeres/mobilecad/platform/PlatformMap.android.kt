package com.emeres.mobilecad.platform

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.emeres.mobilecad.model.FleetUnitMarker
import com.emeres.mobilecad.model.HospitalFacility
import com.emeres.mobilecad.model.NavigationPreference
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.model.RouteStepInfo
import com.emeres.mobilecad.model.SosAlert
import com.emeres.mobilecad.model.TacticalLayerConfig
import com.emeres.mobilecad.ui.UnitAgency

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
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text("Android MapView / MapLibre Host")
    }
}

actual fun openExternalNavigation(url: String) {
    // Invoked with Android Context via Intent.ACTION_VIEW in Android host
}

actual fun getPlatformDefaultNavApp(): NavigationPreference = NavigationPreference.GOOGLE_MAPS
