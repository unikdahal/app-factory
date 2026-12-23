package com.inkfernstudio.shiftcalendar.ui

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.inkfernstudio.shiftcalendar.R
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.inkfernstudio.shiftcalendar.data.Store
import com.inkfernstudio.shiftcalendar.domain.AlarmRule
import com.inkfernstudio.shiftcalendar.domain.AppData
import com.inkfernstudio.shiftcalendar.domain.Day
import com.inkfernstudio.shiftcalendar.domain.History
import com.inkfernstudio.shiftcalendar.domain.Job
import com.inkfernstudio.shiftcalendar.domain.Kind
import com.inkfernstudio.shiftcalendar.domain.Pattern
import com.inkfernstudio.shiftcalendar.domain.Preset
import com.inkfernstudio.shiftcalendar.domain.Roster
import com.inkfernstudio.shiftcalendar.domain.Shift
import com.inkfernstudio.shiftcalendar.domain.ShiftType
import com.inkfernstudio.shiftcalendar.domain.Slot
import com.inkfernstudio.shiftcalendar.domain.TypeVersion
import com.inkfernstudio.shiftcalendar.domain.addJob
import com.inkfernstudio.shiftcalendar.domain.addType
import com.inkfernstudio.shiftcalendar.domain.days
import com.inkfernstudio.shiftcalendar.domain.moveType
import com.inkfernstudio.shiftcalendar.domain.removeJob
import com.inkfernstudio.shiftcalendar.domain.removeType
import com.inkfernstudio.shiftcalendar.domain.typeIsUsed
import com.inkfernstudio.shiftcalendar.domain.updateJob
import com.inkfernstudio.shiftcalendar.domain.updateType
import com.inkfernstudio.shiftcalendar.domain.usePattern
import com.inkfernstudio.shiftcalendar.domain.withTimes
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Currency


/** The name a ready-made shift type starts with. The user can change it. */
fun slotName(c: Context, slot: Slot): String = when (slot) {
    Slot.WORK -> c.getString(R.string.work)
    Slot.MORNING -> c.getString(R.string.morning)
    Slot.AFTERNOON -> c.getString(R.string.afternoon)
    Slot.NIGHT, Slot.NIGHT12 -> c.getString(R.string.night)
    Slot.DAY12 -> c.getString(R.string.day_2)
    Slot.FULL -> c.getString(R.string.n24_hours)
    Slot.OFF -> c.getString(R.string.off)
}

fun presetName(c: Context, preset: Preset): String = when (preset) {
    Preset.FIVE_TWO -> c.getString(R.string.n5_on_2_off)
    Preset.FOUR_FOUR -> c.getString(R.string.n4_on_4_off)
    Preset.FOUR_FOUR_DAY_NIGHT -> c.getString(R.string.n4_on_4_off_days_and)
    Preset.TWO_TWO_TWO_TWO -> c.getString(R.string.n2_mornings_2_afternoons_2_nights)
    Preset.TWO_TWO_THREE -> c.getString(R.string.n223)
    Preset.TWO_TWO_THREE_DAY_NIGHT -> c.getString(R.string.n223_days_and_nights)
    Preset.DUPONT -> c.getString(R.string.dupont)
    Preset.ONE_TWO -> c.getString(R.string.n24_on_48_off)
    Preset.TWO_FOUR -> c.getString(R.string.n48_on_96_off)
}

/** Finds the type of a slot in this job, or adds it. */
fun Roster.withSlot(c: Context, jobId: Long, slot: Slot, start: Int = slot.start, end: Int = slot.end): Pair<Roster, Long> {
    types.firstOrNull { it.jobId == jobId && !it.archived && it.kind == slot.kind && (slot.kind == Kind.OFF || it.versions.last().let { v -> v.start == start && v.end == end }) }
        ?.let { return this to it.id }
    return addType(ShiftType(0, jobId, slot.letter, slotName(c, slot), slot.color, slot.kind, versions = listOf(TypeVersion(start = start, end = end))))
}

fun Roster.withStarters(c: Context, jobId: Long): Roster =
    listOf(Slot.MORNING, Slot.AFTERNOON, Slot.NIGHT, Slot.OFF).fold(this) { r, s -> r.withSlot(c, jobId, s).first }

/** Writes a ready-made pattern so that [today] is the day at [index]. */
fun Roster.withPreset(c: Context, jobId: Long, preset: Preset, times: Map<Slot, Pair<Int, Int>>, from: LocalDate, today: LocalDate, index: Int): Roster {
    var r = this
    val ids = preset.slots.associateWith { slot ->
        val (start, end) = times[slot] ?: (slot.start to slot.end)
        val (next, id) = r.withSlot(c, jobId, slot, start, end)
        r = next
        id
    }
    val at = Math.floorMod(index - ChronoUnit.DAYS.between(from, today), preset.sequence.size.toLong()).toInt()
    return r.usePattern(jobId, presetName(c, preset), preset.sequence.map { ids.getValue(it) }, from, at)
}

fun localCurrency(c: Context): String = runCatching { Currency.getInstance(localeOf(c)).currencyCode }.getOrDefault("USD")

private fun Roster.firstJob(c: Context): Pair<Roster, Long> = myJobs.firstOrNull()?.let { this to it.id } ?: addJob(c.getString(R.string.my_job), 1, localCurrency(c))

@Composable
fun Welcome(data: AppData) {
    val c = ctx()
    var pattern by remember { mutableStateOf(false) }
    fun done(change: (Roster) -> Roster) {
        Store.edit(change)
        Store.settings { it.copy(setUp = true) }
    }
    if (pattern) {
        BackHandler { pattern = false }
        PatternSetup(stringResource(R.string.your_pattern), null, true, { pattern = false }) { preset, times, from, today, index ->
            done { r -> val (a, job) = r.firstJob(c); a.withPreset(c, job, preset, times, from, today, index) }
        }
        return
    }
    val open = rememberBackupOpener()
    val now = rememberNow()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).bottomSafe().padding(16.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) {
        Horizon(Modifier.widthIn(max = 640.dp).fillMaxWidth().height(230.dp).clip(RoundedCornerShape(28.dp)), now.minuteOfDay())
        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.how_do_you_work), Modifier.padding(top = 8.dp).semantics { heading() }, style = Type.title)
            WelcomeChoice(Icon.Calendar, stringResource(R.string.the_same_pattern_repeats), stringResource(R.string.such_as_4_on_4_off)) { pattern = true }
            WelcomeChoice(Icon.Brush, stringResource(R.string.different_every_time), stringResource(R.string.fill_in_your_roster_by_tapping)) {
                done { r -> val (a, job) = r.firstJob(c); a.withStarters(c, job) }
            }
            WelcomeChoice(Icon.Shield, stringResource(R.string.i_have_a_backup), stringResource(R.string.bring_back_a_file_you_saved)) { open() }
        }
        Quiet(stringResource(R.string.no_account_your_roster_stays_on), Modifier.padding(8.dp))
    }
}

@Composable
private fun WelcomeChoice(icon: Icon, title: String, text: String, onClick: () -> Unit) = Card(onClick = onClick) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(tones.act), Alignment.Center) { Glyph(icon, 27.dp, tones.onAct) }
        Column(Modifier.weight(1f)) { Text(title, style = Type.head); Quiet(text, style = Type.body) }
        Glyph(Icon.Next, 20.dp, tones.soft)
    }
}

/** A whole day as one picture: the sky from midnight to midnight, with three shifts lying on it. */
@Composable
fun Horizon(modifier: Modifier, minute: Int) {
    val words = stringResource(R.string.a_day_from_midnight_to_midnight)
    Box(modifier.semantics { contentDescription = words }) {
        Canvas(Modifier.fillMaxSize()) {
            val slices = 288
            val w = size.width / slices
            repeat(slices) { i ->
                val (a, b) = Sky.at(i * 5)
                drawRect(Brush.verticalGradient(listOf(a, b)), Offset(i * w, 0f), Size(w + 0.6f, size.height))
            }
            val base = size.height * 0.62f
            repeat(26) { i ->
                val x = (i * 0.137f) % 1f
                if (x < 0.2f || x > 0.86f) drawCircle(Color.White.copy(alpha = 0.6f), 1.4.dp.toPx() * (0.6f + i % 3 * 0.3f), Offset(size.width * x, base * ((i * 0.313f) % 1f)))
            }
            val sun = Offset(size.width * 0.5f, size.height * 0.27f)
            drawCircle(Brush.radialGradient(listOf(Color(0x99FFF6DF), Color(0x00FFF6DF)), sun, 80.dp.toPx()), 80.dp.toPx(), sun)
            drawCircle(Color(0xFFFFF6DF), 24.dp.toPx(), sun)
            drawCircle(Color(0xFFE6E9FF), 13.dp.toPx(), Offset(size.width * 0.93f, size.height * 0.2f))
            val hill = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, base + 26.dp.toPx())
                cubicTo(size.width * 0.25f, base - 14.dp.toPx(), size.width * 0.4f, base + 34.dp.toPx(), size.width * 0.62f, base + 8.dp.toPx())
                cubicTo(size.width * 0.8f, base - 14.dp.toPx(), size.width * 0.9f, base + 20.dp.toPx(), size.width, base + 6.dp.toPx())
                lineTo(size.width, size.height); lineTo(0f, size.height); close()
            }
            drawPath(hill, Color(0xE610163A))
            drawRect(Color.White, Offset(size.width * minute / 1440f, 0f), Size(2.dp.toPx(), size.height * 0.98f), alpha = 0.55f)
        }
        Row(Modifier.fillMaxWidth().align(Alignment.BottomStart).padding(bottom = 26.dp).height(46.dp)) {
            // 22 to 6, 6 to 14, 14 to 22 and 22 to 24, drawn to scale.
            listOf(Triple(6f, 3, "N"), Triple(8f, 0, "M"), Triple(8f, 2, "A"), Triple(2f, 3, "")).forEach { (h, color, letter) ->
                Box(Modifier.weight(h).fillMaxHeight().padding(horizontal = 2.dp).clip(RoundedCornerShape(12.dp)).background(if (color == 3) Color(0xFF8C97F2) else Palette.of(color, false)), Alignment.Center) {
                    Text(letter, style = Type.head, color = Color(0xFF17203A))
                }
            }
        }
    }
}

@Composable
fun PatternsPage(data: AppData, jobId: Long) {
    val nav = LocalNav.current
    val c = ctx()
    var own by remember { mutableStateOf(false) }
    if (own) {
        BackHandler { own = false }
        OwnPattern(data, jobId, { own = false }) { nav.back() }
        return
    }
    val saved = stringResource(R.string.pattern_saved)
    PatternSetup(stringResource(R.string.pattern), { own = true }, data.roster.uses.none { it.jobId == jobId }, { nav.back() }) { preset, times, from, today, index ->
        nav.back()
        nav.edit(saved) { it.withPreset(c, jobId, preset, times, from, today, index) }
    }
}

/** Pick a pattern, check its times, tap what today is. */
@Composable
private fun PatternSetup(
    title: String, onOwn: (() -> Unit)?, first: Boolean, onBack: () -> Unit,
    onSave: (Preset, Map<Slot, Pair<Int, Int>>, LocalDate, LocalDate, Int) -> Unit,
) {
    val c = ctx()
    var chosen by remember { mutableStateOf<Preset?>(null) }
    val today = LocalDate.now()
    Column(Modifier.fillMaxSize().background(tones.back)) {
        val preset = chosen
        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundButton(Icon.Back, stringResource(R.string.back)) { if (preset != null) chosen = null else onBack() }
            Text(if (preset == null) title else presetName(c, preset), Modifier.weight(1f).semantics { heading() }, style = Type.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (preset != null) BackHandler { chosen = null }
        if (preset == null) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).bottomSafe().padding(16.dp, 4.dp, 16.dp, 24.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
                Preset.entries.forEach { p ->
                    Card(Modifier.widthIn(max = 640.dp), onClick = { chosen = p }) {
                        Text(presetName(c, p), style = Type.strong)
                        Spacer(Modifier.height(8.dp))
                        val two = List(14) { p.sequence[it % p.sequence.size] }
                        Strip(two.map { it.letter to it.color })
                    }
                }
                if (onOwn != null) SoftButton(stringResource(R.string.make_my_own), Modifier.widthIn(max = 640.dp).fillMaxWidth(), Icon.Plus, onClick = onOwn)
                else Quiet(stringResource(R.string.is_yours_not_here_pick_a), Modifier.padding(8.dp))
            }
            return@Column
        }
        var times by hold(preset) { preset.slots.filter { it.kind != Kind.OFF }.associateWith { it.start to it.end } }
        var index by hold(preset) { 0 }
        var from by hold(preset) { if (first) today.withDayOfMonth(1) else today }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp, 4.dp, 16.dp, 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            Column(Modifier.widthIn(max = 640.dp), Arrangement.spacedBy(12.dp)) {
                Card {
                    Text(stringResource(R.string.tap_the_day_that_is_today), style = Type.head)
                    Quiet(dayLong(c, today))
                    Spacer(Modifier.height(10.dp))
                    Strip(preset.sequence.map { it.letter to it.color }, marked = index) { index = it }
                }
                Card {
                    Text(stringResource(R.string.check_the_times), style = Type.head)
                    preset.slots.filter { it.kind != Kind.OFF }.forEach { slot ->
                        val (start, end) = times.getValue(slot)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Badge(slot.letter, slot.color, size = 48.dp)
                            TimeBox(stringResource(R.string.start), start, Modifier.weight(1f)) { times = times + (slot to (it to end)) }
                            TimeBox(stringResource(R.string.end), end, Modifier.weight(1f)) { times = times + (slot to (start to it)) }
                        }
                    }
                }
                if (!first) DateBox(stringResource(R.string.starts_on), from, Modifier.fillMaxWidth()) { from = it }
            }
        }
        Box(Modifier.fillMaxWidth().background(tones.card).bottomSafe().padding(16.dp, 10.dp), Alignment.Center) {
            BigButton(stringResource(R.string.save_pattern), Modifier.widthIn(max = 608.dp).fillMaxWidth(), Icon.Check) { onSave(preset, times, from, today, index) }
        }
    }
}

/** A strip the user builds from their own shift types. */
@Composable
private fun OwnPattern(data: AppData, jobId: Long, onBack: () -> Unit, onSaved: () -> Unit) {
    val nav = LocalNav.current
    val c = ctx()
    val current = data.roster.uses.lastOrNull { it.jobId == jobId }?.let { u -> data.roster.patterns.firstOrNull { it.id == u.patternId } }
    var days by remember { mutableStateOf(current?.days.orEmpty().filter { data.roster.type(it)?.archived == false }) }
    var name by remember { mutableStateOf(current?.name ?: c.getString(R.string.my_pattern)) }
    var index by remember { mutableIntStateOf(0) }
    var from by remember { mutableStateOf(LocalDate.now()) }
    val types = data.roster.types.filter { it.jobId == jobId && !it.archived }
    val today = LocalDate.now()
    val saved = stringResource(R.string.pattern_saved)
    Column(Modifier.fillMaxSize().background(tones.back)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundButton(Icon.Back, stringResource(R.string.back), onClick = onBack)
            Text(stringResource(R.string.your_own_pattern), Modifier.weight(1f), style = Type.title)
            RoundButton(Icon.Undo, stringResource(R.string.remove_the_last_day), enabled = days.isNotEmpty()) { days = days.dropLast(1); index = index.coerceIn(0, (days.size - 1).coerceAtLeast(0)) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp, 4.dp), Arrangement.spacedBy(12.dp)) {
            Card {
                Text(stringResource(R.string.add_one_day_at_a_time), style = Type.head)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                    types.forEach { type ->
                        val label = stringResource(R.string.add_3, type.name)
                        Box(Modifier.clip(RoundedCornerShape(14.dp)).clickable(enabled = days.size < 84, role = Role.Button) { days = days + type.id }.semantics { contentDescription = label }) {
                            Badge(type.letter, type.color, size = 54.dp)
                        }
                    }
                }
            }
            if (days.isEmpty()) Quiet(stringResource(R.string.the_pattern_can_be_up_to), Modifier.padding(8.dp), Type.body)
            else Card {
                Text(context(days.size), style = Type.head)
                Quiet(stringResource(R.string.tap_the_day_that_is, dayPlain(c, if (from.isAfter(today)) from else today)))
                Spacer(Modifier.height(10.dp))
                Strip(days.map { id -> data.roster.type(id).let { (it?.letter ?: "?") to (it?.color ?: 5) } }, marked = index) { index = it }
            }
            Field(name, stringResource(R.string.name)) { name = it.take(40) }
            DateBox(stringResource(R.string.starts_on), from, Modifier.fillMaxWidth()) { from = it }
        }
        Box(Modifier.fillMaxWidth().background(tones.card).bottomSafe().padding(16.dp, 10.dp)) {
            BigButton(stringResource(R.string.save_pattern), Modifier.fillMaxWidth(), Icon.Check, enabled = days.isNotEmpty()) {
                val mark = if (from.isAfter(today)) from else today
                val at = Math.floorMod(index - ChronoUnit.DAYS.between(from, mark), days.size.toLong()).toInt()
                onSaved()
                nav.edit(saved) { it.usePattern(jobId, name.ifBlank { c.getString(R.string.my_pattern) }, days, from, at) }
            }
        }
    }
}

@Composable
private fun context(count: Int) = pluralStringResource(R.plurals.days, count, count)

@Composable
fun TypesPage(data: AppData, jobId: Long) {
    val nav = LocalNav.current
    val c = ctx()
    val types = data.roster.types.filter { it.jobId == jobId && !it.archived }
    Page(stringResource(R.string.shift_types), bottom = { BigButton(stringResource(R.string.new_shift_type), Modifier.fillMaxWidth(), Icon.Plus) { nav.go(Route.TypeEditor(jobId, null)) } }) {
        if (types.isEmpty()) Empty(Icon.Shift, stringResource(R.string.no_shift_types_yet), stringResource(R.string.a_shift_type_has_a_name))
        types.forEachIndexed { i, type ->
            Card(pad = 10.dp, onClick = { nav.go(Route.TypeEditor(jobId, type.id)) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Badge(type.letter, type.color, size = 48.dp)
                    Column(Modifier.weight(1f)) {
                        Text(type.name, style = Type.strong)
                        val v = type.at(LocalDate.now())
                        Quiet(
                            if (type.kind == Kind.OFF) stringResource(R.string.day_off)
                            else listOfNotNull(span(c, v.start, v.end), type.alarm.wake?.let { m -> stringResource(R.string.alarm, clock(c, v.start - m)) }).joinToString("  ·  "),
                        )
                    }
                    RoundButton(Icon.Up, stringResource(R.string.move_up, type.name), enabled = i > 0) { Store.edit { it.moveType(type.id, -1) } }
                    RoundButton(Icon.Down, stringResource(R.string.move_down, type.name), enabled = i < types.lastIndex) { Store.edit { it.moveType(type.id, 1) } }
                }
            }
        }
    }
}

@Composable
fun TypeEditorPage(data: AppData, jobId: Long, typeId: Long?) {
    val nav = LocalNav.current
    val c = ctx()
    val old = typeId?.let { data.roster.type(it) }
    val job = data.roster.job(jobId)
    val today = LocalDate.now()
    val was = old?.at(today) ?: TypeVersion(start = 8 * 60, end = 16 * 60)
    var name by remember { mutableStateOf(old?.name.orEmpty()) }
    var letter by remember { mutableStateOf(old?.letter.orEmpty()) }
    var color by remember { mutableIntStateOf(old?.color ?: ((data.roster.types.maxOfOrNull { it.color } ?: 7) + 1).let { if (it in 6 until Palette.size) it else 8 }) }
    var kind by remember { mutableStateOf(old?.kind ?: Kind.WORK) }
    var times by remember { mutableStateOf(was.copy(from = null)) }
    var rate by remember { mutableStateOf(was.rate?.let { moneyPlain(it, job?.currency ?: "USD") }.orEmpty()) }
    var alarm by remember { mutableStateOf(old?.alarm ?: AlarmRule()) }
    var ask by remember { mutableStateOf(false) }
    var remove by remember { mutableStateOf(false) }
    val code = job?.currency ?: "USD"
    val rateBad = rate.isNotBlank() && parseMoney(rate, code) == null
    val saved = stringResource(R.string.shift_type_saved)
    fun save(from: LocalDate?) {
        val finalTimes = times.copy(rate = if (rate.isBlank()) null else parseMoney(rate, code))
        val label = name.trim().ifBlank { c.getString(R.string.shift) }
        val sign = letter.trim().ifBlank { label.take(1).uppercase() }
        nav.back()
        nav.edit(saved) { r ->
            if (old == null) r.addType(ShiftType(0, jobId, sign, label, color, kind, versions = listOf(finalTimes), alarm = alarm)).first
            else {
                val base = old.copy(name = label, letter = sign, color = color, kind = kind, alarm = alarm)
                r.updateType(if (finalTimes == was.copy(from = null)) base else base.withTimes(finalTimes, from))
            }
        }
        if (alarm.any && !data.settings.alarmsReady) nav.go(Route.AlarmCheck)
    }
    fun trySave() {
        val changed = old != null && data.roster.typeIsUsed(old.id) && times.copy(rate = parseMoney(rate, code)) != was.copy(from = null)
        if (changed) ask = true else save(null)
    }
    Page(
        if (old == null) stringResource(R.string.new_shift_type) else stringResource(R.string.shift_type),
        actions = { if (old != null) RoundButton(Icon.Bin, stringResource(R.string.delete), tint = tones.bad) { remove = true } },
        bottom = { BigButton(stringResource(R.string.save), Modifier.fillMaxWidth(), Icon.Check, enabled = !rateBad) { trySave() } },
    ) {
        Card {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Badge(letter.ifBlank { name.take(1).uppercase() }, color, size = 56.dp)
                Field(name, stringResource(R.string.name), Modifier.weight(1f)) { name = it.take(30) }
            }
            Spacer(Modifier.height(8.dp))
            Field(letter, stringResource(R.string.short_sign_1_to_3_letters)) { letter = it.take(3) }
            Spacer(Modifier.height(12.dp))
            ColorPicks(color) { color = it }
        }
        Card {
            Picks(listOf(Kind.WORK to stringResource(R.string.work), Kind.ON_CALL to stringResource(R.string.on_call), Kind.TRAINING to stringResource(R.string.training), Kind.OFF to stringResource(R.string.day_off)), kind) { kind = it }
            if (kind != Kind.OFF) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TimeBox(stringResource(R.string.start), times.start, Modifier.weight(1f)) { times = times.copy(start = it) }
                    TimeBox(stringResource(R.string.end), times.end, Modifier.weight(1f)) { times = times.copy(end = it) }
                }
                if (times.end <= times.start) Quiet(if (times.end == times.start) stringResource(R.string.n24_hours_ends_next_day) else stringResource(R.string.ends_next_day), Modifier.padding(top = 6.dp, start = 4.dp))
                Stepper(stringResource(R.string.unpaid_break), hours(c, times.breakMinutes), onLess = if (times.breakMinutes > 0) ({ times = times.copy(breakMinutes = (times.breakMinutes - 5).coerceAtLeast(0)) }) else null, onMore = if (times.breakMinutes < 240) ({ times = times.copy(breakMinutes = times.breakMinutes + 5) }) else null)
                if (times.breakMinutes > 0) {
                    Toggle(stringResource(R.string.the_break_has_a_set_time), times.breakStart != null, sub = stringResource(R.string.otherwise_it_counts_as_the_middle)) { on ->
                        times = times.copy(breakStart = if (on) (times.start + (Math.floorMod(times.end - times.start - 1, 1440) + 1) / 2) % 1440 else null)
                    }
                    times.breakStart?.let { b -> TimeBox(stringResource(R.string.break_starts), b, Modifier.fillMaxWidth()) { times = times.copy(breakStart = it) } }
                }
            }
        }
        if (kind != Kind.OFF) {
            Heading(stringResource(R.string.alarms))
            Card { AlarmRuleEditor(alarm, times.start) { alarm = it } }
            Heading(stringResource(R.string.pay))
            Card { Field(rate, stringResource(R.string.own_hourly_rate_optional), number = true, suffix = code, error = if (rateBad) stringResource(R.string.type_an_amount_such_as_2150) else null) { rate = it } }
        }
    }
    if (ask) Ask(
        stringResource(R.string.from_when), stringResource(R.string.the_times_or_the_rate_changed), stringResource(R.string.from_today), stringResource(R.string.all_days),
        onClose = { ask = false; save(null) },
    ) { ask = false; save(today) }
    if (remove && old != null) Ask(
        stringResource(R.string.delete_3, old.name), if (data.roster.typeIsUsed(old.id)) stringResource(R.string.it_leaves_the_list_days_that) else null, stringResource(R.string.delete), danger = true, onClose = { remove = false },
    ) {
        remove = false
        nav.back()
        nav.edit(c.getString(R.string.deleted, old.name)) { it.removeType(old.id) }
    }
}

/** Wake-up, second alarm and leave-home reminder as minutes before the start. */
@Composable
fun AlarmRuleEditor(rule: AlarmRule, start: Int, onChange: (AlarmRule) -> Unit) {
    val c = ctx()
    @Composable
    fun part(title: String, sub: String, value: Int?, fresh: Int, set: (Int?) -> Unit) {
        Toggle(title, value != null, sub = if (value != null) stringResource(R.string.before, clock(c, start - value), hours(c, value)) else sub) { set(if (it) fresh else null) }
        if (value != null) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            RoundButton(Icon.Minus, stringResource(R.string.less_time, title), back = tones.well, enabled = value > 5) { set(value - 5) }
            listOf(30, 45, 60, 75, 90, 120).forEach { m -> Pick(hours(c, m), m == value) { set(m) } }
            RoundButton(Icon.Plus, stringResource(R.string.more_time, title), back = tones.well, enabled = value < 720) { set(value + 5) }
        }
    }
    part(stringResource(R.string.wake_me), stringResource(R.string.rings_until_you_stop_it), rule.wake, 90) { onChange(rule.copy(wake = it)) }
    part(stringResource(R.string.second_alarm_2), stringResource(R.string.in_case_the_first_one_isnt), rule.second, 75) { onChange(rule.copy(second = it)) }
    part(stringResource(R.string.time_to_leave), stringResource(R.string.a_short_reminder), rule.leaveHome, 30) { onChange(rule.copy(leaveHome = it)) }
}

@Composable
fun JobsPage(data: AppData) {
    val nav = LocalNav.current
    val c = ctx()
    val today = LocalDate.now()
    Page(stringResource(R.string.jobs_2), bottom = { if (data.roster.myJobs.size < 5) BigButton(stringResource(R.string.add_a_job), Modifier.fillMaxWidth(), Icon.Plus) { nav.go(Route.JobEditor(null)) } }) {
        data.roster.myJobs.forEach { job ->
            val pattern = data.roster.uses.lastOrNull { it.jobId == job.id && it.covers(today) }?.let { u -> data.roster.patterns.firstOrNull { it.id == u.patternId }?.name }
            Card {
                ListRow(job.name, sub = when { job.archivedFrom != null -> stringResource(R.string.ended_on, dayYear(c, job.archivedFrom!!)); pattern != null -> pattern; else -> stringResource(R.string.no_pattern) }, leading = { Box(Modifier.size(28.dp).clip(CircleShape).background(Palette.of(job.color, tones.dark))) }) { nav.go(Route.JobEditor(job.id)) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftButton(stringResource(R.string.pattern), Modifier.weight(1f)) { nav.go(Route.Patterns(job.id)) }
                    SoftButton(stringResource(R.string.shift_types), Modifier.weight(1f)) { nav.go(Route.Types(job.id)) }
                }
            }
        }
        if (data.removed.isNotEmpty()) {
            Heading(stringResource(R.string.deleted_in_the_last_30_days))
            data.removed.reversed().forEach { item ->
                Card(pad = 8.dp) { ListRow(item.name, icon = Icon.Bin, tint = tones.soft, sub = stringResource(R.string.tap_to_bring_it_back)) { Store.bringBack(item) } }
            }
        }
    }
}

@Composable
fun JobEditorPage(data: AppData, jobId: Long?) {
    val nav = LocalNav.current
    val c = ctx()
    val old = jobId?.let { data.roster.job(it) }
    var name by remember { mutableStateOf(old?.name.orEmpty()) }
    var color by remember { mutableIntStateOf(old?.color ?: (data.roster.jobs.size * 3 + 1) % Palette.size) }
    var currency by remember { mutableStateOf(old?.currency ?: data.roster.myJobs.firstOrNull()?.currency ?: localCurrency(c)) }
    var pickCurrency by remember { mutableStateOf(false) }
    var zone by remember { mutableStateOf(old?.zone) }
    var remove by remember { mutableStateOf(false) }
    val saved = stringResource(R.string.job_saved)
    Page(
        if (old == null) stringResource(R.string.new_job) else stringResource(R.string.job),
        actions = { if (old != null && data.roster.myJobs.size > 1) RoundButton(Icon.Bin, stringResource(R.string.delete), tint = tones.bad) { remove = true } },
        bottom = {
            BigButton(stringResource(R.string.save), Modifier.fillMaxWidth(), Icon.Check, enabled = name.isNotBlank()) {
                nav.back()
                nav.edit(saved) { r ->
                    if (old == null) { val (a, id) = r.addJob(name.trim(), color, currency); a.updateJob(a.job(id)!!.copy(zone = zone)).withStarters(c, id) }
                    else r.updateJob(old.copy(name = name.trim(), color = color, currency = currency, zone = zone))
                }
            }
        },
    ) {
        Card {
            Field(name, stringResource(R.string.name)) { name = it.take(40) }
            Spacer(Modifier.height(12.dp))
            ColorPicks(color) { color = it }
        }
        Card {
            ListRow(stringResource(R.string.currency), sub = runCatching { Currency.getInstance(currency).getDisplayName(localeOf(c)) }.getOrDefault("") + " ($currency)", icon = Icon.Pay) { pickCurrency = true }
            Toggle(stringResource(R.string.keep_this_time_zone), zone != null, sub = if (zone != null) zone else stringResource(R.string.shifts_follow_the_phones_time_zone)) { zone = if (it) ZoneId.systemDefault().id else null }
        }
        if (old != null) Card {
            if (old.archivedFrom == null) ListRow(stringResource(R.string.i_dont_work_here_any_more), sub = stringResource(R.string.the_pattern_stops_today_history_stays), icon = Icon.Job) {
                nav.back()
                nav.edit(c.getString(R.string.has_ended, old.name)) { it.updateJob(old.copy(archivedFrom = LocalDate.now())) }
            } else ListRow(stringResource(R.string.i_work_here_again), icon = Icon.Job) { nav.back(); nav.edit(saved) { it.updateJob(old.copy(archivedFrom = null)) } }
        }
    }
    if (remove && old != null) Ask(
        stringResource(R.string.delete_3, old.name), stringResource(R.string.its_shifts_pattern_and_pay_go), stringResource(R.string.delete), danger = true, onClose = { remove = false },
    ) { remove = false; nav.back(); Store.removeJob(old.id); nav.say(c.getString(R.string.deleted, old.name)) }
    if (pickCurrency) Sheet({ pickCurrency = false }) {
        var search by remember { mutableStateOf("") }
        Text(stringResource(R.string.currency), style = Type.title)
        Field(search, stringResource(R.string.search)) { search = it }
        val all = remember { Currency.getAvailableCurrencies().filter { it.defaultFractionDigits >= 0 }.sortedBy { it.currencyCode } }
        val main = listOf(localCurrency(c), "USD", "EUR", "GBP", "INR", "AUD", "CAD", "JPY", "KRW", "NPR").distinct()
        all.filter { if (search.isBlank()) it.currencyCode in main else it.currencyCode.contains(search.trim(), true) || it.getDisplayName(localeOf(c)).contains(search.trim(), true) }.take(30).forEach {
            ListRow(it.getDisplayName(localeOf(c)), sub = it.currencyCode, trailing = { if (it.currencyCode == currency) Glyph(Icon.Check, 20.dp, tones.act) }) { currency = it.currencyCode; pickCurrency = false }
        }
    }
}
