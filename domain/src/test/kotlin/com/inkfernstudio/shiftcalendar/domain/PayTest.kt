package com.inkfernstudio.shiftcalendar.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PayTest {
    private fun total(start: Int, end: Int, pause: Int, rules: PayRules, vararg dates: String): PayResult {
        val (r, job) = withShift(start, end, pause, *dates)
        return r.setPayRules(rules.copy(jobId = job)).payFor(job, d(dates.first()), d(dates.last()), UTC)
    }

    private val base = PayRules(0, rate = 2000)
    private val week = arrayOf("2027-03-01", "2027-03-02", "2027-03-03", "2027-03-04", "2027-03-05")

    @Test fun unpaidBreak() = assertEquals(15000, total(hm(9), hm(17), 30, base, "2027-03-01").net)

    @Test fun nightExtra() {
        val p = total(hm(19), hm(7), 60, base.copy(extras = listOf(Extra(ExtraKind.NIGHT, percent = 25))), "2027-03-01")
        assertEquals(660, p.paidMinutes)
        assertEquals(420, p.lines.first { it.kind == LineKind.NIGHT }.minutes)
        assertEquals(25500, p.net)
    }

    @Test fun dailyOvertime() = assertEquals(22000, total(hm(8), hm(18, 30), 30, base.copy(dailyLimit = 480), "2027-03-01").net)

    @Test fun weeklyOvertime() = assertEquals(95000, total(hm(8), hm(17), 0, base.copy(weeklyLimit = 2400), *week).net)

    @Test fun bothLimitsCountOnce() =
        assertEquals(95000, total(hm(8), hm(17), 0, base.copy(weeklyLimit = 2400, dailyLimit = 480), *week).net)

    @Test fun weekendExtraFollowsTheClock() {
        val e = listOf(Extra(ExtraKind.SATURDAY, percent = 10), Extra(ExtraKind.SUNDAY, percent = 10))
        assertEquals(17200, total(hm(22), hm(6), 0, base.copy(extras = e), "2027-03-05").net)
    }

    @Test fun deductions() {
        val p = total(0, hm(0), 0, PayRules(0, rate = 100_000 / 24, deductions = emptyList()), "2027-03-01")
        assertEquals(1440, p.paidMinutes)
        val rules = PayRules(0, rate = 10_000, deductions = listOf(Deduction("Fee", fixed = 3000), Deduction("Tax", percentX100 = 2000)))
        val q = total(hm(8), hm(18), 0, rules, "2027-03-01")
        assertEquals(100_000, q.gross)
        assertEquals(77_000, q.net)
        assertEquals(listOf("Tax", "Fee"), q.lines.filter { it.kind == LineKind.DEDUCTION }.map { it.name })
    }

    @Test fun overlappingExtras() {
        val e = listOf(Extra(ExtraKind.NIGHT, percent = 25), Extra(ExtraKind.SUNDAY, amount = 600))
        // Sunday 00:00 to 06:00: both apply for six hours.
        assertEquals(12000 + 3000 + 3600, total(0, hm(6), 0, base.copy(extras = e), "2027-03-07").net)
        assertEquals(12000 + 3600, total(0, hm(6), 0, base.copy(extras = e, highestExtraOnly = true), "2027-03-07").net)
    }

    @Test fun holidayExtra() {
        val (r, job) = withShift(hm(8), hm(16), 0, "2027-12-25")
        val rules = PayRules(job, rate = 2000, extras = listOf(Extra(ExtraKind.HOLIDAY, percent = 100)))
        val h = r.setHoliday(d("2026-12-25"), "Christmas", everyYear = true).setPayRules(rules)
        assertEquals(32000, h.payFor(job, d("2027-12-25"), d("2027-12-25"), UTC).net)
    }

    @Test fun aNewRateLeavesThePast() {
        val (r, job) = withShift(hm(8), hm(16), 0, "2027-03-14", "2027-03-15")
        val p = r.setPayRules(PayRules(job, rate = 1000)).setPayRules(PayRules(job, from = d("2027-03-15"), rate = 2000))
        assertEquals(8000, p.payFor(job, d("2027-03-01"), d("2027-03-14"), UTC).net)
        assertEquals(24000, p.payFor(job, d("2027-03-01"), d("2027-03-31"), UTC).net)
    }

    @Test fun weeklyOvertimeSeesTheWholeWeek() {
        // The period starts on Thursday, but the hours since Monday still count.
        val (r, job) = withShift(hm(8), hm(18), 0, *week)
        val p = r.setPayRules(base.copy(jobId = job, weeklyLimit = 2400)).payFor(job, d("2027-03-04"), d("2027-03-05"), UTC)
        assertEquals(10 * 2000 + 10 * 3000L, p.net)
    }

    @Test fun roundingIsPerLine() {
        assertEquals(17, total(0, 1, 0, PayRules(0, rate = 999), "2027-03-01").net)
        assertEquals(1000, total(hm(8), hm(8, 20), 0, PayRules(0, rate = 3000), "2027-03-01").net)
    }

    @Test fun onlyWhatIsWorked() {
        val (r, job) = withShift(hm(8), hm(16), 0, "2027-03-01", "2027-03-02")
        val p = r.setPayRules(PayRules(job, rate = 1000))
        assertEquals(8000, p.payFor(job, d("2027-03-01"), d("2027-03-31"), UTC, d("2027-03-02").atTime(12, 0).atZone(UTC).toInstant()).net)
    }

    @Test fun periods() {
        fun p(kind: PeriodKind, date: String, day: Int = 1, anchor: String? = null) =
            PayPeriod(kind, anchor?.let(::d), day).containing(d(date)).let { "${it.start} ${it.endInclusive}" }
        assertEquals("2027-03-01 2027-03-07", p(PeriodKind.WEEKLY, "2027-03-07"))
        assertEquals("2027-03-05 2027-03-18", p(PeriodKind.TWO_WEEKS, "2027-03-18", anchor = "2027-02-05"))
        assertEquals("2027-01-22 2027-02-04", p(PeriodKind.TWO_WEEKS, "2027-02-04", anchor = "2027-02-05"))
        assertEquals("2027-02-16 2027-02-28", p(PeriodKind.TWICE_A_MONTH, "2027-02-20"))
        assertEquals("2027-02-28 2027-03-30", p(PeriodKind.MONTHLY, "2027-03-30", day = 31))
        assertEquals("2027-03-31 2027-04-29", p(PeriodKind.MONTHLY, "2027-03-31", day = 31))
        assertEquals("2026-12-25 2027-01-24", p(PeriodKind.MONTHLY, "2027-01-10", day = 25))
    }
}
