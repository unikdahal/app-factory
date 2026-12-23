package com.inkfernstudio.shiftcalendar.ui

import androidx.compose.ui.res.stringResource
import com.inkfernstudio.shiftcalendar.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.inkfernstudio.shiftcalendar.data.Store
import com.inkfernstudio.shiftcalendar.domain.AppData
import com.inkfernstudio.shiftcalendar.domain.Deduction
import com.inkfernstudio.shiftcalendar.domain.Extra
import com.inkfernstudio.shiftcalendar.domain.ExtraKind
import com.inkfernstudio.shiftcalendar.domain.Holiday
import com.inkfernstudio.shiftcalendar.domain.LineKind
import com.inkfernstudio.shiftcalendar.domain.PayLine
import com.inkfernstudio.shiftcalendar.domain.Payslip
import com.inkfernstudio.shiftcalendar.domain.PeriodKind
import com.inkfernstudio.shiftcalendar.domain.containing
import com.inkfernstudio.shiftcalendar.domain.days
import com.inkfernstudio.shiftcalendar.domain.only
import com.inkfernstudio.shiftcalendar.domain.payFor
import com.inkfernstudio.shiftcalendar.domain.payRules
import com.inkfernstudio.shiftcalendar.domain.report
import com.inkfernstudio.shiftcalendar.domain.setPayRules
import com.inkfernstudio.shiftcalendar.domain.sick
import com.inkfernstudio.shiftcalendar.domain.weekOf
import com.inkfernstudio.shiftcalendar.share.Exports
import java.time.LocalDate
import java.time.YearMonth


@Composable
private fun lineName(line: PayLine): String = when (line.kind) {
    LineKind.NORMAL -> stringResource(R.string.normal_hours)
    LineKind.DAILY_OVERTIME -> stringResource(R.string.overtime_long_days)
    LineKind.WEEKLY_OVERTIME -> stringResource(R.string.overtime_long_weeks)
    LineKind.NIGHT -> stringResource(R.string.night_extra)
    LineKind.SATURDAY -> stringResource(R.string.saturday_extra)
    LineKind.SUNDAY -> stringResource(R.string.sunday_extra)
    LineKind.HOLIDAY -> stringResource(R.string.holiday_extra)
    LineKind.DEDUCTION -> line.name.ifBlank { stringResource(R.string.deduction) }
}

@Composable
fun PayPage(data: AppData) {
    val c = ctx()
    val nav = LocalNav.current
    val roster = data.roster
    val zone = phoneZone()
    val now = rememberNow()
    var jobId by hold { roster.myJobs.firstOrNull()?.id }
    val job = jobId?.let { roster.job(it) } ?: roster.myJobs.firstOrNull() ?: return Empty(Icon.Pay, stringResource(R.string.no_job_yet), stringResource(R.string.add_a_job_to_see_your), stringResource(R.string.add_a_job)) { nav.go(Route.JobEditor(null)) }
    val rules = roster.payRules(job.id, now.toLocalDate())
    var day by hold(job.id, rules.period) { now.toLocalDate() }
    val period = rules.period.containing(day)
    val all = remember(roster, job.id, period) { roster.payFor(job.id, period.start, period.endInclusive, zone) }
    val done = remember(roster, job.id, period, now.hour) { roster.payFor(job.id, period.start, period.endInclusive, zone, now.toInstant()) }
    val paid = all.lines.any { it.amount != 0L }
    var open by hold<PayLine?>(period) { null }
    var slip by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.pay), Modifier.weight(1f).semantics { heading() }, style = Type.title)
            RoundButton(Icon.Chart, stringResource(R.string.reports)) { nav.go(Route.Reports) }
            RoundButton(Icon.Gear, stringResource(R.string.pay_rules)) { nav.go(Route.PayRules(job.id)) }
        }
        if (roster.myJobs.size > 1) Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            roster.myJobs.forEach { j -> Pick(j.name, j.id == job.id, dot = Palette.of(j.color, tones.dark)) { jobId = j.id } }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            RoundButton(Icon.Back, stringResource(R.string.period_before)) { day = period.start.minusDays(1) }
            Text("${dayPlain(c, period.start)} – ${dayPlain(c, period.endInclusive)}", style = Type.strong)
            RoundButton(Icon.Next, stringResource(R.string.period_after)) { day = period.endInclusive.plusDays(1) }
        }
        // The hero: what this period brings, filled up by what is already worked.
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Palette.of(Palette.NIGHT, false))) {
            val part = if (all.paidMinutes == 0) 0f else done.paidMinutes / all.paidMinutes.toFloat()
            Canvas(Modifier.matchParentSize()) {
                drawRect(Brush.horizontalGradient(listOf(Color(0xFF55508F), Color(0xFFC66C95), Color(0xFFF6B04A))), size = Size(size.width * part, size.height), alpha = 0.55f)
            }
            Column(Modifier.padding(22.dp), Arrangement.spacedBy(4.dp)) {
                Text(if (paid) stringResource(R.string.expected_estimate) else stringResource(R.string.paid_hours), style = Type.smallStrong, color = Color.White)
                Text(if (paid) money(c, all.net, job.currency) else hours(c, all.paidMinutes), style = Type.huge, color = Color.White, maxLines = 1)
                Text(
                    if (paid) stringResource(R.string.of_worked, hours(c, done.paidMinutes), hours(c, all.paidMinutes), money(c, done.net, job.currency)) else stringResource(R.string.of_worked_2, hours(c, done.paidMinutes), hours(c, all.paidMinutes)),
                    style = Type.strong, color = Color.White,
                )
            }
        }
        if (rules.rate == 0L && !paid) Card(onClick = { nav.go(Route.PayRules(job.id)) }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Glyph(Icon.Pay, 28.dp, tones.act)
                Column(Modifier.weight(1f)) { Text(stringResource(R.string.see_what_youll_earn), style = Type.strong); Quiet(stringResource(R.string.type_your_hourly_rate_overtime_and)) }
                Glyph(Icon.Next, 18.dp, tones.soft)
            }
        }
        if (all.lines.isNotEmpty()) Card {
            all.lines.forEachIndexed { i, line ->
                if (i > 0) Line()
                ListRow(
                    lineName(line), sub = if (line.minutes > 0) hours(c, line.minutes) else null,
                    trailing = { if (paid) Text(money(c, line.amount, job.currency), style = Type.strong, color = if (line.amount < 0) tones.bad else tones.ink) },
                    onClick = if (line.shifts.isNotEmpty()) ({ open = line }) else null,
                )
            }
            if (paid) {
                Line()
                Row(Modifier.fillMaxWidth().padding(4.dp, 12.dp), Arrangement.SpaceBetween) { Text(stringResource(R.string.total_estimate), style = Type.head); Text(money(c, all.net, job.currency), style = Type.head) }
            }
        } else Empty(Icon.Clock, stringResource(R.string.no_shifts_in_this_period), stringResource(R.string.hours_appear_here_as_soon_as))
        if (paid) {
            val real = roster.payslips.firstOrNull { it.jobId == job.id && it.from == period.start }
            Card(onClick = { slip = true }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Glyph(Icon.File, 26.dp, tones.act)
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.compare_with_payslip), style = Type.strong)
                        if (real == null) Quiet(stringResource(R.string.type_what_you_were_paid)) else {
                            val gap = real.amount - all.net
                            Text(
                                when { gap == 0L -> stringResource(R.string.exactly_as_expected); gap < 0 -> stringResource(R.string.less_than_expected, money(c, -gap, job.currency)); else -> stringResource(R.string.more_than_expected, money(c, gap, job.currency)) },
                                style = Type.small, color = if (gap < 0) tones.bad else tones.good,
                            )
                        }
                    }
                }
            }
        }
        Quiet(stringResource(R.string.an_estimate_from_the_times_and), Modifier.padding(4.dp, 4.dp, 4.dp, 20.dp))
    }
    open?.let { line ->
        Sheet({ open = null }) {
            Text(lineName(line), style = Type.title)
            all.shifts.filter { it.id in line.shifts }.forEach { o ->
                ListRow(dayShort(c, o.date), sub = "${o.type.name}, ${span(c, o)}", leading = { Badge(o.type.letter, o.type.color) }, trailing = { Text(hours(c, o.paidMinutes), style = Type.strong) })
            }
        }
    }
    if (slip) {
        val old = roster.payslips.firstOrNull { it.jobId == job.id && it.from == period.start }
        var text by remember { mutableStateOf(old?.let { moneyPlain(it.amount, job.currency) }.orEmpty()) }
        val amount = parseMoney(text, job.currency)
        Ask(stringResource(R.string.what_were_you_paid), "${dayPlain(c, period.start)} – ${dayPlain(c, period.endInclusive)}", stringResource(R.string.save), onClose = { slip = false }, extra = {
            Field(text, stringResource(R.string.amount), number = true, suffix = job.currency, error = if (text.isNotBlank() && amount == null) stringResource(R.string.type_an_amount_such_as_2150) else null) { text = it }
        }) {
            if (text.isBlank() || amount != null) {
                slip = false
                Store.edit { r -> r.copy(payslips = r.payslips.filterNot { it.jobId == job.id && it.from == period.start } + listOfNotNull(amount?.let { Payslip(job.id, period.start, it) })) }
            }
        }
    }
}

@Composable
fun PayRulesPage(data: AppData, jobId: Long) {
    val c = ctx()
    val nav = LocalNav.current
    val roster = data.roster
    val job = roster.job(jobId) ?: return
    val today = LocalDate.now()
    val old = remember { roster.payRules(jobId, today) }
    var rules by remember { mutableStateOf(old) }
    var rate by remember { mutableStateOf(if (old.rate > 0) moneyPlain(old.rate, job.currency) else "") }
    var ask by remember { mutableStateOf(false) }
    val amount = if (rate.isBlank()) 0L else parseMoney(rate, job.currency)
    val next = rules.copy(rate = amount ?: 0)
    val period = next.period.containing(today)
    val example = remember(next) { roster.setPayRules(next.copy(from = null)).let { r -> r.copy(pay = r.pay.filterNot { it.jobId == jobId && it.from != null }) }.payFor(jobId, period.start, period.endInclusive, phoneZone()) }
    val saved = stringResource(R.string.pay_rules_saved)
    fun save(from: LocalDate?) {
        nav.back()
        nav.edit(saved) { r ->
            val base = if (from == null) r.copy(pay = r.pay.filterNot { it.jobId == jobId }) else r
            base.setPayRules(next.copy(from = from))
        }
    }
    val fresh = roster.pay.none { it.jobId == jobId }
    Page(stringResource(R.string.pay_rules), bottom = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), Arrangement.SpaceBetween) {
                Quiet(stringResource(R.string.this_period_with_these_rules)); Text(if (next.rate > 0) money(c, example.net, job.currency) else hours(c, example.paidMinutes), style = Type.strong)
            }
            BigButton(stringResource(R.string.save), Modifier.fillMaxWidth(), Icon.Check, enabled = amount != null) { if (fresh || next == old) save(old.from) else ask = true }
        }
    }) {
        Card {
            Field(rate, stringResource(R.string.hourly_rate), number = true, suffix = job.currency, error = if (amount == null) stringResource(R.string.type_an_amount_such_as_2150) else null) { rate = it }
            Quiet(stringResource(R.string.leave_it_empty_to_count_hours), Modifier.padding(4.dp, 6.dp))
        }
        Heading(stringResource(R.string.overtime))
        Card {
            Toggle(stringResource(R.string.long_days), rules.dailyLimit != null, sub = rules.dailyLimit?.let { stringResource(R.string.after_a_day, hours(c, it), rules.dailyPercent) }) { rules = rules.copy(dailyLimit = if (it) 480 else null) }
            rules.dailyLimit?.let { l ->
                Stepper(stringResource(R.string.after), hours(c, l), onLess = if (l > 60) ({ rules = rules.copy(dailyLimit = l - 30) }) else null, onMore = if (l < 1440) ({ rules = rules.copy(dailyLimit = l + 30) }) else null)
                Percent(rules.dailyPercent, listOf(125, 150, 200)) { rules = rules.copy(dailyPercent = it) }
            }
            Line()
            Toggle(stringResource(R.string.long_weeks), rules.weeklyLimit != null, sub = rules.weeklyLimit?.let { stringResource(R.string.after_a_week, hours(c, it), rules.weeklyPercent) }) { rules = rules.copy(weeklyLimit = if (it) 2400 else null) }
            rules.weeklyLimit?.let { l ->
                Stepper(stringResource(R.string.after), hours(c, l), onLess = if (l > 60) ({ rules = rules.copy(weeklyLimit = l - 60) }) else null, onMore = if (l < 6000) ({ rules = rules.copy(weeklyLimit = l + 60) }) else null)
                Percent(rules.weeklyPercent, listOf(125, 150, 200)) { rules = rules.copy(weeklyPercent = it) }
            }
        }
        Heading(stringResource(R.string.extra_pay))
        Card {
            ExtraKind.entries.forEachIndexed { i, kind ->
                if (i > 0) Line()
                val e = rules.extras.firstOrNull { it.kind == kind }
                fun set(x: Extra?) { rules = rules.copy(extras = rules.extras.filterNot { it.kind == kind } + listOfNotNull(x)) }
                Toggle(when (kind) { ExtraKind.NIGHT -> stringResource(R.string.night); ExtraKind.SATURDAY -> stringResource(R.string.saturday); ExtraKind.SUNDAY -> stringResource(R.string.sunday); ExtraKind.HOLIDAY -> stringResource(R.string.public_holiday) }, e != null, sub = e?.let { x ->
                    val much = x.amount?.let { stringResource(R.string.an_hour, money(c, it, job.currency)) } ?: "+${x.percent}%"
                    if (kind == ExtraKind.NIGHT) "$much, ${span(c, x.start, x.end)}" else much
                }) { set(if (it) Extra(kind, percent = 25) else null) }
                if (e != null) {
                    if (kind == ExtraKind.NIGHT) Row(Modifier.padding(vertical = 6.dp), Arrangement.spacedBy(10.dp)) {
                        TimeBox(stringResource(R.string.from), e.start, Modifier.weight(1f)) { set(e.copy(start = it)) }
                        TimeBox(stringResource(R.string.to), e.end, Modifier.weight(1f)) { set(e.copy(end = it)) }
                    }
                    Picks(listOf(false to stringResource(R.string.percent), true to stringResource(R.string.amount_an_hour)), e.amount != null) { byAmount -> set(if (byAmount) e.copy(percent = null, amount = (next.rate / 10).coerceAtLeast(1)) else e.copy(percent = 25, amount = null)) }
                    if (e.amount == null) Percent(e.percent ?: 0, listOf(10, 25, 50, 100)) { set(e.copy(percent = it)) }
                    else {
                        var text by remember(kind) { mutableStateOf(moneyPlain(e.amount!!, job.currency)) }
                        Field(text, stringResource(R.string.amount_an_hour), number = true, suffix = job.currency) { text = it; parseMoney(it, job.currency)?.let { m -> set(e.copy(amount = m)) } }
                    }
                }
            }
            if (rules.extras.size > 1) {
                Line()
                Toggle(stringResource(R.string.only_the_highest_extra_counts), rules.highestExtraOnly, sub = stringResource(R.string.when_two_fall_on_the_same)) { rules = rules.copy(highestExtraOnly = it) }
            }
        }
        Heading(stringResource(R.string.deductions))
        Card {
            rules.deductions.forEachIndexed { i, d ->
                fun set(x: Deduction?) { rules = rules.copy(deductions = rules.deductions.mapIndexedNotNull { at, y -> if (at == i) x else y }) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Field(d.name, stringResource(R.string.name), Modifier.weight(1f)) { set(d.copy(name = it.take(30))) }
                    var text by remember(i, rules.deductions.size) { mutableStateOf(d.percentX100?.let { (it / 100.0).toString().removeSuffix(".0") } ?: moneyPlain(d.fixed ?: 0, job.currency)) }
                    Field(text, if (d.percentX100 != null) "%" else job.currency, Modifier.width(110.dp), number = true) {
                        text = it
                        if (d.percentX100 != null) it.replace(',', '.').toDoubleOrNull()?.takeIf { p -> p in 0.0..100.0 }?.let { p -> set(d.copy(percentX100 = Math.round(p * 100).toInt())) }
                        else parseMoney(it, job.currency)?.let { m -> set(d.copy(fixed = m)) }
                    }
                    RoundButton(Icon.Close, stringResource(R.string.remove_2, d.name)) { set(null) }
                }
                Spacer(Modifier.height(6.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SoftButton(stringResource(R.string.percent), Modifier.weight(1f), Icon.Plus) { rules = rules.copy(deductions = rules.deductions + Deduction(c.getString(R.string.tax), percentX100 = 1000)) }
                SoftButton(stringResource(R.string.fixed), Modifier.weight(1f), Icon.Plus) { rules = rules.copy(deductions = rules.deductions + Deduction(c.getString(R.string.fee), fixed = 0)) }
            }
            Quiet(stringResource(R.string.percentages_come_off_first_then_fixed), Modifier.padding(4.dp, 8.dp))
        }
        Heading(stringResource(R.string.pay_period))
        Card {
            val p = rules.period
            Picks(listOf(PeriodKind.MONTHLY to stringResource(R.string.widget_month), PeriodKind.TWICE_A_MONTH to stringResource(R.string.twice_a_month), PeriodKind.TWO_WEEKS to stringResource(R.string.two_weeks), PeriodKind.WEEKLY to stringResource(R.string.week)), p.kind) {
                rules = rules.copy(period = p.copy(kind = it, anchor = if (it == PeriodKind.TWO_WEEKS) p.anchor ?: weekOf(today, p.weekStart) else p.anchor))
            }
            when (p.kind) {
                PeriodKind.MONTHLY -> Stepper(stringResource(R.string.starts_on_day), p.day.toString(), onLess = if (p.day > 1) ({ rules = rules.copy(period = p.copy(day = p.day - 1)) }) else null, onMore = if (p.day < 31) ({ rules = rules.copy(period = p.copy(day = p.day + 1)) }) else null)
                PeriodKind.TWO_WEEKS -> DateBox(stringResource(R.string.a_period_starts_on), p.anchor ?: today, Modifier.fillMaxWidth()) { rules = rules.copy(period = p.copy(anchor = it)) }
                else -> Unit
            }
            Quiet(stringResource(R.string.the_working_week_starts_on), Modifier.padding(4.dp, 10.dp, 4.dp, 0.dp))
            Picks(weekdays(1).map { it.value to weekdayLetter(c, it) }, p.weekStart) { rules = rules.copy(period = p.copy(weekStart = it)) }
        }
    }
    if (ask) {
        var from by remember { mutableStateOf(period.start) }
        var always by remember { mutableStateOf(false) }
        Ask(stringResource(R.string.from_when), stringResource(R.string.earlier_pay_keeps_its_old_rules), stringResource(R.string.save), onClose = { ask = false }, extra = {
            Picks(listOf(false to stringResource(R.string.from_a_date), true to stringResource(R.string.for_all_time)), always) { always = it }
            if (!always) DateBox(stringResource(R.string.starts_on), from, Modifier.fillMaxWidth()) { from = it }
        }) { ask = false; save(if (always) null else from) }
    }
}

@Composable
private fun Percent(value: Int, choices: List<Int>, onPick: (Int) -> Unit) = Row(
    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
) {
    RoundButton(Icon.Minus, stringResource(R.string.less_2), back = tones.well, enabled = value > 5) { onPick((value - 5).coerceAtLeast(5)) }
    (choices + value).distinct().sorted().forEach { p -> Pick("$p%", p == value) { onPick(p) } }
    RoundButton(Icon.Plus, stringResource(R.string.more_2), back = tones.well, enabled = value < 400) { onPick(value + 5) }
}

/** The range that both the report and its export use. */
object ReportRange {
    var from by mutableStateOf<LocalDate>(LocalDate.now().withDayOfMonth(1))
    var to by mutableStateOf<LocalDate>(YearMonth.now().atEndOfMonth())
    var jobs by mutableStateOf<Set<Long>?>(null)
}

@Composable
fun ReportsPage(data: AppData) {
    val c = ctx()
    val roster = data.roster
    val zone = phoneZone()
    val range = ReportRange
    val today = LocalDate.now()
    val jobs = range.jobs?.filter { id -> roster.myJobs.any { it.id == id } }?.takeIf { it.isNotEmpty() } ?: roster.myJobs.map { it.id }
    val rep = remember(roster, jobs, range.from, range.to) { roster.report(jobs, range.from, range.to, zone) }
    val pays = remember(roster, jobs, range.from, range.to) { jobs.map { it to roster.payFor(it, range.from, range.to, zone) } }
    Page(stringResource(R.string.reports), bottom = {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigButton(stringResource(R.string.pdf), Modifier.weight(1f), Icon.File, enabled = rep.shifts > 0) { Exports.timesheet(c, roster, jobs, range.from, range.to) }
            BigButton(stringResource(R.string.csv), Modifier.weight(1f), Icon.Grid, enabled = rep.shifts > 0) { Exports.csv(c, roster, jobs, range.from, range.to, pay = true) }
        }
    }) {
        Picks(
            listOf(0 to stringResource(R.string.this_month), 1 to stringResource(R.string.last_month), 2 to stringResource(R.string.this_year)),
            when { range.from == today.withDayOfMonth(1) && range.to == YearMonth.from(today).atEndOfMonth() -> 0; range.from == today.withDayOfMonth(1).minusMonths(1) && range.to == today.withDayOfMonth(1).minusDays(1) -> 1; range.from == today.withDayOfYear(1) && range.to == LocalDate.of(today.year, 12, 31) -> 2; else -> 9 },
        ) {
            when (it) {
                0 -> { range.from = today.withDayOfMonth(1); range.to = YearMonth.from(today).atEndOfMonth() }
                1 -> { range.from = today.withDayOfMonth(1).minusMonths(1); range.to = today.withDayOfMonth(1).minusDays(1) }
                2 -> { range.from = today.withDayOfYear(1); range.to = LocalDate.of(today.year, 12, 31) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateBox(stringResource(R.string.from), range.from, Modifier.weight(1f)) { range.from = it; if (range.to.isBefore(it)) range.to = it }
            DateBox(stringResource(R.string.to), range.to, Modifier.weight(1f)) { range.to = it; if (range.from.isAfter(it)) range.from = it }
        }
        if (roster.myJobs.size > 1) Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            roster.myJobs.forEach { j -> Pick(j.name, j.id in jobs, dot = Palette.of(j.color, tones.dark)) { range.jobs = if (j.id in jobs) (jobs - j.id).toSet() else (jobs + j.id).toSet() } }
        }
        if (rep.shifts == 0) Empty(Icon.Chart, stringResource(R.string.no_shifts_in_these_dates), stringResource(R.string.choose_other_dates_or_fill_in))
        else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Figure(hours(c, rep.minutes), stringResource(R.string.paid_hours_2), Modifier.weight(1f)); Figure(rep.shifts.toString(), stringResource(R.string.shifts), Modifier.weight(1f)) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Figure(rep.nights.toString(), stringResource(R.string.nights), Modifier.weight(1f)); Figure(rep.weekendDays.toString(), stringResource(R.string.weekend_days), Modifier.weight(1f)); Figure(rep.daysOff.toString(), stringResource(R.string.days_off), Modifier.weight(1f)) }
            if (rep.leaveDays + rep.sickDays > 0) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Figure(rep.leaveDays.toString(), stringResource(R.string.leave_days), Modifier.weight(1f)); Figure(rep.sickDays.toString(), stringResource(R.string.sick_days), Modifier.weight(1f)) }
            Card {
                Text(stringResource(R.string.by_shift), style = Type.head)
                val most = rep.byType.maxOf { it.second }
                rep.byType.forEach { (type, count) ->
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Badge(type.letter, type.color, size = 36.dp)
                        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                            Text(type.name, style = Type.smallStrong)
                            Box(Modifier.fillMaxWidth(count / most.toFloat()).height(10.dp).clip(CircleShape).background(Palette.of(type.color, tones.dark)))
                        }
                        Text(count.toString(), style = Type.strong)
                    }
                }
            }
            pays.filter { it.second.gross > 0 }.forEach { (id, pay) ->
                val job = roster.job(id) ?: return@forEach
                Card {
                    Text(if (pays.size > 1) stringResource(R.string.pay_2, job.name) else stringResource(R.string.pay), style = Type.head)
                    pay.lines.forEach { l -> Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.SpaceBetween) { Text(lineName(l) + if (l.minutes > 0) "  ${hours(c, l.minutes)}" else "", Modifier.weight(1f)); Text(money(c, l.amount, job.currency), style = Type.strong) } }
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.SpaceBetween) { Text(stringResource(R.string.total_estimate), style = Type.head); Text(money(c, pay.net, job.currency), style = Type.head) }
                }
            }
        }
    }
}

@Composable
private fun Figure(value: String, label: String, modifier: Modifier) = Column(modifier.clip(RoundedCornerShape(20.dp)).background(tones.card).padding(16.dp).semantics(mergeDescendants = true) {}) {
    Text(value, style = Type.title, maxLines = 1); Quiet(label)
}
