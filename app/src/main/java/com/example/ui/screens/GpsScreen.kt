package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AreaMath
import com.example.domain.AreaUnit
import com.example.domain.GpsMode
import com.example.domain.MapLayer
import com.example.location.GpsSignalState
import com.example.ui.GpsUiState
import com.example.ui.components.EditVertexCoordinatesDialog
import com.example.ui.components.HeroReadoutCard
import com.example.ui.components.MapLayerToggleSwitch
import com.example.ui.components.OsmMapCanvas
import com.example.ui.components.SaveMeasurementDialog
import com.example.ui.components.StatusDotPill
import com.example.ui.components.VertexOptionsCard
import com.example.ui.components.buildShareReport
import com.example.ui.components.openAppSettings
import com.example.ui.components.shareMeasurementText
import com.example.ui.theme.GridMinorDark
import com.example.ui.theme.GridMinorLight
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PolygonFillDark
import com.example.ui.theme.PolygonFillLight
import com.example.ui.theme.SignalFair
import com.example.ui.theme.SignalGood
import com.example.ui.theme.SignalPoor

@Composable
fun GpsScreen(
    state: GpsUiState,
    isPermanentlyDenied: Boolean,
    onPermissionResult: () -> Unit,
    onMarkPermissionAsked: () -> Unit,
    onModeChange: (GpsMode) -> Unit,
    onUnitChange: (AreaUnit) -> Unit,
    onAutoStepChange: (Int) -> Unit,
    onShowMapViewChange: (Boolean) -> Unit,
    onMapLayerChange: (MapLayer) -> Unit,
    onAddPoint: () -> Unit,
    onToggleTracking: () -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onSave: (name: String, note: String, groupId: Long?) -> Unit,
    onOpenSettings: () -> Unit,
    availableGroups: List<com.example.domain.MeasurementGroup> = emptyList(),
    onCreateGroup: (name: String, colorIndex: Int) -> Unit = { _, _ -> },
    onMovePoint: (Int, com.example.domain.GeoPoint) -> Unit = { _, _ -> },
    onDeletePoint: (Int) -> Unit = {},
    onNotifyMessage: (String) -> Unit = {},
    isMapFullscreen: Boolean = false,
    onToggleMapFullscreen: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showSaveDialog by remember { mutableStateOf(false) }
    var selectedPointIndex by remember { mutableStateOf<Int?>(null) }
    var editingPointIndex by remember { mutableStateOf<Int?>(null) }
    var focusTarget by remember { mutableStateOf<com.example.domain.GeoPoint?>(null) }
    var focusCmdId by remember { mutableLongStateOf(0L) }

    LaunchedEffect(state.recordedPoints.size) {
        val idx = selectedPointIndex
        if (idx != null && idx !in state.recordedPoints.indices) selectedPointIndex = null
        val editIdx = editingPointIndex
        if (editIdx != null && editIdx !in state.recordedPoints.indices) editingPointIndex = null
    }

    BackHandler(enabled = selectedPointIndex != null && editingPointIndex == null) {
        selectedPointIndex = null
    }

    val selectedPoint = selectedPointIndex?.let { state.recordedPoints.getOrNull(it) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        onPermissionResult()
    }

    LaunchedEffect(Unit) {
        onPermissionResult()
    }

    val (statusText, statusColor) = when (val signal = state.signalState) {
        GpsSignalState.PermissionRequired ->
            stringResource(R.string.gps_permission_title) to SignalPoor
        GpsSignalState.ProviderDisabled ->
            stringResource(R.string.gps_provider_disabled) to SignalPoor
        GpsSignalState.WaitingForFix ->
            stringResource(R.string.gps_waiting_signal) to SignalFair
        is GpsSignalState.Fix -> {
            val acc = signal.point.accuracyMeters
            val color = when {
                acc <= 8f -> SignalGood
                acc <= 20f -> SignalFair
                else -> SignalPoor
            }
            stringResource(R.string.gps_accuracy_format, acc) to color
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val isDark = MaterialTheme.colorScheme.background.red < 0.3f
    val minorGrid = if (isDark) GridMinorDark else GridMinorLight
    val fillColor = if (isDark) PolygonFillDark else PolygonFillLight

    if (isMapFullscreen && state.hasPermission && state.showMapView) {
        val frostedSurface = surfaceColor.copy(alpha = 0.93f)
        val frostedBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        val center = state.lastFix ?: state.recordedPoints.lastOrNull()
            ?: com.example.domain.GeoPoint(40.4093, 49.8671)

        Box(modifier = modifier.fillMaxSize()) {
            OsmMapCanvas(
                points = state.recordedPoints,
                layer = state.mapLayer,
                isClosedPolygon = true,
                showLengths = true,
                interactive = false,
                userLocation = state.lastFix,
                initialCenter = center,
                initialZoom = if (state.lastFix != null) 17.5 else 13.5,
                cameraTarget = focusTarget ?: state.lastFix,
                cameraTargetZoom = 17.5,
                cameraCommandId = if (focusCmdId > 0L) focusCmdId else if (state.recordedPoints.isEmpty() && state.lastFix != null) 1L else 0L,
                selectedPointIndex = selectedPointIndex,
                onMarkerClick = { idx ->
                    selectedPointIndex = if (selectedPointIndex == idx) null else idx
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("gps_map_view"),
            )

            // Top floating HUD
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = frostedSurface,
                        border = frostedBorder,
                        shadowElevation = 4.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = AreaMath.formatArea(state.areaSqMeters, state.selectedUnit),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = primaryColor,
                            )
                            Text(
                                text = "${stringResource(R.string.plan_perimeter)}: ${AreaMath.formatLength(state.perimeterMeters)} • ${stringResource(R.string.plan_points_count, state.recordedPoints.size)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = frostedSurface,
                            border = frostedBorder,
                            shadowElevation = 4.dp,
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Ş",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tertiaryColor,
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
                                onClick = onToggleMapFullscreen,
                                modifier = Modifier.testTag("gps_map_fullscreen_toggle"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FullscreenExit,
                                    contentDescription = stringResource(R.string.map_fullscreen_exit),
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusDotPill(
                        text = statusText,
                        dotColor = statusColor,
                    )
                    MapLayerToggleSwitch(
                        selectedLayer = state.mapLayer,
                        onLayerChange = onMapLayerChange,
                    )
                }
            }

            // Bottom floating GPS capture dock OR vertex options card
            val fsActiveIdx = selectedPointIndex
            if (fsActiveIdx != null && selectedPoint != null) {
                val n = state.recordedPoints.size
                val prevDist = if (n >= 2) AreaMath.haversineMeters(state.recordedPoints[(fsActiveIdx - 1 + n) % n], selectedPoint) else null
                val nextDist = if (n >= 2) AreaMath.haversineMeters(selectedPoint, state.recordedPoints[(fsActiveIdx + 1) % n]) else null
                val coordText = "${AreaMath.formatCoordinate(selectedPoint.latitude)}, ${AreaMath.formatCoordinate(selectedPoint.longitude)}"
                val copiedMsg = stringResource(R.string.vertex_copied_toast, coordText)
                val deletedMsg = stringResource(R.string.vertex_deleted_toast, fsActiveIdx + 1)

                VertexOptionsCard(
                    pointIndex = fsActiveIdx,
                    point = selectedPoint,
                    prevDistanceMeters = prevDist,
                    nextDistanceMeters = nextDist,
                    canInsertAfter = false,
                    canMoveToGps = false,
                    onEditCoordinates = { editingPointIndex = fsActiveIdx },
                    onInsertAfter = null,
                    onCenterOnPoint = {
                        focusTarget = selectedPoint
                        focusCmdId++
                    },
                    onCopyCoordinates = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("coordinates", coordText))
                        onNotifyMessage(copiedMsg)
                    },
                    onMoveToGps = null,
                    onDelete = {
                        onDeletePoint(fsActiveIdx)
                        selectedPointIndex = null
                        onNotifyMessage(deletedMsg)
                    },
                    onDismiss = { selectedPointIndex = null },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                )
            } else Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.lastFix?.let { fix ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = frostedSurface,
                        border = frostedBorder,
                        shadowElevation = 2.dp,
                    ) {
                        Text(
                            text = "${AreaMath.formatCoordinate(fix.latitude)}, ${AreaMath.formatCoordinate(fix.longitude)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onUndo,
                            enabled = state.recordedPoints.isNotEmpty(),
                            modifier = Modifier.testTag("gps_undo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Undo,
                                contentDescription = stringResource(R.string.action_undo),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (state.mode == GpsMode.PIN) {
                            Button(
                                onClick = onAddPoint,
                                enabled = state.lastFix != null,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("gps_add_point_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddLocationAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (state.lastFix != null) {
                                        stringResource(R.string.gps_add_point)
                                    } else {
                                        stringResource(R.string.gps_waiting_signal)
                                    },
                                )
                            }
                        } else {
                            Button(
                                onClick = onToggleTracking,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.isTracking) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.tertiary
                                    },
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("gps_track_toggle_button"),
                            ) {
                                Icon(
                                    imageVector = if (state.isTracking) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (state.isTracking) {
                                        stringResource(R.string.gps_pause_tracking)
                                    } else {
                                        stringResource(R.string.gps_start_tracking)
                                    },
                                )
                            }
                        }
                        IconButton(
                            onClick = { showSaveDialog = true },
                            enabled = state.recordedPoints.size >= 3,
                            modifier = Modifier.testTag("gps_save_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BookmarkAdd,
                                contentDescription = stringResource(R.string.action_save),
                                tint = if (state.recordedPoints.size >= 3) {
                                    primaryColor
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                },
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    } else Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header + Status pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.gps_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.gps_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                StatusDotPill(
                    text = statusText,
                    dotColor = statusColor,
                )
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

        if (!state.hasPermission) {
            // Permission request empty card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(24.dp),
                color = surfaceColor,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = stringResource(R.string.gps_permission_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isPermanentlyDenied) {
                            stringResource(R.string.location_dialog_disabled_desc)
                        } else {
                            stringResource(R.string.gps_permission_desc)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    if (isPermanentlyDenied) {
                        Button(
                            onClick = { openAppSettings(context) },
                            modifier = Modifier.testTag("gps_open_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.gps_open_settings))
                        }
                    } else {
                        Button(
                            onClick = {
                                onMarkPermissionAsked()
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    ),
                                )
                            },
                            modifier = Modifier.testTag("gps_request_permission_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MyLocation,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.gps_request_permission))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { openAppSettings(context) },
                            modifier = Modifier.testTag("gps_open_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.gps_open_settings))
                        }
                    }
                }
            }
        } else {
            // Hero readout
            HeroReadoutCard(
                areaSqMeters = state.areaSqMeters,
                perimeterMeters = state.perimeterMeters,
                selectedUnit = state.selectedUnit,
                onUnitSelected = onUnitChange,
                isClosedPolygon = true,
                primaryLabel = stringResource(R.string.gps_title),
                pointsBadge = stringResource(R.string.plan_points_count, state.recordedPoints.size),
            )

            // Mode selector + step chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = state.mode == GpsMode.PIN,
                    onClick = { onModeChange(GpsMode.PIN) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.PushPin,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    label = { Text(stringResource(R.string.gps_mode_pin)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("gps_mode_pin_chip"),
                )
                FilterChip(
                    selected = state.mode == GpsMode.AUTO_TRACK,
                    onClick = { onModeChange(GpsMode.AUTO_TRACK) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.DirectionsWalk,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    label = { Text(stringResource(R.string.gps_mode_track)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("gps_mode_track_chip"),
                )
                Spacer(modifier = Modifier.weight(1f))
                Surface(
                    onClick = { onShowMapViewChange(!state.showMapView) },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.testTag("gps_view_toggle_button"),
                ) {
                    Text(
                        text = if (state.showMapView) {
                            stringResource(R.string.map_toggle_view_grid)
                        } else {
                            stringResource(R.string.map_toggle_view_map)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
                if (state.mode == GpsMode.AUTO_TRACK) {
                    val steps = listOf(3, 5, 10)
                    val nextStep = steps[(steps.indexOf(state.autoStepMeters) + 1) % steps.size]
                    Surface(
                        onClick = { onAutoStepChange(nextStep) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.testTag("gps_step_cycle_button"),
                    ) {
                        Text(
                            text = "${state.autoStepMeters} m",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            // Projected Coordinate Canvas OR Real Map View
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(22.dp),
                color = surfaceColor,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (state.showMapView) {
                        val center = state.lastFix ?: state.recordedPoints.lastOrNull()
                            ?: com.example.domain.GeoPoint(40.4093, 49.8671)
                        OsmMapCanvas(
                            points = state.recordedPoints,
                            layer = state.mapLayer,
                            isClosedPolygon = true,
                            showLengths = true,
                            interactive = false,
                            userLocation = state.lastFix,
                            initialCenter = center,
                            initialZoom = if (state.lastFix != null) 17.5 else 13.5,
                            cameraTarget = focusTarget ?: state.lastFix,
                            cameraTargetZoom = 17.5,
                            cameraCommandId = if (focusCmdId > 0L) focusCmdId else if (state.recordedPoints.isEmpty() && state.lastFix != null) 1L else 0L,
                            selectedPointIndex = selectedPointIndex,
                            onMarkerClick = { idx ->
                                selectedPointIndex = if (selectedPointIndex == idx) null else idx
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("gps_map_view"),
                        )
                        // Street / Satellite Toggle Switch top-left
                        MapLayerToggleSwitch(
                            selectedLayer = state.mapLayer,
                            onLayerChange = onMapLayerChange,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp),
                        )
                    } else {
                        val projected = state.projectedPoints
                        val edgeLengths = state.edgeLengths

                        Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val gridSpacing = 36.dp.toPx()

                        var gx = 0f
                        while (gx < w) {
                            drawLine(minorGrid, Offset(gx, 0f), Offset(gx, h), 1.dp.toPx())
                            gx += gridSpacing
                        }
                        var gy = 0f
                        while (gy < h) {
                            drawLine(minorGrid, Offset(0f, gy), Offset(w, gy), 1.dp.toPx())
                            gy += gridSpacing
                        }

                        if (projected.isEmpty()) return@Canvas

                        val pad = 42.dp.toPx()
                        val drawW = (w - pad * 2).coerceAtLeast(1f)
                        val drawH = (h - pad * 2).coerceAtLeast(1f)

                        val minX = projected.minOf { it.x }
                        val maxX = projected.maxOf { it.x }
                        val minY = projected.minOf { it.y }
                        val maxY = projected.maxOf { it.y }
                        val spanX = (maxX - minX).coerceAtLeast(4.0)
                        val spanY = (maxY - minY).coerceAtLeast(4.0)
                        val scale = minOf(drawW / spanX, drawH / spanY)

                        val offX = (w - (spanX * scale).toFloat()) / 2f
                        val offY = (h - (spanY * scale).toFloat()) / 2f

                        val mapped = projected.map { p ->
                            Offset(
                                x = offX + ((p.x - minX) * scale).toFloat(),
                                y = offY + ((maxY - p.y) * scale).toFloat(),
                            )
                        }

                        if (mapped.size >= 3) {
                            val path = Path().apply {
                                moveTo(mapped.first().x, mapped.first().y)
                                for (i in 1 until mapped.size) lineTo(mapped[i].x, mapped[i].y)
                                close()
                            }
                            drawPath(path, fillColor)
                            drawPath(
                                path,
                                primaryColor,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                            )
                        } else if (mapped.size == 2) {
                            drawLine(
                                color = primaryColor,
                                start = mapped[0],
                                end = mapped[1],
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }

                        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            textAlign = Paint.Align.CENTER
                            textSize = 11.dp.toPx()
                            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                            color = onSurfaceColor.toArgb()
                        }
                        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = surfaceColor.copy(alpha = 0.9f).toArgb()
                        }

                        if (edgeLengths.isNotEmpty() && mapped.size <= 16) {
                            edgeLengths.forEachIndexed { idx, len ->
                                val a = mapped[idx]
                                val b = mapped[(idx + 1) % mapped.size]
                                val midX = (a.x + b.x) / 2f
                                val midY = (a.y + b.y) / 2f
                                val label = AreaMath.formatLength(len)
                                val tw = textPaint.measureText(label)
                                drawContext.canvas.nativeCanvas.drawRoundRect(
                                    midX - tw / 2f - 5.dp.toPx(),
                                    midY - 8.dp.toPx(),
                                    midX + tw / 2f + 5.dp.toPx(),
                                    midY + 8.dp.toPx(),
                                    5.dp.toPx(),
                                    5.dp.toPx(),
                                    bgPaint,
                                )
                                drawContext.canvas.nativeCanvas.drawText(
                                    label,
                                    midX,
                                    midY + 4.dp.toPx(),
                                    textPaint,
                                )
                            }
                        }

                        mapped.forEach { pt ->
                            drawCircle(Color.White, 7.dp.toPx(), pt)
                            drawCircle(tertiaryColor, 5.dp.toPx(), pt)
                        }
                        }
                    }

                    // North indicator + Fullscreen toggle top-right
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Box(
                                modifier = Modifier.size(34.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Ş",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tertiaryColor,
                                )
                            }
                        }
                        if (state.showMapView) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = surfaceColor.copy(alpha = 0.94f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 2.dp,
                            ) {
                                IconButton(
                                    onClick = onToggleMapFullscreen,
                                    modifier = Modifier.testTag("gps_map_fullscreen_toggle"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Fullscreen,
                                        contentDescription = stringResource(R.string.map_fullscreen_enter),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Provider disabled banner or empty hint
                    if (state.signalState == GpsSignalState.ProviderDisabled) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 2.dp,
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOff,
                                    contentDescription = null,
                                    tint = SignalPoor,
                                    modifier = Modifier.size(36.dp),
                                )
                                Text(
                                    text = stringResource(R.string.gps_provider_disabled),
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center,
                                )
                                OutlinedButton(
                                    onClick = {
                                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                    },
                                ) {
                                    Text(stringResource(R.string.gps_open_settings))
                                }
                            }
                        }
                    } else if (state.recordedPoints.isEmpty() && !state.showMapView) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MyLocation,
                                contentDescription = null,
                                tint = primaryColor.copy(alpha = 0.65f),
                                modifier = Modifier.size(34.dp),
                            )
                            Text(
                                text = stringResource(R.string.gps_points_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else if (state.recordedPoints.isEmpty() && state.showMapView) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 48.dp),
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = stringResource(R.string.gps_points_hint),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }

                    // Vertex options card when a pin is tapped in card map view
                    val cardActiveIdx = selectedPointIndex
                    if (state.showMapView && cardActiveIdx != null && selectedPoint != null) {
                        val n = state.recordedPoints.size
                        val prevDist = if (n >= 2) AreaMath.haversineMeters(state.recordedPoints[(cardActiveIdx - 1 + n) % n], selectedPoint) else null
                        val nextDist = if (n >= 2) AreaMath.haversineMeters(selectedPoint, state.recordedPoints[(cardActiveIdx + 1) % n]) else null
                        val coordText = "${AreaMath.formatCoordinate(selectedPoint.latitude)}, ${AreaMath.formatCoordinate(selectedPoint.longitude)}"
                        val copiedMsg = stringResource(R.string.vertex_copied_toast, coordText)
                        val deletedMsg = stringResource(R.string.vertex_deleted_toast, cardActiveIdx + 1)

                        VertexOptionsCard(
                            pointIndex = cardActiveIdx,
                            point = selectedPoint,
                            prevDistanceMeters = prevDist,
                            nextDistanceMeters = nextDist,
                            canInsertAfter = false,
                            canMoveToGps = false,
                            onEditCoordinates = { editingPointIndex = cardActiveIdx },
                            onInsertAfter = null,
                            onCenterOnPoint = {
                                focusTarget = selectedPoint
                                focusCmdId++
                            },
                            onCopyCoordinates = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("coordinates", coordText))
                                onNotifyMessage(copiedMsg)
                            },
                            onMoveToGps = null,
                            onDelete = {
                                onDeletePoint(cardActiveIdx)
                                selectedPointIndex = null
                                onNotifyMessage(deletedMsg)
                            },
                            onDismiss = { selectedPointIndex = null },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(8.dp),
                        )
                    } else {
                        // Current live coordinates footer inside canvas
                        state.lastFix?.let { fix ->
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Text(
                                    text = "${AreaMath.formatCoordinate(fix.latitude)}, ${AreaMath.formatCoordinate(fix.longitude)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Primary GPS capture button
            if (state.mode == GpsMode.PIN) {
                Button(
                    onClick = onAddPoint,
                    enabled = state.lastFix != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("gps_add_point_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddLocationAlt,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.lastFix != null) {
                            stringResource(R.string.gps_add_point)
                        } else {
                            stringResource(R.string.gps_waiting_signal)
                        },
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            } else {
                Button(
                    onClick = onToggleTracking,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isTracking) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.tertiary
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("gps_track_toggle_button"),
                ) {
                    Icon(
                        imageVector = if (state.isTracking) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.isTracking) {
                            stringResource(R.string.gps_pause_tracking)
                        } else {
                            stringResource(R.string.gps_start_tracking)
                        },
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }

            // Secondary toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onUndo,
                    enabled = state.recordedPoints.isNotEmpty(),
                    modifier = Modifier.testTag("gps_undo_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Undo,
                        contentDescription = stringResource(R.string.action_undo),
                        modifier = Modifier.size(18.dp),
                    )
                }
                OutlinedButton(
                    onClick = onClear,
                    enabled = state.recordedPoints.isNotEmpty(),
                    modifier = Modifier.testTag("gps_clear_button"),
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
                            name = "GPS Sahə Ölçməsi",
                            methodLabel = "GPS",
                            areaSqMeters = state.areaSqMeters,
                            perimeterMeters = state.perimeterMeters,
                            isClosed = true,
                            sideLengthsMeters = state.edgeLengths,
                            gpsCoords = state.recordedPoints.map { it.latitude to it.longitude },
                        )
                        shareMeasurementText(context, "GPS Sahə Ölçməsi", report)
                    },
                    enabled = state.recordedPoints.size >= 3,
                    modifier = Modifier.testTag("gps_share_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = stringResource(R.string.action_share),
                        modifier = Modifier.size(18.dp),
                    )
                }
                Button(
                    onClick = { showSaveDialog = true },
                    enabled = state.recordedPoints.size >= 3,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gps_save_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }

    if (showSaveDialog) {
        SaveMeasurementDialog(
            dialogTitle = stringResource(R.string.dialog_save_title),
            summaryText = "${AreaMath.formatArea(state.areaSqMeters, state.selectedUnit)} • ${AreaMath.formatLength(state.perimeterMeters)}",
            groups = availableGroups,
            onCreateGroup = onCreateGroup,
            onDismiss = { showSaveDialog = false },
            onConfirmWithGroup = { name, note, groupId ->
                onSave(name, note, groupId)
                showSaveDialog = false
            },
        )
    }

    val gpsEditIdx = editingPointIndex
    val gpsEditPt = gpsEditIdx?.let { state.recordedPoints.getOrNull(it) }
    if (gpsEditIdx != null && gpsEditPt != null) {
        EditVertexCoordinatesDialog(
            pointIndex = gpsEditIdx,
            initialPoint = gpsEditPt,
            onDismiss = { editingPointIndex = null },
            onConfirm = { updated ->
                onMovePoint(gpsEditIdx, updated)
                focusTarget = updated
                focusCmdId++
                editingPointIndex = null
            },
        )
    }
}
