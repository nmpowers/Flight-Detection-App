package com.example.flight_detection_app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.flight_detection_app.model.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    }

    fun setDarkMode(darkMode: Boolean) {
        viewModelScope.launch {
            appSettings.setDarkMode(darkMode)
        }
        _uiState.value = _uiState.value.copy (darkMode = darkMode)
    }

    fun resetFlightCounter() {
        viewModelScope.launch {
            appSettings.resetFlyCounter()
        }
    }
}