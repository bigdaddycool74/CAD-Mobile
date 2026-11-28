package com.emeres.mobilecad.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.theme.LocalCadPalette

@Composable
fun MapScreen(
    strings: CadStrings,
    incidents: List<ResponseIncident>,
    unitLat: Double,
    unitLng: Double,
    accuracyMeters: Float,
    altitudeMeters: Double,
    showPolygons: Boolean,
    bestRouteActive: Boolean,
    routeWaypoints: List<Pair<Double, Double>>,
    onTogglePolygons: () -> Unit,
    onStartBestRoute: () -> Unit,
    onStopRoute: () -> Unit,
    onRecalculateRoute: () -> Unit,
    onTriggerSosTest: () -> Unit
) {
    val palette = LocalCadPalette.current
    var zoom by remember { mutableStateOf(1.0f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var selectedPin by remember { mutableStateOf<ResponseIncident?>(incidents.firstOrNull { it.isActive }) }

    // Map projection helper centered around Montreal (45.52, -73.62)
    fun project(lat: Double, lng: Double, canvasSize: Size): Offset {
        val baseLat = 45.525
        val baseLng = -73.625
        val scale = 4200f * zoom
        val x = canvasSize.width / 2f + ((lng - baseLng).toFloat() * scale) + panOffset.x
        val y = canvasSize.height / 2f - ((lat - baseLat).toFloat() * scale * 1.35f) + panOffset.y
        return Offset(x, y)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.mapBlock)
    ) {
        // Interactive Pan/Zoom Vector Map Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        panOffset += dragAmount
                    }
                }
        ) {
            // Park area
            val parkTopLeft = project(45.545, -73.640, size)
            val parkBottomRight = project(45.520, -73.600, size)
            drawRect(
                color = palette.mapPark,
                topLeft = parkTopLeft,
                size = Size(
                    (parkBottomRight.x - parkTopLeft.x).coerceAtLeast(80f),
                    (parkBottomRight.y - parkTopLeft.y).coerceAtLeast(80f)
                )
            )

            // Street grid
            val step = 72f * zoom
            var gx = (panOffset.x % step)
            while (gx < size.width) {
                drawLine(palette.mapRoad, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 5f)
                gx += step
            }
            var gy = (panOffset.y % step)
            while (gy < size.height) {
                drawLine(palette.mapRoad, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 5f)
                gy += step
            }

            // Major arterial diagonal (Bd Décarie / Av Laurier)
            drawLine(
                color = palette.mapRoad,
                start = project(45.48, -73.68, size),
                end = project(45.59, -73.57, size),
                strokeWidth = 14f * zoom
            )

            // Dynamic Hot-Zone Polygon
            if (showPolygons) {
                val p1 = project(45.588, -73.698, size)
                val p2 = project(45.592, -73.675, size)
                val p3 = project(45.576, -73.672, size)
                val p4 = project(45.574, -73.694, size)
                val poly = Path().apply {
                    moveTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    lineTo(p3.x, p3.y)
                    lineTo(p4.x, p4.y)
                    close()
                }
                drawPath(poly, color = palette.mapPolygonFill)
                drawPath(poly, color = palette.mapPolygonStroke, style = Stroke(width = 3f))
            }

            // Best Route Polyline
            if (bestRouteActive && routeWaypoints.size >= 2) {
                val routePath = Path()
                val first = project(routeWaypoints.first().first, routeWaypoints.first().second, size)
                routePath.moveTo(first.x, first.y)
                routeWaypoints.drop(1).forEach { (lat, lng) ->
                    val pt = project(lat, lng, size)
                    routePath.lineTo(pt.x, pt.y)
                }
                drawPath(
                    path = routePath,
                    color = palette.mapRoute,
                    style = Stroke(width = 8f, cap = StrokeCap.Round)
                )
            }

            // Incident Pins
            incidents.forEach { inc ->
                val pt = project(inc.lat, inc.lng, size)
                val pinColor = when {
                    inc.isActive -> palette.sosRed
                    inc.priority == 1 -> palette.assignOrange
                    else -> palette.statusAmber
                }
                drawCircle(color = Color.White, radius = 16f, center = pt)
                drawCircle(color = pinColor, radius = 12f, center = pt)
            }

            // Unit GPS Position Marker
            val unitPt = project(unitLat, unitLng, size)
            drawCircle(color = palette.primaryAccent.copy(alpha = 0.22f), radius = 32f, center = unitPt)
            drawCircle(color = Color.White, radius = 15f, center = unitPt)
            drawCircle(color = palette.primaryAccent, radius = 11f, center = unitPt)
        }

        // Top-left Zoom & Telemetry Pill
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = palette.surface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.surfaceBorder)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(0.5f) }) {
                        Icon(Icons.Default.Remove, contentDescription = "Zoom Out", tint = palette.textPrimary)
                    }
                    Text("${(zoom * 100).toInt()}%", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    IconButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(3.0f) }) {
                        Icon(Icons.Default.Add, contentDescription = "Zoom In", tint = palette.textPrimary)
                    }
                }
            }

            Surface(
                color = palette.surface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.surfaceBorder)
            ) {
                Text(
                    text = "GPS ${unitLat.toString().take(7)}, ${unitLng.toString().take(8)} • ±${accuracyMeters}m • Alt ${altitudeMeters}m",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // Top-right Map Layer & Test SOS Controls
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = if (showPolygons) palette.primaryAccent else palette.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    onClick = onTogglePolygons
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Layers,
                            contentDescription = null,
                            tint = if (showPolygons) Color.White else palette.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.polygonsToggle,
                            color = if (showPolygons) Color.White else palette.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Button(
                    onClick = onTriggerSosTest,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.sosRed),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.triggerSosTest, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            IconButton(
                onClick = { panOffset = Offset.Zero; zoom = 1.0f },
                modifier = Modifier
                    .size(42.dp)
                    .background(palette.surface, CircleShape)
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "Center", tint = palette.primaryAccent)
            }
        }

        // Bottom Best Route Banner + Selected Incident Card
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (selectedPin != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surface.copy(alpha = 0.96f)),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedPin!!.sequenceNumber} • ${selectedPin!!.responseType}",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = selectedPin!!.address,
                                color = palette.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!bestRouteActive) {
                    Button(
                        onClick = onStartBestRoute,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.secondaryAccent)
                    ) {
                        Icon(Icons.Default.Directions, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.bestRoute, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                } else {
                    Button(
                        onClick = onStopRoute,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.sosRed)
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.stopRoute, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onRecalculateRoute,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.recalculate, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
