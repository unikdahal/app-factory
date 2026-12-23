package com.inkfernstudio.shiftcalendar.domain

import java.time.Instant
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class AlarmTest {
    private fun ruled(start: Int, rule: AlarmRule, vararg dates: String): Pair<Roster, Long> {
        val (r, job) = withShift(start, start + 60, 0, *dates)
        return r.copy(types = r.types.map { if (it.kind == Kind.WORK) it.copy(alarm = rule) else it }) to job
    }
    private val now: Instant = Instant.parse("2027-03-01T00:00:00Z")

    @Test fun ringsOnTheDayBefore() {
        val (r, _) = ruled(30, AlarmRule(wake = 90), "2027-03-10")
        assertEquals("2027-03-09T23:00:00Z", Instant.ofEpochMilli(r.planAlarms(now, UTC).single().at).toString())
    }

    @Test fun seesTomorrowsShiftWhoseAlarmIsToday() {
        val (r, _) = ruled(30, AlarmRule(wake = 90), "2027-03-02")
        assertEquals(1, r.planAlarms(Instant.parse("2027-03-01T22:59:00Z"), UTC).size)
        assertEquals(0, r.planAlarms(Instant.parse("2027-03-01T23:00:00Z"), UTC).size)
    }

    @Test fun leaveSickSkipAndPauseSilence() {
        val (r, job) = ruled(hm(8), AlarmRule(wake = 60, leaveHome = 20), "2027-03-02", "2027-03-03")
        assertEquals(4, r.planAlarms(now, UTC).size)
        assertEquals(2, r.sick(job, d("2027-03-02")).planAlarms(now, UTC).size)
        val first = r.planAlarms(now, UTC).first()
        val skipped = r.copy(skipped = setOf(first.id))
        assertEquals(3, skipped.planAlarms(now, UTC).size)
        assertEquals(4, skipped.planAlarms(now, UTC, withSkipped = true).size)
        assertEquals(2, r.copy(alarmsPausedUntil = d("2027-03-02")).planAlarms(now, UTC).size)
        assertTrue(skipped.tidySkipped(d("2027-04-01")).skipped.isEmpty())
        assertEquals(skipped, skipped.tidySkipped(d("2027-03-02")))
        assertNull(r.copy(alarmsPausedUntil = d("2027-03-02")).tidySkipped(d("2027-03-03")).alarmsPausedUntil)
    }

    @Test fun otherPeopleNeverRing() {
        val (r, _) = ruled(hm(8), AlarmRule(wake = 60), "2027-03-02")
        assertTrue(r.copy(jobs = r.jobs.map { it.copy(person = true) }).planAlarms(now, UTC).isEmpty())
    }

    @Test fun idsAreUniqueAndSorted() {
        val (r, _) = fourOnFourOff()
        val a = r.copy(types = r.types.map { it.copy(alarm = AlarmRule(60, 45, 20)) }).setNote(d("2027-03-05"), "Call", hm(9)).planAlarms(now, BERLIN)
        assertEquals(30, a.size)
        assertEquals(30, a.map { it.id }.toSet().size)
        assertEquals(a.sortedBy { it.at }, a)
        assertEquals(1, a.count { it.kind == AlarmKind.NOTE })
    }

    @Test fun logKeepsTheNewest() {
        var log = emptyList<AlarmEvent>()
        repeat(80) { log = log.record(AlarmEvent("$it", "x", AlarmKind.WAKE, it.toLong(), 0, AlarmResult.RINGING)) }
        log = log.record(AlarmEvent("79", "x", AlarmKind.WAKE, 79, 0, AlarmResult.STOPPED))
        assertEquals(60, log.size)
        assertEquals(AlarmResult.STOPPED, log.last().result)
    }
}

class LeaveTest {
    private val type = LeaveType(500, "Holiday", 2500)

    @Test fun offDaysCostNothing() {
        // Friday to Monday with a free weekend.
        val (r, job) = withShift(hm(8), hm(16), 30, "2027-03-05", "2027-03-08")
        val off = r.types.first { it.kind == Kind.OFF }.id
        val l = r.paint(job, listOf(d("2027-03-06"), d("2027-03-07")), off).copy(leaveTypes = listOf(type))
            .takeLeave(job, 500, d("2027-03-05"), d("2027-03-08"), UTC)
        val b = l.leaveBalance(type, d("2027-03-07"))
        assertEquals(listOf(100, 100, 2300), listOf(b.used, b.booked, b.left))
        assertEquals(900, l.leaveBalance(type.copy(inHours = true), d("2027-03-07")).let { it.used + it.booked })
        assertEquals(true, l.isOff(job, d("2027-03-05")))
        val rep = l.report(listOf(job), d("2027-03-05"), d("2027-03-08"), UTC)
        assertEquals(listOf(0, 2, 2), listOf(rep.shifts, rep.leaveDays, rep.daysOff))
    }

    @Test fun leaveYear() {
        val y = type.copy(yearStartMonth = 4, yearStartDay = 6).yearOf(d("2027-04-05"))
        assertEquals(d("2026-04-06"), y.start)
        assertEquals(d("2027-04-05"), y.endInclusive)
    }

    @Test fun nightsAndWeekends() {
        val (r, job) = withShift(hm(22), hm(6), 0, "2027-03-05", "2027-03-06")
        val rep = r.report(listOf(job), d("2027-03-01"), d("2027-03-31"), UTC)
        assertEquals(listOf(2, 2, 1, 960), listOf(rep.shifts, rep.nights, rep.weekendDays, rep.minutes))
    }
}

class FilesTest {
    private val at = Instant.parse("2027-01-01T00:00:00Z")

    private fun refused(problem: FileProblem, block: () -> Unit) = try {
        block()
        fail("should be refused")
    } catch (e: FileRefused) {
        assertEquals(problem, e.problem)
    }

    @Test fun backupComesBackTheSame() {
        val random = Random(3)
        repeat(40) {
            var (r, job) = fourOnFourOff()
            val ids = r.types.map { it.id }
            repeat(20) {
                val day = d("2027-01-01").plusDays(random.nextLong(90))
                r = when (random.nextInt(5)) {
                    0 -> r.paint(job, listOf(day), ids.random(random))
                    1 -> r.setNote(day, "Müller, \"ok\" 夜勤", 60)
                    2 -> r.setHoliday(day, "H", random.nextBoolean())
                    3 -> r.setDay(job, day, listOf(Shift(ids[0], 60, 120, 5, AlarmRule(5))))
                    else -> r.setPayRules(PayRules(job, day, 1234, extras = listOf(Extra(ExtraKind.NIGHT, percent = 5))))
                }
            }
            val data = AppData(r, Settings(weekStart = 7))
            assertEquals(data, readBackup(writeBackup(data, at)).data)
        }
    }

    @Test fun badFilesAreRefused() {
        val good = writeBackup(AppData(fourOnFourOff().first), at)
        refused(FileProblem.NOT_OURS) { readBackup("hello") }
        refused(FileProblem.NOT_OURS) { readBackup("{\"a\":1}") }
        refused(FileProblem.DAMAGED) { readBackup(good.dropLast(40)) }
        refused(FileProblem.DAMAGED) { readBackup(good.replace("Work", "Wark")) }
        refused(FileProblem.TOO_NEW) { readBackup(good.replace("\"version\":1", "\"version\":2")) }
        refused(FileProblem.WRONG_KIND) { readShared(good) }
    }

    /** A file as version 1 writes it. It must stay readable for ever. */
    @Test fun versionOneStaysReadable() {
        val text = javaClass.getResource("/backup-v1.json")!!.readText()
        val r = readBackup(text).data.roster
        assertEquals("Work", r.jobs.single().name)
        assertEquals(false, r.isOff(r.jobs.single().id, d("2027-01-04")))
    }

    @Test fun addingNeverClashes() {
        val (a, _) = fourOnFourOff()
        val both = a.add(a)
        assertEquals(2, both.jobs.map { it.id }.toSet().size)
        assertEquals(both.types.size, both.types.map { it.id }.toSet().size)
        for (day in days(d("2027-01-01"), d("2027-02-01"))) {
            assertEquals(both.occurrences(both.jobs[0].id, day, UTC).map { it.startMinute }, both.occurrences(both.jobs[1].id, day, UTC).map { it.startMinute })
        }
    }

    @Test fun sharedRosterHidesWhatIsPrivate() {
        val (r, job) = fourOnFourOff()
        val mine = r.setNote(d("2027-01-02"), "SECRET").setPayRules(PayRules(job, rate = 98765)).sick(job, d("2027-01-03"))
        val text = mine.writeShared(job, "Asha", d("2027-01-01"), d("2027-03-01"), UTC, at)
        assertFalse("SECRET" in text || "98765" in text || "SICK" in text)
        val got = readShared(text)
        assertEquals("Asha", got.name)
        assertEquals(60, got.days)
        assertEquals(true, got.roster.isOff(1, d("2027-01-03")))
        assertEquals(0, changedDays(mine, job, got.roster, 1, d("2027-01-01"), d("2027-03-01"), UTC))
        assertEquals(1, changedDays(r, job, got.roster, 1, d("2027-01-01"), d("2027-03-01"), UTC))
    }

    @Test fun csvIsSafe() {
        assertEquals("\uFEFFa,b\r\n\"x,\"\"y\"\"\",'=1+1\r\n-5.00,\r\n", writeCsv(listOf("a", "b"), listOf(listOf("x,\"y\"", "=1+1"), listOf("-5.00", ""))))
    }

    @Test fun icsHoldsRealTimes() {
        val (r, job) = withShift(hm(22), hm(6), 0, "2027-03-27")
        val named = r.copy(types = r.types.map { it.copy(name = "Night, ward 7; " + "ü".repeat(60)) })
        val text = writeIcs(named.occurrences(job, d("2027-03-27"), BERLIN), at)
        assertTrue("DTSTART:20270327T210000Z\r\n" in text)
        assertTrue("DTEND:20270328T040000Z\r\n" in text)
        assertTrue(text.split("\r\n").all { it.toByteArray().size <= 75 })
        assertTrue("Night\\, ward 7\\;" in text)
    }
}
