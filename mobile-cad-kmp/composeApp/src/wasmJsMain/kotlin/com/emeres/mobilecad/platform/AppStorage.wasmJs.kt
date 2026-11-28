package com.emeres.mobilecad.platform

import kotlinx.browser.window

actual object AppStorage {
    actual fun getString(key: String): String? = try {
        window.localStorage.getItem(key)
    } catch (_: Throwable) {
        null
    }

    actual fun putString(key: String, value: String) {
        try {
            window.localStorage.setItem(key, value)
        } catch (_: Throwable) {
        }
    }
}
