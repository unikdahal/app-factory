package com.inkfernstudio.twoplayerpack

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.inkfernstudio.twoplayerpack.logic.*
import dev.factory.ui.Ads
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun PlayPage(app: App, game: Game) {
    // An evening keeps its own answer to who plays, whatever the first screen says now.
    val solo = app.club.evening?.takeIf { e -> app.club.table(game, e.solo)?.let { it.evening && !it.matchOver } == true }?.solo ?: app.club.solo
    val table = app.club.table(game, solo) ?: return
    if (game == Game.PONG) PongPage(app, table) else TurnPage(app, table)
}

@Composable
private fun TurnPage(app: App, table: Table) {
    val p = LocalPalette.current
    val position = remember(table.setup, table.first, table.moves) { table.position() }
    val name = naming(app.club, table.solo, table.setup.level)
    val phonesTurn = table.solo && position.turn == Side.INDIGO && !position.over

    fun play(move: Int) {
        val mover = position.turn
        val next = app.club.play(table, move, System.currentTimeMillis())
        app.set(next)
        val after = next.table(table.setup.game, table.solo) ?: return
        val won = after.position()
        app.feel.play(
            when {
                won.over && won.winner == null -> Note.DRAW
                won.over && table.solo && won.winner == Side.INDIGO -> Note.LOSE
                won.over -> Note.WIN
                won is Dots && won.turn == mover -> Note.BOX
                mover == Side.EMBER -> Note.EMBER
                else -> Note.INDIGO
            },
        )
    }
    LaunchedEffect(table.seed, table.moves.size, phonesTurn) {
        if (!phonesTurn || table.counted) return@LaunchedEffect
        val began = System.nanoTime()
        val move = withContext(Dispatchers.Default) { Rival.move(position, table.setup.level, table.seed) }
        // Long enough to see the last move land, short enough not to wait for.
        val spent = (System.nanoTime() - began) / 1_000_000
        delay((620 - spent).coerceAtLeast(120))
        play(move)
    }
    val glow by animateColorAsState(
        if (position.over) p.page else lerp(p.page, p.of(position.turn), if (p.dark) 0.16f else 0.13f), tween(420), label = "glow",
    )
    Box(Modifier.fillMaxSize().background(glow)) {
        val board: @Composable (Modifier) -> Unit = { m ->
            Board(position, name, m, if (phonesTurn || position.over) null else { move -> play(move) })
        }
        Seated(app, table, name, if (position.over) null else position.turn, { side -> (position as? Dots)?.score(side) }, board) {
            RoundTool(Glyph.UNDO, stringResource(R.string.undo), enabled = !table.counted && table.moves.isNotEmpty() && !phonesTurn) {
                app.set(app.club.undo(table))
            }
        }
        Outcome(app, table, name)
    }
}

/** Two people face each other across the board. Upright and sideways screens both keep the board in the middle. */
@Composable
private fun Seated(
    app: App, table: Table, name: (Side) -> String, turn: Side?, score: (Side) -> Int?,
    board: @Composable (Modifier) -> Unit, tool: @Composable () -> Unit,
) {
    val facing = app.club.facing && !table.solo
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 14.dp, vertical = 8.dp)) {
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.SpaceBetween) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RoundTool(Glyph.BACK, stringResource(R.string.back)) { app.back() }
                        tool()
                    }
                    Seat(Side.EMBER, name(Side.EMBER), table, turn, score(Side.EMBER), Modifier.fillMaxWidth(), tall = true)
                }
                Box(Modifier.fillMaxHeight().aspectRatio(1f), Alignment.Center) { board(Modifier.fillMaxSize()) }
                Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.SpaceBetween, Alignment.End) {
                    RoundTool(Glyph.RULES, stringResource(R.string.rules)) { app.go("rules:${table.setup.game.name}") }
                    Seat(Side.INDIGO, name(Side.INDIGO), table, turn, score(Side.INDIGO), Modifier.fillMaxWidth(), tall = true)
                }
            }
        } else {
            Column(Modifier.align(Alignment.Center).widthIn(max = 640.dp).fillMaxHeight(), Arrangement.spacedBy(10.dp)) {
                Tools(app, table, tool)
                Seat(Side.INDIGO, name(Side.INDIGO), table, turn, score(Side.INDIGO), Modifier.fillMaxWidth().rotate(if (facing) 180f else 0f))
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { board(Modifier) }
                Seat(Side.EMBER, name(Side.EMBER), table, turn, score(Side.EMBER), Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun Tools(app: App, table: Table, tool: @Composable () -> Unit) {
    val setup = table.setup
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        RoundTool(Glyph.BACK, stringResource(R.string.back)) { app.back() }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Loud(title(setup.game), 17, align = TextAlign.Center, lines = 1)
            if (setup.bestOf > 1) Plain(stringResource(R.string.round_of, table.rounds + if (table.counted) 0 else 1, setup.bestOf), 13, lines = 1)
        }
        tool()
        RoundTool(Glyph.RULES, stringResource(R.string.rules)) { app.go("rules:${setup.game.name}") }
    }
}

/** A player's edge of the table. It lights up and leans in when it's their move. */
@Composable
private fun Seat(side: Side, name: String, table: Table, turn: Side?, score: Int?, modifier: Modifier, tall: Boolean = false) {
    val p = LocalPalette.current
    val mine = turn == side
    val face by animateColorAsState(if (mine) p.of(side) else p.card, tween(260), label = "seat")
    val lip by animateColorAsState(if (mine) p.lip(side) else p.cardLip, tween(260), label = "lip")
    val ink by animateColorAsState(if (mine) Color.White else p.ink, tween(260), label = "ink")
    val grown by animateDpAsState(if (mine) 0.dp else 10.dp, spring(dampingRatio = 0.6f, stiffness = 500f), label = "seat")
    val phone = table.solo && side == Side.INDIGO
    val mood = when {
        table.counted && table.moves.isNotEmpty() -> if (turn == null && table.lastWinner() == side) Mood.HAPPY else if (table.lastWinner() == null) Mood.CALM else Mood.SAD
        mine && phone -> Mood.THINK
        mine -> Mood.LOOK
        else -> Mood.CALM
    }
    val status = when {
        !mine -> null
        phone -> stringResource(R.string.thinking)
        else -> stringResource(R.string.your_turn)
    }
    val bird: @Composable () -> Unit = {
        // The seat's own colour would hide the bird, so it gets a light spot to stand on.
        Box(Modifier.size(58.dp), Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) { drawCircle(if (mine) lerp(p.of(side), Color.White, 0.82f) else p.tray) }
            Bird(side, mood, Modifier.size(50.dp))
        }
    }
    Card(modifier.padding(horizontal = grown.coerceAtLeast(0.dp)), face, lip) {
        if (tall) {
            Column(Modifier.fillMaxWidth().padding(10.dp), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                bird()
                Loud(name, 18, color = ink, align = TextAlign.Center, lines = 1)
                Plain(status ?: "", 14, Modifier.semantics { if (mine) liveRegion = LiveRegionMode.Polite }, color = ink, lines = 1)
                Score(side, table, score, ink)
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                bird()
                Column(Modifier.weight(1f)) {
                    Loud(name, 20, color = ink, lines = 1)
                    if (status != null) Plain(status, 14, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = ink, lines = 1)
                }
                Score(side, table, score, ink)
            }
        }
    }
}

private fun Table.lastWinner(): Side? = if (setup.game == Game.PONG) pong?.winner else if (moves.isEmpty()) null else position().winner

@Composable
private fun Score(side: Side, table: Table, score: Int?, ink: Color) {
    val need = table.setup.bestOf / 2 + 1
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (table.setup.bestOf > 1) {
            val said = stringResource(R.string.rounds_won, table.wins(side))
            Canvas(Modifier.size((18 * need).dp, 18.dp).semantics { contentDescription = said }) {
                for (i in 0 until need) {
                    val at = Offset((9 + 18 * i).dp.toPx(), size.height / 2)
                    drawCircle(ink.copy(alpha = 0.3f), 6.dp.toPx(), at)
                    if (i < table.wins(side)) drawCircle(ink, 6.dp.toPx(), at)
                }
            }
        }
        if (score != null) Loud("$score", 32, color = ink)
    }
}

/** The end of a round: a moment to look at the board, then the birds come up with what's next. */
@Composable
fun Outcome(app: App, table: Table, name: (Side) -> String) {
    val p = LocalPalette.current
    var shown by remember(table.seed) { mutableStateOf(false) }
    var peek by remember(table.seed) { mutableStateOf(false) }
    LaunchedEffect(table.seed, table.counted) {
        if (table.counted) delay(950)
        shown = table.counted
    }
    val winner = table.lastWinner()
    val up = shown && !peek
    BackHandler(peek) { peek = false }
    AnimatedVisibility(up, enter = fadeIn(tween(220)), exit = fadeOut(tween(160))) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (p.dark) 0.55f else 0.38f)))
    }
    Box(Modifier.fillMaxSize().safeDrawingPadding(), Alignment.BottomCenter) {
        AnimatedVisibility(up, enter = slideInVertically(spring(0.72f, 260f)) { it }, exit = slideOutVertically(tween(180)) { it }) {
            Verdict(app, table, winner, name) { peek = true }
        }
        if (shown && peek) SmallButton(stringResource(R.string.back_to_result), Glyph.PREVIOUS, Modifier.padding(16.dp)) { peek = false }
    }
    if (up && winner != null && !(table.solo && winner == Side.INDIGO)) Confetti(table.seed)
}

@Composable
private fun Verdict(app: App, table: Table, winner: Side?, name: (Side) -> String, onPeek: () -> Unit) {
    val p = LocalPalette.current
    val activity = LocalActivity.current
    val done = table.matchOver
    val evening = app.club.evening?.takeIf { table.evening }
    Card(Modifier.padding(12.dp).widthIn(max = 560.dp).fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.Center, Alignment.Bottom) {
                for (side in Side.entries) {
                    val mood = if (winner == null) Mood.CALM else if (winner == side) Mood.HAPPY else Mood.SAD
                    Bird(side, mood, Modifier.size(if (winner == side) 132.dp else if (winner == null) 108.dp else 80.dp))
                }
            }
            val title = when {
                winner == null -> stringResource(R.string.draw)
                done && table.setup.bestOf > 1 && table.matchWinner != null -> stringResource(R.string.takes_match, name(checkNotNull(table.matchWinner)))
                else -> stringResource(R.string.wins, name(winner))
            }
            Loud(title, 30, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, align = TextAlign.Center)
            Plain(detail(table), align = TextAlign.Center)
            if (table.setup.bestOf > 1) Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Loud("${table.ember}", 40, color = if (p.dark) p.ink else p.ember)
                Loud("–", 28, color = p.soft)
                Loud("${table.indigo}", 40, color = if (p.dark) p.ink else p.indigo)
            }
            val label = when {
                evening != null && evening.over -> stringResource(R.string.see_evening)
                evening != null -> stringResource(R.string.next_game, title(checkNotNull(evening.next)))
                done -> stringResource(R.string.again)
                else -> stringResource(R.string.next_round)
            }
            MainButton(label, Modifier.fillMaxWidth(), winner) {
                when {
                    evening != null && evening.over -> app.swap("evening")
                    evening != null -> {
                        app.set(app.club.continueEvening())
                        app.swap("play:${checkNotNull(evening.next).name}")
                    }
                    else -> app.set(app.club.next(table))
                }
                // The result has been read and answered. Never between the rounds of a match.
                if (done && activity != null) Ads.onTaskFinished(activity)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SmallButton(stringResource(R.string.look), modifier = Modifier.weight(1f), sunk = true) { onPeek() }
                SmallButton(stringResource(R.string.home), modifier = Modifier.weight(1f), sunk = true) { app.home() }
            }
        }
    }
}

@Composable
private fun detail(table: Table): String {
    val pong = table.pong
    return when (table.setup.game) {
        Game.PONG -> if (pong == null) "" else stringResource(R.string.pong_detail, pong.emberScore, pong.indigoScore, pong.longest)
        Game.DOTS -> (table.position() as Dots).let { stringResource(R.string.dots_detail, it.score(Side.EMBER), it.score(Side.INDIGO)) }
        else -> stringResource(R.string.moves_detail, table.moves.size)
    }
}

@Composable
fun Confetti(seed: Long) {
    val p = LocalPalette.current
    val time = remember(seed) { Animatable(0f) }
    LaunchedEffect(seed) { time.animateTo(1f, tween(2600, easing = LinearEasing)) }
    val bits = remember(seed) {
        val random = Random(seed)
        List(70) { listOf(random.nextFloat(), random.nextFloat(), random.nextFloat(), random.nextFloat()) }
    }
    if (time.value >= 1f) return
    Canvas(Modifier.fillMaxSize()) {
        val colors = listOf(p.ember, p.indigo, p.sun, p.mint)
        val t = time.value
        bits.forEachIndexed { i, (x, late, sway, turn) ->
            val own = ((t - late * 0.25f) / 0.75f).coerceIn(0f, 1f)
            if (own <= 0f) return@forEachIndexed
            val at = Offset((x + (sway - 0.5f) * 0.25f * own) * size.width, (own * own * 1.2f - 0.1f) * size.height)
            val s = (7 + 6 * turn).dp.toPx()
            rotate(turn * 360 + own * 540, at) {
                if (i % 3 == 0) drawCircle(colors[i % 4], s * 0.45f, at)
                else drawRect(colors[i % 4], at - Offset(s / 2, s / 4), Size(s, s / 2))
            }
        }
    }
}
