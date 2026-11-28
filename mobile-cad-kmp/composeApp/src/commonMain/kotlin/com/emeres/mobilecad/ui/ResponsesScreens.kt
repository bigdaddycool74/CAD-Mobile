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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.model.ResponseDetailTab
import com.emeres.mobilecad.model.ResponseFilter
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.theme.LocalCadPalette

private fun formatElapsed(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    val mStr = if (mins < 10) "0$mins" else "$mins"
    val sStr = if (secs < 10) "0$secs" else "$secs"
    return "$mStr:$sStr"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResponsesListScreen(
    strings: CadStrings,
    incidents: List<ResponseIncident>,
    selectedFilter: ResponseFilter,
    elapsedTickerSeconds: Int,
    onSelectFilter: (ResponseFilter) -> Unit,
    onSelectIncident: (String) -> Unit,
    onAssignIncident: (String) -> Unit,
    onNavigateMap: (ResponseIncident) -> Unit
) {
    val palette = LocalCadPalette.current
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
            .padding(14.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedFilter == ResponseFilter.MY_RESPONSES,
                onClick = { onSelectFilter(ResponseFilter.MY_RESPONSES) },
                label = { Text("${strings.filterMyResponses} (${incidents.count { it.isAssignedToMe }})") }
            )
            FilterChip(
                selected = selectedFilter == ResponseFilter.WAITING,
                onClick = { onSelectFilter(ResponseFilter.WAITING) },
                label = { Text(strings.filterWaiting) }
            )
            FilterChip(
                selected = selectedFilter == ResponseFilter.ALL,
                onClick = { onSelectFilter(ResponseFilter.ALL) },
                label = { Text("${strings.filterAll} (${incidents.size})") }
            )
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filtered, key = { it.sequenceNumber }) { inc ->
                val priorityColor = when (inc.priority) {
                    1 -> palette.sosRed
                    2 -> palette.statusAmber
                    else -> palette.statusBlue
                }
                val liveElapsed = formatElapsed(inc.elapsedSeconds + elapsedTickerSeconds)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectIncident(inc.sequenceNumber) },
                    colors = CardDefaults.cardColors(containerColor = palette.surface),
                    border = BorderStroke(
                        width = if (inc.isActive) 2.dp else 1.dp,
                        color = if (inc.isActive) palette.primaryAccent else palette.surfaceBorder
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = priorityColor,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "P${inc.priority}",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = inc.sequenceNumber,
                                    color = palette.textSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                                Spacer(Modifier.width(8.dp))
                                if (inc.isActive) {
                                    Surface(
                                        color = palette.statusGreen.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = strings.activeTag,
                                            color = palette.statusGreen,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                } else if (inc.isAssignedToMe) {
                                    Surface(
                                        color = palette.assignOrange.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = strings.stackedTag,
                                            color = palette.assignOrange,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = liveElapsed,
                                    color = palette.textSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = inc.responseType,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = inc.address,
                            color = palette.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${inc.crossStreet} • ${inc.status}",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!inc.isActive) {
                                Button(
                                    onClick = { onAssignIncident(inc.sequenceNumber) },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.assignOrange),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(strings.assign, fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedButton(
                                onClick = { onNavigateMap(inc) },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.bestRoute)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ResponseDetailsScreen(
    strings: CadStrings,
    incident: ResponseIncident?,
    selectedTab: ResponseDetailTab,
    onBack: () -> Unit,
    onSelectTab: (ResponseDetailTab) -> Unit,
    onAssignIncident: (String) -> Unit,
    onAddNote: (String, String, String?) -> Unit,
    onToggleTask: (String, String) -> Unit,
    onFinalize: (String, List<String>) -> Unit,
    onBestRoute: (ResponseIncident) -> Unit
) {
    val palette = LocalCadPalette.current
    if (incident == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No incident selected", color = palette.textSecondary)
        }
        return
    }

    val tabs = listOf(
        ResponseDetailTab.DETAILS to strings.tabDetails,
        ResponseDetailTab.NOTES to "${strings.tabNotes} (${incident.notes.size})",
        ResponseDetailTab.UNITS_TASKS to strings.tabUnitsTasks,
        ResponseDetailTab.INVOLVED to strings.tabInvolved,
        ResponseDetailTab.FINALIZE to strings.tabFinalize
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // Incident Summary Header
        Surface(
            color = palette.surface,
            border = BorderStroke(1.dp, palette.surfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                        }
                        Spacer(Modifier.width(4.dp))
                        Column {
                            Text(
                                text = incident.responseType,
                                color = palette.primaryAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                            Text(
                                text = "${incident.sequenceNumber} • ${incident.address}",
                                color = palette.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!incident.isActive) {
                            Button(
                                onClick = { onAssignIncident(incident.sequenceNumber) },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.assignOrange),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(strings.assign, fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = { onBestRoute(incident) },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.map)
                        }
                    }
                }
            }
        }

        // Zero-Lag Tabs
        ScrollableTabRow(
            selectedTabIndex = tabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0),
            containerColor = palette.surface,
            contentColor = palette.primaryAccent,
            edgePadding = 8.dp
        ) {
            tabs.forEach { (tab, label) ->
                Tab(
                    selected = tab == selectedTab,
                    onClick = { onSelectTab(tab) },
                    text = {
                        Text(
                            text = label,
                            fontWeight = if (tab == selectedTab) FontWeight.Bold else FontWeight.Medium,
                            color = if (tab == selectedTab) palette.primaryAccent else palette.textSecondary
                        )
                    }
                )
            }
        }

        // Tab Content (instantaneous in-memory switch)
        Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            when (selectedTab) {
                ResponseDetailTab.DETAILS -> DetailsTab(strings, incident)
                ResponseDetailTab.NOTES -> NotesTab(strings, incident, onAddNote)
                ResponseDetailTab.UNITS_TASKS -> UnitsTasksTab(strings, incident, onToggleTask)
                ResponseDetailTab.INVOLVED -> InvolvedTab(strings, incident)
                ResponseDetailTab.FINALIZE -> FinalizeTab(strings, incident, onFinalize)
            }
        }
    }
}

@Composable
private fun DetailsTab(strings: CadStrings, incident: ResponseIncident) {
    val palette = LocalCadPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DetailFieldCard(strings.address, "${incident.address}\n(${incident.crossStreet})")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DetailFieldCard(strings.priority, "P${incident.priority}", Modifier.weight(1f))
            DetailFieldCard(strings.alarmLevel, "${incident.alarmLevel}", Modifier.weight(1f))
        }
        DetailFieldCard(strings.status, incident.status)
        DetailFieldCard(strings.dispatchedResources, incident.dispatchedResources.joinToString("  •  "))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DetailFieldCard(strings.origin, incident.origin, Modifier.weight(1f))
            DetailFieldCard(strings.dispatchGroup, incident.dispatchGroup, Modifier.weight(1f))
        }
        DetailFieldCard(strings.agency, incident.agency)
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
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(3.dp))
            Text(value, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun NotesTab(
    strings: CadStrings,
    incident: ResponseIncident,
    onAddNote: (String, String, String?) -> Unit
) {
    val palette = LocalCadPalette.current
    var noteDraft by remember(incident.sequenceNumber) { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = palette.surface),
            border = BorderStroke(1.dp, palette.surfaceBorder),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it },
                        placeholder = { Text(strings.addNoteHint) },
                        modifier = Modifier.weight(1f),
                        maxLines = 3
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (noteDraft.isNotBlank()) {
                                onAddNote(incident.sequenceNumber, noteDraft, null)
                                noteDraft = ""
                            }
                        },
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.send)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        onAddNote(incident.sequenceNumber, "Photo captured on scene", "photo_${incident.notes.size + 1}.jpg")
                    }) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.attachPhoto)
                    }
                    OutlinedButton(onClick = {
                        onAddNote(incident.sequenceNumber, "Voice memo recorded", "voice_${incident.notes.size + 1}.m4a")
                    }) {
                        Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.attachVoice)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(incident.notes, key = { it.id }) { note ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surface),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${note.author} • ${note.workstation}",
                                color = palette.primaryAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(note.timestamp, color = palette.textSecondary, fontSize = 11.sp)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(note.text, color = palette.textPrimary, fontSize = 14.sp)
                        if (note.attachmentName != null) {
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                color = palette.surfaceElevated,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.AttachFile, contentDescription = null, tint = palette.secondaryAccent, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(note.attachmentName, color = palette.secondaryAccent, fontSize = 12.sp)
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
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

        Spacer(Modifier.height(6.dp))
        Text(strings.tasks, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        if (incident.tasks.isEmpty()) {
            Text("No assigned tasks.", color = palette.textSecondary)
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
                        modifier = Modifier.padding(10.dp),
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(strings.persons, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        if (incident.persons.isEmpty()) {
            Text("None recorded", color = palette.textSecondary, fontSize = 13.sp)
        } else {
            incident.persons.forEach { p ->
                DetailFieldCard(
                    "${p.fullName} (${p.involvement}, ${p.age}y)",
                    "Medicare: ${p.medicareNumber ?: "N/A"} • Dest: ${p.destinationHospital ?: "TBD"}"
                )
            }
        }

        HorizontalDivider(color = palette.surfaceBorder)
        Text(strings.vehicles, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        if (incident.vehicles.isEmpty()) {
            Text("None recorded", color = palette.textSecondary, fontSize = 13.sp)
        } else {
            incident.vehicles.forEach { v ->
                DetailFieldCard("${v.plate} • ${v.makeModel}", "${v.color} • ${v.involvement}")
            }
        }

        HorizontalDivider(color = palette.surfaceBorder)
        Text(strings.callers, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        if (incident.callers.isEmpty()) {
            Text("None recorded", color = palette.textSecondary, fontSize = 13.sp)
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = {
                            if (checked) selectedCodes.remove(code) else selectedCodes.add(code)
                        }
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(code, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Button(
            onClick = { onFinalize(incident.sequenceNumber, selectedCodes.toList()) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = palette.statusGreen)
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.finalizeAction, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}
