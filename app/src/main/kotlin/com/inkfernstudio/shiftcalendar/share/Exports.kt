package com.inkfernstudio.shiftcalendar.share

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.inkfernstudio.shiftcalendar.Ads
import com.inkfernstudio.shiftcalendar.R
import com.inkfernstudio.shiftcalendar.domain.Kind
import com.inkfernstudio.shiftcalendar.domain.LineKind
import com.inkfernstudio.shiftcalendar.domain.PayLine
import com.inkfernstudio.shiftcalendar.domain.Reason
import com.inkfernstudio.shiftcalendar.domain.Roster
import com.inkfernstudio.shiftcalendar.domain.days
import com.inkfernstudio.shiftcalendar.domain.occurrences
import com.inkfernstudio.shiftcalendar.domain.payFor
import com.inkfernstudio.shiftcalendar.domain.payRules
import com.inkfernstudio.shiftcalendar.domain.weekOf
import com.inkfernstudio.shiftcalendar.domain.writeCsv
import com.inkfernstudio.shiftcalendar.domain.writeIcs
import com.inkfernstudio.shiftcalendar.domain.writeShared
import com.inkfernstudio.shiftcalendar.ui.Palette
import com.inkfernstudio.shiftcalendar.ui.clock
import com.inkfernstudio.shiftcalendar.ui.dayShort
import com.inkfernstudio.shiftcalendar.ui.dayYear
import com.inkfernstudio.shiftcalendar.ui.hours
import com.inkfernstudio.shiftcalendar.ui.is24
import com.inkfernstudio.shiftcalendar.ui.money
import com.inkfernstudio.shiftcalendar.ui.moneyPlain
import com.inkfernstudio.shiftcalendar.ui.monthYear
import com.inkfernstudio.shiftcalendar.ui.phoneZone
import com.inkfernstudio.shiftcalendar.ui.span
import com.inkfernstudio.shiftcalendar.ui.weekdayLetter
import com.inkfernstudio.shiftcalendar.ui.weekdays
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Files that leave the app. Each is made in the cache folder and handed to the share sheet. */
object Exports {
    private const val INK = 0xFF17203A.toInt()
    private const val SOFT = 0xFF566079.toInt()

    private fun file(c: Context, name: String): File {
        val folder = File(c.cacheDir, "shared").apply { mkdirs() }
        folder.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 24 * 60 * 60_000L }?.forEach { it.delete() }
        return File(folder, name)
    }

    private fun send(c: Context, file: File, type: String) {
        val uri = FileProvider.getUriForFile(c, c.packageName + ".files", file)
        val intent = Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        intent.clipData = android.content.ClipData.newRawUri(file.name, uri)
        try {
            c.startActivity(Intent.createChooser(intent, file.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            Ads.exported(c)
        } catch (_: ActivityNotFoundException) {
            android.util.Log.w("Exports", "Nothing on this phone can share a file")
        }
    }

    private fun paint(c: Context, size: Float, color: Int, weight: Int = R.font.atkinson_400, align: Paint.Align = Paint.Align.LEFT) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = ResourcesCompat.getFont(c, weight) ?: Typeface.DEFAULT
        textAlign = align
    }

    /** One month to be read in a chat: large signs, times written out. */
    fun monthPicture(c: Context, roster: Roster, jobs: List<Long>, month: YearMonth, notes: Boolean, weekStart: Int): Bitmap {
        val first = weekOf(month.atDay(1), weekStart)
        val rows = ((ChronoUnit.DAYS.between(first, month.atEndOfMonth()) + 7) / 7).toInt()
        val zone = phoneZone()
        val shifts = roster.occurrences(jobs, month.atDay(1), month.atEndOfMonth(), zone)
        val used = shifts.map { it.type }.distinctBy { it.id }.take(8)
        val said = if (notes) roster.notes.filter { YearMonth.from(it.date) == month }.take(12) else emptyList()
        val side = 44f
        val gap = 10f
        val cell = (1080 - side * 2 - gap * 6) / 7
        val tall = 150f
        val top = 210f
        val legend = top + rows * (tall + gap) + 30
        val lines = (used.size + 1) / 2
        val height = (legend + lines * 58 + (if (said.isEmpty()) 0 else 30 + said.size * 44) + 40).toInt()
        val image = Bitmap.createBitmap(1080, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(image)
        canvas.drawColor(0xFFEEF2F6.toInt())
        val sky = Paint().apply { shader = LinearGradient(0f, 0f, 1080f, 0f, intArrayOf(0xFF343A86.toInt(), 0xFFF6B04A.toInt(), 0xFF7CC4EC.toInt(), 0xFFE8879B.toInt(), 0xFF343A86.toInt()), null, Shader.TileMode.CLAMP) }
        canvas.drawRect(0f, 0f, 1080f, 14f, sky)
        canvas.drawText(monthYear(c, month.atDay(1)).replaceFirstChar { it.uppercase() }, side, 104f, paint(c, 64f, INK, R.font.atkinson_800))
        val name = jobs.singleOrNull()?.let { roster.job(it)?.name }
        if (name != null) canvas.drawText(name, 1080 - side, 100f, paint(c, 34f, SOFT, R.font.atkinson_600, Paint.Align.RIGHT))
        weekdays(weekStart).forEachIndexed { i, d -> canvas.drawText(weekdayLetter(c, d), side + i * (cell + gap) + cell / 2, 180f, paint(c, 30f, SOFT, R.font.atkinson_600, Paint.Align.CENTER)) }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        for (date in days(month.atDay(1), month.atEndOfMonth())) {
            val at = ChronoUnit.DAYS.between(first, date).toInt()
            val x = side + at % 7 * (cell + gap)
            val y = top + at / 7 * (tall + gap)
            val list = shifts.filter { it.date == date }
            val main = list.firstOrNull { it.works } ?: list.firstOrNull()
            // Why someone is off stays private: leave and sick look like any day off.
            val away = main == null && jobs.any { roster.change(it, date)?.reason in listOf(Reason.LEAVE, Reason.SICK) }
            val color = main?.type?.color ?: if (away) Palette.OFF else null
            fill.color = color?.let { Palette.of(it, false).toArgb() } ?: 0xFFFFFFFF.toInt()
            canvas.drawRoundRect(RectF(x, y, x + cell, y + tall), 22f, 22f, fill)
            val ink = color?.let { Palette.on(it, false).toArgb() } ?: SOFT
            canvas.drawText(date.dayOfMonth.toString(), x + 14, y + 36, paint(c, 27f, ink, R.font.atkinson_600))
            if (main != null) {
                val sign = list.filter { it.works }.take(2).joinToString("·") { it.type.letter }.ifEmpty { main.type.letter }
                canvas.drawText(sign, x + cell / 2, y + 92, paint(c, if (sign.length > 2) 38f else 50f, ink, R.font.atkinson_800, Paint.Align.CENTER))
                if (main.works) canvas.drawText(shortTime(c, main.startMinute) + "–" + shortTime(c, main.endMinute), x + cell / 2, y + 130, fit(paint(c, 25f, ink, R.font.atkinson_600, Paint.Align.CENTER), shortTime(c, main.startMinute) + "–" + shortTime(c, main.endMinute), cell - 10))
            }
        }
        used.forEachIndexed { i, type ->
            val x = side + i % 2 * 500
            val y = legend + i / 2 * 58
            fill.color = Palette.of(type.color, false).toArgb()
            canvas.drawRoundRect(RectF(x, y, x + 44, y + 44), 12f, 12f, fill)
            canvas.drawText(type.letter, x + 22, y + 31, paint(c, if (type.letter.length > 1) 20f else 26f, Palette.on(type.color, false).toArgb(), R.font.atkinson_800, Paint.Align.CENTER))
            val v = type.at(month.atDay(1))
            val p = paint(c, 28f, INK)
            canvas.drawText(TextUtils.ellipsize(type.name + if (type.kind == Kind.OFF) "" else "  ${span(c, v.start, v.end)}", p, 420f, TextUtils.TruncateAt.END).toString(), x + 58, y + 32, p)
        }
        said.forEachIndexed { i, n ->
            val p = paint(c, 27f, INK)
            canvas.drawText(TextUtils.ellipsize("${dayShort(c, n.date)}: ${n.text.replace('\n', ' ')}", p, 990f, TextUtils.TruncateAt.END).toString(), side, legend + lines * 58 + 50 + i * 44, p)
        }
        return image
    }

    private fun shortTime(c: Context, minute: Int) = clock(c, minute).replace(" ", "").removePrefix("0").let { if (it.startsWith(":")) "0$it" else it }.replace(":00", if (is24(c)) ":00" else "")

    private fun fit(p: TextPaint, text: String, width: Float): TextPaint = p.apply { while (measureText(text) > width && textSize > 14f) textSize -= 1f }

    fun sharePicture(c: Context, image: Bitmap, month: YearMonth) {
        val file = file(c, "roster-$month.png")
        file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        send(c, file, "image/png")
    }

    /** The same month on an A4 page. */
    fun monthPdf(c: Context, image: Bitmap, month: YearMonth) {
        val pdf = PdfDocument()
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val scale = minOf(535f / image.width, 782f / image.height)
        page.canvas.drawBitmap(image, null, RectF(30f, 30f, 30 + image.width * scale, 30 + image.height * scale), Paint(Paint.FILTER_BITMAP_FLAG))
        pdf.finishPage(page)
        save(c, pdf, "roster-$month.pdf")
    }

    private fun save(c: Context, pdf: PdfDocument, name: String) {
        val file = file(c, name)
        file.outputStream().use { pdf.writeTo(it) }
        pdf.close()
        send(c, file, "application/pdf")
    }

    /** Every shift with its hours, then the pay lines, on as many A4 pages as it takes. */
    fun timesheet(c: Context, roster: Roster, jobs: List<Long>, from: LocalDate, to: LocalDate) {
        val zone = phoneZone()
        val pdf = PdfDocument()
        var number = 0
        var page: PdfDocument.Page? = null
        var y = 0f
        val body = paint(c, 10.5f, INK)
        val bold = paint(c, 10.5f, INK, R.font.atkinson_800)
        val soft = paint(c, 9f, SOFT)
        fun next(): Canvas {
            page?.let(pdf::finishPage)
            number++
            val p = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, number).create())
            page = p
            p.canvas.drawText(number.toString(), 550f, 815f, soft)
            y = 50f
            return p.canvas
        }
        var canvas = next()
        fun room(need: Float) { if (y + need > 790) canvas = next() }
        fun row(cells: List<Pair<Float, String>>, p: TextPaint, right: String? = null) {
            room(18f)
            cells.forEachIndexed { i, (x, text) ->
                val width = (cells.getOrNull(i + 1)?.first ?: 480f) - x - 8
                canvas.drawText(TextUtils.ellipsize(text, p, width, TextUtils.TruncateAt.END).toString(), x, y, p)
            }
            if (right != null) canvas.drawText(right, 555 - p.measureText(right), y, p)
            y += 17
        }
        canvas.drawText(c.getString(R.string.timesheet), 40f, y, paint(c, 22f, INK, R.font.atkinson_800))
        y += 20
        canvas.drawText("${dayYear(c, from)} – ${dayYear(c, to)}", 40f, y, body)
        y += 28
        for (id in jobs) {
            val job = roster.job(id) ?: continue
            val list = roster.occurrences(listOf(id), from, to, zone).filter { it.works }
            if (list.isEmpty()) continue
            room(70f)
            canvas.drawText(job.name, 40f, y, paint(c, 15f, INK, R.font.atkinson_800))
            y += 20
            row(listOf(40f to c.getString(R.string.date), 150f to c.getString(R.string.shift), 300f to c.getString(R.string.times), 410f to c.getString(R.string.pause_label)), soft, c.getString(R.string.paid_hours))
            list.forEach { o -> row(listOf(40f to dayShort(c, o.date), 150f to o.type.name, 300f to span(c, o), 410f to hours(c, o.breakMinutes)), body, hours(c, o.paidMinutes)) }
            row(listOf(40f to c.getString(R.string.total)), bold, hours(c, list.sumOf { it.paidMinutes }))
            val pay = roster.payFor(id, from, to, zone)
            if (pay.gross > 0) {
                y += 8
                pay.lines.forEach { l -> row(listOf(40f to payName(c, l), 300f to if (l.minutes > 0) hours(c, l.minutes) else ""), body, money(c, l.amount, job.currency)) }
                row(listOf(40f to c.getString(R.string.total_estimate)), bold, money(c, pay.net, job.currency))
            }
            y += 22
        }
        page?.let(pdf::finishPage)
        save(c, pdf, "timesheet-$from-$to.pdf")
    }

    private fun payName(c: Context, line: PayLine): String = when (line.kind) {
        LineKind.NORMAL -> c.getString(R.string.normal_hours)
        LineKind.DAILY_OVERTIME -> c.getString(R.string.overtime_long_days)
        LineKind.WEEKLY_OVERTIME -> c.getString(R.string.overtime_long_weeks)
        LineKind.NIGHT -> c.getString(R.string.night_extra)
        LineKind.SATURDAY -> c.getString(R.string.saturday_extra)
        LineKind.SUNDAY -> c.getString(R.string.sunday_extra)
        LineKind.HOLIDAY -> c.getString(R.string.holiday_extra)
        LineKind.DEDUCTION -> line.name.ifBlank { c.getString(R.string.deduction) }
    }

    fun csv(c: Context, roster: Roster, jobs: List<Long>, from: LocalDate, to: LocalDate, pay: Boolean) {
        val zone = phoneZone()
        val header = listOf(c.getString(R.string.date), c.getString(R.string.job), c.getString(R.string.shift), c.getString(R.string.start), c.getString(R.string.end), c.getString(R.string.break_minutes), c.getString(R.string.paid_minutes)) + if (pay) listOf(c.getString(R.string.pay_before_overtime_and_deductions), c.getString(R.string.currency)) else emptyList()
        val rows = roster.occurrences(jobs, from, to, zone).filter { it.works }.map { o ->
            listOf(o.date.toString(), o.job.name, o.type.name, "%02d:%02d".format(java.util.Locale.ROOT, o.startMinute / 60, o.startMinute % 60), "%02d:%02d".format(java.util.Locale.ROOT, o.endMinute / 60 % 24, o.endMinute % 60), o.breakMinutes.toString(), o.paidMinutes.toString()) +
                if (pay) listOf(moneyPlain(Math.round(o.paidMinutes / 60.0 * (o.type.at(o.date).rate ?: roster.payRules(o.job.id, o.date).rate)), o.job.currency), o.job.currency) else emptyList()
        }
        val file = file(c, "shifts-$from-$to.csv")
        file.writeText(writeCsv(header, rows))
        send(c, file, "text/csv")
    }

    fun ics(c: Context, roster: Roster, jobs: List<Long>, from: LocalDate, to: LocalDate) {
        val file = file(c, "shifts-$from-$to.ics")
        file.writeText(writeIcs(roster.occurrences(jobs, from, to, phoneZone()), Instant.now()))
        send(c, file, "text/calendar")
    }

    fun rosterFile(c: Context, roster: Roster, jobId: Long, name: String, from: LocalDate, to: LocalDate) {
        val file = file(c, "roster-$from.shiftroster")
        file.writeText(roster.writeShared(jobId, name, from, to, phoneZone(), Instant.now()))
        send(c, file, "application/octet-stream")
    }
}
