package com.emeres.mobilecad.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emeres.mobilecad.i18n.LocalCadDictionary
import com.emeres.mobilecad.model.ChatMessage
import com.emeres.mobilecad.model.DeliveryReceiptStatus
import com.emeres.mobilecad.model.UnitReadReceipt
import com.emeres.mobilecad.platform.PlatformPhotoPicker
import com.emeres.mobilecad.theme.LocalCadPalette
import com.emeres.mobilecad.ui.extractDispatchEntities

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChatMessageBubble(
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
