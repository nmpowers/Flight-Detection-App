package com.example.flight_detection_app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.flight_detection_app.ui.theme.FlightDetectionAppTheme
import com.example.flight_detection_app.viewmodel.DetectionViewModel
import com.example.flight_detection_app.view.DashboardScreen
import com.example.flight_detection_app.view.ContextLogicScreen
import com.example.flight_detection_app.view.PrivacyScreen
import com.example.flight_detection_app.model.AppSettings
import com.example.flight_detection_app.view.SettingsScreen
import com.example.flight_detection_app.viewmodel.DetectionService
import com.example.flight_detection_app.viewmodel.SettingsViewModel
import com.example.flight_detection_app.viewmodel.PrivacyViewModel
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.flight_detection_app.view.SplashScreen

class MainActivity : ComponentActivity() {
    // using factory to make viewModel instance
    private val detectionViewModel: DetectionViewModel by viewModels {
        object: ViewModelProvider.Factory {
            override fun <T: ViewModel> create(modelClass: Class<T>): T {
                val settings = AppSettings(applicationContext)

                // inject the dependency for settings in return
                @Suppress("UNCHECKED_CAST")
                return DetectionViewModel(settings) as T
            }
        }
    }

    private val settingsViewModel: SettingsViewModel by viewModels {
        object: ViewModelProvider.Factory {
            override fun <T: ViewModel> create(modelClass: Class<T>): T {
                val settings = AppSettings(applicationContext)

                // inject the dependency for settings in return
                @Suppress("UNCHECKED_CAST")
                return SettingsViewModel(settings) as T
            }
        }
    }


    private val privacyViewModel: PrivacyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FlightDetectionAppTheme(settingsViewModel) {
                FlightDetectionAppApp(
                    detectionViewModel = detectionViewModel,
                    privacyViewModel = privacyViewModel,
                    settingsViewModel = settingsViewModel
                )
            }
        }
    }
}

@Composable
fun FlightDetectionAppApp(
    detectionViewModel: DetectionViewModel,
    privacyViewModel: PrivacyViewModel,
    settingsViewModel: SettingsViewModel
) {
    val context = LocalContext.current

    val permsToRequest = mutableListOf(
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.ACCESS_FINE_LOCATION
    )

    if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        permsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
    }

    val permsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { permissionsMap ->
            val allGranted = permissionsMap.values.all { it == true }

            if(allGranted) {
                val serviceIntent = Intent(context, DetectionService::class.java)
                ContextCompat.startForegroundService(context, serviceIntent)
            }
            // Update privacy VM state after permission request
            privacyViewModel.updatePermissions()
        }
    )

    val allPermissionsAlreadyGranted = permsToRequest.all {
        ContextCompat.checkSelfPermission(context, it) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(Unit) {
        if (allPermissionsAlreadyGranted) {
            // If we already have them, just start the service immediately!
            val serviceIntent = Intent(context, DetectionService::class.java)
            ContextCompat.startForegroundService(context, serviceIntent)
        } else {
            // Otherwise, prompt the user
            permsLauncher.launch(permsToRequest.toTypedArray())
        }
    }

    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.SPLASH) }

    // Define colors outside of navigationSuiteItems lambda
    val navSuiteItemColors = NavigationSuiteDefaults.itemColors(
        navigationBarItemColors = NavigationBarItemDefaults.colors(
            indicatorColor = MaterialTheme.colorScheme.secondary,
            selectedIconColor = MaterialTheme.colorScheme.onSecondary,
            selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.secondary,
            unselectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    )

    if (currentDestination == AppDestinations.SPLASH) {
        SplashScreen(
            onAnimationFinished = {
                currentDestination = AppDestinations.DASHBOARD
            }
        )
    } else {
        // Otherwise, show your normal NavigationSuiteScaffold
        NavigationSuiteScaffold(
            navigationSuiteColors = NavigationSuiteDefaults.colors(
                navigationBarContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                navigationBarContentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ),
            navigationSuiteItems = {
                // NEW: Filter out the SPLASH screen so it doesn't appear as a button!
                AppDestinations.entries.filter { it != AppDestinations.SPLASH }.forEach {
                    item(
                        icon = { Icon(it.icon, contentDescription = it.label) },
                        colors = navSuiteItemColors,
                        label = { Text(it.label) },
                        selected = it == currentDestination,
                        onClick = { currentDestination = it }
                    )
                }
            }
        ) {
            Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                    when (currentDestination) {
                        AppDestinations.DASHBOARD -> DashboardScreen(detectionViewModel)
                        AppDestinations.CONTEXT_LOGIC -> ContextLogicScreen(detectionViewModel)
                        AppDestinations.PRIVACY -> PrivacyScreen(privacyViewModel)
                        AppDestinations.SETTINGS -> SettingsScreen(settingsViewModel)
                        AppDestinations.SPLASH -> {} // Handled above, but exhaustive when requires it
                    }
                }
            }
        }
    }
}

enum class AppDestinations(
    val label: String,
    val icon: ImageVector,
) {
    SPLASH("Splash", Icons.Default.Home),
    DASHBOARD("Dashboard", Icons.Default.Home),
    CONTEXT_LOGIC("Logic", Icons.Default.Info),
    PRIVACY("Privacy", Icons.Default.Lock),
    SETTINGS("Settings", Icons.Default.Settings),
}