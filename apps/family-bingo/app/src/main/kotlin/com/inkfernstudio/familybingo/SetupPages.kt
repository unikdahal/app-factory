package com.inkfernstudio.familybingo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.inkfernstudio.familybingo.logic.Kind
import com.inkfernstudio.familybingo.logic.Pace
import com.inkfernstudio.familybingo.logic.Prize
import com.inkfernstudio.familybingo.logic.Round

/** Which prizes are played for. Used before a game with the phone and before one round the table. */
@Composable
private fun PrizeChoices(app: App, kind: Kind) {
    val look = table
    Sheet(stringResource(R.string.setup_prizes)) {
        Choices {
            for (prize in Prize.of(kind)) {
                val chosen = prize in app.settings.prizes(kind)
                Choice(chosen, { app.change(app.settings.toggle(prize)) }) {
                    PrizeArt(prize, Modifier.size(34.dp, 20.dp), if (chosen) look.gold else look.print, (if (chosen) look.paper else look.print).copy(alpha = .22f))
                    Text(nameOf(prize), style = Type.strong)
                }
            }
        }
        Note(stringResource(R.string.setup_prizes_note, nameOf(Prize.of(kind).first { it.last })))
    }
}

@Composable
private fun SpeedChoices(seconds: Int, options: List<Int>, onPick: (Int) -> Unit) = Choices {
    for (option in options) Choice(seconds == option, { onPick(option) }) {
        Text(if (option == 0) stringResource(R.string.by_hand) else stringResource(R.string.seconds, option), style = Type.strong)
    }
}

@Composable
fun SetupPage(app: App, kind: Kind) {
    val settings = app.settings
    val names = stringArrayResource(R.array.players)
    val paces = stringArrayResource(R.array.paces)
    val you = stringResource(R.string.you)
    ScrollPage(nameOf(kind), { app.back() }, 920.dp) {
        TwoSides(
            first = {
                Sheet(stringResource(R.string.setup_players)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                        for (i in 0..3) if (i <= settings.rivals) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Cup(i, Modifier.size(56.dp))
                            Text(if (i == 0) you else names[i - 1], color = table.print, style = Type.small)
                        }
                    }
                    Stepper(stringResource(R.string.setup_rivals), settings.rivals.toString(), settings.rivals > 0, settings.rivals < 3) { app.change(settings.copy(rivals = settings.rivals + it)) }
                    if (settings.rivals > 0) {
                        Choices { Pace.entries.forEach { pace -> Choice(settings.pace == pace, { app.change(settings.copy(pace = pace)) }) { Text(paces[pace.ordinal], style = Type.strong) } } }
                        Note(stringArrayResource(R.array.pace_notes)[settings.pace.ordinal])
                    }
                }
                Sheet(stringResource(R.string.setup_tickets)) {
                    val most = if (kind == Kind.NINETY) 3 else 2
                    Choices { for (n in 1..most) Choice(settings.each.coerceAtMost(most) == n, { app.change(settings.copy(each = n)) }) { Text(n.toString(), style = Type.title) } }
                    Note(stringResource(R.string.setup_tickets_note))
                }
                Sheet(stringResource(R.string.setup_speed)) { SpeedChoices(settings.seconds, listOf(0, 4, 7, 10, 15)) { app.change(settings.copy(seconds = it)) } }
            },
            second = {
                PrizeChoices(app, kind)
                Sheet(stringResource(R.string.setup_help)) {
                    Switch(stringResource(R.string.help_ring), stringResource(R.string.help_ring_note), settings.help) { app.change(settings.copy(help = it)) }
                    Switch(stringResource(R.string.help_stamp), stringResource(R.string.help_stamp_note), settings.stampForMe) { app.change(settings.copy(stampForMe = it)) }
                }
            },
        )
        PatchButton(stringResource(R.string.start), Modifier.fillMaxWidth(), icon = Icon.PLAY) {
            app.deal(kind, you, names.toList(), prizes = app.settings.prizes(kind))
            app.swap("play:${kind.name}")
        }
        if (app.waiting(kind) != null) Text(stringResource(R.string.replaces), color = table.thread, style = Type.small)
    }
}

// Passing the phone round

@Composable
fun PassPage(app: App) {
    val round = app.evening.passed
    var fresh by rememberSaveable { mutableStateOf(false) }
    when {
        round == null || fresh -> PassSetup(app) { fresh = false }
        round.finished -> ResultPage(app, round)
        round.between -> PassTable(app, round) { fresh = true }
        else -> PassTurn(app, round)
    }
}

@Composable
private fun PassSetup(app: App, onStart: () -> Unit) {
    val settings = app.settings
    var kind by rememberSaveable { mutableStateOf(Kind.NINETY) }
    val blank = stringArrayResource(R.array.person)
    val names = List(settings.people) { settings.names.getOrNull(it).orEmpty() }
    ScrollPage(stringResource(R.string.pass_title), { app.back() }, 920.dp) {
        Text(stringResource(R.string.pass_how, Round.HANDFUL), color = table.thread, style = Type.body)
        TwoSides(
            first = {
                Sheet(stringResource(R.string.which_game)) {
                    Choices { for (one in listOf(Kind.NINETY, Kind.SEVENTY_FIVE)) Choice(kind == one, { kind = one }) { Text(nameOf(one), style = Type.strong) } }
                }
                Sheet(stringResource(R.string.who_plays)) {
                    Stepper(stringResource(R.string.people), settings.people.toString(), settings.people > 2, settings.people < 4) { app.change(settings.copy(people = settings.people + it)) }
                    names.forEachIndexed { i, name ->
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                            Cup(i, Modifier.size(44.dp))
                            WriteLine(name, blank[i], Modifier.weight(1f)) { typed ->
                                val next = MutableList(maxOf(settings.names.size, settings.people)) { settings.names.getOrNull(it).orEmpty() }
                                next[i] = typed
                                app.change(settings.copy(names = next))
                            }
                        }
                    }
                }
            },
            second = { PrizeChoices(app, kind) },
        )
        PatchButton(stringResource(R.string.start), Modifier.fillMaxWidth(), icon = Icon.PLAY) {
            app.pass(kind, names.mapIndexed { i, name -> name.trim().ifEmpty { blank[i] } })
            onStart()
        }
    }
}

/** Between two handfuls everybody looks at the table together. */
@Composable
private fun PassTable(app: App, round: Round, onNew: () -> Unit) {
    val look = table
    val feel = LocalFeel.current
    ScrollPage(stringResource(R.string.pass_title), { app.back() }) {
        val news = round.wins.filter { it.call > round.handfulFrom && round.called > 0 }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
            round.seats.forEachIndexed { i, seat ->
                val left = round.prizes.filter { round.winOf(it) == null }.minOfOrNull { round.toGo(i, it) }
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) { }, Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) {
                    Cup(seat.cup, Modifier.size(72.dp), steaming = left == 1)
                    Text(seat.name, color = look.thread, style = Type.strong, maxLines = 1)
                    if (round.called > 0) Text(if (left == null) "" else stringResource(R.string.to_go, left), color = if (left == 1) look.gold else look.thread.copy(alpha = .85f), style = Type.small)
                    Row { repeat(minOf(round.flowers(i), 5)) { Marigold(Modifier.size(18.dp)) } }
                }
            }
        }
        if (news.isNotEmpty()) Sheet(stringResource(R.string.pass_news)) {
            for (win in news) Text(
                stringResource(R.string.pass_win, nameOf(win.prize), win.seats.joinToString(" + ") { round.seats[it].name }, win.call), color = look.print, style = Type.strong,
            )
        } else Text(stringResource(if (round.called == 0) R.string.pass_ready else R.string.pass_nothing), Modifier.fillMaxWidth(), color = look.thread, style = Type.head, textAlign = TextAlign.Center)
        Centered { Pouch(Modifier.size(150.dp), 1f - round.called.toFloat() / round.kind.numbers) }
        PatchButton(stringResource(R.string.pass_draw, minOf(Round.HANDFUL, round.kind.numbers - round.called)), Modifier.fillMaxWidth()) {
            feel.play(Sound.BUTTON)
            app.keep(round.drawHandful())
        }
        Text(stringResource(R.string.count, round.called, round.kind.numbers), Modifier.fillMaxWidth(), color = look.thread, style = Type.small, textAlign = TextAlign.Center)
        PatchButton(stringResource(R.string.new_game), Modifier.fillMaxWidth(), bright = false, onTap = onNew)
    }
}

@Composable
private fun PassTurn(app: App, round: Round) {
    KeepAwake()
    val look = table
    val feel = LocalFeel.current
    val seat = round.holder
    // The phone changes hands first, so nobody stamps somebody else's ticket.
    var mine by rememberSaveable(round.seed, round.called, seat) { mutableStateOf(false) }
    val name = round.seats[seat].name
    if (!mine) {
        Box(Modifier.fillMaxSize().safeDrawingPadding().press { mine = true }, Alignment.Center) {
            Column(Modifier.widthIn(max = 420.dp).padding(24.dp), Arrangement.spacedBy(18.dp), Alignment.CenterHorizontally) {
                Cup(round.seats[seat].cup, Modifier.size(170.dp), steaming = true)
                Text(stringResource(R.string.pass_to, name), color = look.thread, style = Type.head.copy(fontSize = Type.head.fontSize * 1.35f, lineHeight = Type.head.lineHeight * 1.35f), textAlign = TextAlign.Center)
                PatchButton(stringResource(R.string.pass_mine, name)) { mine = true }
            }
        }
        return
    }
    val missed = round.seats[seat].tickets.indices.map { round.missed(seat, it) }
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding(), Alignment.TopCenter) {
        val rows = round.seats[seat].tickets.size * round.kind.rows
        val tall = ((maxHeight - (if (round.kind == Kind.NINETY) 320.dp else 370.dp)) / rows).coerceIn(50.dp, 92.dp)
        Column(Modifier.widthIn(max = 640.dp).fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                RoundPatch(Icon.BACK, stringResource(R.string.back)) { app.back() }
                Cup(round.seats[seat].cup, Modifier.size(46.dp))
                Text(name, Modifier.weight(1f), color = look.thread, style = Type.head)
                Text(stringResource(R.string.count, round.called, round.kind.numbers), color = look.thread, style = Type.small)
            }
            Column(Modifier.weight(1f).meltingEdges(0.dp, 10.dp).verticalScroll(rememberScrollState()).padding(bottom = 12.dp), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
            Text(stringResource(R.string.pass_stamp), color = look.gold, style = Type.title)
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                for (number in round.handful) NumberButton(round.kind, number, 64.dp, Modifier.semantics { contentDescription = number.toString() }, Voice.letter(round.kind, number))
            }
            round.tickets(seat).forEachIndexed { i, ticket ->
                TicketPaper(
                    ticket, round.marks[seat][i], stamping(app), code = round.seats[seat].tickets[i].code,
                    ring = if (app.settings.help) missed[i] - round.handful.toSet() else emptySet(), tall = tall,
                ) { number -> if (number in round.calls()) app.keep(round.stamp(seat, i, number)) else feel.play(Sound.NOT_YET) }
            }
            }
            PatchButton(stringResource(if (seat == round.seats.lastIndex) R.string.pass_done else R.string.pass_on), Modifier.fillMaxWidth()) { app.keep(round.passOn()) }
        }
    }
}
