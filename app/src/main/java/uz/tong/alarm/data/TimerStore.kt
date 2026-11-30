package uz.tong.alarm.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import uz.tong.alarm.alarm.AlarmScheduler
import uz.tong.alarm.alarm.Notifications

/**
 * Countdown timer. Only the end timestamp is stored; the UI derives the remaining time
 * every frame, and an exact alarm wakes the device when it ends, so no service has to
 * run in the background.
 */
object TimerStore {
    private lateinit var sp: SharedPreferences
    private lateinit var app: Context

    /** Epoch millis when the running timer ends; 0 when not running. */
    val endAt = MutableStateFlow(0L)
    /** Remaining millis while paused; 0 otherwise. */
    val pausedRemaining = MutableStateFlow(0L)
    /** Duration (ms) of the current/last timer, used for the progress ring and restart. */
    val total = MutableStateFlow(5 * 60_000L)

    val isRunning: Boolean get() = endAt.value > 0L
    val isPaused: Boolean get() = endAt.value == 0L && pausedRemaining.value > 0L
    val isActive: Boolean get() = isRunning || isPaused

    fun init(context: Context) {
        if (::sp.isInitialized) return
        app = context.applicationContext
        sp = app.getSharedPreferences("timer", Context.MODE_PRIVATE)
        endAt.value = sp.getLong("endAt", 0L)
        pausedRemaining.value = sp.getLong("paused", 0L)
        total.value = sp.getLong("total", 5 * 60_000L)
        // A timer that expired while the process was dead has already rung (or was lost): clear it.
        if (endAt.value in 1 until System.currentTimeMillis() - 60_000L) {
            endAt.value = 0L
            persist()
        }
    }

    fun remaining(now: Long = System.currentTimeMillis()): Long =
        if (endAt.value > 0L) (endAt.value - now).coerceAtLeast(0L) else pausedRemaining.value

    fun start(durationMs: Long) {
        if (durationMs <= 0L) return
        total.value = durationMs
        pausedRemaining.value = 0L
        endAt.value = System.currentTimeMillis() + durationMs
        persist()
        AlarmScheduler.scheduleTimer(app, endAt.value)
        Notifications.showTimer(app, endAt.value, 0L)
    }

    fun pause() {
        if (!isRunning) return
        pausedRemaining.value = remaining()
        endAt.value = 0L
        persist()
        AlarmScheduler.cancelTimer(app)
        Notifications.showTimer(app, 0L, pausedRemaining.value)
    }

    fun resume() {
        if (!isPaused) return
        endAt.value = System.currentTimeMillis() + pausedRemaining.value
        pausedRemaining.value = 0L
        persist()
        AlarmScheduler.scheduleTimer(app, endAt.value)
        Notifications.showTimer(app, endAt.value, 0L)
    }

    fun addMinute() {
        when {
            isRunning -> {
                endAt.value += 60_000L
                total.value += 60_000L
                persist()
                AlarmScheduler.scheduleTimer(app, endAt.value)
                Notifications.showTimer(app, endAt.value, 0L)
            }
            isPaused -> {
                pausedRemaining.value += 60_000L
                total.value += 60_000L
                persist()
                Notifications.showTimer(app, 0L, pausedRemaining.value)
            }
        }
    }

    fun cancel() {
        endAt.value = 0L
        pausedRemaining.value = 0L
        persist()
        AlarmScheduler.cancelTimer(app)
        Notifications.cancelTimer(app)
    }

    /** Called when the end alarm fires; ringing is handled by RingService. */
    fun onFired() {
        endAt.value = 0L
        pausedRemaining.value = 0L
        persist()
        Notifications.cancelTimer(app)
    }

    private fun persist() {
        sp.edit()
            .putLong("endAt", endAt.value)
            .putLong("paused", pausedRemaining.value)
            .putLong("total", total.value)
            .apply()
    }
}
