package com.emeres.mobilecad.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.emeres.mobilecad.i18n.LocalCadDictionary
import com.emeres.mobilecad.model.ChatThread
import com.emeres.mobilecad.model.ResourceStatus
import com.emeres.mobilecad.model.UnitResource
import com.emeres.mobilecad.theme.LocalCadPalette
import com.emeres.mobilecad.ui.ChatCopyIcon
import com.emeres.mobilecad.ui.ChatMuteBellIcon
import com.emeres.mobilecad.ui.ChatPinIcon
import com.emeres.mobilecad.ui.ChatTrashIcon
import com.emeres.mobilecad.ui.UnitRoleAvatar
import com.emeres.mobilecad.ui.findUnitStatus

private enum class NewChatMode { DIRECT, GROUP, BOLO }

private data class ResponderDirectoryEntry(
    val id: String,
    val displayName: String,
    val roleLabel: String
)

private val defaultResponderDirectory = listOf(
    ResponderDirectoryEntry("CTI1", "CTI1 Dispatcher (JS)", "Central Dispatch • CADL1"),
    ResponderDirectoryEntry("AMB2", "AMB2 [Agent2]", "Urgences-santé • MTL-NORD"),
    ResponderDirectoryEntry("POL1", "POL1 [Patrol 12]", "SPVM Patrol • District 21"),
    ResponderDirectoryEntry("ENG2", "ENG2 [Fire Engine 2]", "SIM Fire • Caserne 21"),
    ResponderDirectoryEntry("CHEF1", "CHEF1 [Command]", "SIM Command • Staging"),
    ResponderDirectoryEntry("AMB7", "AMB7 [Station 21]", "Urgences-santé • Caserne 21")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NewConversationSheetContent(
    units: List<UnitResource>,
    onStartDirect: (id: String, title: String) -> Unit,
    onCreateGroup: (groupName: String, members: List<String>) -> Unit,
    onCreateBolo: (title: String, category: String, body: String) -> Unit
) {
    val palette = LocalCadPalette.current
    val dict = LocalCadDictionary.current
    var mode by remember { mutableStateOf(NewChatMode.DIRECT) }
    var filterQuery by remember { mutableStateOf("") }
    var groupName by remember { mutableStateOf("") }
    var selectedMembers by remember { mutableStateOf(setOf("CTI1", "AMB2")) }
    var boloTitle by remember { mutableStateOf("") }
    var boloCategoryKey by remember { mutableStateOf("CHAT_BOLO_CAT_VEHICLE") }
    var boloBody by remember { mutableStateOf("") }

    val directory = remember(units) {
        val merged = LinkedHashMap<String, ResponderDirectoryEntry>()
        defaultResponderDirectory.forEach { merged[it.id] = it }
        units.forEach { u ->
            if (!merged.containsKey(u.unitId)) {
                val lead = u.agents.firstOrNull()?.let { " [$it]" } ?: ""
                merged[u.unitId] = ResponderDirectoryEntry(
                    id = u.unitId,
                    displayName = "${u.unitId}$lead",
                    roleLabel = "${u.agency} • ${u.dispatchGroup}"
                )
            }
        }
        merged.values.toList()
    }

    val filteredDirectory = remember(directory, filterQuery) {
        if (filterQuery.isBlank()) directory
        else directory.filter {
            it.displayName.contains(filterQuery, ignoreCase = true) ||
                it.roleLabel.contains(filterQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = dict.get("CHAT_NEW_CONVERSATION"),
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                Triple(NewChatMode.DIRECT, dict.get("CHAT_MODE_DIRECT"), palette.primaryAccent),
                Triple(NewChatMode.GROUP, dict.get("CHAT_MODE_GROUP"), palette.assignOrange),
                Triple(NewChatMode.BOLO, dict.get("CHAT_MODE_BOLO"), Color(0xFFF59E0B))
            ).forEach { (m, label, accent) ->
                val active = mode == m
                Surface(
                    color = if (active) accent else palette.background,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (active) accent else palette.surfaceBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { mode = m }
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = when {
                                active && m == NewChatMode.BOLO -> Color(0xFF1A1A1A)
                                active -> Color.White
                                else -> palette.textSecondary
                            },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        when (mode) {
            NewChatMode.DIRECT -> {
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = { Text(dict.get("CHAT_FILTER_UNITS_HINT"), fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredDirectory.forEach { entry ->
                        Surface(
                            color = palette.background,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.surfaceBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onStartDirect(entry.id, entry.displayName) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UnitRoleAvatar(
                                    id = entry.id,
                                    title = entry.displayName,
                                    isGroup = false,
                                    online = true,
                                    status = findUnitStatus(entry.id, entry.displayName, units),
                                    size = 38.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.displayName,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = entry.roleLabel,
                                        color = palette.textSecondary,
                                        fontSize = 11.sp
                                    )
                                }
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

            NewChatMode.GROUP -> {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text(dict.get("CHAT_GROUP_NAME_LABEL"), fontSize = 12.sp) },
                    placeholder = { Text(dict.get("CHAT_GROUP_NAME_HINT"), fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = dict.get("CHAT_SELECT_UNITS_COUNT", selectedMembers.size),
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    directory.forEach { entry ->
                        val chosen = entry.id in selectedMembers
                        FilterChip(
                            selected = chosen,
                            onClick = {
                                selectedMembers = if (chosen) selectedMembers - entry.id else selectedMembers + entry.id
                            },
                            leadingIcon = if (chosen) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp)) }
                            } else null,
                            label = { Text(entry.id, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }

                Button(
                    onClick = {
                        val cleanName = groupName.trim().ifEmpty { "TAC Ops Group" }
                        onCreateGroup(cleanName, selectedMembers.toList())
                    },
                    enabled = selectedMembers.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.assignOrange),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(dict.get("CHAT_BTN_CREATE_GROUP"), color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            NewChatMode.BOLO -> {
                val categoryKeys = listOf("CHAT_BOLO_CAT_VEHICLE", "CHAT_BOLO_CAT_ROAD", "CHAT_BOLO_CAT_SAFETY")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categoryKeys, key = { it }) { catKey ->
                        val chosen = boloCategoryKey == catKey
                        FilterChip(
                            selected = chosen,
                            onClick = { boloCategoryKey = catKey },
                            label = { Text(dict.get(catKey), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
                        )
                    }
                }
                OutlinedTextField(
                    value = boloTitle,
                    onValueChange = { boloTitle = it },
                    label = { Text(dict.get("CHAT_BOLO_TITLE_LABEL"), fontSize = 12.sp) },
                    placeholder = { Text(dict.get("CHAT_BOLO_TITLE_HINT"), fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = boloBody,
                    onValueChange = { boloBody = it },
                    label = { Text(dict.get("CHAT_BOLO_DETAILS_LABEL"), fontSize = 12.sp) },
                    placeholder = { Text(dict.get("CHAT_BOLO_DETAILS_HINT"), fontSize = 13.sp) },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val localizedCat = dict.get(boloCategoryKey)
                        onCreateBolo(
                            boloTitle.trim().ifEmpty { "Dispatch Bulletin" },
                            localizedCat,
                            boloBody.trim().ifEmpty { "Operational notice issued by supervisor." }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(dict.get("CHAT_BTN_BROADCAST_BOLO"), color = Color(0xFF1A1A1A), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun ThreadPreviewContextDialog(
    thread: ChatThread,
    unitStatus: ResourceStatus?,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleRead: () -> Unit,
    onCopyDispatchInfo: () -> Unit,
    onToggleMute: () -> Unit,
    onShareCadLocation: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val palette = LocalCadPalette.current
    val recentMessages = thread.messages.takeLast(3)
    val lastTimestamp = thread.messages.lastOrNull()?.timestamp ?: "Active"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.74f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 20.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    shadowElevation = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UnitRoleAvatar(
                                id = thread.id,
                                title = thread.title,
                                isGroup = thread.isGroup,
                                isBolo = thread.isBolo,
                                isAcknowledged = thread.isAcknowledged,
                                online = thread.online,
                                status = unitStatus,
                                size = 40.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = thread.title,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                val previewDict = LocalCadDictionary.current
                                Text(
                                    text = buildString {
                                        append(
                                            when {
                                                thread.isBolo -> thread.boloCategory ?: previewDict.get("CHAT_FILTER_BOLOS")
                                                thread.isGroup -> previewDict.get("CHAT_FILTER_GROUPS")
                                                thread.online -> previewDict.get("CHAT_STATUS_ONLINE")
                                                else -> previewDict.get("CHAT_STATUS_OFFLINE")
                                            }
                                        )
                                        if (thread.isPinned) append(" • Pinned")
                                        if (thread.isMuted) append(" • Muted")
                                    },
                                    color = palette.textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            Text(
                                text = lastTimestamp,
                                color = palette.primaryAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = palette.surfaceBorder)
                        Spacer(Modifier.height(12.dp))

                        if (recentMessages.isEmpty()) {
                            Text(
                                text = "No messages in this conversation yet.",
                                color = palette.textSecondary,
                                fontSize = 13.sp
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                recentMessages.forEach { msg ->
                                    Surface(
                                        color = when {
                                            msg.isUrgent -> Color(0xFFEF4444).copy(alpha = 0.16f)
                                            msg.isFromMe -> palette.primaryAccent.copy(alpha = 0.2f)
                                            else -> palette.background
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            when {
                                                msg.isUrgent -> Color(0xFFEF4444)
                                                msg.isFromMe -> palette.primaryAccent.copy(alpha = 0.4f)
                                                else -> palette.surfaceBorder
                                            }
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (msg.isUrgent) "URGENT • ${msg.sender}" else msg.sender,
                                                    color = if (msg.isUrgent) Color(0xFFFCA5A5) else if (msg.isFromMe) palette.primaryAccent else palette.textPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                )
                                                Text(
                                                    text = msg.timestamp,
                                                    color = palette.textSecondary,
                                                    fontSize = 10.sp
                                                )
                                            }
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = msg.body,
                                                color = palette.textPrimary,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Dark-Glass Contextual Action Menu
                Surface(
                    color = palette.surface.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        ContextMenuActionRow(
                            label = if (thread.isPinned) "Unpin" else "Pin to Top",
                            icon = ChatPinIcon,
                            tint = Color(0xFF22C55E),
                            onClick = onTogglePin
                        )
                        HorizontalDivider(color = palette.surfaceBorder.copy(alpha = 0.6f))
                        ContextMenuActionRow(
                            label = if (thread.unreadCount > 0) "Mark as Read" else "Mark as Unread",
                            icon = Icons.AutoMirrored.Rounded.Chat,
                            tint = Color(0xFF2563EB),
                            onClick = onToggleRead
                        )
                        HorizontalDivider(color = palette.surfaceBorder.copy(alpha = 0.6f))
                        ContextMenuActionRow(
                            label = "Copy Dispatch Info",
                            icon = ChatCopyIcon,
                            tint = palette.textPrimary,
                            onClick = onCopyDispatchInfo
                        )
                        HorizontalDivider(color = palette.surfaceBorder.copy(alpha = 0.6f))
                        ContextMenuActionRow(
                            label = if (thread.isMuted) "Unmute Alerts" else "Mute Alerts",
                            icon = ChatMuteBellIcon,
                            tint = Color(0xFFF59E0B),
                            onClick = onToggleMute
                        )
                        if (!thread.isBolo) {
                            HorizontalDivider(color = palette.surfaceBorder.copy(alpha = 0.6f))
                            ContextMenuActionRow(
                                label = "Share CAD Location",
                                icon = Icons.Rounded.MyLocation,
                                tint = Color(0xFF3B82F6),
                                onClick = onShareCadLocation
                            )
                        }
                        HorizontalDivider(color = palette.surfaceBorder.copy(alpha = 0.6f))
                        ContextMenuActionRow(
                            label = if (thread.isGroup) "Leave Thread" else "Delete Thread",
                            icon = ChatTrashIcon,
                            tint = Color(0xFFEF4444),
                            textColor = Color(0xFFEF4444),
                            onClick = onRequestDelete
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextMenuActionRow(
    label: String,
    icon: ImageVector,
    tint: Color,
    textColor: Color = LocalCadPalette.current.textPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun DeleteOrLeaveThreadDialog(
    deleteTarget: ChatThread,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val palette = LocalCadPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = {
            Text(
                text = if (deleteTarget.isGroup) "Leave Group?" else "Delete Thread?",
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = if (deleteTarget.isGroup) {
                    "Leave \"${deleteTarget.title}\" and remove it from your active list?"
                } else {
                    "Delete conversation with \"${deleteTarget.title}\"?"
                },
                color = palette.textSecondary,
                fontSize = 14.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
            ) {
                Text(if (deleteTarget.isGroup) "Leave" else "Delete", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textSecondary)
            }
        }
    )
}
