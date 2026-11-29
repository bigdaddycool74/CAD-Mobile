package com.emeres.mobilecad.platform

import com.emeres.mobilecad.model.FleetUnitMarker
import com.emeres.mobilecad.model.ResourceStatus
import com.emeres.mobilecad.model.TacticalLayerConfig
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGAffineTransformMakeRotation
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRectMake
import platform.CoreLocation.CLLocationCoordinate2D
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.Foundation.NSNumber
import platform.MapKit.*
import platform.UIKit.*
import kotlin.math.PI

internal enum class TacticalPoiStyle(
    val fillR: Double,
    val fillG: Double,
    val fillB: Double,
    val borderR: Double,
    val borderG: Double,
    val borderB: Double,
    val sfSymbol: String,
    val denseOnly: Boolean
) {
    AED(0.04, 0.38, 0.27, 0.20, 0.83, 0.60, "bolt.heart.fill", true),
    HOSPITAL(0.08, 0.35, 0.20, 0.29, 0.87, 0.50, "cross.case.fill", false),
    ALPR(0.30, 0.11, 0.58, 0.75, 0.52, 0.99, "video.fill", false),
    PERIMETER_LABEL(0.11, 0.31, 0.72, 0.38, 0.65, 0.98, "shield.fill", false),
    SENSITIVE(0.47, 0.21, 0.06, 0.98, 0.75, 0.14, "building.2.fill", false),
    HYDRANT(0.05, 0.45, 0.56, 0.13, 0.83, 0.93, "drop.fill", true),
    HAZMAT(0.60, 0.20, 0.07, 0.98, 0.57, 0.24, "exclamationmark.triangle.fill", false),
    STAGING_LABEL(0.47, 0.27, 0.05, 0.98, 0.75, 0.14, "flame.fill", false)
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
    private val zoneOverlays = mutableMapOf<String, MKPolygon>()

    private var anchorLat: Double = 45.5632
    private var anchorLng: Double = -73.7013
    private var hasAnchor: Boolean = false

    fun fleetUnitForCallsign(callsign: String): FleetUnitMarker? = fleetCache[callsign]

    fun poiSpecForId(id: String): TacticalPoiSpec? = tacticalPoiMeta[id]

    fun syncFleetUnits(
        mapView: MKMapView,
        fleetUnits: List<FleetUnitMarker>,
        enabled: Boolean,
        loggedInUnitId: String,
        activeSosUnitIds: Set<String>
    ) {
        if (!enabled) {
            if (fleetAnnotations.isNotEmpty()) {
                mapView.removeAnnotations(fleetAnnotations.values.toList())
                fleetAnnotations.clear()
                fleetCache.clear()
            }
            return
        }

        val visibleUnits = fleetUnits.filter {
            !it.unitId.equals(loggedInUnitId, ignoreCase = true) &&
                it.unitId.uppercase() !in activeSosUnitIds
        }
        val activeIds = visibleUnits.map { it.unitId }.toSet()
        fleetAnnotations.keys.filter { it !in activeIds }.forEach { staleId ->
            fleetAnnotations.remove(staleId)?.let { mapView.removeAnnotation(it) }
            fleetCache.remove(staleId)
        }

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
                    setSubtitle("${unit.status.label(false).uppercase()} • ${unit.agencyLabel}")
                }
                fleetAnnotations[unit.unitId] = ann
                mapView.addAnnotation(ann)
            } else {
                val moved = prev == null ||
                    kotlin.math.abs(prev.lat - unit.lat) > 1e-7 ||
                    kotlin.math.abs(prev.lng - unit.lng) > 1e-7
                if (moved) {
                    // Smoothly animate position update without rebuilding annotation view
                    UIView.animateWithDuration(1.8) {
                        existing.setCoordinate(targetCoord)
                    }
                }
                val view = mapView.viewForAnnotation(existing)
                val img = view?.viewWithTag(2001L) as? UIImageView
                if (img != null && (prev == null || prev.headingDegrees != unit.headingDegrees)) {
                    UIView.animateWithDuration(0.35) {
                        img.setTransform(CGAffineTransformMakeRotation(unit.headingDegrees.toDouble() * PI / 180.0))
                    }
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

        // 3D Buildings & Traffic (only mutate when changed to prevent relayout storms)
        if (mapView.showsBuildings != config.buildings3dTraffic) {
            mapView.showsBuildings = config.buildings3dTraffic
        }
        if (mapView.showsTraffic != config.buildings3dTraffic) {
            mapView.showsTraffic = config.buildings3dTraffic
        }

        val hasLayoutBounds = mapView.bounds.useContents { size.width > 1.0 && size.height > 1.0 }
        val visibleRect = if (hasLayoutBounds) mapView.visibleMapRect else null
        val isZoomedWithin1500m = if (hasLayoutBounds) {
            mapView.region.useContents { span.latitudeDelta > 0.0 && span.latitudeDelta < 0.016 }
        } else {
            false
        }

        val desiredPois = mutableListOf<TacticalPoiSpec>()
        if (config.publicAeds) {
            desiredPois += listOf(
                TacticalPoiSpec("AED-1", TacticalPoiStyle.AED, "AED • Place Bell Lobby • 24/7", anchorLat - 0.0005, anchorLng - 0.0020),
                TacticalPoiSpec("AED-2", TacticalPoiStyle.AED, "AED • Métro Concorde", anchorLat + 0.0012, anchorLng - 0.0018),
                TacticalPoiSpec("AED-3", TacticalPoiStyle.AED, "AED • Centre Sportif", anchorLat + 0.0022, anchorLng + 0.0021)
            )
        }
        if (config.hospitalsTrauma) {
            desiredPois += listOf(
                TacticalPoiSpec("HOSP-1", TacticalPoiStyle.HOSPITAL, "Hôpital Cité-de-la-Santé • Level II Trauma", anchorLat + 0.0024, anchorLng + 0.0024),
                TacticalPoiSpec("HOSP-2", TacticalPoiStyle.HOSPITAL, "Hôpital du Sacré-Cœur • Level I Trauma", anchorLat - 0.0045, anchorLng - 0.0038)
            )
        }
        if (config.policePerimetersAlpr) {
            desiredPois += listOf(
                TacticalPoiSpec("ALPR-14", TacticalPoiStyle.ALPR, "ALPR-14 • Boul. de la Concorde", anchorLat + 0.0021, anchorLng + 0.0008),
                TacticalPoiSpec("CCTV-08", TacticalPoiStyle.ALPR, "CCTV-08 • Intersection", anchorLat + 0.0005, anchorLng + 0.0004),
                TacticalPoiSpec("PERIM-LBL", TacticalPoiStyle.PERIMETER_LABEL, "OUTER PERIMETER • CONTAINMENT", anchorLat + 0.0014, anchorLng - 0.0014)
            )
        }
        if (config.sensitivePremises) {
            desiredPois += listOf(
                TacticalPoiSpec("SENS-1", TacticalPoiStyle.SENSITIVE, "École secondaire • Sensitive Premises", anchorLat + 0.0011, anchorLng + 0.0022),
                TacticalPoiSpec("SENS-2", TacticalPoiStyle.SENSITIVE, "Garderie des Laurentides • Sensitive", anchorLat - 0.0019, anchorLng + 0.0016)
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
            desiredPois += listOf(
                TacticalPoiSpec("HAZ-1", TacticalPoiStyle.HAZMAT, "HAZMAT • Entrepôt Chimique • Knox Box", anchorLat + 0.0002, anchorLng - 0.0012),
                TacticalPoiSpec("STG-LBL", TacticalPoiStyle.STAGING_LABEL, "FIRE STAGING • SECTOR A", anchorLat + 0.0015, anchorLng - 0.0019)
            )
        }

        // Performance guardrail: filter dense layers (hydrants/AEDs) to visible viewport within ~1.5 km
        val filteredPois = desiredPois.filter { spec ->
            if (!spec.style.denseOnly) true
            else if (visibleRect == null || !isZoomedWithin1500m) false
            else {
                val pt = MKMapPointForCoordinate(CLLocationCoordinate2DMake(spec.lat, spec.lng))
                MKMapRectContainsPoint(visibleRect, pt)
            }
        }

        val desiredIds = filteredPois.map { it.id }.toSet()
        tacticalPoiAnnotations.keys.filter { it !in desiredIds }.forEach { staleId ->
            tacticalPoiAnnotations.remove(staleId)?.let { mapView.removeAnnotation(it) }
            tacticalPoiMeta.remove(staleId)
        }

        filteredPois.forEach { spec ->
            tacticalPoiMeta[spec.id] = spec
            if (!tacticalPoiAnnotations.containsKey(spec.id)) {
                val ann = MKPointAnnotation().apply {
                    setCoordinate(CLLocationCoordinate2DMake(spec.lat, spec.lng))
                    setTitle("TACTICAL_POI:${spec.id}")
                }
                tacticalPoiAnnotations[spec.id] = ann
                mapView.addAnnotation(ann)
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
        val reused = mapView.dequeueReusableAnnotationViewWithIdentifier("FleetUnitPin")
        val view = (reused ?: MKAnnotationView(annotation = annotation, reuseIdentifier = "FleetUnitPin")).apply {
            this.annotation = annotation
            canShowCallout = false
            setFrame(CGRectMake(0.0, 0.0, 152.0, 76.0))
            setCenterOffset(CGPointMake(0.0, -6.0))
            backgroundColor = UIColor.clearColor
            displayPriority = MKFeatureDisplayPriorityDefaultHigh
            layer.zPosition = 500.0
        }
        view.subviews.toList().forEach { (it as? UIView)?.removeFromSuperview() }

        val u = unit.unitId.uppercase()
        val assetName = when {
            u.startsWith("CAR") || u.startsWith("PD") || u.startsWith("POL") -> "marker_police"
            u.startsWith("ENG") || u.startsWith("LAD") || u.startsWith("FIRE") || u.startsWith("CHEF") -> "marker_fire"
            else -> "marker_ambulance"
        }

        val (pillBorder, statusTextColor) = when (unit.status) {
            ResourceStatus.ON_SCENE -> Pair(
                UIColor.colorWithRed(0.38, 0.65, 0.98, 0.9),
                UIColor.colorWithRed(0.58, 0.78, 1.0, 1.0)
            )
            ResourceStatus.EN_ROUTE, ResourceStatus.DISPATCHED -> Pair(
                UIColor.colorWithRed(0.96, 0.62, 0.04, 0.9),
                UIColor.colorWithRed(0.99, 0.83, 0.30, 1.0)
            )
            else -> Pair(
                UIColor.colorWithRed(0.13, 0.77, 0.37, 0.9),
                UIColor.colorWithRed(0.53, 0.94, 0.67, 1.0)
            )
        }

        val pillText = "${unit.unitId} • ${unit.status.label(false).uppercase()}"
        val pillWidth = (pillText.length * 6.8 + 18.0).coerceIn(96.0, 148.0)
        val pillX = (152.0 - pillWidth) / 2.0
        val pillView = UIView(frame = CGRectMake(pillX, 0.0, pillWidth, 22.0)).apply {
            backgroundColor = UIColor.colorWithRed(0.08, 0.11, 0.17, 0.92)
            layer.cornerRadius = 11.0
            layer.borderWidth = 1.2
            layer.borderColor = pillBorder.CGColor
            layer.shadowColor = UIColor.blackColor.CGColor
            layer.shadowOpacity = 0.45f
            layer.shadowRadius = 3.0
        }
        val label = UILabel(frame = CGRectMake(6.0, 1.0, pillWidth - 12.0, 20.0)).apply {
            text = pillText
            textColor = statusTextColor
            font = UIFont.boldSystemFontOfSize(10.5)
            textAlignment = NSTextAlignmentCenter
            adjustsFontSizeToFitWidth = true
            minimumScaleFactor = 0.75
        }
        pillView.addSubview(label)
        view.addSubview(pillView)

        val vehicleImg = UIImageView(frame = CGRectMake(54.0, 24.0, 44.0, 44.0)).apply {
            tag = 2001L
            image = UIImage.imageNamed(assetName)
            contentMode = UIViewContentMode.UIViewContentModeScaleAspectFit
            setTransform(CGAffineTransformMakeRotation(unit.headingDegrees.toDouble() * PI / 180.0))
        }
        view.addSubview(vehicleImg)
        return view
    }

    fun buildTacticalPoiAnnotationView(
        mapView: MKMapView,
        annotation: MKAnnotationProtocol,
        spec: TacticalPoiSpec
    ): MKAnnotationView {
        val reused = mapView.dequeueReusableAnnotationViewWithIdentifier("TacticalBadgePin")
        val pillWidth = (spec.label.length * 6.4 + 34.0).coerceIn(108.0, 224.0)
        val view = (reused ?: MKAnnotationView(annotation = annotation, reuseIdentifier = "TacticalBadgePin")).apply {
            this.annotation = annotation
            canShowCallout = false
            setFrame(CGRectMake(0.0, 0.0, pillWidth, 28.0))
            setCenterOffset(CGPointMake(0.0, -4.0))
            backgroundColor = UIColor.clearColor
            layer.zPosition = 200.0
        }
        view.subviews.toList().forEach { (it as? UIView)?.removeFromSuperview() }

        val st = spec.style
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
