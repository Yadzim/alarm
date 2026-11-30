package uz.tong.alarm.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import uz.tong.alarm.MainActivity
import uz.tong.alarm.data.Alarm

/** Thin wrapper over AlarmManager: one exact alarm per alarm, plus a heads-up 30 min earlier. */
object AlarmScheduler {
    const val ACTION_FIRE = "uz.tong.alarm.FIRE"
    const val ACTION_UPCOMING = "uz.tong.alarm.UPCOMING"
    const val ACTION_TIMER_FIRE = "uz.tong.alarm.TIMER_FIRE"
    const val EXTRA_ID = "alarm_id"
    const val UPCOMING_LEAD_MS = 30 * 60_000L

    private const val REQ_UPCOMING_OFFSET = 100_000
    private const val REQ_TIMER = 900_000

    private fun am(ctx: Context) = ctx.getSystemService(AlarmManager::class.java)
    private fun sp(ctx: Context) = ctx.getSharedPreferences("schedule", Context.MODE_PRIVATE)

    fun canScheduleExact(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 31 || am(ctx).canScheduleExactAlarms()

    /** Epoch millis of the trigger last handed to AlarmManager for [id], 0 if none. */
    fun scheduledAt(ctx: Context, id: Int): Long = sp(ctx).getLong("at_$id", 0L)

    fun schedule(ctx: Context, alarm: Alarm) {
        val am = am(ctx)
        val fire = firePI(ctx, alarm.id)
        val pre = upcomingPI(ctx, alarm.id)
        am.cancel(fire)
        am.cancel(pre)
        if (alarm.snoozedUntil == 0L) Notifications.cancelSnoozed(ctx, alarm.id)

        val next = alarm.nextTrigger()
        if (next == null) {
            sp(ctx).edit().remove("at_${alarm.id}").apply()
            Notifications.cancelUpcoming(ctx, alarm.id)
            return
        }
        val at = next.toInstant().toEpochMilli()
        sp(ctx).edit().putLong("at_${alarm.id}", at).apply()

        val show = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        if (canScheduleExact(ctx)) {
            am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), fire)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire)
        }

        // Heads-up notification before the alarm (not for snoozes).
        val preAt = at - UPCOMING_LEAD_MS
        if (alarm.snoozedUntil != 0L) {
            Notifications.cancelUpcoming(ctx, alarm.id)
        } else if (preAt > System.currentTimeMillis()) {
            Notifications.cancelUpcoming(ctx, alarm.id)
            if (canScheduleExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, preAt, pre)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, preAt, pre)
        }
    }

    fun cancel(ctx: Context, id: Int) {
        am(ctx).cancel(firePI(ctx, id))
        am(ctx).cancel(upcomingPI(ctx, id))
        sp(ctx).edit().remove("at_$id").apply()
        Notifications.cancelUpcoming(ctx, id)
        Notifications.cancelSnoozed(ctx, id)
    }

    fun scheduleTimer(ctx: Context, at: Long) {
        val pi = timerPI(ctx)
        am(ctx).cancel(pi)
        if (canScheduleExact(ctx)) am(ctx).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else am(ctx).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    fun cancelTimer(ctx: Context) = am(ctx).cancel(timerPI(ctx))

    private fun firePI(ctx: Context, id: Int): PendingIntent = PendingIntent.getBroadcast(
        ctx, id,
        Intent(ctx, AlarmReceiver::class.java).setAction(ACTION_FIRE).putExtra(EXTRA_ID, id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun upcomingPI(ctx: Context, id: Int): PendingIntent = PendingIntent.getBroadcast(
        ctx, REQ_UPCOMING_OFFSET + id,
        Intent(ctx, AlarmReceiver::class.java).setAction(ACTION_UPCOMING).putExtra(EXTRA_ID, id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun timerPI(ctx: Context): PendingIntent = PendingIntent.getBroadcast(
        ctx, REQ_TIMER,
        Intent(ctx, AlarmReceiver::class.java).setAction(ACTION_TIMER_FIRE),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
