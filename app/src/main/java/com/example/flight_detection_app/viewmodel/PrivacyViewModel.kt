package com.example.flight_detection_app.viewmodel

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PrivacyUiState(
    val isLocationGranted: Boolean = false,
    val isNotificationsGranted: Boolean = false,
    val isWriteSettingsGranted: Boolean = false
)

class PrivacyViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(PrivacyUiState())
    val uiState: StateFlow<PrivacyUiState> = _uiState.asStateFlow()

    init {
        updatePermissions()
    }

    // Check whether permissions were granted and update the uiState to reflect that
    fun updatePermissions() {
        val context = getApplication<Application>().applicationContext
        
        val locationGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val writeSettingsGranted = Settings.System.canWrite(context)

        _uiState.update {
            it.copy(
                isLocationGranted = locationGranted,
                isNotificationsGranted = notificationsGranted,
                isWriteSettingsGranted = writeSettingsGranted
            )
        }
    }
}
