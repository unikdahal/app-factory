package com.inkfernstudio.shiftcalendar.domain

import java.time.LocalDate
import java.time.ZoneId

/** Every change to a roster is a function from one roster to the next. */

private fun Roster.put(change: DayChange): Roster =
    copy(changes = (changes.filterNot { it.jobId == change.jobId && it.date == change.date } + change).sortedBy { it.date })

fun Roster.backToPattern(jobId: Long, date: LocalDate): Roster =
    copy(changes = changes.filterNot { it.jobId == jobId && it.date == date })

/** Sets a day. A day that ends up the same as its pattern is not kept as a change. */
fun Roster.setDay(jobId: Long, date: LocalDate, shifts: List<Shift>, reason: Reason = Reason.MANUAL): Roster =
    if (reason == Reason.MANUAL && shifts == patternShifts(jobId, date)) backToPattern(jobId, date)
    else put(DayChange(jobId, date, shifts, reason))

fun Roster.paint(jobId: Long, dates: Collection<LocalDate>, typeId: Long): Roster =
    dates.fold(this) { r, d -> r.setDay(jobId, d, listOf(Shift(typeId))) }

fun Roster.clear(jobId: Long, dates: Collection<LocalDate>): Roster {
    val gone = dates.toSet()
    return copy(changes = changes.filterNot { it.jobId == jobId && it.date in gone })
}

fun Roster.swap(jobId: Long, a: LocalDate, b: LocalDate): Roster {
    val first = planned(jobId, a).orEmpty()
    val second = planned(jobId, b).orEmpty()
    return setDay(jobId, a, second, Reason.SWAP).setDay(jobId, b, first, Reason.SWAP)
}

/** Copies [length] days. Days without a plan in the source are left as they are in the target. */
fun Roster.copyDays(jobId: Long, from: LocalDate, to: LocalDate, length: Int): Roster {
    val source = (0L until length).map { planned(jobId, from.plusDays(it)) }
    return source.foldIndexed(this) { i, r, shifts -> if (shifts == null) r else r.setDay(jobId, to.plusDays(i.toLong()), shifts) }
}

/** How many days a copy would write over. */
fun Roster.filledDays(jobId: Long, from: LocalDate, length: Int): Int =
    (0L until length).count { change(jobId, from.plusDays(it)) != null }

fun Roster.sick(jobId: Long, date: LocalDate): Roster = put(DayChange(jobId, date, emptyList(), Reason.SICK))

/** Leave on every working day of the range. Days that were off keep their plan and cost nothing. */
fun Roster.takeLeave(jobId: Long, leaveTypeId: Long, from: LocalDate, to: LocalDate, phone: ZoneId): Roster =
    days(from, to).fold(this) { r, d ->
        val work = r.occurrences(jobId, d, phone).filter { it.works }
        if (work.isEmpty()) r
        else r.put(DayChange(jobId, d, emptyList(), Reason.LEAVE, leaveTypeId, work.sumOf { it.paidMinutes }))
    }

/** Starts a pattern on [from]. An older pattern ends the day before, so history stays. */
fun Roster.usePattern(jobId: Long, name: String, days: List<Long>, from: LocalDate, index: Int): Roster {
    require(days.isNotEmpty() && index in days.indices)
    val id = nextId
    val kept = uses.mapNotNull { use ->
        when {
            use.jobId != jobId -> use
            !use.from.isBefore(from) -> null
            use.to != null && use.to.isBefore(from) -> use
            else -> use.copy(to = from.minusDays(1))
        }
    }
    val alive = kept.map { it.patternId }.toSet()
    return copy(
        patterns = patterns.filter { it.id in alive } + Pattern(id, jobId, name, days),
        uses = kept + PatternUse(jobId, id, from, index),
        nextId = id + 1,
    )
}

fun Roster.stopPattern(jobId: Long, from: LocalDate): Roster =
    copy(uses = uses.mapNotNull { u ->
        when {
            u.jobId != jobId || (u.to != null && u.to.isBefore(from)) -> u
            !u.from.isBefore(from) -> null
            else -> u.copy(to = from.minusDays(1))
        }
    })

fun Roster.addJob(name: String, color: Int, currency: String = "USD", person: Boolean = false): Pair<Roster, Long> =
    copy(jobs = jobs + Job(nextId, name, color, person, currency), nextId = nextId + 1) to nextId

fun Roster.addType(type: ShiftType): Pair<Roster, Long> =
    copy(types = types + type.copy(id = nextId), nextId = nextId + 1) to nextId

fun Roster.updateType(type: ShiftType): Roster = copy(types = types.map { if (it.id == type.id) type else it })

/** New times from a date on, or for all days when [from] is null. */
fun ShiftType.withTimes(times: TypeVersion, from: LocalDate?): ShiftType =
    if (from == null) copy(versions = listOf(times.copy(from = null)))
    else copy(versions = versions.filter { it.from == null || it.from.isBefore(from) } + times.copy(from = from))

fun Roster.typeIsUsed(typeId: Long): Boolean =
    changes.any { c -> c.shifts.any { it.typeId == typeId } } || patterns.any { typeId in it.days }

/** A used type is only hidden, so that past days keep it. */
fun Roster.removeType(typeId: Long): Roster =
    if (typeIsUsed(typeId)) copy(types = types.map { if (it.id == typeId) it.copy(archived = true) else it })
    else copy(types = types.filterNot { it.id == typeId })

fun Roster.moveType(typeId: Long, by: Int): Roster {
    val mine = types.filter { it.jobId == type(typeId)?.jobId && !it.archived }
    val at = mine.indexOfFirst { it.id == typeId }
    val other = mine.getOrNull(at + by) ?: return this
    val a = types.indexOfFirst { it.id == typeId }
    val b = types.indexOfFirst { it.id == other.id }
    return copy(types = types.toMutableList().apply { this[a] = other; this[b] = types[a] })
}

fun Roster.removeJob(jobId: Long): Roster = copy(
    jobs = jobs.filterNot { it.id == jobId },
    types = types.filterNot { it.jobId == jobId },
    patterns = patterns.filterNot { it.jobId == jobId },
    uses = uses.filterNot { it.jobId == jobId },
    changes = changes.filterNot { it.jobId == jobId },
    pay = pay.filterNot { it.jobId == jobId },
    payslips = payslips.filterNot { it.jobId == jobId },
)

fun Roster.updateJob(job: Job): Roster = copy(jobs = jobs.map { if (it.id == job.id) job else it })

fun Roster.setNote(date: LocalDate, text: String, remindAt: Int? = null): Roster {
    val others = notes.filterNot { it.date == date }
    return copy(notes = if (text.isBlank()) others else (others + DayNote(date, text.trim(), remindAt)).sortedBy { it.date })
}

fun Roster.setHoliday(date: LocalDate, name: String?, everyYear: Boolean = false): Roster {
    val others = holidays.filterNot { it.falls(date) }
    return copy(holidays = if (name.isNullOrBlank()) others else others + Holiday(date, name.trim(), everyYear))
}

/** Shifts of one day that lie over each other, also with the night before. */
fun Roster.overlaps(jobIds: Collection<Long>, date: LocalDate, phone: ZoneId): Boolean {
    val list = occurrences(jobIds, date.minusDays(1), date.plusDays(1), phone).filter { it.works }
    return list.any { a -> a.date == date && list.any { b -> a.id != b.id && a.start < b.end && b.start < a.end } }
}

/** Undo and redo for one session. */
data class History(val now: Roster, val past: List<Roster> = emptyList(), val future: List<Roster> = emptyList()) {
    fun push(next: Roster): History = if (next == now) this else History(next, (past + now).takeLast(100))
    fun undo(): History = past.lastOrNull()?.let { History(it, past.dropLast(1), listOf(now) + future) } ?: this
    fun redo(): History = future.firstOrNull()?.let { History(it, past + now, future.drop(1)) } ?: this
}
