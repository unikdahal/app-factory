package com.inkfernstudio.mancala

import android.content.Intent
import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource as names
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.unit.dp
import com.inkfernstudio.mancala.logic.*
import dev.factory.ui.*
import kotlinx.coroutines.*

@Composable
fun Playing(
    m: Match,
    c: Club,
    settings: (Club) -> Unit,
    move: (Int) -> Unit,
    result: () -> Unit,
    rules: () -> Unit,
) {
    val b = m.board
    var playing by remember { mutableStateOf<Pair<Board, Int>?>(null) }
    var paused by rememberSaveable { mutableStateOf(false) }
    var hint by remember(m.moves) { mutableStateOf<Int?>(null) }
    var asking by remember(m.moves) { mutableStateOf(false) }
    val currentMove by rememberUpdatedState(move)
    fun drop(i: Int) {
        if (playing != null || i !in b.legal()) return
        if (c.speed > 0) playing = b to i
        currentMove(i)
    }
    val animation = playing
    val wood = m.country?.let { it % 4 } ?: c.wood
    val piece = m.country?.let { it / 4 } ?: c.seedType
    LaunchedEffect(m.moves, animation, paused, asking) {
        if (animation != null) return@LaunchedEffect
        if (b.over) {
            result()
            return@LaunchedEffect
        }
        if (!paused && (m.phone || asking)) {
            delay(350)
            val pit =
                withTimeoutOrNull(2500) {
                    withContext(Dispatchers.Default) {
                        val worker = currentCoroutineContext()
                        b.pick(if (m.phone) m.level else 4, m.seed * 1000 + m.moves.size) {
                            worker.ensureActive()
                        }
                    }
                } ?: b.legal().first()
            if (m.phone) drop(pit)
            else {
                hint = pit
                asking = false
            }
        }
    }
    val shown = animation?.first ?: b
    var speedsOpen by rememberSaveable { mutableStateOf(false) }
    val choice = hint
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                when {
                    animation != null -> str(R.string.picked, shown.cups[animation.second])
                    paused -> str(R.string.paused)
                    m.phone -> str(R.string.think)
                    asking -> str(R.string.opponent_hint)
                    choice != null -> str(R.string.hinted, choice - b.row(b.turn).first + 1)
                    else -> str(if (b.turn == 0) R.string.your_side else R.string.other_side)
                },
                style = MaterialTheme.typography.titleMedium,
            )
            val opponent = m.country ?: m.field.firstOrNull()
            Text(
                if (opponent != null) names(R.array.rivals)[opponent]
                else str(R.string.move_count, m.moves.size + if (animation == null) 1 else 0),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        GlyphButton(Symbol.Tools, str(R.string.match_options)) { speedsOpen = !speedsOpen }
    }
    AdaptivePair(
        primary = {
            ScoreRow(shown, 1, m.solo, piece)
            if (animation != null)
                Drops(
                    animation.first,
                    animation.second,
                    c.speed,
                    wood = wood,
                    seed = piece,
                    sound = c.sound,
                ) {
                    playing = null
                }
            else
                PitBoard(b, !m.phone && !paused && !asking, hint, wood, piece, inMatch = true) {
                    drop(it)
                }

            ScoreRow(shown, 0, m.solo, piece)
        },
        secondary = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    animation != null -> Option(R.string.skip) { playing = null }
                    paused -> Lead(R.string.again) { paused = false }
                    m.phone || asking ->
                        Option(R.string.cancel) {
                            paused = true
                            asking = false
                        }
                    else -> {
                        FilledTonalButton(
                            { asking = true },
                            modifier = Modifier.heightIn(min = 48.dp).weight(1f),
                        ) {
                            Glyph(Symbol.Hint, 18.dp)
                            Spacer(Modifier.width(6.dp))
                            Text(str(R.string.hint))
                        }
                        if (m.moves.isNotEmpty())
                            GlyphButton(Symbol.Undo, str(R.string.undo_move)) {
                                val earlier = m.rewind()
                                if (earlier != m) settings(c.copy(match = earlier))
                            }
                        GlyphButton(Symbol.Book, str(R.string.rules), rules)
                    }
                }
            }
            if (!speedsOpen && animation == null && !asking && !m.phone && !paused) {
                val last = m.moves.lastOrNull()
                val again = last != null && last in b.row(b.turn)
                val note =
                    when {
                        again -> str(R.string.extra_again)
                        b.rule.oware -> str(R.string.tip_feed)
                        b.rule == Rule.PALLANGUZHI || b.rule == Rule.CONGKAK ->
                            str(R.string.tip_relay)
                        m.moves.size < 3 -> str(R.string.tip_store)
                        else -> str(R.string.tip_capture)
                    }
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Glyph(
                        if (again) Symbol.Play else Symbol.Book,
                        20.dp,
                        MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (speedsOpen) {
                val speeds = listOf(35, 90, 230, 0)
                Title(str(R.string.speed))
                Select(R.array.speeds, speeds.indexOf(c.speed)) {
                    settings(c.copy(speed = speeds[it]))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(str(R.string.sound), Modifier.weight(1f))
                    Switch(c.sound, { settings(c.copy(sound = it)) })
                }
            }
        },
    )
}

@Composable
fun RuleBook(c: Club, save: (Club) -> Unit, play: () -> Unit) {
    Select(R.array.names, c.rule.ordinal) { save(c.copy(rule = Rule.entries[it])) }
    Text(str(R.string.how))
    Text(names(R.array.guide)[c.rule.ordinal])
    if (c.match?.board?.over != false) Lead(R.string.example, play) else Text(str(R.string.leave))
    Title(str(R.string.animate))
    Text(names(R.array.names)[0])
    val capture = Board(cups = listOf(1, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 4, 0, 0))
    listOf(R.string.sow, R.string.extra, R.string.take).forEachIndexed { i, id ->
        Text(str(id))
        Drops(if (i == 2) capture else Board(), if (i == 1) 2 else 0, 320, true)
    }
}

@Composable
fun Replay(m: Match) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val b = remember(index) { m.at(index) }
    val ctx = LocalContext.current
    val text =
        str(
            R.string.summary,
            names(R.array.names)[m.start.rule.ordinal],
            m.board.score(0),
            m.board.score(1),
            m.moves.joinToString(" · ") { (it % (m.start.rule.n + 1) + 1).toString() },
        )
    Option(R.string.share) {
        val data =
            Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        ctx.startActivity(Intent.createChooser(data, null))
    }
    Title(str(R.string.moves, index, m.moves.size))
    PitBoard(b, mark = m.moves.getOrNull(index))
    Text(str(R.string.score, b.score(0), b.score(1)))
    Line {
        if (index > 0) Option(R.string.prev) { index-- }
        if (index < m.moves.size) Option(R.string.advance) { index++ }
    }
    if (m.moves.isNotEmpty())
        Slider(index.toFloat(), { index = it.toInt() }, valueRange = 0f..m.moves.size.toFloat())
}
