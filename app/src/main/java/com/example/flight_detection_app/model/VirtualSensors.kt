package com.example.flight_detection_app.model

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.tasks.await

class VirtualSensors(context: Context) {
    private val locationClient : FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    // going to use a small list of airports instead of sourcing the closest one
    // using an API to avoid needing to pass a key somewhere
    private val airports = listOf(
        Pair(42.3656, -71.0096), // Boston Logan
        Pair(33.9422, -118.4036), // LAX
        Pair(42.2671, -71.8756), // Worcester Regional
        Pair(40.6413, -73.7781) // JFK Airport
    )
    // 2 mile radius from airports
    private val TWO_MILES_METERS = 3218.69f

    @SuppressLint("MissingPermission") // handling permissions in the UI layer
    suspend fun isNearAirport(): Boolean {
        return try {
            // wait until get location loads
            val currentLocal: Location? = locationClient.lastLocation.await()
            if (currentLocal == null){
                return false
            }
            // check the distance between current location and known airports
            for(airport in airports){
                val distance = FloatArray(1)
                Location.distanceBetween(
                    currentLocal.latitude,
                    currentLocal.longitude,
                    airport.first,
                    airport.second,
                    distance
                )
                // if the distance in meters is within two miles then airport is close enough
                if (distance[0] <= TWO_MILES_METERS){
                    return true
                }
            }

            false
        } catch(e: Exception){ // if await throws an exception need to handle here
            e.printStackTrace()
            false
        }
    }

}