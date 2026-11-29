package com.emeres.mobilecad.platform

import kotlinx.cinterop.ExperimentalForeignApi
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthentication
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthenticationWithBiometrics
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@OptIn(ExperimentalForeignApi::class)
actual object PlatformBiometricAuth {
    actual fun isBiometricAvailable(): Boolean = runCatching {
        val ctx = LAContext()
        ctx.canEvaluatePolicy(LAPolicyDeviceOwnerAuthenticationWithBiometrics, error = null) ||
            ctx.canEvaluatePolicy(LAPolicyDeviceOwnerAuthentication, error = null)
    }.getOrDefault(false)

    actual fun authenticate(
        reason: String,
        onResult: (success: Boolean, errorMessage: String?) -> Unit
    ) {
        try {
            val ctx = LAContext()
            val policy = if (ctx.canEvaluatePolicy(LAPolicyDeviceOwnerAuthenticationWithBiometrics, error = null)) {
                LAPolicyDeviceOwnerAuthenticationWithBiometrics
            } else if (ctx.canEvaluatePolicy(LAPolicyDeviceOwnerAuthentication, error = null)) {
                LAPolicyDeviceOwnerAuthentication
            } else {
                onResult(false, "Face ID / Biometrics unavailable on this device")
                return
            }
            ctx.evaluatePolicy(policy, localizedReason = reason) { success, error ->
                dispatch_async(dispatch_get_main_queue()) {
                    onResult(success, error?.localizedDescription)
                }
            }
        } catch (t: Throwable) {
            onResult(false, t.message ?: "Biometric authentication failed")
        }
    }
}
