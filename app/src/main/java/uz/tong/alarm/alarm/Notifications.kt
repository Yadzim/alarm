package uz.tong.alarm.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import uz.tong.alarm.MainActivity
import uz.tong.alarm.R
import uz.tong.alarm.data.Alarm
import uz.tong.alarm.data.TimerStore
import uz.tong.alarm.ring.RingActivity
import uz.tong.alarm.util.Fmt

object Notifications {
    const val CH_ALARM = "alarm"
    const val CH_TIMER = "timer"
    const val CH_STATUS = "status"

    const val ID_RING = 1
    const val ID_TIMER = 2
    private const val ID_UPCOMING = 1000
    private const val ID_SNOOZED = 2000
    private const val ID_MISSED = 3000

    const val EXTRA_TAB = "tab"
    const val TAB_ALARMS = 0
    const val TAB_TIMER = 2

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_ALARM, ctx.getString(R.string.ch_alarm), NotificationManager.IMPORTANCE_HIGH).apply {
                description = ctx.getString(R.string.ch_alarm_desc)
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_TIMER, ctx.getString(R.string.ch_timer), NotificationManager.IMPORTANCE_LOW).apply {
                setSound(null, null)
                setShowBadge(false)
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_STATUS, ctx.getString(R.string.ch_status), NotificationManager.IMPORTANCE_DEFAULT).apply {
                setSound(null, null)
                enableVibration(false)
            },
        )
    }

    fun canPost(ctx: Context): Boolean = NotificationManagerCompat.from(ctx).areNotificationsEnabled()

    private fun notify(ctx: Context, id: Int, n: Notification) {
        if (!canPost(ctx)) return
        try {
            NotificationManagerCompat.from(ctx).notify(id, n)
        } catch (_: SecurityException) {
        }
    }

    private fun cancel(ctx: Context, id: Int) = NotificationManagerCompat.from(ctx).cancel(id)

    private fun mainPI(ctx: Context, tab: Int): PendingIntent = PendingIntent.getActivity(
        ctx, 100 + tab,
        Intent(ctx, MainActivity::class.java).putExtra(EXTRA_TAB, tab).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun receiverPI(ctx: Context, action: String, id: Int, req: Int): PendingIntent = PendingIntent.getBroadcast(
        ctx, req,
        Intent(ctx, AlarmReceiver::class.java).setAction(action).putExtra(AlarmScheduler.EXTRA_ID, id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** The foreground notification shown while an alarm or timer rings. */
    fun ring(ctx: Context, alarm: Alarm?, isTimer: Boolean): Notification {
        val title = if (isTimer) ctx.getString(R.string.timer_finished)
        else alarm?.label?.takeIf { it.isNotBlank() } ?: ctx.getString(R.string.alarm)
        val text = if (isTimer) Fmt.countdown(TimerStore.total.value)
        else if (alarm != null) Fmt.time(ctx, alarm.hour, alarm.minute) else ""
        val full = PendingIntent.getActivity(
            ctx, 1, RingActivity.intent(ctx),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val b = NotificationCompat.Builder(ctx, CH_ALARM)
            .setSmallIcon(if (isTimer) R.drawable.ic_hourglass else R.drawable.ic_notif_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(full, true)
            .setContentIntent(full)
        if (!isTimer && alarm != null && alarm.snoozeMinutes > 0) {
            b.addAction(0, ctx.getString(R.string.snooze), receiverPI(ctx, AlarmReceiver.ACTION_RING_SNOOZE, alarm.id, 10))
        }
        b.addAction(0, ctx.getString(R.string.stop), receiverPI(ctx, AlarmReceiver.ACTION_RING_STOP, alarm?.id ?: -1, 11))
        return b.build()
    }

    fun cancelRing(ctx: Context) = cancel(ctx, ID_RING)

    fun showUpcoming(ctx: Context, alarm: Alarm) {
        val at = alarm.nextTriggerMillis() ?: return
        val n = NotificationCompat.Builder(ctx, CH_STATUS)
            .setSmallIcon(R.drawable.ic_notif_alarm)
            .setContentTitle(ctx.getString(R.string.upcoming_alarm, Fmt.time(ctx, at)))
            .setContentText(alarm.label.ifBlank { ctx.getString(R.string.rings_in, Fmt.untilText(ctx, at)) })
            .setContentIntent(mainPI(ctx, TAB_ALARMS))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .setAutoCancel(true)
            .setTimeoutAfter((at - System.currentTimeMillis()).coerceAtLeast(1000L))
            .addAction(0, ctx.getString(R.string.dismiss_upcoming), receiverPI(ctx, AlarmReceiver.ACTION_DISMISS_UPCOMING, alarm.id, ID_UPCOMING + alarm.id))
            .build()
        notify(ctx, ID_UPCOMING + alarm.id, n)
    }

    fun cancelUpcoming(ctx: Context, id: Int) = cancel(ctx, ID_UPCOMING + id)

    fun showSnoozed(ctx: Context, alarm: Alarm, until: Long) {
        val n = NotificationCompat.Builder(ctx, CH_STATUS)
            .setSmallIcon(R.drawable.ic_snooze)
            .setContentTitle(ctx.getString(R.string.snoozed_title))
            .setContentText(ctx.getString(R.string.snoozed_text, Fmt.time(ctx, until)))
            .setContentIntent(mainPI(ctx, TAB_ALARMS))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setSilent(true)
            .setOngoing(true)
            .setTimeoutAfter((until - System.currentTimeMillis()).coerceAtLeast(1000L))
            .addAction(0, ctx.getString(R.string.cancel_snooze), receiverPI(ctx, AlarmReceiver.ACTION_DISMISS_SNOOZE, alarm.id, ID_SNOOZED + alarm.id))
            .build()
        notify(ctx, ID_SNOOZED + alarm.id, n)
    }

    fun cancelSnoozed(ctx: Context, id: Int) = cancel(ctx, ID_SNOOZED + id)

    fun showMissed(ctx: Context, alarm: Alarm) {
        val n = NotificationCompat.Builder(ctx, CH_STATUS)
            .setSmallIcon(R.drawable.ic_notif_alarm)
            .setContentTitle(ctx.getString(R.string.missed_alarm))
            .setContentText(listOf(Fmt.time(ctx, alarm.hour, alarm.minute), alarm.label).filter { it.isNotBlank() }.joinToString(" · "))
            .setContentIntent(mainPI(ctx, TAB_ALARMS))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setSilent(true)
            .setAutoCancel(true)
            .build()
        notify(ctx, ID_MISSED + alarm.id, n)
    }

    /** Ongoing timer notification; the system renders the countdown, so no updates are needed. */
    fun showTimer(ctx: Context, endAt: Long, pausedRemaining: Long) {
        val b = NotificationCompat.Builder(ctx, CH_TIMER)
            .setSmallIcon(R.drawable.ic_hourglass)
            .setContentTitle(ctx.getString(R.string.timer))
            .setContentIntent(mainPI(ctx, TAB_TIMER))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(true)
        if (endAt > 0L) {
            b.setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setWhen(endAt)
                .setContentText(ctx.getString(R.string.timer_running))
                .addAction(0, ctx.getString(R.string.pause), receiverPI(ctx, AlarmReceiver.ACTION_TIMER_PAUSE, 0, 20))
                .addAction(0, "+1:00", receiverPI(ctx, AlarmReceiver.ACTION_TIMER_ADD, 0, 22))
        } else {
            b.setContentText(ctx.getString(R.string.timer_paused, Fmt.countdown(pausedRemaining)))
                .addAction(0, ctx.getString(R.string.resume), receiverPI(ctx, AlarmReceiver.ACTION_TIMER_RESUME, 0, 21))
        }
        b.addAction(0, ctx.getString(R.string.cancel), receiverPI(ctx, AlarmReceiver.ACTION_TIMER_CANCEL, 0, 23))
        notify(ctx, ID_TIMER, b.build())
    }

    fun cancelTimer(ctx: Context) = cancel(ctx, ID_TIMER)
}
