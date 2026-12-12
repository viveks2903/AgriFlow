package com.vivek.agriflow.advisor

import com.vivek.agriflow.domain.models.FieldAlarm
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/**
 * Resolves reminders to their next occurrence at or after [now]; recurring reminders roll forward
 * whole periods (in calendar days, keeping the same wall-clock time). One-time reminders in the
 * past are dropped. Result is sorted soonest first.
 */
fun upcomingTasks(alarms: List<FieldAlarm>, now: Instant, tz: TimeZone): List<ScheduledTask> {
    val nowLocal = now.toLocalDateTime(tz)
    return alarms.mapNotNull { alarm ->
        var next = alarm.scheduledAt
        val every = alarm.recurrenceDays
        if (next < nowLocal && every != null && every > 0) {
            val daysBehind = nowLocal.date.toEpochDays() - next.date.toEpochDays()
            var periods = daysBehind / every
            next = next.plusDays(periods * every)
            while (next < nowLocal) { periods++; next = alarm.scheduledAt.plusDays(periods * every) }
        }
        if (next < nowLocal) null else ScheduledTask(alarm, next)
    }.sortedBy { it.at }
}

private fun LocalDateTime.plusDays(days: Long) = LocalDateTime(date.plus(days, DateTimeUnit.DAY), time)
