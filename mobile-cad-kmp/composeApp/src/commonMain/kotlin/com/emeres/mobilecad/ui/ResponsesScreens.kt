package com.emeres.mobilecad.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.i18n.LocalCadDictionary
import com.emeres.mobilecad.i18n.localizeIncidentStatus
import com.emeres.mobilecad.model.PremiseCaution
import com.emeres.mobilecad.model.PremiseCautionSeverity
import com.emeres.mobilecad.model.ResourceStatus
import com.emeres.mobilecad.model.ResponseDetailTab
import com.emeres.mobilecad.model.ResponseFilter
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.model.ResponseNote
import com.emeres.mobilecad.platform.PlatformChatAudio
import com.emeres.mobilecad.platform.PlatformLocationService
import com.emeres.mobilecad.theme.CadMetaPill
import com.emeres.mobilecad.theme.CadPriorityBadge
import com.emeres.mobilecad.theme.CadStatePill
import com.emeres.mobilecad.theme.LocalCadPalette
import com.emeres.mobilecad.theme.formatDisplayAddress

private fun formatElapsed(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    val mStr = if (mins < 10) "0$mins" else "$mins"
    val sStr = if (secs < 10) "0$secs" else "$secs"
    return "$mStr:$sStr"
}

private fun nextStatusFor(current: ResourceStatus): ResourceStatus = when (current) {
    ResourceStatus.AVAILABLE -> ResourceStatus.EN_ROUTE
    ResourceStatus.DISPATCHED -> ResourceStatus.EN_ROUTE
    ResourceStatus.EN_ROUTE -> ResourceStatus.ON_SCENE
    ResourceStatus.ON_SCENE -> ResourceStatus.TRANSPORTING
    ResourceStatus.TRANSPORTING -> ResourceStatus.AT_HOSPITAL
    ResourceStatus.AT_HOSPITAL -> ResourceStatus.AVAILABLE
    ResourceStatus.OUT_OF_SERVICE -> ResourceStatus.AVAILABLE
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ResponsesListScreen(
    strings: CadStrings,
    language: AppLanguage = AppLanguage.EN,
    incidents: List<ResponseIncident>,
    selectedFilter: ResponseFilter,
    elapsedTickerSeconds: Int,
    unitLat: Double = 45.5580,
    unitLng: Double = -73.6880,
    onSelectFilter: (ResponseFilter) -> Unit,
    onSelectIncident: (String) -> Unit,
    onAssignIncident: (String) -> Unit,
    onNavigateMap: (ResponseIncident) -> Unit,
    onCreateOnViewCall: (address: String, callType: String, observation: String, lat: Double?, lng: Double?) -> Unit = { _, _, _, _, _ -> }
) {
    val palette = LocalCadPalette.current
    var showOnViewSheet by remember { mutableStateOf(false) }
    val filtered = remember(incidents, selectedFilter) {
        when (selectedFilter) {
            ResponseFilter.MY_RESPONSES -> incidents.filter { it.isAssignedToMe }
            ResponseFilter.WAITING -> incidents.filter { it.isWaiting || (!it.isActive && it.isAssignedToMe) }
            ResponseFilter.ALL -> incidents
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        // Filter Chips + Prominent "+ Self-Initiate" On-View Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                val filterChipSelectedBg = palette.primaryAccent.copy(alpha = if (palette.isNightMode) 0.24f else 0.12f)
                val filterChipSelectedText = if (palette.isNightMode) Color.White else palette.primaryAccent
                Surface(
                    color = if (selectedFilter == ResponseFilter.MY_RESPONSES) filterChipSelectedBg else palette.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (selectedFilter == ResponseFilter.MY_RESPONSES) palette.primaryAccent else palette.surfaceBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectFilter(ResponseFilter.MY_RESPONSES) }
                ) {
                    Text(
                        text = "${strings.filterMyShort} (${incidents.count { it.isAssignedToMe }})",
                        color = if (selectedFilter == ResponseFilter.MY_RESPONSES) filterChipSelectedText else palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
                Surface(
                    color = if (selectedFilter == ResponseFilter.WAITING) filterChipSelectedBg else palette.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (selectedFilter == ResponseFilter.WAITING) palette.primaryAccent else palette.surfaceBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectFilter(ResponseFilter.WAITING) }
                ) {
                    Text(
                        text = strings.filterWaiting,
                        color = if (selectedFilter == ResponseFilter.WAITING) filterChipSelectedText else palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
                Surface(
                    color = if (selectedFilter == ResponseFilter.ALL) filterChipSelectedBg else palette.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (selectedFilter == ResponseFilter.ALL) palette.primaryAccent else palette.surfaceBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectFilter(ResponseFilter.ALL) }
                ) {
                    Text(
                        text = "${strings.filterAll} (${incidents.size})",
                        color = if (selectedFilter == ResponseFilter.ALL) filterChipSelectedText else palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            Spacer(Modifier.width(6.dp))

            // Prominent + Self-Initiate (On-View) Action Pill in single Strata Brand Blue
            Surface(
                color = palette.primaryAccent,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showOnViewSheet = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = strings.selfInitiate,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = strings.selfInitiate,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filtered, key = { it.sequenceNumber }) { inc ->
                val priorityColor = when (inc.priority) {
                    1 -> palette.sosRed
                    2 -> palette.statusAmber
                    else -> palette.primaryAccent
                }
                val liveElapsed = formatElapsed(inc.elapsedSeconds + elapsedTickerSeconds)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectIncident(inc.sequenceNumber) },
                    colors = CardDefaults.cardColors(containerColor = palette.surface),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = if (palette.isNightMode) 0.dp else 1.5.dp
                    ),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        // Clean 4dp left-edge priority stripe across both Dark and Light modes
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .fillMaxHeight()
                                .background(priorityColor)
                        )

                        Column(modifier = Modifier.weight(1f).padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CadPriorityBadge(priority = inc.priority)
                                    CadMetaPill(text = inc.sequenceNumber)
                                    if (inc.isActive) {
                                        CadStatePill(label = strings.activeTag, accent = palette.statusGreen)
                                    } else if (inc.isAssignedToMe) {
                                        CadStatePill(label = strings.stackedTag, accent = palette.statusAmber)
                                    }
                                    if (inc.premiseCautions.isNotEmpty()) {
                                        val hasHighRisk = inc.premiseCautions.any { it.severity == PremiseCautionSeverity.HIGH_RISK }
                                        val cautionColor = if (hasHighRisk) palette.sosRed else palette.statusAmber
                                        CadMetaPill(
                                            text = "${inc.premiseCautions.size}",
                                            icon = Icons.Rounded.Warning,
                                            iconTint = cautionColor
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = liveElapsed,
                                        color = palette.textSecondary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            // Address-First Hero Line (bold, normalized Title Case)
                            Text(
                                text = formatDisplayAddress(inc.address),
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            // Strong Secondary Title: Incident Nature
                            Text(
                                text = inc.responseType,
                                color = palette.textPrimary.copy(alpha = 0.88f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            // Cross-street only (redundant status text removed)
                            if (inc.crossStreet.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = inc.crossStreet,
                                    color = palette.textSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!inc.isActive) {
                                    // Restrained secondary/outlined Assign control so stacked P2 cards never out-shout active P1
                                    OutlinedButton(
                                        onClick = { onAssignIncident(inc.sequenceNumber) },
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = palette.surfaceElevated,
                                            contentColor = palette.textPrimary
                                        ),
                                        border = BorderStroke(1.dp, palette.surfaceBorder),
                                        shape = RoundedCornerShape(20.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Text(strings.assign, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                                // Compact right-aligned Best Route pill
                                OutlinedButton(
                                    onClick = { onNavigateMap(inc) },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (inc.isActive) palette.primaryAccent.copy(alpha = if (palette.isNightMode) 0.16f else 0.08f) else Color.Transparent,
                                        contentColor = palette.primaryAccent
                                    ),
                                    border = BorderStroke(1.dp, if (inc.isActive) palette.primaryAccent else palette.surfaceBorder),
                                    shape = RoundedCornerShape(20.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(strings.bestRoute, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOnViewSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOnViewSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF0E1525)
        ) {
            SelfInitiateOnViewSheet(
                fallbackLat = unitLat,
                fallbackLng = unitLng,
                onDismiss = { showOnViewSheet = false },
                onCreate = { addr, callType, obs, lat, lng ->
                    showOnViewSheet = false
                    onCreateOnViewCall(addr, callType, obs, lat, lng)
                }
            )
        }
    }
}

@Composable
fun SelfInitiateOnViewScreen(
    fallbackLat: Double,
    fallbackLng: Double,
    onBack: () -> Unit,
    onCreate: (address: String, callType: String, observation: String, lat: Double?, lng: Double?) -> Unit
) {
    val palette = LocalCadPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp)
    ) {
        SelfInitiateOnViewSheet(
            fallbackLat = fallbackLat,
            fallbackLng = fallbackLng,
            onDismiss = onBack,
            onCreate = onCreate
        )
    }
}

@Composable
private fun SelfInitiateOnViewSheet(
    fallbackLat: Double,
    fallbackLng: Double,
    onDismiss: () -> Unit,
    onCreate: (address: String, callType: String, observation: String, lat: Double?, lng: Double?) -> Unit
) {
    val palette = LocalCadPalette.current
    val dict = LocalCadDictionary.current
    val locatingText = dict.get("SIA_LOCATING_ADDRESS")
    var resolvedAddress by remember { mutableStateOf(locatingText) }
    var isEditingAddress by remember { mutableStateOf(false) }
    var accuracyMeters by remember { mutableFloatStateOf(4f) }
    var lockedLat by remember { mutableStateOf<Double?>(fallbackLat) }
    var lockedLng by remember { mutableStateOf<Double?>(fallbackLng) }
    var gpsLocked by remember { mutableStateOf(false) }
    var selectedTypeKey by remember { mutableStateOf("SIA_TYPE_TRAFFIC_STOP") }
    var observation by remember { mutableStateOf("") }

    fun refreshGpsAddress() {
        gpsLocked = false
        resolvedAddress = locatingText
        PlatformLocationService.requestSingleDeviceLocation { reading ->
            val lat = reading?.lat ?: fallbackLat
            val lng = reading?.lng ?: fallbackLng
            lockedLat = lat
            lockedLng = lng
            accuracyMeters = (reading?.accuracyMeters ?: 4f).coerceIn(1f, 99f)
            PlatformLocationService.reverseGeocode(lat, lng) { civic ->
                resolvedAddress = civic?.takeIf { it.isNotBlank() } ?: "1420 Boul. de la Concorde E, Laval, QC"
                gpsLocked = true
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshGpsAddress()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = dict.get("SIA_SHEET_TITLE"),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            Surface(
                color = Color(0xFF1E293B),
                shape = CircleShape,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, contentDescription = dict.get("BTN_CLOSE"), tint = Color(0xFF94A3B8), modifier = Modifier.size(16.dp))
                }
            }
        }

        // Green-Tinted Reverse-Geocoded GPS Address Card
        Surface(
            color = Color(0xFF0E231D),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color(0xFF22C55E).copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF22C55E).copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Place,
                            contentDescription = "GPS",
                            tint = Color(0xFF4ADE80),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { isEditingAddress = !isEditingAddress }
                    ) {
                        Text(
                            text = resolvedAddress,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (gpsLocked) {
                                dict.get("SIA_GPS_LOCKED", accuracyMeters.toInt())
                            } else {
                                dict.get("SIA_GPS_ACQUIRING")
                            },
                            color = Color(0xFF86EFAC),
                            fontSize = 11.sp
                        )
                    }
                    Surface(
                        color = Color(0xFF1E293B),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { refreshGpsAddress() }
                    ) {
                        Text(
                            text = dict.get("SIA_REFRESH_GPS"),
                            color = Color(0xFF60A5FA),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
                if (isEditingAddress) {
                    AddressAutocompleteField(
                        value = resolvedAddress,
                        onValueChange = {
                            resolvedAddress = it
                            lockedLat = null
                            lockedLng = null
                        },
                        label = dict.get("SIA_ADDRESS_HINT"),
                        onSuggestionSelected = { chosen ->
                            resolvedAddress = chosen
                            PlatformLocationService.geocodeAddress(chosen) { coords ->
                                if (coords != null) {
                                    lockedLat = coords.first
                                    lockedLng = coords.second
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // CALL TYPE 2x2 Grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = dict.get("SIA_SECTION_CALL_TYPE"),
                color = Color(0xFF94A3B8),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OnViewCallTypeTile(
                    label = dict.get("SIA_TYPE_TRAFFIC_STOP"),
                    icon = Icons.Rounded.Shield,
                    iconTint = Color(0xFF93C5FD),
                    selected = selectedTypeKey == "SIA_TYPE_TRAFFIC_STOP",
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTypeKey = "SIA_TYPE_TRAFFIC_STOP" }
                )
                OnViewCallTypeTile(
                    label = dict.get("SIA_TYPE_MEDICAL_ASSIST"),
                    icon = Icons.Rounded.Favorite,
                    iconTint = Color(0xFFEF4444),
                    selected = selectedTypeKey == "SIA_TYPE_MEDICAL_ASSIST",
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTypeKey = "SIA_TYPE_MEDICAL_ASSIST" }
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OnViewCallTypeTile(
                    label = dict.get("SIA_TYPE_SUSPICIOUS_VEHICLE"),
                    icon = Icons.Rounded.DirectionsCar,
                    iconTint = Color(0xFFCBD5E1),
                    selected = selectedTypeKey == "SIA_TYPE_SUSPICIOUS_VEHICLE",
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTypeKey = "SIA_TYPE_SUSPICIOUS_VEHICLE" }
                )
                OnViewCallTypeTile(
                    label = dict.get("SIA_TYPE_ROAD_HAZARD"),
                    icon = Icons.Rounded.Warning,
                    iconTint = Color(0xFFF59E0B),
                    selected = selectedTypeKey == "SIA_TYPE_ROAD_HAZARD",
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTypeKey = "SIA_TYPE_ROAD_HAZARD" }
                )
            }
        }

        // INITIAL OBSERVATION
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = dict.get("SIA_SECTION_OBSERVATION"),
                color = Color(0xFF94A3B8),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            OutlinedTextField(
                value = observation,
                onValueChange = { observation = it },
                placeholder = { Text(dict.get("SIA_OBSERVATION_HINT"), fontSize = 13.sp) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Primary CTA Button
        Button(
            onClick = {
                val finalAddr = if (!gpsLocked && resolvedAddress == locatingText) {
                    "1420 Boul. de la Concorde E, Laval, QC"
                } else {
                    resolvedAddress
                }
                onCreate(finalAddr, dict.get(selectedTypeKey), observation, lockedLat, lockedLng)
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = dict.get("SIA_BTN_CREATE_ON_SCENE"),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun OnViewCallTypeTile(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) Color(0xFF2563EB) else Color(0xFF161F30),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) Color(0xFF60A5FA) else Color(0xFF2B384F)),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else iconTint,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun ResponseDetailsScreen(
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
    onBestRoute: (ResponseIncident) -> Unit
) {
    val palette = LocalCadPalette.current
    val isFrench = language == AppLanguage.FR
    if (incident == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No incident selected", color = palette.textSecondary)
        }
        return
    }

    val priorityColor = when (incident.priority) {
        1 -> palette.sosRed
        2 -> palette.statusAmber
        else -> palette.statusBlue
    }
    val nextStatus = nextStatusFor(unitStatus)

    val tabs = listOf(
        ResponseDetailTab.DETAILS to strings.tabDetails,
        ResponseDetailTab.NOTES to "${strings.tabNotes} (${incident.notes.size})",
        ResponseDetailTab.UNITS_TASKS to strings.unitsShort,
        ResponseDetailTab.INVOLVED to strings.tabInvolved,
        ResponseDetailTab.FINALIZE to strings.tabFinalize
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // Incident Summary Header with 4dp left-edge priority bar + One-Tap Status Progression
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

                Column(modifier = Modifier.weight(1f).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(onClick = onBack, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                            }
                            Spacer(Modifier.width(4.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                // Address-First Hero Line with Priority Badge
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CadPriorityBadge(priority = incident.priority)
                                    Text(
                                        text = formatDisplayAddress(incident.address),
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = incident.responseType,
                                    color = palette.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.width(6.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!incident.isActive) {
                                OutlinedButton(
                                    onClick = { onAssignIncident(incident.sequenceNumber) },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = palette.surfaceElevated,
                                        contentColor = palette.textPrimary
                                    ),
                                    border = BorderStroke(1.dp, palette.surfaceBorder),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text(strings.assign, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                            OutlinedButton(
                                onClick = { onBestRoute(incident) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.primaryAccent),
                                border = BorderStroke(1.dp, palette.primaryAccent),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.map, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // One-Tap Status Progression Pill (Strata Brand Blue)
                    Button(
                        onClick = { onAdvanceStatus(nextStatus) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primaryAccent,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().height(38.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = "${unitStatus.label(isFrench).uppercase()}   |   ${strings.nextStatusLabel}: ${nextStatus.label(isFrench).uppercase()}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }

        // Compact 5-Tab Bar fitting cleanly inside 430dp without clipping
        Surface(
            color = palette.surface,
            border = BorderStroke(1.dp, palette.surfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                tabs.forEach { (tab, label) ->
                    val selected = tab == selectedTab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) palette.primaryAccent else palette.textSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(2.5.dp)
                                .background(if (selected) palette.primaryAccent else Color.Transparent)
                        )
                    }
                }
            }
        }

        // Tab Content (instantaneous in-memory switch)
        Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            when (selectedTab) {
                ResponseDetailTab.DETAILS -> DetailsTab(strings, isFrench, incident, onAddNote)
                ResponseDetailTab.NOTES -> NotesTab(strings, incident, onAddNote)
                ResponseDetailTab.UNITS_TASKS -> UnitsTasksTab(strings, incident, onToggleTask)
                ResponseDetailTab.INVOLVED -> InvolvedTab(strings, incident)
                ResponseDetailTab.FINALIZE -> FinalizeTab(strings, incident, onFinalize)
            }
        }
    }
}

private fun hazardIconFor(caution: PremiseCaution): ImageVector {
    val upper = caution.label.uppercase()
    return when {
        "WEAPON" in upper || "VIOLENCE" in upper || "ASSAULT" in upper || "ARME" in upper || "DOG" in upper ->
            Icons.Rounded.GppMaybe
        "KNOX" in upper || "KEY" in upper || "CODE" in upper || "ACCESS" in upper ->
            Icons.Rounded.VpnKey
        "OXYGEN" in upper || "HAZMAT" in upper || "GAS" in upper || "FIRE" in upper ->
            Icons.Rounded.LocalFireDepartment
        caution.severity == PremiseCautionSeverity.HIGH_RISK ->
            Icons.Rounded.GppMaybe
        else ->
            Icons.Rounded.Warning
    }
}

@Composable
private fun DetailsTab(
    strings: CadStrings,
    isFrench: Boolean,
    incident: ResponseIncident,
    onAddNote: (String, String, String?) -> Unit
) {
    val palette = LocalCadPalette.current
    var priorHistoryExpanded by remember(incident.sequenceNumber) { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    var lastNoteCount by remember(incident.sequenceNumber) { mutableStateOf(incident.notes.size) }

    LaunchedEffect(incident.sequenceNumber, incident.notes.size) {
        if (incident.notes.size > lastNoteCount) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
        lastNoteCount = incident.notes.size
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
        // Compact Cross-Street & Dispatched Units Metadata Strip (duplicate address card removed)
        if (incident.crossStreet.isNotBlank() || incident.dispatchedResources.isNotEmpty()) {
            Text(
                text = listOfNotNull(
                    incident.crossStreet.takeIf { it.isNotBlank() },
                    incident.dispatchedResources.takeIf { it.isNotEmpty() }?.let {
                        "${strings.unitsShort}: ${it.joinToString(", ")}"
                    }
                ).joinToString("  •  "),
                color = palette.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }

        // Premise Caution & Hazard Badges with Distinct Domain Iconography
        if (incident.premiseCautions.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                incident.premiseCautions.forEach { caution ->
                    val isHighRisk = caution.severity == PremiseCautionSeverity.HIGH_RISK
                    val bg = if (isHighRisk) {
                        if (palette.isNightMode) Color(0xFF7F1D1D) else Color(0xFFFEF2F2)
                    } else {
                        if (palette.isNightMode) Color(0xFF5C3409) else Color(0xFFFFFBEB)
                    }
                    val border = if (isHighRisk) palette.sosRed else palette.statusAmber
                    val iconTint = if (isHighRisk) {
                        if (palette.isNightMode) Color.White else palette.sosRed
                    } else {
                        if (palette.isNightMode) Color(0xFFFCD34D) else Color(0xFFB45309)
                    }
                    val textColor = if (isHighRisk) {
                        if (palette.isNightMode) Color.White else Color(0xFF991B1B)
                    } else {
                        if (palette.isNightMode) Color(0xFFFDE68A) else Color(0xFF92400E)
                    }
                    Surface(
                        color = bg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Icon(
                                imageVector = hazardIconFor(caution),
                                contentDescription = caution.label,
                                tint = iconTint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = caution.label,
                                color = textColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.3.sp
                            )
                        }
                    }
                }
            }
        }

        // Expandable Prior History (X Calls) Pill
        if (incident.priorHistory.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { priorHistoryExpanded = !priorHistoryExpanded }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${strings.priorHistory} (${incident.priorHistory.size} ${strings.callsWord})",
                            color = palette.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = if (priorHistoryExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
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
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = entry.date,
                                            color = palette.primaryAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        text = entry.disposition,
                                        color = palette.textSecondary,
                                        fontSize = 12.sp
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

        // Incident Metadata Cards (strict single-language status)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DetailFieldCard(strings.status, localizeIncidentStatus(incident.status, isFrench), Modifier.weight(1.3f))
            DetailFieldCard(strings.alarmLevel, "${strings.alarmPrefix} ${incident.alarmLevel}", Modifier.weight(0.7f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DetailFieldCard(strings.origin, incident.origin, Modifier.weight(1f))
            DetailFieldCard(strings.dispatchGroup, incident.dispatchGroup, Modifier.weight(1f))
        }
        DetailFieldCard(strings.agency, incident.agency)

        // Unified Live CAD Narrative & Field Notes Timeline
        CadNarrativeTimelineCard(strings = strings, incident = incident)
        Spacer(Modifier.height(4.dp))
        }

        // Pinned Field Note Input Bar (always visible above keyboard)
        Spacer(Modifier.height(8.dp))
        FieldNoteComposerBar(
            strings = strings,
            sequenceNumber = incident.sequenceNumber,
            onAddNote = onAddNote
        )
    }
}

@Composable
private fun CadNarrativeTimelineCard(
    strings: CadStrings,
    incident: ResponseIncident
) {
    val palette = LocalCadPalette.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = strings.narrativeTimelineTitle,
            color = palette.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )

        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.surfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                incident.notes.forEachIndexed { idx, note ->
                    val badgeColor = when (note.entryKind) {
                        "STATUS" -> palette.statusGreen
                        "FIELD_NOTE" -> palette.primaryAccent
                        else -> palette.textSecondary
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Left vertical timeline rail
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(12.dp).fillMaxHeight()
                        ) {
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(badgeColor.copy(alpha = 0.85f))
                            )
                            if (idx < incident.notes.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .width(1.5.dp)
                                        .weight(1f)
                                        .background(palette.surfaceBorder)
                                )
                            }
                        }

                        // Timestamp + Source Badge + Message Body
                        Column(modifier = Modifier.weight(1f).padding(bottom = 4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = note.timestamp,
                                    color = palette.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "[${note.author}]",
                                    color = badgeColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = note.text,
                                color = palette.textPrimary,
                                fontSize = 13.sp
                            )
                            if (note.attachmentName != null) {
                                Spacer(Modifier.height(4.dp))
                                Surface(
                                    color = palette.background,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, palette.surfaceBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(note.attachmentName, color = palette.primaryAccent, fontSize = 11.sp)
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

@Composable
private fun FieldNoteComposerBar(
    strings: CadStrings,
    sequenceNumber: String,
    onAddNote: (String, String, String?) -> Unit
) {
    val palette = LocalCadPalette.current
    var noteDraft by remember(sequenceNumber) { mutableStateOf("") }
    var isDictating by remember(sequenceNumber) { mutableStateOf(false) }

    DisposableEffect(sequenceNumber) {
        onDispose {
            if (isDictating) PlatformChatAudio.stopDictation()
        }
    }

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (isDictating) palette.primaryAccent else palette.surfaceBorder),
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
                    .height(42.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (noteDraft.isEmpty()) {
                            Text(
                                text = if (isDictating) strings.listeningHint else strings.addFieldNoteHint,
                                color = if (isDictating) palette.primaryAccent else palette.textSecondary,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = noteDraft,
                            onValueChange = { noteDraft = it },
                            singleLine = false,
                            maxLines = 3,
                            textStyle = TextStyle(color = palette.textPrimary, fontSize = 13.sp),
                            cursorBrush = SolidColor(palette.primaryAccent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = strings.attachVoice,
                        tint = if (isDictating) palette.primaryAccent else palette.textSecondary,
                        modifier = Modifier
                            .size(19.dp)
                            .clip(CircleShape)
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
                    )
                }
            }

            Surface(
                color = if (noteDraft.isNotBlank()) palette.primaryAccent else palette.background,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (noteDraft.isNotBlank()) palette.primaryAccent else palette.surfaceBorder),
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = noteDraft.isNotBlank()) {
                        if (isDictating) {
                            PlatformChatAudio.stopDictation()
                            isDictating = false
                        }
                        onAddNote(sequenceNumber, noteDraft, null)
                        noteDraft = ""
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = strings.send,
                        tint = if (noteDraft.isNotBlank()) Color.White else palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailFieldCard(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalCadPalette.current
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = palette.surface),
        border = BorderStroke(1.dp, palette.surfaceBorder),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(11.dp)) {
            Text(label, color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(value, color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun NotesTab(
    strings: CadStrings,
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
            CadNarrativeTimelineCard(strings = strings, incident = incident)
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

@Composable
private fun UnitsTasksTab(
    strings: CadStrings,
    incident: ResponseIncident,
    onToggleTask: (String, String) -> Unit
) {
    val palette = LocalCadPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(strings.dispatchedResources, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        incident.dispatchedResources.forEach { res ->
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.surface),
                border = BorderStroke(1.dp, palette.surfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = res,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(strings.tasks, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        if (incident.tasks.isEmpty()) {
            Text(strings.noAssignedTasks, color = palette.textSecondary)
        } else {
            incident.tasks.forEach { task ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surface),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleTask(incident.sequenceNumber, task.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = task.completed,
                            onCheckedChange = { onToggleTask(incident.sequenceNumber, task.id) }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(task.title, color = palette.textPrimary, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun InvolvedTab(strings: CadStrings, incident: ResponseIncident) {
    val palette = LocalCadPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(strings.persons, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        if (incident.persons.isEmpty()) {
            Text(strings.noneRecorded, color = palette.textSecondary, fontSize = 13.sp)
        } else {
            val dict = LocalCadDictionary.current
            incident.persons.forEach { p ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = palette.surface),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = p.fullName,
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${p.involvement} • ${p.age}y",
                                color = palette.primaryAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "${dict.get("LBL_MEDICARE")}: ${p.medicareNumber ?: "N/A"} • ${dict.get("LBL_DEST")}: ${p.destinationHospital ?: "TBD"}",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = palette.surfaceBorder)
        Text(strings.vehicles, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        if (incident.vehicles.isEmpty()) {
            Text(strings.noneRecorded, color = palette.textSecondary, fontSize = 13.sp)
        } else {
            incident.vehicles.forEach { v ->
                DetailFieldCard("${v.plate} • ${v.makeModel}", "${v.color} • ${v.involvement}")
            }
        }

        HorizontalDivider(color = palette.surfaceBorder)
        Text(strings.callers, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        if (incident.callers.isEmpty()) {
            Text(strings.noneRecorded, color = palette.textSecondary, fontSize = 13.sp)
        } else {
            incident.callers.forEach { c ->
                DetailFieldCard("${c.name} (${c.phone})", c.notes)
            }
        }
    }
}

@Composable
private fun FinalizeTab(
    strings: CadStrings,
    incident: ResponseIncident,
    onFinalize: (String, List<String>) -> Unit
) {
    val palette = LocalCadPalette.current
    val selectedCodes = remember(incident.sequenceNumber) { mutableStateListOf<String>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(strings.finalizeCodes, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        incident.availableFinalizationCodes.forEach { code ->
            val checked = code in selectedCodes
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.surface),
                border = BorderStroke(1.dp, if (checked) palette.primaryAccent else palette.surfaceBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (checked) selectedCodes.remove(code) else selectedCodes.add(code)
                    }
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = {
                            if (checked) selectedCodes.remove(code) else selectedCodes.add(code)
                        }
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(code, color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { onFinalize(incident.sequenceNumber, selectedCodes.toList()) },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = palette.statusGreen)
        ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.finalizeAction, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}
