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
import com.emeres.mobilecad.model.AffectedPerson
import com.emeres.mobilecad.model.AffectedVehicle
import com.emeres.mobilecad.model.CallerInfo
import com.emeres.mobilecad.model.PremiseCaution
import com.emeres.mobilecad.model.PremiseCautionSeverity
import com.emeres.mobilecad.model.QueuedCadEvent
import com.emeres.mobilecad.model.ResourceStatus
import com.emeres.mobilecad.model.ResponseDetailTab
import com.emeres.mobilecad.model.ResponseFilter
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.model.ResponseNote
import com.emeres.mobilecad.model.ResponseTask
import com.emeres.mobilecad.model.ServerConfig
import com.emeres.mobilecad.model.ShiftLogEntry
import com.emeres.mobilecad.model.ShiftLogKind
import com.emeres.mobilecad.model.SosAlert
import com.emeres.mobilecad.model.TacticalLayerConfig
import com.emeres.mobilecad.model.ThemePreference
import com.emeres.mobilecad.model.UnitReadReceipt
import com.emeres.mobilecad.model.UnitResource
import com.emeres.mobilecad.model.VoiceGuidanceMode
import com.emeres.mobilecad.platform.AppStorage
import com.emeres.mobilecad.platform.PlatformBiometricAuth
import com.emeres.mobilecad.platform.PlatformChatAudio
import com.emeres.mobilecad.platform.PlatformLocationService
import com.emeres.mobilecad.platform.PlatformVoiceGuidance
import com.emeres.mobilecad.ui.UnitAgency
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
    val focusedMapUnit: FleetUnitMarker? = null,
    val msiResults: List<MsiQueryResult> = emptyList(),
    val selectedChatThreadId: String? = null,
    val elapsedTickerSeconds: Int = 0,
    val simulateDeadZone: Boolean = false,
    val autoDispatchOnAvailable: Boolean = false,
    val unacknowledgedElapsedSeconds: Int = 0,
    val isDispatchOverdue: Boolean = false,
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
        val savedAutoDispatch = AppStorage.getString("pref_auto_dispatch_available")?.toBooleanStrictOrNull() ?: false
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
            autoDispatchOnAvailable = savedAutoDispatch,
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

    private var autoDispatchJob: Job? = null
    private var repeatAlertJob: Job? = null
    private val unackedElapsedBySeq = mutableMapOf<String, Int>()
    private val overdueLoggedSeqs = mutableSetOf<String>()
    private var simulatedIncidentCounter: Int = 20
    private var lastSimulatedAddress: String? = null
    private var lastSimulatedCallType: String? = null
    private var simulatedScenarioCursor: Int = 0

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
        cancelAutoDispatchTimer()
        stopRepeatAlertLoop()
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
            it.copy(
                currentScreen = home,
                selectedDetailTab = ResponseDetailTab.DETAILS,
                selectedChatThreadId = null
            )
        }
    }

    fun navigate(screen: CadScreen) {
        _uiState.update {
            it.copy(
                currentScreen = screen,
                selectedDetailTab = if (screen != CadScreen.RESPONSE_DETAILS) ResponseDetailTab.DETAILS else it.selectedDetailTab,
                selectedChatThreadId = if (screen != CadScreen.CHAT) null else it.selectedChatThreadId
            )
        }
    }

    fun selectIncident(
        seq: String,
        openDetails: Boolean = true,
        returnTo: CadScreen = CadScreen.RESPONSES,
        initialTab: ResponseDetailTab = ResponseDetailTab.DETAILS
    ) {
        _uiState.update {
            it.copy(
                selectedIncidentSeq = seq,
                returnToTab = returnTo,
                selectedDetailTab = when {
                    openDetails -> initialTab
                    it.selectedIncidentSeq != seq -> ResponseDetailTab.DETAILS
                    else -> it.selectedDetailTab
                },
                currentScreen = if (openDetails) CadScreen.RESPONSE_DETAILS else it.currentScreen
            )
        }
    }

    fun navigateBackFromDetails() {
        _uiState.update {
            it.copy(
                currentScreen = it.returnToTab,
                selectedDetailTab = ResponseDetailTab.DETAILS
            )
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
        if (status == ResourceStatus.AVAILABLE) {
            maybeScheduleAutoDispatch()
        } else {
            cancelAutoDispatchTimer()
        }
    }

    fun setAutoDispatchOnAvailable(enabled: Boolean) {
        AppStorage.putString("pref_auto_dispatch_available", enabled.toString())
        _uiState.update { it.copy(autoDispatchOnAvailable = enabled) }
        if (enabled) {
            maybeScheduleAutoDispatch()
        } else {
            cancelAutoDispatchTimer()
        }
    }

    private fun cancelAutoDispatchTimer() {
        autoDispatchJob?.cancel()
        autoDispatchJob = null
    }

    private fun stopRepeatAlertLoop() {
        repeatAlertJob?.cancel()
        repeatAlertJob = null
        unackedElapsedBySeq.clear()
        overdueLoggedSeqs.clear()
        _uiState.update {
            if (it.unacknowledgedElapsedSeconds == 0 && !it.isDispatchOverdue) it
            else it.copy(unacknowledgedElapsedSeconds = 0, isDispatchOverdue = false)
        }
    }

    private fun currentUnacknowledgedQueue(): List<ResponseIncident> =
        incidents.value
            .filter { it.isAssignedToMe && !it.isDisposed && !it.isAcknowledged }
            .sortedWith(compareBy<ResponseIncident> { it.isStacked }.thenBy { it.priority })

    private fun syncUnacknowledgedAlertLoop() {
        val pending = currentUnacknowledgedQueue()
        if (pending.isEmpty()) {
            stopRepeatAlertLoop()
            return
        }
        val activeSeqs = pending.map { it.sequenceNumber }.toSet()
        unackedElapsedBySeq.keys.retainAll(activeSeqs)
        overdueLoggedSeqs.retainAll(activeSeqs)
        pending.forEach { inc ->
            unackedElapsedBySeq.getOrPut(inc.sequenceNumber) { 0 }
        }
        val lead = pending.first()
        val leadElapsed = unackedElapsedBySeq[lead.sequenceNumber] ?: 0
        _uiState.update {
            it.copy(
                unacknowledgedElapsedSeconds = leadElapsed,
                isDispatchOverdue = leadElapsed >= 30
            )
        }
        if (repeatAlertJob?.isActive == true) return

        repeatAlertJob = scope.launch {
            while (true) {
                delay(1000L)
                val queue = currentUnacknowledgedQueue()
                if (queue.isEmpty()) {
                    stopRepeatAlertLoop()
                    break
                }
                val newEscalationEntries = mutableListOf<ShiftLogEntry>()
                val stateNow = _uiState.value
                val lang = stateNow.language
                val unitId = stateNow.resourceId
                val ts = currentShiftTimeLabel()
                val nowEpoch = currentEpochMillis()

                queue.forEach { inc ->
                    val nextSec = (unackedElapsedBySeq[inc.sequenceNumber] ?: 0) + 1
                    unackedElapsedBySeq[inc.sequenceNumber] = nextSec
                    if (nextSec >= 30 && overdueLoggedSeqs.add(inc.sequenceNumber)) {
                        cadBus.addIncidentNote(
                            sequenceNumber = inc.sequenceNumber,
                            author = "$unitId Alert",
                            text = CadDictionary.getForLanguage(lang, "TIMELINE_OVERDUE_NOTE_FMT", ts),
                            attachmentName = null,
                            entryKind = "STATUS"
                        )
                        newEscalationEntries += ShiftLogEntry(
                            id = "SL-OVD-${inc.sequenceNumber}-${stateNow.elapsedTickerSeconds}",
                            timestamp = ts,
                            epochMillis = nowEpoch,
                            title = CadDictionary.getForLanguage(lang, "SHIFT_LOG_OVERDUE_TITLE_FMT", inc.sequenceNumber),
                            subtitle = CadDictionary.getForLanguage(lang, "SHIFT_LOG_OVERDUE_SUB_FMT", unitId, ts),
                            kind = ShiftLogKind.DISPATCH
                        )
                    }
                }

                val currentLead = queue.first()
                val currentLeadSec = unackedElapsedBySeq[currentLead.sequenceNumber] ?: 0
                if (currentLeadSec > 0 && currentLeadSec % 12 == 0) {
                    PlatformChatAudio.playDispatchAlert(priority = currentLead.priority)
                }

                _uiState.update { cur ->
                    cur.copy(
                        unacknowledgedElapsedSeconds = currentLeadSec,
                        isDispatchOverdue = currentLeadSec >= 30,
                        shiftLogEntries = if (newEscalationEntries.isEmpty()) cur.shiftLogEntries else cur.shiftLogEntries + newEscalationEntries
                    )
                }
            }
        }
    }

    private fun maybeScheduleAutoDispatch() {
        cancelAutoDispatchTimer()
        val st = _uiState.value
        val hasActiveCall = incidents.value.any { it.isAssignedToMe && it.isActive && !it.isDisposed }
        if (!st.isLoggedIn || !st.autoDispatchOnAvailable || st.unitStatus != ResourceStatus.AVAILABLE || hasActiveCall) {
            return
        }
        autoDispatchJob = scope.launch {
            delay(10_000L)
            val current = _uiState.value
            val stillNoActive = incidents.value.none { it.isAssignedToMe && it.isActive && !it.isDisposed }
            if (current.isLoggedIn && current.autoDispatchOnAvailable && current.unitStatus == ResourceStatus.AVAILABLE && stillNoActive) {
                simulateIncomingDispatchCall()
            }
        }
    }

    private data class SimulatedCallTemplate(
        val typeCode: String,
        val priority: Int,
        val alarmLevel: Int,
        val noteEn: String,
        val noteFr: String,
        val taskEn: String?,
        val taskFr: String?,
        val finalizationCodes: List<String>,
        val cautions: List<PremiseCaution> = emptyList()
    )

    private data class SimulatedLocation(
        val address: String,
        val crossStreet: String,
        val dispatchGroup: String,
        val lat: Double,
        val lng: Double
    )

    private val montrealLavalLocations = listOf(
        SimulatedLocation("3030 BOUL SAINT-MARTIN O LAV", "Av du Cosmodôme / Autoroute 15", "LAVAL-CENTRE", 45.5579, -73.7495),
        SimulatedLocation("AUTOROUTE 15 NORD KM 12 LAV", "Sortie 10 — Boul de la Concorde", "LAVAL-OUEST", 45.5652, -73.7364),
        SimulatedLocation("1250 RUE SAINTE-CATHERINE O MTL", "Rue de la Montagne / Rue Drummond", "MTL-CENTRE", 45.4986, -73.5734),
        SimulatedLocation("800 BOUL RENÉ-LÉVESQUE O MTL", "Rue University / Av Union", "MTL-CENTRE", 45.5008, -73.5682),
        SimulatedLocation("1555 BOUL DES LAURENTIDES LAV", "Boul de la Concorde E / Rue Cartier", "LAVAL-EST", 45.5768, -73.6924),
        SimulatedLocation("4100 AV DU PARC MTL", "Rue Rachel O / Av Duluth", "MTL-PLATEAU", 45.5159, -73.5825),
        SimulatedLocation("5400 BOUL TASCHEREAU BROSSARD", "Boul Provencher / Rue Lapinière", "RIVE-SUD", 45.4718, -73.4675),
        SimulatedLocation("2750 BOUL CÔTE-VERTU MTL", "Rue Alexis-Nihon / Boul Marcel-Laurin", "MTL-OUEST", 45.5074, -73.7026),
        SimulatedLocation("1950 BOUL CURÉ-LABELLE LAV", "Boul Notre-Dame / Rue Saint-Elzéar", "LAVAL-OUEST", 45.5561, -73.7672),
        SimulatedLocation("6800 RUE JEAN-TALON E MTL", "Boul Langelier / Rue de la Vienne", "MTL-EST", 45.5881, -73.5738),
        SimulatedLocation("3450 RUE SAINT-DENIS MTL", "Rue Sherbrooke E / Rue Ontario E", "MTL-CENTRE", 45.5174, -73.5688),
        SimulatedLocation("900 BOUL DE MAISONNEUVE E MTL", "Rue Saint-André / Rue Berri", "MTL-CENTRE", 45.5162, -73.5594)
    )

    private fun scenariosForAgency(agency: UnitAgency): List<SimulatedCallTemplate> = when (agency) {
        UnitAgency.EMS -> listOf(
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_CARDIAC_ARREST",
                priority = 1,
                alarmLevel = 4,
                noteEn = "68yo male collapsed in lobby, bystander CPR in progress, AED requested.",
                noteFr = "Homme 68 ans effondré dans le hall, RCR en cours par témoin, DEA demandé.",
                taskEn = "Initiate ACLS & confirm receiving trauma/cardiac center",
                taskFr = "Initier protocole RCR/DEA et confirmer hôpital receveur",
                finalizationCodes = listOf("Transported to Hospital", "Pronounced on Scene", "Care Transferred"),
                cautions = listOf(PremiseCaution("SECURITY ACCESS CODE 2910", PremiseCautionSeverity.OPERATIONAL))
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_RESPIRATORY_DISTRESS",
                priority = 1,
                alarmLevel = 3,
                noteEn = "52yo female with acute shortness of breath and wheezing, history of severe asthma.",
                noteFr = "Femme 52 ans en détresse respiratoire aiguë, antécédents d'asthme sévère.",
                taskEn = "Assess SpO2 & administer bronchodilator protocol",
                taskFr = "Évaluer SpO2 et administrer protocole bronchodilatateur",
                finalizationCodes = listOf("Transported to Hospital", "Patient Refused Transport")
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_CHEST_PAIN",
                priority = 2,
                alarmLevel = 2,
                noteEn = "59yo male reporting substernal pressure radiating to left arm, diaphoretic.",
                noteFr = "Homme 59 ans avec douleur rétrosternale irradiant au bras gauche, diaphorétique.",
                taskEn = "Obtain 12-lead ECG within 5 min",
                taskFr = "Effectuer ECG 12 dérivations dans les 5 min",
                finalizationCodes = listOf("Transported to Hospital", "Patient Refused Care")
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_MVA_INJURY",
                priority = 2,
                alarmLevel = 3,
                noteEn = "2-vehicle rear-end collision on ramp, driver conscious complaining of neck pain.",
                noteFr = "Collision arrière 2 véhicules sur bretelle, conducteur conscient avec douleur cervicale.",
                taskEn = "Assess C-spine & coordinate traffic safety with PD",
                taskFr = "Évaluer colonne cervicale et coordonner sécurité avec police",
                finalizationCodes = listOf("Transported to Hospital", "Patient Refused Transport", "No Injury Found")
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_FALL_INJURY",
                priority = 3,
                alarmLevel = 1,
                noteEn = "74yo female slipped on front steps, alert and oriented, suspected wrist sprain.",
                noteFr = "Femme 74 ans tombée sur les marches, alerte et orientée, entorse poignet suspectée.",
                taskEn = "Splint extremity & verify medication list",
                taskFr = "Immobiliser le membre et vérifier liste de médicaments",
                finalizationCodes = listOf("Transported to Hospital", "Patient Refused Transport", "Treated & Released")
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_WELLNESS_CHECK",
                priority = 3,
                alarmLevel = 1,
                noteEn = "Family unable to reach elderly resident since morning, building concierge on site.",
                noteFr = "Famille sans nouvelles d'un résident âgé depuis ce matin, concierge sur place.",
                taskEn = "Confirm patient status & vitals",
                taskFr = "Vérifier l'état du résident et signes vitaux",
                finalizationCodes = listOf("Patient OK — No Transport", "Transported to Hospital", "Unable to Locate")
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_INTERFACILITY_TRANSFER",
                priority = 4,
                alarmLevel = 1,
                noteEn = "Scheduled non-urgent transfer from clinic to Hôpital Cité-de-la-Santé, stable vitals.",
                noteFr = "Transfert planifié non urgent de la clinique vers Hôpital Cité-de-la-Santé, stable.",
                taskEn = "Confirm transfer paperwork & receiving bed",
                taskFr = "Confirmer dossier de transfert et lit receveur",
                finalizationCodes = listOf("Transfer Completed", "Cancelled by Facility")
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_LIFT_ASSIST",
                priority = 4,
                alarmLevel = 1,
                noteEn = "Mobility-impaired resident slid from wheelchair, uninjured, requires lift assistance.",
                noteFr = "Résident à mobilité réduite glissé de son fauteuil, sans blessure, aide au relevage.",
                taskEn = "Assist safely & confirm no secondary injury",
                taskFr = "Relever sécuritairement et confirmer absence de blessure",
                finalizationCodes = listOf("Assist Completed — No Transport", "Patient Refused Care")
            )
        )
        UnitAgency.FIRE -> listOf(
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_STRUCTURE_FIRE",
                priority = 1,
                alarmLevel = 4,
                noteEn = "Heavy dark smoke reported from 3rd-floor residential balcony, occupants evacuating.",
                noteFr = "Fumée noire épaisse signalée au 3e étage résidentiel, évacuation en cours.",
                taskEn = "Establish water supply & primary search",
                taskFr = "Établir alimentation en eau et recherche primaire",
                finalizationCodes = listOf("Fire Extinguished", "Under Control — Handed to Prevention"),
                cautions = listOf(PremiseCaution("KNOX BOX #3104 • STANDPIPE WEST", PremiseCautionSeverity.OPERATIONAL))
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_GAS_LEAK",
                priority = 1,
                alarmLevel = 3,
                noteEn = "Excavation crew struck exterior natural gas service line, strong odor in sector.",
                noteFr = "Équipe d'excavation a heurté conduite de gaz naturel extérieure, forte odeur.",
                taskEn = "Establish 50m exclusion zone & monitor LEL",
                taskFr = "Établir périmètre 50 m et surveiller LIE",
                finalizationCodes = listOf("Secured — Utility On Scene", "False Alarm — No Reading"),
                cautions = listOf(PremiseCaution("FLAMMABLE VAPOR HAZARD", PremiseCautionSeverity.HIGH_RISK))
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_VEHICLE_FIRE",
                priority = 2,
                alarmLevel = 2,
                noteEn = "Passenger vehicle engine compartment smoking heavily on right shoulder, driver clear.",
                noteFr = "Compartiment moteur d'un véhicule en fumée sur l'accotement droit, conducteur sorti.",
                taskEn = "Deploy attack line & confirm fuel containment",
                taskFr = "Déployer lance d'attaque et vérifier fuite de carburant",
                finalizationCodes = listOf("Extinguished & Overhauled", "Mechanical Overheat Only")
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_FIRE_ALARM",
                priority = 2,
                alarmLevel = 2,
                noteEn = "Automatic commercial pull-station activation, Zone 2 lobby, keyholder en route.",
                noteFr = "Déclenchement automatique avertisseur manuel commercial, Zone 2, responsable en route.",
                taskEn = "Inspect fire panel & verify Zone 2",
                taskFr = "Vérifier panneau d'alarme et inspecter Zone 2",
                finalizationCodes = listOf("False Alarm — Panel Reset", "System Malfunction")
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_CO_ALARM",
                priority = 3,
                alarmLevel = 1,
                noteEn = "Residential carbon monoxide detector sounding in basement, no symptoms reported.",
                noteFr = "Détecteur de monoxyde de carbone en alarme au sous-sol, aucun symptôme signalé.",
                taskEn = "Perform multi-gas sweep of all levels",
                taskFr = "Effectuer relevé multigaz sur tous les étages",
                finalizationCodes = listOf("Zero Reading — Faulty Detector", "Ventilated & Cleared")
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_ELEVATOR_RESCUE",
                priority = 3,
                alarmLevel = 1,
                noteEn = "2 occupants stuck in elevator between floors 4 and 5, calm, intercom active.",
                noteFr = "2 personnes coincées dans l'ascenseur entre les 4e et 5e étages, calmes.",
                taskEn = "Lock out power & coordinate elevator technician",
                taskFr = "Couper alimentation et coordonner technicien",
                finalizationCodes = listOf("Occupants Safely Extricated", "Cleared Prior to Arrival")
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_SMOKE_INVESTIGATION",
                priority = 4,
                alarmLevel = 1,
                noteEn = "Caller reports faint burning odor near commercial rooftop HVAC unit.",
                noteFr = "Appelant signale légère odeur de brûlé près de l'unité CVAC commerciale.",
                taskEn = "Thermal camera check of mechanical room",
                taskFr = "Vérification caméra thermique salle mécanique",
                finalizationCodes = listOf("No Hazard Found", "Referred to Building Maintenance")
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_HYDRANT_INSPECTION",
                priority = 4,
                alarmLevel = 1,
                noteEn = "Post-repair alarm panel verification & hydrant clearance check requested.",
                noteFr = "Vérification post-réparation du panneau d'alarme et dégagement de borne demandé.",
                taskEn = "Confirm panel normal & log inspection",
                taskFr = "Confirmer panneau normal et consigner vérification",
                finalizationCodes = listOf("Inspection Completed", "Referred to Prevention")
            )
        )
        UnitAgency.POLICE -> listOf(
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_ASSAULT_IN_PROGRESS",
                priority = 1,
                alarmLevel = 4,
                noteEn = "911 caller reports physical altercation outside metro entrance, suspect still on scene.",
                noteFr = "Appelant 911 signale altercation physique devant l'entrée du métro, suspect sur place.",
                taskEn = "Secure scene & separate involved parties",
                taskFr = "Sécuriser les lieux et séparer les personnes impliquées",
                finalizationCodes = listOf("Arrest Made — Report Written", "Gone on Arrival", "Parties Separated"),
                cautions = listOf(PremiseCaution("POTENTIAL VIOLENCE / CROWD", PremiseCautionSeverity.HIGH_RISK))
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_DOMESTIC_DISTURBANCE",
                priority = 1,
                alarmLevel = 3,
                noteEn = "Neighbor reports loud argument and banging in Apt 304, backup unit assigned.",
                noteFr = "Voisin signale dispute violente et coups à l'app. 304, unité de renfort assignée.",
                taskEn = "Coordinate two-unit approach & verify safety",
                taskFr = "Coordonner approche à deux unités et vérifier sécurité",
                finalizationCodes = listOf("Report Written", "Peace Restored", "Arrest Made")
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_INTRUSION_ALARM",
                priority = 2,
                alarmLevel = 2,
                noteEn = "Motion sensor triggered in rear stockroom after hours, monitoring company notified.",
                noteFr = "Détecteur de mouvement déclenché dans l'arrière-boutique hors heures d'ouverture.",
                taskEn = "Check perimeter doors & rear alley",
                taskFr = "Vérifier portes périmétriques et ruelle arrière",
                finalizationCodes = listOf("Premise Secure — False Alarm", "Forced Entry — Report Written")
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_SUSPICIOUS_VEHICLE",
                priority = 2,
                alarmLevel = 2,
                noteEn = "Unlit dark sedan idling behind commercial plaza for 40 min, plate partially obscured.",
                noteFr = "Berline foncée feux éteints derrière centre commercial depuis 40 min.",
                taskEn = "Run CRPQ/SAAQ plate check & identify occupants",
                taskFr = "Vérifier plaque CRPQ/SAAQ et identifier occupants",
                finalizationCodes = listOf("Checked — No Offense", "Vehicle Gone on Arrival", "Citation Issued")
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_MINOR_COLLISION",
                priority = 3,
                alarmLevel = 1,
                noteEn = "2-car fender-bender in right lane, no injuries, drivers exchanging info but blocking bus lane.",
                noteFr = "Accrochage 2 véhicules voie de droite, sans blessé, voie d'autobus obstruée.",
                taskEn = "Assist moving vehicles & complete joint report",
                taskFr = "Dégager les véhicules et assister constat amiable",
                finalizationCodes = listOf("Report Written", "Cleared — Drivers Exchanged Info")
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_WELLNESS_CHECK",
                priority = 3,
                alarmLevel = 1,
                noteEn = "Employer concerned after staff member missed shift and phone went straight to voicemail.",
                noteFr = "Employeur inquiet suite à une absence inhabituelle, boîte vocale directe.",
                taskEn = "Make contact & confirm wellbeing",
                taskFr = "Établir contact et confirmer bien-être",
                finalizationCodes = listOf("Subject Safe & Verified", "Referred to EMS", "No Answer — Follow-Up")
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_NOISE_COMPLAINT",
                priority = 4,
                alarmLevel = 1,
                noteEn = "Repeated noise complaint regarding amplified music from ground-floor patio.",
                noteFr = "Plainte de bruit récurrente concernant musique amplifiée sur terrasse au rez-de-chaussée.",
                taskEn = "Advise occupant & document bylaw warning",
                taskFr = "Aviser l'occupant et consigner avertissement municipal",
                finalizationCodes = listOf("Warning Issued", "Quiet on Arrival", "Bylaw Infraction Issued")
            ),
            SimulatedCallTemplate(
                typeCode = "INC_TYPE_PARKING_OBSTRUCTION",
                priority = 4,
                alarmLevel = 1,
                noteEn = "Delivery van parked across fire lane and driveway entrance, driver not located.",
                noteFr = "Fourgonnette stationnée devant voie pompier et entrée charretière, conducteur absent.",
                taskEn = "Issue ticket & arrange towing if driver absent",
                taskFr = "Émettre constat et demander remorquage au besoin",
                finalizationCodes = listOf("Vehicle Moved by Driver", "Ticket & Towed", "Gone on Arrival")
            )
        )
    }

    fun simulateIncomingDispatchCall() {
        cancelAutoDispatchTimer()
        val state = _uiState.value
        val lang = state.language
        val isFrench = lang == AppLanguage.FR
        val unitId = state.resourceId
        val ts = currentShiftTimeLabel()
        val nowEpoch = currentEpochMillis()

        val pool = scenariosForAgency(state.vehicleAgency)
        // Pick a varied scenario avoiding repeating the exact same call nature back-to-back
        val candidateScenarios = pool.filter { it.typeCode != lastSimulatedCallType }.ifEmpty { pool }
        val scenario = candidateScenarios[(simulatedScenarioCursor * 3 + state.elapsedTickerSeconds) % candidateScenarios.size]
        simulatedScenarioCursor += 1

        // Pick a Greater Montreal / Laval address avoiding repeating the exact same address back-to-back
        val candidateLocations = montrealLavalLocations.filter { it.address != lastSimulatedAddress }.ifEmpty { montrealLavalLocations }
        val location = candidateLocations[(simulatedScenarioCursor * 5 + state.elapsedTickerSeconds) % candidateLocations.size]

        lastSimulatedCallType = scenario.typeCode
        lastSimulatedAddress = location.address

        simulatedIncidentCounter += 1
        val seq = "261201-${simulatedIncidentCounter.toString().padStart(4, '0')}"

        val ongoingStatuses = setOf(
            ResourceStatus.DISPATCHED,
            ResourceStatus.EN_ROUTE,
            ResourceStatus.ON_SCENE,
            ResourceStatus.TRANSPORTING
        )
        val hasActiveOngoing = incidents.value.any { it.isAssignedToMe && it.isActive && !it.isDisposed } &&
            state.unitStatus in ongoingStatuses

        val agencyName = when (state.vehicleAgency) {
            UnitAgency.EMS -> "Urgences-santé"
            UnitAgency.FIRE -> "SIM / SSIL"
            UnitAgency.POLICE -> "SPVM / SPL"
        }
        val dispatcherAuthor = when (state.vehicleAgency) {
            UnitAgency.EMS -> "CTI1 Dispatch"
            UnitAgency.FIRE -> "CAUC Fire Dispatch"
            UnitAgency.POLICE -> "CRU Police Dispatch"
        }
        val noteBody = if (isFrench) scenario.noteFr else scenario.noteEn
        val taskTitle = if (isFrench) scenario.taskFr else scenario.taskEn
        val initialTasks = if (!taskTitle.isNullOrBlank()) {
            listOf(ResponseTask("T-SIM-$simulatedIncidentCounter", taskTitle, false))
        } else emptyList()

        val newIncident = ResponseIncident(
            sequenceNumber = seq,
            responseType = scenario.typeCode,
            priority = scenario.priority,
            status = if (hasActiveOngoing) "Stacked" else "Dispatched",
            address = location.address,
            crossStreet = location.crossStreet,
            alarmLevel = scenario.alarmLevel,
            origin = "CAD",
            dispatchGroup = location.dispatchGroup,
            agency = agencyName,
            createdTime = ts,
            elapsedSeconds = 0,
            isAssignedToMe = true,
            isActive = !hasActiveOngoing,
            isWaiting = false,
            isStacked = hasActiveOngoing,
            isAcknowledged = false,
            acknowledgedAt = null,
            isDisposed = false,
            lat = location.lat,
            lng = location.lng,
            dispatchedResources = listOf(if (hasActiveOngoing) "(S)$unitId" else "(A)$unitId"),
            notes = listOf(
                ResponseNote(
                    id = "N-SIM-$simulatedIncidentCounter",
                    timestamp = ts,
                    author = dispatcherAuthor,
                    workstation = "CAD-SIM",
                    text = noteBody,
                    entryKind = "DISPATCH"
                )
            ),
            tasks = initialTasks,
            persons = emptyList(),
            vehicles = emptyList(),
            callers = listOf(CallerInfo("911 Caller", "514-555-01${(10..99).random()}", noteBody.take(48))),
            availableFinalizationCodes = scenario.finalizationCodes,
            premiseCautions = scenario.cautions
        )

        cadBus.addSimulatedIncident(newIncident)
        if (!hasActiveOngoing) {
            cadBus.updateUnitStatus(unitId, ResourceStatus.DISPATCHED)
        }
        unackedElapsedBySeq[seq] = 0
        PlatformChatAudio.playDispatchAlert(priority = scenario.priority)
        syncUnacknowledgedAlertLoop()

        val localizedType = CadDictionary.localizeIncidentType(scenario.typeCode, lang)
        val logTitle = if (hasActiveOngoing) {
            CadDictionary.getForLanguage(lang, "SHIFT_LOG_STACKED_TITLE_FMT", seq)
        } else {
            CadDictionary.getForLanguage(lang, "SHIFT_LOG_DISPATCH_TITLE_FMT", seq)
        }
        val logEntry = ShiftLogEntry(
            id = "SL-SIM-$simulatedIncidentCounter",
            timestamp = ts,
            epochMillis = nowEpoch,
            title = logTitle,
            subtitle = "P${scenario.priority} • $localizedType • ${location.address}",
            kind = ShiftLogKind.DISPATCH
        )
        val syncedHm = currentHourMinute()
        val toast = if (hasActiveOngoing) {
            CadDictionary.getForLanguage(lang, "DISPATCH_STACKED_CALL_TOAST_FMT", seq, scenario.priority, localizedType)
        } else {
            CadDictionary.getForLanguage(lang, "DISPATCH_NEW_CALL_TOAST_FMT", seq, scenario.priority, localizedType)
        }

        _uiState.update { cur ->
            cur.copy(
                selectedIncidentSeq = if (hasActiveOngoing) cur.selectedIncidentSeq else seq,
                unitStatus = if (hasActiveOngoing) cur.unitStatus else ResourceStatus.DISPATCHED,
                syncedEventCount = cur.syncedEventCount + 1,
                lastSyncedTime = syncedHm,
                shiftLogEntries = cur.shiftLogEntries + logEntry,
                toastMessage = toast
            )
        }
    }

    fun acknowledgeIncident(seq: String, setEnRoute: Boolean = false) {
        val state = _uiState.value
        val lang = state.language
        val unitId = state.resourceId
        val ts = currentShiftTimeLabel()
        val nowEpoch = currentEpochMillis()
        val syncedHm = currentHourMinute()
        val inc = incidents.value.firstOrNull { it.sequenceNumber == seq } ?: return
        val effectiveEnRoute = setEnRoute && !inc.isStacked && inc.isActive

        cadBus.acknowledgeIncident(seq, ts, setEnRoute = effectiveEnRoute)
        unackedElapsedBySeq.remove(seq)
        overdueLoggedSeqs.remove(seq)
        syncUnacknowledgedAlertLoop()
        val timelineNote = if (effectiveEnRoute) {
            CadDictionary.getForLanguage(lang, "TIMELINE_ACK_EN_ROUTE_NOTE_FMT", unitId, ts)
        } else {
            CadDictionary.getForLanguage(lang, "TIMELINE_ACK_NOTE_FMT", unitId, ts)
        }
        cadBus.addIncidentNote(
            sequenceNumber = seq,
            author = "$unitId Status",
            text = timelineNote,
            attachmentName = null,
            entryKind = "STATUS"
        )
        if (effectiveEnRoute) {
            cadBus.updateUnitStatus(unitId, ResourceStatus.EN_ROUTE)
            cancelAutoDispatchTimer()
        }

        val logTitle = if (effectiveEnRoute) {
            CadDictionary.getForLanguage(lang, "SHIFT_LOG_ACK_EN_ROUTE_TITLE_FMT", seq)
        } else {
            CadDictionary.getForLanguage(lang, "SHIFT_LOG_ACK_TITLE_FMT", seq)
        }
        val logSub = CadDictionary.getForLanguage(lang, "SHIFT_LOG_ACK_SUB_FMT", unitId, ts)
        val logEntry = ShiftLogEntry(
            id = "SL-ACK-${state.elapsedTickerSeconds}-${state.shiftLogEntries.size}",
            timestamp = ts,
            epochMillis = nowEpoch,
            title = logTitle,
            subtitle = logSub,
            kind = ShiftLogKind.STATUS
        )
        val toast = if (effectiveEnRoute) {
            CadDictionary.getForLanguage(lang, "DISPATCH_ACK_EN_ROUTE_TOAST_FMT", seq, ts)
        } else {
            CadDictionary.getForLanguage(lang, "DISPATCH_ACK_TOAST_FMT", seq, ts)
        }

        _uiState.update { cur ->
            cur.copy(
                unitStatus = if (effectiveEnRoute) ResourceStatus.EN_ROUTE else cur.unitStatus,
                syncedEventCount = cur.syncedEventCount + 1,
                lastSyncedTime = syncedHm,
                shiftLogEntries = cur.shiftLogEntries + logEntry,
                toastMessage = toast
            )
        }
    }

    fun assignStackedIncident(seq: String) {
        cancelAutoDispatchTimer()
        val inc = incidents.value.firstOrNull { it.sequenceNumber == seq }
        cadBus.assignIncidentAsActive(seq)
        unackedElapsedBySeq.remove(seq)
        overdueLoggedSeqs.remove(seq)
        syncUnacknowledgedAlertLoop()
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
        cancelAutoDispatchTimer()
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

    fun addInvolvedPerson(
        seq: String,
        fullName: String,
        role: String,
        ageOrDob: String,
        phone: String,
        notes: String
    ) {
        val cleanName = fullName.trim()
        if (cleanName.isEmpty()) return
        val state = _uiState.value
        val lang = state.language
        val ts = currentShiftTimeLabel()
        val nowEpoch = currentEpochMillis()
        val syncedHm = currentHourMinute()
        val cleanRole = role.trim()
        val cleanAgeOrDob = ageOrDob.trim().takeIf { it.isNotEmpty() }
        val parsedAge = cleanAgeOrDob?.toIntOrNull()?.takeIf { it in 1..120 } ?: 0
        val cleanPhone = phone.trim().takeIf { it.isNotEmpty() }
        val cleanNotes = notes.trim().takeIf { it.isNotEmpty() }

        val person = AffectedPerson(
            id = "P-${state.elapsedTickerSeconds}-${(100..999).random()}",
            fullName = cleanName,
            involvement = cleanRole,
            age = parsedAge,
            ageOrDob = cleanAgeOrDob,
            phone = cleanPhone,
            notes = cleanNotes
        )
        cadBus.addInvolvedPerson(seq, person)

        val detailsSuffix = listOfNotNull(
            cleanAgeOrDob,
            cleanPhone,
            cleanNotes
        ).joinToString(" • ").let { if (it.isNotEmpty()) " — $it" else "" }

        val timelineText = CadDictionary.getForLanguage(lang, "TIMELINE_INVOLVED_PERSON_FMT", cleanName, cleanRole, ts) + detailsSuffix
        val author = "${state.resourceId} ${CadDictionary.getForLanguage(lang, "INVOLVED_AUTHOR_SUFFIX")}"
        cadBus.addIncidentNote(
            sequenceNumber = seq,
            author = author,
            text = timelineText,
            attachmentName = null,
            entryKind = "FIELD_NOTE",
            timestamp = ts
        )

        val logEntry = ShiftLogEntry(
            id = "SL-INV-P-${state.elapsedTickerSeconds}-${state.shiftLogEntries.size}",
            timestamp = ts,
            epochMillis = nowEpoch,
            title = CadDictionary.getForLanguage(lang, "SHIFT_LOG_INVOLVED_TITLE_FMT", seq),
            subtitle = CadDictionary.getForLanguage(lang, "SHIFT_LOG_INVOLVED_PERSON_SUB_FMT", cleanName, cleanRole) + detailsSuffix,
            kind = ShiftLogKind.NOTE
        )
        _uiState.update { cur ->
            cur.copy(
                syncedEventCount = cur.syncedEventCount + 1,
                lastSyncedTime = syncedHm,
                shiftLogEntries = cur.shiftLogEntries + logEntry,
                toastMessage = CadDictionary.getForLanguage(lang, "INVOLVED_ADDED_TOAST_FMT", seq, cleanName)
            )
        }
    }

    fun addInvolvedVehicle(
        seq: String,
        plate: String,
        provinceState: String,
        makeModel: String,
        color: String,
        role: String,
        notes: String
    ) {
        val state = _uiState.value
        val lang = state.language
        val cleanPlate = plate.trim().uppercase()
        val cleanMakeModel = makeModel.trim()
        if (cleanPlate.isEmpty() && cleanMakeModel.isEmpty()) return

        val ts = currentShiftTimeLabel()
        val nowEpoch = currentEpochMillis()
        val syncedHm = currentHourMinute()
        val cleanProv = provinceState.trim().uppercase().takeIf { it.isNotEmpty() }
        val cleanColor = color.trim()
        val cleanRole = role.trim()
        val cleanNotes = notes.trim().takeIf { it.isNotEmpty() }
        val displayPlate = cleanPlate.ifEmpty { CadDictionary.getForLanguage(lang, "INVOLVED_VEHICLE_NO_PLATE") }

        val vehicle = AffectedVehicle(
            id = "V-${state.elapsedTickerSeconds}-${(100..999).random()}",
            plate = displayPlate,
            makeModel = cleanMakeModel,
            color = cleanColor,
            involvement = cleanRole,
            provinceState = cleanProv,
            notes = cleanNotes
        )
        cadBus.addInvolvedVehicle(seq, vehicle)

        val vehicleSummary = listOfNotNull(
            if (cleanProv != null) "$displayPlate ($cleanProv)" else displayPlate,
            cleanColor.takeIf { it.isNotEmpty() },
            cleanMakeModel.takeIf { it.isNotEmpty() }
        ).joinToString(" • ")
        val notesSuffix = cleanNotes?.let { " — $it" }.orEmpty()

        val timelineText = CadDictionary.getForLanguage(lang, "TIMELINE_INVOLVED_VEHICLE_FMT", vehicleSummary, cleanRole, ts) + notesSuffix
        val author = "${state.resourceId} ${CadDictionary.getForLanguage(lang, "INVOLVED_AUTHOR_SUFFIX")}"
        cadBus.addIncidentNote(
            sequenceNumber = seq,
            author = author,
            text = timelineText,
            attachmentName = null,
            entryKind = "FIELD_NOTE",
            timestamp = ts
        )

        val logEntry = ShiftLogEntry(
            id = "SL-INV-V-${state.elapsedTickerSeconds}-${state.shiftLogEntries.size}",
            timestamp = ts,
            epochMillis = nowEpoch,
            title = CadDictionary.getForLanguage(lang, "SHIFT_LOG_INVOLVED_TITLE_FMT", seq),
            subtitle = CadDictionary.getForLanguage(lang, "SHIFT_LOG_INVOLVED_VEHICLE_SUB_FMT", vehicleSummary, cleanRole) + notesSuffix,
            kind = ShiftLogKind.NOTE
        )
        _uiState.update { cur ->
            cur.copy(
                syncedEventCount = cur.syncedEventCount + 1,
                lastSyncedTime = syncedHm,
                shiftLogEntries = cur.shiftLogEntries + logEntry,
                toastMessage = CadDictionary.getForLanguage(lang, "INVOLVED_ADDED_TOAST_FMT", seq, displayPlate)
            )
        }
    }

    fun addInvolvedCaller(
        seq: String,
        name: String,
        isAnonymous: Boolean,
        phone: String,
        relationOrLocation: String,
        notes: String
    ) {
        val state = _uiState.value
        val lang = state.language
        val resolvedName = if (isAnonymous || name.trim().isEmpty()) {
            CadDictionary.getForLanguage(lang, "INVOLVED_CALLER_ANONYMOUS")
        } else {
            name.trim()
        }
        val cleanPhone = phone.trim()
        val cleanRelation = relationOrLocation.trim().takeIf { it.isNotEmpty() }
        val cleanNotes = notes.trim()
        if (!isAnonymous && name.trim().isEmpty() && cleanPhone.isEmpty() && cleanNotes.isEmpty()) return

        val ts = currentShiftTimeLabel()
        val nowEpoch = currentEpochMillis()
        val syncedHm = currentHourMinute()

        val caller = CallerInfo(
            name = resolvedName,
            phone = cleanPhone,
            notes = cleanNotes,
            relationOrLocation = cleanRelation
        )
        cadBus.addInvolvedCaller(seq, caller)

        val detailsSuffix = listOfNotNull(
            cleanPhone.takeIf { it.isNotEmpty() },
            cleanRelation,
            cleanNotes.takeIf { it.isNotEmpty() }
        ).joinToString(" • ").let { if (it.isNotEmpty()) " — $it" else "" }

        val timelineText = CadDictionary.getForLanguage(lang, "TIMELINE_INVOLVED_CALLER_FMT", resolvedName, ts) + detailsSuffix
        val author = "${state.resourceId} ${CadDictionary.getForLanguage(lang, "INVOLVED_AUTHOR_SUFFIX")}"
        cadBus.addIncidentNote(
            sequenceNumber = seq,
            author = author,
            text = timelineText,
            attachmentName = null,
            entryKind = "FIELD_NOTE",
            timestamp = ts
        )

        val logEntry = ShiftLogEntry(
            id = "SL-INV-C-${state.elapsedTickerSeconds}-${state.shiftLogEntries.size}",
            timestamp = ts,
            epochMillis = nowEpoch,
            title = CadDictionary.getForLanguage(lang, "SHIFT_LOG_INVOLVED_TITLE_FMT", seq),
            subtitle = CadDictionary.getForLanguage(lang, "SHIFT_LOG_INVOLVED_CALLER_SUB_FMT", resolvedName) + detailsSuffix,
            kind = ShiftLogKind.NOTE
        )
        _uiState.update { cur ->
            cur.copy(
                syncedEventCount = cur.syncedEventCount + 1,
                lastSyncedTime = syncedHm,
                shiftLogEntries = cur.shiftLogEntries + logEntry,
                toastMessage = CadDictionary.getForLanguage(lang, "INVOLVED_ADDED_TOAST_FMT", seq, resolvedName)
            )
        }
    }

    fun finalizeIncident(seq: String, codes: List<String>) {
        val state = _uiState.value
        val lang = state.language
        val unitId = state.resourceId
        val ts = currentShiftTimeLabel()
        val nowEpoch = currentEpochMillis()
        val syncedHm = currentHourMinute()
        val codeSummary = if (codes.isEmpty()) CadDictionary.getForLanguage(lang, "STATUS_CLEARED") else codes.joinToString(", ")

        cadBus.finalizeIncident(seq, codes)
        unackedElapsedBySeq.remove(seq)
        overdueLoggedSeqs.remove(seq)
        syncUnacknowledgedAlertLoop()

        val clearLogEntry = ShiftLogEntry(
            id = "SL-CLR-${state.elapsedTickerSeconds}-${state.shiftLogEntries.size}",
            timestamp = ts,
            epochMillis = nowEpoch,
            title = CadDictionary.getForLanguage(lang, "SHIFT_LOG_CLEARED_TITLE_FMT", seq),
            subtitle = CadDictionary.getForLanguage(lang, "SHIFT_LOG_CLEARED_SUB_FMT", codeSummary),
            kind = ShiftLogKind.CLEAR
        )

        // Automatically promote highest-priority stacked call assigned to this unit
        val nextStacked = incidents.value
            .filter { it.isAssignedToMe && !it.isDisposed && !it.isActive && it.isStacked }
            .sortedWith(compareBy<ResponseIncident> { it.priority }.thenByDescending { it.elapsedSeconds })
            .firstOrNull()

        if (nextStacked != null) {
            cadBus.promoteStackedIncident(nextStacked.sequenceNumber, unitId)
            cadBus.updateUnitStatus(unitId, ResourceStatus.DISPATCHED)
            cadBus.addIncidentNote(
                sequenceNumber = nextStacked.sequenceNumber,
                author = "$unitId Status",
                text = CadDictionary.getForLanguage(lang, "TIMELINE_PROMOTED_NOTE_FMT", ts),
                attachmentName = null,
                entryKind = "STATUS"
            )
            val promotedType = CadDictionary.localizeIncidentType(nextStacked.responseType, lang)
            val promoteLogEntry = ShiftLogEntry(
                id = "SL-PROM-${state.elapsedTickerSeconds}-${state.shiftLogEntries.size + 1}",
                timestamp = ts,
                epochMillis = nowEpoch + 1L,
                title = CadDictionary.getForLanguage(lang, "SHIFT_LOG_PROMOTED_TITLE_FMT", nextStacked.sequenceNumber),
                subtitle = CadDictionary.getForLanguage(
                    lang,
                    "SHIFT_LOG_PROMOTED_SUB_FMT",
                    nextStacked.priority,
                    promotedType,
                    nextStacked.address
                ),
                kind = ShiftLogKind.DISPATCH
            )
            _uiState.update {
                it.copy(
                    unitStatus = ResourceStatus.DISPATCHED,
                    selectedIncidentSeq = nextStacked.sequenceNumber,
                    selectedDetailTab = ResponseDetailTab.DETAILS,
                    currentScreen = CadScreen.RESPONSES,
                    bestRouteActive = false,
                    syncedEventCount = it.syncedEventCount + 2,
                    lastSyncedTime = syncedHm,
                    shiftCallsHandled = it.shiftCallsHandled + 1,
                    shiftLogEntries = it.shiftLogEntries + clearLogEntry + promoteLogEntry,
                    toastMessage = CadDictionary.getForLanguage(
                        lang,
                        "DISPATCH_PROMOTED_TOAST_FMT",
                        seq,
                        nextStacked.sequenceNumber
                    )
                )
            }
            cancelAutoDispatchTimer()
        } else {
            cadBus.updateUnitStatus(unitId, ResourceStatus.AVAILABLE)
            _uiState.update {
                it.copy(
                    unitStatus = ResourceStatus.AVAILABLE,
                    selectedIncidentSeq = null,
                    selectedDetailTab = ResponseDetailTab.DETAILS,
                    currentScreen = CadScreen.RESPONSES,
                    bestRouteActive = false,
                    syncedEventCount = it.syncedEventCount + 1,
                    lastSyncedTime = syncedHm,
                    shiftCallsHandled = it.shiftCallsHandled + 1,
                    shiftLogEntries = it.shiftLogEntries + clearLogEntry,
                    toastMessage = CadDictionary.getForLanguage(lang, "DISPATCH_CLEARED_AVAILABLE_TOAST_FMT", seq)
                )
            }
            maybeScheduleAutoDispatch()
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
                droppedMapPin = null,
                focusedMapUnit = null,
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

    private fun UnitResource.toFleetUnitMarker(): FleetUnitMarker = FleetUnitMarker(
        unitId = unitId,
        agencyLabel = agency,
        status = status,
        activeIncident = activeIncident,
        crew = agents,
        lat = lat,
        lng = lng
    )

    fun messageUnit(unit: UnitResource) {
        messageFleetUnit(unit.toFleetUnitMarker())
    }

    fun routeToUnit(unit: UnitResource) {
        routeToFleetUnit(unit.toFleetUnitMarker())
    }

    fun locateUnitOnMap(unit: UnitResource) {
        val ownUnitId = _uiState.value.resourceId
        if (unit.unitId.equals(ownUnitId, ignoreCase = true)) {
            _uiState.update {
                it.copy(
                    droppedMapPin = null,
                    focusedMapUnit = null,
                    currentScreen = CadScreen.MAP
                )
            }
            locateDeviceGps()
            return
        }
        val existing = _fleetUnits.value.firstOrNull { it.unitId.equals(unit.unitId, ignoreCase = true) }
        val marker = existing ?: unit.toFleetUnitMarker().also { created ->
            _fleetUnits.update { list -> list + created }
        }
        _uiState.update {
            it.copy(
                droppedMapPin = null,
                focusedMapUnit = marker,
                layerConfig = it.layerConfig.copy(
                    liveFleetUnits = true,
                    showAllAgencies = true
                ),
                currentScreen = CadScreen.MAP
            )
        }
    }

    fun clearFocusedMapUnit() {
        _uiState.update { it.copy(focusedMapUnit = null) }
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
                droppedMapPin = null,
                focusedMapUnit = null,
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
                droppedMapPin = null,
                focusedMapUnit = null,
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
                droppedMapPin = null,
                focusedMapUnit = null,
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
        cancelAutoDispatchTimer()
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

    fun receiveChatMessage(
        threadId: String,
        sender: String,
        body: String,
        isUrgent: Boolean = false,
        audioFilePath: String? = null,
        audioDurationSeconds: Int = 0,
        photoFilePath: String? = null,
        photoCaption: String? = null
    ) {
        val isViewingThread = _uiState.value.currentScreen == CadScreen.CHAT &&
            _uiState.value.selectedChatThreadId == threadId
        val msgId = cadBus.receiveChatMessage(
            threadId = threadId,
            sender = sender,
            body = body,
            isUrgent = isUrgent,
            audioFilePath = audioFilePath,
            audioDurationSeconds = audioDurationSeconds,
            photoFilePath = photoFilePath,
            photoCaption = photoCaption,
            markAsRead = isViewingThread
        )
        if (msgId != null && isUrgent) {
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
                focusedMapUnit = null,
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
