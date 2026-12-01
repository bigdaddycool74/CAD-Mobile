package com.emeres.mobilecad.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.i18n.LocalCadDictionary
import com.emeres.mobilecad.model.ChatMessage
import com.emeres.mobilecad.model.ChatThread
import com.emeres.mobilecad.model.DeliveryReceiptStatus
import com.emeres.mobilecad.model.ResourceStatus
import com.emeres.mobilecad.model.UnitReadReceipt
import com.emeres.mobilecad.model.UnitResource
import com.emeres.mobilecad.platform.PlatformChatAudio
import com.emeres.mobilecad.platform.PlatformPhotoPicker
import com.emeres.mobilecad.theme.LocalCadPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class ChatFilter { ALL, UNREAD, GROUPS, BOLOS }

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

private data class UnitRoleStyle(
    val accent: Color,
    val icon: ImageVector
)

private fun resolveUnitRoleStyle(id: String, title: String, isGroup: Boolean, isBolo: Boolean): UnitRoleStyle {
    if (isBolo) return UnitRoleStyle(Color(0xFFF59E0B), Icons.Rounded.Shield)
    if (isGroup) return UnitRoleStyle(Color(0xFF6366F1), Icons.Rounded.Groups)
    val key = "${id.uppercase()} ${title.uppercase()}"
    return when {
        key.startsWith("AMB") || " AMB" in key -> UnitRoleStyle(Color(0xFFEF4444), Icons.Rounded.Favorite)
        key.startsWith("POL") || key.startsWith("CAR") || " POL" in key -> UnitRoleStyle(Color(0xFF2563EB), Icons.Rounded.Shield)
        key.startsWith("ENG") || key.startsWith("LAD") || key.startsWith("CHEF") || " ENG" in key || " CHEF" in key ->
            UnitRoleStyle(Color(0xFFF97316), Icons.Rounded.LocalFireDepartment)
        key.startsWith("CTI") || key.startsWith("DISP") || "DISPATCH" in key ->
            UnitRoleStyle(Color(0xFF3B82F6), ChatHeadsetIcon)
        else -> UnitRoleStyle(Color(0xFF6366F1), Icons.Rounded.Groups)
    }
}

private fun resolveStatusColor(status: ResourceStatus?, online: Boolean, isBolo: Boolean, isAcknowledged: Boolean): Color {
    if (isBolo) return if (isAcknowledged) Color(0xFF22C55E) else Color(0xFFF59E0B)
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

private data class DetectedChatEntity(
    val label: String,
    val isIncident: Boolean
)

private val incidentEntityRegex = Regex("""#\d{6}-\d{4}""")
private val coordEntityRegex = Regex("""-?\d{1,2}\.\d{3,}\s*,\s*-?\d{1,3}\.\d{3,}""")
private val addressEntityRegex = Regex(
    """\b\d{2,5}\s+(?:AV|AVE|AVENUE|BD|BOUL|BOULEVARD|RUE|RU|ST|STREET|CH|CHEMIN|TE|TERRASSE|RD|ROAD)\b[^.,;\n—()]{1,34}""",
    RegexOption.IGNORE_CASE
)

private fun extractDispatchEntities(text: String): List<DetectedChatEntity> {
    val result = mutableListOf<DetectedChatEntity>()
    val seen = mutableSetOf<String>()
    incidentEntityRegex.findAll(text).forEach { m ->
        val v = m.value.trim()
        if (seen.add(v.uppercase())) result.add(DetectedChatEntity(v, isIncident = true))
    }
    coordEntityRegex.findAll(text).forEach { m ->
        val v = m.value.trim()
        if (seen.add(v.uppercase())) result.add(DetectedChatEntity(v, isIncident = false))
    }
    addressEntityRegex.findAll(text).forEach { m ->
        val v = m.value.trim().trimEnd(',', '.', ';', ')', '—', '-')
        if (v.length >= 6 && seen.add(v.uppercase())) {
            result.add(DetectedChatEntity(v, isIncident = false))
        }
    }
    return result
}

@Composable
private fun UnitRoleAvatar(
    id: String,
    title: String,
    isGroup: Boolean,
    isBolo: Boolean = false,
    isAcknowledged: Boolean = false,
    online: Boolean,
    status: ResourceStatus?,
    size: Dp = 46.dp
) {
    val palette = LocalCadPalette.current
    val roleStyle = remember(id, title, isGroup, isBolo) { resolveUnitRoleStyle(id, title, isGroup, isBolo) }
    val statusColor = remember(status, online, isBolo, isAcknowledged) {
        resolveStatusColor(status, online, isBolo, isAcknowledged)
    }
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
    activeSosChatThreadId: String? = null,
    activeSosChatEtaMinutes: Int = 4,
    onSelectThread: (String?) -> Unit,
    onSend: (String, Boolean) -> Unit,
    onSendAudioNote: (filePath: String, durationSeconds: Int, isUrgent: Boolean) -> Unit,
    onSendPhoto: (filePath: String, caption: String, isUrgent: Boolean) -> Unit,
    onBuildLiveEta: () -> String,
    onTogglePin: (String) -> Unit,
    onToggleRead: (String) -> Unit,
    onToggleMute: (String) -> Unit,
    onDeleteThread: (String) -> Unit,
    onCreateThread: (title: String, isGroup: Boolean, idHint: String?) -> Unit,
    onCreateBolo: (title: String, category: String, body: String) -> Unit,
    onAcknowledgeBolo: (String) -> Unit,
    onShareCadLocation: (String) -> Unit,
    onOpenIncident: (String) -> Unit,
    onInspectAddress: (String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val chatDict = LocalCadDictionary.current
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
            onCreateBolo = onCreateBolo,
            onShareCadLocation = onShareCadLocation,
            onShowToast = onShowToast
        )
    } else {
        ChatThreadDetailView(
            strings = strings,
            thread = activeThread,
            unitStatus = findUnitStatus(activeThread.id, activeThread.title, units),
            isSosEmergencyThread = activeThread.id == activeSosChatThreadId,
            sosEtaMinutes = activeSosChatEtaMinutes,
            onBack = { onSelectThread(null) },
            onSend = onSend,
            onSendAudioNote = onSendAudioNote,
            onSendPhoto = onSendPhoto,
            onBuildLiveEta = onBuildLiveEta,
            onAcknowledgeBolo = {
                onAcknowledgeBolo(activeThread.id)
                onShowToast(chatDict.get("CHAT_BOLO_ACK_TOAST"))
            },
            onOpenIncident = onOpenIncident,
            onInspectAddress = onInspectAddress,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewConversationSheetContent(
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

private data class TacticalQuickReply(
    val label: String,
    val message: String,
    val isUrgent: Boolean = false,
    val isLiveEta: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatThreadDetailView(
    strings: CadStrings,
    thread: ChatThread,
    unitStatus: ResourceStatus?,
    isSosEmergencyThread: Boolean = false,
    sosEtaMinutes: Int = 4,
    onBack: () -> Unit,
    onSend: (String, Boolean) -> Unit,
    onSendAudioNote: (filePath: String, durationSeconds: Int, isUrgent: Boolean) -> Unit,
    onSendPhoto: (filePath: String, caption: String, isUrgent: Boolean) -> Unit,
    onBuildLiveEta: () -> String,
    onAcknowledgeBolo: () -> Unit,
    onOpenIncident: (String) -> Unit,
    onInspectAddress: (String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val palette = LocalCadPalette.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var draft by remember(thread.id) { mutableStateOf("") }
    var isUrgent by remember(thread.id, isSosEmergencyThread) { mutableStateOf(isSosEmergencyThread) }
    var isDictating by remember(thread.id) { mutableStateOf(false) }
    var isRecordingAudio by remember(thread.id) { mutableStateOf(false) }
    var recordingSeconds by remember(thread.id) { mutableIntStateOf(0) }
    var recordingCancelled by remember(thread.id) { mutableStateOf(false) }
    var playingMessageId by remember(thread.id) { mutableStateOf<String?>(null) }
    var showPhotoActionSheet by remember(thread.id) { mutableStateOf(false) }
    var fullscreenPhotoPath by remember(thread.id) { mutableStateOf<String?>(null) }
    var inspectedGroupReceipts by remember(thread.id) { mutableStateOf<List<UnitReadReceipt>?>(null) }

    val dragOffsetX = remember(thread.id) { Animatable(0f) }
    var lastDragDelta by remember(thread.id) { mutableFloatStateOf(0f) }
    val cancelSlidePx = with(density) { 88.dp.toPx() }
    val latestOutgoingId = remember(thread.messages) { thread.messages.lastOrNull { it.isFromMe }?.id }
    val listState = rememberLazyListState()

    LaunchedEffect(thread.id, thread.messages.size) {
        if (thread.messages.isNotEmpty()) {
            listState.animateScrollToItem(thread.messages.lastIndex)
        }
    }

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
            // Thread Header
            Surface(
                color = palette.surface,
                border = BorderStroke(
                    1.dp,
                    if (thread.isBolo) Color(0xFFF59E0B).copy(alpha = 0.6f) else palette.surfaceBorder
                ),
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
                        isBolo = thread.isBolo,
                        isAcknowledged = thread.isAcknowledged,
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
                        val detailDict = LocalCadDictionary.current
                        val isFrench = detailDict.language == AppLanguage.FR
                        val localizedBoloCat = when (thread.boloCategory?.uppercase()) {
                            "VEHICLE BOLO" -> detailDict.get("CHAT_BOLO_CAT_VEHICLE")
                            "ROAD CLOSURE" -> detailDict.get("CHAT_BOLO_CAT_ROAD")
                            "OFFICER SAFETY" -> detailDict.get("CHAT_BOLO_CAT_SAFETY")
                            else -> thread.boloCategory ?: detailDict.get("CHAT_MODE_BOLO")
                        }
                        val statusText = when {
                            thread.isBolo -> detailDict.get("CHAT_BOLO_BROADCAST_SUB", localizedBoloCat)
                            thread.isGroup -> "${detailDict.get("CHAT_FILTER_GROUPS")} • XMPP"
                            unitStatus != null -> "${unitStatus.label(isFrench)} • XMPP"
                            thread.online -> detailDict.get("CHAT_STATUS_ONLINE")
                            else -> detailDict.get("CHAT_STATUS_OFFLINE")
                        }
                        Text(
                            text = statusText,
                            color = if (thread.isBolo) {
                                if (palette.isNightMode) Color(0xFFFCD34D) else Color(0xFFB45309)
                            } else {
                                palette.textSecondary
                            },
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Messages List (with Receipts, Scene Photos, Urgent Alerts, and Tappable Entities)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(thread.messages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        msg = msg,
                        isGroupThread = thread.isGroup,
                        isLatestOutgoing = msg.id == latestOutgoingId,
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
                        },
                        onOpenPhoto = { path -> fullscreenPhotoPath = path },
                        onOpenGroupReceipts = { receipts -> inspectedGroupReceipts = receipts },
                        onOpenIncident = onOpenIncident,
                        onInspectAddress = onInspectAddress
                    )
                }
            }

            if (thread.isBolo) {
                val boloFooterDict = LocalCadDictionary.current
                // Read-Only BOLO Footer with Acknowledge Action
                Surface(
                    color = palette.surface,
                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (thread.isAcknowledged) {
                            val localizedAckWhen = when (thread.acknowledgedAt?.lowercase()) {
                                "just now" -> boloFooterDict.get("CHAT_BOLO_JUST_NOW")
                                else -> thread.acknowledgedAt
                            }
                            Surface(
                                color = if (palette.isNightMode) Color(0xFF22C55E).copy(alpha = 0.18f) else Color(0xFFDCFCE7),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (palette.isNightMode) Color(0xFF22C55E) else Color(0xFF16A34A)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = boloFooterDict.get("CHAT_BOLO_ACKNOWLEDGED"),
                                        tint = if (palette.isNightMode) Color(0xFF22C55E) else Color(0xFF15803D),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${boloFooterDict.get("CHAT_BOLO_ACKNOWLEDGED")}${localizedAckWhen?.let { " • $it" } ?: ""}",
                                        color = if (palette.isNightMode) Color(0xFF86EFAC) else Color(0xFF14532D),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        } else {
                            Button(
                                onClick = onAcknowledgeBolo,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color(0xFF1A1A1A),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = boloFooterDict.get("CHAT_BTN_ACKNOWLEDGE_BOLO"),
                                    color = Color(0xFF1A1A1A),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            } else {
                // Live Dictation Indicator Banner
                if (isDictating) {
                    Surface(
                        color = Color(0xFF2563EB).copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color(0xFF2563EB).copy(alpha = 0.6f)),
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
                                        .background(Color(0xFF3B82F6))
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
                                color = Color(0xFF3B82F6),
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

                // One-Tap Tactical Quick-Reply Chips (4 SOS Emergency Chips when responding to an active SOS)
                val quickDict = LocalCadDictionary.current
                val quickReplies = remember(isSosEmergencyThread, sosEtaMinutes, quickDict) {
                    if (isSosEmergencyThread) {
                        listOf(
                            TacticalQuickReply("Responding • ETA $sosEtaMinutes min", "Responding to your SOS beacon — ETA $sosEtaMinutes min.", isUrgent = true),
                            TacticalQuickReply("Are you safe to speak?", "Are you safe to speak? Confirm status.", isUrgent = true),
                            TacticalQuickReply("Staging 1 block out", "Staging 1 block out, awaiting clear.", isUrgent = true),
                            TacticalQuickReply(quickDict.get("CHAT_QUICK_NEED_PD"), "Requesting immediate PD backup at SOS location.", isUrgent = true)
                        )
                    } else {
                        listOf(
                            TacticalQuickReply(quickDict.get("CHAT_QUICK_EN_ROUTE"), quickDict.get("CHAT_QUICK_EN_ROUTE")),
                            TacticalQuickReply(quickDict.get("CHAT_QUICK_ON_SCENE"), quickDict.get("CHAT_QUICK_ON_SCENE")),
                            TacticalQuickReply(quickDict.get("CHAT_QUICK_COPY"), quickDict.get("CHAT_QUICK_COPY")),
                            TacticalQuickReply(quickDict.get("CHAT_QUICK_STAGING"), quickDict.get("CHAT_QUICK_STAGING")),
                            TacticalQuickReply(quickDict.get("CHAT_QUICK_NEED_PD"), quickDict.get("CHAT_QUICK_NEED_PD")),
                            TacticalQuickReply(quickDict.get("CHAT_ACTION_SEND_LIVE_ETA"), "", isLiveEta = true)
                        )
                    }
                }
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.background)
                        .padding(vertical = 6.dp),
                    contentPadding = PaddingValues(start = 10.dp, end = 22.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(quickReplies, key = { it.label }) { chip ->
                        val chipBorder = when {
                            chip.isUrgent -> Color(0xFFDC2626)
                            chip.isLiveEta -> palette.primaryAccent
                            else -> palette.surfaceBorder
                        }
                        val chipText = when {
                            chip.isUrgent && palette.isNightMode -> Color(0xFFFCA5A5)
                            chip.isUrgent -> Color(0xFFB91C1C)
                            chip.isLiveEta -> palette.primaryAccent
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
                                    onSend(body, chip.isUrgent || isUrgent || isSosEmergencyThread)
                                    if (!isSosEmergencyThread && isUrgent) isUrgent = false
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

                // Bottom Composer Bar (Photo '+' + ! Urgent + Input/Recording Bar + Dynamic Mic/Send)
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
                                    val recDict = LocalCadDictionary.current
                                    Text(
                                        text = if (recordingCancelled) recDict.get("CHAT_RELEASE_TO_CANCEL") else recDict.get("CHAT_SLIDE_TO_CANCEL"),
                                        color = if (recordingCancelled) Color(0xFFEF4444) else palette.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        } else {
                            // Camera / Scene Photo '+' Button
                            Surface(
                                color = palette.background,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, palette.surfaceBorder),
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable { showPhotoActionSheet = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Attach scene photo",
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            val composerDict = LocalCadDictionary.current
                            // ! Urgent Toggle Pill
                            Surface(
                                color = if (isUrgent) Color(0xFFDC2626) else palette.background,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isUrgent) Color(0xFFF59E0B) else palette.surfaceBorder
                                ),
                                modifier = Modifier
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { isUrgent = !isUrgent }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = composerDict.get("CHAT_URGENT_TOGGLE"),
                                        color = when {
                                            isUrgent -> Color.White
                                            palette.isNightMode -> Color(0xFFFBBF24)
                                            else -> Color(0xFFB45309)
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            // Text Input Field (multi-line so Enter inserts a new line instead of hiding keyboard)
                            OutlinedTextField(
                                value = draft,
                                onValueChange = { draft = it },
                                placeholder = { Text(composerDict.get("CHAT_TYPE_MESSAGE"), fontSize = 13.sp) },
                                singleLine = false,
                                maxLines = 4,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Dynamic Right Button: Send vs Mic
                        AnimatedContent(
                            targetState = draft.isNotBlank() && !isRecordingAudio,
                            label = "ComposerActionSwap"
                        ) { showSend ->
                            if (showSend) {
                                Surface(
                                    color = if (isUrgent) Color(0xFFEF4444) else Color(0xFF2563EB),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            if (isDictating) {
                                                PlatformChatAudio.stopDictation()
                                                isDictating = false
                                            }
                                            onSend(draft, isUrgent || isSosEmergencyThread)
                                            draft = ""
                                            if (!isSosEmergencyThread) isUrgent = false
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
                                        isDictating -> Color(0xFF2563EB)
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

    // Scene Photo / Camera Action Sheet
    if (showPhotoActionSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPhotoActionSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Attach Scene Photo",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                Surface(
                    color = palette.background,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            showPhotoActionSheet = false
                            PlatformPhotoPicker.pickPhoto(
                                fromCamera = true,
                                onPhotoPicked = { path ->
                                    onSendPhoto(path, "Scene Photo (Camera)", isUrgent)
                                    isUrgent = false
                                },
                                onError = { err -> onShowToast(err) }
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF2563EB).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = Color(0xFF3B82F6), modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text("Take Scene Photo", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text("Capture compressed photo via native camera", color = palette.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
                Surface(
                    color = palette.background,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            showPhotoActionSheet = false
                            PlatformPhotoPicker.pickPhoto(
                                fromCamera = false,
                                onPhotoPicked = { path ->
                                    onSendPhoto(path, "Scene Photo (Library)", isUrgent)
                                    isUrgent = false
                                },
                                onError = { err -> onShowToast(err) }
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF6366F1).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(ChatPhotoLibraryIcon, contentDescription = null, tint = Color(0xFFA5B4FC), modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text("Photo Library", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text("Select an existing scene image", color = palette.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    // Group Read Receipt Audit Popover
    val receipts = inspectedGroupReceipts
    if (receipts != null) {
        Dialog(onDismissRequest = { inspectedGroupReceipts = null }) {
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, palette.surfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val auditHeaderDict = LocalCadDictionary.current
                    val rowDict = LocalCadDictionary.current
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = auditHeaderDict.get("CHAT_AUDIT_TITLE"),
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = palette.textSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { inspectedGroupReceipts = null }
                        )
                    }
                    HorizontalDivider(color = palette.surfaceBorder)
                    receipts.forEach { r ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = r.unitId,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            val auditDict = LocalCadDictionary.current
                            val localizedAuditTime = when (r.timestamp?.lowercase()) {
                                "now", "just now" -> auditDict.get("CHAT_BOLO_JUST_NOW")
                                else -> r.timestamp ?: ""
                            }
                            val (statusLabel, color) = when (r.status) {
                                DeliveryReceiptStatus.READ -> "${auditDict.get("CHAT_STATUS_READ")} $localizedAuditTime".trim() to palette.primaryAccent
                                DeliveryReceiptStatus.DELIVERED -> auditDict.get("CHAT_STATUS_DELIVERED") to palette.textSecondary
                                DeliveryReceiptStatus.SENT -> auditDict.get("CHAT_STATUS_SENT") to palette.textSecondary.copy(alpha = 0.7f)
                            }
                            Text(
                                text = statusLabel,
                                color = color,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }

    // Full-Screen Scene Photo Lightbox
    val fullPhoto = fullscreenPhotoPath
    if (fullPhoto != null) {
        val fullBitmap = remember(fullPhoto) { PlatformPhotoPicker.loadImageBitmap(fullPhoto) }
        Dialog(
            onDismissRequest = { fullscreenPhotoPath = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { fullscreenPhotoPath = null },
                contentAlignment = Alignment.Center
            ) {
                if (fullBitmap != null) {
                    Image(
                        bitmap = fullBitmap,
                        contentDescription = "Scene photo full screen",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = Color(0xFF3B82F6),
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            text = "Scene Photo Attachment",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = fullPhoto,
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp
                        )
                    }
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(20.dp)
                        .size(40.dp)
                        .clickable { fullscreenPhotoPath = null }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatMessageBubble(
    msg: ChatMessage,
    isGroupThread: Boolean,
    isLatestOutgoing: Boolean,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onOpenPhoto: (String) -> Unit,
    onOpenGroupReceipts: (List<UnitReadReceipt>) -> Unit,
    onOpenIncident: (String) -> Unit,
    onInspectAddress: (String) -> Unit
) {
    val palette = LocalCadPalette.current
    val entities = remember(msg.body) { extractDispatchEntities(msg.body) }
    val photoBitmap = remember(msg.photoFilePath) {
        msg.photoFilePath?.let { PlatformPhotoPicker.loadImageBitmap(it) }
    }

    val bubbleDict = LocalCadDictionary.current
    val bubbleBg = when {
        msg.isUrgent && msg.isFromMe -> if (palette.isNightMode) Color(0xFF7F1D1D) else Color(0xFFB91C1C)
        msg.isUrgent -> if (palette.isNightMode) Color(0xFF2B1318) else Color(0xFFFEF2F2)
        msg.isFromMe -> palette.primaryAccent
        else -> palette.surface
    }
    val bubbleBorder = when {
        msg.isUrgent -> BorderStroke(1.5.dp, palette.sosRed)
        msg.isFromMe -> null
        else -> BorderStroke(1.dp, palette.surfaceBorder)
    }
    val bubbleBodyColor = when {
        msg.isFromMe -> Color.White
        msg.isUrgent && palette.isNightMode -> Color.White
        else -> palette.textPrimary
    }
    val bubbleMetaColor = when {
        msg.isFromMe -> Color.White.copy(alpha = 0.82f)
        msg.isUrgent && palette.isNightMode -> Color.White.copy(alpha = 0.78f)
        else -> palette.textSecondary
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (msg.isFromMe) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = bubbleBg,
            shape = RoundedCornerShape(14.dp),
            border = bubbleBorder,
            modifier = Modifier.widthIn(max = 312.dp)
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
                        Surface(
                            color = Color(0xFFEF4444),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.padding(bottom = 4.dp)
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
                                    text = bubbleDict.get("CHAT_URGENT_TAG"),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    // Scene Photo Thumbnail Attachment
                    if (msg.photoFilePath != null) {
                        Surface(
                            color = Color(0xFF0F172A),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier
                                .width(210.dp)
                                .height(136.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenPhoto(msg.photoFilePath) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (photoBitmap != null) {
                                    Image(
                                        bitmap = photoBitmap,
                                        contentDescription = msg.photoCaption ?: "Scene photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CameraAlt,
                                            contentDescription = null,
                                            tint = Color(0xFF3B82F6),
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Text(
                                            text = msg.photoCaption ?: "Scene Photo",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Tap to expand",
                                            color = Color.White.copy(alpha = 0.65f),
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                Surface(
                                    color = Color.Black.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = "PHOTO",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    } else if (msg.audioFilePath != null) {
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
                            color = bubbleBodyColor,
                            fontSize = 14.sp
                        )
                    }

                    // Tappable Detected Dispatch Entities (Incidents, Civic Addresses, Coordinates)
                    if (entities.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            val lightIncomingSurface = !msg.isFromMe && !palette.isNightMode
                            entities.forEach { entity ->
                                val chipBg = when {
                                    entity.isIncident && lightIncomingSurface -> Color(0xFFFEF3C7)
                                    entity.isIncident -> Color(0xFFF59E0B).copy(alpha = 0.22f)
                                    lightIncomingSurface -> Color(0xFFDBEAFE)
                                    else -> Color(0xFF2563EB).copy(alpha = 0.24f)
                                }
                                val chipBorder = if (entity.isIncident) {
                                    if (lightIncomingSurface) Color(0xFFD97706) else Color(0xFFF59E0B)
                                } else {
                                    if (lightIncomingSurface) Color(0xFF2563EB) else Color(0xFF3B82F6)
                                }
                                val chipText = when {
                                    entity.isIncident && lightIncomingSurface -> Color(0xFF92400E)
                                    entity.isIncident -> Color(0xFFFDE68A)
                                    lightIncomingSurface -> Color(0xFF1E40AF)
                                    else -> Color(0xFFBAE6FD)
                                }
                                Surface(
                                    color = chipBg,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, chipBorder.copy(alpha = 0.8f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            if (entity.isIncident) onOpenIncident(entity.label)
                                            else onInspectAddress(entity.label)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (entity.isIncident) Icons.Rounded.Warning else Icons.Rounded.Place,
                                            contentDescription = null,
                                            tint = chipBorder,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = entity.label,
                                            color = chipText,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            textDecoration = TextDecoration.Underline,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val bubbleTimeText = when (msg.timestamp.lowercase()) {
                        "now", "just now" -> bubbleDict.get("CHAT_BOLO_JUST_NOW")
                        else -> msg.timestamp
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${msg.sender} • $bubbleTimeText",
                        color = bubbleMetaColor,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Audit-Ready Delivery & Read Receipts under Outgoing Messages
        if (msg.isFromMe) {
            val receiptDict = LocalCadDictionary.current
            if (isGroupThread && msg.groupReceipts.isNotEmpty()) {
                val readCount = msg.groupReceipts.count { it.status == DeliveryReceiptStatus.READ }
                val totalCount = msg.groupReceipts.size
                Spacer(Modifier.height(3.dp))
                Text(
                    text = receiptDict.get("CHAT_STATUS_READ_BY", readCount, totalCount),
                    color = palette.primaryAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .clickable { onOpenGroupReceipts(msg.groupReceipts) }
                )
            } else if (!isGroupThread && isLatestOutgoing) {
                Spacer(Modifier.height(3.dp))
                val localizedReadAt = when (msg.readAt?.lowercase()) {
                    "now", "just now" -> receiptDict.get("CHAT_BOLO_JUST_NOW")
                    else -> msg.readAt
                }
                val receiptText = when (msg.deliveryStatus) {
                    DeliveryReceiptStatus.SENT -> receiptDict.get("CHAT_STATUS_SENT")
                    DeliveryReceiptStatus.DELIVERED -> receiptDict.get("CHAT_STATUS_DELIVERED")
                    DeliveryReceiptStatus.READ -> "${receiptDict.get("CHAT_STATUS_READ")}${localizedReadAt?.let { " $it" } ?: ""}"
                }
                val receiptColor = if (msg.deliveryStatus == DeliveryReceiptStatus.READ) {
                    palette.primaryAccent
                } else {
                    palette.textSecondary
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(end = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = receiptColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = receiptText,
                        color = receiptColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// Lightweight crisp 24x24 vector icons for Chat actions (no materialIconsExtended bloat)

private val ChatPhotoLibraryIcon: ImageVector by lazy {
    materialIcon(name = "ChatPhotoLibrary") {
        materialPath {
            moveTo(21.0f, 19.0f)
            verticalLineTo(5.0f)
            curveTo(21.0f, 3.9f, 20.1f, 3.0f, 19.0f, 3.0f)
            horizontalLineTo(5.0f)
            curveTo(3.9f, 3.0f, 3.0f, 3.9f, 3.0f, 5.0f)
            verticalLineTo(19.0f)
            curveTo(3.0f, 20.1f, 3.9f, 21.0f, 5.0f, 21.0f)
            horizontalLineTo(19.0f)
            curveTo(20.1f, 21.0f, 21.0f, 20.1f, 21.0f, 19.0f)
            close()
            moveTo(8.5f, 13.5f)
            lineTo(11.0f, 16.51f)
            lineTo(14.5f, 12.0f)
            lineTo(19.0f, 18.0f)
            horizontalLineTo(5.0f)
            lineTo(8.5f, 13.5f)
            close()
        }
    }
}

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
