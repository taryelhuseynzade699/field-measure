package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDatabase
import com.example.data.MeasurementRepository
import com.example.data.SettingsRepository
import com.example.domain.AppThemeMode
import com.example.location.GpsLocationTracker
import com.example.ui.AreaMeasureViewModel
import com.example.ui.SaheOlcenApp
import com.example.ui.theme.SaheOlcenTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getInstance(applicationContext)
        val repository = MeasurementRepository(database.measurementDao())
        val settingsRepository = SettingsRepository(applicationContext)
        val locationTracker = GpsLocationTracker(applicationContext)

        setContent {
            val viewModel: AreaMeasureViewModel = viewModel(
                factory = AreaMeasureViewModel.Factory(
                    repository = repository,
                    settingsRepository = settingsRepository,
                    locationTracker = locationTracker,
                ),
            )
            val settings by viewModel.settingsState.collectAsStateWithLifecycle()
            val darkTheme = when (settings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            SaheOlcenTheme(
                darkTheme = darkTheme,
                dynamicColor = settings.dynamicColorEnabled,
            ) {
                SaheOlcenApp(viewModel = viewModel)
            }
        }
    }
}
