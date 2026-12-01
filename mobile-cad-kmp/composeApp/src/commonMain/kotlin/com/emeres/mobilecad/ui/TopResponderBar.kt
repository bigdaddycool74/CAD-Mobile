package com.emeres.mobilecad.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredWidthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.i18n.LocalCadDictionary
import com.emeres.mobilecad.model.ResourceStatus
import com.emeres.mobilecad.theme.LocalCadPalette

fun statusSemanticColor(status: ResourceStatus, isNightMode: Boolean): Color = when (status) {
    ResourceStatus.AVAILABLE -> if (isNightMode) Color(0xFF22C55E) else Color(0xFF15803D)
    ResourceStatus.DISPATCHED, ResourceStatus.EN_ROUTE -> Color(0xFF2563EB)
    ResourceStatus.ON_SCENE, ResourceStatus.TRANSPORTING -> Color(0xFFF59E0B)
    ResourceStatus.AT_HOSPITAL -> Color(0xFF1D4ED8)
    ResourceStatus.OUT_OF_SERVICE -> Color(0xFFDC2626)
}

@Composable
fun TopResponderBar(
    strings: CadStrings,
    language: AppLanguage,
    resourceId: String,
    username: String,
    activeIncidentSeq: String?,
    isConnected: Boolean,
    unitStatus: ResourceStatus,
    unreadSosCount: Int,
    isSelfSosActive: Boolean = false,
    isDetailScreen: Boolean = false,
    statusMenuExpanded: Boolean = false,
    onStatusMenuExpandedChange: (Boolean) -> Unit = {},
    showInlineIncomingSos: Boolean = true,
    onHomeClick: () -> Unit,
    onSendSosClick: () -> Unit,
    onIncomingSosBadgeClick: () -> Unit,
    onActiveIncidentClick: () -> Unit = {},
    onStatusSelected: (ResourceStatus) -> Unit
) {
    val palette = LocalCadPalette.current
    val dict = LocalCadDictionary.current
    val isFrench = language == AppLanguage.FR
    val statusColor = statusSemanticColor(unitStatus, palette.isNightMode)

    // TopResponderBar stays dark (#0F172A / #070B14) in both Day and Night modes for tactical cockpit contrast
    val statusChipTextColor = when (unitStatus) {
        ResourceStatus.AVAILABLE -> Color(0xFF4ADE80)
        ResourceStatus.DISPATCHED, ResourceStatus.EN_ROUTE, ResourceStatus.AT_HOSPITAL -> Color(0xFF93C5FD)
        ResourceStatus.ON_SCENE, ResourceStatus.TRANSPORTING -> Color(0xFFFCD34D)
        ResourceStatus.OUT_OF_SERVICE -> Color(0xFFFCA5A5)
    }

    Surface(
        color = palette.topBarBg,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 1: Home + Unit ID on left, Tonal Status selector + Sole Solid-Red Personal SOS trigger on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onHomeClick() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = strings.home,
                            tint = palette.topBarText,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.width(76.dp)
                ) {
                    val connColor = if (isConnected) Color(0xFF22C55E) else Color(0xFFEF4444)
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(connColor.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(connColor)
                        )
                    }
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = resourceId,
                        color = palette.topBarText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // Tonal Resource Status chip centered in remaining space so ● AMB1 stays pinned
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Surface(
                        color = statusColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, statusColor),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onStatusMenuExpandedChange(true) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Text(
                                text = unitStatus.label(isFrench).uppercase(),
                                color = statusChipTextColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = null,
                                tint = statusChipTextColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = statusMenuExpanded,
                        onDismissRequest = { onStatusMenuExpandedChange(false) },
                        containerColor = palette.surface,
                        tonalElevation = 0.dp,
                        shadowElevation = 8.dp,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.surfaceBorder),
                        modifier = Modifier.widthIn(min = 220.dp)
                    ) {
                        ResourceStatus.entries.forEach { st ->
                            val itemDotColor = statusSemanticColor(st, palette.isNightMode)
                            val isSelected = st == unitStatus
                            DropdownMenuItem(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 52.dp)
                                    .background(
                                        if (isSelected) palette.primaryAccent.copy(alpha = 0.10f)
                                        else Color.Transparent
                                    ),
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(itemDotColor)
                                    )
                                },
                                text = {
                                    Text(
                                        text = st.label(isFrench),
                                        color = palette.textPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                trailingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = palette.primaryAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    onStatusMenuExpandedChange(false)
                                    onStatusSelected(st)
                                }
                            )
                        }
                    }
                }

                // Sole Solid-Red Emergency Panic Trigger in Row 1 (triggers 2-step confirmation dialog)
                val pulseTransition = rememberInfiniteTransition(label = "selfSosPulse")
                val selfSosAlpha by pulseTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = 0.72f,
                    animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
                    label = "selfSosBgAlpha"
                )
                Surface(
                    color = if (isSelfSosActive) Color(0xFFB91C1C).copy(alpha = selfSosAlpha) else Color(0xFFDC2626),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        width = if (isSelfSosActive) 2.dp else 1.5.dp,
                        color = if (isSelfSosActive) Color.White else Color(0xFFFCA5A5).copy(alpha = 0.65f)
                    ),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 84.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSendSosClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = strings.sos,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isSelfSosActive) dict.get("SOS_SELF_ACTIVE") else strings.sos,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Row 2: Active Incident / Response # on left + Incoming Unit Mayday pill on right (kept visible on Detail screens too)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = if (!isDetailScreen && activeIncidentSeq != null) {
                        Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onActiveIncidentClick() }
                    } else {
                        Modifier.defaultMinSize(minHeight = 48.dp)
                    }
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = when {
                                activeIncidentSeq != null && isDetailScreen -> "${strings.incidentPrefix} #$activeIncidentSeq"
                                activeIncidentSeq != null -> "${strings.incidentPrefix} #$activeIncidentSeq ›"
                                else -> strings.noActiveIncident
                            },
                            color = palette.topBarText.copy(alpha = 0.90f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.weight(1f, fill = true))

                if (showInlineIncomingSos && unreadSosCount > 0) {
                    IncomingSosAlertChip(
                        strings = strings,
                        unreadSosCount = unreadSosCount,
                        onClick = onIncomingSosBadgeClick
                    )
                }
            }
        }
    }
}

@Composable
fun IncomingSosAlertChip(
    strings: CadStrings,
    unreadSosCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dict = LocalCadDictionary.current
    val pulseTransition = rememberInfiniteTransition(label = "unitSosPulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "unitSosDotAlpha"
    )
    Surface(
        color = Color(0xFF450A0A),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.5.dp, Color(0xFFF59E0B)),
        shadowElevation = 3.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF59E0B).copy(alpha = dotAlpha))
            )
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = strings.sosAlertTitle,
                tint = Color(0xFFFBBF24),
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "${dict.get("UNIT_SOS_ALERT_BADGE", unreadSosCount)} ›",
                color = Color(0xFFFDE68A),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}