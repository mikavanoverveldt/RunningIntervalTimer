package com.runningintervaltimer.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import com.runningintervaltimer.domain.model.TimerConfig
import com.runningintervaltimer.presentation.TimerViewModel
import com.runningintervaltimer.presentation.screens.CountdownScreen
import com.runningintervaltimer.presentation.screens.SettingsScreen

@Composable
fun TimerNavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    val viewModel: TimerViewModel = hiltViewModel()
    val state by viewModel.timerState.collectAsState()

    SwipeDismissableNavHost(
        navController = navController,
        startDestination = Routes.COUNTDOWN,
        modifier = modifier,
    ) {
        composable(Routes.COUNTDOWN) {
            CountdownScreen(
                state = state,
                onToggle = {
                    if (state.isRunning) {
                        viewModel.stop()
                    } else {
                        // Start with current (or default) config
                        viewModel.start(
                            TimerConfig(
                                trainMinutes = (state.trainDurationMs / 60_000L).toInt(),
                                trainSeconds = ((state.trainDurationMs % 60_000L) / 1_000L).toInt(),
                                restMinutes  = (state.restDurationMs  / 60_000L).toInt(),
                                restSeconds  = ((state.restDurationMs  % 60_000L) / 1_000L).toInt(),
                            )
                        )
                    }
                },
                onSettingsClick = { navController.navigate(Routes.SETTINGS) },
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                currentConfig = TimerConfig(
                    trainMinutes = (state.trainDurationMs / 60_000L).toInt(),
                    trainSeconds = ((state.trainDurationMs % 60_000L) / 1_000L).toInt(),
                    restMinutes  = (state.restDurationMs  / 60_000L).toInt(),
                    restSeconds  = ((state.restDurationMs  % 60_000L) / 1_000L).toInt(),
                ),
                isRunning = state.isRunning,
                onStart = { config ->
                    viewModel.start(config)
                    navController.popBackStack()
                },
                onStop  = {
                    viewModel.stop()
                    navController.popBackStack()
                },
            )
        }
    }
}
