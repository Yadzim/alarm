package uz.tong.alarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import uz.tong.alarm.data.AlarmStore
import uz.tong.alarm.data.TimerStore
import uz.tong.alarm.ring.RingService

/** Handles alarm triggers and every notification action button. */
class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_DISMISS_UPCOMING = "uz.tong.alarm.DISMISS_UPCOMING"
        const val ACTION_DISMISS_SNOOZE = "uz.tong.alarm.DISMISS_SNOOZE"
        const val ACTION_RING_STOP = "uz.tong.alarm.RING_STOP"
        const val ACTION_RING_SNOOZE = "uz.tong.alarm.RING_SNOOZE"
        const val ACTION_TIMER_PAUSE = "uz.tong.alarm.TIMER_PAUSE"
        const val ACTION_TIMER_RESUME = "uz.tong.alarm.TIMER_RESUME"
        const val ACTION_TIMER_CANCEL = "uz.tong.alarm.TIMER_CANCEL"
        const val ACTION_TIMER_ADD = "uz.tong.alarm.TIMER_ADD"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(AlarmScheduler.EXTRA_ID, -1)
        when (intent.action) {
            AlarmScheduler.ACTION_FIRE -> fire(context, id)

            AlarmScheduler.ACTION_UPCOMING -> AlarmStore.get(id)?.let { alarm ->
                if (alarm.nextTriggerMillis() != null) Notifications.showUpcoming(context, alarm)
            }

            ACTION_DISMISS_UPCOMING -> {
                Notifications.cancelUpcoming(context, id)
                AlarmStore.update(id) { a ->
                    if (a.isRepeating) a.copy(skipNext = a.nextTriggerMillis() ?: 0L) else a.copy(enabled = false)
                }
            }

            ACTION_DISMISS_SNOOZE -> {
                Notifications.cancelSnoozed(context, id)
                AlarmStore.update(id) { it.copy(snoozedUntil = 0L) }
            }

            ACTION_RING_STOP -> RingService.instance?.dismiss() ?: Notifications.cancelRing(context)
            ACTION_RING_SNOOZE -> RingService.instance?.snooze() ?: Notifications.cancelRing(context)

            AlarmScheduler.ACTION_TIMER_FIRE -> {
                TimerStore.onFired()
                RingService.start(context, RingService.TIMER_ID)
            }
            ACTION_TIMER_PAUSE -> TimerStore.pause()
            ACTION_TIMER_RESUME -> TimerStore.resume()
            ACTION_TIMER_CANCEL -> TimerStore.cancel()
            ACTION_TIMER_ADD -> TimerStore.addMinute()
        }
    }

    private fun fire(ctx: Context, id: Int) {
        val alarm = AlarmStore.get(id) ?: return
        val now = System.currentTimeMillis()
        val snoozeFire = alarm.snoozedUntil != 0L && alarm.snoozedUntil <= now + 60_000L
        if (!alarm.enabled && !snoozeFire) return // stale trigger

        Notifications.cancelUpcoming(ctx, id)
        Notifications.cancelSnoozed(ctx, id)
        RingService.start(ctx, id)

        // Advance the alarm: clear the snooze, disable one-time alarms, schedule the next repeat.
        AlarmStore.update(id) { a ->
            a.copy(
                snoozedUntil = 0L,
                enabled = if (a.isRepeating) a.enabled else false,
                skipNext = if (a.skipNext <= now) 0L else a.skipNext,
            )
        }
    }
}
