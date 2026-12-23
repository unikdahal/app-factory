package com.inkfernstudio.shiftcalendar.ui

import androidx.compose.ui.res.pluralStringResource
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.inkfernstudio.shiftcalendar.Ads
import com.inkfernstudio.shiftcalendar.R
import com.inkfernstudio.shiftcalendar.data.Store
import com.inkfernstudio.shiftcalendar.domain.AppData
import com.inkfernstudio.shiftcalendar.domain.Backup
import com.inkfernstudio.shiftcalendar.domain.FileProblem
import com.inkfernstudio.shiftcalendar.domain.FileRefused
import com.inkfernstudio.shiftcalendar.domain.Job
import com.inkfernstudio.shiftcalendar.domain.LeaveType
import com.inkfernstudio.shiftcalendar.domain.Pattern
import com.inkfernstudio.shiftcalendar.domain.Roster
import com.inkfernstudio.shiftcalendar.domain.Settings
import com.inkfernstudio.shiftcalendar.domain.SharedImport
import com.inkfernstudio.shiftcalendar.domain.Shift
import com.inkfernstudio.shiftcalendar.domain.ThemeChoice
import com.inkfernstudio.shiftcalendar.domain.add
import com.inkfernstudio.shiftcalendar.domain.addJob
import com.inkfernstudio.shiftcalendar.domain.changedDays
import com.inkfernstudio.shiftcalendar.domain.days
import com.inkfernstudio.shiftcalendar.domain.daysOffTogether
import com.inkfernstudio.shiftcalendar.domain.isOff
import com.inkfernstudio.shiftcalendar.domain.leaveBalance
import com.inkfernstudio.shiftcalendar.domain.occurrences
import com.inkfernstudio.shiftcalendar.domain.planned
import com.inkfernstudio.shiftcalendar.domain.readBackup
import com.inkfernstudio.shiftcalendar.domain.readShared
import com.inkfernstudio.shiftcalendar.domain.removeJob
import com.inkfernstudio.shiftcalendar.domain.yearOf
import com.inkfernstudio.shiftcalendar.share.Exports
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth


@Composable
fun MorePage(data: AppData) {
    val c = ctx()
    val nav = LocalNav.current
    val job = data.roster.myJobs.firstOrNull()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.more_2), Modifier.padding(top = 14.dp, bottom = 8.dp).semantics { heading() }, style = Type.title)
        Card {
            if (job != null && data.roster.myJobs.size == 1) {
                ListRow(stringResource(R.string.pattern), sub = data.roster.uses.lastOrNull { it.jobId == job.id }?.let { u -> data.roster.patterns.firstOrNull { it.id == u.patternId }?.name } ?: stringResource(R.string.none), icon = Icon.Swap) { nav.go(Route.Patterns(job.id)) }
                Line()
                ListRow(stringResource(R.string.shift_types), sub = stringResource(R.string.names_colours_times), icon = Icon.Shift) { nav.go(Route.Types(job.id)) }
                Line()
            }
            ListRow(stringResource(R.string.jobs_2), sub = pluralStringResource(R.plurals.jobs, data.roster.myJobs.size, data.roster.myJobs.size), icon = Icon.Job) { nav.go(Route.Jobs) }
            Line()
            ListRow(stringResource(R.string.leave), sub = stringResource(R.string.holidays_taken_and_left), icon = Icon.Leaf) { nav.go(Route.Leave) }
        }
        Card {
            ListRow(stringResource(R.string.compare_rosters), sub = stringResource(R.string.find_days_off_together), icon = Icon.People) { nav.go(Route.Compare) }
            Line()
            ListRow(stringResource(R.string.share_my_roster), sub = stringResource(R.string.picture_pdf_file), icon = Icon.Share) { nav.go(Route.Share(false)) }
            Line()
            ListRow(stringResource(R.string.reports), sub = stringResource(R.string.hours_nights_pay), icon = Icon.Chart) { nav.go(Route.Reports) }
        }
        Card {
            ListRow(stringResource(R.string.backup), sub = data.lastBackup?.let { stringResource(R.string.saved_on, dayYear(c, Instant.ofEpochMilli(it).atZone(phoneZone()).toLocalDate())) } ?: stringResource(R.string.keep_a_copy_for_a_new), icon = Icon.Shield) { nav.go(Route.Backup) }
            Line()
            ListRow(stringResource(R.string.home_screen_widgets), sub = stringResource(R.string.next_shift_week_month), icon = Icon.Grid) { nav.go(Route.Widgets) }
            Line()
            ListRow(stringResource(R.string.settings), icon = Icon.Gear) { nav.go(Route.Settings) }
        }
        Spacer(Modifier.height(16.dp))
    }
}

private fun amount(c: Context, type: LeaveType, value: Int): String =
    if (type.inHours) hours(c, value) else (value / 100.0).let { d -> if (value % 100 == 0) c.resources.getQuantityString(R.plurals.days, value / 100, value / 100) else c.getString(R.string.days_2, d.toString()) }

@Composable
fun LeavePage(data: AppData) {
    val c = ctx()
    val nav = LocalNav.current
    val today = today()
    var edit by remember { mutableStateOf<LeaveType?>(null) }
    val fresh = LeaveType(0, stringResource(R.string.annual_leave), 2500)
    Page(stringResource(R.string.leave), bottom = { BigButton(stringResource(R.string.add_a_kind_of_leave), Modifier.fillMaxWidth(), Icon.Plus) { edit = fresh } }) {
        if (data.roster.leaveTypes.isEmpty()) Empty(Icon.Leaf, stringResource(R.string.no_leave_set_up), stringResource(R.string.add_how_many_days_or_hours))
        data.roster.leaveTypes.forEach { type ->
            val b = data.roster.leaveBalance(type, today)
            Card(onClick = { edit = type }) {
                Row(verticalAlignment = Alignment.CenterVertically) { Text(type.name, Modifier.weight(1f), style = Type.head); Glyph(Icon.Pen, 20.dp, tones.soft) }
                Quiet("${dayYear(c, b.from)} – ${dayYear(c, b.to)}")
                Spacer(Modifier.height(12.dp))
                if (type.yearly > 0) {
                    Text(stringResource(R.string.left, amount(c, type, b.left)), style = Type.title, color = if (b.left < 0) tones.bad else tones.ink)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(tones.well)) {
                        val all = b.total.coerceAtLeast(b.used + b.booked).coerceAtLeast(1).toFloat()
                        if (b.used > 0) Box(Modifier.weight(b.used / all).fillMaxHeight().background(tones.good))
                        if (b.booked > 0) Box(Modifier.weight(b.booked / all).fillMaxHeight().background(Palette.of(Palette.LEAVE, tones.dark)))
                        val rest = all - b.used - b.booked
                        if (rest > 0) Spacer(Modifier.weight(rest / all))
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Text(stringResource(R.string.taken_booked, amount(c, type, b.used), amount(c, type, b.booked)))
                val coming = data.roster.changes.filter { it.leaveTypeId == type.id && !it.date.isBefore(today) }
                if (coming.isNotEmpty()) { Spacer(Modifier.height(8.dp)); Quiet(stringResource(R.string.coming, coming.take(6).joinToString(", ") { dayPlain(c, it.date) })) }
            }
        }
    }
    edit?.let { old ->
        var name by remember { mutableStateOf(old.name) }
        var inHours by remember { mutableStateOf(old.inHours) }
        fun text(v: Int) = (if (old.inHours) v / 60.0 else v / 100.0).toString().removeSuffix(".0")
        var yearly by remember { mutableStateOf(text(old.yearly)) }
        var carry by remember { mutableStateOf(if (old.carryOver == 0) "" else text(old.carryOver)) }
        var start by remember { mutableStateOf(LocalDate.of(today.year, old.yearStartMonth, old.yearStartDay)) }
        fun read(s: String) = if (s.isBlank()) 0 else s.replace(',', '.').toDoubleOrNull()?.takeIf { it in 0.0..5000.0 }?.let { Math.round(it * if (inHours) 60 else 100).toInt() }
        val ok = read(yearly) != null && read(carry) != null && name.isNotBlank()
        Sheet({ edit = null }) {
            Text(if (old.id == 0L) stringResource(R.string.add_a_kind_of_leave) else old.name, style = Type.title)
            Field(name, stringResource(R.string.name)) { name = it.take(30) }
            Picks(listOf(false to stringResource(R.string.in_days), true to stringResource(R.string.in_hours)), inHours) { inHours = it }
            Field(yearly, stringResource(R.string.each_year), number = true, error = if (read(yearly) == null) stringResource(R.string.type_a_number_such_as_25) else null) { yearly = it }
            Field(carry, stringResource(R.string.brought_over_from_last_year), number = true, error = if (read(carry) == null) stringResource(R.string.type_a_number_such_as_25) else null) { carry = it }
            DateBox(stringResource(R.string.the_leave_year_starts_on), start, Modifier.fillMaxWidth()) { start = it }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (old.id != 0L) SoftButton(stringResource(R.string.delete), icon = Icon.Bin, color = tones.bad) { edit = null; nav.edit(c.getString(R.string.deleted, old.name)) { r -> r.copy(leaveTypes = r.leaveTypes.filterNot { it.id == old.id }) } }
                BigButton(stringResource(R.string.save), Modifier.weight(1f), Icon.Check, enabled = ok) {
                    val base = LeaveType(old.id, name.trim(), read(yearly)!!, inHours, start.monthValue, start.dayOfMonth, read(carry)!!)
                    val next = base.copy(carryYear = if (base.carryOver > 0) base.yearOf(today).start.year else null)
                    edit = null
                    nav.edit(c.getString(R.string.leave_saved)) { r -> if (old.id == 0L) r.addLeaveType(next).first else r.copy(leaveTypes = r.leaveTypes.map { if (it.id == old.id) next else it }) }
                }
            }
        }
    }
}

@Composable
fun ComparePage(data: AppData) {
    val c = ctx()
    val nav = LocalNav.current
    val roster = data.roster
    val zone = phoneZone()
    val today = today()
    val people = (roster.myJobs + roster.people).take(6)
    var hidden by remember { mutableStateOf(emptySet<Long>()) }
    val shown = people.filter { it.id !in hidden }
    val free = remember(roster, shown, today) { roster.daysOffTogether(shown.map { it.id }, today, 10).toList() }
    var add by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf<SharedImport?>(null) }
    var problem by remember { mutableStateOf<FileProblem?>(null) }
    var remove by remember { mutableStateOf<Job?>(null) }
    val open = rememberTextOpener { text -> try { found = readShared(text) } catch (e: FileRefused) { problem = e.problem } }
    Page(stringResource(R.string.compare_rosters), actions = { RoundButton(Icon.Plus, stringResource(R.string.add_person), tint = tones.onAct, back = tones.act, enabled = roster.people.size < 3) { add = true } }) {
        if (roster.people.isEmpty()) {
            Empty(Icon.People, stringResource(R.string.whose_roster_should_be_next_to), stringResource(R.string.add_a_partner_or_friend_and), stringResource(R.string.add_person)) { add = true }
            return@Page
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            people.forEach { p -> Pick(p.name, p.id !in hidden, dot = Palette.of(p.color, tones.dark)) { hidden = if (p.id in hidden) hidden - p.id else if (shown.size > 1) hidden + p.id else hidden } }
        }
        Card {
            Text(stringResource(R.string.next_days_off_together), style = Type.head)
            Spacer(Modifier.height(8.dp))
            if (free.isEmpty()) Quiet(stringResource(R.string.no_common_day_off_in_the))
            Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                free.forEach { d ->
                    Column(Modifier.clip(RoundedCornerShape(16.dp)).background(Palette.of(Palette.LEAVE, tones.dark)).clickable { nav.openDay(d) }.padding(14.dp, 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(weekdayLetter(c, d.dayOfWeek), style = Type.tiny, color = Color(0xFF17203A)); Text(dayPlain(c, d), style = Type.strong, color = Color(0xFF17203A))
                    }
                }
            }
        }
        Card(pad = 12.dp) {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), Arrangement.spacedBy(6.dp)) {
                Spacer(Modifier.width(64.dp))
                shown.forEach { Text(it.name, Modifier.weight(1f), style = Type.tiny, color = tones.soft, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center) }
            }
            days(today, today.plusDays(41)).forEach { d ->
                val together = shown.all { roster.isOff(it.id, d) == true }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (together) Palette.of(Palette.LEAVE, tones.dark).copy(alpha = 0.35f) else Color.Transparent).padding(vertical = 2.dp),
                    Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
                ) {
                    Column(Modifier.width(64.dp).padding(start = 6.dp)) { Text(weekdayLetter(c, d.dayOfWeek) + " " + d.dayOfMonth, style = Type.smallStrong, maxLines = 1) }
                    shown.forEach { p ->
                        val o = roster.occurrences(p.id, d, zone).let { l -> l.firstOrNull { it.works } ?: l.firstOrNull() }
                        val off = roster.isOff(p.id, d) == true
                        val words = "${p.name}: ${o?.type?.name ?: if (off) stringResource(R.string.off) else stringResource(R.string.nothing_planned)}"
                        Box(Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(8.dp)).background(if (off) Color.Transparent else o?.let { Palette.of(it.type.color, tones.dark) } ?: tones.well).semantics { contentDescription = words }, Alignment.Center) {
                            if (off) Glyph(Icon.Check, 16.dp, tones.good) else if (o != null) Text(o.type.letter, style = Type.smallStrong, color = Palette.on(o.type.color, tones.dark))
                        }
                    }
                }
            }
        }
        Heading(stringResource(R.string.people))
        Card {
            roster.people.forEachIndexed { i, p ->
                if (i > 0) Line()
                val hasPattern = roster.uses.any { it.jobId == p.id }
                ListRow(p.name, sub = if (hasPattern) stringResource(R.string.pattern_entered_by_hand) else stringResource(R.string.from_a_file), leading = { Box(Modifier.size(28.dp).clip(CircleShape).background(Palette.of(p.color, tones.dark))) }, trailing = {
                    if (hasPattern) RoundButton(Icon.Pen, stringResource(R.string.change_pattern)) { nav.go(Route.Patterns(p.id)) }
                    RoundButton(Icon.Bin, stringResource(R.string.remove_2, p.name), tint = tones.bad) { remove = p }
                })
            }
        }
    }
    if (add) {
        var name by remember { mutableStateOf("") }
        Sheet({ add = false }) {
            Text(stringResource(R.string.add_person), style = Type.title)
            ListRow(stringResource(R.string.open_their_roster_file), sub = stringResource(R.string.they_share_it_from_this_app), icon = Icon.File) { add = false; open() }
            Line()
            Text(stringResource(R.string.or_enter_their_pattern), style = Type.strong)
            Field(name, stringResource(R.string.name)) { name = it.take(30) }
            BigButton(stringResource(R.string.choose_pattern), Modifier.fillMaxWidth(), Icon.Next, enabled = name.isNotBlank()) {
                add = false
                var id = 0L
                Store.edit { r -> r.addJob(name.trim(), 6 + r.people.size * 3, person = true).also { id = it.second }.first }
                nav.go(Route.Patterns(id))
            }
        }
    }
    found?.let { f ->
        val known = roster.people.firstOrNull { it.name == f.name }
        val changed = known?.let { changedDays(roster, it.id, f.roster, 1, today, today.plusDays(365), zone) }
        Ask(
            if (known == null) stringResource(R.string.add, f.name) else stringResource(R.string.update, f.name),
            if (changed == null) pluralStringResource(R.plurals.the_file_holds_days, f.days, f.days) else pluralStringResource(R.plurals.days_are_different_from_what_you, changed, changed),
            if (known == null) stringResource(R.string.add_2) else stringResource(R.string.update_2), onClose = { found = null },
        ) {
            found = null
            nav.edit(c.getString(R.string.is_here, f.name)) { r -> (if (known != null) r.removeJob(known.id) else r).add(f.roster.copy(jobs = f.roster.jobs.map { it.copy(color = known?.color ?: (6 + r.people.size * 3)) })) }
        }
    }
    problem?.let { FileProblemDialog(it) { problem = null } }
    remove?.let { p -> Ask(stringResource(R.string.remove_3, p.name), null, stringResource(R.string.remove), danger = true, onClose = { remove = null }) { remove = null; nav.edit(c.getString(R.string.removed, p.name)) { it.removeJob(p.id) } } }
}

@Composable
fun FileProblemDialog(problem: FileProblem, onClose: () -> Unit) = Ask(
    stringResource(R.string.this_file_cant_be_used),
    when (problem) {
        FileProblem.NOT_OURS -> stringResource(R.string.it_wasnt_made_by_this_app)
        FileProblem.DAMAGED -> stringResource(R.string.it_is_damaged_or_incomplete_try)
        FileProblem.TOO_NEW -> stringResource(R.string.it_comes_from_a_newer_version)
        FileProblem.WRONG_KIND -> stringResource(R.string.backups_open_under_backup_roster_files)
    },
    stringResource(R.string.ok), no = "", onClose = onClose,
) { onClose() }

/** Opens a text file the user picks. */
@Composable
fun rememberTextOpener(onText: (String) -> Unit): () -> Unit {
    val c = ctx()
    val nav = LocalNav.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = try { c.contentResolver.openInputStream(uri)?.use { it.readBytes().take(8_000_000).toByteArray().decodeToString() } } catch (_: java.io.IOException) { null } catch (_: SecurityException) { null }
            if (text == null) nav.say(c.getString(R.string.the_file_couldnt_be_opened)) else onText(text)
        }
    }
    return { launcher.launch(arrayOf("*/*")) }
}

/** Picks a backup, shows what is in it, and asks before anything changes. */
@Composable
fun rememberBackupOpener(): () -> Unit {
    val c = ctx()
    val nav = LocalNav.current
    var found by remember { mutableStateOf<Backup?>(null) }
    var problem by remember { mutableStateOf<FileProblem?>(null) }
    var replace by remember { mutableStateOf(true) }
    val open = rememberTextOpener { text -> try { found = readBackup(text) } catch (e: FileRefused) { problem = e.problem } }
    problem?.let { FileProblemDialog(it) { problem = null } }
    found?.let { b ->
        val r = b.data.roster
        val empty = Store.now.roster.jobs.isEmpty()
        Ask(
            stringResource(R.string.backup_of, dayYear(c, Instant.ofEpochMilli(b.savedAt).atZone(phoneZone()).toLocalDate())),
            stringResource(R.string.jobs_days_you_filled_in_notes, r.jobs.size, r.changes.size, r.notes.size), stringResource(R.string.restore), onClose = { found = null },
            extra = if (empty) null else ({
                Picks(listOf(true to stringResource(R.string.replace_everything), false to stringResource(R.string.add_to_what_is_here)), replace) { replace = it }
                Quiet(stringResource(R.string.what_you_have_now_is_kept))
            }),
        ) {
            found = null
            Store.restore(b, replace || empty)
            nav.home(Tab.CALENDAR)
            nav.say(c.getString(R.string.your_roster_is_back))
            if (r.types.any { it.alarm.any }) nav.go(Route.AlarmCheck)
        }
    }
    return open
}

@Composable
fun BackupPage(data: AppData) {
    val c = ctx()
    val nav = LocalNav.current
    val open = rememberBackupOpener()
    var look by remember { mutableIntStateOf(0) }
    val safety = remember(look) { Store.safetyCopy() }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) {
            val ok = try { c.contentResolver.openOutputStream(uri, "wt")?.use { it.write(Store.backupText().toByteArray()) } != null } catch (_: java.io.IOException) { false } catch (_: SecurityException) { false }
            if (ok) { Store.backedUp(); nav.say(c.getString(R.string.backup_saved)) } else nav.say(c.getString(R.string.the_backup_couldnt_be_saved_there))
        }
    }
    Page(stringResource(R.string.backup)) {
        Card {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) { Glyph(Icon.Shield, 30.dp, tones.good); Text(stringResource(R.string.automatic), style = Type.head) }
            Text(stringResource(R.string.if_backup_is_on_in_your), Modifier.padding(top = 8.dp))
            Spacer(Modifier.height(10.dp))
            SoftButton(stringResource(R.string.check_the_phones_backup), Modifier.fillMaxWidth(), Icon.Gear) {
                try { c.startActivity(Intent("android.settings.BACKUP_AND_RESET_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                catch (_: android.content.ActivityNotFoundException) { runCatching { c.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                catch (_: SecurityException) { runCatching { c.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
            }
        }
        Card {
            Text(stringResource(R.string.a_file_of_your_own), style = Type.head)
            Text(data.lastBackup?.let { stringResource(R.string.last_saved_on, dayYear(c, Instant.ofEpochMilli(it).atZone(phoneZone()).toLocalDate())) } ?: stringResource(R.string.not_saved_yet), Modifier.padding(vertical = 8.dp))
            BigButton(stringResource(R.string.save_a_backup_file), Modifier.fillMaxWidth(), Icon.File) { save.launch("shift-calendar-${LocalDate.now()}.shiftbackup") }
            Toggle(stringResource(R.string.remind_me_every_month), data.settings.backupReminder) { v -> Store.settings { it.copy(backupReminder = v) } }
        }
        Card {
            ListRow(stringResource(R.string.restore_from_a_file), sub = stringResource(R.string.you_see_what_is_in_it), icon = Icon.Undo) { open() }
            if (safety != null) { Line(); ListRow(stringResource(R.string.undo_the_last_restore), sub = stringResource(R.string.goes_back_to_what_you_had), icon = Icon.Back) { Store.undoRestore(); look++; nav.say(c.getString(R.string.back_to_what_you_had_before)) } }
        }
    }
}

private enum class Format { PICTURE, PDF, CSV, ICS, FILE }

@Composable
fun SharePage(data: AppData) {
    val c = ctx()
    val roster = data.roster
    var month by remember { mutableStateOf(YearMonth.now()) }
    var jobId by remember { mutableStateOf<Long?>(null) }
    var format by remember { mutableStateOf(Format.PICTURE) }
    var pay by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf(false) }
    var year by remember { mutableStateOf(true) }
    var name by remember { mutableStateOf("") }
    val jobs = jobId?.let(::listOf) ?: roster.myJobs.map { it.id }
    val preview = remember(roster, month, jobs, notes, data.settings.weekStart) { Exports.monthPicture(c, roster, jobs, month, notes, data.settings.weekStart) }
    val from = month.atDay(1)
    val to = if (year && format != Format.PICTURE && format != Format.PDF) from.plusYears(1).minusDays(1) else month.atEndOfMonth()
    Page(stringResource(R.string.share_my_roster), bottom = {
        BigButton(stringResource(R.string.share), Modifier.fillMaxWidth(), Icon.Share, enabled = roster.myJobs.isNotEmpty() && (format != Format.FILE || name.isNotBlank())) {
            when (format) {
                Format.PICTURE -> Exports.sharePicture(c, preview, month)
                Format.PDF -> Exports.monthPdf(c, preview, month)
                Format.CSV -> Exports.csv(c, roster, jobs, from, to, pay)
                Format.ICS -> Exports.ics(c, roster, jobs, from, to)
                Format.FILE -> Exports.rosterFile(c, roster, jobs.first(), name.trim(), from, to)
            }
        }
    }) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            RoundButton(Icon.Back, stringResource(R.string.month_before)) { month = month.minusMonths(1) }
            Text(monthYear(c, month.atDay(1)), style = Type.head)
            RoundButton(Icon.Next, stringResource(R.string.month_after)) { month = month.plusMonths(1) }
        }
        if (roster.myJobs.size > 1) Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            Pick(stringResource(R.string.all_jobs), jobId == null) { jobId = null }
            roster.myJobs.forEach { j -> Pick(j.name, jobId == j.id, dot = Palette.of(j.color, tones.dark)) { jobId = j.id } }
        }
        Picks(listOf(Format.PICTURE to stringResource(R.string.picture), Format.PDF to stringResource(R.string.pdf), Format.FILE to stringResource(R.string.roster_file), Format.ICS to stringResource(R.string.calendar_file), Format.CSV to stringResource(R.string.table_csv)), format) { format = it }
        when (format) {
            Format.PICTURE, Format.PDF -> {
                Toggle(stringResource(R.string.show_my_notes), notes) { notes = it }
                Image(preview.asImageBitmap(), stringResource(R.string.preview_of_the_shared_month), Modifier.fillMaxWidth().aspectRatio(preview.width / preview.height.toFloat()).clip(RoundedCornerShape(20.dp)), contentScale = ContentScale.Fit)
            }
            else -> Card {
                Text(when (format) {
                    Format.FILE -> stringResource(R.string.for_someone_who_also_has_this)
                    Format.ICS -> stringResource(R.string.for_google_calendar_outlook_and_others)
                    else -> stringResource(R.string.for_a_spreadsheet_one_line_for)
                })
                if (format == Format.FILE) { Spacer(Modifier.height(10.dp)); Field(name, stringResource(R.string.your_name_as_they_will_see)) { name = it.take(30) } }
                if (format == Format.CSV) Toggle(stringResource(R.string.include_pay), pay) { pay = it }
                Toggle(stringResource(R.string.a_whole_year_from_this_month), year) { year = it }
            }
        }
    }
}

@Composable
fun SettingsPage(data: AppData) {
    val c = ctx()
    val nav = LocalNav.current
    val activity = LocalActivity.current
    val s = data.settings
    var wipe by remember { mutableStateOf(false) }
    var license by remember { mutableStateOf(false) }
    Page(stringResource(R.string.settings)) {
        Card {
            Text(stringResource(R.string.look), style = Type.head)
            Picks(listOf(ThemeChoice.SYSTEM to stringResource(R.string.like_the_phone), ThemeChoice.LIGHT to stringResource(R.string.light), ThemeChoice.DARK to stringResource(R.string.dark), ThemeChoice.BLACK to stringResource(R.string.black)), s.theme) { v -> Store.settings { it.copy(theme = v) } }
        }
        Card {
            Text(stringResource(R.string.week_starts_on), style = Type.head)
            Picks(listOf(1, 7, 6).map { it to java.time.DayOfWeek.of(it).getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, localeOf(c)) }, s.weekStart) { v -> Store.settings { it.copy(weekStart = v) } }
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.clock), style = Type.head)
            Picks(listOf(null to stringResource(R.string.like_the_phone), true to "22:00", false to "10:00 PM"), s.clock24) { v -> Store.settings { it.copy(clock24 = v) } }
        }
        Card {
            Toggle(stringResource(R.string.light_tick_when_painting), s.haptics) { v -> Store.settings { it.copy(haptics = v) } }
            Line()
            ListRow(stringResource(R.string.alarm_sound), icon = Icon.Bell) { nav.go(Route.Sounds) }
        }
        Card {
            val privacy = stringResource(R.string.privacy_url)
            ListRow(stringResource(R.string.privacy_policy), icon = Icon.Shield) { try { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(privacy)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: android.content.ActivityNotFoundException) { nav.say(privacy) } }
            if (activity != null && Ads.needsPrivacyChoices(c)) { Line(); ListRow(stringResource(R.string.privacy_choices_for_ads), icon = Icon.Gear) { Ads.showPrivacyChoices(activity) } }
            Line()
            ListRow(stringResource(R.string.font_licence), sub = "Atkinson Hyperlegible Next", icon = Icon.Info) { license = true }
        }
        SoftButton(stringResource(R.string.delete_all_data), Modifier.fillMaxWidth(), Icon.Bin, color = tones.bad) { wipe = true }
        Quiet(stringResource(R.string.version, remember { c.packageManager.getPackageInfo(c.packageName, 0).versionName.orEmpty() }), Modifier.fillMaxWidth().padding(8.dp))
    }
    if (license) Sheet({ license = false }) { Text(remember { c.assets.open("font-license.txt").use { it.readBytes().decodeToString() } }, style = Type.small) }
    if (wipe) {
        var word by remember { mutableStateOf("") }
        val key = stringResource(R.string.delete_2)
        Ask(stringResource(R.string.delete_all_data_2), stringResource(R.string.every_shift_note_job_and_setting, key), stringResource(R.string.delete), danger = true, onClose = { wipe = false }, extra = { Field(word, key) { word = it } }) {
            if (word.trim().equals(key, ignoreCase = true)) { wipe = false; Store.deleteAll(); nav.home(Tab.CALENDAR) }
        }
    }
}
