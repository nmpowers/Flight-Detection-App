package com.example.flight_detection_app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.flight_detection_app.model.DetectionState
import com.example.flight_detection_app.model.appSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DetectionViewModel(
    private val appSettings: appSettings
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

                if(isCurrentlyFlying){
                    _uiState.update { it.copy(status = "Flying detected, looks like you just took off!") }
                }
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
            DetectionState.currentAcceleration.collect {
                accel -> _uiState.update {it.copy(acceleration = accel)}
            }
        }
    }

}