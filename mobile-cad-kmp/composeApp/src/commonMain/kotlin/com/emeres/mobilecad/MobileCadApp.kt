package com.emeres.mobilecad

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.emeres.mobilecad.i18n.stringsFor
import com.emeres.mobilecad.model.CadScreen
import com.emeres.mobilecad.state.CadViewModel
import com.emeres.mobilecad.theme.MobileCadTheme
import com.emeres.mobilecad.ui.ChatScreen
import com.emeres.mobilecad.ui.HomeDashboardScreen
import com.emeres.mobilecad.ui.LoginScreen
import com.emeres.mobilecad.ui.MapScreen
import com.emeres.mobilecad.ui.MyDetailsAndProximityScreen
import com.emeres.mobilecad.ui.QueriesMsiScreen
import com.emeres.mobilecad.ui.ResponseDetailsScreen
import com.emeres.mobilecad.ui.ResponsesListScreen
import com.emeres.mobilecad.ui.ServerConfigDialog
import com.emeres.mobilecad.ui.SiaCreateResponseScreen
import com.emeres.mobilecad.ui.SosAlertDialog
import com.emeres.mobilecad.ui.TopResponderBar
import com.emeres.mobilecad.ui.UnitsScreen

@Composable
fun MobileCadApp() {
    val viewModel = remember { CadViewModel() }
    val state by viewModel.uiState.collectAsState()
    val incidents by viewModel.incidents.collectAsState()
    val units by viewModel.units.collectAsState()
    val chatThreads by viewModel.chatThreads.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()
    val unitLat by viewModel.currentLat.collectAsState()
    val unitLng by viewModel.currentLng.collectAsState()
    val accuracy by viewModel.accuracyMeters.collectAsState()
    val altitude by viewModel.altitudeMeters.collectAsState()

    val strings = stringsFor(state.language)
    val activeIncident = incidents.firstOrNull { it.isActive }
    val selectedIncident = incidents.firstOrNull { it.sequenceNumber == state.selectedIncidentSeq } ?: activeIncident

    MobileCadTheme(nightMode = state.nightMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!state.isLoggedIn) {
                LoginScreen(
                    strings = strings,
                    language = state.language,
                    nightMode = state.nightMode,
                    serverConfig = state.serverConfig,
                    onToggleLanguage = viewModel::toggleLanguage,
                    onToggleNightMode = viewModel::toggleNightMode,
                    onOpenSettings = { viewModel.openServerSettings(true) },
                    onLogin = viewModel::login
                )
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    TopResponderBar(
                        strings = strings,
                        language = state.language,
                        nightMode = state.nightMode,
                        resourceId = state.resourceId,
                        username = state.username,
                        activeIncidentSeq = activeIncident?.sequenceNumber,
                        isConnected = isConnected,
                        unitStatus = state.unitStatus,
                        unreadSosCount = state.unreadSosCount,
                        onHomeClick = { viewModel.navigate(CadScreen.HOME) },
                        onToggleNightMode = viewModel::toggleNightMode,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onSosBadgeClick = viewModel::triggerIncomingSosTest,
                        onStatusSelected = viewModel::changeResourceStatus
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        when (state.currentScreen) {
                            CadScreen.HOME -> HomeDashboardScreen(
                                strings = strings,
                                activeIncident = activeIncident,
                                assignedCount = incidents.count { it.isAssignedToMe },
                                unreadChatCount = chatThreads.sumOf { it.unreadCount },
                                onNavigate = viewModel::navigate,
                                onOpenActiveIncident = {
                                    activeIncident?.let { viewModel.selectIncident(it.sequenceNumber, openDetails = true) }
                                },
                                onSendSos = viewModel::sendMySos,
                                onLogout = viewModel::logout
                            )

                            CadScreen.RESPONSES -> ResponsesListScreen(
                                strings = strings,
                                incidents = incidents,
                                selectedFilter = state.selectedFilter,
                                elapsedTickerSeconds = state.elapsedTickerSeconds,
                                onSelectFilter = viewModel::selectFilter,
                                onSelectIncident = { seq -> viewModel.selectIncident(seq, openDetails = true) },
                                onAssignIncident = viewModel::assignStackedIncident,
                                onNavigateMap = viewModel::startBestRouteFor
                            )

                            CadScreen.RESPONSE_DETAILS -> ResponseDetailsScreen(
                                strings = strings,
                                incident = selectedIncident,
                                selectedTab = state.selectedDetailTab,
                                onBack = { viewModel.navigate(CadScreen.RESPONSES) },
                                onSelectTab = viewModel::selectDetailTab,
                                onAssignIncident = viewModel::assignStackedIncident,
                                onAddNote = viewModel::addNote,
                                onToggleTask = viewModel::toggleTask,
                                onFinalize = viewModel::finalizeIncident,
                                onBestRoute = viewModel::startBestRouteFor
                            )

                            CadScreen.MAP -> MapScreen(
                                strings = strings,
                                incidents = incidents,
                                unitLat = unitLat,
                                unitLng = unitLng,
                                accuracyMeters = accuracy,
                                altitudeMeters = altitude,
                                showPolygons = state.showPolygons,
                                bestRouteActive = state.bestRouteActive,
                                routeWaypoints = state.routeWaypoints,
                                onTogglePolygons = viewModel::togglePolygons,
                                onStartBestRoute = { viewModel.startBestRouteFor(selectedIncident) },
                                onStopRoute = viewModel::stopRoute,
                                onRecalculateRoute = viewModel::recalculateRoute,
                                onTriggerSosTest = viewModel::triggerIncomingSosTest
                            )

                            CadScreen.UNITS -> UnitsScreen(
                                language = state.language,
                                units = units
                            )

                            CadScreen.SIA -> SiaCreateResponseScreen(
                                strings = strings,
                                onValidateAddress = viewModel.gis::validateAddress,
                                onCreate = viewModel::createSia
                            )

                            CadScreen.QUERIES -> QueriesMsiScreen(
                                strings = strings,
                                results = state.msiResults,
                                onRunQuery = viewModel::runMsiQuery,
                                onExportToNotes = viewModel::exportMsiResultToActiveNotes
                            )

                            CadScreen.CHAT -> ChatScreen(
                                strings = strings,
                                threads = chatThreads,
                                selectedThreadId = state.selectedChatThreadId,
                                onSelectThread = viewModel::selectChatThread,
                                onSend = viewModel::sendChat
                            )

                            CadScreen.MY_DETAILS -> MyDetailsAndProximityScreen(
                                title = strings.myDetails,
                                resourceId = state.resourceId,
                                username = state.username,
                                role = state.role,
                                vehicleId = state.vehicleId,
                                lat = unitLat,
                                lng = unitLng,
                                nearbyIncidents = incidents,
                                isProximity = false,
                                onSelfAssign = viewModel::assignStackedIncident
                            )

                            CadScreen.PROXIMITY -> MyDetailsAndProximityScreen(
                                title = strings.proximity,
                                resourceId = state.resourceId,
                                username = state.username,
                                role = state.role,
                                vehicleId = state.vehicleId,
                                lat = unitLat,
                                lng = unitLng,
                                nearbyIncidents = incidents.filter { !it.isActive },
                                isProximity = true,
                                onSelfAssign = viewModel::assignStackedIncident
                            )
                        }
                    }
                }
            }

            if (state.showServerSettings) {
                ServerConfigDialog(
                    strings = strings,
                    currentConfig = state.serverConfig,
                    presets = viewModel.cadBus.presets,
                    onExportJson = viewModel::exportConfigJson,
                    onImportJson = viewModel::importConfigJson,
                    onSave = viewModel::updateServerConfig,
                    onDismiss = { viewModel.openServerSettings(false) }
                )
            }

            state.activeSosAlert?.let { alert ->
                SosAlertDialog(
                    strings = strings,
                    alert = alert,
                    onIgnore = viewModel::dismissSosAlert,
                    onNavigate = viewModel::navigateToSos
                )
            }

            state.toastMessage?.let { msg ->
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    action = {
                        TextButton(onClick = viewModel::clearToast) {
                            Text("OK")
                        }
                    }
                ) {
                    Text(msg)
                }
            }
        }
    }
}
