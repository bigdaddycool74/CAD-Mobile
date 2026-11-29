package com.emeres.mobilecad.platform

expect object PlatformBiometricAuth {
    fun isBiometricAvailable(): Boolean
    fun authenticate(
        reason: String,
        onResult: (success: Boolean, errorMessage: String?) -> Unit
    )
}
