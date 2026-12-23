package com.inkfernstudio.shiftcalendar.domain

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/** A shift with real times. It belongs to [date], the day it starts on. */
data class Occurrence(
    val job: Job,
    val type: ShiftType,
    val shift: Shift,
    val date: LocalDate,
    val index: Int,
    val start: ZonedDateTime,
    val end: ZonedDateTime,
    val startMinute: Int,
    val endMinute: Int,
    val breakMinutes: Int,
    val breakStart: Int?,
    val changed: Boolean,
) {
    val works: Boolean get() = type.kind != Kind.OFF
    /** Real elapsed time, so a clock change counts. */
    val minutes: Int get() = if (works) Duration.between(start, end).toMinutes().toInt() else 0
    val paidMinutes: Int get() = (minutes - breakMinutes).coerceAtLeast(0)
    val alarm: AlarmRule get() = shift.alarm ?: type.alarm
    val endsNextDay: Boolean get() = endMinute <= startMinute
    val id: String get() = "${job.id}|$date|$index"
}

/** The position in a pattern, never negative, also for days before the start. */
fun PatternUse.position(date: LocalDate, length: Int): Int =
    Math.floorMod(ChronoUnit.DAYS.between(from, date) + index, length.toLong()).toInt()

/** What is planned for a day. Null means nothing is known about it, which is not the same as a day off. */
fun Roster.planned(jobId: Long, date: LocalDate): List<Shift>? = change(jobId, date)?.shifts ?: patternShifts(jobId, date)

fun Roster.patternShifts(jobId: Long, date: LocalDate): List<Shift>? {
    val job = job(jobId) ?: return null
    if (job.archivedFrom != null && !date.isBefore(job.archivedFrom)) return null
    val use = uses.lastOrNull { it.jobId == jobId && it.covers(date) } ?: return null
    val days = patterns.firstOrNull { it.id == use.patternId }?.days?.takeIf { it.isNotEmpty() } ?: return null
    return listOf(Shift(days[use.position(date, days.size)]))
}

/** Turns a wall-clock minute into a real time. A time skipped by a clock change becomes the first valid minute after it. */
fun wallTime(date: LocalDate, minute: Int, zone: ZoneId): ZonedDateTime {
    val local: LocalDateTime = date.atStartOfDay().plusMinutes(minute.toLong())
    val gap = zone.rules.getTransition(local)?.takeIf { it.isGap }
    return if (gap != null) gap.dateTimeAfter.atZone(zone) else local.atZone(zone)
}

fun Roster.occurrences(jobId: Long, date: LocalDate, phone: ZoneId): List<Occurrence> {
    val job = job(jobId) ?: return emptyList()
    val changed = change(jobId, date) != null
    val zone = job.zoneId(phone)
    return planned(jobId, date).orEmpty().mapIndexedNotNull { i, shift ->
        val type = type(shift.typeId) ?: return@mapIndexedNotNull null
        val times = type.at(date)
        val start = shift.start ?: times.start
        val end = shift.end ?: times.end
        val begins = wallTime(date, start, zone)
        val ends = wallTime(if (end <= start) date.plusDays(1) else date, end, zone)
        Occurrence(
            job, type, shift, date, i, begins, if (ends.isAfter(begins)) ends else begins.plusMinutes(1),
            start, end, shift.breakMinutes ?: times.breakMinutes, times.breakStart, changed,
        )
    }.sortedBy { it.startMinute }
}

/** Days from [from] to [to], both included. */
fun days(from: LocalDate, to: LocalDate): Sequence<LocalDate> =
    generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }

fun Roster.occurrences(jobIds: Collection<Long>, from: LocalDate, to: LocalDate, phone: ZoneId): List<Occurrence> =
    days(from, to).flatMap { d -> jobIds.asSequence().flatMap { occurrences(it, d, phone) } }.toList()

data class NextShift(val current: Occurrence?, val next: Occurrence?)

fun Roster.nextShift(now: ZonedDateTime, jobIds: Collection<Long> = myJobs.map { it.id }): NextShift {
    val today = now.toLocalDate()
    val list = days(today.minusDays(1), today.plusDays(120)).flatMap { d ->
        jobIds.asSequence().flatMap { occurrences(it, d, now.zone) }.filter { it.works }
    }
    var current: Occurrence? = null
    for (o in list) {
        if (!o.end.isAfter(now)) continue
        if (!o.start.isAfter(now)) current = current ?: o else return NextShift(current, o)
    }
    return NextShift(current, null)
}

/** True for a known day without work, false for a working day, null when nothing is planned. */
fun Roster.isOff(jobId: Long, date: LocalDate): Boolean? =
    planned(jobId, date)?.none { type(it.typeId)?.kind != Kind.OFF }

fun Roster.daysOffTogether(jobIds: List<Long>, from: LocalDate, count: Int, horizon: Int = 366): List<LocalDate> =
    if (jobIds.isEmpty()) emptyList()
    else days(from, from.plusDays(horizon.toLong())).filter { d -> jobIds.all { isOff(it, d) == true } }.take(count).toList()

fun Roster.nextFreeWeekend(from: LocalDate, jobIds: List<Long> = myJobs.map { it.id }): LocalDate? =
    days(from, from.plusDays(730)).firstOrNull { d ->
        d.dayOfWeek.value == 6 && jobIds.isNotEmpty() && jobIds.all { isOff(it, d) == true && isOff(it, d.plusDays(1)) == true }
    }
