package com.emeres.mobilecad.ui.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RoundaboutRight
import androidx.compose.material.icons.rounded.Straight
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.TurnSlightLeft
import androidx.compose.material.icons.rounded.TurnSlightRight
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.i18n.CadDictionary
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.model.RouteStepInfo
import com.emeres.mobilecad.model.SosAlert
import com.emeres.mobilecad.model.TacticalLayerConfig
import com.emeres.mobilecad.model.TurnDirection
import com.emeres.mobilecad.model.VoiceGuidanceMode
import com.emeres.mobilecad.theme.LocalCadPalette
import com.emeres.mobilecad.ui.UnitAgency
import com.emeres.mobilecad.ui.bearingDegrees
import com.emeres.mobilecad.ui.formatDistance
import com.emeres.mobilecad.ui.haversineMeters
import com.emeres.mobilecad.ui.localizeManeuverInstruction
import kotlin.math.roundToInt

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

@Composable
internal fun MapTopHudOverlay(
    strings: CadStrings,
    isFrenchUi: Boolean,
    bestRouteActive: Boolean,
    arrivedAtIncident: Boolean,
    routeSteps: List<RouteStepInfo>,
    currentStepIndex: Int,
    activeRemainingMeters: Double?,
    activeRouteAddress: String?,
    selectedPinAddress: String?,
    voiceMuted: Boolean,
    voiceGuidanceMode: VoiceGuidanceMode,
    showGpsTelemetry: Boolean,
    unitId: String,
    unitLat: Double,
    unitLng: Double,
    accuracyMeters: Float,
    offscreenSosAlerts: List<SosAlert>,
    effectiveUnitLat: Double,
    effectiveUnitLng: Double,
    onAdvanceStep: () -> Unit,
    onToggleVoiceMute: () -> Unit,
    onFocusOffscreenSos: (SosAlert) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCadPalette.current

    // Top HUD Stack: Turn-by-Turn Maneuver Card (or optional GPS debug pill) + Off-Screen SOS Pill
    // Stacked vertically in a Column so AMB2 SOS never collides with the 3D Nav banner
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (bestRouteActive) {
            val activeStep = if (arrivedAtIncident) {
                RouteStepInfo(strings.arrivedAtIncident, 0.0)
            } else {
                val rawStep = routeSteps.getOrNull(currentStepIndex)
                    ?: RouteStepInfo("Proceed to ${activeRouteAddress ?: selectedPinAddress ?: "destination"}", 350.0)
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
                color = palette.surface.copy(alpha = 0.98f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, palette.surfaceBorder),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onAdvanceStep() }
            ) {
                Column {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (palette.isNightMode) palette.primaryAccent.copy(alpha = 0.22f)
                                        else palette.primaryAccent.copy(alpha = 0.12f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (arrivedAtIncident) Icons.Rounded.CheckCircle else turnDirectionIcon(activeStep.direction),
                                    contentDescription = null,
                                    tint = when {
                                        arrivedAtIncident -> palette.statusGreen
                                        palette.isNightMode -> palette.textPrimary
                                        else -> palette.primaryAccent
                                    },
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = formatDistance(activeStep.distanceMeters),
                                    color = if (palette.isNightMode) palette.secondaryAccent else palette.primaryAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = activeStep.instruction,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                color = palette.surfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, palette.surfaceBorder),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleVoiceMute() }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (voiceMuted || voiceGuidanceMode == VoiceGuidanceMode.OFF) {
                                            Icons.AutoMirrored.Rounded.VolumeOff
                                        } else {
                                            Icons.AutoMirrored.Rounded.VolumeUp
                                        },
                                        contentDescription = strings.get("MAP_TOGGLE_VOICE"),
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (routeSteps.size > 1) {
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = strings.get("MAP_NEXT_STEP"),
                                    tint = palette.textSecondary
                                )
                            }
                        }
                    }
                    if (nextStep != null) {
                        HorizontalDivider(color = palette.surfaceBorder)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.surfaceElevated)
                                .padding(horizontal = 16.dp, vertical = 7.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = turnDirectionIcon(nextStep.direction),
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = nextStep.streetName.ifBlank { nextStep.instruction },
                                    color = palette.textPrimary,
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
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
        }

        // Off-Screen SOS Edge Bearing Pills: clamped inside safe viewport insets (clear of top nav card,
        // bottom route bar, and right-edge controls) and stacked/grouped cleanly when multiple SOS alerts are off-screen
        if (offscreenSosAlerts.isNotEmpty()) {
            val sortedOffscreenSos = offscreenSosAlerts
                .distinctBy { it.unitId.uppercase() }
                .sortedBy { haversineMeters(effectiveUnitLat, effectiveUnitLng, it.lat, it.lng) }
            val visibleSosPills = sortedOffscreenSos.take(2)
            val overflowSosAlerts = sortedOffscreenSos.drop(2)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 74.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.Start
            ) {
                visibleSosPills.forEach { sosAlert ->
                    val distMeters = haversineMeters(effectiveUnitLat, effectiveUnitLng, sosAlert.lat, sosAlert.lng)
                    val bearing = bearingDegrees(effectiveUnitLat, effectiveUnitLng, sosAlert.lat, sosAlert.lng)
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
                            .clickable { onFocusOffscreenSos(sosAlert) }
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
                                text = "${sosAlert.unitId} ${strings.sos}  •  ${formatDistance(distMeters)}",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false
                            )
                        }
                    }
                }

                if (overflowSosAlerts.isNotEmpty()) {
                    val nextOverflow = overflowSosAlerts.first()
                    val overflowCallsigns = overflowSosAlerts.joinToString(", ") { it.unitId }
                    Surface(
                        color = Color(0xFF991B1B),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.80f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onFocusOffscreenSos(nextOverflow) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "+${overflowSosAlerts.size} ${strings.sos}",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "• $overflowCallsigns",
                                color = Color.White.copy(alpha = 0.90f),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MapRightFloatingControls(
    strings: CadStrings,
    bestRouteActive: Boolean,
    hasSelectedPin: Boolean,
    showLayersPopover: Boolean,
    layerActiveCount: Int,
    isOverviewMode: Boolean,
    is3dCameraEnabled: Boolean,
    onToggleLayersPopover: () -> Unit,
    onToggleRouteOverview: () -> Unit,
    onToggle3dCamera: () -> Unit,
    onLocateSelfClick: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCadPalette.current

    Column(
        modifier = modifier
            .padding(
                top = if (bestRouteActive) 144.dp else 16.dp,
                end = 18.dp,
                bottom = if (hasSelectedPin) 172.dp else 20.dp
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val layersActive = showLayersPopover || layerActiveCount > 0
        MapFloatingCircleButton(
            icon = Icons.Rounded.Layers,
            contentDescription = strings.mapLayersTitle,
            tint = if (layersActive) Color.White else palette.textPrimary,
            containerColor = if (layersActive) palette.primaryAccent else palette.surface,
            isActive = layersActive,
            onClick = onToggleLayersPopover
        )
        if (bestRouteActive) {
            MapFloatingCircleButton(
                icon = Icons.Rounded.AltRoute,
                contentDescription = strings.get("MAP_ROUTE_OVERVIEW"),
                tint = if (isOverviewMode) Color.White else palette.primaryAccent,
                containerColor = if (isOverviewMode) palette.primaryAccent else palette.surface,
                isActive = isOverviewMode,
                onClick = onToggleRouteOverview
            )
        }
        Surface(
            color = if (is3dCameraEnabled) palette.primaryAccent else palette.surface,
            shape = CircleShape,
            border = BorderStroke(
                width = 1.dp,
                color = if (is3dCameraEnabled) {
                    palette.secondaryAccent
                } else {
                    palette.surfaceBorder
                }
            ),
            shadowElevation = if (palette.isNightMode) 4.dp else 6.dp,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable { onToggle3dCamera() }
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
            contentDescription = strings.get("MAP_LOCATE_SELF"),
            tint = palette.primaryAccent,
            containerColor = palette.surface,
            onClick = onLocateSelfClick
        )
        MapFloatingCircleButton(
            icon = Icons.Rounded.Add,
            contentDescription = strings.get("MAP_ZOOM_IN"),
            tint = palette.textPrimary,
            containerColor = palette.surface,
            onClick = onZoomIn
        )
        MapFloatingCircleButton(
            icon = Icons.Rounded.Remove,
            contentDescription = strings.get("MAP_ZOOM_OUT"),
            tint = palette.textPrimary,
            containerColor = palette.surface,
            onClick = onZoomOut
        )
    }
}

@Composable
internal fun MapTacticalLayersOverlay(
    strings: CadStrings,
    language: AppLanguage,
    unitId: String,
    unitAgency: UnitAgency,
    config: TacticalLayerConfig,
    bestRouteActive: Boolean,
    hasOffscreenSos: Boolean,
    hasSelectedPin: Boolean,
    onUpdate: ((TacticalLayerConfig) -> TacticalLayerConfig) -> Unit,
    onDismiss: () -> Unit
) {
    // Map & Tactical Layers Popover with transparent tap-outside-to-dismiss scrim
    // Constrained inside safe viewport insets so it never overlaps the top turn-by-turn card or bottom route bar
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    )
    val popoverTopInset = when {
        bestRouteActive && hasOffscreenSos -> 196.dp
        bestRouteActive -> 148.dp
        hasOffscreenSos -> 72.dp
        else -> 16.dp
    }
    val popoverBottomInset = if (hasSelectedPin) 172.dp else 20.dp
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                top = popoverTopInset,
                bottom = popoverBottomInset,
                start = 12.dp,
                end = 78.dp
            ),
        contentAlignment = Alignment.BottomEnd
    ) {
        TacticalLayersPopover(
            strings = strings,
            language = language,
            unitId = unitId,
            unitAgency = unitAgency,
            config = config,
            onUpdate = onUpdate,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun MapFloatingCircleButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    containerColor: Color,
    isActive: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalCadPalette.current
    val borderColor = if (isActive) {
        palette.secondaryAccent
    } else {
        palette.surfaceBorder
    }
    Surface(
        color = containerColor,
        shape = CircleShape,
        shadowElevation = if (palette.isNightMode) 4.dp else 6.dp,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .size(48.dp)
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

@Composable
private fun TacticalLayersPopover(
    strings: CadStrings,
    language: AppLanguage,
    unitId: String,
    unitAgency: UnitAgency,
    config: TacticalLayerConfig,
    onUpdate: ((TacticalLayerConfig) -> TacticalLayerConfig) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCadPalette.current
    val discipline = CadDictionary.localizeDiscipline(unitAgency.name, language)
    val accentBlue = palette.primaryAccent
    Surface(
        color = palette.surface.copy(alpha = 0.98f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, palette.surfaceBorder),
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
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$discipline • $unitId",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = palette.surfaceElevated,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, palette.surfaceBorder),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.close,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = palette.surfaceBorder)
            Spacer(Modifier.height(4.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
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
                    accentColor = palette.statusGreen,
                    onCheckedChange = { checked -> onUpdate { it.copy(publicAeds = checked) } }
                )
                TacticalLayerToggleRow(
                    label = strings.layerHospitalsTrauma,
                    checked = config.hospitalsTrauma,
                    accentColor = palette.statusGreen,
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
                    accentColor = palette.statusAmber,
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
                    accentColor = palette.statusAmber,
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
            HorizontalDivider(color = palette.surfaceBorder)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "$discipline • ${config.activeCount}",
                color = palette.textSecondary,
                fontSize = 12.sp,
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
    val palette = LocalCadPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = if (checked) palette.textPrimary else palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 4.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.scale(0.78f),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accentColor,
                uncheckedThumbColor = if (palette.isNightMode) palette.textPrimary else Color.White,
                uncheckedTrackColor = palette.surfaceBorder,
                uncheckedBorderColor = palette.surfaceBorder
            )
        )
    }
}
