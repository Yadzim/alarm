package uz.tong.alarm.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow

/** User settings. Each value is a StateFlow so Compose observes changes directly. */
object Prefs {
    private lateinit var sp: SharedPreferences

    /** 0 = follow system, 1 = light, 2 = dark */
    val theme = MutableStateFlow(0)
    /** Material You colors on Android 12+ */
    val dynamicColor = MutableStateFlow(false)
    /** 0 = system, 1 = 12-hour, 2 = 24-hour */
    val timeFormat = MutableStateFlow(0)
    /** Minutes an alarm rings before it auto-snoozes / stops */
    val silenceAfter = MutableStateFlow(5)
    /** Default snooze length for new alarms (minutes) */
    val defaultSnooze = MutableStateFlow(10)
    /** How many times an unattended alarm may auto-snooze */
    val maxAutoSnooze = MutableStateFlow(3)
    /** Volume keys while ringing: 0 = nothing, 1 = snooze, 2 = stop */
    val volumeKeys = MutableStateFlow(1)
    /** 0 = use system alarm volume, otherwise a percentage forced while ringing */
    val alarmVolume = MutableStateFlow(0)
    /** Whether the notification permission has been requested once */
    val notifAsked = MutableStateFlow(false)
    /** Xiaomi lock-screen permission tip handled */
    val xiaomiTipDone = MutableStateFlow(false)

    fun init(context: Context) {
        if (::sp.isInitialized) return
        sp = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
        theme.value = sp.getInt("theme", 0)
        dynamicColor.value = sp.getBoolean("dynamic", false)
        timeFormat.value = sp.getInt("timeFormat", 0)
        silenceAfter.value = sp.getInt("silenceAfter", 5)
        defaultSnooze.value = sp.getInt("defaultSnooze", 10)
        maxAutoSnooze.value = sp.getInt("maxAutoSnooze", 3)
        volumeKeys.value = sp.getInt("volumeKeys", 1)
        alarmVolume.value = sp.getInt("alarmVolume", 0)
        notifAsked.value = sp.getBoolean("notifAsked", false)
        xiaomiTipDone.value = sp.getBoolean("xiaomiTip", false)
    }

    fun setTheme(v: Int) = put("theme", v, theme)
    fun setDynamicColor(v: Boolean) = put("dynamic", v, dynamicColor)
    fun setTimeFormat(v: Int) = put("timeFormat", v, timeFormat)
    fun setSilenceAfter(v: Int) = put("silenceAfter", v, silenceAfter)
    fun setDefaultSnooze(v: Int) = put("defaultSnooze", v, defaultSnooze)
    fun setMaxAutoSnooze(v: Int) = put("maxAutoSnooze", v, maxAutoSnooze)
    fun setVolumeKeys(v: Int) = put("volumeKeys", v, volumeKeys)
    fun setAlarmVolume(v: Int) = put("alarmVolume", v, alarmVolume)
    fun setNotifAsked(v: Boolean) = put("notifAsked", v, notifAsked)
    fun setXiaomiTipDone(v: Boolean) = put("xiaomiTip", v, xiaomiTipDone)

    private fun put(key: String, v: Int, flow: MutableStateFlow<Int>) {
        flow.value = v
        sp.edit().putInt(key, v).apply()
    }

    private fun put(key: String, v: Boolean, flow: MutableStateFlow<Boolean>) {
        flow.value = v
        sp.edit().putBoolean(key, v).apply()
    }
}
