package com.inkfernstudio.twoplayerpack

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.inkfernstudio.twoplayerpack.logic.*

/** Any of the three turn games. [onMove] is null when nobody may move. */
@Composable
fun Board(position: Position, name: (Side) -> String, modifier: Modifier = Modifier, onMove: ((Int) -> Unit)? = null) = when (position) {
    is TicTacToe -> Grid(position, name, modifier, onMove)
    is Dots -> Lines(position, name, modifier, onMove)
    is Four -> Drop(position, name, modifier, onMove)
}

/** Runs from 0 to 1 each time a move is made, and is already 1 for a board that was there before. */
@Composable
private fun arrival(moves: Int, spec: AnimationSpec<Float>): Float {
    val grown = remember { Animatable(1f) }
    var seen by remember { mutableIntStateOf(moves) }
    // Without this, a new stone would flash at its place for one frame.
    val fresh = moves > seen
    LaunchedEffect(moves) {
        if (moves > seen) {
            grown.snapTo(0f)
            seen = moves
            grown.animateTo(1f, spec)
        } else {
            seen = moves
            grown.snapTo(1f)
        }
    }
    return if (fresh) 0f else grown.value
}

@Composable
private fun celebration(on: Boolean): Float {
    val shown by animateFloatAsState(if (on) 1f else 0f, tween(if (on) 520 else 0, 240), label = "line")
    return shown
}

@Composable
private fun Grid(b: TicTacToe, name: (Side) -> String, modifier: Modifier, onMove: ((Int) -> Unit)?) {
    val p = LocalPalette.current
    val grown = arrival(b.moves.size, tween(260, easing = LinearOutSlowInEasing))
    val won = celebration(b.winner != null)
    Box(modifier.aspectRatio(1f)) {
        Canvas(Modifier.fillMaxSize()) {
            val gap = size.width * 0.028f
            val cell = (size.width - gap * (b.size - 1)) / b.size
            val lip = cell * 0.07f
            for (i in b.cells.indices) {
                val at = Offset((i % b.size) * (cell + gap), (i / b.size) * (cell + gap))
                val owner = b.cells[i]
                val inLine = i in b.line
                val face = if (inLine && owner != null) lerp(p.card, p.of(owner), won) else p.card
                val round = CornerRadius(cell * 0.2f)
                drawRoundRect(if (inLine && owner != null) lerp(p.cardLip, p.lip(owner), won) else p.cardLip, at + Offset(0f, lip), Size(cell, cell - lip), round)
                drawRoundRect(face, at, Size(cell, cell - lip), round)
                if (owner != null) {
                    val center = at + Offset(cell / 2, (cell - lip) / 2)
                    val part = if (i == b.moves.last()) grown else 1f
                    val r = cell * 0.3f
                    val color = if (inLine) lerp(p.of(owner), Color.White, won) else p.of(owner)
                    mark(owner, center + Offset(0f, lip * 0.7f), r, p.lip(owner).copy(alpha = if (p.dark) 0.8f else 0.35f), grown = part)
                    mark(owner, center, r, color, grown = part)
                }
            }
        }
        Column(Modifier.fillMaxSize()) {
            for (row in 0 until b.size) Row(Modifier.weight(1f)) {
                for (col in 0 until b.size) {
                    val i = row * b.size + col
                    val what = b.cells[i]?.let { name(it) } ?: stringResource(R.string.free)
                    val label = stringResource(R.string.cell, row + 1, col + 1, what)
                    Box(
                        Modifier.weight(1f).fillMaxHeight()
                            .then(
                                if (onMove != null && b.cells[i] == null) Modifier.clickable(null, null) { onMove(i) } else Modifier,
                            )
                            .semantics { contentDescription = label },
                    )
                }
            }
        }
    }
}

@Composable
private fun Lines(b: Dots, name: (Side) -> String, modifier: Modifier, onMove: ((Int) -> Unit)?) {
    val p = LocalPalette.current
    val grown = arrival(b.moves.size, tween(240, easing = FastOutSlowInEasing))
    val move by rememberUpdatedState(onMove)
    val now by rememberUpdatedState(b)
    var ghost by remember { mutableStateOf<Int?>(null) }
    val inset = 0.055f
    val score = stringResource(R.string.boxes_said, name(Side.EMBER), b.score(Side.EMBER), name(Side.INDIGO), b.score(Side.INDIGO))
    BoxWithConstraints(
        modifier.aspectRatio(1f).semantics { contentDescription = score }.pointerInput(b.size) {
            awaitEachGesture {
                val down = awaitFirstDown()
                fun near(at: Offset): Int? {
                    val step = size.width * (1 - 2 * inset) / b.size
                    return Dots.nearest(now, at.x / step - inset * size.width / step, at.y / step - inset * size.height / step)
                }
                if (move == null) return@awaitEachGesture
                ghost = near(down.position)
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        ghost?.let { line -> move?.invoke(line) }
                        change.consume()
                        break
                    }
                    ghost = near(change.position)
                    change.consume()
                }
                ghost = null
            }
        },
    ) {
        val step = maxWidth * (1 - 2 * inset) / b.size
        Canvas(Modifier.fillMaxSize()) {
            val pad = size.width * inset
            val s = (size.width - 2 * pad) / b.size
            val across = Dots.horizontal(b.size)
            drawRoundRect(p.cardLip, Offset(0f, s * 0.08f), Size(size.width, size.height - s * 0.08f), CornerRadius(s * 0.4f))
            drawRoundRect(p.card, Offset.Zero, Size(size.width, size.height - s * 0.08f), CornerRadius(s * 0.4f))
            fun dot(row: Int, col: Int) = Offset(pad + col * s, pad + row * s * 0.985f)
            val last = b.moves.lastOrNull()
            val fresh = if (last == null) emptyList() else Dots.boxesOf(b.size, last)
            b.boxes.forEachIndexed { i, owner ->
                if (owner != null) {
                    val part = if (i in fresh) grown else 1f
                    val a = dot(i / b.size, i % b.size)
                    val c = a + Offset(s / 2, s / 2)
                    val half = s * 0.4f * part
                    drawRoundRect(lerp(p.card, p.of(owner), if (p.dark) 0.45f else 0.26f), c - Offset(half, half), Size(2 * half, 2 * half), CornerRadius(s * 0.16f))
                    mark(owner, c, s * 0.2f, p.of(owner), grown = part)
                }
            }
            fun ends(line: Int): Pair<Offset, Offset> = if (line < across) {
                dot(line / b.size, line % b.size) to dot(line / b.size, line % b.size + 1)
            } else {
                val k = line - across
                dot(k / (b.size + 1), k % (b.size + 1)) to dot(k / (b.size + 1) + 1, k % (b.size + 1))
            }
            b.lines.forEachIndexed { i, owner ->
                val (from, to) = ends(i)
                if (owner == null) {
                    drawLine(p.soft.copy(alpha = 0.16f), from, to, s * 0.05f, StrokeCap.Round)
                } else {
                    val end = if (i == last) from + (to - from) * grown else to
                    drawLine(p.of(owner), from, end, s * 0.13f, StrokeCap.Round)
                }
            }
            ghost?.let {
                val (from, to) = ends(it)
                drawLine(p.of(b.turn).copy(alpha = 0.45f), from, to, s * 0.2f, StrokeCap.Round)
            }
            for (row in 0..b.size) for (col in 0..b.size) drawCircle(p.ink, s * 0.095f, dot(row, col))
        }
        // One node per free line, for TalkBack and switch access. Fingers use the whole board above.
        if (onMove != null) {
            val across = Dots.horizontal(b.size)
            val pad = maxWidth * inset
            for (line in b.legal()) key(line) {
                val flat = line < across
                val row = if (flat) line / b.size else (line - across) / (b.size + 1)
                val col = if (flat) line % b.size else (line - across) % (b.size + 1)
                val label = stringResource(if (flat) R.string.line_flat else R.string.line_tall, row + 1, col + 1)
                val thick = step * 0.36f
                Box(
                    Modifier
                        .offset(pad + step * col - if (flat) 0.dp else thick / 2, pad + step * row - if (flat) thick / 2 else 0.dp)
                        .size(if (flat) step else thick, if (flat) thick else step)
                        .semantics {
                            contentDescription = label
                            onClick {
                                onMove(line)
                                true
                            }
                        },
                )
            }
        }
    }
}

@Composable
private fun Drop(b: Four, name: (Side) -> String, modifier: Modifier, onMove: ((Int) -> Unit)?) {
    val p = LocalPalette.current
    val fall = arrival(b.moves.size, spring(dampingRatio = 0.62f, stiffness = 190f))
    val won = celebration(b.winner != null)
    val move by rememberUpdatedState(onMove)
    val now by rememberUpdatedState(b)
    var over by remember { mutableStateOf<Int?>(null) }
    Box(
        modifier.aspectRatio(1f).pointerInput(b.columns) {
            awaitEachGesture {
                val down = awaitFirstDown()
                if (move == null) return@awaitEachGesture
                fun column(x: Float) = (x / size.width * b.columns).toInt().coerceIn(0, b.columns - 1)
                over = column(down.position.x)
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        over?.let { if (it in now.legal()) move?.invoke(it) }
                        change.consume()
                        break
                    }
                    over = column(change.position.x)
                    change.consume()
                }
                over = null
            }
        },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val s = size.width / b.columns
            val top = s
            val r = s * 0.4f
            fun center(col: Int, row: Int) = Offset((col + 0.5f) * s, top + (b.rows - row - 0.5f) * s)
            drawRoundRect(p.tray, Offset(s * 0.1f, top + s * 0.1f), Size(size.width - s * 0.2f, size.height - top - s * 0.2f), CornerRadius(s * 0.3f))
            over?.let { col ->
                drawRoundRect(p.of(b.turn).copy(alpha = 0.25f), Offset(col * s, top), Size(s, size.height - top), CornerRadius(s * 0.3f))
            }
            val last = b.moves.lastOrNull()
            for (col in 0 until b.columns) for (row in 0 until b.rows) {
                val owner = b.at(col, row) ?: continue
                val home = center(col, row)
                val moving = col == last && row == b.height(col) - 1
                val at = if (moving) Offset(home.x, s * 0.5f + (home.y - s * 0.5f) * fall) else home
                stone(owner, at, r, p)
            }
            val plate = Path().apply {
                fillType = PathFillType.EvenOdd
                addRoundRect(RoundRect(Rect(0f, top, size.width, size.height - s * 0.1f), CornerRadius(s * 0.36f)))
                for (col in 0 until b.columns) for (row in 0 until b.rows) addOval(Rect(center(col, row), s * 0.385f))
            }
            val under = Path().apply {
                fillType = PathFillType.EvenOdd
                addRoundRect(RoundRect(Rect(0f, size.height - s * 0.6f, size.width, size.height), CornerRadius(s * 0.36f)))
                addRect(Rect(0f, size.height - s * 0.6f, size.width, size.height - s * 0.42f))
            }
            drawPath(plate, p.plate)
            clipBelow(size.height - s * 0.42f) { drawPath(under, p.plateLip) }
            drawPath(plate, p.plate)
            for (col in 0 until b.columns) for (row in 0 until b.rows) {
                drawCircle(p.plateLip.copy(alpha = 0.55f), s * 0.385f, center(col, row), style = Stroke(s * 0.05f))
            }
            if (won > 0f) b.line.forEach {
                drawCircle(Color.White, s * 0.4f * won, center(it % b.columns, it / b.columns), style = Stroke(s * 0.1f))
            }
            // The next stone waits above the board, or above the column under the finger.
            if (onMove != null) {
                val col = over ?: (b.columns / 2)
                stone(b.turn, Offset((col + 0.5f) * s, s * 0.46f), r * 0.92f, p, if (over == null) 0.55f else 1f)
            }
        }
        Row(Modifier.fillMaxSize()) {
            for (col in 0 until b.columns) {
                val label = stringResource(R.string.column, col + 1, b.height(col))
                Box(
                    Modifier.weight(1f).fillMaxHeight().semantics {
                        contentDescription = label
                        if (onMove != null && b.height(col) < b.rows) {
                            onClick {
                                onMove(col)
                                true
                            }
                        }
                    },
                )
            }
        }
    }
}

private inline fun DrawScope.clipBelow(y: Float, block: DrawScope.() -> Unit) {
    drawContext.canvas.save()
    drawContext.canvas.clipRect(0f, y, size.width, size.height)
    block()
    drawContext.canvas.restore()
}

fun DrawScope.stone(side: Side, at: Offset, radius: Float, p: Palette, alpha: Float = 1f) {
    drawCircle(p.lip(side).copy(alpha = alpha), radius, at)
    drawCircle(p.of(side).copy(alpha = alpha), radius * 0.86f, at)
    mark(side, at, radius * 0.46f, Color.White.copy(alpha = 0.9f * alpha), radius * 0.2f)
}
