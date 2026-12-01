package com.emeres.mobilecad.platform

import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.i18n.CadDictionary
import com.emeres.mobilecad.model.FleetUnitMarker
import com.emeres.mobilecad.model.HospitalFacility
import com.emeres.mobilecad.model.ResourceStatus
import com.emeres.mobilecad.model.TacticalLayerConfig
import com.emeres.mobilecad.ui.UnitAgency
import com.emeres.mobilecad.ui.UnitMarkerMetrics
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGAffineTransformConcat
import platform.CoreGraphics.CGAffineTransformMakeRotation
import platform.CoreGraphics.CGAffineTransformMakeScale
import platform.CoreGraphics.CGAffineTransformMakeTranslation
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.CoreLocation.CLLocationCoordinate2D
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.Foundation.NSNumber
import platform.MapKit.*
import platform.UIKit.*
import kotlin.math.PI

internal enum class TacticalZoomTier {
    ANY_ZOOM,
    WITHIN_2KM,
    WITHIN_1500M
}

internal enum class TacticalPoiStyle(
    val fillR: Double,
    val fillG: Double,
    val fillB: Double,
    val borderR: Double,
    val borderG: Double,
    val borderB: Double,
    val sfSymbol: String,
    val zoomTier: TacticalZoomTier
) {
    AED(0.04, 0.38, 0.27, 0.20, 0.83, 0.60, "bolt.heart.fill", TacticalZoomTier.WITHIN_1500M),
    HOSPITAL(0.08, 0.35, 0.20, 0.29, 0.87, 0.50, "cross.case.fill", TacticalZoomTier.ANY_ZOOM),
    ALPR(0.30, 0.11, 0.58, 0.75, 0.52, 0.99, "video.fill", TacticalZoomTier.WITHIN_2KM),
    PERIMETER_LABEL(0.11, 0.31, 0.72, 0.38, 0.65, 0.98, "shield.fill", TacticalZoomTier.ANY_ZOOM),
    SENSITIVE(0.47, 0.21, 0.06, 0.98, 0.75, 0.14, "building.2.fill", TacticalZoomTier.WITHIN_2KM),
    HYDRANT(0.05, 0.45, 0.56, 0.13, 0.83, 0.93, "drop.fill", TacticalZoomTier.WITHIN_1500M),
    HAZMAT(0.60, 0.20, 0.07, 0.98, 0.57, 0.24, "exclamationmark.triangle.fill", TacticalZoomTier.WITHIN_2KM),
    STAGING_LABEL(0.47, 0.27, 0.05, 0.98, 0.75, 0.14, "flame.fill", TacticalZoomTier.ANY_ZOOM)
}

internal data class TacticalPoiSpec(
    val id: String,
    val style: TacticalPoiStyle,
    val label: String,
    val lat: Double,
    val lng: Double
)

@OptIn(ExperimentalForeignApi::class)
internal class TacticalMapLayersController {
    private val fleetAnnotations = mutableMapOf<String, MKPointAnnotation>()
    private val fleetCache = mutableMapOf<String, FleetUnitMarker>()
    private val tacticalPoiAnnotations = mutableMapOf<String, MKPointAnnotation>()
    private val tacticalPoiMeta = mutableMapOf<String, TacticalPoiSpec>()
    private val hospitalCache = mutableMapOf<String, HospitalFacility>()
    private val zoneOverlays = mutableMapOf<String, MKPolygon>()

    private var anchorLat: Double = 45.5632
    private var anchorLng: Double = -73.7013
    private var hasAnchor: Boolean = false
    private var showSecondaryPoiLabels: Boolean = false
    private var lastFleetLanguage: AppLanguage = CadDictionary.activeLanguage
    private var lastPoiLanguage: AppLanguage = CadDictionary.activeLanguage
    private var lastActiveIncidentSeq: String? = null
    private var compactRoutineFleetPills: Boolean = false

    private val secondaryLabelStyles = setOf(
        TacticalPoiStyle.AED,
        TacticalPoiStyle.ALPR,
        TacticalPoiStyle.SENSITIVE,
        TacticalPoiStyle.HYDRANT
    )

    fun fleetUnitForCallsign(callsign: String): FleetUnitMarker? = fleetCache[callsign]

    fun poiSpecForId(id: String): TacticalPoiSpec? = tacticalPoiMeta[id]

    fun hospitalForPoiId(id: String): HospitalFacility? = hospitalCache[id]

    private fun isUnitAssignedToActiveIncident(unit: FleetUnitMarker): Boolean {
        val activeSeq = lastActiveIncidentSeq ?: return false
        return unit.activeIncident?.equals(activeSeq, ignoreCase = true) == true
    }

    private fun computeFleetRelativeBearing(headingDegrees: Float, mapHeading: Double): Double =
        (((headingDegrees.toDouble() - mapHeading) % 360.0) + 360.0) % 360.0

    private fun buildFleetVehicleTransform(
        relativeBearingDegrees: Double,
        mapPitch: Double,
        zoomScale: Double
    ) = CGAffineTransformConcat(
        CGAffineTransformMakeRotation(relativeBearingDegrees * PI / 180.0),
        CGAffineTransformMakeScale(zoomScale, zoomScale * UnitMarkerMetrics.roadPlaneScaleY(mapPitch))
    )

    private fun buildFleetShadowTransform(mapPitch: Double, zoomScale: Double) = run {
        val grounding = UnitMarkerMetrics.roadPlaneGroundingIntensity(mapPitch)
        val scaleY = UnitMarkerMetrics.roadPlaneScaleY(mapPitch)
        val sx = zoomScale * (0.94 + grounding * 0.14)
        val sy = zoomScale * scaleY * (0.68 - grounding * 0.12)
        val dy = grounding * 3.5
        CGAffineTransformConcat(
            CGAffineTransformMakeScale(sx, sy),
            CGAffineTransformMakeTranslation(0.0, dy)
        )
    }

    private fun buildFleetPillOffsetTransform(mapPitch: Double, zoomScale: Double) = run {
        val scaleY = UnitMarkerMetrics.roadPlaneScaleY(mapPitch)
        val dy = (((zoomScale * scaleY) - 1.0) * 12.0).coerceIn(-6.0, 6.0)
        CGAffineTransformMakeTranslation(0.0, dy)
    }

    fun syncFleetUnits(
        mapView: MKMapView,
        fleetUnits: List<FleetUnitMarker>,
        enabled: Boolean,
        showAllAgencies: Boolean,
        activeAgency: UnitAgency,
        activeIncidentSeq: String?,
        loggedInUnitId: String,
        activeSosUnitIds: Set<String>
    ) {
        val hasLayoutBounds = mapView.bounds.useContents { size.width > 1.0 && size.height > 1.0 }
        val latDelta = if (hasLayoutBounds) {
            mapView.region.useContents { span.latitudeDelta }
        } else {
            1.0
        }
        val isZoomedWithin2Km = hasLayoutBounds && latDelta > 0.0 && latDelta < 0.02
        val isZoomedWithin6Km = hasLayoutBounds && latDelta > 0.0 && latDelta < 0.06
        val canShowAssignedOnly = activeIncidentSeq != null && isZoomedWithin6Km

        if (!enabled || (!isZoomedWithin2Km && !canShowAssignedOnly)) {
            if (fleetAnnotations.isNotEmpty()) {
                mapView.removeAnnotations(fleetAnnotations.values.toList())
                fleetAnnotations.clear()
                fleetCache.clear()
            }
            return
        }

        val activeIncidentChanged = activeIncidentSeq != lastActiveIncidentSeq
        lastActiveIncidentSeq = activeIncidentSeq

        val compactNow = latDelta >= 0.013
        val compactChanged = compactNow != compactRoutineFleetPills
        compactRoutineFleetPills = compactNow

        val visibleUnits = fleetUnits.filter { unit ->
            val notSelf = !unit.unitId.equals(loggedInUnitId, ignoreCase = true)
            val notSosBeacon = unit.unitId.uppercase() !in activeSosUnitIds
            val isAssigned = isUnitAssignedToActiveIncident(unit)
            val matchesDiscipline = showAllAgencies ||
                TacticalLayerConfig.matchesDiscipline(unit.unitId, activeAgency.name)
            val passesZoomClutterGuard = isAssigned || (isZoomedWithin2Km && matchesDiscipline)
            notSelf && notSosBeacon && passesZoomClutterGuard
        }
        val currentLang = CadDictionary.activeLanguage
        val isFrench = currentLang == AppLanguage.FR
        val langChanged = currentLang != lastFleetLanguage
        lastFleetLanguage = currentLang
        if ((langChanged || compactChanged || activeIncidentChanged) && fleetAnnotations.isNotEmpty()) {
            mapView.removeAnnotations(fleetAnnotations.values.toList())
            fleetAnnotations.clear()
        }

        val activeIds = visibleUnits.map { it.unitId }.toSet()
        fleetAnnotations.keys.filter { it !in activeIds }.forEach { staleId ->
            fleetAnnotations.remove(staleId)?.let { mapView.removeAnnotation(it) }
            fleetCache.remove(staleId)
        }

        val pitch = mapView.camera.pitch
        val mapHeading = mapView.camera.heading
        val shadowAlpha = 0.22 + UnitMarkerMetrics.roadPlaneGroundingIntensity(pitch) * 0.40

        visibleUnits.forEach { unit ->
            if (!unit.lat.isFinite() || !unit.lng.isFinite()) return@forEach
            val prev = fleetCache[unit.unitId]
            fleetCache[unit.unitId] = unit
            val existing = fleetAnnotations[unit.unitId]
            val targetCoord = CLLocationCoordinate2DMake(unit.lat, unit.lng)
            if (existing == null) {
                val ann = MKPointAnnotation().apply {
                    setCoordinate(targetCoord)
                    setTitle("FLEET_UNIT:${unit.unitId}")
                    setSubtitle("${unit.status.label(isFrench).uppercase()} • ${unit.agencyLabel}")
                }
                fleetAnnotations[unit.unitId] = ann
                mapView.addAnnotation(ann)
            } else {
                val moved = prev == null ||
                    kotlin.math.abs(prev.lat - unit.lat) > 1e-7 ||
                    kotlin.math.abs(prev.lng - unit.lng) > 1e-7
                if (moved) {
                    existing.setCoordinate(targetCoord)
                }
                val view = mapView.viewForAnnotation(existing)
                val img = view?.viewWithTag(2001L) as? UIImageView
                val pill = view?.viewWithTag(2002L)
                val shadow = view?.viewWithTag(2003L)
                if (img != null) {
                    val isAssigned = isUnitAssignedToActiveIncident(unit)
                    val zoomScale = UnitMarkerMetrics.fleetScaleForLatDelta(latDelta, isAssigned)
                    val relBearing = computeFleetRelativeBearing(unit.headingDegrees, mapHeading)
                    val vTransform = buildFleetVehicleTransform(relBearing, pitch, zoomScale)
                    val sTransform = buildFleetShadowTransform(pitch, zoomScale)
                    val pTransform = buildFleetPillOffsetTransform(pitch, zoomScale)
                    UIView.animateWithDuration(
                        duration = UnitMarkerMetrics.BEARING_ANIMATION_SEC,
                        delay = 0.0,
                        options = UIViewAnimationOptionCurveEaseInOut or
                            UIViewAnimationOptionAllowUserInteraction or
                            UIViewAnimationOptionBeginFromCurrentState,
                        animations = {
                            img.setTransform(vTransform)
                            shadow?.let {
                                it.setTransform(sTransform)
                                it.alpha = shadowAlpha
                            }
                            pill?.setTransform(pTransform)
                        },
                        completion = null
                    )
                }
            }
        }
    }

    fun syncTacticalLayers(
        mapView: MKMapView,
        config: TacticalLayerConfig,
        unitLat: Double,
        unitLng: Double
    ) {
        if (!unitLat.isFinite() || !unitLng.isFinite()) return
        if (!hasAnchor ||
            kotlin.math.abs(unitLat - anchorLat) > 0.02 ||
            kotlin.math.abs(unitLng - anchorLng) > 0.02
        ) {
            anchorLat = unitLat
            anchorLng = unitLng
            hasAnchor = true
        }

        // Auto-flatten 3D building extrusions whenever tactical polygon layers are ON
        // so dashed containment/staging polygons are never clipped by 3D walls, while preserving live traffic
        val hasActiveTacticalPolygons = config.policePerimetersAlpr || config.hazmatPreFire
        val wantBuildings = config.buildings3dTraffic && !hasActiveTacticalPolygons
        val wantTraffic = config.buildings3dTraffic
        if (mapView.showsBuildings != wantBuildings) {
            mapView.showsBuildings = wantBuildings
        }
        if (mapView.showsTraffic != wantTraffic) {
            mapView.showsTraffic = wantTraffic
        }

        val hasLayoutBounds = mapView.bounds.useContents { size.width > 1.0 && size.height > 1.0 }
        val visibleRect = if (hasLayoutBounds) mapView.visibleMapRect else null
        val latDelta = if (hasLayoutBounds) {
            mapView.region.useContents { span.latitudeDelta }
        } else {
            1.0
        }
        val isZoomedWithin2Km = hasLayoutBounds && latDelta > 0.0 && latDelta < 0.02
        val isZoomedWithin1500m = hasLayoutBounds && latDelta > 0.0 && latDelta < 0.015
        val closeLabelsNow = hasLayoutBounds && latDelta > 0.0 && latDelta < 0.010
        val labelModeChanged = closeLabelsNow != showSecondaryPoiLabels
        showSecondaryPoiLabels = closeLabelsNow

        val currentLang = CadDictionary.activeLanguage
        val poiLangChanged = currentLang != lastPoiLanguage
        lastPoiLanguage = currentLang

        val desiredPois = mutableListOf<TacticalPoiSpec>()
        if (config.publicAeds) {
            val aedPrefix = CadDictionary.getForLanguage(currentLang, "POI_AED_PREFIX")
            desiredPois += listOf(
                TacticalPoiSpec("AED-1", TacticalPoiStyle.AED, "$aedPrefix • Place Bell • 24/7", anchorLat - 0.0005, anchorLng - 0.0020),
                TacticalPoiSpec("AED-2", TacticalPoiStyle.AED, "$aedPrefix • Métro Concorde", anchorLat + 0.0012, anchorLng - 0.0018),
                TacticalPoiSpec("AED-3", TacticalPoiStyle.AED, "$aedPrefix • Centre Sportif", anchorLat + 0.0022, anchorLng + 0.0021)
            )
        }
        hospitalCache.clear()
        if (config.hospitalsTrauma) {
            val edOpenLabel = CadDictionary.getForLanguage(currentLang, "HOSP_ED_OPEN")
            val l2Trauma = CadDictionary.getForLanguage(currentLang, "HOSP_TRAUMA_L2")
            val l1Trauma = CadDictionary.getForLanguage(currentLang, "HOSP_TRAUMA_L1")
            val hospitals = listOf(
                HospitalFacility(
                    id = "HOSP-1",
                    name = "Hôpital Cité-de-la-Santé",
                    designation = l2Trauma,
                    edStatus = edOpenLabel,
                    lat = anchorLat + 0.0240,
                    lng = anchorLng + 0.0180
                ),
                HospitalFacility(
                    id = "HOSP-2",
                    name = "Hôpital du Sacré-Cœur",
                    designation = l1Trauma,
                    edStatus = edOpenLabel,
                    lat = anchorLat - 0.0280,
                    lng = anchorLng - 0.0140
                )
            )
            hospitals.forEach { h ->
                hospitalCache[h.id] = h
                desiredPois += TacticalPoiSpec(
                    id = h.id,
                    style = TacticalPoiStyle.HOSPITAL,
                    label = "${h.name} • ${h.designation}",
                    lat = h.lat,
                    lng = h.lng
                )
            }
        }
        if (config.policePerimetersAlpr) {
            val perimLabel = CadDictionary.getForLanguage(currentLang, "POI_PERIMETER_LABEL")
            desiredPois += listOf(
                TacticalPoiSpec("ALPR-14", TacticalPoiStyle.ALPR, "ALPR-14 • Boul. de la Concorde", anchorLat + 0.0021, anchorLng + 0.0008),
                TacticalPoiSpec("CCTV-08", TacticalPoiStyle.ALPR, "CCTV-08 • Intersection", anchorLat + 0.0005, anchorLng + 0.0004),
                TacticalPoiSpec("PERIM-LBL", TacticalPoiStyle.PERIMETER_LABEL, perimLabel, anchorLat + 0.0014, anchorLng - 0.0014)
            )
        }
        if (config.sensitivePremises) {
            val sensitiveShort = CadDictionary.getForLanguage(currentLang, "POI_SENSITIVE_SHORT")
            desiredPois += listOf(
                TacticalPoiSpec("SENS-1", TacticalPoiStyle.SENSITIVE, "École secondaire • $sensitiveShort", anchorLat + 0.0011, anchorLng + 0.0022),
                TacticalPoiSpec("SENS-2", TacticalPoiStyle.SENSITIVE, "Garderie des Laurentides • $sensitiveShort", anchorLat - 0.0019, anchorLng + 0.0016)
            )
        }
        if (config.fireHydrants) {
            desiredPois += listOf(
                TacticalPoiSpec("H-402", TacticalPoiStyle.HYDRANT, "H-402 • 1200 GPM", anchorLat + 0.0019, anchorLng - 0.0006),
                TacticalPoiSpec("H-405", TacticalPoiStyle.HYDRANT, "H-405 • 1050 GPM", anchorLat - 0.0007, anchorLng + 0.0007),
                TacticalPoiSpec("H-411", TacticalPoiStyle.HYDRANT, "H-411 • 1500 GPM", anchorLat + 0.0008, anchorLng - 0.0023)
            )
        }
        if (config.hazmatPreFire) {
            val hazmatLabel = CadDictionary.getForLanguage(currentLang, "POI_HAZMAT_LABEL")
            val stagingLabel = CadDictionary.getForLanguage(currentLang, "POI_STAGING_LABEL")
            desiredPois += listOf(
                TacticalPoiSpec("HAZ-1", TacticalPoiStyle.HAZMAT, hazmatLabel, anchorLat + 0.0002, anchorLng - 0.0012),
                TacticalPoiSpec("STG-LBL", TacticalPoiStyle.STAGING_LABEL, stagingLabel, anchorLat + 0.0015, anchorLng - 0.0019)
            )
        }

        // Enforce zoom-level visibility thresholds to prevent pin overlap when zoomed out
        val filteredPois = desiredPois.filter { spec ->
            when (spec.style.zoomTier) {
                TacticalZoomTier.ANY_ZOOM -> true
                TacticalZoomTier.WITHIN_2KM -> isZoomedWithin2Km
                TacticalZoomTier.WITHIN_1500M -> {
                    if (visibleRect == null || !isZoomedWithin1500m) false
                    else {
                        val pt = MKMapPointForCoordinate(CLLocationCoordinate2DMake(spec.lat, spec.lng))
                        MKMapRectContainsPoint(visibleRect, pt)
                    }
                }
            }
        }

        val desiredIds = filteredPois.map { it.id }.toSet()
        tacticalPoiAnnotations.keys.filter { it !in desiredIds }.forEach { staleId ->
            tacticalPoiAnnotations.remove(staleId)?.let { mapView.removeAnnotation(it) }
            tacticalPoiMeta.remove(staleId)
        }

        filteredPois.forEach { spec ->
            tacticalPoiMeta[spec.id] = spec
            val existing = tacticalPoiAnnotations[spec.id]
            if (existing == null) {
                val ann = MKPointAnnotation().apply {
                    setCoordinate(CLLocationCoordinate2DMake(spec.lat, spec.lng))
                    setTitle("TACTICAL_POI:${spec.id}")
                }
                tacticalPoiAnnotations[spec.id] = ann
                mapView.addAnnotation(ann)
            } else if (poiLangChanged || (labelModeChanged && spec.style in secondaryLabelStyles)) {
                // Rebuild POI annotation view when language changes or crossing icon-only <-> label zoom threshold
                mapView.removeAnnotation(existing)
                mapView.addAnnotation(existing)
            } else {
                // Re-apply horizontal viewport safe-margin offset after camera pan/zoom
                mapView.viewForAnnotation(existing)?.let { v ->
                    val pillW = v.frame.useContents { size.width }
                    val safeDx = computeSafeHorizontalOffset(mapView, spec.lat, spec.lng, pillW)
                    v.setCenterOffset(CGPointMake(safeDx, -4.0))
                }
            }
        }

        // Sync Polygon Zones (Police Perimeter & Fire Staging)
        syncZonePolygon(
            mapView = mapView,
            key = "TACTICAL_ZONE:POLICE_PERIMETER",
            enabled = config.policePerimetersAlpr,
            points = listOf(
                (anchorLat + 0.0020) to (anchorLng - 0.0024),
                (anchorLat + 0.0020) to (anchorLng - 0.0002),
                (anchorLat - 0.0004) to (anchorLng - 0.0002),
                (anchorLat - 0.0004) to (anchorLng - 0.0024)
            )
        )
        syncZonePolygon(
            mapView = mapView,
            key = "TACTICAL_ZONE:FIRE_STAGING",
            enabled = config.hazmatPreFire,
            points = listOf(
                (anchorLat + 0.0020) to (anchorLng - 0.0028),
                (anchorLat + 0.0020) to (anchorLng - 0.0010),
                (anchorLat + 0.0008) to (anchorLng - 0.0010),
                (anchorLat + 0.0008) to (anchorLng - 0.0028)
            )
        )
    }

    private fun syncZonePolygon(
        mapView: MKMapView,
        key: String,
        enabled: Boolean,
        points: List<Pair<Double, Double>>
    ) {
        if (!enabled) {
            zoneOverlays.remove(key)?.let { mapView.removeOverlay(it) }
            return
        }
        if (zoneOverlays.containsKey(key)) return
        val polygon = memScoped {
            val coords = allocArray<CLLocationCoordinate2D>(points.size)
            points.forEachIndexed { i, (lat, lng) ->
                coords[i].latitude = lat
                coords[i].longitude = lng
            }
            MKPolygon.polygonWithCoordinates(coords, count = points.size.toULong()).apply {
                setTitle(key)
            }
        }
        zoneOverlays[key] = polygon
        mapView.addOverlay(polygon)
    }

    fun buildFleetUnitAnnotationView(
        mapView: MKMapView,
        annotation: MKAnnotationProtocol,
        unit: FleetUnitMarker
    ): MKAnnotationView {
        val isAssigned = isUnitAssignedToActiveIncident(unit)
        val hasLayoutBounds = mapView.bounds.useContents { size.width > 1.0 && size.height > 1.0 }
        val latDelta = if (hasLayoutBounds) {
            mapView.region.useContents { span.latitudeDelta }.coerceAtLeast(0.001)
        } else {
            0.01
        }
        val pitch = mapView.camera.pitch
        val mapHeading = mapView.camera.heading
        val zoomScale = UnitMarkerMetrics.fleetScaleForLatDelta(latDelta, isAssigned)
        val grounding = UnitMarkerMetrics.roadPlaneGroundingIntensity(pitch)
        val relBearing = computeFleetRelativeBearing(unit.headingDegrees, mapHeading)

        val view = MKAnnotationView(annotation = annotation, reuseIdentifier = null).apply {
            canShowCallout = false
            setFrame(CGRectMake(0.0, 0.0, 156.0, 88.0))
            setCenterOffset(CGPointMake(0.0, 14.0))
            backgroundColor = UIColor.clearColor
            displayPriority = if (isAssigned) {
                MKFeatureDisplayPriorityDefaultHigh
            } else {
                MKFeatureDisplayPriorityDefaultLow
            }
            layer.zPosition = if (isAssigned) 650.0 else 500.0
        }

        val u = unit.unitId.uppercase()
        val assetName = when {
            u.startsWith("CAR") || u.startsWith("PD") || u.startsWith("POL") -> "marker_police"
            u.startsWith("ENG") || u.startsWith("LAD") || u.startsWith("FIRE") || u.startsWith("CHEF") -> "marker_fire"
            else -> "marker_ambulance"
        }

        val (pillBorder, statusAccentColor) = when (unit.status) {
            ResourceStatus.ON_SCENE -> Pair(
                UIColor.colorWithRed(0.38, 0.65, 0.98, 0.94),
                UIColor.colorWithRed(0.58, 0.78, 1.0, 1.0)
            )
            ResourceStatus.EN_ROUTE, ResourceStatus.DISPATCHED -> Pair(
                UIColor.colorWithRed(0.96, 0.62, 0.04, 0.94),
                UIColor.colorWithRed(0.99, 0.83, 0.30, 1.0)
            )
            else -> Pair(
                UIColor.colorWithRed(0.13, 0.77, 0.37, 0.94),
                UIColor.colorWithRed(0.53, 0.94, 0.67, 1.0)
            )
        }

        // Soft road-plane ground shadow and subtle status halo beneath the fleet vehicle puck
        val groundShadow = UIView(frame = CGRectMake(54.0, 10.0, 48.0, 48.0)).apply {
            tag = 2003L
            backgroundColor = UIColor.colorWithRed(0.02, 0.04, 0.08, 0.50)
            layer.cornerRadius = 24.0
            layer.borderWidth = 1.2
            layer.borderColor = pillBorder.CGColor
            layer.shadowColor = UIColor.blackColor.CGColor
            layer.shadowOpacity = 0.55f
            layer.shadowRadius = 5.0
            layer.shadowOffset = CGSizeMake(0.0, 1.5)
            alpha = 0.22 + grounding * 0.40
            setTransform(buildFleetShadowTransform(pitch, zoomScale))
        }
        view.addSubview(groundShadow)

        val vehicleImg = UIImageView(frame = CGRectMake(56.0, 6.0, 44.0, 44.0)).apply {
            tag = 2001L
            image = UIImage.imageNamed(assetName)
            contentMode = UIViewContentMode.UIViewContentModeScaleAspectFit
            setTransform(buildFleetVehicleTransform(relBearing, pitch, zoomScale))
        }
        view.addSubview(vehicleImg)

        // Upright, horizontal, high-contrast callsign pill directly underneath the vehicle marker
        val isFrench = CadDictionary.activeLanguage == AppLanguage.FR
        val showCompactPill = compactRoutineFleetPills && !isAssigned
        val pillText = if (showCompactPill) {
            unit.unitId
        } else {
            "${unit.unitId} • ${unit.status.label(isFrench).uppercase()}"
        }
        val pillWidth = if (showCompactPill) {
            (pillText.length * 8.0 + 20.0).coerceIn(56.0, 96.0)
        } else {
            (pillText.length * 6.8 + 20.0).coerceIn(96.0, 150.0)
        }
        val pillX = (156.0 - pillWidth) / 2.0
        val pillView = UIView(frame = CGRectMake(pillX, 56.0, pillWidth, 22.0)).apply {
            tag = 2002L
            backgroundColor = UIColor.colorWithRed(0.06, 0.09, 0.15, 0.95)
            layer.cornerRadius = 11.0
            layer.borderWidth = if (isAssigned) 1.6 else 1.2
            layer.borderColor = pillBorder.CGColor
            layer.shadowColor = UIColor.blackColor.CGColor
            layer.shadowOpacity = 0.52f
            layer.shadowRadius = 3.5
            setTransform(buildFleetPillOffsetTransform(pitch, zoomScale))
        }
        val label = UILabel(frame = CGRectMake(6.0, 1.0, pillWidth - 12.0, 20.0)).apply {
            text = pillText
            textColor = if (showCompactPill) UIColor.whiteColor else statusAccentColor
            font = UIFont.boldSystemFontOfSize(10.5)
            textAlignment = NSTextAlignmentCenter
            adjustsFontSizeToFitWidth = true
            minimumScaleFactor = 0.75
        }
        pillView.addSubview(label)
        view.addSubview(pillView)
        return view
    }

    private fun computeSafeHorizontalOffset(
        mapView: MKMapView,
        lat: Double,
        lng: Double,
        pillWidth: Double
    ): Double {
        val mapWidth = mapView.bounds.useContents { size.width }
        if (mapWidth <= 40.0) return 0.0
        val ptX = mapView.convertCoordinate(
            CLLocationCoordinate2DMake(lat, lng),
            toPointToView = mapView
        ).useContents { x }
        val safeMargin = 16.0
        val halfW = pillWidth / 2.0
        var dx = 0.0
        val rightOverflow = (ptX + halfW) - (mapWidth - safeMargin)
        if (rightOverflow > 0.0) {
            dx -= rightOverflow
        }
        val leftOverflow = safeMargin - (ptX - halfW + dx)
        if (leftOverflow > 0.0) {
            dx += leftOverflow
        }
        return dx.coerceIn(-halfW + 14.0, halfW - 14.0)
    }

    fun buildTacticalPoiAnnotationView(
        mapView: MKMapView,
        annotation: MKAnnotationProtocol,
        spec: TacticalPoiSpec
    ): MKAnnotationView {
        val st = spec.style
        val iconOnly = st in secondaryLabelStyles && !showSecondaryPoiLabels
        if (iconOnly) {
            val badgeSize = 26.0
            val view = MKAnnotationView(annotation = annotation, reuseIdentifier = null).apply {
                canShowCallout = false
                setFrame(CGRectMake(0.0, 0.0, badgeSize, badgeSize))
                setCenterOffset(CGPointMake(0.0, -4.0))
                backgroundColor = UIColor.clearColor
                displayPriority = MKFeatureDisplayPriorityDefaultLow
                layer.zPosition = 200.0
            }
            val circle = UIView(frame = CGRectMake(0.0, 0.0, badgeSize, badgeSize)).apply {
                backgroundColor = UIColor.colorWithRed(st.fillR, st.fillG, st.fillB, 0.94)
                layer.cornerRadius = badgeSize / 2.0
                layer.borderWidth = 1.2
                layer.borderColor = UIColor.colorWithRed(st.borderR, st.borderG, st.borderB, 0.95).CGColor
                layer.shadowColor = UIColor.blackColor.CGColor
                layer.shadowOpacity = 0.35f
                layer.shadowRadius = 2.5
            }
            val icon = UIImageView(frame = CGRectMake(6.0, 6.0, 14.0, 14.0)).apply {
                image = UIImage.systemImageNamed(st.sfSymbol)
                tintColor = UIColor.whiteColor
                contentMode = UIViewContentMode.UIViewContentModeScaleAspectFit
            }
            circle.addSubview(icon)
            view.addSubview(circle)
            return view
        }

        val pillWidth = (spec.label.length * 6.4 + 34.0).coerceIn(108.0, 212.0)
        val safeDx = computeSafeHorizontalOffset(mapView, spec.lat, spec.lng, pillWidth)
        val view = MKAnnotationView(annotation = annotation, reuseIdentifier = null).apply {
            canShowCallout = false
            setFrame(CGRectMake(0.0, 0.0, pillWidth, 28.0))
            setCenterOffset(CGPointMake(safeDx, -4.0))
            backgroundColor = UIColor.clearColor
            displayPriority = MKFeatureDisplayPriorityDefaultLow
            layer.zPosition = 200.0
        }

        val pill = UIView(frame = CGRectMake(0.0, 0.0, pillWidth, 26.0)).apply {
            backgroundColor = UIColor.colorWithRed(st.fillR, st.fillG, st.fillB, 0.94)
            layer.cornerRadius = 13.0
            layer.borderWidth = 1.2
            layer.borderColor = UIColor.colorWithRed(st.borderR, st.borderG, st.borderB, 0.95).CGColor
            layer.shadowColor = UIColor.blackColor.CGColor
            layer.shadowOpacity = 0.4f
            layer.shadowRadius = 3.0
        }
        val icon = UIImageView(frame = CGRectMake(8.0, 6.0, 14.0, 14.0)).apply {
            image = UIImage.systemImageNamed(st.sfSymbol)
            tintColor = UIColor.whiteColor
            contentMode = UIViewContentMode.UIViewContentModeScaleAspectFit
        }
        val lbl = UILabel(frame = CGRectMake(26.0, 2.0, pillWidth - 32.0, 22.0)).apply {
            text = spec.label
            textColor = UIColor.whiteColor
            font = UIFont.boldSystemFontOfSize(10.5)
            textAlignment = NSTextAlignmentLeft
            adjustsFontSizeToFitWidth = true
            minimumScaleFactor = 0.75
        }
        pill.addSubview(icon)
        pill.addSubview(lbl)
        view.addSubview(pill)
        return view
    }

    fun rendererForZonePolygon(polygon: MKPolygon): MKPolygonRenderer {
        val isPolice = polygon.title == "TACTICAL_ZONE:POLICE_PERIMETER"
        return MKPolygonRenderer(polygon = polygon).apply {
            fillColor = if (isPolice) {
                UIColor.colorWithRed(0.15, 0.39, 0.92, 0.18)
            } else {
                UIColor.colorWithRed(0.96, 0.62, 0.04, 0.20)
            }
            strokeColor = if (isPolice) {
                UIColor.colorWithRed(0.38, 0.65, 0.98, 0.95)
            } else {
                UIColor.colorWithRed(0.98, 0.75, 0.14, 0.95)
            }
            lineWidth = 2.5
            lineDashPattern = listOf(NSNumber(int = 8), NSNumber(int = 6))
        }
    }
}
