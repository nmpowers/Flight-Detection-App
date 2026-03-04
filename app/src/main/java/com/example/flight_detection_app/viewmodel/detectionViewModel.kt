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
        val NOISE_DURATION_MIN = 12_000_000_000L // 12 seconds
        var noiseStartTime: Long? = null
        for (sample in vars){
            if (sample.value > 3.5){
                // check if we have already been detecting too much noise
                if (noiseStartTime == null){
                    noiseStartTime = sample.timestamp
                } else {
                    // get how long we have been detecting high noise
                    val timePassed = sample.timestamp - noiseStartTime
                    // if the high noise has lasted 12 seconds or more then it is classified as physical activity
                    if(timePassed >= NOISE_DURATION_MIN){
                        return true
                    }
                }
            } else {
                // if value for noise goes back below 3.5 then we stop detecting
                noiseStartTime = null
            }
        }
        // if we detect no high noise in the whole window then return false
        return false
    }

    /**
     * This function checks if the averages for accelerations are maintained between the
     * TAKEOFF_ROLL_LOW and TAKEOFF_ROLL_HIGH values for at least 17 seconds.
     */
    private fun detectRoll(avgs: List<Sample>): Boolean{
        val ROLL_DURATION_MIN = 17_000_000_000L // 17 seconds
        var rollStartTime: Long? = null
        for(sample in avgs){
            if(sample.value in TAKEOFF_ROLL_LOW..TAKEOFF_ROLL_HIGH){
                // check if roll detection already started
                if (rollStartTime == null){
                    rollStartTime = sample.timestamp
                } else {
                    // check how long we have been detecting possible roll
                    val timePassed = sample.timestamp - rollStartTime
                    // if the roll has lasted 17 seconds or more then it is confirmed
                    if (timePassed >= ROLL_DURATION_MIN){
                        return true
                    }
                }
            } else {
                // if value for avg accel is below roll threshold then we don't start recording
                rollStartTime = null
            }
        }
        // if we have gone through all the points and there is no continuous accel in the range
        // then no roll is detected
        return false
    }

    /**
     * This function checks if the averages for accelerations are maintained between the
     * LIFTOFF_LOW and LIFTOFF_HIGH values for at least 5 seconds.
     */
    private fun detectLift(avgs: List<Sample>): Boolean {
        val LIFT_DURATION_MIN = 5_000_000_000L
        var liftStartTime: Long? = null
        for (sample in avgs){
            if(sample.value in LIFTOFF_LOW..LIFTOFF_HIGH){
                // check if the lift detection has started already
                if(liftStartTime == null){
                    liftStartTime = sample.timestamp
                } else {
                    // check how long detection has been happening
                    val timePassed = sample.timestamp - liftStartTime
                    // if the time passed meets the threshold then a liftoff has occurred
                    if(timePassed >= LIFT_DURATION_MIN){
                        return true
                    }
                }
            } else {
                // if we step outside the range before hitting the threshold then
                // stop detecting
                liftStartTime = null
            }
        }
        return false // if we get through all the samples and haven't maintained the lift then no lift off is detected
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