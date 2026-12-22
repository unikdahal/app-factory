package com.inkfernstudio.logicbox

import android.graphics.Canvas as Sheet
import android.graphics.Paint
import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.inkfernstudio.logicbox.logic.*
import com.inkfernstudio.logicbox.logic.puzzles.*
import dev.factory.ui.*
import kotlin.math.*
import kotlinx.coroutines.*

fun Sheet.board(p: Puzzle, values: List<Int>, cell: Float, mark: Int = -1, night: Boolean = false) {
    val n = p.n
    val ink = if (night) 0xfff5f3ff.toInt() else 0xff22254f.toInt()
    val blue = if (night) 0xffc1c3ff.toInt() else 0xff4843c0.toInt()
    val mint = if (night) 0xff333960.toInt() else 0xffdcdefc.toInt()
    val white = if (night) 0xff202443.toInt() else 0xffffffff.toInt()
    val pen =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            strokeWidth = cell * .02f
        }
    fun label(text: String, x: Float, y: Float, color: Int = ink, scale: Float = .42f) {
        pen.textSize = cell * scale
        pen.color = color
        drawText(text, x, y - (pen.ascent() + pen.descent()) / 2, pen)
    }
    save()
    translate(cell, cell)
    for (i in values.indices) {
        val x = (i % n) * cell
        val y = (i / n) * cell
        val cx = x + cell / 2
        val cy = y + cell / 2
        val value = values[i]
        val block = p.walls[i]
        pen.color =
            when {
                i == mark -> if (night) 0xff70442d.toInt() else 0xffffcf98.toInt()
                block >= 0 -> ink
                p.fixed[i] != 0 -> mint
                else -> white
            }
        drawRect(x, y, x + cell, y + cell, pen)
        if (block >= 0) {
            if (block == 10 && p.kind == Kind.TENTS) {
                pen.color = mint
                drawCircle(cx, cy - .07f * cell, .23f * cell, pen)
                drawRect(cx - .035f * cell, cy, cx + .035f * cell, cy + .32f * cell, pen)
            } else label(block.toString(), cx, cy, white)
        } else {
            if (value != 0) {
                if (p.kind.numbers)
                    label(
                        if (p.kind == Kind.DOMINO) listOf("", "↑", "→", "↓", "←")[value]
                        else value.toString(),
                        cx,
                        cy,
                        if (p.fixed[i] != 0) ink else blue,
                        .48f,
                    )
                else if (value == 2) label("×", cx, cy)
                else
                    label(
                        when (p.kind) {
                            Kind.STARS,
                            Kind.QUEENS -> "★"
                            Kind.TENTS -> "▲"
                            Kind.LIGHTS -> "☀"
                            else -> "●"
                        },
                        cx,
                        cy,
                        blue,
                        .53f,
                    )
            }
            if (p.fixed[i] != 0) {
                pen.color = ink
                drawCircle(x + cell * .87f, y + cell * .13f, cell * .045f, pen)
            }
            if (p.kind in listOf(Kind.MOSAIC, Kind.HITORI, Kind.RECTANGLES) && p.marks[i] > 0) {
                label(
                    (p.marks[i] - (if (p.kind == Kind.MOSAIC) 1 else 0)).toString(),
                    x + .2f * cell,
                    y + .18f * cell,
                    ink,
                    .26f,
                )
            }
        }
    }
    pen.color = ink
    for (i in 0..n) {
        val thick = cell * .052f
        val thin = cell * .016f
        pen.strokeWidth =
            if (p.kind == Kind.MAGNETS && i % 2 == 0 || p.kind == Kind.SUDOKU && i % (n / 2) == 0)
                thick
            else thin
        drawLine(cell * i, 0f, cell * i, n * cell, pen)
        pen.strokeWidth =
            if (p.kind == Kind.MAGNETS || p.kind == Kind.SUDOKU && i % 2 == 0) thick else thin
        drawLine(0f, cell * i, n * cell, cell * i, pen)
    }
    if (p.kind == Kind.FUTOSHIKI || p.kind == Kind.DOTS) {
        for (i in values.indices) if (p.marks[i] > 0) {
            val x = (i % n + 1) * cell
            val y = (i / n + .5f) * cell
            pen.color = white
            drawCircle(x, y, cell * .15f, pen)
            label(
                if (p.kind == Kind.DOTS) "●" else if (p.marks[i] == 1) ">" else "<",
                x,
                y,
                ink,
                .28f,
            )
        }
    }
    for (j in 0 until 4 * n) {
        val clues = p.side[j]
        val a = (j % n + .5f) * cell
        val edge = if (j >= 2 * n) (n + .5f) * cell else -.5f * cell
        if (j / n % 2 == 0) {
            val text = clues.joinToString(" ")
            label(text, edge, a, ink, minOf(.4f, 1.38f / maxOf(1, text.length)))
        } else
            clues.forEachIndexed { index, v ->
                label(
                    v.toString(),
                    a,
                    edge + (index - (clues.size - 1) / 2f) * cell * .32f,
                    ink,
                    if (clues.size > 1) .31f else .4f,
                )
            }
    }
    restore()
}

@Composable
fun BoardView(
    p: Puzzle,
    cells: List<Int>,
    mark: Int = -1,
    edit: Boolean = false,
    arrow: Boolean = false,
    tap: (Int) -> Unit,
) {
    val n = p.n
    val night = isSystemInDarkTheme()
    val minSize = maxOf(48.dp, 34.dp * LocalDensity.current.fontScale)
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val step = maxOf(minSize, minOf(if (arrow) 52.dp else 78.dp, maxWidth / (n + 2)))
        Box(Modifier.horizontalScroll(rememberScrollState())) {
            Box(
                Modifier.size(step * (n + 2))
                    .clip(RoundedCornerShape(26.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val u = size.width / (n + 2)
                    drawContext.canvas.nativeCanvas.board(p, cells, u, mark, night)
                    if (arrow && mark >= 0) {
                        val end = Offset((mark % n + 1.5f) * u, (mark / n + 1.14f) * u)
                        val red = Color(0xffbc3520)
                        drawLine(red, Offset(end.x, end.y - u * .85f), end, 5f)
                        for (x in listOf(-1, 1)) drawLine(
                            red,
                            end,
                            end + Offset(x * u * .15f, -u * .18f),
                            5f,
                        )
                    }
                }
                for (i in cells.indices) {
                    val value =
                        when {
                            p.walls[i] == 10 && p.kind == Kind.TENTS -> str(R.string.tree)
                            p.walls[i] >= 0 -> str(R.string.wall, p.walls[i])
                            cells[i] == 0 -> str(R.string.blank)
                            p.kind.numbers -> cells[i].toString()
                            else -> str(if (cells[i] == 1) R.string.yes else R.string.no)
                        }
                    val extra =
                        when {
                            p.marks.getOrNull(i) == null || p.marks[i] == 0 -> ""
                            p.kind == Kind.FUTOSHIKI ->
                                str(if (p.marks[i] == 1) R.string.greater else R.string.less)
                            p.kind == Kind.DOTS -> str(R.string.dot)
                            else ->
                                str(R.string.clue, p.marks[i] - if (p.kind == Kind.MOSAIC) 1 else 0)
                        }
                    val description = str(R.string.cell, i / n + 1, i % n + 1, value) + " " + extra
                    Box(
                        Modifier.offset(step * (i % n + 1), step * (i / n + 1))
                            .size(step)
                            .then(
                                if (p.walls[i] < 0 && (edit || p.fixed[i] == 0))
                                    Modifier.clickable { tap(i) }
                                else Modifier
                            )
                            .semantics { contentDescription = description }
                    )
                }
            }
        }
    }
}
