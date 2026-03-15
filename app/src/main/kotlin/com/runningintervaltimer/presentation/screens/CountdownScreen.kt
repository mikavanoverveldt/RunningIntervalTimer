package com.runningintervaltimer.presentation.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.*
import com.runningintervaltimer.domain.model.TimerSegment
import com.runningintervaltimer.domain.model.TimerState

private val TrainColor = Color(0xFF4CAF50)   // green
private val RestColor  = Color(0xFF2196F3)   // blue
private val TrackColor = Color(0xFF424242)

/**
 * Main countdown screen.
 *
 * Layout (circular):
 *  - Segment label ("TRAIN" / "REST") at top
 *  - Large countdown timer in centre
 *  - A progress arc drawn behind the content
 *  - Toggle chip at the bottom
 */
@Composable
fun CountdownScreen(
    state: TimerState,
    onToggle: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accentColor by animateColorAsState(
        targetValue = if (state.segment == TimerSegment.TRAIN) TrainColor else RestColor,
        animationSpec = tween(durationMillis = 500),
        label = "accentColor"
    )

    val animatedProgress by animateFloatAsState(
        targetValue = state.progress,
        animationSpec = tween(durationMillis = 200),
        label = "progress"
    )

    val remainSec = (state.remainingMs / 1_000L).toInt()
    val mm = remainSec / 60
    val ss = remainSec % 60
    val timeText = "%d:%02d".format(mm, ss)

    Scaffold(
        modifier = modifier,
        timeText = {},
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colors.background)
                .drawBehind {
                    val strokeWidth = 12.dp.toPx()
                    val inset = strokeWidth / 2f
                    val topLeft = Offset(inset, inset)
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    val sweepAngle = 360f * animatedProgress

                    // Track arc
                    drawArc(
                        color = TrackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    // Progress arc
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize(),
            ) {
                // ── Segment label ──────────────────────────────────────────
                Text(
                    text = state.segment.name,
                    color = accentColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(4.dp))

                // ── Countdown digits ───────────────────────────────────────
                Text(
                    text = timeText,
                    color = MaterialTheme.colors.onBackground,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Light,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(6.dp))

                // ── Start / Stop toggle chip ───────────────────────────────
                ToggleChip(
                    checked = state.isRunning,
                    onCheckedChange = { onToggle() },
                    label = {
                        Text(
                            text = if (state.isRunning) "STOP" else "START",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    toggleControl = {
                        Icon(
                            imageVector = ToggleChipDefaults.switchIcon(checked = state.isRunning),
                            contentDescription = if (state.isRunning) "Stop timer" else "Start timer",
                        )
                    },
                    modifier = Modifier
                        .width(100.dp)
                        .height(32.dp),
                    colors = ToggleChipDefaults.toggleChipColors(
                        checkedStartBackgroundColor = accentColor.copy(alpha = 0.4f),
                        checkedEndBackgroundColor   = accentColor.copy(alpha = 0.2f),
                    ),
                )

                Spacer(modifier = Modifier.height(4.dp))

                // ── Settings shortcut ──────────────────────────────────────
                CompactChip(
                    onClick = onSettingsClick,
                    label = { Text("Settings", fontSize = 10.sp) },
                    modifier = Modifier
                        .width(80.dp)
                        .height(24.dp),
                )
            }
        }
    }
}
