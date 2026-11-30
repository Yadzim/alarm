package uz.tong.alarm.util

import android.content.Context
import android.text.format.DateFormat
import uz.tong.alarm.R
import uz.tong.alarm.data.DAYS_ALL
import uz.tong.alarm.data.DAYS_NONE
import uz.tong.alarm.data.DAYS_WEEKDAYS
import uz.tong.alarm.data.DAYS_WEEKEND
import uz.tong.alarm.data.Prefs
import java.text.DateFormatSymbols
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/** Locale-aware formatting helpers shared by UI, notifications and the ring screen. */
object Fmt {
    fun is24h(ctx: Context): Boolean = when (Prefs.timeFormat.value) {
        1 -> false
        2 -> true
        else -> DateFormat.is24HourFormat(ctx)
    }

    /** "06:30" in 24h mode, "6:30" in 12h mode (marker separate). */
    fun clock(hour: Int, minute: Int, is24h: Boolean): String =
        if (is24h) String.format(Locale.ROOT, "%02d:%02d", hour, minute)
        else String.format(Locale.ROOT, "%d:%02d", if (hour % 12 == 0) 12 else hour % 12, minute)

    /** Localized AM/PM marker, or null in 24h mode. */
    fun marker(hour: Int, is24h: Boolean): String? {
        if (is24h) return null
        val s = DateFormatSymbols.getInstance(Locale.getDefault()).amPmStrings
        return if (hour < 12) s[0] else s[1]
    }

    fun time(ctx: Context, hour: Int, minute: Int): String {
        val h24 = is24h(ctx)
        val base = clock(hour, minute, h24)
        val m = marker(hour, h24) ?: return base
        return "$base $m"
    }

    fun time(ctx: Context, zdt: ZonedDateTime): String = time(ctx, zdt.hour, zdt.minute)

    fun time(ctx: Context, millis: Long): String =
        time(ctx, Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

    /** Days of the week in the locale's order (Monday-first in most of the world). */
    fun weekOrder(locale: Locale = Locale.getDefault()): List<DayOfWeek> {
        val first = WeekFields.of(locale).firstDayOfWeek
        return List(7) { first.plus(it.toLong()) }
    }

    fun dayShort(day: DayOfWeek, locale: Locale = Locale.getDefault()): String =
        day.getDisplayName(TextStyle.SHORT, locale).take(2).replaceFirstChar { it.titlecase(locale) }

    fun dayLong(day: DayOfWeek, locale: Locale = Locale.getDefault()): String =
        day.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.titlecase(locale) }

    fun repeatSummary(ctx: Context, days: Int): String = when (days) {
        DAYS_NONE -> ctx.getString(R.string.repeat_once)
        DAYS_ALL -> ctx.getString(R.string.repeat_every_day)
        DAYS_WEEKDAYS -> ctx.getString(R.string.repeat_weekdays)
        DAYS_WEEKEND -> ctx.getString(R.string.repeat_weekend)
        else -> weekOrder().filter { days and (1 shl (it.value - 1)) != 0 }.joinToString(", ") { dayShort(it) }
    }

    /** Human "7 h 12 min" (the strings carry any grammatical suffix the language needs). */
    fun untilText(ctx: Context, target: Long, now: Long = System.currentTimeMillis()): String {
        val totalMin = ((target - now + 30_000L) / 60_000L).coerceAtLeast(0L)
        val days = totalMin / (24 * 60)
        val hours = (totalMin % (24 * 60)) / 60
        val mins = totalMin % 60
        return when {
            totalMin < 1 -> ctx.getString(R.string.in_less_than_minute)
            days > 0 -> ctx.getString(R.string.in_d_h, days, hours)
            hours > 0 && mins > 0 -> ctx.getString(R.string.in_h_m, hours, mins)
            hours > 0 -> ctx.getString(R.string.in_h, hours)
            else -> ctx.getString(R.string.in_m, mins)
        }
    }

    /** "Today" / "Tomorrow" / "Sat, 29 Nov". */
    fun dayLabel(ctx: Context, target: ZonedDateTime, now: ZonedDateTime = ZonedDateTime.now()): String {
        val d = target.toLocalDate()
        val today = now.toLocalDate()
        return when (d) {
            today -> ctx.getString(R.string.today)
            today.plusDays(1) -> ctx.getString(R.string.tomorrow)
            else -> DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()).format(target)
                .replaceFirstChar { it.titlecase(Locale.getDefault()) }
        }
    }

    fun dateLine(zdt: ZonedDateTime, locale: Locale = Locale.getDefault()): String =
        DateTimeFormatter.ofPattern("EEEE, d MMMM", locale).format(zdt)
            .replaceFirstChar { it.titlecase(locale) }

    /** Countdown text: "05:00", "1:05:00" (rounds up so the last second shows 00:01). */
    fun countdown(ms: Long): String {
        val s = (ms + 999) / 1000
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, m, sec)
        else String.format(Locale.ROOT, "%02d:%02d", m, sec)
    }

    /** Stopwatch text: "00:00.00" or "1:00:00.0". */
    fun elapsed(ms: Long): String {
        val h = ms / 3_600_000
        val m = (ms % 3_600_000) / 60_000
        val s = (ms % 60_000) / 1000
        val cs = (ms % 1000) / 10
        return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d.%d", h, m, s, cs / 10)
        else String.format(Locale.ROOT, "%02d:%02d.%02d", m, s, cs)
    }

    /** "+5 h" / "-3 h 30 min" offset of [zone] relative to the device zone, plus a day hint. */
    fun zoneOffsetText(ctx: Context, zone: ZoneId, now: ZonedDateTime = ZonedDateTime.now()): String {
        val there = now.withZoneSameInstant(zone)
        val diffMin = (there.offset.totalSeconds - now.offset.totalSeconds) / 60
        val sign = if (diffMin >= 0) "+" else "−"
        val abs = kotlin.math.abs(diffMin)
        val offset = if (abs % 60 == 0) ctx.getString(R.string.offset_h, sign, abs / 60)
        else ctx.getString(R.string.offset_h_m, sign, abs / 60, abs % 60)
        val dayHint = when (there.toLocalDate().compareTo(now.toLocalDate())) {
            0 -> ctx.getString(R.string.today)
            1 -> ctx.getString(R.string.tomorrow)
            else -> ctx.getString(R.string.yesterday)
        }
        return "$dayHint, $offset"
    }
}
