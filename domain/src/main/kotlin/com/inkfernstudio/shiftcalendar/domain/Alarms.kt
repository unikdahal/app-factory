package com.inkfernstudio.shiftcalendar.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.serialization.Serializable

@Serializable
enum class AlarmKind { WAKE, SECOND, LEAVE_HOME, NOTE }

/** A planned alarm. The [id] comes from job, date and rule, so the same alarm can never be set twice. */
@Serializable
data class PlannedAlarm(
    val id: String,
    /** Milliseconds since 1970. */
    val at: Long,
    val kind: AlarmKind,
    val title: String,
    val shiftStart: Long,
    val color: Int = 0,
    val date: Day,
)

/** The next alarms, soonest first. Sick, leave and off days have none, because they hold no working shift. */
fun Roster.planAlarms(now: Instant, phone: ZoneId, limit: Int = 30, horizon: Long = 90, withSkipped: Boolean = false): List<PlannedAlarm> {
    val today = now.atZone(phone).toLocalDate()
    val found = mutableListOf<PlannedAlarm>()
    for (date in days(today.minusDays(1), today.plusDays(horizon))) {
        if (alarmsPausedUntil == null || date.isAfter(alarmsPausedUntil)) {
            for (job in myJobs) for (o in occurrences(job.id, date, phone)) {
                if (!o.works) continue
                val rule = o.alarm
                listOf(AlarmKind.WAKE to rule.wake, AlarmKind.SECOND to rule.second, AlarmKind.LEAVE_HOME to rule.leaveHome).forEach { (kind, before) ->
                    if (before != null) {
                        val at = o.start.toInstant().minusSeconds(before * 60L)
                        found += PlannedAlarm("${o.id}|$kind", at.toEpochMilli(), kind, o.type.name, o.start.toInstant().toEpochMilli(), o.type.color, date)
                    }
                }
            }
        }
        note(date)?.let { n ->
            n.remindAt?.let { m ->
                val at = wallTime(date, m, phone).toInstant().toEpochMilli()
                found += PlannedAlarm("note|$date", at, AlarmKind.NOTE, n.text, at, 0, date)
            }
        }
        // One day more than needed, because an alarm can ring on the day before its shift.
        if (found.count { it.at > now.toEpochMilli() && it.id !in skipped } >= limit + 6) break
    }
    return found.filter { it.at > now.toEpochMilli() && (withSkipped || it.id !in skipped) }.sortedBy { it.at }.take(limit)
}

/** Forgets skipped alarms that are over, so the list can't grow. */
fun Roster.tidySkipped(today: LocalDate): Roster {
    val keep = skipped.filter { id -> id.split("|").firstNotNullOfOrNull { runCatching { LocalDate.parse(it) }.getOrNull() }?.isBefore(today.minusDays(2)) == false }.toSet()
    val over = alarmsPausedUntil?.isBefore(today) == true
    return if (keep.size == skipped.size && !over) this else copy(skipped = keep, alarmsPausedUntil = if (over) null else alarmsPausedUntil)
}

@Serializable
enum class AlarmResult { RINGING, STOPPED, SNOOZED, MISSED, SHOWN, PHONE_OFF }

@Serializable
data class AlarmEvent(val id: String, val title: String, val kind: AlarmKind, val planned: Long, val rang: Long, val result: AlarmResult)

fun List<AlarmEvent>.record(event: AlarmEvent, keep: Int = 60): List<AlarmEvent> =
    (filterNot { it.id == event.id && it.planned == event.planned } + event).sortedBy { it.planned }.takeLast(keep)
