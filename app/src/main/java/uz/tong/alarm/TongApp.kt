package uz.tong.alarm

import android.app.Application
import uz.tong.alarm.alarm.Notifications
import uz.tong.alarm.data.AlarmStore
import uz.tong.alarm.data.Prefs
import uz.tong.alarm.data.StopwatchStore
import uz.tong.alarm.data.TimerStore
import uz.tong.alarm.data.WorldClockStore

class TongApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        AlarmStore.init(this)
        TimerStore.init(this)
        StopwatchStore.init(this)
        WorldClockStore.init(this)
        Notifications.createChannels(this)
    }
}
