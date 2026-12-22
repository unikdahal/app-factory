package com.inkfernstudio.mancala

import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringArrayResource as names
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.inkfernstudio.mancala.logic.*
import dev.factory.ui.*
import kotlinx.coroutines.*

@Composable
fun Route(c: Club, start: (Match) -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    Text(str(R.string.open))
    Text(str(R.string.passport, c.stamps.size))
    val mapLabel = str(R.string.map)
    Canvas(
        Modifier.fillMaxWidth()
            .height(178.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xff11463e), Color(0xff112e2a))))
            .semantics { contentDescription = mapLabel }
    ) {
        for (i in 0..18) {
            drawCircle(
                Color(0x19c2e1cf),
                size.width * (.15f + i * .025f),
                Offset(size.width, 0f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()),
            )
        }
        var prev = Offset.Zero
        repeat(8) { i ->
            val x = size.width * (.14f + .24f * (if (i < 4) i else 7 - i))
            val y = size.height * (if (i < 4) .28f else .74f)
            val p = Offset(x, y)
            if (i > 0) drawLine(Color.White, prev, p, 3f)
            prev = p
            val radius = size.minDimension * .105f
            drawOval(
                Color(boards[i % 4]),
                Offset(x - radius * 1.4f, y - radius),
                Size(radius * 2.8f, radius * 2),
            )
            drawLine(Color.White, p, Offset(x, y - radius * 1.6f), 3f)
            drawPath(
                Path().apply {
                    moveTo(x, y - radius * 1.6f)
                    lineTo(x + radius, y - radius)
                    lineTo(x, y - radius * .6f)
                    close()
                },
                if (i in c.stamps) Color(0xff6afccd) else Color.White,
            )
            if (i == index)
                drawCircle(
                    Color(0xffffd28c),
                    radius * 1.55f,
                    p,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(5f),
                )
        }
    }
    Select(R.array.flags, index) { index = it }
    Title(str(R.string.country, index + 1, names(R.array.flags)[index]))
    Text(str(if (index in c.stamps) R.string.stamp else R.string.notyet))
    Text(names(R.array.rivals)[index])
    Text(names(R.array.names)[index])
    Text(names(R.array.guide)[index])
    PitBoard(Board(Rule.entries[index]), wood = index % 4, seed = index / 4)
    if (c.match?.board?.over != false)
        Lead(R.string.challenge) {
            start(
                Match(
                    Board(Rule.entries[index]),
                    level = strength(index),
                    seed = c.serial,
                    country = index,
                )
            )
        }
    else Text(str(R.string.lastgame))
}

@Composable
fun <T : Any> Analysis(load: (() -> Unit) -> T, show: @Composable (T) -> Unit) {
    var failed by remember { mutableStateOf(false) }
    var data by remember { mutableStateOf<T?>(null) }
    LaunchedEffect(Unit) {
        data =
            withTimeoutOrNull(8000) {
                withContext(Dispatchers.Default) {
                    val ctx = currentCoroutineContext()
                    load { ctx.ensureActive() }
                }
            }
        failed = data == null
    }
    if (failed) Text(str(R.string.error)) else data?.let { show(it) } ?: CircularProgressIndicator()
}

@Composable
fun Tactics(c: Club, save: (Club) -> Unit) {
    Analysis({ check -> exercises(check) }) { all ->
        var index by rememberSaveable {
            mutableIntStateOf((0..199).firstOrNull { it !in c.solved } ?: 0)
        }
        val p = all[index]
        var played by rememberSaveable(index) { mutableStateOf<Int?>(null) }
        var reveal by rememberSaveable(index) { mutableStateOf(false) }
        Text(str(R.string.progress, c.solved.size))
        Title(str(R.string.position, index + 1, names(R.array.bands)[index / 50]))
        Text(str(R.string.target, p.goal))
        PitBoard(p.b, true, if (reveal) p.answer else played, c.wood, c.seedType) { i ->
            played = i
            if (i == p.answer) save(c.copy(solved = c.solved + index))
        }
        played?.let { i ->
            Text(
                if (i == p.answer) str(R.string.right)
                else str(R.string.wrong, p.b.play(i).score(0) - p.b.score(0))
            )
        }
        if (reveal) Text(str(R.string.nextpit, p.answer + 1))
        Line {
            if (index > 0) Option(R.string.prev) { index-- }
            if (index < 199) Option(R.string.advance) { index++ }
            Option(R.string.hints) { reveal = true }
        }
        Slider(index.toFloat(), { index = it.toInt() }, valueRange = 0f..199f)
    }
}

@Composable
fun Coach(m: Match) {
    Text(str(R.string.analysis))
    Analysis({ check -> coach(m, check) }) { tips ->
        if (tips.isEmpty()) Text(str(R.string.nochoice))
        tips.forEach { t ->
            val first = t.board.row(t.board.turn).first
            val played = t.played - first + 1
            Text(
                if (t.cost == 0) str(R.string.fine, t.index + 1, played)
                else str(R.string.tip, t.index + 1, t.best - first + 1, played, t.cost)
            )
            PitBoard(t.board, mark = if (t.cost == 0) t.played else t.best)
        }
    }
}

@Composable
fun Cup(c: Club, start: (Match) -> Unit) {
    Title(str(R.string.cupcount, c.cups))
    Text(str(R.string.brief))
    val old = c.match
    val canPlay = old == null || old.board.over
    if (!canPlay) {
        Text(str(R.string.lastgame))
        return
    }
    val carried = old?.field.orEmpty()
    val tie = old?.board?.winner == -1 && carried.isNotEmpty()
    val won = old?.board?.winner == 0 && carried.isNotEmpty()
    if (won && carried.size == 1) Title(str(R.string.champ))
    Analysis({ check ->
        when {
            tie -> carried
            won && carried.size > 1 -> advance(carried, c.serial, check)
            else -> draw(c.serial, check)
        }
    }) { field ->
        Title(
            str(
                R.string.versus,
                when (field.size) {
                    7 -> 1
                    3 -> 2
                    else -> 3
                },
                names(R.array.rivals)[field.first()],
            )
        )
        Lead(
            when {
                tie -> R.string.drawagain
                field.size == 7 -> R.string.enter
                else -> R.string.advancecup
            }
        ) {
            start(Match(seed = c.serial, level = strength(field.first()), field = field))
        }
        field.drop(1).forEach { Text(names(R.array.rivals)[it]) }
    }
}
