package com.emeres.mobilecad

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Mobile CAD Simulator (Build ${BuildVersion.VERSION})",
        state = rememberWindowState(width = 1120.dp, height = 780.dp)
    ) {
        MobileCadApp()
    }
}
