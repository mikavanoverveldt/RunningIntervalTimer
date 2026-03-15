package com.runningintervaltimer.domain.model

/**
 * Represents which segment of the interval the timer is currently in.
 */
enum class TimerSegment {
    TRAIN, REST
}

/**
 * Immutable snapshot of the timer's current state, shared between
 * the foreground service and the UI via StateFlow.
 *
 * @param isRunning      Whether the timer is actively counting down.
 * @param segment        The current segment (TRAIN or REST).
 * @param remainingMs    Milliseconds remaining in the current segment.
 * @param trainDurationMs Total TRAIN segment duration in milliseconds.
 * @param restDurationMs  Total REST segment duration in milliseconds.
 */
data class TimerState(
    val isRunning: Boolean = false,
    val segment: TimerSegment = TimerSegment.TRAIN,
    val remainingMs: Long = 0L,
    val trainDurationMs: Long = DEFAULT_TRAIN_MS,
    val restDurationMs: Long = DEFAULT_REST_MS,
) {
    /** Total duration of the currently active segment. */
    val currentSegmentDurationMs: Long
        get() = if (segment == TimerSegment.TRAIN) trainDurationMs else restDurationMs

    /** Progress fraction [0f..1f] for animated arc / progress indicators. */
    val progress: Float
        get() = if (currentSegmentDurationMs == 0L) 0f
        else (remainingMs.toFloat() / currentSegmentDurationMs.toFloat()).coerceIn(0f, 1f)

    companion object {
        const val DEFAULT_TRAIN_MS = 30_000L   // 30 s
        const val DEFAULT_REST_MS  = 10_000L   // 10 s
    }
}

/**
 * Serialisable configuration the user sets on the Settings screen.
 * Stored/restored across process restarts via the service intent extras.
 */
data class TimerConfig(
    val trainMinutes: Int = 0,
    val trainSeconds: Int = 30,
    val restMinutes: Int  = 0,
    val restSeconds: Int  = 10,
) {
    val trainDurationMs: Long get() = (trainMinutes * 60L + trainSeconds) * 1_000L
    val restDurationMs: Long  get() = (restMinutes  * 60L + restSeconds)  * 1_000L

    fun isValid(): Boolean = trainDurationMs > 0L && restDurationMs > 0L
}
