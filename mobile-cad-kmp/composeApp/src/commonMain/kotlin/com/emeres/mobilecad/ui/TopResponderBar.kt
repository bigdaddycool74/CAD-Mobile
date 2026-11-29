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
        ResourceStatus.DISPATCHED, ResourceStatus.EN_ROUTE -> palette.statusBlue
        ResourceStatus.ON_SCENE, ResourceStatus.TRANSPORTING -> palette.statusAmber
        ResourceStatus.AT_HOSPITAL -> palette.secondaryAccent
        ResourceStatus.OUT_OF_SERVICE -> palette.sosRed
    }

    Surface(
        color = palette.topBarBg,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Row 1: Home button, UnitID [User] + • CAD LIVE, red SOS send button, Resource Status pill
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
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onHomeClick() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = strings.home,
                                tint = palette.topBarText,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(9.dp))

                    Column {
                        Text(
                            text = "$resourceId [$username]",
                            color = palette.topBarText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (isConnected) palette.statusGreen else palette.statusAmber)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (isConnected) strings.connected else strings.reconnecting,
                                color = if (isConnected) palette.statusGreen else palette.statusAmber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Prominent high-contrast crimson red SOS button (44dp tap target, never dimmed)
                    Surface(
                        color = Color(0xFFDC2626),
                        shape = RoundedCornerShape(10.dp),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .height(44.dp)
                            .clickable { onSendSosClick() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = "Send SOS",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "SOS",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Clickable Resource Status pill (matched 44dp height)
                    Box {
                        Surface(
                            color = statusColor,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(44.dp)
                                .clickable { statusMenuOpen = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp),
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
                                Spacer(Modifier.width(3.dp))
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

            // Row 2: Active Incident badge on left, Incoming SOS Alert badge on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = if (activeIncidentSeq != null) {
                        Modifier.clip(RoundedCornerShape(6.dp)).clickable { onActiveIncidentClick() }
                    } else {
                        Modifier
                    }
                ) {
                    Text(
                        text = if (activeIncidentSeq != null) "INCIDENT #$activeIncidentSeq ›" else "NO ACTIVE INCIDENT",
                        color = palette.topBarText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Incoming SOS Alert Badge
                Surface(
                    color = if (unreadSosCount > 0) palette.sosRed.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(
                        1.dp,
                        if (unreadSosCount > 0) palette.sosRed else Color.White.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier
                        .height(26.dp)
                        .clickable { onIncomingSosBadgeClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "Incoming SOS",
                            tint = if (unreadSosCount > 0) Color(0xFFFCA5A5) else palette.topBarText.copy(alpha = 0.75f),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (unreadSosCount > 0) "$unreadSosCount SOS" else "0 SOS",
                            color = if (unreadSosCount > 0) Color(0xFFFECACA) else palette.topBarText.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Bold,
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
