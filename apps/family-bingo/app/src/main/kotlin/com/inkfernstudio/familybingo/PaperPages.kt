package com.inkfernstudio.familybingo

import android.app.Activity
import android.content.Context
import android.graphics.Canvas as PageCanvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.inkfernstudio.familybingo.logic.Chance
import com.inkfernstudio.familybingo.logic.FREE
import com.inkfernstudio.familybingo.logic.Hand
import com.inkfernstudio.familybingo.logic.Kind
import com.inkfernstudio.familybingo.logic.Prize
import com.inkfernstudio.familybingo.logic.Sheets
import com.inkfernstudio.familybingo.logic.Ticket
import com.inkfernstudio.familybingo.logic.TicketId
import com.inkfernstudio.familybingo.logic.mix
import java.io.FileOutputStream
import java.io.IOException

private fun freshSheet(): Int = Chance(App.freshSeed()).below(TicketId.SHEETS)

// Tickets on this phone, while a person calls

@Composable
fun HandPage(app: App) {
    val hand = app.evening.hand
    var choosing by rememberSaveable { mutableStateOf(false) }
    if (hand == null || choosing) HandSetup(app, { if (hand != null) choosing = false else app.back() }) { choosing = false } else HandOpen(app, hand) { choosing = true }
}

@Composable
private fun HandSetup(app: App, onBack: () -> Unit, onStart: () -> Unit) {
    var kind by rememberSaveable { mutableStateOf(Kind.NINETY) }
    var count by rememberSaveable { mutableIntStateOf(1) }
    ScrollPage(stringResource(R.string.hand_title), onBack) {
        Text(stringResource(R.string.hand_how), color = table.thread, style = Type.body)
        Sheet(stringResource(R.string.which_game)) {
            Choices { for (one in listOf(Kind.NINETY, Kind.SEVENTY_FIVE)) Choice(kind == one, { kind = one }) { Text(nameOf(one), style = Type.strong) } }
        }
        Sheet(stringResource(R.string.setup_tickets)) {
            Choices { for (n in 1..Sheets.SIZE) Choice(count == n, { count = n }) { Text(n.toString(), style = Type.title) } }
        }
        PatchButton(stringResource(R.string.hand_deal), Modifier.fillMaxWidth(), icon = Icon.TICKET) {
            val sheet = freshSheet()
            app.save(app.evening.copy(hand = Hand(kind, List(count) { TicketId(sheet, it) })))
            onStart()
        }
    }
}

@Composable
private fun HandOpen(app: App, hand: Hand, onNew: () -> Unit) {
    KeepAwake()
    val look = table
    val done = Prize.usual(hand.kind).associateWith { prize -> hand.ids.indices.minOf { prize.toGo(hand.ids[it].ticket(hand.kind), hand.marks[it]) } }
    ScrollPage(
        stringResource(R.string.hand_title), { app.back() },
        actions = { RoundPatch(Icon.UNDO, stringResource(R.string.undo)) { app.save(app.evening.copy(hand = hand.undo())) } },
    ) {
        Row(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(8.dp)) {
            for ((prize, left) in done) Column(
                Modifier.weight(1f).patch(look, if (left == 0) look.gold else look.patch, look.thread.copy(alpha = .5f), lift = 0.dp).padding(horizontal = 6.dp, vertical = 10.dp),
                Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally,
            ) {
                val ink = if (left == 0) look.print else look.thread
                PrizeArt(prize, Modifier.size(44.dp, 20.dp), if (left == 0) look.print else look.gold, ink.copy(alpha = .25f))
                Text(nameOf(prize), color = ink, style = Type.small, textAlign = TextAlign.Center, minLines = 2)
                Text(if (left == 0) stringResource(R.string.done) else stringResource(R.string.to_go, left), color = ink, style = Type.small, textAlign = TextAlign.Center)
            }
        }
        hand.ids.forEachIndexed { i, id ->
            TicketPaper(id.ticket(hand.kind), hand.marks[i], stamping(app), code = id.code, tall = if (hand.kind == Kind.NINETY) 58.dp else 60.dp) { number ->
                app.save(app.evening.copy(hand = hand.toggle(i, number)))
            }
        }
        Text(stringResource(R.string.hand_tip), color = look.thread.copy(alpha = .9f), style = Type.small)
        PatchButton(stringResource(R.string.hand_wipe), Modifier.fillMaxWidth(), bright = false) { app.save(app.evening.copy(hand = hand.wipe())) }
        PatchButton(stringResource(R.string.hand_new), Modifier.fillMaxWidth(), bright = false, icon = Icon.TICKET, onTap = onNew)
    }
}

// Tickets for the printer

@Composable
fun PrintPage(app: App) {
    val look = table
    val activity = LocalActivity.current
    var kind by rememberSaveable { mutableStateOf(app.evening.calling?.kind ?: Kind.NINETY) }
    var pages by rememberSaveable { mutableIntStateOf(1) }
    var first by rememberSaveable { mutableIntStateOf(freshSheet()) }
    var problem by remember { mutableStateOf(false) }
    val title = stringResource(if (kind == Kind.NINETY) R.string.paper_tambola else R.string.paper_bingo)
    val job = stringResource(R.string.paper_job)
    val foot = stringResource(R.string.paper_foot)
    ScrollPage(stringResource(R.string.print_title), { app.back() }, 920.dp) {
        TwoSides(
            first = {
                Sheet(stringResource(R.string.which_game)) {
                    Choices { for (one in listOf(Kind.NINETY, Kind.SEVENTY_FIVE)) Choice(kind == one, { kind = one }) { Text(nameOf(one), style = Type.strong) } }
                    Stepper(stringResource(R.string.pages), pages.toString(), pages > 1, pages < 30) { pages += it }
                    Note(stringResource(R.string.print_count, pages * Sheets.SIZE))
                }
                PatchButton(stringResource(R.string.print_now), Modifier.fillMaxWidth(), icon = Icon.PRINT) {
                    val sheets = List(pages) { sheetAfter(first, it) }
                    problem = activity == null || !print(activity, job, TicketPrinter(activity, kind, sheets, title, foot))
                }
                if (problem) Text(stringResource(R.string.print_problem), color = look.gold, style = Type.strong)
                PatchButton(stringResource(R.string.print_other), Modifier.fillMaxWidth(), bright = false, icon = Icon.TICKET) { first = freshSheet() }
                Text(stringResource(R.string.print_how), color = look.thread, style = Type.body)
            },
            second = {
                Column(Modifier.widthIn(max = 460.dp).fillMaxWidth().align(Alignment.CenterHorizontally).paper(look, lift = 5.dp).padding(14.dp), Arrangement.spacedBy(10.dp)) {
                    Text(title, Modifier.fillMaxWidth(), color = look.print, style = Type.title, textAlign = TextAlign.Center)
                    val tickets = Sheets.tickets(kind, first)
                    val rows = if (kind == Kind.NINETY) tickets.map { listOf(it) } else tickets.chunked(2)
                    rows.forEachIndexed { r, row ->
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                            row.forEachIndexed { c, ticket ->
                                TicketPaper(ticket, emptySet(), stamping(app), Modifier.weight(1f), code = TicketId(first, r * row.size + c).code, tall = if (kind == Kind.NINETY) 24.dp else 25.dp)
                            }
                        }
                    }
                }
            },
        )
    }
}

/** Pages after the first follow from it, so one print job never repeats a ticket. */
private fun sheetAfter(first: Int, page: Int): Int = if (page == 0) first else Chance(mix(first.toLong(), page.toLong())).below(TicketId.SHEETS)

private fun print(activity: Activity, job: String, adapter: PrintDocumentAdapter): Boolean {
    val manager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
    return try {
        manager.print(job, adapter, PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).setMinMargins(PrintAttributes.Margins(300, 300, 300, 300)).build())
        true
    } catch (_: android.content.ActivityNotFoundException) {
        false
    } catch (_: IllegalStateException) {
        false
    }
}

/** Draws the sheets in black, with light hatching, so they cost little ink and copy well. */
private class TicketPrinter(
    private val context: Context, private val kind: Kind, private val sheets: List<Int>, private val title: String, private val foot: String,
) : PrintDocumentAdapter() {
    private var how: PrintAttributes? = null

    override fun onLayout(old: PrintAttributes?, new: PrintAttributes, cancel: CancellationSignal?, callback: LayoutResultCallback, extras: Bundle?) {
        if (cancel?.isCanceled == true) return callback.onLayoutCancelled()
        how = new
        callback.onLayoutFinished(
            PrintDocumentInfo.Builder("family-bingo-tickets.pdf").setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(sheets.size).build(), old != new,
        )
    }

    override fun onWrite(ranges: Array<out PageRange>, target: ParcelFileDescriptor, cancel: CancellationSignal?, callback: WriteResultCallback) {
        val attributes = how ?: return callback.onWriteFailed(null)
        val document = PrintedPdfDocument(context, attributes)
        try {
            for (i in sheets.indices) {
                if (cancel?.isCanceled == true) return callback.onWriteCancelled()
                if (ranges.none { i in it.start..it.end }) continue
                val page = document.startPage(i)
                draw(page.canvas, sheets[i])
                document.finishPage(page)
            }
            FileOutputStream(target.fileDescriptor).use { document.writeTo(it) }
            callback.onWriteFinished(ranges.map { PageRange(maxOf(it.start, 0), minOf(it.end, sheets.lastIndex)) }.toTypedArray())
        } catch (e: IOException) {
            callback.onWriteFailed(e.message)
        } finally {
            document.close()
        }
    }

    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.BLACK }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.BLACK; style = Paint.Style.STROKE }
    private val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFB9B9B9.toInt(); strokeWidth = .5f }
    private val bold = Typeface.create(Typeface.SERIF, Typeface.BOLD)

    private fun draw(canvas: PageCanvas, sheet: Int) {
        val w = canvas.width.toFloat()
        val h = canvas.height.toFloat()
        // Points are 1/72 inch
        val left = 30f
        val top = 58f
        ink.textAlign = Paint.Align.CENTER
        ink.typeface = bold
        ink.textSize = 20f
        canvas.drawText(title, w / 2, 40f, ink)
        ink.typeface = Typeface.SANS_SERIF
        ink.textSize = 8f
        canvas.drawText(foot, w / 2, h - 18f, ink)
        val tickets = Sheets.tickets(kind, sheet)
        val columns = if (kind == Kind.NINETY) 1 else 2
        val rows = tickets.size / columns
        val gap = 16f
        val cellW = (w - 2 * left - gap * (columns - 1)) / columns
        val cellH = (h - top - 32f - gap * (rows - 1)) / rows
        tickets.forEachIndexed { i, ticket ->
            ticket(canvas, ticket, TicketId(sheet, i).code, left + (i % columns) * (cellW + gap), top + (i / columns) * (cellH + gap), cellW, cellH)
        }
    }

    private fun ticket(canvas: PageCanvas, ticket: Ticket, code: String, x: Float, y: Float, w: Float, h: Float) {
        val head = if (kind == Kind.NINETY) 12f else 32f
        ink.typeface = Typeface.SANS_SERIF
        ink.textSize = 8f
        ink.textAlign = Paint.Align.RIGHT
        canvas.drawText(code, x + w, y + 8f, ink)
        val cw = w / kind.columns
        val ch = (h - head) / kind.rows
        val y0 = y + head
        ink.textAlign = Paint.Align.CENTER
        ink.typeface = bold
        if (kind == Kind.SEVENTY_FIVE) {
            ink.textSize = 18f
            Voice.LETTERS.forEachIndexed { i, letter -> canvas.drawText(letter, x + cw * (i + .5f), y0 - 5f, ink) }
        }
        ink.textSize = minOf(cw * .55f, ch * .6f)
        val lower = -(ink.ascent() + ink.descent()) / 2
        for (r in 0 until kind.rows) for (c in 0 until kind.columns) {
            val number = ticket.at(r, c)
            val left = x + c * cw
            val top = y0 + r * ch
            when {
                number > 0 -> canvas.drawText(number.toString(), left + cw / 2, top + ch / 2 + lower, ink)
                number == FREE -> for (i in 0 until 8) {
                    val a = Math.PI / 4 * i
                    canvas.drawCircle(left + cw / 2 + (kotlin.math.cos(a) * cw * .2f).toFloat(), top + ch / 2 + (kotlin.math.sin(a) * cw * .2f).toFloat(), cw * .09f, line)
                }
                else -> {
                    canvas.save()
                    canvas.clipRect(left, top, left + cw, top + ch)
                    var d = 5f
                    while (d < cw + ch) {
                        canvas.drawLine(left + d, top, left + d - ch, top + ch, shade)
                        d += 5f
                    }
                    canvas.restore()
                }
            }
        }
        line.strokeWidth = .7f
        for (c in 1 until kind.columns) canvas.drawLine(x + c * cw, y0, x + c * cw, y0 + ch * kind.rows, line)
        for (r in 1 until kind.rows) canvas.drawLine(x, y0 + r * ch, x + w, y0 + r * ch, line)
        line.strokeWidth = 1.6f
        canvas.drawRect(x, y0, x + w, y0 + ch * kind.rows, line)
    }
}
