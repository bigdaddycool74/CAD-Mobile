package com.emeres.mobilecad.platform

actual object PlatformLocationService {
    actual fun startLiveUpdates(onLocation: (DeviceLocationReading) -> Unit) {
        // Simulator uses mock/geocoded AVL coordinates
    }

    actual fun stopLiveUpdates() {}

    actual fun requestSingleDeviceLocation(onResult: (DeviceLocationReading?) -> Unit) {
        onResult(DeviceLocationReading(45.5135, -73.6161, 6.0f, null))
    }

    actual fun geocodeAddress(address: String, onResult: (Pair<Double, Double>?) -> Unit) {
        onResult(resolveSimulatorAddress(address))
    }

    actual fun setKeepScreenAwake(enabled: Boolean) {}
}

private fun resolveSimulatorAddress(address: String): Pair<Double, Double> {
    val lower = address.lowercase()
    return when {
        "laurier" in lower -> 45.5285 to -73.5842
        "décarie" in lower || "decarie" in lower -> 45.4955 to -73.6532
        "laurentides" in lower -> 45.5882 to -73.6980
        "outremont" in lower -> 45.5135 to -73.6161
        else -> 45.5180 to -73.6010
    }
}
