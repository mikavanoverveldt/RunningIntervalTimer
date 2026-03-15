package com.runningintervaltimer.presentation.theme

import androidx.compose.runtime.Composable
import androidx.wear.compose.material3.MaterialTheme

/**
 * App theme wrapping Wear OS Material 3.
 *
 * Dynamic color is picked up automatically by [MaterialTheme] on API 34+
 * (Wear OS 4) when the device has a system accent color set. On older
 * devices it falls back to the default M3 Wear color scheme.
 */
@Composable
fun IntervalTimerTheme(content: @Composable () -> Unit) {
    MaterialTheme(content = content)
}
