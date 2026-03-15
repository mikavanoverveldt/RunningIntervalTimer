package com.runningintervaltimer.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.*
import com.runningintervaltimer.domain.model.TimerConfig

// Fixed palette
private val ChipBackground = Color(0xFF2A2A2A)
private val ChipText       = Color.White
private val ChipShape      = RoundedCornerShape(percent = 50)

/**
 * Page 2 — Settings.
 */
@Composable
fun SettingsScreen(
    currentConfig: TimerConfig,
    onEditTrain: () -> Unit,
    onEditRest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val typography = MaterialTheme.typography
    val chipLabelStyle = remember(typography) {
        typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
    }
    val chipTimeStyle = remember(typography) { typography.labelMedium }

    val chipColors = ButtonDefaults.filledTonalButtonColors(
        containerColor = ChipBackground,
        contentColor   = ChipText,
    )

    // Pre-format time strings, only recompute when config changes
    val trainTimeText = remember(currentConfig.trainMinutes, currentConfig.trainSeconds) {
        formatTime(currentConfig.trainMinutes, currentConfig.trainSeconds)
    }
    val restTimeText = remember(currentConfig.restMinutes, currentConfig.restSeconds) {
        formatTime(currentConfig.restMinutes, currentConfig.restSeconds)
    }

    ScreenScaffold(modifier = modifier) { _ ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier            = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
        ) {
            FilledTonalButton(
                onClick        = onEditTrain,
                modifier       = Modifier.fillMaxWidth(),
                shape          = ChipShape,
                colors         = chipColors,
                label          = {
                    Text(text = "Train", style = chipLabelStyle, color = ChipText)
                },
                secondaryLabel = {
                    Text(text = trainTimeText, style = chipTimeStyle, color = ChipText)
                },
            )

            Spacer(modifier = Modifier.height(8.dp))

            FilledTonalButton(
                onClick        = onEditRest,
                modifier       = Modifier.fillMaxWidth(),
                shape          = ChipShape,
                colors         = chipColors,
                label          = {
                    Text(text = "Rest", style = chipLabelStyle, color = ChipText)
                },
                secondaryLabel = {
                    Text(text = restTimeText, style = chipTimeStyle, color = ChipText)
                },
            )
        }
    }
}

private fun formatTime(minutes: Int, seconds: Int): String =
    buildString(5) {
        append(minutes)
        append(':')
        if (seconds < 10) append('0')
        append(seconds)
    }
