package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LinearScale
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Polyline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SquareFoot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AreaMath
import com.example.domain.AreaUnit
import com.example.domain.AzerbaijanCities
import com.example.domain.GeoPoint
import com.example.domain.MapLayer
import com.example.domain.PlanMode
import com.example.ui.MapUiState
import com.example.ui.components.HeroReadoutCard
import com.example.ui.components.MapLayerToggleSwitch
import com.example.ui.components.OsmMapCanvas
import com.example.ui.components.SaveMeasurementDialog
import com.example.ui.components.buildShareReport
import com.example.ui.components.shareMeasurementText

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapScreen(
    state: MapUiState,
    userLocation: GeoPoint?,
    hasLocationPermission: Boolean,
    onRequestLocationPermission: () -> Unit,
    onRequestLocationGranted: () -> Unit,
    onAddPoint: (GeoPoint) -> Unit,
    onMovePoint: (Int, GeoPoint) -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onModeChange: (PlanMode) -> Unit,
    onLayerChange: (MapLayer) -> Unit,
    onUnitChange: (AreaUnit) -> Unit,
    onToggleLengths: () -> Unit,
    onJumpToLocation: (GeoPoint, Double) -> Unit,
    onFitBounds: () -> Unit,
    onSave: (name: String, note: String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var showSaveDialog by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var zoomInCmd by remember { mutableLongStateOf(0L) }
    var zoomOutCmd by remember { mutableLongStateOf(0L) }

    val canSave = if (state.mode == PlanMode.AREA) state.points.size >= 3 else state.points.size >= 2

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.map_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.map_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Surface(
                    onClick = { showJumpDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.testTag("map_search_city_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.map_search_location),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.map_search_location),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("open_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.settings_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Hero live readout
        HeroReadoutCard(
            areaSqMeters = state.areaSqMeters,
            perimeterMeters = state.perimeterMeters,
            selectedUnit = state.selectedUnit,
            onUnitSelected = onUnitChange,
            isClosedPolygon = state.mode == PlanMode.AREA,
            primaryLabel = if (state.mode == PlanMode.AREA) {
                stringResource(R.string.plan_mode_area)
            } else {
                stringResource(R.string.plan_mode_distance)
            },
            pointsBadge = stringResource(R.string.plan_points_count, state.points.size),
        )

        // Compact mode & toggle chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = state.mode == PlanMode.AREA,
                onClick = { onModeChange(PlanMode.AREA) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.SquareFoot,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                label = { Text(stringResource(R.string.plan_mode_area)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier.testTag("map_mode_area_chip"),
            )
            FilterChip(
                selected = state.mode == PlanMode.DISTANCE,
                onClick = { onModeChange(PlanMode.DISTANCE) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Polyline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                label = { Text(stringResource(R.string.plan_mode_distance)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier.testTag("map_mode_distance_chip"),
            )
            FilterChip(
                selected = state.showLengths,
                onClick = onToggleLengths,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.LinearScale,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                label = { Text(stringResource(R.string.plan_show_lengths)) },
                modifier = Modifier.testTag("map_lengths_chip"),
            )
        }

        // Location permission reminder banner when disabled
        if (!hasLocationPermission) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("map_permission_banner"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                onClick = onRequestLocationPermission,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.map_permission_banner_text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(R.string.map_permission_banner_action),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Interactive Map Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 2.dp,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                OsmMapCanvas(
                    points = state.points,
                    layer = state.layer,
                    isClosedPolygon = state.mode == PlanMode.AREA,
                    showLengths = state.showLengths,
                    interactive = true,
                    userLocation = userLocation,
                    initialCenter = state.cameraCenter,
                    initialZoom = state.cameraZoom,
                    cameraTarget = state.cameraCenter,
                    cameraTargetZoom = state.cameraZoom,
                    cameraCommandId = state.cameraCommandId,
                    fitBoundsCommandId = state.fitBoundsCommandId,
                    zoomInCommandId = zoomInCmd,
                    zoomOutCommandId = zoomOutCmd,
                    onMapTap = { pt ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAddPoint(pt)
                    },
                    onMarkerDragEnd = { idx, pt ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onMovePoint(idx, pt)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("map_view"),
                )

                // Floating Street / Satellite Toggle Switch top-right
                MapLayerToggleSwitch(
                    selectedLayer = state.layer,
                    onLayerChange = onLayerChange,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                )

                // Empty hint pill top-left
                if (state.points.size < (if (state.mode == PlanMode.AREA) 3 else 2)) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 10.dp, bottom = 10.dp, end = 72.dp),
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = if (state.mode == PlanMode.AREA) {
                                stringResource(R.string.map_empty_hint)
                            } else {
                                stringResource(R.string.map_line_hint)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }

                // Right-side map controls
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Zoom group
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp,
                    ) {
                        Column {
                            IconButton(
                                onClick = { zoomInCmd++ },
                                modifier = Modifier.testTag("map_zoom_in"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = stringResource(R.string.plan_zoom_in),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = { zoomOutCmd++ },
                                modifier = Modifier.testTag("map_zoom_out"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Remove,
                                    contentDescription = stringResource(R.string.plan_zoom_out),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            if (state.points.isNotEmpty()) {
                                IconButton(
                                    onClick = onFitBounds,
                                    modifier = Modifier.testTag("map_fit_bounds"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CenterFocusWeak,
                                        contentDescription = stringResource(R.string.map_fit_bounds),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    // My Location button
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp,
                    ) {
                        IconButton(
                            onClick = {
                                if (!hasLocationPermission) {
                                    onRequestLocationPermission()
                                } else if (userLocation != null) {
                                    onJumpToLocation(userLocation, 17.5)
                                } else {
                                    onRequestLocationGranted()
                                }
                            },
                            modifier = Modifier.testTag("map_my_location"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MyLocation,
                                contentDescription = stringResource(R.string.map_my_location),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        // Action bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onUndo,
                enabled = state.points.isNotEmpty(),
                modifier = Modifier.testTag("map_undo_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Undo,
                    contentDescription = stringResource(R.string.action_undo),
                    modifier = Modifier.size(18.dp),
                )
            }
            OutlinedButton(
                onClick = onClear,
                enabled = state.points.isNotEmpty(),
                modifier = Modifier.testTag("map_clear_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteSweep,
                    contentDescription = stringResource(R.string.action_clear),
                    modifier = Modifier.size(18.dp),
                )
            }
            OutlinedButton(
                onClick = {
                    val report = buildShareReport(
                        name = "Xəritədə Ölçmə",
                        methodLabel = if (state.mode == PlanMode.AREA) "Xəritə — Sahə" else "Xəritə — Məsafə",
                        areaSqMeters = state.areaSqMeters,
                        perimeterMeters = state.perimeterMeters,
                        isClosed = state.mode == PlanMode.AREA,
                        sideLengthsMeters = state.edgeLengths,
                        gpsCoords = state.points.map { it.latitude to it.longitude },
                    )
                    shareMeasurementText(context, "Xəritədə Ölçmə", report)
                },
                enabled = canSave,
                modifier = Modifier.testTag("map_share_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = stringResource(R.string.action_share),
                    modifier = Modifier.size(18.dp),
                )
            }
            Button(
                onClick = { showSaveDialog = true },
                enabled = canSave,
                modifier = Modifier
                    .weight(1f)
                    .testTag("map_save_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.BookmarkAdd,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_save),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    if (showSaveDialog) {
        val summary = if (state.mode == PlanMode.AREA) {
            "${AreaMath.formatArea(state.areaSqMeters, state.selectedUnit)} • ${AreaMath.formatLength(state.perimeterMeters)}"
        } else {
            "Uzunluq: ${AreaMath.formatLength(state.perimeterMeters)}"
        }
        SaveMeasurementDialog(
            dialogTitle = stringResource(R.string.dialog_save_title),
            summaryText = summary,
            onDismiss = { showSaveDialog = false },
            onConfirm = { name, note ->
                onSave(name, note)
                showSaveDialog = false
            },
        )
    }

    if (showJumpDialog) {
        var coordsInput by remember { mutableStateOf("") }
        var showError by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text(stringResource(R.string.map_jump_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = coordsInput,
                        onValueChange = {
                            coordsInput = it
                            if (showError) showError = false
                        },
                        placeholder = { Text(stringResource(R.string.map_coords_hint)) },
                        singleLine = true,
                        isError = showError,
                        supportingText = if (showError) {
                            { Text(stringResource(R.string.map_coords_invalid)) }
                        } else {
                            null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("map_coords_input"),
                    )

                    Text(
                        text = stringResource(R.string.map_cities_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AzerbaijanCities.forEach { city ->
                            Surface(
                                onClick = {
                                    onJumpToLocation(GeoPoint(city.latitude, city.longitude), city.zoom)
                                    showJumpDialog = false
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = city.name,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parts = coordsInput.split(",").map { it.trim() }
                        val lat = parts.getOrNull(0)?.toDoubleOrNull()
                        val lon = parts.getOrNull(1)?.toDoubleOrNull()
                        if (lat != null && lon != null && lat in -85.0..85.0 && lon in -180.0..180.0) {
                            onJumpToLocation(GeoPoint(lat, lon), 16.5)
                            showJumpDialog = false
                        } else {
                            showError = true
                        }
                    },
                    modifier = Modifier.testTag("map_coords_go_button"),
                ) {
                    Text(stringResource(R.string.map_coords_go))
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}
