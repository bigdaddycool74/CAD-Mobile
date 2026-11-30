package com.emeres.mobilecad.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.emeres.mobilecad.model.ResourceStatus
import com.emeres.mobilecad.theme.LocalCadPalette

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
    onHomeClick: () -> Unit,
    onSendSosClick: () -> Unit,
    onIncomingSosBadgeClick: () -> Unit,
    onActiveIncidentClick: () -> Unit = {},
    onStatusSelected: (ResourceStatus) -> Unit
) {
    val palette = LocalCadPalette.current
    val isFrench = language == AppLanguage.FR
    var statusMenuOpen by remember { mutableStateOf(false) }

    val statusColor = when (unitStatus) {
        ResourceStatus.AVAILABLE -> palette.statusGreen
        ResourceStatus.DISPATCHED, ResourceStatus.EN_ROUTE -> palette.primaryAccent
        ResourceStatus.ON_SCENE, ResourceStatus.TRANSPORTING -> palette.statusAmber
        ResourceStatus.AT_HOSPITAL -> palette.secondaryAccent
        ResourceStatus.OUT_OF_SERVICE -> palette.sosRed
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
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Row 1: Compact Home button, Connection Dot + UnitID, demoted SOS Hold trigger, Brand Blue Status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onHomeClick() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = strings.home,
                                tint = palette.topBarText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(9.dp))

                    // Connection status dot (green = connected, red = disconnected) + Unit ID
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
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = resourceId,
                        color = palette.topBarText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    // Demoted self-trigger SOS button: dark crimson-tinted pill with crisp red outline + Hold indicator
                    Surface(
                        color = Color(0xFF321218),
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.5.dp, Color(0xFFEF4444)),
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onSendSosClick() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = strings.sos,
                                tint = Color(0xFFFCA5A5),
                                modifier = Modifier.size(15.dp)
                            )
                            Column(
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = strings.sos,
                                    color = Color(0xFFFEE2E2),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    lineHeight = 13.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = strings.holdIndicator,
                                    color = Color(0xFFFCA5A5),
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 9.sp,
                                    lineHeight = 10.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Clickable Resource Status pill (matched 40dp height, Strata Brand Blue when Dispatched/En Route)
                    Box {
                        Surface(
                            color = statusColor,
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { statusMenuOpen = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = unitStatus.label(isFrench).uppercase(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Spacer(Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDropDown,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = statusMenuOpen,
                            onDismissRequest = { statusMenuOpen = false }
                        ) {
                            ResourceStatus.entries.forEach { st ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = st.label(isFrench),
                                            fontWeight = if (st == unitStatus) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        statusMenuOpen = false
                                        onStatusSelected(st)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Row 2: Slim secondary incident breadcrumb on left, high-contrast filled red Incoming SOS Alert badge on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.07f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = if (activeIncidentSeq != null) {
                        Modifier.clip(RoundedCornerShape(6.dp)).clickable { onActiveIncidentClick() }
                    } else {
                        Modifier
                    }
                ) {
                    Text(
                        text = if (activeIncidentSeq != null) "${strings.incidentPrefix} #$activeIncidentSeq ›" else strings.noActiveIncident,
                        color = palette.topBarText.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                // Incoming Unit SOS Alert Badge: Solid filled high-contrast red when active (> 0)
                Surface(
                    color = if (unreadSosCount > 0) Color(0xFFDC2626) else Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(6.dp),
                    border = if (unreadSosCount > 0) {
                        BorderStroke(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.7f))
                    } else {
                        BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    },
                    modifier = Modifier
                        .height(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onIncomingSosBadgeClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = strings.sosAlertTitle,
                            tint = if (unreadSosCount > 0) Color.White else palette.topBarText.copy(alpha = 0.75f),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "$unreadSosCount ${strings.sos}",
                            color = if (unreadSosCount > 0) Color.White else palette.topBarText.copy(alpha = 0.82f),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
