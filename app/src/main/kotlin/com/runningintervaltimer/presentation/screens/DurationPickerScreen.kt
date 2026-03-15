package com.runningintervaltimer.presentation.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.*
import com.runningintervaltimer.R

// Fixed palette
private val SelectedColor   = Color.White
private val UnselectedColor = Color(0xFF666666)
private val SeparatorColor  = Color(0xFF666666)
private val LabelColor      = Color(0xFFAAAAAA)

// Alpha applied to the inactive (unfocused) column
private const val INACTIVE_ALPHA = 0.38f

// Breakpoint per Google's Wear OS picker guide
private const val LARGE_SCREEN_DP = 225

// Pre-computed item lists — allocated once at class load.
// Minutes: 0–30 (31 values, finite).  Seconds: 0, 10, 20, 30, 40, 50 (6 values, finite).
private val MinuteItems = (0..30).map { it.toString().padStart(2, '0') }
private val SecondItems = (0..45 step 15).map { it.toString().padStart(2, '0') }

/**
 * Full-screen duration picker following Google's Wear OS picker design guide:
 *  - Finite (non-repeating): 0–30 min, 0–50 s (step 10)
 *  - Adaptive font: displayMedium below 225 dp, displayLarge at or above 225 dp
 *  - Column gap: 4 dp below 225 dp, 6 dp above (two-column spec)
 *  - Column widths auto-sized to two digits in the active type scale
 *  - Inactive column is dimmed (alpha 0.38) and scroll-disabled;
 *    tapping it transfers focus
 */
@Composable
fun DurationPickerScreen(
    label: String,
    initialMinutes: Int,
    initialSeconds: Int,
    onConfirm: (minutes: Int, seconds: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isLargeScreen = screenWidthDp >= LARGE_SCREEN_DP

    // Per Google's two-column guide: displayMedium < 225 dp, displayLarge ≥ 225 dp
    val pickerTextStyle = if (isLargeScreen) MaterialTheme.typography.displayLarge
                          else               MaterialTheme.typography.displayMedium
    // Gap between columns: 4 dp below 225 dp, 6 dp above
    val columnGap = if (isLargeScreen) 6.dp else 4.dp
    // ~28% of screen width comfortably fits two digits at all standard Wear OS sizes
    val columnWidth = (screenWidthDp * 0.28f).dp

    val minuteState = rememberPickerState(
        initialNumberOfOptions = MinuteItems.size,
        initiallySelectedIndex = initialMinutes.coerceIn(0, MinuteItems.lastIndex),
        shouldRepeatOptions    = false,
    )
    val secondState = rememberPickerState(
        initialNumberOfOptions = SecondItems.size,
        initiallySelectedIndex = (initialSeconds / 15).coerceIn(0, SecondItems.lastIndex),
        shouldRepeatOptions    = false,
    )

    // true = minutes column is active; false = seconds column
    var minutesFocused by remember { mutableStateOf(true) }

    val selectedMinuteIdx by remember { derivedStateOf { minuteState.selectedOptionIndex } }
    val selectedSecondIdx by remember { derivedStateOf { secondState.selectedOptionIndex } }

    val currentMinutes by rememberUpdatedState(selectedMinuteIdx)
    val currentSeconds by rememberUpdatedState(selectedSecondIdx * 15)
    val onConfirmClick = remember(onConfirm) {
        { onConfirm(currentMinutes, currentSeconds) }
    }

    val typography = MaterialTheme.typography
    val headerStyle = remember(typography) {
        typography.labelSmall.copy(fontWeight = FontWeight.Normal)
    }

    ScreenScaffold(modifier = modifier) { _ ->
        Column(
            modifier            = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // ── Header ────────────────────────────────────────────────────
            Text(
                text      = label,
                style     = headerStyle,
                color     = LabelColor,
                textAlign = TextAlign.Center,
                modifier  = Modifier.padding(bottom = 4.dp),
            )

            // ── Two-column picker row ─────────────────────────────────────
            Row(
                modifier              = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment     = Alignment.CenterVertically,
            ) {
                // Minutes — always-visible scrolling list; dimmed when not focused
                Picker(
                    state              = minuteState,
                    contentDescription = { "Minutes: ${MinuteItems[selectedMinuteIdx]}" },
                    modifier           = Modifier
                        .width(columnWidth)
                        .fillMaxHeight()
                        .graphicsLayer { alpha = if (minutesFocused) 1f else INACTIVE_ALPHA }
                        .then(
                            if (!minutesFocused) Modifier
                                .semantics { role = Role.Button }
                                .clickable { minutesFocused = true }
                            else Modifier
                        ),
                    userScrollEnabled  = minutesFocused,
                ) { index ->
                    Text(
                        text      = MinuteItems[index],
                        style     = pickerTextStyle,
                        color     = if (index == selectedMinuteIdx) SelectedColor else UnselectedColor,
                        textAlign = TextAlign.Center,
                    )
                }

                // Colon separator — static, vertically centred
                Text(
                    text     = ":",
                    style    = pickerTextStyle,
                    color    = SeparatorColor,
                    modifier = Modifier.padding(horizontal = columnGap),
                )

                // Seconds — always-visible scrolling list; dimmed when not focused
                Picker(
                    state              = secondState,
                    contentDescription = { "Seconds: ${SecondItems[selectedSecondIdx]}" },
                    modifier           = Modifier
                        .width(columnWidth)
                        .fillMaxHeight()
                        .graphicsLayer { alpha = if (!minutesFocused) 1f else INACTIVE_ALPHA }
                        .then(
                            if (minutesFocused) Modifier
                                .semantics { role = Role.Button }
                                .clickable { minutesFocused = false }
                            else Modifier
                        ),
                    userScrollEnabled  = !minutesFocused,
                ) { index ->
                    Text(
                        text      = SecondItems[index],
                        style     = pickerTextStyle,
                        color     = if (index == selectedSecondIdx) SelectedColor else UnselectedColor,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // ── Confirm button ────────────────────────────────────────────
            FilledIconButton(
                onClick  = onConfirmClick,
                modifier = Modifier
                    .padding(top = 4.dp, bottom = 4.dp)
                    .size(52.dp),
                colors   = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color.White,
                    contentColor   = Color.Black,
                ),
            ) {
                Icon(
                    painter            = painterResource(R.drawable.ic_check),
                    contentDescription = "Confirm",
                    modifier           = Modifier.size(24.dp),
                )
            }
        }
    }
}
