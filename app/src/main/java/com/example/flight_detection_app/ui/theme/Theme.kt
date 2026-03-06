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
    primary = LightPurpleAccent,
    secondary = CalmBluePrimary,
    tertiary = CalmBlueTertiary,
    background = Color(0xFF1C1B1F),
    surface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFF49454F),
    primaryContainer = PurpleContainer,
    onPrimaryContainer = Color.Black,
    secondaryContainer = CalmBlueContainer,
    onSecondaryContainer = Color.Black,
    onPrimary = Color.Black,
    onSecondary = Color.Black,
    onTertiary = Color.Black,
    onBackground = Color(0xFFE6E1E5),
    onSurface = Color(0xFFE6E1E5),
)

private val LightColorScheme = lightColorScheme(
    primary = DeepPurpleAccent,
    secondary = CalmBluePrimary,
    tertiary = CalmBlueTertiary,
    background = Color(0xFFF8FAFF), // Very pale blue background
    surface = Color(0xFFFFFBFE),
    surfaceVariant = Color(0xFFE0E7F1),
    primaryContainer = PurpleContainer,
    onPrimaryContainer = Color.Black,
    secondaryContainer = CalmBlueContainer,
    onSecondaryContainer = Color.Black,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F),
)

@Composable
fun FlightDetectionAppTheme(
    settingsViewModel: SettingsViewModel,
    // Dynamic color is disabled by default to respect custom color scheme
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
