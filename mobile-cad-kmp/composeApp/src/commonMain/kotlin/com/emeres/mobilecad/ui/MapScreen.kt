package com.emeres.mobilecad.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.i18n.CadDictionary
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.model.DroppedMapPin
import com.emeres.mobilecad.model.FleetUnitMarker
import com.emeres.mobilecad.model.HospitalFacility
import com.emeres.mobilecad.model.NavigationPreference
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.model.RouteStepInfo
import com.emeres.mobilecad.model.SosAlert
import com.emeres.mobilecad.model.TacticalLayerConfig
import com.emeres.mobilecad.model.VoiceGuidanceMode
import com.emeres.mobilecad.platform.PlatformLocationService
import com.emeres.mobilecad.platform.PlatformMapView
import com.emeres.mobilecad.platform.PlatformVoiceGuidance
import com.emeres.mobilecad.platform.openExternalNavigation
import com.emeres.mobilecad.theme.LocalCadPalette
import com.emeres.mobilecad.ui.map.DroppedPinConfirmationCard
import com.emeres.mobilecad.ui.map.ExternalNavChooserDialog
import com.emeres.mobilecad.ui.map.FleetUnitInspectorSheet
import com.emeres.mobilecad.ui.map.HospitalFacilityInspectorSheet
import com.emeres.mobilecad.ui.map.MapActiveRouteBottomSheet
import com.emeres.mobilecad.ui.map.MapRightFloatingControls
import com.emeres.mobilecad.ui.map.MapSelectedIncidentBottomSheet
import com.emeres.mobilecad.ui.map.MapTacticalLayersOverlay
import com.emeres.mobilecad.ui.map.MapTopHudOverlay
import com.emeres.mobilecad.ui.map.PinContextualMenuDialog
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

internal fun formatDistance(meters: Double): String {
    return if (meters >= 1000.0) {
        val km = (meters / 100.0).roundToInt() / 10.0
        "$km km"
    } else {
        "${meters.roundToInt()} m"
    }
}

internal fun bearingDegrees(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
    val phi1 = lat1 * PI / 180.0
    val phi2 = lat2 * PI / 180.0
    val dLambda = (lng2 - lng1) * PI / 180.0
    val y = sin(dLambda) * cos(phi2)
    val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
    val deg = (atan2(y, x) * 180.0 / PI + 360.0) % 360.0
    return deg.toFloat()
}

internal fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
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

private fun polylineNearestSegmentInfo(
    lat: Double,
    lng: Double,
    poly: List<Pair<Double, Double>>
): Pair<Double, Float?> {
    if (poly.isEmpty()) return 0.0 to null
    if (poly.size == 1) return haversineMeters(lat, lng, poly[0].first, poly[0].second) to null
    var minDist = Double.MAX_VALUE
    var bestIdx = 0
    for (i in 0 until poly.size - 1) {
        val d = pointToSegmentMeters(lat, lng, poly[i], poly[i + 1])
        if (d < minDist) {
            minDist = d
            bestIdx = i
        }
    }
    val a = poly[bestIdx]
    val b = poly[bestIdx + 1]
    val segBearing = if (haversineMeters(a.first, a.second, b.first, b.second) > 0.5) {
        bearingDegrees(a.first, a.second, b.first, b.second)
    } else {
        null
    }
    return minDist to segBearing
}

private fun shortestAngleDeltaDegrees(a: Float, b: Float): Float {
    val diff = kotlin.math.abs((a - b) % 360f)
    return if (diff > 180f) 360f - diff else diff
}

internal fun localizeManeuverInstruction(raw: String, isFrench: Boolean): String {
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
        "At the roundabout, take the 4th exit onto " to "Au rond-point, prenez la 4e sortie sur ",
        "At the roundabout, take the 1st exit toward " to "Au rond-point, prenez la 1re sortie vers ",
        "At the roundabout, take the 2nd exit toward " to "Au rond-point, prenez la 2e sortie vers ",
        "At the roundabout, take the 3rd exit toward " to "Au rond-point, prenez la 3e sortie vers ",
        "At the roundabout, take the 4th exit toward " to "Au rond-point, prenez la 4e sortie vers ",
        "At the roundabout, take the 1st exit" to "Au rond-point, prenez la 1re sortie",
        "At the roundabout, take the 2nd exit" to "Au rond-point, prenez la 2e sortie",
        "At the roundabout, take the 3rd exit" to "Au rond-point, prenez la 3e sortie",
        "At the roundabout, take the 4th exit" to "Au rond-point, prenez la 4e sortie",
        "At the roundabout, exit onto " to "Au rond-point, sortez sur ",
        "At the roundabout, exit toward " to "Au rond-point, sortez vers ",
        "Exit the roundabout onto " to "Sortez du rond-point sur ",
        "Exit the roundabout toward " to "Sortez du rond-point vers ",
        "Exit the roundabout" to "Sortez du rond-point",
        "At the roundabout" to "Au rond-point",
        "At the traffic light, turn slight left onto " to "Aux feux, tournez légèrement à gauche sur ",
        "At the traffic light, turn slight right onto " to "Aux feux, tournez légèrement à droite sur ",
        "At the traffic light, turn left onto " to "Aux feux, tournez à gauche sur ",
        "At the traffic light, turn right onto " to "Aux feux, tournez à droite sur ",
        "At the traffic light, turn left toward " to "Aux feux, tournez à gauche vers ",
        "At the traffic light, turn right toward " to "Aux feux, tournez à droite vers ",
        "At the traffic light, turn left" to "Aux feux, tournez à gauche",
        "At the traffic light, turn right" to "Aux feux, tournez à droite",
        "At the traffic light, continue straight" to "Aux feux, continuez tout droit",
        "At the stop sign, turn left onto " to "À l'arrêt, tournez à gauche sur ",
        "At the stop sign, turn right onto " to "À l'arrêt, tournez à droite sur ",
        "At the stop sign, turn left toward " to "À l'arrêt, tournez à gauche vers ",
        "At the stop sign, turn right toward " to "À l'arrêt, tournez à droite vers ",
        "At the stop sign, turn left" to "À l'arrêt, tournez à gauche",
        "At the stop sign, turn right" to "À l'arrêt, tournez à droite",
        "At the stop sign, continue straight" to "À l'arrêt, continuez tout droit",
        "Turn slight left onto " to "Tournez légèrement à gauche sur ",
        "Turn slight right onto " to "Tournez légèrement à droite sur ",
        "Turn slight left toward " to "Tournez légèrement à gauche vers ",
        "Turn slight right toward " to "Tournez légèrement à droite vers ",
        "Turn slight left" to "Tournez légèrement à gauche",
        "Turn slight right" to "Tournez légèrement à droite",
        "Turn sharp left onto " to "Tournez fortement à gauche sur ",
        "Turn sharp right onto " to "Tournez fortement à droite sur ",
        "Turn sharp left" to "Tournez fortement à gauche",
        "Turn sharp right" to "Tournez fortement à droite",
        "Turn left onto " to "Tournez à gauche sur ",
        "Turn right onto " to "Tournez à droite sur ",
        "Turn left toward " to "Tournez à gauche vers ",
        "Turn right toward " to "Tournez à droite vers ",
        "Turn left at " to "Tournez à gauche à ",
        "Turn right at " to "Tournez à droite à ",
        "Turn left" to "Tournez à gauche",
        "Turn right" to "Tournez à droite",
        "Keep left at the fork onto " to "Restez à gauche à la bifurcation sur ",
        "Keep right at the fork onto " to "Restez à droite à la bifurcation sur ",
        "Keep left at the fork toward " to "Restez à gauche à la bifurcation vers ",
        "Keep right at the fork toward " to "Restez à droite à la bifurcation vers ",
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
        "Merge left onto " to "Engagez-vous à gauche sur ",
        "Merge right onto " to "Engagez-vous à droite sur ",
        "Merge onto " to "Engagez-vous sur ",
        "Merge toward " to "Engagez-vous vers ",
        "Take the exit on the left toward " to "Prenez la sortie à gauche vers ",
        "Take the exit on the right toward " to "Prenez la sortie à droite vers ",
        "Take the exit on the left onto " to "Prenez la sortie à gauche sur ",
        "Take the exit on the right onto " to "Prenez la sortie à droite sur ",
        "Take the exit on the left" to "Prenez la sortie à gauche",
        "Take the exit on the right" to "Prenez la sortie à droite",
        "Take the exit toward " to "Prenez la sortie vers ",
        "Take the exit onto " to "Prenez la sortie sur ",
        "Take the exit" to "Prenez la sortie",
        "Take exit " to "Prenez la sortie ",
        "Take the ramp on the left onto " to "Prenez la bretelle à gauche sur ",
        "Take the ramp on the right onto " to "Prenez la bretelle à droite sur ",
        "Take the ramp on the left" to "Prenez la bretelle à gauche",
        "Take the ramp on the right" to "Prenez la bretelle à droite",
        "Take the ramp onto " to "Prenez la bretelle sur ",
        "Take the ramp toward " to "Prenez la bretelle vers ",
        "Take the ramp" to "Prenez la bretelle",
        "Make a legal U-turn" to "Faites demi-tour dès que permis",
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
        "Proceed to destination" to "Dirigez-vous vers la destination",
        "Proceed to " to "Dirigez-vous vers ",
        "Enter the roundabout and take the 1st exit onto " to "Entrez dans le rond-point et prenez la 1re sortie sur ",
        "Enter the roundabout and take the 2nd exit onto " to "Entrez dans le rond-point et prenez la 2e sortie sur ",
        "Enter the roundabout and take the 3rd exit onto " to "Entrez dans le rond-point et prenez la 3e sortie sur ",
        "Enter the roundabout and take the 4th exit onto " to "Entrez dans le rond-point et prenez la 4e sortie sur ",
        "Enter the roundabout" to "Entrez dans le rond-point",
        "Arrive at your destination" to "Arrivée à destination",
        "Arrive at " to "Arrivée à ",
        "The destination is on your left" to "La destination se trouve à votre gauche",
        "The destination is on your right" to "La destination se trouve à votre droite",
        "The destination is straight ahead" to "La destination se trouve droit devant",
        "The destination is ahead" to "La destination se trouve devant vous",
        "Your destination is on your left" to "Votre destination est à votre gauche",
        "Your destination is on your right" to "Votre destination est à votre droite",
        "Your destination is on the left" to "Votre destination est à gauche",
        "Your destination is on the right" to "Votre destination est à droite",
        "Your destination is straight ahead" to "Votre destination est droit devant",
        "Your destination is ahead" to "Votre destination est devant vous",
        "Destination is on your left" to "La destination est à votre gauche",
        "Destination is on your right" to "La destination est à votre droite",
        "Destination is ahead" to "La destination est devant vous",
        "You have arrived at your destination" to "Vous êtes arrivé à destination",
        "You have arrived at " to "Vous êtes arrivé à ",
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
        "Au rond-point, prenez la 4e sortie sur " to "At the roundabout, take the 4th exit onto ",
        "Au rond-point, prenez la 1re sortie vers " to "At the roundabout, take the 1st exit toward ",
        "Au rond-point, prenez la 2e sortie vers " to "At the roundabout, take the 2nd exit toward ",
        "Au rond-point, prenez la 3e sortie vers " to "At the roundabout, take the 3rd exit toward ",
        "Au rond-point, prenez la 4e sortie vers " to "At the roundabout, take the 4th exit toward ",
        "Au rond-point, prenez la 1re sortie" to "At the roundabout, take the 1st exit",
        "Au rond-point, prenez la 2e sortie" to "At the roundabout, take the 2nd exit",
        "Au rond-point, prenez la 3e sortie" to "At the roundabout, take the 3rd exit",
        "Au rond-point, prenez la 4e sortie" to "At the roundabout, take the 4th exit",
        "Au rond-point, sortez sur " to "At the roundabout, exit onto ",
        "Au rond-point, sortez vers " to "At the roundabout, exit toward ",
        "Sortez du rond-point sur " to "Exit the roundabout onto ",
        "Sortez du rond-point vers " to "Exit the roundabout toward ",
        "Sortez du rond-point" to "Exit the roundabout",
        "Au rond-point" to "At the roundabout",
        "Aux feux, tournez légèrement à gauche sur " to "At the traffic light, turn slight left onto ",
        "Aux feux, tournez légèrement à droite sur " to "At the traffic light, turn slight right onto ",
        "Aux feux, tournez à gauche sur " to "At the traffic light, turn left onto ",
        "Aux feux, tournez à droite sur " to "At the traffic light, turn right onto ",
        "Aux feux, tournez à gauche vers " to "At the traffic light, turn left toward ",
        "Aux feux, tournez à droite vers " to "At the traffic light, turn right toward ",
        "Aux feux, tournez à gauche" to "At the traffic light, turn left",
        "Aux feux, tournez à droite" to "At the traffic light, turn right",
        "Aux feux, continuez tout droit" to "At the traffic light, continue straight",
        "À l'arrêt, tournez à gauche sur " to "At the stop sign, turn left onto ",
        "À l'arrêt, tournez à droite sur " to "At the stop sign, turn right onto ",
        "À l'arrêt, tournez à gauche vers " to "At the stop sign, turn left toward ",
        "À l'arrêt, tournez à droite vers " to "At the stop sign, turn right toward ",
        "À l'arrêt, tournez à gauche" to "At the stop sign, turn left",
        "À l'arrêt, tournez à droite" to "At the stop sign, turn right",
        "À l'arrêt, continuez tout droit" to "At the stop sign, continue straight",
        "Tournez légèrement à gauche sur " to "Turn slight left onto ",
        "Tournez légèrement à droite sur " to "Turn slight right onto ",
        "Tournez légèrement à gauche vers " to "Turn slight left toward ",
        "Tournez légèrement à droite vers " to "Turn slight right toward ",
        "Tournez légèrement à gauche" to "Turn slight left",
        "Tournez légèrement à droite" to "Turn slight right",
        "Tournez fortement à gauche sur " to "Turn sharp left onto ",
        "Tournez fortement à droite sur " to "Turn sharp right onto ",
        "Tournez fortement à gauche" to "Turn sharp left",
        "Tournez fortement à droite" to "Turn sharp right",
        "Tournez à gauche sur " to "Turn left onto ",
        "Tournez à droite sur " to "Turn right onto ",
        "Tournez à gauche vers " to "Turn left toward ",
        "Tournez à droite vers " to "Turn right toward ",
        "Tournez à gauche à " to "Turn left at ",
        "Tournez à droite à " to "Turn right at ",
        "Tournez à gauche" to "Turn left",
        "Tournez à droite" to "Turn right",
        "Restez à gauche à la bifurcation sur " to "Keep left at the fork onto ",
        "Restez à droite à la bifurcation sur " to "Keep right at the fork onto ",
        "Restez à gauche à la bifurcation vers " to "Keep left at the fork toward ",
        "Restez à droite à la bifurcation vers " to "Keep right at the fork toward ",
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
        "Engagez-vous à gauche sur " to "Merge left onto ",
        "Engagez-vous à droite sur " to "Merge right onto ",
        "Engagez-vous sur " to "Merge onto ",
        "Engagez-vous vers " to "Merge toward ",
        "Prenez la sortie à gauche vers " to "Take the exit on the left toward ",
        "Prenez la sortie à droite vers " to "Take the exit on the right toward ",
        "Prenez la sortie à gauche sur " to "Take the exit on the left onto ",
        "Prenez la sortie à droite sur " to "Take the exit on the right onto ",
        "Prenez la sortie à gauche" to "Take the exit on the left",
        "Prenez la sortie à droite" to "Take the exit on the right",
        "Prenez la sortie vers " to "Take the exit toward ",
        "Prenez la sortie sur " to "Take the exit onto ",
        "Prenez la sortie " to "Take exit ",
        "Prenez la sortie" to "Take the exit",
        "Prenez la bretelle à gauche sur " to "Take the ramp on the left onto ",
        "Prenez la bretelle à droite sur " to "Take the ramp on the right onto ",
        "Prenez la bretelle à gauche" to "Take the ramp on the left",
        "Prenez la bretelle à droite" to "Take the ramp on the right",
        "Prenez la bretelle vers " to "Take the ramp toward ",
        "Prenez la bretelle sur " to "Take the ramp onto ",
        "Prenez la bretelle" to "Take the ramp",
        "Faites demi-tour dès que permis" to "Make a legal U-turn",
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
        "Dirigez-vous vers la destination" to "Proceed to destination",
        "Dirigez-vous vers " to "Proceed to ",
        "Entrez dans le rond-point et prenez la 1re sortie sur " to "Enter the roundabout and take the 1st exit onto ",
        "Entrez dans le rond-point et prenez la 2e sortie sur " to "Enter the roundabout and take the 2nd exit onto ",
        "Entrez dans le rond-point et prenez la 3e sortie sur " to "Enter the roundabout and take the 3rd exit onto ",
        "Entrez dans le rond-point et prenez la 4e sortie sur " to "Enter the roundabout and take the 4th exit onto ",
        "Entrez dans le rond-point" to "Enter the roundabout",
        "Arrivée à destination" to "Arrive at your destination",
        "Arrivée à " to "Arrive at ",
        "La destination se trouve à votre gauche" to "The destination is on your left",
        "La destination se trouve à votre droite" to "The destination is on your right",
        "La destination se trouve droit devant" to "The destination is straight ahead",
        "La destination se trouve devant vous" to "The destination is ahead",
        "Votre destination est à votre gauche" to "Your destination is on your left",
        "Votre destination est à votre droite" to "Your destination is on your right",
        "Votre destination est à gauche" to "Your destination is on the left",
        "Votre destination est à droite" to "Your destination is on the right",
        "Votre destination est droit devant" to "Your destination is straight ahead",
        "Votre destination est devant vous" to "Your destination is ahead",
        "La destination est à votre gauche" to "Destination is on your left",
        "La destination est à votre droite" to "Destination is on your right",
        "La destination est devant vous" to "Destination is ahead",
        "Vous êtes arrivé à destination" to "You have arrived at your destination",
        "Vous êtes arrivé à " to "You have arrived at ",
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
    focusedMapUnit: FleetUnitMarker? = null,
    onConsumeFocusedMapUnit: () -> Unit = {},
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
    var isOverviewMode by remember { mutableStateOf(false) }
    var pendingAutoChaseTransition by remember { mutableStateOf(false) }
    var routeOverviewTrigger by remember { mutableStateOf(0) }
    var rerouteTrigger by remember { mutableStateOf(0) }
    var simLat by remember { mutableStateOf<Double?>(null) }
    var simLng by remember { mutableStateOf<Double?>(null) }
    var unitBearingDegrees by remember { mutableStateOf(0f) }
    var simProgress by remember { mutableStateOf(0f) }
    var simStepRemainingMeters by remember { mutableStateOf<Double?>(null) }
    var arrivedAtIncident by remember { mutableStateOf(false) }
    var routeGeneration by remember { mutableStateOf(0) }
    var isRecalculating by remember { mutableStateOf(false) }
    var offRouteSinceElapsedSec by remember { mutableStateOf<Int?>(null) }
    var lastRerouteCompletedElapsedSec by remember { mutableStateOf(-999) }
    var pendingRerouteSwap by remember { mutableStateOf(false) }
    var pendingRerouteVoiceGen by remember { mutableStateOf(-1) }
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

    androidx.compose.runtime.LaunchedEffect(focusedMapUnit) {
        val unit = focusedMapUnit ?: return@LaunchedEffect
        inspectedPin = null
        inspectedHospital = null
        inspectedFleetUnit = unit
        isOverviewMode = true
        focusSosTarget = SosAlert(
            unitId = unit.unitId,
            radioId = "",
            gpsId = "",
            activeCall = unit.activeIncident ?: "",
            address = unit.agencyLabel,
            crossStreets = "",
            dispatchGroup = "",
            station = "",
            radioChannel = "",
            agents = unit.crew,
            lat = unit.lat,
            lng = unit.lng
        )
        kotlinx.coroutines.delay(250L)
        if (!simulateDriveActive && inspectedFleetUnit?.unitId.equals(unit.unitId, ignoreCase = true)) {
            focusSosTrigger++
        }
        onConsumeFocusedMapUnit()
    }

    androidx.compose.runtime.LaunchedEffect(droppedMapPin) {
        val pin = droppedMapPin ?: return@LaunchedEffect
        isOverviewMode = true
        focusSosTarget = SosAlert(
            unitId = pin.label,
            radioId = "",
            gpsId = "",
            activeCall = "",
            address = pin.address,
            crossStreets = "",
            dispatchGroup = "",
            station = "",
            radioChannel = "",
            agents = emptyList(),
            lat = pin.lat,
            lng = pin.lng
        )
        kotlinx.coroutines.delay(250L)
        if (!simulateDriveActive && droppedMapPin == pin) {
            focusSosTrigger++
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
        isOverviewMode = bestRouteActive
        pendingAutoChaseTransition = bestRouteActive && !simulatorModeEnabled
        if (bestRouteActive) {
            focusSosTarget = null
            inspectedFleetUnit = null
            inspectedHospital = null
            inspectedPin = null
            routeOverviewTrigger++
        }
        rerouteTrigger = 0
        simLat = null
        simLng = null
        simProgress = 0f
        simStepRemainingMeters = null
        liveStepRemainingMeters = null
        arrivedAtIncident = false
        isRecalculating = false
        offRouteSinceElapsedSec = null
        pendingRerouteSwap = false
        pendingRerouteVoiceGen = -1
        closestDistToCurrentEndMeters = Double.MAX_VALUE
        routeAnchorLat = unitLat
        routeAnchorLng = unitLng
        routeGeneration++
        spokenKeys.clear()
        if (!bestRouteActive) {
            totalDistanceMeters = 0.0
            totalDurationSeconds = 0.0
            unitBearingDegrees = 0f
            lastRerouteCompletedElapsedSec = -999
        } else if (routeWaypoints.size >= 2) {
            unitBearingDegrees = computeBearingDegrees(
                routeWaypoints[0].first,
                routeWaypoints[0].second,
                routeWaypoints[1].first,
                routeWaypoints[1].second
            )
        }
    }

    // Live Device GPS mode: show full-route overview briefly (~2.2s) once polyline resolves, then engage close-up 3D chase follow
    androidx.compose.runtime.LaunchedEffect(
        bestRouteActive,
        simulatorModeEnabled,
        simulateDriveActive,
        isOverviewMode,
        pendingAutoChaseTransition,
        actualRoutePolyline.size,
        routeGeneration
    ) {
        if (!bestRouteActive || simulatorModeEnabled || simulateDriveActive || !isOverviewMode || !pendingAutoChaseTransition) {
            return@LaunchedEffect
        }
        if (actualRoutePolyline.size < 2) return@LaunchedEffect
        kotlinx.coroutines.delay(2200L)
        if (bestRouteActive && !simulatorModeEnabled && !simulateDriveActive && isOverviewMode && pendingAutoChaseTransition) {
            pendingAutoChaseTransition = false
            focusSosTarget = null
            is3dCameraEnabled = true
            isOverviewMode = false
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

    var lastLiveGpsCoord by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var liveTravelBearing by remember { mutableStateOf<Float?>(null) }
    androidx.compose.runtime.LaunchedEffect(unitLat, unitLng) {
        val prev = lastLiveGpsCoord
        if (prev != null && haversineMeters(prev.first, prev.second, unitLat, unitLng) > 2.5) {
            liveTravelBearing = computeBearingDegrees(prev.first, prev.second, unitLat, unitLng)
        }
        lastLiveGpsCoord = unitLat to unitLng
    }

    val effectiveUnitLat = simLat ?: unitLat
    val effectiveUnitLng = simLng ?: unitLng
    val effectiveUnitBearing = when {
        simulateDriveActive || simProgress > 0f -> unitBearingDegrees
        unitHeadingDegrees > 0.01f -> unitHeadingDegrees
        liveTravelBearing != null -> liveTravelBearing!!
        bestRouteActive -> unitBearingDegrees
        else -> 0f
    }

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

    // Live GPS: track currentStep.endCoordinate, advance within 25m, and trigger silent background reroute (~2.5-3s off-route)
    androidx.compose.runtime.LaunchedEffect(
        bestRouteActive,
        simulateDriveActive,
        isRecalculating,
        unitLat,
        unitLng,
        elapsedTickerSeconds,
        actualRoutePolyline,
        routeSteps.size,
        currentStepIndex
    ) {
        if (!bestRouteActive || simulateDriveActive || actualRoutePolyline.size < 2) {
            if (!simulateDriveActive && !isRecalculating) liveStepRemainingMeters = null
            offRouteSinceElapsedSec = null
            return@LaunchedEffect
        }
        val anchorLat = routeAnchorLat ?: unitLat.also { routeAnchorLat = it }
        val anchorLng = routeAnchorLng ?: unitLng.also { routeAnchorLng = it }
        val movedFromAnchorMeters = haversineMeters(unitLat, unitLng, anchorLat, anchorLng)

        val maneuverEnd = resolveStepEndCoordinate(routeSteps, currentStepIndex, actualRoutePolyline)
        val distToEnd = maneuverEnd?.let { haversineMeters(unitLat, unitLng, it.first, it.second) }
        liveStepRemainingMeters = distToEnd

        val (offRouteDist, routeTangentBearing) = polylineNearestSegmentInfo(unitLat, unitLng, actualRoutePolyline)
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
                offRouteSinceElapsedSec = null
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
            offRouteSinceElapsedSec = null
            return@LaunchedEffect
        }

        // Wait until any in-flight background reroute finishes or post-reroute grace window (~4s) expires
        val inPostRerouteGrace = lastRerouteCompletedElapsedSec >= 0 &&
            (elapsedTickerSeconds - lastRerouteCompletedElapsedSec) < 4
        if (isRecalculating || inPostRerouteGrace) {
            offRouteSinceElapsedSec = null
            return@LaunchedEffect
        }

        val hasLiveHeading = unitHeadingDegrees > 0.01f || liveTravelBearing != null
        val headingDivergence = if (hasLiveHeading && routeTangentBearing != null) {
            shortestAngleDeltaDegrees(effectiveUnitBearing, routeTangentBearing)
        } else {
            0f
        }
        val missedTurnOffRoute = passedTurn && distToNextStep > 25.0
        val laterallyOffCorridor = offRouteDist > 38.0
        val divergingOffCorridor = offRouteDist > 22.0 && hasLiveHeading && headingDivergence > 65f
        val isOffRouteNow = missedTurnOffRoute || laterallyOffCorridor || divergingOffCorridor

        if (isOffRouteNow) {
            if (offRouteSinceElapsedSec == null) {
                offRouteSinceElapsedSec = elapsedTickerSeconds
                // Immediately silence any queued stale speech for the missed maneuver
                PlatformVoiceGuidance.stop()
            }
            val offRouteDurationSec = elapsedTickerSeconds - (offRouteSinceElapsedSec ?: elapsedTickerSeconds)
            if (movedFromAnchorMeters > 15.0 && (missedTurnOffRoute || offRouteDurationSec >= 3)) {
                offRouteSinceElapsedSec = null
                closestDistToCurrentEndMeters = Double.MAX_VALUE
                routeAnchorLat = unitLat
                routeAnchorLng = unitLng
                isRecalculating = true
                pendingRerouteSwap = true
                PlatformVoiceGuidance.stop()
                // Keep top maneuver card & polyline steady in background until the new route resolves
                rerouteTrigger++
            }
        } else {
            offRouteSinceElapsedSec = null
        }
    }

    val activeRemainingMeters = simStepRemainingMeters ?: liveStepRemainingMeters

    // Apple Maps-style distance-bucket voice guidance keyed by "${routeGeneration}:${stepIndex}:${bucket}"
    androidx.compose.runtime.LaunchedEffect(
        bestRouteActive,
        routeGeneration,
        pendingRerouteVoiceGen,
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

        val voiceLang = if (isFrenchVoice) AppLanguage.FR else AppLanguage.EN

        if (arrivedAtIncident || (isFinalStep && remMeters <= 25.0)) {
            val arriveKey = "${routeGeneration}:${currentStepIndex}:ARRIVE"
            if (spokenKeys.add(arriveKey)) {
                val arrivalText = CadDictionary.getForLanguage(voiceLang, "VOICE_ARRIVED")
                PlatformVoiceGuidance.speak(arrivalText, effectiveVoiceMode)
            }
            return@LaunchedEffect
        }

        if (step == null || step.instruction.isBlank()) return@LaunchedEffect
        val localizedInstruction = localizeManeuverInstruction(step.instruction, isFrenchVoice)

        // After a silent background reroute resolves, speak one clean turn instruction for the new route
        if (pendingRerouteVoiceGen == routeGeneration) {
            pendingRerouteVoiceGen = -1
            val rerouteKey = "${routeGeneration}:${currentStepIndex}:REROUTE"
            if (spokenKeys.add(rerouteKey)) {
                val prompt = when {
                    remMeters <= 120.0 -> {
                        spokenKeys.add("${routeGeneration}:${currentStepIndex}:TURN_NOW")
                        localizedInstruction
                    }
                    remMeters < 1000.0 -> {
                        if (remMeters in 250.0..350.0) {
                            spokenKeys.add("${routeGeneration}:${currentStepIndex}:APPROACH")
                        } else if (remMeters > 800.0) {
                            spokenKeys.add("${routeGeneration}:${currentStepIndex}:ADVANCE")
                        }
                        val roundedMeters = (((remMeters + 25.0) / 50.0).toInt() * 50).coerceAtLeast(100)
                        CadDictionary.getForLanguage(voiceLang, "VOICE_IN_METERS_FMT", roundedMeters, localizedInstruction)
                    }
                    else -> {
                        spokenKeys.add("${routeGeneration}:${currentStepIndex}:ADVANCE")
                        val km = ((remMeters / 100.0).roundToInt() / 10.0).toString()
                        CadDictionary.getForLanguage(voiceLang, "VOICE_IN_KM_FMT", km, localizedInstruction)
                    }
                }
                PlatformVoiceGuidance.speak(prompt, effectiveVoiceMode)
            }
            return@LaunchedEffect
        }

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
                    val approachText = CadDictionary.getForLanguage(
                        voiceLang,
                        "VOICE_IN_METERS_FMT",
                        300,
                        localizedInstruction
                    )
                    PlatformVoiceGuidance.speak(approachText, effectiveVoiceMode)
                }
            }
            !skipIntermediateBuckets && remMeters > 800.0 -> {
                val key = "${routeGeneration}:${currentStepIndex}:ADVANCE"
                if (spokenKeys.add(key)) {
                    val advanceText = if (remMeters >= 1000.0) {
                        val km = ((remMeters / 100.0).roundToInt() / 10.0).toString()
                        CadDictionary.getForLanguage(voiceLang, "VOICE_IN_KM_FMT", km, localizedInstruction)
                    } else {
                        val roundedMeters = (((remMeters + 25.0) / 50.0).toInt() * 50).coerceAtLeast(800)
                        CadDictionary.getForLanguage(voiceLang, "VOICE_IN_METERS_FMT", roundedMeters, localizedInstruction)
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

    val pinnedFromChatStatus = strings.get("MAP_PINNED_FROM_CHAT")
    val mapIncidents = remember(incidents, droppedMapPin, pinnedFromChatStatus) {
        if (droppedMapPin == null) incidents
        else incidents + ResponseIncident(
            sequenceNumber = "PIN-CHAT",
            responseType = droppedMapPin.label,
            priority = 2,
            status = pinnedFromChatStatus,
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
            chaseCameraActive = bestRouteActive && !isOverviewMode,
            isOverviewMode = isOverviewMode,
            routeOverviewTrigger = routeOverviewTrigger,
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
                val wasReroute = pendingRerouteSwap
                pendingRerouteSwap = false
                val nextGen = routeGeneration + 1
                routeSteps = steps
                actualRoutePolyline = fullPolyline
                totalDistanceMeters = dist
                totalDurationSeconds = dur
                currentStepIndex = 0
                arrivedAtIncident = false
                if (!simulateDriveActive) {
                    simLat = null
                    simLng = null
                    simProgress = 0f
                    simStepRemainingMeters = null
                    if (fullPolyline.size >= 2) {
                        val origin = fullPolyline.first()
                        val target = fullPolyline.drop(1).firstOrNull { pt ->
                            haversineMeters(origin.first, origin.second, pt.first, pt.second) >= 15.0
                        } ?: fullPolyline[1]
                        if (haversineMeters(origin.first, origin.second, target.first, target.second) > 0.5) {
                            unitBearingDegrees = computeBearingDegrees(
                                origin.first,
                                origin.second,
                                target.first,
                                target.second
                            )
                        }
                    }
                }
                routeGeneration = nextGen
                spokenKeys.clear()
                isRecalculating = false
                offRouteSinceElapsedSec = null
                closestDistToCurrentEndMeters = Double.MAX_VALUE
                routeAnchorLat = unitLat
                routeAnchorLng = unitLng
                liveStepRemainingMeters = resolveStepEndCoordinate(steps, 0, fullPolyline)
                    ?.let { haversineMeters(unitLat, unitLng, it.first, it.second) }
                if (wasReroute) {
                    lastRerouteCompletedElapsedSec = elapsedTickerSeconds
                    pendingRerouteVoiceGen = nextGen
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        MapTopHudOverlay(
            strings = strings,
            isFrenchUi = isFrenchUi,
            bestRouteActive = bestRouteActive,
            arrivedAtIncident = arrivedAtIncident,
            routeSteps = routeSteps,
            currentStepIndex = currentStepIndex,
            activeRemainingMeters = activeRemainingMeters,
            activeRouteAddress = activeRouteAddress,
            selectedPinAddress = selectedPin?.address,
            voiceMuted = voiceMuted,
            voiceGuidanceMode = voiceGuidanceMode,
            showGpsTelemetry = showGpsTelemetry,
            unitId = unitId,
            unitLat = unitLat,
            unitLng = unitLng,
            accuracyMeters = accuracyMeters,
            offscreenSosAlerts = offscreenSosAlerts,
            effectiveUnitLat = effectiveUnitLat,
            effectiveUnitLng = effectiveUnitLng,
            onAdvanceStep = {
                if (routeSteps.isNotEmpty()) {
                    currentStepIndex = (currentStepIndex + 1) % routeSteps.size
                }
            },
            onToggleVoiceMute = onToggleVoiceMute,
            onFocusOffscreenSos = { sosAlert ->
                showLayersPopover = false
                pendingAutoChaseTransition = false
                isOverviewMode = true
                focusSosTarget = sosAlert
                focusSosTrigger++
            },
            modifier = Modifier.align(Alignment.TopStart)
        )

        val activeInspectedFleet = inspectedFleetUnit?.let { current ->
            fleetUnits.firstOrNull { it.unitId.equals(current.unitId, ignoreCase = true) } ?: current
        }
        val activeInspectedHospital = inspectedHospital
        val hasActiveOverlaySheet = droppedMapPin != null || activeInspectedFleet != null || activeInspectedHospital != null

        // Circular floating controls in thumb zone (hidden while inspector/expanded sheet is open to prevent peeking)
        if (!hasActiveOverlaySheet && !sheetExpanded) {
            MapRightFloatingControls(
                strings = strings,
                bestRouteActive = bestRouteActive,
                hasSelectedPin = selectedPin != null,
                showLayersPopover = showLayersPopover,
                layerActiveCount = layerConfig.activeCount,
                isOverviewMode = isOverviewMode,
                is3dCameraEnabled = is3dCameraEnabled,
                onToggleLayersPopover = { showLayersPopover = !showLayersPopover },
                onToggleRouteOverview = {
                    pendingAutoChaseTransition = false
                    focusSosTarget = null
                    if (isOverviewMode) {
                        isOverviewMode = false
                        centerTrigger++
                    } else {
                        isOverviewMode = true
                        routeOverviewTrigger++
                    }
                },
                onToggle3dCamera = { is3dCameraEnabled = !is3dCameraEnabled },
                onLocateSelfClick = {
                    pendingAutoChaseTransition = false
                    focusSosTarget = null
                    isOverviewMode = false
                    onLocateSelf()
                    if (!bestRouteActive) {
                        zoomLevel = 13
                    }
                    centerTrigger++
                },
                onZoomIn = { zoomLevel = (zoomLevel + 1).coerceAtMost(17) },
                onZoomOut = { zoomLevel = (zoomLevel - 1).coerceAtLeast(10) },
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }

        // Bottom Sheet: Turn-by-Turn ETA Summary (when routing) OR Contextual Incident Sheet
        // Hidden while an inspector sheet or dropped-pin card is open so nothing peeks behind it
        if (selectedPin != null && !hasActiveOverlaySheet) {
            if (bestRouteActive) {
                MapActiveRouteBottomSheet(
                    strings = strings,
                    language = language,
                    selectedPin = selectedPin,
                    activeRouteTitle = activeRouteTitle,
                    activeRouteAddress = activeRouteAddress,
                    arrivedAtIncident = arrivedAtIncident,
                    simulateDriveActive = simulateDriveActive,
                    simProgress = simProgress,
                    simSpeedMultiplier = simSpeedMultiplier,
                    simulatorModeEnabled = simulatorModeEnabled,
                    routeSteps = routeSteps,
                    currentStepIndex = currentStepIndex,
                    liveStepRemainingMeters = liveStepRemainingMeters,
                    totalDistanceMeters = totalDistanceMeters,
                    totalDurationSeconds = totalDurationSeconds,
                    sheetExpanded = sheetExpanded,
                    onSheetExpandedChange = { sheetExpanded = it },
                    onOpenDetails = onOpenDetails,
                    onSelectSpeed = { simSpeedMultiplier = it },
                    onToggleSimulateDrive = {
                        val startingSimulation = !simulateDriveActive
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
                        if (startingSimulation) {
                            pendingAutoChaseTransition = false
                            focusSosTarget = null
                            inspectedFleetUnit = null
                            inspectedHospital = null
                            inspectedPin = null
                            isOverviewMode = false
                            centerTrigger++
                        }
                        simulateDriveActive = startingSimulation
                    },
                    onStopRouteClick = {
                        pendingAutoChaseTransition = false
                        simulateDriveActive = false
                        isOverviewMode = false
                        sheetExpanded = false
                        onStopRoute()
                        routeSteps = emptyList()
                        currentStepIndex = 0
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            } else {
                MapSelectedIncidentBottomSheet(
                    strings = strings,
                    language = language,
                    selectedPin = selectedPin,
                    elapsedTickerSeconds = elapsedTickerSeconds,
                    sheetExpanded = sheetExpanded,
                    onSheetExpandedChange = { sheetExpanded = it },
                    onOpenDetails = onOpenDetails,
                    onOpenNotes = onOpenNotes,
                    onOpenUnits = onOpenUnits,
                    onNavigateClick = { executeDirectNavigation(it) },
                    onNavigateLongClick = { showNavChooser = true },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        // Dropped Pin Confirmation Card (from tapping an address/coordinate in Chat)
        if (droppedMapPin != null) {
            DroppedPinConfirmationCard(
                strings = strings,
                language = language,
                droppedMapPin = droppedMapPin,
                bestRouteActive = bestRouteActive,
                onDismiss = onDismissDroppedPin,
                onNavigate = onNavigateToDroppedPin,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Map & Tactical Layers Popover with transparent tap-outside-to-dismiss scrim
        if (showLayersPopover) {
            MapTacticalLayersOverlay(
                strings = strings,
                language = language,
                unitId = unitId,
                unitAgency = unitAgency,
                config = layerConfig,
                bestRouteActive = bestRouteActive,
                hasOffscreenSos = offscreenSosAlerts.isNotEmpty(),
                hasSelectedPin = selectedPin != null,
                onUpdate = onUpdateLayerConfig,
                onDismiss = { showLayersPopover = false }
            )
        }

        // Unit Inspector Bottom Sheet when a live fleet marker is tapped
        if (activeInspectedFleet != null) {
            FleetUnitInspectorSheet(
                strings = strings,
                language = language,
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

        // Facility Inspector Bottom Sheet when a hospital / trauma center pin is tapped
        if (activeInspectedHospital != null) {
            HospitalFacilityInspectorSheet(
                strings = strings,
                language = language,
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
            language = language,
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
            strings = strings,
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
