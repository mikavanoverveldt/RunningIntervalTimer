package com.runningintervaltimer.presentation.screens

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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.*
import com.runningintervaltimer.R
import com.runningintervaltimer.domain.model.TimerSegment
import com.runningintervaltimer.domain.model.TimerState
import kotlinx.coroutines.flow.StateFlow

// Fixed palette
private val ArcTrackColor    = Color(0xFF333333)
private val ArcTrainColor    = Color.White
private val ArcRestColor     = Color(0xFFAAAAAA)
private val LabelTrainColor  = Color.White
private val LabelRestColor   = Color(0xFFAAAAAA)
private val TimerTextColor   = Color.White
private val ButtonBackground = Color.White
private val ButtonIconColor  = Color.Black

// Stable animation spec — allocated once
private val ProgressAnimSpec = tween<Float>(durationMillis = 150)

/**
 * Page 1 — Main countdown display.
 *
 * Collects [timerStateFlow] internally so that only this composable recomposes
 * on every tick — the parent pager/nav graph is unaffected.
 */
@Composable
fun CountdownScreen(
    timerStateFlow: StateFlow<TimerState>,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by timerStateFlow.collectAsState()

    val isTrain = state.segment == TimerSegment.TRAIN
    val arcColor = if (isTrain) ArcTrainColor else ArcRestColor
    val labelColor = if (isTrain) LabelTrainColor else LabelRestColor

    val animatedProgress by animateFloatAsState(
        targetValue   = state.progress,
        animationSpec = ProgressAnimSpec,
        label         = "progress",
    )

    // Avoid String.format overhead every 100ms recomposition
    val remainSec = (state.remainingMs / 1_000L).toInt()
    val minutes = remainSec / 60
    val seconds = remainSec % 60
    val timeText = remember(minutes, seconds) {
        buildString(5) {
            append(minutes)
            append(':')
            if (seconds < 10) append('0')
            append(seconds)
        }
    }

    val typography = MaterialTheme.typography
    val segmentLabelStyle = remember(typography) {
        typography.labelMedium.copy(
            fontWeight    = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
    }
    val timerDigitStyle = typography.displayMedium

    val density = LocalDensity.current
    val arcStrokePx = remember(density) { with(density) { 10.dp.toPx() } }
    val arcStroke = remember(arcStrokePx) { Stroke(width = arcStrokePx, cap = StrokeCap.Round) }

    // Resolve painters unconditionally so Compose can cache them
    val playPainter = painterResource(R.drawable.ic_play)
    val stopPainter = painterResource(R.drawable.ic_stop)

    ScreenScaffold(modifier = modifier) { _ ->
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .drawBehind {
                    val inset = arcStrokePx / 2f
                    val arcSize = Size(size.width - arcStrokePx, size.height - arcStrokePx)
                    val topLeft = Offset(inset, inset)

                    drawArc(
                        color      = ArcTrackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter  = false,
                        topLeft    = topLeft,
                        size       = arcSize,
                        style      = arcStroke,
                    )
                    drawArc(
                        color      = arcColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter  = false,
                        topLeft    = topLeft,
                        size       = arcSize,
                        style      = arcStroke,
                    )
                },
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier            = Modifier.fillMaxSize(),
            ) {
                // Extra top space so the content clears the TimeText arc
                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text      = state.segment.name.lowercase().replaceFirstChar { it.uppercase() },
                    color     = labelColor,
                    style     = segmentLabelStyle,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text      = timeText,
                    color     = TimerTextColor,
                    style     = timerDigitStyle,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(8.dp))

                FilledIconButton(
                    onClick  = onToggle,
                    modifier = Modifier.size(44.dp),
                    colors   = IconButtonDefaults.filledIconButtonColors(
                        containerColor = ButtonBackground,
                        contentColor   = ButtonIconColor,
                    ),
                ) {
                    Icon(
                        painter            = if (state.isRunning) stopPainter else playPainter,
                        contentDescription = if (state.isRunning) "Stop" else "Start",
                        modifier           = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}
