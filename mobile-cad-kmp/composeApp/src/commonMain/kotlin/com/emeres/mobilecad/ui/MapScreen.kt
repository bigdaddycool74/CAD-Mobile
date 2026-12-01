package com.emeres.mobilecad.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RoundaboutRight
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Straight
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.TurnSlightLeft
import androidx.compose.material.icons.rounded.TurnSlightRight
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.i18n.CadDictionary
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.i18n.localizeIncidentStatus
import com.emeres.mobilecad.model.DroppedMapPin
import com.emeres.mobilecad.model.FleetUnitMarker
import com.emeres.mobilecad.model.HospitalFacility
import com.emeres.mobilecad.model.NavigationPreference
import com.emeres.mobilecad.model.ResourceStatus
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.model.RouteStepInfo
import com.emeres.mobilecad.model.SosAlert
import com.emeres.mobilecad.model.TacticalLayerConfig
import com.emeres.mobilecad.model.TurnDirection
import com.emeres.mobilecad.model.VoiceGuidanceMode
import com.emeres.mobilecad.platform.PlatformLocationService
import com.emeres.mobilecad.platform.PlatformMapView
import com.emeres.mobilecad.platform.PlatformVoiceGuidance
import com.emeres.mobilecad.platform.openExternalNavigation
import com.emeres.mobilecad.platform.resolveNavigationApp
import com.emeres.mobilecad.theme.CadPriorityBadge
import com.emeres.mobilecad.theme.LocalCadPalette
import com.emeres.mobilecad.theme.formatDisplayAddress
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private fun formatMapElapsed(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    val mStr = if (mins < 10) "0$mins" else "$mins"
    val sStr = if (secs < 10) "0$secs" else "$secs"
    return "$mStr:$sStr"
}

private fun formatDistance(meters: Double): String {
    return if (meters >= 1000.0) {
        val km = (meters / 100.0).roundToInt() / 10.0
        "$km km"
    } else {
        "${meters.roundToInt()} m"
    }
}

private fun bearingDegrees(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
    val phi1 = lat1 * PI / 180.0
    val phi2 = lat2 * PI / 180.0
    val dLambda = (lng2 - lng1) * PI / 180.0
    val y = sin(dLambda) * cos(phi2)
    val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
    val deg = (atan2(y, x) * 180.0 / PI + 360.0) % 360.0
    return deg.toFloat()
}

private fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val dLat = (lat2 - lat1) * PI / 180.0
    val dLng = (lng2 - lng1) * PI / 180.0
    val rLat1 = lat1 * PI / 180.0
    val rLat2 = lat2 * PI / 180.0
    val a = sin(dLat / 2.0) * sin(dLat / 2.0) + cos(rLat1) * cos(rLat2) * sin(dLng / 2.0) * sin(dLng / 2.0)
    return 6371000.0 * 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
}

private fun pointToSegmentMeters(
    lat: Double,
    lng: Double,
    a: Pair<Double, Double>,
    b: Pair<Double, Double>
): Double {
    val refLatRad = ((a.first + b.first) * 0.5) * PI / 180.0
    val metersPerDegLat = 111132.92
    val metersPerDegLng = (111412.84 * cos(refLatRad)).coerceAtLeast(1.0)
    val ax = 0.0
    val ay = 0.0
    val bx = (b.second - a.second) * metersPerDegLng
    val by = (b.first - a.first) * metersPerDegLat
    val px = (lng - a.second) * metersPerDegLng
    val py = (lat - a.first) * metersPerDegLat
    val abLenSq = bx * bx + by * by
    val t = if (abLenSq <= 1e-6) 0.0 else (((px - ax) * bx + (py - ay) * by) / abLenSq).coerceIn(0.0, 1.0)
    val projLat = a.first + t * (b.first - a.first)
    val projLng = a.second + t * (b.second - a.second)
    return haversineMeters(lat, lng, projLat, projLng)
}

private fun minDistanceToPolylineMeters(lat: Double, lng: Double, poly: List<Pair<Double, Double>>): Double {
    if (poly.isEmpty()) return 0.0
    if (poly.size == 1) return haversineMeters(lat, lng, poly[0].first, poly[0].second)
    var minDist = Double.MAX_VALUE
    for (i in 0 until poly.size - 1) {
        val d = pointToSegmentMeters(lat, lng, poly[i], poly[i + 1])
        if (d < minDist) minDist = d
    }
    return minDist
}

private fun turnDirectionIcon(dir: TurnDirection): ImageVector = when (dir) {
    TurnDirection.LEFT -> Icons.Rounded.TurnLeft
    TurnDirection.RIGHT -> Icons.Rounded.TurnRight
    TurnDirection.SLIGHT_LEFT -> Icons.Rounded.TurnSlightLeft
    TurnDirection.SLIGHT_RIGHT -> Icons.Rounded.TurnSlightRight
    TurnDirection.U_TURN -> Icons.Rounded.UTurnLeft
    TurnDirection.ROUNDABOUT -> Icons.Rounded.RoundaboutRight
    TurnDirection.MERGE -> Icons.Rounded.Merge
    TurnDirection.ARRIVE -> Icons.Rounded.CheckCircle
    TurnDirection.STRAIGHT -> Icons.Rounded.Straight
}

private fun localizeManeuverInstruction(raw: String, isFrench: Boolean): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return trimmed

    val enToFrPrefixes = listOf(
        "At the roundabout, turn slight left onto " to "Au rond-point, tournez légèrement à gauche sur ",
        "At the roundabout, turn slight right onto " to "Au rond-point, tournez légèrement à droite sur ",
        "At the roundabout, turn left onto " to "Au rond-point, tournez à gauche sur ",
        "At the roundabout, turn right onto " to "Au rond-point, tournez à droite sur ",
        "At the roundabout, turn left toward " to "Au rond-point, tournez à gauche vers ",
        "At the roundabout, turn right toward " to "Au rond-point, tournez à droite vers ",
        "At the roundabout, turn left" to "Au rond-point, tournez à gauche",
        "At the roundabout, turn right" to "Au rond-point, tournez à droite",
        "At the roundabout, take the 1st exit onto " to "Au rond-point, prenez la 1re sortie sur ",
        "At the roundabout, take the 2nd exit onto " to "Au rond-point, prenez la 2e sortie sur ",
        "At the roundabout, take the 3rd exit onto " to "Au rond-point, prenez la 3e sortie sur ",
        "At the roundabout, take the 1st exit" to "Au rond-point, prenez la 1re sortie",
        "At the roundabout, take the 2nd exit" to "Au rond-point, prenez la 2e sortie",
        "At the roundabout, take the 3rd exit" to "Au rond-point, prenez la 3e sortie",
        "At the roundabout, exit onto " to "Au rond-point, sortez sur ",
        "At the roundabout, exit toward " to "Au rond-point, sortez vers ",
        "At the roundabout" to "Au rond-point",
        "At the traffic light, turn left onto " to "Aux feux, tournez à gauche sur ",
        "At the traffic light, turn right onto " to "Aux feux, tournez à droite sur ",
        "At the traffic light, turn left" to "Aux feux, tournez à gauche",
        "At the traffic light, turn right" to "Aux feux, tournez à droite",
        "At the stop sign, turn left onto " to "À l'arrêt, tournez à gauche sur ",
        "At the stop sign, turn right onto " to "À l'arrêt, tournez à droite sur ",
        "At the stop sign, turn left" to "À l'arrêt, tournez à gauche",
        "At the stop sign, turn right" to "À l'arrêt, tournez à droite",
        "Turn slight left onto " to "Tournez légèrement à gauche sur ",
        "Turn slight right onto " to "Tournez légèrement à droite sur ",
        "Turn slight left toward " to "Tournez légèrement à gauche vers ",
        "Turn slight right toward " to "Tournez légèrement à droite vers ",
        "Turn sharp left onto " to "Tournez fortement à gauche sur ",
        "Turn sharp right onto " to "Tournez fortement à droite sur ",
        "Turn left onto " to "Tournez à gauche sur ",
        "Turn right onto " to "Tournez à droite sur ",
        "Turn left toward " to "Tournez à gauche vers ",
        "Turn right toward " to "Tournez à droite vers ",
        "Turn left at " to "Tournez à gauche à ",
        "Turn right at " to "Tournez à droite à ",
        "Turn left" to "Tournez à gauche",
        "Turn right" to "Tournez à droite",
        "Keep left toward " to "Restez à gauche vers ",
        "Keep right toward " to "Restez à droite vers ",
        "Keep left onto " to "Restez à gauche sur ",
        "Keep right onto " to "Restez à droite sur ",
        "Keep left at the fork" to "Restez à gauche à la bifurcation",
        "Keep right at the fork" to "Restez à droite à la bifurcation",
        "Keep left" to "Restez à gauche",
        "Keep right" to "Restez à droite",
        "Continue onto " to "Continuez sur ",
        "Continue on " to "Continuez sur ",
        "Continue toward " to "Continuez vers ",
        "Continue straight onto " to "Continuez tout droit sur ",
        "Continue straight" to "Continuez tout droit",
        "Merge onto " to "Engagez-vous sur ",
        "Merge toward " to "Engagez-vous vers ",
        "Take the exit toward " to "Prenez la sortie vers ",
        "Take the exit onto " to "Prenez la sortie sur ",
        "Take exit " to "Prenez la sortie ",
        "Take the ramp onto " to "Prenez la bretelle vers ",
        "Take the ramp toward " to "Prenez la bretelle vers ",
        "Make a U-turn onto " to "Faites demi-tour sur ",
        "Make a U-turn at " to "Faites demi-tour à ",
        "Make a U-turn" to "Faites demi-tour",
        "Head north on " to "Dirigez-vous vers le nord sur ",
        "Head south on " to "Dirigez-vous vers le sud sur ",
        "Head east on " to "Dirigez-vous vers l'est sur ",
        "Head west on " to "Dirigez-vous vers l'ouest sur ",
        "Head northeast on " to "Dirigez-vous vers le nord-est sur ",
        "Head northwest on " to "Dirigez-vous vers le nord-ouest sur ",
        "Head southeast on " to "Dirigez-vous vers le sud-est sur ",
        "Head southwest on " to "Dirigez-vous vers le sud-ouest sur ",
        "Proceed to " to "Dirigez-vous vers ",
        "Enter the roundabout and take the 1st exit onto " to "Entrez dans le rond-point et prenez la 1re sortie sur ",
        "Enter the roundabout and take the 2nd exit onto " to "Entrez dans le rond-point et prenez la 2e sortie sur ",
        "Enter the roundabout and take the 3rd exit onto " to "Entrez dans le rond-point et prenez la 3e sortie sur ",
        "Enter the roundabout" to "Entrez dans le rond-point",
        "Arrive at " to "Arrivée à ",
        "The destination is on your left" to "La destination se trouve à votre gauche",
        "The destination is on your right" to "La destination se trouve à votre droite",
        "The destination is straight ahead" to "La destination se trouve droit devant",
        "The destination is ahead" to "La destination se trouve devant vous",
        "Your destination is on the left" to "Votre destination est à gauche",
        "Your destination is on the right" to "Votre destination est à droite",
        "Your destination is ahead" to "Votre destination est devant vous",
        "You have arrived at your destination" to "Vous êtes arrivé à destination",
        "You have arrived" to "Vous êtes arrivé",
        "Bear left onto " to "Serrez à gauche sur ",
        "Bear right onto " to "Serrez à droite sur ",
        "Bear left toward " to "Serrez à gauche vers ",
        "Bear right toward " to "Serrez à droite vers ",
        "Bear left" to "Serrez à gauche",
        "Bear right" to "Serrez à droite",
        "Turn around when possible" to "Faites demi-tour dès que possible",
        "Turn around" to "Faites demi-tour"
    )

    val frToEnPrefixes = listOf(
        "Au rond-point, tournez légèrement à gauche sur " to "At the roundabout, turn slight left onto ",
        "Au rond-point, tournez légèrement à droite sur " to "At the roundabout, turn slight right onto ",
        "Au rond-point, tournez à gauche sur " to "At the roundabout, turn left onto ",
        "Au rond-point, tournez à droite sur " to "At the roundabout, turn right onto ",
        "Au rond-point, tournez à gauche vers " to "At the roundabout, turn left toward ",
        "Au rond-point, tournez à droite vers " to "At the roundabout, turn right toward ",
        "Au rond-point, tournez à gauche" to "At the roundabout, turn left",
        "Au rond-point, tournez à droite" to "At the roundabout, turn right",
        "Au rond-point, prenez la 1re sortie sur " to "At the roundabout, take the 1st exit onto ",
        "Au rond-point, prenez la 2e sortie sur " to "At the roundabout, take the 2nd exit onto ",
        "Au rond-point, prenez la 3e sortie sur " to "At the roundabout, take the 3rd exit onto ",
        "Au rond-point, prenez la 1re sortie" to "At the roundabout, take the 1st exit",
        "Au rond-point, prenez la 2e sortie" to "At the roundabout, take the 2nd exit",
        "Au rond-point, prenez la 3e sortie" to "At the roundabout, take the 3rd exit",
        "Au rond-point, sortez sur " to "At the roundabout, exit onto ",
        "Au rond-point, sortez vers " to "At the roundabout, exit toward ",
        "Au rond-point" to "At the roundabout",
        "Aux feux, tournez à gauche sur " to "At the traffic light, turn left onto ",
        "Aux feux, tournez à droite sur " to "At the traffic light, turn right onto ",
        "Aux feux, tournez à gauche" to "At the traffic light, turn left",
        "Aux feux, tournez à droite" to "At the traffic light, turn right",
        "À l'arrêt, tournez à gauche sur " to "At the stop sign, turn left onto ",
        "À l'arrêt, tournez à droite sur " to "At the stop sign, turn right onto ",
        "À l'arrêt, tournez à gauche" to "At the stop sign, turn left",
        "À l'arrêt, tournez à droite" to "At the stop sign, turn right",
        "Tournez légèrement à gauche sur " to "Turn slight left onto ",
        "Tournez légèrement à droite sur " to "Turn slight right onto ",
        "Tournez légèrement à gauche vers " to "Turn slight left toward ",
        "Tournez légèrement à droite vers " to "Turn slight right toward ",
        "Tournez fortement à gauche sur " to "Turn sharp left onto ",
        "Tournez fortement à droite sur " to "Turn sharp right onto ",
        "Tournez à gauche sur " to "Turn left onto ",
        "Tournez à droite sur " to "Turn right onto ",
        "Tournez à gauche vers " to "Turn left toward ",
        "Tournez à droite vers " to "Turn right toward ",
        "Tournez à gauche à " to "Turn left at ",
        "Tournez à droite à " to "Turn right at ",
        "Tournez à gauche" to "Turn left",
        "Tournez à droite" to "Turn right",
        "Restez à gauche vers " to "Keep left toward ",
        "Restez à droite vers " to "Keep right toward ",
        "Restez à gauche sur " to "Keep left onto ",
        "Restez à droite sur " to "Keep right onto ",
        "Restez à gauche à la bifurcation" to "Keep left at the fork",
        "Restez à droite à la bifurcation" to "Keep right at the fork",
        "Restez à gauche" to "Keep left",
        "Restez à droite" to "Keep right",
        "Continuez sur " to "Continue on ",
        "Continuez vers " to "Continue toward ",
        "Continuez tout droit sur " to "Continue straight onto ",
        "Continuez tout droit" to "Continue straight",
        "Engagez-vous sur " to "Merge onto ",
        "Engagez-vous vers " to "Merge toward ",
        "Prenez la sortie vers " to "Take the exit toward ",
        "Prenez la sortie sur " to "Take the exit onto ",
        "Prenez la sortie " to "Take exit ",
        "Prenez la bretelle vers " to "Take the ramp toward ",
        "Prenez la bretelle sur " to "Take the ramp onto ",
        "Faites demi-tour sur " to "Make a U-turn onto ",
        "Faites demi-tour à " to "Make a U-turn at ",
        "Faites demi-tour dès que possible" to "Turn around when possible",
        "Faites demi-tour" to "Make a U-turn",
        "Dirigez-vous vers le nord sur " to "Head north on ",
        "Dirigez-vous vers le sud sur " to "Head south on ",
        "Dirigez-vous vers l'est sur " to "Head east on ",
        "Dirigez-vous vers l'ouest sur " to "Head west on ",
        "Dirigez-vous vers le nord-est sur " to "Head northeast on ",
        "Dirigez-vous vers le nord-ouest sur " to "Head northwest on ",
        "Dirigez-vous vers le sud-est sur " to "Head southeast on ",
        "Dirigez-vous vers le sud-ouest sur " to "Head southwest on ",
        "Dirigez-vous vers " to "Proceed to ",
        "Entrez dans le rond-point et prenez la 1re sortie sur " to "Enter the roundabout and take the 1st exit onto ",
        "Entrez dans le rond-point et prenez la 2e sortie sur " to "Enter the roundabout and take the 2nd exit onto ",
        "Entrez dans le rond-point et prenez la 3e sortie sur " to "Enter the roundabout and take the 3rd exit onto ",
        "Entrez dans le rond-point" to "Enter the roundabout",
        "Arrivée à " to "Arrive at ",
        "La destination se trouve à votre gauche" to "The destination is on your left",
        "La destination se trouve à votre droite" to "The destination is on your right",
        "La destination se trouve droit devant" to "The destination is straight ahead",
        "La destination se trouve devant vous" to "The destination is ahead",
        "Votre destination est à gauche" to "Your destination is on the left",
        "Votre destination est à droite" to "Your destination is on the right",
        "Votre destination est devant vous" to "Your destination is ahead",
        "Vous êtes arrivé à destination" to "You have arrived at your destination",
        "Vous êtes arrivé" to "You have arrived",
        "Serrez à gauche sur " to "Bear left onto ",
        "Serrez à droite sur " to "Bear right onto ",
        "Serrez à gauche vers " to "Bear left toward ",
        "Serrez à droite vers " to "Bear right toward ",
        "Serrez à gauche" to "Bear left",
        "Serrez à droite" to "Bear right"
    )

    var result = trimmed
    if (isFrench) {
        for ((enPrefix, frPrefix) in enToFrPrefixes) {
            if (result.startsWith(enPrefix, ignoreCase = true)) {
                result = frPrefix + result.substring(enPrefix.length)
                break
            }
        }
        return result
            .replace(" toward ", " vers ", ignoreCase = true)
            .replace(" onto ", " sur ", ignoreCase = true)
    } else {
        for ((frPrefix, enPrefix) in frToEnPrefixes) {
            if (result.startsWith(frPrefix, ignoreCase = true)) {
                result = enPrefix + result.substring(frPrefix.length)
                break
            }
        }
        return result
            .replace(" vers ", " toward ", ignoreCase = true)
            .replace(" sur ", " onto ", ignoreCase = true)
    }
}

@Composable
fun MapScreen(
    strings: CadStrings,
    language: AppLanguage = AppLanguage.EN,
    incidents: List<ResponseIncident>,
    navigationPreference: NavigationPreference,
    unitId: String,
    unitAgency: UnitAgency = resolveUnitAgency(unitId),
    unitLat: Double,
    unitLng: Double,
    unitHeadingDegrees: Float = 0f,
    voiceGuidanceMode: VoiceGuidanceMode = VoiceGuidanceMode.AUTO_DEVICE,
    voiceMuted: Boolean = false,
    showGpsTelemetry: Boolean = false,
    accuracyMeters: Float,
    altitudeMeters: Double,
    elapsedTickerSeconds: Int,
    showPolygons: Boolean,
    bestRouteActive: Boolean,
    simulatorModeEnabled: Boolean = false,
    routeWaypoints: List<Pair<Double, Double>>,
    activeRouteTitle: String? = null,
    activeRouteAddress: String? = null,
    droppedMapPin: DroppedMapPin? = null,
    activeSosAlerts: List<SosAlert> = emptyList(),
    fleetUnits: List<FleetUnitMarker> = emptyList(),
    layerConfig: TacticalLayerConfig = TacticalLayerConfig.defaultForDiscipline(unitAgency.name),
    onUpdateLayerConfig: ((TacticalLayerConfig) -> TacticalLayerConfig) -> Unit = {},
    onMessageFleetUnit: (FleetUnitMarker) -> Unit = {},
    onRouteToFleetUnit: (FleetUnitMarker) -> Unit = {},
    onRouteToHospital: (HospitalFacility) -> Unit = {},
    onSosBeaconSelected: (SosAlert) -> Unit = {},
    onDismissDroppedPin: () -> Unit = {},
    onNavigateToDroppedPin: (DroppedMapPin) -> Unit = {},
    onTogglePolygons: () -> Unit,
    onToggleVoiceMute: () -> Unit = {},
    onLocateSelf: () -> Unit = {},
    onStartBestRouteFor: (ResponseIncident) -> Unit,
    onStopRoute: () -> Unit,
    onRecalculateRoute: () -> Unit,
    onTriggerSosTest: () -> Unit,
    onShowToast: (String) -> Unit,
    onAssignIncident: (String) -> Unit,
    onOpenDetails: (ResponseIncident) -> Unit,
    onOpenNotes: (ResponseIncident) -> Unit,
    onOpenUnits: (ResponseIncident) -> Unit
) {
    val palette = LocalCadPalette.current
    var zoomLevel by remember { mutableStateOf(13) }
    var centerTrigger by remember { mutableStateOf(0) }
    var focusSosTrigger by remember { mutableStateOf(0) }
    var focusSosTarget by remember { mutableStateOf<SosAlert?>(null) }
    var offscreenSosAlerts by remember { mutableStateOf<List<SosAlert>>(emptyList()) }
    var showLayersPopover by remember { mutableStateOf(false) }
    var is3dCameraEnabled by remember { mutableStateOf(false) }
    var inspectedFleetUnit by remember { mutableStateOf<FleetUnitMarker?>(null) }
    var inspectedHospital by remember { mutableStateOf<HospitalFacility?>(null) }
    var inspectedPin by remember { mutableStateOf<ResponseIncident?>(null) }
    val selectedPin = inspectedPin ?: incidents.firstOrNull { it.isActive } ?: incidents.firstOrNull()
    var pinContextMenuTarget by remember { mutableStateOf<ResponseIncident?>(null) }
    var showNavChooser by remember { mutableStateOf(false) }
    var sheetExpanded by remember { mutableStateOf(false) }

    // In-app Turn-by-Turn & Simulate Drive state
    var routeSteps by remember { mutableStateOf<List<RouteStepInfo>>(emptyList()) }
    var actualRoutePolyline by remember { mutableStateOf<List<Pair<Double, Double>>>(emptyList()) }
    var currentStepIndex by remember { mutableStateOf(0) }
    var totalDistanceMeters by remember { mutableStateOf(0.0) }
    var totalDurationSeconds by remember { mutableStateOf(0.0) }
    var simulateDriveActive by remember { mutableStateOf(false) }
    var simSpeedMultiplier by remember { mutableStateOf(1) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var isOverviewMode by remember { mutableStateOf(false) }
    var rerouteTrigger by remember { mutableStateOf(0) }
    var simLat by remember { mutableStateOf<Double?>(null) }
    var simLng by remember { mutableStateOf<Double?>(null) }
    var unitBearingDegrees by remember { mutableStateOf(0f) }
    var simProgress by remember { mutableStateOf(0f) }
    var simStepRemainingMeters by remember { mutableStateOf<Double?>(null) }
    var arrivedAtIncident by remember { mutableStateOf(false) }
    var routeGeneration by remember { mutableStateOf(0) }
    var isRecalculating by remember { mutableStateOf(false) }
    var consecutiveOffRouteTicks by remember { mutableStateOf(0) }
    var lastRerouteElapsedSec by remember { mutableStateOf(-999) }
    var liveStepRemainingMeters by remember { mutableStateOf<Double?>(null) }
    var closestDistToCurrentEndMeters by remember { mutableStateOf(Double.MAX_VALUE) }
    var routeAnchorLat by remember { mutableStateOf<Double?>(null) }
    var routeAnchorLng by remember { mutableStateOf<Double?>(null) }
    val spokenKeys = remember { mutableSetOf<String>() }

    fun resolveStepEndCoordinate(
        steps: List<RouteStepInfo>,
        stepIndex: Int,
        polyline: List<Pair<Double, Double>>
    ): Pair<Double, Double>? =
        steps.getOrNull(stepIndex)?.endCoordinate
            ?: steps.getOrNull(stepIndex + 1)?.polylinePoints?.firstOrNull()
            ?: polyline.lastOrNull()

    androidx.compose.runtime.LaunchedEffect(simulatorModeEnabled) {
        if (!simulatorModeEnabled) {
            simulateDriveActive = false
        }
    }

    androidx.compose.runtime.LaunchedEffect(bestRouteActive) {
        PlatformLocationService.setKeepScreenAwake(bestRouteActive)
        is3dCameraEnabled = bestRouteActive
    }

    androidx.compose.runtime.LaunchedEffect(bestRouteActive, routeWaypoints) {
        routeSteps = emptyList()
        actualRoutePolyline = emptyList()
        currentStepIndex = 0
        simulateDriveActive = false
        isOverviewMode = false
        rerouteTrigger = 0
        simLat = null
        simLng = null
        simProgress = 0f
        simStepRemainingMeters = null
        liveStepRemainingMeters = null
        arrivedAtIncident = false
        isRecalculating = false
        consecutiveOffRouteTicks = 0
        closestDistToCurrentEndMeters = Double.MAX_VALUE
        routeAnchorLat = unitLat
        routeAnchorLng = unitLng
        routeGeneration++
        spokenKeys.clear()
        if (!bestRouteActive) {
            totalDistanceMeters = 0.0
            totalDurationSeconds = 0.0
            unitBearingDegrees = 0f
            lastRerouteElapsedSec = -999
        } else if (routeWaypoints.size >= 2) {
            unitBearingDegrees = computeBearingDegrees(
                routeWaypoints[0].first,
                routeWaypoints[0].second,
                routeWaypoints[1].first,
                routeWaypoints[1].second
            )
        }
    }

    // Smooth 30fps (33ms) polyline interpolation tracking each step's actual endCoordinate intersection
    androidx.compose.runtime.LaunchedEffect(simulateDriveActive, bestRouteActive, actualRoutePolyline, routeWaypoints) {
        if (!simulateDriveActive || !bestRouteActive) return@LaunchedEffect
        val sourcePts = if (actualRoutePolyline.size >= 2) actualRoutePolyline else routeWaypoints
        if (sourcePts.size < 2) return@LaunchedEffect

        arrivedAtIncident = false
        val cumDist = DoubleArray(sourcePts.size)
        for (i in 1 until sourcePts.size) {
            val seg = haversineMeters(
                sourcePts[i - 1].first, sourcePts[i - 1].second,
                sourcePts[i].first, sourcePts[i].second
            )
            cumDist[i] = cumDist[i - 1] + seg
        }
        val totalLen = cumDist.last().coerceAtLeast(1.0)
        var traveled = (simProgress.toDouble() * totalLen).coerceIn(0.0, totalLen)

        var cachedStepsRef: List<RouteStepInfo>? = null
        var stepEndCumDists = DoubleArray(0)

        fun buildStepEndCumDists(steps: List<RouteStepInfo>): DoubleArray {
            if (steps.isEmpty()) return DoubleArray(0)
            val result = DoubleArray(steps.size)
            val rawSum = steps.sumOf { it.distanceMeters }.coerceAtLeast(1.0)
            val fallbackScale = totalLen / rawSum
            var fallbackAcc = 0.0
            var searchStartIdx = 0
            for (sIdx in steps.indices) {
                fallbackAcc += steps[sIdx].distanceMeters * fallbackScale
                val endCoord = resolveStepEndCoordinate(steps, sIdx, sourcePts)
                if (endCoord != null) {
                    var bestIdx = searchStartIdx
                    var bestDist = Double.MAX_VALUE
                    for (pIdx in searchStartIdx until sourcePts.size) {
                        val d = haversineMeters(
                            sourcePts[pIdx].first, sourcePts[pIdx].second,
                            endCoord.first, endCoord.second
                        )
                        if (d < bestDist) {
                            bestDist = d
                            bestIdx = pIdx
                        }
                    }
                    searchStartIdx = bestIdx
                    result[sIdx] = cumDist[bestIdx]
                } else {
                    result[sIdx] = fallbackAcc.coerceAtMost(totalLen)
                }
            }
            result[steps.lastIndex] = totalLen
            return result
        }

        while (simulateDriveActive && traveled < totalLen) {
            val stepMeters = 0.46 * simSpeedMultiplier // ~14 m/s (~50 km/h) * multiplier per 33ms tick
            traveled = min(totalLen, traveled + stepMeters)

            var segIdx = 0
            while (segIdx < cumDist.size - 2 && cumDist[segIdx + 1] < traveled) {
                segIdx++
            }
            val segStart = cumDist[segIdx]
            val segEnd = cumDist[segIdx + 1]
            val segLen = (segEnd - segStart).coerceAtLeast(0.01)
            val t = ((traveled - segStart) / segLen).coerceIn(0.0, 1.0)
            val a = sourcePts[segIdx]
            val b = sourcePts[segIdx + 1]

            val newLat = a.first + (b.first - a.first) * t
            val newLng = a.second + (b.second - a.second) * t
            if (haversineMeters(a.first, a.second, b.first, b.second) > 0.5) {
                unitBearingDegrees = computeBearingDegrees(a.first, a.second, b.first, b.second)
            }
            simLat = newLat
            simLng = newLng

            val progress = (traveled / totalLen).toFloat().coerceIn(0f, 1f)
            simProgress = progress

            // Track progress against currentStep.endCoordinate and only advance within 25m or after passing its route vertex
            val steps = routeSteps
            if (steps.isNotEmpty()) {
                if (cachedStepsRef !== steps) {
                    cachedStepsRef = steps
                    stepEndCumDists = buildStepEndCumDists(steps)
                }
                var activeIdx = currentStepIndex.coerceIn(0, steps.lastIndex)
                while (activeIdx < steps.lastIndex) {
                    val endCoord = resolveStepEndCoordinate(steps, activeIdx, sourcePts)
                    val directDist = endCoord?.let { haversineMeters(newLat, newLng, it.first, it.second) }
                    val passedEndVertex = activeIdx < stepEndCumDists.size && traveled >= stepEndCumDists[activeIdx]
                    if ((directDist != null && directDist <= 25.0) || passedEndVertex) {
                        activeIdx++
                    } else {
                        break
                    }
                }
                if (activeIdx != currentStepIndex) {
                    currentStepIndex = activeIdx
                }
                val activeEndCoord = resolveStepEndCoordinate(steps, activeIdx, sourcePts)
                val remToEnd = activeEndCoord?.let {
                    haversineMeters(newLat, newLng, it.first, it.second)
                } ?: ((stepEndCumDists.getOrNull(activeIdx) ?: totalLen) - traveled).coerceAtLeast(0.0)
                simStepRemainingMeters = remToEnd
            }
            kotlinx.coroutines.delay(33L)
        }
        if (simulateDriveActive && traveled >= totalLen) {
            arrivedAtIncident = true
            simulateDriveActive = false
            simProgress = 1f
            simStepRemainingMeters = 0.0
        }
    }

    val effectiveUnitLat = simLat ?: unitLat
    val effectiveUnitLng = simLng ?: unitLng
    val effectiveUnitBearing = if (simulateDriveActive || simProgress > 0f) unitBearingDegrees else unitHeadingDegrees

    val isFrenchUi = language == AppLanguage.FR
    val effectiveVoiceMode = when {
        voiceGuidanceMode == VoiceGuidanceMode.OFF -> VoiceGuidanceMode.OFF
        voiceGuidanceMode == VoiceGuidanceMode.AUTO_DEVICE ->
            if (isFrenchUi) VoiceGuidanceMode.FRENCH else VoiceGuidanceMode.ENGLISH
        else -> voiceGuidanceMode
    }
    val isFrenchVoice = effectiveVoiceMode == VoiceGuidanceMode.FRENCH ||
        (effectiveVoiceMode == VoiceGuidanceMode.AUTO_DEVICE && (isFrenchUi || PlatformVoiceGuidance.isFrenchActive(effectiveVoiceMode)))

    androidx.compose.runtime.LaunchedEffect(currentStepIndex, routeGeneration) {
        closestDistToCurrentEndMeters = Double.MAX_VALUE
    }

    // Live GPS: track currentStep.endCoordinate, advance within 25m, and detect missed turns / off-route (>45m x2)
    androidx.compose.runtime.LaunchedEffect(
        bestRouteActive,
        simulateDriveActive,
        isRecalculating,
        unitLat,
        unitLng,
        actualRoutePolyline,
        routeSteps.size,
        currentStepIndex
    ) {
        if (!bestRouteActive || simulateDriveActive || actualRoutePolyline.size < 2 || isRecalculating) {
            if (!simulateDriveActive && !isRecalculating) liveStepRemainingMeters = null
            return@LaunchedEffect
        }
        val anchorLat = routeAnchorLat ?: unitLat.also { routeAnchorLat = it }
        val anchorLng = routeAnchorLng ?: unitLng.also { routeAnchorLng = it }
        val movedFromAnchorMeters = haversineMeters(unitLat, unitLng, anchorLat, anchorLng)

        val maneuverEnd = resolveStepEndCoordinate(routeSteps, currentStepIndex, actualRoutePolyline)
        val distToEnd = maneuverEnd?.let { haversineMeters(unitLat, unitLng, it.first, it.second) }
        liveStepRemainingMeters = distToEnd

        val offRouteDist = minDistanceToPolylineMeters(unitLat, unitLng, actualRoutePolyline)
        val nextStepPoly = routeSteps.getOrNull(currentStepIndex + 1)?.polylinePoints.orEmpty()
        val distToNextStep = if (nextStepPoly.size >= 2) {
            minDistanceToPolylineMeters(unitLat, unitLng, nextStepPoly)
        } else {
            offRouteDist
        }

        if (distToEnd != null) {
            if (distToEnd < closestDistToCurrentEndMeters) {
                closestDistToCurrentEndMeters = distToEnd
            }
            if (distToEnd <= 25.0) {
                if (currentStepIndex < routeSteps.lastIndex) {
                    val nextIdx = currentStepIndex + 1
                    currentStepIndex = nextIdx
                    closestDistToCurrentEndMeters = Double.MAX_VALUE
                    liveStepRemainingMeters = resolveStepEndCoordinate(routeSteps, nextIdx, actualRoutePolyline)
                        ?.let { haversineMeters(unitLat, unitLng, it.first, it.second) }
                } else {
                    arrivedAtIncident = true
                    liveStepRemainingMeters = 0.0
                }
                consecutiveOffRouteTicks = 0
                return@LaunchedEffect
            }
        }

        val passedTurn = distToEnd != null &&
            closestDistToCurrentEndMeters <= 35.0 &&
            distToEnd > closestDistToCurrentEndMeters + 12.0

        if (passedTurn && distToNextStep <= 25.0 && currentStepIndex < routeSteps.lastIndex) {
            // Driver made the turn cleanly between GPS ticks; advance to the next step
            val nextIdx = currentStepIndex + 1
            currentStepIndex = nextIdx
            closestDistToCurrentEndMeters = Double.MAX_VALUE
            liveStepRemainingMeters = resolveStepEndCoordinate(routeSteps, nextIdx, actualRoutePolyline)
                ?.let { haversineMeters(unitLat, unitLng, it.first, it.second) }
            consecutiveOffRouteTicks = 0
            return@LaunchedEffect
        }

        val missedTurnOffRoute = passedTurn && distToNextStep > 25.0
        if (offRouteDist > 45.0) {
            consecutiveOffRouteTicks++
        } else {
            consecutiveOffRouteTicks = 0
        }

        val canRerouteNow = (elapsedTickerSeconds - lastRerouteElapsedSec) >= 8 || lastRerouteElapsedSec < 0
        if (movedFromAnchorMeters > 20.0 && (missedTurnOffRoute || consecutiveOffRouteTicks >= 2) && canRerouteNow) {
            consecutiveOffRouteTicks = 0
            closestDistToCurrentEndMeters = Double.MAX_VALUE
            lastRerouteElapsedSec = elapsedTickerSeconds
            routeAnchorLat = unitLat
            routeAnchorLng = unitLng
            isRecalculating = true
            routeGeneration++
            spokenKeys.clear()
            currentStepIndex = 0
            liveStepRemainingMeters = null
            onShowToast(CadDictionary.get("REROUTING_TOAST"))
            if (!voiceMuted && effectiveVoiceMode != VoiceGuidanceMode.OFF) {
                val recalcPrompt = if (isFrenchVoice) "Recalcul de l'itinéraire" else "Recalculating"
                PlatformVoiceGuidance.speak(recalcPrompt, effectiveVoiceMode)
            }
            rerouteTrigger++
        }
    }

    val activeRemainingMeters = simStepRemainingMeters ?: liveStepRemainingMeters

    // Apple Maps-style distance-bucket voice guidance keyed by "${routeGeneration}:${stepIndex}:${bucket}"
    androidx.compose.runtime.LaunchedEffect(
        bestRouteActive,
        routeGeneration,
        routeSteps.size,
        currentStepIndex,
        activeRemainingMeters,
        arrivedAtIncident,
        effectiveVoiceMode,
        isFrenchVoice,
        voiceMuted,
        isRecalculating,
        simulateDriveActive,
        simSpeedMultiplier
    ) {
        if (!bestRouteActive || voiceMuted || effectiveVoiceMode == VoiceGuidanceMode.OFF) {
            if (!bestRouteActive || voiceMuted) {
                PlatformVoiceGuidance.stop()
            }
            return@LaunchedEffect
        }
        if (isRecalculating) return@LaunchedEffect

        val step = routeSteps.getOrNull(currentStepIndex)
        val remMeters = activeRemainingMeters ?: step?.distanceMeters ?: return@LaunchedEffect
        val isFinalStep = routeSteps.isNotEmpty() && currentStepIndex == routeSteps.lastIndex

        if (arrivedAtIncident || (isFinalStep && remMeters <= 25.0)) {
            val arriveKey = "${routeGeneration}:${currentStepIndex}:ARRIVE"
            if (spokenKeys.add(arriveKey)) {
                val arrivalText = if (isFrenchVoice) "Arrivé sur les lieux" else "Arrived at incident"
                PlatformVoiceGuidance.speak(arrivalText, effectiveVoiceMode)
            }
            return@LaunchedEffect
        }

        if (step == null || step.instruction.isBlank()) return@LaunchedEffect
        val localizedInstruction = localizeManeuverInstruction(step.instruction, isFrenchVoice)

        // Skip redundant intermediate buckets when Simulate Drive runs at 4x-16x and the step completes in < 2s
        val simSpeedMps = (0.46 / 0.033) * simSpeedMultiplier
        val skipIntermediateBuckets = simulateDriveActive &&
            simSpeedMultiplier >= 4 &&
            (step.distanceMeters / simSpeedMps) < 2.0

        when {
            remMeters in 60.0..110.0 -> {
                val key = "${routeGeneration}:${currentStepIndex}:TURN_NOW"
                if (spokenKeys.add(key)) {
                    PlatformVoiceGuidance.speak(localizedInstruction, effectiveVoiceMode)
                }
            }
            !skipIntermediateBuckets && remMeters in 250.0..350.0 -> {
                val key = "${routeGeneration}:${currentStepIndex}:APPROACH"
                if (spokenKeys.add(key)) {
                    val approachText = if (isFrenchVoice) {
                        "Dans 300 mètres, $localizedInstruction"
                    } else {
                        "In 300 meters, $localizedInstruction"
                    }
                    PlatformVoiceGuidance.speak(approachText, effectiveVoiceMode)
                }
            }
            !skipIntermediateBuckets && remMeters > 800.0 -> {
                val key = "${routeGeneration}:${currentStepIndex}:ADVANCE"
                if (spokenKeys.add(key)) {
                    val advanceText = if (remMeters >= 1000.0) {
                        val km = ((remMeters / 100.0).roundToInt() / 10.0).toString()
                        if (isFrenchVoice) "Dans $km kilomètres, $localizedInstruction" else "In $km kilometers, $localizedInstruction"
                    } else {
                        val roundedMeters = (((remMeters + 25.0) / 50.0).toInt() * 50).coerceAtLeast(800)
                        if (isFrenchVoice) "Dans $roundedMeters mètres, $localizedInstruction" else "In $roundedMeters meters, $localizedInstruction"
                    }
                    PlatformVoiceGuidance.speak(advanceText, effectiveVoiceMode)
                }
            }
        }
    }

    fun launchExternalForApp(inc: ResponseIncident, app: NavigationPreference) {
        val lat = inc.lat
        val lng = inc.lng
        when (app) {
            NavigationPreference.GOOGLE_MAPS -> {
                openExternalNavigation("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng")
            }
            NavigationPreference.WAZE -> {
                openExternalNavigation("https://waze.com/ul?ll=$lat,$lng&navigate=yes")
            }
            else -> {
                openExternalNavigation("https://maps.apple.com/?daddr=$lat,$lng&dirflg=d")
            }
        }
    }

    fun executeDirectNavigation(inc: ResponseIncident) {
        if (bestRouteActive) {
            onStopRoute()
            routeSteps = emptyList()
            currentStepIndex = 0
            return
        }
        // Always use 100% in-app Turn-by-Turn navigation when Navigate is tapped
        currentStepIndex = 0
        onStartBestRouteFor(inc)
    }

    val mapIncidents = remember(incidents, droppedMapPin) {
        if (droppedMapPin == null) incidents
        else incidents + ResponseIncident(
            sequenceNumber = "PIN-CHAT",
            responseType = droppedMapPin.label,
            priority = 2,
            status = "Pinned from Chat",
            address = droppedMapPin.address,
            crossStreet = "",
            alarmLevel = 1,
            origin = "Chat",
            dispatchGroup = "CAD",
            agency = "PIN",
            createdTime = "Now",
            elapsedSeconds = 0,
            isAssignedToMe = false,
            isActive = false,
            lat = droppedMapPin.lat,
            lng = droppedMapPin.lng,
            dispatchedResources = emptyList(),
            notes = emptyList(),
            tasks = emptyList(),
            persons = emptyList(),
            vehicles = emptyList(),
            callers = emptyList(),
            availableFinalizationCodes = emptyList()
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PlatformMapView(
            incidents = mapIncidents,
            activeSosAlerts = activeSosAlerts,
            fleetUnits = fleetUnits,
            layerConfig = layerConfig,
            unitId = unitId,
            unitAgency = unitAgency,
            unitLat = effectiveUnitLat,
            unitLng = effectiveUnitLng,
            unitBearingDegrees = effectiveUnitBearing,
            zoomLevel = zoomLevel,
            centerTrigger = centerTrigger,
            focusSosTrigger = focusSosTrigger,
            focusSosTarget = focusSosTarget,
            nightMode = palette.isNightMode,
            showPolygons = showPolygons,
            bestRouteActive = bestRouteActive,
            routeWaypoints = routeWaypoints,
            is3dCameraEnabled = is3dCameraEnabled,
            chaseCameraActive = bestRouteActive && (simulateDriveActive || simProgress > 0f || !isOverviewMode),
            isOverviewMode = isOverviewMode,
            rerouteTrigger = rerouteTrigger,
            onIncidentPinSelected = { tapped ->
                inspectedFleetUnit = null
                inspectedHospital = null
                inspectedPin = tapped
                pinContextMenuTarget = tapped
            },
            onSosBeaconSelected = onSosBeaconSelected,
            onFleetUnitSelected = { tappedUnit ->
                showLayersPopover = false
                inspectedHospital = null
                inspectedFleetUnit = tappedUnit
            },
            onHospitalSelected = { tappedHospital ->
                showLayersPopover = false
                inspectedFleetUnit = null
                inspectedHospital = tappedHospital
            },
            onOffscreenSosChanged = { offscreen -> offscreenSosAlerts = offscreen },
            onRouteCalculated = { steps, dist, dur, fullPolyline ->
                routeSteps = steps
                actualRoutePolyline = fullPolyline
                totalDistanceMeters = dist
                totalDurationSeconds = dur
                currentStepIndex = 0
                routeGeneration++
                spokenKeys.clear()
                isRecalculating = false
                consecutiveOffRouteTicks = 0
                closestDistToCurrentEndMeters = Double.MAX_VALUE
                routeAnchorLat = unitLat
                routeAnchorLng = unitLng
                liveStepRemainingMeters = resolveStepEndCoordinate(steps, 0, fullPolyline)
                    ?.let { haversineMeters(unitLat, unitLng, it.first, it.second) }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Top HUD Stack: Turn-by-Turn Maneuver Card (or optional GPS debug pill) + Off-Screen SOS Pill
        // Stacked vertically in a Column so AMB2 SOS never collides with the 3D Nav banner
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (bestRouteActive) {
                val activeStep = if (arrivedAtIncident) {
                    RouteStepInfo(strings.arrivedAtIncident, 0.0)
                } else {
                    val rawStep = routeSteps.getOrNull(currentStepIndex)
                        ?: RouteStepInfo("Proceed to ${activeRouteAddress ?: selectedPin?.address ?: "destination"}", 350.0)
                    val localizedStep = rawStep.copy(
                        instruction = localizeManeuverInstruction(rawStep.instruction, isFrenchUi),
                        streetName = localizeManeuverInstruction(rawStep.streetName, isFrenchUi)
                    )
                    val exactRem = activeRemainingMeters
                    if (exactRem != null && routeSteps.isNotEmpty()) {
                        localizedStep.copy(distanceMeters = exactRem)
                    } else {
                        localizedStep
                    }
                }
                val nextStep = if (arrivedAtIncident) {
                    null
                } else {
                    routeSteps.getOrNull(currentStepIndex + 1)?.let { rawNext ->
                        rawNext.copy(
                            instruction = localizeManeuverInstruction(rawNext.instruction, isFrenchUi),
                            streetName = localizeManeuverInstruction(rawNext.streetName, isFrenchUi)
                        )
                    }
                }

                Surface(
                    color = Color(0xFF1C1C1E).copy(alpha = 0.96f),
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (routeSteps.isNotEmpty()) {
                                currentStepIndex = (currentStepIndex + 1) % routeSteps.size
                            }
                        }
                ) {
                    Column {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (arrivedAtIncident) Icons.Rounded.CheckCircle else turnDirectionIcon(activeStep.direction),
                                        contentDescription = null,
                                        tint = if (arrivedAtIncident) palette.statusGreen else Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = formatDistance(activeStep.distanceMeters),
                                        color = Color(0xFF60A5FA),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = activeStep.instruction,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .clickable { onToggleVoiceMute() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (voiceMuted || voiceGuidanceMode == VoiceGuidanceMode.OFF) {
                                            Icons.AutoMirrored.Rounded.VolumeOff
                                        } else {
                                            Icons.AutoMirrored.Rounded.VolumeUp
                                        },
                                        contentDescription = "Toggle Voice Guidance",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (routeSteps.size > 1) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Next Step",
                                        tint = Color.White.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                        if (nextStep != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF1C222B))
                                    .padding(horizontal = 16.dp, vertical = 7.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = turnDirectionIcon(nextStep.direction),
                                        contentDescription = null,
                                        tint = Color(0xFFB0BED0),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = nextStep.streetName.ifBlank { nextStep.instruction },
                                        color = Color(0xFFE2E8F0),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (showGpsTelemetry) {
                Surface(
                    color = palette.surface.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.surfaceBorder)
                ) {
                    Text(
                        text = "$unitId • ${unitLat.toString().take(7)}, ${unitLng.toString().take(8)} • ±${accuracyMeters.roundToInt()}m",
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }

            // Off-Screen SOS Edge Bearing Pill (high-contrast filled crimson, never collides with nav banner)
            val primaryOffscreenSos = offscreenSosAlerts.firstOrNull()
            if (primaryOffscreenSos != null) {
                val distMeters = haversineMeters(effectiveUnitLat, effectiveUnitLng, primaryOffscreenSos.lat, primaryOffscreenSos.lng)
                val bearing = bearingDegrees(effectiveUnitLat, effectiveUnitLng, primaryOffscreenSos.lat, primaryOffscreenSos.lng)
                val bearingArrow = when (((bearing + 22.5f) % 360f) / 45f) {
                    in 0f..1f -> "↑"
                    in 1f..2f -> "↗"
                    in 2f..3f -> "→"
                    in 3f..4f -> "↘"
                    in 4f..5f -> "↓"
                    in 5f..6f -> "↙"
                    in 6f..7f -> "←"
                    else -> "↖"
                }
                Surface(
                    color = Color(0xFFDC2626),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            isOverviewMode = true
                            focusSosTarget = primaryOffscreenSos
                            focusSosTrigger++
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = bearingArrow,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${primaryOffscreenSos.unitId} ${strings.sos}  •  ${formatDistance(distMeters)}",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Circular floating controls in thumb zone (unified Strata Brand Blue)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 162.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MapFloatingCircleButton(
                icon = Icons.Rounded.Layers,
                contentDescription = strings.mapLayersTitle,
                tint = if (showLayersPopover || layerConfig.activeCount > 0) Color.White else palette.textPrimary,
                containerColor = if (showLayersPopover || layerConfig.activeCount > 0) palette.primaryAccent else palette.surface,
                onClick = { showLayersPopover = !showLayersPopover }
            )
            if (bestRouteActive) {
                MapFloatingCircleButton(
                    icon = Icons.Rounded.AltRoute,
                    contentDescription = "Route Overview",
                    tint = if (isOverviewMode) Color.White else palette.primaryAccent,
                    containerColor = if (isOverviewMode) palette.primaryAccent else palette.surface,
                    onClick = { isOverviewMode = !isOverviewMode }
                )
            }
            Surface(
                color = if (is3dCameraEnabled) palette.primaryAccent else palette.surface,
                shape = CircleShape,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (is3dCameraEnabled) Color(0xFF93C5FD) else palette.surfaceBorder
                ),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { is3dCameraEnabled = !is3dCameraEnabled }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (is3dCameraEnabled) "2D" else "3D",
                        color = if (is3dCameraEnabled) Color.White else palette.textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            MapFloatingCircleButton(
                icon = Icons.Rounded.MyLocation,
                contentDescription = "Locate Self",
                tint = palette.primaryAccent,
                containerColor = palette.surface,
                onClick = {
                    isOverviewMode = false
                    onLocateSelf()
                    zoomLevel = 13
                    centerTrigger++
                }
            )
            MapFloatingCircleButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Zoom In",
                tint = palette.textPrimary,
                containerColor = palette.surface,
                onClick = { zoomLevel = (zoomLevel + 1).coerceAtMost(17) }
            )
            MapFloatingCircleButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Zoom Out",
                tint = palette.textPrimary,
                containerColor = palette.surface,
                onClick = { zoomLevel = (zoomLevel - 1).coerceAtLeast(10) }
            )
        }

        // Bottom Sheet: Turn-by-Turn ETA Summary (when routing) OR Contextual Incident Sheet
        if (selectedPin != null) {
            if (bestRouteActive) {
                val remainingFraction = (1.0 - simProgress).coerceIn(0.0, 1.0)
                val etaMinutes = if (arrivedAtIncident) 0 else (((totalDurationSeconds * remainingFraction) / 60.0).roundToInt()).coerceAtLeast(1)
                val distText = if (arrivedAtIncident) "0 m" else if (totalDistanceMeters > 0) formatDistance(totalDistanceMeters * remainingFraction) else "2.4 km"

                Surface(
                    color = palette.surface.copy(alpha = 0.98f),
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures { _, dragAmount ->
                                if (dragAmount < -12f) sheetExpanded = true
                                else if (dragAmount > 12f) sheetExpanded = false
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { sheetExpanded = !sheetExpanded },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(palette.textSecondary.copy(alpha = 0.4f))
                            )
                        }
                        val isFrench = language == AppLanguage.FR
                        val destTitle = activeRouteTitle ?: "P${selectedPin.priority} • ${selectedPin.responseType}"
                        val destAddr = formatDisplayAddress(activeRouteAddress ?: selectedPin.address)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { sheetExpanded = !sheetExpanded },
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = destAddr,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = destTitle,
                                color = if (destTitle.startsWith("SOS")) palette.sosRed else palette.textSecondary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (sheetExpanded) {
                            HorizontalDivider(color = palette.surfaceBorder)
                            Text(
                                text = "P${selectedPin.priority} • ${strings.alarmPrefix} ${selectedPin.alarmLevel} • ${localizeIncidentStatus(selectedPin.status, isFrench)}",
                                color = palette.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${strings.unitsShort}: ${selectedPin.dispatchedResources.joinToString(" • ")}",
                                color = palette.textSecondary,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "${selectedPin.agency} • ${selectedPin.dispatchGroup} • ${selectedPin.crossStreet}",
                                color = palette.textSecondary,
                                fontSize = 11.sp
                            )
                            OutlinedButton(
                                onClick = { onOpenDetails(selectedPin) },
                                modifier = Modifier.fillMaxWidth().height(38.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                            ) {
                                Text(strings.openFullDetails, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(
                                    text = "$etaMinutes min",
                                    color = if (palette.isNightMode) palette.statusGreen else Color(0xFF15803D),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(strings.etaLabel, color = palette.textSecondary, fontSize = 11.sp)
                            }
                            Column {
                                Text(distText, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, softWrap = false)
                                Text(strings.distanceLabel, color = palette.textSecondary, fontSize = 11.sp)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (simulatorModeEnabled) {
                                if (simulateDriveActive) {
                                    Box {
                                        Surface(
                                            color = palette.surfaceElevated,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, palette.surfaceBorder),
                                            modifier = Modifier
                                                .height(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .combinedClickable(
                                                    onClick = {
                                                        val speeds = listOf(1, 2, 4, 8, 16)
                                                        val nextIdx = (speeds.indexOf(simSpeedMultiplier) + 1) % speeds.size
                                                        simSpeedMultiplier = speeds[nextIdx]
                                                    },
                                                    onLongClick = { showSpeedMenu = true }
                                                )
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 10.dp)
                                            ) {
                                                Text(
                                                    text = "${simSpeedMultiplier}x",
                                                    color = palette.primaryAccent,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = showSpeedMenu,
                                            onDismissRequest = { showSpeedMenu = false }
                                        ) {
                                            listOf(1 to "1x (Real-Time)", 2 to "2x", 4 to "4x", 8 to "8x", 16 to "16x").forEach { (spd, label) ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = label,
                                                            fontWeight = if (simSpeedMultiplier == spd) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                    },
                                                    onClick = {
                                                        simSpeedMultiplier = spd
                                                        showSpeedMenu = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (arrivedAtIncident) {
                                            arrivedAtIncident = false
                                            simLat = null
                                            simLng = null
                                            simProgress = 0f
                                            simStepRemainingMeters = null
                                            currentStepIndex = 0
                                            routeGeneration++
                                            spokenKeys.clear()
                                        }
                                        isOverviewMode = false
                                        simulateDriveActive = !simulateDriveActive
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (simulateDriveActive) palette.statusAmber else palette.primaryAccent
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Icon(
                                        imageVector = if (simulateDriveActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = strings.simulateDrive,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (simulateDriveActive) strings.pause else strings.simulateDrive,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            // Restrained dark-crimson outlined Stop control (solid red strictly reserved for SOS)
                            val stopCrimson = if (palette.isNightMode) Color(0xFFFCA5A5) else Color(0xFF991B1B)
                            OutlinedButton(
                                onClick = {
                                    simulateDriveActive = false
                                    onStopRoute()
                                    routeSteps = emptyList()
                                    currentStepIndex = 0
                                },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0xFF991B1B).copy(alpha = if (palette.isNightMode) 0.18f else 0.08f),
                                    contentColor = stopCrimson
                                ),
                                border = BorderStroke(1.dp, Color(0xFF991B1B)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(40.dp)
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.stopRoute, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                        }
                    }
                }
            } else {
                val priorityColor = when (selectedPin.priority) {
                    1 -> palette.sosRed
                    2 -> palette.statusAmber
                    else -> palette.statusBlue
                }
                val elapsedStr = formatMapElapsed(selectedPin.elapsedSeconds + elapsedTickerSeconds)

                Surface(
                    color = palette.surface.copy(alpha = 0.98f),
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures { _, dragAmount ->
                                if (dragAmount < -12f) sheetExpanded = true
                                else if (dragAmount > 12f) sheetExpanded = false
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { sheetExpanded = !sheetExpanded },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(palette.textSecondary.copy(alpha = 0.4f))
                            )
                        }
                        val isFrench = language == AppLanguage.FR
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { sheetExpanded = !sheetExpanded },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                CadPriorityBadge(priority = selectedPin.priority)
                                Spacer(Modifier.width(8.dp))
                                // Address-First Hero Line on Map bottom sheet
                                Text(
                                    text = formatDisplayAddress(selectedPin.address),
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(Modifier.width(8.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = elapsedStr,
                                    color = palette.textSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // 2-Line Subtitle: Incident Nature on line 1, Cross-Streets on line 2 (matching 3D Nav card)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = selectedPin.responseType,
                                color = palette.textPrimary.copy(alpha = 0.88f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (selectedPin.crossStreet.isNotBlank()) {
                                Text(
                                    text = selectedPin.crossStreet,
                                    color = palette.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (sheetExpanded) {
                            HorizontalDivider(color = palette.surfaceBorder)
                            Text(
                                text = "#${selectedPin.sequenceNumber} • ${strings.alarmPrefix} ${selectedPin.alarmLevel} • ${localizeIncidentStatus(selectedPin.status, isFrench)}",
                                color = palette.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${strings.unitsShort}: ${selectedPin.dispatchedResources.joinToString(" • ")}",
                                color = palette.textSecondary,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "${selectedPin.agency} • ${selectedPin.dispatchGroup}",
                                color = palette.textSecondary,
                                fontSize = 11.sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MapQuickChip(
                                label = strings.tabDetails,
                                icon = Icons.Rounded.Info,
                                accent = palette.primaryAccent,
                                filled = false,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenDetails(selectedPin) }
                            )
                            MapQuickChip(
                                label = "${strings.tabNotes} (${selectedPin.notes.size})",
                                icon = Icons.AutoMirrored.Rounded.Notes,
                                accent = palette.primaryAccent,
                                filled = false,
                                modifier = Modifier.weight(1.1f),
                                onClick = { onOpenNotes(selectedPin) }
                            )
                            MapQuickChip(
                                label = strings.unitsShort,
                                icon = Icons.Rounded.Groups,
                                accent = palette.primaryAccent,
                                filled = false,
                                modifier = Modifier.weight(0.95f),
                                onClick = { onOpenUnits(selectedPin) }
                            )
                            MapQuickChip(
                                label = strings.navigate,
                                icon = Icons.Rounded.Navigation,
                                accent = palette.primaryAccent,
                                filled = true,
                                modifier = Modifier.weight(1.15f),
                                onClick = { executeDirectNavigation(selectedPin) },
                                onLongClick = { showNavChooser = true }
                            )
                        }
                    }
                }
            }
        }

        // Dropped Pin Confirmation Card (from tapping an address/coordinate in Chat)
        if (droppedMapPin != null) {
            Surface(
                color = Color(0xFF111827).copy(alpha = 0.96f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.75f)),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = droppedMapPin.label,
                                color = Color(0xFF60A5FA),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = droppedMapPin.address,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val latStr = ((droppedMapPin.lat * 10000.0).toInt() / 10000.0)
                            val lngStr = ((droppedMapPin.lng * 10000.0).toInt() / 10000.0)
                            Text(
                                text = if (bestRouteActive) "$latStr, $lngStr • Active route preserved until confirmed" else "$latStr, $lngStr",
                                color = Color(0xFFB0BED0),
                                fontSize = 11.sp
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismissDroppedPin,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.surfaceBorder),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Text(strings.dismiss, color = palette.textSecondary, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { onNavigateToDroppedPin(droppedMapPin) },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.4f).height(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Navigation,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (bestRouteActive) strings.replaceRoute else strings.navigate,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Dark-Glass "Map & Tactical Layers" Popover with transparent tap-outside-to-dismiss scrim
        if (showLayersPopover) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showLayersPopover = false }
                    )
            )
            TacticalLayersPopover(
                strings = strings,
                unitId = unitId,
                unitAgency = unitAgency,
                config = layerConfig,
                onUpdate = onUpdateLayerConfig,
                onDismiss = { showLayersPopover = false },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 68.dp, bottom = 162.dp)
            )
        }

        // Dark-Glass "Unit Inspector" Bottom Sheet when a live fleet marker is tapped
        val activeInspectedFleet = inspectedFleetUnit?.let { current ->
            fleetUnits.firstOrNull { it.unitId.equals(current.unitId, ignoreCase = true) } ?: current
        }
        if (activeInspectedFleet != null) {
            FleetUnitInspectorSheet(
                unit = activeInspectedFleet,
                fromLat = effectiveUnitLat,
                fromLng = effectiveUnitLng,
                onDismiss = { inspectedFleetUnit = null },
                onMessageUnit = { target ->
                    inspectedFleetUnit = null
                    onMessageFleetUnit(target)
                },
                onRouteToUnit = { target ->
                    inspectedFleetUnit = null
                    onRouteToFleetUnit(target)
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            )
        }

        // Dark-Glass "Facility Inspector" Bottom Sheet when a hospital / trauma center pin is tapped
        val activeInspectedHospital = inspectedHospital
        if (activeInspectedHospital != null) {
            HospitalFacilityInspectorSheet(
                hospital = activeInspectedHospital,
                fromLat = effectiveUnitLat,
                fromLng = effectiveUnitLng,
                hasActiveRoute = bestRouteActive,
                onDismiss = { inspectedHospital = null },
                onNavigateToHospital = { target ->
                    inspectedHospital = null
                    onRouteToHospital(target)
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            )
        }
    }

    // Contextual Menu when tapping an incident pin on the map
    pinContextMenuTarget?.let { pin ->
        PinContextualMenuDialog(
            strings = strings,
            incident = pin,
            onDismiss = { pinContextMenuTarget = null },
            onDetails = {
                pinContextMenuTarget = null
                onOpenDetails(pin)
            },
            onAssign = {
                pinContextMenuTarget = null
                onAssignIncident(pin.sequenceNumber)
            },
            onNavigate = {
                pinContextMenuTarget = null
                currentStepIndex = 0
                onStartBestRouteFor(pin)
            },
            onNotes = {
                pinContextMenuTarget = null
                onOpenNotes(pin)
            }
        )
    }

    if (showNavChooser && selectedPin != null) {
        ExternalNavChooserDialog(
            incident = selectedPin,
            navigationPreference = navigationPreference,
            onUseInAppOsm = {
                currentStepIndex = 0
                onStartBestRouteFor(selectedPin)
                showNavChooser = false
            },
            onShowToast = onShowToast,
            onDismiss = { showNavChooser = false }
        )
    }
}

@Composable
private fun PinContextualMenuDialog(
    strings: CadStrings,
    incident: ResponseIncident,
    onDismiss: () -> Unit,
    onDetails: () -> Unit,
    onAssign: () -> Unit,
    onNavigate: () -> Unit,
    onNotes: () -> Unit
) {
    val palette = LocalCadPalette.current
    val priorityColor = when (incident.priority) {
        1 -> palette.sosRed
        2 -> palette.statusAmber
        else -> palette.statusBlue
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = palette.surface),
            border = BorderStroke(1.dp, palette.surfaceBorder),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = priorityColor, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = "P${incident.priority}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(incident.sequenceNumber, color = palette.primaryAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Text(incident.responseType, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("${incident.address} • ${incident.crossStreet}", color = palette.textSecondary, fontSize = 12.sp)
                HorizontalDivider(color = palette.surfaceBorder)

                PinMenuActionRow(strings.tabDetails, Icons.Rounded.Info, palette.primaryAccent, onDetails)
                if (!incident.isActive) {
                    PinMenuActionRow("${strings.assign} (Set Active)", Icons.Rounded.AssignmentTurnedIn, palette.assignOrange, onAssign)
                }
                PinMenuActionRow("Turn-by-Turn Route", Icons.Rounded.Navigation, palette.statusGreen, onNavigate)
                PinMenuActionRow("${strings.tabNotes} (${incident.notes.size})", Icons.AutoMirrored.Rounded.Notes, palette.secondaryAccent, onNotes)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
            }
        }
    }
}

@Composable
private fun PinMenuActionRow(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    val palette = LocalCadPalette.current
    Surface(
        color = palette.surfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, palette.surfaceBorder),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun MapFloatingCircleButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    containerColor: Color,
    onClick: () -> Unit
) {
    val palette = LocalCadPalette.current
    Surface(
        color = containerColor,
        shape = CircleShape,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, palette.surfaceBorder),
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MapQuickChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    filled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val palette = LocalCadPalette.current
    // Uniform 44dp touch-target pills with subtle fills for reliable vehicle tapping
    Surface(
        color = if (filled) accent else palette.surfaceElevated,
        shape = RoundedCornerShape(11.dp),
        border = if (filled) null else BorderStroke(1.dp, palette.surfaceBorder),
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(11.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (filled) Color.White else accent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                color = if (filled) Color.White else palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExternalNavChooserDialog(
    incident: ResponseIncident,
    navigationPreference: NavigationPreference,
    onUseInAppOsm: () -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalCadPalette.current
    val lat = incident.lat
    val lng = incident.lng

    val providers = listOf(
        Triple("Apple Maps", "maps.apple.com", "https://maps.apple.com/?daddr=$lat,$lng&dirflg=d"),
        Triple("Google Maps", "google.com/maps", "https://www.google.com/maps/dir/?api=1&destination=$lat,$lng"),
        Triple("Waze", "waze.com", "https://waze.com/ul?ll=$lat,$lng&navigate=yes")
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = palette.surface),
            border = BorderStroke(1.dp, palette.surfaceBorder),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Navigation Options",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                Text(
                    text = "${incident.address} ($lat, $lng)",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
                HorizontalDivider(color = palette.surfaceBorder)

                Surface(
                    color = palette.primaryAccent.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, palette.primaryAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onUseInAppOsm() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("In-App Turn-by-Turn", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(Modifier.width(6.dp))
                                Surface(color = palette.statusGreen, shape = RoundedCornerShape(4.dp)) {
                                    Text(
                                        text = "DEFAULT",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text("Apple MapKit / OSM route inside Mobile CAD", color = palette.textSecondary, fontSize = 11.sp)
                        }
                        Icon(Icons.Rounded.Directions, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(20.dp))
                    }
                }

                providers.forEach { (name, domain, url) ->
                    Surface(
                        color = palette.surfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.surfaceBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                openExternalNavigation(url)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(name, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(domain, color = palette.textSecondary, fontSize = 11.sp)
                            }
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

@Composable
private fun TacticalLayersPopover(
    strings: CadStrings,
    unitId: String,
    unitAgency: UnitAgency,
    config: TacticalLayerConfig,
    onUpdate: ((TacticalLayerConfig) -> TacticalLayerConfig) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val discipline = TacticalLayerConfig.disciplineDisplayName(unitAgency.name)
    val accentBlue = Color(0xFF3B82F6)
    Surface(
        color = Color(0xFF0F172A).copy(alpha = 0.96f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFF334155)),
        shadowElevation = 12.dp,
        modifier = modifier
            .width(276.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.mapLayersTitle,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$discipline • $unitId",
                        color = Color(0xFFB0BED0),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.close,
                        tint = Color(0xFFB0BED0),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = Color(0xFF1E293B))
            Spacer(Modifier.height(4.dp))

            Column(
                modifier = Modifier
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                TacticalLayerToggleRow(
                    label = strings.layerFleetUnits,
                    checked = config.liveFleetUnits,
                    accentColor = accentBlue,
                    onCheckedChange = { checked -> onUpdate { it.copy(liveFleetUnits = checked) } }
                )
                if (config.liveFleetUnits) {
                    TacticalLayerToggleRow(
                        label = strings.layerAllAgencies,
                        checked = config.showAllAgencies,
                        accentColor = accentBlue,
                        onCheckedChange = { checked -> onUpdate { it.copy(showAllAgencies = checked) } }
                    )
                }
                TacticalLayerToggleRow(
                    label = strings.layerPublicAeds,
                    checked = config.publicAeds,
                    accentColor = Color(0xFF10B981),
                    onCheckedChange = { checked -> onUpdate { it.copy(publicAeds = checked) } }
                )
                TacticalLayerToggleRow(
                    label = strings.layerHospitalsTrauma,
                    checked = config.hospitalsTrauma,
                    accentColor = Color(0xFF22C55E),
                    onCheckedChange = { checked -> onUpdate { it.copy(hospitalsTrauma = checked) } }
                )
                TacticalLayerToggleRow(
                    label = strings.layerPolicePerimeters,
                    checked = config.policePerimetersAlpr,
                    accentColor = accentBlue,
                    onCheckedChange = { checked -> onUpdate { it.copy(policePerimetersAlpr = checked) } }
                )
                TacticalLayerToggleRow(
                    label = strings.layerSensitivePremises,
                    checked = config.sensitivePremises,
                    accentColor = Color(0xFFF59E0B),
                    onCheckedChange = { checked -> onUpdate { it.copy(sensitivePremises = checked) } }
                )
                TacticalLayerToggleRow(
                    label = strings.layerFireHydrants,
                    checked = config.fireHydrants,
                    accentColor = accentBlue,
                    onCheckedChange = { checked -> onUpdate { it.copy(fireHydrants = checked) } }
                )
                TacticalLayerToggleRow(
                    label = strings.layerHazmatPreFire,
                    checked = config.hazmatPreFire,
                    accentColor = Color(0xFFF59E0B),
                    onCheckedChange = { checked -> onUpdate { it.copy(hazmatPreFire = checked) } }
                )
                TacticalLayerToggleRow(
                    label = strings.layer3dBuildings,
                    checked = config.buildings3dTraffic,
                    accentColor = accentBlue,
                    onCheckedChange = { checked -> onUpdate { it.copy(buildings3dTraffic = checked) } }
                )
            }

            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = Color(0xFF1E293B))
            Spacer(Modifier.height(6.dp))
            Text(
                text = "$discipline • ${config.activeCount}",
                color = Color(0xFFB0BED0),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun TacticalLayerToggleRow(
    label: String,
    checked: Boolean,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = if (checked) Color.White else Color(0xFFCBD5E1),
            fontSize = 12.sp,
            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 4.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.scale(0.74f).height(26.dp),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accentColor,
                uncheckedThumbColor = Color(0xFFF1F5F9),
                uncheckedTrackColor = Color(0xFF475569),
                uncheckedBorderColor = Color(0xFF64748B)
            )
        )
    }
}

@Composable
private fun FleetUnitInspectorSheet(
    unit: FleetUnitMarker,
    fromLat: Double,
    fromLng: Double,
    onDismiss: () -> Unit,
    onMessageUnit: (FleetUnitMarker) -> Unit,
    onRouteToUnit: (FleetUnitMarker) -> Unit,
    modifier: Modifier = Modifier
) {
    val distMeters = haversineMeters(fromLat, fromLng, unit.lat, unit.lng)
    val etaMins = ((distMeters / 11.5) / 60.0).roundToInt().coerceAtLeast(1)
    val statusDotColor = when (unit.status) {
        ResourceStatus.ON_SCENE -> Color(0xFF3B82F6)
        ResourceStatus.EN_ROUTE -> Color(0xFFF59E0B)
        ResourceStatus.AVAILABLE -> Color(0xFF22C55E)
        ResourceStatus.DISPATCHED -> Color(0xFF3B82F6)
        else -> Color(0xFF94A3B8)
    }
    val statusText = buildString {
        append(unit.status.label(false).uppercase())
        if (!unit.activeIncident.isNullOrBlank()) {
            append(" • Incident #")
            append(unit.activeIncident)
        }
    }

    Surface(
        color = Color(0xFF111827).copy(alpha = 0.97f),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        border = BorderStroke(1.dp, Color(0xFF334155)),
        shadowElevation = 14.dp,
        modifier = modifier.pointerInput(Unit) {
            detectVerticalDragGestures { _, dragAmount ->
                if (dragAmount > 14f) onDismiss()
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF64748B).copy(alpha = 0.6f))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${unit.unitId} • ${unit.agencyLabel}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Surface(
                    color = Color(0xFF1E293B),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, statusDotColor.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(statusDotColor)
                        )
                        Text(
                            text = statusText,
                            color = Color(0xFFE2E8F0),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Inspector",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Crew: ${unit.crew.joinToString(", ")}",
                    color = Color(0xFFCBD5E1),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Place,
                        contentDescription = null,
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${formatDistance(distMeters)} away • $etaMins min",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onMessageUnit(unit) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF334155)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF1E293B),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                        contentDescription = null,
                        tint = Color(0xFFCBD5E1),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text("Message Unit", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = { onRouteToUnit(unit) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2563EB),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text("Route to Unit", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun HospitalFacilityInspectorSheet(
    hospital: HospitalFacility,
    fromLat: Double,
    fromLng: Double,
    hasActiveRoute: Boolean,
    onDismiss: () -> Unit,
    onNavigateToHospital: (HospitalFacility) -> Unit,
    modifier: Modifier = Modifier
) {
    val distMeters = haversineMeters(fromLat, fromLng, hospital.lat, hospital.lng)
    val etaMins = ((distMeters / 11.5) / 60.0).roundToInt().coerceAtLeast(1)

    Surface(
        color = Color(0xFF111827).copy(alpha = 0.97f),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        border = BorderStroke(1.dp, Color(0xFF334155)),
        shadowElevation = 14.dp,
        modifier = modifier.pointerInput(Unit) {
            detectVerticalDragGestures { _, dragAmount ->
                if (dragAmount > 14f) onDismiss()
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF64748B).copy(alpha = 0.6f))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = hospital.name,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = hospital.designation,
                        color = Color(0xFF4ADE80),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = Color(0xFF052E16),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFF22C55E).copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                        )
                        Text(
                            text = hospital.edStatus,
                            color = Color(0xFFDCFCE7),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Facility Inspector",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Place,
                        contentDescription = null,
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${formatDistance(distMeters)} • $etaMins min",
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                if (hasActiveRoute) {
                    Text(
                        text = "Active route preserved until confirmed",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Button(
                onClick = { onNavigateToHospital(hospital) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF16A34A),
                    contentColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().height(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Navigation,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = if (hasActiveRoute) "Replace Route • Navigate to Hospital" else "Navigate to Hospital",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}