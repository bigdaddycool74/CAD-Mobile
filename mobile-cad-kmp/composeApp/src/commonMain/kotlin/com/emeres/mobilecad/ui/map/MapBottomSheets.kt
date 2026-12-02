package com.emeres.mobilecad.ui.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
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
import com.emeres.mobilecad.platform.openExternalNavigation
import com.emeres.mobilecad.theme.CadPriorityBadge
import com.emeres.mobilecad.theme.LocalCadPalette
import com.emeres.mobilecad.theme.formatDisplayAddress
import com.emeres.mobilecad.ui.formatDistance
import com.emeres.mobilecad.ui.haversineMeters
import kotlin.math.roundToInt

private fun formatMapElapsed(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    val mStr = if (mins < 10) "0$mins" else "$mins"
    val sStr = if (secs < 10) "0$secs" else "$secs"
    return "$mStr:$sStr"
}

private fun localizeActiveRouteTitle(rawTitle: String, language: AppLanguage): String {
    val trimmed = rawTitle.trim()
    if (trimmed.isEmpty()) return trimmed
    val sep = " • "
    if (trimmed.contains(sep)) {
        val parts = trimmed.split(sep, limit = 2)
        val prefix = parts[0].trim()
        val tail = parts[1].trim()
        val localizedPrefix = when {
            prefix.equals("Unit", ignoreCase = true) || prefix.equals("Unité", ignoreCase = true) ->
                CadDictionary.getForLanguage(language, "LBL_UNIT_ID")
            else -> prefix
        }
        val localizedTail = when {
            tail.contains("(") && tail.endsWith(")") -> {
                val idx = tail.indexOf('(')
                val head = tail.substring(0, idx).trim()
                val inner = tail.substring(idx + 1, tail.length - 1).trim()
                "$head (${CadDictionary.localizeAgencyLabel(inner, language)})"
            }
            else -> {
                val asInc = CadDictionary.localizeIncidentType(tail, language)
                if (asInc != tail) asInc else CadDictionary.localizeHospitalDesignation(tail, language)
            }
        }
        return "$localizedPrefix$sep$localizedTail"
    }
    val asPin = CadDictionary.localizeDroppedPinLabel(trimmed, language)
    if (asPin != trimmed) return asPin
    return CadDictionary.localizeIncidentType(trimmed, language)
}

private fun localizeActiveRouteAddress(rawAddress: String, language: AppLanguage): String {
    val trimmed = rawAddress.trim()
    if (trimmed.isEmpty()) return trimmed
    val asEd = CadDictionary.localizeHospitalEdStatus(trimmed, language)
    if (asEd != trimmed) return asEd
    val asAgency = CadDictionary.localizeAgencyLabel(trimmed, language)
    if (asAgency != trimmed) return asAgency
    return formatDisplayAddress(trimmed)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MapActiveRouteBottomSheet(
    strings: CadStrings,
    language: AppLanguage,
    selectedPin: ResponseIncident,
    activeRouteTitle: String?,
    activeRouteAddress: String?,
    arrivedAtIncident: Boolean,
    simulateDriveActive: Boolean,
    simProgress: Float,
    simSpeedMultiplier: Int,
    simulatorModeEnabled: Boolean,
    routeSteps: List<RouteStepInfo>,
    currentStepIndex: Int,
    liveStepRemainingMeters: Double?,
    totalDistanceMeters: Double,
    totalDurationSeconds: Double,
    sheetExpanded: Boolean,
    onSheetExpandedChange: (Boolean) -> Unit,
    onOpenDetails: (ResponseIncident) -> Unit,
    onSelectSpeed: (Int) -> Unit,
    onToggleSimulateDrive: () -> Unit,
    onStopRouteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCadPalette.current
    var showSpeedMenu by remember { mutableStateOf(false) }

    val remainingMeters = when {
        arrivedAtIncident -> 0.0
        simulateDriveActive || simProgress > 0f ->
            if (totalDistanceMeters > 0.0) totalDistanceMeters * (1.0 - simProgress).coerceIn(0.0, 1.0) else 2400.0
        routeSteps.isNotEmpty() -> {
            val curIdx = currentStepIndex.coerceIn(0, routeSteps.lastIndex)
            val curRem = liveStepRemainingMeters ?: routeSteps[curIdx].distanceMeters
            val futureRem = if (curIdx + 1 <= routeSteps.lastIndex) {
                routeSteps.subList(curIdx + 1, routeSteps.size).sumOf { it.distanceMeters }
            } else 0.0
            (curRem + futureRem).coerceAtLeast(0.0)
        }
        totalDistanceMeters > 0.0 -> totalDistanceMeters
        else -> 2400.0
    }
    val remainingFraction = when {
        arrivedAtIncident -> 0.0
        simulateDriveActive || simProgress > 0f -> (1.0 - simProgress).coerceIn(0.0, 1.0)
        totalDistanceMeters > 0.0 -> (remainingMeters / totalDistanceMeters).coerceIn(0.0, 1.0)
        else -> 1.0
    }
    val etaMinutes = if (arrivedAtIncident) 0 else (((totalDurationSeconds * remainingFraction) / 60.0).roundToInt()).coerceAtLeast(1)
    val distText = if (arrivedAtIncident) "0 m" else formatDistance(remainingMeters)

    Surface(
        color = palette.surface.copy(alpha = 0.98f),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        border = BorderStroke(1.dp, palette.surfaceBorder),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -12f) onSheetExpandedChange(true)
                    else if (dragAmount > 12f) onSheetExpandedChange(false)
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
                    .clickable { onSheetExpandedChange(!sheetExpanded) },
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
            val destTitle = activeRouteTitle?.let { localizeActiveRouteTitle(it, language) }
                ?: "P${selectedPin.priority} • ${CadDictionary.localizeIncidentType(selectedPin.responseType, language)}"
            val destAddr = localizeActiveRouteAddress(activeRouteAddress ?: selectedPin.address, language)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSheetExpandedChange(!sheetExpanded) },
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
                    fontSize = 12.sp
                )
                Text(
                    text = "${selectedPin.agency} • ${selectedPin.dispatchGroup} • ${selectedPin.crossStreet}",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
                OutlinedButton(
                    onClick = { onOpenDetails(selectedPin) },
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.surfaceElevated,
                        contentColor = palette.primaryAccent
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = strings.openFullDetails,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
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
                            color = palette.statusGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(strings.etaLabel, color = palette.textSecondary, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                    Column {
                        Text(distText, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, softWrap = false)
                        Text(strings.distanceLabel, color = palette.textSecondary, fontSize = 12.sp, maxLines = 1, softWrap = false)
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
                                        .height(48.dp)
                                        .widthIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .combinedClickable(
                                            onClick = {
                                                val speeds = listOf(1, 2, 4, 8, 16)
                                                val nextIdx = (speeds.indexOf(simSpeedMultiplier) + 1) % speeds.size
                                                onSelectSpeed(speeds[nextIdx])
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
                                    onDismissRequest = { showSpeedMenu = false },
                                    containerColor = palette.surface
                                ) {
                                    listOf(1 to strings.get("MAP_SIM_REALTIME"), 2 to "2x", 4 to "4x", 8 to "8x", 16 to "16x").forEach { (spd, label) ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = label,
                                                    color = if (simSpeedMultiplier == spd) palette.primaryAccent else palette.textPrimary,
                                                    fontWeight = if (simSpeedMultiplier == spd) FontWeight.Bold else FontWeight.Normal,
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            },
                                            onClick = {
                                                onSelectSpeed(spd)
                                                showSpeedMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = onToggleSimulateDrive,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (simulateDriveActive) palette.statusAmber else palette.primaryAccent,
                                contentColor = if (simulateDriveActive) Color(0xFF1A1A1A) else Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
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
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    // Restrained dark-crimson outlined Stop control (solid red strictly reserved for SOS)
                    val stopCrimson = if (palette.isNightMode) Color(0xFFFCA5A5) else palette.sosRed
                    OutlinedButton(
                        onClick = onStopRouteClick,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = palette.sosRed.copy(alpha = if (palette.isNightMode) 0.18f else 0.08f),
                            contentColor = stopCrimson
                        ),
                        border = BorderStroke(1.dp, palette.sosRed.copy(alpha = 0.85f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = strings.stopRoute,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MapSelectedIncidentBottomSheet(
    strings: CadStrings,
    language: AppLanguage,
    selectedPin: ResponseIncident,
    elapsedTickerSeconds: Int,
    sheetExpanded: Boolean,
    onSheetExpandedChange: (Boolean) -> Unit,
    onOpenDetails: (ResponseIncident) -> Unit,
    onOpenNotes: (ResponseIncident) -> Unit,
    onOpenUnits: (ResponseIncident) -> Unit,
    onNavigateClick: (ResponseIncident) -> Unit,
    onNavigateLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCadPalette.current
    val elapsedStr = formatMapElapsed(selectedPin.elapsedSeconds + elapsedTickerSeconds)

    Surface(
        color = palette.surface.copy(alpha = 0.98f),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        border = BorderStroke(1.dp, palette.surfaceBorder),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -12f) onSheetExpandedChange(true)
                    else if (dragAmount > 12f) onSheetExpandedChange(false)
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
                    .clickable { onSheetExpandedChange(!sheetExpanded) },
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
                    .clickable { onSheetExpandedChange(!sheetExpanded) },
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
                    text = CadDictionary.localizeIncidentType(selectedPin.responseType, language),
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
                    fontSize = 12.sp
                )
                Text(
                    text = "${selectedPin.agency} • ${selectedPin.dispatchGroup}",
                    color = palette.textSecondary,
                    fontSize = 12.sp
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
                    onClick = { onNavigateClick(selectedPin) },
                    onLongClick = onNavigateLongClick
                )
            }
        }
    }
}

@Composable
internal fun DroppedPinConfirmationCard(
    strings: CadStrings,
    language: AppLanguage,
    droppedMapPin: DroppedMapPin,
    bestRouteActive: Boolean,
    onDismiss: () -> Unit,
    onNavigate: (DroppedMapPin) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCadPalette.current
    Surface(
        color = palette.surface.copy(alpha = 0.98f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, palette.surfaceBorder),
        shadowElevation = 12.dp,
        modifier = modifier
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
                        text = CadDictionary.localizeDroppedPinLabel(droppedMapPin.label, language),
                        color = palette.primaryAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatDisplayAddress(droppedMapPin.address),
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val latStr = ((droppedMapPin.lat * 10000.0).toInt() / 10000.0)
                    val lngStr = ((droppedMapPin.lng * 10000.0).toInt() / 10000.0)
                    Text(
                        text = if (bestRouteActive) "$latStr, $lngStr • ${strings.activeRoutePreserved}" else "$latStr, $lngStr",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.surfaceElevated,
                        contentColor = palette.textPrimary
                    ),
                    modifier = Modifier.weight(1f).height(56.dp)
                ) {
                    Text(
                        text = strings.dismiss,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = { onNavigate(droppedMapPin) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.4f).height(56.dp)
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
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun PinContextualMenuDialog(
    strings: CadStrings,
    language: AppLanguage,
    incident: ResponseIncident,
    onDismiss: () -> Unit,
    onDetails: () -> Unit,
    onAssign: () -> Unit,
    onNavigate: () -> Unit,
    onNotes: () -> Unit
) {
    val palette = LocalCadPalette.current
    val addressLine = buildString {
        append(formatDisplayAddress(incident.address))
        if (incident.crossStreet.isNotBlank()) {
            append(" • ")
            append(formatDisplayAddress(incident.crossStreet))
        }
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
                    CadPriorityBadge(priority = incident.priority)
                    Spacer(Modifier.width(8.dp))
                    Text(incident.sequenceNumber, color = palette.primaryAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Text(
                    text = CadDictionary.localizeIncidentType(incident.responseType, language),
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(addressLine, color = palette.textSecondary, fontSize = 12.sp)
                HorizontalDivider(color = palette.surfaceBorder)

                PinMenuActionRow(strings.tabDetails, Icons.Rounded.Info, palette.primaryAccent, onDetails)
                if (!incident.isActive) {
                    PinMenuActionRow(strings.assignSetActive, Icons.Rounded.AssignmentTurnedIn, palette.assignOrange, onAssign)
                }
                PinMenuActionRow(strings.turnByTurnRoute, Icons.Rounded.Navigation, palette.statusGreen, onNavigate)
                PinMenuActionRow("${strings.tabNotes} (${incident.notes.size})", Icons.AutoMirrored.Rounded.Notes, palette.secondaryAccent, onNotes)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = strings.close,
                            color = palette.primaryAccent,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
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
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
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
    // Uniform 48dp touch-target pills with subtle fills for reliable vehicle tapping
    Surface(
        color = if (filled) accent else palette.surfaceElevated,
        shape = RoundedCornerShape(11.dp),
        border = if (filled) null else BorderStroke(1.dp, palette.surfaceBorder),
        modifier = modifier
            .height(48.dp)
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
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun ExternalNavChooserDialog(
    strings: CadStrings,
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
        Triple(strings.get("NAV_PROVIDER_APPLE_MAPS"), "maps.apple.com", "https://maps.apple.com/?daddr=$lat,$lng&dirflg=d"),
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
                    text = strings.get("NAV_OPTIONS_TITLE"),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                Text(
                    text = "${formatDisplayAddress(incident.address)} ($lat, $lng)",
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
                        .heightIn(min = 56.dp)
                        .clickable { onUseInAppOsm() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(strings.get("NAV_IN_APP_TBT"), color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(Modifier.width(6.dp))
                                Surface(color = palette.statusGreen, shape = RoundedCornerShape(4.dp)) {
                                    Text(
                                        text = strings.get("TAG_DEFAULT"),
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(strings.get("NAV_IN_APP_SUBTITLE"), color = palette.textSecondary, fontSize = 12.sp)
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
                            .heightIn(min = 48.dp)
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
                                Text(domain, color = palette.textSecondary, fontSize = 12.sp)
                            }
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = strings.cancel,
                            color = palette.primaryAccent,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun FleetUnitInspectorSheet(
    strings: CadStrings,
    language: AppLanguage,
    unit: FleetUnitMarker,
    fromLat: Double,
    fromLng: Double,
    onDismiss: () -> Unit,
    onMessageUnit: (FleetUnitMarker) -> Unit,
    onRouteToUnit: (FleetUnitMarker) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCadPalette.current
    val isFrench = language == AppLanguage.FR
    val distMeters = haversineMeters(fromLat, fromLng, unit.lat, unit.lng)
    val etaMins = ((distMeters / 11.5) / 60.0).roundToInt().coerceAtLeast(1)
    val statusDotColor = when (unit.status) {
        ResourceStatus.ON_SCENE -> palette.statusBlue
        ResourceStatus.EN_ROUTE -> palette.statusAmber
        ResourceStatus.AVAILABLE -> palette.statusGreen
        ResourceStatus.DISPATCHED -> palette.statusBlue
        else -> palette.statusGray
    }
    val statusText = buildString {
        append(unit.status.label(isFrench).uppercase())
        if (!unit.activeIncident.isNullOrBlank()) {
            append(" • ")
            append(strings.get("MAP_INCIDENT_NUM_FMT", unit.activeIncident))
        }
    }

    Surface(
        color = palette.surface.copy(alpha = 0.98f),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        border = BorderStroke(1.dp, palette.surfaceBorder),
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
                        .background(palette.textSecondary.copy(alpha = 0.4f))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${unit.unitId} • ${CadDictionary.localizeAgencyLabel(unit.agencyLabel, language)}",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Surface(
                    color = statusDotColor.copy(alpha = if (palette.isNightMode) 0.20f else 0.12f),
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
                            color = palette.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.get("LBL_CREW_FMT", unit.crew.joinToString(", ")),
                    color = palette.textPrimary,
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
                        tint = palette.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = strings.get("MAP_DISTANCE_ETA_FMT", formatDistance(distMeters), etaMins),
                        color = palette.textSecondary,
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
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.surfaceElevated,
                        contentColor = palette.textPrimary
                    ),
                    modifier = Modifier.weight(1f).height(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                        contentDescription = null,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = strings.messageUnit,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = { onRouteToUnit(unit) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primaryAccent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f).height(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = strings.routeToUnit,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun HospitalFacilityInspectorSheet(
    strings: CadStrings,
    language: AppLanguage,
    hospital: HospitalFacility,
    fromLat: Double,
    fromLng: Double,
    hasActiveRoute: Boolean,
    onDismiss: () -> Unit,
    onNavigateToHospital: (HospitalFacility) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCadPalette.current
    val distMeters = haversineMeters(fromLat, fromLng, hospital.lat, hospital.lng)
    val etaMins = ((distMeters / 11.5) / 60.0).roundToInt().coerceAtLeast(1)
    val localizedDesignation = CadDictionary.localizeHospitalDesignation(hospital.designation, language)
    val localizedEdStatus = CadDictionary.localizeHospitalEdStatus(hospital.edStatus, language)
    val edAccent = when {
        "divert" in hospital.edStatus.lowercase() || "détournement" in hospital.edStatus.lowercase() -> palette.statusAmber
        "closed" in hospital.edStatus.lowercase() || "fermée" in hospital.edStatus.lowercase() -> palette.sosRed
        else -> palette.statusGreen
    }
    val edBadgeBg = edAccent.copy(alpha = if (palette.isNightMode) 0.22f else 0.12f)
    val edBadgeText = if (palette.isNightMode) palette.textPrimary else edAccent

    Surface(
        color = palette.surface.copy(alpha = 0.98f),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        border = BorderStroke(1.dp, palette.surfaceBorder),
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
                        .background(palette.textSecondary.copy(alpha = 0.4f))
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
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = localizedDesignation,
                        color = palette.statusGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = edBadgeBg,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, edAccent.copy(alpha = 0.65f))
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
                                .background(edAccent)
                        )
                        Text(
                            text = localizedEdStatus,
                            color = edBadgeText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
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
                        tint = palette.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${formatDistance(distMeters)} • $etaMins min",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                if (hasActiveRoute) {
                    Text(
                        text = strings.activeRoutePreserved,
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Button(
                onClick = { onNavigateToHospital(hospital) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primaryAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Navigation,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = if (hasActiveRoute) strings.replaceRouteHospital else strings.navigateToHospital,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
