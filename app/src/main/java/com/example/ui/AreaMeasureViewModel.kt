package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.MeasurementRepository
import com.example.data.SettingsRepository
import com.example.domain.AppSettings
import com.example.domain.AppThemeMode
import com.example.domain.AreaMath
import com.example.domain.AreaUnit
import com.example.domain.GeoPoint
import com.example.domain.GpsMode
import com.example.domain.GroupFilter
import com.example.domain.LengthUnit
import com.example.domain.MapLayer
import com.example.domain.MeasurementGroup
import com.example.domain.MeasurementMethod
import com.example.domain.PlanMode
import com.example.domain.Point2D
import com.example.domain.SavedMeasurement
import com.example.domain.ShapeCalculationResult
import com.example.domain.ShapeType
import com.example.location.GpsLocationTracker
import com.example.location.GpsSignalState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    MAP,
    PLAN,
    GPS,
    SHAPES,
    HISTORY,
}

data class MapUiState(
    val points: List<GeoPoint> = emptyList(),
    val mode: PlanMode = PlanMode.AREA,
    val layer: MapLayer = MapLayer.STREET,
    val selectedUnit: AreaUnit = AreaUnit.SOT,
    val showLengths: Boolean = true,
    val cameraCenter: GeoPoint = GeoPoint(40.4093, 49.8671),
    val cameraZoom: Double = 14.5,
    val cameraCommandId: Long = 0L,
    val fitBoundsCommandId: Long = 0L,
) {
    val isClosed: Boolean get() = mode == PlanMode.AREA && points.size >= 3
    val edgeLengths: List<Double>
        get() = AreaMath.computeGeoEdgeLengths(points, closed = mode == PlanMode.AREA)
    val areaSqMeters: Double
        get() = if (mode == PlanMode.AREA) AreaMath.computeGeoPolygonAreaSqM(points) else 0.0
    val perimeterMeters: Double
        get() = edgeLengths.sum()
}

data class PlanUiState(
    val points: List<Point2D> = emptyList(),
    val mode: PlanMode = PlanMode.AREA,
    val selectedUnit: AreaUnit = AreaUnit.SQ_METER,
    val gridStepMeters: Double = 5.0,
    val snapToGrid: Boolean = true,
    val showLengths: Boolean = true,
    val showAngles: Boolean = false,
) {
    val isClosed: Boolean get() = mode == PlanMode.AREA && points.size >= 3
    val edgeLengths: List<Double>
        get() = AreaMath.computeEdgeLengths(points, closed = mode == PlanMode.AREA)
    val areaSqMeters: Double
        get() = if (mode == PlanMode.AREA) AreaMath.computePolygonAreaSqM(points) else 0.0
    val perimeterMeters: Double
        get() = edgeLengths.sum()
    val interiorAngles: List<Double>
        get() = if (isClosed) AreaMath.computeInteriorAngles(points) else emptyList()
}

data class GpsUiState(
    val hasPermission: Boolean = false,
    val signalState: GpsSignalState = GpsSignalState.WaitingForFix,
    val lastFix: GeoPoint? = null,
    val recordedPoints: List<GeoPoint> = emptyList(),
    val mode: GpsMode = GpsMode.PIN,
    val isTracking: Boolean = false,
    val autoStepMeters: Int = 5,
    val selectedUnit: AreaUnit = AreaUnit.SOT,
    val showMapView: Boolean = true,
    val mapLayer: MapLayer = MapLayer.STREET,
) {
    val projectedPoints: List<Point2D>
        get() = AreaMath.projectGeoPointsToMeters(recordedPoints)
    val edgeLengths: List<Double>
        get() = AreaMath.computeGeoEdgeLengths(recordedPoints, closed = true)
    val areaSqMeters: Double
        get() = AreaMath.computeGeoPolygonAreaSqM(recordedPoints)
    val perimeterMeters: Double
        get() = edgeLengths.sum()
}

data class ShapesUiState(
    val showConverter: Boolean = false,
    val selectedShape: ShapeType = ShapeType.RECTANGLE,
    val fieldValues: Map<String, String> = ShapeType.RECTANGLE.fields.associate {
        it.key to it.defaultValue
    },
    val inputUnit: LengthUnit = LengthUnit.METER,
    val outputUnit: AreaUnit = AreaUnit.SQ_METER,
    val converterInput: String = "100",
    val converterUnit: AreaUnit = AreaUnit.SQ_METER,
) {
    val calculation: ShapeCalculationResult
        get() = AreaMath.computeShape(selectedShape, fieldValues, inputUnit)

    val converterSqMeters: Double
        get() {
            val raw = AreaMath.parseNonNegativeDouble(converterInput) ?: return 0.0
            return raw * converterUnit.toSqMeters
        }
}

data class HistoryUiState(
    val allItems: List<SavedMeasurement> = emptyList(),
    val filteredItems: List<SavedMeasurement> = emptyList(),
    val groups: List<MeasurementGroup> = emptyList(),
    val groupCounts: Map<Long, Int> = emptyMap(),
    val ungroupedCount: Int = 0,
    val selectedGroupFilter: GroupFilter = GroupFilter.All,
    val searchQuery: String = "",
    val selectedFilter: MeasurementMethod? = null,
    val preferredUnit: AreaUnit = AreaUnit.SQ_METER,
    val totalAreaSqMeters: Double = 0.0,
)

sealed interface UiEvent {
    data class ShowMessage(val message: String, val undoMeasurement: SavedMeasurement? = null) : UiEvent
    data object NavigateToPlan : UiEvent
}

class AreaMeasureViewModel(
    private val repository: MeasurementRepository,
    private val settingsRepository: SettingsRepository,
    private val locationTracker: GpsLocationTracker,
) : ViewModel() {

    private val _activeTab = MutableStateFlow(AppTab.MAP)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    val settingsState: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppSettings(),
    )

    val locationPermissionAsked: StateFlow<Boolean> =
        settingsRepository.locationPermissionAskedFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = false,
        )

    private val _mapState = MutableStateFlow(MapUiState())
    val mapState: StateFlow<MapUiState> = _mapState.asStateFlow()

    private val _planState = MutableStateFlow(PlanUiState())
    val planState: StateFlow<PlanUiState> = _planState.asStateFlow()

    private val _gpsState = MutableStateFlow(
        GpsUiState(hasPermission = locationTracker.hasLocationPermission()),
    )
    val gpsState: StateFlow<GpsUiState> = _gpsState.asStateFlow()

    private val _shapesState = MutableStateFlow(ShapesUiState())
    val shapesState: StateFlow<ShapesUiState> = _shapesState.asStateFlow()

    private val _historyQuery = MutableStateFlow("")
    private val _historyFilter = MutableStateFlow<MeasurementMethod?>(null)
    private val _historyGroupFilter = MutableStateFlow<GroupFilter>(GroupFilter.All)
    private val _historyUnit = MutableStateFlow(AreaUnit.SQ_METER)

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private var gpsJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = settingsRepository.settingsFlow.first()
            applySettingsToScreens(saved)
        }
    }

    private fun applySettingsToScreens(settings: AppSettings) {
        _mapState.update {
            it.copy(
                selectedUnit = settings.defaultAreaUnit,
                layer = settings.defaultMapLayer,
                showLengths = settings.showEdgeLengths,
            )
        }
        _planState.update {
            it.copy(
                selectedUnit = settings.defaultAreaUnit,
                gridStepMeters = settings.defaultGridStepMeters,
                snapToGrid = settings.snapToGrid,
                showLengths = settings.showEdgeLengths,
                showAngles = settings.showInteriorAngles,
            )
        }
        _gpsState.update {
            it.copy(
                selectedUnit = settings.defaultAreaUnit,
                autoStepMeters = settings.gpsAutoStepMeters,
                showMapView = settings.gpsShowMapView,
                mapLayer = settings.defaultMapLayer,
            )
        }
        _shapesState.update {
            it.copy(
                outputUnit = settings.defaultAreaUnit,
                converterUnit = settings.defaultAreaUnit,
            )
        }
        _historyUnit.value = settings.defaultAreaUnit
    }

    fun openSettings() {
        _showSettings.value = true
    }

    fun closeSettings() {
        _showSettings.value = false
    }

    fun updateThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun updateDynamicColorEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDynamicColorEnabled(enabled) }
    }

    fun markLocationPermissionAsked() {
        viewModelScope.launch { settingsRepository.markLocationPermissionAsked() }
    }

    fun updateDefaultAreaUnit(unit: AreaUnit) {
        _mapState.update { it.copy(selectedUnit = unit) }
        _planState.update { it.copy(selectedUnit = unit) }
        _gpsState.update { it.copy(selectedUnit = unit) }
        _shapesState.update { it.copy(outputUnit = unit, converterUnit = unit) }
        _historyUnit.value = unit
        viewModelScope.launch { settingsRepository.setDefaultAreaUnit(unit) }
    }

    fun updateDefaultMapLayer(layer: MapLayer) {
        _mapState.update { it.copy(layer = layer) }
        _gpsState.update { it.copy(mapLayer = layer) }
        viewModelScope.launch { settingsRepository.setDefaultMapLayer(layer) }
    }

    fun updateShowEdgeLengths(show: Boolean) {
        _mapState.update { it.copy(showLengths = show) }
        _planState.update { it.copy(showLengths = show) }
        viewModelScope.launch { settingsRepository.setShowEdgeLengths(show) }
    }

    fun updateShowInteriorAngles(show: Boolean) {
        _planState.update { it.copy(showAngles = show) }
        viewModelScope.launch { settingsRepository.setShowInteriorAngles(show) }
    }

    fun updateSnapToGrid(snap: Boolean) {
        _planState.update { it.copy(snapToGrid = snap) }
        viewModelScope.launch { settingsRepository.setSnapToGrid(snap) }
    }

    fun updateDefaultGridStep(stepMeters: Double) {
        _planState.update { it.copy(gridStepMeters = stepMeters) }
        viewModelScope.launch { settingsRepository.setDefaultGridStep(stepMeters) }
    }

    fun updateGpsAutoStepSetting(meters: Int) {
        _gpsState.update { it.copy(autoStepMeters = meters) }
        viewModelScope.launch { settingsRepository.setGpsAutoStep(meters) }
    }

    fun updateGpsShowMapViewSetting(show: Boolean) {
        _gpsState.update { it.copy(showMapView = show) }
        viewModelScope.launch { settingsRepository.setGpsShowMapView(show) }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.deleteAll()
            _events.emit(UiEvent.ShowMessage("Bütün tarixçə silindi"))
        }
    }

    fun resetSettingsToDefaults() {
        viewModelScope.launch {
            settingsRepository.resetDefaults()
            applySettingsToScreens(AppSettings())
            _events.emit(UiEvent.ShowMessage("Parametrlər ilkin vəziyyətə qaytarıldı"))
        }
    }

    fun notifyMessage(message: String) {
        viewModelScope.launch {
            _events.emit(UiEvent.ShowMessage(message))
        }
    }

    private val historyFiltersFlow = combine(
        _historyQuery,
        _historyFilter,
        _historyGroupFilter,
        _historyUnit,
    ) { query, methodFilter, groupFilter, unit ->
        HistoryFilterParams(query, methodFilter, groupFilter, unit)
    }

    val historyState: StateFlow<HistoryUiState> = combine(
        repository.allMeasurements,
        repository.allGroups,
        historyFiltersFlow,
    ) { items, groups, params ->
        val validGroupIds = groups.map { it.id }.toSet()
        val effectiveGroupFilter = when (val gf = params.groupFilter) {
            is GroupFilter.ByGroup -> if (gf.groupId in validGroupIds) gf else GroupFilter.All
            else -> gf
        }
        val groupNameById = groups.associate { it.id to it.name.lowercase() }
        val groupCounts = items
            .mapNotNull { it.groupId }
            .filter { it in validGroupIds }
            .groupingBy { it }
            .eachCount()
        val ungroupedCount = items.count { it.groupId == null || it.groupId !in validGroupIds }

        val groupScopedItems = when (effectiveGroupFilter) {
            GroupFilter.All -> items
            GroupFilter.Ungrouped -> items.filter { it.groupId == null || it.groupId !in validGroupIds }
            is GroupFilter.ByGroup -> items.filter { it.groupId == effectiveGroupFilter.groupId }
        }

        val trimmed = params.query.trim().lowercase()
        val filtered = groupScopedItems.filter { item ->
            val matchMethod = params.methodFilter == null || item.method == params.methodFilter
            val gName = item.groupId?.let { groupNameById[it] }.orEmpty()
            val matchQuery = trimmed.isEmpty() ||
                item.name.lowercase().contains(trimmed) ||
                item.note.lowercase().contains(trimmed) ||
                gName.contains(trimmed)
            matchMethod && matchQuery
        }

        HistoryUiState(
            allItems = items,
            filteredItems = filtered,
            groups = groups,
            groupCounts = groupCounts,
            ungroupedCount = ungroupedCount,
            selectedGroupFilter = effectiveGroupFilter,
            searchQuery = params.query,
            selectedFilter = params.methodFilter,
            preferredUnit = params.unit,
            totalAreaSqMeters = groupScopedItems.filter { it.isClosedPolygon }.sumOf { it.areaSqMeters },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HistoryUiState(),
    )

    private data class HistoryFilterParams(
        val query: String,
        val methodFilter: MeasurementMethod?,
        val groupFilter: GroupFilter,
        val unit: AreaUnit,
    )

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
        if (tab == AppTab.GPS || (tab == AppTab.MAP && locationTracker.hasLocationPermission())) {
            refreshGpsPermissionAndStart()
        }
    }

    // --- Map actions ---

    fun addMapPoint(point: GeoPoint) {
        _mapState.update { it.copy(points = it.points + point) }
    }

    fun moveMapPoint(index: Int, point: GeoPoint) {
        _mapState.update { state ->
            if (index !in state.points.indices) return@update state
            val updated = state.points.toMutableList().apply { set(index, point) }
            state.copy(points = updated)
        }
    }

    fun deleteMapPoint(index: Int) {
        _mapState.update { state ->
            if (index !in state.points.indices) return@update state
            val updated = state.points.toMutableList().apply { removeAt(index) }
            state.copy(points = updated)
        }
    }

    fun insertMapMidpointAfter(index: Int): Int? {
        var insertedIndex: Int? = null
        _mapState.update { state ->
            if (index !in state.points.indices || state.points.size < 2) return@update state
            val isClosed = state.mode == PlanMode.AREA && state.points.size >= 3
            val nextIdx = if (isClosed) {
                (index + 1) % state.points.size
            } else {
                if (index >= state.points.lastIndex) return@update state
                index + 1
            }
            val a = state.points[index]
            val b = state.points[nextIdx]
            val midpoint = GeoPoint(
                latitude = (a.latitude + b.latitude) / 2.0,
                longitude = (a.longitude + b.longitude) / 2.0,
            )
            val insertPos = (index + 1).coerceAtMost(state.points.size)
            val updated = state.points.toMutableList().apply { add(insertPos, midpoint) }
            insertedIndex = insertPos
            state.copy(points = updated)
        }
        return insertedIndex
    }

    fun undoMapPoint() {
        _mapState.update { state ->
            if (state.points.isEmpty()) state else state.copy(points = state.points.dropLast(1))
        }
    }

    fun clearMapPoints() {
        _mapState.update { it.copy(points = emptyList()) }
    }

    fun setMapMode(mode: PlanMode) {
        _mapState.update { it.copy(mode = mode) }
    }

    fun setMapLayer(layer: MapLayer) {
        _mapState.update { it.copy(layer = layer) }
    }

    fun setMapUnit(unit: AreaUnit) {
        _mapState.update { it.copy(selectedUnit = unit) }
    }

    fun toggleMapLengths() {
        _mapState.update { it.copy(showLengths = !it.showLengths) }
    }

    fun moveMapCamera(center: GeoPoint, zoom: Double = 15.5) {
        _mapState.update {
            it.copy(
                cameraCenter = center,
                cameraZoom = zoom,
                cameraCommandId = it.cameraCommandId + 1L,
            )
        }
    }

    fun fitMapToPolygon() {
        _mapState.update {
            if (it.points.isEmpty()) it else it.copy(fitBoundsCommandId = it.fitBoundsCommandId + 1L)
        }
    }

    fun saveMapMeasurement(name: String, note: String, groupId: Long? = null) {
        val state = _mapState.value
        val isClosed = state.mode == PlanMode.AREA && state.points.size >= 3
        val minPts = if (state.mode == PlanMode.AREA) 3 else 2
        if (state.points.size < minPts) return

        viewModelScope.launch {
            repository.save(
                SavedMeasurement(
                    name = name,
                    note = note,
                    method = MeasurementMethod.MAP,
                    areaSqMeters = if (isClosed) state.areaSqMeters else 0.0,
                    perimeterMeters = state.perimeterMeters,
                    isClosedPolygon = isClosed,
                    planPoints = AreaMath.projectGeoPointsToMeters(state.points),
                    gpsPoints = state.points,
                    sideLengthsMeters = state.edgeLengths,
                    groupId = groupId,
                ),
            )
            _events.emit(UiEvent.ShowMessage("Xəritə ölçməsi tarixçəyə əlavə edildi"))
        }
    }

    fun loadMeasurementIntoMap(measurement: SavedMeasurement) {
        if (measurement.gpsPoints.isEmpty()) return
        _mapState.update {
            it.copy(
                points = measurement.gpsPoints,
                mode = if (measurement.isClosedPolygon) PlanMode.AREA else PlanMode.DISTANCE,
                fitBoundsCommandId = it.fitBoundsCommandId + 1L,
            )
        }
        _activeTab.value = AppTab.MAP
    }

    // --- Plan actions ---

    fun addPlanPoint(point: Point2D) {
        _planState.update { state ->
            val finalPt = if (state.snapToGrid) {
                val step = state.gridStepMeters
                Point2D(
                    x = kotlin.math.round(point.x / step) * step,
                    y = kotlin.math.round(point.y / step) * step,
                )
            } else {
                point
            }
            state.copy(points = state.points + finalPt)
        }
    }

    fun movePlanPoint(index: Int, point: Point2D) {
        _planState.update { state ->
            if (index !in state.points.indices) return@update state
            val finalPt = if (state.snapToGrid) {
                val step = state.gridStepMeters
                Point2D(
                    x = kotlin.math.round(point.x / step) * step,
                    y = kotlin.math.round(point.y / step) * step,
                )
            } else {
                point
            }
            val updated = state.points.toMutableList().apply { set(index, finalPt) }
            state.copy(points = updated)
        }
    }

    fun undoPlanPoint() {
        _planState.update { state ->
            if (state.points.isEmpty()) state else state.copy(points = state.points.dropLast(1))
        }
    }

    fun clearPlanPoints() {
        _planState.update { it.copy(points = emptyList()) }
    }

    fun setPlanMode(mode: PlanMode) {
        _planState.update { it.copy(mode = mode) }
    }

    fun setPlanUnit(unit: AreaUnit) {
        _planState.update { it.copy(selectedUnit = unit) }
    }

    fun setPlanGridStep(stepMeters: Double) {
        _planState.update { it.copy(gridStepMeters = stepMeters) }
    }

    fun togglePlanSnap() {
        _planState.update { it.copy(snapToGrid = !it.snapToGrid) }
    }

    fun togglePlanLengths() {
        _planState.update { it.copy(showLengths = !it.showLengths) }
    }

    fun togglePlanAngles() {
        _planState.update { it.copy(showAngles = !it.showAngles) }
    }

    fun savePlanMeasurement(name: String, note: String, groupId: Long? = null) {
        val state = _planState.value
        val isClosed = state.mode == PlanMode.AREA && state.points.size >= 3
        val minPts = if (state.mode == PlanMode.AREA) 3 else 2
        if (state.points.size < minPts) return

        viewModelScope.launch {
            repository.save(
                SavedMeasurement(
                    name = name,
                    note = note,
                    method = MeasurementMethod.PLAN,
                    areaSqMeters = if (isClosed) state.areaSqMeters else 0.0,
                    perimeterMeters = state.perimeterMeters,
                    isClosedPolygon = isClosed,
                    planPoints = state.points,
                    sideLengthsMeters = state.edgeLengths,
                    groupId = groupId,
                ),
            )
            _events.emit(UiEvent.ShowMessage("Ölçmə tarixçəyə əlavə edildi"))
        }
    }

    fun loadMeasurementIntoPlan(measurement: SavedMeasurement) {
        val pts = when {
            measurement.planPoints.isNotEmpty() -> measurement.planPoints
            measurement.gpsPoints.isNotEmpty() -> AreaMath.projectGeoPointsToMeters(measurement.gpsPoints)
            else -> emptyList()
        }
        if (pts.isEmpty()) return
        _planState.update {
            it.copy(
                points = pts,
                mode = if (measurement.isClosedPolygon) PlanMode.AREA else PlanMode.DISTANCE,
                snapToGrid = false,
            )
        }
        _activeTab.value = AppTab.PLAN
        viewModelScope.launch { _events.emit(UiEvent.NavigateToPlan) }
    }

    // --- GPS actions ---

    fun refreshGpsPermissionAndStart() {
        val granted = locationTracker.hasLocationPermission()
        val providerEnabled = granted && locationTracker.isLocationEnabled()
        val currentState = _gpsState.value

        if (granted && providerEnabled && gpsJob?.isActive == true &&
            currentState.hasPermission && currentState.signalState !is GpsSignalState.ProviderDisabled &&
            currentState.signalState !is GpsSignalState.PermissionRequired
        ) {
            return
        }

        _gpsState.update {
            it.copy(
                hasPermission = granted,
                signalState = if (granted) {
                    if (providerEnabled) {
                        if (it.lastFix != null) GpsSignalState.Fix(it.lastFix) else GpsSignalState.WaitingForFix
                    } else {
                        GpsSignalState.ProviderDisabled
                    }
                } else {
                    GpsSignalState.PermissionRequired
                },
            )
        }
        if (granted) {
            startLocationUpdates()
        } else {
            stopLocationUpdates()
        }
    }

    private fun startLocationUpdates() {
        gpsJob?.cancel()
        gpsJob = viewModelScope.launch {
            locationTracker.observeLocationUpdates().collect { signal ->
                _gpsState.update { current ->
                    val newFix = (signal as? GpsSignalState.Fix)?.point ?: current.lastFix
                    var updatedPoints = current.recordedPoints
                    if (current.isTracking && current.mode == GpsMode.AUTO_TRACK && signal is GpsSignalState.Fix) {
                        val last = current.recordedPoints.lastOrNull()
                        if (last == null || AreaMath.haversineMeters(last, signal.point) >= current.autoStepMeters) {
                            updatedPoints = current.recordedPoints + signal.point
                        }
                    }
                    current.copy(
                        signalState = signal,
                        lastFix = newFix,
                        recordedPoints = updatedPoints,
                    )
                }
            }
        }
    }

    private fun stopLocationUpdates() {
        gpsJob?.cancel()
        gpsJob = null
    }

    fun setGpsMode(mode: GpsMode) {
        _gpsState.update {
            it.copy(
                mode = mode,
                isTracking = if (mode == GpsMode.PIN) false else it.isTracking,
            )
        }
    }

    fun setGpsUnit(unit: AreaUnit) {
        _gpsState.update { it.copy(selectedUnit = unit) }
    }

    fun setGpsAutoStep(meters: Int) {
        _gpsState.update { it.copy(autoStepMeters = meters) }
    }

    fun setGpsShowMapView(showMap: Boolean) {
        _gpsState.update { it.copy(showMapView = showMap) }
    }

    fun setGpsMapLayer(layer: MapLayer) {
        _gpsState.update { it.copy(mapLayer = layer) }
    }

    fun toggleGpsTracking() {
        _gpsState.update { state ->
            val nextTracking = !state.isTracking
            val updatedPts = if (nextTracking && state.lastFix != null) {
                val last = state.recordedPoints.lastOrNull()
                if (last == null || AreaMath.haversineMeters(last, state.lastFix) >= 0.5) {
                    state.recordedPoints + state.lastFix
                } else {
                    state.recordedPoints
                }
            } else {
                state.recordedPoints
            }
            state.copy(isTracking = nextTracking, recordedPoints = updatedPts)
        }
    }

    fun addCurrentGpsPoint() {
        val fix = _gpsState.value.lastFix ?: return
        _gpsState.update { it.copy(recordedPoints = it.recordedPoints + fix) }
    }

    fun undoGpsPoint() {
        _gpsState.update { state ->
            if (state.recordedPoints.isEmpty()) state else state.copy(recordedPoints = state.recordedPoints.dropLast(1))
        }
    }

    fun moveGpsPoint(index: Int, point: GeoPoint) {
        _gpsState.update { state ->
            if (index !in state.recordedPoints.indices) return@update state
            val updated = state.recordedPoints.toMutableList().apply { set(index, point) }
            state.copy(recordedPoints = updated)
        }
    }

    fun deleteGpsPoint(index: Int) {
        _gpsState.update { state ->
            if (index !in state.recordedPoints.indices) return@update state
            val updated = state.recordedPoints.toMutableList().apply { removeAt(index) }
            state.copy(recordedPoints = updated)
        }
    }

    fun clearGpsPoints() {
        _gpsState.update { it.copy(recordedPoints = emptyList(), isTracking = false) }
    }

    fun saveGpsMeasurement(name: String, note: String, groupId: Long? = null) {
        val state = _gpsState.value
        if (state.recordedPoints.size < 3) return
        viewModelScope.launch {
            repository.save(
                SavedMeasurement(
                    name = name,
                    note = note,
                    method = MeasurementMethod.GPS,
                    areaSqMeters = state.areaSqMeters,
                    perimeterMeters = state.perimeterMeters,
                    isClosedPolygon = true,
                    planPoints = state.projectedPoints,
                    gpsPoints = state.recordedPoints,
                    sideLengthsMeters = state.edgeLengths,
                    groupId = groupId,
                ),
            )
            _events.emit(UiEvent.ShowMessage("GPS ölçməsi tarixçəyə əlavə edildi"))
        }
    }

    // --- Shapes & Converter actions ---

    fun setShapesShowConverter(show: Boolean) {
        _shapesState.update { it.copy(showConverter = show) }
    }

    fun selectShape(shape: ShapeType) {
        _shapesState.update {
            it.copy(
                selectedShape = shape,
                fieldValues = shape.fields.associate { field -> field.key to field.defaultValue },
            )
        }
    }

    fun updateShapeField(key: String, value: String) {
        val cleaned = value.filter { it.isDigit() || it == '.' || it == ',' }
        if (cleaned.count { it == '.' || it == ',' } > 1) return
        _shapesState.update { state ->
            state.copy(fieldValues = state.fieldValues + (key to cleaned))
        }
    }

    fun setShapeInputUnit(unit: LengthUnit) {
        _shapesState.update { it.copy(inputUnit = unit) }
    }

    fun setShapeOutputUnit(unit: AreaUnit) {
        _shapesState.update { it.copy(outputUnit = unit) }
    }

    fun updateConverterInput(raw: String) {
        val cleaned = raw.filter { it.isDigit() || it == '.' || it == ',' }
        if (cleaned.count { it == '.' || it == ',' } > 1) return
        _shapesState.update { it.copy(converterInput = cleaned) }
    }

    fun setConverterUnit(unit: AreaUnit) {
        _shapesState.update { it.copy(converterUnit = unit) }
    }

    fun saveShapeMeasurement(name: String, note: String, groupId: Long? = null) {
        val state = _shapesState.value
        val calc = state.calculation as? ShapeCalculationResult.Valid ?: return
        val sides = AreaMath.computeEdgeLengths(calc.previewPoints, closed = true)
        viewModelScope.launch {
            repository.save(
                SavedMeasurement(
                    name = name,
                    note = note,
                    method = MeasurementMethod.SHAPE,
                    shapeType = state.selectedShape,
                    areaSqMeters = calc.areaSqMeters,
                    perimeterMeters = calc.perimeterMeters,
                    isClosedPolygon = true,
                    planPoints = calc.previewPoints,
                    sideLengthsMeters = if (sides.size <= 12) sides else emptyList(),
                    groupId = groupId,
                ),
            )
            _events.emit(UiEvent.ShowMessage("Fiqur ölçməsi tarixçəyə əlavə edildi"))
        }
    }

    // --- History actions ---

    fun setHistoryQuery(query: String) {
        _historyQuery.value = query
    }

    fun setHistoryFilter(filter: MeasurementMethod?) {
        _historyFilter.value = filter
    }

    fun setHistoryUnit(unit: AreaUnit) {
        _historyUnit.value = unit
    }

    fun setHistoryGroupFilter(filter: GroupFilter) {
        _historyGroupFilter.value = filter
    }

    fun createGroup(name: String, colorIndex: Int) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.createGroup(trimmed, colorIndex)
            _events.emit(UiEvent.ShowMessage("Qrup yaradıldı"))
        }
    }

    fun updateGroup(group: MeasurementGroup, name: String, colorIndex: Int) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateGroup(group.copy(name = trimmed, colorIndex = colorIndex))
            _events.emit(UiEvent.ShowMessage("Qrup yeniləndi"))
        }
    }

    fun deleteGroup(group: MeasurementGroup) {
        viewModelScope.launch {
            repository.deleteGroupAndUngroup(group.id)
            if (_historyGroupFilter.value == GroupFilter.ByGroup(group.id)) {
                _historyGroupFilter.value = GroupFilter.All
            }
            _events.emit(UiEvent.ShowMessage("Qrup silindi"))
        }
    }

    fun assignMeasurementToGroup(item: SavedMeasurement, groupId: Long?) {
        viewModelScope.launch {
            repository.assignGroup(item.id, groupId)
            _events.emit(UiEvent.ShowMessage("Qrup dəyişdirildi"))
        }
    }

    fun updateMeasurementMeta(item: SavedMeasurement, name: String, note: String, groupId: Long? = item.groupId) {
        viewModelScope.launch {
            repository.update(item.copy(name = name, note = note, groupId = groupId))
            _events.emit(UiEvent.ShowMessage("Ölçmə yeniləndi"))
        }
    }

    fun deleteMeasurement(item: SavedMeasurement) {
        viewModelScope.launch {
            repository.deleteById(item.id)
            _events.emit(
                UiEvent.ShowMessage(
                    message = "Ölçmə silindi",
                    undoMeasurement = item,
                ),
            )
        }
    }

    fun restoreMeasurement(item: SavedMeasurement) {
        viewModelScope.launch {
            repository.save(item.copy(id = 0L))
        }
    }

    override fun onCleared() {
        stopLocationUpdates()
        super.onCleared()
    }

    class Factory(
        private val repository: MeasurementRepository,
        private val settingsRepository: SettingsRepository,
        private val locationTracker: GpsLocationTracker,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AreaMeasureViewModel(repository, settingsRepository, locationTracker) as T
        }
    }
}
