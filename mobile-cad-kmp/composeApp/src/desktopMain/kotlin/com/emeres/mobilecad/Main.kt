package com.emeres.mobilecad

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
            width = 1024.dp,
            height = 768.dp,
            position = WindowPosition(Alignment.Center)
        )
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

            MobileCadApp()
        }
    }
}
