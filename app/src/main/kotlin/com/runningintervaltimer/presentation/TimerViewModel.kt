package com.runningintervaltimer.presentation

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import com.runningintervaltimer.domain.model.TimerConfig
import com.runningintervaltimer.domain.model.TimerState
import com.runningintervaltimer.service.TimerService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class TimerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    /** Live timer state emitted by the service. Always up-to-date. */
    val timerState: StateFlow<TimerState> = TimerService.timerState

    fun start(config: TimerConfig) {
        val intent = TimerService.buildStartIntent(context, config)
        ContextCompat.startForegroundService(context, intent)
    }

    fun stop() {
        val intent = TimerService.buildStopIntent(context)
        context.startService(intent)
    }
}
