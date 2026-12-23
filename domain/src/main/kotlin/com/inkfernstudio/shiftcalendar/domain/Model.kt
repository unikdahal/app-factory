package com.inkfernstudio.shiftcalendar.domain

import java.time.LocalDate
import java.time.ZoneId
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

object DateIso : KSerializer<LocalDate> {
    override val descriptor = PrimitiveSerialDescriptor("LocalDate", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: LocalDate) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): LocalDate = LocalDate.parse(decoder.decodeString())
}

typealias Day = @Serializable(with = DateIso::class) LocalDate

const val DAY_MINUTES = 24 * 60

@Serializable
enum class Kind { WORK, OFF, ON_CALL, TRAINING }

/** Why a day differs from its pattern. */
@Serializable
enum class Reason { MANUAL, SWAP, SICK, LEAVE }

/** A job of the user, or the roster of another person ([person] is true). */
@Serializable
data class Job(
    val id: Long,
    val name: String,
    val color: Int = 0,
    val person: Boolean = false,
    val currency: String = "USD",
    /** Null follows the phone. */
    val zone: String? = null,
    /** The first day that no longer shows a pattern. History stays. */
    val archivedFrom: Day? = null,
) {
    fun zoneId(phone: ZoneId): ZoneId = zone?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: phone
}

/** Times of a shift type. A later version takes over on [from], so history keeps its old times and pay. */
@Serializable
data class TypeVersion(
    val from: Day? = null,
    val start: Int,
    val end: Int,
    val breakMinutes: Int = 0,
    /** Minute of the day when the break starts. Null puts it in the middle. */
    val breakStart: Int? = null,
    /** Hourly rate in the smallest unit of the currency. Null uses the job's rate. */
    val rate: Long? = null,
)

/** Minutes before the start of the shift. Null means none. */
@Serializable
data class AlarmRule(val wake: Int? = null, val second: Int? = null, val leaveHome: Int? = null) {
    val any: Boolean get() = wake != null || second != null || leaveHome != null
}

@Serializable
data class ShiftType(
    val id: Long,
    val jobId: Long,
    val letter: String,
    val name: String,
    val color: Int,
    val kind: Kind = Kind.WORK,
    val archived: Boolean = false,
    val versions: List<TypeVersion>,
    val alarm: AlarmRule = AlarmRule(),
) {
    fun at(date: LocalDate): TypeVersion =
        versions.filter { it.from == null || !it.from.isAfter(date) }.maxByOrNull { it.from ?: LocalDate.MIN } ?: versions.first()
}

/** One shift on one day. Anything that is null comes from its type. */
@Serializable
data class Shift(
    val typeId: Long,
    val start: Int? = null,
    val end: Int? = null,
    val breakMinutes: Int? = null,
    val alarm: AlarmRule? = null,
) {
    val custom: Boolean get() = start != null || end != null || breakMinutes != null || alarm != null
}

@Serializable
data class Pattern(val id: Long, val jobId: Long, val name: String, val days: List<Long>)

@Serializable
data class PatternUse(val jobId: Long, val patternId: Long, val from: Day, val index: Int, val to: Day? = null) {
    fun covers(date: LocalDate) = !date.isBefore(from) && (to == null || !date.isAfter(to))
}

@Serializable
data class DayChange(
    val jobId: Long,
    val date: Day,
    val shifts: List<Shift>,
    val reason: Reason = Reason.MANUAL,
    val leaveTypeId: Long? = null,
    /** What leave took off the balance: paid minutes of the shifts it replaced. */
    val leaveMinutes: Int = 0,
)

@Serializable
data class LeaveType(
    val id: Long,
    val name: String,
    /** Yearly amount: whole days times 100, or minutes when [inHours]. */
    val yearly: Int,
    val inHours: Boolean = false,
    val yearStartMonth: Int = 1,
    val yearStartDay: Int = 1,
    val carryOver: Int = 0,
    /** The leave year that the carry-over belongs to. */
    val carryYear: Int? = null,
)

@Serializable
data class DayNote(val date: Day, val text: String, val remindAt: Int? = null)

@Serializable
data class Holiday(val date: Day, val name: String, val everyYear: Boolean = false) {
    fun falls(on: LocalDate) = date == on || (everyYear && date.month == on.month && date.dayOfMonth == on.dayOfMonth)
}

/** Everything the user has made. Immutable, so undo is simply the value from before. */
@Serializable
data class Roster(
    val jobs: List<Job> = emptyList(),
    val types: List<ShiftType> = emptyList(),
    val patterns: List<Pattern> = emptyList(),
    val uses: List<PatternUse> = emptyList(),
    val changes: List<DayChange> = emptyList(),
    val pay: List<PayRules> = emptyList(),
    val leaveTypes: List<LeaveType> = emptyList(),
    val notes: List<DayNote> = emptyList(),
    val holidays: List<Holiday> = emptyList(),
    val payslips: List<Payslip> = emptyList(),
    /** Alarms the user silenced once. */
    val skipped: Set<String> = emptySet(),
    /** The last day without alarms while they are paused. */
    val alarmsPausedUntil: Day? = null,
    val nextId: Long = 1,
) {
    private val changeIndex: Map<Pair<Long, LocalDate>, DayChange> by lazy { changes.associateBy { it.jobId to it.date } }
    private val typeIndex: Map<Long, ShiftType> by lazy { types.associateBy { it.id } }
    private val noteIndex: Map<LocalDate, DayNote> by lazy { notes.associateBy { it.date } }

    fun type(id: Long): ShiftType? = typeIndex[id]
    fun job(id: Long): Job? = jobs.firstOrNull { it.id == id }
    fun change(jobId: Long, date: LocalDate): DayChange? = changeIndex[jobId to date]
    fun note(date: LocalDate): DayNote? = noteIndex[date]
    fun holiday(date: LocalDate): Holiday? = holidays.firstOrNull { it.falls(date) }
    val myJobs: List<Job> get() = jobs.filter { !it.person }
    val people: List<Job> get() = jobs.filter { it.person }
}
