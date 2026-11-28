package com.emeres.mobilecad.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.model.CadScreen
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.theme.LocalCadPalette

private data class DashboardAction(
    val title: String,
    val icon: ImageVector,
    val accent: Color,
    val badgeCount: Int = 0,
    val onClick: () -> Unit
)

@Composable
fun HomeDashboardScreen(
    strings: CadStrings,
    activeIncident: ResponseIncident?,
    assignedCount: Int,
    unreadChatCount: Int,
    onNavigate: (CadScreen) -> Unit,
    onOpenActiveIncident: () -> Unit,
    onSendSos: () -> Unit,
    onLogout: () -> Unit
) {
    val palette = LocalCadPalette.current

    val primaryActions = listOf(
        DashboardAction(strings.responses, Icons.Rounded.NotificationsActive, palette.primaryAccent, assignedCount) {
            onNavigate(CadScreen.RESPONSES)
        },
        DashboardAction(strings.map, Icons.Rounded.Map, palette.statusGreen) {
            onNavigate(CadScreen.MAP)
        },
        DashboardAction(strings.createResponse, Icons.Rounded.AddAlert, palette.assignOrange) {
            onNavigate(CadScreen.SIA)
        },
        DashboardAction(strings.chat, Icons.AutoMirrored.Rounded.Chat, palette.secondaryAccent, unreadChatCount) {
            onNavigate(CadScreen.CHAT)
        }
    )

    val secondaryActions = listOf(
        DashboardAction(strings.myUnits, Icons.Rounded.Groups, palette.textSecondary) {
            onNavigate(CadScreen.UNITS)
        },
        DashboardAction(strings.queries, Icons.Rounded.Search, Color(0xFF7C3AED)) {
            onNavigate(CadScreen.QUERIES)
        },
        DashboardAction(strings.proximity, Icons.Rounded.Radar, palette.statusAmber) {
            onNavigate(CadScreen.PROXIMITY)
        },
        DashboardAction(strings.myDetails, Icons.Rounded.Badge, palette.secondaryAccent) {
            onNavigate(CadScreen.MY_DETAILS)
        },
        DashboardAction(strings.sos, Icons.Rounded.Warning, palette.sosRed) {
            onSendSos()
        },
        DashboardAction(strings.logOut, Icons.AutoMirrored.Rounded.ExitToApp, palette.sosRed) {
            onLogout()
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Pinned Active Incident Hero Card
        if (activeIncident != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenActiveIncident() },
                colors = CardDefaults.cardColors(containerColor = palette.surface),
                border = BorderStroke(1.5.dp, palette.primaryAccent),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = palette.sosRed,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "P${activeIncident.priority}",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = activeIncident.sequenceNumber,
                                color = palette.primaryAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = activeIncident.responseType,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${activeIncident.address} (${activeIncident.crossStreet})",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = palette.primaryAccent
                    )
                }
            }
        }

        // 2x2 Primary Action Cards
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            primaryActions.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .height(112.dp)
                                .clickable { item.onClick() },
                            colors = CardDefaults.cardColors(containerColor = palette.surface),
                            border = BorderStroke(1.dp, palette.surfaceBorder),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                                if (item.badgeCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(palette.sosRed),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = item.badgeCount.toString(),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.Start
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(item.accent.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.title,
                                            tint = item.accent,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = item.title,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Compact 2-Column Secondary Action Rows
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            secondaryActions.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { item ->
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.surfaceBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { item.onClick() }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(item.accent.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.title,
                                        tint = item.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = item.title,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
