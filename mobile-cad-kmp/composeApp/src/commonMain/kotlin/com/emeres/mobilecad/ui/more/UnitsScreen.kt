package com.emeres.mobilecad.ui.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emeres.mobilecad.i18n.AppLanguage
import com.emeres.mobilecad.i18n.CadDictionary
import com.emeres.mobilecad.i18n.LocalCadDictionary
import com.emeres.mobilecad.model.UnitResource
import com.emeres.mobilecad.theme.LocalCadPalette

@Composable
fun UnitsScreen(
    language: AppLanguage,
    ownUnitId: String,
    units: List<UnitResource>,
    onMessageUnit: (UnitResource) -> Unit,
    onRouteToUnit: (UnitResource) -> Unit,
    onLocateUnitOnMap: (UnitResource) -> Unit
) {
    val palette = LocalCadPalette.current
    val dict = LocalCadDictionary.current
    val isFrench = language == AppLanguage.FR

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(units, key = { it.unitId }) { u ->
            val isOwnUnit = u.unitId.equals(ownUnitId, ignoreCase = true)
            val localizedAgency = CadDictionary.localizeAgencyLabel(u.agency, language)

            Card(
                colors = CardDefaults.cardColors(containerColor = palette.surface),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isOwnUnit) palette.primaryAccent.copy(alpha = 0.55f) else palette.surfaceBorder
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = u.unitId,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isOwnUnit) {
                                Surface(
                                    color = palette.surfaceElevated,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = dict.get("LBL_OWN_UNIT"),
                                        color = palette.primaryAccent,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            color = palette.primaryAccent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = u.status.label(isFrench),
                                color = palette.primaryAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "$localizedAgency • ${u.dispatchGroup} • ${u.station}",
                        color = palette.textSecondary,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "${dict.get("LBL_AGENTS")}: ${u.agents.joinToString(", ")}",
                        color = palette.textPrimary,
                        fontSize = 13.sp
                    )
                    if (u.activeIncident != null) {
                        Text(
                            text = "${dict.get("LBL_ACTIVE_CALL")}: ${u.activeIncident}",
                            color = palette.assignOrange,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }

                    Spacer(Modifier.height(2.dp))
                    HorizontalDivider(color = palette.surfaceBorder)
                    Spacer(Modifier.height(2.dp))

                    if (!isOwnUnit) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onMessageUnit(u) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, palette.surfaceBorder),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                                    contentDescription = null,
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = dict.get("BTN_MESSAGE_UNIT"),
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = { onRouteToUnit(u) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primaryAccent,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Directions,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = dict.get("BTN_ROUTE_TO_UNIT"),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { onLocateUnitOnMap(u) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.surfaceBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (isOwnUnit) Icons.Rounded.MyLocation else Icons.Rounded.Place,
                            contentDescription = null,
                            tint = palette.primaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = dict.get("BTN_LOCATE_ON_MAP"),
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
