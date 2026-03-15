package com.runningintervaltimer.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.*
import com.runningintervaltimer.domain.model.TimerConfig

/**
 * Settings screen — lets the user configure TRAIN and REST durations then
 * start the service directly from here.
 *
 * Granularity:
 *   Minutes  → 0..59 in steps of 1
 *   Seconds  → 0..50 in steps of 10  (together with minutes must be > 0)
 */
@Composable
fun SettingsScreen(
    currentConfig: TimerConfig,
    isRunning: Boolean,
    onStart: (TimerConfig) -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var trainMin  by remember { mutableIntStateOf(currentConfig.trainMinutes) }
    var trainSec  by remember { mutableIntStateOf(currentConfig.trainSeconds) }
    var restMin   by remember { mutableIntStateOf(currentConfig.restMinutes) }
    var restSec   by remember { mutableIntStateOf(currentConfig.restSeconds) }

    val listState = rememberScalingLazyListState()

    Scaffold(
        modifier = modifier,
        timeText = { TimeText() },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) },
    ) {
        ScalingLazyColumn(
            state = listState,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize(),
        ) {
            // ── Header ────────────────────────────────────────────────────
            item {
                Text(
                    text = "INTERVALS",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colors.primary,
                )
            }

            // ── TRAIN block ───────────────────────────────────────────────
            item {
                SectionLabel(text = "TRAIN")
            }
            item {
                DurationRow(
                    label = "min",
                    value = trainMin,
                    onDecrement = { if (trainMin > 0) trainMin-- },
                    onIncrement = { if (trainMin < 59) trainMin++ },
                )
            }
            item {
                DurationRow(
                    label = "sec",
                    value = trainSec,
                    displayText = "%02d".format(trainSec),
                    onDecrement = { if (trainSec >= 10) trainSec -= 10 },
                    onIncrement = { if (trainSec <= 40) trainSec += 10 },
                )
            }

            // ── REST block ────────────────────────────────────────────────
            item {
                SectionLabel(text = "REST")
            }
            item {
                DurationRow(
                    label = "min",
                    value = restMin,
                    onDecrement = { if (restMin > 0) restMin-- },
                    onIncrement = { if (restMin < 59) restMin++ },
                )
            }
            item {
                DurationRow(
                    label = "sec",
                    value = restSec,
                    displayText = "%02d".format(restSec),
                    onDecrement = { if (restSec >= 10) restSec -= 10 },
                    onIncrement = { if (restSec <= 40) restSec += 10 },
                )
            }

            // ── Start / Stop ──────────────────────────────────────────────
            item {
                Spacer(modifier = Modifier.height(4.dp))
                val config = TimerConfig(trainMin, trainSec, restMin, restSec)
                Button(
                    onClick = {
                        if (isRunning) onStop() else if (config.isValid()) onStart(config)
                    },
                    modifier = Modifier.width(120.dp),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = if (isRunning)
                            MaterialTheme.colors.error
                        else
                            MaterialTheme.colors.primary,
                    ),
                ) {
                    Text(
                        text = if (isRunning) "STOP" else "START",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Private composable helpers
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp,
        color = MaterialTheme.colors.secondary,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
    )
}

/**
 * A single row with a minus button, centred value text, and plus button.
 * Used for both minutes and seconds.
 */
@Composable
private fun DurationRow(
    label: String,
    value: Int,
    displayText: String = value.toString(),
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Minus
        CompactChip(
            onClick = onDecrement,
            label = { Text("−", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            modifier = Modifier.size(32.dp),
        )

        // Value + unit label
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(48.dp),
        ) {
            Text(
                text = displayText,
                fontSize = 22.sp,
                fontWeight = FontWeight.Light,
                textAlign = TextAlign.Center,
            )
            Text(
                text = label,
                fontSize = 9.sp,
                color = MaterialTheme.colors.onSurface.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
            )
        }

        // Plus
        CompactChip(
            onClick = onIncrement,
            label = { Text("+", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            modifier = Modifier.size(32.dp),
        )
    }
}
