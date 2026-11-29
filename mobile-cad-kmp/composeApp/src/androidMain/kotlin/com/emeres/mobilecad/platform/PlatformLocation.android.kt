package com.emeres.mobilecad.platform

actual object PlatformLocationService {
    actual fun startLiveUpdates(onLocation: (DeviceLocationReading) -> Unit) {}
    actual fun stopLiveUpdates() {}
    actual fun requestSingleDeviceLocation(onResult: (DeviceLocationReading?) -> Unit) {
        onResult(DeviceLocationReading(45.5135, -73.6161, 6.0f, null))
    }
    actual fun geocodeAddress(address: String, onResult: (Pair<Double, Double>?) -> Unit) {
        onResult(45.5285 to -73.5842)
    }

    actual fun reverseGeocode(lat: Double, lng: Double, onResult: (String?) -> Unit) {
        onResult("1420 Boul. de la Concorde E, Laval, QC")
    }

    actual fun searchAddressSuggestions(query: String, onResults: (List<AddressSuggestion>) -> Unit) {
        onResults(emptyList())
    }

    actual fun setKeepScreenAwake(enabled: Boolean) {}
}
