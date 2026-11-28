package com.emeres.mobilecad.platform

import platform.Foundation.NSUserDefaults

actual object AppStorage {
    actual fun getString(key: String): String? =
        NSUserDefaults.standardUserDefaults.stringForKey(key)

    actual fun putString(key: String, value: String) {
        NSUserDefaults.standardUserDefaults.setObject(value, forKey = key)
        NSUserDefaults.standardUserDefaults.synchronize()
    }
}
