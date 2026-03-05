package com.example.flight_detection_app.viewmodel

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.flight_detection_app.model.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import androidx.core.net.toUri

class SettingsViewModel(
    private val appSettings: AppSettings
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUIState())
    val uiState: StateFlow<SettingsUIState> = _uiState.asStateFlow()


    init {
        watchSettingsState()
    }

    private fun watchSettingsState(){
        viewModelScope.launch{
            appSettings.darkModeFlow.collect {
                isDarkModeEnabled -> _uiState.update { it.copy(darkMode = isDarkModeEnabled)}
            }
        }

        viewModelScope.launch{
            appSettings.lowerBrightnessFlow.collect {
                isLowerBrightnessEnabled -> _uiState.update { it.copy(lowerBrightness = isLowerBrightnessEnabled)}
            }
        }
    }

    fun setDarkMode(darkMode: Boolean) {
        viewModelScope.launch {
            appSettings.setDarkMode(darkMode)
        }
    }

    fun resetFlightCounter() {
        viewModelScope.launch {
            appSettings.resetFlyCounter()
        }
    }

    fun setLowerBrightness(context: Context, enabled: Boolean) {
        // Permission to write settings can't be requested on launch, so check here and ask for
        // permission if not granted yet.
        if (Settings.System.canWrite(context)) {
            viewModelScope.launch {
                appSettings.setLowerBrightness(enabled)
            }
        } else {
            // Sends the user to the settings activity to grant the permission
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
            intent.setData(("package:" + context.packageName).toUri())
            context.startActivity(intent)
        }
    }
}
