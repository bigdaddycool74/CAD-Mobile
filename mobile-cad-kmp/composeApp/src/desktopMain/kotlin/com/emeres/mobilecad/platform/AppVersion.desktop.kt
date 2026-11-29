package com.emeres.mobilecad.platform

import com.emeres.mobilecad.BuildVersion

actual fun getAppVersionName(): String = BuildVersion.FULL_VERSION
