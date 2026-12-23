package com.inkfernstudio.shiftcalendar.ui

import androidx.compose.ui.res.stringResource
import com.inkfernstudio.shiftcalendar.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inkfernstudio.shiftcalendar.data.Store
import com.inkfernstudio.shiftcalendar.domain.AppData
import com.inkfernstudio.shiftcalendar.domain.Kind
import com.inkfernstudio.shiftcalendar.domain.Occurrence
import com.inkfernstudio.shiftcalendar.domain.Reason
import com.inkfernstudio.shiftcalendar.domain.Roster
import com.inkfernstudio.shiftcalendar.domain.clear
import com.inkfernstudio.shiftcalendar.domain.days
import com.inkfernstudio.shiftcalendar.domain.nextFreeWeekend
import com.inkfernstudio.shiftcalendar.domain.nextShift
import com.inkfernstudio.shiftcalendar.domain.occurrences
import com.inkfernstudio.shiftcalendar.domain.paint
import com.inkfernstudio.shiftcalendar.domain.planned
import com.inkfernstudio.shiftcalendar.domain.weekOf
import java.time.Duration
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

enum class CalendarView { MONTH, WEEK, YEAR, LIST }

class CalendarState {
    var view by mutableStateOf(CalendarView.MONTH)
    /** The day whose sheet is open. */
    var day by mutableStateOf<LocalDate?>(null)
    var jump by mutableStateOf<LocalDate?>(null)
    var painting by mutableStateOf(false)
    /** Null shows all jobs. */
    var jobId by mutableStateOf<Long?>(null)
}

/** The jobs whose shifts are shown. */
private fun CalendarState.shown(roster: Roster): List<Long> =
    roster.myJobs.map { it.id }.let { all -> jobId?.takeIf { it in all }?.let(::listOf) ?: all }

private const val MIDDLE = 1200
private val BASE: YearMonth = YearMonth.of(2026, 1)
private fun pageOf(month: YearMonth) = MIDDLE + ChronoUnit.MONTHS.between(BASE, month).toInt()
private fun monthOf(page: Int): YearMonth = BASE.plusMonths((page - MIDDLE).toLong())

@Composable
fun CalendarPage(data: AppData) {
    val nav = LocalNav.current
    val state = nav.calendar
    val roster = data.roster
    val jobs = state.shown(roster)
    val today = today()
    val pager = rememberPagerState(pageOf(YearMonth.from(today))) { MIDDLE * 2 }
    val scope = rememberCoroutineScope()
    val month = monthOf(pager.currentPage)
    var brush by hold { roster.types.firstOrNull { it.jobId == jobs.firstOrNull() && !it.archived }?.id }
    var before by hold { roster }
    var cursor by hold<LocalDate?> { null }
    val context = ctx()

    LaunchedEffect(state.jump) {
        state.jump?.let { pager.scrollToPage(pageOf(YearMonth.from(it))); state.jump = null }
    }
    fun startPainting() {
        if (state.jobId == null) state.jobId = roster.myJobs.firstOrNull()?.id
        val job = state.jobId ?: return
        if (roster.type(brush ?: 0)?.jobId != job) brush = roster.types.firstOrNull { it.jobId == job && !it.archived }?.id
        before = roster
        cursor = null
        state.view = CalendarView.MONTH
        state.painting = true
    }
    fun stopPainting() {
        val job = state.jobId ?: return
        val changed = (roster.changes.toSet() - before.changes.toSet() + (before.changes.toSet() - roster.changes.toSet())).map { it.jobId to it.date }.toSet().size
        state.painting = false
        if (roster.myJobs.size > 1) state.jobId = null
        if (changed > 0) nav.say(context.resources.getQuantityString(R.plurals.days_changed, changed, changed), before)
        if (roster.type(brush ?: 0)?.jobId != job) brush = null
    }

    val landscape = LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp && it.screenHeightDp < 520 }
    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
        Header(
            data, month, today, state,
            onToday = { scope.launch { pager.animateScrollToPage(pageOf(YearMonth.from(today))) } },
            onDate = { d -> scope.launch { pager.scrollToPage(pageOf(YearMonth.from(d))) }; state.view = CalendarView.MONTH; state.day = d },
            onPaint = ::startPainting,
        )
        if (roster.myJobs.size > 1 && !state.painting) JobPicks(roster, state)
        when (state.view) {
            CalendarView.MONTH -> {
                if (landscape) Row(Modifier.weight(1f), Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(0.42f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                        if (state.painting) PaintBar(data, state, brush, cursor, { brush = it }, { cursor = it }, ::stopPainting) else NextCard(data, jobs)
                    }
                    MonthPager(Modifier.weight(0.58f).fillMaxHeight(), pager, data, jobs, today, state, brush, cursor) { cursor = it }
                } else {
                    AnimatedVisibility(!state.painting) { Column { NextCard(data, jobs); SetUpCard(data) } }
                    MonthPager(Modifier.weight(1f).fillMaxWidth(), pager, data, jobs, today, state, brush, cursor) { cursor = it }
                    AnimatedVisibility(state.painting) { PaintBar(data, state, brush, cursor, { brush = it }, { cursor = it }, ::stopPainting) }
                }
            }
            CalendarView.WEEK -> WeekView(data, jobs, today) { state.day = it }
            CalendarView.YEAR -> YearView(data, jobs, today) { state.view = CalendarView.MONTH; state.jump = it }
            CalendarView.LIST -> ListView(data, jobs, today) { state.day = it }
        }
    }
    LaunchedEffect(cursor) { cursor?.let { if (YearMonth.from(it) != month) pager.animateScrollToPage(pageOf(YearMonth.from(it))) } }
    state.day?.let { DaySheet(data, it, jobs) { state.day = null } }
}

@Composable
private fun Header(
    data: AppData, month: YearMonth, today: LocalDate, state: CalendarState, onToday: () -> Unit, onDate: (LocalDate) -> Unit, onPaint: () -> Unit,
) {
    val context = ctx()
    val nav = LocalNav.current
    var menu by remember { mutableStateOf(false) }
    var find by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(
            Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClickLabel = stringResource(R.string.find_a_date)) { find = true }.padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            val title = when (state.view) {
                CalendarView.MONTH -> monthName(context, month.atDay(1)).replaceFirstChar { it.titlecase(localeOf(context)) }
                CalendarView.WEEK -> stringResource(R.string.week)
                CalendarView.YEAR -> stringResource(R.string.year)
                CalendarView.LIST -> stringResource(R.string.coming_up)
            }
            Text(title, Modifier.semantics { heading() }, style = Type.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (state.view == CalendarView.MONTH) Text(month.year.toString(), style = Type.smallStrong, color = tones.soft)
        }
        if (state.view == CalendarView.MONTH && month != YearMonth.from(today)) SoftButton(stringResource(R.string.today), Modifier.padding(end = 4.dp), onClick = onToday)
        if (!state.painting) {
            RoundButton(Icon.Share, stringResource(R.string.share)) { nav.go(Route.Share(false)) }
            Box {
                RoundButton(Icon.Grid, stringResource(R.string.change_view)) { menu = true }
                DropdownMenu(menu, { menu = false }, containerColor = tones.card, shape = RoundedCornerShape(18.dp)) {
                    listOf(CalendarView.MONTH to stringResource(R.string.widget_month), CalendarView.WEEK to stringResource(R.string.week), CalendarView.YEAR to stringResource(R.string.year), CalendarView.LIST to stringResource(R.string.coming_up)).forEach { (v, name) ->
                        DropdownMenuItem({ Text(name, style = Type.strong) }, { state.view = v; menu = false }, trailingIcon = { if (state.view == v) Glyph(Icon.Check, 20.dp, tones.act) })
                    }
                    DropdownMenuItem({ Text(stringResource(R.string.compare_rosters), style = Type.strong) }, { menu = false; nav.go(Route.Compare) })
                }
            }
            RoundButton(Icon.Brush, stringResource(R.string.paint_shifts), tint = tones.onAct, back = tones.act, onClick = onPaint)
        }
    }
    if (find) FindDate(data, today, { find = false }) { find = false; onDate(it) }
}

@Composable
private fun FindDate(data: AppData, today: LocalDate, onClose: () -> Unit, onDate: (LocalDate) -> Unit) {
    val context = ctx()
    val nav = LocalNav.current
    var pick by remember { mutableStateOf(false) }
    val free = remember(data.roster) { data.roster.nextFreeWeekend(today) }
    var words by remember { mutableStateOf("") }
    if (pick) return DateDialog(today, onClose, onDate)
    Sheet(onClose) {
        Text(stringResource(R.string.find_a_date), style = Type.title)
        ListRow(stringResource(R.string.pick_a_date), icon = Icon.Calendar) { pick = true }
        ListRow(stringResource(R.string.next_free_weekend), icon = Icon.Star, sub = free?.let { dayLong(context, it) } ?: stringResource(R.string.none_in_the_coming_two_years), onClick = free?.let { { onDate(it) } })
        ListRow(stringResource(R.string.days_off_together), icon = Icon.People, sub = stringResource(R.string.compare_with_a_partner_or_friend)) { onClose(); nav.go(Route.Compare) }
        if (data.roster.notes.isNotEmpty()) {
            Field(words, stringResource(R.string.search_your_notes)) { words = it }
            data.roster.notes.filter { words.isNotBlank() && it.text.contains(words.trim(), ignoreCase = true) }.take(20).forEach { n ->
                ListRow(n.text, sub = dayLong(context, n.date), icon = Icon.Note) { onDate(n.date) }
            }
        }
    }
}

@Composable
private fun JobPicks(roster: Roster, state: CalendarState) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 4.dp), Arrangement.spacedBy(8.dp)) {
        Pick(stringResource(R.string.all_jobs), state.jobId == null) { state.jobId = null }
        roster.myJobs.forEach { j -> Pick(j.name, state.jobId == j.id, dot = Palette.of(j.color, tones.dark)) { state.jobId = j.id } }
    }
}

/** "Your roster is back", or the offer to set alarms. One at a time, and never again once closed. */
@Composable
private fun SetUpCard(data: AppData) {
    val nav = LocalNav.current
    var back by hold { Store.restored }
    val hasShifts = data.roster.uses.isNotEmpty() || data.roster.changes.isNotEmpty()
    val since = System.currentTimeMillis() - (data.lastBackup ?: 0)
    var later by hold { false }
    when {
        data.settings.backupReminder && !later && since > 30L * 24 * 3_600_000 && hasShifts ->
            Row(Modifier.padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(tones.card).padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Glyph(Icon.Shield, 24.dp, tones.act)
                Text(
                    stringResource(R.string.time_to_save_a_backup),
                    Modifier.weight(1f).clickable(role = Role.Button) { nav.go(Route.Backup) }.padding(horizontal = 12.dp, vertical = 14.dp), style = Type.strong, color = tones.act,
                )
                RoundButton(Icon.Close, stringResource(R.string.close)) { later = true }
            }
        back -> Row(Modifier.padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(tones.card).padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(vertical = 10.dp).clickable { nav.go(Route.AlarmCheck) }) {
                Text(stringResource(R.string.your_roster_is_back), style = Type.strong)
                Quiet(stringResource(R.string.check_the_alarms_because_permissions_dont))
            }
            RoundButton(Icon.Close, stringResource(R.string.close)) { back = false }
        }
        hasShifts && !data.settings.alarmCardDone && data.roster.types.none { it.alarm.any } ->
            Row(Modifier.padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(tones.card).padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Glyph(Icon.Alarm, 24.dp, tones.act)
                Text(
                    stringResource(R.string.wake_me_for_my_shifts),
                    Modifier.weight(1f).clickable(role = Role.Button) { Store.settings { it.copy(alarmCardDone = true) }; nav.tab = Tab.ALARMS }.padding(horizontal = 12.dp, vertical = 14.dp),
                    style = Type.strong, color = tones.act,
                )
                RoundButton(Icon.Close, stringResource(R.string.close)) { Store.settings { it.copy(alarmCardDone = true) } }
            }
    }
}

/** The sky as it is now, with today's shift lying on the horizon. */
@Composable
fun NextCard(data: AppData, jobs: List<Long>) {
    val context = ctx()
    val nav = LocalNav.current
    val now = rememberNow()
    val next = remember(data.roster, jobs, now.minute, now.hour) { data.roster.nextShift(now, jobs) }
    val shown = next.current ?: next.next
    val minute = now.hour * 60 + now.minute
    val (top, low) = Sky.at(minute)
    val bright = (top.luminance() + low.luminance()) / 2 > 0.42f
    val ink = if (bright) Color(0xFF17203A) else Color.White
    val card = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button) {
        if (shown != null) nav.calendar.day = shown.date else nav.calendar.view = CalendarView.MONTH
    }
    Box(card.heightIn(min = 118.dp)) {
        SkyPicture(Modifier.matchParentSize(), minute, top, low, !bright)
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (shown == null) {
                    Text(stringResource(R.string.no_shifts_planned), style = Type.title, color = ink)
                    Text(stringResource(R.string.tap_the_brush_to_fill_in), style = Type.body, color = ink)
                } else {
                    val running = next.current != null
                    Text(if (running) stringResource(R.string.working_now) else dayWord(context, shown.date, now.toLocalDate()), style = Type.smallStrong, color = ink)
                    Text(shown.type.name, style = Type.title, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(span(context, shown), style = Type.strong, color = ink)
                }
            }
            if (shown != null) Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val running = next.current != null
                val left = Duration.between(now, if (running) shown.end else shown.start)
                Text(if (running) stringResource(R.string.left, away(context, left)) else stringResource(R.string.in_time, away(context, left)), style = Type.head, color = ink)
                val wake = shown.alarm.wake?.let { shown.start.minusMinutes(it.toLong()) }
                if (wake != null && !running) Row(
                    Modifier.clip(CircleShape).background(ink.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 5.dp),
                    Arrangement.spacedBy(5.dp), Alignment.CenterVertically,
                ) { Glyph(Icon.Alarm, 16.dp, ink); Text(clock(context, wake.toInstant().toEpochMilli()), style = Type.smallStrong, color = ink) }
            }
        }
    }
}

@Composable
fun SkyPicture(modifier: Modifier, minute: Int, top: Color, low: Color, night: Boolean, body: Boolean = true) {
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(top, low)))
        if (night) listOf(0.12f to 0.2f, 0.3f to 0.12f, 0.46f to 0.34f, 0.58f to 0.15f, 0.72f to 0.5f, 0.9f to 0.2f, 0.94f to 0.62f, 0.38f to 0.7f).forEachIndexed { i, (x, y) ->
            drawCircle(Color.White.copy(alpha = 0.35f + 0.1f * (i % 3)), (1.2f + i % 2).dp.toPx() / 1.6f, Offset(size.width * x, size.height * y))
        }
        // The sun rises at 6 and sets at 18, the moon takes the other half. Both keep to the gap between the words.
        val day = minute in 360 until 1080
        val part = (Math.floorMod(minute - 360, 720)) / 720f
        val angle = PI * (1 - part)
        val at = Offset(size.width * (0.52f + 0.13f * cos(angle).toFloat()), size.height * (1.02f - 0.74f * sin(angle).toFloat()))
        val r = 17.dp.toPx()
        if (!body) Unit else if (day) {
            drawCircle(Brush.radialGradient(listOf(Color(0x88FFF6DF), Color(0x00FFF6DF)), at, r * 3.2f), r * 3.2f, at)
            drawCircle(Color(0xFFFFF6DF), r, at)
        } else {
            drawCircle(Brush.radialGradient(listOf(Color(0x44DDE2FF), Color(0x00DDE2FF)), at, r * 2.6f), r * 2.6f, at)
            drawCircle(Color(0xFFE6E9FF), r, at)
            drawCircle(Color(0x1F10163A), r * 0.22f, at + Offset(-r * 0.3f, -r * 0.2f))
            drawCircle(Color(0x1F10163A), r * 0.16f, at + Offset(r * 0.35f, r * 0.3f))
        }
        // A quiet veil keeps the words readable over a coloured dusk.
        if (night) drawRect(Brush.horizontalGradient(listOf(Color(0x6610163A), Color(0x3310163A))))
        else drawRect(Color.White.copy(alpha = 0.14f))
    }
}

private fun dayWord(context: android.content.Context, date: LocalDate, today: LocalDate): String = when (ChronoUnit.DAYS.between(today, date)) {
    0L -> context.getString(R.string.today)
    1L -> context.getString(R.string.tomorrow)
    else -> dayLong(context, date)
}

private fun away(context: android.content.Context, time: Duration): String {
    val minutes = time.toMinutes().toInt().coerceAtLeast(0) + 1
    return when {
        minutes >= 48 * 60 -> context.resources.getQuantityString(R.plurals.days, minutes / 1440, minutes / 1440)
        minutes >= 600 -> context.getString(R.string.h, (minutes / 60).toString())
        else -> hours(context, minutes)
    }
}

@Composable
private fun MonthPager(
    modifier: Modifier, pager: androidx.compose.foundation.pager.PagerState, data: AppData, jobs: List<Long>, today: LocalDate,
    state: CalendarState, brush: Long?, cursor: LocalDate?, onCursor: (LocalDate?) -> Unit,
) {
    val context = ctx()
    val start = data.settings.weekStart
    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp)) {
            weekdays(start).forEach { d ->
                Text(weekdayLetter(context, d), Modifier.weight(1f), style = Type.tiny.capped(1.4f), color = tones.soft, textAlign = TextAlign.Center, maxLines = 1)
            }
        }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), userScrollEnabled = !state.painting, beyondViewportPageCount = 1) { page ->
            MonthGrid(data, jobs, monthOf(page), today, state, brush, cursor, onCursor)
        }
        if (state.painting) Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            val scope = rememberCoroutineScope()
            RoundButton(Icon.Back, stringResource(R.string.month_before)) { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }
            Quiet(if (cursor == null) stringResource(R.string.tap_days_or_drag_across_them) else stringResource(R.string.next, dayShort(context, cursor)))
            RoundButton(Icon.Next, stringResource(R.string.month_after)) { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }
        }
    }
}

@Composable
private fun MonthGrid(
    data: AppData, jobs: List<Long>, month: YearMonth, today: LocalDate, state: CalendarState, brush: Long?, cursor: LocalDate?, onCursor: (LocalDate?) -> Unit,
) {
    val roster = data.roster
    val first = weekOf(month.atDay(1), data.settings.weekStart)
    val rows = ((ChronoUnit.DAYS.between(first, month.atEndOfMonth()) + 7) / 7).toInt()
    val zone = phoneZone()
    val shifts = remember(roster, jobs, month, data.settings.weekStart) {
        roster.occurrences(jobs, first.minusDays(1), first.plusDays(rows * 7L), zone).groupBy { it.date }
    }
    val tick = tick()
    val brushNow by rememberUpdatedState(brush)
    val cursorNow by rememberUpdatedState(cursor)
    fun put(date: LocalDate, toggle: Boolean) {
        val job = state.jobId ?: return
        val type = brushNow
        Store.edit { r ->
            if (type == null || (toggle && r.planned(job, date)?.map { it.typeId } == listOf(type) && r.change(job, date) != null)) r.clear(job, listOf(date))
            else r.paint(job, listOf(date), type)
        }
        tick()
        if (cursorNow != null) onCursor(date.plusDays(1))
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val gap = 4.dp
        val large = LocalDensity.current.fontScale.coerceIn(1f, 1.7f)
        val cell = ((maxHeight - 8.dp - gap * (rows - 1)) / rows).coerceIn(48.dp * large, 92.dp)
        val scroll = rememberScrollState()
        val density = LocalDensity.current
        val paintDrag = if (!state.painting) Modifier else Modifier.pointerInput(month, rows, cell) {
            val step = with(density) { (cell + gap).toPx() }
            var last: LocalDate? = null
            fun touch(at: Offset) {
                val row = (at.y / step).toInt().coerceIn(0, rows - 1)
                val column = (at.x / (size.width / 7f)).toInt().coerceIn(0, 6)
                val date = first.plusDays(row * 7L + column)
                if (date != last) { last = date; put(date, toggle = false) }
            }
            detectDragGestures(onDragStart = { last = null; touch(it) }) { change, _ -> change.consume(); touch(change.position) }
        }
        Column(Modifier.fillMaxSize().verticalScroll(scroll, enabled = !state.painting)) {
            Column(Modifier.fillMaxWidth().padding(bottom = 8.dp).then(paintDrag), Arrangement.spacedBy(gap)) {
                repeat(rows) { row ->
                    Row(Modifier.fillMaxWidth().height(cell), Arrangement.spacedBy(gap)) {
                        repeat(7) { column ->
                            val date = first.plusDays(row * 7L + column)
                            DayCell(
                                data, jobs, date, shifts[date].orEmpty(), shifts[date.minusDays(1)].orEmpty().firstOrNull { it.works && it.endsNextDay && it.end.toLocalDate() == date && it.end.hour > 0 },
                                YearMonth.from(date) == month, date == today, date == cursor, cell, Modifier.weight(1f),
                            ) { if (state.painting) put(date, toggle = true) else state.day = date }
                        }
                    }
                }
            }
        }
    }
}

/** What TalkBack says for a day. */
fun describe(context: android.content.Context, roster: Roster, jobs: List<Long>, date: LocalDate, shifts: List<Occurrence>): String {
    val parts = mutableListOf(dayLong(context, date))
    roster.holiday(date)?.let { parts += it.name }
    jobs.forEach { j ->
        when (roster.change(j, date)?.reason) {
            Reason.LEAVE -> parts += context.getString(R.string.leave)
            Reason.SICK -> parts += context.getString(R.string.sick)
            else -> Unit
        }
    }
    if (shifts.isEmpty() && parts.size == 1) parts += context.getString(R.string.nothing_planned)
    shifts.forEach { o ->
        parts += o.type.name
        if (o.works) parts += span(context, o)
        o.alarm.wake?.let { if (o.works) parts += context.getString(R.string.alarm, clock(context, o.start.minusMinutes(it.toLong()).toInstant().toEpochMilli())) }
    }
    if (roster.note(date) != null) parts += context.getString(R.string.has_a_note)
    return parts.joinToString(", ")
}

@Composable
private fun DayCell(
    data: AppData, jobs: List<Long>, date: LocalDate, shifts: List<Occurrence>, night: Occurrence?, inMonth: Boolean, isToday: Boolean, isCursor: Boolean,
    height: Dp, modifier: Modifier, onTap: () -> Unit,
) {
    val context = ctx()
    val roster = data.roster
    val dark = tones.dark
    val reason = jobs.firstNotNullOfOrNull { roster.change(it, date)?.reason?.takeIf { r -> r == Reason.LEAVE || r == Reason.SICK } }
    val main = shifts.firstOrNull { it.works } ?: shifts.firstOrNull()
    val second = shifts.filter { it.works }.getOrNull(1)
    val color = when {
        reason == Reason.LEAVE -> Palette.LEAVE
        reason == Reason.SICK -> 7
        else -> main?.type?.color
    }
    val back by animateColorAsState(color?.let { Palette.of(it, dark) } ?: tones.card, tween(120), label = "day")
    val ink = color?.let { Palette.on(it, dark) } ?: tones.soft
    val words = describe(context, roster, jobs, date, shifts)
    val shape = RoundedCornerShape(10.dp)
    val fade = if (inMonth) 1f else 0.38f
    Box(
        modifier.fillMaxHeight().clip(shape).background(back.copy(alpha = back.alpha * fade))
            .then(if (isCursor) Modifier.border(3.dp, tones.act, shape) else if (isToday) Modifier.border(2.5.dp, tones.ink, shape) else Modifier)
            .clickable(onClick = onTap).clearAndSetSemantics { contentDescription = words; role = Role.Button; onClick { onTap(); true } },
    ) {
        if (second != null) Canvas(Modifier.matchParentSize()) {
            val path = androidx.compose.ui.graphics.Path().apply { moveTo(size.width, size.height * 0.28f); lineTo(size.width, size.height); lineTo(size.width * 0.12f, size.height); close() }
            drawPath(path, Palette.of(second.type.color, dark).copy(alpha = fade))
        }
        // The rest of last night's shift runs in from the left.
        if (night != null && night.type.color != main?.type?.color) Box(
            Modifier.align(Alignment.BottomStart).padding(bottom = 6.dp).width(5.dp).height(height * 0.42f).clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                .background(Palette.of(night.type.color, dark).copy(alpha = fade)),
        )
        Row(Modifier.fillMaxWidth().padding(start = 7.dp, top = 4.dp, end = 5.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(date.dayOfMonth.toString(), style = Type.tiny.capped(1.35f), color = ink.copy(alpha = if (inMonth) 1f else 0.7f), maxLines = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                if (roster.holiday(date) != null) Glyph(Icon.Star, 9.dp, ink)
                if (roster.note(date) != null) Box(Modifier.size(5.dp).clip(CircleShape).background(ink))
                if (jobs.any { j -> roster.change(j, date)?.let { it.reason == Reason.SWAP || (it.reason == Reason.MANUAL && it.shifts.any { s -> s.custom }) } == true }) Glyph(Icon.Pen, 9.dp, ink)
            }
        }
        val letter = when { reason != null -> null; main == null -> ""; main.type.kind == Kind.OFF && height < 40.dp -> ""; else -> main.type.letter }
        Box(Modifier.fillMaxSize().padding(top = 14.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.35f)), Alignment.Center) {
            when {
                reason == Reason.LEAVE -> Glyph(Icon.Leaf, 22.dp, ink)
                reason == Reason.SICK -> Glyph(Icon.Sick, 22.dp, ink)
                second != null -> Text("$letter·${second.type.letter}", style = Type.smallStrong.capped(1.3f), color = ink, maxLines = 1)
                else -> Text(letter.orEmpty(), style = if ((letter?.length ?: 0) > 2 || main?.works == false) Type.smallStrong.capped(1.5f) else Type.head.capped(1.5f), color = if (main?.works == false) ink.copy(alpha = 0.7f) else ink, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PaintBar(
    data: AppData, state: CalendarState, brush: Long?, cursor: LocalDate?, onBrush: (Long?) -> Unit, onCursor: (LocalDate?) -> Unit, onDone: () -> Unit,
) {
    val nav = LocalNav.current
    val history by Store.history.collectAsState()
    val job = state.jobId
    val types = data.roster.types.filter { it.jobId == job && !it.archived }
    fun pick(type: Long?) {
        onBrush(type)
        // One after another: choosing a shift writes it and moves on, like copying a printed list.
        if (cursor != null && job != null) {
            Store.edit { if (type == null) it.clear(job, listOf(cursor)) else it.paint(job, listOf(cursor), type) }
            onCursor(cursor.plusDays(1))
        }
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(24.dp)).background(tones.card).padding(12.dp), Arrangement.spacedBy(8.dp)) {
        if (data.roster.myJobs.size > 1) Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            data.roster.myJobs.forEach { j ->
                Pick(j.name, j.id == job, dot = Palette.of(j.color, tones.dark)) { state.jobId = j.id; onBrush(data.roster.types.firstOrNull { it.jobId == j.id && !it.archived }?.id) }
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp)) {
            types.forEach { type -> BrushItem(type.name, brush == type.id, { Badge(type.letter, type.color, size = 44.dp) }) { pick(type.id) } }
            BrushItem(stringResource(R.string.clear), brush == null, { Box(Modifier.size(44.dp).clip(RoundedCornerShape(11.dp)).background(tones.well), Alignment.Center) { Glyph(Icon.Undo, 20.dp) } }) { pick(null) }
            if (job != null) BrushItem(stringResource(R.string.edit), false, { Box(Modifier.size(44.dp).clip(RoundedCornerShape(11.dp)).background(tones.well), Alignment.Center) { Glyph(Icon.Pen, 20.dp) } }) { nav.go(Route.Types(job)) }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
            RoundButton(Icon.Undo, stringResource(R.string.undo), enabled = history.past.isNotEmpty()) { Store.undo() }
            RoundButton(Icon.Redo, stringResource(R.string.redo), enabled = history.future.isNotEmpty()) { Store.redo() }
            Pick(stringResource(R.string.one_by_one), cursor != null, Modifier.weight(1f)) { onCursor(if (cursor == null) today0() else null) }
            BigButton(stringResource(R.string.done), icon = Icon.Check, onClick = onDone)
        }
    }
}

private fun today0(): LocalDate = LocalDate.now()

@Composable
private fun BrushItem(name: String, on: Boolean, picture: @Composable () -> Unit, onClick: () -> Unit) {
    Column(
        Modifier.width(74.dp).clip(RoundedCornerShape(16.dp)).background(if (on) tones.well else Color.Transparent)
            .then(if (on) Modifier.border(2.dp, tones.act, RoundedCornerShape(16.dp)) else Modifier)
            .clickable(role = Role.RadioButton, onClick = onClick).padding(vertical = 8.dp, horizontal = 4.dp),
        Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally,
    ) {
        picture()
        Text(name, style = Type.tiny, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
private fun WeekView(data: AppData, jobs: List<Long>, today: LocalDate, onDay: (LocalDate) -> Unit) {
    val context = ctx()
    var first by hold(data.settings.weekStart) { weekOf(today, data.settings.weekStart) }
    val now = rememberNow()
    val zone = phoneZone()
    val list = remember(data.roster, jobs, first) { data.roster.occurrences(jobs, first.minusDays(1), first.plusDays(6), zone).filter { it.works } }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            RoundButton(Icon.Back, stringResource(R.string.week_before)) { first = first.minusDays(7) }
            Text("${dayPlain(context, first)} – ${dayPlain(context, first.plusDays(6))}", style = Type.strong)
            RoundButton(Icon.Next, stringResource(R.string.week_after)) { first = first.plusDays(7) }
        }
        Row(Modifier.fillMaxWidth().padding(start = 40.dp)) {
            repeat(7) { i ->
                val d = first.plusDays(i.toLong())
                Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { onDay(d) }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(weekdayLetter(context, d.dayOfWeek), style = Type.tiny, color = tones.soft, maxLines = 1)
                    Text(d.dayOfMonth.toString(), style = Type.strong, color = if (d == today) tones.act else tones.ink)
                }
            }
        }
        val hour = 44.dp
        val scroll = rememberScrollState()
        val density = LocalDensity.current
        LaunchedEffect(Unit) { scroll.scrollTo(with(density) { (hour * 5).roundToPx() }) }
        Row(Modifier.weight(1f).verticalScroll(scroll).padding(bottom = 12.dp)) {
            Column(Modifier.width(40.dp)) { repeat(24) { h -> Box(Modifier.height(hour)) { Text(clock(context, h * 60).let { if (is24(context)) it else it.replace(":00", "") }, style = Type.tiny, color = tones.soft) } } }
            repeat(7) { i ->
                val d = first.plusDays(i.toLong())
                Box(Modifier.weight(1f).height(hour * 24).padding(horizontal = 1.5.dp).clip(RoundedCornerShape(10.dp)).background(tones.card).clickable { onDay(d) }) {
                    list.forEach { o ->
                        val from = (if (o.date == d) o.startMinute else if (o.date.plusDays(1) == d && o.endsNextDay) 0 else null) ?: return@forEach
                        val to = if (o.date == d && o.endsNextDay) 1440 else o.endMinute
                        if (to <= from) return@forEach
                        Box(
                            Modifier.offset(y = hour * (from / 60f)).height(hour * ((to - from) / 60f)).fillMaxWidth().clip(RoundedCornerShape(8.dp))
                                .background(Palette.of(o.type.color, tones.dark)).padding(5.dp).semantics { contentDescription = "${o.type.name}, ${span(context, o)}" },
                        ) { if (o.date == d || o.endMinute > 120) Text(o.type.letter, style = Type.strong, color = Palette.on(o.type.color, tones.dark)) }
                    }
                    if (d == now.toLocalDate()) Box(Modifier.offset(y = hour * ((now.hour * 60 + now.minute) / 60f)).fillMaxWidth().height(2.dp).background(tones.bad))
                }
            }
        }
    }
}

@Composable
private fun YearView(data: AppData, jobs: List<Long>, today: LocalDate, onMonth: (LocalDate) -> Unit) {
    val context = ctx()
    var year by hold { today.year }
    val dark = tones.dark
    val zone = phoneZone()
    val colors = remember(data.roster, jobs, year, dark) {
        days(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31)).associateWith { d ->
            when (jobs.firstNotNullOfOrNull { data.roster.change(it, d)?.reason?.takeIf { r -> r == Reason.LEAVE } }) {
                Reason.LEAVE -> Palette.LEAVE
                else -> jobs.flatMap { data.roster.occurrences(it, d, zone) }.let { l -> l.firstOrNull { it.works } ?: l.firstOrNull() }?.type?.color
            }?.let { Palette.of(it, dark) }
        }
    }
    val columns = if (LocalConfiguration.current.screenWidthDp >= 600) 4 else 3
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            RoundButton(Icon.Back, stringResource(R.string.year_before)) { year-- }
            Text(year.toString(), style = Type.title)
            RoundButton(Icon.Next, stringResource(R.string.year_after)) { year++ }
        }
        Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            (1..12).chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                    row.forEach { m ->
                        val first = LocalDate.of(year, m, 1)
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(tones.card).clickable { onMonth(first) }.padding(9.dp)
                                .semantics(mergeDescendants = true) { role = Role.Button }, Arrangement.spacedBy(6.dp),
                        ) {
                            Text(monthName(context, first).replaceFirstChar { it.titlecase(localeOf(context)) }, style = Type.smallStrong, maxLines = 1, color = if (first.month == today.month && year == today.year) tones.act else tones.ink)
                            val well = tones.well
                            val ink = tones.ink
                            val lead = Math.floorMod(first.dayOfWeek.value - data.settings.weekStart, 7)
                            Canvas(Modifier.fillMaxWidth().aspectRatio(7f / 6f)) {
                                val step = size.width / 7f
                                val side = step - 1.5.dp.toPx()
                                repeat(first.lengthOfMonth()) { i ->
                                    val at = lead + i
                                    val d = first.plusDays(i.toLong())
                                    val corner = Offset(at % 7 * step, at / 7 * step)
                                    drawRoundRect(colors[d] ?: well, corner, Size(side, side), CornerRadius(3.dp.toPx()))
                                    if (d == today) drawRoundRect(ink, corner, Size(side, side), CornerRadius(3.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(1.6.dp.toPx()))
                                }
                            }
                        }
                    }
                }
            }
            Box(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ListView(data: AppData, jobs: List<Long>, today: LocalDate, onDay: (LocalDate) -> Unit) {
    val context = ctx()
    val zone = phoneZone()
    val list = remember(data.roster, jobs, today) {
        days(today, today.plusDays(90)).mapNotNull { d ->
            val shifts = jobs.flatMap { data.roster.occurrences(it, d, zone) }
            val away = jobs.any { data.roster.change(it, d)?.reason in listOf(Reason.LEAVE, Reason.SICK) }
            if (shifts.isEmpty() && data.roster.note(d) == null && !away) null else d to shifts
        }.toList()
    }
    if (list.isEmpty()) return Empty(Icon.Calendar, stringResource(R.string.nothing_planned_2), stringResource(R.string.shifts_for_the_next_90_days))
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(list, key = { it.first.toString() }) { (d, shifts) ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 60.dp).clip(RoundedCornerShape(16.dp)).background(tones.card).clickable { onDay(d) }.padding(horizontal = 14.dp, vertical = 8.dp),
                Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
            ) {
                Column(Modifier.width(52.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(weekdayLetter(context, d.dayOfWeek), style = Type.tiny, color = tones.soft)
                    Text(d.dayOfMonth.toString(), style = Type.head, color = if (d == today) tones.act else tones.ink)
                }
                Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
                    val reason = jobs.firstNotNullOfOrNull { data.roster.change(it, d)?.reason }
                    if (reason == Reason.LEAVE) Text(stringResource(R.string.leave), style = Type.strong)
                    if (reason == Reason.SICK) Text(stringResource(R.string.sick), style = Type.strong)
                    shifts.forEach { o -> Text(o.type.name + if (o.works) "  ${span(context, o)}" else "", style = Type.strong, color = if (o.works) tones.ink else tones.soft) }
                    data.roster.note(d)?.let { Quiet(it.text) }
                }
                shifts.firstOrNull()?.let { Badge(it.type.letter, it.type.color) }
            }
        }
        item { Box(Modifier.height(10.dp)) }
    }
}

/** Kept here so the preview in the pattern picker looks like the real calendar. */
@Composable
fun Strip(letters: List<Pair<String, Int>>, modifier: Modifier = Modifier, marked: Int? = null, onTap: ((Int) -> Unit)? = null) {
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
        letters.withIndex().chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
                week.forEach { (i, l) ->
                    val word = stringResource(R.string.day, i + 1, l.first)
                    Box(
                        Modifier.weight(1f).height(if (onTap != null) 48.dp else 30.dp).clip(RoundedCornerShape(8.dp)).background(Palette.of(l.second, tones.dark))
                            .then(if (marked == i) Modifier.border(3.dp, tones.ink, RoundedCornerShape(8.dp)) else Modifier)
                            .then(if (onTap != null) Modifier.clickable(role = Role.Button) { onTap(i) }.semantics { contentDescription = word } else Modifier),
                        Alignment.Center,
                    ) { Text(l.first, style = Type.smallStrong, color = Palette.on(l.second, tones.dark), maxLines = 1) }
                }
                repeat(7 - week.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

/** For signs in a small box: they grow with the text size, but only this far. The day sheet shows everything in full size. */
@Composable
fun androidx.compose.ui.text.TextStyle.capped(most: Float): androidx.compose.ui.text.TextStyle {
    val scale = LocalDensity.current.fontScale
    return if (scale <= most) this else copy(fontSize = fontSize * (most / scale), lineHeight = lineHeight * (most / scale))
}

fun ZonedDateTime.minuteOfDay() = hour * 60 + minute
