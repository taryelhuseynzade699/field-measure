package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppSettings
import com.example.domain.AppThemeMode
import com.example.domain.AreaUnit
import com.example.domain.MapLayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sahe_olcen_settings",
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
        val DEFAULT_AREA_UNIT = stringPreferencesKey("default_area_unit")
        val DEFAULT_MAP_LAYER = stringPreferencesKey("default_map_layer")
        val SHOW_EDGE_LENGTHS = booleanPreferencesKey("show_edge_lengths")
        val SHOW_INTERIOR_ANGLES = booleanPreferencesKey("show_interior_angles")
        val SNAP_TO_GRID = booleanPreferencesKey("snap_to_grid")
        val DEFAULT_GRID_STEP = doublePreferencesKey("default_grid_step")
        val GPS_AUTO_STEP = intPreferencesKey("gps_auto_step")
        val GPS_SHOW_MAP_VIEW = booleanPreferencesKey("gps_show_map_view")
        val LOCATION_PERMISSION_ASKED = booleanPreferencesKey("location_permission_asked")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { key ->
            AppThemeMode.entries.firstOrNull { it.name == key }
        } ?: AppThemeMode.SYSTEM

        val unit = prefs[Keys.DEFAULT_AREA_UNIT]?.let { key ->
            AreaUnit.entries.firstOrNull { it.name == key }
        } ?: AreaUnit.SOT

        val layer = prefs[Keys.DEFAULT_MAP_LAYER]?.let { key ->
            MapLayer.entries.firstOrNull { it.name == key }
        } ?: MapLayer.STREET

        AppSettings(
            themeMode = theme,
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: true,
            defaultAreaUnit = unit,
            defaultMapLayer = layer,
            showEdgeLengths = prefs[Keys.SHOW_EDGE_LENGTHS] ?: true,
            showInteriorAngles = prefs[Keys.SHOW_INTERIOR_ANGLES] ?: false,
            snapToGrid = prefs[Keys.SNAP_TO_GRID] ?: true,
            defaultGridStepMeters = prefs[Keys.DEFAULT_GRID_STEP] ?: 5.0,
            gpsAutoStepMeters = prefs[Keys.GPS_AUTO_STEP] ?: 5,
            gpsShowMapView = prefs[Keys.GPS_SHOW_MAP_VIEW] ?: true,
        )
    }

    val locationPermissionAskedFlow: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[Keys.LOCATION_PERMISSION_ASKED] ?: false
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DYNAMIC_COLOR_ENABLED] = enabled }
    }

    suspend fun setDefaultAreaUnit(unit: AreaUnit) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_AREA_UNIT] = unit.name }
    }

    suspend fun setDefaultMapLayer(layer: MapLayer) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_MAP_LAYER] = layer.name }
    }

    suspend fun setShowEdgeLengths(show: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_EDGE_LENGTHS] = show }
    }

    suspend fun setShowInteriorAngles(show: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_INTERIOR_ANGLES] = show }
    }

    suspend fun setSnapToGrid(snap: Boolean) {
        context.settingsDataStore.edit { it[Keys.SNAP_TO_GRID] = snap }
    }

    suspend fun setDefaultGridStep(stepMeters: Double) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_GRID_STEP] = stepMeters }
    }

    suspend fun setGpsAutoStep(meters: Int) {
        context.settingsDataStore.edit { it[Keys.GPS_AUTO_STEP] = meters }
    }

    suspend fun setGpsShowMapView(show: Boolean) {
        context.settingsDataStore.edit { it[Keys.GPS_SHOW_MAP_VIEW] = show }
    }

    suspend fun markLocationPermissionAsked() {
        context.settingsDataStore.edit { it[Keys.LOCATION_PERMISSION_ASKED] = true }
    }

    suspend fun resetDefaults() {
        context.settingsDataStore.edit { prefs ->
            val asked = prefs[Keys.LOCATION_PERMISSION_ASKED] ?: false
            prefs.clear()
            if (asked) {
                prefs[Keys.LOCATION_PERMISSION_ASKED] = true
            }
        }
    }
}
