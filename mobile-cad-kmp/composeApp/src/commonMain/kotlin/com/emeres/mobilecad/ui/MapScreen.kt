package com.emeres.mobilecad.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.model.NavigationPreference
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.platform.PlatformMapView
import com.emeres.mobilecad.platform.openExternalNavigation
import com.emeres.mobilecad.platform.resolveNavigationApp
import com.emeres.mobilecad.theme.LocalCadPalette

private fun formatMapElapsed(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    val mStr = if (mins < 10) "0$mins" else "$mins"
    val sStr = if (secs < 10) "0$secs" else "$secs"
    return "$mStr:$sStr"
}

@Composable
fun MapScreen(
    strings: CadStrings,
    incidents: List<ResponseIncident>,
    navigationPreference: NavigationPreference,
    unitLat: Double,
    unitLng: Double,
    accuracyMeters: Float,
    altitudeMeters: Double,
    elapsedTickerSeconds: Int,
    showPolygons: Boolean,
    bestRouteActive: Boolean,
    routeWaypoints: List<Pair<Double, Double>>,
    onTogglePolygons: () -> Unit,
    onStartBestRoute: () -> Unit,
    onStopRoute: () -> Unit,
    onRecalculateRoute: () -> Unit,
    onTriggerSosTest: () -> Unit,
    onShowToast: (String) -> Unit,
    onOpenDetails: (ResponseIncident) -> Unit,
    onOpenNotes: (ResponseIncident) -> Unit,
    onOpenUnits: (ResponseIncident) -> Unit
) {
    val palette = LocalCadPalette.current
    var zoomLevel by remember { mutableStateOf(13) }
    var centerTrigger by remember { mutableStateOf(0) }
    val selectedPin = remember(incidents) { incidents.firstOrNull { it.isActive } ?: incidents.firstOrNull() }
    var showNavChooser by remember { mutableStateOf(false) }

    fun executeDirectNavigation(inc: ResponseIncident) {
        if (bestRouteActive) {
            onStopRoute()
            return
        }
        val lat = inc.lat
        val lng = inc.lng
        when (resolveNavigationApp(navigationPreference)) {
            NavigationPreference.PLATFORM_DEFAULT, NavigationPreference.OSM_IN_APP -> onStartBestRoute()
            NavigationPreference.APPLE_MAPS -> {
                openExternalNavigation("maps://?daddr=$lat,$lng&dirflg=d")
                onShowToast("Launching Apple Maps ($lat, $lng)")
            }
            NavigationPreference.GOOGLE_MAPS -> {
                openExternalNavigation("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng")
                onShowToast("Launching Google Maps ($lat, $lng)")
            }
            NavigationPreference.WAZE -> {
                openExternalNavigation("https://waze.com/ul?ll=$lat,$lng&navigate=yes")
                onShowToast("Launching Waze ($lat, $lng)")
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed Map
        PlatformMapView(
            incidents = incidents,
            unitLat = unitLat,
            unitLng = unitLng,
            zoomLevel = zoomLevel,
            centerTrigger = centerTrigger,
            nightMode = palette.isNightMode,
            showPolygons = showPolygons,
            bestRouteActive = bestRouteActive,
            routeWaypoints = routeWaypoints,
            modifier = Modifier.fillMaxSize()
        )

        // Top-left subtle GPS telemetry pill (or active route turn banner)
        Surface(
            color = if (bestRouteActive) palette.primaryAccent else palette.surface.copy(alpha = 0.92f),
            shape = RoundedCornerShape(8.dp),
            border = if (bestRouteActive) null else BorderStroke(1.dp, palette.surfaceBorder),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            Text(
                text = if (bestRouteActive) {
                    "OSM ROUTE ACTIVE • ETA 4 MIN (2.1 KM) • TAP STOP TO CLEAR"
                } else {
                    "AVL ${unitLat.toString().take(7)}, ${unitLng.toString().take(8)} • ±${accuracyMeters}m • Z$zoomLevel"
                },
                color = if (bestRouteActive) Color.White else palette.textSecondary,
                fontSize = 11.sp,
                fontWeight = if (bestRouteActive) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
            )
        }

        // Circular floating controls in thumb zone
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MapFloatingCircleButton(
                icon = Icons.Rounded.Layers,
                contentDescription = "Layers",
                tint = if (showPolygons) Color.White else palette.textPrimary,
                containerColor = if (showPolygons) palette.primaryAccent else palette.surface,
                onClick = onTogglePolygons
            )
            MapFloatingCircleButton(
                icon = Icons.Rounded.MyLocation,
                contentDescription = "Locate Self",
                tint = palette.primaryAccent,
                containerColor = palette.surface,
                onClick = { zoomLevel = 13; centerTrigger++ }
            )
            MapFloatingCircleButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Zoom In",
                tint = palette.textPrimary,
                containerColor = palette.surface,
                onClick = { zoomLevel = (zoomLevel + 1).coerceAtMost(17) }
            )
            MapFloatingCircleButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Zoom Out",
                tint = palette.textPrimary,
                containerColor = palette.surface,
                onClick = { zoomLevel = (zoomLevel - 1).coerceAtLeast(10) }
            )
            MapFloatingCircleButton(
                icon = Icons.Rounded.Warning,
                contentDescription = "SOS Test",
                tint = Color.White,
                containerColor = palette.sosRed,
                onClick = onTriggerSosTest
            )
        }

        // Rounded Bottom Contextual Incident Sheet with 4 non-clipping chips
        if (selectedPin != null) {
            val priorityColor = when (selectedPin.priority) {
                1 -> palette.sosRed
                2 -> palette.statusAmber
                else -> palette.statusBlue
            }
            val elapsedStr = formatMapElapsed(selectedPin.elapsedSeconds + elapsedTickerSeconds)

            Surface(
                color = palette.surface.copy(alpha = 0.98f),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                border = BorderStroke(1.dp, palette.surfaceBorder),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                                color = priorityColor,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "P${selectedPin.priority}",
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
                                text = selectedPin.responseType,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = palette.primaryAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = elapsedStr,
                                color = palette.primaryAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Text(
                        text = "${selectedPin.address} • ${selectedPin.crossStreet}",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // 4 evenly-spaced chips: Details, Notes (N), Units, Navigate (or Stop Route)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MapQuickChip(
                            label = strings.tabDetails,
                            icon = Icons.Rounded.Info,
                            accent = palette.primaryAccent,
                            filled = false,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenDetails(selectedPin) }
                        )
                        MapQuickChip(
                            label = "${strings.tabNotes} (${selectedPin.notes.size})",
                            icon = Icons.AutoMirrored.Rounded.Notes,
                            accent = palette.secondaryAccent,
                            filled = false,
                            modifier = Modifier.weight(1.1f),
                            onClick = { onOpenNotes(selectedPin) }
                        )
                        MapQuickChip(
                            label = "Units",
                            icon = Icons.Rounded.Groups,
                            accent = palette.textPrimary,
                            filled = false,
                            modifier = Modifier.weight(0.9f),
                            onClick = { onOpenUnits(selectedPin) }
                        )
                        MapQuickChip(
                            label = if (bestRouteActive) strings.stopRoute else strings.navigate,
                            icon = if (bestRouteActive) Icons.Rounded.Stop else Icons.Rounded.Navigation,
                            accent = if (bestRouteActive) palette.sosRed else palette.primaryAccent,
                            filled = true,
                            modifier = Modifier.weight(1.15f),
                            onClick = { executeDirectNavigation(selectedPin) },
                            onLongClick = { showNavChooser = true }
                        )
                    }
                }
            }
        }
    }

    if (showNavChooser && selectedPin != null) {
        ExternalNavChooserDialog(
            incident = selectedPin,
            navigationPreference = navigationPreference,
            onUseInAppOsm = {
                onStartBestRoute()
                showNavChooser = false
            },
            onShowToast = onShowToast,
            onDismiss = { showNavChooser = false }
        )
    }
}

@Composable
private fun MapFloatingCircleButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    containerColor: Color,
    onClick: () -> Unit
) {
    val palette = LocalCadPalette.current
    Surface(
        color = containerColor,
        shape = CircleShape,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, palette.surfaceBorder),
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MapQuickChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    filled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val palette = LocalCadPalette.current
    Surface(
        color = if (filled) accent else palette.surfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = if (filled) null else BorderStroke(1.dp, palette.surfaceBorder),
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (filled) Color.White else accent,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                color = if (filled) Color.White else palette.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExternalNavChooserDialog(
    incident: ResponseIncident,
    navigationPreference: NavigationPreference,
    onUseInAppOsm: () -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalCadPalette.current
    val lat = incident.lat
    val lng = incident.lng

    val providers = listOf(
        Triple("Apple Maps", "maps://", "maps://?daddr=$lat,$lng&dirflg=d"),
        Triple("Google Maps", "google.com/maps", "https://www.google.com/maps/dir/?api=1&destination=$lat,$lng"),
        Triple("Waze", "waze.com", "https://waze.com/ul?ll=$lat,$lng&navigate=yes")
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = palette.surface),
            border = BorderStroke(1.dp, palette.surfaceBorder),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Navigation Options",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                Text(
                    text = "${incident.address} ($lat, $lng)",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
                HorizontalDivider(color = palette.surfaceBorder)

                Surface(
                    color = palette.primaryAccent.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, palette.primaryAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onUseInAppOsm() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("OpenStreetMap (In-App)", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(Modifier.width(6.dp))
                                Surface(color = palette.statusGreen, shape = RoundedCornerShape(4.dp)) {
                                    Text(
                                        text = if (resolveNavigationApp(navigationPreference) == NavigationPreference.OSM_IN_APP) "DEFAULT" else "FREE",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text("Free OSRM / OSM routing on map", color = palette.textSecondary, fontSize = 11.sp)
                        }
                        Icon(Icons.Rounded.Directions, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(20.dp))
                    }
                }

                providers.forEach { (name, domain, url) ->
                    Surface(
                        color = palette.surfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.surfaceBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                openExternalNavigation(url)
                                onShowToast("Launching $name ($lat, $lng)")
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(name, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(domain, color = palette.textSecondary, fontSize = 11.sp)
                            }
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}
