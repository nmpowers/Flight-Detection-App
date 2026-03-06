package com.example.flight_detection_app.viewmodel

data class DetectionUIState (
    val flying: Boolean = false,
    val acceleration: Float = 0f,
    val pressure: Float = 0f,
    val takeoffDetected: Boolean = false,
    val nearAirport: Boolean = false,
    val liftoffDetected: Boolean = false,
    val flightCount: Int = 0,
    val status: String = "Detecting...",
    val accelData: List<Float> = emptyList()
)