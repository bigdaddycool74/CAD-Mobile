package com.emeres.mobilecad.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.model.CachedBiometricSession
import com.emeres.mobilecad.model.PlatformLine
import com.emeres.mobilecad.model.ServerConfig
import com.emeres.mobilecad.model.ServerPreset
import com.emeres.mobilecad.platform.getAppVersionName
import com.emeres.mobilecad.theme.LocalCadPalette
import mobilecad_kmp.composeapp.generated.resources.Res
import mobilecad_kmp.composeapp.generated.resources.cirrus_logo_duo_color
import mobilecad_kmp.composeapp.generated.resources.emeres_logo
import mobilecad_kmp.composeapp.generated.resources.emeres_logo_dark
import mobilecad_kmp.composeapp.generated.resources.logo_strata
import mobilecad_kmp.composeapp.generated.resources.logo_strata_dark
import org.jetbrains.compose.resources.painterResource

@Composable
fun LoginScreen(
    strings: CadStrings,
    language: AppLanguage,
    nightMode: Boolean,
    serverConfig: ServerConfig,
    cachedSession: CachedBiometricSession?,
    biometricAvailable: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleNightMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenServerConfig: () -> Unit,
    onFaceIdLogin: () -> Unit,
    onLogin: (username: String, password: String, role: String, resourceId: String, vehicleId: String) -> Unit
) {
    val palette = LocalCadPalette.current
    var username by remember(cachedSession) { mutableStateOf(cachedSession?.username ?: "mobile1") }
    var password by remember(cachedSession) { mutableStateOf(cachedSession?.password ?: "18") }
    var role by remember(cachedSession) { mutableStateOf(cachedSession?.role ?: "Mobile CCS") }
    var resourceId by remember(cachedSession) { mutableStateOf(cachedSession?.resourceId ?: "AMB1") }
    var vehicleId by remember(cachedSession) { mutableStateOf(cachedSession?.vehicleId ?: "VEH-401") }
    var passwordVisible by remember { mutableStateOf(false) }
    var assignmentExpanded by remember { mutableStateOf(false) }
    var forcePasswordMode by remember(cachedSession) { mutableStateOf(false) }

    val canUseFaceId = cachedSession != null &&
        biometricAvailable &&
        !forcePasswordMode &&
        username.trim().equals(cachedSession.username, ignoreCase = true) &&
        resourceId.trim().equals(cachedSession.resourceId, ignoreCase = true)

    val bgColor = if (nightMode) Color(0xFF0B0F19) else palette.background
    val cardBg = if (nightMode) Color(0xFF131B2E) else palette.surface
    val cardBorder = if (nightMode) Color(0xFF1E2B45) else palette.surfaceBorder
    val inputBg = if (nightMode) Color(0xFF0B111E) else palette.surfaceElevated
    val inputBorder = if (nightMode) Color(0xFF1E293B) else palette.surfaceBorder
    val utilBg = if (nightMode) Color(0xFF131B2E).copy(alpha = 0.92f) else palette.surfaceElevated
    val ctaCyan = Color(0xFF0EA5E9)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top-right compact dark-glass utility controls only
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // FR / EN pill
                    Surface(
                        color = utilBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToggleLanguage() }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (language == AppLanguage.EN) "FR" else "EN",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // Combined Day / Night segmented toggle pill
                    Surface(
                        color = utilBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToggleNightMode() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (!nightMode) Color.White.copy(alpha = 0.16f) else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LightMode,
                                    contentDescription = "Day Mode",
                                    tint = if (!nightMode) palette.primaryAccent else Color(0xFF94A3B8),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (nightMode) Color.White.copy(alpha = 0.14f) else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DarkMode,
                                    contentDescription = "Night Mode",
                                    tint = if (nightMode) Color.White else Color(0xFF64748B),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    // Settings gear button
                    Surface(
                        color = utilBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenSettings() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = strings.settings,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Dynamic Product Hero Lockup (Strata default / Cirrus via Server Configuration)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp),
                contentAlignment = Alignment.Center
            ) {
                if (nightMode) {
                    Box(
                        modifier = Modifier
                            .width(260.dp)
                            .height(68.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF0EA5E9).copy(alpha = 0.24f),
                                        Color(0xFF2563EB).copy(alpha = 0.08f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }
                val heroDrawable = when (serverConfig.platformLine) {
                    PlatformLine.STRATA -> if (nightMode) Res.drawable.logo_strata_dark else Res.drawable.logo_strata
                    PlatformLine.CIRRUS -> Res.drawable.cirrus_logo_duo_color
                }
                Image(
                    painter = painterResource(heroDrawable),
                    contentDescription = serverConfig.platformLine.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(42.dp)
                        .widthIn(max = 240.dp)
                )
            }
            Text(
                text = "Mobile CAD • Emergency Response Client",
                color = if (nightMode) Color(0xFF94A3B8) else palette.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(16.dp))

            // Borderless Dark-Glass Sign-In Card
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    // Single-row horizontal Quick Demo Profiles strip
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Quick Demo Profiles",
                            color = if (nightMode) Color(0xFF94A3B8) else palette.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            DemoProfilePill(
                                label = "AMB1 [mobile1]",
                                selected = resourceId.equals("AMB1", ignoreCase = true),
                                nightMode = nightMode,
                                onClick = {
                                    username = "mobile1"; password = "18"; role = "Mobile CCS"; resourceId = "AMB1"; vehicleId = "VEH-401"
                                    forcePasswordMode = cachedSession == null || !cachedSession.resourceId.equals("AMB1", ignoreCase = true)
                                }
                            )
                            DemoProfilePill(
                                label = "AMB7 [agent11]",
                                selected = resourceId.equals("AMB7", ignoreCase = true),
                                nightMode = nightMode,
                                onClick = {
                                    username = "agent11"; password = "1"; role = "Mobile CCS"; resourceId = "AMB7"; vehicleId = "VEH-407"
                                    forcePasswordMode = cachedSession == null || !cachedSession.resourceId.equals("AMB7", ignoreCase = true)
                                }
                            )
                            DemoProfilePill(
                                label = "CHEF1 [jeanchef]",
                                selected = resourceId.equals("CHEF1", ignoreCase = true),
                                nightMode = nightMode,
                                onClick = {
                                    username = "jeanchef"; password = "1"; role = "Chef au operation"; resourceId = "CHEF1"; vehicleId = "CMD-21"
                                    forcePasswordMode = cachedSession == null || !cachedSession.resourceId.equals("CHEF1", ignoreCase = true)
                                }
                            )
                        }
                    }

                    // Username
                    CompactLoginField(
                        label = strings.username,
                        value = username,
                        onValueChange = {
                            username = it
                            if (cachedSession != null && !it.trim().equals(cachedSession.username, ignoreCase = true)) {
                                forcePasswordMode = true
                            }
                        },
                        leadingIcon = Icons.Default.Person,
                        bgColor = inputBg,
                        borderColor = inputBorder
                    )

                    // Password with eye show/hide toggle
                    CompactLoginField(
                        label = strings.password,
                        value = password,
                        onValueChange = { password = it },
                        leadingIcon = Icons.Default.Lock,
                        bgColor = inputBg,
                        borderColor = inputBorder,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingContent = {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { passwordVisible = !passwordVisible },
                                contentAlignment = Alignment.Center
                            ) {
                                PasswordEyeIcon(
                                    visible = passwordVisible,
                                    tint = if (nightMode) Color(0xFF94A3B8) else palette.textSecondary
                                )
                            }
                        }
                    )

                    // Resource ID
                    CompactLoginField(
                        label = strings.resourceId,
                        value = resourceId,
                        onValueChange = {
                            resourceId = it
                            if (cachedSession != null && !it.trim().equals(cachedSession.resourceId, ignoreCase = true)) {
                                forcePasswordMode = true
                            }
                        },
                        leadingIcon = Icons.Rounded.Badge,
                        bgColor = inputBg,
                        borderColor = inputBorder
                    )

                    // Collapsible Unit & Role Assignment accordion
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { assignmentExpanded = !assignmentExpanded }
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "Unit & Role Assignment",
                                color = if (nightMode) Color(0xFF94A3B8) else palette.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (assignmentExpanded) "▴" else "▾",
                                color = if (nightMode) Color(0xFF94A3B8) else palette.textSecondary,
                                fontSize = 12.sp
                            )
                        }

                        AnimatedVisibility(visible = assignmentExpanded) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompactLoginField(
                                    label = "${strings.vehicleId} (Optional)",
                                    value = vehicleId,
                                    onValueChange = { vehicleId = it },
                                    leadingIcon = null,
                                    bgColor = inputBg,
                                    borderColor = inputBorder,
                                    modifier = Modifier.weight(1f)
                                )
                                CompactLoginField(
                                    label = strings.role,
                                    value = role,
                                    onValueChange = { role = it },
                                    leadingIcon = null,
                                    bgColor = inputBg,
                                    borderColor = inputBorder,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Smart Adaptive Primary Cyan CTA
                    Button(
                        onClick = {
                            if (canUseFaceId) {
                                onFaceIdLogin()
                            } else {
                                onLogin(username, password, role, resourceId, vehicleId)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ctaCyan,
                            contentColor = Color(0xFF041322)
                        )
                    ) {
                        if (canUseFaceId) {
                            FaceIdVectorIcon(
                                tint = Color(0xFF041322),
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Sign In with Face ID",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = strings.logIn,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Secondary Switch / Password link when Face ID mode is active
                    if (canUseFaceId) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Use Password / Switch Profile",
                                color = if (nightMode) Color(0xFF94A3B8) else palette.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { forcePasswordMode = true }
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Centered Server Configuration link
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Server Configuration",
                            color = if (nightMode) Color(0xFF94A3B8) else palette.primaryAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onOpenServerConfig() }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Compact Emeres Footer Attribution
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Powered by",
                    color = if (nightMode) Color(0xFF64748B) else palette.textSecondary,
                    fontSize = 11.sp
                )
                Spacer(Modifier.width(6.dp))
                Image(
                    painter = painterResource(if (nightMode) Res.drawable.emeres_logo_dark else Res.drawable.emeres_logo),
                    contentDescription = "Emeres",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(13.dp)
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = "v${getAppVersionName()} • Simulator Mode",
                color = if (nightMode) Color(0xFF475569) else palette.textSecondary.copy(alpha = 0.75f),
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun DemoProfilePill(
    label: String,
    selected: Boolean,
    nightMode: Boolean,
    onClick: () -> Unit
) {
    val bg = when {
        selected && nightMode -> Color(0xFF1E3A5F).copy(alpha = 0.85f)
        selected -> Color(0xFF0EA5E9).copy(alpha = 0.16f)
        nightMode -> Color(0xFF0E1627)
        else -> Color(0xFFF1F5F9)
    }
    val border = when {
        selected -> Color(0xFF38BDF8)
        nightMode -> Color(0xFF23324D)
        else -> Color(0xFFCBD5E1)
    }
    val textColor = when {
        selected && nightMode -> Color.White
        selected -> Color(0xFF0369A1)
        nightMode -> Color(0xFF94A3B8)
        else -> Color(0xFF475569)
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun CompactLoginField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    leadingIcon: ImageVector?,
    bgColor: Color,
    borderColor: Color,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalCadPalette.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            color = palette.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Surface(
            color = bgColor,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = palette.textSecondary.copy(alpha = 0.8f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(9.dp))
                }
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        visualTransformation = visualTransformation,
                        textStyle = TextStyle(
                            color = palette.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(Color(0xFF38BDF8)),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (trailingContent != null) {
                    Spacer(Modifier.width(6.dp))
                    trailingContent()
                }
            }
        }
    }
}

@Composable
private fun FaceIdVectorIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.10f, cap = StrokeCap.Round)
        val cLen = w * 0.24f
        // Four corner brackets
        drawLine(tint, Offset(0f, cLen), Offset(0f, 0f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(tint, Offset(0f, 0f), Offset(cLen, 0f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(tint, Offset(w - cLen, 0f), Offset(w, 0f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(tint, Offset(w, 0f), Offset(w, cLen), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(tint, Offset(0f, h - cLen), Offset(0f, h), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(tint, Offset(0f, h), Offset(cLen, h), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(tint, Offset(w - cLen, h), Offset(w, h), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(tint, Offset(w, h - cLen), Offset(w, h), strokeWidth = stroke.width, cap = StrokeCap.Round)
        // Eyes
        drawLine(tint, Offset(w * 0.34f, h * 0.32f), Offset(w * 0.34f, h * 0.44f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.66f, h * 0.32f), Offset(w * 0.66f, h * 0.44f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        // Nose
        drawLine(tint, Offset(w * 0.50f, h * 0.34f), Offset(w * 0.50f, h * 0.56f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        // Smile arc
        drawArc(
            color = tint,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.30f, h * 0.46f),
            size = Size(w * 0.40f, h * 0.28f),
            style = stroke
        )
    }
}

@Composable
private fun PasswordEyeIcon(
    visible: Boolean,
    tint: Color
) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        drawOval(
            color = tint,
            topLeft = Offset(w * 0.08f, h * 0.26f),
            size = Size(w * 0.84f, h * 0.48f),
            style = stroke
        )
        drawCircle(
            color = tint,
            radius = w * 0.14f,
            center = Offset(w * 0.5f, h * 0.5f),
            style = stroke
        )
        if (!visible) {
            drawLine(
                color = tint,
                start = Offset(w * 0.18f, h * 0.82f),
                end = Offset(w * 0.82f, h * 0.18f),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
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
    var platformLine by remember(currentConfig) { mutableStateOf(currentConfig.platformLine) }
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

                // Hidden Platform Line segmented selector (Strata default | Cirrus)
                Text(
                    text = "Platform Line",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.primaryAccent
                )
                Surface(
                    color = palette.surfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PlatformLine.entries.forEach { line ->
                            val selected = platformLine == line
                            Surface(
                                color = if (selected) palette.primaryAccent else Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        platformLine = line
                                        if (line == PlatformLine.CIRRUS) {
                                            host = "cirrus-cad.emeres.cloud"
                                            port = "5671"
                                            exchange = "CIRRUS-CAD"
                                            routingKey = "DN-CIRRUS1"
                                            avlHost = "avl.emeres.cloud"
                                            avlPort = "4123"
                                        } else {
                                            val defaultStrata = presets.firstOrNull()?.config ?: ServerConfig()
                                            host = defaultStrata.rabbitHost
                                            port = defaultStrata.rabbitPort.toString()
                                            exchange = defaultStrata.exchange
                                            routingKey = defaultStrata.publishRoutingKey
                                            avlHost = defaultStrata.avlHost
                                            avlPort = defaultStrata.avlPort.toString()
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = line.displayName,
                                        color = if (selected) Color.White else palette.textSecondary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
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
                                    platformLine = platformLine,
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
