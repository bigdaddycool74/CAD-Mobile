package com.emeres.mobilecad.ui.chat

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.i18n.LocalCadDictionary
import com.emeres.mobilecad.model.ChatThread
import com.emeres.mobilecad.model.ResourceStatus
import com.emeres.mobilecad.model.UnitResource
import com.emeres.mobilecad.theme.LocalCadPalette
import com.emeres.mobilecad.ui.ChatComposeIcon
import com.emeres.mobilecad.ui.ChatMuteBellIcon
import com.emeres.mobilecad.ui.ChatPinIcon
import com.emeres.mobilecad.ui.ChatTrashIcon
import com.emeres.mobilecad.ui.UnitRoleAvatar
import com.emeres.mobilecad.ui.findUnitStatus
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class ChatFilter { ALL, UNREAD, GROUPS, BOLOS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatConversationListView(
    strings: CadStrings,
    threads: List<ChatThread>,
    units: List<UnitResource>,
    onOpenThread: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleRead: (String) -> Unit,
    onToggleMute: (String) -> Unit,
    onDeleteThread: (String) -> Unit,
    onCreateThread: (title: String, isGroup: Boolean, idHint: String?) -> Unit,
    onCreateBolo: (title: String, category: String, body: String) -> Unit,
    onShareCadLocation: (String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val palette = LocalCadPalette.current
    val dict = LocalCadDictionary.current
    val clipboardManager = LocalClipboardManager.current
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(ChatFilter.ALL) }
    var openSwipeThreadId by remember { mutableStateOf<String?>(null) }
    var showNewChatSheet by remember { mutableStateOf(false) }
    var previewThreadId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteThread by remember { mutableStateOf<ChatThread?>(null) }

    val unackBoloCount = remember(threads) { threads.count { it.isBolo && !it.isAcknowledged } }
    val unreadCount = remember(threads) { threads.count { it.unreadCount > 0 } }

    val filtered = remember(threads, search, filter) {
        threads
            .filter { t ->
                val matchesFilter = when (filter) {
                    ChatFilter.ALL -> !t.isBolo
                    ChatFilter.UNREAD -> t.unreadCount > 0
                    ChatFilter.GROUPS -> t.isGroup
                    ChatFilter.BOLOS -> t.isBolo
                }
                val matchesSearch = search.isBlank() ||
                    t.title.contains(search, ignoreCase = true) ||
                    (t.messages.lastOrNull()?.body?.contains(search, ignoreCase = true) == true)
                matchesFilter && matchesSearch
            }
            .sortedWith(
                compareByDescending<ChatThread> { it.isPinned }
                    .thenByDescending { it.lastActivityOrder }
            )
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
                                text = dict.get("CHAT_SEARCH_PLACEHOLDER"),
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

        // Single-Row 4-Chip Filter Strip: All, Unread, Groups, BOLOs (unified Strata Brand Blue / semantic palette)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                ChatCompactFilterPill(
                    label = "${dict.get("CHAT_FILTER_ALL")} (${threads.count { !it.isBolo }})",
                    selected = filter == ChatFilter.ALL,
                    accent = palette.primaryAccent,
                    onClick = { filter = ChatFilter.ALL }
                )
            }
            item {
                val unreadLabel = dict.get("CHAT_FILTER_UNREAD")
                ChatCompactFilterPill(
                    label = if (unreadCount > 0) "$unreadLabel ($unreadCount)" else unreadLabel,
                    selected = filter == ChatFilter.UNREAD,
                    accent = palette.primaryAccent,
                    onClick = { filter = ChatFilter.UNREAD }
                )
            }
            item {
                ChatCompactFilterPill(
                    label = dict.get("CHAT_FILTER_GROUPS"),
                    selected = filter == ChatFilter.GROUPS,
                    accent = palette.primaryAccent,
                    onClick = { filter = ChatFilter.GROUPS }
                )
            }
            item {
                val boloLabel = dict.get("CHAT_FILTER_BOLOS")
                val boloAccent = if (unackBoloCount > 0) palette.statusAmber else palette.primaryAccent
                ChatCompactFilterPill(
                    label = if (unackBoloCount > 0) "$boloLabel ($unackBoloCount)" else boloLabel,
                    selected = filter == ChatFilter.BOLOS,
                    accent = boloAccent,
                    highlightBorder = unackBoloCount > 0,
                    onClick = { filter = ChatFilter.BOLOS }
                )
            }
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

    // New Conversation / BOLO Modal Bottom Sheet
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
                },
                onCreateBolo = { title, category, body ->
                    showNewChatSheet = false
                    onCreateBolo(title, category, body)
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
        DeleteOrLeaveThreadDialog(
            deleteTarget = deleteTarget,
            onDismiss = { pendingDeleteThread = null },
            onConfirm = {
                pendingDeleteThread = null
                onDeleteThread(deleteTarget.id)
            }
        )
    }
}

@Composable
private fun ChatCompactFilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    highlightBorder: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalCadPalette.current
    val bgColor = if (selected) accent.copy(alpha = 0.24f) else palette.surface.copy(alpha = 0.65f)
    val borderColor = when {
        selected -> accent
        highlightBorder -> accent.copy(alpha = 0.72f)
        else -> palette.surfaceBorder
    }
    val textColor = when {
        selected && accent == palette.statusAmber && !palette.isNightMode -> Color(0xFF1A1A1A)
        selected -> Color.White
        highlightBorder && accent == palette.statusAmber && !palette.isNightMode -> Color(0xFFB45309)
        highlightBorder -> accent
        else -> palette.textSecondary
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = if (selected || highlightBorder) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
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
                    containerColor = Color(0xFF2563EB),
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

        // Foreground Thread Card (unified Strata Brand Blue & semantic palette borders)
        val cardBorderColor = when {
            thread.isBolo && !thread.isAcknowledged -> palette.statusAmber.copy(alpha = 0.72f)
            thread.hasUnreadUrgent -> palette.sosRed.copy(alpha = 0.72f)
            thread.isPinned -> palette.primaryAccent.copy(alpha = 0.55f)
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
                UnitRoleAvatar(
                    id = thread.id,
                    title = thread.title,
                    isGroup = thread.isGroup,
                    isBolo = thread.isBolo,
                    isAcknowledged = thread.isAcknowledged,
                    online = thread.online,
                    status = unitStatus,
                    size = 46.dp
                )

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    val rowDict = LocalCadDictionary.current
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
                            if (thread.isBolo) {
                                val ackBg = if (palette.isNightMode) Color(0xFF22C55E).copy(alpha = 0.2f) else Color(0xFFDCFCE7)
                                val ackTxt = if (palette.isNightMode) Color(0xFF86EFAC) else Color(0xFF15803D)
                                val boloBg = if (palette.isNightMode) Color(0xFFF59E0B).copy(alpha = 0.22f) else Color(0xFFFEF3C7)
                                val boloTxt = if (palette.isNightMode) Color(0xFFFCD34D) else Color(0xFFB45309)
                                Surface(
                                    color = if (thread.isAcknowledged) ackBg else boloBg,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, if (thread.isAcknowledged) Color(0xFF22C55E) else Color(0xFFF59E0B))
                                ) {
                                    Text(
                                        text = if (thread.isAcknowledged) rowDict.get("CHAT_BOLO_ACK_TAG") else rowDict.get("CHAT_BOLO_TAG"),
                                        color = if (thread.isAcknowledged) ackTxt else boloTxt,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (thread.hasUnreadUrgent) {
                                Surface(
                                    color = if (palette.isNightMode) Color(0xFFEF4444).copy(alpha = 0.22f) else Color(0xFFFEE2E2),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, Color(0xFFDC2626))
                                ) {
                                    Text(
                                        text = "! ${rowDict.get("CHAT_URGENT_TAG")}",
                                        color = if (palette.isNightMode) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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
                        val rowTimeText = when (lastMsg?.timestamp?.lowercase()) {
                            "now", "just now" -> rowDict.get("CHAT_BOLO_JUST_NOW")
                            else -> lastMsg?.timestamp ?: ""
                        }
                        Text(
                            text = rowTimeText,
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
                        val previewDict = LocalCadDictionary.current
                        val previewSnippet = lastMsg?.let { msg ->
                            val rawBody = msg.body.removePrefix("${msg.sender}:").trim()
                            val cleanBody = if (rawBody.startsWith("Voice Note (")) {
                                rawBody.replaceFirst("Voice Note", previewDict.get("CHAT_VOICE_NOTE_LABEL"))
                            } else {
                                rawBody
                            }
                            "${msg.sender}: $cleanBody"
                        } ?: previewDict.get("CHAT_NO_MESSAGES_YET")
                        Text(
                            text = previewSnippet,
                            color = if (thread.hasUnreadUrgent || (thread.isBolo && !thread.isAcknowledged)) palette.textPrimary else palette.textSecondary,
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
                                            thread.isBolo -> Color(0xFFF59E0B)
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
