package com.example.flight_detection_app.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.flight_detection_app.viewmodel.SettingsViewModel

private val DarkColorScheme = darkColorScheme(
    primary = FlightGold,
    onPrimary = DarkerNavy,
    secondary = LightNavy,
    onSecondary = Color.White,
    tertiary = FlightOrange,
    background = NightSky,
    surface = SurfaceDark,
    surfaceVariant = Color(0xFF153254),
    onSurfaceVariant = Color(0xFFB0C4DE),
    primaryContainer = Color(0xFF153254),
    onPrimaryContainer = FlightGold,
    secondaryContainer = FlightGold,
    onSecondaryContainer = DarkerNavy,
    onBackground = Color(0xFFE6E1E5),
    onSurface = Color(0xFFE6E1E5),
)

private val LightColorScheme = lightColorScheme(
    primary = DeepNavy,
    onPrimary = Color.White,
    secondary = FlightGold,
    onSecondary = DeepNavy,
    tertiary = FlightOrange,
    background = CloudWhite,
    surface = Color.White,
    surfaceVariant = Color(0xFFE0E7F1),
    onSurfaceVariant = Color(0xFF4A5568),
    primaryContainer = DeepNavy,
    onPrimaryContainer = Color.White,
    secondaryContainer = FlightGold,
    onSecondaryContainer = DeepNavy,
    onBackground = Color(0xFF1A202C),
    onSurface = Color(0xFF1A202C),
)

@Composable
fun FlightDetectionAppTheme(
    settingsViewModel: SettingsViewModel,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val uiState by settingsViewModel.uiState.collectAsState()

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (uiState.darkMode) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        uiState.darkMode -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}