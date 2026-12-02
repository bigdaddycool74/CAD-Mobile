package com.emeres.mobilecad.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emeres.mobilecad.platform.getAppVersionName
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.i18n.LocalCadDictionary
import com.emeres.mobilecad.model.HomeMode
import com.emeres.mobilecad.model.LocationSource
import com.emeres.mobilecad.model.NavigationPreference
import com.emeres.mobilecad.model.ServerConfig
import com.emeres.mobilecad.model.ThemePreference
import com.emeres.mobilecad.model.VoiceGuidanceMode
import com.emeres.mobilecad.platform.getPlatformDefaultNavApp
import com.emeres.mobilecad.theme.LocalCadPalette

@Composable
fun SettingsScreen(
    strings: CadStrings,
    themePreference: ThemePreference,
    homeMode: HomeMode,
    navigationPreference: NavigationPreference,
    language: AppLanguage,
    vehicleAgency: UnitAgency,
    locationSource: LocationSource,
    simulatedAddress: String,
    showMapGpsTelemetry: Boolean = false,
    autoDispatchOnAvailable: Boolean = false,
    voiceGuidanceMode: VoiceGuidanceMode,
    serverConfig: ServerConfig,
    onSelectTheme: (ThemePreference) -> Unit,
    onSelectHomeMode: (HomeMode) -> Unit,
    onSelectNavigation: (NavigationPreference) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectVehicleAgency: (UnitAgency) -> Unit,
    onSelectLocationSource: (LocationSource) -> Unit,
    onSimulatedAddressChange: (String) -> Unit,
    onApplySimulatedAddress: (String) -> Unit,
    onToggleMapGpsTelemetry: (Boolean) -> Unit = {},
    onToggleAutoDispatchOnAvailable: (Boolean) -> Unit = {},
    onSimulateDispatchCall: () -> Unit = {},
    onSelectVoiceGuidance: (VoiceGuidanceMode) -> Unit,
    onOpenServerConfig: () -> Unit
) {
    val palette = LocalCadPalette.current
    val dict = LocalCadDictionary.current
    val isFrench = language == AppLanguage.FR
    var expandedSection by remember { mutableStateOf<String?>(null) }

    // Unified brand-blue icon token so color stays reserved for operational status
    val unifiedIconTint = palette.primaryAccent

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.settings,
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary
            )
            Text(
                text = "v${getAppVersionName()}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }

        // 1. Appearance & Theme
        ExpandableSettingsCard(
            title = if (isFrench) "Apparence et thème" else "Appearance & Theme",
            subtitle = when (themePreference) {
                ThemePreference.FOLLOW_DEVICE -> if (isFrench) "Suivre l'appareil" else "Follow Device"
                ThemePreference.DAYLIGHT -> if (isFrench) "Mode jour" else "Daylight"
                ThemePreference.TACTICAL_NIGHT -> if (isFrench) "Nuit tactique" else "Tactical Night"
            },
            icon = Icons.Rounded.DarkMode,
            iconTint = unifiedIconTint,
            expanded = expandedSection == "theme",
            onToggle = { expandedSection = if (expandedSection == "theme") null else "theme" }
        ) {
            SettingsOptionRow(
                if (isFrench) "Suivre l'appareil (Système)" else "Follow Device (System)",
                themePreference == ThemePreference.FOLLOW_DEVICE
            ) {
                onSelectTheme(ThemePreference.FOLLOW_DEVICE)
            }
            SettingsOptionRow(
                if (isFrench) "Nuit tactique" else "Tactical Night",
                themePreference == ThemePreference.TACTICAL_NIGHT
            ) {
                onSelectTheme(ThemePreference.TACTICAL_NIGHT)
            }
            SettingsOptionRow(
                if (isFrench) "Mode jour" else "Daylight",
                themePreference == ThemePreference.DAYLIGHT
            ) {
                onSelectTheme(ThemePreference.DAYLIGHT)
            }
        }

        // 2. Operational Mode (Home Screen)
        ExpandableSettingsCard(
            title = if (isFrench) "Mode opérationnel (Accueil)" else "Operational Mode (Home Screen)",
            subtitle = when (homeMode) {
                HomeMode.CALLS_CENTRIC -> if (isFrench) "Centré sur les appels" else "Calls-Centric (Responses Default)"
                HomeMode.MAP_CENTRIC -> if (isFrench) "Centré sur la carte" else "Map-Centric (Map Default)"
            },
            icon = Icons.Rounded.Home,
            iconTint = unifiedIconTint,
            expanded = expandedSection == "home",
            onToggle = { expandedSection = if (expandedSection == "home") null else "home" }
        ) {
            SettingsOptionRow(
                if (isFrench) "Centré sur les appels (Par défaut)" else "Calls-Centric (Responses Default)",
                homeMode == HomeMode.CALLS_CENTRIC
            ) {
                onSelectHomeMode(HomeMode.CALLS_CENTRIC)
            }
            SettingsOptionRow(
                if (isFrench) "Centré sur la carte" else "Map-Centric (Map Default)",
                homeMode == HomeMode.MAP_CENTRIC
            ) {
                onSelectHomeMode(HomeMode.MAP_CENTRIC)
            }
        }

        // 2b. Vehicle Type (Demo / Simulation Marker)
        ExpandableSettingsCard(
            title = if (isFrench) "Type de véhicule" else "Vehicle Type",
            subtitle = when (vehicleAgency) {
                UnitAgency.EMS -> if (isFrench) "Ambulance (Urgences-santé)" else "EMS (Ambulance)"
                UnitAgency.POLICE -> if (isFrench) "Police (Patrouille)" else "Police (Cruiser)"
                UnitAgency.FIRE -> if (isFrench) "Incendie (Camion)" else "Fire (Engine)"
            },
            icon = Icons.Rounded.DirectionsCar,
            iconTint = unifiedIconTint,
            expanded = expandedSection == "vehicle",
            onToggle = { expandedSection = if (expandedSection == "vehicle") null else "vehicle" }
        ) {
            SettingsOptionRow(if (isFrench) "Ambulance (Urgences-santé)" else "EMS (Ambulance)", vehicleAgency == UnitAgency.EMS) {
                onSelectVehicleAgency(UnitAgency.EMS)
            }
            SettingsOptionRow(if (isFrench) "Police (Patrouille)" else "Police (Cruiser)", vehicleAgency == UnitAgency.POLICE) {
                onSelectVehicleAgency(UnitAgency.POLICE)
            }
            SettingsOptionRow(if (isFrench) "Incendie (Camion)" else "Fire (Engine)", vehicleAgency == UnitAgency.FIRE) {
                onSelectVehicleAgency(UnitAgency.FIRE)
            }
        }

        // 2c. Location Source (Live Device GPS vs Simulated) — developer class names stripped
        ExpandableSettingsCard(
            title = if (isFrench) "Source de localisation" else "Location Source",
            subtitle = if (locationSource == LocationSource.LIVE_GPS) {
                if (isFrench) "GPS de l'appareil en direct" else "Live Device GPS"
            } else {
                if (isFrench) "Simulée ($simulatedAddress)" else "Simulated ($simulatedAddress)"
            },
            icon = Icons.Rounded.MyLocation,
            iconTint = unifiedIconTint,
            expanded = expandedSection == "location",
            onToggle = { expandedSection = if (expandedSection == "location") null else "location" }
        ) {
            SettingsOptionRow(
                label = if (isFrench) "GPS de l'appareil en direct" else "Live Device GPS",
                sublabel = if (isFrench) "Diffuser les coordonnées et le cap réels" else "Stream real device coordinates & heading",
                selected = locationSource == LocationSource.LIVE_GPS
            ) {
                onSelectLocationSource(LocationSource.LIVE_GPS)
            }
            SettingsOptionRow(
                label = if (isFrench) "Simulée" else "Simulated",
                sublabel = if (isFrench) "Géocoder une adresse civique de départ" else "Geocode a custom starting civic address",
                selected = locationSource == LocationSource.SIMULATED
            ) {
                onSelectLocationSource(LocationSource.SIMULATED)
            }
            if (locationSource == LocationSource.SIMULATED) {
                Spacer(Modifier.height(6.dp))
                AddressAutocompleteField(
                    value = simulatedAddress,
                    onValueChange = onSimulatedAddressChange,
                    label = if (isFrench) "Adresse de départ simulée" else "Simulated Starting Address",
                    onSuggestionSelected = { chosen -> onApplySimulatedAddress(chosen) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { onApplySimulatedAddress(simulatedAddress) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(42.dp)
                ) {
                    Text(if (isFrench) "Appliquer l'adresse" else "Apply Address", fontWeight = FontWeight.Bold)
                }
            }
            HorizontalDivider(color = palette.surfaceBorder, modifier = Modifier.padding(top = 6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleMapGpsTelemetry(!showMapGpsTelemetry) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = if (isFrench) "Afficher télémétrie GPS sur la carte" else "Show Map GPS Telemetry",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (isFrench) "Superposition de diagnostic des coordonnées brutes" else "Diagnostic raw coordinate & accuracy overlay",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = showMapGpsTelemetry,
                    onCheckedChange = onToggleMapGpsTelemetry,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = palette.primaryAccent,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = if (palette.isNightMode) Color(0xFF475569) else Color(0xFF94A3B8)
                    )
                )
            }
        }

        // 2d. Dispatch Simulation Controls (Manual Trigger & Auto-dispatch on Available)
        ExpandableSettingsCard(
            title = dict.get("SETTINGS_SIMULATION_TITLE"),
            subtitle = if (autoDispatchOnAvailable) {
                dict.get("SETTINGS_SIMULATION_SUB_ON")
            } else {
                dict.get("SETTINGS_SIMULATION_SUB_OFF")
            },
            icon = Icons.Rounded.NotificationsActive,
            iconTint = unifiedIconTint,
            expanded = expandedSection == "simulation",
            onToggle = { expandedSection = if (expandedSection == "simulation") null else "simulation" }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSimulateDispatchCall,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = dict.get("BTN_SIMULATE_DISPATCH_CALL"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                Text(
                    text = dict.get("SETTINGS_SIMULATE_DISPATCH_HELPER"),
                    color = palette.textSecondary,
                    fontSize = 11.sp
                )
            }
            HorizontalDivider(color = palette.surfaceBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleAutoDispatchOnAvailable(!autoDispatchOnAvailable) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = dict.get("SETTINGS_AUTO_DISPATCH_TITLE"),
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = dict.get("SETTINGS_AUTO_DISPATCH_SUB"),
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = autoDispatchOnAvailable,
                    onCheckedChange = onToggleAutoDispatchOnAvailable,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = palette.primaryAccent,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = if (palette.isNightMode) Color(0xFF475569) else Color(0xFF94A3B8)
                    )
                )
            }
        }

        // 2e. Voice Guidance (Turn-by-Turn Speech)
        ExpandableSettingsCard(
            title = if (isFrench) "Guidage vocal" else "Voice Guidance",
            subtitle = when (voiceGuidanceMode) {
                VoiceGuidanceMode.AUTO_DEVICE -> if (isFrench) "Auto (Langue de l'appareil)" else "Auto (Device Language)"
                VoiceGuidanceMode.ENGLISH -> "English (en-CA)"
                VoiceGuidanceMode.FRENCH -> "Français (fr-CA)"
                VoiceGuidanceMode.OFF -> if (isFrench) "Désactivé (Muet)" else "Off (Muted)"
            },
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            iconTint = unifiedIconTint,
            expanded = expandedSection == "voice",
            onToggle = { expandedSection = if (expandedSection == "voice") null else "voice" }
        ) {
            SettingsOptionRow(
                label = if (isFrench) "Auto (Langue de l'appareil)" else "Auto (Device Language)",
                sublabel = if (isFrench) "Suit la langue système de l'appareil" else "Matches system device locale",
                selected = voiceGuidanceMode == VoiceGuidanceMode.AUTO_DEVICE
            ) {
                onSelectVoiceGuidance(VoiceGuidanceMode.AUTO_DEVICE)
            }
            SettingsOptionRow("English", voiceGuidanceMode == VoiceGuidanceMode.ENGLISH) {
                onSelectVoiceGuidance(VoiceGuidanceMode.ENGLISH)
            }
            SettingsOptionRow("Français", voiceGuidanceMode == VoiceGuidanceMode.FRENCH) {
                onSelectVoiceGuidance(VoiceGuidanceMode.FRENCH)
            }
            SettingsOptionRow(if (isFrench) "Désactivé" else "Off", voiceGuidanceMode == VoiceGuidanceMode.OFF) {
                onSelectVoiceGuidance(VoiceGuidanceMode.OFF)
            }
        }

        // 3. Navigation & Maps
        val resolvedDefault = getPlatformDefaultNavApp()
        val resolvedLabel = when (resolvedDefault) {
            NavigationPreference.APPLE_MAPS -> "Apple Maps"
            NavigationPreference.GOOGLE_MAPS -> "Google Maps"
            NavigationPreference.WAZE -> "Waze"
            else -> "OpenStreetMap"
        }
        ExpandableSettingsCard(
            title = if (isFrench) "Navigation et cartes" else "Navigation & Maps",
            subtitle = when (navigationPreference) {
                NavigationPreference.PLATFORM_DEFAULT -> if (isFrench) "Par défaut (Auto → $resolvedLabel)" else "Platform Default (Auto → $resolvedLabel)"
                NavigationPreference.OSM_IN_APP -> "OpenStreetMap"
                NavigationPreference.APPLE_MAPS -> "Apple Maps"
                NavigationPreference.GOOGLE_MAPS -> "Google Maps"
                NavigationPreference.WAZE -> "Waze"
            },
            icon = Icons.Rounded.Map,
            iconTint = unifiedIconTint,
            expanded = expandedSection == "nav",
            onToggle = { expandedSection = if (expandedSection == "nav") null else "nav" }
        ) {
            SettingsOptionRow(
                label = if (isFrench) "Par défaut (Auto)" else "Platform Default (Auto)",
                sublabel = if (isFrench) "Application de navigation système ($resolvedLabel)" else "System default navigation app ($resolvedLabel)",
                selected = navigationPreference == NavigationPreference.PLATFORM_DEFAULT
            ) {
                onSelectNavigation(NavigationPreference.PLATFORM_DEFAULT)
            }
            SettingsOptionRow("OpenStreetMap", selected = navigationPreference == NavigationPreference.OSM_IN_APP) {
                onSelectNavigation(NavigationPreference.OSM_IN_APP)
            }
            SettingsOptionRow("Apple Maps", selected = navigationPreference == NavigationPreference.APPLE_MAPS) {
                onSelectNavigation(NavigationPreference.APPLE_MAPS)
            }
            SettingsOptionRow("Google Maps", selected = navigationPreference == NavigationPreference.GOOGLE_MAPS) {
                onSelectNavigation(NavigationPreference.GOOGLE_MAPS)
            }
            SettingsOptionRow("Waze", selected = navigationPreference == NavigationPreference.WAZE) {
                onSelectNavigation(NavigationPreference.WAZE)
            }
        }

        // 4. Language & Region
        ExpandableSettingsCard(
            title = if (isFrench) "Langue et région" else "Language & Region",
            subtitle = if (language == AppLanguage.EN) "English (EN)" else "Français (FR)",
            icon = Icons.Rounded.Language,
            iconTint = unifiedIconTint,
            expanded = expandedSection == "lang",
            onToggle = { expandedSection = if (expandedSection == "lang") null else "lang" }
        ) {
            SettingsOptionRow("English (EN)", language == AppLanguage.EN) {
                onSelectLanguage(AppLanguage.EN)
            }
            SettingsOptionRow("Français (FR)", language == AppLanguage.FR) {
                onSelectLanguage(AppLanguage.FR)
            }
        }

        // 5. Server & CAD Connection
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenServerConfig() },
            colors = CardDefaults.cardColors(containerColor = palette.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = if (palette.isNightMode) 0.dp else 1.dp),
            border = BorderStroke(1.dp, palette.surfaceBorder),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(unifiedIconTint.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Dns,
                            contentDescription = null,
                            tint = unifiedIconTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isFrench) "Serveur et connexion CAD" else "Server & CAD Connection",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "RabbitMQ ${serverConfig.rabbitHost}:${serverConfig.rabbitPort} • AVL ${serverConfig.avlPort}",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = palette.textSecondary
                )
            }
        }
    }
}

@Composable
private fun ExpandableSettingsCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val palette = LocalCadPalette.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = palette.surface),
        border = BorderStroke(1.dp, palette.surfaceBorder),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(iconTint.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(subtitle, color = palette.primaryAccent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = palette.textSecondary
                )
            }

            if (expanded) {
                HorizontalDivider(color = palette.surfaceBorder)
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun SettingsOptionRow(
    label: String,
    selected: Boolean,
    sublabel: String? = null,
    onClick: () -> Unit
) {
    val palette = LocalCadPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = label,
                color = if (selected) palette.primaryAccent else palette.textPrimary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                fontSize = 13.sp
            )
            if (sublabel != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = sublabel,
                    color = palette.textSecondary,
                    fontSize = 11.sp
                )
            }
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(palette.primaryAccent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = palette.primaryAccent,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
