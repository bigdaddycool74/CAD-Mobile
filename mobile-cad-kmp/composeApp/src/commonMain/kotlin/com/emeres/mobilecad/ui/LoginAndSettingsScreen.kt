package com.emeres.mobilecad.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.emeres.mobilecad.platform.getAppVersionName
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.model.ServerConfig
import com.emeres.mobilecad.model.ServerPreset
import com.emeres.mobilecad.theme.LocalCadPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoginScreen(
    strings: CadStrings,
    language: AppLanguage,
    nightMode: Boolean,
    serverConfig: ServerConfig,
    onToggleLanguage: () -> Unit,
    onToggleNightMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogin: (username: String, password: String, role: String, resourceId: String, vehicleId: String) -> Unit
) {
    val palette = LocalCadPalette.current
    var username by remember { mutableStateOf("mobile1") }
    var password by remember { mutableStateOf("18") }
    var role by remember { mutableStateOf("Mobile CCS") }
    var resourceId by remember { mutableStateOf("AMB1") }
    var vehicleId by remember { mutableStateOf("VEH-401") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top utility bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = palette.surfaceElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.surfaceBorder)
                ) {
                    Text(
                        text = strings.testModeBanner,
                        color = palette.secondaryAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onToggleLanguage) {
                        Text(
                            text = if (language == AppLanguage.EN) "FR" else "EN",
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryAccent
                        )
                    }
                    IconButton(onClick = onToggleNightMode) {
                        Icon(
                            imageVector = if (nightMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Theme",
                            tint = palette.textPrimary
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = strings.serverSettings,
                            tint = palette.primaryAccent
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Header
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = palette.primaryAccent,
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = strings.appName,
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                fontSize = 26.sp
            )
            Text(
                text = strings.loginTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )

            Spacer(Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = palette.surface),
                border = BorderStroke(1.dp, palette.surfaceBorder),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Quick Unit Presets
                    Text(
                        text = "Quick Profiles",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = resourceId == "AMB1",
                            onClick = {
                                username = "mobile1"; password = "18"; role = "Mobile CCS"; resourceId = "AMB1"; vehicleId = "VEH-401"
                            },
                            label = { Text("AMB1 [mobile1]") }
                        )
                        FilterChip(
                            selected = resourceId == "AMB7",
                            onClick = {
                                username = "agent11"; password = "1"; role = "Mobile CCS"; resourceId = "AMB7"; vehicleId = "VEH-407"
                            },
                            label = { Text("AMB7 [agent11]") }
                        )
                        FilterChip(
                            selected = resourceId == "CHEF1",
                            onClick = {
                                username = "jeanchef"; password = "1"; role = "Chef au operation"; resourceId = "CHEF1"; vehicleId = "CMD-21"
                            },
                            label = { Text("CHEF1 [jeanchef]") }
                        )
                    }

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text(strings.username) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(strings.password) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = resourceId,
                            onValueChange = { resourceId = it },
                            label = { Text(strings.resourceId) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = vehicleId,
                            onValueChange = { vehicleId = it },
                            label = { Text(strings.vehicleId) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = role,
                        onValueChange = { role = it },
                        label = { Text(strings.role) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = { onLogin(username, password, role, resourceId, vehicleId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent)
                    ) {
                        Text(
                            text = strings.logIn,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${strings.serverSettings} (${serverConfig.rabbitHost}:${serverConfig.rabbitPort})")
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "Emeres Mobile CAD • v${getAppVersionName()}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServerConfigDialog(
    strings: CadStrings,
    currentConfig: ServerConfig,
    presets: List<ServerPreset>,
    onExportJson: () -> String,
    onImportJson: (String) -> Boolean,
    onSave: (ServerConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalCadPalette.current
    var host by remember(currentConfig) { mutableStateOf(currentConfig.rabbitHost) }
    var port by remember(currentConfig) { mutableStateOf(currentConfig.rabbitPort.toString()) }
    var exchange by remember(currentConfig) { mutableStateOf(currentConfig.exchange) }
    var routingKey by remember(currentConfig) { mutableStateOf(currentConfig.publishRoutingKey) }
    var avlHost by remember(currentConfig) { mutableStateOf(currentConfig.avlHost) }
    var avlPort by remember(currentConfig) { mutableStateOf(currentConfig.avlPort.toString()) }
    var jsonMode by remember { mutableStateOf(false) }
    var jsonText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = palette.surface),
            border = BorderStroke(1.dp, palette.surfaceBorder),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = strings.serverSettings,
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${strings.serverSettingsSubtitle} • v${getAppVersionName()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }

                // Presets
                Text(
                    text = strings.presets,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.primaryAccent
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = host == preset.config.rabbitHost && port == preset.config.rabbitPort.toString(),
                            onClick = {
                                host = preset.config.rabbitHost
                                port = preset.config.rabbitPort.toString()
                                exchange = preset.config.exchange
                                routingKey = preset.config.publishRoutingKey
                                avlHost = preset.config.avlHost
                                avlPort = preset.config.avlPort.toString()
                            },
                            label = { Text(preset.name) }
                        )
                    }
                }

                if (!jsonMode) {
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text(strings.rabbitHost) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = port,
                            onValueChange = { port = it.filter(Char::isDigit) },
                            label = { Text(strings.rabbitPort) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = exchange,
                            onValueChange = { exchange = it },
                            label = { Text(strings.rabbitExchange) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = routingKey,
                        onValueChange = { routingKey = it },
                        label = { Text(strings.publishRoutingKey) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = avlHost,
                            onValueChange = { avlHost = it },
                            label = { Text(strings.avlHost) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = avlPort,
                            onValueChange = { avlPort = it.filter(Char::isDigit) },
                            label = { Text(strings.avlPort) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = jsonText,
                        onValueChange = { jsonText = it },
                        label = { Text("ServerConfig JSON") },
                        minLines = 6,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (onImportJson(jsonText)) {
                                    jsonMode = false
                                    onDismiss()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.importConfigJson)
                        }
                        OutlinedButton(
                            onClick = { jsonMode = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.cancel)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = {
                        jsonText = onExportJson()
                        jsonMode = !jsonMode
                    }) {
                        Text(if (jsonMode) "Form View" else "${strings.exportConfigJson} / ${strings.importConfigJson}")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onDismiss) {
                            Text(strings.cancel)
                        }
                        Button(onClick = {
                            onSave(
                                currentConfig.copy(
                                    rabbitHost = host.trim(),
                                    rabbitPort = port.toIntOrNull() ?: 5671,
                                    exchange = exchange.trim(),
                                    publishRoutingKey = routingKey.trim(),
                                    avlHost = avlHost.trim(),
                                    avlPort = avlPort.toIntOrNull() ?: 4123
                                )
                            )
                            onDismiss()
                        }) {
                            Text(strings.applyAndClose)
                        }
                    }
                }
            }
        }
    }
}
