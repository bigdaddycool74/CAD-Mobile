package com.emeres.mobilecad.ui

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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.model.ChatThread
import com.emeres.mobilecad.model.UnitResource
import com.emeres.mobilecad.theme.LocalCadPalette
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    strings: CadStrings,
    threads: List<ChatThread>,
    units: List<UnitResource>,
    selectedThreadId: String?,
    onSelectThread: (String?) -> Unit,
    onSend: (String) -> Unit,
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
            onBack = { onSelectThread(null) },
            onSend = onSend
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
        // Top Search Bar + Inline Circular Compose Button (matching mockup)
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
    val initials = thread.title.split(" ")
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifEmpty { thread.id.take(2) }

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
        Card(
            colors = CardDefaults.cardColors(containerColor = palette.surface),
            border = BorderStroke(
                1.dp,
                if (thread.isPinned) Color(0xFF22C55E).copy(alpha = 0.45f) else palette.surfaceBorder
            ),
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
                // Circular avatar with online dot
                Box(modifier = Modifier.size(46.dp)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (thread.isGroup) palette.assignOrange.copy(alpha = 0.18f)
                                else palette.primaryAccent.copy(alpha = 0.18f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            color = if (thread.isGroup) palette.assignOrange else palette.primaryAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    if (thread.online) {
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
                            color = palette.textSecondary,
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
                                        if (thread.isMuted) palette.textSecondary.copy(alpha = 0.5f)
                                        else palette.primaryAccent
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

        // Mode Toggle Pills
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
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(palette.primaryAccent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = entry.id.take(2),
                                    color = palette.primaryAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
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
                // Elevated Expanded Message Preview Card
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
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = thread.title,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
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
                                        color = if (msg.isFromMe) palette.primaryAccent.copy(alpha = 0.2f) else palette.background,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (msg.isFromMe) palette.primaryAccent.copy(alpha = 0.4f) else palette.surfaceBorder
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = msg.sender,
                                                    color = if (msg.isFromMe) palette.primaryAccent else palette.textPrimary,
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

@Composable
private fun ChatThreadDetailView(
    strings: CadStrings,
    thread: ChatThread,
    onBack: () -> Unit,
    onSend: (String) -> Unit
) {
    val palette = LocalCadPalette.current
    val scope = rememberCoroutineScope()
    var draft by remember(thread.id) { mutableStateOf("") }
    val dragOffsetX = remember(thread.id) { Animatable(0f) }
    var lastDragDelta by remember(thread.id) { mutableFloatStateOf(0f) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenWidthPx = with(LocalDensity.current) { maxWidth.toPx().coerceAtLeast(1f) }
        val swipeProgress = (dragOffsetX.value / screenWidthPx).coerceIn(0f, 1f)

        // Dimmed backdrop revealed as user swipes right to go back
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
                            val next = (dragOffsetX.value + dragAmount).coerceIn(0f, screenWidthPx)
                            if (dragOffsetX.value > 0f || dragAmount > 0f) {
                                change.consume()
                                lastDragDelta = dragAmount
                                scope.launch { dragOffsetX.snapTo(next) }
                            }
                        },
                        onDragEnd = {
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
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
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
}

// Lightweight crisp 24x24 vector icons for Chat actions (no materialIconsExtended bloat)

private val ChatComposeIcon: ImageVector by lazy {
    materialIcon(name = "ChatCompose") {
        // square.and.pencil style compose icon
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
