package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AreaMath
import com.example.domain.AreaUnit
import com.example.domain.AzerbaijanCities
import com.example.domain.GeoPoint
import com.example.domain.MapLayer
import com.example.domain.PlanMode
import com.example.ui.MapUiState
import androidx.compose.runtime.LaunchedEffect
import com.example.ui.components.EditVertexCoordinatesDialog
import com.example.ui.components.MapLayerToggleSwitch
import com.example.ui.components.OsmMapCanvas
import com.example.ui.components.SaveMeasurementDialog
import com.example.ui.components.VertexOptionsCard
import com.example.ui.components.buildShareReport
import com.example.ui.components.shareMeasurementText
import com.example.ui.theme.MonoFontFamily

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
    onDeletePoint: (Int) -> Unit = {},
    onInsertMidpointAfter: (Int) -> Int? = { null },
    onNotifyMessage: (String) -> Unit = {},
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onModeChange: (PlanMode) -> Unit,
    onLayerChange: (MapLayer) -> Unit,
    onUnitChange: (AreaUnit) -> Unit,
    onToggleLengths: () -> Unit,
    onJumpToLocation: (GeoPoint, Double) -> Unit,
    onFitBounds: () -> Unit,
    onSave: (name: String, note: String, groupId: Long?) -> Unit,
    onOpenSettings: () -> Unit,
    availableGroups: List<com.example.domain.MeasurementGroup> = emptyList(),
    onCreateGroup: (name: String, colorIndex: Int) -> Unit = { _, _ -> },
    isImmersive: Boolean = false,
    onToggleImmersive: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var showSaveDialog by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var showUnitsPanel by remember { mutableStateOf(false) }
    var selectedPointIndex by remember { mutableStateOf<Int?>(null) }
    var editingPointIndex by remember { mutableStateOf<Int?>(null) }
    var zoomInCmd by remember { mutableLongStateOf(0L) }
    var zoomOutCmd by remember { mutableLongStateOf(0L) }

    LaunchedEffect(state.points.size) {
        val idx = selectedPointIndex
        if (idx != null && idx !in state.points.indices) {
            selectedPointIndex = null
        }
        val editIdx = editingPointIndex
        if (editIdx != null && editIdx !in state.points.indices) {
            editingPointIndex = null
        }
    }

    BackHandler(enabled = selectedPointIndex != null && editingPointIndex == null) {
        selectedPointIndex = null
    }

    val selectedPoint = selectedPointIndex?.let { state.points.getOrNull(it) }
    val canSave = if (state.mode == PlanMode.AREA) state.points.size >= 3 else state.points.size >= 2
    val colorScheme = MaterialTheme.colorScheme
    val frostedSurface = colorScheme.surface.copy(alpha = 0.93f)
    val frostedBorder = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.85f))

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

    Box(modifier = modifier.fillMaxSize()) {
        // Full-screen edge-to-edge interactive map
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
            selectedPointIndex = selectedPointIndex,
            onMapTap = { pt ->
                if (selectedPointIndex != null) {
                    selectedPointIndex = null
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAddPoint(pt)
                }
            },
            onMarkerClick = { idx ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedPointIndex = if (selectedPointIndex == idx) null else idx
            },
            onMarkerDragEnd = { idx, pt ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onMovePoint(idx, pt)
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("map_view"),
        )

        // Subtle status bar scrim for legibility over bright or dark map tiles
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colorScheme.surface.copy(alpha = 0.65f),
                            Color.Transparent,
                        ),
                    ),
                )
                .align(Alignment.TopCenter),
        ) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .padding(bottom = 18.dp),
            )
        }

        // Top floating overlay controls
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                    ),
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isImmersive) {
                // Minimal immersive bar: live readout + exit fullscreen button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = frostedSurface,
                        border = frostedBorder,
                        shadowElevation = 4.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (state.mode == PlanMode.AREA) {
                                    AreaMath.formatArea(state.areaSqMeters, state.selectedUnit)
                                } else {
                                    AreaMath.formatLength(state.perimeterMeters)
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = colorScheme.primary,
                            )
                            Text(
                                text = "• ${stringResource(R.string.plan_points_count, state.points.size)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = frostedSurface,
                        border = frostedBorder,
                        shadowElevation = 4.dp,
                    ) {
                        IconButton(
                            onClick = onToggleImmersive,
                            modifier = Modifier.testTag("map_fullscreen_toggle"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FullscreenExit,
                                contentDescription = stringResource(R.string.map_fullscreen_exit),
                                tint = colorScheme.onSurface,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            } else {
                // Primary row: compact live readout card + Search + Settings
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("map_readout_pill"),
                        shape = RoundedCornerShape(18.dp),
                        color = frostedSurface,
                        border = frostedBorder,
                        shadowElevation = 4.dp,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clickable(enabled = state.mode == PlanMode.AREA) {
                                        showUnitsPanel = !showUnitsPanel
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp),
                                ) {
                                    AnimatedContent(
                                        targetState = if (state.mode == PlanMode.AREA) {
                                            AreaMath.formatArea(state.areaSqMeters, state.selectedUnit)
                                        } else {
                                            AreaMath.formatLength(state.perimeterMeters)
                                        },
                                        label = "map_hero_value",
                                    ) { valueText ->
                                        Text(
                                            text = valueText,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    val secondaryText = if (state.mode == PlanMode.AREA) {
                                        "${stringResource(R.string.plan_perimeter)}: ${AreaMath.formatLength(state.perimeterMeters)} • ${stringResource(R.string.plan_points_count, state.points.size)}"
                                    } else {
                                        stringResource(R.string.plan_points_count, state.points.size)
                                    }
                                    Text(
                                        text = secondaryText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                if (state.mode == PlanMode.AREA) {
                                    Icon(
                                        imageVector = if (showUnitsPanel) {
                                            Icons.Outlined.ExpandLess
                                        } else {
                                            Icons.Outlined.ExpandMore
                                        },
                                        contentDescription = stringResource(R.string.map_units_toggle),
                                        tint = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = showUnitsPanel && state.mode == PlanMode.AREA,
                                enter = expandVertically(spring()) + fadeIn(),
                                exit = shrinkVertically(spring()) + fadeOut(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    quickUnits.forEach { unit ->
                                        val selected = unit == state.selectedUnit
                                        Surface(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onUnitChange(unit) }
                                                .testTag("unit_chip_${unit.name.lowercase()}"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) {
                                                colorScheme.primary
                                            } else {
                                                colorScheme.surfaceVariant
                                            },
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                                verticalArrangement = Arrangement.Center,
                                            ) {
                                                Text(
                                                    text = unit.symbol,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) {
                                                        colorScheme.onPrimary
                                                    } else {
                                                        colorScheme.onSurfaceVariant
                                                    },
                                                )
                                                Text(
                                                    text = AreaMath.formatAreaValueOnly(state.areaSqMeters, unit),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = MonoFontFamily,
                                                    ),
                                                    color = if (selected) {
                                                        colorScheme.onPrimary
                                                    } else {
                                                        colorScheme.onSurface
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Search & Settings floating buttons
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = frostedSurface,
                        border = frostedBorder,
                        shadowElevation = 4.dp,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showJumpDialog = true },
                                modifier = Modifier.testTag("map_search_city_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = stringResource(R.string.map_search_location),
                                    tint = colorScheme.onSurface,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("open_settings_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.settings_title),
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                    }
                }

                // Second row: compact mode chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = state.mode == PlanMode.AREA,
                        onClick = { onModeChange(PlanMode.AREA) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.SquareFoot,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(stringResource(R.string.plan_mode_area)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = frostedSurface,
                            selectedContainerColor = colorScheme.primaryContainer,
                            selectedLabelColor = colorScheme.onPrimaryContainer,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.mode == PlanMode.AREA,
                            borderColor = colorScheme.outlineVariant,
                        ),
                        elevation = FilterChipDefaults.filterChipElevation(elevation = 2.dp),
                        modifier = Modifier.testTag("map_mode_area_chip"),
                    )
                    FilterChip(
                        selected = state.mode == PlanMode.DISTANCE,
                        onClick = {
                            showUnitsPanel = false
                            onModeChange(PlanMode.DISTANCE)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Polyline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(stringResource(R.string.plan_mode_distance)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = frostedSurface,
                            selectedContainerColor = colorScheme.primaryContainer,
                            selectedLabelColor = colorScheme.onPrimaryContainer,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.mode == PlanMode.DISTANCE,
                            borderColor = colorScheme.outlineVariant,
                        ),
                        elevation = FilterChipDefaults.filterChipElevation(elevation = 2.dp),
                        modifier = Modifier.testTag("map_mode_distance_chip"),
                    )
                    FilterChip(
                        selected = state.showLengths,
                        onClick = onToggleLengths,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.LinearScale,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(stringResource(R.string.plan_show_lengths)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = frostedSurface,
                            selectedContainerColor = colorScheme.secondaryContainer,
                            selectedLabelColor = colorScheme.onSecondaryContainer,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.showLengths,
                            borderColor = colorScheme.outlineVariant,
                        ),
                        elevation = FilterChipDefaults.filterChipElevation(elevation = 2.dp),
                        modifier = Modifier.testTag("map_lengths_chip"),
                    )
                }

                // Floating Street / Satellite switch tucked neatly below chips on the right
                MapLayerToggleSwitch(
                    selectedLayer = state.layer,
                    onLayerChange = onLayerChange,
                    modifier = Modifier.align(Alignment.End),
                )

                // Compact permission banner pill when disabled
                if (!hasLocationPermission) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.Start)
                            .testTag("map_permission_banner"),
                        shape = RoundedCornerShape(50),
                        color = colorScheme.secondaryContainer.copy(alpha = 0.95f),
                        border = frostedBorder,
                        shadowElevation = 3.dp,
                        onClick = onRequestLocationPermission,
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOff,
                                contentDescription = null,
                                tint = colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.map_permission_banner_text),
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = stringResource(R.string.map_permission_banner_action),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        // Right-side vertical map controls positioned above bottom dock
        if (!isImmersive && selectedPoint == null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End,
            ) {
                // Fullscreen toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = frostedSurface,
                    border = frostedBorder,
                    shadowElevation = 4.dp,
                ) {
                    IconButton(
                        onClick = onToggleImmersive,
                        modifier = Modifier.testTag("map_fullscreen_toggle"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Fullscreen,
                            contentDescription = stringResource(R.string.map_fullscreen_enter),
                            tint = colorScheme.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                // Zoom + Fit bounds group
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = frostedSurface,
                    border = frostedBorder,
                    shadowElevation = 4.dp,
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
                    color = frostedSurface,
                    border = frostedBorder,
                    shadowElevation = 4.dp,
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
                            tint = colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        } else if (!isImmersive && selectedPoint != null) {
            // Controls hidden while vertex options card is open for uncluttered editing
        } else if (isImmersive && selectedPoint == null && state.points.isNotEmpty()) {
            // Minimal undo button in immersive mode when points exist
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(14.dp),
                shape = RoundedCornerShape(14.dp),
                color = frostedSurface,
                border = frostedBorder,
                shadowElevation = 4.dp,
            ) {
                IconButton(
                    onClick = onUndo,
                    modifier = Modifier.testTag("map_undo_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Undo,
                        contentDescription = stringResource(R.string.action_undo),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Vertex options card when a numbered pin is selected
        val activeIdx = selectedPointIndex
        if (activeIdx != null && selectedPoint != null) {
            val isClosed = state.mode == PlanMode.AREA && state.points.size >= 3
            val prevIdx = when {
                state.points.size < 2 -> null
                isClosed -> (activeIdx - 1 + state.points.size) % state.points.size
                activeIdx > 0 -> activeIdx - 1
                else -> null
            }
            val nextIdx = when {
                state.points.size < 2 -> null
                isClosed -> (activeIdx + 1) % state.points.size
                activeIdx < state.points.lastIndex -> activeIdx + 1
                else -> null
            }
            val prevDist = prevIdx?.let { AreaMath.haversineMeters(state.points[it], selectedPoint) }
            val nextDist = nextIdx?.let { AreaMath.haversineMeters(selectedPoint, state.points[it]) }
            val deletedMsg = stringResource(R.string.vertex_deleted_toast, activeIdx + 1)
            val insertedMsg = stringResource(R.string.vertex_inserted_toast)
            val coordText = "${AreaMath.formatCoordinate(selectedPoint.latitude)}, ${AreaMath.formatCoordinate(selectedPoint.longitude)}"
            val copiedMsg = stringResource(R.string.vertex_copied_toast, coordText)

            VertexOptionsCard(
                pointIndex = activeIdx,
                point = selectedPoint,
                prevDistanceMeters = prevDist,
                nextDistanceMeters = nextDist,
                canInsertAfter = nextIdx != null,
                canMoveToGps = userLocation != null,
                onEditCoordinates = { editingPointIndex = activeIdx },
                onInsertAfter = {
                    val inserted = onInsertMidpointAfter(activeIdx)
                    if (inserted != null) {
                        selectedPointIndex = inserted
                        onNotifyMessage(insertedMsg)
                    }
                },
                onCenterOnPoint = {
                    onJumpToLocation(selectedPoint, state.cameraZoom.coerceAtLeast(17.5))
                },
                onCopyCoordinates = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("coordinates", coordText))
                    onNotifyMessage(copiedMsg)
                },
                onMoveToGps = userLocation?.let { fix ->
                    {
                        onMovePoint(activeIdx, fix)
                        onJumpToLocation(fix, state.cameraZoom.coerceAtLeast(17.5))
                    }
                },
                onDelete = {
                    onDeletePoint(activeIdx)
                    selectedPointIndex = null
                    onNotifyMessage(deletedMsg)
                },
                onDismiss = { selectedPointIndex = null },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(if (isImmersive) Modifier.navigationBarsPadding() else Modifier)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }

        // Bottom floating action dock + empty hint pill
        if (!isImmersive && selectedPoint == null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (state.points.size < (if (state.mode == PlanMode.AREA) 3 else 2)) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.Start)
                            .padding(end = 64.dp),
                        shape = RoundedCornerShape(50),
                        color = frostedSurface,
                        border = frostedBorder,
                        shadowElevation = 2.dp,
                    ) {
                        Text(
                            text = if (state.mode == PlanMode.AREA) {
                                stringResource(R.string.map_empty_hint)
                            } else {
                                stringResource(R.string.map_line_hint)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = frostedSurface,
                    border = frostedBorder,
                    shadowElevation = 6.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onUndo,
                            enabled = state.points.isNotEmpty(),
                            modifier = Modifier.testTag("map_undo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Undo,
                                contentDescription = stringResource(R.string.action_undo),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = onClear,
                            enabled = state.points.isNotEmpty(),
                            modifier = Modifier.testTag("map_clear_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = stringResource(R.string.action_clear),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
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
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Button(
                            onClick = { showSaveDialog = true },
                            enabled = canSave,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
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
            groups = availableGroups,
            onCreateGroup = onCreateGroup,
            onDismiss = { showSaveDialog = false },
            onConfirmWithGroup = { name, note, groupId ->
                onSave(name, note, groupId)
                showSaveDialog = false
            },
        )
    }

    val editIdx = editingPointIndex
    val editPt = editIdx?.let { state.points.getOrNull(it) }
    if (editIdx != null && editPt != null) {
        EditVertexCoordinatesDialog(
            pointIndex = editIdx,
            initialPoint = editPt,
            onDismiss = { editingPointIndex = null },
            onConfirm = { updated ->
                onMovePoint(editIdx, updated)
                onJumpToLocation(updated, state.cameraZoom.coerceAtLeast(17.0))
                editingPointIndex = null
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
                        color = colorScheme.onSurfaceVariant,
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
                                color = colorScheme.surfaceVariant,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = colorScheme.primary,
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
