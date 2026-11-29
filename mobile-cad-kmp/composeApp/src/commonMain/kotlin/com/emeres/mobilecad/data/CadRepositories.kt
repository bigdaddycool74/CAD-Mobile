package com.emeres.mobilecad.data

import com.emeres.mobilecad.model.AffectedPerson
import com.emeres.mobilecad.model.AffectedVehicle
import com.emeres.mobilecad.model.CallerInfo
import com.emeres.mobilecad.model.ChatMessage
import com.emeres.mobilecad.model.ChatThread
import com.emeres.mobilecad.model.MsiQueryResult
import com.emeres.mobilecad.model.ResourceStatus
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.model.ResponseNote
import com.emeres.mobilecad.model.ResponseTask
import com.emeres.mobilecad.model.ServerConfig
import com.emeres.mobilecad.model.ServerPreset
import com.emeres.mobilecad.model.SosAlert
import com.emeres.mobilecad.model.UnitResource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

interface CadBusRepository {
    val isConnected: StateFlow<Boolean>
    val incidents: StateFlow<List<ResponseIncident>>
    val units: StateFlow<List<UnitResource>>
    val chatThreads: StateFlow<List<ChatThread>>
    val presets: List<ServerPreset>

    fun connectAndHandshake(config: ServerConfig, unitId: String, username: String, role: String): Boolean
    fun disconnect()
    fun updateUnitStatus(unitId: String, status: ResourceStatus)
    fun assignIncidentAsActive(sequenceNumber: String)
    fun addIncidentNote(sequenceNumber: String, author: String, text: String, attachmentName: String? = null)
    fun toggleTask(sequenceNumber: String, taskId: String)
    fun finalizeIncident(sequenceNumber: String, codes: List<String>)
    fun createSiaIncident(address: String, type: String, priority: Int, unitId: String): ResponseIncident
    fun updateIncidentCoordinates(sequenceNumber: String, lat: Double, lng: Double)
    fun sendChatMessage(
        threadId: String,
        sender: String,
        body: String,
        isUrgent: Boolean = false,
        audioFilePath: String? = null,
        audioDurationSeconds: Int = 0
    )
    fun togglePinChatThread(threadId: String)
    fun toggleReadChatThread(threadId: String)
    fun markChatThreadRead(threadId: String)
    fun toggleMuteChatThread(threadId: String)
    fun deleteChatThread(threadId: String)
    fun createChatThread(title: String, isGroup: Boolean, idHint: String? = null): String
    fun executeMsiQuery(category: String, query: String): List<MsiQueryResult>
}

interface AvlRepository {
    val currentLat: StateFlow<Double>
    val currentLng: StateFlow<Double>
    val accuracyMeters: StateFlow<Float>
    val altitudeMeters: StateFlow<Double>
    fun updatePosition(lat: Double, lng: Double)
}

interface GisRepository {
    fun validateAddress(raw: String): String
    fun computeRouteWaypoints(fromLat: Double, fromLng: Double, toLat: Double, toLng: Double): List<Pair<Double, Double>>
}

class MockCadBusRepository : CadBusRepository {
    private val _isConnected = MutableStateFlow(true)
    override val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _incidents = MutableStateFlow(initialIncidents())
    override val incidents: StateFlow<List<ResponseIncident>> = _incidents.asStateFlow()

    private val _units = MutableStateFlow(initialUnits())
    override val units: StateFlow<List<UnitResource>> = _units.asStateFlow()

    private val _chatThreads = MutableStateFlow(initialChats())
    override val chatThreads: StateFlow<List<ChatThread>> = _chatThreads.asStateFlow()

    override val presets: List<ServerPreset> = listOf(
        ServerPreset(
            name = "Urgences-Santé CTI 1",
            description = "10.250.2.33:5671 • MOBILESERVER",
            config = ServerConfig(
                rabbitHost = "10.250.2.33",
                rabbitPort = 5671,
                exchange = "MOBILESERVER",
                publishRoutingKey = "DN-MOBILE1",
                avlHost = "10.250.2.33",
                avlPort = 4123
            )
        ),
        ServerPreset(
            name = "Staging Lab (VPN)",
            description = "172.18.17.143:5671 • MOBILESERVER",
            config = ServerConfig(
                rabbitHost = "172.18.17.143",
                rabbitPort = 5671,
                exchange = "MOBILESERVER",
                publishRoutingKey = "DN-MOBILE1",
                avlHost = "172.18.17.143",
                avlPort = 4123,
                geoServerHost = "172.18.17.92"
            )
        ),
        ServerPreset(
            name = "Local Simulator",
            description = "127.0.0.1:5672 • Mock CAD Bus",
            config = ServerConfig(
                rabbitHost = "127.0.0.1",
                rabbitPort = 5672,
                exchange = "MOBILESERVER",
                publishRoutingKey = "SIM-UNIT1",
                avlHost = "127.0.0.1",
                avlPort = 4123,
                avlDebugMode = true
            )
        )
    )

    override fun connectAndHandshake(
        config: ServerConfig,
        unitId: String,
        username: String,
        role: String
    ): Boolean {
        _isConnected.value = true
        return true
    }

    override fun disconnect() {
        _isConnected.value = false
    }

    override fun updateUnitStatus(unitId: String, status: ResourceStatus) {
        _units.update { list ->
            list.map { if (it.unitId.equals(unitId, ignoreCase = true)) it.copy(status = status) else it }
        }
    }

    override fun assignIncidentAsActive(sequenceNumber: String) {
        _incidents.update { list ->
            list.map { inc ->
                when {
                    inc.sequenceNumber == sequenceNumber -> inc.copy(
                        isActive = true,
                        isAssignedToMe = true,
                        isWaiting = false,
                        status = "Dispatched / Réparti"
                    )
                    inc.isAssignedToMe && inc.isActive -> inc.copy(isActive = false)
                    else -> inc
                }
            }
        }
    }

    override fun addIncidentNote(
        sequenceNumber: String,
        author: String,
        text: String,
        attachmentName: String?
    ) {
        if (text.isBlank() && attachmentName == null) return
        val newNote = ResponseNote(
            id = "N-${(1000..9999).random()}",
            timestamp = "Just now",
            author = author,
            workstation = "MOBILE-CAD",
            text = text.trim(),
            attachmentName = attachmentName
        )
        _incidents.update { list ->
            list.map { inc ->
                if (inc.sequenceNumber == sequenceNumber) {
                    inc.copy(notes = listOf(newNote) + inc.notes)
                } else inc
            }
        }
    }

    override fun toggleTask(sequenceNumber: String, taskId: String) {
        _incidents.update { list ->
            list.map { inc ->
                if (inc.sequenceNumber == sequenceNumber) {
                    inc.copy(
                        tasks = inc.tasks.map { t ->
                            if (t.id == taskId) t.copy(completed = !t.completed) else t
                        }
                    )
                } else inc
            }
        }
    }

    override fun finalizeIncident(sequenceNumber: String, codes: List<String>) {
        val codeSummary = if (codes.isEmpty()) "Cleared" else codes.joinToString(", ")
        _incidents.update { list ->
            list.map { inc ->
                if (inc.sequenceNumber == sequenceNumber) {
                    inc.copy(
                        isActive = false,
                        status = "Cleared ($codeSummary)",
                        notes = listOf(
                            ResponseNote(
                                id = "N-${(1000..9999).random()}",
                                timestamp = "Now",
                                author = "System",
                                workstation = "MOBILE-CAD",
                                text = "Finalized with codes: $codeSummary"
                            )
                        ) + inc.notes
                    )
                } else inc
            }
        }
    }

    override fun createSiaIncident(
        address: String,
        type: String,
        priority: Int,
        unitId: String
    ): ResponseIncident {
        val seq = "260513-${(1000..9999).random()}"
        val created = ResponseIncident(
            sequenceNumber = seq,
            responseType = type,
            priority = priority,
            status = "On Scene",
            address = address,
            crossStreet = "Field SIA",
            alarmLevel = 1,
            origin = "Quick Call (SIA)",
            dispatchGroup = "MTL-NORD",
            agency = "Urgences-santé",
            createdTime = "Now",
            elapsedSeconds = 0,
            isAssignedToMe = true,
            isActive = true,
            isWaiting = false,
            lat = 45.4980,
            lng = -73.6585,
            dispatchedResources = listOf("(A)$unitId"),
            notes = listOf(
                ResponseNote("N-SIA", "Now", unitId, "MOBILE-CAD", "Self-initiated response created in field.")
            ),
            tasks = emptyList(),
            persons = emptyList(),
            vehicles = emptyList(),
            callers = emptyList(),
            availableFinalizationCodes = listOf("Report Written", "No Report", "Patient Refused Care", "Gone on Arrival")
        )
        _incidents.update { list ->
            listOf(created) + list.map { if (it.isAssignedToMe) it.copy(isActive = false) else it }
        }
        return created
    }

    override fun updateIncidentCoordinates(sequenceNumber: String, lat: Double, lng: Double) {
        _incidents.update { list ->
            list.map { inc ->
                if (inc.sequenceNumber == sequenceNumber) inc.copy(lat = lat, lng = lng) else inc
            }
        }
    }

    override fun sendChatMessage(
        threadId: String,
        sender: String,
        body: String,
        isUrgent: Boolean,
        audioFilePath: String?,
        audioDurationSeconds: Int
    ) {
        if (body.isBlank() && audioFilePath == null) return
        val msg = ChatMessage(
            id = "M-${(1000..9999).random()}",
            sender = sender,
            timestamp = "Now",
            body = body.trim(),
            isFromMe = true,
            readReceipt = true,
            isUrgent = isUrgent,
            audioFilePath = audioFilePath,
            audioDurationSeconds = audioDurationSeconds
        )
        _chatThreads.update { threads ->
            threads.map { t ->
                if (t.id == threadId) t.copy(messages = t.messages + msg, unreadCount = 0) else t
            }
        }
    }

    override fun togglePinChatThread(threadId: String) {
        _chatThreads.update { threads ->
            threads.map { t -> if (t.id == threadId) t.copy(isPinned = !t.isPinned) else t }
        }
    }

    override fun toggleReadChatThread(threadId: String) {
        _chatThreads.update { threads ->
            threads.map { t ->
                if (t.id == threadId) {
                    t.copy(unreadCount = if (t.unreadCount > 0) 0 else 1)
                } else t
            }
        }
    }

    override fun markChatThreadRead(threadId: String) {
        _chatThreads.update { threads ->
            threads.map { t -> if (t.id == threadId) t.copy(unreadCount = 0) else t }
        }
    }

    override fun toggleMuteChatThread(threadId: String) {
        _chatThreads.update { threads ->
            threads.map { t -> if (t.id == threadId) t.copy(isMuted = !t.isMuted) else t }
        }
    }

    override fun deleteChatThread(threadId: String) {
        _chatThreads.update { threads -> threads.filterNot { it.id == threadId } }
    }

    override fun createChatThread(title: String, isGroup: Boolean, idHint: String?): String {
        val cleanTitle = title.trim()
        val existing = _chatThreads.value.firstOrNull {
            (!isGroup && idHint != null && it.id.equals(idHint, ignoreCase = true)) ||
                it.title.equals(cleanTitle, ignoreCase = true)
        }
        if (existing != null) return existing.id

        val newId = idHint?.takeIf { it.isNotBlank() } ?: if (isGroup) {
            "GRP-${(1000..9999).random()}"
        } else {
            "DM-${(1000..9999).random()}"
        }
        val created = ChatThread(
            id = newId,
            title = cleanTitle.ifBlank { newId },
            isGroup = isGroup,
            online = true,
            unreadCount = 0,
            messages = emptyList(),
            isPinned = false,
            isMuted = false
        )
        _chatThreads.update { listOf(created) + it }
        return newId
    }

    override fun executeMsiQuery(category: String, query: String): List<MsiQueryResult> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return when (category) {
            "Vehicle" -> listOf(
                MsiQueryResult(
                    id = "VEH-1",
                    category = "Vehicle",
                    title = "Plate: ${q.uppercase()} • 2022 Honda Civic (Silver)",
                    subtitle = "VIN: 2HGFE2F59NH501928 • Status: Valid Registration",
                    details = "Owner: Tremblay, Marc • Address: 1000 Av Laurier E, Montréal, QC • Insurance: Active"
                ),
                MsiQueryResult(
                    id = "VEH-2",
                    category = "Vehicle",
                    title = "BOLO Match Check: ${q.uppercase()}",
                    subtitle = "No active stolen vehicle alert",
                    details = "SAAQ / CRPQ query completed in 140ms via MSI SOAP ExecuteRequest."
                )
            )
            "Property" -> listOf(
                MsiQueryResult(
                    id = "PROP-1",
                    category = "Property",
                    title = "Serial: ${q.uppercase()} • Electronics / Firearm Registry",
                    subtitle = "Status: Clear — No theft report on file",
                    details = "Queried national property registry via MSI."
                )
            )
            else -> listOf(
                MsiQueryResult(
                    id = "PER-1",
                    category = "Person",
                    title = "$q • DOB: 1988-04-12",
                    subtitle = "DL: QC-T4829-110288-04 • Valid Class 5",
                    details = "Medical Alert: None • Warrants: Clear • Prior Contacts: 0"
                ),
                MsiQueryResult(
                    id = "PER-2",
                    category = "Person",
                    title = "RAMQ / Medicare Verified",
                    subtitle = "Coverage: Active",
                    details = "Matched via MSI Person Query."
                )
            )
        }
    }

    private fun initialIncidents(): List<ResponseIncident> = listOf(
        ResponseIncident(
            sequenceNumber = "260511-0002",
            responseType = "Accident avec blessé",
            priority = 1,
            status = "Dispatched / Réparti",
            address = "1000 AV LAURIER E PMR MTL",
            crossStreet = "Ru Boyer / Av Christophe-Colomb",
            alarmLevel = 5,
            origin = "CAD",
            dispatchGroup = "MTL-NORD",
            agency = "Urgences-santé",
            createdTime = "11:04:54",
            elapsedSeconds = 412,
            isAssignedToMe = true,
            isActive = true,
            lat = 45.5285,
            lng = -73.5842,
            dispatchedResources = listOf("(A)AMB1", "(S)AMB7", "(A)POL12"),
            notes = listOf(
                ResponseNote("N1", "11:05:12", "CTI1 (JS)", "CADL1", "Caller reports 2-vehicle collision, 1 conscious patient with neck pain."),
                ResponseNote("N2", "11:05:45", "System", "CADL1", "RESOURCE AMB1 HAS ACKNOWLEDGED DISPATCH"),
                ResponseNote("N3", "11:06:10", "AMB1", "MOBILE1", "Approaching Laurier E, heavy traffic near Christophe-Colomb.", "scene_front.jpg")
            ),
            tasks = listOf(
                ResponseTask("T1", "Secure scene & assess C-spine", true),
                ResponseTask("T2", "Confirm SDDH hospital destination", false),
                ResponseTask("T3", "Attach e-PCR / trauma vitals", false)
            ),
            persons = listOf(
                AffectedPerson("P1", "Bouchard, Éric", "Patient", 34, "BOUE 8804 1219", "Hôpital Notre-Dame (SDDH)")
            ),
            vehicles = listOf(
                AffectedVehicle("V1", "X94 FKL", "2021 Toyota RAV4", "Dark Blue", "Involved #1")
            ),
            callers = listOf(
                CallerInfo("Marie Gagnon", "514-555-0194", "Witness on sidewalk")
            ),
            availableFinalizationCodes = listOf(
                "Transported to Hospital",
                "Patient Refused Care",
                "Patient Refused Transport",
                "Call Cancelled Before Arrival",
                "Patient Not Located"
            )
        ),
        ResponseIncident(
            sequenceNumber = "260107-0001",
            responseType = "Malaise cardiaque",
            priority = 2,
            status = "Stacked / En attente",
            address = "8000 BD DÉCARIE MTL",
            crossStreet = "Ru de la Savane / Ru Ferrier",
            alarmLevel = 3,
            origin = "CAD",
            dispatchGroup = "MTL-NORD",
            agency = "Urgences-santé",
            createdTime = "11:29:20",
            elapsedSeconds = 185,
            isAssignedToMe = true,
            isActive = false,
            lat = 45.4977,
            lng = -73.6593,
            dispatchedResources = listOf("(S)AMB1"),
            notes = listOf(
                ResponseNote("N4", "11:29:30", "CTI1", "CADL1", "62yo male experiencing chest tightness, lobby entrance.")
            ),
            tasks = listOf(
                ResponseTask("T4", "12-lead ECG on arrival", false)
            ),
            persons = listOf(
                AffectedPerson("P2", "Lavoie, Michel", "Patient", 62, null, null)
            ),
            vehicles = emptyList(),
            callers = listOf(
                CallerInfo("Security Desk", "514-555-0142", "Main entrance unlocked")
            ),
            availableFinalizationCodes = listOf(
                "Transported to Hospital",
                "Patient Refused Care",
                "Refused Transport"
            )
        ),
        ResponseIncident(
            sequenceNumber = "260512-0009",
            responseType = "Incendie bâtiment / Structure Fire",
            priority = 1,
            status = "Waiting Dispatch",
            address = "1058 BD DES LAURENTIDES PTV LAV",
            crossStreet = "Ru Gianchetti / Te Paul-Comtois",
            alarmLevel = 4,
            origin = "WebCAD",
            dispatchGroup = "MTL-NORD",
            agency = "SIM / Urgences-santé",
            createdTime = "11:32:05",
            elapsedSeconds = 95,
            isAssignedToMe = false,
            isActive = false,
            isWaiting = true,
            lat = 45.5838,
            lng = -73.6881,
            dispatchedResources = listOf("(A)CHEF1"),
            notes = listOf(
                ResponseNote("N5", "11:32:10", "Dispatcher", "CADL2", "Smoke visible from 2nd floor, staging area north of Laurentides.")
            ),
            tasks = listOf(
                ResponseTask("T5", "Establish EMS standby perimeter", false)
            ),
            persons = emptyList(),
            vehicles = emptyList(),
            callers = listOf(CallerInfo("911 Caller", "514-555-0188", "Neighbor across street")),
            availableFinalizationCodes = listOf("Standby Completed", "Cancelled", "Transported")
        )
    )

    private fun initialUnits(): List<UnitResource> = listOf(
        UnitResource("AMB1", ResourceStatus.DISPATCHED, "Urgences-santé", "MTL-NORD", "Centre Opérationnel Nord", listOf("mobile1", "Khan"), "260511-0002", 45.5120, -73.6150),
        UnitResource("AMB2", ResourceStatus.EN_ROUTE, "Urgences-santé", "MTL-NORD", "Centre Opérationnel Nord", listOf("Agent2", "Jack Browne"), "POL:2026:05:12:0001", 45.5410, -73.6310),
        UnitResource("AMB7", ResourceStatus.AVAILABLE, "Urgences-santé", "MTL-NORD", "Caserne 21", listOf("agent11", "jeanchef"), null, 45.4977, -73.6593),
        UnitResource("CHEF1", ResourceStatus.ON_SCENE, "SIM / Fire", "MTL-NORD", "Caserne 21", listOf("jeanchef"), "260512-0009", 45.5838, -73.6881)
    )

    private fun initialChats(): List<ChatThread> = listOf(
        ChatThread(
            id = "CTI1",
            title = "CTI1 Dispatcher (JS)",
            isGroup = false,
            online = true,
            unreadCount = 1,
            messages = listOf(
                ChatMessage("C1", "CTI1", "11:05", "PRIORITY: Police & trauma team en route to Laurier E — confirm C-spine status.", false, true, isUrgent = true),
                ChatMessage("C2", "AMB1", "11:06", "Copy, ETA 3 minutes.", true, true)
            )
        ),
        ChatThread(
            id = "GRP-NORD",
            title = "MTL-NORD Ops Group",
            isGroup = true,
            online = true,
            unreadCount = 0,
            messages = listOf(
                ChatMessage("C3", "CHEF1", "10:58", "All units monitor TAC111 for Laurentides staging.", false, true)
            )
        ),
        ChatThread(
            id = "AMB2",
            title = "AMB2 [Agent2]",
            isGroup = false,
            online = true,
            unreadCount = 0,
            messages = emptyList()
        )
    )
}

class MockAvlRepository : AvlRepository {
    private val _currentLat = MutableStateFlow(45.5135)
    override val currentLat: StateFlow<Double> = _currentLat.asStateFlow()

    private val _currentLng = MutableStateFlow(-73.6161)
    override val currentLng: StateFlow<Double> = _currentLng.asStateFlow()

    private val _accuracyMeters = MutableStateFlow(8.4f)
    override val accuracyMeters: StateFlow<Float> = _accuracyMeters.asStateFlow()

    private val _altitudeMeters = MutableStateFlow(28.7)
    override val altitudeMeters: StateFlow<Double> = _altitudeMeters.asStateFlow()

    override fun updatePosition(lat: Double, lng: Double) {
        _currentLat.value = lat
        _currentLng.value = lng
    }
}

class MockGisRepository : GisRepository {
    override fun validateAddress(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.isEmpty()) "1000 AV LAURIER E PMR MTL" else "${trimmed.uppercase()} (VERIFIED)"
    }

    override fun computeRouteWaypoints(
        fromLat: Double,
        fromLng: Double,
        toLat: Double,
        toLng: Double
    ): List<Pair<Double, Double>> {
        val midLat1 = fromLat + (toLat - fromLat) * 0.35 + 0.004
        val midLng1 = fromLng + (toLng - fromLng) * 0.25
        val midLat2 = fromLat + (toLat - fromLat) * 0.72
        val midLng2 = fromLng + (toLng - fromLng) * 0.80 - 0.003
        return listOf(
            fromLat to fromLng,
            midLat1 to midLng1,
            midLat2 to midLng2,
            toLat to toLng
        )
    }
}

fun defaultSosAlert(): SosAlert = SosAlert(
    unitId = "AMB2",
    radioId = "TAC-44021",
    gpsId = "AMB2",
    activeCall = "POL:2026:05:12:0001",
    address = "1058 BD DES LAURENTIDES PTV LAV",
    crossStreets = "Ru Gianchetti / Te Paul-Comtois",
    dispatchGroup = "MTL-NORD",
    station = "Centre Opérationnel Nord",
    radioChannel = "TAC111",
    agents = listOf("Agent2", "Jack Browne"),
    lat = 45.5410,
    lng = -73.6310
)
