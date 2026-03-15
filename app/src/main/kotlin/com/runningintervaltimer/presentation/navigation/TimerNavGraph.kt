package com.runningintervaltimer.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.HorizontalPageIndicator
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.runningintervaltimer.domain.model.TimerConfig
import com.runningintervaltimer.presentation.TimerViewModel
import com.runningintervaltimer.presentation.screens.CountdownScreen
import com.runningintervaltimer.presentation.screens.DurationPickerScreen
import com.runningintervaltimer.presentation.screens.SettingsScreen
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Root navigation graph.
 *
 * Architecture:
 *  - [SwipeDismissableNavHost] owns the nav stack.
 *  - "pager" destination = a [HorizontalPager] with two pages:
 *      Page 0 → CountdownScreen
 *      Page 1 → SettingsScreen
 *  - "picker_train" / "picker_rest" are full-screen destinations pushed
 *    on top of the pager via swipe-dismiss navigation.
 */
@Composable
fun TimerNavGraph(modifier: Modifier = Modifier) {
    val navController = rememberSwipeDismissableNavController()
    val viewModel: TimerViewModel = hiltViewModel()

    // Derive a stable flow that only emits when isRunning actually changes,
    // so this composable doesn't recompose on every 100ms tick.
    val isRunningFlow = remember(viewModel) {
        viewModel.timerState.map { it.isRunning }.distinctUntilChanged()
    }
    val isRunning by isRunningFlow.collectAsState(
        initial = viewModel.timerState.value.isRunning,
    )

    // Local config state — seeded once from the current service state.
    var config by remember {
        val initial = viewModel.timerState.value
        mutableStateOf(
            TimerConfig(
                trainMinutes = (initial.trainDurationMs / 60_000L).toInt(),
                trainSeconds = ((initial.trainDurationMs % 60_000L) / 1_000L).toInt(),
                restMinutes  = (initial.restDurationMs  / 60_000L).toInt(),
                restSeconds  = ((initial.restDurationMs  % 60_000L) / 1_000L).toInt(),
            )
        )
    }

    // Keep stable refs to the latest values so lambdas don't need to be recreated.
    val latestIsRunning by rememberUpdatedState(isRunning)
    val latestConfig    by rememberUpdatedState(config)

    // Stable lambda identities — allocated once, always close over the latest state.
    val onToggle: () -> Unit = remember {
        { if (latestIsRunning) viewModel.stop() else viewModel.start(latestConfig) }
    }
    val onEditTrain: () -> Unit = remember { { navController.navigate(Routes.PICKER_TRAIN) } }
    val onEditRest: () -> Unit  = remember { { navController.navigate(Routes.PICKER_REST) } }

    SwipeDismissableNavHost(
        navController    = navController,
        startDestination = Routes.PAGER,
        modifier         = modifier,
    ) {
        composable(Routes.PAGER) {
            val pagerState = rememberPagerState(pageCount = { 2 })

            Box(modifier = Modifier.fillMaxSize()) {
                HorizontalPager(
                    state    = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    when (page) {
                        0 -> CountdownScreen(
                            timerStateFlow = viewModel.timerState,
                            onToggle       = onToggle,
                        )
                        1 -> SettingsScreen(
                            currentConfig = config,
                            onEditTrain   = onEditTrain,
                            onEditRest    = onEditRest,
                        )
                    }
                }

                HorizontalPageIndicator(
                    pagerState = pagerState,
                    modifier   = Modifier.align(Alignment.BottomCenter),
                )
            }
        }

        composable(Routes.PICKER_TRAIN) {
            DurationPickerScreen(
                label          = "Train",
                initialMinutes = config.trainMinutes,
                initialSeconds = config.trainSeconds,
                onConfirm      = { min, sec ->
                    config = config.copy(trainMinutes = min, trainSeconds = sec)
                    navController.popBackStack()
                },
            )
        }

        composable(Routes.PICKER_REST) {
            DurationPickerScreen(
                label          = "Rest",
                initialMinutes = config.restMinutes,
                initialSeconds = config.restSeconds,
                onConfirm      = { min, sec ->
                    config = config.copy(restMinutes = min, restSeconds = sec)
                    navController.popBackStack()
                },
            )
        }
    }
}
