package com.example.flight_detection_app.viewmodel

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.example.flight_detection_app.model.PhysicalSensors
import com.example.flight_detection_app.model.Sample
import com.example.flight_detection_app.model.VirtualSensors
import com.example.flight_detection_app.model.AppSettings
import com.example.flight_detection_app.model.DetectionMath
import com.example.flight_detection_app.model.DetectionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Random

class DetectionService: Service() {
    private lateinit var physSensors: PhysicalSensors
    private lateinit var virtSensors: VirtualSensors
    private lateinit var appSettings: AppSettings

    override fun onCreate(){
        super.onCreate()
        makeNotifChannel()
        // instantiate sensor reading models
        physSensors = PhysicalSensors(this)
        virtSensors = VirtualSensors(this)
        appSettings = AppSettings(this)
        physSensors.listen() // start listening to physical sensors

        serviceScope.launch{
            DetectionState.startTestSimulation.collect { test ->
                if (test) {
                    takeoffSim() // run simulation then reset trigger
                    DetectionState.startTestSimulation.value = false
                }
            }
        }
        serviceScope.launch{
            DetectionState.startNoiseSimulation.collect { test ->
                if (test){
                    noiseSim() // run the noise simulation and reset trigger
                    DetectionState.startNoiseSimulation.value = false
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        monitoringCoroutine?.cancel()
        physSensors.stopListen()
    }

    private val CHANNEL_ID = "FlightDetectionChannel"
    private val NOTIFICATION_ID = 1
    private val serviceScope = CoroutineScope(Dispatchers.Default + Job())
    private var monitoringCoroutine: Job? = null

    // detection thresholds needed from the flyDetect paper
    private val WINDOW_10S = 10_000_000_000L // 10 second window for analyzation
    private val TAKEOFF_ROLL_LOW = 9.95f
    private val TAKEOFF_ROLL_HIGH = 10.42f
    private val LIFTOFF_LOW = 10.6f
    private val LIFTOFF_HIGH = 12.0f

    private var takeoffDetected = false
    private var flyingDetected = false

    override fun onStartCommand(intent: Intent, flags: Int, startId: Int): Int {
        val notif = createNotif("On Standby, looking for takeoff...")
        startForeground(NOTIFICATION_ID, notif)
        startMonitoring()
        return START_STICKY // restarts the service if it gets killed accidentally
    }

    private fun startMonitoring() {
        if(monitoringCoroutine?.isActive == true) {
            return // if we already started this, return
        }

        monitoringCoroutine = serviceScope.launch{
            while(true){
                val delayTime: Long
                if (takeoffDetected){
                    delayTime = 30_000L // 30 seconds
                } else {
                    delayTime = 60_000L // 60 seconds
                }
                delay(delayTime)
                analyze() // initiate analyzation of data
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
        if(!flyingDetected){
            analyzeTakeoff()
        } else {
//            analyzeLanding() in case we want to analyze the landing like they did in the paper as well
        }
    }

    /**
     * A function for analyzing the data being recorded to detect a takeoff from the plane based on acceleration averages.
     * If the plane has entered take off then the accordingly indi
     */
    private suspend fun analyzeTakeoff(){
        val accelData = physSensors.getAccelerationData()
        if (accelData.isEmpty()) {
            return
        }

        val rollingAvgs = DetectionMath.rollingAverage(accelData, WINDOW_10S)
        val rollingVars = DetectionMath.rollingVariance(accelData, rollingAvgs, WINDOW_10S)

        // updating the live data for control logic page
        DetectionState.currentAcceleration.value = rollingAvgs.lastOrNull()?.value ?: 0f
        DetectionState.currentVariance.value = rollingVars.lastOrNull()?.value ?: 0f

        // Reset detection state values for new takeoff analysis
        DetectionState.liftoffDetected.value = false
        DetectionState.nearAirport.value = false
        DetectionState.takeoffDetected.value = false

        // The paper found that if the data was super noisy, there was a clear difference
        // between walking/running and a takeoff. The walking & running was much more noisy, while takeoff was smooth
        if (checkForNoise(rollingVars)) {
            takeoffDetected = false
            DetectionState.liveStatus.value = "Noisy activity detected (possible physical activity). Waiting..."
            return
        }

        // there is a distinction between roll (beginning of takeoff) and liftoff (actually leaving the ground)
        // if roll is detected, then can check for liftoff afterwards
        val rollOccurred = detectRoll(rollingAvgs)
        if(rollOccurred){
            takeoffDetected = true
            DetectionState.takeoffDetected.value = true
            DetectionState.nearAirport.value = false
            DetectionState.liftoffDetected.value = false

            // check if liftoff as occurred within the same sequence
            val liftoffDetected = detectLift(rollingAvgs)
            if(liftoffDetected){
                DetectionState.liveStatus.value = "Liftoff detected! Checking for airport proxy..."
                DetectionState.liftoffDetected.value = true
                val nearAirport = virtSensors.isNearAirport()
                if (nearAirport) {
                    flyingDetected = true
                    takeoffDetected = false
                    DetectionState.nearAirport.value = true

                    // update app settings with new info
                    serviceScope.launch {
                        appSettings.setFlyState(true)
                        appSettings.incrementFlyCounter()

                        // Check if user has enabled the lower brightness setting
                        val shouldLower = appSettings.lowerBrightnessFlow.first()
                        if (shouldLower) {
                            changeScreenBrightness(10)
                        }
                    }

                    val notif = createNotif("Flying detected, please turn on Airplane Mode.")
                    val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    manager.notify(NOTIFICATION_ID, notif)
                    DetectionState.liveStatus.value = "Flying detected! Please enable Airplane Mode."
                } else {
                    DetectionState.liveStatus.value = "False Detection: No airport detected."
                    takeoffDetected = false
                }
            } else {
                DetectionState.liveStatus.value = "Takeoff Roll detected! Waiting for lift off..."
            }
        } else { // if roll is undetected then we return false
            takeoffDetected = false
            DetectionState.liveStatus.value = "Analyzing for takeoff..."
        }
    }

    // The virtual device will not show a dimmed screen in the emulator. Check the device's control
    // center to see the decreased brightness value on the slider
    private fun changeScreenBrightness(screenBrightnessValue: Int) {
        // This should always be true because the user has to grant this permission to turn on the
        // lower brightness setting
        if (Settings.System.canWrite(this)) {
            // Change the screen brightness change mode to manual
            Settings.System.putInt(
                contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            // Apply the screen brightness value to the system
            Settings.System.putInt(
                contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                screenBrightnessValue
            )
        }
    }

    /**
     * A function for creating a notification with the Builder. This can be used to
     * update the user with information on what the status of the detection is.
     */
    private fun createNotif(contentText: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Flight Detection Active")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .build()
    }

    /**
     * A function for simulating flight detection, that injects fake samples into the
     * physical sensors object. The injected samples will trigger both a takeoff and liftoff detection.
     */
    private suspend fun takeoffSim(){
        physSensors.simulationEnabled = true // mutex for locking recording to simulation
        physSensors.clearQueue() // clear existing data

        flyingDetected = false // force state off of flying since we are not detecting takeoff
        takeoffDetected = false
        serviceScope.launch {
            appSettings.setFlyState(false) // reset flying state artificially
        }

        val currentTime = System.nanoTime()
        val ONE_SECOND = 1_000_000_000L
        val random = Random()

        // make a bunch of fake samples for 60 seconds
        for(i in 0..60){
            val ts = currentTime - (60 -i) * ONE_SECOND
            var sampleVal = when {
                i < 30 -> 9.81f // 30 seconds of nothing
                i < 50 -> 10.20f // 20 seconds of 10.20 m/s2 accel for take off roll
                else -> 12.20f // 10 seconds of 12.20 m/s2 accel for lift off
            }
            sampleVal = (sampleVal + random.nextGaussian() * 0.02).toFloat()
            sampleVal = when {
                i < 50 -> sampleVal.coerceIn(9.95f, 10.42f)
                else -> sampleVal
            }

            physSensors.testSampleInjection(ts, sampleVal)  // give one sample at a time to the accel queue
            DetectionState.currentAcceleration.value = sampleVal // to update dashboard UI
            delay(1000)

            if (i % 5 == 0){ // run analyze every 5 seconds
                analyze()
            }
        }
        physSensors.simulationEnabled = false // release mutex
    }

    /**
     * A function to simulate the noise someone may normally generate when using their
     * phone while doing physical activity.
     *
     * This simulation can be used to show that the noise will be
     * ignored and not registered as a liftoff or takeoff.
     */
    private suspend fun noiseSim(){
        physSensors.simulationEnabled = true
        physSensors.clearQueue()

        flyingDetected = false
        takeoffDetected = false
        DetectionState.takeoffDetected.value = false
        DetectionState.liveStatus.value = "Starting noise simulation..."

        val currentTime = System.nanoTime()
        val ONE_SECOND = 1_000_000_000L

        // generating 60 seconds of data
        for (i in 0..60){
            val ts = currentTime - (60 -i) * ONE_SECOND

            val sampleVal = when { // goes back and forth between high and low values after 40 seconds
                i > 40 -> if (i % 2 ==0) 14.0f else 6.0f
                else -> 9.81f
            }

            physSensors.testSampleInjection(ts, sampleVal)
            DetectionState.currentAcceleration.value = sampleVal

            delay(200)
            if(i % 5 == 0 ) {
                analyze()
            }
        }
        physSensors.simulationEnabled = false // release mutex
    }

    /**
     * A function for generating a notification channel to be used to
     * send generated notifications out to the user.
     */
    private fun makeNotifChannel() {
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Flight Detection Service",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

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


}
