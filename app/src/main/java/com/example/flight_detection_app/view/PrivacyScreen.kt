package com.example.flight_detection_app.view

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.flight_detection_app.viewmodel.PrivacyViewModel

@Composable
fun PrivacyScreen(viewModel: PrivacyViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh permissions when the user returns to the app
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.updatePermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(remember(Unit) { ScrollState(0) }),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Permissions & Privacy",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        // Location
        PermissionCard(
            title = "Location Data",
            isGranted = uiState.isLocationGranted,
            description = "Your location data is collected when the accelerometer detects takeoff and is used to check if you are within 2 miles of an airport. This data is not stored or shared with anyone and is only used to verify the accelerometer's claim of takeoff."
        )

        // Notifications
        PermissionCard(
            title = "Notifications",
            isGranted = uiState.isNotificationsGranted,
            description = """
                We request the ability to send you push notifications so that we can notify you when:
                - The app is monitoring sensors for takeoff
                - The app detects takeoff
            """.trimIndent()
        )

        // Settings
        PermissionCard(
            title = "Modify System Settings",
            isGranted = uiState.isWriteSettingsGranted,
            description = "We request the ability to modify your devices settings when you enable the lower brightness takeoff action. We require this access in order to modify your device's screen brightness upon takeoff. We do not modify or read any other settings."
        )
    }
}

@Composable
fun PermissionCard(title: String, isGranted: Boolean, description: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = if (isGranted) "Enabled" else "Disabled",
                style = MaterialTheme.typography.labelMedium,
                color = if (isGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )

            HorizontalDivider(modifier = Modifier.padding(0.dp, 8.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}
