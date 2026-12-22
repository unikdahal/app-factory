package com.inkfernstudio.familybingo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inkfernstudio.familybingo.logic.Motif

/** Our own cross-stitch alphabet. Each letter is seven rows of five, or fewer for narrow ones. */
private val LETTERS: Map<Char, List<String>> = mapOf(
    'A' to ".###. #...# #...# ##### #...# #...# #...#", 'B' to "####. #...# #...# ####. #...# #...# ####.",
    'C' to ".###. #...# #.... #.... #.... #...# .###.", 'D' to "####. #...# #...# #...# #...# #...# ####.",
    'E' to "##### #.... #.... ####. #.... #.... #####", 'F' to "##### #.... #.... ####. #.... #.... #....",
    'G' to ".###. #...# #.... #.### #...# #...# .###.", 'H' to "#...# #...# #...# ##### #...# #...# #...#",
    'I' to "### .#. .#. .#. .#. .#. ###", 'J' to "..### ...#. ...#. ...#. ...#. #..#. .##..",
    'K' to "#...# #..#. #.#.. ##... #.#.. #..#. #...#", 'L' to "#.... #.... #.... #.... #.... #.... #####",
    'M' to "#...# ##.## #.#.# #.#.# #...# #...# #...#", 'N' to "#...# ##..# #.#.# #..## #...# #...# #...#",
    'O' to ".###. #...# #...# #...# #...# #...# .###.", 'P' to "####. #...# #...# ####. #.... #.... #....",
    'Q' to ".###. #...# #...# #...# #.#.# #..#. .##.#", 'R' to "####. #...# #...# ####. #.#.. #..#. #...#",
    'S' to ".#### #.... #.... .###. ....# ....# ####.", 'T' to "##### ..#.. ..#.. ..#.. ..#.. ..#.. ..#..",
    'U' to "#...# #...# #...# #...# #...# #...# .###.", 'V' to "#...# #...# #...# #...# #...# .#.#. ..#..",
    'W' to "#...# #...# #...# #.#.# #.#.# ##.## #...#", 'X' to "#...# #...# .#.#. ..#.. .#.#. #...# #...#",
    'Y' to "#...# #...# .#.#. ..#.. ..#.. ..#.. ..#..", 'Z' to "##### ....# ...#. ..#.. .#... #.... #####",
    '!' to "# # # # # . #", ' ' to ".. .. .. .. .. .. ..",
).mapValues { it.value.split(" ") }

/** Crosses on a grid. The lower thread is a shade darker than the one that lies over it. */
fun DrawScope.crosses(cells: List<Offset>, cell: Float, color: Color, origin: Offset = Offset.Zero) {
    if (cells.isEmpty()) return
    val under = Path()
    val over = Path()
    val a = cell * .17f
    val b = cell * .83f
    for (at in cells) {
        val x = origin.x + at.x * cell
        val y = origin.y + at.y * cell
        under.moveTo(x + a, y + a)
        under.lineTo(x + b, y + b)
        over.moveTo(x + a, y + b)
        over.lineTo(x + b, y + a)
    }
    // Small stitches need thicker thread to be read
    val thread = Stroke(cell * if (cell < 4.2f.dp.toPx()) .4f else .34f, cap = StrokeCap.Round)
    under.translate(Offset(0f, cell * .13f))
    drawPath(under, Color.Black.copy(alpha = .3f), style = thread)
    under.translate(Offset(0f, -cell * .13f))
    drawPath(under, lerp(color, Color.Black, if (cell < 4.2f.dp.toPx()) .1f else .2f), style = thread)
    drawPath(over, color, style = thread)
}

/** A heading in cross-stitch. It shrinks to fit, and TalkBack reads it as one word. */
@Composable
fun Stitched(text: String, modifier: Modifier = Modifier, color: Color = table.thread, cell: Dp = 4.dp) {
    val cells = remember(text) {
        var x = 0
        val out = ArrayList<Offset>()
        for (letter in text.uppercase()) {
            val rows = LETTERS[letter] ?: LETTERS.getValue(' ')
            rows.forEachIndexed { y, row -> row.forEachIndexed { i, c -> if (c == '#') out += Offset((x + i).toFloat(), y.toFloat()) } }
            x += rows[0].length + 1
        }
        out to (x - 1).coerceAtLeast(1)
    }
    BoxWithConstraints(modifier) {
        val size = minOf(cell, maxWidth / cells.second)
        Canvas(
            Modifier.size(size * cells.second, size * 7.4f).semantics {
                contentDescription = text
                heading()
            },
        ) { crosses(cells.first, size.toPx(), color) }
    }
}

/** One finished game. [sewn] from 0 to 1 shows how far the needle has come. */
@Composable
fun MotifArt(seed: Long, modifier: Modifier = Modifier, sewn: () -> Float = { 1f }) {
    val look = table
    val motif = remember(seed) { Motif.of(seed) }
    Canvas(modifier) { drawMotif(motif, look, sewn()) }
}

fun DrawScope.drawMotif(motif: List<Int>, look: Table, sewn: Float = 1f, origin: Offset = Offset.Zero, side: Float = size.minDimension) {
    val cell = side / Motif.SIZE
    val shown = motif.indices.filter { motif[it] > 0 }.let { it.take((it.size * sewn).toInt()) }
    for (thread in 1..3) {
        crosses(shown.filter { motif[it] == thread }.map { Offset((it % Motif.SIZE).toFloat(), (it / Motif.SIZE).toFloat()) }, cell, look.thread(thread), origin)
    }
}

private val BAND = listOf(
    "..#.....#.........",
    ".#o#...#o#....*...",
    "#o*o#.#o*o#..***..",
    ".#o#...#o#....*...",
    "..#.....#.........",
)

/** An embroidered border that repeats across any width. */
@Composable
fun Band(modifier: Modifier = Modifier, cell: Dp = 3.dp) {
    val look = table
    Canvas(modifier.fillMaxWidth().height(cell * 5.4f)) {
        val c = cell.toPx()
        val wide = BAND[0].length
        val repeat = (size.width / (wide * c)).toInt() + 2
        val left = (size.width - (repeat * wide - 7) * c) / 2
        fun of(mark: Char) = (0 until repeat).flatMap { n ->
            BAND.flatMapIndexed { y, row -> row.indices.filter { row[it] == mark }.map { Offset((n * wide + it).toFloat(), y.toFloat()) } }
        }
        crosses(of('#'), c, look.thread, Offset(left, 0f))
        crosses(of('*'), c, look.gold, Offset(left, 0f))
        crosses(of('o'), c, look.second, Offset(left, 0f))
    }
}

/** A single row of plain stitches, to part one thing from the next. */
@Composable
fun Seam(modifier: Modifier = Modifier, color: Color = table.thread.copy(alpha = .5f)) {
    Canvas(modifier.fillMaxWidth().height(3.dp)) {
        val dash = 7.dp.toPx()
        val gap = 6.dp.toPx()
        var x = 1.dp.toPx()
        while (x + dash < size.width) {
            drawLine(color, Offset(x, size.height / 2), Offset(x + dash, size.height / 2), 1.8f.dp.toPx(), StrokeCap.Round)
            x += dash + gap
        }
    }
}
