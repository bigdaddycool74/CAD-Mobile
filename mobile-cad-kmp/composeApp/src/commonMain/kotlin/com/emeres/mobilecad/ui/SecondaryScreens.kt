package com.emeres.mobilecad.ui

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
    resourceId: String,
    lat: Double,
    lng: Double,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    var civicAddress by remember(lat, lng) { mutableStateOf("Locating civic address...") }
    val lat4 = ((lat * 10000.0).toInt() / 10000.0)
    val lng4 = ((lng * 10000.0).toInt() / 10000.0)

    LaunchedEffect(lat, lng) {
        PlatformLocationService.reverseGeocode(lat, lng) { resolved ->
            civicAddress = resolved?.takeIf { it.isNotBlank() } ?: "1420 Boul. de la Concorde E, Laval, QC"
        }
    }

    Dialog(onDismissRequest = onCancel) {
        Card(
            modifier = Modifier.widthIn(max = 390.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF151A24)),
            border = BorderStroke(2.dp, Color(0xFFEF4444)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Trigger Emergency SOS?", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Text(
                    text = "This will broadcast an urgent SOS alert with unit $resourceId GPS coordinates to dispatchers and nearby units.",
                    color = Color(0xFFCBD5E1),
                    fontSize = 13.sp
                )

                // Reverse-Geocoded Civic Address + Compact 4-Decimal GPS Card
                Surface(
                    color = Color(0xFF0E1420),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF2B3548)),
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
                                .background(Color(0xFFEF4444).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Place,
                                contentDescription = null,
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = civicAddress,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "$lat4, $lng4 • GPS Active",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, Color(0xFF334155)),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text("Cancel", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text("SEND SOS", color = Color.White, fontWeight = FontWeight.ExtraBold)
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
    currentIndex: Int,
    totalCount: Int,
    unitLat: Double,
    unitLng: Double,
    onSelectIndex: (Int) -> Unit,
    onDismiss: () -> Unit,
    onMessage: (SosAlert) -> Unit,
    onNavigate: (SosAlert) -> Unit
) {
    val dLat = (alert.lat - unitLat) * 111.32
    val dLng = (alert.lng - unitLng) * 78.0
    val distKm = ((kotlin.math.sqrt(dLat * dLat + dLng * dLng) * 10.0).toInt() / 10.0).coerceAtLeast(0.1)
    val etaMin = ((distKm / 42.0) * 60.0).toInt().coerceAtLeast(1)

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161922)),
            border = BorderStroke(2.dp, Color(0xFFEF4444)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // 2-Line Header Row ("SOS ALERT" on line 1, full Unit ID on line 2) + Multi-SOS "< 1 of 2 >" Pager
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(9.dp))
                        Column {
                            Text(
                                text = strings.sosAlertTitle.uppercase(),
                                color = Color(0xFFEF4444),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                letterSpacing = 0.8.sp,
                                maxLines = 1
                            )
                            Text(
                                text = alert.unitId,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp,
                                maxLines = 1
                            )
                        }
                    }
                    if (totalCount > 1) {
                        Surface(
                            color = Color(0xFF1F2430),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFF334155))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "‹",
                                    color = if (currentIndex > 0) Color.White else Color(0xFF64748B),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clickable(enabled = currentIndex > 0) { onSelectIndex(currentIndex - 1) }
                                        .padding(horizontal = 4.dp)
                                )
                                Text(
                                    text = "${currentIndex + 1} of $totalCount",
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "›",
                                    color = if (currentIndex < totalCount - 1) Color.White else Color(0xFF64748B),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clickable(enabled = currentIndex < totalCount - 1) { onSelectIndex(currentIndex + 1) }
                                        .padding(horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = Color(0xFFEF4444).copy(alpha = 0.45f))

                Text("IDRadio: ${alert.radioId}", color = Color.White, fontSize = 13.sp)
                Text("GPS: ${alert.gpsId}", color = Color.White, fontSize = 13.sp)
                Text("Active Call: ${alert.activeCall}", color = Color(0xFF60A5FA), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Location: ${alert.address} (${alert.crossStreets})", color = Color.White, fontSize = 13.sp)
                Text("Dispatch Group: ${alert.dispatchGroup} • ${alert.station}", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                Text("Radio Channel: ${alert.radioChannel}", color = Color.White, fontSize = 13.sp)
                Text("Agents: ${alert.agents.joinToString(", ")}", color = Color(0xFFCBD5E1), fontSize = 12.sp)

                Spacer(Modifier.height(8.dp))

                // 2-Row Action Layout: Full-width Primary Navigate button on top, Dismiss + Message 50/50 below
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { onNavigate(alert) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Navigate  •  $distKm km  •  $etaMin min",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF334155)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Text(
                                text = "Dismiss",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        OutlinedButton(
                            onClick = { onMessage(alert) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF334155)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Chat,
                                contentDescription = "Message",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Message",
                                color = Color.White,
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
}
