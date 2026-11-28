package com.emeres.mobilecad.platform

expect object AppStorage {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
}
