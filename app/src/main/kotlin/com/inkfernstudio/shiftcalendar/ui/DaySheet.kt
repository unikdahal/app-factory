package com.inkfernstudio.shiftcalendar.ui

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.inkfernstudio.shiftcalendar.R
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.inkfernstudio.shiftcalendar.domain.AppData
import com.inkfernstudio.shiftcalendar.domain.Extra
import com.inkfernstudio.shiftcalendar.domain.Holiday
import com.inkfernstudio.shiftcalendar.domain.Kind
import com.inkfernstudio.shiftcalendar.domain.LeaveType
import com.inkfernstudio.shiftcalendar.domain.Reason
import com.inkfernstudio.shiftcalendar.domain.Roster
import com.inkfernstudio.shiftcalendar.domain.Shift
import com.inkfernstudio.shiftcalendar.domain.backToPattern
import com.inkfernstudio.shiftcalendar.domain.copyDays
import com.inkfernstudio.shiftcalendar.domain.days
import com.inkfernstudio.shiftcalendar.domain.filledDays
import com.inkfernstudio.shiftcalendar.domain.occurrences
import com.inkfernstudio.shiftcalendar.domain.overlaps
import com.inkfernstudio.shiftcalendar.domain.patternShifts
import com.inkfernstudio.shiftcalendar.domain.payFor
import com.inkfernstudio.shiftcalendar.domain.planned
import com.inkfernstudio.shiftcalendar.domain.setDay
import com.inkfernstudio.shiftcalendar.domain.setHoliday
import com.inkfernstudio.shiftcalendar.domain.setNote
import com.inkfernstudio.shiftcalendar.domain.sick
import com.inkfernstudio.shiftcalendar.domain.swap
import com.inkfernstudio.shiftcalendar.domain.takeLeave
import com.inkfernstudio.shiftcalendar.domain.weekOf
import java.time.LocalDate


private data class Editing(val jobId: Long, val index: Int?, val shift: Shift)

/** Everything about one day. */
@Composable
fun DaySheet(data: AppData, date: LocalDate, jobs: List<Long>, onClose: () -> Unit) {
    val c = ctx()
    val nav = LocalNav.current
    val roster = data.roster
    val zone = phoneZone()
    var editing by remember(date) { mutableStateOf<Editing?>(null) }
    var swapping by remember(date) { mutableStateOf<Long?>(null) }
    var leave by remember(date) { mutableStateOf<Long?>(null) }
    var note by remember(date) { mutableStateOf(false) }
    var holiday by remember(date) { mutableStateOf(false) }
    var copying by remember(date) { mutableStateOf<Long?>(null) }
    Sheet(onClose) {
        val e = editing
        if (e != null) {
            ShiftEditor(data, date, e) { editing = null }
            return@Sheet
        }
        Column {
            Text(dayLong(c, date).replaceFirstChar { it.titlecase(localeOf(c)) }, Modifier.semantics { heading() }, style = Type.title)
            roster.holiday(date)?.let { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Glyph(Icon.Star, 16.dp, tones.act); Text(it.name, style = Type.smallStrong, color = tones.act) } }
        }
        jobs.forEach { jobId ->
            val job = roster.job(jobId) ?: return@forEach
            val list = roster.occurrences(jobId, date, zone)
            val change = roster.change(jobId, date)
            if (jobs.size > 1) Heading(job.name)
            when (change?.reason) {
                Reason.LEAVE -> StateRow(Icon.Leaf, Palette.LEAVE, roster.leaveTypes.firstOrNull { it.id == change.leaveTypeId }?.name ?: stringResource(R.string.leave))
                Reason.SICK -> StateRow(Icon.Sick, 7, stringResource(R.string.sick))
                else -> Unit
            }
            list.forEach { o ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.of(o.type.color, tones.dark))
                        .clickable(role = Role.Button, onClickLabel = stringResource(R.string.edit)) { editing = Editing(jobId, o.index, o.shift) }.padding(16.dp),
                    Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
                ) {
                    val ink = Palette.on(o.type.color, tones.dark)
                    Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                        Text(o.type.name, style = Type.head, color = ink)
                        if (o.works) {
                            Text(span(c, o) + if (o.endsNextDay) "  " + stringResource(R.string.next_day) else "", style = Type.strong, color = ink)
                            val worth = roster.payFor(jobId, date, date, zone).takeIf { list.size == 1 && it.gross > 0 }
                            Text(listOfNotNull(hours(c, o.paidMinutes), worth?.let { stringResource(R.string.about, money(c, it.gross, job.currency)) }).joinToString("  ·  "), style = Type.small, color = ink)
                            o.alarm.wake?.let { m ->
                                val at = o.start.minusMinutes(m.toLong())
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Glyph(Icon.Alarm, 16.dp, ink); Text(clock(c, at.toInstant().toEpochMilli()), style = Type.smallStrong, color = ink) }
                            }
                        }
                    }
                    Glyph(Icon.Pen, 20.dp, ink)
                }
            }
            if (list.isEmpty() && change?.reason !in listOf(Reason.LEAVE, Reason.SICK)) Quiet(stringResource(R.string.nothing_planned_2), style = Type.body)
            if (roster.overlaps(jobs, date, zone)) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Glyph(Icon.Info, 18.dp, tones.bad); Text(stringResource(R.string.two_shifts_lie_over_each_other), style = Type.small, color = tones.bad) }
            if (change != null && roster.patternShifts(jobId, date) != null) ListRow(stringResource(R.string.back_to_pattern), icon = Icon.Undo, sub = stringResource(R.string.changed_from_pattern)) { nav.edit(c.getString(R.string.back_to_pattern)) { it.backToPattern(jobId, date) } }
            val hasWork = list.any { it.works }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                SoftButton(if (list.any { it.works }) stringResource(R.string.extra_shift) else stringResource(R.string.add_shift), icon = Icon.Plus) {
                    val type = roster.types.firstOrNull { it.jobId == jobId && it.kind != Kind.OFF && !it.archived }
                    if (type != null) editing = Editing(jobId, null, Shift(type.id)) else nav.go(Route.TypeEditor(jobId, null))
                }
                if (hasWork) SoftButton(stringResource(R.string.leave), icon = Icon.Leaf) { leave = jobId }
                if (hasWork) SoftButton(stringResource(R.string.sick), icon = Icon.Sick) { nav.edit(c.getString(R.string.marked_as_sick_alarms_are_off)) { it.sick(jobId, date) } }
                SoftButton(stringResource(R.string.swap), icon = Icon.Swap) { swapping = jobId }
                SoftButton(stringResource(R.string.copy_week), icon = Icon.Copy) { copying = jobId }
            }
        }
        Line()
        val text = roster.note(date)
        ListRow(text?.text ?: stringResource(R.string.add_a_note), icon = Icon.Note, sub = text?.remindAt?.let { stringResource(R.string.reminder_at, clock(c, it)) }) { note = true }
        ListRow(if (roster.holiday(date) == null) stringResource(R.string.mark_as_public_holiday) else stringResource(R.string.remove_public_holiday), icon = Icon.Star) {
            if (roster.holiday(date) != null) nav.edit(c.getString(R.string.holiday_removed)) { it.setHoliday(date, null) } else holiday = true
        }
        if (holiday) HolidayDialog(date) { holiday = false }
    }
    swapping?.let { job -> DateDialog(date.plusDays(1), { swapping = null }) { other -> swapping = null; if (other != date) nav.edit(c.getString(R.string.swapped_with, dayShort(c, other))) { it.swap(job, date, other) } } }
    copying?.let { job -> CopyDialog(data, job, date) { copying = null } }
    leave?.let { job -> LeaveDialog(data, job, date) { leave = null } }
    if (note) NoteDialog(data, date) { note = false }
}

@Composable
private fun StateRow(icon: Icon, color: Int, text: String) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.of(color, tones.dark)).padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
) { Glyph(icon, 26.dp, Palette.on(color, tones.dark)); Text(text, style = Type.head, color = Palette.on(color, tones.dark)) }

@Composable
private fun ColumnScope.ShiftEditor(data: AppData, date: LocalDate, start: Editing, onDone: () -> Unit) {
    val c = ctx()
    val nav = LocalNav.current
    val roster = data.roster
    var shift by remember { mutableStateOf(start.shift) }
    val type = roster.type(shift.typeId) ?: return onDone()
    val times = type.at(date)
    val begins = shift.start ?: times.start
    val ends = shift.end ?: times.end
    val pause = shift.breakMinutes ?: times.breakMinutes
    val rule = shift.alarm ?: type.alarm
    val saved = stringResource(R.string.shift_saved)
    BackHandler(onBack = onDone)
    Row(verticalAlignment = Alignment.CenterVertically) {
        RoundButton(Icon.Back, stringResource(R.string.back), onClick = onDone)
        Column(Modifier.weight(1f)) { Text(if (start.index == null) stringResource(R.string.add_shift) else stringResource(R.string.edit_shift), style = Type.title); Quiet(stringResource(R.string.only_changes, dayShort(c, date))) }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        roster.types.filter { it.jobId == start.jobId && (!it.archived || it.id == start.shift.typeId) }.forEach { option ->
            Pick(option.name, option.id == shift.typeId, dot = Palette.of(option.color, tones.dark)) { shift = Shift(option.id) }
        }
    }
    if (type.kind != Kind.OFF) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TimeBox(stringResource(R.string.start), begins, Modifier.weight(1f)) { shift = shift.copy(start = it.takeIf { m -> m != times.start }) }
            TimeBox(stringResource(R.string.end), ends, Modifier.weight(1f)) { shift = shift.copy(end = it.takeIf { m -> m != times.end }) }
        }
        if (ends <= begins) Quiet(stringResource(R.string.ends_next_day), Modifier.padding(start = 4.dp))
        Stepper(stringResource(R.string.unpaid_break), hours(c, pause), onLess = if (pause > 0) ({ shift = shift.copy(breakMinutes = (pause - 5).coerceAtLeast(0)) }) else null, onMore = if (pause < 240) ({ shift = shift.copy(breakMinutes = pause + 5) }) else null)
        AlarmRuleEditor(rule, begins) { shift = shift.copy(alarm = it.takeIf { r -> r != type.alarm }) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (start.index != null) SoftButton(stringResource(R.string.remove), icon = Icon.Bin, color = tones.bad) {
            onDone()
            nav.edit(c.getString(R.string.shift_removed)) { r ->
                val rest = r.planned(start.jobId, date).orEmpty().filterIndexed { i, _ -> i != start.index }
                r.setDay(start.jobId, date, rest)
            }
        }
        BigButton(stringResource(R.string.save), Modifier.weight(1f), Icon.Check) {
            onDone()
            nav.edit(saved) { r ->
                val now = r.planned(start.jobId, date).orEmpty()
                val next = when {
                    start.index != null -> now.mapIndexed { i, s -> if (i == start.index) shift else s }
                    // The first shift on a day off takes the place of "off".
                    else -> now.filter { r.type(it.typeId)?.kind != Kind.OFF } + shift
                }
                r.setDay(start.jobId, date, next)
            }
        }
    }
}

@Composable
private fun CopyDialog(data: AppData, jobId: Long, date: LocalDate, onClose: () -> Unit) {
    val c = ctx()
    val nav = LocalNav.current
    var whole by remember { mutableStateOf(false) }
    val source = if (whole) date.withDayOfMonth(1) else weekOf(date, data.settings.weekStart)
    val length = if (whole) date.lengthOfMonth() else 7
    var target by remember { mutableStateOf<LocalDate?>(null) }
    val to = target?.let { if (whole) it.withDayOfMonth(1) else weekOf(it, data.settings.weekStart) } ?: if (whole) source.plusMonths(1) else source.plusDays(7)
    val covered = data.roster.filledDays(jobId, to, length)
    Ask(stringResource(R.string.copy_to_another_time), null, stringResource(R.string.copy), onClose = onClose, extra = {
        Picks(listOf(false to stringResource(R.string.this_week), true to stringResource(R.string.this_month)), whole) { whole = it; target = null }
        DateBox(if (whole) stringResource(R.string.to_the_month_of) else stringResource(R.string.to_the_week_of), to, Modifier.fillMaxWidth()) { target = it }
        if (covered > 0) Text(pluralStringResource(R.plurals.days_you_filled_in_there_will, covered, covered), style = Type.small, color = tones.bad)
    }) { onClose(); nav.edit(c.getString(R.string.copied)) { it.copyDays(jobId, source, to, length) } }
}

@Composable
private fun NoteDialog(data: AppData, date: LocalDate, onClose: () -> Unit) {
    val c = ctx()
    val nav = LocalNav.current
    val old = data.roster.note(date)
    var text by remember { mutableStateOf(old?.text.orEmpty()) }
    var remind by remember { mutableStateOf(old?.remindAt) }
    Ask(dayShort(c, date), null, stringResource(R.string.save), onClose = onClose, extra = {
        Field(text, stringResource(R.string.note_2), lines = 3) { text = it.take(500) }
        Toggle(stringResource(R.string.remind_me), remind != null) { remind = if (it) 9 * 60 else null }
        remind?.let { m -> TimeBox(stringResource(R.string.at), m, Modifier.fillMaxWidth()) { remind = it } }
    }) {
        onClose()
        nav.edit(if (text.isBlank()) c.getString(R.string.note_removed) else c.getString(R.string.note_saved)) { it.setNote(date, text, remind) }
        if (remind != null && !data.settings.alarmsReady) { nav.calendar.day = null; nav.go(Route.AlarmCheck) }
    }
}

@Composable
private fun HolidayDialog(date: LocalDate, onClose: () -> Unit) {
    val nav = LocalNav.current
    val c = ctx()
    var name by remember { mutableStateOf("") }
    var yearly by remember { mutableStateOf(false) }
    Ask(stringResource(R.string.public_holiday), stringResource(R.string.extra_pay_for_holidays_counts_on), stringResource(R.string.save), onClose = onClose, extra = {
        Field(name, stringResource(R.string.name)) { name = it.take(40) }
        Toggle(stringResource(R.string.every_year_on_this_date), yearly) { yearly = it }
    }) { onClose(); nav.edit(c.getString(R.string.holiday_saved)) { it.setHoliday(date, name.ifBlank { c.getString(R.string.public_holiday) }, yearly) } }
}

@Composable
private fun LeaveDialog(data: AppData, jobId: Long, date: LocalDate, onClose: () -> Unit) {
    val c = ctx()
    val nav = LocalNav.current
    var to by remember { mutableStateOf(date) }
    var type by remember { mutableStateOf(data.roster.leaveTypes.firstOrNull()?.id) }
    Ask(stringResource(R.string.leave), stringResource(R.string.days_off_in_between_dont_use), stringResource(R.string.save), onClose = onClose, extra = {
        if (data.roster.leaveTypes.size > 1) Picks(data.roster.leaveTypes.map { it.id to it.name }, type) { type = it }
        DateBox(stringResource(R.string.last_day), to, Modifier.fillMaxWidth()) { to = if (it.isBefore(date)) date else it }
    }) {
        onClose()
        nav.edit(c.getString(R.string.leave_saved_alarms_are_off_for)) { r ->
            val (base, id) = type?.let { r to it } ?: r.addLeaveType(LeaveType(0, c.getString(R.string.annual_leave), 0))
            base.takeLeave(jobId, id, date, to, phoneZone())
        }
    }
}

fun Roster.addLeaveType(type: LeaveType): Pair<Roster, Long> = copy(leaveTypes = leaveTypes + type.copy(id = nextId), nextId = nextId + 1) to nextId
