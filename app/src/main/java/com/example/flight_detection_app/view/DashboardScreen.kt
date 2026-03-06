package com.example.flight_detection_app.view

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Gauge
import com.example.flight_detection_app.viewmodel.DetectionViewModel
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TicketsPlane
import com.example.flight_detection_app.model.DetectionState

@Composable
fun DashboardScreen(viewModel: DetectionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Flight Dashboard",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        // Status
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (uiState.flying) MaterialTheme.colorScheme.secondaryContainer
                                 else if (uiState.takeoffDetected) MaterialTheme.colorScheme.primaryContainer
                                 else MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Current Status", style = MaterialTheme.typography.labelMedium)
                Text(
                    text = uiState.status,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (uiState.flying) MaterialTheme.colorScheme.onSecondaryContainer
                            else if (uiState.takeoffDetected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (uiState.flying) {
            Button(onClick = {
                // Create an intent to open the Airplane Mode settings
                val intent = Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS).apply {
                    // Optional: Ensures the settings page opens as a new task
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }

                // Launch the activity
                context.startActivity(intent)
            }) {
                Text(text = "Open Airplane Mode Settings")
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor=MaterialTheme.colorScheme.primaryContainer,
                contentColor=MaterialTheme.colorScheme.onPrimaryContainer
            )
        ){
            Row(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("Live Acceleration", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = String.format("%.2f m/s²", uiState.acceleration),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = Lucide.Gauge,
                    contentDescription = "Acceleration Icon",
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Counter
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor=MaterialTheme.colorScheme.primaryContainer,
                contentColor=MaterialTheme.colorScheme.onPrimaryContainer
            )
        ) {
            Row(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Total Flights Detected", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = "${uiState.flightCount}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = Lucide.TicketsPlane,
                    contentDescription = "Flight Icon",
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Button(
            onClick = { DetectionState.startNoiseSimulation.value = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) {
            Text("Simulate Noise (Physical Activity)")
        }

        Button(
            onClick = {DetectionState.startTestSimulation.value = true},
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
        ) {
            Text("Run Takeoff Logic Simulation")
        }

        Text(
            text = "**Emulator location must be set close to Boston Logan Airport or other airports in README to pass the virtual proximity sensor check!**",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )



    }

}