package com.example.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.SquareFoot
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.SquareFoot
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.LocationPermissionDialog
import com.example.ui.components.findActivity
import com.example.ui.components.openAppSettings
import com.example.ui.screens.GpsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.PlanScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShapesScreen

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
)

private val destinations = listOf(
    NavDestination(
        tab = AppTab.MAP,
        labelRes = R.string.nav_map,
        selectedIcon = Icons.Filled.Map,
        unselectedIcon = Icons.Outlined.Map,
        tag = "nav_map",
    ),
    NavDestination(
        tab = AppTab.PLAN,
        labelRes = R.string.nav_plan,
        selectedIcon = Icons.Filled.SquareFoot,
        unselectedIcon = Icons.Outlined.SquareFoot,
        tag = "nav_plan",
    ),
    NavDestination(
        tab = AppTab.GPS,
        labelRes = R.string.nav_gps,
        selectedIcon = Icons.Filled.MyLocation,
        unselectedIcon = Icons.Outlined.MyLocation,
        tag = "nav_gps",
    ),
    NavDestination(
        tab = AppTab.SHAPES,
        labelRes = R.string.nav_shapes,
        selectedIcon = Icons.Filled.Category,
        unselectedIcon = Icons.Outlined.Category,
        tag = "nav_shapes",
    ),
    NavDestination(
        tab = AppTab.HISTORY,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        tag = "nav_history",
    ),
)

@Composable
fun SaheOlcenApp(
    viewModel: AreaMeasureViewModel,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val locationPermissionAsked by viewModel.locationPermissionAsked.collectAsStateWithLifecycle()
    val mapState by viewModel.mapState.collectAsStateWithLifecycle()
    val planState by viewModel.planState.collectAsStateWithLifecycle()
    val gpsState by viewModel.gpsState.collectAsStateWithLifecycle()
    val shapesState by viewModel.shapesState.collectAsStateWithLifecycle()
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showLocationDialog by rememberSaveable { mutableStateOf(!gpsState.hasPermission) }
    var dismissedThisSession by rememberSaveable { mutableStateOf(false) }
    var wasPermissionGrantedBefore by rememberSaveable { mutableStateOf(gpsState.hasPermission) }
    var pendingAutoCenterOnUser by rememberSaveable { mutableStateOf(true) }
    var permissionCheckTick by remember { mutableStateOf(0) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        permissionCheckTick++
        val granted = grants.values.any { it }
        viewModel.refreshGpsPermissionAndStart()
        if (granted) {
            showLocationDialog = false
            dismissedThisSession = false
            wasPermissionGrantedBefore = true
            pendingAutoCenterOnUser = true
        } else {
            showLocationDialog = false
            dismissedThisSession = true
        }
    }

    // Re-check location permission whenever the app returns from background or Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshGpsPermissionAndStart()
                permissionCheckTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Prompt if first launch without permission OR if user disabled permission and returned
    LaunchedEffect(gpsState.hasPermission, permissionCheckTick) {
        if (gpsState.hasPermission) {
            if (!wasPermissionGrantedBefore) {
                pendingAutoCenterOnUser = true
            }
            showLocationDialog = false
            wasPermissionGrantedBefore = true
            viewModel.refreshGpsPermissionAndStart()
        } else {
            if (wasPermissionGrantedBefore) {
                // Permission was revoked while away from the app — prompt again immediately
                wasPermissionGrantedBefore = false
                dismissedThisSession = false
                showLocationDialog = true
            } else if (!dismissedThisSession) {
                showLocationDialog = true
            }
        }
    }

    // Center the map on user location once after granting permission if no polygon is started
    LaunchedEffect(pendingAutoCenterOnUser, gpsState.lastFix) {
        val fix = gpsState.lastFix
        if (pendingAutoCenterOnUser && fix != null) {
            if (mapState.points.isEmpty()) {
                viewModel.moveMapCamera(fix, 17.0)
            }
            pendingAutoCenterOnUser = false
        }
    }

    val isPermanentlyDenied = remember(locationPermissionAsked, gpsState.hasPermission, permissionCheckTick) {
        val activity = context.findActivity()
        val canShowRationale = activity != null && (
            ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) || ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            )
        )
        locationPermissionAsked && !gpsState.hasPermission && !canShowRationale
    }

    val requestLocationPrompt: () -> Unit = {
        showLocationDialog = true
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = if (event.undoMeasurement != null) "Geri al" else null,
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed && event.undoMeasurement != null) {
                        viewModel.restoreMeasurement(event.undoMeasurement)
                    }
                }
                UiEvent.NavigateToPlan -> Unit
            }
        }
    }

    var isMapImmersive by rememberSaveable { mutableStateOf(false) }
    var isGpsMapFullscreen by rememberSaveable { mutableStateOf(false) }

    val isGpsFullscreenActive = !showSettings && activeTab == AppTab.GPS && isGpsMapFullscreen && gpsState.showMapView && gpsState.hasPermission
    val isFullScreenMap = !showSettings && (activeTab == AppTab.MAP || isGpsFullscreenActive)
    val hideNavigationChrome = showSettings || (activeTab == AppTab.MAP && isMapImmersive) || isGpsFullscreenActive

    // Back from immersive/fullscreen map exits fullscreen first
    BackHandler(enabled = !showSettings && activeTab == AppTab.MAP && isMapImmersive) {
        isMapImmersive = false
    }
    BackHandler(enabled = isGpsFullscreenActive) {
        isGpsMapFullscreen = false
    }
    // Back from secondary tabs returns to Map tab (Settings handles its own BackHandler)
    BackHandler(enabled = !showSettings && activeTab != AppTab.MAP && !isGpsFullscreenActive) {
        viewModel.selectTab(AppTab.MAP)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = if (isFullScreenMap) WindowInsets(0) else WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail && !hideNavigationChrome) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp,
                    ) {
                        destinations.forEach { dest ->
                            val selected = activeTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    isMapImmersive = false
                                    isGpsMapFullscreen = false
                                    viewModel.selectTab(dest.tab)
                                },
                                icon = {
                                    NavItemIcon(
                                        dest = dest,
                                        selected = selected,
                                        historyCount = if (dest.tab == AppTab.HISTORY) {
                                            historyState.allItems.size
                                        } else {
                                            0
                                        },
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag(dest.tag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail && !hideNavigationChrome) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        destinations.forEach { dest ->
                            val selected = activeTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    isMapImmersive = false
                                    isGpsMapFullscreen = false
                                    viewModel.selectTab(dest.tab)
                                },
                                icon = {
                                    NavItemIcon(
                                        dest = dest,
                                        selected = selected,
                                        historyCount = if (dest.tab == AppTab.HISTORY) {
                                            historyState.allItems.size
                                        } else {
                                            0
                                        },
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.tag),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    if (showSettings) {
                        SettingsScreen(
                            settings = settingsState,
                            savedHistoryCount = historyState.allItems.size,
                            onBack = viewModel::closeSettings,
                            onThemeChange = viewModel::updateThemeMode,
                            onDynamicColorChange = viewModel::updateDynamicColorEnabled,
                            onDefaultUnitChange = viewModel::updateDefaultAreaUnit,
                            onDefaultMapLayerChange = viewModel::updateDefaultMapLayer,
                            onShowLengthsChange = viewModel::updateShowEdgeLengths,
                            onShowAnglesChange = viewModel::updateShowInteriorAngles,
                            onSnapToGridChange = viewModel::updateSnapToGrid,
                            onGridStepChange = viewModel::updateDefaultGridStep,
                            onGpsAutoStepChange = viewModel::updateGpsAutoStepSetting,
                            onGpsShowMapViewChange = viewModel::updateGpsShowMapViewSetting,
                            onClearHistory = viewModel::clearAllHistory,
                            onResetDefaults = viewModel::resetSettingsToDefaults,
                            onCacheCleared = { viewModel.notifyMessage("Xəritə keşi təmizləndi") },
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp),
                        )
                    } else {
                        Crossfade(
                            targetState = activeTab,
                            modifier = Modifier.fillMaxSize(),
                            label = "tab_crossfade",
                        ) { tab ->
                            when (tab) {
                                AppTab.MAP -> MapScreen(
                                    state = mapState,
                                    userLocation = gpsState.lastFix,
                                    hasLocationPermission = gpsState.hasPermission,
                                    isImmersive = isMapImmersive,
                                    onToggleImmersive = { isMapImmersive = !isMapImmersive },
                                    onRequestLocationPermission = requestLocationPrompt,
                                    onRequestLocationGranted = viewModel::refreshGpsPermissionAndStart,
                                    onAddPoint = viewModel::addMapPoint,
                                    onMovePoint = viewModel::moveMapPoint,
                                    onDeletePoint = viewModel::deleteMapPoint,
                                    onInsertMidpointAfter = viewModel::insertMapMidpointAfter,
                                    onNotifyMessage = viewModel::notifyMessage,
                                    onUndo = viewModel::undoMapPoint,
                                    onClear = viewModel::clearMapPoints,
                                    onModeChange = viewModel::setMapMode,
                                    onLayerChange = viewModel::setMapLayer,
                                    onUnitChange = viewModel::setMapUnit,
                                    onToggleLengths = viewModel::toggleMapLengths,
                                    onJumpToLocation = viewModel::moveMapCamera,
                                    onFitBounds = viewModel::fitMapToPolygon,
                                    onSave = viewModel::saveMapMeasurement,
                                    availableGroups = historyState.groups,
                                    onCreateGroup = viewModel::createGroup,
                                    onOpenSettings = {
                                        isMapImmersive = false
                                        viewModel.openSettings()
                                    },
                                )

                                AppTab.PLAN -> Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    PlanScreen(
                                        state = planState,
                                        onAddPoint = viewModel::addPlanPoint,
                                        onMovePoint = viewModel::movePlanPoint,
                                        onUndo = viewModel::undoPlanPoint,
                                        onClear = viewModel::clearPlanPoints,
                                        onModeChange = viewModel::setPlanMode,
                                        onUnitChange = viewModel::setPlanUnit,
                                        onGridStepChange = viewModel::setPlanGridStep,
                                        onToggleSnap = viewModel::togglePlanSnap,
                                        onToggleLengths = viewModel::togglePlanLengths,
                                        onToggleAngles = viewModel::togglePlanAngles,
                                        onSave = viewModel::savePlanMeasurement,
                                        availableGroups = historyState.groups,
                                        onCreateGroup = viewModel::createGroup,
                                        onOpenSettings = viewModel::openSettings,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .widthIn(max = 840.dp),
                                    )
                                }

                                AppTab.GPS -> Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    GpsScreen(
                                        state = gpsState,
                                        isPermanentlyDenied = isPermanentlyDenied,
                                        isMapFullscreen = isGpsFullscreenActive,
                                        onToggleMapFullscreen = { isGpsMapFullscreen = !isGpsMapFullscreen },
                                        onPermissionResult = {
                                            permissionCheckTick++
                                            viewModel.refreshGpsPermissionAndStart()
                                        },
                                        onMarkPermissionAsked = viewModel::markLocationPermissionAsked,
                                        onModeChange = viewModel::setGpsMode,
                                        onUnitChange = viewModel::setGpsUnit,
                                        onAutoStepChange = viewModel::setGpsAutoStep,
                                        onShowMapViewChange = { show ->
                                            if (!show) isGpsMapFullscreen = false
                                            viewModel.setGpsShowMapView(show)
                                        },
                                        onMapLayerChange = viewModel::setGpsMapLayer,
                                        onAddPoint = viewModel::addCurrentGpsPoint,
                                        onToggleTracking = viewModel::toggleGpsTracking,
                                        onUndo = viewModel::undoGpsPoint,
                                        onClear = viewModel::clearGpsPoints,
                                        onSave = viewModel::saveGpsMeasurement,
                                        availableGroups = historyState.groups,
                                        onCreateGroup = viewModel::createGroup,
                                        onMovePoint = viewModel::moveGpsPoint,
                                        onDeletePoint = viewModel::deleteGpsPoint,
                                        onNotifyMessage = viewModel::notifyMessage,
                                        onOpenSettings = {
                                            isGpsMapFullscreen = false
                                            viewModel.openSettings()
                                        },
                                        modifier = if (isGpsFullscreenActive) {
                                            Modifier.fillMaxSize()
                                        } else {
                                            Modifier
                                                .fillMaxSize()
                                                .widthIn(max = 840.dp)
                                        },
                                    )
                                }

                                AppTab.SHAPES -> Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    ShapesScreen(
                                        state = shapesState,
                                        onShowConverterChange = viewModel::setShapesShowConverter,
                                        onShapeSelected = viewModel::selectShape,
                                        onFieldValueChange = viewModel::updateShapeField,
                                        onInputUnitChange = viewModel::setShapeInputUnit,
                                        onOutputUnitChange = viewModel::setShapeOutputUnit,
                                        onConverterInputChange = viewModel::updateConverterInput,
                                        onConverterUnitChange = viewModel::setConverterUnit,
                                        onSaveShape = viewModel::saveShapeMeasurement,
                                        availableGroups = historyState.groups,
                                        onCreateGroup = viewModel::createGroup,
                                        onOpenSettings = viewModel::openSettings,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .widthIn(max = 840.dp),
                                    )
                                }

                                AppTab.HISTORY -> Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    HistoryScreen(
                                        state = historyState,
                                        onSearchChange = viewModel::setHistoryQuery,
                                        onFilterChange = viewModel::setHistoryFilter,
                                        onGroupFilterChange = viewModel::setHistoryGroupFilter,
                                        onPreferredUnitChange = viewModel::setHistoryUnit,
                                        onUpdateMeta = viewModel::updateMeasurementMeta,
                                        onDelete = viewModel::deleteMeasurement,
                                        onOpenOnPlan = viewModel::loadMeasurementIntoPlan,
                                        onOpenOnMap = viewModel::loadMeasurementIntoMap,
                                        onCreateGroup = viewModel::createGroup,
                                        onUpdateGroup = viewModel::updateGroup,
                                        onDeleteGroup = viewModel::deleteGroup,
                                        onAssignGroup = viewModel::assignMeasurementToGroup,
                                        onOpenSettings = viewModel::openSettings,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .widthIn(max = 840.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLocationDialog && !gpsState.hasPermission) {
        LocationPermissionDialog(
            isPermanentlyDenied = isPermanentlyDenied,
            onAllowClick = {
                viewModel.markLocationPermissionAsked()
                showLocationDialog = false
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ),
                )
            },
            onOpenSettingsClick = {
                showLocationDialog = false
                openAppSettings(context)
            },
            onDismiss = {
                showLocationDialog = false
                dismissedThisSession = true
            },
        )
    }
}

@Composable
private fun NavItemIcon(
    dest: NavDestination,
    selected: Boolean,
    historyCount: Int,
) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (historyCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary,
                ) {
                    Text(if (historyCount > 99) "99+" else historyCount.toString())
                }
            },
        ) {
            Icon(imageVector = icon, contentDescription = stringResource(dest.labelRes))
        }
    } else {
        Icon(imageVector = icon, contentDescription = stringResource(dest.labelRes))
    }
}
