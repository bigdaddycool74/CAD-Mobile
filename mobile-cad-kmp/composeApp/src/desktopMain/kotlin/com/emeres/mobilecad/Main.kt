package com.emeres.mobilecad

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.delay

fun main() {
    if (System.getProperty("skiko.renderApi") == null) {
        System.setProperty("skiko.renderApi", "SOFTWARE")
    }

    application {
        val windowState = rememberWindowState(
            size = DpSize(402.dp, 874.dp + SIM_BAR_HEIGHT),
            position = WindowPosition(Alignment.Center)
        )
        var preset by remember { mutableStateOf(DEVICE_PRESETS[0]) }
        var landscape by remember { mutableStateOf(false) }
        LaunchedEffect(preset, landscape) {
            val w = if (landscape) preset.height else preset.width
            val h = if (landscape) preset.width else preset.height
            windowState.size = DpSize(w.dp, h.dp + SIM_BAR_HEIGHT)
        }
        var bringToFront by remember { mutableStateOf(true) }

        Window(
            onCloseRequest = ::exitApplication,
            title = "Mobile CAD Simulator (Build ${BuildVersion.VERSION})",
            state = windowState,
            alwaysOnTop = bringToFront
        ) {
            LaunchedEffect(Unit) {
                window.isVisible = true
                window.toFront()
                window.requestFocus()
                println("SIMULATOR_WINDOW_READY bounds=${window.bounds} isShowing=${window.isShowing} renderApi=${System.getProperty("skiko.renderApi")}")
                System.out.flush()
                delay(800L)
                bringToFront = false
            }

            Column(Modifier.fillMaxSize()) {
                SimulatorBar(preset, { preset = it }, landscape, { landscape = !landscape })
                Box(Modifier.weight(1f).fillMaxWidth().padding(top = if (preset.isTablet) 24.dp else 59.dp, bottom = if (preset.isTablet) 20.dp else 34.dp)) {
                    MobileCadApp()
                }
            }
        }
    }
}


private val SIM_BAR_HEIGHT = 40.dp

private data class DevicePreset(val name: String, val width: Int, val height: Int, val isTablet: Boolean)

private val DEVICE_PRESETS = listOf(
    DevicePreset("iPhone 16 Pro", 402, 874, false),
    DevicePreset("iPhone 16 Pro Max", 440, 956, false),
    DevicePreset("iPad mini", 744, 1133, true),
    DevicePreset("iPad Pro 11\"", 834, 1194, true),
)

@Composable
private fun SimulatorBar(
    preset: DevicePreset,
    onPreset: (DevicePreset) -> Unit,
    landscape: Boolean,
    onToggle: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().height(SIM_BAR_HEIGHT).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box {
            TextButton(onClick = { expanded = true }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text("${preset.name} ?", maxLines = 1)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DEVICE_PRESETS.forEach {
                    DropdownMenuItem(text = { Text(it.name) }, onClick = { onPreset(it); expanded = false })
                }
            }
        }
        TextButton(onClick = onToggle, contentPadding = PaddingValues(horizontal = 8.dp)) {
            Text(if (landscape) "Landscape" else "Portrait", maxLines = 1)
        }
    }
}
