package com.emeres.mobilecad.ui
import kotlin.math.sqrt
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.atan2
import kotlin.math.PI

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.i18n.LocalCadDictionary
import com.emeres.mobilecad.model.ChatThread
import com.emeres.mobilecad.model.MsiQueryResult
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.model.SosAlert
import com.emeres.mobilecad.model.UnitResource
import com.emeres.mobilecad.platform.PlatformLocationService
import com.emeres.mobilecad.theme.LocalCadPalette
import com.emeres.mobilecad.theme.formatDisplayAddress
import kotlin.math.roundToLong

@Composable
fun UnitsScreen(
    language: AppLanguage,
    units: List<UnitResource>
) {
    val palette = LocalCadPalette.current
    val isFrench = language == AppLanguage.FR
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(units, key = { it.unitId }) { u ->
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.surface),
                border = BorderStroke(1.dp, palette.surfaceBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(u.unitId, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Surface(color = palette.primaryAccent.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = u.status.label(isFrench),
                                color = palette.primaryAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${u.agency} • ${u.dispatchGroup} • ${u.station}", color = palette.textSecondary, fontSize = 13.sp)
                    Text("Agents: ${u.agents.joinToString(", ")}", color = palette.textPrimary, fontSize = 13.sp)
                    if (u.activeIncident != null) {
                        Text("Active Call: ${u.activeIncident}", color = palette.assignOrange, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SiaCreateResponseScreen(
    strings: CadStrings,
    onValidateAddress: (String) -> String,
    onCreate: (address: String, type: String, priority: Int) -> Unit
) {
    val palette = LocalCadPalette.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var address by remember { mutableStateOf("8000 BD DÉCARIE MTL") }
    var selectedType by remember { mutableStateOf("Traffic Stop") }
    var priority by remember { mutableStateOf(2) }
    val types = listOf("Traffic Stop", "Medical Assist", "Suspicious Activity", "Accident avec blessé")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .imePadding()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(strings.createResponse, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
            AddressAutocompleteField(
                value = address,
                onValueChange = { address = it },
                label = strings.siaLocation,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    address = onValidateAddress(address)
                },
                modifier = Modifier.padding(top = 8.dp).height(54.dp)
            ) {
                Text(strings.siaValidate)
            }
        }

        Text(strings.type, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            types.forEach { t ->
                FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t) })
            }
        }

        Text(strings.priority, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 2, 3, 4).forEach { p ->
                FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text("P$p") })
            }
        }

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { onCreate(address, selectedType, priority) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(strings.siaCreate, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

@Composable
fun QueriesMsiScreen(
    strings: CadStrings,
    results: List<MsiQueryResult>,
    onRunQuery: (category: String, query: String) -> Unit,
    onExportToNotes: (MsiQueryResult) -> Unit
) {
    val palette = LocalCadPalette.current
    var category by remember { mutableStateOf("Person") }
    var query by remember { mutableStateOf("Bouchard") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Person" to strings.queryPerson, "Vehicle" to strings.queryVehicle, "Property" to strings.queryProperty).forEach { (cat, label) ->
                FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(label) })
            }
        }

        val dict = LocalCadDictionary.current
        val queryFieldLabel = when (category) {
            "Vehicle" -> dict.get("QRY_LABEL_VEHICLE")
            "Property" -> dict.get("QRY_LABEL_PROPERTY")
            else -> dict.get("QRY_LABEL_PERSON")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(queryFieldLabel) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { onRunQuery(category, query) },
                modifier = Modifier.height(54.dp)
            ) {
                Text(strings.runQuery)
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(results, key = { it.id }) { res ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surface),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(res.title, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(res.subtitle, color = palette.primaryAccent, fontSize = 13.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(res.details, color = palette.textSecondary, fontSize = 12.sp)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { onExportToNotes(res) }) {
                            Text(strings.exportToNotes)
                        }
                    }
                }
            }
        }
    }
}

private fun formatCoord5(value: Double): String {
    val scaled = (value * 100000.0).roundToLong()
    val sign = if (scaled < 0L) "-" else ""
    val absScaled = kotlin.math.abs(scaled)
    val whole = absScaled / 100000L
    val frac = (absScaled % 100000L).toString().padStart(5, '0')
    return "$sign$whole.$frac"
}

@Composable
fun MyDetailsAndProximityScreen(
    title: String,
    resourceId: String,
    username: String,
    role: String,
    vehicleId: String,
    lat: Double,
    lng: Double,
    nearbyIncidents: List<ResponseIncident>,
    isProximity: Boolean,
    onSelfAssign: (String) -> Unit
) {
    val palette = LocalCadPalette.current
    val dict = LocalCadDictionary.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        if (!isProximity) {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.surface),
                border = BorderStroke(1.dp, palette.surfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${dict.get("LBL_UNIT_ID")}: $resourceId", color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    Text("${dict.get("LBL_PRIMARY_AGENT")}: $username ($role)", color = palette.textPrimary)
                    Text(
                        "${dict.get("LBL_VEHICLE")}: ${vehicleId.ifBlank { dict.get("LBL_UNASSIGNED") }}",
                        color = palette.textSecondary
                    )
                    Text(
                        "${dict.get("LBL_DISPATCH_GROUP")}: MTL-NORD • ${dict.get("LBL_STATION")}: Centre Opérationnel Nord",
                        color = palette.textSecondary
                    )
                    Text(
                        "${dict.get("LBL_CURRENT_AVL_POSITION")}: ${formatCoord5(lat)}, ${formatCoord5(lng)}",
                        color = palette.primaryAccent,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        } else {
            nearbyIncidents.forEach { inc ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surface),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            // Address-First Hierarchy
                            Text(
                                text = formatDisplayAddress(inc.address),
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${inc.responseType} • #${inc.sequenceNumber}",
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { onSelfAssign(inc.sequenceNumber) },
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primaryAccent,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = dict.get("BTN_SELF_DISPATCH"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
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
fun ConfirmSendSosDialog(
    strings: CadStrings,
    resourceId: String,
    lat: Double,
    lng: Double,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    val palette = LocalCadPalette.current
    var civicAddress by remember(lat, lng) { mutableStateOf("Locating civic address...") }
    val lat4 = ((lat * 10000.0).toInt() / 10000.0)
    val lng4 = ((lng * 10000.0).toInt() / 10000.0)

    LaunchedEffect(lat, lng) {
        PlatformLocationService.reverseGeocode(lat, lng) { resolved ->
            civicAddress = resolved?.takeIf { it.isNotBlank() } ?: "1420 Boul. de la Concorde E, Laval, QC"
        }
    }

    val isFr = strings.navCalls.equals("Appels", ignoreCase = true)
    val triggerTitle = if (isFr) "Déclencher une alerte SOS ?" else "Trigger Emergency SOS?"
    val triggerBody = if (isFr) {
        "Ceci diffusera une alerte SOS urgente avec les coordonnées GPS de l'unité $resourceId aux répartiteurs et aux unités à proximité."
    } else {
        "This will broadcast an urgent SOS alert with unit $resourceId GPS coordinates to dispatchers and nearby units."
    }
    val gpsActiveText = if (isFr) "GPS actif" else "GPS Active"
    val cancelText = if (isFr) "Annuler" else "Cancel"
    val sendSosText = if (isFr) "ENVOYER SOS" else "SEND SOS"

    val triggerTitleColor = if (palette.isNightMode) Color(0xFFF87171) else Color(0xFFB91C1C)
    Dialog(onDismissRequest = onCancel) {
        Card(
            modifier = Modifier.widthIn(max = 390.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = palette.surface),
            border = BorderStroke(2.dp, Color(0xFFDC2626)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(triggerTitle, color = triggerTitleColor, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                }
                Text(
                    text = triggerBody,
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                // Reverse-Geocoded Civic Address + Compact 4-Decimal GPS Card
                Surface(
                    color = palette.surfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFDC2626).copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Place,
                                contentDescription = null,
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatDisplayAddress(civicAddress),
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "$lat4, $lng4 • $gpsActiveText",
                                color = palette.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.surfaceBorder),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(
                            text = cancelText,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFDC2626),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(
                            text = sendSosText,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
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
fun SosAlertDialog(
    strings: CadStrings,
    alert: SosAlert,
    currentIndex: Int = 0,
    totalCount: Int = 1,
    unitLat: Double = 45.5580,
    unitLng: Double = -73.7200,
    onSelectIndex: (Int) -> Unit = {},
    onDismiss: () -> Unit,
    onNavigate: (SosAlert) -> Unit,
    onMessage: (SosAlert) -> Unit
) {
    val palette = LocalCadPalette.current
    val alertAccent = if (palette.isNightMode) Color(0xFFF87171) else Color(0xFFB91C1C)
    val activeCallColor = if (palette.isNightMode) Color(0xFF60A5FA) else Color(0xFF1D4ED8)
    val formattedAddress = formatDisplayAddress(alert.address)
    val formattedCross = formatDisplayAddress(alert.crossStreets)
    val dLat = (alert.lat - unitLat) * PI / 180.0
    val dLng = (alert.lng - unitLng) * PI / 180.0
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(unitLat * PI / 180.0) * cos(alert.lat * PI / 180.0) *
        sin(dLng / 2) * sin(dLng / 2)
    val distanceKm = 6371.0 * 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
    val etaMinutes = ((distanceKm / 45.0) * 60.0).toInt().coerceAtLeast(1)
    val formattedDist = ((distanceKm * 10.0).toInt() / 10.0).toString()

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = palette.surface),
            border = BorderStroke(1.5.dp, Color(0xFFDC2626)),
            modifier = Modifier.fillMaxWidth(0.96f)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = strings.sosAlertTitle,
                                color = alertAccent,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = alert.unitId,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Black,
                                fontSize = 21.sp
                            )
                        }
                    }

                    if (totalCount > 1) {
                        Surface(
                            color = palette.surfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.surfaceBorder)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                IconButton(
                                    onClick = { onSelectIndex((currentIndex - 1 + totalCount) % totalCount) },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Text(
                                        text = "‹",
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp
                                    )
                                }
                                Text(
                                    text = "${currentIndex + 1} of $totalCount",
                                    color = palette.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                IconButton(
                                    onClick = { onSelectIndex((currentIndex + 1) % totalCount) },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Text(
                                        text = "›",
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = palette.surfaceBorder)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(212.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Radio ID: ${alert.radioId}",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "GPS: ${alert.gpsId}",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${strings.get("LBL_ACTIVE_CALL").takeIf { it != "LBL_ACTIVE_CALL" } ?: "Active Call"}: ${alert.activeCall.ifBlank { "-" }}",
                        color = if (alert.activeCall.isNotBlank()) activeCallColor else palette.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${strings.get("LBL_LOCATION").takeIf { it != "LBL_LOCATION" } ?: "Location"}: $formattedAddress ($formattedCross)",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${strings.dispatchGroup}: ${alert.dispatchGroup} • ${alert.station}",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${strings.get("LBL_RADIO_CHANNEL").takeIf { it != "LBL_RADIO_CHANNEL" } ?: "Radio Channel"}: ${alert.radioChannel}",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${strings.get("LBL_AGENTS").takeIf { it != "LBL_AGENTS" } ?: "Agents"}: ${alert.agents.joinToString(", ")}",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(2.dp))

                Button(
                    onClick = { onNavigate(alert) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFDC2626),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${strings.navigate} • ${formattedDist} km • ${etaMinutes} min",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, palette.surfaceBorder),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(
                            text = strings.dismiss,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    OutlinedButton(
                        onClick = { onMessage(alert) },
                        border = BorderStroke(1.dp, palette.surfaceBorder),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Chat,
                            contentDescription = null,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = strings.messageUnit,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
