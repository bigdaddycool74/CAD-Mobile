package com.emeres.mobilecad.platform

data class DeviceLocationReading(
    val lat: Double,
    val lng: Double,
    val accuracyMeters: Float,
    val headingDegrees: Float? = null
)

data class AddressSuggestion(
    val title: String,
    val subtitle: String
) {
    val fullAddress: String
        get() = if (subtitle.isBlank()) title else "$title, $subtitle"
}

expect object PlatformLocationService {
    fun startLiveUpdates(onLocation: (DeviceLocationReading) -> Unit)
    fun stopLiveUpdates()
    fun requestSingleDeviceLocation(onResult: (DeviceLocationReading?) -> Unit)
    fun geocodeAddress(address: String, onResult: (Pair<Double, Double>?) -> Unit)
    fun reverseGeocode(lat: Double, lng: Double, onResult: (String?) -> Unit)
    fun searchAddressSuggestions(query: String, onResults: (List<AddressSuggestion>) -> Unit)
    fun setKeepScreenAwake(enabled: Boolean)
}
