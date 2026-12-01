package com.emeres.mobilecad.i18n

import com.emeres.mobilecad.i18n.CadDictionary

import androidx.compose.runtime.compositionLocalOf
import com.emeres.mobilecad.platform.AppStorage
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import mobilecad_kmp.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

/**
 * Configurator-driven localization dictionary (`label_id` -> localized text).
 *
 * Resolution order:
 * 1. Runtime agency overrides persisted in [AppStorage] (`pref_agency_dictionary_json`)
 * 2. Active language bundled dictionary (`dict_en.json` / `dict_fr.json`)
 * 3. English fallback dictionary (`dict_en.json`)
 * 4. Raw `labelId`
 */
object CadDictionary {
    const val PREF_AGENCY_DICTIONARY_JSON = "pref_agency_dictionary_json"

    private val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true }
    private val rtlLocales = setOf("ar", "he", "iw", "fa", "ur", "ps", "sd", "ug", "yi")

    private var enMap: Map<String, String> = parseFlatJsonMap(EMBEDDED_DEFAULT_EN_JSON)
    private var frMap: Map<String, String> = parseFlatJsonMap(EMBEDDED_DEFAULT_FR_JSON)
    private var agencyOverrides: Map<String, String> = emptyMap()

    var activeLanguage: AppLanguage = AppLanguage.EN
        private set

    var isRtlLocale: Boolean = false
        private set

    var revision: Int = 0
        private set

    init {
        loadPersistedOverrides()
    }

    fun setLanguage(lang: AppLanguage) {
        activeLanguage = lang
        recomputeRtlFlag()
        revision += 1
    }

    @OptIn(ExperimentalResourceApi::class)
    suspend fun hydrateFromResources() {
        runCatching {
            val enText = Res.readBytes("files/dict_en.json").decodeToString()
            val parsedEn = parseFlatJsonMap(enText)
            if (parsedEn.isNotEmpty()) enMap = parsedEn
        }
        runCatching {
            val frText = Res.readBytes("files/dict_fr.json").decodeToString()
            val parsedFr = parseFlatJsonMap(frText)
            if (parsedFr.isNotEmpty()) frMap = parsedFr
        }
        recomputeRtlFlag()
        revision += 1
    }

    fun loadPersistedOverrides() {
        val raw = AppStorage.getString(PREF_AGENCY_DICTIONARY_JSON)?.trim().orEmpty()
        if (raw.isEmpty()) {
            agencyOverrides = emptyMap()
            recomputeRtlFlag()
            return
        }
        val parsed = parseFlatJsonMap(raw)
        if (parsed.isNotEmpty()) {
            agencyOverrides = parsed
            recomputeRtlFlag()
            revision += 1
        }
    }

    /**
     * Applies a Configurator-pushed agency dictionary JSON payload at runtime
     * and persists it in [AppStorage] (`pref_agency_dictionary_json`).
     */
    fun loadAgencyDictionary(jsonPayload: String): Boolean {
        val trimmed = jsonPayload.trim()
        if (trimmed.isEmpty()) {
            clearAgencyDictionary()
            return true
        }
        val parsed = parseFlatJsonMap(trimmed)
        if (parsed.isEmpty()) return false
        agencyOverrides = parsed
        AppStorage.putString(PREF_AGENCY_DICTIONARY_JSON, trimmed)
        recomputeRtlFlag()
        revision += 1
        return true
    }

    fun clearAgencyDictionary() {
        agencyOverrides = emptyMap()
        AppStorage.putString(PREF_AGENCY_DICTIONARY_JSON, "")
        recomputeRtlFlag()
        revision += 1
    }

    fun get(labelId: String, vararg args: Any): String =
        getForLanguage(activeLanguage, labelId, *args)

    fun getForLanguage(lang: AppLanguage, labelId: String, vararg args: Any): String {
        val baseMap = when (lang) {
            AppLanguage.EN -> enMap
            AppLanguage.FR -> frMap
        }
        val raw = agencyOverrides[labelId]
            ?: baseMap[labelId]
            ?: enMap[labelId]
            ?: labelId
        return formatArgs(raw, args)
    }

    fun localizeIncidentType(typeCodeOrRaw: String, lang: AppLanguage = activeLanguage): String {
        val normalized = typeCodeOrRaw.trim()
        if (normalized.isEmpty()) return normalized
        if (normalized.startsWith("INC_TYPE_")) {
            return getForLanguage(lang, normalized)
        }
        val key = when (normalized.lowercase()) {
            "accident avec blessé", "accident avec blesse", "mva with injury", "motor vehicle collision with injury" -> "INC_TYPE_MVA_INJURY"
            "arrêt cardiorespiratoire", "arret cardiorespiratoire", "cardiac arrest" -> "INC_TYPE_CARDIAC_ARREST"
            "douleur thoracique", "chest pain", "chest pain / cardiac" -> "INC_TYPE_CHEST_PAIN"
            "interception routière", "interception routiere", "traffic stop" -> "INC_TYPE_TRAFFIC_STOP"
            "incendie de bâtiment", "incendie de batiment", "structure fire" -> "INC_TYPE_STRUCTURE_FIRE"
            "conflit familial", "domestic disturbance" -> "INC_TYPE_DOMESTIC_DISTURBANCE"
            "véhicule suspect", "vehicule suspect", "suspicious vehicle" -> "INC_TYPE_SUSPICIOUS_VEHICLE"
            "danger routier", "road hazard" -> "INC_TYPE_ROAD_HAZARD"
            else -> null
        }
        return if (key != null) getForLanguage(lang, key) else normalized
    }

    fun localizeDiscipline(agencyKey: String, lang: AppLanguage = activeLanguage): String =
        when (agencyKey.trim().uppercase()) {
            "POLICE", "SPVM", "SPVL" -> getForLanguage(lang, "DISCIPLINE_POLICE")
            "FIRE", "INCENDIE", "SIM", "SSIL" -> getForLanguage(lang, "DISCIPLINE_FIRE")
            else -> getForLanguage(lang, "DISCIPLINE_EMS")
        }

    fun localizeHospitalEdStatus(rawStatus: String, lang: AppLanguage = activeLanguage): String {
        val lower = rawStatus.trim().lowercase()
        return when {
            "open" in lower || "ouverte" in lower -> getForLanguage(lang, "HOSP_ED_OPEN")
            "divert" in lower || "détournement" in lower -> getForLanguage(lang, "HOSP_ED_DIVERT")
            "closed" in lower || "fermée" in lower -> getForLanguage(lang, "HOSP_ED_CLOSED")
            else -> rawStatus
        }
    }

    fun localizeHospitalDesignation(rawDesignation: String, lang: AppLanguage = activeLanguage): String {
        val lower = rawDesignation.trim().lowercase()
        return when {
            "level ii" in lower || "niveau ii" in lower -> getForLanguage(lang, "HOSP_TRAUMA_L2")
            "level i" in lower || "niveau i" in lower -> getForLanguage(lang, "HOSP_TRAUMA_L1")
            else -> rawDesignation
        }
    }

    fun localizeAgencyLabel(rawAgencyLabel: String, lang: AppLanguage = activeLanguage): String {
        val trimmed = rawAgencyLabel.trim()
        if (trimmed.isEmpty()) return trimmed
        val lower = trimmed.lowercase()
        val parenSuffix = trimmed.indexOf('(').let { idx ->
            if (idx >= 0) " " + trimmed.substring(idx).trim() else ""
        }
        return when {
            lower.startsWith("police patrol") || lower.startsWith("patrouille police") ->
                "${getForLanguage(lang, "AGENCY_POLICE_PATROL")}$parenSuffix"
            lower.startsWith("fire apparatus") || lower.startsWith("camion incendie") ->
                "${getForLanguage(lang, "AGENCY_FIRE_APPARATUS")}$parenSuffix"
            lower.startsWith("fire ladder") || lower.startsWith("échelle incendie") ->
                "${getForLanguage(lang, "AGENCY_FIRE_LADDER")}$parenSuffix"
            "urgences-santé" in lower || "urgences-sante" in lower ->
                getForLanguage(lang, "AGENCY_EMS_LABEL")
            else -> trimmed
        }
    }

    fun localizeDroppedPinLabel(rawLabel: String, lang: AppLanguage = activeLanguage): String {
        return when (rawLabel.trim().lowercase()) {
            "chat pin", "épingle clavardage" -> getForLanguage(lang, "MAP_PIN_CHAT")
            "dispatch location", "lieu d'intervention" -> getForLanguage(lang, "MAP_PIN_DISPATCH")
            "pinned address", "adresse épinglée" -> getForLanguage(lang, "MAP_PIN_ADDRESS")
            else -> rawLabel
        }
    }

    private fun formatArgs(template: String, args: Array<out Any>): String {
        if (args.isEmpty()) return template
        var result = template
        args.forEachIndexed { idx, arg ->
            result = result.replace("{$idx}", arg.toString())
        }
        return result
    }

    private fun recomputeRtlFlag() {
        val explicitRtl = agencyOverrides["_rtl"]?.lowercase()
        if (explicitRtl == "true" || explicitRtl == "1") {
            isRtlLocale = true
            return
        }
        if (explicitRtl == "false" || explicitRtl == "0") {
            isRtlLocale = false
            return
        }
        val localeCode = (agencyOverrides["_locale"]
            ?: if (activeLanguage == AppLanguage.FR) frMap["_locale"] else enMap["_locale"])
            ?.lowercase()
            ?.substringBefore('-')
            ?.substringBefore('_')
            .orEmpty()
        isRtlLocale = localeCode in rtlLocales
    }

    private fun parseFlatJsonMap(payload: String): Map<String, String> = runCatching {
        val elem = jsonParser.parseToJsonElement(payload)
        if (elem !is JsonObject) return emptyMap()
        buildMap {
            for ((k, v) in elem) {
                val str = (v as? JsonPrimitive)?.contentOrNull
                if (str != null) put(k, str)
            }
        }
    }.getOrDefault(emptyMap())
}

/**
 * Sync-layer hook for pushing agency language packs from EMERES CAD Configurator
 * into [CadDictionary] without coupling UI components to sync transport.
 */
object CadSync {
    fun loadAgencyDictionary(jsonPayload: String): Boolean =
        CadDictionary.loadAgencyDictionary(jsonPayload)
}

/**
 * Snapshot passed via CompositionLocal so Composables recompose automatically
 * whenever language or agency dictionary overrides change.
 */
data class CadDictionarySnapshot(
    val language: AppLanguage,
    val revision: Int,
    val isRtl: Boolean
) {
    fun get(labelId: String, vararg args: Any): String =
        CadDictionary.getForLanguage(language, labelId, *args)
}

val LocalCadDictionary = compositionLocalOf {
    CadDictionarySnapshot(
        language = AppLanguage.EN,
        revision = 0,
        isRtl = false
    )
}

private const val EMBEDDED_DEFAULT_EN_JSON = """{
  "_locale": "en",
  "_rtl": "false",
  "APP_NAME": "Mobile CAD",
  "LOGIN_TITLE": "Responder Sign In",
  "LBL_USERNAME": "Username",
  "LBL_PASSWORD": "Password",
  "LBL_ROLE": "Role",
  "LBL_RESOURCE_ID": "Resource ID",
  "LBL_VEHICLE_ID_OPT": "Vehicle ID (Optional)",
  "BTN_LOG_IN": "Log In",
  "SERVER_SETTINGS": "Server Configuration",
  "SERVER_SETTINGS_SUBTITLE": "RabbitMQ AMQP & AVL Telemetry",
  "SERVER_PRESETS": "Quick Presets",
  "SERVER_RABBIT_HOST": "RabbitMQ Host",
  "SERVER_RABBIT_PORT": "RabbitMQ Port",
  "SERVER_RABBIT_EXCHANGE": "Exchange",
  "SERVER_PUBLISH_ROUTING_KEY": "Publish Routing Key",
  "SERVER_AVL_HOST": "AVL Server IP",
  "SERVER_AVL_PORT": "AVL Port (Airlink)",
  "BTN_EXPORT_CONFIG_JSON": "Export JSON",
  "BTN_IMPORT_CONFIG_JSON": "Import JSON",
  "BTN_APPLY_AND_CLOSE": "Save & Apply",
  "BTN_CANCEL": "Cancel",
  "BTN_SAVE": "Save",
  "STATUS_CONNECTED": "CAD LIVE",
  "STATUS_RECONNECTING": "SYNCING",
  "NAV_CALLS": "Calls",
  "NAV_MAP": "Map",
  "NAV_CHAT": "Chat",
  "NAV_MORE": "More",
  "NAV_SETTINGS": "Settings",
  "NAV_HOME": "Home",
  "NAV_RESPONSES": "Responses",
  "NAV_MY_UNITS": "My Units",
  "NAV_MY_DETAILS": "My Details",
  "NAV_PROXIMITY": "Proximity",
  "NAV_SOS": "SOS",
  "NAV_CREATE_RESPONSE": "Self-Initiate",
  "NAV_QUERIES": "Queries",
  "NAV_LOG_OUT": "Log out",
  "NAV_SHIFT_LOG": "Shift Log",
  "FILTER_MY_RESPONSES": "My Responses",
  "FILTER_MY_SHORT": "My",
  "FILTER_WAITING": "Waiting",
  "FILTER_ALL": "All",
  "BTN_ASSIGN": "ASSIGN",
  "TAG_ACTIVE": "ACTIVE",
  "TAG_STACKED": "STACKED",
  "TAB_DETAILS": "Details",
  "TAB_NOTES": "Notes",
  "TAB_UNITS": "Units", "TAB_UNITS_TASKS": "Units",
  "TAB_INVOLVED": "Involved",
  "TAB_FINALIZE": "Finalize",
  "LBL_ADDRESS": "Address",
  "LBL_TYPE": "Type",
  "LBL_PRIORITY": "Priority",
  "LBL_STATUS": "Status",
  "LBL_ALARM_LEVEL": "Alarm Level",
  "LBL_ORIGIN": "Origin",
  "LBL_DISPATCH_GROUP": "Dispatch Group",
  "LBL_AGENCY": "Agency",
  "HINT_ADD_NOTE": "Enter response note or observation...",
  "BTN_SEND": "Send",
  "BTN_ATTACH_PHOTO": "Photo",
  "BTN_ATTACH_VOICE": "Voice Note",
  "LBL_TASKS": "Assigned Tasks",
  "LBL_DISPATCHED_RESOURCES": "Dispatched Resources",
  "LBL_PERSONS": "Persons",
  "LBL_VEHICLES": "Vehicles",
  "LBL_CALLERS": "Callers",
  "LBL_FINALIZE_CODES": "Finalization Codes",
  "BTN_FINALIZE_ACTION": "Finalize & Clear Response",
  "BTN_BEST_ROUTE": "Best Route",
  "BTN_STOP_ROUTE": "Stop",
  "BTN_RECALCULATE": "Recalculate",
  "LBL_POLYGONS_TOGGLE": "Dynamic Polygons",
  "BTN_TRIGGER_SOS_TEST": "Test SOS",
  "SOS_ALERT_TITLE": "SOS ALERT", "UNIT_SOS_ALERT_BADGE": "UNIT SOS · {0}", "SOS_SELF_ACTIVE": "SOS ACTIVE",
  "BTN_IGNORE": "Ignore",
  "BTN_NAVIGATE": "Navigate",
  "SIA_LOCATION": "Incident Location",
  "SIA_VALIDATE": "Validate",
  "SIA_CREATE": "Create Response",
  "QRY_PERSON": "Person",
  "QRY_VEHICLE": "Vehicle",
  "QRY_PROPERTY": "Property",
  "QRY_RUN": "Execute SOAP Query",
  "QRY_EXPORT_NOTES": "Export to Active Notes",
  "CHAT_USERS": "Logged-On Users",
  "CHAT_GROUPS": "My Groups",
  "CHAT_CONVERSATIONS": "Conversations",
  "CHAT_TYPE_MESSAGE": "Message...",
  "BANNER_TEST_MODE": "SIMULATOR MODE • Mock CAD Bus",
  "LBL_HOLD_INDICATOR": "Hold",
  "LBL_INCIDENT_PREFIX": "INCIDENT",
  "LBL_NO_ACTIVE_INCIDENT": "NO ACTIVE INCIDENT",
  "LBL_SELF_INITIATE": "Self-Initiate",
  "LBL_NEXT_STATUS": "NEXT",
  "LBL_UNITS_SHORT": "Units",
  "LBL_PRIOR_HISTORY": "Prior History",
  "LBL_CALLS_WORD": "Calls",
  "LBL_NARRATIVE_TIMELINE": "CAD NARRATIVE & TIMELINE",
  "HINT_ADD_FIELD_NOTE": "Add field note or dictate...",
  "HINT_LISTENING": "Listening...",
  "LBL_NO_ASSIGNED_TASKS": "No assigned tasks.",
  "LBL_NONE_RECORDED": "None recorded",
  "LBL_ALARM_PREFIX": "Alarm",
  "LBL_ARRIVED_AT_INCIDENT": "Arrived at Incident",
  "MAP_LAYERS_TITLE": "Map & Tactical Layers",
  "MAP_LAYER_FLEET_UNITS": "Live AVL Fleet Units",
  "MAP_LAYER_ALL_AGENCIES": "↳ Show All Agencies",
  "MAP_LAYER_PUBLIC_AEDS": "Public Access AEDs",
  "MAP_LAYER_HOSPITALS": "Hospitals & Trauma",
  "MAP_LAYER_POLICE_PERIMETERS": "Police Perimeters",
  "MAP_LAYER_SENSITIVE_PREMISES": "Sensitive Premises",
  "MAP_LAYER_FIRE_HYDRANTS": "Fire Hydrants",
  "MAP_LAYER_HAZMAT_PREFIRE": "HazMat & Pre-Fire",
  "MAP_LAYER_3D_BUILDINGS": "3D Buildings & Traffic",
  "BTN_SIMULATE_DRIVE": "Simulate Drive",
  "BTN_PAUSE": "Pause",
  "LBL_ETA": "ETA",
  "LBL_DISTANCE": "Distance",
  "BTN_OPEN_FULL_DETAILS": "Open Full Incident Details",
  "BTN_DISMISS": "Dismiss",
  "BTN_REPLACE_ROUTE": "Replace Route",
  "BTN_MESSAGE_UNIT": "Message Unit",
  "BTN_ROUTE_TO_UNIT": "Route to Unit",
  "BTN_NAVIGATE_HOSPITAL": "Navigate to Hospital",
  "BTN_CLOSE": "Close",
  "STATUS_AVAILABLE": "Available",
  "STATUS_DISPATCHED": "Dispatched",
  "STATUS_EN_ROUTE": "En Route",
  "STATUS_ON_SCENE": "On Scene",
  "STATUS_STACKED": "Stacked",
  "STATUS_WAITING": "Waiting Dispatch",
  "STATUS_TRANSPORTING": "Transporting",
  "STATUS_AT_HOSPITAL": "At Hospital",
  "STATUS_OUT_OF_SERVICE": "Out of Service",
  "STATUS_CLEARED": "Cleared",
  "CHAT_FILTER_ALL": "All",
  "CHAT_FILTER_UNREAD": "Unread",
  "CHAT_FILTER_GROUPS": "Groups",
  "CHAT_FILTER_BOLOS": "BOLOs",
  "CHAT_SEARCH_PLACEHOLDER": "Search responders or groups...",
  "CHAT_STATUS_ONLINE": "Online • XMPP",
  "CHAT_STATUS_OFFLINE": "Offline",
  "CHAT_STATUS_READ": "Read",
  "CHAT_STATUS_DELIVERED": "Delivered",
  "CHAT_STATUS_SENT": "Sent",
  "CHAT_STATUS_READ_BY": "Read by {0}/{1} units ▾",
  "CHAT_AUDIT_TITLE": "Delivery & Read Audit",
  "CHAT_SLIDE_TO_CANCEL": "◀ Slide to cancel",
  "CHAT_RELEASE_TO_CANCEL": "Release to cancel",
  "CHAT_VOICE_NOTE_LABEL": "Voice Note",
  "CHAT_QUICK_EN_ROUTE": "En Route",
  "CHAT_QUICK_ON_SCENE": "On Scene",
  "CHAT_QUICK_COPY": "Copy",
  "CHAT_QUICK_STAGING": "Staging",
  "CHAT_QUICK_NEED_PD": "Need PD Backup",
  "CHAT_ACTION_SEND_LIVE_ETA": "Send Live ETA",
  "CHAT_NEW_CONVERSATION": "New Conversation",
  "CHAT_MODE_DIRECT": "Direct",
  "CHAT_MODE_GROUP": "Group",
  "CHAT_MODE_BOLO": "BOLO",
  "CHAT_FILTER_UNITS_HINT": "Filter units (CTI1, AMB2, POL1, ENG2...)",
  "CHAT_GROUP_NAME_LABEL": "Group Name",
  "CHAT_GROUP_NAME_HINT": "e.g. TAC-111 Staging Group",
  "CHAT_SELECT_UNITS_COUNT": "Select Units ({0} selected)",
  "CHAT_BTN_CREATE_GROUP": "Create Tactical Group",
  "CHAT_BOLO_CAT_VEHICLE": "VEHICLE BOLO",
  "CHAT_BOLO_CAT_ROAD": "ROAD CLOSURE",
  "CHAT_BOLO_CAT_SAFETY": "OFFICER SAFETY",
  "CHAT_BOLO_TITLE_LABEL": "Bulletin Title",
  "CHAT_BOLO_TITLE_HINT": "e.g. BOLO • White Ford Transit",
  "CHAT_BOLO_DETAILS_LABEL": "Dispatch Notice Details",
  "CHAT_BOLO_DETAILS_HINT": "Include plate, address, or incident #...",
  "CHAT_BTN_BROADCAST_BOLO": "Broadcast BOLO Bulletin",
  "CHAT_BOLO_BROADCAST_SUB": "{0} • Broadcast",
  "CHAT_BTN_ACKNOWLEDGE_BOLO": "Acknowledge Bulletin",
  "CHAT_BOLO_ACKNOWLEDGED": "Acknowledged",
  "CHAT_BOLO_JUST_NOW": "Just now",
  "CHAT_BOLO_ACK_TOAST": "Bulletin acknowledged & logged",
  "CHAT_OPENED_TOAST": "Chat opened: {0}",
  "CHAT_BOLO_BROADCAST_TOAST": "BOLO bulletin broadcast",
  "CHAT_GROUP_CREATED_TOAST": "Group created: {0}",
  "CHAT_BOLO_TAG": "BOLO",
  "CHAT_BOLO_ACK_TAG": "ACK",
  "CHAT_URGENT_TAG": "URGENT",
  "CHAT_URGENT_TOGGLE": "! Urgent",
  "CHAT_NO_MESSAGES_YET": "No messages yet — tap to start",
  "SIA_SHEET_TITLE": "Self-Initiate Call (On-View)",
  "SIA_REFRESH_GPS": "Refresh GPS",
  "SIA_GPS_LOCKED": "GPS Locked • ±{0}m • Edit",
  "SIA_GPS_ACQUIRING": "Acquiring GPS civic address...",
  "SIA_LOCATING_ADDRESS": "Locating civic address...",
  "SIA_ADDRESS_HINT": "Enter civic address...",
  "SIA_SECTION_CALL_TYPE": "CALL TYPE",
  "SIA_TYPE_TRAFFIC_STOP": "Traffic Stop",
  "SIA_TYPE_MEDICAL_ASSIST": "Medical Assist",
  "SIA_TYPE_SUSPICIOUS_VEHICLE": "Suspicious Vehicle",
  "SIA_TYPE_ROAD_HAZARD": "Road Hazard",
  "SIA_SECTION_PLATE": "LICENSE PLATE",
  "SIA_PLATE_HINT": "e.g., ABC 123",
  "SIA_SECTION_OBSERVATION": "INITIAL OBSERVATION",
  "SIA_OBSERVATION_HINT": "Enter initial scene observation...",
  "SIA_BTN_CREATE_ON_SCENE": "Create Call & Set On Scene",
  "INC_TYPE_MVA_INJURY": "Motor Vehicle Collision with Injury",
  "INC_TYPE_CARDIAC_ARREST": "Cardiac Arrest",
  "INC_TYPE_CHEST_PAIN": "Chest Pain",
  "INC_TYPE_TRAFFIC_STOP": "Traffic Stop",
  "INC_TYPE_STRUCTURE_FIRE": "Structure Fire",
  "INC_TYPE_DOMESTIC_DISTURBANCE": "Domestic Disturbance",
  "INC_TYPE_SUSPICIOUS_VEHICLE": "Suspicious Vehicle",
  "INC_TYPE_ROAD_HAZARD": "Road Hazard",
  "LBL_UNIT_ID": "Unit ID",
  "LBL_PRIMARY_AGENT": "Primary Agent",
  "LBL_VEHICLE": "Vehicle",
  "LBL_STATION": "Station",
  "LBL_CURRENT_AVL_POSITION": "Current AVL Position",
  "LBL_UNASSIGNED": "Unassigned",
  "LBL_MEDICARE": "Medicare",
  "LBL_DEST": "Dest",
  "QRY_LABEL_PERSON": "Person Query",
  "QRY_LABEL_VEHICLE": "Vehicle Query",
  "QRY_LABEL_PROPERTY": "Property Query",
  "BTN_SELF_DISPATCH": "Self-Dispatch",
  "SYNC_STATUS_CONNECTED": "CAD Synced ({0})",
  "SYNC_STATUS_OFFLINE_QUEUED": "Offline • {0} Queued",
  "SYNC_POPOVER_TITLE": "CAD Sync & Offline Queue",
  "SYNC_ONLINE_BANNER": "Online • CAD Connected",
  "SYNC_OFFLINE_BANNER": "Offline • Dead Zone",
  "SYNC_LAST_SYNCED": "Last synced {0}",
  "SYNC_PENDING_HEADER": "Queue & Recent Events ({0} pending)",
  "SYNC_RECENT_HEADER": "Recent Synced Events ({0} total)",
  "SYNC_TAG_QUEUED": "Queued",
  "SYNC_TAG_SYNCED": "Synced",
  "SYNC_BTN_FORCE": "Force Sync Now",
  "SYNC_BTN_FORCE_QUEUED": "Force Sync Now ({0} Queued)",
  "SYNC_SIMULATE_DEAD_ZONE": "Simulate Dead Zone",
  "SYNC_SIMULATE_DEAD_ZONE_SUB": "Queue status changes & notes offline",
  "POI_SENSITIVE_SHORT": "Sensitive",
  "REROUTING_TOAST": "Rerouting...",
  "VOICE_IN_METERS_FMT": "In {0} meters, {1}",
  "VOICE_IN_KM_FMT": "In {0} kilometers, {1}",
  "VOICE_RECALCULATING": "Recalculating",
  "VOICE_ARRIVED": "Arrived at incident",
  "BTN_ASSIGN_SET_ACTIVE": "Assign (Set Active)",
  "BTN_TURN_BY_TURN_ROUTE": "Turn-by-Turn Route",
  "BTN_REPLACE_ROUTE_HOSPITAL": "Replace Route • Navigate to Hospital",
  "MAP_ACTIVE_ROUTE_PRESERVED": "Active route preserved until confirmed",
  "MAP_SIM_REALTIME": "1x (Real-Time)",
  "MAP_TOGGLE_VOICE": "Toggle Voice Guidance",
  "MAP_NEXT_STEP": "Next Step",
  "MAP_ROUTE_OVERVIEW": "Route Overview",
  "MAP_LOCATE_SELF": "Locate Self",
  "MAP_ZOOM_IN": "Zoom In",
  "MAP_ZOOM_OUT": "Zoom Out",
  "MAP_PINNED_FROM_CHAT": "Pinned from Chat",
  "MAP_INCIDENT_NUM_FMT": "Incident #{0}",
  "MAP_DISTANCE_ETA_FMT": "{0} away • {1} min",
  "MAP_ROUTING_TO_FMT": "Routing to {0}",
  "MAP_UNIT_ROUTE_TITLE_FMT": "Unit • {0} ({1})",
  "LBL_CREW_FMT": "Crew: {0}",
  "NAV_OPTIONS_TITLE": "Navigation Options",
  "NAV_IN_APP_TBT": "In-App Turn-by-Turn",
  "NAV_IN_APP_SUBTITLE": "In-app turn-by-turn route inside Mobile CAD",
  "TAG_DEFAULT": "DEFAULT",
  "DISCIPLINE_POLICE": "Police",
  "DISCIPLINE_FIRE": "Fire",
  "DISCIPLINE_EMS": "EMS",
  "HOSP_ED_OPEN": "ED Open",
  "HOSP_ED_DIVERT": "ED Divert",
  "HOSP_ED_CLOSED": "ED Closed",
  "HOSP_TRAUMA_L1": "Level I Trauma",
  "HOSP_TRAUMA_L2": "Level II Trauma",
  "POI_AED_PREFIX": "AED",
  "POI_PERIMETER_LABEL": "OUTER PERIMETER • CONTAINMENT",
  "POI_HAZMAT_LABEL": "HAZMAT • Chemical Warehouse • Knox Box",
  "POI_STAGING_LABEL": "FIRE STAGING • SECTOR A",
  "SOS_PAGE_OF_FMT": "{0} of {1}",
  "LBL_RADIO_ID": "Radio ID",
  "LBL_ACTIVE_CALL": "Active Call",
  "LBL_LOCATION": "Location",
  "LBL_RADIO_CHANNEL": "Radio Channel",
  "LBL_AGENTS": "Agents",
  "NAV_PROVIDER_APPLE_MAPS": "Apple Maps",
  "MAP_PIN_CHAT": "Chat Pin",
  "MAP_PIN_DISPATCH": "Dispatch Location",
  "MAP_PIN_ADDRESS": "Pinned Address",
  "MAP_LOCATING_FMT": "Locating {0}...",
  "MAP_GEOCODE_FAILED_FMT": "Could not locate \"{0}\"",
  "MAP_SOS_RESPONDING_TOAST_FMT": "Responding to SOS {0} • Dispatch notified",
  "AGENCY_POLICE_PATROL": "Police Patrol",
  "AGENCY_FIRE_APPARATUS": "Fire Apparatus",
  "AGENCY_FIRE_LADDER": "Fire Ladder",
  "AGENCY_EMS_LABEL": "Urgences-santé (EMS)"
}"""

private const val EMBEDDED_DEFAULT_FR_JSON = """{
  "_locale": "fr",
  "_rtl": "false",
  "APP_NAME": "Mobile CAD",
  "LOGIN_TITLE": "Connexion Intervenant",
  "LBL_USERNAME": "Nom d'utilisateur",
  "LBL_PASSWORD": "Mot de passe",
  "LBL_ROLE": "Rôle",
  "LBL_RESOURCE_ID": "Ressource",
  "LBL_VEHICLE_ID_OPT": "Véhicule (Optionnel)",
  "BTN_LOG_IN": "Se connecter",
  "SERVER_SETTINGS": "Configuration Serveur",
  "SERVER_SETTINGS_SUBTITLE": "RabbitMQ AMQP & Télémétrie AVL",
  "SERVER_PRESETS": "Préréglages",
  "SERVER_RABBIT_HOST": "Hôte RabbitMQ",
  "SERVER_RABBIT_PORT": "Port RabbitMQ",
  "SERVER_RABBIT_EXCHANGE": "Échange",
  "SERVER_PUBLISH_ROUTING_KEY": "Clé de routage",
  "SERVER_AVL_HOST": "IP Serveur AVL",
  "SERVER_AVL_PORT": "Port AVL (Airlink)",
  "BTN_EXPORT_CONFIG_JSON": "Exporter JSON",
  "BTN_IMPORT_CONFIG_JSON": "Importer JSON",
  "BTN_APPLY_AND_CLOSE": "Enregistrer",
  "BTN_CANCEL": "Annuler",
  "BTN_SAVE": "Enregistrer",
  "STATUS_CONNECTED": "CAD EN LIGNE",
  "STATUS_RECONNECTING": "SYNCHRO",
  "NAV_CALLS": "Appels",
  "NAV_MAP": "Carte",
  "NAV_CHAT": "Clavardage",
  "NAV_MORE": "Plus",
  "NAV_SETTINGS": "Paramètres",
  "NAV_HOME": "Accueil",
  "NAV_RESPONSES": "Cartes d'appels",
  "NAV_MY_UNITS": "Mes unités",
  "NAV_MY_DETAILS": "Mes détails",
  "NAV_PROXIMITY": "Proximité",
  "NAV_SOS": "SOS",
  "NAV_CREATE_RESPONSE": "Auto-initier",
  "NAV_QUERIES": "Consultations",
  "NAV_LOG_OUT": "Déconnexion",
  "NAV_SHIFT_LOG": "Journal de quart",
  "FILTER_MY_RESPONSES": "Mes réponses",
  "FILTER_MY_SHORT": "Mes",
  "FILTER_WAITING": "En attente",
  "FILTER_ALL": "Tout",
  "BTN_ASSIGN": "Affecter",
  "TAG_ACTIVE": "ACTIF",
  "TAG_STACKED": "EN ATTENTE",
  "TAB_DETAILS": "Détails",
  "TAB_NOTES": "Notes",
  "TAB_UNITS": "Unités", "TAB_UNITS_TASKS": "Unités",
  "TAB_INVOLVED": "Impliqués",
  "TAB_FINALIZE": "Finaliser",
  "LBL_ADDRESS": "Adresse",
  "LBL_TYPE": "Type",
  "LBL_PRIORITY": "Priorité",
  "LBL_STATUS": "Statut",
  "LBL_ALARM_LEVEL": "Niveau d'alarme",
  "LBL_ORIGIN": "Origine",
  "LBL_DISPATCH_GROUP": "Groupe de répartition",
  "LBL_AGENCY": "Agence",
  "HINT_ADD_NOTE": "Entrez une note ou observation...",
  "BTN_SEND": "Envoyer",
  "BTN_ATTACH_PHOTO": "Photo",
  "BTN_ATTACH_VOICE": "Note vocale",
  "LBL_TASKS": "Tâches assignées",
  "LBL_DISPATCHED_RESOURCES": "Ressources réparties",
  "LBL_PERSONS": "Personnes",
  "LBL_VEHICLES": "Véhicules",
  "LBL_CALLERS": "Appelants",
  "LBL_FINALIZE_CODES": "Codes de finalisation",
  "BTN_FINALIZE_ACTION": "Finaliser la carte",
  "BTN_BEST_ROUTE": "Meilleur itinéraire",
  "BTN_STOP_ROUTE": "Arrêter",
  "BTN_RECALCULATE": "Recalculer",
  "LBL_POLYGONS_TOGGLE": "Polygones dynamiques",
  "BTN_TRIGGER_SOS_TEST": "Test SOS",
  "SOS_ALERT_TITLE": "ALERTE SOS", "UNIT_SOS_ALERT_BADGE": "ALERTE SOS · {0}", "SOS_SELF_ACTIVE": "SOS ACTIF",
  "BTN_IGNORE": "Ignorer",
  "BTN_NAVIGATE": "Naviguer",
  "SIA_LOCATION": "Emplacement de l'événement",
  "SIA_VALIDATE": "Valider",
  "SIA_CREATE": "Créer la carte",
  "QRY_PERSON": "Personne",
  "QRY_VEHICLE": "Véhicule",
  "QRY_PROPERTY": "Bien",
  "QRY_RUN": "Exécuter requête SOAP",
  "QRY_EXPORT_NOTES": "Exporter vers notes",
  "CHAT_USERS": "Utilisateurs connectés",
  "CHAT_GROUPS": "Mes groupes",
  "CHAT_CONVERSATIONS": "Conversations",
  "CHAT_TYPE_MESSAGE": "Message...",
  "BANNER_TEST_MODE": "MODE SIMULATEUR • Bus CAD simulé",
  "LBL_HOLD_INDICATOR": "Maintenir",
  "LBL_INCIDENT_PREFIX": "INCIDENT",
  "LBL_NO_ACTIVE_INCIDENT": "AUCUN INCIDENT ACTIF",
  "LBL_SELF_INITIATE": "Auto-initier",
  "LBL_NEXT_STATUS": "SUIVANT",
  "LBL_UNITS_SHORT": "Unités",
  "LBL_PRIOR_HISTORY": "Historique",
  "LBL_CALLS_WORD": "appels",
  "LBL_NARRATIVE_TIMELINE": "CHRONOLOGIE & NOTES CAD",
  "HINT_ADD_FIELD_NOTE": "Ajouter une note ou dicter...",
  "HINT_LISTENING": "Écoute en cours...",
  "LBL_NO_ASSIGNED_TASKS": "Aucune tâche assignée.",
  "LBL_NONE_RECORDED": "Aucun élément enregistré",
  "LBL_ALARM_PREFIX": "Alarme",
  "LBL_ARRIVED_AT_INCIDENT": "Arrivé sur les lieux",
  "MAP_LAYERS_TITLE": "Carte et couches tactiques",
  "MAP_LAYER_FLEET_UNITS": "Unités AVL en direct",
  "MAP_LAYER_ALL_AGENCIES": "↳ Toutes les agences",
  "MAP_LAYER_PUBLIC_AEDS": "DEA publics",
  "MAP_LAYER_HOSPITALS": "Hôpitaux & Trauma",
  "MAP_LAYER_POLICE_PERIMETERS": "Périmètres police",
  "MAP_LAYER_SENSITIVE_PREMISES": "Lieux sensibles",
  "MAP_LAYER_FIRE_HYDRANTS": "Bornes-fontaines",
  "MAP_LAYER_HAZMAT_PREFIRE": "Matières dang. & Pré-feu",
  "MAP_LAYER_3D_BUILDINGS": "Bâtiments 3D & Trafic",
  "BTN_SIMULATE_DRIVE": "Simuler trajet",
  "BTN_PAUSE": "Pause",
  "LBL_ETA": "HPA",
  "LBL_DISTANCE": "Distance",
  "BTN_OPEN_FULL_DETAILS": "Voir les détails complets",
  "BTN_DISMISS": "Fermer",
  "BTN_REPLACE_ROUTE": "Remplacer trajet",
  "BTN_MESSAGE_UNIT": "Message unité",
  "BTN_ROUTE_TO_UNIT": "Itinéraire unité",
  "BTN_NAVIGATE_HOSPITAL": "Naviguer vers l'hôpital",
  "BTN_CLOSE": "Fermer",
  "STATUS_AVAILABLE": "Disponible",
  "STATUS_DISPATCHED": "Réparti",
  "STATUS_EN_ROUTE": "En route",
  "STATUS_ON_SCENE": "Sur les lieux",
  "STATUS_STACKED": "En attente",
  "STATUS_WAITING": "En attente de répartition",
  "STATUS_TRANSPORTING": "Transport",
  "STATUS_AT_HOSPITAL": "À l'hôpital",
  "STATUS_OUT_OF_SERVICE": "Hors service",
  "STATUS_CLEARED": "Finalisé",
  "CHAT_FILTER_ALL": "Tout",
  "CHAT_FILTER_UNREAD": "Non lus",
  "CHAT_FILTER_GROUPS": "Groupes",
  "CHAT_FILTER_BOLOS": "BOLOs",
  "CHAT_SEARCH_PLACEHOLDER": "Rechercher intervenants ou groupes...",
  "CHAT_STATUS_ONLINE": "En ligne • XMPP",
  "CHAT_STATUS_OFFLINE": "Hors ligne",
  "CHAT_STATUS_READ": "Lu",
  "CHAT_STATUS_DELIVERED": "Livré",
  "CHAT_STATUS_SENT": "Envoyé",
  "CHAT_STATUS_READ_BY": "Lu par {0}/{1} unités ▾",
  "CHAT_AUDIT_TITLE": "Suivi de remise et lecture",
  "CHAT_SLIDE_TO_CANCEL": "◀ Glisser pour annuler",
  "CHAT_RELEASE_TO_CANCEL": "Relâcher pour annuler",
  "CHAT_VOICE_NOTE_LABEL": "Note vocale",
  "CHAT_QUICK_EN_ROUTE": "En route",
  "CHAT_QUICK_ON_SCENE": "Sur les lieux",
  "CHAT_QUICK_COPY": "Reçu",
  "CHAT_QUICK_STAGING": "Zone d'attente",
  "CHAT_QUICK_NEED_PD": "Renfort police",
  "CHAT_ACTION_SEND_LIVE_ETA": "Envoyer HPA en direct",
  "CHAT_NEW_CONVERSATION": "Nouvelle conversation",
  "CHAT_MODE_DIRECT": "Direct",
  "CHAT_MODE_GROUP": "Groupe",
  "CHAT_MODE_BOLO": "BOLO",
  "CHAT_FILTER_UNITS_HINT": "Filtrer les unités (CTI1, AMB2, POL1, ENG2...)",
  "CHAT_GROUP_NAME_LABEL": "Nom du groupe",
  "CHAT_GROUP_NAME_HINT": "ex. Groupe tactique TAC-111",
  "CHAT_SELECT_UNITS_COUNT": "Sélectionner les unités ({0} sélectionnées)",
  "CHAT_BTN_CREATE_GROUP": "Créer le groupe tactique",
  "CHAT_BOLO_CAT_VEHICLE": "BOLO VÉHICULE",
  "CHAT_BOLO_CAT_ROAD": "FERMETURE DE ROUTE",
  "CHAT_BOLO_CAT_SAFETY": "SÉCURITÉ DES AGENTS",
  "CHAT_BOLO_TITLE_LABEL": "Titre du bulletin",
  "CHAT_BOLO_TITLE_HINT": "ex. BOLO • Ford Transit blanc",
  "CHAT_BOLO_DETAILS_LABEL": "Détails de l'avis de répartition",
  "CHAT_BOLO_DETAILS_HINT": "Inclure plaque, adresse ou # d'incident...",
  "CHAT_BTN_BROADCAST_BOLO": "Diffuser le bulletin BOLO",
  "CHAT_BOLO_BROADCAST_SUB": "{0} • Diffusion",
  "CHAT_BTN_ACKNOWLEDGE_BOLO": "Accuser réception",
  "CHAT_BOLO_ACKNOWLEDGED": "Reçu",
  "CHAT_BOLO_JUST_NOW": "À l'instant",
  "CHAT_BOLO_ACK_TOAST": "Bulletin confirmé et journalisé",
  "CHAT_OPENED_TOAST": "Clavardage ouvert : {0}",
  "CHAT_BOLO_BROADCAST_TOAST": "Bulletin BOLO diffusé",
  "CHAT_GROUP_CREATED_TOAST": "Groupe créé : {0}",
  "CHAT_BOLO_TAG": "BOLO",
  "CHAT_BOLO_ACK_TAG": "REÇU",
  "CHAT_URGENT_TAG": "URGENT",
  "CHAT_URGENT_TOGGLE": "! Urgent",
  "CHAT_NO_MESSAGES_YET": "Aucun message — toucher pour démarrer",
  "SIA_SHEET_TITLE": "Auto-initier un appel (Sur vue)",
  "SIA_REFRESH_GPS": "Actualiser GPS",
  "SIA_GPS_LOCKED": "GPS verrouillé • ±{0}m • Éditer",
  "SIA_GPS_ACQUIRING": "Acquisition de l'adresse civique GPS...",
  "SIA_LOCATING_ADDRESS": "Localisation de l'adresse civique...",
  "SIA_ADDRESS_HINT": "Saisir l'adresse civique...",
  "SIA_SECTION_CALL_TYPE": "TYPE D'APPEL",
  "SIA_TYPE_TRAFFIC_STOP": "Interception routière",
  "SIA_TYPE_MEDICAL_ASSIST": "Assistance médicale",
  "SIA_TYPE_SUSPICIOUS_VEHICLE": "Véhicule suspect",
  "SIA_TYPE_ROAD_HAZARD": "Danger routier",
  "SIA_SECTION_PLATE": "PLAQUE D'IMMATRICULATION",
  "SIA_PLATE_HINT": "ex. ABC 123",
  "SIA_SECTION_OBSERVATION": "OBSERVATION INITIALE",
  "SIA_OBSERVATION_HINT": "Saisir l'observation initiale...",
  "SIA_BTN_CREATE_ON_SCENE": "Créer l'appel et Sur les lieux",
  "INC_TYPE_MVA_INJURY": "Accident avec blessé",
  "INC_TYPE_CARDIAC_ARREST": "Arrêt cardiorespiratoire",
  "INC_TYPE_CHEST_PAIN": "Douleur thoracique",
  "INC_TYPE_TRAFFIC_STOP": "Interception routière",
  "INC_TYPE_STRUCTURE_FIRE": "Incendie de bâtiment",
  "INC_TYPE_DOMESTIC_DISTURBANCE": "Conflit familial",
  "INC_TYPE_SUSPICIOUS_VEHICLE": "Véhicule suspect",
  "INC_TYPE_ROAD_HAZARD": "Danger routier",
  "LBL_UNIT_ID": "Unité",
  "LBL_PRIMARY_AGENT": "Intervenant principal",
  "LBL_VEHICLE": "Véhicule",
  "LBL_STATION": "Caserne",
  "LBL_CURRENT_AVL_POSITION": "Position AVL actuelle",
  "LBL_UNASSIGNED": "Non assigné",
  "LBL_MEDICARE": "RAMQ",
  "LBL_DEST": "Dest.",
  "QRY_LABEL_PERSON": "Requête Personne",
  "QRY_LABEL_VEHICLE": "Requête Véhicule",
  "QRY_LABEL_PROPERTY": "Requête Bien",
  "BTN_SELF_DISPATCH": "Auto-affecter",
  "SYNC_STATUS_CONNECTED": "CAD synchro ({0})",
  "SYNC_STATUS_OFFLINE_QUEUED": "Hors ligne • {0} en file",
  "SYNC_POPOVER_TITLE": "Synchro CAD & File hors ligne",
  "SYNC_ONLINE_BANNER": "En ligne • CAD connecté",
  "SYNC_OFFLINE_BANNER": "Hors ligne • Zone morte",
  "SYNC_LAST_SYNCED": "Dernière synchro {0}",
  "SYNC_PENDING_HEADER": "File & Événements récents ({0} en attente)",
  "SYNC_RECENT_HEADER": "Événements synchronisés ({0} total)",
  "SYNC_TAG_QUEUED": "En file",
  "SYNC_TAG_SYNCED": "Synchro",
  "SYNC_BTN_FORCE": "Forcer la synchro",
  "SYNC_BTN_FORCE_QUEUED": "Forcer la synchro ({0} en file)",
  "SYNC_SIMULATE_DEAD_ZONE": "Simuler zone morte",
  "SYNC_SIMULATE_DEAD_ZONE_SUB": "Mettre en file statuts et notes hors ligne",
  "POI_SENSITIVE_SHORT": "Sensible",
  "REROUTING_TOAST": "Recalcul de l'itinéraire...",
  "VOICE_IN_METERS_FMT": "Dans {0} mètres, {1}",
  "VOICE_IN_KM_FMT": "Dans {0} kilomètres, {1}",
  "VOICE_RECALCULATING": "Recalcul de l'itinéraire",
  "VOICE_ARRIVED": "Arrivé sur les lieux",
  "BTN_ASSIGN_SET_ACTIVE": "Affecter (Définir actif)",
  "BTN_TURN_BY_TURN_ROUTE": "Itinéraire virage par virage",
  "BTN_REPLACE_ROUTE_HOSPITAL": "Remplacer trajet • Naviguer vers l'hôpital",
  "MAP_ACTIVE_ROUTE_PRESERVED": "Itinéraire actif conservé jusqu'à confirmation",
  "MAP_SIM_REALTIME": "1x (Temps réel)",
  "MAP_TOGGLE_VOICE": "Guidage vocal",
  "MAP_NEXT_STEP": "Étape suivante",
  "MAP_ROUTE_OVERVIEW": "Aperçu de l'itinéraire",
  "MAP_LOCATE_SELF": "Ma position",
  "MAP_ZOOM_IN": "Zoom avant",
  "MAP_ZOOM_OUT": "Zoom arrière",
  "MAP_PINNED_FROM_CHAT": "Épinglé du clavardage",
  "MAP_INCIDENT_NUM_FMT": "Incident #{0}",
  "MAP_DISTANCE_ETA_FMT": "À {0} • {1} min",
  "MAP_ROUTING_TO_FMT": "Itinéraire vers {0}",
  "MAP_UNIT_ROUTE_TITLE_FMT": "Unité • {0} ({1})",
  "LBL_CREW_FMT": "Équipage : {0}",
  "NAV_OPTIONS_TITLE": "Options de navigation",
  "NAV_IN_APP_TBT": "Guidage pas à pas intégré",
  "NAV_IN_APP_SUBTITLE": "Itinéraire intégré dans Mobile CAD",
  "TAG_DEFAULT": "PAR DÉFAUT",
  "DISCIPLINE_POLICE": "Police",
  "DISCIPLINE_FIRE": "Incendie",
  "DISCIPLINE_EMS": "Paramédic",
  "HOSP_ED_OPEN": "Urgence ouverte",
  "HOSP_ED_DIVERT": "Détournement urgence",
  "HOSP_ED_CLOSED": "Urgence fermée",
  "HOSP_TRAUMA_L1": "Trauma niveau I",
  "HOSP_TRAUMA_L2": "Trauma niveau II",
  "POI_AED_PREFIX": "DEA",
  "POI_PERIMETER_LABEL": "PÉRIMÈTRE EXTERNE • CONFINEMENT",
  "POI_HAZMAT_LABEL": "MAT. DANG. • Entrepôt chimique • Boîte Knox",
  "POI_STAGING_LABEL": "ZONE D'ATTENTE INCENDIE • SECTEUR A",
  "SOS_PAGE_OF_FMT": "{0} sur {1}",
  "LBL_RADIO_ID": "ID radio",
  "LBL_ACTIVE_CALL": "Appel actif",
  "LBL_LOCATION": "Emplacement",
  "LBL_RADIO_CHANNEL": "Canal radio",
  "LBL_AGENTS": "Intervenants",
  "NAV_PROVIDER_APPLE_MAPS": "Apple Plans",
  "MAP_PIN_CHAT": "Épingle clavardage",
  "MAP_PIN_DISPATCH": "Lieu d'intervention",
  "MAP_PIN_ADDRESS": "Adresse épinglée",
  "MAP_LOCATING_FMT": "Localisation de {0}...",
  "MAP_GEOCODE_FAILED_FMT": "Impossible de localiser « {0} »",
  "MAP_SOS_RESPONDING_TOAST_FMT": "Intervention SOS {0} • Répartition avisée",
  "AGENCY_POLICE_PATROL": "Patrouille police",
  "AGENCY_FIRE_APPARATUS": "Camion incendie",
  "AGENCY_FIRE_LADDER": "Échelle incendie",
  "AGENCY_EMS_LABEL": "Urgences-santé (Paramédic)"
}"""
