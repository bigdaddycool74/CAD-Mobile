package com.emeres.mobilecad.state

import com.emeres.mobilecad.data.AvlRepository
import com.emeres.mobilecad.data.CadBusRepository
import com.emeres.mobilecad.data.GisRepository
import com.emeres.mobilecad.data.MockAvlRepository
import com.emeres.mobilecad.data.MockCadBusRepository
import com.emeres.mobilecad.data.MockGisRepository
import com.emeres.mobilecad.data.defaultSosAlert
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.model.CadScreen
import com.emeres.mobilecad.model.MsiQueryResult
import com.emeres.mobilecad.model.ResourceStatus
import com.emeres.mobilecad.model.ResponseDetailTab
import com.emeres.mobilecad.model.ResponseFilter
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.model.ServerConfig
import com.emeres.mobilecad.model.SosAlert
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
    val nightMode: Boolean = false,
    val language: AppLanguage = AppLanguage.EN,
    val currentScreen: CadScreen = CadScreen.HOME,
    val selectedDetailTab: ResponseDetailTab = ResponseDetailTab.DETAILS,
    val selectedFilter: ResponseFilter = ResponseFilter.MY_RESPONSES,
    val selectedIncidentSeq: String? = "260511-0002",
    val username: String = "mobile1",
    val role: String = "Mobile CCS",
    val resourceId: String = "AMB1",
    val vehicleId: String = "VEH-401",
    val unitStatus: ResourceStatus = ResourceStatus.DISPATCHED,
    val serverConfig: ServerConfig = ServerConfig(),
    val showServerSettings: Boolean = false,
    val activeSosAlert: SosAlert? = null,
    val unreadSosCount: Int = 0,
    val showPolygons: Boolean = true,
    val bestRouteActive: Boolean = false,
    val routeWaypoints: List<Pair<Double, Double>> = emptyList(),
    val msiResults: List<MsiQueryResult> = emptyList(),
    val selectedChatThreadId: String = "CTI1",
    val elapsedTickerSeconds: Int = 0,
    val toastMessage: String? = null
)

class CadViewModel(
    val cadBus: CadBusRepository = MockCadBusRepository(),
    val avl: AvlRepository = MockAvlRepository(),
    val gis: GisRepository = MockGisRepository()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    private val _uiState = MutableStateFlow(CadUiState())
    val uiState: StateFlow<CadUiState> = _uiState.asStateFlow()

    val incidents = cadBus.incidents
    val units = cadBus.units
    val chatThreads = cadBus.chatThreads
    val isConnected = cadBus.isConnected
    val currentLat = avl.currentLat
    val currentLng = avl.currentLng
    val accuracyMeters = avl.accuracyMeters
    val altitudeMeters = avl.altitudeMeters

    init {
        scope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { it.copy(elapsedTickerSeconds = it.elapsedTickerSeconds + 1) }
            }
        }
    }

    fun toggleNightMode() {
        _uiState.update { it.copy(nightMode = !it.nightMode) }
    }

    fun toggleLanguage() {
        _uiState.update {
            val next = if (it.language == AppLanguage.EN) AppLanguage.FR else AppLanguage.EN
            it.copy(language = next)
        }
    }

    fun openServerSettings(open: Boolean) {
        _uiState.update { it.copy(showServerSettings = open) }
    }

    fun updateServerConfig(config: ServerConfig) {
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

    fun login(username: String, password: String, role: String, resourceId: String, vehicleId: String) {
        if (username.isBlank() || resourceId.isBlank()) {
            _uiState.update { it.copy(toastMessage = "Username & Resource ID required") }
            return
        }
        val cleanUnit = resourceId.trim().uppercase()
        val cleanUser = username.trim()
        cadBus.connectAndHandshake(_uiState.value.serverConfig, cleanUnit, cleanUser, role)
        _uiState.update {
            it.copy(
                isLoggedIn = true,
                username = cleanUser,
                role = role.ifBlank { "Mobile CCS" },
                resourceId = cleanUnit,
                vehicleId = vehicleId.trim(),
                currentScreen = CadScreen.HOME,
                toastMessage = null
            )
        }
    }

    fun logout() {
        cadBus.disconnect()
        _uiState.update {
            it.copy(
                isLoggedIn = false,
                currentScreen = CadScreen.HOME,
                bestRouteActive = false,
                activeSosAlert = null
            )
        }
    }

    fun navigate(screen: CadScreen) {
        _uiState.update { it.copy(currentScreen = screen) }
    }

    fun selectIncident(seq: String, openDetails: Boolean = true) {
        _uiState.update {
            it.copy(
                selectedIncidentSeq = seq,
                currentScreen = if (openDetails) CadScreen.RESPONSE_DETAILS else it.currentScreen
            )
        }
    }

    fun selectDetailTab(tab: ResponseDetailTab) {
        _uiState.update { it.copy(selectedDetailTab = tab) }
    }

    fun selectFilter(filter: ResponseFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun changeResourceStatus(status: ResourceStatus) {
        cadBus.updateUnitStatus(_uiState.value.resourceId, status)
        _uiState.update { it.copy(unitStatus = status) }
    }

    fun assignStackedIncident(seq: String) {
        cadBus.assignIncidentAsActive(seq)
        _uiState.update {
            it.copy(
                selectedIncidentSeq = seq,
                unitStatus = ResourceStatus.DISPATCHED,
                toastMessage = "Assigned $seq"
            )
        }
    }

    fun addNote(seq: String, text: String, attachmentName: String? = null) {
        val author = "${_uiState.value.resourceId}[${_uiState.value.username}]"
        cadBus.addIncidentNote(seq, author, text, attachmentName)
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
        _uiState.update { it.copy(bestRouteActive = false, routeWaypoints = emptyList()) }
    }

    fun togglePolygons() {
        _uiState.update { it.copy(showPolygons = !it.showPolygons) }
    }

    fun triggerIncomingSosTest() {
        _uiState.update {
            it.copy(
                activeSosAlert = defaultSosAlert(),
                unreadSosCount = it.unreadSosCount + 1
            )
        }
    }

    fun sendMySos() {
        _uiState.update {
            it.copy(
                toastMessage = "SOS transmitted with GPS (${currentLat.value}, ${currentLng.value})"
            )
        }
    }

    fun dismissSosAlert() {
        _uiState.update { it.copy(activeSosAlert = null) }
    }

    fun navigateToSos() {
        val sos = _uiState.value.activeSosAlert ?: return
        val waypoints = gis.computeRouteWaypoints(currentLat.value, currentLng.value, sos.lat, sos.lng)
        _uiState.update {
            it.copy(
                activeSosAlert = null,
                bestRouteActive = true,
                routeWaypoints = waypoints,
                currentScreen = CadScreen.MAP
            )
        }
    }

    fun createSia(address: String, type: String, priority: Int) {
        val created = cadBus.createSiaIncident(address, type, priority, _uiState.value.resourceId)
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

    fun selectChatThread(threadId: String) {
        _uiState.update { it.copy(selectedChatThreadId = threadId) }
    }

    fun sendChat(body: String) {
        val sender = _uiState.value.resourceId
        cadBus.sendChatMessage(_uiState.value.selectedChatThreadId, sender, body)
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }
}
