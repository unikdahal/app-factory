package com.inkfernstudio.ludosnakes

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import com.inkfernstudio.ludosnakes.logic.LudoLayout
import com.inkfernstudio.ludosnakes.logic.Paint
import com.inkfernstudio.ludosnakes.logic.Spot

/** The colours one board is painted with. */
class Painted(val frame: Color, val petal: Color, val dot: Color, val paper: Color, val other: Color, val line: Color, val ink: Color)

fun painted(paint: Paint): Painted = when (paint) {
    Paint.COURTYARD -> Painted(Color(0xFF8E2415), Ink.Saffron, Ink.Ivory, Color(0xFFFDF4DF), Color(0xFFF6DFB0), Color(0xFFD9BC82), Color(0xFF7A3B1C))
    Paint.MONSOON -> Painted(Color(0xFF0B4650), Color(0xFF7CC7BC), Ink.Ivory, Color(0xFFF1F6EC), Color(0xFFC6E2D8), Color(0xFF94BDB2), Color(0xFF1C5B5C))
    Paint.MARIGOLD -> Painted(Color(0xFFBD6A0C), Color(0xFFFFE2A0), Ink.Vermilion, Color(0xFFFFF7DE), Color(0xFFFFDB8A), Color(0xFFE3B24E), Color(0xFF8E4A08))
    Paint.WINTER -> Painted(Color(0xFF2A3466), Color(0xFFB9C8EE), Ink.Ivory, Color(0xFFF6F6F8), Color(0xFFD3DCEE), Color(0xFFA5B3D2), Color(0xFF35437A))
}

/** The part of a board's width that its frame takes on each side. */
const val FRAME = .036f

/** The wooden frame that both boards lie in, with petals along every side and a flower in each corner. */
fun DrawScope.frame(p: Painted) {
    val w = size.width
    val f = w * FRAME
    lacquer(Rect(0f, 0f, w, w + f * .55f), p.frame, f * .95f, f * .55f, gleam = .12f)
    val m = f * .5f
    val gap = f * 1.75f
    val leaf = f * .55f
    petalRow(Offset(f * 1.6f, m), Offset(w - f * 1.6f, m), gap, leaf, p.petal, p.dot)
    petalRow(Offset(f * 1.6f, w - m), Offset(w - f * 1.6f, w - m), gap, leaf, p.petal, p.dot)
    petalRow(Offset(m, f * 1.6f), Offset(m, w - f * 1.6f), gap, leaf, p.petal, p.dot)
    petalRow(Offset(w - m, f * 1.6f), Offset(w - m, w - f * 1.6f), gap, leaf, p.petal, p.dot)
    for (x in listOf(f * .72f, w - f * .72f)) for (y in listOf(f * .72f, w - f * .72f)) flower(Offset(x, y), f * .56f, 8, p.dot, p.petal)
}

/** A ludo board for [colours]. The other corners stay unpainted. */
fun DrawScope.ludoBoard(p: Painted, colours: Collection<Int>, stars: Boolean = true) {
    frame(p)
    val w = size.width
    val f = w * FRAME
    val u = (w - f * 2) / LudoLayout.SIZE
    fun at(x: Float, y: Float) = Offset(f + x * u, f + y * u)
    val inside = roundRect(Rect(f, f, w - f, w - f), u * .35f)
    drawPath(inside, p.line)
    clipPath(inside) {
        LudoLayout.road.forEachIndexed { square, (x, y) ->
            val side = square / 13
            val start = Spot.isStart(square) && side in colours
            tile(at(x.toFloat(), y.toFloat()), u, if (start) Ink.sides[side] else if ((x + y) % 2 == 0) p.paper else lerpPaper(p))
            val mid = at(x + .5f, y + .5f)
            if (start) {
                // An arrow of petals shows the way out.
                val way = -90f + side * 90f
                for (i in 0..2) drawPath(petal(polar(mid, u * (.34f - i * .27f), way + 180f), u * .3f, u * .3f, way), Ink.Ivory, alpha = 1f - i * .22f)
            } else if (stars && Spot.isStar(square)) {
                drawCircle(p.other, u * .42f, mid)
                flower(mid, u * .4f, 8, p.ink, p.paper, fat = .9f)
                drawCircle(Ink.Saffron, u * .07f, mid)
            }
        }
        for (side in 0..3) {
            val live = side in colours
            LudoLayout.lane(side).forEachIndexed { i, (x, y) ->
                tile(at(x.toFloat(), y.toFloat()), u, if (live) Ink.sides[side].light(.05f) else p.other)
                if (live) {
                    val way = -90f + side * 90f
                    drawPath(petal(polar(at(x + .5f, y + .5f), u * .3f, way + 180f), u * .6f, u * .3f, way), Ink.Ivory, alpha = .35f + i * .13f)
                }
            }
            courtyard(p, side, live, at(if (side < 2) 0f else 9f, if (side == 0 || side == 3) 9f else 0f), u)
        }
        middle(p, colours, at(6f, 6f), u)
    }
}

private fun lerpPaper(p: Painted): Color = androidx.compose.ui.graphics.lerp(p.paper, p.other, .42f)

private fun DrawScope.tile(at: Offset, u: Float, colour: Color) {
    val gap = u * .045f
    drawRoundRect(colour, Offset(at.x + gap, at.y + gap), Size(u - gap * 2, u - gap * 2), CornerRadius(u * .16f, u * .16f))
}

private fun DrawScope.courtyard(p: Painted, side: Int, live: Boolean, at: Offset, u: Float) {
    val main = if (live) Ink.sides[side] else p.other
    val deep = if (live) Ink.sidesDeep[side] else p.line
    val box = Rect(at.x + u * .06f, at.y + u * .06f, at.x + u * 5.94f, at.y + u * 5.94f)
    drawRoundRect(Brush.linearGradient(listOf(main.light(.10f), main, main.dark(.12f)), box.topLeft, Offset(box.right, box.bottom)), box.topLeft, box.size, CornerRadius(u * .5f, u * .5f))
    drawRoundRect(deep, Offset(box.left + u * .22f, box.top + u * .22f), Size(box.width - u * .44f, box.height - u * .44f), CornerRadius(u * .36f, u * .36f), style = Stroke(u * .05f), alpha = .8f)
    val c = box.center
    // Four corner sprigs.
    for ((i, a) in listOf(-135f, -45f, 45f, 135f).withIndex()) {
        val spot = polar(c, u * 3.52f, a)
        drawPath(petal(spot, u * .78f, u * .34f, a + 180f), if (live) Ink.Ivory else p.line)
        drawPath(petal(spot, u * .62f, u * .24f, a + 128f), if (live) p.petal else p.line, alpha = .95f)
        drawPath(petal(spot, u * .62f, u * .24f, a - 128f), if (live) p.petal else p.line, alpha = .95f)
        if (i >= 0) drawCircle(deep, u * .09f, spot)
    }
    // The paved court: a ring of petals round a plain round floor.
    drawCircle(deep, u * 2.42f, c, alpha = .35f)
    repeat(28) { drawPath(petal(polar(c, u * 2.02f, it * 360f / 28), u * .5f, u * .34f, it * 360f / 28), if (live) Ink.Ivory else p.paper) }
    drawCircle(Brush.radialGradient(0f to p.paper, .8f to p.paper, 1f to p.other, center = c, radius = u * 2.14f), u * 2.14f, c)
    drawCircle(main, u * 2.0f, c, style = Stroke(u * .05f), alpha = .6f)
    sign(side, c, u * .42f, main, p.paper)
    for (piece in 0..3) {
        val (x, y) = LudoLayout.yard(side, piece)
        val spot = Offset(c.x + (x - if (side < 2) 3f else 12f) * u, c.y + (y - if (side == 0 || side == 3) 12f else 3f) * u)
        // A shallow dish, darker at the top where the light doesn't reach.
        drawCircle(Brush.verticalGradient(listOf(main.light(.18f).dark(.16f), main.light(.62f)), spot.y - u * .5f, spot.y + u * .5f), u * .5f, spot)
        drawCircle(Brush.verticalGradient(listOf(main.light(.52f), main.light(.80f)), spot.y - u * .42f, spot.y + u * .42f), u * .42f, spot)
    }
}

private fun DrawScope.middle(p: Painted, colours: Collection<Int>, at: Offset, u: Float) {
    val c = Offset(at.x + u * 1.5f, at.y + u * 1.5f)
    for (side in 0..3) {
        val live = side in colours
        val main = if (live) Ink.sides[side] else p.other
        val way = 90f + side * 90f
        val a = polar(c, u * 2.06f, way - 45f)
        val b = polar(c, u * 2.06f, way + 45f)
        val wedge = shape(listOf(c, a, b))
        drawPath(wedge, main)
        clipPath(wedge) {
            repeat(5) { drawPath(petal(c, u * (1.55f - (it % 2) * .22f), u * .42f, way - 36f + it * 18f), if (it % 2 == 0) main.light(.34f) else main.dark(.16f)) }
        }
        drawPath(wedge, p.paper, style = Stroke(u * .07f))
    }
    repeat(16) { drawPath(petal(polar(c, u * .32f, it * 22.5f), u * .26f, u * .15f, it * 22.5f), p.petal) }
    drawCircle(p.frame, u * .4f, c)
    flower(c, u * .34f, 8, Ink.Ivory, Ink.Saffron)
}
