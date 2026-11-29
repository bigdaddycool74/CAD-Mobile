package com.emeres.mobilecad.platform

data class DeviceLocationReading(
    val lat: Double,
    val lng: Double,
    val accuracyMeters: Float,
    val headingDegrees: Float? = null
)

expect object PlatformLocationService {
    fun startLiveUpdates(onLocation: (DeviceLocationReading) -> Unit)
    fun stopLiveUpdates()
    fun requestSingleDeviceLocation(onResult: (DeviceLocationReading?) -> Unit)
    fun geocodeAddress(address: String, onResult: (Pair<Double, Double>?) -> Unit)
    fun setKeepScreenAwake(enabled: Boolean)
}
