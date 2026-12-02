package com.emeres.mobilecad.ui.responses

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.emeres.mobilecad.model.PremiseCautionSeverity
import com.emeres.mobilecad.model.ResponseFilter
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.theme.CadMetaPill
import com.emeres.mobilecad.theme.CadPriorityBadge
import com.emeres.mobilecad.theme.CadStatePill
import com.emeres.mobilecad.theme.LocalCadPalette
import com.emeres.mobilecad.theme.formatDisplayAddress
import com.emeres.mobilecad.theme.formatElapsedDuration
import com.emeres.mobilecad.ui.cleanUnitCallsigns

@Composable
internal fun ActiveCallsList(
    strings: CadStrings,
    language: AppLanguage,
    incidents: List<ResponseIncident>,
    selectedFilter: ResponseFilter,
    elapsedTickerSeconds: Int,
    onSelectFilter: (ResponseFilter) -> Unit,
    onSelectIncident: (String) -> Unit,
    onAssignIncident: (String) -> Unit,
    onAcknowledgeIncident: (String, Boolean) -> Unit = { _, _ -> },
    onOpenSelfInitiate: () -> Unit
) {
    val palette = LocalCadPalette.current
    val dict = LocalCadDictionary.current

    // Pin active incident at top, then unacknowledged, then sort by priority (P1 -> P4) and elapsed age (oldest first)
    val queueComparator = remember {
        compareByDescending<ResponseIncident> { it.isActive }
            .thenBy { it.isAcknowledged }
            .thenBy { it.priority }
            .thenByDescending { it.elapsedSeconds }
    }
    val openIncidents = remember(incidents) { incidents.filter { !it.isDisposed } }
    val closedIncidents = remember(incidents) { incidents.filter { it.isDisposed } }
    val myCount = remember(openIncidents) { openIncidents.count { it.isAssignedToMe } }
    val waitingCount = remember(openIncidents) { openIncidents.count { it.isWaiting } }
    val filtered = remember(openIncidents, closedIncidents, selectedFilter) {
        val raw = when (selectedFilter) {
            ResponseFilter.MY_RESPONSES -> openIncidents.filter { it.isAssignedToMe }
            ResponseFilter.WAITING -> openIncidents.filter { it.isWaiting }
            ResponseFilter.ALL -> openIncidents
            ResponseFilter.CLOSED -> closedIncidents
        }
        raw.sortedWith(queueComparator)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        // Filter Chips (48.dp height, counts on all chips, solid #2563EB selected) + 48.dp Self-Initiate CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
            ) {
                val filterItems = listOf(
                    Triple(ResponseFilter.MY_RESPONSES, "${strings.filterMyShort} ($myCount)", myCount),
                    Triple(ResponseFilter.WAITING, "${strings.filterWaiting} ($waitingCount)", waitingCount),
                    Triple(ResponseFilter.ALL, "${strings.filterAll} (${openIncidents.size})", openIncidents.size),
                    Triple(ResponseFilter.CLOSED, "${strings.filterClosed} (${closedIncidents.size})", closedIncidents.size)
                )
                filterItems.forEach { (filter, label, _) ->
                    val isSelected = selectedFilter == filter
                    Surface(
                        color = if (isSelected) palette.primaryAccent else palette.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) palette.primaryAccent else palette.surfaceBorder
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectFilter(filter) }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) Color.White else palette.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Surface(
                color = palette.primaryAccent,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenSelfInitiate)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = strings.selfInitiate,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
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

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (selectedFilter == ResponseFilter.CLOSED) {
                        dict.get("CALLS_EMPTY_CLOSED")
                    } else {
                        dict.get("CALLS_EMPTY_ACTIVE")
                    },
                    color = palette.textSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.sequenceNumber }) { inc ->
                    ActiveCallSummaryCard(
                        strings = strings,
                        language = language,
                        incident = inc,
                        elapsedTickerSeconds = elapsedTickerSeconds,
                        onSelectIncident = onSelectIncident,
                        onAssignIncident = onAssignIncident,
                        onAcknowledgeIncident = onAcknowledgeIncident
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveCallSummaryCard(
    strings: CadStrings,
    language: AppLanguage,
    incident: ResponseIncident,
    elapsedTickerSeconds: Int,
    onSelectIncident: (String) -> Unit,
    onAssignIncident: (String) -> Unit,
    onAcknowledgeIncident: (String, Boolean) -> Unit
) {
    val palette = LocalCadPalette.current
    val dict = LocalCadDictionary.current
    val priorityColor = when (incident.priority) {
        1 -> palette.sosRed
        2 -> palette.statusAmber
        3 -> palette.primaryAccent
        else -> palette.statusGray
    }
    val isUnacked = incident.isAssignedToMe && !incident.isDisposed && !incident.isAcknowledged
    val liveElapsed = formatElapsedDuration(incident.elapsedSeconds + elapsedTickerSeconds)
    val localizedType = CadDictionary.localizeIncidentType(incident.responseType, language)
    val cleanUnits = cleanUnitCallsigns(incident.dispatchedResources)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelectIncident(incident.sequenceNumber) },
        colors = CardDefaults.cardColors(containerColor = palette.surface),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (palette.isNightMode) 0.dp else 1.dp
        ),
        border = BorderStroke(
            width = if (isUnacked) 1.5.dp else 1.dp,
            color = if (isUnacked) priorityColor else palette.surfaceBorder
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(if (incident.isDisposed) palette.statusGray else priorityColor)
            )

            Column(modifier = Modifier.weight(1f).padding(12.dp)) {
                // Top row: [P#] + plain 12.sp monospace ID + status tag(s) + tnum timer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        CadPriorityBadge(priority = incident.priority)
                        Text(
                            text = incident.sequenceNumber,
                            color = palette.textSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        when {
                            incident.isDisposed -> {
                                CadStatePill(label = strings.closedTag, accent = palette.statusGray)
                            }
                            incident.isActive -> {
                                CadStatePill(label = strings.activeTag, accent = palette.statusGreen)
                            }
                            incident.isStacked || incident.isAssignedToMe || incident.isWaiting -> {
                                CadStatePill(label = strings.stackedTag, accent = palette.statusAmber)
                            }
                        }
                        if (isUnacked) {
                            CadStatePill(label = strings.unacknowledgedTag, accent = priorityColor)
                        } else if (incident.isAssignedToMe && !incident.isDisposed && !incident.acknowledgedAt.isNullOrBlank()) {
                            CadMetaPill(
                                text = dict.get("TAG_ACK_TIME_FMT", incident.acknowledgedAt),
                                icon = Icons.Rounded.Check,
                                iconTint = palette.statusGreen
                            )
                        }
                        if (incident.premiseCautions.isNotEmpty()) {
                            val hasHighRisk = incident.premiseCautions.any { it.severity == PremiseCautionSeverity.HIGH_RISK }
                            val cautionColor = if (hasHighRisk) palette.sosRed else palette.statusAmber
                            CadMetaPill(
                                text = "${incident.premiseCautions.size}",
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
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = liveElapsed,
                            color = palette.textSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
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
                            color = palette.textPrimary.copy(alpha = 0.90f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (incident.crossStreet.isNotBlank()) {
                            Text(
                                text = formatDisplayAddress(incident.crossStreet),
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (cleanUnits.isNotEmpty()) {
                            Text(
                                text = "${strings.unitsShort}: ${cleanUnits.joinToString(", ")}",
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Quick action CTA on card: Acknowledge for unacknowledged calls, ASSIGN for non-active open calls
                    if (isUnacked) {
                        Button(
                            onClick = { onAcknowledgeIncident(incident.sequenceNumber, false) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = priorityColor,
                                contentColor = if (incident.priority == 2) Color(0xFF1A1A1A) else Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 88.dp, minHeight = 48.dp)
                        ) {
                            Text(
                                text = strings.acknowledge,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else if (!incident.isActive && !incident.isDisposed) {
                        Button(
                            onClick = { onAssignIncident(incident.sequenceNumber) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primaryAccent,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 88.dp, minHeight = 48.dp)
                        ) {
                            Text(
                                text = strings.assign,
                                fontWeight = FontWeight.Bold,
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
