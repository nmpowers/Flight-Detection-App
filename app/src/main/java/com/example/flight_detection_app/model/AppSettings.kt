package com.example.flight_detection_app.model

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "flight_settings")


class AppSettings(private val context: Context) {
    companion object {
        val IS_FLYING_KEY = booleanPreferencesKey("is_flying")
        val FLIGHT_COUNTER_KEY = intPreferencesKey("flight_counter")
        val DARK_MODE_KEY = booleanPreferencesKey("dark_mode")
        val LOWER_BRIGHTNESS_KEY = booleanPreferencesKey("lower_brightness")
    }

    // flow that the viewModel can observe
    val flyingFlow: Flow<Boolean> = context.dataStore.data.map {
        preferences -> preferences[IS_FLYING_KEY] ?: false
    }

    val flightCounterFlow: Flow<Int> = context.dataStore.data.map {
        preferences -> preferences[FLIGHT_COUNTER_KEY] ?: 0
    }

    val darkModeFlow: Flow<Boolean> = context.dataStore.data.map {
        preferences -> preferences[DARK_MODE_KEY] ?: false
    }

    val lowerBrightnessFlow: Flow<Boolean> = context.dataStore.data.map {
        preferences -> preferences[LOWER_BRIGHTNESS_KEY] ?: false
    }

    suspend fun setFlyState(flying: Boolean){
        context.dataStore.edit { preferences ->
            preferences[IS_FLYING_KEY] = flying
        }
    }

    suspend fun setRollingState(takeoff: Boolean){
        context.dataStore.edit { preferences ->
            preferences[IS_FLYING_KEY] = takeoff
        }
    }

    suspend fun incrementFlyCounter(){
        context.dataStore.edit { preferences ->
            val current = preferences[FLIGHT_COUNTER_KEY] ?: 0
            preferences[FLIGHT_COUNTER_KEY] = current + 1
        }
    }

    suspend fun resetFlyCounter() {
        context.dataStore.edit { preferences ->
            preferences[FLIGHT_COUNTER_KEY] = 0
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[DARK_MODE_KEY] = enabled
        }
    }

    suspend fun setLowerBrightness(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[LOWER_BRIGHTNESS_KEY] = enabled
        }
    }
}