package uz.tong.alarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import uz.tong.alarm.data.AlarmStore
import uz.tong.alarm.data.TimerStore

/** Re-registers alarms after a reboot, time/zone change or app update. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> reschedule(context, intent.action == Intent.ACTION_BOOT_COMPLETED)
        }
    }

    private fun reschedule(ctx: Context, afterBoot: Boolean) {
        val now = System.currentTimeMillis()
        if (afterBoot) {
            // Alarms whose trigger passed while the phone was off were missed.
            AlarmStore.alarms.value.forEach { alarm ->
                val at = AlarmScheduler.scheduledAt(ctx, alarm.id)
                if (at != 0L && at < now - 60_000L) {
                    Notifications.showMissed(ctx, alarm)
                    AlarmStore.update(alarm.id) { a ->
                        a.copy(snoozedUntil = 0L, enabled = if (a.isRepeating) a.enabled else false)
                    }
                }
            }
        }
        AlarmStore.rescheduleAll()
        if (TimerStore.isRunning) {
            if (TimerStore.endAt.value > now) AlarmScheduler.scheduleTimer(ctx, TimerStore.endAt.value)
            else TimerStore.cancel()
        }
    }
}
