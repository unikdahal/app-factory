package com.inkfernstudio.twoplayerpack

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.inkfernstudio.twoplayerpack.logic.*
import dev.factory.ui.rememberPrivacyLinks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Title, way back, and one readable column in the middle of any screen. */
@Composable
private fun Sheet(app: App, title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
        ) {
            RoundTool(Glyph.BACK, stringResource(R.string.back)) { app.back() }
            Heading(title, Modifier.weight(1f), 26)
        }
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            Arrangement.spacedBy(16.dp), content = content,
        )
    }
}

@Composable
private fun Choice(title: String, options: List<String>, chosen: Int, color: Color = LocalPalette.current.ink, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Heading(title, size = 18)
        Picker(options, chosen, face = color, onPick = onPick)
    }
}

@Composable
fun SetupPage(app: App, game: Game) {
    val p = LocalPalette.current
    val club = app.club
    val setup = club.setup(game)
    fun set(next: Setup) = app.set(club.configure(next))
    Sheet(app, title(game)) {
        val sizes = game.sizes.map { size ->
            when (game) {
                Game.PONG -> "$size"
                Game.FOUR -> stringResource(R.string.size, size, size - 1)
                else -> stringResource(R.string.size, size, size)
            }
        }
        Choice(stringResource(if (game == Game.PONG) R.string.points_to_win else R.string.board), sizes, game.sizes.indexOf(setup.size)) {
            set(setup.copy(size = game.sizes[it]))
        }
        if (game == Game.TICTACTOE) Plain(stringResource(if (setup.size == 3) R.string.need_three else R.string.need_four))
        if (game == Game.PONG) Choice(stringResource(R.string.arena), stringArrayResource(R.array.arenas).toList(), setup.arena) { set(setup.copy(arena = it)) }
        Choice(stringResource(R.string.match), Setup.LENGTHS.map { if (it == 1) stringResource(R.string.single) else stringResource(R.string.best_of, it) }, Setup.LENGTHS.indexOf(setup.bestOf)) {
            set(setup.copy(bestOf = Setup.LENGTHS[it]))
        }
        Choice(stringResource(R.string.who), listOf(stringResource(R.string.two_people), stringResource(R.string.one_person)), if (club.solo) 1 else 0) {
            app.set(club.copy(solo = it == 1))
        }
        if (club.solo) {
            Choice(stringResource(R.string.strength), levels(), setup.level, p.indigo) { set(setup.copy(level = it)) }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Bird(Side.INDIGO, listOf(Mood.HAPPY, Mood.LOOK, Mood.THINK)[setup.level], Modifier.size(84.dp))
                Plain(stringArrayResource(R.array.level_notes)[setup.level], modifier = Modifier.weight(1f))
            }
        }
        if (club.waiting(game)) Plain(stringResource(R.string.replaces))
        MainButton(stringResource(R.string.new_game), Modifier.fillMaxWidth()) {
            app.set(app.club.sit(game))
            app.swap("play:${game.name}")
        }
        SmallButton(stringResource(R.string.rules), Glyph.RULES, Modifier.fillMaxWidth()) { app.go("rules:${game.name}") }
    }
}

@Composable
fun EveningPage(app: App) {
    val p = LocalPalette.current
    val club = app.club
    val evening = club.evening
    val solo = evening?.solo ?: club.solo
    val name = naming(club, solo, club.setup(Game.FOUR).level)
    Sheet(app, stringResource(R.string.evening)) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(16.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
                val winner = evening?.winner
                Row(verticalAlignment = Alignment.CenterVertically) {
                    for (side in Side.entries) {
                        val mood = if (evening?.over != true || winner == null) Mood.CALM else if (winner == side) Mood.HAPPY else Mood.LOOK
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Bird(side, mood, Modifier.size(104.dp))
                            Loud(name(side), 18, align = TextAlign.Center, lines = 1)
                            Loud("${evening?.points(side) ?: 0}", 52, color = if (p.dark) lerp(p.of(side), Color.White, 0.35f) else p.of(side))
                        }
                    }
                }
                val line = when {
                    evening == null -> stringResource(R.string.evening_about)
                    !evening.over -> stringResource(R.string.evening_going, evening.order.size - evening.results.size)
                    winner == null -> stringResource(R.string.evening_shared)
                    else -> stringResource(R.string.evening_won, name(winner))
                }
                Plain(line, align = TextAlign.Center)
            }
        }
        (evening?.order ?: Game.entries).forEachIndexed { i, game ->
            val result = evening?.results?.getOrNull(i)
            val done = evening != null && i < evening.results.size
            val next = evening?.next == game
            Card(Modifier.fillMaxWidth(), if (next) p.sun else p.card, if (next) p.sunLip else p.cardLip) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Loud("${i + 1}", 22, color = if (next) DARK_INK else p.soft)
                    Loud(title(game), 18, Modifier.weight(1f), color = if (next) DARK_INK else p.ink)
                    val said = if (!done) "" else if (result == null) stringResource(R.string.draw) else stringResource(R.string.wins, name(result))
                    Canvas(Modifier.size(34.dp).semantics { contentDescription = said }) {
                        if (done && result != null) stone(result, center, size.width / 2, p)
                        if (done && result == null) {
                            stone(Side.EMBER, center - Offset(size.width * 0.2f, 0f), size.width * 0.32f, p)
                            stone(Side.INDIGO, center + Offset(size.width * 0.2f, 0f), size.width * 0.32f, p)
                        }
                        if (!done) drawCircle((if (next) DARK_INK else p.soft).copy(alpha = 0.35f), size.width * 0.4f, style = Stroke(3.dp.toPx()))
                    }
                }
            }
        }
        val next = evening?.next
        MainButton(if (next == null) stringResource(R.string.evening_start) else stringResource(R.string.next_game, title(next)), Modifier.fillMaxWidth()) {
            app.set(if (next == null) app.club.startEvening() else app.club.continueEvening())
            app.go("play:${(next ?: Game.entries.first()).name}")
        }
        if (next != null) SmallButton(stringResource(R.string.evening_again), modifier = Modifier.fillMaxWidth()) { app.set(club.copy(evening = null)) }
    }
}

@Composable
fun ScoresPage(app: App) {
    val p = LocalPalette.current
    val club = app.club
    var solo by remember { mutableStateOf(club.solo) }
    val name = naming(club, false, 0)
    val far = if (solo) stringResource(R.string.phone) else name(Side.INDIGO)
    Sheet(app, stringResource(R.string.scores)) {
        Picker(listOf(stringResource(R.string.two_people), stringResource(R.string.one_person)), if (solo) 1 else 0) { solo = it == 1 }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(16.dp), Arrangement.spacedBy(14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Loud(name(Side.EMBER), 18, Modifier.weight(1f), lines = 1)
                    Loud(far, 18, Modifier.weight(1f), align = TextAlign.End, lines = 1)
                }
                Game.entries.forEach { game ->
                    val e = club.won(Side.EMBER, solo, game)
                    val i = club.won(Side.INDIGO, solo, game)
                    val d = club.won(null, solo, game)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Loud("$e", 22, Modifier.weight(0.2f))
                            Plain(title(game), 15, Modifier.weight(0.6f), align = TextAlign.Center)
                            Loud("$i", 22, Modifier.weight(0.2f), align = TextAlign.End)
                        }
                        Tug(e, d, i)
                    }
                }
            }
        }
        Heading(stringResource(R.string.feathers, club.feathers.size, Feather.entries.size), size = 20)
        Plain(stringResource(R.string.feathers_about))
        val names = stringArrayResource(R.array.feather_names)
        val notes = stringArrayResource(R.array.feather_notes)
        Feather.entries.sortedByDescending { it in club.feathers }.forEach { feather ->
            val own = feather in club.feathers
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                    Canvas(Modifier.size(52.dp)) { plume(feather.ordinal, own, p) }
                    Column(Modifier.weight(1f)) {
                        Loud(names[feather.ordinal], 17, color = if (own) p.ink else p.soft)
                        Plain(notes[feather.ordinal], 14)
                    }
                    if (own) Icon(Glyph.CHECK, p.mintLip, 24.dp)
                }
            }
        }
        Heading(stringResource(R.string.recent), size = 20)
        if (club.past.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Bird(Side.EMBER, Mood.LOOK, Modifier.size(84.dp))
                Plain(stringResource(R.string.no_games), modifier = Modifier.weight(1f))
            }
        }
        club.past.take(30).forEachIndexed { i, past -> Memory(app, past, i) }
        Spacer(Modifier.height(8.dp))
    }
}

/** Two colours pulling at one bar. */
@Composable
private fun Tug(ember: Int, draws: Int, indigo: Int) {
    val p = LocalPalette.current
    val all = ember + draws + indigo
    val e by animateFloatAsState(if (all == 0) 0f else ember.toFloat() / all, tween(500), label = "e")
    val i by animateFloatAsState(if (all == 0) 0f else indigo.toFloat() / all, tween(500), label = "i")
    Canvas(Modifier.fillMaxWidth().height(16.dp)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(p.tray, cornerRadius = r)
        if (e > 0) drawRoundRect(p.ember, size = Size(size.width * e, size.height), cornerRadius = r)
        if (i > 0) drawRoundRect(p.indigo, Offset(size.width * (1 - i), 0f), Size(size.width * i, size.height), r)
    }
}

private fun DrawScope.plume(index: Int, own: Boolean, p: Palette) = scale(size.width / 24f, size.height / 24f, Offset.Zero) {
    val colors = listOf(p.ember, p.sun, p.mint, p.indigo)
    val main = if (own) colors[index % 4] else p.tray
    val tip = if (own) colors[(index + 1 + index / 4) % 4] else lerp(p.tray, p.soft, 0.18f)
    val vane = Path().apply {
        moveTo(6f, 19f)
        cubicTo(1f, 9f, 10f, 1f, 21f, 2.5f)
        cubicTo(23f, 13f, 15f, 22f, 6f, 19f)
        close()
    }
    drawPath(vane, main)
    val end = Path().apply {
        moveTo(12f, 3.6f)
        cubicTo(15f, 2.3f, 18f, 2.1f, 21f, 2.5f)
        cubicTo(21.5f, 6f, 21f, 9f, 19.6f, 12f)
        cubicTo(18f, 8f, 16f, 5.5f, 12f, 3.6f)
        close()
    }
    drawPath(end, tip)
    drawLine(if (own) Color.White.copy(alpha = 0.85f) else p.soft.copy(alpha = 0.4f), Offset(3f, 21.5f), Offset(15.5f, 8.5f), 1.6f, StrokeCap.Round)
}

@Composable
private fun Memory(app: App, past: Past, index: Int) {
    val p = LocalPalette.current
    val name = naming(app.club, past.solo, past.level)
    val result = past.winner?.let { stringResource(R.string.wins, name(it)) } ?: stringResource(R.string.draw)
    val row: @Composable BoxScope.() -> Unit = {
        Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Canvas(Modifier.size(40.dp)) {
                val winner = past.winner
                if (winner != null) stone(winner, center, size.width / 2, p)
                else {
                    stone(Side.EMBER, center - Offset(size.width * 0.18f, 0f), size.width * 0.32f, p)
                    stone(Side.INDIGO, center + Offset(size.width * 0.18f, 0f), size.width * 0.32f, p)
                }
            }
            Column(Modifier.weight(1f)) {
                Loud(result, 16)
                Plain(if (past.game == Game.PONG || past.game == Game.DOTS) stringResource(R.string.memory, title(past.game), past.ember, past.indigo) else title(past.game), 14)
            }
            if (past.moves.isNotEmpty()) Icon(Glyph.PLAY, p.soft, 22.dp)
        }
    }
    if (past.moves.isEmpty()) Card(Modifier.fillMaxWidth(), content = row) else Toy({ app.go("replay:$index") }, Modifier.fillMaxWidth(), content = row)
}

@Composable
fun ReplayPage(app: App, index: Int) {
    val past = app.club.past.getOrNull(index)?.takeIf { it.moves.isNotEmpty() }
    if (past == null) {
        Sheet(app, stringResource(R.string.replay)) { Plain(stringResource(R.string.no_games)) }
        return
    }
    var at by remember { mutableIntStateOf(0) }
    var auto by remember { mutableStateOf(true) }
    LaunchedEffect(auto, at) {
        if (!auto) return@LaunchedEffect
        delay(if (past.game == Game.DOTS) 420 else 780)
        if (at < past.moves.size) at++ else auto = false
    }
    val position = remember(at) { replay(past.game, past.size, past.first, past.moves.take(at)) }
    val name = naming(app.club, past.solo, past.level)
    Player(app, stringResource(R.string.replay), { Board(position, name, it) }) {
        Plain(stringResource(R.string.move_of, at, past.moves.size), align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
            RoundTool(Glyph.PREVIOUS, stringResource(R.string.earlier), enabled = at > 0) {
                auto = false
                at--
            }
            RoundTool(if (auto) Glyph.PAUSE else Glyph.PLAY, stringResource(if (auto) R.string.pause else R.string.start)) {
                if (!auto && at == past.moves.size) at = 0
                auto = !auto
            }
            RoundTool(Glyph.NEXT, stringResource(R.string.later), enabled = at < past.moves.size) {
                auto = false
                at++
            }
        }
    }
}

/** A board with something under it, or beside it when the phone lies on its side. */
@Composable
private fun Player(app: App, title: String, board: @Composable (Modifier) -> Unit, below: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize().padding(12.dp), Arrangement.spacedBy(16.dp)) {
                Box(Modifier.fillMaxHeight().aspectRatio(1f)) { board(Modifier.fillMaxSize()) }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        RoundTool(Glyph.BACK, stringResource(R.string.back)) { app.back() }
                        Heading(title, Modifier.weight(1f), 24)
                    }
                    below()
                }
            }
        } else {
            Sheet(app, title) {
                board(Modifier.fillMaxWidth())
                below()
            }
        }
    }
}

/** Short games that show one rule each. They play by themselves, over and over. */
private val LESSONS: Map<Game, List<List<Int>>> = mapOf(
    Game.TICTACTOE to listOf(listOf(4, 0, 2, 6, 3, 5, 7, 1, 8), listOf(0, 4, 1, 8, 2)),
    Game.DOTS to listOf(listOf(5, 26, 9, 27), listOf(5, 0, 9, 1, 6, 2, 10, 3, 26, 27, 28)),
    Game.FOUR to listOf(listOf(3, 3, 2, 4, 1, 0, 4, 5), listOf(1, 0, 1, 0, 1, 0, 1)),
)

@Composable
fun RulesPage(app: App, first: Game) {
    val p = LocalPalette.current
    var chosen by remember { mutableIntStateOf(first.ordinal) }
    val game = Game.entries[chosen]
    val ids = listOf(R.array.rules_tictactoe, R.array.rules_dots, R.array.rules_four, R.array.rules_pong)
    val lines = stringArrayResource(ids[chosen])
    val name = naming(app.club, false, 0)
    Sheet(app, stringResource(R.string.rules)) {
        for (pair in Game.entries.chunked(2)) {
            val inside = pair.indexOf(game)
            Picker(pair.map { title(it) }, inside) { chosen = pair[it].ordinal }
        }
        Box(Modifier.fillMaxWidth(), Alignment.Center) {
            if (game == Game.PONG) DemoPong() else key(game) { Lesson(game, name) }
        }
        lines.forEachIndexed { i, line ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Canvas(Modifier.padding(top = 3.dp).size(20.dp)) { stone(if (i % 2 == 0) Side.EMBER else Side.INDIGO, center, size.width / 2, p) }
                Plain(line, modifier = Modifier.weight(1f), color = p.ink)
            }
        }
        MainButton(stringResource(R.string.play_game, title(game)), Modifier.fillMaxWidth()) { app.open(game) }
    }
}

@Composable
private fun Lesson(game: Game, name: (Side) -> String) {
    val lessons = LESSONS.getValue(game)
    var lesson by remember { mutableIntStateOf(0) }
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(lesson, step) {
        if (step < lessons[lesson].size) {
            delay(820)
            step++
        } else {
            delay(2200)
            lesson = (lesson + 1) % lessons.size
            step = 0
        }
    }
    val position = remember(lesson, step) { replay(game, game.sizes.first(), Side.EMBER, lessons[lesson].take(step)) }
    Board(position, name, Modifier.widthIn(max = 300.dp).fillMaxWidth())
}

@Composable
private fun DemoPong() {
    val p = LocalPalette.current
    val clock = rememberInfiniteTransition(label = "pong")
    val beat by clock.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse), label = "beat")
    Canvas(Modifier.size(300.dp, 230.dp)) { emblem(Game.PONG, p, beat) }
}

@Composable
fun PuzzlesPage(app: App) {
    val p = LocalPalette.current
    val solved = app.club.solved
    val next = (1..Puzzles.COUNT).firstOrNull { it !in solved } ?: 1
    Sheet(app, stringResource(R.string.puzzles)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Bird(Side.EMBER, if (solved.size == Puzzles.COUNT) Mood.HAPPY else Mood.THINK, Modifier.size(96.dp))
            Column(Modifier.weight(1f)) {
                Loud(stringResource(R.string.solved, solved.size, Puzzles.COUNT), 20)
                Plain(stringResource(R.string.puzzles_about))
            }
        }
        MainButton(stringResource(R.string.puzzle, next), Modifier.fillMaxWidth()) { app.go("puzzle:$next") }
        (1..Puzzles.COUNT).chunked(5).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { n ->
                    val own = n in solved
                    val here = n == next
                    val face = if (own) p.mint else if (here) p.sun else p.card
                    val lip = if (own) p.mintLip else if (here) p.sunLip else p.cardLip
                    val said = stringResource(if (own) R.string.puzzle_done else R.string.puzzle, n)
                    Toy({ app.go("puzzle:$n") }, Modifier.weight(1f).height(60.dp), face, lip, 18.dp, label = said) {
                        Loud("$n", 18, color = if (own || here) DARK_INK else p.ink)
                    }
                }
            }
        }
    }
}

@Composable
fun PuzzlePage(app: App, number: Int) {
    val p = LocalPalette.current
    val puzzle by produceState<Puzzle?>(null, number) { value = withContext(Dispatchers.Default) { Puzzles.get(number) } }
    var tried by remember(number) { mutableStateOf(emptyList<Int>()) }
    var wrong by remember(number) { mutableStateOf(false) }
    val now = puzzle
    val position = remember(now, tried) { now?.let { q -> tried.fold(q.position()) { at, move -> at.play(move) } } }
    val name = naming(app.club, false, 0)
    val won = position?.winner == Side.EMBER
    LaunchedEffect(position) {
        if (position == null || position.over || position.turn != Side.INDIGO || now == null) return@LaunchedEffect
        delay(750)
        if (tried.size == 1 && tried[0] != now.answer) {
            wrong = true
            tried = emptyList()
            app.feel.play(Note.LOSE)
        } else {
            tried = tried + Puzzles.reply(position)
            app.feel.play(Note.INDIGO)
        }
    }
    fun move(column: Int) {
        val at = position ?: return
        wrong = false
        val next = at.play(column)
        // The second stone has to win. Anything else is put back.
        if (tried.isNotEmpty() && next.winner == null) {
            wrong = true
            app.feel.play(Note.LOSE)
            return
        }
        tried = tried + column
        if (next.winner == Side.EMBER) {
            app.set(app.club.solve(number))
            app.feel.play(Note.WIN)
        } else {
            app.feel.play(Note.EMBER)
        }
    }
    Box {
        Player(
            app, stringResource(R.string.puzzle, number),
            { m ->
                if (position == null) Box(m.aspectRatio(1f), Alignment.Center) { Bird(Side.EMBER, Mood.THINK, Modifier.size(120.dp)) }
                else Board(position, name, m, if (position.over || position.turn != Side.EMBER) null else { column -> move(column) })
            },
        ) {
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Bird(Side.EMBER, if (won) Mood.HAPPY else if (wrong) Mood.SAD else Mood.THINK, Modifier.size(76.dp))
                    val text = when {
                        won -> R.string.puzzle_won
                        wrong -> R.string.puzzle_wrong
                        tried.isEmpty() -> R.string.puzzle_goal
                        else -> R.string.puzzle_finish
                    }
                    Loud(stringResource(text), 18, Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }, color = if (wrong) lerp(p.ink, p.ember, 0.5f) else p.ink)
                }
            }
            if (won) MainButton(stringResource(R.string.next_puzzle), Modifier.fillMaxWidth(), Side.EMBER) {
                app.swap("puzzle:${number % Puzzles.COUNT + 1}")
            }
        }
        if (won) Confetti(number.toLong())
    }
}

@Composable
fun NestPage(app: App) {
    val p = LocalPalette.current
    val club = app.club
    val links = rememberPrivacyLinks(stringResource(R.string.privacy_url))
    Sheet(app, stringResource(R.string.nest)) {
        Heading(stringResource(R.string.names), size = 20)
        for (side in Side.entries) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Bird(side, Mood.CALM, Modifier.size(64.dp), faceLeft = false)
                val usual = stringResource(if (side == Side.EMBER) R.string.ember else R.string.indigo)
                OutlinedTextField(
                    value = if (side == Side.EMBER) club.emberName else club.indigoName,
                    onValueChange = { app.set(app.club.rename(side, it)) },
                    label = { Plain(usual, 14) },
                    singleLine = true,
                    textStyle = loud(18),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Heading(stringResource(R.string.looks), size = 20)
        val looks = stringArrayResource(R.array.looks)
        looks.toList().chunked(2).forEachIndexed { r, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEachIndexed { c, look ->
                    val i = r * 2 + c
                    val q = palette(i, p.dark)
                    val on = club.look == i
                    val said = stringResource(if (on) R.string.look_on else R.string.look_off, look)
                    Toy({ app.set(app.club.copy(look = i)) }, Modifier.weight(1f), if (on) p.sun else p.card, if (on) p.sunLip else p.cardLip, label = said) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
                            Canvas(Modifier.fillMaxWidth().height(64.dp)) {
                                val round = CornerRadius(14.dp.toPx())
                                drawRoundRect(q.page, cornerRadius = round)
                                drawRoundRect(q.plate, Offset(size.width * 0.12f, size.height * 0.3f), Size(size.width * 0.76f, size.height * 0.52f), round)
                                val s = size.height * 0.17f
                                for (k in 0..3) {
                                    val at = Offset(size.width * (0.23f + 0.18f * k), size.height * 0.56f)
                                    if (k == 1 || k == 2) stone(if (k == 1) Side.EMBER else Side.INDIGO, at, s, q) else drawCircle(q.tray, s, at)
                                }
                            }
                            Loud(look, 16, color = if (on) DARK_INK else p.ink)
                        }
                    }
                }
            }
        }
        Heading(stringResource(R.string.touches), size = 20)
        Switch(stringResource(R.string.sound), stringResource(R.string.sound_note), club.sound) { app.set(app.club.copy(sound = it)) }
        Switch(stringResource(R.string.vibration), stringResource(R.string.vibration_note), club.touch) { app.set(app.club.copy(touch = it)) }
        Switch(stringResource(R.string.facing), stringResource(R.string.facing_note), club.facing) { app.set(app.club.copy(facing = it)) }
        Heading(stringResource(R.string.about), size = 20)
        Plain(stringResource(R.string.about_text))
        SmallButton(stringResource(R.string.privacy), modifier = Modifier.fillMaxWidth()) { links.policy() }
        links.adChoices?.let { SmallButton(stringResource(R.string.ad_choices), modifier = Modifier.fillMaxWidth(), onClick = it) }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Switch(title: String, note: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    val slide by animateFloatAsState(if (on) 1f else 0f, spring(0.6f, 700f), label = "switch")
    val track by animateColorAsState(if (on) p.mint else p.tray, label = "track")
    Card(Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, interactionSource = null, indication = null) { onChange(it) }) {
        Row(Modifier.fillMaxWidth().padding(14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Loud(title, 17)
                Plain(note, 14)
            }
            Canvas(Modifier.size(60.dp, 36.dp)) {
                val r = size.height / 2
                drawRoundRect(track, cornerRadius = CornerRadius(r))
                val x = r + (size.width - 2 * r) * slide
                drawCircle(if (on) p.mintLip else p.soft.copy(alpha = 0.6f), r * 0.78f, Offset(x, r + 2.dp.toPx()))
                drawCircle(Color.White, r * 0.78f, Offset(x, r))
            }
        }
    }
}
