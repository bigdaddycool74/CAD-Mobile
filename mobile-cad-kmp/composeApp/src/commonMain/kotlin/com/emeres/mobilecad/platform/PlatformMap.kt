package com.emeres.mobilecad.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emeres.mobilecad.model.FleetUnitMarker
import com.emeres.mobilecad.model.HospitalFacility
import com.emeres.mobilecad.model.NavigationPreference
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.model.RouteStepInfo
import com.emeres.mobilecad.model.SosAlert
import com.emeres.mobilecad.model.TacticalLayerConfig
import com.emeres.mobilecad.ui.UnitAgency
import com.emeres.mobilecad.ui.resolveUnitAgency

@Composable
expect fun PlatformMapView(
    incidents: List<ResponseIncident>,
    activeSosAlerts: List<SosAlert> = emptyList(),
    fleetUnits: List<FleetUnitMarker> = emptyList(),
    layerConfig: TacticalLayerConfig = TacticalLayerConfig(),
    unitId: String,
    unitAgency: UnitAgency = resolveUnitAgency(unitId),
    unitLat: Double,
    unitLng: Double,
    unitBearingDegrees: Float = 0f,
    zoomLevel: Int,
    centerTrigger: Int,
    focusSosTrigger: Int = 0,
    focusSosTarget: SosAlert? = null,
    nightMode: Boolean,
    showPolygons: Boolean,
    bestRouteActive: Boolean,
    routeWaypoints: List<Pair<Double, Double>>,
    is3dCameraEnabled: Boolean = false,
    chaseCameraActive: Boolean = false,
    isOverviewMode: Boolean = false,
    routeOverviewTrigger: Int = 0,
    rerouteTrigger: Int = 0,
    onIncidentPinSelected: (ResponseIncident) -> Unit,
    onSosBeaconSelected: (SosAlert) -> Unit = {},
    onFleetUnitSelected: (FleetUnitMarker) -> Unit = {},
    onHospitalSelected: (HospitalFacility) -> Unit = {},
    onOffscreenSosChanged: (List<SosAlert>) -> Unit = {},
    onRouteCalculated: (
        steps: List<RouteStepInfo>,
        totalDistanceMeters: Double,
        totalDurationSeconds: Double,
        routePolyline: List<Pair<Double, Double>>
    ) -> Unit,
    modifier: Modifier = Modifier
)

expect fun openExternalNavigation(url: String)

expect fun getPlatformDefaultNavApp(): NavigationPreference

fun resolveNavigationApp(pref: NavigationPreference): NavigationPreference =
    if (pref == NavigationPreference.PLATFORM_DEFAULT) getPlatformDefaultNavApp() else pref
