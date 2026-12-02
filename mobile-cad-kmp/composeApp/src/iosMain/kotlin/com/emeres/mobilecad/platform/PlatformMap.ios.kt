package com.emeres.mobilecad.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.i18n.CadDictionary
import com.emeres.mobilecad.i18n.LocalCadDictionary
import com.emeres.mobilecad.model.FleetUnitMarker
import com.emeres.mobilecad.model.HospitalFacility
import com.emeres.mobilecad.model.NavigationPreference
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.model.RouteStepInfo
import com.emeres.mobilecad.model.SosAlert
import com.emeres.mobilecad.model.TacticalLayerConfig
import com.emeres.mobilecad.model.TurnDirection
import com.emeres.mobilecad.model.extractStreetName
import com.emeres.mobilecad.model.parseTurnDirection
import com.emeres.mobilecad.ui.UnitAgency
import com.emeres.mobilecad.ui.UnitMarkerMetrics
import com.emeres.mobilecad.ui.resolveUnitAgency
import com.emeres.mobilecad.ui.resolveUnitMarkerAssetName
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.readValue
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
import platform.Foundation.NSMakeRange
import platform.Foundation.NSURL
import platform.MapKit.*
import platform.QuartzCore.CABasicAnimation
import platform.QuartzCore.CAGradientLayer
import platform.QuartzCore.CAShapeLayer
import platform.UIKit.*
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.time.TimeMark
import kotlin.time.TimeSource

@OptIn(ExperimentalForeignApi::class)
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
    var mapViewRef by remember { mutableStateOf<MKMapView?>(null) }
    var activePolyline by remember { mutableStateOf<MKPolyline?>(null) }
    var activeDirections by remember { mutableStateOf<MKDirections?>(null) }
    var routeRequestSeq by remember { mutableStateOf(0) }
    val tacticalController = remember { TacticalMapLayersController() }

    val currentIncidents by rememberUpdatedState(incidents)
    val currentSosAlerts by rememberUpdatedState(activeSosAlerts)
    val currentFleetUnits by rememberUpdatedState(fleetUnits)
    val currentLayerConfig by rememberUpdatedState(layerConfig)
    val currentUnitId by rememberUpdatedState(unitId)
    val currentUnitAgency by rememberUpdatedState(unitAgency)
    val currentUnitLat by rememberUpdatedState(unitLat)
    val currentUnitLng by rememberUpdatedState(unitLng)
    val currentBearing by rememberUpdatedState(unitBearingDegrees)
    val currentBestRouteActive by rememberUpdatedState(bestRouteActive)
    val currentIsOverviewMode by rememberUpdatedState(isOverviewMode)
    val currentChaseCameraActive by rememberUpdatedState(chaseCameraActive)
    val currentIs3dCameraEnabled by rememberUpdatedState(is3dCameraEnabled)
    val currentIsNavigating by rememberUpdatedState(bestRouteActive && !isOverviewMode)
    val currentOnIncidentPinSelected by rememberUpdatedState(onIncidentPinSelected)
    val currentOnSosBeaconSelected by rememberUpdatedState(onSosBeaconSelected)
    val currentOnFleetUnitSelected by rememberUpdatedState(onFleetUnitSelected)
    val currentOnHospitalSelected by rememberUpdatedState(onHospitalSelected)
    val currentOnOffscreenSosChanged by rememberUpdatedState(onOffscreenSosChanged)
    val currentOnRouteCalculated by rememberUpdatedState(onRouteCalculated)

    val unitAnnotation = remember { MKPointAnnotation() }
    val incidentAnnotations = remember { mutableListOf<MKPointAnnotation>() }
    val sosAnnotations = remember { mutableMapOf<String, MKPointAnnotation>() }
    var lastRenderedIncidents by remember { mutableStateOf<List<ResponseIncident>>(emptyList()) }
    var lastRenderedIncidentLanguage by remember { mutableStateOf<AppLanguage?>(null) }
    var lastRenderedSosAlerts by remember { mutableStateOf<List<SosAlert>>(emptyList()) }
    var lastZoomLevel by remember { mutableStateOf(zoomLevel) }
    var lastCenterTrigger by remember { mutableStateOf(centerTrigger) }
    var lastFocusSosTrigger by remember { mutableStateOf(focusSosTrigger) }
    var lastRenderedUnitKey by remember { mutableStateOf("") }
    var lastAppliedRelativeBearing by remember { mutableStateOf(-999.0) }
    var lastAppliedPitch by remember { mutableStateOf(-1.0) }
    var lastAppliedZoomScale by remember { mutableStateOf(-1.0) }
    var smoothedHeadingDegrees by remember { mutableStateOf<Double?>(null) }
    var wasChaseCameraActive by remember { mutableStateOf(false) }
    var userPannedDuringChase by remember { mutableStateOf(false) }
    var lastProgrammaticCameraMark by remember { mutableStateOf<TimeMark?>(null) }
    var lastHandledChaseCenterTrigger by remember { mutableStateOf(centerTrigger) }
    var lastAppliedIdle3dState by remember { mutableStateOf<Boolean?>(null) }
    var wasRouteActive by remember { mutableStateOf(false) }

    fun computeRelativeBearing(bearingDegrees: Float, mapHeading: Double): Double =
        (((bearingDegrees.toDouble() - mapHeading) % 360.0) + 360.0) % 360.0

    // Road-plane directional ring rotates smoothly to travel bearing and foreshortens onto the road plane
    fun buildRingPerspectiveTransform(
        relativeBearingDegrees: Double,
        mapPitch: Double,
        zoomScale: Double
    ) = CGAffineTransformConcat(
        CGAffineTransformMakeRotation(relativeBearingDegrees * PI / 180.0),
        CGAffineTransformMakeScale(zoomScale, zoomScale * UnitMarkerMetrics.roadPlaneScaleY(mapPitch) * 0.72)
    )

    // Upright 3D isometric vehicle (facing ~45 deg NE) scales cleanly around its undercarriage
    fun buildVehicleScaleTransform(zoomScale: Double) =
        CGAffineTransformMakeScale(zoomScale, zoomScale)

    fun buildGroundShadowTransform(mapPitch: Double, zoomScale: Double) = run {
        val grounding = UnitMarkerMetrics.roadPlaneGroundingIntensity(mapPitch)
        val scaleY = UnitMarkerMetrics.roadPlaneScaleY(mapPitch)
        val sx = zoomScale * (0.96 + grounding * 0.12)
        val sy = zoomScale * scaleY * (0.58 - grounding * 0.08)
        val dy = grounding * 2.5
        CGAffineTransformConcat(
            CGAffineTransformMakeScale(sx, sy),
            CGAffineTransformMakeTranslation(0.0, dy)
        )
    }

    fun buildPillOffsetTransform(mapPitch: Double, zoomScale: Double) = run {
        val scaleY = UnitMarkerMetrics.roadPlaneScaleY(mapPitch)
        val dy = (((zoomScale * scaleY) - 1.0) * 12.0).coerceIn(-5.0, 6.0)
        CGAffineTransformMakeTranslation(0.0, dy)
    }

    fun applyVehiclePerspective(mv: MKMapView, animated: Boolean) {
        val unitView = mv.viewForAnnotation(unitAnnotation) ?: return
        val ringView = unitView.viewWithTag(1001L) ?: return
        val pillView = unitView.viewWithTag(1002L)
        val groundShadow = unitView.viewWithTag(1003L)
        val vehicleImg = unitView.viewWithTag(1004L)
        val pitch = mv.camera.pitch
        val relBearing = computeRelativeBearing(currentBearing, mv.camera.heading)
        val zoomScale = UnitMarkerMetrics.ownshipScaleForCameraDistance(
            cameraDistanceMeters = mv.camera.centerCoordinateDistance,
            isNavigating = currentIsNavigating
        )
        val bearingDelta = kotlin.math.abs(
            UnitMarkerMetrics.shortestAngleDeltaDegrees(lastAppliedRelativeBearing.toFloat(), relBearing.toFloat())
        )
        val bearingChanged = lastAppliedRelativeBearing < -500.0 || bearingDelta >= 0.8f
        val pitchChanged = kotlin.math.abs(pitch - lastAppliedPitch) >= 1.5
        val scaleChanged = kotlin.math.abs(zoomScale - lastAppliedZoomScale) >= 0.02
        if (!bearingChanged && !pitchChanged && !scaleChanged) return

        lastAppliedRelativeBearing = relBearing
        lastAppliedPitch = pitch
        lastAppliedZoomScale = zoomScale

        val ringTransform = buildRingPerspectiveTransform(relBearing, pitch, zoomScale)
        val vehicleTransform = buildVehicleScaleTransform(zoomScale)
        val shadowTransform = buildGroundShadowTransform(pitch, zoomScale)
        val shadowAlpha = 0.28 + UnitMarkerMetrics.roadPlaneGroundingIntensity(pitch) * 0.36
        val pillTransform = buildPillOffsetTransform(pitch, zoomScale)

        val applyBlock = {
            ringView.setTransform(ringTransform)
            vehicleImg?.setTransform(vehicleTransform)
            groundShadow?.let {
                it.setTransform(shadowTransform)
                it.alpha = shadowAlpha
            }
            pillView?.setTransform(pillTransform)
        }

        if (!animated) {
            applyBlock()
        } else {
            UIView.animateWithDuration(
                duration = UnitMarkerMetrics.BEARING_ANIMATION_SEC,
                delay = 0.0,
                options = UIViewAnimationOptionCurveEaseInOut or
                    UIViewAnimationOptionAllowUserInteraction or
                    UIViewAnimationOptionBeginFromCurrentState,
                animations = {
                    applyBlock()
                },
                completion = null
            )
        }
    }

    fun buildUnitAnnotationView(annotation: MKAnnotationProtocol): MKAnnotationView {
        val frameWidth = 132.0
        val frameHeight = 96.0
        val vehicleSize = UnitMarkerMetrics.OWNSHIP_VEHICLE_SIZE_PT // 48.0 pt
        val vehicleTop = 8.0
        // Anchor MKAnnotationView.centerOffset to the 3D vehicle's road-contact/undercarriage point (~70% down)
        val roadAnchorY = vehicleTop + vehicleSize * UnitMarkerMetrics.ROAD_CONTACT_ANCHOR_Y_FRACTION
        val anchorCenterOffsetY = (frameHeight / 2.0) - roadAnchorY

        val view = MKAnnotationView(annotation = annotation, reuseIdentifier = "UnitMarker3D").apply {
            canShowCallout = false
            setFrame(CGRectMake(0.0, 0.0, frameWidth, frameHeight))
            setCenterOffset(CGPointMake(0.0, anchorCenterOffsetY))
            backgroundColor = UIColor.clearColor
            displayPriority = MKFeatureDisplayPriorityRequired
            zPriority = MKAnnotationViewZPriorityMax
            layer.zPosition = 1000.0
        }

        val agency = currentUnitAgency
        val assetName = resolveUnitMarkerAssetName(agency)

        val initPitch = mapViewRef?.camera?.pitch ?: 0.0
        val initHeading = mapViewRef?.camera?.heading ?: 0.0
        val initDist = mapViewRef?.camera?.centerCoordinateDistance ?: 4500.0
        val initRelBearing = computeRelativeBearing(currentBearing, initHeading)
        val initScale = UnitMarkerMetrics.ownshipScaleForCameraDistance(initDist, currentIsNavigating)
        val initGrounding = UnitMarkerMetrics.roadPlaneGroundingIntensity(initPitch)

        val haloColor = when (agency) {
            UnitAgency.EMS -> UIColor.colorWithRed(0.94, 0.27, 0.27, 0.44)
            UnitAgency.POLICE -> UIColor.colorWithRed(0.23, 0.51, 0.96, 0.44)
            UnitAgency.FIRE -> UIColor.colorWithRed(0.98, 0.45, 0.09, 0.44)
        }

        // Soft road-plane ground contact shadow anchored directly beneath the tires
        val shadowSize = 54.0
        val groundShadowView = UIView(
            frame = CGRectMake(
                (frameWidth - shadowSize) / 2.0,
                roadAnchorY - shadowSize / 2.0 + 1.5,
                shadowSize,
                shadowSize
            )
        ).apply {
            tag = 1003L
            backgroundColor = UIColor.colorWithRed(0.02, 0.04, 0.08, 0.50)
            layer.cornerRadius = shadowSize / 2.0
            layer.borderWidth = 1.2
            layer.borderColor = haloColor.CGColor
            layer.shadowColor = UIColor.blackColor.CGColor
            layer.shadowOpacity = 0.58f
            layer.shadowRadius = 6.0
            layer.shadowOffset = CGSizeMake(0.0, 2.0)
            alpha = 0.28 + initGrounding * 0.36
            setTransform(buildGroundShadowTransform(initPitch, initScale))
        }
        view.addSubview(groundShadowView)

        val ringAccent = when (agency) {
            UnitAgency.EMS -> UIColor.colorWithRed(0.94, 0.27, 0.27, 0.92)
            UnitAgency.POLICE -> UIColor.colorWithRed(0.23, 0.51, 0.96, 0.92)
            UnitAgency.FIRE -> UIColor.colorWithRed(0.98, 0.45, 0.09, 0.92)
        }

        // Rotating road-plane directional heading ring + 12-o'clock chevron grounded under the undercarriage
        val ringBoxSize = UnitMarkerMetrics.OWNSHIP_BASE_SIZE_PT // 60.0 pt
        val ringContainer = UIView(
            frame = CGRectMake(
                (frameWidth - ringBoxSize) / 2.0,
                roadAnchorY - ringBoxSize / 2.0,
                ringBoxSize,
                ringBoxSize
            )
        ).apply {
            tag = 1001L
            backgroundColor = UIColor.clearColor
            clipsToBounds = false
            setTransform(buildRingPerspectiveTransform(initRelBearing, initPitch, initScale))
        }

        val ringCenter = CGPointMake(ringBoxSize / 2.0, ringBoxSize / 2.0)
        val ringRadius = 22.0
        val ringPath = UIBezierPath.bezierPathWithArcCenter(
            center = ringCenter,
            radius = ringRadius,
            startAngle = 0.0,
            endAngle = 2.0 * PI,
            clockwise = true
        )
        val ringBackdropLayer = CAShapeLayer().apply {
            path = ringPath.CGPath
            fillColor = UIColor.colorWithRed(0.06, 0.09, 0.16, 0.26).CGColor
            strokeColor = ringAccent.CGColor
            lineWidth = 2.4
        }
        ringContainer.layer.addSublayer(ringBackdropLayer)

        val innerRingPath = UIBezierPath.bezierPathWithArcCenter(
            center = ringCenter,
            radius = ringRadius - 1.3,
            startAngle = 0.0,
            endAngle = 2.0 * PI,
            clockwise = true
        )
        val innerRingLayer = CAShapeLayer().apply {
            path = innerRingPath.CGPath
            fillColor = UIColor.clearColor.CGColor
            strokeColor = UIColor.colorWithWhite(1.0, alpha = 0.55).CGColor
            lineWidth = 0.85
        }
        ringContainer.layer.addSublayer(innerRingLayer)

        // Crisp 12-o'clock forward directional heading chevron attached to the road-plane ring
        val chevronPath = UIBezierPath().apply {
            moveToPoint(CGPointMake(ringBoxSize / 2.0, ringBoxSize / 2.0 - ringRadius - 6.0))
            addLineToPoint(CGPointMake(ringBoxSize / 2.0 + 5.5, ringBoxSize / 2.0 - ringRadius + 1.5))
            addLineToPoint(CGPointMake(ringBoxSize / 2.0, ringBoxSize / 2.0 - ringRadius - 0.8))
            addLineToPoint(CGPointMake(ringBoxSize / 2.0 - 5.5, ringBoxSize / 2.0 - ringRadius + 1.5))
            closePath()
        }
        val chevronLayer = CAShapeLayer().apply {
            path = chevronPath.CGPath
            fillColor = ringAccent.CGColor
            strokeColor = UIColor.colorWithWhite(1.0, alpha = 0.90).CGColor
            lineWidth = 0.95
            lineCap = "round"
            lineJoin = "round"
        }
        ringContainer.layer.addSublayer(chevronLayer)
        view.addSubview(ringContainer)

        // Upright 3D isometric vehicle (facing ~45 deg NE) anchored cleanly at its undercarriage
        val vehicleImageView = UIImageView(
            frame = CGRectMake((frameWidth - vehicleSize) / 2.0, vehicleTop, vehicleSize, vehicleSize)
        ).apply {
            tag = 1004L
            image = UIImage.imageNamed(assetName)
            contentMode = UIViewContentMode.UIViewContentModeScaleAspectFit
            setTransform(buildVehicleScaleTransform(initScale))
        }
        view.addSubview(vehicleImageView)

        val pillWidth = (currentUnitId.length * 9.0 + 42.0).coerceIn(76.0, 124.0)
        val pillX = (frameWidth - pillWidth) / 2.0

        val (capsuleBg, rimColor, symbolName, symbolTint) = when (agency) {
            UnitAgency.EMS -> listOf(
                UIColor.colorWithRed(0.14, 0.04, 0.06, 0.96),
                UIColor.colorWithRed(0.97, 0.44, 0.44, 0.90),
                "heart.fill",
                UIColor.colorWithRed(1.0, 0.48, 0.48, 1.0)
            )
            UnitAgency.POLICE -> listOf(
                UIColor.colorWithRed(0.06, 0.11, 0.22, 0.96),
                UIColor.colorWithRed(0.38, 0.65, 0.98, 0.90),
                "shield.fill",
                UIColor.colorWithRed(0.58, 0.77, 0.99, 1.0)
            )
            UnitAgency.FIRE -> listOf(
                UIColor.colorWithRed(0.18, 0.05, 0.05, 0.96),
                UIColor.colorWithRed(0.98, 0.57, 0.24, 0.90),
                "flame.fill",
                UIColor.colorWithRed(0.98, 0.57, 0.24, 1.0)
            )
        }

        // Upright, horizontal, decoupled callsign capsule directly underneath the vehicle tires
        val pillView = UIView(frame = CGRectMake(pillX, 60.0, pillWidth, 26.0)).apply {
            tag = 1002L
            backgroundColor = capsuleBg as UIColor
            layer.cornerRadius = 13.0
            layer.borderWidth = 1.5
            layer.borderColor = (rimColor as UIColor).CGColor
            layer.shadowColor = UIColor.blackColor.CGColor
            layer.shadowOpacity = 0.55f
            layer.shadowRadius = 4.0
            layer.masksToBounds = false
            setTransform(buildPillOffsetTransform(initPitch, initScale))
        }

        val glossHighlight = UIView(frame = CGRectMake(4.0, 1.5, pillWidth - 8.0, 9.0)).apply {
            backgroundColor = UIColor.colorWithWhite(1.0, alpha = 0.16)
            layer.cornerRadius = 4.5
            userInteractionEnabled = false
        }
        pillView.addSubview(glossHighlight)

        val iconView = UIImageView(frame = CGRectMake(9.0, 6.0, 14.0, 14.0)).apply {
            image = UIImage.systemImageNamed(symbolName as String)
            tintColor = symbolTint as UIColor
            contentMode = UIViewContentMode.UIViewContentModeScaleAspectFit
        }
        pillView.addSubview(iconView)

        val label = UILabel(frame = CGRectMake(26.0, 2.0, pillWidth - 32.0, 22.0)).apply {
            text = currentUnitId
            textColor = UIColor.whiteColor
            font = UIFont.boldSystemFontOfSize(12.0)
            textAlignment = NSTextAlignmentLeft
            adjustsFontSizeToFitWidth = true
            minimumScaleFactor = 0.75
        }
        pillView.addSubview(label)

        view.addSubview(pillView)
        return view
    }

    fun buildSosBeaconAnnotationView(annotation: MKAnnotationProtocol, unitCallsign: String): MKAnnotationView {
        val frameWidth = 132.0
        val frameHeight = 96.0
        val vehicleSize = UnitMarkerMetrics.SOS_VEHICLE_SIZE_PT // 46.0 pt
        val vehicleTop = 8.0
        // Anchor MKAnnotationView.centerOffset to the 3D vehicle's road-contact/undercarriage point
        val roadAnchorY = vehicleTop + vehicleSize * UnitMarkerMetrics.ROAD_CONTACT_ANCHOR_Y_FRACTION
        val anchorCenterOffsetY = (frameHeight / 2.0) - roadAnchorY

        val view = MKAnnotationView(annotation = annotation, reuseIdentifier = null).apply {
            canShowCallout = false
            setFrame(CGRectMake(0.0, 0.0, frameWidth, frameHeight))
            setCenterOffset(CGPointMake(0.0, anchorCenterOffsetY))
            backgroundColor = UIColor.clearColor
            displayPriority = MKFeatureDisplayPriorityRequired
            layer.zPosition = 999.0
        }

        // Expanding pulsing crimson halo ring grounded at the vehicle's road-contact point
        val pulseSize = 44.0
        val pulseView = UIView(
            frame = CGRectMake(
                (frameWidth - pulseSize) / 2.0,
                roadAnchorY - pulseSize / 2.0,
                pulseSize,
                pulseSize
            )
        ).apply {
            backgroundColor = UIColor.colorWithRed(0.94, green = 0.27, blue = 0.27, alpha = 0.45)
            layer.cornerRadius = pulseSize / 2.0
            layer.borderWidth = 2.0
            layer.borderColor = UIColor.colorWithRed(1.0, green = 0.55, blue = 0.55, alpha = 0.90).CGColor
        }
        val scaleAnim = CABasicAnimation.animationWithKeyPath("transform.scale").apply {
            fromValue = 1.0
            toValue = 2.10
            duration = 1.45
            repeatCount = Float.POSITIVE_INFINITY
            removedOnCompletion = false
        }
        val opacityAnim = CABasicAnimation.animationWithKeyPath("opacity").apply {
            fromValue = 0.85
            toValue = 0.0
            duration = 1.45
            repeatCount = Float.POSITIVE_INFINITY
            removedOnCompletion = false
        }
        pulseView.layer.addAnimation(scaleAnim, forKey = "sosPulseScale")
        pulseView.layer.addAnimation(opacityAnim, forKey = "sosPulseOpacity")
        view.addSubview(pulseView)

        // Road-plane crimson distress base ring beneath the 3D vehicle tires
        val baseRingSize = 46.0
        val baseRing = UIView(
            frame = CGRectMake(
                (frameWidth - baseRingSize) / 2.0,
                roadAnchorY - baseRingSize / 2.0,
                baseRingSize,
                baseRingSize
            )
        ).apply {
            backgroundColor = UIColor.colorWithRed(0.86, green = 0.15, blue = 0.15, alpha = 0.30)
            layer.cornerRadius = baseRingSize / 2.0
            layer.borderWidth = 2.4
            layer.borderColor = UIColor.colorWithRed(0.98, green = 0.28, blue = 0.28, alpha = 0.96).CGColor
            layer.shadowColor = UIColor.colorWithRed(0.86, green = 0.15, blue = 0.15, alpha = 1.0).CGColor
            layer.shadowOpacity = 0.70f
            layer.shadowRadius = 7.0
            setTransform(CGAffineTransformMakeScale(1.0, 0.68))
        }
        view.addSubview(baseRing)

        // Upright 3D isometric vehicle (routed through the single deterministic mapper)
        val vehicleImg = UIImageView(
            frame = CGRectMake((frameWidth - vehicleSize) / 2.0, vehicleTop, vehicleSize, vehicleSize)
        ).apply {
            image = UIImage.imageNamed(resolveUnitMarkerAssetName(unitCallsign))
            contentMode = UIViewContentMode.UIViewContentModeScaleAspectFit
        }
        view.addSubview(vehicleImg)

        // Crisp decoupled "UNIT - SOS" pill label directly below the vehicle tires
        val pillText = "$unitCallsign - SOS"
        val pillWidth = (pillText.length * 7.8 + 20.0).coerceIn(84.0, 126.0)
        val pillX = (frameWidth - pillWidth) / 2.0
        val pillView = UIView(frame = CGRectMake(pillX, 58.0, pillWidth, 24.0)).apply {
            backgroundColor = UIColor.colorWithRed(0.55, green = 0.08, blue = 0.10, alpha = 0.96)
            layer.cornerRadius = 12.0
            layer.borderWidth = 1.5
            layer.borderColor = UIColor.colorWithRed(0.99, green = 0.65, blue = 0.65, alpha = 0.92).CGColor
            layer.shadowColor = UIColor.blackColor.CGColor
            layer.shadowOpacity = 0.55f
            layer.shadowRadius = 4.0
        }
        val label = UILabel(frame = CGRectMake(6.0, 2.0, pillWidth - 12.0, 20.0)).apply {
            text = pillText
            textColor = UIColor.whiteColor
            font = UIFont.boldSystemFontOfSize(11.0)
            textAlignment = NSTextAlignmentCenter
            adjustsFontSizeToFitWidth = true
            minimumScaleFactor = 0.75
        }
        pillView.addSubview(label)
        view.addSubview(pillView)
        return view
    }

    fun reportOffscreenSos(mv: MKMapView) {
        val alerts = currentSosAlerts
        if (alerts.isEmpty()) {
            currentOnOffscreenSosChanged(emptyList())
            return
        }
        val visibleRect = mv.visibleMapRect
        val offscreen = alerts.filter { alert ->
            val pt = MKMapPointForCoordinate(CLLocationCoordinate2DMake(alert.lat, alert.lng))
            !MKMapRectContainsPoint(visibleRect, pt)
        }
        currentOnOffscreenSosChanged(offscreen)
    }

    val delegate = remember {
        object : NSObject(), MKMapViewDelegateProtocol {
            override fun mapView(mapView: MKMapView, viewForAnnotation: MKAnnotationProtocol): MKAnnotationView? {
                if (viewForAnnotation is MKUserLocation) return null
                val title = viewForAnnotation.title ?: ""
                return try {
                    when {
                        title.startsWith("SOS_BEACON:") -> {
                            val callsign = title.removePrefix("SOS_BEACON:")
                            buildSosBeaconAnnotationView(viewForAnnotation, callsign)
                        }
                        title.startsWith("FLEET_UNIT:") -> {
                            val callsign = title.removePrefix("FLEET_UNIT:")
                            val unit = tacticalController.fleetUnitForCallsign(callsign) ?: return null
                            tacticalController.buildFleetUnitAnnotationView(mapView, viewForAnnotation, unit)
                        }
                        title.startsWith("TACTICAL_POI:") -> {
                            val poiId = title.removePrefix("TACTICAL_POI:")
                            val spec = tacticalController.poiSpecForId(poiId) ?: return null
                            tacticalController.buildTacticalPoiAnnotationView(mapView, viewForAnnotation, spec)
                        }
                        viewForAnnotation === unitAnnotation || title == currentUnitId -> {
                            buildUnitAnnotationView(viewForAnnotation)
                        }
                        else -> null
                    }
                } catch (_: Throwable) {
                    null
                }
            }

            override fun mapView(mapView: MKMapView, didSelectAnnotationView: MKAnnotationView) {
                try {
                    val ann = didSelectAnnotationView.annotation ?: return
                    val title = ann.title ?: return
                    if (title.startsWith("SOS_BEACON:")) {
                        val callsign = title.removePrefix("SOS_BEACON:")
                        mapView.deselectAnnotation(ann, animated = false)
                        val matchSos = currentSosAlerts.firstOrNull { it.unitId.equals(callsign, ignoreCase = true) }
                        if (matchSos != null) {
                            currentOnSosBeaconSelected(matchSos)
                        }
                        return
                    }
                    if (title.startsWith("FLEET_UNIT:")) {
                        val callsign = title.removePrefix("FLEET_UNIT:")
                        mapView.deselectAnnotation(ann, animated = false)
                        val matchUnit = tacticalController.fleetUnitForCallsign(callsign)
                        if (matchUnit != null) {
                            currentOnFleetUnitSelected(matchUnit)
                        }
                        return
                    }
                    if (title.startsWith("TACTICAL_POI:")) {
                        val poiId = title.removePrefix("TACTICAL_POI:")
                        mapView.deselectAnnotation(ann, animated = false)
                        val hospital = tacticalController.hospitalForPoiId(poiId)
                        if (hospital != null) {
                            currentOnHospitalSelected(hospital)
                        }
                        return
                    }
                    val match = currentIncidents.firstOrNull { title.contains(it.sequenceNumber) }
                    if (match != null) {
                        currentOnIncidentPinSelected(match)
                    }
                } catch (_: Throwable) {
                }
            }

            override fun mapView(mapView: MKMapView, regionDidChangeAnimated: Boolean) {
                dispatch_async(dispatch_get_main_queue()) {
                    try {
                        if (currentBestRouteActive && !currentIsOverviewMode && currentChaseCameraActive && !userPannedDuringChase) {
                            val elapsedSinceProgrammaticMs =
                                lastProgrammaticCameraMark?.elapsedNow()?.inWholeMilliseconds ?: Long.MAX_VALUE
                            if (elapsedSinceProgrammaticMs >= 900L) {
                                val centerLat = mapView.centerCoordinate.useContents { latitude }
                                val centerLng = mapView.centerCoordinate.useContents { longitude }
                                val dLat = (centerLat - currentUnitLat) * PI / 180.0
                                val dLng = (centerLng - currentUnitLng) * PI / 180.0
                                val r1 = currentUnitLat * PI / 180.0
                                val r2 = centerLat * PI / 180.0
                                val havA = sin(dLat / 2.0) * sin(dLat / 2.0) +
                                    cos(r1) * cos(r2) * sin(dLng / 2.0) * sin(dLng / 2.0)
                                val distFromUnitMeters = 6371000.0 * 2.0 * atan2(sqrt(havA), sqrt(1.0 - havA))
                                if (distFromUnitMeters > 60.0) {
                                    userPannedDuringChase = true
                                }
                            }
                        }
                        reportOffscreenSos(mapView)
                        applyVehiclePerspective(mapView, animated = true)
                        if (mapView.window != null) {
                            val activeSosIds = currentSosAlerts.map { it.unitId.uppercase() }.toSet()
                            val activeIncSeq = currentIncidents.firstOrNull { it.isActive }?.sequenceNumber
                            tacticalController.syncFleetUnits(
                                mapView = mapView,
                                fleetUnits = currentFleetUnits,
                                enabled = currentLayerConfig.liveFleetUnits,
                                showAllAgencies = currentLayerConfig.showAllAgencies,
                                activeAgency = currentUnitAgency,
                                activeIncidentSeq = activeIncSeq,
                                loggedInUnitId = currentUnitId,
                                activeSosUnitIds = activeSosIds
                            )
                            tacticalController.syncTacticalLayers(
                                mapView = mapView,
                                config = currentLayerConfig,
                                unitLat = currentUnitLat,
                                unitLng = currentUnitLng,
                                agency = currentUnitAgency,
                                isNavigating = currentIsNavigating,
                                is3dCameraEnabled = currentIs3dCameraEnabled
                            )
                        }
                    } catch (_: Throwable) {
                    }
                }
            }

            override fun mapView(mapView: MKMapView, rendererForOverlay: MKOverlayProtocol): MKOverlayRenderer {
                return try {
                    when (rendererForOverlay) {
                        is MKPolyline -> MKPolylineRenderer(polyline = rendererForOverlay).apply {
                            strokeColor = UIColor.colorWithRed(0.145, green = 0.388, blue = 0.922, alpha = 1.0)
                            lineWidth = 6.0
                        }
                        is MKPolygon -> tacticalController.rendererForZonePolygon(rendererForOverlay)
                        else -> MKOverlayRenderer(overlay = rendererForOverlay)
                    }
                } catch (_: Throwable) {
                    MKOverlayRenderer(overlay = rendererForOverlay)
                }
            }
        }
    }

    fun extractPolylinePoints(poly: MKPolyline?): List<Pair<Double, Double>> {
        if (poly == null) return emptyList()
        return try {
            val count = poly.pointCount.toInt()
            if (count <= 0) return emptyList()
            val result = ArrayList<Pair<Double, Double>>(count)
            memScoped {
                val coords = allocArray<CLLocationCoordinate2D>(count)
                poly.getCoordinates(coords, range = NSMakeRange(0u, count.toULong()))
                for (i in 0 until count) {
                    result.add(coords[i].latitude to coords[i].longitude)
                }
            }
            result
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun applyFallbackRoute(
        start: Pair<Double, Double>,
        end: Pair<Double, Double>
    ) {
        val dLat = (end.first - start.first) * PI / 180.0
        val dLng = (end.second - start.second) * PI / 180.0
        val lat1 = start.first * PI / 180.0
        val lat2 = end.first * PI / 180.0
        val a = sin(dLat / 2.0) * sin(dLat / 2.0) + cos(lat1) * cos(lat2) * sin(dLng / 2.0) * sin(dLng / 2.0)
        val totalMeters = (6371000.0 * 2.0 * atan2(sqrt(a), sqrt(1.0 - a))).coerceAtLeast(400.0)
        val totalSeconds = (totalMeters / 11.5).coerceAtLeast(60.0)
        val steps = listOf(
            RouteStepInfo(
                instruction = "Proceed to destination",
                distanceMeters = totalMeters,
                direction = TurnDirection.STRAIGHT,
                streetName = "",
                polylinePoints = emptyList(),
                endCoordinate = end
            )
        )
        currentOnRouteCalculated(steps, totalMeters, totalSeconds, listOf(start, end))
    }

    fun removeRoutePolylines(mv: MKMapView) {
        try {
            val rawOverlays: Any? = mv.overlays
            val currentOverlays = (rawOverlays as? List<*>) ?: emptyList<Any?>()
            if (currentOverlays.isNotEmpty()) {
                val stalePolylines = ArrayList<MKPolyline>()
                for (ov in currentOverlays) {
                    if (ov is MKPolyline) {
                        stalePolylines.add(ov)
                    }
                }
                if (stalePolylines.isNotEmpty()) {
                    mv.removeOverlays(stalePolylines)
                }
            }
            activePolyline?.let { mv.removeOverlay(it) }
        } catch (_: Throwable) {
        } finally {
            activePolyline = null
        }
    }

    fun projectForwardCoordinate(
        lat: Double,
        lng: Double,
        bearingDegrees: Double,
        distanceMeters: Double
    ): Pair<Double, Double> {
        val bearingRad = bearingDegrees * PI / 180.0
        val latRad = lat * PI / 180.0
        val dLat = (distanceMeters * cos(bearingRad)) / 111132.92
        val metersPerDegLng = (111412.84 * cos(latRad)).coerceAtLeast(1.0)
        val dLng = (distanceMeters * sin(bearingRad)) / metersPerDegLng
        return (lat + dLat) to (lng + dLng)
    }

    fun computeRouteInitialBearing(points: List<Pair<Double, Double>>): Float? {
        if (points.size < 2) return null
        val origin = points.first()
        var target = points[1]
        for (i in 1 until points.size) {
            val pt = points[i]
            val dLat = (pt.first - origin.first) * PI / 180.0
            val dLng = (pt.second - origin.second) * PI / 180.0
            val r1 = origin.first * PI / 180.0
            val r2 = pt.first * PI / 180.0
            val a = sin(dLat / 2.0) * sin(dLat / 2.0) + cos(r1) * cos(r2) * sin(dLng / 2.0) * sin(dLng / 2.0)
            val dist = 6371000.0 * 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
            target = pt
            if (dist >= 25.0) break
        }
        val phi1 = origin.first * PI / 180.0
        val phi2 = target.first * PI / 180.0
        val dLambda = (target.second - origin.second) * PI / 180.0
        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        return ((atan2(y, x) * 180.0 / PI + 360.0) % 360.0).toFloat()
    }

    fun selectHeadingAwareRoute(
        routes: List<MKRoute>,
        travelHeadingDegrees: Float,
        isReroute: Boolean
    ): MKRoute? {
        if (routes.isEmpty()) return null
        if (!isReroute || travelHeadingDegrees <= 0.01f || routes.size == 1) return routes.first()

        val fastestSec = routes.minOf { it.expectedTravelTime }.coerceAtLeast(1.0)
        data class ScoredRoute(
            val route: MKRoute,
            val forwardAligned: Boolean,
            val score: Double
        )

        val scored = routes.map { candidate ->
            val pts = extractPolylinePoints(candidate.polyline)
            val initBearing = computeRouteInitialBearing(pts)
            val headingDelta = if (initBearing != null) {
                kotlin.math.abs(UnitMarkerMetrics.shortestAngleDeltaDegrees(travelHeadingDegrees, initBearing)).toDouble()
            } else {
                0.0
            }
            val rawSteps = (candidate.steps as? List<*>).orEmpty()
            val firstInstr = rawSteps
                .mapNotNull { (it as? MKRouteStep)?.instructions as? String }
                .firstOrNull { it.isNotBlank() }
                ?.lowercase()
                .orEmpty()
            val startsWithUTurn = parseTurnDirection(firstInstr) == TurnDirection.U_TURN ||
                "u-turn" in firstInstr ||
                "demi-tour" in firstInstr ||
                "turn around" in firstInstr

            val isForwardAligned = !startsWithUTurn &&
                headingDelta <= 75.0 &&
                candidate.expectedTravelTime <= (fastestSec * 1.35 + 45.0)

            val uTurnPenalty = if (startsWithUTurn) 240.0 else 0.0
            val headingPenalty = if (headingDelta > 75.0) (headingDelta - 75.0) * 2.2 else headingDelta * 0.25
            ScoredRoute(
                route = candidate,
                forwardAligned = isForwardAligned,
                score = candidate.expectedTravelTime + uTurnPenalty + headingPenalty
            )
        }

        val forwardBest = scored.filter { it.forwardAligned }.minByOrNull { it.route.expectedTravelTime }
        return forwardBest?.route ?: scored.minByOrNull { it.score }?.route ?: routes.first()
    }

    fun fitRouteOverview(
        mv: MKMapView,
        polyline: MKPolyline?,
        waypoints: List<Pair<Double, Double>>,
        animated: Boolean = true
    ) {
        try {
            val unitPt = MKMapPointForCoordinate(CLLocationCoordinate2DMake(currentUnitLat, currentUnitLng))
            var rect = MKMapRectMake(unitPt.useContents { x }, unitPt.useContents { y }, 1.0, 1.0)
            if (polyline != null) {
                rect = MKMapRectUnion(rect, polyline.boundingMapRect)
            }
            waypoints.forEach { (lat, lng) ->
                val pt = MKMapPointForCoordinate(CLLocationCoordinate2DMake(lat, lng))
                val ptRect = MKMapRectMake(pt.useContents { x }, pt.useContents { y }, 1.0, 1.0)
                rect = MKMapRectUnion(rect, ptRect)
            }
            val minSpan = 5500.0
            val curW = rect.useContents { size.width }
            val curH = rect.useContents { size.height }
            val curX = rect.useContents { origin.x }
            val curY = rect.useContents { origin.y }
            val finalW = if (curW < minSpan) minSpan else curW
            val finalH = if (curH < minSpan) minSpan else curH
            val finalX = curX - (finalW - curW) / 2.0
            val finalY = curY - (finalH - curH) / 2.0
            val fittedRect = MKMapRectMake(finalX, finalY, finalW, finalH)

            lastProgrammaticCameraMark = TimeSource.Monotonic.markNow()
            mv.setVisibleMapRect(
                fittedRect,
                edgePadding = UIEdgeInsetsMake(156.0, 44.0, 210.0, 84.0),
                animated = animated
            )
            applyVehiclePerspective(mv, animated = animated)
        } catch (_: Throwable) {
        }
    }

    // Calculate real Apple MapKit street route & turn-by-turn steps when bestRouteActive is true
    LaunchedEffect(bestRouteActive, routeWaypoints, rerouteTrigger, mapViewRef) {
        val mv = mapViewRef ?: return@LaunchedEffect
        val requestSeq = ++routeRequestSeq
        val isReroute = rerouteTrigger > 0
        try {
            activeDirections?.cancel()
            activeDirections = null
        } catch (_: Throwable) {
            activeDirections = null
        }
        // Preserve the current route polyline while a silent background reroute is calculating, then swap atomically
        if (!bestRouteActive || !isReroute) {
            removeRoutePolylines(mv)
        }

        if (bestRouteActive && routeWaypoints.size >= 2) {
            val hasHeading = currentBearing > 0.01f
            val start = if (isReroute) {
                if (hasHeading) {
                    projectForwardCoordinate(currentUnitLat, currentUnitLng, currentBearing.toDouble(), 14.0)
                } else {
                    currentUnitLat to currentUnitLng
                }
            } else {
                routeWaypoints.first()
            }
            val end = routeWaypoints.last()
            try {
                val request = MKDirectionsRequest().apply {
                    source = MKMapItem(placemark = MKPlacemark(coordinate = CLLocationCoordinate2DMake(start.first, start.second)))
                    destination = MKMapItem(placemark = MKPlacemark(coordinate = CLLocationCoordinate2DMake(end.first, end.second)))
                    transportType = MKDirectionsTransportTypeAutomobile
                    requestsAlternateRoutes = isReroute
                }
                val directions = MKDirections(request = request)
                activeDirections = directions
                directions.calculateDirectionsWithCompletionHandler { response, error ->
                    dispatch_async(dispatch_get_main_queue()) {
                        if (requestSeq != routeRequestSeq || !currentBestRouteActive) return@dispatch_async
                        activeDirections = null
                        val route = try {
                            val rawRoutes: Any? = response?.routes
                            val candidateRoutes = (rawRoutes as? List<*>)?.mapNotNull { it as? MKRoute }.orEmpty()
                            selectHeadingAwareRoute(
                                routes = candidateRoutes,
                                travelHeadingDegrees = currentBearing,
                                isReroute = isReroute
                            )
                        } catch (_: Throwable) {
                            null
                        }
                        if (route != null) {
                            val poly = route.polyline
                            try {
                                removeRoutePolylines(mv)
                                activePolyline = poly
                                mv.delegate = delegate
                                mv.addOverlay(poly)
                            } catch (_: Throwable) {
                            }

                            val masterPoints = mutableListOf<Pair<Double, Double>>()
                            val parsedSteps = mutableListOf<RouteStepInfo>()
                            try {
                                val rawStepsAny: Any? = route.steps
                                val rawSteps = (rawStepsAny as? List<*>) ?: emptyList<Any?>()
                                val totalRaw = rawSteps.size
                                for (idx in 0 until totalRaw) {
                                    val step = rawSteps[idx] as? MKRouteStep ?: continue
                                    val instr = runCatching { (step.instructions as? String)?.trim().orEmpty() }.getOrDefault("")
                                    val stepPts = extractPolylinePoints(step.polyline)
                                    if (stepPts.isNotEmpty()) {
                                        masterPoints.addAll(stepPts)
                                    }
                                    if (instr.isEmpty()) continue
                                    val dir = if (idx == totalRaw - 1 && instr.lowercase().let {
                                            "arrive" in it || "destination" in it || "arrivé" in it
                                        }
                                    ) {
                                        TurnDirection.ARRIVE
                                    } else {
                                        parseTurnDirection(instr)
                                    }
                                    parsedSteps.add(
                                        RouteStepInfo(
                                            instruction = instr,
                                            distanceMeters = step.distance,
                                            direction = dir,
                                            streetName = extractStreetName(instr),
                                            polylinePoints = stepPts,
                                            endCoordinate = stepPts.lastOrNull()
                                        )
                                    )
                                }
                            } catch (_: Throwable) {
                            }

                            val polyPoints = extractPolylinePoints(poly)
                            val fullPoints = when {
                                polyPoints.size >= 2 -> polyPoints
                                masterPoints.size >= 2 -> masterPoints
                                else -> listOf(start, end)
                            }

                            val finalSteps = if (parsedSteps.isNotEmpty()) {
                                parsedSteps.mapIndexed { idx, s ->
                                    val resolvedEnd = s.endCoordinate
                                        ?: parsedSteps.getOrNull(idx + 1)?.polylinePoints?.firstOrNull()
                                        ?: fullPoints.lastOrNull()
                                        ?: end
                                    if (resolvedEnd != s.endCoordinate) s.copy(endCoordinate = resolvedEnd) else s
                                }
                            } else {
                                val routeName = runCatching { (route.name as? String)?.trim().orEmpty() }.getOrDefault("")
                                listOf(
                                    RouteStepInfo(
                                        instruction = if (routeName.isNotEmpty()) "Continue on $routeName" else "Proceed to destination",
                                        distanceMeters = route.distance,
                                        direction = TurnDirection.STRAIGHT,
                                        streetName = routeName,
                                        polylinePoints = fullPoints,
                                        endCoordinate = fullPoints.lastOrNull() ?: end
                                    )
                                )
                            }

                            try {
                                if (!currentIsOverviewMode && currentChaseCameraActive) {
                                    if (!userPannedDuringChase) {
                                        val heading = smoothedHeadingDegrees ?: currentBearing.toDouble()
                                        smoothedHeadingDegrees = heading
                                        lastProgrammaticCameraMark = TimeSource.Monotonic.markNow()
                                        val cam = MKMapCamera.cameraLookingAtCenterCoordinate(
                                            centerCoordinate = CLLocationCoordinate2DMake(currentUnitLat, currentUnitLng),
                                            fromDistance = 400.0,
                                            pitch = if (currentIs3dCameraEnabled) 45.0 else 0.0,
                                            heading = heading
                                        )
                                        mv.setCamera(cam, animated = true)
                                        applyVehiclePerspective(mv, animated = true)
                                    }
                                } else {
                                    smoothedHeadingDegrees = null
                                    fitRouteOverview(mv, poly, routeWaypoints, animated = true)
                                }
                            } catch (_: Throwable) {
                            }

                            currentOnRouteCalculated(finalSteps, route.distance, route.expectedTravelTime, fullPoints)
                        } else {
                            if (currentIsOverviewMode || !currentChaseCameraActive) {
                                fitRouteOverview(mv, null, routeWaypoints, animated = true)
                            }
                            applyFallbackRoute(start, end)
                        }
                    }
                }
            } catch (_: Throwable) {
                if (currentIsOverviewMode || !currentChaseCameraActive) {
                    fitRouteOverview(mv, null, routeWaypoints, animated = true)
                }
                applyFallbackRoute(start, end)
            }
        }
    }

    // Full-itinerary Route Overview framing (runs on route start, overview toggle, or toolbar button press)
    LaunchedEffect(bestRouteActive, isOverviewMode, routeOverviewTrigger, routeWaypoints, activePolyline, mapViewRef) {
        val mv = mapViewRef ?: return@LaunchedEffect
        if (!bestRouteActive || !isOverviewMode || routeWaypoints.size < 2) return@LaunchedEffect
        smoothedHeadingDegrees = null
        userPannedDuringChase = false
        wasChaseCameraActive = false
        fitRouteOverview(mv, activePolyline, routeWaypoints, animated = true)
    }

    // Close-up 3D (45°) or 2D (0°) chase camera follow during Live Drive / Simulate Drive
    LaunchedEffect(
        bestRouteActive,
        isOverviewMode,
        chaseCameraActive,
        is3dCameraEnabled,
        centerTrigger,
        unitLat,
        unitLng,
        unitBearingDegrees,
        mapViewRef
    ) {
        val mv = mapViewRef ?: return@LaunchedEffect
        if (!bestRouteActive || isOverviewMode || !chaseCameraActive) {
            smoothedHeadingDegrees = null
            wasChaseCameraActive = false
            userPannedDuringChase = false
            lastHandledChaseCenterTrigger = centerTrigger
            return@LaunchedEffect
        }
        if (centerTrigger != lastHandledChaseCenterTrigger) {
            lastHandledChaseCenterTrigger = centerTrigger
            userPannedDuringChase = false
            wasChaseCameraActive = false
        }
        if (userPannedDuringChase) return@LaunchedEffect
        try {
            val targetPitch = if (is3dCameraEnabled) 45.0 else 0.0
            val rawHeading = unitBearingDegrees.toDouble()
            val prevHeading = smoothedHeadingDegrees
            val nextHeading = if (prevHeading == null) {
                rawHeading
            } else {
                val shortestDelta = ((rawHeading - prevHeading + 540.0) % 360.0) - 180.0
                (prevHeading + shortestDelta * 0.42 + 360.0) % 360.0
            }
            smoothedHeadingDegrees = nextHeading
            val cam = MKMapCamera.cameraLookingAtCenterCoordinate(
                centerCoordinate = CLLocationCoordinate2DMake(unitLat, unitLng),
                fromDistance = 400.0,
                pitch = targetPitch,
                heading = nextHeading
            )
            lastProgrammaticCameraMark = TimeSource.Monotonic.markNow()
            if (!wasChaseCameraActive) {
                wasChaseCameraActive = true
                mv.setCamera(cam, animated = true)
            } else {
                UIView.animateWithDuration(
                    duration = 0.28,
                    delay = 0.0,
                    options = UIViewAnimationOptionCurveEaseOut or
                        UIViewAnimationOptionAllowUserInteraction or
                        UIViewAnimationOptionBeginFromCurrentState,
                    animations = {
                        mv.setCamera(cam, animated = false)
                    },
                    completion = null
                )
            }
            applyVehiclePerspective(mv, animated = true)
        } catch (_: Throwable) {
        }
    }

    // Idle/patrol 2D (0°) / 3D (35°) camera pitch toggle & clean north-up restore when stopping a route
    LaunchedEffect(is3dCameraEnabled, bestRouteActive, mapViewRef) {
        val mv = mapViewRef ?: return@LaunchedEffect
        if (bestRouteActive) {
            wasRouteActive = true
            lastAppliedIdle3dState = is3dCameraEnabled
            return@LaunchedEffect
        }
        if (wasRouteActive) {
            wasRouteActive = false
            smoothedHeadingDegrees = null
            lastAppliedIdle3dState = is3dCameraEnabled
            try {
                val currentCam = mv.camera
                val restoreDist = currentCam.centerCoordinateDistance.coerceAtLeast(1800.0)
                val updatedCam = MKMapCamera.cameraLookingAtCenterCoordinate(
                    centerCoordinate = currentCam.centerCoordinate,
                    fromDistance = restoreDist,
                    pitch = if (is3dCameraEnabled) 35.0 else 0.0,
                    heading = 0.0
                )
                mv.setCamera(updatedCam, animated = true)
                applyVehiclePerspective(mv, animated = true)
            } catch (_: Throwable) {
            }
            return@LaunchedEffect
        }
        if (lastAppliedIdle3dState == null) {
            lastAppliedIdle3dState = is3dCameraEnabled
            return@LaunchedEffect
        }
        if (lastAppliedIdle3dState == is3dCameraEnabled) return@LaunchedEffect
        lastAppliedIdle3dState = is3dCameraEnabled
        try {
            val currentCam = mv.camera
            val targetPitch = if (is3dCameraEnabled) 35.0 else 0.0
            val curDist = currentCam.centerCoordinateDistance
            val targetDist = if (is3dCameraEnabled && curDist > 1800.0) 1400.0 else curDist.coerceAtLeast(300.0)
            val updatedCam = MKMapCamera.cameraLookingAtCenterCoordinate(
                centerCoordinate = currentCam.centerCoordinate,
                fromDistance = targetDist,
                pitch = targetPitch,
                heading = currentCam.heading
            )
            mv.setCamera(updatedCam, animated = true)
            applyVehiclePerspective(mv, animated = true)
        } catch (_: Throwable) {
        }
    }

    val dictSnapshot = LocalCadDictionary.current

    // Sync live AVL fleet units after MKMapView is mounted (never mutate during UIKitView.update)
    LaunchedEffect(
        mapViewRef,
        fleetUnits,
        layerConfig.liveFleetUnits,
        layerConfig.showAllAgencies,
        unitAgency,
        unitId,
        incidents,
        activeSosAlerts,
        dictSnapshot.language,
        dictSnapshot.revision
    ) {
        val mv = mapViewRef ?: return@LaunchedEffect
        val activeSosIds = activeSosAlerts.map { it.unitId.uppercase() }.toSet()
        val activeIncSeq = incidents.firstOrNull { it.isActive }?.sequenceNumber
        try {
            tacticalController.syncFleetUnits(
                mapView = mv,
                fleetUnits = fleetUnits,
                enabled = layerConfig.liveFleetUnits,
                showAllAgencies = layerConfig.showAllAgencies,
                activeAgency = unitAgency,
                activeIncidentSeq = activeIncSeq,
                loggedInUnitId = unitId,
                activeSosUnitIds = activeSosIds
            )
        } catch (_: Throwable) {
        }
    }

    // Sync role-aware tactical map layers, 2D/3D building flattening & MapKit POI filter after MKMapView is mounted
    LaunchedEffect(
        mapViewRef,
        layerConfig,
        unitAgency,
        currentIsNavigating,
        is3dCameraEnabled,
        (unitLat * 100.0).toInt(),
        (unitLng * 100.0).toInt(),
        dictSnapshot.language,
        dictSnapshot.revision
    ) {
        val mv = mapViewRef ?: return@LaunchedEffect
        try {
            tacticalController.syncTacticalLayers(
                mapView = mv,
                config = layerConfig,
                unitLat = unitLat,
                unitLng = unitLng,
                agency = unitAgency,
                isNavigating = currentIsNavigating,
                is3dCameraEnabled = is3dCameraEnabled
            )
        } catch (_: Throwable) {
        }
    }

    UIKitView(
        modifier = modifier,
        factory = {
            MKMapView().apply {
                showsUserLocation = true
                showsCompass = true
                showsScale = true
                val hasActivePolygons = layerConfig.policePerimetersAlpr || layerConfig.hazmatPreFire
                showsBuildings = is3dCameraEnabled && layerConfig.buildings3dTraffic && !hasActivePolygons
                showsTraffic = layerConfig.buildings3dTraffic
                layoutMargins = UIEdgeInsetsMake(
                    if (bestRouteActive) 144.0 else 16.0,
                    16.0,
                    180.0,
                    78.0
                )
                tacticalController.applyRoleAwarePoiFilter(
                    mapView = this,
                    agency = unitAgency,
                    config = layerConfig,
                    isNavigating = bestRouteActive && !isOverviewMode
                )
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
                this.delegate = delegate
                mapViewRef = this
            }
        },
        update = { mapView ->
            mapView.delegate = delegate
            mapView.layoutMargins = UIEdgeInsetsMake(
                if (bestRouteActive) 144.0 else 16.0,
                16.0,
                180.0,
                78.0
            )
            mapView.overrideUserInterfaceStyle = if (nightMode) {
                UIUserInterfaceStyle.UIUserInterfaceStyleDark
            } else {
                UIUserInterfaceStyle.UIUserInterfaceStyleLight
            }

            // Smoothly glide ownship marker between 1 Hz CoreLocation ticks (teleport only on large >150m jumps)
            val unitKey = "$unitId|${unitAgency.name}"
            val prevLat = unitAnnotation.coordinate.useContents { latitude }
            val prevLng = unitAnnotation.coordinate.useContents { longitude }
            val dLatRad = (unitLat - prevLat) * PI / 180.0
            val dLngRad = (unitLng - prevLng) * PI / 180.0
            val rLat1 = prevLat * PI / 180.0
            val rLat2 = unitLat * PI / 180.0
            val havA = sin(dLatRad / 2.0) * sin(dLatRad / 2.0) +
                cos(rLat1) * cos(rLat2) * sin(dLngRad / 2.0) * sin(dLngRad / 2.0)
            val jumpMeters = 6371000.0 * 2.0 * atan2(sqrt(havA), sqrt(1.0 - havA))
            val nextCoord = CLLocationCoordinate2DMake(unitLat, unitLng)
            if (jumpMeters in 0.4..150.0 && lastRenderedUnitKey == unitKey) {
                UIView.animateWithDuration(
                    duration = 0.85,
                    delay = 0.0,
                    options = UIViewAnimationOptionCurveLinear or UIViewAnimationOptionAllowUserInteraction,
                    animations = {
                        unitAnnotation.setCoordinate(nextCoord)
                    },
                    completion = null
                )
            } else {
                unitAnnotation.setCoordinate(nextCoord)
            }
            unitAnnotation.setTitle(unitId)
            if (lastRenderedUnitKey != unitKey) {
                mapView.removeAnnotation(unitAnnotation)
                mapView.addAnnotation(unitAnnotation)
                lastRenderedUnitKey = unitKey
            } else {
                val currentAnns = (mapView.annotations as? List<*>).orEmpty()
                if (currentAnns.none { it === unitAnnotation }) {
                    mapView.addAnnotation(unitAnnotation)
                }
            }
            applyVehiclePerspective(mapView, animated = true)

            // Refresh incident pins when incident list or active language changes (preserve unit, SOS, fleet & tactical annotations)
            if (lastRenderedIncidents != incidents || lastRenderedIncidentLanguage != dictSnapshot.language) {
                if (incidentAnnotations.isNotEmpty()) {
                    mapView.removeAnnotations(incidentAnnotations.toList())
                    incidentAnnotations.clear()
                }
                incidents.forEach { inc ->
                    val localizedType = CadDictionary.localizeIncidentType(inc.responseType, dictSnapshot.language)
                    val pin = MKPointAnnotation().apply {
                        setCoordinate(CLLocationCoordinate2DMake(inc.lat, inc.lng))
                        setTitle("P${inc.priority} • ${inc.sequenceNumber}")
                        setSubtitle("$localizedType — ${inc.address}")
                    }
                    incidentAnnotations.add(pin)
                    mapView.addAnnotation(pin)
                }
                lastRenderedIncidents = incidents
                lastRenderedIncidentLanguage = dictSnapshot.language
            }

            // Sync pulsing SOS beacon annotations (always layered above other markers)
            if (lastRenderedSosAlerts != activeSosAlerts) {
                val activeIds = activeSosAlerts.map { it.unitId }.toSet()
                val toRemove = sosAnnotations.keys.filter { it !in activeIds }
                toRemove.forEach { id ->
                    sosAnnotations.remove(id)?.let { mapView.removeAnnotation(it) }
                }
                activeSosAlerts.forEach { alert ->
                    val existing = sosAnnotations[alert.unitId]
                    if (existing == null) {
                        val ann = MKPointAnnotation().apply {
                            setCoordinate(CLLocationCoordinate2DMake(alert.lat, alert.lng))
                            setTitle("SOS_BEACON:${alert.unitId}")
                        }
                        sosAnnotations[alert.unitId] = ann
                        mapView.addAnnotation(ann)
                    } else {
                        existing.setCoordinate(CLLocationCoordinate2DMake(alert.lat, alert.lng))
                    }
                }
                lastRenderedSosAlerts = activeSosAlerts
                reportOffscreenSos(mapView)
            }

            if (focusSosTrigger != lastFocusSosTrigger) {
                lastFocusSosTrigger = focusSosTrigger
                if (!chaseCameraActive) {
                    val target = focusSosTarget ?: activeSosAlerts.firstOrNull()
                    if (target != null) {
                        val p1 = MKMapPointForCoordinate(CLLocationCoordinate2DMake(unitLat, unitLng))
                        val p2 = MKMapPointForCoordinate(CLLocationCoordinate2DMake(target.lat, target.lng))
                        val r1 = MKMapRectMake(p1.useContents { x }, p1.useContents { y }, 1.0, 1.0)
                        val r2 = MKMapRectMake(p2.useContents { x }, p2.useContents { y }, 1.0, 1.0)
                        val combined = MKMapRectUnion(r1, r2)
                        lastProgrammaticCameraMark = TimeSource.Monotonic.markNow()
                        mapView.setVisibleMapRect(
                            combined,
                            edgePadding = UIEdgeInsetsMake(130.0, 56.0, 210.0, 56.0),
                            animated = true
                        )
                    }
                }
            }

            if (zoomLevel != lastZoomLevel) {
                val zoomIn = zoomLevel > lastZoomLevel
                lastZoomLevel = zoomLevel
                val factor = if (zoomIn) 0.5 else 2.0
                val currentCam = mapView.camera
                val targetDist = (currentCam.centerCoordinateDistance * factor).coerceIn(220.0, 120000.0)
                val targetPitch = if (is3dCameraEnabled) {
                    currentCam.pitch.coerceAtLeast(if (bestRouteActive && !isOverviewMode) 45.0 else 35.0)
                } else {
                    0.0
                }
                val updatedCam = MKMapCamera.cameraLookingAtCenterCoordinate(
                    centerCoordinate = currentCam.centerCoordinate,
                    fromDistance = targetDist,
                    pitch = targetPitch,
                    heading = currentCam.heading
                )
                lastProgrammaticCameraMark = TimeSource.Monotonic.markNow()
                mapView.setCamera(updatedCam, animated = true)
                applyVehiclePerspective(mapView, animated = true)
            }

            if (centerTrigger != lastCenterTrigger) {
                lastCenterTrigger = centerTrigger
                userPannedDuringChase = false
                if (!(bestRouteActive && !isOverviewMode && chaseCameraActive)) {
                    val currentCam = mapView.camera
                    val targetPitch = if (is3dCameraEnabled) {
                        if (bestRouteActive && !isOverviewMode) 45.0 else 35.0
                    } else {
                        0.0
                    }
                    val targetDist = if (bestRouteActive && !isOverviewMode) 400.0 else 3500.0
                    val targetHeading = if (bestRouteActive && !isOverviewMode) unitBearingDegrees.toDouble() else currentCam.heading
                    val updatedCam = MKMapCamera.cameraLookingAtCenterCoordinate(
                        centerCoordinate = CLLocationCoordinate2DMake(unitLat, unitLng),
                        fromDistance = targetDist,
                        pitch = targetPitch,
                        heading = targetHeading
                    )
                    lastProgrammaticCameraMark = TimeSource.Monotonic.markNow()
                    mapView.setCamera(updatedCam, animated = true)
                    applyVehiclePerspective(mapView, animated = true)
                }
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
