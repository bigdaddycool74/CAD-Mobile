package com.emeres.mobilecad.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class PlatformLine(val displayName: String) {
    STRATA("Strata"),
    CIRRUS("Cirrus")
}

@Serializable
data class CachedBiometricSession(
    val username: String,
    val password: String,
    val role: String,
    val resourceId: String,
    val vehicleId: String
)

@Serializable
data class ServerConfig(
    val platformLine: PlatformLine = PlatformLine.STRATA,
    val rabbitHost: String = "10.250.2.33",
    val rabbitPort: Int = 5671,
    val exchange: String = "MOBILESERVER",
    val exchangeType: String = "direct",
    val publishRoutingKey: String = "DN-MOBILE1",
    val rabbitUser: String = "mobile",
    val rabbitPassword: String = "mobile",
    val useTls: Boolean = false,
    val avlHost: String = "10.250.2.33",
    val avlPort: Int = 4123,
    val avlDebugMode: Boolean = false,
    val geoServerHost: String = "172.18.17.92",
    val geoAdminPort: Int = 80
)

data class ServerPreset(
    val name: String,
    val description: String,
    val config: ServerConfig
)

enum class ResourceStatus(
    val code: Long,
    val labelEn: String,
    val labelFr: String,
    val labelId: String
) {
    AVAILABLE(1L, "Available", "Disponible", "STATUS_AVAILABLE"),
    DISPATCHED(2L, "Dispatched", "Réparti", "STATUS_DISPATCHED"),
    EN_ROUTE(3L, "En Route", "En route", "STATUS_EN_ROUTE"),
    ON_SCENE(4L, "On Scene", "Sur les lieux", "STATUS_ON_SCENE"),
    TRANSPORTING(5L, "Transporting", "Transport", "STATUS_TRANSPORTING"),
    AT_HOSPITAL(6L, "At Hospital", "À l'hôpital", "STATUS_AT_HOSPITAL"),
    OUT_OF_SERVICE(7L, "Out of Service", "Hors service", "STATUS_OUT_OF_SERVICE");

    fun label(isFrench: Boolean): String {
        val lang = if (isFrench) com.emeres.mobilecad.i18n.AppLanguage.FR else com.emeres.mobilecad.i18n.AppLanguage.EN
        return com.emeres.mobilecad.i18n.CadDictionary.getForLanguage(lang, labelId)
    }
}

enum class ThemePreference {
    FOLLOW_DEVICE,
    DAYLIGHT,
    TACTICAL_NIGHT
}

enum class HomeMode {
    CALLS_CENTRIC,
    MAP_CENTRIC
}

enum class NavigationPreference {
    PLATFORM_DEFAULT,
    OSM_IN_APP,
    APPLE_MAPS,
    GOOGLE_MAPS,
    WAZE
}

typealias NavigationApp = NavigationPreference

enum class CadScreen {
    HOME,
    RESPONSES,
    RESPONSE_DETAILS,
    MAP,
    UNITS,
    SIA,
    QUERIES,
    CHAT,
    MY_DETAILS,
    PROXIMITY,
    SETTINGS,
    SHIFT_LOG
}

enum class ResponseDetailTab {
    DETAILS,
    NOTES,
    UNITS_TASKS,
    INVOLVED,
    FINALIZE
}

enum class ResponseFilter {
    MY_RESPONSES,
    WAITING,
    ALL,
    CLOSED
}

@Serializable
enum class PremiseCautionSeverity {
    HIGH_RISK,
    OPERATIONAL
}

@Serializable
data class PremiseCaution(
    val label: String,
    val severity: PremiseCautionSeverity = PremiseCautionSeverity.HIGH_RISK
)

@Serializable
data class PriorCallHistoryEntry(
    val date: String,
    val callType: String,
    val disposition: String
)

@Serializable
data class ResponseNote(
    val id: String,
    val timestamp: String,
    val author: String,
    val workstation: String,
    val text: String,
    val attachmentName: String? = null,
    val entryKind: String = "FIELD_NOTE" // "DISPATCH", "STATUS", "FIELD_NOTE"
)

@Serializable
data class ResponseTask(
    val id: String,
    val title: String,
    val completed: Boolean
)

@Serializable
data class AffectedPerson(
    val id: String,
    val fullName: String,
    val involvement: String,
    val age: Int = 0,
    val medicareNumber: String? = null,
    val destinationHospital: String? = null,
    val ageOrDob: String? = null,
    val phone: String? = null,
    val notes: String? = null
)

@Serializable
data class AffectedVehicle(
    val id: String,
    val plate: String,
    val makeModel: String,
    val color: String,
    val involvement: String,
    val provinceState: String? = null,
    val notes: String? = null
)

@Serializable
data class CallerInfo(
    val name: String,
    val phone: String,
    val notes: String,
    val relationOrLocation: String? = null
)

@Serializable
data class ResponseIncident(
    val sequenceNumber: String,
    val responseType: String,
    val priority: Int,
    val status: String,
    val address: String,
    val crossStreet: String,
    val alarmLevel: Int,
    val origin: String,
    val dispatchGroup: String,
    val agency: String,
    val createdTime: String,
    val elapsedSeconds: Int,
    val isAssignedToMe: Boolean,
    val isActive: Boolean,
    val isWaiting: Boolean = false,
    val isStacked: Boolean = false,
    val isAcknowledged: Boolean = true,
    val acknowledgedAt: String? = null,
    val isDisposed: Boolean = false,
    val lat: Double,
    val lng: Double,
    val dispatchedResources: List<String>,
    val notes: List<ResponseNote>,
    val tasks: List<ResponseTask>,
    val persons: List<AffectedPerson>,
    val vehicles: List<AffectedVehicle>,
    val callers: List<CallerInfo>,
    val availableFinalizationCodes: List<String>,
    val premiseCautions: List<PremiseCaution> = emptyList(),
    val priorHistory: List<PriorCallHistoryEntry> = emptyList()
)

@Serializable
data class UnitResource(
    val unitId: String,
    val status: ResourceStatus,
    val agency: String,
    val dispatchGroup: String,
    val station: String,
    val agents: List<String>,
    val activeIncident: String?,
    val lat: Double,
    val lng: Double
)

@Serializable
data class SosAlert(
    val unitId: String,
    val radioId: String,
    val gpsId: String,
    val activeCall: String,
    val address: String,
    val crossStreets: String,
    val dispatchGroup: String,
    val station: String,
    val radioChannel: String,
    val agents: List<String>,
    val lat: Double,
    val lng: Double
)

@Serializable
enum class DeliveryReceiptStatus {
    SENT,
    DELIVERED,
    READ
}

@Serializable
data class UnitReadReceipt(
    val unitId: String,
    val status: DeliveryReceiptStatus,
    val timestamp: String? = null
)

@Serializable
data class DroppedMapPin(
    val label: String,
    val address: String,
    val lat: Double,
    val lng: Double
)

@Serializable
data class FleetUnitMarker(
    val unitId: String,
    val agencyLabel: String,
    val status: ResourceStatus,
    val activeIncident: String?,
    val crew: List<String>,
    val lat: Double,
    val lng: Double,
    val headingDegrees: Float = 0f
)

@Serializable
data class HospitalFacility(
    val id: String,
    val name: String,
    val designation: String,
    val edStatus: String = "ED Open",
    val lat: Double,
    val lng: Double
)

@Serializable
enum class OfflineSyncActionType {
    STATUS_CHANGE,
    FIELD_NOTE
}

@Serializable
data class QueuedCadEvent(
    val id: String,
    val type: OfflineSyncActionType,
    val timestamp: String,
    val epochMillis: Long = 0L,
    val summary: String,
    val incidentSeq: String? = null,
    val status: ResourceStatus? = null,
    val noteText: String? = null,
    val attachmentName: String? = null
)

@Serializable
enum class ShiftLogKind {
    LOGIN,
    DISPATCH,
    STATUS,
    NOTE,
    CLEAR
}

@Serializable
data class ShiftLogEntry(
    val id: String,
    val timestamp: String,
    val epochMillis: Long = 0L,
    val title: String,
    val subtitle: String,
    val kind: ShiftLogKind,
    val queuedOffline: Boolean = false
)

@Serializable
data class TacticalLayerConfig(
    val liveFleetUnits: Boolean = true,
    val showAllAgencies: Boolean = false,
    val publicAeds: Boolean = false,
    val hospitalsTrauma: Boolean = false,
    val policePerimetersAlpr: Boolean = false,
    val sensitivePremises: Boolean = false,
    val fireHydrants: Boolean = false,
    val hazmatPreFire: Boolean = false,
    val buildings3dTraffic: Boolean = true
) {
    val activeCount: Int
        get() = listOf(
            liveFleetUnits, publicAeds, hospitalsTrauma, policePerimetersAlpr,
            sensitivePremises, fireHydrants, hazmatPreFire, buildings3dTraffic
        ).count { it }

    companion object {
        fun disciplineNameForUnit(unitId: String): String {
            val u = unitId.trim().uppercase()
            return when {
                u.startsWith("CAR") || u.startsWith("PD") || u.startsWith("POL") -> "Police"
                u.startsWith("ENG") || u.startsWith("LAD") || u.startsWith("FIRE") || u.startsWith("POMP") || u.startsWith("CHEF") -> "Fire"
                else -> "EMS"
            }
        }

        fun disciplineDisplayName(agencyKey: String): String = when (agencyKey.trim().uppercase()) {
            "POLICE" -> "Police"
            "FIRE" -> "Fire"
            else -> "EMS"
        }

        fun matchesDiscipline(unitId: String, agencyKey: String): Boolean {
            val u = unitId.trim().uppercase()
            return when (agencyKey.trim().uppercase()) {
                "POLICE" -> u.startsWith("CAR") || u.startsWith("PD") || u.startsWith("POL")
                "FIRE" -> u.startsWith("ENG") || u.startsWith("LAD") || u.startsWith("FIRE") || u.startsWith("POMP") || u.startsWith("CHEF")
                else -> u.startsWith("AMB") || u.startsWith("MED")
            }
        }

        fun defaultForDiscipline(agencyKey: String): TacticalLayerConfig {
            return when (agencyKey.trim().uppercase()) {
                "POLICE" -> TacticalLayerConfig(
                    liveFleetUnits = true,
                    showAllAgencies = false,
                    publicAeds = true,
                    hospitalsTrauma = false,
                    policePerimetersAlpr = true,
                    sensitivePremises = true,
                    fireHydrants = false,
                    hazmatPreFire = false,
                    buildings3dTraffic = true
                )
                "FIRE" -> TacticalLayerConfig(
                    liveFleetUnits = true,
                    showAllAgencies = false,
                    publicAeds = true,
                    hospitalsTrauma = false,
                    policePerimetersAlpr = false,
                    sensitivePremises = false,
                    fireHydrants = true,
                    hazmatPreFire = true,
                    buildings3dTraffic = true
                )
                else -> TacticalLayerConfig(
                    liveFleetUnits = true,
                    showAllAgencies = false,
                    publicAeds = true,
                    hospitalsTrauma = true,
                    policePerimetersAlpr = false,
                    sensitivePremises = false,
                    fireHydrants = false,
                    hazmatPreFire = false,
                    buildings3dTraffic = true
                )
            }
        }

        fun defaultForUnit(unitId: String): TacticalLayerConfig =
            defaultForDiscipline(disciplineNameForUnit(unitId))
    }
}

@Serializable
data class ChatMessage(
    val id: String,
    val sender: String,
    val timestamp: String,
    val body: String,
    val isFromMe: Boolean,
    val readReceipt: Boolean = true,
    val isUrgent: Boolean = false,
    val audioFilePath: String? = null,
    val audioDurationSeconds: Int = 0,
    val photoFilePath: String? = null,
    val photoCaption: String? = null,
    val deliveryStatus: DeliveryReceiptStatus = DeliveryReceiptStatus.READ,
    val readAt: String? = null,
    val groupReceipts: List<UnitReadReceipt> = emptyList()
)

@Serializable
data class ChatThread(
    val id: String,
    val title: String,
    val isGroup: Boolean,
    val online: Boolean,
    val unreadCount: Int,
    val messages: List<ChatMessage>,
    val isPinned: Boolean = false,
    val isMuted: Boolean = false,
    val isBolo: Boolean = false,
    val isAcknowledged: Boolean = false,
    val acknowledgedAt: String? = null,
    val boloCategory: String? = null,
    val lastActivityOrder: Long = 0L
) {
    val hasUnreadUrgent: Boolean
        get() = unreadCount > 0 && messages.any { it.isUrgent }
}

enum class TurnDirection {
    STRAIGHT,
    LEFT,
    RIGHT,
    SLIGHT_LEFT,
    SLIGHT_RIGHT,
    U_TURN,
    ROUNDABOUT,
    MERGE,
    ARRIVE
}

@Serializable
data class RouteStepInfo(
    val instruction: String,
    val distanceMeters: Double,
    val direction: TurnDirection = TurnDirection.STRAIGHT,
    val streetName: String = "",
    val polylinePoints: List<Pair<Double, Double>> = emptyList(),
    val endCoordinate: Pair<Double, Double>? = polylinePoints.lastOrNull()
)

fun parseTurnDirection(instruction: String): TurnDirection {
    val lower = instruction.lowercase()
    return when {
        "u-turn" in lower || "demi-tour" in lower -> TurnDirection.U_TURN
        "roundabout" in lower || "rond-point" in lower || "traffic circle" in lower -> TurnDirection.ROUNDABOUT
        "merge" in lower || "rejoindre" in lower -> TurnDirection.MERGE
        "slight left" in lower || "keep left" in lower || "légèrement à gauche" in lower || "serrez à gauche" in lower -> TurnDirection.SLIGHT_LEFT
        "slight right" in lower || "keep right" in lower || "légèrement à droite" in lower || "serrez à droite" in lower -> TurnDirection.SLIGHT_RIGHT
        "left" in lower || "gauche" in lower -> TurnDirection.LEFT
        "right" in lower || "droite" in lower -> TurnDirection.RIGHT
        "arrive" in lower || "destination" in lower || "arrivé" in lower -> TurnDirection.ARRIVE
        else -> TurnDirection.STRAIGHT
    }
}

fun extractStreetName(instruction: String): String {
    val markers = listOf(" onto ", " on ", " toward ", " sur ", " vers ", " dans ")
    val lower = instruction.lowercase()
    for (m in markers) {
        val idx = lower.indexOf(m)
        if (idx >= 0) {
            return instruction.substring(idx + m.length).trim().trimEnd('.')
        }
    }
    return instruction.trim()
}

@Serializable
data class MsiQueryResult(
    val id: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val details: String
)

// TransactionFactory JSON Contracts (from BLUEPRINT.md)
@Serializable
data class HandshakePayload(
    @SerialName("MsgType") val msgType: String = "Handshake",
    @SerialName("AppID") val appId: String = "MobileCAD",
    @SerialName("ApplicationName") val applicationName: String = "MobileCAD",
    @SerialName("ClientID") val clientId: String,
    @SerialName("ResourceName") val resourceName: String,
    @SerialName("ForceLogin") val forceLogin: Boolean
)

@Serializable
data class LogonPayload(
    @SerialName("MsgType") val msgType: String = "Logon",
    @SerialName("AppID") val appId: String = "MobileCAD",
    @SerialName("ClientID") val clientId: String,
    @SerialName("ResourceName") val resourceName: String,
    @SerialName("RoleName") val roleName: String,
    @SerialName("VehicleName") val vehicleName: String?,
    @SerialName("ForceLogin") val forceLogin: Boolean = true
)

@Serializable
data class ChangeResourceStatusPayload(
    @SerialName("MsgType") val msgType: String = "ChangeResourceStatus",
    @SerialName("Resource") val resource: Long,
    @SerialName("Status") val status: Long,
    @SerialName("ResourceLatitude") val resourceLatitude: Double,
    @SerialName("ResourceLongitude") val resourceLongitude: Double
)

enum class LocationSource {
    LIVE_GPS,
    SIMULATED
}

enum class VoiceGuidanceMode {
    AUTO_DEVICE,
    ENGLISH,
    FRENCH,
    OFF
}
