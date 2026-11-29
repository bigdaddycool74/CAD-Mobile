package com.emeres.mobilecad.platform

import com.emeres.mobilecad.BuildVersion
import platform.Foundation.NSBundle

actual fun getAppVersionName(): String {
    val shortVersion = NSBundle.mainBundle.infoDictionary?.get("CFBundleShortVersionString") as? String
    return if (!shortVersion.isNullOrBlank()) shortVersion else BuildVersion.FULL_VERSION
}
