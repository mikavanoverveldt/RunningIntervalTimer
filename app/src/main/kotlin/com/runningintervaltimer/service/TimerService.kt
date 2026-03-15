package com.runningintervaltimer.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import androidx.wear.ongoing.OngoingActivity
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
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class TimerService : LifecycleService() {

    @Inject lateinit var notificationManager: NotificationManager

    companion object {
        private const val CHANNEL_ID      = "timer_channel"
        private const val NOTIFICATION_ID = 1

        private const val ACTION_START        = "com.runningintervaltimer.ACTION_START"
        private const val ACTION_STOP         = "com.runningintervaltimer.ACTION_STOP"

        private const val EXTRA_TRAIN_MINUTES = "extra_train_minutes"
        private const val EXTRA_TRAIN_SECONDS = "extra_train_seconds"
        private const val EXTRA_REST_MINUTES  = "extra_rest_minutes"
        private const val EXTRA_REST_SECONDS  = "extra_rest_seconds"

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

    // Pre-built vibration effects — allocated once per service lifecycle
    private lateinit var vibrateTrainEffect: VibrationEffect
    private lateinit var vibrateRestEffect: VibrationEffect

    private var timerJob: Job? = null
    private lateinit var vibrator: Vibrator
    private lateinit var openPendingIntent: PendingIntent

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        openPendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as Vibrator
        }
        // Pre-create vibration effects (minSdk 30 >= API 26, VibrationEffect always available)
        vibrateTrainEffect = VibrationEffect.createWaveform(longArrayOf(0, 100, 80, 100), -1)
        vibrateRestEffect  = VibrationEffect.createWaveform(longArrayOf(0, 400), -1)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_START -> {
                val config = extractConfig(intent)
                if (config.isValid()) startTimer(config)
            }
            ACTION_STOP -> stopTimer()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopTimer()
        super.onDestroy()
    }

    private fun startTimer(config: TimerConfig) {
        timerJob?.cancel()

        _timerState.value = TimerState(
            isRunning       = true,
            segment         = TimerSegment.TRAIN,
            remainingMs     = config.trainDurationMs,
            trainDurationMs = config.trainDurationMs,
            restDurationMs  = config.restDurationMs,
        )

        val (notification, _) = createOngoingActivityWithNotification()
        startForeground(NOTIFICATION_ID, notification)

        timerJob = lifecycleScope.launch {
            val tickMs = 100L
            // Anchor to wall-clock time so accumulated delay() jitter never drifts.
            // segmentStartedAt tracks when the current segment began (elapsedRealtime ms).
            var segmentStartedAt = SystemClock.elapsedRealtime()

            while (true) {
                delay(tickMs)

                val current         = _timerState.value
                val segmentDuration = if (current.segment == TimerSegment.TRAIN)
                    current.trainDurationMs else current.restDurationMs
                val remaining       = (segmentDuration - (SystemClock.elapsedRealtime() - segmentStartedAt))
                    .coerceAtLeast(0L)

                if (remaining == 0L) {
                    val nextSegment = if (current.segment == TimerSegment.TRAIN)
                        TimerSegment.REST else TimerSegment.TRAIN
                    val nextDuration = if (nextSegment == TimerSegment.TRAIN)
                        current.trainDurationMs else current.restDurationMs

                    vibrate(nextSegment)
                    segmentStartedAt = SystemClock.elapsedRealtime()

                    _timerState.value = current.copy(
                        segment     = nextSegment,
                        remainingMs = nextDuration,
                    )
                } else {
                    _timerState.value = current.copy(remainingMs = remaining)
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        val current = _timerState.value
        if (current.isRunning) {
            _timerState.value = current.copy(isRunning = false)
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun vibrate(nextSegment: TimerSegment) {
        vibrator.vibrate(
            if (nextSegment == TimerSegment.TRAIN) vibrateTrainEffect else vibrateRestEffect
        )
    }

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

    private fun createOngoingActivityWithNotification(): Pair<Notification, OngoingActivity> {
        val notifBuilder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_timer)
            .setContentTitle("Interval timer active")
            .setContentIntent(openPendingIntent)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        val ongoingActivity = OngoingActivity.Builder(applicationContext, NOTIFICATION_ID, notifBuilder)
            .setAnimatedIcon(R.drawable.ic_timer)
            .setStaticIcon(R.drawable.ic_timer)
            .setTouchIntent(openPendingIntent)
            .build()
            .also { it.apply(applicationContext) }

        return Pair(notifBuilder.build(), ongoingActivity)
    }

    private fun extractConfig(intent: Intent): TimerConfig = TimerConfig(
        trainMinutes = intent.getIntExtra(EXTRA_TRAIN_MINUTES, 0),
        trainSeconds = intent.getIntExtra(EXTRA_TRAIN_SECONDS, 30),
        restMinutes  = intent.getIntExtra(EXTRA_REST_MINUTES,  0),
        restSeconds  = intent.getIntExtra(EXTRA_REST_SECONDS,  10),
    )
}
