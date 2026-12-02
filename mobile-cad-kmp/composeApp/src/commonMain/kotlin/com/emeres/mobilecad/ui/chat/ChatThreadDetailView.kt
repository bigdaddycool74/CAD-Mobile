package com.emeres.mobilecad.ui.chat

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.i18n.LocalCadDictionary
import com.emeres.mobilecad.model.ChatThread
import com.emeres.mobilecad.model.DeliveryReceiptStatus
import com.emeres.mobilecad.model.ResourceStatus
import com.emeres.mobilecad.model.UnitReadReceipt
import com.emeres.mobilecad.platform.PlatformChatAudio
import com.emeres.mobilecad.platform.PlatformPhotoPicker
import com.emeres.mobilecad.theme.LocalCadPalette
import com.emeres.mobilecad.ui.ChatMuteBellIcon
import com.emeres.mobilecad.ui.ChatPhotoLibraryIcon
import com.emeres.mobilecad.ui.UnitRoleAvatar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class TacticalQuickReply(
    val label: String,
    val message: String,
    val isUrgent: Boolean = false,
    val isLiveEta: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatThreadDetailView(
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
