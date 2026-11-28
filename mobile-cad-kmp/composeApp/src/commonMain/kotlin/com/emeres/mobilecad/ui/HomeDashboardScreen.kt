package com.emeres.mobilecad.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.model.CadScreen
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.theme.LocalCadPalette

private data class DashboardTile(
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

    val tiles = listOf(
        DashboardTile(strings.responses, Icons.Default.NotificationsActive, Color(0xFF1D4ED8), assignedCount) {
            onNavigate(CadScreen.RESPONSES)
        },
        DashboardTile(strings.map, Icons.Default.Map, Color(0xFF15803D)) {
            onNavigate(CadScreen.MAP)
        },
        DashboardTile(strings.myUnits, Icons.Default.Groups, Color(0xFF334155)) {
            onNavigate(CadScreen.UNITS)
        },
        DashboardTile(strings.chat, Icons.AutoMirrored.Filled.Chat, Color(0xFF0284C7), unreadChatCount) {
            onNavigate(CadScreen.CHAT)
        },
        DashboardTile(strings.myDetails, Icons.Default.Badge, Color(0xFF475569)) {
            onNavigate(CadScreen.MY_DETAILS)
        },
        DashboardTile(strings.proximity, Icons.Default.Radar, Color(0xFFD97706)) {
            onNavigate(CadScreen.PROXIMITY)
        },
        DashboardTile(strings.sos, Icons.Default.Warning, palette.sosRed) {
            onSendSos()
        },
        DashboardTile(strings.createResponse, Icons.Default.AddAlert, Color(0xFFEA580C)) {
            onNavigate(CadScreen.SIA)
        },
        DashboardTile(strings.queries, Icons.Default.Search, Color(0xFF6D28D9)) {
            onNavigate(CadScreen.QUERIES)
        },
        DashboardTile(strings.logOut, Icons.AutoMirrored.Filled.ExitToApp, Color(0xFFB91C1C)) {
            onLogout()
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(14.dp)
    ) {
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
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${activeIncident.sequenceNumber} • ${activeIncident.responseType}",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${activeIncident.address} (${activeIncident.crossStreet})",
                            color = palette.textSecondary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = palette.primaryAccent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = strings.tabDetails.uppercase(),
                            color = palette.primaryAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 148.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(tiles) { tile ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp)
                        .clickable { tile.onClick() },
                    colors = CardDefaults.cardColors(containerColor = palette.surface),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                        if (tile.badgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(palette.sosRed),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tile.badgeCount.toString(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tile.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tile.icon,
                                    contentDescription = tile.title,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = tile.title.uppercase(),
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
