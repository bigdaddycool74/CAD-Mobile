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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Directions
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
import com.emeres.mobilecad.model.ChatThread
import com.emeres.mobilecad.model.MsiQueryResult
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.model.SosAlert
import com.emeres.mobilecad.model.UnitResource
import com.emeres.mobilecad.theme.LocalCadPalette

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
    var selectedType by remember { mutableStateOf("Traffic Stop / Interception") }
    var priority by remember { mutableStateOf(2) }
    val types = listOf("Traffic Stop / Interception", "Medical Assist", "Suspicious Activity", "Accident avec blessé")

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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text(strings.siaLocation) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
                ),
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    address = onValidateAddress(address)
                },
                modifier = Modifier.height(54.dp)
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

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("$category Query") },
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

private enum class ChatFilter { ALL, UNREAD, GROUPS }

@Composable
fun ChatScreen(
    strings: CadStrings,
    threads: List<ChatThread>,
    selectedThreadId: String?,
    onSelectThread: (String?) -> Unit,
    onSend: (String) -> Unit
) {
    val activeThread = threads.firstOrNull { it.id == selectedThreadId }
    if (activeThread == null) {
        ChatConversationListView(
            strings = strings,
            threads = threads,
            onOpenThread = { onSelectThread(it) }
        )
    } else {
        ChatThreadDetailView(
            strings = strings,
            thread = activeThread,
            onBack = { onSelectThread(null) },
            onSend = onSend
        )
    }
}

@Composable
private fun ChatConversationListView(
    strings: CadStrings,
    threads: List<ChatThread>,
    onOpenThread: (String) -> Unit
) {
    val palette = LocalCadPalette.current
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(ChatFilter.ALL) }

    val filtered = remember(threads, search, filter) {
        threads.filter { t ->
            val matchesFilter = when (filter) {
                ChatFilter.ALL -> true
                ChatFilter.UNREAD -> t.unreadCount > 0
                ChatFilter.GROUPS -> t.isGroup
            }
            val matchesSearch = search.isBlank() ||
                t.title.contains(search, ignoreCase = true) ||
                (t.messages.lastOrNull()?.body?.contains(search, ignoreCase = true) == true)
            matchesFilter && matchesSearch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search responders or groups...", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = filter == ChatFilter.ALL,
                onClick = { filter = ChatFilter.ALL },
                label = { Text("All (${threads.size})") }
            )
            FilterChip(
                selected = filter == ChatFilter.UNREAD,
                onClick = { filter = ChatFilter.UNREAD },
                label = { Text("Unread (${threads.count { it.unreadCount > 0 }})") }
            )
            FilterChip(
                selected = filter == ChatFilter.GROUPS,
                onClick = { filter = ChatFilter.GROUPS },
                label = { Text("Groups") }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { t ->
                val lastMsg = t.messages.lastOrNull()
                val initials = t.title.split(" ")
                    .take(2)
                    .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                    .joinToString("")
                    .ifEmpty { t.id.take(2) }

                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surface),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenThread(t.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Circular avatar with online dot
                        Box(modifier = Modifier.size(46.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (t.isGroup) palette.assignOrange.copy(alpha = 0.16f) else palette.primaryAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initials,
                                    color = if (t.isGroup) palette.assignOrange else palette.primaryAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                            if (t.online) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(palette.surface)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(palette.statusGreen)
                                )
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = t.title,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = lastMsg?.timestamp ?: "",
                                    color = palette.textSecondary,
                                    fontSize = 11.sp
                                )
                            }

                            Spacer(Modifier.height(3.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = lastMsg?.let { "${it.sender}: ${it.body}" } ?: "No messages yet — tap to start",
                                    color = palette.textSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (t.unreadCount > 0) {
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(palette.primaryAccent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${t.unreadCount}",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatThreadDetailView(
    strings: CadStrings,
    thread: ChatThread,
    onBack: () -> Unit,
    onSend: (String) -> Unit
) {
    val palette = LocalCadPalette.current
    var draft by remember(thread.id) { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // Thread Header
        Surface(
            color = palette.surface,
            border = BorderStroke(1.dp, palette.surfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(thread.title, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (thread.online) palette.statusGreen else palette.statusGray)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (thread.isGroup) "Dispatch Group • XMPP" else if (thread.online) "Online • XMPP" else "Offline",
                            color = palette.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Messages
        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(thread.messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isFromMe) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (msg.isFromMe) palette.primaryAccent else palette.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = if (msg.isFromMe) null else BorderStroke(1.dp, palette.surfaceBorder),
                        modifier = Modifier.widthIn(max = 300.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(
                                text = msg.body,
                                color = if (msg.isFromMe) Color.White else palette.textPrimary,
                                fontSize = 14.sp
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${msg.sender} • ${msg.timestamp}",
                                color = if (msg.isFromMe) Color.White.copy(alpha = 0.78f) else palette.textSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }

        // Bottom Input Bar
        Surface(
            color = palette.surface,
            border = BorderStroke(1.dp, palette.surfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onSend("[Attachment: scene_photo.jpg]") }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = "Attach", tint = palette.textSecondary)
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text(strings.typeMessage, fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = if (draft.isNotBlank()) Color(0xFF0EA5E9) else Color(0xFF475569),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(enabled = draft.isNotBlank()) {
                            onSend(draft)
                            draft = ""
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = strings.send,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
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
                    Text("Unit ID: $resourceId", color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    Text("Primary Agent: $username ($role)", color = palette.textPrimary)
                    Text("Vehicle: ${vehicleId.ifBlank { "Unassigned" }}", color = palette.textSecondary)
                    Text("Dispatch Group: MTL-NORD • Station: Centre Opérationnel Nord", color = palette.textSecondary)
                    Text("Current AVL Position: $lat, $lng", color = palette.primaryAccent, fontWeight = FontWeight.Medium)
                }
            }
        } else {
            nearbyIncidents.forEach { inc ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surface),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${inc.sequenceNumber} • ${inc.responseType}", color = palette.textPrimary, fontWeight = FontWeight.Bold)
                            Text(inc.address, color = palette.textSecondary, fontSize = 13.sp)
                        }
                        Button(
                            onClick = { onSelfAssign(inc.sequenceNumber) },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.assignOrange)
                        ) {
                            Text("Self-Dispatch")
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
    val palette = LocalCadPalette.current
    Dialog(onDismissRequest = onCancel) {
        Card(
            modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = palette.surface),
            border = BorderStroke(2.dp, palette.sosRed),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = palette.sosRed, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Trigger Emergency SOS?", color = palette.sosRed, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Text(
                    text = "This will broadcast an urgent SOS alert with unit $resourceId GPS coordinates ($lat, $lng) to dispatchers and nearby units.",
                    color = palette.textSecondary,
                    fontSize = 13.sp
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).height(46.dp)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.sosRed),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text("SEND SOS", fontWeight = FontWeight.Bold)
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
    onIgnore: () -> Unit,
    onNavigate: () -> Unit
) {
    val palette = LocalCadPalette.current
    Dialog(onDismissRequest = onIgnore) {
        Card(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1D24)),
            border = BorderStroke(2.dp, palette.sosRed),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = palette.sosRed, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "${strings.sosAlertTitle} - ${alert.unitId}",
                        color = palette.sosRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                }
                HorizontalDivider(color = palette.sosRed.copy(alpha = 0.5f))

                Text("IDRadio: ${alert.radioId}", color = Color.White, fontSize = 14.sp)
                Text("GPS: ${alert.gpsId}", color = Color.White, fontSize = 14.sp)
                Text("Active Call: ${alert.activeCall}", color = Color(0xFF93C5FD), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Location: ${alert.address} (${alert.crossStreets})", color = Color.White, fontSize = 14.sp)
                Text("Dispatch Group: ${alert.dispatchGroup} • ${alert.station}", color = Color(0xFFCBD5E1), fontSize = 13.sp)
                Text("Radio Channel: ${alert.radioChannel}", color = Color.White, fontSize = 14.sp)
                Text("Agents: ${alert.agents.joinToString(", ")}", color = Color(0xFFCBD5E1), fontSize = 13.sp)

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onIgnore,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(
                            text = strings.ignore,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Button(
                        onClick = onNavigate,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.sosRed),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = strings.navigate,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
