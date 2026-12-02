package com.emeres.mobilecad

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.zIndex
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.emeres.mobilecad.i18n.CadDictionarySnapshot
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.i18n.LocalCadDictionary
import com.emeres.mobilecad.i18n.stringsFor
import com.emeres.mobilecad.model.CadScreen
import com.emeres.mobilecad.model.LocationSource
import com.emeres.mobilecad.model.QueuedCadEvent
import com.emeres.mobilecad.model.ResponseDetailTab
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.model.ShiftLogEntry
import com.emeres.mobilecad.model.ThemePreference
import com.emeres.mobilecad.state.CadViewModel
import com.emeres.mobilecad.theme.LocalCadPalette
import com.emeres.mobilecad.theme.MobileCadTheme
import com.emeres.mobilecad.ui.ChatScreen
import com.emeres.mobilecad.ui.ConfirmSendSosDialog
import com.emeres.mobilecad.ui.DispatchAlertBanner
import com.emeres.mobilecad.ui.LoginScreen
import com.emeres.mobilecad.ui.MapScreen
import com.emeres.mobilecad.ui.MyDetailsAndProximityScreen
import com.emeres.mobilecad.ui.QueriesMsiScreen
import com.emeres.mobilecad.ui.ResponseDetailsScreen
import com.emeres.mobilecad.ui.ResponsesListScreen
import com.emeres.mobilecad.ui.SelfInitiateOnViewScreen
import com.emeres.mobilecad.ui.ServerConfigDialog
import com.emeres.mobilecad.ui.SettingsScreen
import com.emeres.mobilecad.ui.ShiftActivityLogScreen
import com.emeres.mobilecad.ui.SiaCreateResponseScreen
import com.emeres.mobilecad.ui.SosAlertDialog
import com.emeres.mobilecad.platform.BrandLogoAsset
import com.emeres.mobilecad.platform.PlatformBrandLogo
import com.emeres.mobilecad.ui.TopResponderBar
import com.emeres.mobilecad.ui.UnitsScreen

@Composable
fun App() = MobileCadApp()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileCadApp() {
    val viewModel = remember { CadViewModel() }
    val state by viewModel.uiState.collectAsState()
    val incidents by viewModel.incidents.collectAsState()
    val units by viewModel.units.collectAsState()
    val fleetUnits by viewModel.fleetUnits.collectAsState()
    val chatThreads by viewModel.chatThreads.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()
    val unitLat by viewModel.currentLat.collectAsState()
    val unitLng by viewModel.currentLng.collectAsState()
    val accuracy by viewModel.accuracyMeters.collectAsState()
    val altitude by viewModel.altitudeMeters.collectAsState()

    val strings = remember(state.language, state.dictionaryRevision) { stringsFor(state.language) }
    val dictionarySnapshot = remember(state.language, state.dictionaryRevision, state.isRtlLocale) {
        CadDictionarySnapshot(
            language = state.language,
            revision = state.dictionaryRevision,
            isRtl = state.isRtlLocale
        )
    }
    val simulatorModeEnabled = state.locationSource == LocationSource.SIMULATED || state.serverConfig.avlDebugMode
    val activeIncident = incidents.firstOrNull { it.isActive && !it.isDisposed }
    val selectedIncident = incidents.firstOrNull { it.sequenceNumber == state.selectedIncidentSeq } ?: activeIncident
    val unacknowledgedCalls = remember(incidents) {
        incidents
            .filter { it.isAssignedToMe && !it.isDisposed && !it.isAcknowledged }
            .sortedWith(compareBy<ResponseIncident> { it.isStacked }.thenBy { it.priority })
    }
    var showMoreSheet by remember { mutableStateOf(false) }
    var statusMenuExpanded by remember { mutableStateOf(false) }
    var showColdSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(900L)
        showColdSplash = false
    }

    val systemDark = isSystemInDarkTheme()
    val effectiveNightMode = when (state.themePreference) {
        ThemePreference.FOLLOW_DEVICE -> systemDark
        ThemePreference.DAYLIGHT -> false
        ThemePreference.TACTICAL_NIGHT -> true
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (state.isRtlLocale) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalCadDictionary provides dictionarySnapshot
    ) {
    MobileCadTheme(nightMode = effectiveNightMode) {
        val palette = LocalCadPalette.current
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        }
                    )
                }
        ) {
            if (!state.isLoggedIn) {
                LoginScreen(
                    strings = strings,
                    language = state.language,
                    nightMode = effectiveNightMode,
                    serverConfig = state.serverConfig,
                    cachedSession = state.cachedBiometricSession,
                    biometricAvailable = state.biometricAvailable,
                    onToggleLanguage = viewModel::toggleLanguage,
                    onToggleNightMode = {
                        viewModel.setThemePreference(
                            if (effectiveNightMode) ThemePreference.DAYLIGHT else ThemePreference.TACTICAL_NIGHT
                        )
                    },
                    onOpenSettings = { viewModel.openLoginSettingsModal(true) },
                    onOpenServerConfig = { viewModel.openServerSettings(true) },
                    onFaceIdLogin = viewModel::signInWithFaceId,
                    onLogin = viewModel::login
                )
            } else {
                val assignedCount = incidents.count { it.isAssignedToMe && !it.isDisposed }
                val unreadChatCount = chatThreads.sumOf { it.unreadCount }

                Scaffold(
                    containerColor = palette.background,
                    topBar = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            TopResponderBar(
                                strings = strings,
                                language = state.language,
                                resourceId = state.resourceId,
                                username = state.username,
                                activeIncidentSeq = activeIncident?.sequenceNumber,
                                isConnected = isConnected && !state.simulateDeadZone,
                                unitStatus = state.unitStatus,
                                unreadSosCount = state.unreadSosCount,
                                isSelfSosActive = state.activeSosAlerts.any { it.unitId.equals(state.resourceId, ignoreCase = true) },
                                isDetailScreen = state.currentScreen == CadScreen.RESPONSE_DETAILS,
                                statusMenuExpanded = statusMenuExpanded,
                                onStatusMenuExpandedChange = { statusMenuExpanded = it },
                                showInlineIncomingSos = true,
                                onHomeClick = viewModel::navigateHome,
                                onSendSosClick = { viewModel.openConfirmSendSos(true) },
                                onIncomingSosBadgeClick = viewModel::openSosAlertsModal,
                                onActiveIncidentClick = {
                                    activeIncident?.let {
                                        viewModel.selectIncident(
                                            it.sequenceNumber,
                                            openDetails = true,
                                            returnTo = state.currentScreen
                                        )
                                        viewModel.selectDetailTab(ResponseDetailTab.DETAILS)
                                    }
                                },
                                onStatusSelected = viewModel::changeResourceStatus
                            )
                            DispatchAlertBanner(
                                strings = strings,
                                language = state.language,
                                unacknowledgedCalls = unacknowledgedCalls,
                                elapsedUnacknowledgedSeconds = state.unacknowledgedElapsedSeconds,
                                isOverdue = state.isDispatchOverdue,
                                onAcknowledge = viewModel::acknowledgeIncident,
                                onOpenIncident = { seq ->
                                    viewModel.selectIncident(seq, openDetails = true, returnTo = state.currentScreen)
                                    viewModel.selectDetailTab(ResponseDetailTab.DETAILS)
                                }
                            )
                        }
                    },
                    bottomBar = {
                        val isOpenChatConversation = state.currentScreen == CadScreen.CHAT && state.selectedChatThreadId != null
                        if (!isOpenChatConversation) {
                        NavigationBar(
                            containerColor = palette.surface,
                            tonalElevation = 0.dp
                        ) {
                            val itemColors = NavigationBarItemDefaults.colors(
                                selectedIconColor = palette.primaryAccent,
                                selectedTextColor = palette.primaryAccent,
                                indicatorColor = palette.primaryAccent.copy(alpha = 0.14f),
                                unselectedIconColor = palette.textSecondary,
                                unselectedTextColor = palette.textSecondary
                            )

                            NavigationBarItem(
                                selected = state.currentScreen == CadScreen.RESPONSES || state.currentScreen == CadScreen.RESPONSE_DETAILS,
                                onClick = { viewModel.navigate(CadScreen.RESPONSES) },
                                colors = itemColors,
                                icon = {
                                    BadgedBox(badge = {
                                        if (assignedCount > 0) {
                                            Badge(containerColor = palette.sosRed, contentColor = Color.White) {
                                                Text("$assignedCount")
                                            }
                                        }
                                    }) {
                                        Icon(Icons.AutoMirrored.Rounded.Assignment, contentDescription = strings.navCalls)
                                    }
                                },
                                label = { Text(strings.navCalls, maxLines = 1, softWrap = false, fontSize = 11.sp) }
                            )

                            NavigationBarItem(
                                selected = state.currentScreen == CadScreen.MAP,
                                onClick = { viewModel.navigate(CadScreen.MAP) },
                                colors = itemColors,
                                icon = { Icon(Icons.Rounded.Map, contentDescription = strings.navMap) },
                                label = { Text(strings.navMap, maxLines = 1, softWrap = false, fontSize = 11.sp) }
                            )

                            NavigationBarItem(
                                selected = state.currentScreen == CadScreen.CHAT,
                                onClick = { viewModel.navigate(CadScreen.CHAT) },
                                colors = itemColors,
                                icon = {
                                    BadgedBox(badge = {
                                        if (unreadChatCount > 0) {
                                            Badge(containerColor = palette.primaryAccent, contentColor = Color.White) {
                                                Text("$unreadChatCount")
                                            }
                                        }
                                    }) {
                                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = strings.navChat)
                                    }
                                },
                                label = { Text(strings.navChat, maxLines = 1, softWrap = false, fontSize = 11.sp) }
                            )

                            NavigationBarItem(
                                selected = showMoreSheet || state.currentScreen in setOf(
                                    CadScreen.SIA, CadScreen.QUERIES, CadScreen.UNITS, CadScreen.PROXIMITY, CadScreen.MY_DETAILS, CadScreen.SETTINGS, CadScreen.SHIFT_LOG
                                ),
                                onClick = { showMoreSheet = true },
                                colors = itemColors,
                                icon = { Icon(Icons.Rounded.MoreHoriz, contentDescription = strings.navMore) },
                                label = { Text(strings.navMore, maxLines = 1, softWrap = false, fontSize = 11.sp) }
                            )
                        }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                            .imePadding()
                    ) {
                        when (state.currentScreen) {
                            CadScreen.HOME, CadScreen.RESPONSES -> ResponsesListScreen(
                                strings = strings,
                                language = state.language,
                                incidents = incidents,
                                selectedFilter = state.selectedFilter,
                                elapsedTickerSeconds = state.elapsedTickerSeconds,
                                unitLat = unitLat,
                                unitLng = unitLng,
                                onSelectFilter = viewModel::selectFilter,
                                onSelectIncident = { seq -> viewModel.selectIncident(seq, openDetails = true, returnTo = CadScreen.RESPONSES) },
                                onAssignIncident = viewModel::assignStackedIncident,
                                onAcknowledgeIncident = viewModel::acknowledgeIncident,
                                onNavigateMap = viewModel::startBestRouteFor,
                                onCreateOnViewCall = viewModel::createOnViewCall
                            )

                            CadScreen.RESPONSE_DETAILS -> ResponseDetailsScreen(
                                strings = strings,
                                language = state.language,
                                unitStatus = state.unitStatus,
                                incident = selectedIncident,
                                selectedTab = state.selectedDetailTab,
                                onBack = viewModel::navigateBackFromDetails,
                                onSelectTab = viewModel::selectDetailTab,
                                onAssignIncident = viewModel::assignStackedIncident,
                                onAdvanceStatus = viewModel::changeResourceStatus,
                                onAddNote = viewModel::addNote,
                                onToggleTask = viewModel::toggleTask,
                                onFinalize = viewModel::finalizeIncident,
                                onBestRoute = viewModel::startBestRouteFor,
                                onAddInvolvedPerson = viewModel::addInvolvedPerson,
                                onAddInvolvedVehicle = viewModel::addInvolvedVehicle,
                                onAddInvolvedCaller = viewModel::addInvolvedCaller
                            )

                            CadScreen.MAP -> MapScreen(
                                strings = strings,
                                language = state.language,
                                incidents = incidents.filter { !it.isDisposed },
                                navigationPreference = state.navigationPreference,
                                unitId = state.resourceId,
                                unitAgency = state.vehicleAgency,
                                unitLat = unitLat,
                                unitLng = unitLng,
                                unitHeadingDegrees = state.unitHeadingDegrees,
                                voiceGuidanceMode = state.voiceGuidanceMode,
                                voiceMuted = state.voiceMuted,
                                showGpsTelemetry = state.showMapGpsTelemetry,
                                accuracyMeters = state.liveAccuracyMeters ?: accuracy,
                                altitudeMeters = altitude,
                                elapsedTickerSeconds = state.elapsedTickerSeconds,
                                showPolygons = state.showPolygons,
                                bestRouteActive = state.bestRouteActive,
                                simulatorModeEnabled = simulatorModeEnabled,
                                routeWaypoints = state.routeWaypoints,
                                activeRouteTitle = state.activeRouteTitle,
                                activeRouteAddress = state.activeRouteAddress,
                                droppedMapPin = state.droppedMapPin,
                                activeSosAlerts = state.activeSosAlerts,
                                fleetUnits = fleetUnits,
                                layerConfig = state.layerConfig,
                                onUpdateLayerConfig = viewModel::updateLayerConfig,
                                onMessageFleetUnit = viewModel::messageFleetUnit,
                                onRouteToFleetUnit = viewModel::routeToFleetUnit,
                                onRouteToHospital = viewModel::routeToHospital,
                                onSosBeaconSelected = viewModel::openSosAlertFor,
                                onDismissDroppedPin = viewModel::dismissDroppedMapPin,
                                onNavigateToDroppedPin = viewModel::navigateToDroppedPin,
                                onTogglePolygons = viewModel::togglePolygons,
                                onToggleVoiceMute = viewModel::toggleVoiceMute,
                                onLocateSelf = viewModel::locateDeviceGps,
                                onStartBestRouteFor = { inc -> viewModel.startBestRouteFor(inc) },
                                onStopRoute = viewModel::stopRoute,
                                onRecalculateRoute = viewModel::recalculateRoute,
                                onTriggerSosTest = viewModel::triggerIncomingSosTest,
                                onShowToast = viewModel::showToast,
                                onAssignIncident = viewModel::assignStackedIncident,
                                onOpenDetails = { inc ->
                                    viewModel.selectIncident(
                                        inc.sequenceNumber,
                                        openDetails = true,
                                        returnTo = CadScreen.MAP,
                                        initialTab = ResponseDetailTab.DETAILS
                                    )
                                },
                                onOpenNotes = { inc ->
                                    viewModel.selectIncident(
                                        inc.sequenceNumber,
                                        openDetails = true,
                                        returnTo = CadScreen.MAP,
                                        initialTab = ResponseDetailTab.NOTES
                                    )
                                },
                                onOpenUnits = { inc ->
                                    viewModel.selectIncident(
                                        inc.sequenceNumber,
                                        openDetails = true,
                                        returnTo = CadScreen.MAP,
                                        initialTab = ResponseDetailTab.UNITS_TASKS
                                    )
                                }
                            )

                            CadScreen.UNITS -> UnitsScreen(
                                language = state.language,
                                units = units
                            )

                            CadScreen.SIA -> SelfInitiateOnViewScreen(
                                fallbackLat = unitLat,
                                fallbackLng = unitLng,
                                onBack = { viewModel.navigate(CadScreen.RESPONSES) },
                                onCreate = viewModel::createOnViewCall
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
                                units = units,
                                selectedThreadId = state.selectedChatThreadId,
                                activeSosChatThreadId = state.activeSosChatThreadId,
                                activeSosChatEtaMinutes = state.activeSosChatEtaMinutes,
                                onSelectThread = viewModel::selectChatThread,
                                onSend = viewModel::sendChat,
                                onSendAudioNote = viewModel::sendAudioNote,
                                onSendPhoto = viewModel::sendPhotoAttachment,
                                onBuildLiveEta = viewModel::buildLiveEtaMessage,
                                onTogglePin = viewModel::togglePinChatThread,
                                onToggleRead = viewModel::toggleReadChatThread,
                                onToggleMute = viewModel::toggleMuteChatThread,
                                onDeleteThread = viewModel::deleteChatThread,
                                onCreateThread = viewModel::createChatThread,
                                onCreateBolo = viewModel::createBoloBulletin,
                                onAcknowledgeBolo = viewModel::acknowledgeBolo,
                                onShareCadLocation = viewModel::shareCadLocationToThread,
                                onOpenIncident = viewModel::openIncidentFromChat,
                                onInspectAddress = viewModel::inspectAddressFromChat,
                                onShowToast = viewModel::showToast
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
                                nearbyIncidents = incidents.filter { !it.isActive && !it.isDisposed },
                                isProximity = true,
                                onSelfAssign = viewModel::assignStackedIncident
                            )

                            CadScreen.SETTINGS -> SettingsScreen(
                                strings = strings,
                                themePreference = state.themePreference,
                                homeMode = state.homeMode,
                                navigationPreference = state.navigationPreference,
                                language = state.language,
                                vehicleAgency = state.vehicleAgency,
                                locationSource = state.locationSource,
                                simulatedAddress = state.simulatedAddress,
                                showMapGpsTelemetry = state.showMapGpsTelemetry,
                                autoDispatchOnAvailable = state.autoDispatchOnAvailable,
                                voiceGuidanceMode = state.voiceGuidanceMode,
                                serverConfig = state.serverConfig,
                                onSelectTheme = viewModel::setThemePreference,
                                onSelectHomeMode = viewModel::setHomeMode,
                                onSelectNavigation = viewModel::setNavigationPreference,
                                onSelectLanguage = viewModel::setLanguage,
                                onSelectVehicleAgency = viewModel::setVehicleAgency,
                                onSelectLocationSource = viewModel::setLocationSource,
                                onSimulatedAddressChange = viewModel::setSimulatedAddress,
                                onApplySimulatedAddress = viewModel::applySimulatedAddress,
                                onToggleMapGpsTelemetry = viewModel::setShowMapGpsTelemetry,
                                onToggleAutoDispatchOnAvailable = viewModel::setAutoDispatchOnAvailable,
                                onSimulateDispatchCall = viewModel::simulateIncomingDispatchCall,
                                onSelectVoiceGuidance = viewModel::setVoiceGuidanceMode,
                                onOpenServerConfig = { viewModel.openServerSettings(true) }
                            )

                            CadScreen.SHIFT_LOG -> ShiftActivityLogScreen(
                                language = state.language,
                                unitId = state.resourceId,
                                callsHandled = state.shiftCallsHandled,
                                distanceKm = state.shiftDistanceKm,
                                elapsedTickerSeconds = state.elapsedTickerSeconds,
                                entries = state.shiftLogEntries,
                                onBackToMore = {
                                    viewModel.navigateHome()
                                    showMoreSheet = true
                                },
                                onBuildCopySummary = viewModel::formatShiftLogSummary,
                                onShowToast = viewModel::showToast
                            )
                        }
                    }
                }

                if (showMoreSheet) {
                    ModalBottomSheet(
                        onDismissRequest = { showMoreSheet = false },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                        containerColor = palette.surface,
                        scrimColor = Color.Black.copy(alpha = if (effectiveNightMode) 0.45f else 0.28f)
                    ) {
                        MoreToolsSheetContent(
                            strings = strings,
                            isFrench = state.language == com.emeres.mobilecad.i18n.AppLanguage.FR,
                            isOnline = isConnected && !state.simulateDeadZone,
                            syncedEventCount = state.syncedEventCount,
                            lastSyncedTime = state.lastSyncedTime,
                            offlineQueue = state.offlineQueue,
                            recentShiftEntries = state.shiftLogEntries,
                            simulatorModeEnabled = simulatorModeEnabled,
                            simulateDeadZone = state.simulateDeadZone,
                            onToggleSimulateDeadZone = viewModel::toggleSimulateDeadZone,
                            onForceSyncNow = viewModel::forceSyncNow,
                            onSelectScreen = { scr ->
                                showMoreSheet = false
                                viewModel.navigate(scr)
                            },
                            onLogout = {
                                showMoreSheet = false
                                viewModel.logout()
                            }
                        )
                    }
                }
            }

            // Login screen categorized Settings modal
            if (state.showLoginSettingsModal) {
                Dialog(onDismissRequest = { viewModel.openLoginSettingsModal(false) }) {
                    Card(
                        modifier = Modifier
                            .widthIn(max = 420.dp)
                            .fillMaxWidth()
                            .height(620.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.background),
                        border = BorderStroke(1.dp, palette.surfaceBorder),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.surface)
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(
                                    onClick = { viewModel.openLoginSettingsModal(false) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = palette.textPrimary)
                                }
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                SettingsScreen(
                                    strings = strings,
                                    themePreference = state.themePreference,
                                    homeMode = state.homeMode,
                                    navigationPreference = state.navigationPreference,
                                    language = state.language,
                                    vehicleAgency = state.vehicleAgency,
                                    locationSource = state.locationSource,
                                    simulatedAddress = state.simulatedAddress,
                                    showMapGpsTelemetry = state.showMapGpsTelemetry,
                                    voiceGuidanceMode = state.voiceGuidanceMode,
                                    serverConfig = state.serverConfig,
                                    onSelectTheme = viewModel::setThemePreference,
                                    onSelectHomeMode = viewModel::setHomeMode,
                                    onSelectNavigation = viewModel::setNavigationPreference,
                                    onSelectLanguage = viewModel::setLanguage,
                                    onSelectVehicleAgency = viewModel::setVehicleAgency,
                                    onSelectLocationSource = viewModel::setLocationSource,
                                    onSimulatedAddressChange = viewModel::setSimulatedAddress,
                                    onApplySimulatedAddress = viewModel::applySimulatedAddress,
                                    onToggleMapGpsTelemetry = viewModel::setShowMapGpsTelemetry,
                                    onSelectVoiceGuidance = viewModel::setVoiceGuidanceMode,
                                    onOpenServerConfig = { viewModel.openServerSettings(true) }
                                )
                            }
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

            if (state.showConfirmSendSos) {
                ConfirmSendSosDialog(
                    strings = strings,
                    resourceId = state.resourceId,
                    lat = unitLat,
                    lng = unitLng,
                    onCancel = { viewModel.openConfirmSendSos(false) },
                    onConfirm = viewModel::confirmSendSos
                )
            }

            if (state.showSosModal && state.activeSosAlerts.isNotEmpty()) {
                val safeIdx = state.activeSosIndex.coerceIn(0, state.activeSosAlerts.lastIndex)
                val alert = state.activeSosAlerts[safeIdx]
                SosAlertDialog(
                    strings = strings,
                    alert = alert,
                    currentIndex = safeIdx,
                    totalCount = state.activeSosAlerts.size,
                    unitLat = unitLat,
                    unitLng = unitLng,
                    onSelectIndex = viewModel::selectSosAlertIndex,
                    onDismiss = viewModel::dismissSosAlert,
                    onNavigate = viewModel::navigateToSos,
                    onMessage = viewModel::messageSosUnit
                )
            }

            if (state.isLoggedIn && statusMenuExpanded) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(90f)
                        .background(Color.Black.copy(alpha = 0.32f))
                        .clickable { statusMenuExpanded = false }
                )
            }

            state.toastMessage?.let { msg ->
                val isEmergencySosToast = msg.contains("EMERGENCY SOS", ignoreCase = true)
                LaunchedEffect(msg) {
                    if (!isEmergencySosToast) {
                        kotlinx.coroutines.delay(4000L)
                        viewModel.clearToast()
                    }
                }
                val accentColor = if (isEmergencySosToast) Color(0xFFEF4444) else Color(0xFF22C55E)
                val pillBg = if (isEmergencySosToast) Color(0xFF2B1116).copy(alpha = 0.96f) else Color(0xFF111827).copy(alpha = 0.95f)
                Surface(
                    color = pillBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.8f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 118.dp, start = 14.dp, end = 14.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { viewModel.clearToast() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        Text(
                            text = msg,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { viewModel.clearToast() }
                        )
                    }
                }
            }

            // Branded Emeres Cold-Launch Splash Overlay (~0.9s crossfade into Sign-In)
            AnimatedVisibility(
                visible = showColdSplash,
                exit = fadeOut(animationSpec = tween(durationMillis = 360))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0B0F19))
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(300.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF2563EB).copy(alpha = 0.24f),
                                        Color(0xFF1D4ED8).copy(alpha = 0.08f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    PlatformBrandLogo(
                        asset = BrandLogoAsset.EMERES_DARK,
                        contentDescription = "Emeres",
                        modifier = Modifier
                            .align(Alignment.Center)
                            .width(216.dp)
                            .height(36.dp)
                    )
                    Text(
                        text = "Public Safety & Emergency Response",
                        color = Color(0xFF64748B),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 36.dp)
                    )
                }
            }
        }
    }
    }
}

private data class MoreMenuItem(
    val title: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
private fun MoreToolsSheetContent(
    strings: CadStrings,
    isFrench: Boolean,
    isOnline: Boolean,
    syncedEventCount: Int,
    lastSyncedTime: String,
    offlineQueue: List<QueuedCadEvent>,
    recentShiftEntries: List<ShiftLogEntry>,
    simulatorModeEnabled: Boolean,
    simulateDeadZone: Boolean,
    onToggleSimulateDeadZone: (Boolean) -> Unit,
    onForceSyncNow: () -> Unit,
    onSelectScreen: (CadScreen) -> Unit,
    onLogout: () -> Unit
) {
    val palette = LocalCadPalette.current
    val dict = LocalCadDictionary.current
    var showSyncPopover by remember { mutableStateOf(false) }
    val queuedEventCount = offlineQueue.size

    // Unified brand-blue / monochrome icon set (semantic red reserved strictly for Log Out)
    val items = listOf(
        MoreMenuItem(strings.createResponse, Icons.Rounded.AddAlert, palette.primaryAccent) { onSelectScreen(CadScreen.SIA) },
        MoreMenuItem(strings.queries, Icons.Rounded.Search, palette.primaryAccent) { onSelectScreen(CadScreen.QUERIES) },
        MoreMenuItem(strings.myUnits, Icons.Rounded.Groups, palette.primaryAccent) { onSelectScreen(CadScreen.UNITS) },
        MoreMenuItem(strings.proximity, Icons.Rounded.Radar, palette.primaryAccent) { onSelectScreen(CadScreen.PROXIMITY) },
        MoreMenuItem(strings.myDetails, Icons.Rounded.Badge, palette.primaryAccent) { onSelectScreen(CadScreen.MY_DETAILS) },
        MoreMenuItem(strings.settings, Icons.Rounded.Settings, palette.textSecondary) { onSelectScreen(CadScreen.SETTINGS) },
        MoreMenuItem(strings.logOut, Icons.AutoMirrored.Rounded.ExitToApp, palette.sosRed) { onLogout() },
        MoreMenuItem(strings.shiftLog, Icons.Rounded.Schedule, palette.primaryAccent) { onSelectScreen(CadScreen.SHIFT_LOG) }
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = strings.navMore,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )

            val pillBg = if (isOnline) Color(0xFF064E3B).copy(alpha = 0.72f) else Color(0xFF451A03).copy(alpha = 0.85f)
            val pillBorder = if (isOnline) Color(0xFF10B981) else Color(0xFFF59E0B)
            val pillText = if (isOnline) Color(0xFFA7F3D0) else Color(0xFFFDE68A)
            Surface(
                color = pillBg,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, pillBorder.copy(alpha = 0.8f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showSyncPopover = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isOnline) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                        )
                        Text(
                            text = dict.get("SYNC_STATUS_CONNECTED", syncedEventCount),
                            color = pillText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = dict.get("SYNC_OFFLINE_BANNER"),
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = dict.get("SYNC_STATUS_OFFLINE_QUEUED", queuedEventCount),
                            color = pillText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = palette.surfaceBorder)
        items.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { item ->
                    Surface(
                        color = palette.surfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.surfaceBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { item.onClick() }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(item.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = item.accent,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = item.title,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                lineHeight = 15.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (showSyncPopover) {
        CadSyncPopoverDialog(
            isOnline = isOnline,
            syncedEventCount = syncedEventCount,
            lastSyncedTime = lastSyncedTime,
            offlineQueue = offlineQueue,
            recentShiftEntries = recentShiftEntries,
            simulatorModeEnabled = simulatorModeEnabled,
            simulateDeadZone = simulateDeadZone,
            onToggleSimulateDeadZone = onToggleSimulateDeadZone,
            onForceSyncNow = onForceSyncNow,
            onDismiss = { showSyncPopover = false }
        )
    }
}

@Composable
private fun CadSyncPopoverDialog(
    isOnline: Boolean,
    syncedEventCount: Int,
    lastSyncedTime: String,
    offlineQueue: List<QueuedCadEvent>,
    recentShiftEntries: List<ShiftLogEntry>,
    simulatorModeEnabled: Boolean,
    simulateDeadZone: Boolean,
    onToggleSimulateDeadZone: (Boolean) -> Unit,
    onForceSyncNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val dict = LocalCadDictionary.current
    val accent = if (isOnline) Color(0xFF10B981) else Color(0xFFF59E0B)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF0F172A).copy(alpha = 0.96f),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
            shadowElevation = 16.dp,
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = dict.get("SYNC_POPOVER_TITLE"),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = dict.get("BTN_CLOSE"),
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Connection status + Last synced HH:mm with clean horizontal spacing
                Surface(
                    color = if (isOnline) Color(0xFF064E3B).copy(alpha = 0.55f) else Color(0xFF451A03).copy(alpha = 0.72f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            if (isOnline) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF22C55E))
                                )
                                Text(
                                    text = dict.get("SYNC_ONLINE_BANNER"),
                                    color = Color(0xFFA7F3D0),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = dict.get("SYNC_OFFLINE_BANNER"),
                                    color = Color(0xFFFDE68A),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = dict.get("SYNC_LAST_SYNCED", lastSyncedTime),
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Compact scrollable log of queued + recent local events (HH:mm:ss)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (offlineQueue.isNotEmpty()) {
                            dict.get("SYNC_PENDING_HEADER", offlineQueue.size)
                        } else {
                            dict.get("SYNC_RECENT_HEADER", syncedEventCount)
                        },
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        color = Color(0xFF1E293B).copy(alpha = 0.8f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFF334155)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .heightIn(max = 172.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 11.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val queuedTag = dict.get("SYNC_TAG_QUEUED")
                            val syncedTag = dict.get("SYNC_TAG_SYNCED")
                            offlineQueue.asReversed().forEach { q ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${q.timestamp} — ${q.summary} ($queuedTag)",
                                        color = Color(0xFFFDE68A),
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            recentShiftEntries
                                .filter { !it.queuedOffline }
                                .takeLast(6)
                                .asReversed()
                                .forEach { entry ->
                                    Text(
                                        text = "${entry.timestamp} — ${entry.title} ($syncedTag)",
                                        color = Color(0xFFCBD5E1),
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                        }
                    }
                }

                // Force Sync Now button
                Button(
                    onClick = onForceSyncNow,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (offlineQueue.isNotEmpty()) Color(0xFFF59E0B) else Color(0xFF2563EB),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) {
                    Text(
                        text = if (offlineQueue.isNotEmpty()) {
                            dict.get("SYNC_BTN_FORCE_QUEUED", offlineQueue.size)
                        } else {
                            dict.get("SYNC_BTN_FORCE")
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                if (simulatorModeEnabled) {
                    HorizontalDivider(color = Color(0xFF1E293B))

                    // Simulate Dead Zone toggle switch (Simulator Mode only)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = dict.get("SYNC_SIMULATE_DEAD_ZONE"),
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = dict.get("SYNC_SIMULATE_DEAD_ZONE_SUB"),
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = simulateDeadZone,
                            onCheckedChange = onToggleSimulateDeadZone,
                            modifier = Modifier.scale(0.82f),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFFF59E0B),
                                uncheckedThumbColor = Color(0xFFE2E8F0),
                                uncheckedTrackColor = Color(0xFF334155)
                            )
                        )
                    }
                }
            }
        }
    }
}
