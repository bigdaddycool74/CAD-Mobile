package com.emeres.mobilecad.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.i18n.CadDictionary
import com.emeres.mobilecad.i18n.CadStrings
import com.emeres.mobilecad.i18n.LocalCadDictionary
import com.emeres.mobilecad.model.ResponseIncident
import com.emeres.mobilecad.theme.CadPriorityBadge
import com.emeres.mobilecad.theme.CadStatePill
import com.emeres.mobilecad.theme.LocalCadPalette
import com.emeres.mobilecad.theme.formatDisplayAddress

/**
 * High-visibility Dispatch Assignment Banner pinned at the top of the app shell
 * (visible across Calls, Map, and Chat) whenever any assigned call is unacknowledged.
 */
@Composable
fun DispatchAlertBanner(
    strings: CadStrings,
    language: AppLanguage,
    unacknowledgedCalls: List<ResponseIncident>,
    elapsedUnacknowledgedSeconds: Int = 0,
    isOverdue: Boolean = false,
    onAcknowledge: (seq: String, setEnRoute: Boolean) -> Unit,
    onOpenIncident: (seq: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCadPalette.current
    val dict = LocalCadDictionary.current
    val incident = unacknowledgedCalls.firstOrNull()

    AnimatedVisibility(
        visible = incident != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        if (incident != null) {
            val priorityAccent = if (isOverdue) {
                palette.sosRed
            } else {
                when (incident.priority) {
                    1 -> palette.sosRed
                    2 -> palette.statusAmber
                    3 -> palette.primaryAccent
                    else -> palette.statusGray
                }
            }
            val safeElapsed = elapsedUnacknowledgedSeconds.coerceAtLeast(0)
            val mm = (safeElapsed / 60).toString().padStart(2, '0')
            val ss = (safeElapsed % 60).toString().padStart(2, '0')
            val elapsedTimerLabel = "$mm:$ss"
            val infiniteTransition = rememberInfiniteTransition(label = "dispatchPulse")
            val pulseAlpha by infiniteTransition.animateFloat(
                initialValue = 0.55f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 700),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dispatchPulseAlpha"
            )

            val containerBg = if (palette.isNightMode) {
                when (incident.priority) {
                    1 -> Color(0xFF2B1116)
                    2 -> Color(0xFF291D0B)
                    else -> Color(0xFF101C33)
                }
            } else {
                when (incident.priority) {
                    1 -> Color(0xFFFEF2F2)
                    2 -> Color(0xFFFFFBEB)
                    else -> Color(0xFFEFF6FF)
                }
            }

            val localizedType = CadDictionary.localizeIncidentType(incident.responseType, language)
            val bannerTitle = if (incident.isStacked) {
                dict.get("DISPATCH_BANNER_STACKED_TITLE")
            } else {
                dict.get("DISPATCH_BANNER_TITLE")
            }
            val extraCount = (unacknowledgedCalls.size - 1).coerceAtLeast(0)

            Surface(
                color = containerBg,
                border = BorderStroke(1.5.dp, priorityAccent),
                shadowElevation = 6.dp,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .clickable { onOpenIncident(incident.sequenceNumber) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Header row: pulsing bell + title + STACKED badge + extra count
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = bannerTitle,
                                tint = priorityAccent,
                                modifier = Modifier
                                    .size(18.dp)
                                    .alpha(pulseAlpha)
                            )
                            Text(
                                text = bannerTitle,
                                color = priorityAccent,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                letterSpacing = 0.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (incident.isStacked) {
                                CadStatePill(label = strings.stackedTag, accent = palette.statusAmber)
                            }
                            Surface(
                                color = priorityAccent.copy(alpha = if (isOverdue) 0.24f else 0.14f),
                                border = BorderStroke(1.dp, priorityAccent.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = priorityAccent,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = elapsedTimerLabel,
                                        color = priorityAccent,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            if (extraCount > 0) {
                                Surface(
                                    color = priorityAccent.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = dict.get("DISPATCH_BANNER_MORE_FMT", extraCount),
                                        color = priorityAccent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (isOverdue) {
                        Surface(
                            color = palette.sosRed,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .alpha(pulseAlpha)
                                )
                                Text(
                                    text = dict.get("DISPATCH_BANNER_OVERDUE_BADGE"),
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.4.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Incident identity: [P#] #YYMMDD-XXXX • Call Nature
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CadPriorityBadge(priority = incident.priority)
                        Text(
                            text = "#${incident.sequenceNumber}",
                            color = palette.textSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = localizedType,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Address line
                    Text(
                        text = formatDisplayAddress(incident.address) +
                            if (incident.crossStreet.isNotBlank()) " • ${formatDisplayAddress(incident.crossStreet)}" else "",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(2.dp))

                    // Action buttons: Acknowledge (and Acknowledge & En Route when not stacked)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!incident.isStacked) {
                            OutlinedButton(
                                onClick = { onAcknowledge(incident.sequenceNumber, false) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.2.dp, priorityAccent),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 42.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = priorityAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = strings.acknowledge,
                                    color = priorityAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = { onAcknowledge(incident.sequenceNumber, true) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = priorityAccent,
                                    contentColor = if (incident.priority == 2) Color(0xFF1A1A1A) else Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1.35f)
                                    .defaultMinSize(minHeight = 42.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DirectionsCar,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = strings.acknowledgeAndEnRoute,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Button(
                                onClick = { onAcknowledge(incident.sequenceNumber, false) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = priorityAccent,
                                    contentColor = if (incident.priority == 2) Color(0xFF1A1A1A) else Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 42.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.acknowledge,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
