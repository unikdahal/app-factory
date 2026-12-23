package com.inkfernstudio.shiftcalendar.domain

import java.time.LocalDate

/** Amounts are days times 100, or minutes when the type counts hours. */
data class LeaveBalance(val type: LeaveType, val from: LocalDate, val to: LocalDate, val total: Int, val used: Int, val booked: Int) {
    val left: Int get() = total - used - booked
}

fun LeaveType.yearOf(date: LocalDate): ClosedRange<LocalDate> {
    fun start(year: Int) = LocalDate.of(year, yearStartMonth, 1).let { it.withDayOfMonth(yearStartDay.coerceAtMost(it.lengthOfMonth())) }
    val here = start(date.year)
    val first = if (date.isBefore(here)) start(date.year - 1) else here
    return first..start(first.year + 1).minusDays(1)
}

fun Roster.leaveBalance(type: LeaveType, today: LocalDate): LeaveBalance {
    val year = type.yearOf(today)
    val taken = changes.filter { it.leaveTypeId == type.id && it.date in year }
    fun cost(list: List<DayChange>) = if (type.inHours) list.sumOf { it.leaveMinutes } else list.size * 100
    val (past, ahead) = taken.partition { it.date.isBefore(today) }
    val carried = if (type.carryYear == null || type.carryYear == year.start.year) type.carryOver else 0
    return LeaveBalance(type, year.start, year.endInclusive, type.yearly + carried, cost(past), cost(ahead))
}

data class Report(
    val from: LocalDate,
    val to: LocalDate,
    val shifts: Int,
    val minutes: Int,
    val byType: List<Pair<ShiftType, Int>>,
    val nights: Int,
    val weekendDays: Int,
    val daysOff: Int,
    val sickDays: Int,
    val leaveDays: Int,
)

fun Roster.report(jobIds: Collection<Long>, from: LocalDate, to: LocalDate, phone: java.time.ZoneId): Report {
    val work = occurrences(jobIds, from, to, phone).filter { it.works }
    val inRange = changes.filter { it.jobId in jobIds && it.date in from..to }
    return Report(
        from, to, work.size, work.sumOf { it.paidMinutes },
        work.groupBy { it.type }.map { it.key to it.value.size }.sortedByDescending { it.second },
        // A night is a shift that is still running at 02:00.
        work.count { o -> days(o.date, o.date.plusDays(1)).any { d -> d.atTime(2, 0).atZone(o.start.zone).let { it >= o.start && it < o.end } } },
        work.map { it.date }.distinct().count { it.dayOfWeek.value >= 6 },
        days(from, to).count { d -> jobIds.any { isOff(it, d) == true } && jobIds.none { isOff(it, d) == false } && inRange.none { it.date == d && it.reason in listOf(Reason.SICK, Reason.LEAVE) } },
        inRange.count { it.reason == Reason.SICK },
        inRange.count { it.reason == Reason.LEAVE },
    )
}
