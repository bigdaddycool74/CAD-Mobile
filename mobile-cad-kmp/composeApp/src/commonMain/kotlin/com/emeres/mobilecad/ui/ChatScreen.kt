package com.emeres.mobilecad.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.i18n.LocalCadDictionary
import com.emeres.mobilecad.model.ChatThread
import com.emeres.mobilecad.model.ResourceStatus
import com.emeres.mobilecad.model.UnitResource
import com.emeres.mobilecad.theme.LocalCadPalette
import com.emeres.mobilecad.ui.chat.ChatConversationListView
import com.emeres.mobilecad.ui.chat.ChatThreadDetailView

internal data class UnitRoleStyle(
    val accent: Color,
    val icon: ImageVector
)

internal fun resolveUnitRoleStyle(id: String, title: String, isGroup: Boolean, isBolo: Boolean): UnitRoleStyle {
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

internal fun resolveStatusColor(status: ResourceStatus?, online: Boolean, isBolo: Boolean, isAcknowledged: Boolean): Color {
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

internal fun findUnitStatus(id: String, title: String, units: List<UnitResource>): ResourceStatus? {
    val cleanId = id.trim().uppercase()
    return units.firstOrNull {
        it.unitId.equals(cleanId, ignoreCase = true) ||
            title.uppercase().startsWith(it.unitId.uppercase())
    }?.status
}

internal data class DetectedChatEntity(
    val label: String,
    val isIncident: Boolean
)

private val incidentEntityRegex = Regex("""#\d{6}-\d{4}""")
private val coordEntityRegex = Regex("""-?\d{1,2}\.\d{3,}\s*,\s*-?\d{1,3}\.\d{3,}""")
private val addressEntityRegex = Regex(
    """\b\d{2,5}\s+(?:AV|AVE|AVENUE|BD|BOUL|BOULEVARD|RUE|RU|ST|STREET|CH|CHEMIN|TE|TERRASSE|RD|ROAD)\b[^.,;\n—()]{1,34}""",
    RegexOption.IGNORE_CASE
)

internal fun extractDispatchEntities(text: String): List<DetectedChatEntity> {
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
internal fun UnitRoleAvatar(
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

// Lightweight crisp 24x24 vector icons for Chat actions (no materialIconsExtended bloat)

internal val ChatPhotoLibraryIcon: ImageVector by lazy {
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

internal val ChatHeadsetIcon: ImageVector by lazy {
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

internal val ChatComposeIcon: ImageVector by lazy {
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

internal val ChatPinIcon: ImageVector by lazy {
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

internal val ChatMuteBellIcon: ImageVector by lazy {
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

internal val ChatTrashIcon: ImageVector by lazy {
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

internal val ChatCopyIcon: ImageVector by lazy {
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
