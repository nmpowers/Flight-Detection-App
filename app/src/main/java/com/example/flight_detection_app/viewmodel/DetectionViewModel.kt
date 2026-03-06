package com.example.flight_detection_app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.flight_detection_app.model.DetectionState
import com.example.flight_detection_app.model.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DetectionViewModel(
    private val appSettings: AppSettings
) : ViewModel() {
    private val _uiState = MutableStateFlow(DetectionUIState())
    val uiState: StateFlow<DetectionUIState> = _uiState.asStateFlow()

    init {
        watchFlightState()
    }

    private fun watchFlightState(){
        viewModelScope.launch{
            appSettings.flyingFlow.collect {
                isCurrentlyFlying -> _uiState.update { it.copy(flying = isCurrentlyFlying)}
            }
        }

        viewModelScope.launch{
            appSettings.flightCounterFlow.collect {
                count -> _uiState.update { it.copy(flightCount = count)}
            }
        }

        viewModelScope.launch{
            DetectionState.takeoffDetected.collect{
                isRolling -> _uiState.update { it.copy(takeoffDetected = isRolling) }
            }
        }

        viewModelScope.launch{
            DetectionState.liftoffDetected.collect{
                    liftoffDetected -> _uiState.update { it.copy(liftoffDetected = liftoffDetected) }
            }
        }

        viewModelScope.launch{
            DetectionState.nearAirport.collect{
                    nearAirport -> _uiState.update { it.copy(nearAirport = nearAirport) }
            }
        }

        viewModelScope.launch{
            DetectionState.currentAcceleration.collect {
                accel -> _uiState.update {it.copy(acceleration = accel)}
            }
        }

        viewModelScope.launch{
            DetectionState.liveStatus.collect { newStatus ->
                _uiState.update { it.copy(status = newStatus)}
            }
        }

        viewModelScope.launch{
            DetectionState.accelData.collect { window ->
                _uiState.update { it.copy(accelData = window)}
            }
        }
    }

}