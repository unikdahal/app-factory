package com.inkfernstudio.shiftcalendar.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.inkfernstudio.shiftcalendar.R
import com.inkfernstudio.shiftcalendar.alarm.Planner
import com.inkfernstudio.shiftcalendar.data.Store
import com.inkfernstudio.shiftcalendar.domain.Occurrence
import com.inkfernstudio.shiftcalendar.domain.Reason
import com.inkfernstudio.shiftcalendar.domain.Roster
import com.inkfernstudio.shiftcalendar.domain.nextShift
import com.inkfernstudio.shiftcalendar.domain.occurrences
import com.inkfernstudio.shiftcalendar.domain.weekOf
import com.inkfernstudio.shiftcalendar.ui.Palette
import com.inkfernstudio.shiftcalendar.ui.clock
import com.inkfernstudio.shiftcalendar.ui.dayShort
import com.inkfernstudio.shiftcalendar.ui.describe
import com.inkfernstudio.shiftcalendar.ui.monthYear
import com.inkfernstudio.shiftcalendar.ui.phoneZone
import com.inkfernstudio.shiftcalendar.ui.span
import com.inkfernstudio.shiftcalendar.ui.weekdayLetter
import com.inkfernstudio.shiftcalendar.ui.weekdays
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime

/** The three home screen widgets. No ads here, ever. */
object Widgets {
    fun update(context: Context) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        listOf(NextShiftWidget::class.java, WeekWidget::class.java, MonthWidget::class.java).forEach { kind ->
            val ids = manager.getAppWidgetIds(ComponentName(context, kind))
            if (ids.isNotEmpty()) context.sendBroadcast(Intent(context, kind).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids))
        }
    }

    fun dark(context: Context) = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    /** The jobs the user wants to see on the home screen. */
    fun jobs(roster: Roster): List<Long> = roster.myJobs.map { it.id }.let { all -> Store.now.settings.widgetJob?.takeIf { it in all }?.let(::listOf) ?: all }

    /** The day's shift for a small cell: what works comes first. */
    fun main(list: List<Occurrence>): Occurrence? = list.firstOrNull { it.works } ?: list.firstOrNull()

    fun cell(context: Context, roster: Roster, date: LocalDate, list: List<Occurrence>, layout: Int, today: LocalDate, inMonth: Boolean = true): RemoteViews {
        val dark = dark(context)
        val jobs = jobs(roster)
        val reason = jobs.firstNotNullOfOrNull { roster.change(it, date)?.reason?.takeIf { r -> r == Reason.LEAVE || r == Reason.SICK } }
        val main = main(list)
        val color = if (reason == Reason.LEAVE) Palette.LEAVE else if (reason == Reason.SICK) 7 else main?.type?.color
        return RemoteViews(context.packageName, layout).apply {
            setInt(R.id.cell_back, "setColorFilter", (color?.let { Palette.of(it, dark) }?.toArgb()) ?: context.getColor(R.color.widget_line))
            setInt(R.id.cell_back, "setImageAlpha", if (inMonth) 255 else 90)
            val ink = color?.let { Palette.on(it, dark).toArgb() } ?: context.getColor(R.color.widget_soft)
            setTextViewText(R.id.cell_day, date.dayOfMonth.toString())
            setTextColor(R.id.cell_day, ink)
            setTextViewText(R.id.cell_letter, if (reason == Reason.LEAVE) "–" else if (reason == Reason.SICK) "+" else main?.type?.letter.orEmpty())
            setTextColor(R.id.cell_letter, ink)
            setViewVisibility(R.id.cell_today, if (date == today) View.VISIBLE else View.GONE)
            setContentDescription(R.id.cell, describe(context, roster, jobs, date, list))
            setOnClickPendingIntent(R.id.cell, Planner.open(context, date))
        }
    }

    /** The next moment a widget has something new to say: midnight, or a shift that starts or ends. */
    fun wakeLater(context: Context) {
        val now = ZonedDateTime.now()
        val next = Store.now.roster.nextShift(now, jobs(Store.now.roster))
        val at = listOfNotNull(now.toLocalDate().plusDays(1).atStartOfDay(now.zone), next.current?.end, next.next?.start).filter { it.isAfter(now) }.min()
        val intent = PendingIntent.getBroadcast(
            context, 0, Intent(context, NextShiftWidget::class.java).setAction(TICK), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        context.getSystemService(AlarmManager::class.java).set(AlarmManager.RTC, at.toInstant().toEpochMilli() + 1_000, intent)
    }

    const val TICK = "com.inkfernstudio.shiftcalendar.TICK"
}

abstract class ShiftWidget : AppWidgetProvider() {
    abstract fun draw(context: Context, options: Bundle): RemoteViews

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Widgets.TICK) Widgets.update(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (!Store.open(context)) return
        ids.forEach { manager.updateAppWidget(it, draw(context, manager.getAppWidgetOptions(it))) }
        Widgets.wakeLater(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        if (Store.open(context)) manager.updateAppWidget(id, draw(context, options))
    }
}

class NextShiftWidget : ShiftWidget() {
    override fun draw(context: Context, options: Bundle): RemoteViews {
        val now = ZonedDateTime.now()
        val next = Store.now.roster.nextShift(now, Widgets.jobs(Store.now.roster))
        val o = next.current ?: next.next
        val dark = Widgets.dark(context)
        return RemoteViews(context.packageName, R.layout.widget_next).apply {
            val color = o?.type?.color ?: Palette.OFF
            val ink = Palette.on(color, dark).toArgb()
            setInt(R.id.next_back, "setColorFilter", Palette.of(color, dark).toArgb())
            listOf(R.id.next_when, R.id.next_name, R.id.next_time, R.id.next_alarm).forEach { setTextColor(it, ink) }
            if (o == null) {
                setTextViewText(R.id.next_when, "")
                setTextViewText(R.id.next_name, context.getString(R.string.no_shifts_planned))
                setTextViewText(R.id.next_time, context.getString(R.string.tap_to_fill_in_your_days))
                setViewVisibility(R.id.next_alarm, View.GONE)
            } else {
                val day = when (o.date) { now.toLocalDate() -> context.getString(R.string.today); now.toLocalDate().plusDays(1) -> context.getString(R.string.tomorrow); else -> dayShort(context, o.date) }
                setTextViewText(R.id.next_when, if (next.current != null) context.getString(R.string.working_now) else day)
                setTextViewText(R.id.next_name, o.type.name)
                setTextViewText(R.id.next_time, span(context, o))
                val wake = o.alarm.wake?.takeIf { next.current == null }?.let { o.start.minusMinutes(it.toLong()) }
                setViewVisibility(R.id.next_alarm, if (wake != null) View.VISIBLE else View.GONE)
                if (wake != null) setTextViewText(R.id.next_alarm, context.getString(R.string.alarm_2, clock(context, wake.toInstant().toEpochMilli())))
            }
            setOnClickPendingIntent(R.id.next, Planner.open(context, o?.date ?: now.toLocalDate()))
        }
    }
}

class WeekWidget : ShiftWidget() {
    override fun draw(context: Context, options: Bundle): RemoteViews {
        val roster = Store.now.roster
        val today = LocalDate.now()
        val shifts = roster.occurrences(Widgets.jobs(roster), today, today.plusDays(6), phoneZone()).groupBy { it.date }
        return RemoteViews(context.packageName, R.layout.widget_week).apply {
            removeAllViews(R.id.week_row)
            repeat(7) { i ->
                val d = today.plusDays(i.toLong())
                val cell = Widgets.cell(context, roster, d, shifts[d].orEmpty(), R.layout.widget_week_cell, today)
                cell.setTextViewText(R.id.cell_name, weekdayLetter(context, d.dayOfWeek))
                addView(R.id.week_row, cell)
            }
        }
    }
}

class MonthWidget : ShiftWidget() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == MOVE) {
            val prefs = context.getSharedPreferences("widget", Context.MODE_PRIVATE)
            val by = intent.getIntExtra("by", 0)
            prefs.edit().putInt("month", if (by == 0) 0 else (prefs.getInt("month", 0) + by).coerceIn(-24, 24)).apply()
            Widgets.update(context)
        } else super.onReceive(context, intent)
    }

    override fun draw(context: Context, options: Bundle): RemoteViews {
        val data = Store.now
        val roster = data.roster
        val today = LocalDate.now()
        val month = YearMonth.from(today).plusMonths(context.getSharedPreferences("widget", Context.MODE_PRIVATE).getInt("month", 0).toLong())
        val first = weekOf(month.atDay(1), data.settings.weekStart)
        val shifts = roster.occurrences(Widgets.jobs(roster), first, first.plusDays(41), phoneZone()).groupBy { it.date }
        fun move(by: Int) = PendingIntent.getBroadcast(context, 10 + by, Intent(context, MonthWidget::class.java).setAction(MOVE).putExtra("by", by), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return RemoteViews(context.packageName, R.layout.widget_month).apply {
            setTextViewText(R.id.month_title, monthYear(context, month.atDay(1)).replaceFirstChar { it.uppercase() })
            setOnClickPendingIntent(R.id.month_title, move(0))
            setOnClickPendingIntent(R.id.month_back, move(-1))
            setOnClickPendingIntent(R.id.month_next, move(1))
            removeAllViews(R.id.month_rows)
            val names = RemoteViews(context.packageName, R.layout.widget_row_names)
            weekdays(data.settings.weekStart).forEach { d -> names.addView(R.id.names_row, RemoteViews(context.packageName, R.layout.widget_name).apply { setTextViewText(R.id.name, weekdayLetter(context, d)) }) }
            addView(R.id.month_rows, names)
            repeat(6) { row ->
                val start = first.plusDays(row * 7L)
                if (row > 3 && YearMonth.from(start) != month) return@repeat
                val line = RemoteViews(context.packageName, R.layout.widget_row)
                repeat(7) { i -> start.plusDays(i.toLong()).let { d -> line.addView(R.id.row, Widgets.cell(context, roster, d, shifts[d].orEmpty(), R.layout.widget_month_cell, today, YearMonth.from(d) == month)) } }
                addView(R.id.month_rows, line)
            }
        }
    }

    private companion object { const val MOVE = "com.inkfernstudio.shiftcalendar.MOVE" }
}
