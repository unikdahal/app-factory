package com.inkfernstudio.shiftcalendar.domain

import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
enum class ThemeChoice { SYSTEM, LIGHT, DARK, BLACK }

@Serializable
data class Settings(
    val weekStart: Int = 1,
    /** Null follows the phone. */
    val clock24: Boolean? = null,
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val haptics: Boolean = true,
    val sound: Int = 0,
    val soundUri: String? = null,
    val soundUriName: String? = null,
    val vibrate: Boolean = true,
    val snoozeMinutes: Int = 10,
    val backupReminder: Boolean = false,
    /** The job that the widgets show. Null shows all. */
    val widgetJob: Long? = null,
    val alarmsReady: Boolean = false,
    val alarmCardDone: Boolean = false,
    val setUp: Boolean = false,
)

/** The one document the app saves. */
@Serializable
data class AppData(
    val roster: Roster = Roster(),
    val settings: Settings = Settings(),
    val log: List<AlarmEvent> = emptyList(),
    val removed: List<Removed> = emptyList(),
    val lastBackup: Long? = null,
)

/** A deleted job, kept for 30 days. */
@Serializable
data class Removed(val name: String, val at: Long, val piece: Roster)

val AppJson = Json { ignoreUnknownKeys = true; encodeDefaults = false }

@Serializable
private data class Envelope(val app: String, val version: Int, val kind: String, val savedAt: Long, val sum: String, val body: String)

const val FILE_VERSION = 1
private const val APP = "shift-calendar"

enum class FileProblem { NOT_OURS, DAMAGED, TOO_NEW, WRONG_KIND }

class FileRefused(val problem: FileProblem) : Exception(problem.name)

private fun sum(text: String): String =
    MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }.take(32)

private fun wrap(kind: String, body: String, at: Instant): String =
    AppJson.encodeToString(Envelope.serializer(), Envelope(APP, FILE_VERSION, kind, at.toEpochMilli(), sum(body), body))

private fun open(text: String, kind: String): Envelope {
    val envelope = try {
        AppJson.decodeFromString(Envelope.serializer(), text)
    } catch (_: SerializationException) {
        throw FileRefused(if (APP in text.take(200)) FileProblem.DAMAGED else FileProblem.NOT_OURS)
    } catch (_: IllegalArgumentException) {
        throw FileRefused(FileProblem.NOT_OURS)
    }
    if (envelope.app != APP) throw FileRefused(FileProblem.NOT_OURS)
    if (envelope.version > FILE_VERSION) throw FileRefused(FileProblem.TOO_NEW)
    if (envelope.sum != sum(envelope.body)) throw FileRefused(FileProblem.DAMAGED)
    if (envelope.kind != kind) throw FileRefused(FileProblem.WRONG_KIND)
    return envelope
}

fun writeBackup(data: AppData, at: Instant): String =
    wrap("backup", AppJson.encodeToString(AppData.serializer(), data.copy(log = emptyList())), at)

data class Backup(val data: AppData, val savedAt: Long)

fun readBackup(text: String): Backup {
    val envelope = open(text, "backup")
    return try {
        Backup(AppJson.decodeFromString(AppData.serializer(), envelope.body), envelope.savedAt)
    } catch (_: IllegalArgumentException) {
        throw FileRefused(FileProblem.DAMAGED)
    }
}

/** Puts [other] beside what is here. Every id moves up, so nothing can clash. */
fun Roster.add(other: Roster): Roster {
    val by = nextId
    return Roster(
        jobs = jobs + other.jobs.map { it.copy(id = it.id + by) },
        types = types + other.types.map { it.copy(id = it.id + by, jobId = it.jobId + by) },
        patterns = patterns + other.patterns.map { p -> p.copy(id = p.id + by, jobId = p.jobId + by, days = p.days.map { it + by }) },
        uses = uses + other.uses.map { it.copy(jobId = it.jobId + by, patternId = it.patternId + by) },
        changes = (changes + other.changes.map { c ->
            c.copy(jobId = c.jobId + by, leaveTypeId = c.leaveTypeId?.plus(by), shifts = c.shifts.map { it.copy(typeId = it.typeId + by) })
        }).sortedBy { it.date },
        pay = pay + other.pay.map { it.copy(jobId = it.jobId + by) },
        leaveTypes = leaveTypes + other.leaveTypes.map { it.copy(id = it.id + by) },
        notes = (notes + other.notes.filter { n -> notes.none { it.date == n.date } }).sortedBy { it.date },
        holidays = holidays + other.holidays.filter { it !in holidays },
        payslips = payslips + other.payslips.map { it.copy(jobId = it.jobId + by) },
        skipped = skipped,
        alarmsPausedUntil = alarmsPausedUntil,
        nextId = by + other.nextId,
    )
}

/** Only one job and what belongs to it. */
fun Roster.only(jobId: Long): Roster = Roster(
    jobs = jobs.filter { it.id == jobId },
    types = types.filter { it.jobId == jobId },
    patterns = patterns.filter { it.jobId == jobId },
    uses = uses.filter { it.jobId == jobId },
    changes = changes.filter { it.jobId == jobId },
    pay = pay.filter { it.jobId == jobId },
    payslips = payslips.filter { it.jobId == jobId },
    nextId = nextId,
)

@Serializable
private data class SharedType(val letter: String, val name: String, val color: Int, val kind: Kind, val start: Int, val end: Int)

@Serializable
private data class SharedDay(val date: Day, val shifts: List<Int>)

@Serializable
private data class SharedRoster(val name: String, val types: List<SharedType>, val days: List<SharedDay>)

/** A roster for someone else. It never holds pay, notes, alarms or the reason for a day off. */
fun Roster.writeShared(jobId: Long, name: String, from: LocalDate, to: LocalDate, phone: ZoneId, at: Instant): String {
    val kinds = mutableListOf<SharedType>()
    val shared = days(from, to).mapNotNull { d ->
        planned(jobId, d) ?: return@mapNotNull null
        SharedDay(d, occurrences(jobId, d, phone).map { o ->
            val t = SharedType(o.type.letter, o.type.name, o.type.color, o.type.kind, o.startMinute, o.endMinute)
            kinds.indexOf(t).takeIf { it >= 0 } ?: kinds.size.also { kinds += t }
        })
    }.toList()
    return wrap("roster", AppJson.encodeToString(SharedRoster.serializer(), SharedRoster(name, kinds, shared)), at)
}

data class SharedImport(val name: String, val days: Int, val roster: Roster, val savedAt: Long)

/** Reads a roster file as one person with every day written out. */
fun readShared(text: String): SharedImport {
    val envelope = open(text, "roster")
    val shared = try {
        AppJson.decodeFromString(SharedRoster.serializer(), envelope.body)
    } catch (_: IllegalArgumentException) {
        throw FileRefused(FileProblem.DAMAGED)
    }
    if (shared.days.any { d -> d.shifts.any { it !in shared.types.indices } }) throw FileRefused(FileProblem.DAMAGED)
    val roster = Roster(
        jobs = listOf(Job(1, shared.name, 6, person = true)),
        types = shared.types.mapIndexed { i, t -> ShiftType(2L + i, 1, t.letter, t.name, t.color, t.kind, versions = listOf(TypeVersion(start = t.start, end = t.end))) },
        changes = shared.days.map { d -> DayChange(1, d.date, d.shifts.map { Shift(2L + it) }) },
        nextId = 2L + shared.types.size,
    )
    return SharedImport(shared.name, shared.days.size, roster, envelope.savedAt)
}

/** How many days differ between two people's rosters, by letter and time. */
fun changedDays(old: Roster, oldJob: Long, new: Roster, newJob: Long, from: LocalDate, to: LocalDate, phone: ZoneId): Int {
    fun Roster.look(job: Long, d: LocalDate) = occurrences(job, d, phone).map { listOf(it.type.letter, it.startMinute, it.endMinute, it.type.kind) }
    return days(from, to).count { old.look(oldJob, it) != new.look(newJob, it) }
}

private fun csv(value: String): String {
    // A cell that starts like a formula gets an apostrophe, so a spreadsheet shows it and doesn't run it.
    val safe = if (value.firstOrNull() in listOf('=', '+', '-', '@', '\t') && value.toDoubleOrNull() == null) "'$value" else value
    return if (safe.any { it in ",\"\r\n" }) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
}

fun writeCsv(header: List<String>, rows: List<List<String>>): String =
    "\uFEFF" + (listOf(header) + rows).joinToString("") { row -> row.joinToString(",") { csv(it) } + "\r\n" }

private val ICS_TIME = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")

private fun icsText(value: String) = value.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\n", "\\n").replace("\r", "")

/** Lines longer than 75 bytes continue on the next one, as RFC 5545 asks. */
private fun fold(line: String): String {
    val out = StringBuilder()
    var bytes = 0
    line.codePoints().forEach { c ->
        val s = String(Character.toChars(c))
        val size = s.toByteArray().size
        if (bytes + size > 74) { out.append("\r\n "); bytes = 1 }
        out.append(s)
        bytes += size
    }
    return out.append("\r\n").toString()
}

fun writeIcs(shifts: List<Occurrence>, at: Instant): String = buildString {
    append(fold("BEGIN:VCALENDAR")); append(fold("VERSION:2.0")); append(fold("PRODID:-//Inkfern Studio//Shift Calendar//EN"))
    for (o in shifts.filter { it.works }) {
        append(fold("BEGIN:VEVENT"))
        append(fold("UID:${o.id.replace('|', '-')}@shiftcalendar"))
        append(fold("DTSTAMP:${ICS_TIME.format(at.atOffset(ZoneOffset.UTC))}"))
        append(fold("DTSTART:${ICS_TIME.format(o.start.withZoneSameInstant(ZoneOffset.UTC))}"))
        append(fold("DTEND:${ICS_TIME.format(o.end.withZoneSameInstant(ZoneOffset.UTC))}"))
        append(fold("SUMMARY:${icsText(o.type.name)}"))
        append(fold("END:VEVENT"))
    }
    append(fold("END:VCALENDAR"))
}
