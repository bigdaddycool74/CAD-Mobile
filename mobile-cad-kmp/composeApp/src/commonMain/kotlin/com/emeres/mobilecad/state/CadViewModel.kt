package com.emeres.mobilecad.state

import com.emeres.mobilecad.data.AvlRepository
import com.emeres.mobilecad.data.CadBusRepository
import com.emeres.mobilecad.data.GisRepository
import com.emeres.mobilecad.data.MockAvlRepository
import com.emeres.mobilecad.data.MockCadBusRepository
import com.emeres.mobilecad.data.MockGisRepository
import com.emeres.mobilecad.data.defaultSosAlert
import com.emeres.mobilecad.data.secondarySosAlert
import com.emeres.mobilecad.data.tertiarySosAlert
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.i18n.CadDictionary
import com.emeres.mobilecad.i18n.CadSync
import com.emeres.mobilecad.model.CachedBiometricSession
import com.emeres.mobilecad.model.CadScreen
import com.emeres.mobilecad.model.DeliveryReceiptStatus
import com.emeres.mobilecad.model.DroppedMapPin
import com.emeres.mobilecad.model.FleetUnitMarker
import com.emeres.mobilecad.model.HomeMode
import com.emeres.mobilecad.model.HospitalFacility
import com.emeres.mobilecad.model.LocationSource
import com.emeres.mobilecad.model.MsiQueryResult
import com.emeres.mobilecad.model.NavigationPreference
import com.emeres.mobilecad.model.OfflineSyncActionType
import com.emeres.mobilecad.model.PlatformLine
import com.emeres.mobilecad.model.QueuedCadEvent
import com.emeres.mobilecad.model.ResourceStatus
import com.emeres.mobilecad.model.ResponseDetailTab
import com.emeres.mobilecad.model.ResponseFilter
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.model.ServerConfig
import com.emeres.mobilecad.model.ShiftLogEntry
import com.emeres.mobilecad.model.ShiftLogKind
import com.emeres.mobilecad.model.SosAlert
import com.emeres.mobilecad.model.TacticalLayerConfig
import com.emeres.mobilecad.model.ThemePreference
import com.emeres.mobilecad.model.UnitReadReceipt
import com.emeres.mobilecad.model.VoiceGuidanceMode
import com.emeres.mobilecad.platform.AppStorage
import com.emeres.mobilecad.platform.PlatformBiometricAuth
import com.emeres.mobilecad.platform.PlatformChatAudio
import com.emeres.mobilecad.platform.PlatformLocationService
import com.emeres.mobilecad.platform.PlatformVoiceGuidance
import com.emeres.mobilecad.ui.UnitAgency
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class CadUiState(
    val isLoggedIn: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.FOLLOW_DEVICE,
    val homeMode: HomeMode = HomeMode.CALLS_CENTRIC,
    val navigationPreference: NavigationPreference = NavigationPreference.PLATFORM_DEFAULT,
    val language: AppLanguage = AppLanguage.EN,
    val dictionaryRevision: Int = 0,
    val isRtlLocale: Boolean = false,
    val currentScreen: CadScreen = CadScreen.RESPONSES,
    val returnToTab: CadScreen = CadScreen.RESPONSES,
    val selectedDetailTab: ResponseDetailTab = ResponseDetailTab.DETAILS,
    val selectedFilter: ResponseFilter = ResponseFilter.MY_RESPONSES,
    val selectedIncidentSeq: String? = "260511-0002",
    val username: String = "mobile1",
    val role: String = "Mobile CCS",
    val resourceId: String = "AMB1",
    val vehicleId: String = "VEH-401",
    val unitStatus: ResourceStatus = ResourceStatus.DISPATCHED,
    val vehicleAgency: UnitAgency = UnitAgency.EMS,
    val locationSource: LocationSource = LocationSource.LIVE_GPS,
    val simulatedAddress: String = "1000 Av Laurier E, Montréal, QC",
    val voiceGuidanceMode: VoiceGuidanceMode = VoiceGuidanceMode.AUTO_DEVICE,
    val voiceMuted: Boolean = false,
    val unitHeadingDegrees: Float = 0f,
    val liveAccuracyMeters: Float? = null,
    val serverConfig: ServerConfig = ServerConfig(),
    val cachedBiometricSession: CachedBiometricSession? = null,
    val biometricAvailable: Boolean = PlatformBiometricAuth.isBiometricAvailable(),
    val showServerSettings: Boolean = false,
    val showLoginSettingsModal: Boolean = false,
    val showConfirmSendSos: Boolean = false,
    val activeSosAlerts: List<SosAlert> = listOf(defaultSosAlert(), secondarySosAlert(), tertiarySosAlert()),
    val showSosModal: Boolean = false,
    val activeSosIndex: Int = 0,
    val activeSosChatThreadId: String? = null,
    val activeSosChatEtaMinutes: Int = 4,
    val unreadSosCount: Int = 3,
    val showPolygons: Boolean = true,
    val showMapGpsTelemetry: Boolean = false,
    val layerConfig: TacticalLayerConfig = TacticalLayerConfig.defaultForUnit("AMB1"),
    val bestRouteActive: Boolean = false,
    val routeWaypoints: List<Pair<Double, Double>> = emptyList(),
    val activeRouteTitle: String? = null,
    val activeRouteAddress: String? = null,
    val droppedMapPin: DroppedMapPin? = null,
    val msiResults: List<MsiQueryResult> = emptyList(),
    val selectedChatThreadId: String? = null,
    val elapsedTickerSeconds: Int = 0,
    val simulateDeadZone: Boolean = false,
    val syncedEventCount: Int = 14,
    val lastSyncedTime: String = "14:30",
    val offlineQueue: List<QueuedCadEvent> = emptyList(),
    val shiftLogEntries: List<ShiftLogEntry> = defaultShiftLogEntries("AMB1"),
    val shiftCallsHandled: Int = 3,
    val shiftDistanceKm: Double = 42.6,
    val toastMessage: String? = null
)

fun defaultShiftLogEntries(unitId: String): List<ShiftLogEntry> = listOf(
    ShiftLogEntry(
        id = "SL-1",
        timestamp = "07:02:11",
        epochMillis = 1764417731000L,
        title = "Logged In & Available (Laval North Sector)",
        subtitle = "Unit $unitId • Vehicle AVL Sync Active",
        kind = ShiftLogKind.LOGIN
    ),
    ShiftLogEntry(
        id = "SL-2",
        timestamp = "08:15:04",
        epochMillis = 1764422104000L,
        title = "Dispatched #260511-0001",
        subtitle = "P2 • Chest Pain • 450 Boul. St-Martin O",
        kind = ShiftLogKind.DISPATCH
    ),
    ShiftLogEntry(
        id = "SL-3",
        timestamp = "08:16:18 → 08:23:42 → 08:54:09",
        epochMillis = 1764424449000L,
        title = "En Route → On Scene → Cleared",
        subtitle = "Transferred to Hôpital Cité-de-la-Santé • Disp: Transported",
        kind = ShiftLogKind.CLEAR
    ),
    ShiftLogEntry(
        id = "SL-4",
        timestamp = "13:33:27",
        epochMillis = 1764441207000L,
        title = "Dispatched #260511-0002",
        subtitle = "P1 • Accident avec blessé • 1000 Av Laurier E",
        kind = ShiftLogKind.DISPATCH
    )
)

class CadViewModel(
    val cadBus: CadBusRepository = MockCadBusRepository(),
    val avl: AvlRepository = MockAvlRepository(),
    val gis: GisRepository = MockGisRepository()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    private fun loadSavedState(): CadUiState {
        val savedTheme = AppStorage.getString("pref_theme")?.let {
            runCatching { ThemePreference.valueOf(it) }.getOrNull()
        } ?: ThemePreference.FOLLOW_DEVICE
        val savedHomeMode = AppStorage.getString("pref_home_mode")?.let {
            runCatching { HomeMode.valueOf(it) }.getOrNull()
        } ?: HomeMode.CALLS_CENTRIC
        val savedNav = AppStorage.getString("pref_nav")?.let {
            runCatching { NavigationPreference.valueOf(it) }.getOrNull()
        } ?: NavigationPreference.PLATFORM_DEFAULT
        val savedLang = AppStorage.getString("pref_lang")?.let {
            runCatching { AppLanguage.valueOf(it) }.getOrNull()
        } ?: AppLanguage.EN
        val savedVehicleAgency = AppStorage.getString("pref_vehicle_agency")?.let {
            runCatching { UnitAgency.valueOf(it) }.getOrNull()
        } ?: UnitAgency.EMS
        val savedLocationSource = AppStorage.getString("pref_location_source")?.let {
            runCatching { LocationSource.valueOf(it) }.getOrNull()
        } ?: LocationSource.LIVE_GPS
        val savedSimulatedAddress = AppStorage.getString("pref_simulated_address")
            ?: "1000 Av Laurier E, Montréal, QC"
        val savedVoiceMode = AppStorage.getString("pref_voice_mode")?.let {
            runCatching { VoiceGuidanceMode.valueOf(it) }.getOrNull()
        } ?: VoiceGuidanceMode.AUTO_DEVICE
        val savedShowGpsTelemetry = AppStorage.getString("pref_show_gps_telemetry")?.toBooleanStrictOrNull() ?: false
        val savedServer = AppStorage.getString("pref_server_config")?.let {
            runCatching { json.decodeFromString<ServerConfig>(it) }.getOrNull()
        } ?: ServerConfig()
        val savedSession = AppStorage.getString("cached_biometric_session")?.let {
            runCatching { json.decodeFromString<CachedBiometricSession>(it) }.getOrNull()
        }
        val landing = if (savedHomeMode == HomeMode.MAP_CENTRIC) CadScreen.MAP else CadScreen.RESPONSES
        CadDictionary.setLanguage(savedLang)
        CadDictionary.loadPersistedOverrides()
        return CadUiState(
            themePreference = savedTheme,
            homeMode = savedHomeMode,
            navigationPreference = savedNav,
            language = savedLang,
            dictionaryRevision = CadDictionary.revision,
            isRtlLocale = CadDictionary.isRtlLocale,
            vehicleAgency = savedVehicleAgency,
            layerConfig = TacticalLayerConfig.defaultForDiscipline(savedVehicleAgency.name),
            locationSource = savedLocationSource,
            simulatedAddress = savedSimulatedAddress,
            voiceGuidanceMode = savedVoiceMode,
            showMapGpsTelemetry = savedShowGpsTelemetry,
            currentScreen = landing,
            serverConfig = savedServer,
            cachedBiometricSession = savedSession,
            biometricAvailable = PlatformBiometricAuth.isBiometricAvailable()
        )
    }

    private val _uiState = MutableStateFlow(loadSavedState())
    val uiState: StateFlow<CadUiState> = _uiState.asStateFlow()

    val incidents = cadBus.incidents
    val units = cadBus.units
    val chatThreads = cadBus.chatThreads
    val isConnected = cadBus.isConnected
    val currentLat = avl.currentLat
    val currentLng = avl.currentLng
    val accuracyMeters = avl.accuracyMeters
    val altitudeMeters = avl.altitudeMeters

    private val _fleetUnits = MutableStateFlow(seedFleetAround(avl.currentLat.value, avl.currentLng.value))
    val fleetUnits: StateFlow<List<FleetUnitMarker>> = _fleetUnits.asStateFlow()
    private var fleetAnchorLat: Double = avl.currentLat.value
    private var fleetAnchorLng: Double = avl.currentLng.value

    private fun seedFleetAround(baseLat: Double, baseLng: Double): List<FleetUnitMarker> = listOf(
        FleetUnitMarker(
            unitId = "CAR10",
            agencyLabel = "Police Patrol (SPVM)",
            status = ResourceStatus.ON_SCENE,
            activeIncident = "260511-0002",
            crew = listOf("Ag. Tremblay", "Ag. Roy"),
            lat = baseLat + 0.0042,
            lng = baseLng + 0.0028,
            headingDegrees = 180f
        ),
        FleetUnitMarker(
            unitId = "POL24",
            agencyLabel = "Police Patrol (SPL)",
            status = ResourceStatus.AVAILABLE,
            activeIncident = null,
            crew = listOf("Ag. Bouchard", "Ag. Pelletier"),
            lat = baseLat - 0.0052,
            lng = baseLng + 0.0046,
            headingDegrees = 315f
        ),
        FleetUnitMarker(
            unitId = "ENG2",
            agencyLabel = "Fire Apparatus (SIM)",
            status = ResourceStatus.EN_ROUTE,
            activeIncident = "260511-0002",
            crew = listOf("Capt. Gagnon", "Lt. Côté", "Pomp. Lavoie"),
            lat = baseLat + 0.0010,
            lng = baseLng + 0.0066,
            headingDegrees = 270f
        ),
        FleetUnitMarker(
            unitId = "LAD4",
            agencyLabel = "Fire Ladder (SSIL)",
            status = ResourceStatus.AVAILABLE,
            activeIncident = null,
            crew = listOf("Lt. Bergeron", "Pomp. Morin"),
            lat = baseLat - 0.0048,
            lng = baseLng - 0.0058,
            headingDegrees = 15f
        ),
        FleetUnitMarker(
            unitId = "AMB3",
            agencyLabel = "Urgences-santé (EMS)",
            status = ResourceStatus.EN_ROUTE,
            activeIncident = "260511-0002",
            crew = listOf("P. Lefebvre", "M. Girard"),
            lat = baseLat + 0.0050,
            lng = baseLng - 0.0042,
            headingDegrees = 135f
        ),
        FleetUnitMarker(
            unitId = "AMB2",
            agencyLabel = "Urgences-santé (EMS)",
            status = ResourceStatus.AVAILABLE,
            activeIncident = null,
            crew = listOf("Agent2", "Jack Browne"),
            lat = baseLat - 0.0060,
            lng = baseLng - 0.0032,
            headingDegrees = 45f
        )
    )

    init {
        scope.launch {
            CadDictionary.hydrateFromResources()
            _uiState.update {
                it.copy(
                    dictionaryRevision = CadDictionary.revision,
                    isRtlLocale = CadDictionary.isRtlLocale
                )
            }
        }
        if (_uiState.value.locationSource == LocationSource.LIVE_GPS) {
            startLiveGpsTracking()
        }
        scope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { it.copy(elapsedTickerSeconds = it.elapsedTickerSeconds + 1) }
            }
        }
        // Smooth 2.5s AVL fleet telemetry updates along realistic street vectors
        scope.launch {
            var tick = 0
            while (true) {
                delay(2500L)
                tick += 1
                val curLat = avl.currentLat.value
                val curLng = avl.currentLng.value
                val movedFar = kotlin.math.abs(curLat - fleetAnchorLat) > 0.018 ||
                    kotlin.math.abs(curLng - fleetAnchorLng) > 0.018
                if (movedFar) {
                    fleetAnchorLat = curLat
                    fleetAnchorLng = curLng
                    _fleetUnits.value = seedFleetAround(curLat, curLng)
                } else {
                    val phase = (tick % 20)
                    val dir = if (phase < 10) 1.0 else -1.0
                    _fleetUnits.update { list ->
                        list.map { u ->
                            when (u.unitId) {
                                "ENG2" -> u.copy(
                                    lng = u.lng - 0.00024 * dir,
                                    lat = u.lat + 0.00004 * dir,
                                    headingDegrees = if (dir > 0) 280f else 100f
                                )
                                "AMB3" -> u.copy(
                                    lat = u.lat - 0.00018 * dir,
                                    lng = u.lng + 0.00018 * dir,
                                    headingDegrees = if (dir > 0) 135f else 315f
                                )
                                "AMB2" -> u.copy(
                                    lat = u.lat + 0.00016 * dir,
                                    lng = u.lng + 0.00014 * dir,
                                    headingDegrees = if (dir > 0) 40f else 220f
                                )
                                "POL24" -> u.copy(
                                    lat = u.lat + 0.00020 * dir,
                                    lng = u.lng - 0.00015 * dir,
                                    headingDegrees = if (dir > 0) 325f else 145f
                                )
                                "LAD4" -> u.copy(
                                    lat = u.lat + 0.00022 * dir,
                                    lng = u.lng + 0.00006 * dir,
                                    headingDegrees = if (dir > 0) 15f else 195f
                                )
                                else -> u // CAR10 is ON_SCENE
                            }
                        }
                    }
                }
            }
        }
    }

    private fun startLiveGpsTracking() {
        PlatformLocationService.startLiveUpdates { reading ->
            val prevLat = avl.currentLat.value
            val prevLng = avl.currentLng.value
            avl.updatePosition(reading.lat, reading.lng)
            val resolvedHeading = reading.headingDegrees?.takeIf { it.isFinite() && it >= 0f }
                ?: run {
                    val dLatRad = (reading.lat - prevLat) * kotlin.math.PI / 180.0
                    val dLngRad = (reading.lng - prevLng) * kotlin.math.PI / 180.0
                    val rLat1 = prevLat * kotlin.math.PI / 180.0
                    val rLat2 = reading.lat * kotlin.math.PI / 180.0
                    val a = kotlin.math.sin(dLatRad / 2.0) * kotlin.math.sin(dLatRad / 2.0) +
                        kotlin.math.cos(rLat1) * kotlin.math.cos(rLat2) *
                        kotlin.math.sin(dLngRad / 2.0) * kotlin.math.sin(dLngRad / 2.0)
                    val movedMeters = 6371000.0 * 2.0 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1.0 - a))
                    if (movedMeters > 2.5) {
                        val y = kotlin.math.sin(dLngRad) * kotlin.math.cos(rLat2)
                        val x = kotlin.math.cos(rLat1) * kotlin.math.sin(rLat2) -
                            kotlin.math.sin(rLat1) * kotlin.math.cos(rLat2) * kotlin.math.cos(dLngRad)
                        ((kotlin.math.atan2(y, x) * 180.0 / kotlin.math.PI + 360.0) % 360.0).toFloat()
                    } else {
                        null
                    }
                }
            _uiState.update {
                it.copy(
                    liveAccuracyMeters = reading.accuracyMeters,
                    unitHeadingDegrees = resolvedHeading ?: it.unitHeadingDegrees
                )
            }
        }
    }

    fun setThemePreference(pref: ThemePreference) {
        AppStorage.putString("pref_theme", pref.name)
        _uiState.update { it.copy(themePreference = pref) }
    }

    fun setHomeMode(mode: HomeMode) {
        AppStorage.putString("pref_home_mode", mode.name)
        _uiState.update { it.copy(homeMode = mode) }
    }

    fun setNavigationPreference(pref: NavigationPreference) {
        AppStorage.putString("pref_nav", pref.name)
        _uiState.update { it.copy(navigationPreference = pref) }
    }

    fun setLanguage(lang: AppLanguage) {
        AppStorage.putString("pref_lang", lang.name)
        CadDictionary.setLanguage(lang)
        _uiState.update {
            it.copy(
                language = lang,
                dictionaryRevision = CadDictionary.revision,
                isRtlLocale = CadDictionary.isRtlLocale
            )
        }
    }

    /**
     * Applies an agency Configurator JSON language pack at runtime, persisting
     * overrides in [AppStorage] (`pref_agency_dictionary_json`) and refreshing UI/RTL.
     */
    fun loadAgencyDictionary(jsonPayload: String): Boolean {
        val ok = CadSync.loadAgencyDictionary(jsonPayload)
        if (ok) {
            _uiState.update {
                it.copy(
                    dictionaryRevision = CadDictionary.revision,
                    isRtlLocale = CadDictionary.isRtlLocale
                )
            }
        }
        return ok
    }

    fun clearAgencyDictionary() {
        CadDictionary.clearAgencyDictionary()
        _uiState.update {
            it.copy(
                dictionaryRevision = CadDictionary.revision,
                isRtlLocale = CadDictionary.isRtlLocale
            )
        }
    }

    fun setVehicleAgency(agency: UnitAgency) {
        AppStorage.putString("pref_vehicle_agency", agency.name)
        _uiState.update {
            it.copy(
                vehicleAgency = agency,
                layerConfig = TacticalLayerConfig.defaultForDiscipline(agency.name)
            )
        }
    }

    fun setLocationSource(source: LocationSource) {
        AppStorage.putString("pref_location_source", source.name)
        _uiState.update { it.copy(locationSource = source) }
        if (source == LocationSource.LIVE_GPS) {
            startLiveGpsTracking()
        } else {
            PlatformLocationService.stopLiveUpdates()
        }
    }

    fun setSimulatedAddress(address: String) {
        AppStorage.putString("pref_simulated_address", address)
        _uiState.update { it.copy(simulatedAddress = address) }
    }

    fun applySimulatedAddress(address: String) {
        AppStorage.putString("pref_simulated_address", address)
        _uiState.update { it.copy(simulatedAddress = address) }
        PlatformLocationService.geocodeAddress(address) { coords ->
            if (coords != null) {
                avl.updatePosition(coords.first, coords.second)
                _uiState.update {
                    it.copy(
                        liveAccuracyMeters = 5f,
                        toastMessage = "Unit placed at $address"
                    )
                }
            } else {
                _uiState.update { it.copy(toastMessage = "Could not geocode address") }
            }
        }
    }

    fun locateDeviceGps() {
        PlatformLocationService.requestSingleDeviceLocation { reading ->
            if (reading != null) {
                avl.updatePosition(reading.lat, reading.lng)
                _uiState.update { state ->
                    val updatedSim = if (state.locationSource == LocationSource.SIMULATED) {
                        "${reading.lat.toString().take(7)}, ${reading.lng.toString().take(8)}"
                    } else {
                        state.simulatedAddress
                    }
                    state.copy(
                        simulatedAddress = updatedSim,
                        liveAccuracyMeters = reading.accuracyMeters,
                        unitHeadingDegrees = reading.headingDegrees ?: state.unitHeadingDegrees
                    )
                }
            }
        }
    }

    fun setVoiceGuidanceMode(mode: VoiceGuidanceMode) {
        AppStorage.putString("pref_voice_mode", mode.name)
        _uiState.update { it.copy(voiceGuidanceMode = mode) }
        if (mode == VoiceGuidanceMode.OFF) {
            PlatformVoiceGuidance.stop()
        }
    }

    fun toggleVoiceMute() {
        _uiState.update {
            val next = !it.voiceMuted
            if (next) PlatformVoiceGuidance.stop()
            it.copy(voiceMuted = next)
        }
    }

    fun toggleLanguage() {
        _uiState.update {
            val next = if (it.language == AppLanguage.EN) AppLanguage.FR else AppLanguage.EN
            AppStorage.putString("pref_lang", next.name)
            CadDictionary.setLanguage(next)
            it.copy(
                language = next,
                dictionaryRevision = CadDictionary.revision,
                isRtlLocale = CadDictionary.isRtlLocale
            )
        }
    }

    fun openServerSettings(open: Boolean) {
        _uiState.update { it.copy(showServerSettings = open) }
    }

    fun openLoginSettingsModal(open: Boolean) {
        _uiState.update { it.copy(showLoginSettingsModal = open) }
    }

    fun updateServerConfig(config: ServerConfig) {
        AppStorage.putString("pref_server_config", json.encodeToString(config))
        _uiState.update { it.copy(serverConfig = config) }
    }

    fun exportConfigJson(): String = json.encodeToString(_uiState.value.serverConfig)

    fun importConfigJson(raw: String): Boolean {
        return try {
            val parsed = json.decodeFromString<ServerConfig>(raw)
            _uiState.update { it.copy(serverConfig = parsed, toastMessage = "Config imported") }
            true
        } catch (_: Exception) {
            _uiState.update { it.copy(toastMessage = "Invalid JSON config") }
            false
        }
    }

    fun signInWithFaceId() {
        val session = _uiState.value.cachedBiometricSession
        if (session == null) {
            _uiState.update { it.copy(toastMessage = "Sign in with password once to enable Face ID") }
            return
        }
        PlatformBiometricAuth.authenticate(
            reason = "Unlock ${session.resourceId} (${session.username}) responder shift"
        ) { success, errorMsg ->
            if (success) {
                login(
                    username = session.username,
                    password = session.password,
                    role = session.role,
                    resourceId = session.resourceId,
                    vehicleId = session.vehicleId
                )
            } else if (!errorMsg.isNullOrBlank()) {
                _uiState.update { it.copy(toastMessage = errorMsg) }
            }
        }
    }

    fun login(username: String, password: String, role: String, resourceId: String, vehicleId: String) {
        if (username.isBlank() || resourceId.isBlank()) {
            _uiState.update { it.copy(toastMessage = "Username & Resource ID required") }
            return
        }
        val cleanUnit = resourceId.trim().uppercase()
        val cleanUser = username.trim()
        val cleanRole = role.ifBlank { "Mobile CCS" }
        val cleanVehicle = vehicleId.trim()
        val newSession = CachedBiometricSession(
            username = cleanUser,
            password = password,
            role = cleanRole,
            resourceId = cleanUnit,
            vehicleId = cleanVehicle
        )
        runCatching { AppStorage.putString("cached_biometric_session", json.encodeToString(newSession)) }
        cadBus.connectAndHandshake(_uiState.value.serverConfig, cleanUnit, cleanUser, cleanRole)
        val loginTs = currentShiftTimeLabel()
        _uiState.update {
            val landing = if (it.homeMode == HomeMode.MAP_CENTRIC) CadScreen.MAP else CadScreen.RESPONSES
            val updatedLog = defaultShiftLogEntries(cleanUnit) + ShiftLogEntry(
                id = "SL-LOGIN-${it.elapsedTickerSeconds}",
                timestamp = loginTs,
                epochMillis = currentEpochMillis(),
                title = "Unit $cleanUnit Signed In ($cleanUser)",
                subtitle = "$cleanRole • CAD Session Active",
                kind = ShiftLogKind.LOGIN
            )
            it.copy(
                isLoggedIn = true,
                username = cleanUser,
                role = cleanRole,
                resourceId = cleanUnit,
                vehicleId = cleanVehicle,
                cachedBiometricSession = newSession,
                layerConfig = TacticalLayerConfig.defaultForDiscipline(it.vehicleAgency.name),
                shiftLogEntries = updatedLog,
                currentScreen = landing,
                toastMessage = null
            )
        }
    }

    fun logout() {
        cadBus.disconnect()
        _uiState.update {
            it.copy(
                isLoggedIn = false,
                currentScreen = CadScreen.RESPONSES,
                selectedChatThreadId = null,
                bestRouteActive = false,
                showSosModal = false,
                showConfirmSendSos = false
            )
        }
    }

    fun navigateHome() {
        _uiState.update {
            val home = if (it.homeMode == HomeMode.MAP_CENTRIC) CadScreen.MAP else CadScreen.RESPONSES
            it.copy(currentScreen = home, selectedChatThreadId = null)
        }
    }

    fun navigate(screen: CadScreen) {
        _uiState.update {
            it.copy(
                currentScreen = screen,
                selectedChatThreadId = if (screen != CadScreen.CHAT) null else it.selectedChatThreadId
            )
        }
    }

    fun selectIncident(seq: String, openDetails: Boolean = true, returnTo: CadScreen = CadScreen.RESPONSES) {
        _uiState.update {
            it.copy(
                selectedIncidentSeq = seq,
                returnToTab = returnTo,
                currentScreen = if (openDetails) CadScreen.RESPONSE_DETAILS else it.currentScreen
            )
        }
    }

    fun navigateBackFromDetails() {
        _uiState.update {
            it.copy(currentScreen = it.returnToTab)
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun selectDetailTab(tab: ResponseDetailTab) {
        _uiState.update { it.copy(selectedDetailTab = tab) }
    }

    fun selectFilter(filter: ResponseFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    private fun currentEpochMillis(): Long =
        1764444600000L + (_uiState.value.elapsedTickerSeconds.toLong() * 1000L)

    private fun currentHourMinute(): String {
        val totalSeconds = (14 * 3600 + 30 * 60) + _uiState.value.elapsedTickerSeconds
        val hh = (totalSeconds / 3600) % 24
        val mm = (totalSeconds % 3600) / 60
        val hStr = if (hh < 10) "0$hh" else "$hh"
        val mStr = if (mm < 10) "0$mm" else "$mm"
        return "$hStr:$mStr"
    }

    private fun currentShiftTimeLabel(): String {
        val totalSeconds = (14 * 3600 + 30 * 60) + _uiState.value.elapsedTickerSeconds
        val hh = (totalSeconds / 3600) % 24
        val mm = (totalSeconds % 3600) / 60
        val ss = totalSeconds % 60
        val hStr = if (hh < 10) "0$hh" else "$hh"
        val mStr = if (mm < 10) "0$mm" else "$mm"
        val sStr = if (ss < 10) "0$ss" else "$ss"
        return "$hStr:$mStr:$sStr"
    }

    fun forceSyncNow() {
        flushOfflineQueue(disableDeadZone = _uiState.value.simulateDeadZone)
    }

    private fun flushOfflineQueue(disableDeadZone: Boolean) {
        val pending = _uiState.value.offlineQueue
        val unitId = _uiState.value.resourceId
        pending.forEach { ev ->
            when (ev.type) {
                OfflineSyncActionType.STATUS_CHANGE -> {
                    val st = ev.status ?: return@forEach
                    cadBus.updateUnitStatus(unitId, st)
                    if (ev.incidentSeq != null) {
                        cadBus.addIncidentNote(
                            sequenceNumber = ev.incidentSeq,
                            author = "$unitId Status",
                            text = "${ev.summary} [Queued ${ev.timestamp}]",
                            attachmentName = null,
                            entryKind = "STATUS"
                        )
                    }
                }
                OfflineSyncActionType.FIELD_NOTE -> {
                    val seq = ev.incidentSeq ?: return@forEach
                    val body = ev.noteText ?: return@forEach
                    cadBus.addIncidentNote(
                        sequenceNumber = seq,
                        author = "$unitId Field Note",
                        text = "$body [Queued ${ev.timestamp}]",
                        attachmentName = ev.attachmentName,
                        entryKind = "FIELD_NOTE"
                    )
                }
            }
        }
        val syncedHm = currentHourMinute()
        _uiState.update { state ->
            val flushed = pending.size
            state.copy(
                simulateDeadZone = if (disableDeadZone) false else state.simulateDeadZone,
                offlineQueue = emptyList(),
                syncedEventCount = state.syncedEventCount + flushed,
                lastSyncedTime = syncedHm,
                shiftLogEntries = state.shiftLogEntries.map { it.copy(queuedOffline = false) },
                toastMessage = if (flushed > 0) {
                    "CAD Synced • Flushed $flushed queued event${if (flushed == 1) "" else "s"}"
                } else {
                    "CAD Synced • Up to date ($syncedHm)"
                }
            )
        }
    }

    fun toggleSimulateDeadZone(enabled: Boolean) {
        if (enabled) {
            _uiState.update {
                it.copy(
                    simulateDeadZone = true,
                    toastMessage = "Dead Zone Active • Status & notes will queue offline"
                )
            }
        } else {
            flushOfflineQueue(disableDeadZone = true)
        }
    }

    fun formatShiftLogSummary(): String {
        val st = _uiState.value
        val activeTotalMin = 11 * 60 + 12 + (st.elapsedTickerSeconds / 60)
        val hrs = activeTotalMin / 60
        val mins = activeTotalMin % 60
        val distRounded = ((st.shiftDistanceKm * 10.0).toInt() / 10.0)
        return buildString {
            appendLine("EMERES MOBILE CAD — SHIFT ACTIVITY LOG")
            appendLine("Day Tour (07:00–19:00) • ${st.resourceId} (${st.username})")
            appendLine("Calls Handled: ${st.shiftCallsHandled} | Distance Driven: $distRounded km | Active Time: ${hrs}h ${mins}m")
            appendLine("---")
            st.shiftLogEntries.forEach { entry ->
                val tag = if (entry.queuedOffline) " [QUEUED OFFLINE]" else ""
                appendLine("${entry.timestamp} | ${entry.title}$tag")
                if (entry.subtitle.isNotBlank()) {
                    appendLine("   ${entry.subtitle}")
                }
            }
        }.trimEnd()
    }

    fun setShowMapGpsTelemetry(enabled: Boolean) {
        AppStorage.putString("pref_show_gps_telemetry", enabled.toString())
        _uiState.update { it.copy(showMapGpsTelemetry = enabled) }
    }

    fun changeResourceStatus(status: ResourceStatus) {
        val state = _uiState.value
        val isFrench = state.language == AppLanguage.FR
        val unitId = state.resourceId
        val prevStatus = state.unitStatus
        val ts = currentShiftTimeLabel()
        val activeSeq = state.selectedIncidentSeq ?: incidents.value.firstOrNull { it.isActive }?.sequenceNumber
        val statusText = when (status) {
            ResourceStatus.EN_ROUTE -> if (isFrench) "Unité en route" else "Unit En Route"
            ResourceStatus.ON_SCENE -> if (isFrench) "Unité sur les lieux" else "Unit On Scene"
            ResourceStatus.TRANSPORTING -> if (isFrench) "Transport vers l'hôpital" else "Unit Transporting to Hospital"
            ResourceStatus.AT_HOSPITAL -> if (isFrench) "Unité à l'hôpital" else "Unit At Hospital"
            ResourceStatus.AVAILABLE -> if (isFrench) "Unité disponible" else "Unit Available"
            ResourceStatus.DISPATCHED -> if (isFrench) "Unité répartie" else "Unit Dispatched"
            ResourceStatus.OUT_OF_SERVICE -> if (isFrench) "Unité hors service" else "Unit Out of Service"
        }
        val isOffline = state.simulateDeadZone || !isConnected.value
        val nowEpoch = currentEpochMillis()
        val logEntry = ShiftLogEntry(
            id = "SL-ST-${state.elapsedTickerSeconds}-${state.shiftLogEntries.size}",
            timestamp = ts,
            epochMillis = nowEpoch,
            title = "${prevStatus.label(isFrench)} → ${status.label(isFrench)}",
            subtitle = activeSeq?.let { "Incident #$it • $statusText" } ?: statusText,
            kind = if (status == ResourceStatus.AVAILABLE) ShiftLogKind.CLEAR else ShiftLogKind.STATUS,
            queuedOffline = isOffline
        )

        if (isOffline) {
            val queued = QueuedCadEvent(
                id = "Q-${state.elapsedTickerSeconds}-${state.offlineQueue.size}",
                type = OfflineSyncActionType.STATUS_CHANGE,
                timestamp = ts,
                epochMillis = nowEpoch,
                summary = "Status: ${status.label(false).uppercase()}",
                incidentSeq = activeSeq,
                status = status
            )
            _uiState.update {
                val nextQueue = it.offlineQueue + queued
                it.copy(
                    unitStatus = status,
                    offlineQueue = nextQueue,
                    shiftLogEntries = it.shiftLogEntries + logEntry,
                    toastMessage = "Offline • Queued ${status.label(false)} (${nextQueue.size} pending)"
                )
            }
        } else {
            cadBus.updateUnitStatus(unitId, status)
            if (activeSeq != null) {
                cadBus.addIncidentNote(
                    sequenceNumber = activeSeq,
                    author = "$unitId Status",
                    text = statusText,
                    attachmentName = null,
                    entryKind = "STATUS"
                )
            }
            val syncedHm = currentHourMinute()
            _uiState.update {
                it.copy(
                    unitStatus = status,
                    syncedEventCount = it.syncedEventCount + 1,
                    lastSyncedTime = syncedHm,
                    shiftLogEntries = it.shiftLogEntries + logEntry
                )
            }
        }
    }

    fun assignStackedIncident(seq: String) {
        val inc = incidents.value.firstOrNull { it.sequenceNumber == seq }
        cadBus.assignIncidentAsActive(seq)
        val ts = currentShiftTimeLabel()
        val nowEpoch = currentEpochMillis()
        val syncedHm = currentHourMinute()
        _uiState.update {
            val logEntry = ShiftLogEntry(
                id = "SL-DISP-${it.elapsedTickerSeconds}-${it.shiftLogEntries.size}",
                timestamp = ts,
                epochMillis = nowEpoch,
                title = "Dispatched #$seq",
                subtitle = inc?.let { i -> "P${i.priority} • ${i.responseType} • ${i.address}" } ?: "Assigned active incident",
                kind = ShiftLogKind.DISPATCH
            )
            it.copy(
                selectedIncidentSeq = seq,
                unitStatus = ResourceStatus.DISPATCHED,
                syncedEventCount = it.syncedEventCount + 1,
                lastSyncedTime = syncedHm,
                shiftCallsHandled = it.shiftCallsHandled + 1,
                shiftLogEntries = it.shiftLogEntries + logEntry,
                toastMessage = "Assigned $seq"
            )
        }
    }

    fun addNote(seq: String, text: String, attachmentName: String? = null) {
        val state = _uiState.value
        val ts = currentShiftTimeLabel()
        val nowEpoch = currentEpochMillis()
        val isOffline = state.simulateDeadZone || !isConnected.value
        val logEntry = ShiftLogEntry(
            id = "SL-NOTE-${state.elapsedTickerSeconds}-${state.shiftLogEntries.size}",
            timestamp = ts,
            epochMillis = nowEpoch,
            title = "Field Note • #$seq",
            subtitle = text,
            kind = ShiftLogKind.NOTE,
            queuedOffline = isOffline
        )
        if (isOffline) {
            val queued = QueuedCadEvent(
                id = "Q-NOTE-${state.elapsedTickerSeconds}-${state.offlineQueue.size}",
                type = OfflineSyncActionType.FIELD_NOTE,
                timestamp = ts,
                epochMillis = nowEpoch,
                summary = "Note #$seq: ${text.take(36)}",
                incidentSeq = seq,
                noteText = text,
                attachmentName = attachmentName
            )
            _uiState.update {
                val nextQueue = it.offlineQueue + queued
                it.copy(
                    offlineQueue = nextQueue,
                    shiftLogEntries = it.shiftLogEntries + logEntry,
                    toastMessage = "Offline • Field note queued (${nextQueue.size} pending)"
                )
            }
        } else {
            val author = "${state.resourceId} Field Note"
            cadBus.addIncidentNote(seq, author, text, attachmentName, entryKind = "FIELD_NOTE")
            val syncedHm = currentHourMinute()
            _uiState.update {
                it.copy(
                    syncedEventCount = it.syncedEventCount + 1,
                    lastSyncedTime = syncedHm,
                    shiftLogEntries = it.shiftLogEntries + logEntry
                )
            }
        }
    }

    fun createOnViewCall(
        address: String,
        callType: String,
        observation: String,
        lat: Double?,
        lng: Double?
    ) {
        val cleanAddr = address.trim().ifEmpty { "Current GPS Location" }
        val unitId = _uiState.value.resourceId
        val priority = when (callType) {
            "Medical Assist" -> 1
            "Traffic Stop", "Suspicious Vehicle" -> 2
            else -> 3
        }
        val created = cadBus.createSiaIncident(cleanAddr, callType, priority, unitId)
        val targetLat = lat ?: avl.currentLat.value
        val targetLng = lng ?: avl.currentLng.value
        cadBus.updateIncidentCoordinates(created.sequenceNumber, targetLat, targetLng)
        cadBus.addIncidentNote(
            sequenceNumber = created.sequenceNumber,
            author = "$unitId Status",
            text = "Self-initiated On-View call • Unit set ON SCENE",
            entryKind = "STATUS"
        )
        if (observation.isNotBlank()) {
            cadBus.addIncidentNote(
                sequenceNumber = created.sequenceNumber,
                author = "$unitId Field Note",
                text = observation.trim(),
                entryKind = "FIELD_NOTE"
            )
        }
        cadBus.updateUnitStatus(unitId, ResourceStatus.ON_SCENE)
        selectIncident(created.sequenceNumber, openDetails = true, returnTo = CadScreen.RESPONSES)
        _uiState.update {
            it.copy(
                unitStatus = ResourceStatus.ON_SCENE,
                selectedDetailTab = ResponseDetailTab.DETAILS,
                toastMessage = "On-View Call #${created.sequenceNumber} • ON SCENE"
            )
        }
        if (lat == null || lng == null) {
            PlatformLocationService.geocodeAddress(cleanAddr) { coords ->
                if (coords != null) {
                    cadBus.updateIncidentCoordinates(created.sequenceNumber, coords.first, coords.second)
                }
            }
        }
    }

    fun toggleTask(seq: String, taskId: String) {
        cadBus.toggleTask(seq, taskId)
    }

    fun finalizeIncident(seq: String, codes: List<String>) {
        cadBus.finalizeIncident(seq, codes)
        _uiState.update {
            it.copy(
                unitStatus = ResourceStatus.AVAILABLE,
                currentScreen = CadScreen.RESPONSES,
                bestRouteActive = false,
                toastMessage = "Finalized $seq"
            )
        }
    }

    fun startBestRouteFor(incident: ResponseIncident?) {
        val target = incident ?: incidents.value.firstOrNull { it.isActive } ?: incidents.value.firstOrNull() ?: return
        val waypoints = gis.computeRouteWaypoints(
            currentLat.value,
            currentLng.value,
            target.lat,
            target.lng
        )
        _uiState.update {
            it.copy(
                selectedIncidentSeq = target.sequenceNumber,
                bestRouteActive = true,
                routeWaypoints = waypoints,
                activeRouteTitle = "P${target.priority} • ${CadDictionary.localizeIncidentType(target.responseType, _uiState.value.language)}",
                activeRouteAddress = target.address,
                currentScreen = CadScreen.MAP
            )
        }
    }

    fun recalculateRoute() {
        val target = incidents.value.firstOrNull { it.sequenceNumber == _uiState.value.selectedIncidentSeq }
            ?: incidents.value.firstOrNull() ?: return
        val jitterLat = currentLat.value + 0.0015
        val jitterLng = currentLng.value - 0.0012
        avl.updatePosition(jitterLat, jitterLng)
        val waypoints = gis.computeRouteWaypoints(jitterLat, jitterLng, target.lat, target.lng)
        _uiState.update { it.copy(routeWaypoints = waypoints, bestRouteActive = true) }
    }

    fun stopRoute() {
        _uiState.update {
            it.copy(
                bestRouteActive = false,
                routeWaypoints = emptyList(),
                activeRouteTitle = null,
                activeRouteAddress = null
            )
        }
    }

    fun togglePolygons() {
        _uiState.update { it.copy(showPolygons = !it.showPolygons) }
    }

    fun updateLayerConfig(transform: (TacticalLayerConfig) -> TacticalLayerConfig) {
        _uiState.update { it.copy(layerConfig = transform(it.layerConfig)) }
    }

    fun messageFleetUnit(unit: FleetUnitMarker) {
        val threadId = cadBus.createChatThread(
            title = "${unit.unitId} [${unit.crew.firstOrNull() ?: unit.agencyLabel}]",
            isGroup = false,
            idHint = unit.unitId
        )
        cadBus.markChatThreadRead(threadId)
        _uiState.update {
            it.copy(
                selectedChatThreadId = threadId,
                currentScreen = CadScreen.CHAT
            )
        }
    }

    fun routeToFleetUnit(unit: FleetUnitMarker) {
        val waypoints = gis.computeRouteWaypoints(currentLat.value, currentLng.value, unit.lat, unit.lng)
        val lang = _uiState.value.language
        val localizedAgency = CadDictionary.localizeAgencyLabel(unit.agencyLabel, lang)
        _uiState.update {
            it.copy(
                bestRouteActive = true,
                routeWaypoints = waypoints,
                activeRouteTitle = CadDictionary.getForLanguage(lang, "MAP_UNIT_ROUTE_TITLE_FMT", unit.unitId, localizedAgency),
                activeRouteAddress = unit.activeIncident?.let { inc ->
                    CadDictionary.getForLanguage(lang, "MAP_INCIDENT_NUM_FMT", inc)
                } ?: localizedAgency,
                currentScreen = CadScreen.MAP,
                toastMessage = CadDictionary.getForLanguage(lang, "MAP_ROUTING_TO_FMT", unit.unitId)
            )
        }
    }

    fun routeToHospital(hospital: HospitalFacility) {
        val waypoints = gis.computeRouteWaypoints(currentLat.value, currentLng.value, hospital.lat, hospital.lng)
        val lang = _uiState.value.language
        val designation = CadDictionary.localizeHospitalDesignation(hospital.designation, lang)
        val edStatus = CadDictionary.localizeHospitalEdStatus(hospital.edStatus, lang)
        _uiState.update {
            it.copy(
                bestRouteActive = true,
                routeWaypoints = waypoints,
                activeRouteTitle = "${hospital.name} • $designation",
                activeRouteAddress = edStatus,
                currentScreen = CadScreen.MAP,
                toastMessage = CadDictionary.getForLanguage(lang, "MAP_ROUTING_TO_FMT", hospital.name)
            )
        }
    }

    fun openSosAlertsModal() {
        _uiState.update { state ->
            val list = state.activeSosAlerts.ifEmpty { listOf(defaultSosAlert()) }
            state.copy(
                activeSosAlerts = list,
                activeSosIndex = state.activeSosIndex.coerceIn(0, list.lastIndex),
                showSosModal = true,
                unreadSosCount = list.size
            )
        }
    }

    fun openSosAlertFor(alert: SosAlert) {
        _uiState.update { state ->
            val idx = state.activeSosAlerts.indexOfFirst { it.unitId.equals(alert.unitId, ignoreCase = true) }
            if (idx >= 0) {
                state.copy(activeSosIndex = idx, showSosModal = true)
            } else {
                val updated = state.activeSosAlerts + alert
                state.copy(
                    activeSosAlerts = updated,
                    activeSosIndex = updated.lastIndex,
                    showSosModal = true,
                    unreadSosCount = updated.size
                )
            }
        }
    }

    fun triggerIncomingSosTest() {
        val secondaryAlert = SosAlert(
            unitId = "CAR10",
            radioId = "TAC-44108",
            gpsId = "CAR10",
            activeCall = "POL:2026:05:13:0042",
            address = "8000 BD DÉCARIE MTL",
            crossStreets = "Ru de la Savane / Ru Ferrier",
            dispatchGroup = "MTL-NORD",
            station = "PDQ 26",
            radioChannel = "TAC112",
            agents = listOf("Ofc. Tremblay", "Ofc. Patel"),
            lat = 45.4977,
            lng = -73.6593
        )
        _uiState.update { state ->
            val updated = when {
                state.activeSosAlerts.isEmpty() -> listOf(defaultSosAlert())
                state.activeSosAlerts.none { it.unitId == "CAR10" } -> state.activeSosAlerts + secondaryAlert
                else -> state.activeSosAlerts
            }
            state.copy(
                activeSosAlerts = updated,
                activeSosIndex = updated.lastIndex,
                showSosModal = true,
                unreadSosCount = updated.size
            )
        }
    }

    fun selectSosAlertIndex(index: Int) {
        _uiState.update { state ->
            if (state.activeSosAlerts.isEmpty()) state
            else state.copy(activeSosIndex = index.coerceIn(0, state.activeSosAlerts.lastIndex))
        }
    }

    fun openConfirmSendSos(open: Boolean) {
        _uiState.update { it.copy(showConfirmSendSos = open) }
    }

    fun confirmSendSos() {
        val lat4 = ((currentLat.value * 10000.0).toInt() / 10000.0)
        val lng4 = ((currentLng.value * 10000.0).toInt() / 10000.0)
        _uiState.update {
            it.copy(
                showConfirmSendSos = false,
                toastMessage = "EMERGENCY SOS transmitted ($lat4, $lng4)"
            )
        }
    }

    fun dismissSosAlert() {
        // Minimize popup locally while keeping the glowing X SOS badge active until cleared by Dispatch
        _uiState.update { it.copy(showSosModal = false) }
    }

    fun messageSosUnit(sos: SosAlert) {
        val dLat = (sos.lat - currentLat.value) * 111.32
        val dLng = (sos.lng - currentLng.value) * 78.0
        val distKm = kotlin.math.sqrt(dLat * dLat + dLng * dLng)
        val etaMin = ((distKm / 42.0) * 60.0).toInt().coerceAtLeast(1)
        val threadId = cadBus.createChatThread(
            title = "${sos.unitId} [${sos.agents.firstOrNull() ?: "SOS"}]",
            isGroup = false,
            idHint = sos.unitId
        )
        cadBus.markChatThreadRead(threadId)
        _uiState.update {
            it.copy(
                showSosModal = false,
                selectedChatThreadId = threadId,
                activeSosChatThreadId = threadId,
                activeSosChatEtaMinutes = etaMin,
                currentScreen = CadScreen.CHAT
            )
        }
    }

    fun navigateToSos(sos: SosAlert) {
        val waypoints = gis.computeRouteWaypoints(currentLat.value, currentLng.value, sos.lat, sos.lng)
        val unitId = _uiState.value.resourceId
        cadBus.updateUnitStatus(unitId, ResourceStatus.EN_ROUTE)
        val activeSeq = _uiState.value.selectedIncidentSeq ?: incidents.value.firstOrNull { it.isActive }?.sequenceNumber
        if (activeSeq != null) {
            cadBus.addIncidentNote(
                sequenceNumber = activeSeq,
                author = "$unitId Status",
                text = "Responding to SOS beacon from ${sos.unitId} (${sos.address})",
                entryKind = "STATUS"
            )
        }
        val lang = _uiState.value.language
        _uiState.update {
            it.copy(
                showSosModal = false,
                unitStatus = ResourceStatus.EN_ROUTE,
                bestRouteActive = true,
                routeWaypoints = waypoints,
                activeRouteTitle = "SOS • ${sos.unitId} (${sos.activeCall})",
                activeRouteAddress = "${sos.address} (${sos.crossStreets})",
                currentScreen = CadScreen.MAP,
                toastMessage = CadDictionary.getForLanguage(lang, "MAP_SOS_RESPONDING_TOAST_FMT", sos.unitId)
            )
        }
    }

    fun createSia(address: String, type: String, priority: Int) {
        val created = cadBus.createSiaIncident(address, type, priority, _uiState.value.resourceId)
        PlatformLocationService.geocodeAddress(address) { coords ->
            if (coords != null) {
                cadBus.updateIncidentCoordinates(created.sequenceNumber, coords.first, coords.second)
            }
        }
        _uiState.update {
            it.copy(
                selectedIncidentSeq = created.sequenceNumber,
                unitStatus = ResourceStatus.ON_SCENE,
                currentScreen = CadScreen.RESPONSE_DETAILS,
                selectedDetailTab = ResponseDetailTab.DETAILS
            )
        }
    }

    fun runMsiQuery(category: String, query: String) {
        val results = cadBus.executeMsiQuery(category, query)
        _uiState.update { it.copy(msiResults = results) }
    }

    fun exportMsiResultToActiveNotes(result: MsiQueryResult) {
        val seq = _uiState.value.selectedIncidentSeq ?: incidents.value.firstOrNull()?.sequenceNumber ?: return
        addNote(seq, "[MSI EXPORT - ${result.category}] ${result.title}\n${result.details}")
        _uiState.update { it.copy(toastMessage = "Exported to $seq notes") }
    }

    fun selectChatThread(threadId: String?) {
        if (threadId != null) {
            cadBus.markChatThreadRead(threadId)
        }
        _uiState.update { it.copy(selectedChatThreadId = threadId) }
    }

    private fun scheduleReceiptProgression(threadId: String, msgId: String) {
        val isGroup = chatThreads.value.firstOrNull { it.id == threadId }?.isGroup == true
        scope.launch {
            delay(850L)
            if (isGroup) {
                cadBus.updateMessageDelivery(
                    threadId = threadId,
                    messageId = msgId,
                    status = DeliveryReceiptStatus.DELIVERED,
                    groupReceipts = listOf(
                        UnitReadReceipt("CTI1", DeliveryReceiptStatus.READ, "Now"),
                        UnitReadReceipt("CHEF1", DeliveryReceiptStatus.DELIVERED, null),
                        UnitReadReceipt("AMB2", DeliveryReceiptStatus.DELIVERED, null),
                        UnitReadReceipt("POL1", DeliveryReceiptStatus.DELIVERED, null)
                    )
                )
            } else {
                cadBus.updateMessageDelivery(
                    threadId = threadId,
                    messageId = msgId,
                    status = DeliveryReceiptStatus.DELIVERED
                )
            }
            delay(1600L)
            if (isGroup) {
                cadBus.updateMessageDelivery(
                    threadId = threadId,
                    messageId = msgId,
                    status = DeliveryReceiptStatus.READ,
                    readAt = "Now",
                    groupReceipts = listOf(
                        UnitReadReceipt("CTI1", DeliveryReceiptStatus.READ, "Now"),
                        UnitReadReceipt("CHEF1", DeliveryReceiptStatus.READ, "Now"),
                        UnitReadReceipt("AMB2", DeliveryReceiptStatus.READ, "Now"),
                        UnitReadReceipt("POL1", DeliveryReceiptStatus.DELIVERED, null)
                    )
                )
            } else {
                cadBus.updateMessageDelivery(
                    threadId = threadId,
                    messageId = msgId,
                    status = DeliveryReceiptStatus.READ,
                    readAt = "Now"
                )
            }
        }
    }

    fun sendChat(body: String, isUrgent: Boolean = false) {
        val threadId = _uiState.value.selectedChatThreadId ?: return
        val sender = _uiState.value.resourceId
        val msgId = cadBus.sendChatMessage(threadId, sender, body, isUrgent = isUrgent)
        if (msgId != null) scheduleReceiptProgression(threadId, msgId)
        if (isUrgent) {
            PlatformChatAudio.playUrgentChime()
        }
    }

    fun sendAudioNote(filePath: String, durationSeconds: Int, isUrgent: Boolean = false) {
        val threadId = _uiState.value.selectedChatThreadId ?: return
        val sender = _uiState.value.resourceId
        val mins = durationSeconds / 60
        val secs = (durationSeconds % 60).toString().padStart(2, '0')
        val msgId = cadBus.sendChatMessage(
            threadId = threadId,
            sender = sender,
            body = "Voice Note ($mins:$secs)",
            isUrgent = isUrgent,
            audioFilePath = filePath,
            audioDurationSeconds = durationSeconds
        )
        if (msgId != null) scheduleReceiptProgression(threadId, msgId)
        if (isUrgent) {
            PlatformChatAudio.playUrgentChime()
        }
    }

    fun sendPhotoAttachment(filePath: String, caption: String = "Scene Photo", isUrgent: Boolean = false) {
        val threadId = _uiState.value.selectedChatThreadId ?: return
        val sender = _uiState.value.resourceId
        val msgId = cadBus.sendChatMessage(
            threadId = threadId,
            sender = sender,
            body = caption.ifBlank { "Scene Photo" },
            isUrgent = isUrgent,
            photoFilePath = filePath,
            photoCaption = caption.ifBlank { "Scene Photo" }
        )
        if (msgId != null) scheduleReceiptProgression(threadId, msgId)
        if (isUrgent) {
            PlatformChatAudio.playUrgentChime()
        }
    }

    fun acknowledgeBolo(threadId: String) {
        cadBus.acknowledgeBoloThread(threadId, "Just now")
        _uiState.update { it.copy(toastMessage = "Bulletin acknowledged & logged") }
    }

    fun createBoloBulletin(title: String, category: String, body: String) {
        val sender = "${_uiState.value.resourceId} (${_uiState.value.role})"
        val id = cadBus.createBoloBulletin(title = title, category = category, body = body, sender = sender)
        _uiState.update {
            it.copy(
                selectedChatThreadId = id,
                toastMessage = CadDictionary.get("CHAT_BOLO_BROADCAST_TOAST")
            )
        }
    }

    fun openIncidentFromChat(rawSequence: String) {
        val cleanSeq = rawSequence.trim().removePrefix("#")
        val match = incidents.value.firstOrNull { it.sequenceNumber.equals(cleanSeq, ignoreCase = true) }
        if (match != null) {
            selectIncident(match.sequenceNumber, openDetails = true, returnTo = CadScreen.CHAT)
            selectDetailTab(ResponseDetailTab.DETAILS)
        } else {
            _uiState.update { it.copy(toastMessage = "Incident #$cleanSeq not found in active calls") }
        }
    }

    fun inspectAddressFromChat(rawQuery: String) {
        val query = rawQuery.trim()
        val lang = _uiState.value.language
        val coordRegex = Regex("""(-?\d{1,2}\.\d{3,})\s*,\s*(-?\d{1,3}\.\d{3,})""")
        val coordMatch = coordRegex.find(query)
        if (coordMatch != null) {
            val lat = coordMatch.groupValues[1].toDoubleOrNull()
            val lng = coordMatch.groupValues[2].toDoubleOrNull()
            if (lat != null && lng != null) {
                _uiState.update {
                    it.copy(
                        droppedMapPin = DroppedMapPin(
                            label = CadDictionary.getForLanguage(lang, "MAP_PIN_CHAT"),
                            address = query,
                            lat = lat,
                            lng = lng
                        ),
                        currentScreen = CadScreen.MAP
                    )
                }
                return
            }
        }
        // Check if query matches any known incident address first for instant pin, then geocode
        val knownInc = incidents.value.firstOrNull { it.address.contains(query, ignoreCase = true) }
        if (knownInc != null) {
            _uiState.update {
                it.copy(
                    droppedMapPin = DroppedMapPin(
                        label = CadDictionary.getForLanguage(lang, "MAP_PIN_DISPATCH"),
                        address = knownInc.address,
                        lat = knownInc.lat,
                        lng = knownInc.lng
                    ),
                    currentScreen = CadScreen.MAP
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                toastMessage = CadDictionary.getForLanguage(lang, "MAP_LOCATING_FMT", query),
                currentScreen = CadScreen.MAP
            )
        }
        PlatformLocationService.geocodeAddress(query) { result ->
            val currentLang = _uiState.value.language
            if (result != null) {
                val (lat, lng) = result
                _uiState.update {
                    it.copy(
                        droppedMapPin = DroppedMapPin(
                            label = CadDictionary.getForLanguage(currentLang, "MAP_PIN_ADDRESS"),
                            address = query,
                            lat = lat,
                            lng = lng
                        ),
                        toastMessage = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(toastMessage = CadDictionary.getForLanguage(currentLang, "MAP_GEOCODE_FAILED_FMT", query))
                }
            }
        }
    }

    fun dismissDroppedMapPin() {
        _uiState.update { it.copy(droppedMapPin = null) }
    }

    fun navigateToDroppedPin(pin: DroppedMapPin) {
        val fromLat = avl.currentLat.value
        val fromLng = avl.currentLng.value
        val waypoints = gis.computeRouteWaypoints(fromLat, fromLng, pin.lat, pin.lng)
        val lang = _uiState.value.language
        _uiState.update {
            it.copy(
                droppedMapPin = null,
                bestRouteActive = true,
                routeWaypoints = waypoints,
                activeRouteTitle = CadDictionary.localizeDroppedPinLabel(pin.label, lang),
                activeRouteAddress = pin.address,
                toastMessage = CadDictionary.getForLanguage(lang, "MAP_ROUTING_TO_FMT", pin.address)
            )
        }
    }

    fun buildLiveEtaMessage(): String {
        val sender = _uiState.value.resourceId
        val activeInc = incidents.value.firstOrNull { it.isActive }
        val destination = _uiState.value.activeRouteAddress ?: activeInc?.address
        if (activeInc != null && destination != null) {
            val dLat = (activeInc.lat - avl.currentLat.value) * 111.32
            val dLng = (activeInc.lng - avl.currentLng.value) * 78.0
            val distKm = kotlin.math.sqrt(dLat * dLat + dLng * dLng)
            val etaMin = ((distKm / 42.0) * 60.0).toInt().coerceAtLeast(1)
            val distRounded = ((distKm * 10.0).toInt() / 10.0)
            return "$sender: En route to $destination, ETA $etaMin min ($distRounded km)"
        }
        val lat = ((avl.currentLat.value * 10000.0).toInt() / 10000.0)
        val lng = ((avl.currentLng.value * 10000.0).toInt() / 10000.0)
        return "$sender: Standing by at $lat, $lng"
    }

    fun togglePinChatThread(threadId: String) {
        val wasPinned = chatThreads.value.firstOrNull { it.id == threadId }?.isPinned == true
        cadBus.togglePinChatThread(threadId)
        _uiState.update { it.copy(toastMessage = if (wasPinned) "Thread unpinned" else "Thread pinned to top") }
    }

    fun toggleReadChatThread(threadId: String) {
        val wasUnread = (chatThreads.value.firstOrNull { it.id == threadId }?.unreadCount ?: 0) > 0
        cadBus.toggleReadChatThread(threadId)
        _uiState.update { it.copy(toastMessage = if (wasUnread) "Marked as read" else "Marked as unread") }
    }

    fun toggleMuteChatThread(threadId: String) {
        val wasMuted = chatThreads.value.firstOrNull { it.id == threadId }?.isMuted == true
        cadBus.toggleMuteChatThread(threadId)
        _uiState.update { it.copy(toastMessage = if (wasMuted) "Alerts unmuted" else "Alerts muted") }
    }

    fun deleteChatThread(threadId: String) {
        cadBus.deleteChatThread(threadId)
        _uiState.update {
            it.copy(
                selectedChatThreadId = if (it.selectedChatThreadId == threadId) null else it.selectedChatThreadId,
                toastMessage = "Thread removed"
            )
        }
    }

    fun createChatThread(title: String, isGroup: Boolean, idHint: String? = null) {
        val newId = cadBus.createChatThread(title = title, isGroup = isGroup, idHint = idHint)
        cadBus.markChatThreadRead(newId)
        _uiState.update {
            it.copy(
                selectedChatThreadId = newId,
                toastMessage = if (isGroup) CadDictionary.get("CHAT_GROUP_CREATED_TOAST", title) else CadDictionary.get("CHAT_OPENED_TOAST", title)
            )
        }
    }

    fun shareCadLocationToThread(threadId: String) {
        val sender = _uiState.value.resourceId
        val lat = ((avl.currentLat.value * 10000.0).toInt() / 10000.0)
        val lng = ((avl.currentLng.value * 10000.0).toInt() / 10000.0)
        val activeInc = incidents.value.firstOrNull { it.isActive }
        val incSummary = activeInc?.let { " • Incident #${it.sequenceNumber} (${it.address})" } ?: ""
        val statusLabel = _uiState.value.unitStatus.label(_uiState.value.language.name.startsWith("FR", ignoreCase = true))
        val body = "CAD Location [$sender | $statusLabel]: $lat, $lng$incSummary"
        cadBus.sendChatMessage(threadId, sender, body)
        _uiState.update { it.copy(toastMessage = "Shared CAD location to thread") }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }
}
