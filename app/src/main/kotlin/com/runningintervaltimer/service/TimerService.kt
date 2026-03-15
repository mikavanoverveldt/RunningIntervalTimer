package com.runningintervaltimer.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import androidx.wear.ongoing.OngoingActivity
import androidx.wear.ongoing.Status
import com.runningintervaltimer.MainActivity
import com.runningintervaltimer.R
import com.runningintervaltimer.domain.model.TimerConfig
import com.runningintervaltimer.domain.model.TimerSegment
import com.runningintervaltimer.domain.model.TimerState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class TimerService : LifecycleService() {

    // -------------------------------------------------------------------------
    // Injected dependencies
    // -------------------------------------------------------------------------

    @Inject lateinit var notificationManager: NotificationManager

    // -------------------------------------------------------------------------
    // Companion / static interface
    // -------------------------------------------------------------------------

    companion object {
        const val CHANNEL_ID          = "timer_channel"
        const val NOTIFICATION_ID     = 1

        const val ACTION_START        = "com.runningintervaltimer.ACTION_START"
        const val ACTION_STOP         = "com.runningintervaltimer.ACTION_STOP"

        const val EXTRA_TRAIN_MINUTES = "extra_train_minutes"
        const val EXTRA_TRAIN_SECONDS = "extra_train_seconds"
        const val EXTRA_REST_MINUTES  = "extra_rest_minutes"
        const val EXTRA_REST_SECONDS  = "extra_rest_seconds"

        /** Shared state observable by any Activity / ViewModel. */
        private val _timerState = MutableStateFlow(TimerState())
        val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

        fun buildStartIntent(context: Context, config: TimerConfig): Intent =
            Intent(context, TimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TRAIN_MINUTES, config.trainMinutes)
                putExtra(EXTRA_TRAIN_SECONDS, config.trainSeconds)
                putExtra(EXTRA_REST_MINUTES,  config.restMinutes)
                putExtra(EXTRA_REST_SECONDS,  config.restSeconds)
            }

        fun buildStopIntent(context: Context): Intent =
            Intent(context, TimerService::class.java).apply {
                action = ACTION_STOP
            }
    }

    // -------------------------------------------------------------------------
    // Vibration patterns
    // -------------------------------------------------------------------------

    // Two short pulses → switching TO train  (go!)
    private val VIBRATE_TRAIN = longArrayOf(0, 100, 80, 100)
    // One long pulse → switching TO rest  (stop)
    private val VIBRATE_REST  = longArrayOf(0, 400)

    // -------------------------------------------------------------------------
    // Private state
    // -------------------------------------------------------------------------

    private var timerJob: Job? = null
    private lateinit var vibrator: Vibrator
    private var ongoingActivity: OngoingActivity? = null

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as Vibrator
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_START -> {
                val config = extractConfig(intent)
                if (config.isValid()) startTimer(config)
            }
            ACTION_STOP  -> stopTimer()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopTimer()
        super.onDestroy()
    }

    // -------------------------------------------------------------------------
    // Timer control
    // -------------------------------------------------------------------------

    private fun startTimer(config: TimerConfig) {
        timerJob?.cancel()

        _timerState.update {
            TimerState(
                isRunning        = true,
                segment          = TimerSegment.TRAIN,
                remainingMs      = config.trainDurationMs,
                trainDurationMs  = config.trainDurationMs,
                restDurationMs   = config.restDurationMs,
            )
        }

        // Create the OngoingActivity first, as it modifies the notification builder
        val (notification, ongoingActivity) = createOngoingActivityWithNotification(_timerState.value)
        this.ongoingActivity = ongoingActivity

        // Start foreground with the notification that includes ongoing activity metadata
        startForeground(NOTIFICATION_ID, notification)

        timerJob = lifecycleScope.launch {
            val tickMs = 100L   // 100 ms resolution — smooth UI without excessive CPU
            while (true) {
                delay(tickMs)

                val current = _timerState.value
                val newRemaining = current.remainingMs - tickMs

                if (newRemaining <= 0L) {
                    // Segment finished → switch
                    val nextSegment = if (current.segment == TimerSegment.TRAIN)
                        TimerSegment.REST else TimerSegment.TRAIN
                    val nextDuration = if (nextSegment == TimerSegment.TRAIN)
                        current.trainDurationMs else current.restDurationMs

                    vibrate(nextSegment)

                    _timerState.update { state ->
                        state.copy(
                            segment     = nextSegment,
                            remainingMs = nextDuration,
                        )
                    }
                } else {
                    _timerState.update { state ->
                        state.copy(remainingMs = newRemaining)
                    }
                }

                // Update notification every second
                if (_timerState.value.remainingMs % 1_000L < tickMs) {
                    updateNotification(_timerState.value)
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        _timerState.update { it.copy(isRunning = false) }
        ongoingActivity = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    // -------------------------------------------------------------------------
    // Haptics
    // -------------------------------------------------------------------------

    private fun vibrate(nextSegment: TimerSegment) {
        val pattern = if (nextSegment == TimerSegment.TRAIN) VIBRATE_TRAIN else VIBRATE_REST
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(pattern, -1)
        }
    }

    // -------------------------------------------------------------------------
    // Notification + Ongoing Activity API
    // -------------------------------------------------------------------------

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Interval Timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows the active interval timer"
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun buildNotificationBuilder(state: TimerState): NotificationCompat.Builder {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val segmentLabel = state.segment.name        // "TRAIN" or "REST"
        val remainSec    = (state.remainingMs / 1_000L).toInt()
        val mm           = remainSec / 60
        val ss           = remainSec % 60
        val timeText     = "%d:%02d".format(mm, ss)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_timer)
            .setContentTitle(segmentLabel)
            .setContentText(timeText)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
    }

    private fun buildNotification(state: TimerState): Notification =
        buildNotificationBuilder(state).build()

    private fun createOngoingActivityWithNotification(state: TimerState): Pair<Notification, OngoingActivity> {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val status = Status.Builder()
            .addTemplate(state.segment.name)
            .build()

        val notifBuilder = buildNotificationBuilder(state)
        val ongoingActivity = OngoingActivity.Builder(applicationContext, NOTIFICATION_ID, notifBuilder)
            .setAnimatedIcon(R.drawable.ic_timer)
            .setStaticIcon(R.drawable.ic_timer)
            .setTouchIntent(openIntent)
            .setStatus(status)
            .build()
            .also { it.apply(applicationContext) }

        return Pair(notifBuilder.build(), ongoingActivity)
    }

    private fun updateNotification(state: TimerState) {
        val notification = buildNotification(state)
        notificationManager.notify(NOTIFICATION_ID, notification)

        // Keep the OngoingActivity status text in sync.
        val remainSec = (state.remainingMs / 1_000L).toInt()
        val mm = remainSec / 60
        val ss = remainSec % 60
        val status = Status.Builder()
            .addTemplate("${state.segment.name} ${"${mm}:${"%02d".format(ss)}"}")
            .build()
        ongoingActivity?.update(applicationContext, status)
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun extractConfig(intent: Intent): TimerConfig = TimerConfig(
        trainMinutes = intent.getIntExtra(EXTRA_TRAIN_MINUTES, 0),
        trainSeconds = intent.getIntExtra(EXTRA_TRAIN_SECONDS, 30),
        restMinutes  = intent.getIntExtra(EXTRA_REST_MINUTES,  0),
        restSeconds  = intent.getIntExtra(EXTRA_REST_SECONDS,  10),
    )
}
