package com.emeres.mobilecad.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.model.ResourceStatus
import com.emeres.mobilecad.model.ResponseDetailTab
import com.emeres.mobilecad.model.ResponseFilter
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.theme.LocalCadPalette
import com.emeres.mobilecad.ui.responses.ActiveCallsList
import com.emeres.mobilecad.ui.responses.IncidentDetailView
import com.emeres.mobilecad.ui.responses.SelfInitiateOnViewModalSheet
import com.emeres.mobilecad.ui.responses.SelfInitiateOnViewSheet

internal fun nextStatusFor(current: ResourceStatus): ResourceStatus = when (current) {
    ResourceStatus.AVAILABLE -> ResourceStatus.DISPATCHED
    ResourceStatus.DISPATCHED -> ResourceStatus.EN_ROUTE
    ResourceStatus.EN_ROUTE -> ResourceStatus.ON_SCENE
    ResourceStatus.ON_SCENE -> ResourceStatus.TRANSPORTING
    ResourceStatus.TRANSPORTING -> ResourceStatus.AT_HOSPITAL
    ResourceStatus.AT_HOSPITAL -> ResourceStatus.AVAILABLE
    ResourceStatus.OUT_OF_SERVICE -> ResourceStatus.AVAILABLE
}

internal fun cleanUnitCallsigns(dispatchedResources: List<String>): List<String> =
    dispatchedResources.map { it.removePrefix("(A)").removePrefix("(S)").trim() }

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ResponsesListScreen(
    strings: CadStrings,
    language: AppLanguage = AppLanguage.EN,
    incidents: List<ResponseIncident>,
    selectedFilter: ResponseFilter,
    elapsedTickerSeconds: Int,
    unitLat: Double = 45.5580,
    unitLng: Double = -73.6880,
    onSelectFilter: (ResponseFilter) -> Unit,
    onSelectIncident: (String) -> Unit,
    onAssignIncident: (String) -> Unit,
    onAcknowledgeIncident: (String, Boolean) -> Unit = { _, _ -> },
    onNavigateMap: (ResponseIncident) -> Unit,
    onCreateOnViewCall: (address: String, callType: String, observation: String, lat: Double?, lng: Double?) -> Unit = { _, _, _, _, _ -> }
) {
    var showOnViewSheet by remember { mutableStateOf(false) }

    ActiveCallsList(
        strings = strings,
        language = language,
        incidents = incidents,
        selectedFilter = selectedFilter,
        elapsedTickerSeconds = elapsedTickerSeconds,
        onSelectFilter = onSelectFilter,
        onSelectIncident = onSelectIncident,
        onAssignIncident = onAssignIncident,
        onAcknowledgeIncident = onAcknowledgeIncident,
        onOpenSelfInitiate = { showOnViewSheet = true }
    )

    if (showOnViewSheet) {
        SelfInitiateOnViewModalSheet(
            fallbackLat = unitLat,
            fallbackLng = unitLng,
            onDismiss = { showOnViewSheet = false },
            onCreate = { addr, callType, obs, lat, lng ->
                showOnViewSheet = false
                onCreateOnViewCall(addr, callType, obs, lat, lng)
            }
        )
    }
}

@Composable
fun SelfInitiateOnViewScreen(
    fallbackLat: Double,
    fallbackLng: Double,
    onBack: () -> Unit,
    onCreate: (address: String, callType: String, observation: String, lat: Double?, lng: Double?) -> Unit
) {
    val palette = LocalCadPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp)
    ) {
        SelfInitiateOnViewSheet(
            fallbackLat = fallbackLat,
            fallbackLng = fallbackLng,
            onDismiss = onBack,
            onCreate = onCreate
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResponseDetailsScreen(
    strings: CadStrings,
    language: AppLanguage,
    unitStatus: ResourceStatus,
    incident: ResponseIncident?,
    selectedTab: ResponseDetailTab,
    onBack: () -> Unit,
    onSelectTab: (ResponseDetailTab) -> Unit,
    onAssignIncident: (String) -> Unit,
    onAdvanceStatus: (ResourceStatus) -> Unit,
    onAddNote: (String, String, String?) -> Unit,
    onToggleTask: (String, String) -> Unit,
    onFinalize: (String, List<String>) -> Unit,
    onBestRoute: (ResponseIncident) -> Unit,
    onAddInvolvedPerson: (seq: String, fullName: String, role: String, ageOrDob: String, phone: String, notes: String) -> Unit = { _, _, _, _, _, _ -> },
    onAddInvolvedVehicle: (seq: String, plate: String, provinceState: String, makeModel: String, color: String, role: String, notes: String) -> Unit = { _, _, _, _, _, _, _ -> },
    onAddInvolvedCaller: (seq: String, name: String, isAnonymous: Boolean, phone: String, relationOrLocation: String, notes: String) -> Unit = { _, _, _, _, _, _ -> }
) {
    IncidentDetailView(
        strings = strings,
        language = language,
        unitStatus = unitStatus,
        incident = incident,
        selectedTab = selectedTab,
        onBack = onBack,
        onSelectTab = onSelectTab,
        onAssignIncident = onAssignIncident,
        onAdvanceStatus = onAdvanceStatus,
        onAddNote = onAddNote,
        onToggleTask = onToggleTask,
        onFinalize = onFinalize,
        onBestRoute = onBestRoute,
        onAddInvolvedPerson = onAddInvolvedPerson,
        onAddInvolvedVehicle = onAddInvolvedVehicle,
        onAddInvolvedCaller = onAddInvolvedCaller
    )
}
