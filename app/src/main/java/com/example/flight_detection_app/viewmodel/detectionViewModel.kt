package com.example.flight_detection_app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.flight_detection_app.model.PhysicalSensors
import com.example.flight_detection_app.model.Sample
import com.example.flight_detection_app.model.VirtualSensors
import com.example.flight_detection_app.model.detectionMath
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class detectionViewModel(
    private val physSensors: PhysicalSensors,
    private val virtSensors: VirtualSensors
) : ViewModel() {
    private val _uiState = MutableStateFlow(DetectionUIState())
    val uiState: StateFlow<DetectionUIState> = _uiState.asStateFlow()

    private var monitorCoroutine: kotlinx.coroutines.Job? = null

    // detection thresholds needed from the flyDetect paper
    private val WINDOW_10S = 10_000_000_000L // 10 second window for analyzation
    private val TAKEOFF_ROLL_LOW = 9.95f
    private val TAKEOFF_ROLL_HIGH = 10.42f
    private val LIFTOFF_LOW = 10.6f
    private val LIFTOFF_HIGH = 12.0f

    fun startDetection(){
        physSensors.listen()

        // paper says they upped frequency if takeoff was detected to increase accuracy
        monitorCoroutine = viewModelScope.launch{
            while(true) {
                val delayTime: Long
                if (_uiState.value.takeoffDetected){
                    delayTime = 30_000L // 30 seconds
                } else {
                    delayTime = 60_000L // 60 seconds
                }
                delay(delayTime)

                analyze()
            }
        }
    }


    /**
     * Abstracted function for analyzation of either landing or takeoff.
     * If we are flying, data will be analyzed for landing, if not the data will
     * be analyzed for takeoff.
     */
    private suspend fun analyze() {
        // if we are flying already then analyze landing, otherwise look for takeoff
        if(!_uiState.value.flying){
            analyzeTakeoff()
        } else {
            analyzeLanding()
        }
    }

    private suspend fun analyzeTakeoff(){
        val accelData = physSensors.getAccelerationData()
        if (accelData.isEmpty()) {
            return
        }

        val rollingAvgs = detectionMath.rollingAverage(accelData, WINDOW_10S)
        val rollingVars = detectionMath.rollingVariance(accelData, rollingAvgs, WINDOW_10S)

        // The paper found that if the data was super noisy, there was a clear difference
        // between walking/running and a takeoff. The walking & running was much more noisy, while takeoff was smooth
        if (checkForNoise(rollingVars)) {
            _uiState.update {
                it.copy(status = "Noisy, alternate physical activity detected.")
            }
            return
        }

        // there is a distinction between roll (beginning of takeoff) and liftoff (actually leaving the ground)
        // if roll is detected, then can check for liftoff afterwards
        val rollOccurred = detectRoll(rollingAvgs)
        if(rollOccurred){
            _uiState.update{
                it.copy(
                    takeoffDetected = true,
                    status = "Takeoff roll has been detected!"
                )
            }

            // check if liftoff as occurred within the same sequence
            val liftoffDetected = detectLift(rollingAvgs)
            if(liftoffDetected){
                val nearAirport = virtSensors.isNearAirport() // stub function for detecting airport locally
                if (nearAirport) {
                    _uiState.update {
                        it.copy(
                            flying = true,
                            takeoffDetected = false,
                            status = "Flight in air detected!"
                        )
                    }
                    airplaneModeAlert() // stub function to cause alert dialogue to show up
                }
            }
        }
    }

    /**
     * This function detects whether noise is low enough for takeoff metrics.
     * Within the flyDetect paper, if the noise is over 3.5 for at least 12 seconds, then
     * it is classified as physical activity.
     *
     * Returns TRUE if noise matches physical activity or something else, FALSE if noise matches takeoff.
     */
    private fun checkForNoise(vars: List<Sample>): Boolean {
        return false
    }

    /**
     * This function checks if the averages for accelerations are maintained between the
     * TAKEOFF_ROLL_LOW and TAKEOFF_ROLL_HIGH values for at least 17 seconds.
     */
    private fun detectRoll(avgs: List<Sample>): Boolean{
        return false
    }

    /**
     * This function checks if the averages for accelerations are maintained between the
     * LIFTOFF_LOW and LIFTOFF_HIGH values for at least 5 seconds.
     */
    private fun detectLift(avgs: List<Sample>): Boolean {
        return false
    }

    /**
     * This function triggers a UI event that reminds the user to turn on airplane mode, in addition to playing
     * soft music and lowering the brightness of the phone.
     */
    private fun airplaneModeAlert(){}

    override fun onCleared() {
        super.onCleared()
        physSensors.stopListen()
        monitorCoroutine?.cancel()
    }

}