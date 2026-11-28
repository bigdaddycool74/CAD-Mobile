package com.emeres.mobilecad.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
    nightMode: Boolean,
    resourceId: String,
    username: String,
    activeIncidentSeq: String?,
    isConnected: Boolean,
    unitStatus: ResourceStatus,
    unreadSosCount: Int,
    onHomeClick: () -> Unit,
    onToggleNightMode: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSosBadgeClick: () -> Unit,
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Home + UnitID[User] + Active Incident + Connection Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onHomeClick,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = strings.home,
                        tint = palette.topBarText
                    )
                }

                Spacer(Modifier.width(10.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "$resourceId[$username]",
                            color = palette.topBarText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        if (activeIncidentSeq != null) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = activeIncidentSeq,
                                    color = palette.topBarText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isConnected) palette.statusGreen else palette.statusAmber)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isConnected) strings.connected else strings.reconnecting,
                            color = palette.topBarText.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Right: SOS Badge, Lang, Night Mode, Large Status Selector
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // SOS Badge (clickable to trigger/open SOS)
                Surface(
                    color = if (unreadSosCount > 0) palette.sosRed else Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.clickable { onSosBadgeClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "SOS",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        if (unreadSosCount > 0) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "$unreadSosCount",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // EN / FR Toggle
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.clickable { onToggleLanguage() }
                ) {
                    Text(
                        text = if (isFrench) "FR" else "EN",
                        color = palette.topBarText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }

                // Day / Night Toggle
                IconButton(
                    onClick = onToggleNightMode,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (nightMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = "Night Mode",
                        tint = palette.topBarText
                    )
                }

                // Large Clickable Resource Status Selector
                Box {
                    Surface(
                        color = statusColor,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.clickable { statusMenuOpen = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = unitStatus.label(isFrench).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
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
    }
}
