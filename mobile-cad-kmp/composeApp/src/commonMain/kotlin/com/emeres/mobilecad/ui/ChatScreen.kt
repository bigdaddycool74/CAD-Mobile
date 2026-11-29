package com.emeres.mobilecad.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.model.ChatMessage
import com.emeres.mobilecad.model.ChatThread
import com.emeres.mobilecad.model.ResourceStatus
import com.emeres.mobilecad.model.UnitResource
import com.emeres.mobilecad.platform.PlatformChatAudio
import com.emeres.mobilecad.theme.LocalCadPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class ChatFilter { ALL, UNREAD, GROUPS }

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

private data class UnitRoleStyle(
    val accent: Color,
    val icon: ImageVector
)

private fun resolveUnitRoleStyle(id: String, title: String, isGroup: Boolean): UnitRoleStyle {
    if (isGroup) return UnitRoleStyle(Color(0xFF6366F1), Icons.Rounded.Groups)
    val key = "${id.uppercase()} ${title.uppercase()}"
    return when {
        key.startsWith("AMB") || " AMB" in key -> UnitRoleStyle(Color(0xFFEF4444), Icons.Rounded.Favorite)
        key.startsWith("POL") || key.startsWith("CAR") || " POL" in key -> UnitRoleStyle(Color(0xFF2563EB), Icons.Rounded.Shield)
        key.startsWith("ENG") || key.startsWith("LAD") || key.startsWith("CHEF") || " ENG" in key || " CHEF" in key ->
            UnitRoleStyle(Color(0xFFF97316), Icons.Rounded.LocalFireDepartment)
        key.startsWith("CTI") || key.startsWith("DISP") || "DISPATCH" in key ->
            UnitRoleStyle(Color(0xFF06B6D4), ChatHeadsetIcon)
        else -> UnitRoleStyle(Color(0xFF6366F1), Icons.Rounded.Groups)
    }
}

private fun resolveStatusColor(status: ResourceStatus?, online: Boolean): Color {
    if (!online) return Color(0xFF64748B)
    return when (status) {
        ResourceStatus.AVAILABLE -> Color(0xFF22C55E)
        ResourceStatus.DISPATCHED, ResourceStatus.EN_ROUTE, ResourceStatus.TRANSPORTING -> Color(0xFF3B82F6)
        ResourceStatus.ON_SCENE, ResourceStatus.AT_HOSPITAL -> Color(0xFFF59E0B)
        ResourceStatus.OUT_OF_SERVICE -> Color(0xFF64748B)
        null -> Color(0xFF22C55E)
    }
}

private fun findUnitStatus(id: String, title: String, units: List<UnitResource>): ResourceStatus? {
    val cleanId = id.trim().uppercase()
    return units.firstOrNull {
        it.unitId.equals(cleanId, ignoreCase = true) ||
            title.uppercase().startsWith(it.unitId.uppercase())
    }?.status
}

@Composable
private fun UnitRoleAvatar(
    id: String,
    title: String,
    isGroup: Boolean,
    online: Boolean,
    status: ResourceStatus?,
    size: Dp = 46.dp
) {
    val palette = LocalCadPalette.current
    val roleStyle = remember(id, title, isGroup) { resolveUnitRoleStyle(id, title, isGroup) }
    val statusColor = remember(status, online) { resolveStatusColor(status, online) }
    val badgeSize = size - 2.dp
    val dotSize = if (size >= 44.dp) 13.dp else 11.dp

    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(badgeSize)
                .clip(CircleShape)
                .background(roleStyle.accent.copy(alpha = 0.20f))
                .border(1.5.dp, statusColor.copy(alpha = 0.72f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = roleStyle.icon,
                contentDescription = title,
                tint = roleStyle.accent,
                modifier = Modifier.size(badgeSize * 0.48f)
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(dotSize)
                .clip(CircleShape)
                .background(palette.surface)
                .padding(2.dp)
                .clip(CircleShape)
                .background(statusColor)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    strings: CadStrings,
    threads: List<ChatThread>,
    units: List<UnitResource>,
    selectedThreadId: String?,
    onSelectThread: (String?) -> Unit,
    onSend: (String, Boolean) -> Unit,
    onSendAudioNote: (filePath: String, durationSeconds: Int, isUrgent: Boolean) -> Unit,
    onBuildLiveEta: () -> String,
    onTogglePin: (String) -> Unit,
    onToggleRead: (String) -> Unit,
    onToggleMute: (String) -> Unit,
    onDeleteThread: (String) -> Unit,
    onCreateThread: (title: String, isGroup: Boolean, idHint: String?) -> Unit,
    onShareCadLocation: (String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val activeThread = threads.firstOrNull { it.id == selectedThreadId }
    if (activeThread == null) {
        ChatConversationListView(
            strings = strings,
            threads = threads,
            units = units,
            onOpenThread = { onSelectThread(it) },
            onTogglePin = onTogglePin,
            onToggleRead = onToggleRead,
            onToggleMute = onToggleMute,
            onDeleteThread = onDeleteThread,
            onCreateThread = onCreateThread,
            onShareCadLocation = onShareCadLocation,
            onShowToast = onShowToast
        )
    } else {
        ChatThreadDetailView(
            strings = strings,
            thread = activeThread,
            unitStatus = findUnitStatus(activeThread.id, activeThread.title, units),
            onBack = { onSelectThread(null) },
            onSend = onSend,
            onSendAudioNote = onSendAudioNote,
            onBuildLiveEta = onBuildLiveEta,
            onShowToast = onShowToast
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatConversationListView(
    strings: CadStrings,
    threads: List<ChatThread>,
    units: List<UnitResource>,
    onOpenThread: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleRead: (String) -> Unit,
    onToggleMute: (String) -> Unit,
    onDeleteThread: (String) -> Unit,
    onCreateThread: (title: String, isGroup: Boolean, idHint: String?) -> Unit,
    onShareCadLocation: (String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val palette = LocalCadPalette.current
    val clipboardManager = LocalClipboardManager.current
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(ChatFilter.ALL) }
    var openSwipeThreadId by remember { mutableStateOf<String?>(null) }
    var showNewChatSheet by remember { mutableStateOf(false) }
    var previewThreadId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteThread by remember { mutableStateOf<ChatThread?>(null) }

    val filtered = remember(threads, search, filter) {
        threads
            .filter { t ->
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
            .sortedByDescending { it.isPinned }
    }

    val previewThread = previewThreadId?.let { id -> threads.firstOrNull { it.id == id } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Search Bar + Inline Circular Compose Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = palette.surface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, palette.surfaceBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (search.isEmpty()) {
                            Text(
                                text = "Search responders or groups...",
                                color = palette.textSecondary,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = search,
                            onValueChange = { search = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = palette.textPrimary,
                                fontSize = 14.sp
                            ),
                            cursorBrush = SolidColor(palette.primaryAccent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    if (search.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = palette.textSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .clickable { search = "" }
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Voice search",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Inline Dark-Glass Circular New Chat / Compose Button
            Surface(
                color = palette.surface.copy(alpha = 0.92f),
                shape = CircleShape,
                border = BorderStroke(1.dp, palette.surfaceBorder),
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .clickable {
                        openSwipeThreadId = null
                        showNewChatSheet = true
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = ChatComposeIcon,
                        contentDescription = "New conversation",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        // Filter Chips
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

        // Conversation List with Bidirectional Swipe + Long-Press Preview
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { thread ->
                SwipeableChatThreadRow(
                    thread = thread,
                    unitStatus = findUnitStatus(thread.id, thread.title, units),
                    isExternallyClosed = openSwipeThreadId != thread.id,
                    onSwipeOpen = { openSwipeThreadId = thread.id },
                    onSwipeClose = {
                        if (openSwipeThreadId == thread.id) openSwipeThreadId = null
                    },
                    onOpen = {
                        openSwipeThreadId = null
                        onOpenThread(thread.id)
                    },
                    onLongPress = {
                        openSwipeThreadId = null
                        previewThreadId = thread.id
                    },
                    onTogglePin = {
                        openSwipeThreadId = null
                        onTogglePin(thread.id)
                    },
                    onToggleRead = {
                        openSwipeThreadId = null
                        onToggleRead(thread.id)
                    },
                    onToggleMute = {
                        openSwipeThreadId = null
                        onToggleMute(thread.id)
                    },
                    onRequestDelete = {
                        openSwipeThreadId = null
                        pendingDeleteThread = thread
                    }
                )
            }
        }
    }

    // New Conversation Modal Bottom Sheet
    if (showNewChatSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNewChatSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.surface
        ) {
            NewConversationSheetContent(
                units = units,
                onStartDirect = { id, title ->
                    showNewChatSheet = false
                    onCreateThread(title, false, id)
                },
                onCreateGroup = { groupName, members ->
                    showNewChatSheet = false
                    val suffix = if (members.isNotEmpty()) " (${members.size})" else ""
                    onCreateThread("$groupName$suffix", true, null)
                }
            )
        }
    }

    // Press-and-Hold Thread Preview & Contextual Menu Overlay
    if (previewThread != null) {
        ThreadPreviewContextDialog(
            thread = previewThread,
            unitStatus = findUnitStatus(previewThread.id, previewThread.title, units),
            onDismiss = { previewThreadId = null },
            onTogglePin = {
                previewThreadId = null
                onTogglePin(previewThread.id)
            },
            onToggleRead = {
                previewThreadId = null
                onToggleRead(previewThread.id)
            },
            onCopyDispatchInfo = {
                val latest = previewThread.messages.lastOrNull()
                val copyText = if (latest != null) {
                    "${previewThread.title} [${latest.timestamp}] ${latest.sender}: ${latest.body}"
                } else {
                    previewThread.title
                }
                clipboardManager.setText(AnnotatedString(copyText))
                previewThreadId = null
                onShowToast("Copied dispatch info to clipboard")
            },
            onToggleMute = {
                previewThreadId = null
                onToggleMute(previewThread.id)
            },
            onShareCadLocation = {
                previewThreadId = null
                onShareCadLocation(previewThread.id)
            },
            onRequestDelete = {
                previewThreadId = null
                pendingDeleteThread = previewThread
            }
        )
    }

    // Delete / Leave Confirmation Dialog
    val deleteTarget = pendingDeleteThread
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteThread = null },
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
                    onClick = {
                        pendingDeleteThread = null
                        onDeleteThread(deleteTarget.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    Text(if (deleteTarget.isGroup) "Leave" else "Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteThread = null }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SwipeableChatThreadRow(
    thread: ChatThread,
    unitStatus: ResourceStatus?,
    isExternallyClosed: Boolean,
    onSwipeOpen: () -> Unit,
    onSwipeClose: () -> Unit,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleRead: () -> Unit,
    onToggleMute: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val palette = LocalCadPalette.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val maxRevealPx = with(density) { 132.dp.toPx() }
    val snapThresholdPx = with(density) { 54.dp.toPx() }
    val offsetX = remember(thread.id) { Animatable(0f) }

    LaunchedEffect(isExternallyClosed) {
        if (isExternallyClosed && abs(offsetX.value) > 0.5f) {
            offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
        }
    }

    val lastMsg = thread.messages.lastOrNull()
    val leftProgress = (offsetX.value / maxRevealPx).coerceIn(0f, 1f)
    val rightProgress = (-offsetX.value / maxRevealPx).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
    ) {
        // Left-side actions (revealed when swiping Left -> Right)
        if (offsetX.value > 2f) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .background(palette.background)
                    .padding(start = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SwipeCircleAction(
                    icon = ChatPinIcon,
                    label = if (thread.isPinned) "Unpin" else "Pin",
                    containerColor = Color(0xFF22C55E),
                    progress = leftProgress,
                    onClick = {
                        scope.launch { offsetX.animateTo(0f) }
                        onTogglePin()
                    }
                )
                SwipeCircleAction(
                    icon = Icons.AutoMirrored.Rounded.Chat,
                    label = if (thread.unreadCount > 0) "Read" else "Unread",
                    containerColor = Color(0xFF0EA5E9),
                    progress = leftProgress,
                    onClick = {
                        scope.launch { offsetX.animateTo(0f) }
                        onToggleRead()
                    }
                )
            }
        }

        // Right-side actions (revealed when swiping Right -> Left)
        if (offsetX.value < -2f) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .background(palette.background)
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
            ) {
                SwipeCircleAction(
                    icon = ChatMuteBellIcon,
                    label = if (thread.isMuted) "Unmute" else "Mute",
                    containerColor = Color(0xFFF59E0B),
                    progress = rightProgress,
                    onClick = {
                        scope.launch { offsetX.animateTo(0f) }
                        onToggleMute()
                    }
                )
                SwipeCircleAction(
                    icon = ChatTrashIcon,
                    label = if (thread.isGroup) "Leave" else "Delete",
                    containerColor = Color(0xFFEF4444),
                    progress = rightProgress,
                    onClick = {
                        scope.launch { offsetX.animateTo(0f) }
                        onRequestDelete()
                    }
                )
            }
        }

        // Foreground Thread Card
        val cardBorderColor = when {
            thread.hasUnreadUrgent -> Color(0xFFEF4444).copy(alpha = 0.72f)
            thread.isPinned -> Color(0xFF22C55E).copy(alpha = 0.48f)
            else -> palette.surfaceBorder
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = palette.surface),
            border = BorderStroke(1.dp, cardBorderColor),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = offsetX.value }
                .pointerInput(thread.id) {
                    detectHorizontalDragGestures(
                        onDragStart = { onSwipeOpen() },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val target = (offsetX.value + dragAmount).coerceIn(-maxRevealPx, maxRevealPx)
                            scope.launch { offsetX.snapTo(target) }
                        },
                        onDragEnd = {
                            scope.launch {
                                val current = offsetX.value
                                when {
                                    current > snapThresholdPx -> {
                                        onSwipeOpen()
                                        offsetX.animateTo(maxRevealPx, spring(stiffness = Spring.StiffnessMediumLow))
                                    }
                                    current < -snapThresholdPx -> {
                                        onSwipeOpen()
                                        offsetX.animateTo(-maxRevealPx, spring(stiffness = Spring.StiffnessMediumLow))
                                    }
                                    else -> {
                                        onSwipeClose()
                                        offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                    }
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                onSwipeClose()
                                offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                            }
                        }
                    )
                }
                .combinedClickable(
                    onClick = {
                        if (abs(offsetX.value) > 8f) {
                            scope.launch {
                                onSwipeClose()
                                offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                            }
                        } else {
                            onOpen()
                        }
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (abs(offsetX.value) > 4f) {
                            scope.launch { offsetX.animateTo(0f) }
                        }
                        onLongPress()
                    }
                )
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Unit Role Badge Avatar with Live CAD Status Ring & Dot
                UnitRoleAvatar(
                    id = thread.id,
                    title = thread.title,
                    isGroup = thread.isGroup,
                    online = thread.online,
                    status = unitStatus,
                    size = 46.dp
                )

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = thread.title,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (thread.hasUnreadUrgent) {
                                Surface(
                                    color = Color(0xFFEF4444).copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, Color(0xFFEF4444))
                                ) {
                                    Text(
                                        text = "! URGENT",
                                        color = Color(0xFFFCA5A5),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            if (thread.isPinned) {
                                Icon(
                                    imageVector = ChatPinIcon,
                                    contentDescription = "Pinned",
                                    tint = Color(0xFF22C55E),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            if (thread.isMuted) {
                                Icon(
                                    imageVector = ChatMuteBellIcon,
                                    contentDescription = "Muted",
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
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
                            color = if (thread.hasUnreadUrgent) palette.textPrimary else palette.textSecondary,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (thread.unreadCount > 0) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(21.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            thread.hasUnreadUrgent -> Color(0xFFEF4444)
                                            thread.isMuted -> palette.textSecondary.copy(alpha = 0.5f)
                                            else -> palette.primaryAccent
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${thread.unreadCount}",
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

@Composable
private fun SwipeCircleAction(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    progress: Float,
    onClick: () -> Unit
) {
    val scale = 0.55f + (0.45f * progress.coerceIn(0f, 1f))
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = progress.coerceIn(0.25f, 1f)
            }
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(containerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = containerColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewConversationSheetContent(
    units: List<UnitResource>,
    onStartDirect: (id: String, title: String) -> Unit,
    onCreateGroup: (groupName: String, members: List<String>) -> Unit
) {
    val palette = LocalCadPalette.current
    var isGroupMode by remember { mutableStateOf(false) }
    var filterQuery by remember { mutableStateOf("") }
    var groupName by remember { mutableStateOf("") }
    var selectedMembers by remember { mutableStateOf(setOf("CTI1", "AMB2")) }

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
            text = "New Conversation",
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = if (!isGroupMode) palette.primaryAccent else palette.background,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (!isGroupMode) palette.primaryAccent else palette.surfaceBorder),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { isGroupMode = false }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                        contentDescription = null,
                        tint = if (!isGroupMode) Color.White else palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Direct Chat",
                        color = if (!isGroupMode) Color.White else palette.textSecondary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }

            Surface(
                color = if (isGroupMode) palette.assignOrange else palette.background,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (isGroupMode) palette.assignOrange else palette.surfaceBorder),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { isGroupMode = true }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = if (isGroupMode) Color.White else palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Tactical Group",
                        color = if (isGroupMode) Color.White else palette.textSecondary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        if (!isGroupMode) {
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = { Text("Filter units (CTI1, AMB2, POL1, ENG2...)", fontSize = 13.sp) },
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
        } else {
            OutlinedTextField(
                value = groupName,
                onValueChange = { groupName = it },
                label = { Text("Group Name", fontSize = 12.sp) },
                placeholder = { Text("e.g. TAC-111 Staging Group", fontSize = 13.sp) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Select Units (${selectedMembers.size} selected)",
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
                Text("Create Tactical Group", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ThreadPreviewContextDialog(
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
                                Text(
                                    text = buildString {
                                        append(if (thread.isGroup) "Tactical Group" else if (thread.online) "Online • XMPP" else "Offline")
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
                            tint = Color(0xFF0EA5E9),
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
                        HorizontalDivider(color = palette.surfaceBorder.copy(alpha = 0.6f))
                        ContextMenuActionRow(
                            label = "Share CAD Location",
                            icon = Icons.Rounded.MyLocation,
                            tint = Color(0xFF38BDF8),
                            onClick = onShareCadLocation
                        )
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

private data class TacticalQuickReply(
    val label: String,
    val message: String,
    val isUrgent: Boolean = false,
    val isLiveEta: Boolean = false
)

private val tacticalQuickReplies = listOf(
    TacticalQuickReply("En Route", "En route to scene."),
    TacticalQuickReply("On Scene", "On scene, establishing size-up."),
    TacticalQuickReply("Copy", "Copy, acknowledged."),
    TacticalQuickReply("Staging", "At staging area, standing by."),
    TacticalQuickReply("Need PD Backup", "Requesting immediate PD backup at scene.", isUrgent = true),
    TacticalQuickReply("Send Live ETA", "", isLiveEta = true)
)

@Composable
private fun ChatThreadDetailView(
    strings: CadStrings,
    thread: ChatThread,
    unitStatus: ResourceStatus?,
    onBack: () -> Unit,
    onSend: (String, Boolean) -> Unit,
    onSendAudioNote: (filePath: String, durationSeconds: Int, isUrgent: Boolean) -> Unit,
    onBuildLiveEta: () -> String,
    onShowToast: (String) -> Unit
) {
    val palette = LocalCadPalette.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var draft by remember(thread.id) { mutableStateOf("") }
    var isUrgent by remember(thread.id) { mutableStateOf(false) }
    var isDictating by remember(thread.id) { mutableStateOf(false) }
    var isRecordingAudio by remember(thread.id) { mutableStateOf(false) }
    var recordingSeconds by remember(thread.id) { mutableIntStateOf(0) }
    var recordingCancelled by remember(thread.id) { mutableStateOf(false) }
    var playingMessageId by remember(thread.id) { mutableStateOf<String?>(null) }

    val dragOffsetX = remember(thread.id) { Animatable(0f) }
    var lastDragDelta by remember(thread.id) { mutableFloatStateOf(0f) }
    val cancelSlidePx = with(density) { 88.dp.toPx() }

    // Live recording timer
    LaunchedEffect(isRecordingAudio) {
        if (isRecordingAudio) {
            recordingSeconds = 0
            while (isRecordingAudio) {
                delay(1000L)
                recordingSeconds += 1
            }
        }
    }

    DisposableEffect(thread.id) {
        onDispose {
            PlatformChatAudio.stopDictation()
            PlatformChatAudio.stopAudioPlayback()
            if (isRecordingAudio) {
                PlatformChatAudio.stopAudioRecording(cancel = true)
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenWidthPx = with(LocalDensity.current) { maxWidth.toPx().coerceAtLeast(1f) }
        val swipeProgress = (dragOffsetX.value / screenWidthPx).coerceIn(0f, 1f)

        if (dragOffsetX.value > 0.5f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f * (1f - swipeProgress)))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = dragOffsetX.value }
                .background(palette.background)
                .pointerInput(thread.id, screenWidthPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { lastDragDelta = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            if (isRecordingAudio) return@detectHorizontalDragGestures
                            val next = (dragOffsetX.value + dragAmount).coerceIn(0f, screenWidthPx)
                            if (dragOffsetX.value > 0f || dragAmount > 0f) {
                                change.consume()
                                lastDragDelta = dragAmount
                                scope.launch { dragOffsetX.snapTo(next) }
                            }
                        },
                        onDragEnd = {
                            if (isRecordingAudio) return@detectHorizontalDragGestures
                            scope.launch {
                                val shouldGoBack = dragOffsetX.value > screenWidthPx * 0.25f ||
                                    (dragOffsetX.value > screenWidthPx * 0.10f && lastDragDelta > 24f)
                                if (shouldGoBack) {
                                    dragOffsetX.animateTo(screenWidthPx, tween(durationMillis = 160))
                                    onBack()
                                } else {
                                    dragOffsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                dragOffsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                            }
                        }
                    )
                }
        ) {
            // Thread Header with Unit Role & Live Status Avatar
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
                    Spacer(Modifier.width(4.dp))
                    UnitRoleAvatar(
                        id = thread.id,
                        title = thread.title,
                        isGroup = thread.isGroup,
                        online = thread.online,
                        status = unitStatus,
                        size = 38.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = thread.title,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (thread.isMuted) {
                                Icon(
                                    imageVector = ChatMuteBellIcon,
                                    contentDescription = "Muted",
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        val statusText = when {
                            thread.isGroup -> "Tactical Group • XMPP"
                            unitStatus != null -> "${unitStatus.label(false)} • XMPP"
                            thread.online -> "Online • XMPP"
                            else -> "Offline"
                        }
                        Text(
                            text = statusText,
                            color = palette.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Messages List (with Urgent Alert Styling & Playable Audio Notes)
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(thread.messages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        msg = msg,
                        isPlaying = playingMessageId == msg.id,
                        onTogglePlay = {
                            val path = msg.audioFilePath ?: return@ChatMessageBubble
                            if (playingMessageId == msg.id) {
                                PlatformChatAudio.stopAudioPlayback()
                                playingMessageId = null
                            } else {
                                playingMessageId = msg.id
                                PlatformChatAudio.playAudioNote(path) {
                                    if (playingMessageId == msg.id) playingMessageId = null
                                }
                            }
                        }
                    )
                }
            }

            // Live Dictation Indicator Banner
            if (isDictating) {
                Surface(
                    color = Color(0xFF0EA5E9).copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color(0xFF0EA5E9).copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF38BDF8))
                            )
                            Text(
                                text = "Listening (Dictation)... tap mic to stop",
                                color = Color(0xFF7DD3FC),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Stop",
                            color = Color(0xFF38BDF8),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                PlatformChatAudio.stopDictation()
                                isDictating = false
                            }
                        )
                    }
                }
            }

            // One-Tap Tactical Quick-Reply Chips
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.background)
                    .padding(vertical = 6.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tacticalQuickReplies, key = { it.label }) { chip ->
                    val chipBorder = when {
                        chip.isUrgent -> Color(0xFFEF4444).copy(alpha = 0.7f)
                        chip.isLiveEta -> Color(0xFF38BDF8).copy(alpha = 0.7f)
                        else -> palette.surfaceBorder
                    }
                    val chipText = when {
                        chip.isUrgent -> Color(0xFFFCA5A5)
                        chip.isLiveEta -> Color(0xFF7DD3FC)
                        else -> palette.textPrimary
                    }
                    Surface(
                        color = palette.surface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, chipBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                val body = if (chip.isLiveEta) onBuildLiveEta() else chip.message
                                onSend(body, chip.isUrgent || isUrgent)
                                if (isUrgent) isUrgent = false
                            }
                    ) {
                        Text(
                            text = chip.label,
                            color = chipText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Bottom Composer Bar (! Urgent Toggle + Input/Recording Bar + Dynamic Mic/Send Button)
            Surface(
                color = palette.surface,
                border = BorderStroke(1.dp, if (isUrgent) Color(0xFFEF4444).copy(alpha = 0.7f) else palette.surfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isRecordingAudio) {
                        // Live Push-to-Record Waveform & Timer Bar
                        Surface(
                            color = if (recordingCancelled) Color(0xFFEF4444).copy(alpha = 0.2f) else palette.background,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.75f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFEF4444))
                                    )
                                    val mins = recordingSeconds / 60
                                    val secs = (recordingSeconds % 60).toString().padStart(2, '0')
                                    Text(
                                        text = "$mins:$secs",
                                        color = Color(0xFFFCA5A5),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    // Mini live waveform bars
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val heights = listOf(8, 16, 12, 20, 10, 18, 14)
                                        heights.forEachIndexed { i, h ->
                                            val animatedH = if ((recordingSeconds + i) % 2 == 0) h else (h * 0.6f).toInt().coerceAtLeast(5)
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .height(animatedH.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(Color(0xFFEF4444))
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (recordingCancelled) "Release to cancel" else "◀ Slide to cancel",
                                    color = if (recordingCancelled) Color(0xFFEF4444) else palette.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else {
                        // ! Urgent Toggle Pill
                        Surface(
                            color = if (isUrgent) Color(0xFFEF4444) else palette.background,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isUrgent) Color(0xFFF59E0B) else palette.surfaceBorder
                            ),
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { isUrgent = !isUrgent }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "! Urgent",
                                    color = if (isUrgent) Color.White else Color(0xFFF59E0B),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        // Text Input Field
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text(strings.typeMessage, fontSize = 13.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Dynamic Right Button: Send (when text entered) vs Mic (tap=dictate, hold=audio note)
                    AnimatedContent(
                        targetState = draft.isNotBlank() && !isRecordingAudio,
                        label = "ComposerActionSwap"
                    ) { showSend ->
                        if (showSend) {
                            Surface(
                                color = if (isUrgent) Color(0xFFEF4444) else Color(0xFF0EA5E9),
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (isDictating) {
                                            PlatformChatAudio.stopDictation()
                                            isDictating = false
                                        }
                                        onSend(draft, isUrgent)
                                        draft = ""
                                        isUrgent = false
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
                        } else {
                            Surface(
                                color = when {
                                    isRecordingAudio -> Color(0xFFEF4444)
                                    isDictating -> Color(0xFF0EA5E9)
                                    else -> Color(0xFF1E293B)
                                },
                                shape = CircleShape,
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isRecordingAudio -> Color(0xFFFCA5A5)
                                        isDictating -> Color(0xFF7DD3FC)
                                        else -> palette.surfaceBorder
                                    }
                                ),
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .pointerInput(isDictating, isUrgent) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            var enteredRecord = false
                                            var totalDragX = 0f
                                            recordingCancelled = false

                                            val holdJob = scope.launch {
                                                delay(240L)
                                                enteredRecord = true
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                if (isDictating) {
                                                    PlatformChatAudio.stopDictation()
                                                    isDictating = false
                                                }
                                                val started = PlatformChatAudio.startAudioRecording { err ->
                                                    onShowToast(err)
                                                }
                                                if (started) {
                                                    isRecordingAudio = true
                                                } else {
                                                    enteredRecord = false
                                                }
                                            }

                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                if (change.changedToUpIgnoreConsumed()) {
                                                    break
                                                }
                                                if (enteredRecord) {
                                                    val dx = change.position.x - change.previousPosition.x
                                                    totalDragX += dx
                                                    recordingCancelled = totalDragX < -cancelSlidePx
                                                    change.consume()
                                                }
                                            }

                                            holdJob.cancel()

                                            if (enteredRecord && isRecordingAudio) {
                                                val cancelled = recordingCancelled
                                                isRecordingAudio = false
                                                recordingCancelled = false
                                                val result = PlatformChatAudio.stopAudioRecording(cancel = cancelled)
                                                if (cancelled) {
                                                    onShowToast("Voice note cancelled")
                                                } else if (result != null) {
                                                    onSendAudioNote(result.first, result.second, isUrgent)
                                                    isUrgent = false
                                                }
                                            } else if (!enteredRecord) {
                                                // Quick tap: toggle voice-to-text dictation
                                                if (isDictating) {
                                                    PlatformChatAudio.stopDictation()
                                                    isDictating = false
                                                } else {
                                                    isDictating = true
                                                    PlatformChatAudio.startDictation(
                                                        onPartialResult = { partial ->
                                                            if (partial.isNotBlank()) draft = partial
                                                        },
                                                        onFinalResult = { finalText ->
                                                            if (finalText.isNotBlank()) draft = finalText
                                                            isDictating = false
                                                        },
                                                        onError = { err ->
                                                            isDictating = false
                                                            onShowToast(err)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Tap to dictate, hold to record voice note",
                                        tint = Color.White,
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

@Composable
private fun ChatMessageBubble(
    msg: ChatMessage,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit
) {
    val palette = LocalCadPalette.current
    val bubbleBg = when {
        msg.isUrgent && msg.isFromMe -> Color(0xFF7F1D1D)
        msg.isUrgent -> Color(0xFF2B1318)
        msg.isFromMe -> palette.primaryAccent
        else -> palette.surface
    }
    val bubbleBorder = when {
        msg.isUrgent -> BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.85f))
        msg.isFromMe -> null
        else -> BorderStroke(1.dp, palette.surfaceBorder)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (msg.isFromMe) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = bubbleBg,
            shape = RoundedCornerShape(14.dp),
            border = bubbleBorder,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                if (msg.isUrgent) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(Color(0xFFEF4444))
                    )
                }
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    if (msg.isUrgent) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            Surface(
                                color = Color(0xFFEF4444),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Warning,
                                        contentDescription = "Urgent",
                                        tint = Color.White,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "URGENT",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }

                    if (msg.audioFilePath != null) {
                        // Playable Audio Note Bubble
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.22f),
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onTogglePlay)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Stop" else "Play",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val bars = listOf(6, 14, 10, 18, 12, 16, 8, 15, 11, 7)
                                bars.forEach { h ->
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(h.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color.White.copy(alpha = if (isPlaying) 1f else 0.72f))
                                    )
                                }
                            }
                            val mins = msg.audioDurationSeconds / 60
                            val secs = (msg.audioDurationSeconds % 60).toString().padStart(2, '0')
                            Text(
                                text = "$mins:$secs",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Text(
                            text = msg.body,
                            color = if (msg.isFromMe || msg.isUrgent) Color.White else palette.textPrimary,
                            fontSize = 14.sp
                        )
                    }

                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${msg.sender} • ${msg.timestamp}",
                        color = if (msg.isFromMe || msg.isUrgent) Color.White.copy(alpha = 0.78f) else palette.textSecondary,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

// Lightweight crisp 24x24 vector icons for Chat actions (no materialIconsExtended bloat)

private val ChatHeadsetIcon: ImageVector by lazy {
    materialIcon(name = "ChatHeadset") {
        materialPath {
            moveTo(12.0f, 3.0f)
            curveTo(7.03f, 3.0f, 3.0f, 7.03f, 3.0f, 12.0f)
            verticalLineTo(19.0f)
            curveTo(3.0f, 20.1f, 3.9f, 21.0f, 5.0f, 21.0f)
            horizontalLineTo(8.0f)
            verticalLineTo(13.0f)
            horizontalLineTo(5.0f)
            verticalLineTo(12.0f)
            curveTo(5.0f, 8.13f, 8.13f, 5.0f, 12.0f, 5.0f)
            curveTo(15.87f, 5.0f, 19.0f, 8.13f, 19.0f, 12.0f)
            verticalLineTo(13.0f)
            horizontalLineTo(16.0f)
            verticalLineTo(21.0f)
            horizontalLineTo(19.0f)
            curveTo(20.1f, 21.0f, 21.0f, 20.1f, 21.0f, 19.0f)
            verticalLineTo(12.0f)
            curveTo(21.0f, 7.03f, 16.97f, 3.0f, 12.0f, 3.0f)
            close()
        }
    }
}

private val ChatComposeIcon: ImageVector by lazy {
    materialIcon(name = "ChatCompose") {
        materialPath {
            moveTo(19.0f, 19.0f)
            horizontalLineTo(5.0f)
            verticalLineTo(5.0f)
            horizontalLineTo(12.0f)
            verticalLineTo(3.0f)
            horizontalLineTo(5.0f)
            curveTo(3.89f, 3.0f, 3.0f, 3.9f, 3.0f, 5.0f)
            verticalLineTo(19.0f)
            curveTo(3.0f, 20.1f, 3.89f, 21.0f, 5.0f, 21.0f)
            horizontalLineTo(19.0f)
            curveTo(20.1f, 21.0f, 21.0f, 20.1f, 21.0f, 19.0f)
            verticalLineTo(12.0f)
            horizontalLineTo(19.0f)
            verticalLineTo(19.0f)
            close()
        }
        materialPath {
            moveTo(20.71f, 4.63f)
            lineTo(19.37f, 3.29f)
            curveTo(18.98f, 2.9f, 18.35f, 2.9f, 17.96f, 3.29f)
            lineTo(10.0f, 11.25f)
            verticalLineTo(14.0f)
            horizontalLineTo(12.75f)
            lineTo(20.71f, 6.04f)
            curveTo(21.1f, 5.65f, 21.1f, 5.02f, 20.71f, 4.63f)
            close()
        }
    }
}

private val ChatPinIcon: ImageVector by lazy {
    materialIcon(name = "ChatPin") {
        materialPath {
            moveTo(16.0f, 12.0f)
            verticalLineTo(4.0f)
            horizontalLineTo(17.0f)
            verticalLineTo(2.0f)
            horizontalLineTo(7.0f)
            verticalLineTo(4.0f)
            horizontalLineTo(8.0f)
            verticalLineTo(12.0f)
            lineTo(6.0f, 14.0f)
            verticalLineTo(16.0f)
            horizontalLineTo(11.2f)
            verticalLineTo(22.0f)
            horizontalLineTo(12.8f)
            verticalLineTo(16.0f)
            horizontalLineTo(18.0f)
            verticalLineTo(14.0f)
            lineTo(16.0f, 12.0f)
            close()
        }
    }
}

private val ChatMuteBellIcon: ImageVector by lazy {
    materialIcon(name = "ChatMuteBell") {
        materialPath {
            moveTo(12.0f, 22.0f)
            curveTo(13.1f, 22.0f, 14.0f, 21.1f, 14.0f, 20.0f)
            horizontalLineTo(10.0f)
            curveTo(10.0f, 21.1f, 10.9f, 22.0f, 12.0f, 22.0f)
            close()
            moveTo(18.0f, 11.0f)
            curveTo(18.0f, 7.93f, 16.36f, 5.36f, 13.5f, 4.68f)
            verticalLineTo(4.0f)
            curveTo(13.5f, 3.17f, 12.83f, 2.5f, 12.0f, 2.5f)
            curveTo(11.17f, 2.5f, 10.5f, 3.17f, 10.5f, 4.0f)
            verticalLineTo(4.68f)
            curveTo(9.87f, 4.83f, 9.29f, 5.09f, 8.77f, 5.44f)
            lineTo(18.0f, 14.67f)
            verticalLineTo(11.0f)
            close()
            moveTo(4.27f, 3.0f)
            lineTo(3.0f, 4.27f)
            lineTo(6.14f, 7.41f)
            curveTo(6.05f, 7.92f, 6.0f, 8.45f, 6.0f, 9.0f)
            verticalLineTo(16.0f)
            lineTo(4.0f, 18.0f)
            verticalLineTo(19.0f)
            horizontalLineTo(17.73f)
            lineTo(19.73f, 21.0f)
            lineTo(21.0f, 19.73f)
            lineTo(4.27f, 3.0f)
            close()
        }
    }
}

private val ChatTrashIcon: ImageVector by lazy {
    materialIcon(name = "ChatTrash") {
        materialPath {
            moveTo(6.0f, 19.0f)
            curveTo(6.0f, 20.1f, 6.9f, 21.0f, 8.0f, 21.0f)
            horizontalLineTo(16.0f)
            curveTo(17.1f, 21.0f, 18.0f, 20.1f, 18.0f, 19.0f)
            verticalLineTo(7.0f)
            horizontalLineTo(6.0f)
            verticalLineTo(19.0f)
            close()
            moveTo(19.0f, 4.0f)
            horizontalLineTo(15.5f)
            lineTo(14.5f, 3.0f)
            horizontalLineTo(9.5f)
            lineTo(8.5f, 4.0f)
            horizontalLineTo(5.0f)
            verticalLineTo(6.0f)
            horizontalLineTo(19.0f)
            verticalLineTo(4.0f)
            close()
        }
    }
}

private val ChatCopyIcon: ImageVector by lazy {
    materialIcon(name = "ChatCopy") {
        materialPath {
            moveTo(16.0f, 1.0f)
            horizontalLineTo(4.0f)
            curveTo(2.9f, 1.0f, 2.0f, 1.9f, 2.0f, 3.0f)
            verticalLineTo(17.0f)
            horizontalLineTo(4.0f)
            verticalLineTo(3.0f)
            horizontalLineTo(16.0f)
            verticalLineTo(1.0f)
            close()
            moveTo(19.0f, 5.0f)
            horizontalLineTo(8.0f)
            curveTo(6.9f, 5.0f, 6.0f, 5.9f, 6.0f, 7.0f)
            verticalLineTo(21.0f)
            curveTo(6.0f, 22.1f, 6.9f, 23.0f, 8.0f, 23.0f)
            horizontalLineTo(19.0f)
            curveTo(20.1f, 23.0f, 21.0f, 22.1f, 21.0f, 21.0f)
            verticalLineTo(7.0f)
            curveTo(21.0f, 5.9f, 20.1f, 5.0f, 19.0f, 5.0f)
            close()
            moveTo(19.0f, 21.0f)
            horizontalLineTo(8.0f)
            verticalLineTo(7.0f)
            horizontalLineTo(19.0f)
            verticalLineTo(21.0f)
            close()
        }
    }
}
