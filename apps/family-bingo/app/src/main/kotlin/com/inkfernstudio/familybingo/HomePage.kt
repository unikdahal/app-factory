package com.inkfernstudio.familybingo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inkfernstudio.familybingo.logic.Daily
import com.inkfernstudio.familybingo.logic.Kind
import com.inkfernstudio.familybingo.logic.Ticket
import com.inkfernstudio.familybingo.logic.TicketId

@Composable
fun HomePage(app: App) {
    val you = stringResource(R.string.you)
    val others = stringArrayResource(R.array.players).toList()
    fun play(kind: Kind) {
        if (app.waiting(kind) == null) app.deal(kind, you, others)
        app.go("play:${kind.name}")
    }
    val inset = WindowInsets.safeDrawing.asPaddingValues()
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)), Alignment.TopCenter) {
        val wide = maxWidth >= 600.dp
        val large = LocalDensity.current.fontScale > 1.35f
        val four = maxWidth >= 860.dp && !large
        Column(
            Modifier.widthIn(max = 980.dp).fillMaxSize().meltingEdges(inset.calculateTopPadding() + 8.dp, inset.calculateBottomPadding() + 12.dp).verticalScroll(rememberScrollState())
                .padding(start = 14.dp, end = 14.dp, top = inset.calculateTopPadding(), bottom = inset.calculateBottomPadding()),
            Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally,
        ) {
            Column(Modifier.padding(top = 14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
                Stitched(stringResource(R.string.app_name), cell = 5.dp)
                Band(Modifier.widthIn(max = 420.dp), cell = 2.6f.dp)
            }
            if (app.unsaved) Text(stringResource(R.string.unsaved), Modifier.fillMaxWidth().paper(table).padding(14.dp), color = table.print, style = Type.strong)
            if (wide) {
                Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(16.dp)) {
                    TambolaCard(app, 48.dp, Modifier.weight(1.35f).fillMaxHeight()) { play(Kind.NINETY) }
                    BingoCard(app, large, Modifier.weight(1f).fillMaxHeight()) { play(Kind.SEVENTY_FIVE) }
                    CallerCard(app, false, Modifier.weight(1f).fillMaxHeight()) { app.go("caller") }
                }
            } else {
                TambolaCard(app, 38.dp, Modifier.fillMaxWidth()) { play(Kind.NINETY) }
                if (large) {
                    BingoCard(app, true, Modifier.fillMaxWidth()) { play(Kind.SEVENTY_FIVE) }
                    CallerCard(app, true, Modifier.fillMaxWidth()) { app.go("caller") }
                } else Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(14.dp)) {
                    BingoCard(app, false, Modifier.weight(1f).fillMaxHeight()) { play(Kind.SEVENTY_FIVE) }
                    CallerCard(app, false, Modifier.weight(1f).fillMaxHeight()) { app.go("caller") }
                }
            }
            val today = App.today()
            val done = app.evening.sewnToday(today)
            val more = listOf<@Composable (Modifier) -> Unit>(
                { Tag(Icon.PEOPLE, stringResource(R.string.pass_title), stringResource(R.string.pass_note), it) { app.go("pass") } },
                {
                    Tag(Icon.SUN, stringResource(R.string.today_title), stringResource(if (done == null) R.string.today_note else R.string.today_done), it) {
                        val kind = Daily.kind(today)
                        val open = app.evening.rounds[kind]?.takeIf { round -> round.daily == today }
                        if (open == null) app.deal(kind, you, others, daily = today)
                        app.go("play:${kind.name}")
                    }
                },
                { Tag(Icon.TICKET, stringResource(R.string.hand_title), stringResource(R.string.hand_note), it) { app.go("hand") } },
                { Tag(Icon.PRINT, stringResource(R.string.print_title), stringResource(R.string.print_note), it) { app.go("print") } },
            )
            for (pair in more.chunked(if (four) 4 else if (large && !wide) 1 else 2)) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
                pair.forEach { it(Modifier.weight(1f).fillMaxHeight()) }
            }
            Seam(Modifier.padding(top = 4.dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), Arrangement.SpaceEvenly) {
                Corner(Icon.SPOOL, stringResource(R.string.past_title)) { app.go("past") }
                Corner(Icon.GRID, stringResource(R.string.patterns_title)) { app.go("patterns") }
                Corner(Icon.HELP, stringResource(R.string.rules_title)) { app.go("rules") }
                Corner(Icon.BASKET, stringResource(R.string.settings_title)) { app.go("settings") }
            }
        }
    }
}

@Composable
private fun TambolaCard(app: App, tall: Dp, modifier: Modifier, onTap: () -> Unit) {
    val look = table
    val waiting = app.waiting(Kind.NINETY)
    val ticket = remember(waiting) { waiting?.tickets(0)?.first() ?: TicketId(5_210_033, 2).ticket(Kind.NINETY) }
    val marks = waiting?.marks?.get(0)?.first() ?: remember(ticket) { sample(ticket, listOf(1, 4, 6, 7, 12)) }
    val name = stringResource(R.string.play_tambola)
    Column(modifier.press(name, onTap = onTap).graphicsLayer { rotationZ = -.8f }.paper(look, lift = 5.dp).padding(14.dp), Arrangement.spacedBy(10.dp)) {
        TicketPaper(ticket, marks, stamping(app), tall = tall)
        CardWords(name, if (waiting != null) stringResource(R.string.carry_on, waiting.called, waiting.kind.numbers) else stringResource(R.string.play_tambola_note)) { app.go("setup:NINETY") }
    }
}

@Composable
private fun BingoCard(app: App, flat: Boolean, modifier: Modifier, onTap: () -> Unit) {
    val look = table
    val waiting = app.waiting(Kind.SEVENTY_FIVE)
    val ticket = remember(waiting) { waiting?.tickets(0)?.first() ?: TicketId(9_120_477, 0).ticket(Kind.SEVENTY_FIVE) }
    val marks = waiting?.marks?.get(0)?.first() ?: remember(ticket) { sample(ticket, listOf(0, 5, 7, 15, 17, 20)) }
    val name = stringResource(R.string.play_bingo)
    Column(modifier.press(name, onTap = onTap).graphicsLayer { rotationZ = .7f }.paper(look, lift = 5.dp).padding(12.dp), Arrangement.spacedBy(8.dp)) {
        TicketPaper(ticket, marks, stamping(app), if (flat) Modifier.width(220.dp).align(Alignment.CenterHorizontally) else Modifier, tall = 25.dp)
        CardWords(name, if (waiting != null) stringResource(R.string.carry_on, waiting.called, waiting.kind.numbers) else stringResource(R.string.play_bingo_note)) { app.go("setup:SEVENTY_FIVE") }
    }
}

@Composable
private fun CallerCard(app: App, flat: Boolean, modifier: Modifier, onTap: () -> Unit) {
    val look = table
    val name = stringResource(R.string.call_title)
    val calling = app.evening.calling?.takeIf { it.called > 0 && !it.empty }
    Column(modifier.press(name, onTap = onTap).graphicsLayer { rotationZ = -.6f }.paper(look, lift = 5.dp).padding(12.dp), Arrangement.spacedBy(8.dp)) {
        Box((if (flat) Modifier else Modifier.weight(1f)).fillMaxWidth().heightIn(min = 160.dp).clearAndSetSemantics { }, Alignment.Center) {
            Pouch(Modifier.offset((-24).dp, (-8).dp).size(124.dp))
            NumberButton(calling?.kind ?: Kind.NINETY, calling?.current ?: 27, 84.dp, Modifier.offset(36.dp, 34.dp))
        }
        Text(name, color = look.print, style = Type.head)
        Text(if (calling != null) stringResource(R.string.carry_on, calling.called, calling.kind.numbers) else stringResource(R.string.call_note), color = look.printSoft, style = Type.small)
    }
}

@Composable
private fun CardWords(title: String, note: String, onChange: () -> Unit) {
    val look = table
    val label = stringResource(R.string.options_for, title)
    Box(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            Text(title, color = look.print, style = Type.head)
            Text(note, Modifier.padding(end = 50.dp).heightIn(min = 20.dp), color = look.printSoft, style = Type.small)
        }
        Box(Modifier.align(Alignment.BottomEnd).size(48.dp).press(label, onTap = onChange).semantics { contentDescription = label }, Alignment.Center) { Options(look) }
    }
}

/** Three beads on three strings: options. */
@Composable
private fun Options(look: Table) = androidx.compose.foundation.Canvas(Modifier.size(26.dp)) {
    listOf(.72f, .3f, .56f).forEachIndexed { i, x ->
        val y = size.height * (.2f + i * .3f)
        drawLine(look.printSoft, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), 2.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
        drawCircle(look.print, 4.4f.dp.toPx(), androidx.compose.ui.geometry.Offset(size.width * x, y))
        drawCircle(look.gold, 2.6f.dp.toPx(), androidx.compose.ui.geometry.Offset(size.width * x, y))
    }
}

/** A cloth label with a drawing, a plain name and one line that says what it does. */
@Composable
private fun Tag(icon: Icon, title: String, note: String, modifier: Modifier, onTap: () -> Unit) {
    val look = table
    Row(
        modifier.press(onTap = onTap).patch(look, look.patch, look.thread.copy(alpha = .6f)).padding(horizontal = 14.dp, vertical = 14.dp).heightIn(min = 52.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Drawn(icon, 26.dp, look.gold)
        Column(Modifier.weight(1f)) {
            Text(title, color = look.thread, style = Type.strong)
            Text(note, color = look.thread.copy(alpha = .82f), style = Type.small)
        }
    }
}

@Composable
private fun RowScope.Corner(icon: Icon, title: String, onTap: () -> Unit) {
    val look = table
    Column(Modifier.weight(1f).press(onTap = onTap).padding(vertical = 8.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
        Drawn(icon, 26.dp, look.thread)
        Text(title, color = look.thread, style = Type.small, textAlign = TextAlign.Center)
    }
}

/** A ticket with some ink on it, for a card nobody has played yet. */
fun sample(ticket: Ticket, places: List<Int>): Set<Int> = places.map { ticket.numbers[it % ticket.numbers.size] }.toSet()
