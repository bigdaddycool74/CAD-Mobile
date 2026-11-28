package com.emeres.mobilecad.platform

actual object AppStorage {
    private val mem = mutableMapOf<String, String>()

    actual fun getString(key: String): String? = mem[key]

    actual fun putString(key: String, value: String) {
        mem[key] = value
    }
}
