package com.example.flight_detection_app.model

import com.example.flight_detection_app.model.Sample

object detectionMath {

    /**
     * This function finds the rolling average values of samples within a
     * specific window of time, and returns them as a list of Samples.
     */
    fun rollingAverage(samples: List<Sample>, windowSize: Long): List<Sample> {
        val averages = mutableListOf<Sample>()

        for(i in 0 until samples.size){
            var current = samples[i]
            var sum = 0f
            var numOfSamples = 0
            // find all samples before this one and average them
            for(j in i downTo 0) {
                if ( current.timestamp - samples[j].timestamp <= windowSize) {
                    sum += samples[j].value
                    numOfSamples++
                } else {
                    break // if we fall out of the window range stop looking
                }
            }
            if (numOfSamples > 0){
                averages.add(Sample(current.timestamp, sum / numOfSamples))
            }
        }
        return averages // return list of rolling averages in the window
    }

    /**
     * This function finds the rolling variance value of samples within a specific window of time,
     * and returns them as a list of Samples
     */
    fun rollingVariance(
        rawSamples: List<Sample>,
        rollingAvgs: List<Sample>,
        windowSize: Long
    ): List<Sample> {
        val variances = mutableListOf<Sample>()
        for (i in 0 until rawSamples.size){
            val current = rawSamples[i]
            val avg = rollingAvgs.getOrNull(i)?.value ?: continue
            var sumSqrdDiff = 0f
            var numOfSamples = 0

            // go through each timestamp value and if it is within the window size then get variance
            // variance is the averaged sum of squared differences
            for(j in i downTo 0){
                if(current.timestamp - rawSamples[j].timestamp <= windowSize){
                    val diff = rawSamples[j].value - avg
                    sumSqrdDiff += (diff * diff) // squared difference
                    numOfSamples++
                } else {
                    break // stop once out of window range again
                }
            }
            if (numOfSamples > 0) {
                val variance = sumSqrdDiff / numOfSamples
                variances.add(Sample(current.timestamp, variance))
            }
        }
        return variances
    }
}