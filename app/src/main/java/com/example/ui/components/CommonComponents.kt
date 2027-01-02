package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.SatelliteAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AreaMath
import com.example.domain.AreaUnit
import com.example.domain.MapLayer
import com.example.domain.MeasurementGroup
import com.example.domain.Point2D
import com.example.domain.SavedMeasurement
import com.example.ui.theme.MonoFontFamily

@Composable
fun HeroReadoutCard(
    areaSqMeters: Double,
    perimeterMeters: Double,
    selectedUnit: AreaUnit,
    onUnitSelected: (AreaUnit) -> Unit,
    isClosedPolygon: Boolean,
    primaryLabel: String,
    pointsBadge: String? = null,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f

    val gradientBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                colorScheme.primaryContainer,
                lerp(colorScheme.primaryContainer, colorScheme.surface, 0.35f),
            ),
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                colorScheme.primary,
                lerp(colorScheme.primary, Color.Black, 0.24f),
            ),
        )
    }
    val heroContentColor = if (isDark) colorScheme.onPrimaryContainer else colorScheme.onPrimary
    val heroUnitColor = if (isDark) colorScheme.primary else colorScheme.onPrimary.copy(alpha = 0.88f)
    val chipSelectedBg = if (isDark) colorScheme.onPrimaryContainer else colorScheme.onPrimary
    val chipSelectedText = if (isDark) colorScheme.primaryContainer else colorScheme.primary

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        tonalElevation = 4.dp,
        shadowElevation = 2.dp,
    ) {
        Box(
            modifier = Modifier
                .background(gradientBrush)
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = primaryLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = heroContentColor.copy(alpha = 0.78f),
                    )
                    if (pointsBadge != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = heroContentColor.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = pointsBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = heroContentColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = if (isClosedPolygon) {
                        AreaMath.formatAreaValueOnly(areaSqMeters, selectedUnit) to selectedUnit.symbol
                    } else {
                        AreaMath.formatLength(perimeterMeters).let {
                            val parts = it.split(" ")
                            parts.first() to parts.getOrElse(1) { "m" }
                        }
                    },
                    label = "hero_value_anim",
                ) { (numberText, unitText) ->
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = numberText,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = heroContentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = unitText,
                            style = MaterialTheme.typography.headlineSmall,
                            color = heroUnitColor,
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Straighten,
                        contentDescription = null,
                        tint = heroContentColor.copy(alpha = 0.8f),
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (isClosedPolygon) {
                            "${stringResource(R.string.plan_perimeter)}: ${AreaMath.formatLength(perimeterMeters)}"
                        } else {
                            "${stringResource(R.string.plan_total_length)}: ${AreaMath.formatLength(perimeterMeters)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = heroContentColor.copy(alpha = 0.9f),
                    )
                }

                if (isClosedPolygon) {
                    val quickUnits = remember {
                        listOf(
                            AreaUnit.SQ_METER,
                            AreaUnit.SOT,
                            AreaUnit.HECTARE,
                            AreaUnit.SQ_KILOMETER,
                            AreaUnit.ACRE,
                            AreaUnit.SQ_FOOT,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        quickUnits.forEach { unit ->
                            val selected = unit == selectedUnit
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onUnitSelected(unit) }
                                    .testTag("unit_chip_${unit.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    chipSelectedBg
                                } else {
                                    heroContentColor.copy(alpha = 0.13f)
                                },
                                border = if (selected) {
                                    null
                                } else {
                                    BorderStroke(1.dp, heroContentColor.copy(alpha = 0.22f))
                                },
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = unit.symbol,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) {
                                            chipSelectedText
                                        } else {
                                            heroContentColor.copy(alpha = 0.78f)
                                        },
                                    )
                                    Text(
                                        text = AreaMath.formatAreaValueOnly(areaSqMeters, unit),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) {
                                            chipSelectedText
                                        } else {
                                            heroContentColor
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UnitSelectorRow(
    selectedUnit: AreaUnit,
    onUnitSelected: (AreaUnit) -> Unit,
    units: List<AreaUnit> = AreaUnit.entries,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        units.forEach { unit ->
            FilterChip(
                selected = unit == selectedUnit,
                onClick = { onUnitSelected(unit) },
                label = {
                    Text(
                        text = unit.symbol,
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier.testTag("selector_unit_${unit.name.lowercase()}"),
            )
        }
    }
}

@Composable
fun MiniPolygonPreview(
    points: List<Point2D>,
    isClosed: Boolean,
    modifier: Modifier = Modifier,
    strokeColor: Color = MaterialTheme.colorScheme.primary,
    fillColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
    vertexColor: Color = MaterialTheme.colorScheme.tertiary,
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(surfaceColor),
    ) {
        val pad = 10.dp.toPx()
        val drawW = (size.width - pad * 2).coerceAtLeast(1f)
        val drawH = (size.height - pad * 2).coerceAtLeast(1f)

        if (points.size < 2) {
            // Draw minimal crosshair placeholder
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(color = strokeColor.copy(alpha = 0.4f), radius = 5.dp.toPx(), center = c)
            return@Canvas
        }

        val minX = points.minOf { it.x }
        val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }
        val maxY = points.maxOf { it.y }
        val spanX = (maxX - minX).coerceAtLeast(1e-6)
        val spanY = (maxY - minY).coerceAtLeast(1e-6)
        val scale = minOf(drawW / spanX, drawH / spanY)

        val offsetX = (size.width - (spanX * scale).toFloat()) / 2f
        val offsetY = (size.height - (spanY * scale).toFloat()) / 2f

        val mapped = points.map { p ->
            Offset(
                x = offsetX + ((p.x - minX) * scale).toFloat(),
                y = offsetY + ((maxY - p.y) * scale).toFloat(),
            )
        }

        val path = Path().apply {
            moveTo(mapped.first().x, mapped.first().y)
            for (i in 1 until mapped.size) {
                lineTo(mapped[i].x, mapped[i].y)
            }
            if (isClosed && mapped.size >= 3) close()
        }

        if (isClosed && mapped.size >= 3) {
            drawPath(path = path, color = fillColor)
        }
        drawPath(
            path = path,
            color = strokeColor,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
        if (mapped.size <= 12) {
            mapped.forEach { pt ->
                drawCircle(color = vertexColor, radius = 3.dp.toPx(), center = pt)
                drawCircle(color = Color.White, radius = 1.4.dp.toPx(), center = pt)
            }
        }
    }
}

@Composable
fun SaveMeasurementDialog(
    dialogTitle: String,
    initialName: String = "",
    initialNote: String = "",
    summaryText: String,
    groups: List<MeasurementGroup> = emptyList(),
    initialGroupId: Long? = null,
    onCreateGroup: ((name: String, colorIndex: Int) -> Unit)? = null,
    onConfirmWithGroup: ((name: String, note: String, groupId: Long?) -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, note: String) -> Unit = { _, _ -> },
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var note by remember(initialNote) { mutableStateOf(initialNote) }
    var selectedGroupId by remember(initialGroupId) { mutableStateOf(initialGroupId) }
    var showNameError by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (showNameError && it.isNotBlank()) showNameError = false
                    },
                    label = { Text(stringResource(R.string.dialog_name_label)) },
                    placeholder = { Text(stringResource(R.string.dialog_name_placeholder)) },
                    singleLine = true,
                    isError = showNameError,
                    supportingText = if (showNameError) {
                        { Text(stringResource(R.string.dialog_name_required)) }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_dialog_name_input"),
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.dialog_note_label)) },
                    placeholder = { Text(stringResource(R.string.dialog_note_placeholder)) },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_dialog_note_input"),
                )

                if (onConfirmWithGroup != null || onCreateGroup != null || groups.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.groups_select_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        GroupPickerRow(
                            groups = groups,
                            selectedGroupId = selectedGroupId,
                            onSelectGroup = { selectedGroupId = it },
                            onRequestCreateGroup = if (onCreateGroup != null) {
                                { showCreateGroupDialog = true }
                            } else {
                                null
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        showNameError = true
                    } else {
                        if (onConfirmWithGroup != null) {
                            onConfirmWithGroup(name.trim(), note.trim(), selectedGroupId)
                        } else {
                            onConfirm(name.trim(), note.trim())
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.testTag("save_dialog_confirm_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("save_dialog_cancel_button"),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )

    if (showCreateGroupDialog && onCreateGroup != null) {
        CreateOrEditGroupDialog(
            onDismiss = { showCreateGroupDialog = false },
            onConfirm = { groupName, colorIndex ->
                onCreateGroup(groupName, colorIndex)
                showCreateGroupDialog = false
            },
        )
    }
}

@Composable
fun StatusDotPill(
    text: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

fun shareMeasurementText(context: Context, title: String, body: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    val chooser = Intent.createChooser(sendIntent, title)
    context.startActivity(chooser)
}

fun buildShareReport(
    name: String,
    methodLabel: String,
    areaSqMeters: Double,
    perimeterMeters: Double,
    isClosed: Boolean,
    sideLengthsMeters: List<Double> = emptyList(),
    note: String = "",
    gpsCoords: List<Pair<Double, Double>> = emptyList(),
): String = buildString {
    appendLine("Sahə Ölçən — $name")
    appendLine("Üsul: $methodLabel")
    appendLine("----------------------")
    if (isClosed) {
        appendLine("Sahə (m²): ${AreaMath.formatArea(areaSqMeters, AreaUnit.SQ_METER)}")
        appendLine("Sahə (sot): ${AreaMath.formatArea(areaSqMeters, AreaUnit.SOT)}")
        appendLine("Sahə (ha): ${AreaMath.formatArea(areaSqMeters, AreaUnit.HECTARE)}")
        appendLine("Sahə (km²): ${AreaMath.formatArea(areaSqMeters, AreaUnit.SQ_KILOMETER)}")
        appendLine("Perimetr: ${AreaMath.formatLength(perimeterMeters)}")
    } else {
        appendLine("Ümumi uzunluq: ${AreaMath.formatLength(perimeterMeters)}")
    }
    if (sideLengthsMeters.isNotEmpty()) {
        appendLine("----------------------")
        appendLine("Tərəflər:")
        sideLengthsMeters.forEachIndexed { idx, len ->
            appendLine("  ${idx + 1}: ${AreaMath.formatLength(len)}")
        }
    }
    if (gpsCoords.isNotEmpty()) {
        appendLine("----------------------")
        appendLine("GPS Koordinatları:")
        gpsCoords.forEachIndexed { idx, (lat, lon) ->
            appendLine("  ${idx + 1}: ${AreaMath.formatCoordinate(lat)}, ${AreaMath.formatCoordinate(lon)}")
        }
    }
    if (note.isNotBlank()) {
        appendLine("----------------------")
        appendLine("Qeyd: $note")
    }
}

fun buildShareReport(measurement: SavedMeasurement): String = buildShareReport(
    name = measurement.name,
    methodLabel = measurement.shapeType?.labelAz ?: measurement.method.labelAz,
    areaSqMeters = measurement.areaSqMeters,
    perimeterMeters = measurement.perimeterMeters,
    isClosed = measurement.isClosedPolygon,
    sideLengthsMeters = measurement.sideLengthsMeters,
    note = measurement.note,
    gpsCoords = measurement.gpsPoints.map { it.latitude to it.longitude },
)

@Composable
fun MapLayerToggleSwitch(
    selectedLayer: MapLayer,
    onLayerChange: (MapLayer) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSatellite = selectedLayer == MapLayer.SATELLITE
    val switchDesc = stringResource(R.string.map_layer_switch_desc)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 3.dp,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onLayerChange(MapLayer.STREET) }
                    .padding(horizontal = 6.dp, vertical = 10.dp)
                    .testTag("map_layer_street"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Map,
                    contentDescription = null,
                    tint = if (!isSatellite) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.map_layer_street),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (!isSatellite) FontWeight.Bold else FontWeight.Medium,
                    color = if (!isSatellite) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            Switch(
                checked = isSatellite,
                onCheckedChange = { checked ->
                    onLayerChange(if (checked) MapLayer.SATELLITE else MapLayer.STREET)
                },
                thumbContent = {
                    Icon(
                        imageVector = if (isSatellite) {
                            Icons.Outlined.SatelliteAlt
                        } else {
                            Icons.Outlined.Map
                        },
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    checkedIconColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    uncheckedTrackColor = MaterialTheme.colorScheme.secondaryContainer,
                    uncheckedIconColor = MaterialTheme.colorScheme.secondaryContainer,
                    uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier
                    .semantics { contentDescription = switchDesc }
                    .testTag("map_layer_toggle_switch"),
            )

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onLayerChange(MapLayer.SATELLITE) }
                    .padding(horizontal = 6.dp, vertical = 10.dp)
                    .testTag("map_layer_satellite"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.SatelliteAlt,
                    contentDescription = null,
                    tint = if (isSatellite) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.map_layer_satellite),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSatellite) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSatellite) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
fun LocationPermissionDialog(
    isPermanentlyDenied: Boolean,
    onAllowClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.MyLocation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp),
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.location_dialog_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Text(
                text = if (isPermanentlyDenied) {
                    stringResource(R.string.location_dialog_disabled_desc)
                } else {
                    stringResource(R.string.location_dialog_desc)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        },
        confirmButton = {
            if (isPermanentlyDenied) {
                Button(
                    onClick = onOpenSettingsClick,
                    modifier = Modifier.testTag("location_dialog_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.gps_open_settings))
                }
            } else {
                Button(
                    onClick = onAllowClick,
                    modifier = Modifier.testTag("location_dialog_allow_button"),
                ) {
                    Text(stringResource(R.string.gps_request_permission))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("location_dialog_later_button"),
            ) {
                Text(stringResource(R.string.location_dialog_later))
            }
        },
    )
}

fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

fun openAppSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
    }
    context.startActivity(intent)
}
