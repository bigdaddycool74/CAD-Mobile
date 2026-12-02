package com.emeres.mobilecad.ui.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.i18n.LocalCadDictionary
import com.emeres.mobilecad.model.CadScreen
import com.emeres.mobilecad.model.QueuedCadEvent
import com.emeres.mobilecad.model.ShiftLogEntry
import com.emeres.mobilecad.theme.LocalCadPalette

private data class MoreMenuItem(
    val title: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MoreToolsSheet(
    strings: CadStrings,
    isFrench: Boolean,
    effectiveNightMode: Boolean,
    isOnline: Boolean,
    syncedEventCount: Int,
    lastSyncedTime: String,
    offlineQueue: List<QueuedCadEvent>,
    recentShiftEntries: List<ShiftLogEntry>,
    simulatorModeEnabled: Boolean,
    simulateDeadZone: Boolean,
    onToggleSimulateDeadZone: (Boolean) -> Unit,
    onForceSyncNow: () -> Unit,
    onSelectScreen: (CadScreen) -> Unit,
    onLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalCadPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface,
        scrimColor = Color.Black.copy(alpha = if (effectiveNightMode) 0.45f else 0.28f)
    ) {
        MoreToolsSheetContent(
            strings = strings,
            isFrench = isFrench,
            isOnline = isOnline,
            syncedEventCount = syncedEventCount,
            lastSyncedTime = lastSyncedTime,
            offlineQueue = offlineQueue,
            recentShiftEntries = recentShiftEntries,
            simulatorModeEnabled = simulatorModeEnabled,
            simulateDeadZone = simulateDeadZone,
            onToggleSimulateDeadZone = onToggleSimulateDeadZone,
            onForceSyncNow = onForceSyncNow,
            onSelectScreen = onSelectScreen,
            onLogout = onLogout
        )
    }
}

@Composable
internal fun MoreToolsSheetContent(
    strings: CadStrings,
    isFrench: Boolean,
    isOnline: Boolean,
    syncedEventCount: Int,
    lastSyncedTime: String,
    offlineQueue: List<QueuedCadEvent>,
    recentShiftEntries: List<ShiftLogEntry>,
    simulatorModeEnabled: Boolean,
    simulateDeadZone: Boolean,
    onToggleSimulateDeadZone: (Boolean) -> Unit,
    onForceSyncNow: () -> Unit,
    onSelectScreen: (CadScreen) -> Unit,
    onLogout: () -> Unit
) {
    val palette = LocalCadPalette.current
    val dict = LocalCadDictionary.current
    var showSyncPopover by remember { mutableStateOf(false) }
    val queuedEventCount = offlineQueue.size

    // Unified brand-blue / monochrome icon set (semantic red reserved strictly for Log Out)
    val items = listOf(
        MoreMenuItem(strings.createResponse, Icons.Rounded.AddAlert, palette.primaryAccent) { onSelectScreen(CadScreen.SIA) },
        MoreMenuItem(strings.queries, Icons.Rounded.Search, palette.primaryAccent) { onSelectScreen(CadScreen.QUERIES) },
        MoreMenuItem(strings.myUnits, Icons.Rounded.Groups, palette.primaryAccent) { onSelectScreen(CadScreen.UNITS) },
        MoreMenuItem(strings.proximity, Icons.Rounded.Radar, palette.primaryAccent) { onSelectScreen(CadScreen.PROXIMITY) },
        MoreMenuItem(strings.myDetails, Icons.Rounded.Badge, palette.primaryAccent) { onSelectScreen(CadScreen.MY_DETAILS) },
        MoreMenuItem(strings.settings, Icons.Rounded.Settings, palette.textSecondary) { onSelectScreen(CadScreen.SETTINGS) },
        MoreMenuItem(strings.logOut, Icons.AutoMirrored.Rounded.ExitToApp, palette.sosRed) { onLogout() },
        MoreMenuItem(strings.shiftLog, Icons.Rounded.Schedule, palette.primaryAccent) { onSelectScreen(CadScreen.SHIFT_LOG) }
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = strings.navMore,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )

            val pillBg = if (isOnline) Color(0xFF064E3B).copy(alpha = 0.72f) else Color(0xFF451A03).copy(alpha = 0.85f)
            val pillBorder = if (isOnline) Color(0xFF10B981) else Color(0xFFF59E0B)
            val pillText = if (isOnline) Color(0xFFA7F3D0) else Color(0xFFFDE68A)
            Surface(
                color = pillBg,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, pillBorder.copy(alpha = 0.8f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showSyncPopover = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isOnline) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                        )
                        Text(
                            text = dict.get("SYNC_STATUS_CONNECTED", syncedEventCount),
                            color = pillText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = dict.get("SYNC_OFFLINE_BANNER"),
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = dict.get("SYNC_STATUS_OFFLINE_QUEUED", queuedEventCount),
                            color = pillText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = palette.surfaceBorder)
        items.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { item ->
                    Surface(
                        color = palette.surfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.surfaceBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { item.onClick() }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(item.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = item.accent,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = item.title,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                lineHeight = 15.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (showSyncPopover) {
        CadSyncPopoverDialog(
            isOnline = isOnline,
            syncedEventCount = syncedEventCount,
            lastSyncedTime = lastSyncedTime,
            offlineQueue = offlineQueue,
            recentShiftEntries = recentShiftEntries,
            simulatorModeEnabled = simulatorModeEnabled,
            simulateDeadZone = simulateDeadZone,
            onToggleSimulateDeadZone = onToggleSimulateDeadZone,
            onForceSyncNow = onForceSyncNow,
            onDismiss = { showSyncPopover = false }
        )
    }
}

@Composable
private fun CadSyncPopoverDialog(
    isOnline: Boolean,
    syncedEventCount: Int,
    lastSyncedTime: String,
    offlineQueue: List<QueuedCadEvent>,
    recentShiftEntries: List<ShiftLogEntry>,
    simulatorModeEnabled: Boolean,
    simulateDeadZone: Boolean,
    onToggleSimulateDeadZone: (Boolean) -> Unit,
    onForceSyncNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val dict = LocalCadDictionary.current
    val accent = if (isOnline) Color(0xFF10B981) else Color(0xFFF59E0B)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF0F172A).copy(alpha = 0.96f),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
            shadowElevation = 16.dp,
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = dict.get("SYNC_POPOVER_TITLE"),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = dict.get("BTN_CLOSE"),
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Connection status + Last synced HH:mm with clean horizontal spacing
                Surface(
                    color = if (isOnline) Color(0xFF064E3B).copy(alpha = 0.55f) else Color(0xFF451A03).copy(alpha = 0.72f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            if (isOnline) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF22C55E))
                                )
                                Text(
                                    text = dict.get("SYNC_ONLINE_BANNER"),
                                    color = Color(0xFFA7F3D0),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = dict.get("SYNC_OFFLINE_BANNER"),
                                    color = Color(0xFFFDE68A),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = dict.get("SYNC_LAST_SYNCED", lastSyncedTime),
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Compact scrollable log of queued + recent local events (HH:mm:ss)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (offlineQueue.isNotEmpty()) {
                            dict.get("SYNC_PENDING_HEADER", offlineQueue.size)
                        } else {
                            dict.get("SYNC_RECENT_HEADER", syncedEventCount)
                        },
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        color = Color(0xFF1E293B).copy(alpha = 0.8f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFF334155)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .heightIn(max = 172.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 11.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val queuedTag = dict.get("SYNC_TAG_QUEUED")
                            val syncedTag = dict.get("SYNC_TAG_SYNCED")
                            offlineQueue.asReversed().forEach { q ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${q.timestamp} — ${q.summary} ($queuedTag)",
                                        color = Color(0xFFFDE68A),
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            recentShiftEntries
                                .filter { !it.queuedOffline }
                                .takeLast(6)
                                .asReversed()
                                .forEach { entry ->
                                    Text(
                                        text = "${entry.timestamp} — ${entry.title} ($syncedTag)",
                                        color = Color(0xFFCBD5E1),
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                        }
                    }
                }

                // Force Sync Now button
                Button(
                    onClick = onForceSyncNow,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (offlineQueue.isNotEmpty()) Color(0xFFF59E0B) else Color(0xFF2563EB),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) {
                    Text(
                        text = if (offlineQueue.isNotEmpty()) {
                            dict.get("SYNC_BTN_FORCE_QUEUED", offlineQueue.size)
                        } else {
                            dict.get("SYNC_BTN_FORCE")
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                if (simulatorModeEnabled) {
                    HorizontalDivider(color = Color(0xFF1E293B))

                    // Simulate Dead Zone toggle switch (Simulator Mode only)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = dict.get("SYNC_SIMULATE_DEAD_ZONE"),
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = dict.get("SYNC_SIMULATE_DEAD_ZONE_SUB"),
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = simulateDeadZone,
                            onCheckedChange = onToggleSimulateDeadZone,
                            modifier = Modifier.scale(0.82f),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFFF59E0B),
                                uncheckedThumbColor = Color(0xFFE2E8F0),
                                uncheckedTrackColor = Color(0xFF334155)
                            )
                        )
                    }
                }
            }
        }
    }
}
