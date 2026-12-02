package com.emeres.mobilecad.ui.responses

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.i18n.LocalCadDictionary
import com.emeres.mobilecad.platform.PlatformLocationService
import com.emeres.mobilecad.theme.LocalCadPalette
import com.emeres.mobilecad.theme.formatDisplayAddress
import com.emeres.mobilecad.ui.AddressAutocompleteField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SelfInitiateOnViewModalSheet(
    fallbackLat: Double,
    fallbackLng: Double,
    onDismiss: () -> Unit,
    onCreate: (address: String, callType: String, observation: String, lat: Double?, lng: Double?) -> Unit
) {
    val palette = LocalCadPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = palette.surface,
        scrimColor = Color.Black.copy(alpha = 0.60f),
        dragHandle = null
    ) {
        SelfInitiateOnViewSheet(
            fallbackLat = fallbackLat,
            fallbackLng = fallbackLng,
            onDismiss = onDismiss,
            onCreate = onCreate
        )
    }
}

@Composable
internal fun SelfInitiateOnViewSheet(
    fallbackLat: Double,
    fallbackLng: Double,
    onDismiss: () -> Unit,
    onCreate: (address: String, callType: String, observation: String, lat: Double?, lng: Double?) -> Unit,
    modifier: Modifier = Modifier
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
    var plateInput by remember { mutableStateOf("") }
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
                resolvedAddress = civic?.takeIf { it.isNotBlank() } ?: "1420 Boulevard de la Concorde E, Laval, QC"
                gpsLocked = true
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshGpsAddress()
    }

    val topBorderColor = if (palette.isNightMode) Color(0xFF3B4A63) else Color(0xFFCBD5E1)
    val gpsCardBg = if (palette.isNightMode) Color(0xFF0E231D) else Color(0xFFECFDF5)
    val gpsCardBorder = if (palette.isNightMode) Color(0xFF22C55E).copy(alpha = 0.55f) else Color(0xFF15803D).copy(alpha = 0.45f)
    val gpsSubText = if (palette.isNightMode) Color(0xFF86EFAC) else Color(0xFF15803D)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.surface)
    ) {
        // 1.dp top border highlight + centered 36.dp x 4.dp drag handle (#475569)
        HorizontalDivider(thickness = 1.dp, color = topBorderColor)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF475569))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Row with 48.dp Close hit target
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = dict.get("SIA_SHEET_TITLE"),
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = palette.surfaceElevated,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = dict.get("BTN_CLOSE"),
                            tint = palette.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Theme-bound GPS Locked Card with edit pencil & 48.dp Refresh GPS neutral pill
            Surface(
                color = gpsCardBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, gpsCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.statusGreen.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Place,
                                contentDescription = "GPS",
                                tint = palette.statusGreen,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { isEditingAddress = !isEditingAddress },
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = formatDisplayAddress(resolvedAddress),
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (gpsLocked) {
                                        dict.get("SIA_GPS_LOCKED", accuracyMeters.toInt())
                                    } else {
                                        dict.get("SIA_GPS_ACQUIRING")
                                    },
                                    color = gpsSubText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = gpsSubText,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.surfaceBorder),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { refreshGpsAddress() }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = dict.get("SIA_REFRESH_GPS"),
                                    color = palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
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

            // CALL TYPE 2x2 Grid (56.dp selectable RadioButton tiles with neutral icon tint)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = dict.get("SIA_SECTION_CALL_TYPE"),
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OnViewCallTypeTile(
                        label = dict.get("SIA_TYPE_TRAFFIC_STOP"),
                        icon = Icons.Rounded.Shield,
                        selected = selectedTypeKey == "SIA_TYPE_TRAFFIC_STOP",
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTypeKey = "SIA_TYPE_TRAFFIC_STOP" }
                    )
                    OnViewCallTypeTile(
                        label = dict.get("SIA_TYPE_MEDICAL_ASSIST"),
                        icon = Icons.Rounded.Favorite,
                        selected = selectedTypeKey == "SIA_TYPE_MEDICAL_ASSIST",
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTypeKey = "SIA_TYPE_MEDICAL_ASSIST" }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OnViewCallTypeTile(
                        label = dict.get("SIA_TYPE_SUSPICIOUS_VEHICLE"),
                        icon = Icons.Rounded.DirectionsCar,
                        selected = selectedTypeKey == "SIA_TYPE_SUSPICIOUS_VEHICLE",
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTypeKey = "SIA_TYPE_SUSPICIOUS_VEHICLE" }
                    )
                    OnViewCallTypeTile(
                        label = dict.get("SIA_TYPE_ROAD_HAZARD"),
                        icon = Icons.Rounded.Warning,
                        selected = selectedTypeKey == "SIA_TYPE_ROAD_HAZARD",
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTypeKey = "SIA_TYPE_ROAD_HAZARD" }
                    )
                }
            }

            // Split single-line License Plate input (Characters capitalization)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = dict.get("SIA_SECTION_PLATE"),
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                OutlinedTextField(
                    value = plateInput,
                    onValueChange = { plateInput = it.uppercase() },
                    placeholder = {
                        Text(
                            text = dict.get("SIA_PLATE_HINT"),
                            color = palette.textSecondary.copy(alpha = 0.60f),
                            fontSize = 14.sp
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    textStyle = TextStyle(
                        color = palette.textPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Split 3-line Initial Observation input (60% placeholder alpha)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = dict.get("SIA_SECTION_OBSERVATION"),
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                OutlinedTextField(
                    value = observation,
                    onValueChange = { observation = it },
                    placeholder = {
                        Text(
                            text = dict.get("SIA_OBSERVATION_HINT"),
                            color = palette.textSecondary.copy(alpha = 0.60f),
                            fontSize = 14.sp
                        )
                    },
                    minLines = 3,
                    maxLines = 4,
                    textStyle = TextStyle(color = palette.textPrimary, fontSize = 14.sp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 56.dp Primary CTA pinned above keyboard with neutral icon & consistent On Scene casing
            Button(
                onClick = {
                    val finalAddr = if (!gpsLocked && resolvedAddress == locatingText) {
                        "1420 Boulevard de la Concorde E, Laval, QC"
                    } else {
                        resolvedAddress
                    }
                    val combinedObs = listOfNotNull(
                        plateInput.trim().takeIf { it.isNotEmpty() }?.let { "Plate: $it" },
                        observation.trim().takeIf { it.isNotEmpty() }
                    ).joinToString(" • ")
                    onCreate(finalAddr, dict.get(selectedTypeKey), combinedObs, lockedLat, lockedLng)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primaryAccent,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = dict.get("SIA_BTN_CREATE_ON_SCENE"),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
private fun OnViewCallTypeTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalCadPalette.current
    Surface(
        color = if (selected) palette.primaryAccent else palette.surfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) palette.primaryAccent else palette.surfaceBorder
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else palette.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    color = if (selected) Color.White else palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun AttachmentPreviewDialog(
    fileName: String,
    sequenceNumber: String,
    isFrench: Boolean,
    closeContentDescription: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF0B1220),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFF3B4A63)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = fileName,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = closeContentDescription,
                            tint = Color.White
                        )
                    }
                }
                Surface(
                    color = Color(0xFF141B2D),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF3B4A63)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = fileName,
                            tint = Color(0xFF60A5FA),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = fileName,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isFrench) "Aperçu pièce jointe CAD • #$sequenceNumber"
                            else "CAD Scene Attachment • #$sequenceNumber",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun FinalizeConfirmDialog(
    strings: CadStrings,
    isFrench: Boolean,
    sequenceNumber: String,
    selectedCode: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val palette = LocalCadPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = {
            Text(
                text = strings.finalizeAction,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Text(
                text = if (isFrench) {
                    "Confirmer la clôture de l'incident #$sequenceNumber avec le code « $selectedCode » ?"
                } else {
                    "Confirm clearing incident #$sequenceNumber with disposition \"$selectedCode\"?"
                },
                color = palette.textSecondary,
                fontSize = 14.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF15803D),
                    contentColor = Color.White
                ),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(if (isFrench) "Confirmer" else "Confirm", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(strings.cancel, color = palette.textSecondary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

internal enum class InvolvedEntityType {
    PERSON,
    VEHICLE,
    CALLER
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddInvolvedModalSheet(
    onDismiss: () -> Unit,
    onAddPerson: (fullName: String, role: String, ageOrDob: String, phone: String, notes: String) -> Unit,
    onAddVehicle: (plate: String, provinceState: String, makeModel: String, color: String, role: String, notes: String) -> Unit,
    onAddCaller: (name: String, isAnonymous: Boolean, phone: String, relationOrLocation: String, notes: String) -> Unit
) {
    val palette = LocalCadPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = palette.surface,
        scrimColor = Color.Black.copy(alpha = 0.60f),
        dragHandle = null
    ) {
        AddInvolvedSheet(
            onDismiss = onDismiss,
            onAddPerson = onAddPerson,
            onAddVehicle = onAddVehicle,
            onAddCaller = onAddCaller
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddInvolvedSheet(
    onDismiss: () -> Unit,
    onAddPerson: (fullName: String, role: String, ageOrDob: String, phone: String, notes: String) -> Unit,
    onAddVehicle: (plate: String, provinceState: String, makeModel: String, color: String, role: String, notes: String) -> Unit,
    onAddCaller: (name: String, isAnonymous: Boolean, phone: String, relationOrLocation: String, notes: String) -> Unit
) {
    val palette = LocalCadPalette.current
    val dict = LocalCadDictionary.current

    var entityType by remember { mutableStateOf(InvolvedEntityType.PERSON) }

    // Person state
    var personName by remember { mutableStateOf("") }
    var personRoleKey by remember { mutableStateOf("INVOLVED_ROLE_PATIENT") }
    var personAgeOrDob by remember { mutableStateOf("") }
    var personPhone by remember { mutableStateOf("") }
    var personNotes by remember { mutableStateOf("") }

    // Vehicle state
    var vehiclePlate by remember { mutableStateOf("") }
    var vehicleProvState by remember { mutableStateOf("QC") }
    var vehicleMakeModel by remember { mutableStateOf("") }
    var vehicleColor by remember { mutableStateOf("") }
    var vehicleRoleKey by remember { mutableStateOf("INVOLVED_VROLE_INVOLVED") }
    var vehicleNotes by remember { mutableStateOf("") }

    // Caller / RP state
    var callerName by remember { mutableStateOf("") }
    var callerAnonymous by remember { mutableStateOf(false) }
    var callerPhone by remember { mutableStateOf("") }
    var callerRelation by remember { mutableStateOf("") }
    var callerNotes by remember { mutableStateOf("") }

    val personRoleKeys = listOf(
        "INVOLVED_ROLE_PATIENT",
        "INVOLVED_ROLE_WITNESS",
        "INVOLVED_ROLE_SUSPECT",
        "INVOLVED_ROLE_SUBJECT",
        "INVOLVED_ROLE_OTHER"
    )
    val vehicleRoleKeys = listOf(
        "INVOLVED_VROLE_INVOLVED",
        "INVOLVED_VROLE_SUSPECT",
        "INVOLVED_VROLE_WITNESS",
        "INVOLVED_VROLE_OWNER"
    )

    val canSubmit = when (entityType) {
        InvolvedEntityType.PERSON -> personName.trim().isNotEmpty()
        InvolvedEntityType.VEHICLE -> vehiclePlate.trim().isNotEmpty() || vehicleMakeModel.trim().isNotEmpty()
        InvolvedEntityType.CALLER -> callerAnonymous || callerName.trim().isNotEmpty() || callerPhone.trim().isNotEmpty() || callerNotes.trim().isNotEmpty()
    }

    val submitLabel = when (entityType) {
        InvolvedEntityType.PERSON -> dict.get("INVOLVED_BTN_SUBMIT_PERSON")
        InvolvedEntityType.VEHICLE -> dict.get("INVOLVED_BTN_SUBMIT_VEHICLE")
        InvolvedEntityType.CALLER -> dict.get("INVOLVED_BTN_SUBMIT_CALLER")
    }

    val topBorderColor = if (palette.isNightMode) Color(0xFF3B4A63) else Color(0xFFCBD5E1)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
    ) {
        HorizontalDivider(thickness = 1.dp, color = topBorderColor)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF475569))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = dict.get("INVOLVED_SHEET_TITLE"),
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = palette.surfaceElevated,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = dict.get("BTN_CLOSE"),
                            tint = palette.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Segmented Entity Type Selector (Person / Vehicle / Caller / RP)
            Surface(
                color = palette.surfaceElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.surfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val segments = listOf(
                        Triple(InvolvedEntityType.PERSON, Icons.Rounded.Person, dict.get("INVOLVED_TYPE_PERSON")),
                        Triple(InvolvedEntityType.VEHICLE, Icons.Rounded.DirectionsCar, dict.get("INVOLVED_TYPE_VEHICLE")),
                        Triple(InvolvedEntityType.CALLER, Icons.Rounded.Call, dict.get("INVOLVED_TYPE_CALLER"))
                    )
                    segments.forEach { (type, icon, label) ->
                        val selected = entityType == type
                        Surface(
                            color = if (selected) palette.primaryAccent else Color.Transparent,
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .selectable(
                                    selected = selected,
                                    role = Role.Tab,
                                    onClick = { entityType = type }
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else palette.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = label,
                                    color = if (selected) Color.White else palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            when (entityType) {
                InvolvedEntityType.PERSON -> {
                    InvolvedFieldLabel(dict.get("INVOLVED_LBL_FULL_NAME")) {
                        OutlinedTextField(
                            value = personName,
                            onValueChange = { personName = it },
                            placeholder = {
                                Text(
                                    text = dict.get("INVOLVED_HINT_FULL_NAME"),
                                    color = palette.textSecondary.copy(alpha = 0.60f),
                                    fontSize = 14.sp
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            textStyle = TextStyle(color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    InvolvedFieldLabel(dict.get("INVOLVED_LBL_ROLE")) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            personRoleKeys.forEach { key ->
                                InvolvedRoleChip(
                                    label = dict.get(key),
                                    selected = personRoleKey == key,
                                    onClick = { personRoleKey = key }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InvolvedFieldLabel(
                            label = dict.get("INVOLVED_LBL_AGE_DOB"),
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = personAgeOrDob,
                                onValueChange = { personAgeOrDob = it },
                                placeholder = {
                                    Text(
                                        text = dict.get("INVOLVED_HINT_AGE_DOB"),
                                        color = palette.textSecondary.copy(alpha = 0.60f),
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                textStyle = TextStyle(color = palette.textPrimary, fontSize = 14.sp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        InvolvedFieldLabel(
                            label = dict.get("INVOLVED_LBL_PHONE_OPT"),
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = personPhone,
                                onValueChange = { personPhone = it },
                                placeholder = {
                                    Text(
                                        text = dict.get("INVOLVED_HINT_PHONE"),
                                        color = palette.textSecondary.copy(alpha = 0.60f),
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                textStyle = TextStyle(
                                    color = palette.textPrimary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 14.sp
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    InvolvedFieldLabel(dict.get("INVOLVED_LBL_NOTES_DESC")) {
                        OutlinedTextField(
                            value = personNotes,
                            onValueChange = { personNotes = it },
                            placeholder = {
                                Text(
                                    text = dict.get("INVOLVED_HINT_PERSON_NOTES"),
                                    color = palette.textSecondary.copy(alpha = 0.60f),
                                    fontSize = 14.sp
                                )
                            },
                            minLines = 2,
                            maxLines = 4,
                            textStyle = TextStyle(color = palette.textPrimary, fontSize = 14.sp),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                InvolvedEntityType.VEHICLE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InvolvedFieldLabel(
                            label = dict.get("INVOLVED_LBL_PLATE"),
                            modifier = Modifier.weight(1.35f)
                        ) {
                            OutlinedTextField(
                                value = vehiclePlate,
                                onValueChange = { vehiclePlate = it.uppercase() },
                                placeholder = {
                                    Text(
                                        text = dict.get("INVOLVED_HINT_PLATE"),
                                        color = palette.textSecondary.copy(alpha = 0.60f),
                                        fontSize = 14.sp
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                textStyle = TextStyle(
                                    color = palette.textPrimary,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        InvolvedFieldLabel(
                            label = dict.get("INVOLVED_LBL_PROV_STATE"),
                            modifier = Modifier.weight(0.65f)
                        ) {
                            OutlinedTextField(
                                value = vehicleProvState,
                                onValueChange = { vehicleProvState = it.uppercase().take(6) },
                                placeholder = {
                                    Text(
                                        text = dict.get("INVOLVED_HINT_PROV_STATE"),
                                        color = palette.textSecondary.copy(alpha = 0.60f),
                                        fontSize = 14.sp
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                textStyle = TextStyle(
                                    color = palette.textPrimary,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InvolvedFieldLabel(
                            label = dict.get("INVOLVED_LBL_MAKE_MODEL"),
                            modifier = Modifier.weight(1.3f)
                        ) {
                            OutlinedTextField(
                                value = vehicleMakeModel,
                                onValueChange = { vehicleMakeModel = it },
                                placeholder = {
                                    Text(
                                        text = dict.get("INVOLVED_HINT_MAKE_MODEL"),
                                        color = palette.textSecondary.copy(alpha = 0.60f),
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                textStyle = TextStyle(color = palette.textPrimary, fontSize = 14.sp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        InvolvedFieldLabel(
                            label = dict.get("INVOLVED_LBL_COLOR"),
                            modifier = Modifier.weight(0.7f)
                        ) {
                            OutlinedTextField(
                                value = vehicleColor,
                                onValueChange = { vehicleColor = it },
                                placeholder = {
                                    Text(
                                        text = dict.get("INVOLVED_HINT_COLOR"),
                                        color = palette.textSecondary.copy(alpha = 0.60f),
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                textStyle = TextStyle(color = palette.textPrimary, fontSize = 14.sp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    InvolvedFieldLabel(dict.get("INVOLVED_LBL_ROLE")) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            vehicleRoleKeys.forEach { key ->
                                InvolvedRoleChip(
                                    label = dict.get(key),
                                    selected = vehicleRoleKey == key,
                                    onClick = { vehicleRoleKey = key }
                                )
                            }
                        }
                    }

                    InvolvedFieldLabel(dict.get("INVOLVED_LBL_NOTES")) {
                        OutlinedTextField(
                            value = vehicleNotes,
                            onValueChange = { vehicleNotes = it },
                            placeholder = {
                                Text(
                                    text = dict.get("INVOLVED_HINT_VEHICLE_NOTES"),
                                    color = palette.textSecondary.copy(alpha = 0.60f),
                                    fontSize = 14.sp
                                )
                            },
                            minLines = 2,
                            maxLines = 4,
                            textStyle = TextStyle(color = palette.textPrimary, fontSize = 14.sp),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                InvolvedEntityType.CALLER -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = dict.get("INVOLVED_LBL_CALLER_NAME"),
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Surface(
                                color = if (callerAnonymous) palette.primaryAccent.copy(alpha = 0.16f) else palette.surfaceElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (callerAnonymous) palette.primaryAccent else palette.surfaceBorder
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { callerAnonymous = !callerAnonymous }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (callerAnonymous) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = palette.primaryAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = dict.get("INVOLVED_CALLER_ANONYMOUS"),
                                        color = if (callerAnonymous) palette.primaryAccent else palette.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = if (callerAnonymous) dict.get("INVOLVED_CALLER_ANONYMOUS") else callerName,
                            onValueChange = { callerName = it },
                            enabled = !callerAnonymous,
                            placeholder = {
                                Text(
                                    text = dict.get("INVOLVED_HINT_CALLER_NAME"),
                                    color = palette.textSecondary.copy(alpha = 0.60f),
                                    fontSize = 14.sp
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            textStyle = TextStyle(color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    InvolvedFieldLabel(dict.get("INVOLVED_LBL_CALLBACK_PHONE")) {
                        OutlinedTextField(
                            value = callerPhone,
                            onValueChange = { callerPhone = it },
                            placeholder = {
                                Text(
                                    text = dict.get("INVOLVED_HINT_PHONE"),
                                    color = palette.textSecondary.copy(alpha = 0.60f),
                                    fontSize = 14.sp
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            textStyle = TextStyle(
                                color = palette.textPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 14.sp
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    InvolvedFieldLabel(dict.get("INVOLVED_LBL_RELATION_LOC")) {
                        OutlinedTextField(
                            value = callerRelation,
                            onValueChange = { callerRelation = it },
                            placeholder = {
                                Text(
                                    text = dict.get("INVOLVED_HINT_RELATION_LOC"),
                                    color = palette.textSecondary.copy(alpha = 0.60f),
                                    fontSize = 14.sp
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            textStyle = TextStyle(color = palette.textPrimary, fontSize = 14.sp),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    InvolvedFieldLabel(dict.get("INVOLVED_LBL_NOTES")) {
                        OutlinedTextField(
                            value = callerNotes,
                            onValueChange = { callerNotes = it },
                            placeholder = {
                                Text(
                                    text = dict.get("INVOLVED_HINT_CALLER_NOTES"),
                                    color = palette.textSecondary.copy(alpha = 0.60f),
                                    fontSize = 14.sp
                                )
                            },
                            minLines = 2,
                            maxLines = 4,
                            textStyle = TextStyle(color = palette.textPrimary, fontSize = 14.sp),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 56.dp Primary Submit CTA
            Button(
                onClick = {
                    when (entityType) {
                        InvolvedEntityType.PERSON -> onAddPerson(
                            personName,
                            dict.get(personRoleKey),
                            personAgeOrDob,
                            personPhone,
                            personNotes
                        )
                        InvolvedEntityType.VEHICLE -> onAddVehicle(
                            vehiclePlate,
                            vehicleProvState,
                            vehicleMakeModel,
                            vehicleColor,
                            dict.get(vehicleRoleKey),
                            vehicleNotes
                        )
                        InvolvedEntityType.CALLER -> onAddCaller(
                            callerName,
                            callerAnonymous,
                            callerPhone,
                            callerRelation,
                            callerNotes
                        )
                    }
                },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primaryAccent,
                    contentColor = Color.White,
                    disabledContainerColor = palette.surfaceElevated.copy(alpha = 0.55f),
                    disabledContentColor = palette.textSecondary.copy(alpha = 0.60f)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = submitLabel,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
private fun InvolvedFieldLabel(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = LocalCadPalette.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            color = palette.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        content()
    }
}

@Composable
private fun InvolvedRoleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalCadPalette.current
    Surface(
        color = if (selected) palette.primaryAccent else palette.surfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) palette.primaryAccent else palette.surfaceBorder
        ),
        modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                color = if (selected) Color.White else palette.textPrimary,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
