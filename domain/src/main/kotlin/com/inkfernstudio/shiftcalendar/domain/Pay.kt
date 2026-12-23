package com.inkfernstudio.shiftcalendar.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.time.DayOfWeek
import kotlinx.serialization.Serializable

@Serializable
enum class ExtraKind { NIGHT, SATURDAY, SUNDAY, HOLIDAY }

/** Extra pay on top of the base rate, as a [percent] of it or an [amount] an hour. */
@Serializable
data class Extra(
    val kind: ExtraKind,
    val percent: Int? = null,
    val amount: Long? = null,
    /** Only for [ExtraKind.NIGHT]: minutes of the day. */
    val start: Int = 22 * 60,
    val end: Int = 6 * 60,
)

/** [percentX100] is 20% as 2000. Percentages come off the gross, fixed amounts after that. */
@Serializable
data class Deduction(val name: String, val percentX100: Int? = null, val fixed: Long? = null)

@Serializable
enum class PeriodKind { WEEKLY, TWO_WEEKS, TWICE_A_MONTH, MONTHLY }

@Serializable
data class PayPeriod(val kind: PeriodKind = PeriodKind.MONTHLY, val anchor: Day? = null, val day: Int = 1, val weekStart: Int = 1)

@Serializable
data class PayRules(
    val jobId: Long,
    val from: Day? = null,
    /** An hour's pay in the smallest unit of the currency. Zero only counts hours. */
    val rate: Long = 0,
    val dailyLimit: Int? = null,
    val dailyPercent: Int = 150,
    val weeklyLimit: Int? = null,
    val weeklyPercent: Int = 150,
    val extras: List<Extra> = emptyList(),
    val highestExtraOnly: Boolean = false,
    val deductions: List<Deduction> = emptyList(),
    val period: PayPeriod = PayPeriod(),
)

/** What was really paid, typed in from a payslip. */
@Serializable
data class Payslip(val jobId: Long, val from: Day, val amount: Long)

fun Roster.payRules(jobId: Long, date: LocalDate): PayRules =
    pay.filter { it.jobId == jobId && (it.from == null || !it.from.isAfter(date)) }.maxByOrNull { it.from ?: LocalDate.MIN }
        ?: PayRules(jobId)

/** Replaces the rules that start on the same date, and keeps all others. */
fun Roster.setPayRules(rules: PayRules): Roster =
    copy(pay = pay.filterNot { it.jobId == rules.jobId && it.from == rules.from } + rules)

enum class LineKind { NORMAL, DAILY_OVERTIME, WEEKLY_OVERTIME, NIGHT, SATURDAY, SUNDAY, HOLIDAY, DEDUCTION }

data class PayLine(
    val kind: LineKind,
    val minutes: Int,
    val amount: Long,
    val name: String = "",
    /** Which shifts are in it, by occurrence id. */
    val shifts: List<String> = emptyList(),
)

data class PayResult(val lines: List<PayLine>, val shifts: List<Occurrence>, val paidMinutes: Int) {
    val gross: Long get() = lines.filter { it.kind != LineKind.DEDUCTION }.sumOf { it.amount }
    val net: Long get() = lines.sumOf { it.amount }
}

fun PayPeriod.containing(date: LocalDate): ClosedRange<LocalDate> = when (kind) {
    PeriodKind.WEEKLY -> weekOf(date, weekStart).let { it..it.plusDays(6) }
    PeriodKind.TWO_WEEKS -> {
        val a = anchor ?: weekOf(LocalDate.of(2027, 1, 4), weekStart)
        val start = a.plusDays(Math.floorDiv(ChronoUnit.DAYS.between(a, date), 14L) * 14)
        start..start.plusDays(13)
    }
    PeriodKind.TWICE_A_MONTH ->
        if (date.dayOfMonth <= 15) date.withDayOfMonth(1)..date.withDayOfMonth(15)
        else date.withDayOfMonth(16)..date.with(TemporalAdjusters.lastDayOfMonth())
    PeriodKind.MONTHLY -> {
        val here = date.onDay(day)
        val start = if (date.isBefore(here)) date.withDayOfMonth(1).minusMonths(1).onDay(day) else here
        start..start.withDayOfMonth(1).plusMonths(1).onDay(day).minusDays(1)
    }
}

/** The day of this month, or its last day when the month is shorter. */
private fun LocalDate.onDay(day: Int): LocalDate = withDayOfMonth(day.coerceIn(1, lengthOfMonth()))

fun weekOf(date: LocalDate, weekStart: Int): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.of(weekStart)))

/** Minutes of a shift that are paid, as offsets from its start. */
private fun paidOffsets(o: Occurrence): List<Int> {
    val total = o.minutes
    val pause = o.breakMinutes.coerceIn(0, total)
    val wanted = o.breakStart?.let { Math.floorMod(it - o.startMinute, DAY_MINUTES) } ?: ((total - pause) / 2)
    val at = wanted.coerceIn(0, total - pause)
    return (0 until total).filter { it < at || it >= at + pause }
}

private data class Bucket(val kind: LineKind, val rate: Long, val percent: Int, val amount: Long)

/**
 * Pay for the shifts that start from [from] to [to]. Overtime and extras are both worked out from the base rate.
 * Every line is rounded once, half up, and the total is the sum of the lines.
 */
fun Roster.payFor(jobId: Long, from: LocalDate, to: LocalDate, phone: ZoneId, until: java.time.Instant? = null): PayResult {
    // Weekly overtime depends on the whole week, so start counting where the first week begins.
    val firstWeek = weekOf(from, payRules(jobId, from).period.weekStart)
    val sums = linkedMapOf<Bucket, Long>()
    val minutesIn = linkedMapOf<Bucket, Int>()
    val shiftsIn = linkedMapOf<Bucket, LinkedHashSet<String>>()
    val shown = mutableListOf<Occurrence>()
    var week = firstWeek
    var regularThisWeek = 0
    var paid = 0

    fun add(bucket: Bucket, minutes: Int, o: Occurrence) {
        if (minutes == 0) return
        // In 1/6000 of the smallest unit, so nothing is rounded before the end.
        val part = if (bucket.amount > 0) minutes * bucket.amount * 100 else minutes * bucket.rate * bucket.percent
        sums.merge(bucket, part, Long::plus)
        minutesIn.merge(bucket, minutes, Int::plus)
        shiftsIn.getOrPut(bucket) { linkedSetOf() } += o.id
    }

    for (date in days(firstWeek, to)) {
        val rules = payRules(jobId, date)
        weekOf(date, rules.period.weekStart).let { if (it != week) { week = it; regularThisWeek = 0 } }
        var today = 0
        for (o in occurrences(jobId, date, phone).filter { it.works }) {
            if (until != null && o.end.toInstant().isAfter(until)) continue
            val counts = !date.isBefore(from)
            val offsets = paidOffsets(o)
            val length = offsets.size
            val rate = o.type.at(date).rate ?: rules.rate
            val dailyOver = rules.dailyLimit?.let { limit -> (today + length - maxOf(limit, today)).coerceIn(0, length) } ?: 0
            val regular = length - dailyOver
            val weeklyOver = rules.weeklyLimit
                ?.let { limit -> (regularThisWeek + regular - maxOf(limit, regularThisWeek)).coerceIn(0, regular) } ?: 0
            today += length
            regularThisWeek += regular
            if (!counts) continue
            shown += o
            paid += length
            add(Bucket(LineKind.NORMAL, rate, 100, 0), regular - weeklyOver, o)
            add(Bucket(LineKind.DAILY_OVERTIME, rate, rules.dailyPercent, 0), dailyOver, o)
            add(Bucket(LineKind.WEEKLY_OVERTIME, rate, rules.weeklyPercent, 0), weeklyOver, o)
            if (rules.extras.isNotEmpty()) extras(o, offsets, rules, rate).forEach { (b, m) -> add(b, m, o) }
        }
    }

    val lines = sums.map { (b, total) ->
        PayLine(b.kind, minutesIn.getValue(b), divide(total, 6000), shifts = shiftsIn.getValue(b).toList())
    }.sortedBy { it.kind }
    val gross = lines.sumOf { it.amount }
    val last = payRules(jobId, to)
    val off = if (gross <= 0) emptyList() else
        last.deductions.sortedBy { it.percentX100 == null }.map { d ->
            val amount = d.percentX100?.let { divide(gross * it, 10_000) } ?: d.fixed ?: 0
            PayLine(LineKind.DEDUCTION, 0, -amount, d.name)
        }
    return PayResult(lines + off, shown, paid)
}

private fun Roster.extras(o: Occurrence, offsets: List<Int>, rules: PayRules, rate: Long): Map<Bucket, Int> {
    val counted = linkedMapOf<Bucket, Int>()
    val worth = rules.extras.associateWith { e ->
        Bucket(LineKind.valueOf(e.kind.name), rate, if (e.amount != null) 0 else e.percent ?: 0, e.amount ?: 0)
    }
    var date: LocalDate? = null
    var holiday = false
    for (offset in offsets) {
        val at = o.start.plusMinutes(offset.toLong())
        val day = at.toLocalDate()
        if (day != date) { date = day; holiday = holiday(day) != null }
        val minute = at.hour * 60 + at.minute
        val hits = rules.extras.filter { e ->
            when (e.kind) {
                ExtraKind.NIGHT -> if (e.start < e.end) minute in e.start until e.end else minute >= e.start || minute < e.end
                ExtraKind.SATURDAY -> day.dayOfWeek == DayOfWeek.SATURDAY
                ExtraKind.SUNDAY -> day.dayOfWeek == DayOfWeek.SUNDAY
                ExtraKind.HOLIDAY -> holiday
            }
        }
        val used = if (rules.highestExtraOnly) listOfNotNull(hits.maxByOrNull { e -> e.amount?.times(100) ?: (rate * (e.percent ?: 0)) }) else hits
        used.forEach { counted.merge(worth.getValue(it), 1, Int::plus) }
    }
    return counted
}

private fun divide(value: Long, by: Long): Long =
    BigDecimal.valueOf(value).divide(BigDecimal.valueOf(by), 0, RoundingMode.HALF_UP).toLong()
