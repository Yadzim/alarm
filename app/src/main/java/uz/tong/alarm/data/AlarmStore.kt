package uz.tong.alarm.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import uz.tong.alarm.alarm.AlarmScheduler

/**
 * Single source of truth for alarms. Backed by SharedPreferences + JSON (no database
 * dependency keeps the APK small). Every mutation persists and (re)schedules.
 */
object AlarmStore {
    private const val PREFS = "alarms"
    private const val KEY_LIST = "list"

    private lateinit var sp: SharedPreferences
    private lateinit var app: Context
    private val _alarms = MutableStateFlow<List<Alarm>>(emptyList())
    val alarms: StateFlow<List<Alarm>> = _alarms.asStateFlow()

    fun init(context: Context) {
        if (::sp.isInitialized) return
        app = context.applicationContext
        sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _alarms.value = load()
    }

    private fun load(): List<Alarm> = try {
        val arr = JSONArray(sp.getString(KEY_LIST, "[]"))
        List(arr.length()) { Alarm.fromJson(arr.getJSONObject(it)) }.sortedWith(ORDER)
    } catch (_: Exception) {
        emptyList()
    }

    private fun persist(list: List<Alarm>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        sp.edit().putString(KEY_LIST, arr.toString()).apply()
    }

    private val ORDER = compareBy<Alarm>({ it.hour }, { it.minute }, { it.id })

    fun get(id: Int): Alarm? = _alarms.value.firstOrNull { it.id == id }

    fun nextId(): Int = (_alarms.value.maxOfOrNull { it.id } ?: 0) + 1

    /** Inserts or replaces [alarm], then schedules it. */
    @Synchronized
    fun save(alarm: Alarm) {
        val list = (_alarms.value.filter { it.id != alarm.id } + alarm).sortedWith(ORDER)
        _alarms.value = list
        persist(list)
        AlarmScheduler.schedule(app, alarm)
    }

    @Synchronized
    fun update(id: Int, transform: (Alarm) -> Alarm) {
        val current = get(id) ?: return
        save(transform(current))
    }

    @Synchronized
    fun delete(id: Int) {
        val list = _alarms.value.filter { it.id != id }
        _alarms.value = list
        persist(list)
        AlarmScheduler.cancel(app, id)
    }

    fun rescheduleAll() {
        _alarms.value.forEach { AlarmScheduler.schedule(app, it) }
    }

    /** The soonest upcoming trigger among all alarms, or null. */
    fun nextTriggerMillis(): Long? = _alarms.value.mapNotNull { it.nextTriggerMillis() }.minOrNull()
}
