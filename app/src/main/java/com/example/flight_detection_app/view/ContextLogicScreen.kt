package com.example.flight_detection_app.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Circle
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.Lucide
import com.example.flight_detection_app.viewmodel.DetectionViewModel

@Composable
fun ContextLogicScreen(viewModel: DetectionViewModel){
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Aircraft Telemetry", // Changed from "Sensor Fusion"
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Based on the flyDetect paper, this app uses both the accelerometer variance and values along with the virtual GPS boundaries to detect airplane takeoffs.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        HorizontalDivider()

        Text("Live Accelerometer Window", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Card(
            modifier = Modifier.fillMaxWidth().height(200.dp),
            shape = RoundedCornerShape(8.dp),
            // Changed graph background to dark navy to match theme
            colors = CardDefaults.cardColors(containerColor = Color(0xFF031A33))
        ){
            LiveAccelStats(uiState.accelData)
        }

        HorizontalDivider()

        Text("Algorithm State Machine", fontWeight = FontWeight.Bold)

        if (uiState.flying && uiState.takeoffDetected) {
            Card(
                modifier = Modifier,
                colors = CardDefaults.cardColors(containerColor = Color(0xFFd3ebd3))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Lucide.Check,
                        contentDescription = "Acceleration Icon",
                        modifier = Modifier.size(24.dp),
                        tint = Color(0xFF32912c)
                    )
                    Text(
                        text="Flight confirmed!",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
            }
        }


        ValueIndicator(
            label = "Takeoff Roll",
            description = "Acceleration of 9.95 to 10.42 m/s² for 17 seconds according to flyDetect paper",
            value = uiState.takeoffDetected,
            activeColor = Color.Green
        )

        ValueIndicator(
            label = "Liftoff",
            description = "Acceleration of 11.2 m/s² or more for 5 seconds according to flyDetect paper",
            value = uiState.liftoffDetected,
            activeColor = Color.Green
        )

        ValueIndicator(
            label = "Near Airport",
            description = "GPS location within 2 miles of an airport",
            value = uiState.nearAirport,
            activeColor = Color.Green
        )

        val isNoisy = uiState.status.contains("Noisy") // checks the status message to see if noise is being detected
        ValueIndicator(
            label = "Noise Filter",
            description ="To detect physical activity instead of takeoffs, variance over 3.5 will trigger this parameter.",
            value = isNoisy,
            activeColor = Color.Red
        )
    }
}

@Composable
fun ValueIndicator(label: String, description: String, value: Boolean, activeColor: Color){
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if(value) Lucide.CircleCheck else Lucide.Circle,
            contentDescription = null,
            tint = if (value) activeColor else Color.DarkGray,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(
            modifier = Modifier.fillMaxWidth().padding(4.dp)
        ){
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            Text(text = description, style = MaterialTheme.typography.bodyMedium)
        }

    }
}

/**
 * A composable UI component to display the data from an acceleration sensor on a graph using the Canvas component.
 * The points are expected to be a list of floats representing the values contained in sensor samples.
 */
@Composable
fun LiveAccelStats(points: List<Float>){
    // if there are no sensor points then display an empty box
    if(points.isEmpty()){
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center){
            Text("No Sensor data available...", color = Color.White)
        }
        return
    }
    // using a canvas to generate a simple graph
    Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)){
        // setup graph parameters with expected size for acceleration
        val w = size.width
        val h = size.height
        val minY = 8f
        val maxY = 13f
        val rangeY = maxY - minY

        val baselineY = h - ((9.81f - minY) / rangeY * h)
        drawLine(
            color = Color.DarkGray,
            start = Offset(0f, baselineY),
            end = Offset(w, baselineY),
            strokeWidth = 2f
        )

        val path = Path()
        val stepX = w / (points.size - 1).coerceAtLeast(1)

        points.forEachIndexed { index, value ->
            val x = index * stepX
            val clampedValue = value.coerceIn(minY, maxY) // top out values for Y to keep from overflow
            val y = h - ((clampedValue - minY) / rangeY * h)
            if (index == 0){
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }

        drawPath(
            path = path,
            color = Color(0xFFF9A826), // FlightGold
            style = Stroke(width = 6f) // Made the line a bit thicker for visibility
        )
    }
}