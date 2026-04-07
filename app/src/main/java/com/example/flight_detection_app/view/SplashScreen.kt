package com.example.flight_detection_app.view

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.flight_detection_app.R
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onAnimationFinished: () -> Unit) {
    // 1. Create the animation state (0.0 to 1.0)
    var startAnimation by remember { mutableStateOf(false) }

    val progress by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = 2000, easing = LinearEasing), // 2 second load
        label = "loading_progress"
    )

    // 2. Trigger animation on launch, wait, then navigate
    LaunchedEffect(key1 = true) {
        startAnimation = true
        delay(2500) // Wait for the 2s animation + a 0.5s pause so the user sees it full
        onAnimationFinished()
    }

    // 3. Draw the UI
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White), // Match your logo's background
        contentAlignment = Alignment.Center
    ) {
        // Draw the Base Logo (The plane and 'Terminal' text)
        Image(
            painter = painterResource(id = R.drawable.launcherbase),
            contentDescription = "App Logo",
            modifier = Modifier.size(300.dp)
        )

        // Draw the Fill overlay
        Image(
            painter = painterResource(id = R.drawable.launcherfill),
            contentDescription = null,
            modifier = Modifier
                .size(300.dp)
                .drawWithContent {
                    // This is the magic! It clips the image from left to right
                    // based on our animated progress float.
                    clipRect(right = size.width * progress) {
                        this@drawWithContent.drawContent()
                    }
                }
        )
    }
}