package com.emeres.mobilecad.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreLocation.CLGeocoder
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.CLPlacemark
import platform.CoreLocation.kCLLocationAccuracyBestForNavigation
import platform.Foundation.NSError
import platform.MapKit.MKCoordinateRegionMakeWithDistance
import platform.MapKit.MKLocalSearch
import platform.MapKit.MKLocalSearchCompleter
import platform.MapKit.MKLocalSearchCompleterDelegateProtocol
import platform.MapKit.MKLocalSearchCompleterResultTypeAddress
import platform.MapKit.MKLocalSearchCompleterResultTypePointOfInterest
import platform.MapKit.MKLocalSearchCompletion
import platform.MapKit.MKLocalSearchRequest
import platform.MapKit.MKMapItem
import platform.UIKit.UIApplication
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@OptIn(ExperimentalForeignApi::class)
actual object PlatformLocationService {
    private var manager: CLLocationManager? = null
    private var liveCallback: ((DeviceLocationReading) -> Unit)? = null
    private var singleCallback: ((DeviceLocationReading?) -> Unit)? = null
    private var completer: MKLocalSearchCompleter? = null
    private var activeQuery: String = ""
    private var activeSearch: MKLocalSearch? = null
    private var suggestionsCallback: ((List<AddressSuggestion>) -> Unit)? = null

    private fun runFuzzyMapSearch(query: String) {
        activeSearch?.cancel()
        val center = manager?.location?.coordinate ?: CLLocationCoordinate2DMake(45.5285, -73.5842)
        val req = MKLocalSearchRequest().apply {
            naturalLanguageQuery = query
            region = MKCoordinateRegionMakeWithDistance(center, 50000.0, 50000.0)
        }
        val search = MKLocalSearch(request = req)
        activeSearch = search
        search.startWithCompletionHandler { response, _ ->
            if (activeQuery != query) return@startWithCompletionHandler
            val items = response?.mapItems?.mapNotNull { raw ->
                val mapItem = raw as? MKMapItem ?: return@mapNotNull null
                val pm = mapItem.placemark
                val title = (mapItem.name ?: pm.name)?.trim().orEmpty()
                val street = listOfNotNull(
                    pm.subThoroughfare?.takeIf { it.isNotBlank() },
                    pm.thoroughfare?.takeIf { it.isNotBlank() }
                ).joinToString(" ")
                val city = pm.locality?.takeIf { it.isNotBlank() }
                val subtitle = listOfNotNull(
                    street.takeIf { it.isNotBlank() && !title.equals(it, ignoreCase = true) },
                    city
                ).joinToString(", ")
                if (title.isNotEmpty()) AddressSuggestion(title = title, subtitle = subtitle) else null
            }?.take(6).orEmpty()
            dispatch_async(dispatch_get_main_queue()) {
                if (activeQuery == query) {
                    suggestionsCallback?.invoke(items)
                }
            }
        }
    }

    private class CompleterDelegate : NSObject(), MKLocalSearchCompleterDelegateProtocol {
        override fun completerDidUpdateResults(completer: MKLocalSearchCompleter) {
            val query = activeQuery
            val items = completer.results.mapNotNull { raw ->
                val item = raw as? MKLocalSearchCompletion ?: return@mapNotNull null
                val t = item.title.trim()
                val s = item.subtitle.trim()
                if (t.isNotEmpty()) AddressSuggestion(title = t, subtitle = s) else null
            }.take(6)
            dispatch_async(dispatch_get_main_queue()) {
                if (items.isNotEmpty()) {
                    suggestionsCallback?.invoke(items)
                } else if (query.length >= 3) {
                    runFuzzyMapSearch(query)
                } else {
                    suggestionsCallback?.invoke(emptyList())
                }
            }
        }

        override fun completer(completer: MKLocalSearchCompleter, didFailWithError: NSError) {
            val query = activeQuery
            dispatch_async(dispatch_get_main_queue()) {
                if (query.length >= 3) {
                    runFuzzyMapSearch(query)
                } else {
                    suggestionsCallback?.invoke(emptyList())
                }
            }
        }
    }

    private val completerDelegate = CompleterDelegate()

    private val delegate = object : NSObject(), CLLocationManagerDelegateProtocol {
        override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
            val loc = didUpdateLocations.lastOrNull() as? CLLocation ?: return
            val coords = loc.coordinate.useContents { latitude to longitude }
            val acc = loc.horizontalAccuracy.toFloat().coerceAtLeast(1f)
            val heading = if (loc.course >= 0.0) loc.course.toFloat() else null
            val reading = DeviceLocationReading(
                lat = coords.first,
                lng = coords.second,
                accuracyMeters = acc,
                headingDegrees = heading
            )
            dispatch_async(dispatch_get_main_queue()) {
                liveCallback?.invoke(reading)
                val single = singleCallback
                if (single != null) {
                    singleCallback = null
                    single(reading)
                }
            }
        }

        override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
            dispatch_async(dispatch_get_main_queue()) {
                val single = singleCallback
                if (single != null) {
                    singleCallback = null
                    single(null)
                }
            }
        }
    }

    private fun ensureManager(): CLLocationManager {
        val existing = manager
        if (existing != null) return existing
        val created = CLLocationManager().apply {
            desiredAccuracy = kCLLocationAccuracyBestForNavigation
            distanceFilter = 5.0
            this.delegate = this@PlatformLocationService.delegate
        }
        created.requestWhenInUseAuthorization()
        manager = created
        return created
    }

    actual fun startLiveUpdates(onLocation: (DeviceLocationReading) -> Unit) {
        liveCallback = onLocation
        val mgr = ensureManager()
        mgr.requestWhenInUseAuthorization()
        mgr.startUpdatingLocation()
        mgr.location?.let { loc ->
            val coords = loc.coordinate.useContents { latitude to longitude }
            val acc = loc.horizontalAccuracy.toFloat().coerceAtLeast(1f)
            val heading = if (loc.course >= 0.0) loc.course.toFloat() else null
            onLocation(DeviceLocationReading(coords.first, coords.second, acc, heading))
        }
    }

    actual fun stopLiveUpdates() {
        liveCallback = null
        manager?.stopUpdatingLocation()
    }

    actual fun requestSingleDeviceLocation(onResult: (DeviceLocationReading?) -> Unit) {
        val mgr = ensureManager()
        mgr.requestWhenInUseAuthorization()
        val cached = mgr.location
        if (cached != null) {
            val coords = cached.coordinate.useContents { latitude to longitude }
            val acc = cached.horizontalAccuracy.toFloat().coerceAtLeast(1f)
            val heading = if (cached.course >= 0.0) cached.course.toFloat() else null
            onResult(DeviceLocationReading(coords.first, coords.second, acc, heading))
        }
        singleCallback = onResult
        mgr.requestLocation()
    }

    actual fun geocodeAddress(address: String, onResult: (Pair<Double, Double>?) -> Unit) {
        if (address.isBlank()) {
            onResult(null)
            return
        }
        CLGeocoder().geocodeAddressString(address) { placemarks, _ ->
            val first = placemarks?.firstOrNull() as? CLPlacemark
            val coords = first?.location?.coordinate?.useContents { latitude to longitude }
            if (coords != null) {
                dispatch_async(dispatch_get_main_queue()) { onResult(coords) }
            } else {
                dispatch_async(dispatch_get_main_queue()) {
                    val req = MKLocalSearchRequest().apply {
                        naturalLanguageQuery = address
                        val center = manager?.location?.coordinate ?: CLLocationCoordinate2DMake(45.5285, -73.5842)
                        region = MKCoordinateRegionMakeWithDistance(center, 50000.0, 50000.0)
                    }
                    MKLocalSearch(request = req).startWithCompletionHandler { response, _ ->
                        val item = response?.mapItems?.firstOrNull() as? MKMapItem
                        val poiCoords = item?.placemark?.location?.coordinate?.useContents { latitude to longitude }
                        dispatch_async(dispatch_get_main_queue()) { onResult(poiCoords) }
                    }
                }
            }
        }
    }

    actual fun reverseGeocode(lat: Double, lng: Double, onResult: (String?) -> Unit) {
        val location = CLLocation(latitude = lat, longitude = lng)
        CLGeocoder().reverseGeocodeLocation(location) { placemarks, _ ->
            dispatch_async(dispatch_get_main_queue()) {
                val pm = placemarks?.firstOrNull() as? CLPlacemark
                if (pm == null) {
                    onResult(null)
                    return@dispatch_async
                }
                val street = listOfNotNull(
                    pm.subThoroughfare?.takeIf { it.isNotBlank() },
                    pm.thoroughfare?.takeIf { it.isNotBlank() }
                ).joinToString(" ").ifBlank { pm.name?.takeIf { it.isNotBlank() } }
                val city = pm.locality?.takeIf { it.isNotBlank() }
                val province = pm.administrativeArea?.takeIf { it.isNotBlank() }
                val formatted = listOfNotNull(street, city, province).joinToString(", ")
                onResult(formatted.ifBlank { null })
            }
        }
    }

    actual fun searchAddressSuggestions(query: String, onResults: (List<AddressSuggestion>) -> Unit) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            activeQuery = ""
            onResults(emptyList())
            return
        }
        activeQuery = trimmed
        suggestionsCallback = onResults
        dispatch_async(dispatch_get_main_queue()) {
            try {
                val center = manager?.location?.coordinate ?: CLLocationCoordinate2DMake(45.5285, -73.5842)
                val c = completer ?: MKLocalSearchCompleter().apply {
                    this.delegate = completerDelegate
                    this.resultTypes = MKLocalSearchCompleterResultTypeAddress or MKLocalSearchCompleterResultTypePointOfInterest
                    completer = this
                }
                c.region = MKCoordinateRegionMakeWithDistance(center, 50000.0, 50000.0)
                c.queryFragment = trimmed
            } catch (_: Throwable) {
                runFuzzyMapSearch(trimmed)
            }
        }
    }

    actual fun setKeepScreenAwake(enabled: Boolean) {
        dispatch_async(dispatch_get_main_queue()) {
            UIApplication.sharedApplication.idleTimerDisabled = enabled
        }
    }
}