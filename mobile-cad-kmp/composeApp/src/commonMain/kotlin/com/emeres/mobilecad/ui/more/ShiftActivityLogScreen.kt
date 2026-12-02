package com.emeres.mobilecad.ui.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.model.ShiftLogEntry
import com.emeres.mobilecad.model.ShiftLogKind
import com.emeres.mobilecad.theme.LocalCadPalette

@Composable
fun ShiftActivityLogScreen(
    language: AppLanguage = AppLanguage.EN,
    unitId: String,
    callsHandled: Int,
    distanceKm: Double,
    elapsedTickerSeconds: Int,
    entries: List<ShiftLogEntry>,
    onBackToMore: () -> Unit,
    onBuildCopySummary: () -> String,
    onShowToast: (String) -> Unit
) {
    val palette = LocalCadPalette.current
    val isFrench = language == AppLanguage.FR
    val clipboardManager = LocalClipboardManager.current

    val activeTotalMinutes = (11 * 60 + 12) + (elapsedTickerSeconds / 60)
    val activeHours = activeTotalMinutes / 60
    val activeMins = activeTotalMinutes % 60
    val distLabel = "${((distanceKm * 10.0).toInt() / 10.0)} km"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sub-header row: < More | Shift Activity Log | Copy Summary
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onBackToMore() }
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to More",
                        tint = palette.primaryAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isFrench) "Plus" else "More",
                        color = palette.primaryAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isFrench) "Journal de quart" else "Shift Activity Log",
                    color = palette.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                color = palette.surfaceElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.surfaceBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        clipboardManager.setText(AnnotatedString(onBuildCopySummary()))
                        onShowToast(if (isFrench) "Résumé copié dans le presse-papiers" else "Shift summary copied to clipboard")
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Assignment,
                        contentDescription = if (isFrench) "Copier le résumé" else "Copy Summary",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isFrench) "Copier" else "Copy Summary",
                        color = palette.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Tour Summary Card
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.surfaceBorder),
            shadowElevation = if (palette.isNightMode) 0.dp else 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isFrench) "Quart de jour (07:00–19:00) • $unitId" else "Day Tour (07:00–19:00) • $unitId",
                    color = palette.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                HorizontalDivider(color = palette.surfaceBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ShiftStatColumn(
                        value = "$callsHandled",
                        label = if (isFrench) "Appels traités" else "Calls Handled",
                        modifier = Modifier.weight(1f)
                    )
                    ShiftStatColumn(
                        value = distLabel,
                        label = if (isFrench) "Distance" else "Distance Driven",
                        modifier = Modifier.weight(1f)
                    )
                    ShiftStatColumn(
                        value = "${activeHours}h ${activeMins}m",
                        label = if (isFrench) "Temps actif" else "Active Time",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Chronological Shift Timeline
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            itemsIndexed(entries, key = { _, item -> item.id }) { index, entry ->
                val isLast = index == entries.lastIndex
                val dotColor = when (entry.kind) {
                    ShiftLogKind.LOGIN -> palette.statusGreen
                    ShiftLogKind.DISPATCH -> if (index == entries.lastIndex) palette.primaryAccent else palette.statusAmber
                    ShiftLogKind.STATUS -> palette.primaryAccent
                    ShiftLogKind.NOTE -> palette.secondaryAccent
                    ShiftLogKind.CLEAR -> palette.statusGray
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    // Left timeline rail + dot
                    Column(
                        modifier = Modifier.width(28.dp).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(dotColor.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                        if (!isLast) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .weight(1f)
                                    .background(palette.surfaceBorder)
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    // Event content
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = entry.timestamp,
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium
                            )
                            if (entry.queuedOffline) {
                                Surface(
                                    color = Color(0xFF451A03),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.7f))
                                ) {
                                    Text(
                                        text = if (isFrench) "EN ATTENTE" else "QUEUED",
                                        color = Color(0xFFFDE68A),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = entry.title,
                            color = palette.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (entry.subtitle.isNotBlank()) {
                            Text(
                                text = entry.subtitle,
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShiftStatColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalCadPalette.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = value,
            color = palette.textPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = label,
            color = palette.textSecondary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
