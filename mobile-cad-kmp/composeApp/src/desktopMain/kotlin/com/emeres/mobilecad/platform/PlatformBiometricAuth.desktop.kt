package com.emeres.mobilecad.platform

actual object PlatformBiometricAuth {
    actual fun isBiometricAvailable(): Boolean = true
    actual fun authenticate(
        reason: String,
        onResult: (success: Boolean, errorMessage: String?) -> Unit
    ) {
        onResult(true, null)
    }
}
