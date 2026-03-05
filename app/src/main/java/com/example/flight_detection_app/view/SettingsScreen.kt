package com.example.flight_detection_app.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.flight_detection_app.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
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
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        // Light/Dark Mode
        Card(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
            ) {
                Text("Dark Mode", style = MaterialTheme.typography.titleLarge)
                Switch(
                    checked = uiState.darkMode,
                    onCheckedChange = { viewModel.setDarkMode(it) }
                )
            }

        }

        // Reset Flight Counter
        Card(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
            ) {
                Text("Flight Counter", style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = { viewModel.resetFlightCounter() }
                ) {
                    Text("Reset")
                }
            }

        }

        // Takeoff Settings
        Card(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
            ) {
                Text("Takeoff Actions", style = MaterialTheme.typography.titleLarge)
                Text("Additional actions to perform when takeoff is detected", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(0.dp, 0.dp, 0.dp, 4.dp))

                HorizontalDivider()

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    Text("Lower screen brightness", style = MaterialTheme.typography.titleMedium)
                    Switch(
                        checked = uiState.lowerBrightness,
                        onCheckedChange = { viewModel.setLowerBrightness(context, it) }
                    )
                }
            }

        }
    }
}