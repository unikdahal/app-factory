package com.inkfernstudio.shiftcalendar.domain

import java.time.LocalDate
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarTest {
    @Test fun patternAhead() {
        val (r, job) = fourOnFourOff()
        assertEquals(6, r.uses.single().position(d("2027-12-25"), 8))
        assertEquals(true, r.isOff(job, d("2027-12-25")))
        assertEquals(false, r.isOff(job, d("2027-01-04")))
    }

    @Test fun patternBeforeItsStart() {
        val (r, job) = fourOnFourOff()
        assertEquals(7, r.uses.single().position(d("2026-12-31"), 8))
        assertNull("the pattern isn't in use yet", r.planned(job, d("2026-12-31")))
    }

    @Test fun presetLengths() {
        assertEquals(listOf(7, 8, 16, 8, 14, 28, 28, 3, 6), Preset.entries.map { it.sequence.size })
        assertEquals(7, Preset.TWO_TWO_THREE.sequence.count { it != Slot.OFF })
        assertEquals(14, Preset.DUPONT.sequence.count { it != Slot.OFF })
    }

    @Test fun nightOverMidnightBelongsToItsFirstDay() {
        val (r, job) = withShift(hm(22), hm(6), 0, "2027-03-10")
        val o = r.occurrences(job, d("2027-03-10"), UTC).single()
        assertEquals(480, o.minutes)
        assertEquals(d("2027-03-11"), o.end.toLocalDate())
        assertTrue(r.occurrences(job, d("2027-03-11"), UTC).isEmpty())
    }

    @Test fun equalTimesAreADay() {
        val (r, job) = withShift(hm(8), hm(8), 0, "2027-03-10")
        assertEquals(1440, r.occurrences(job, d("2027-03-10"), UTC).single().minutes)
    }

    @Test fun clocksGoForwardAndBack() {
        val (r, job) = withShift(hm(22), hm(6), 0, "2027-03-27", "2027-10-30")
        assertEquals(7 * 60, r.occurrences(job, d("2027-03-27"), BERLIN).single().minutes)
        assertEquals(9 * 60, r.occurrences(job, d("2027-10-30"), BERLIN).single().minutes)
    }

    @Test fun skippedAndDoubledTimes() {
        assertEquals("03:00", wallTime(d("2027-03-28"), hm(2, 30), BERLIN).toLocalTime().toString())
        assertEquals("+02:00", wallTime(d("2027-10-31"), hm(2, 30), BERLIN).offset.id)
    }

    @Test fun changingADayKeepsThePattern() {
        val (r, job) = fourOnFourOff()
        val off = r.types.first { it.kind == Kind.OFF }.id
        val changed = r.setDay(job, d("2027-01-02"), listOf(Shift(off)))
        assertEquals(true, changed.isOff(job, d("2027-01-02")))
        assertEquals(false, changed.isOff(job, d("2027-01-03")))
        assertEquals(r, changed.backToPattern(job, d("2027-01-02")))
        // Painting what the pattern says anyway leaves no mark.
        assertEquals(r, changed.paint(job, listOf(d("2027-01-02")), r.types.first { it.kind == Kind.WORK }.id))
    }

    @Test fun aNewPatternKeepsHistory() {
        val (r, job) = fourOnFourOff()
        val work = r.types.first { it.kind == Kind.WORK }.id
        val next = r.usePattern(job, "always", listOf(work), d("2027-02-01"), 0)
        for (day in days(d("2027-01-01"), d("2027-01-31"))) assertEquals(r.planned(job, day), next.planned(job, day))
        assertEquals(false, next.isOff(job, d("2027-06-06")))
        assertEquals("replacing it on the same day leaves no rest", 1, next.usePattern(job, "x", listOf(work), d("2027-01-01"), 0).uses.size)
    }

    @Test fun swapExchangesDays() {
        val (r, job) = fourOnFourOff()
        val s = r.swap(job, d("2027-01-04"), d("2027-01-05"))
        assertEquals(true, s.isOff(job, d("2027-01-04")))
        assertEquals(false, s.isOff(job, d("2027-01-05")))
        assertEquals(Reason.SWAP, s.change(job, d("2027-01-05"))?.reason)
    }

    @Test fun newTimesFromADateKeepThePast() {
        val (r, job) = fourOnFourOff()
        val t = r.types.first { it.kind == Kind.WORK }
        val next = r.updateType(t.withTimes(TypeVersion(start = hm(9), end = hm(17)), d("2027-01-09")))
        assertEquals(hm(7), next.occurrences(job, d("2027-01-04"), UTC).single().startMinute)
        assertEquals(hm(9), next.occurrences(job, d("2027-01-09"), UTC).single().startMinute)
        val all = r.updateType(t.withTimes(TypeVersion(start = hm(9), end = hm(17)), null))
        assertEquals(hm(9), all.occurrences(job, d("2027-01-04"), UTC).single().startMinute)
    }

    @Test fun usedTypesAreOnlyHidden() {
        val (r, job) = fourOnFourOff()
        val id = r.types.first { it.kind == Kind.WORK }.id
        assertTrue(r.removeType(id).type(id)!!.archived)
        assertEquals(1, r.removeType(id).occurrences(job, d("2027-01-01"), UTC).size)
        val (more, extra) = r.addType(ShiftType(0, job, "X", "Extra", 0, versions = listOf(TypeVersion(start = 0, end = 60))))
        assertNull(more.removeType(extra).type(extra))
    }

    @Test fun nextShiftDuringAndBetween() {
        val (r, _) = withShift(hm(22), hm(6), 0, "2027-03-10", "2027-03-12")
        val during = r.nextShift(d("2027-03-11").atTime(2, 0).atZone(UTC))
        assertEquals(d("2027-03-10"), during.current?.date)
        assertEquals(d("2027-03-12"), during.next?.date)
        assertNull(r.nextShift(d("2027-03-11").atTime(6, 0).atZone(UTC)).current)
        assertNull(r.nextShift(d("2027-04-01").atTime(6, 0).atZone(UTC)).next)
    }

    @Test fun daysOffTogetherNeedAPlan() {
        val (r, job) = fourOnFourOff()
        val (both, empty) = r.addJob("Partner", 1, person = true)
        assertTrue(both.daysOffTogether(listOf(job, empty), d("2027-01-01"), 10).isEmpty())
        assertEquals(listOf(5, 6, 7, 8), r.daysOffTogether(listOf(job), d("2027-01-01"), 4).map { it.dayOfMonth })
        assertEquals(d("2027-01-23"), r.nextFreeWeekend(d("2027-01-10")))
    }

    @Test fun overlapsAlsoWithTheNightBefore() {
        val (r, job) = withShift(hm(22), hm(6), 0, "2027-03-10")
        val work = r.types.first { it.kind == Kind.WORK }.id
        val early = r.setDay(job, d("2027-03-11"), listOf(Shift(work, start = hm(5), end = hm(12))))
        assertTrue(early.overlaps(listOf(job), d("2027-03-11"), UTC))
        val later = r.setDay(job, d("2027-03-11"), listOf(Shift(work, start = hm(6), end = hm(12))))
        assertFalse(later.overlaps(listOf(job), d("2027-03-11"), UTC))
    }

    @Test fun copyLeavesUnplannedDaysAlone() {
        val (r, job) = withShift(hm(8), hm(16), 0, "2027-03-01", "2027-03-03")
        val c = r.copyDays(job, d("2027-03-01"), d("2027-03-08"), 7)
        assertEquals(1, c.planned(job, d("2027-03-08"))?.size)
        assertNull(c.planned(job, d("2027-03-09")))
        assertEquals(2, c.filledDays(job, d("2027-03-08"), 7))
    }

    @Test fun typesMove() {
        val (r, _, ids) = setUp(Slot.MORNING, Slot.AFTERNOON, Slot.NIGHT)
        assertEquals(listOf(ids[1], ids[0], ids[2]), r.moveType(ids[0], 1).types.map { it.id })
        assertEquals(r, r.moveType(ids[0], -1))
    }

    @Test fun undoAfterAnyEditsGivesTheSameRoster() {
        val random = Random(7)
        repeat(60) {
            val (start, job) = fourOnFourOff()
            val ids = start.types.map { it.id }
            var h = History(start)
            val seen = mutableListOf(start)
            repeat(30) {
                val day: LocalDate = d("2027-01-01").plusDays(random.nextLong(60))
                val other = day.plusDays(random.nextLong(1, 9))
                val next = when (random.nextInt(6)) {
                    0 -> h.now.paint(job, days(day, other).toList(), ids.random(random))
                    1 -> h.now.clear(job, listOf(day))
                    2 -> h.now.swap(job, day, other)
                    3 -> h.now.sick(job, day)
                    4 -> h.now.copyDays(job, day, other, 5)
                    else -> h.now.usePattern(job, "p", ids.shuffled(random), day, 0)
                }
                if (next != h.now) seen += next
                h = h.push(next)
            }
            for (expected in seen.dropLast(1).reversed()) { h = h.undo(); assertEquals(expected, h.now) }
            for (expected in seen.drop(1)) { h = h.redo(); assertEquals(expected, h.now) }
        }
    }
}
