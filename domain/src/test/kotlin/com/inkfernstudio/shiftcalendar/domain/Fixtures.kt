package com.inkfernstudio.shiftcalendar.domain

import java.time.LocalDate
import java.time.ZoneId

val UTC: ZoneId = ZoneId.of("UTC")
val BERLIN: ZoneId = ZoneId.of("Europe/Berlin")

fun d(text: String): LocalDate = LocalDate.parse(text)

fun hm(h: Int, m: Int = 0) = h * 60 + m

/** One job with a shift type per slot. Returns the roster, the job and the type ids. */
fun setUp(vararg slots: Slot): Triple<Roster, Long, List<Long>> {
    var (r, job) = Roster().addJob("Work", 0)
    val ids = slots.map { s ->
        val (next, id) = r.addType(ShiftType(0, job, s.letter, s.name, s.color, s.kind, versions = listOf(TypeVersion(start = s.start, end = s.end))))
        r = next
        id
    }
    return Triple(r, job, ids)
}

fun withShift(start: Int, end: Int, pause: Int = 0, vararg dates: String): Pair<Roster, Long> {
    val (r, job, ids) = setUp(Slot.WORK, Slot.OFF)
    val type = r.type(ids[0])!!.copy(versions = listOf(TypeVersion(start = start, end = end, breakMinutes = pause)))
    return r.updateType(type).paint(job, dates.map(::d), ids[0]) to job
}

fun fourOnFourOff(): Pair<Roster, Long> {
    val (r, job, ids) = setUp(Slot.DAY12, Slot.OFF)
    return r.usePattern(job, "4/4", List(4) { ids[0] } + List(4) { ids[1] }, d("2027-01-01"), 0) to job
}
