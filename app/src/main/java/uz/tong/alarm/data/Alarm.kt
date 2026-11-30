package uz.tong.alarm.data

import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZonedDateTime

const val MISSION_NONE = 0
const val MISSION_MATH = 1
const val MISSION_SHAKE = 2

const val DAYS_NONE = 0
const val DAYS_WEEKDAYS = 0b0011111
const val DAYS_WEEKEND = 0b1100000
const val DAYS_ALL = 0b1111111

data class Alarm(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val enabled: Boolean = true,
    /** Bitmask, bit 0 = Monday … bit 6 = Sunday (ISO order). 0 = one-time alarm. */
    val days: Int = DAYS_NONE,
    /** null = system default alarm sound. */
    val soundUri: String? = null,
    val vibrate: Boolean = true,
    /** Minutes; 0 = snooze disabled. */
    val snoozeMinutes: Int = 10,
    val crescendo: Boolean = false,
    val mission: Int = MISSION_NONE,
    /** Epoch millis of a pending snooze, 0 if none. */
    val snoozedUntil: Long = 0L,
    /** Epoch millis of one occurrence the user asked to skip, 0 if none. */
    val skipNext: Long = 0L,
) {
    val isRepeating: Boolean get() = days != DAYS_NONE

    fun hasDay(day: DayOfWeek): Boolean = days and (1 shl (day.value - 1)) != 0

    fun toggleDay(day: DayOfWeek): Alarm = copy(days = days xor (1 shl (day.value - 1)))

    fun isSnoozed(now: Long = System.currentTimeMillis()): Boolean = snoozedUntil > now

    /** Next moment this alarm fires, or null if it never will. */
    fun nextTrigger(now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime? {
        val nowMs = now.toInstant().toEpochMilli()
        if (snoozedUntil > nowMs) return Instant.ofEpochMilli(snoozedUntil).atZone(now.zone)
        if (!enabled) return null
        var candidate = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        if (!candidate.isAfter(now)) candidate = candidate.plusDays(1)
        if (days == DAYS_NONE) return candidate
        for (i in 0..14) {
            val c = candidate.plusDays(i.toLong())
            if (hasDay(c.dayOfWeek) && c.toInstant().toEpochMilli() != skipNext) return c
        }
        return null
    }

    fun nextTriggerMillis(now: ZonedDateTime = ZonedDateTime.now()): Long? =
        nextTrigger(now)?.toInstant()?.toEpochMilli()

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("hour", hour)
        put("minute", minute)
        put("label", label)
        put("enabled", enabled)
        put("days", days)
        if (soundUri != null) put("soundUri", soundUri)
        put("vibrate", vibrate)
        put("snooze", snoozeMinutes)
        put("crescendo", crescendo)
        put("mission", mission)
        put("snoozedUntil", snoozedUntil)
        put("skipNext", skipNext)
    }

    companion object {
        fun fromJson(o: JSONObject): Alarm = Alarm(
            id = o.getInt("id"),
            hour = o.getInt("hour"),
            minute = o.getInt("minute"),
            label = o.optString("label", ""),
            enabled = o.optBoolean("enabled", true),
            days = o.optInt("days", DAYS_NONE),
            soundUri = if (o.has("soundUri")) o.optString("soundUri").takeIf { it.isNotEmpty() } else null,
            vibrate = o.optBoolean("vibrate", true),
            snoozeMinutes = o.optInt("snooze", 10),
            crescendo = o.optBoolean("crescendo", false),
            mission = o.optInt("mission", MISSION_NONE),
            snoozedUntil = o.optLong("snoozedUntil", 0L),
            skipNext = o.optLong("skipNext", 0L),
        )
    }
}
