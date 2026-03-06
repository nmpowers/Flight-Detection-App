package com.example.flight_detection_app.model

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

class PhysicalSensors(context: Context) : SensorEventListener {
    // get sensors
    private val sensManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accel = sensManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val barometer = sensManager.getDefaultSensor(Sensor.TYPE_PRESSURE)

    // going to use deque for fast first collection and removal from sample window
    private val accelQueue = ArrayDeque<Sample>()
    private val baroQueue = ArrayDeque<Sample>()

    // According to flyDetect paper, we need 60 second acceleration listening windows
    // and 91 seconds if we want to detect landing
    private val ACCEL_WINDOW = 60_000_000_000L
    private val BARO_WINDOW = 91_000_000_000L

    // to keep track of whether the real hardware sensors are being used for testing
    var simulationEnabled = false

    /**
     * A function to be used to start the listening for the acceleration and barometric pressure sensing.
     */
    fun listen(){
        // paper said we need accelerometer at 20 Hz = 50 nanoseconds
        accel?.let {
            sensManager.registerListener(this, it, 50_000)
        }
        // similarly we need Barometer at only 1 Hz = 1,000,000 nanoseconds
        barometer?.let {
            sensManager.registerListener(this, it, 1_000_000)
        }
    }

    /**
     * A function to be used to stop the listening for the acceleration and pressure sensors.
     */
    fun stopListen(){
        sensManager.unregisterListener(this)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // not needed I think, we don't need reaction for accuracy change
    }

    override fun onSensorChanged(event: SensorEvent?){
        if (event == null || simulationEnabled) return // event could be null from parameter, if so return
        val ts = event.timestamp

        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                // paper uses the entire vector for acceleration
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val mag = sqrt((x*x + y*y + z*z).toDouble()).toFloat() // sqrt needs a double, magnitude for a 3D vector
                accelQueue.addLast(Sample(ts, mag))
                cullQueue(accelQueue, ts, ACCEL_WINDOW)
                DetectionState.currentAcceleration.value = mag
                DetectionState.accelData.value = accelQueue.takeLast(100).map { it.value } // send the last 100 points of acceleration data to UI
            }
            Sensor.TYPE_PRESSURE -> {
                val press = event.values[0] // the only parameter is pressure in hPa
                baroQueue.addLast(Sample(ts, press))
                cullQueue(baroQueue, ts, BARO_WINDOW)
            }
        }
    }

    /**
     * Function used to cull the values collected within a sensor queue that no longer fit within the
     * allotted listening window for that sensor queue.
     */
    private fun cullQueue(queue: ArrayDeque<Sample>, timestamp: Long, windowSize: Long) {
        while (queue.isNotEmpty() && (timestamp - queue.first().timestamp) > windowSize) {
            queue.removeFirst()
        }
    }

    /**
     * Function for grabbing the acceleration data later on in processing. Returns current window of data.
     */
    fun getAccelerationData(): List<Sample> = accelQueue.toList()

    /**
     * A function for injecting test data into the acceleration queue for a 60-second window. This can be used
     * to simulate physical situations artificially.
     */
    fun inputTestData(samples: List<Sample>){
        accelQueue.clear()
        accelQueue.addAll(samples)
    }

    /**
     * A function to inject a single piece of sample data into the acceleration queue,
     * mainly used for testing/simulation purposes.
     */
    fun testSampleInjection(ts: Long, value: Float){
        accelQueue.addLast(Sample(ts, value))
        cullQueue(accelQueue, ts, ACCEL_WINDOW)
        DetectionState.accelData.value = accelQueue.takeLast(100).map { it.value } // feed sensor data to UI
    }

    /**
     * Function for grabbing the pressure data for later on in processing. Returns current window of data.
     */
    fun getPressureData(): List<Sample> = baroQueue.toList()

    /**
     * A function that is mostly useful for testing/simulation purposes, to clear the acceleration data queue.
     */
    fun clearQueue() {
        accelQueue.clear()
    }

}