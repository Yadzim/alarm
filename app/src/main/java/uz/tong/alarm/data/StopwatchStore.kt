package uz.tong.alarm.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray

/** Stopwatch state, persisted so it survives the process being killed. */
object StopwatchStore {
    private lateinit var sp: SharedPreferences

    /** Wall-clock millis the current run started from (already offset by paused time); 0 = not running. */
    val startAt = MutableStateFlow(0L)
    /** Elapsed millis while paused. */
    val pausedElapsed = MutableStateFlow(0L)
    /** Cumulative elapsed millis at each lap, oldest first. */
    val laps = MutableStateFlow<List<Long>>(emptyList())

    val isRunning: Boolean get() = startAt.value != 0L

    fun init(context: Context) {
        if (::sp.isInitialized) return
        sp = context.applicationContext.getSharedPreferences("stopwatch", Context.MODE_PRIVATE)
        startAt.value = sp.getLong("startAt", 0L)
        pausedElapsed.value = sp.getLong("paused", 0L)
        laps.value = try {
            val arr = JSONArray(sp.getString("laps", "[]"))
            List(arr.length()) { arr.getLong(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun elapsed(now: Long = System.currentTimeMillis()): Long =
        if (startAt.value != 0L) (now - startAt.value).coerceAtLeast(0L) else pausedElapsed.value

    fun start() {
        if (isRunning) return
        startAt.value = System.currentTimeMillis() - pausedElapsed.value
        pausedElapsed.value = 0L
        persist()
    }

    fun pause() {
        if (!isRunning) return
        pausedElapsed.value = elapsed()
        startAt.value = 0L
        persist()
    }

    fun lap() {
        laps.value = laps.value + elapsed()
        persist()
    }

    fun reset() {
        startAt.value = 0L
        pausedElapsed.value = 0L
        laps.value = emptyList()
        persist()
    }

    private fun persist() {
        sp.edit()
            .putLong("startAt", startAt.value)
            .putLong("paused", pausedElapsed.value)
            .putString("laps", JSONArray(laps.value).toString())
            .apply()
    }
}
