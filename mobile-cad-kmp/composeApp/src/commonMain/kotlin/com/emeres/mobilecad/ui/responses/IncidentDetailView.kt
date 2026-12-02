package com.emeres.mobilecad.ui.responses

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.i18n.CadDictionary
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.i18n.LocalCadDictionary
import com.emeres.mobilecad.model.PremiseCaution
import com.emeres.mobilecad.model.PremiseCautionSeverity
import com.emeres.mobilecad.model.ResourceStatus
import com.emeres.mobilecad.model.ResponseDetailTab
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.platform.PlatformChatAudio
import com.emeres.mobilecad.theme.CadMetaPill
import com.emeres.mobilecad.theme.CadPriorityBadge
import com.emeres.mobilecad.theme.CadSectionTitleStyle
import com.emeres.mobilecad.theme.CadStatePill
import com.emeres.mobilecad.theme.LocalCadPalette
import com.emeres.mobilecad.theme.formatDisplayAddress
import com.emeres.mobilecad.theme.formatElapsedDuration
import com.emeres.mobilecad.ui.cleanUnitCallsigns
import com.emeres.mobilecad.ui.nextStatusFor
import com.emeres.mobilecad.ui.statusSemanticColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IncidentDetailView(
    strings: CadStrings,
    language: AppLanguage,
    unitStatus: ResourceStatus,
    incident: ResponseIncident?,
    selectedTab: ResponseDetailTab,
    onBack: () -> Unit,
    onSelectTab: (ResponseDetailTab) -> Unit,
    onAssignIncident: (String) -> Unit,
    onAdvanceStatus: (ResourceStatus) -> Unit,
    onAddNote: (String, String, String?) -> Unit,
    onToggleTask: (String, String) -> Unit,
    onFinalize: (String, List<String>) -> Unit,
    onBestRoute: (ResponseIncident) -> Unit,
    onAddInvolvedPerson: (seq: String, fullName: String, role: String, ageOrDob: String, phone: String, notes: String) -> Unit = { _, _, _, _, _, _ -> },
    onAddInvolvedVehicle: (seq: String, plate: String, provinceState: String, makeModel: String, color: String, role: String, notes: String) -> Unit = { _, _, _, _, _, _, _ -> },
    onAddInvolvedCaller: (seq: String, name: String, isAnonymous: Boolean, phone: String, relationOrLocation: String, notes: String) -> Unit = { _, _, _, _, _, _ -> }
) {
    val palette = LocalCadPalette.current
    val dict = LocalCadDictionary.current
    val isFrench = language == AppLanguage.FR
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    if (incident == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No incident selected", color = palette.textSecondary)
        }
        return
    }

    var activeIncidentSeq by remember { mutableStateOf(incident.sequenceNumber) }
    LaunchedEffect(incident.sequenceNumber) {
        if (activeIncidentSeq != incident.sequenceNumber) {
            activeIncidentSeq = incident.sequenceNumber
            if (selectedTab != ResponseDetailTab.DETAILS) {
                onSelectTab(ResponseDetailTab.DETAILS)
            }
        }
    }

    val priorityColor = when (incident.priority) {
        1 -> palette.sosRed
        2 -> palette.statusAmber
        else -> palette.statusBlue
    }
    val nextStatus = nextStatusFor(unitStatus)
    val localizedType = CadDictionary.localizeIncidentType(incident.responseType, language)
    val currentStatusColor = statusSemanticColor(unitStatus, palette.isNightMode)
    val currentStatusText = if ((unitStatus == ResourceStatus.ON_SCENE || unitStatus == ResourceStatus.TRANSPORTING) && !palette.isNightMode) {
        Color(0xFFB45309)
    } else if (palette.isNightMode && currentStatusColor == Color(0xFF2563EB)) {
        Color(0xFF93C5FD)
    } else {
        currentStatusColor
    }

    val involvedCount = incident.persons.size + incident.vehicles.size + incident.callers.size
    val tabs = listOf(
        ResponseDetailTab.DETAILS to Pair(strings.tabDetails, null),
        ResponseDetailTab.NOTES to Pair(strings.tabNotes, incident.notes.size),
        ResponseDetailTab.UNITS_TASKS to Pair(dict.get("TAB_UNITS"), null),
        ResponseDetailTab.INVOLVED to Pair(strings.tabInvolved, involvedCount),
        ResponseDetailTab.FINALIZE to Pair(strings.tabFinalize, null)
    )
    val selectedTabIndex = tabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Incident Summary Header (collapsed single top bar above; no duplicate INCIDENT # pill)
            Surface(
                color = palette.surface,
                border = BorderStroke(1.dp, palette.surfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(priorityColor)
                    )

                    Column(
                        modifier = Modifier.weight(1f).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = palette.textPrimary
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CadPriorityBadge(priority = incident.priority)
                                    CadMetaPill(text = "${strings.alarmPrefix} ${incident.alarmLevel}")
                                    Text(
                                        text = incident.sequenceNumber,
                                        color = palette.textSecondary,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Text(
                                    text = formatDisplayAddress(incident.address),
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = localizedType,
                                    color = palette.textSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (!incident.isActive) {
                                Button(
                                    onClick = { onAssignIncident(incident.sequenceNumber) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.primaryAccent,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.defaultMinSize(minWidth = 88.dp, minHeight = 48.dp)
                                ) {
                                    Text(strings.assign, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onBestRoute(incident) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.primaryAccent),
                                    border = BorderStroke(1.dp, palette.primaryAccent),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.map, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Hide status progression banner on Finalize tab so only one commitment CTA appears
                        if (selectedTab != ResponseDetailTab.FINALIZE) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = currentStatusColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, currentStatusColor),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 56.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(currentStatusColor)
                                        )
                                        Text(
                                            text = unitStatus.label(isFrench).uppercase(),
                                            color = currentStatusText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        val previousStatus = unitStatus
                                        val targetStatus = nextStatus
                                        onAdvanceStatus(targetStatus)
                                        scope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            val res = snackbarHostState.showSnackbar(
                                                message = "${strings.status}: ${targetStatus.label(isFrench)}",
                                                actionLabel = if (isFrench) "Annuler" else "Undo",
                                                duration = SnackbarDuration.Short
                                            )
                                            if (res == SnackbarResult.ActionPerformed) {
                                                onAdvanceStatus(previousStatus)
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.primaryAccent,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 56.dp)
                                ) {
                                    Text(
                                        text = nextStatus.label(isFrench),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // PrimaryScrollableTabRow (48.dp height, 14.sp text, 3.dp #2563EB indicator, compact count badge)
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = palette.surface,
                contentColor = palette.primaryAccent,
                edgePadding = 8.dp,
                indicator = {
                    TabRowDefaults.PrimaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(selectedTabIndex, matchContentSize = false),
                        height = 3.dp,
                        color = palette.primaryAccent
                    )
                },
                divider = { HorizontalDivider(color = palette.surfaceBorder) }
            ) {
                tabs.forEach { (tab, labelAndCount) ->
                    val (label, count) = labelAndCount
                    val selected = tab == selectedTab
                    Tab(
                        selected = selected,
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) palette.primaryAccent else palette.textSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (count != null) {
                                    Surface(
                                        color = if (selected) palette.primaryAccent.copy(alpha = 0.16f) else palette.surfaceElevated,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) palette.primaryAccent.copy(alpha = 0.5f) else palette.surfaceBorder
                                        )
                                    ) {
                                        Text(
                                            text = "$count",
                                            color = if (selected) palette.primaryAccent else palette.textSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                when (selectedTab) {
                    ResponseDetailTab.DETAILS -> DetailsTab(
                        strings = strings,
                        isFrench = isFrench,
                        incident = incident,
                        onOpenAllNotes = { onSelectTab(ResponseDetailTab.NOTES) }
                    )
                    ResponseDetailTab.NOTES -> NotesTab(strings, isFrench, incident, onAddNote)
                    ResponseDetailTab.UNITS_TASKS -> UnitsTasksTab(strings, isFrench, incident, onToggleTask)
                    ResponseDetailTab.INVOLVED -> InvolvedTab(
                        strings = strings,
                        incident = incident,
                        onAddPerson = { fullName, role, ageOrDob, phone, notes ->
                            onAddInvolvedPerson(incident.sequenceNumber, fullName, role, ageOrDob, phone, notes)
                        },
                        onAddVehicle = { plate, prov, makeModel, color, role, notes ->
                            onAddInvolvedVehicle(incident.sequenceNumber, plate, prov, makeModel, color, role, notes)
                        },
                        onAddCaller = { name, isAnonymous, phone, relation, notes ->
                            onAddInvolvedCaller(incident.sequenceNumber, name, isAnonymous, phone, relation, notes)
                        }
                    )
                    ResponseDetailTab.FINALIZE -> FinalizeTab(strings, isFrench, unitStatus, incident, onFinalize)
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
        ) { data ->
            Snackbar(
                containerColor = Color(0xFF0F172A),
                contentColor = Color.White,
                actionContentColor = Color(0xFF60A5FA),
                shape = RoundedCornerShape(12.dp),
                action = data.visuals.actionLabel?.let { actionLabel ->
                    {
                        TextButton(
                            onClick = { data.performAction() },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(actionLabel, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            ) {
                Text(data.visuals.message, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private enum class BannerKind { CRITICAL, HAZARD, PREMISE_INFO }

private data class SplitCautionBanner(
    val text: String,
    val kind: BannerKind
)

private fun splitAndOrderCautions(cautions: List<PremiseCaution>): List<SplitCautionBanner> {
    val result = mutableListOf<SplitCautionBanner>()
    cautions.forEach { caution ->
        val parts = caution.label.split("•").map { it.trim() }.filter { it.isNotEmpty() }
        parts.forEach { part ->
            val upper = part.uppercase()
            val kind = when {
                "WEAPON" in upper || "VIOLENCE" in upper || "ASSAULT" in upper || "ARME" in upper || "DOG" in upper ->
                    BannerKind.CRITICAL
                "OXYGEN" in upper || "HAZMAT" in upper || "GAS" in upper || "FIRE" in upper || "OXYG" in upper ->
                    BannerKind.HAZARD
                "KNOX" in upper || "KEY" in upper || "CODE" in upper || "ACCESS" in upper || "STAIRWELL" in upper ->
                    BannerKind.PREMISE_INFO
                caution.severity == PremiseCautionSeverity.HIGH_RISK ->
                    BannerKind.CRITICAL
                else ->
                    BannerKind.HAZARD
            }
            result.add(SplitCautionBanner(part, kind))
        }
    }
    return result.sortedBy {
        when (it.kind) {
            BannerKind.CRITICAL -> 0
            BannerKind.HAZARD -> 1
            BannerKind.PREMISE_INFO -> 2
        }
    }
}

private fun bannerIconFor(banner: SplitCautionBanner): ImageVector {
    val upper = banner.text.uppercase()
    return when {
        banner.kind == BannerKind.CRITICAL -> Icons.Rounded.GppMaybe
        banner.kind == BannerKind.PREMISE_INFO -> Icons.Rounded.VpnKey
        "OXYGEN" in upper || "HAZMAT" in upper || "GAS" in upper || "FIRE" in upper -> Icons.Rounded.LocalFireDepartment
        else -> Icons.Rounded.Warning
    }
}

@Composable
private fun DetailsTab(
    strings: CadStrings,
    isFrench: Boolean,
    incident: ResponseIncident,
    onOpenAllNotes: () -> Unit
) {
    val palette = LocalCadPalette.current
    var priorHistoryExpanded by remember(incident.sequenceNumber) { mutableStateOf(false) }
    val splitBanners = remember(incident.premiseCautions) { splitAndOrderCautions(incident.premiseCautions) }
    val cleanUnits = remember(incident.dispatchedResources) {
        cleanUnitCallsigns(incident.dispatchedResources)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Cross-streets on own line + max 2 unit chips + "+N"
        if (incident.crossStreet.isNotBlank() || cleanUnits.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (incident.crossStreet.isNotBlank()) {
                    Text(
                        text = formatDisplayAddress(incident.crossStreet),
                        color = palette.textSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (cleanUnits.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        cleanUnits.take(2).forEach { unit ->
                            CadMetaPill(text = unit)
                        }
                        if (cleanUnits.size > 2) {
                            CadMetaPill(text = "+${cleanUnits.size - 2}")
                        }
                    }
                }
            }
        }

        // Split Hazard vs. Premise Access Banners (8.dp gap, 12.dp H / 10.dp V padding, matching Day/Night tinted recipe)
        if (splitBanners.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                splitBanners.forEach { banner ->
                    val (bg, border, fg) = when (banner.kind) {
                        BannerKind.CRITICAL -> Triple(
                            palette.sosRed.copy(alpha = if (palette.isNightMode) 0.18f else 0.10f),
                            palette.sosRed,
                            if (palette.isNightMode) Color(0xFFFCA5A5) else Color(0xFF991B1B)
                        )
                        BannerKind.HAZARD -> Triple(
                            palette.statusAmber.copy(alpha = if (palette.isNightMode) 0.18f else 0.12f),
                            palette.statusAmber,
                            if (palette.isNightMode) Color(0xFFFDE68A) else Color(0xFF92400E)
                        )
                        BannerKind.PREMISE_INFO -> Triple(
                            palette.primaryAccent.copy(alpha = if (palette.isNightMode) 0.16f else 0.09f),
                            palette.primaryAccent.copy(alpha = 0.65f),
                            if (palette.isNightMode) Color(0xFF93C5FD) else Color(0xFF1E3A8A)
                        )
                    }
                    Surface(
                        color = bg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = bannerIconFor(banner),
                                contentDescription = banner.text,
                                tint = fg,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = banner.text,
                                color = fg,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Full-width 48.dp expandable Prior History row directly under alerts
        if (incident.priorHistory.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { priorHistoryExpanded = !priorHistoryExpanded }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${strings.priorHistory} (${incident.priorHistory.size} ${strings.callsWord})",
                                color = palette.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Icon(
                            imageVector = if (priorHistoryExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (priorHistoryExpanded) {
                    Surface(
                        color = palette.surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.surfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            incident.priorHistory.forEachIndexed { idx, entry ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = entry.callType,
                                            color = palette.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = entry.date,
                                            color = palette.primaryAccent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                    }
                                    Text(
                                        text = entry.disposition,
                                        color = palette.textSecondary,
                                        fontSize = 13.sp
                                    )
                                }
                                if (idx < incident.priorHistory.lastIndex) {
                                    HorizontalDivider(color = palette.surfaceBorder.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Balanced 2x2 Metadata Grid (equal weight(1f) cells, 8.dp gap, 64.dp min height, Elapsed / ETA replacing duplicate Status)
        val elapsedAndEta = "${formatElapsedDuration(incident.elapsedSeconds)} • ${strings.etaLabel} 4 min"
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DetailFieldCard(
                label = if (isFrench) "Temps écoulé / HPA" else "Elapsed / ETA",
                value = elapsedAndEta,
                modifier = Modifier.weight(1f),
                useTabularNums = true
            )
            DetailFieldCard(
                label = strings.origin,
                value = incident.origin,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DetailFieldCard(
                label = strings.dispatchGroup,
                value = incident.dispatchGroup,
                modifier = Modifier.weight(1f)
            )
            DetailFieldCard(
                label = strings.agency,
                value = incident.agency,
                modifier = Modifier.weight(1f)
            )
        }

        // Latest Narrative Preview (2 lines + ellipsis) paired with 48.dp "See all (N)" row
        val latestNote = incident.notes.lastOrNull()
        if (latestNote != null) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.narrativeTimelineTitle,
                    style = CadSectionTitleStyle,
                    color = palette.textPrimary
                )
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = latestNote.author,
                                color = palette.primaryAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = latestNote.timestamp,
                                color = palette.textSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                        Text(
                            text = latestNote.text,
                            color = palette.textPrimary,
                            fontSize = 14.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenAllNotes() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isFrench) "Voir tout (${incident.notes.size})" else "See all (${incident.notes.size})",
                            color = palette.primaryAccent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = palette.primaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CadNarrativeTimelineCard(
    strings: CadStrings,
    isFrench: Boolean,
    incident: ResponseIncident
) {
    val palette = LocalCadPalette.current
    var previewAttachment by remember { mutableStateOf<String?>(null) }
    val railColor = if (palette.isNightMode) Color(0xFF3B4A63) else Color(0xFF94A3B8)
    val timestampColor = if (palette.isNightMode) Color(0xFF94A3B8) else Color(0xFF334155)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = strings.narrativeTimelineTitle,
            style = CadSectionTitleStyle,
            color = palette.textPrimary
        )

        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.surfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                incident.notes.forEachIndexed { idx, note ->
                    val roleColor = when (note.entryKind) {
                        "STATUS" -> palette.statusGreen
                        "FIELD_NOTE" -> palette.primaryAccent
                        else -> palette.statusAmber
                    }
                    val isPhoto = note.attachmentName?.let { name ->
                        val lower = name.lowercase()
                        lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp")
                    } == true

                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 2.dp timeline rail with 10.dp dots and 2.dp surface ring
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(16.dp).fillMaxHeight()
                        ) {
                            Spacer(Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(palette.surface)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(roleColor)
                            )
                            if (idx < incident.notes.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .weight(1f)
                                        .background(railColor)
                                )
                            }
                        }

                        // Author label + colored role dot, right-aligned 12.sp monospace tnum timestamp
                        Column(
                            modifier = Modifier.weight(1f).padding(bottom = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(roleColor)
                                    )
                                    Text(
                                        text = note.author,
                                        color = palette.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = note.timestamp,
                                    color = timestampColor,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            Text(
                                text = note.text,
                                color = palette.textPrimary,
                                fontSize = 14.sp
                            )

                            if (note.attachmentName != null) {
                                Spacer(Modifier.height(2.dp))
                                if (isPhoto) {
                                    // 64.dp rounded clickable photo thumbnail opening full-screen image viewer
                                    Surface(
                                        color = palette.surfaceElevated,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, palette.surfaceBorder),
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { previewAttachment = note.attachmentName }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(palette.primaryAccent.copy(alpha = 0.14f))
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CameraAlt,
                                                    contentDescription = note.attachmentName,
                                                    tint = palette.primaryAccent,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                Text(
                                                    text = "JPG",
                                                    color = palette.textPrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Surface(
                                        color = palette.surfaceElevated,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, palette.surfaceBorder),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { previewAttachment = note.attachmentName }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.AttachFile,
                                                contentDescription = null,
                                                tint = palette.primaryAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = note.attachmentName,
                                                color = palette.primaryAccent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Full-screen photo attachment viewer
    previewAttachment?.let { fileName ->
        AttachmentPreviewDialog(
            fileName = fileName,
            sequenceNumber = incident.sequenceNumber,
            isFrench = isFrench,
            closeContentDescription = strings.close,
            onDismiss = { previewAttachment = null }
        )
    }
}

@Composable
private fun FieldNoteComposerBar(
    strings: CadStrings,
    sequenceNumber: String,
    onAddNote: (String, String, String?) -> Unit
) {
    val palette = LocalCadPalette.current
    var noteDraft by remember(sequenceNumber) { mutableStateOf("") }
    var isDictating by remember(sequenceNumber) { mutableStateOf(false) }
    val hasDraft = noteDraft.trim().isNotEmpty()

    DisposableEffect(sequenceNumber) {
        onDispose {
            if (isDictating) PlatformChatAudio.stopDictation()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalDivider(color = palette.surfaceBorder)
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, if (isDictating) palette.primaryAccent else palette.surfaceBorder),
            shadowElevation = if (palette.isNightMode) 0.dp else 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = palette.background,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (isDictating) palette.primaryAccent else palette.surfaceBorder),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (noteDraft.isEmpty()) {
                            Text(
                                text = if (isDictating) strings.listeningHint else strings.addFieldNoteHint,
                                color = if (isDictating) palette.primaryAccent else palette.textSecondary,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = noteDraft,
                            onValueChange = { noteDraft = it },
                            singleLine = false,
                            maxLines = 3,
                            textStyle = TextStyle(color = palette.textPrimary, fontSize = 14.sp),
                            cursorBrush = SolidColor(palette.primaryAccent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 48.dp x 48.dp Mic touch target
                Surface(
                    color = if (isDictating) palette.primaryAccent.copy(alpha = 0.16f) else palette.surfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (isDictating) palette.primaryAccent else palette.surfaceBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (isDictating) {
                                PlatformChatAudio.stopDictation()
                                isDictating = false
                            } else {
                                isDictating = true
                                PlatformChatAudio.startDictation(
                                    onPartialResult = { partial ->
                                        if (partial.isNotBlank()) noteDraft = partial
                                    },
                                    onFinalResult = { finalText ->
                                        if (finalText.isNotBlank()) noteDraft = finalText
                                        isDictating = false
                                    },
                                    onError = { isDictating = false }
                                )
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = strings.attachVoice,
                            tint = if (isDictating) palette.primaryAccent else palette.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // 48.dp x 48.dp Send touch target (filled #2563EB only when text is non-empty)
                Surface(
                    color = if (hasDraft) palette.primaryAccent else palette.surfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (hasDraft) palette.primaryAccent else palette.surfaceBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = hasDraft) {
                            if (isDictating) {
                                PlatformChatAudio.stopDictation()
                                isDictating = false
                            }
                            onAddNote(sequenceNumber, noteDraft.trim(), null)
                            noteDraft = ""
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = strings.send,
                            tint = if (hasDraft) Color.White else palette.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailFieldCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    useTabularNums: Boolean = false
) {
    val palette = LocalCadPalette.current
    val mutedKeyColor = if (palette.isNightMode) Color(0xFF94A3B8) else Color(0xFF475569)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp),
        colors = CardDefaults.cardColors(containerColor = palette.surface),
        border = BorderStroke(1.dp, palette.surfaceBorder),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                color = mutedKeyColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = value,
                color = palette.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                style = if (useTabularNums) TextStyle(fontFeatureSettings = "tnum") else TextStyle.Default,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NotesTab(
    strings: CadStrings,
    isFrench: Boolean,
    incident: ResponseIncident,
    onAddNote: (String, String, String?) -> Unit
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(incident.sequenceNumber, incident.notes.size) {
        if (incident.notes.isNotEmpty()) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CadNarrativeTimelineCard(strings = strings, isFrench = isFrench, incident = incident)
            Spacer(Modifier.height(4.dp))
        }
        Spacer(Modifier.height(8.dp))
        FieldNoteComposerBar(
            strings = strings,
            sequenceNumber = incident.sequenceNumber,
            onAddNote = onAddNote
        )
    }
}

private data class ParsedDispatchedUnit(
    val callsign: String,
    val roleLabel: String,
    val isOwnUnit: Boolean,
    val disciplineIcon: ImageVector,
    val statusEtaText: String,
    val statusColor: Color
)

private fun parseDispatchedUnit(
    raw: String,
    isFrench: Boolean,
    ownUnitId: String = "AMB1"
): ParsedDispatchedUnit {
    val trimmed = raw.trim()
    val rolePrefix = when {
        trimmed.startsWith("(A)") -> "A"
        trimmed.startsWith("(S)") -> "S"
        else -> ""
    }
    val callsign = trimmed.removePrefix("(A)").removePrefix("(S)").trim()
    val isOwn = callsign.equals(ownUnitId, ignoreCase = true)
    val roleLabel = when {
        rolePrefix == "A" && isOwn -> if (isFrench) "Primaire" else "Primary"
        rolePrefix == "S" -> if (isFrench) "Secondaire" else "Secondary"
        rolePrefix == "A" -> if (isFrench) "Renfort" else "Assist"
        else -> if (isFrench) "Assigné" else "Assigned"
    }
    val upper = callsign.uppercase()
    val icon = when {
        upper.startsWith("POL") || upper.startsWith("CAR") || upper.startsWith("PD") -> Icons.Rounded.Shield
        upper.startsWith("CHEF") || upper.startsWith("ENG") || upper.startsWith("FIRE") || upper.startsWith("POMP") -> Icons.Rounded.LocalFireDepartment
        else -> Icons.Rounded.Favorite
    }
    val (statusText, color) = when {
        isOwn -> (if (isFrench) "En route • 4 min" else "En Route • 4m") to Color(0xFF2563EB)
        rolePrefix == "S" -> (if (isFrench) "En route • 6 min" else "En Route • 6m") to Color(0xFFF59E0B)
        else -> (if (isFrench) "Sur les lieux" else "On Scene") to Color(0xFF15803D)
    }
    return ParsedDispatchedUnit(
        callsign = callsign,
        roleLabel = roleLabel,
        isOwnUnit = isOwn,
        disciplineIcon = icon,
        statusEtaText = statusText,
        statusColor = color
    )
}

@Composable
private fun UnitsTasksTab(
    strings: CadStrings,
    isFrench: Boolean,
    incident: ResponseIncident,
    onToggleTask: (String, String) -> Unit
) {
    val palette = LocalCadPalette.current
    val parsedUnits = remember(incident.dispatchedResources, isFrench) {
        incident.dispatchedResources
            .map { parseDispatchedUnit(it, isFrench) }
            .sortedByDescending { it.isOwnUnit }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = strings.dispatchedResources,
            style = CadSectionTitleStyle,
            color = palette.textPrimary
        )

        parsedUnits.forEach { unit ->
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (unit.isOwnUnit) palette.primaryAccent.copy(alpha = 0.7f) else palette.surfaceBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (unit.isOwnUnit) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .fillMaxHeight()
                                .background(palette.primaryAccent)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.surfaceElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = unit.disciplineIcon,
                                    contentDescription = null,
                                    tint = if (unit.isOwnUnit) palette.primaryAccent else palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = unit.callsign,
                                        color = palette.textPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    if (unit.isOwnUnit) {
                                        Surface(
                                            color = palette.primaryAccent,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (isFrench) "Vous" else "You",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    color = palette.surfaceElevated,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, palette.surfaceBorder)
                                ) {
                                    Text(
                                        text = unit.roleLabel,
                                        color = palette.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        CadStatePill(
                            label = unit.statusEtaText,
                            accent = unit.statusColor
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = strings.tasks,
            style = CadSectionTitleStyle,
            color = palette.textPrimary
        )

        if (incident.tasks.isEmpty()) {
            Text(strings.noAssignedTasks, color = palette.textSecondary, fontSize = 14.sp)
        } else {
            val uncheckedStroke = if (palette.isNightMode) Color(0xFF94A3B8) else Color(0xFF475569)
            incident.tasks.forEach { task ->
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .toggleable(
                            value = task.completed,
                            role = Role.Checkbox,
                            onValueChange = { onToggleTask(incident.sequenceNumber, task.id) }
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 22.dp checkbox with 2.dp unchecked stroke (>= 3:1 contrast in Night)
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (task.completed) palette.statusGreen else Color.Transparent)
                                .border(
                                    width = 2.dp,
                                    color = if (task.completed) palette.statusGreen else uncheckedStroke,
                                    shape = RoundedCornerShape(6.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (task.completed) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = task.title,
                                color = if (task.completed) palette.textSecondary else palette.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (task.completed) FontWeight.Normal else FontWeight.Medium
                            )
                            if (task.completed) {
                                Text(
                                    text = if (isFrench) "Complété • ${incident.createdTime.take(5)}" else "Completed • ${incident.createdTime.take(5)}",
                                    color = palette.statusGreen,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun maskMedicareId(raw: String): String {
    val parts = raw.trim().split(Regex("\\s+"))
    return if (parts.size >= 3) {
        "${parts.first()} ••••• ${parts.last()}"
    } else if (raw.length > 6) {
        "${raw.take(4)} ••••• ${raw.takeLast(4)}"
    } else {
        raw
    }
}

@Composable
private fun InvolvedSectionHeader(
    icon: ImageVector,
    title: String,
    count: Int
) {
    val palette = LocalCadPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.primaryAccent.copy(alpha = if (palette.isNightMode) 0.20f else 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.primaryAccent,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = title,
            style = CadSectionTitleStyle,
            color = palette.textPrimary
        )
        Surface(
            color = palette.surfaceElevated,
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, palette.surfaceBorder)
        ) {
            Text(
                text = "$count",
                color = palette.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun InvolvedTab(
    strings: CadStrings,
    incident: ResponseIncident,
    onAddPerson: (fullName: String, role: String, ageOrDob: String, phone: String, notes: String) -> Unit,
    onAddVehicle: (plate: String, provinceState: String, makeModel: String, color: String, role: String, notes: String) -> Unit,
    onAddCaller: (name: String, isAnonymous: Boolean, phone: String, relationOrLocation: String, notes: String) -> Unit
) {
    val palette = LocalCadPalette.current
    val dict = LocalCadDictionary.current
    val uriHandler = LocalUriHandler.current
    var showAddSheet by remember(incident.sequenceNumber) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Top Action Bar with compact "+ Add Involved" button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CadMetaPill(text = "${dict.get("LBL_PERSONS")}: ${incident.persons.size}")
                CadMetaPill(text = "${strings.vehicles}: ${incident.vehicles.size}")
            }
            Button(
                onClick = { showAddSheet = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primaryAccent,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.defaultMinSize(minHeight = 40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = dict.get("INVOLVED_BTN_ADD"),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Section 1: Persons
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            InvolvedSectionHeader(
                icon = Icons.Rounded.Person,
                title = dict.get("LBL_PERSONS"),
                count = incident.persons.size
            )
            if (incident.persons.isEmpty()) {
                Text(strings.noneRecorded, color = palette.textSecondary, fontSize = 13.sp)
            } else {
                incident.persons.forEach { p ->
                    var revealMedicare by remember(p.id) { mutableStateOf(false) }
                    val rawHospital = p.destinationHospital?.trim().orEmpty()
                    val cleanHospital = rawHospital.replace(Regex("\\s*\\(SDDH\\)\\s*"), "").trim()
                    val ageDisplay = p.ageOrDob?.trim()?.takeIf { it.isNotEmpty() }
                        ?: p.age.takeIf { it > 0 }?.let { dict.get("INVOLVED_AGE_YEARS_FMT", it) }
                    val roleBadgeText = listOfNotNull(
                        p.involvement.takeIf { it.isNotBlank() },
                        ageDisplay
                    ).joinToString(" • ")

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.surfaceBorder),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.primaryAccent.copy(alpha = if (palette.isNightMode) 0.18f else 0.10f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = palette.primaryAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = p.fullName,
                                    color = palette.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (roleBadgeText.isNotEmpty()) {
                                    Surface(
                                        color = palette.surfaceElevated,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, palette.surfaceBorder)
                                    ) {
                                        Text(
                                            text = roleBadgeText,
                                            color = palette.textSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            // Optional Phone / Contact row
                            p.phone?.takeIf { it.isNotBlank() }?.let { phone ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            val digits = phone.filter { it.isDigit() || it == '+' }
                                            runCatching { uriHandler.openUri("tel:$digits") }
                                        }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = dict.get("INVOLVED_CALL_ACTION_FMT", p.fullName),
                                        tint = palette.primaryAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = phone,
                                        color = palette.primaryAccent,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            // Optional Notes / Description
                            p.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                                Text(
                                    text = notes,
                                    color = palette.textSecondary,
                                    fontSize = 13.sp
                                )
                            }

                            // Masked Medicare/RAMQ row with 48.dp tap-to-reveal
                            p.medicareNumber?.takeIf { it.isNotBlank() }?.let { med ->
                                Surface(
                                    color = palette.surfaceElevated,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, palette.surfaceBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { revealMedicare = !revealMedicare }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${dict.get("LBL_MEDICARE")}: ${if (revealMedicare) med else maskMedicareId(med)}",
                                            color = palette.textPrimary,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = if (revealMedicare) dict.get("INVOLVED_BTN_HIDE") else dict.get("INVOLVED_BTN_REVEAL"),
                                            color = palette.primaryAccent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Hospital destination on its own line with icon (duplicate SDDH removed)
                            if (cleanHospital.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = null,
                                        tint = palette.primaryAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${dict.get("LBL_DEST")}: $cleanHospital",
                                        color = palette.textSecondary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = palette.surfaceBorder)

        // Section 2: Vehicles
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            InvolvedSectionHeader(
                icon = Icons.Rounded.DirectionsCar,
                title = strings.vehicles,
                count = incident.vehicles.size
            )
            if (incident.vehicles.isEmpty()) {
                Text(strings.noneRecorded, color = palette.textSecondary, fontSize = 13.sp)
            } else {
                incident.vehicles.forEach { v ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.surfaceBorder),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.statusAmber.copy(alpha = if (palette.isNightMode) 0.18f else 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsCar,
                                        contentDescription = null,
                                        tint = palette.statusAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = v.plate,
                                        color = palette.textPrimary,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    v.provinceState?.takeIf { it.isNotBlank() }?.let { prov ->
                                        Surface(
                                            color = palette.surfaceElevated,
                                            shape = RoundedCornerShape(5.dp),
                                            border = BorderStroke(1.dp, palette.surfaceBorder)
                                        ) {
                                            Text(
                                                text = prov,
                                                color = palette.textSecondary,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    if (v.makeModel.isNotBlank()) {
                                        Text(
                                            text = "• ${v.makeModel}",
                                            color = palette.textPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (v.involvement.isNotBlank()) {
                                    Surface(
                                        color = palette.surfaceElevated,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, palette.surfaceBorder)
                                    ) {
                                        Text(
                                            text = v.involvement,
                                            color = palette.textSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            val metaLine = listOfNotNull(
                                v.color.takeIf { it.isNotBlank() },
                                v.notes?.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            if (metaLine.isNotEmpty()) {
                                Text(
                                    text = metaLine,
                                    color = palette.textSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = palette.surfaceBorder)

        // Section 3: Callers / RP
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            InvolvedSectionHeader(
                icon = Icons.Rounded.Call,
                title = strings.callers,
                count = incident.callers.size
            )
            if (incident.callers.isEmpty()) {
                Text(strings.noneRecorded, color = palette.textSecondary, fontSize = 13.sp)
            } else {
                incident.callers.forEach { c ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.surfaceBorder),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.statusGreen.copy(alpha = if (palette.isNightMode) 0.18f else 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = null,
                                    tint = palette.statusGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = c.name,
                                        color = palette.textPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    c.relationOrLocation?.takeIf { it.isNotBlank() }?.let { rel ->
                                        Surface(
                                            color = palette.surfaceElevated,
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(1.dp, palette.surfaceBorder)
                                        ) {
                                            Text(
                                                text = rel,
                                                color = palette.textSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                val subLine = listOfNotNull(
                                    c.phone.takeIf { it.isNotBlank() },
                                    c.notes.takeIf { it.isNotBlank() }
                                ).joinToString(" • ")
                                if (subLine.isNotEmpty()) {
                                    Text(
                                        text = subLine,
                                        color = palette.textSecondary,
                                        fontFamily = if (c.phone.isNotBlank()) FontFamily.Monospace else FontFamily.Default,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                            if (c.phone.isNotBlank()) {
                                Surface(
                                    color = palette.primaryAccent.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, palette.primaryAccent),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            val digits = c.phone.filter { it.isDigit() || it == '+' }
                                            runCatching { uriHandler.openUri("tel:$digits") }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Call,
                                            contentDescription = dict.get("INVOLVED_CALL_ACTION_FMT", c.name),
                                            tint = palette.primaryAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddInvolvedModalSheet(
            onDismiss = { showAddSheet = false },
            onAddPerson = { fullName, role, ageOrDob, phone, notes ->
                showAddSheet = false
                onAddPerson(fullName, role, ageOrDob, phone, notes)
            },
            onAddVehicle = { plate, prov, makeModel, color, role, notes ->
                showAddSheet = false
                onAddVehicle(plate, prov, makeModel, color, role, notes)
            },
            onAddCaller = { name, isAnonymous, phone, relation, notes ->
                showAddSheet = false
                onAddCaller(name, isAnonymous, phone, relation, notes)
            }
        )
    }
}

@Composable
private fun FinalizeTab(
    strings: CadStrings,
    isFrench: Boolean,
    unitStatus: ResourceStatus,
    incident: ResponseIncident,
    onFinalize: (String, List<String>) -> Unit
) {
    val palette = LocalCadPalette.current
    var selectedCode by remember(incident.sequenceNumber) { mutableStateOf<String?>(null) }
    var showConfirmDialog by remember(incident.sequenceNumber) { mutableStateOf(false) }
    val hasSelection = selectedCode != null
    val isBeforeOnScene = unitStatus in setOf(
        ResourceStatus.AVAILABLE,
        ResourceStatus.DISPATCHED,
        ResourceStatus.EN_ROUTE
    )
    val uncheckedStroke = if (palette.isNightMode) Color(0xFF94A3B8) else Color(0xFF475569)

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            // Pinned 56.dp CTA 12.dp above bottom nav with >= 4.5:1 contrast when enabled, disabled until code chosen
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Button(
                    onClick = { showConfirmDialog = true },
                    enabled = hasSelection,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF15803D),
                        contentColor = Color.White,
                        disabledContainerColor = palette.surfaceElevated.copy(alpha = 0.45f),
                        disabledContentColor = palette.textSecondary.copy(alpha = 0.55f)
                    )
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.finalizeAction,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isBeforeOnScene) {
                Surface(
                    color = palette.statusAmber.copy(alpha = if (palette.isNightMode) 0.18f else 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.statusAmber),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = if (palette.isNightMode) Color(0xFFFDE68A) else Color(0xFF92400E),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isFrench) {
                                "Statut actuel (${unitStatus.label(true)}) antérieur à Sur les lieux."
                            } else {
                                "Current status (${unitStatus.label(false)}) is earlier than On Scene."
                            },
                            color = if (palette.isNightMode) Color(0xFFFDE68A) else Color(0xFF92400E),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Text(
                text = strings.finalizeCodes,
                style = CadSectionTitleStyle,
                color = palette.textPrimary
            )

            // Mutually exclusive 56.dp selectable RadioButton rows with 2.dp stroke and 1.5.dp #2563EB selected border
            incident.availableFinalizationCodes.forEach { code ->
                val selected = selectedCode == code
                Surface(
                    color = if (selected) palette.primaryAccent.copy(alpha = 0.10f) else palette.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) palette.primaryAccent else palette.surfaceBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = { selectedCode = code }
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.dp,
                                    color = if (selected) palette.primaryAccent else uncheckedStroke,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(palette.primaryAccent)
                                )
                            }
                        }
                        Text(
                            text = code,
                            color = palette.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    val chosenCode = selectedCode
    if (showConfirmDialog && chosenCode != null) {
        FinalizeConfirmDialog(
            strings = strings,
            isFrench = isFrench,
            sequenceNumber = incident.sequenceNumber,
            selectedCode = chosenCode,
            onDismiss = { showConfirmDialog = false },
            onConfirm = {
                showConfirmDialog = false
                onFinalize(incident.sequenceNumber, listOf(chosenCode))
            }
        )
    }
}
