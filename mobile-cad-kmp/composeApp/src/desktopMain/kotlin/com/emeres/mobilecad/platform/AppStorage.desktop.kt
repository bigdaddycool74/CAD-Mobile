package com.emeres.mobilecad.platform

import java.util.prefs.Preferences

actual object AppStorage {
    private val prefs: Preferences = Preferences.userRoot().node("com.emeres.mobilecad")

    actual fun getString(key: String): String? = prefs.get(key, null)

    actual fun putString(key: String, value: String) {
        prefs.put(key, value)
        prefs.flush()
    }
}
