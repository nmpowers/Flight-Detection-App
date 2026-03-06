package com.example.flight_detection_app.model

import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.flow.MutableStateFlow

object DetectionState {
    val currentAcceleration = MutableStateFlow(0f)
    val currentVariance = MutableStateFlow(0f)
    val takeoffDetected = MutableStateFlow(false)
    val liveStatus = MutableStateFlow("Analyzing for takeoff...")
    val startTestSimulation = MutableStateFlow(false); // for triggering the test button
    val accelData = MutableStateFlow<List<Float>>(emptyList())
}