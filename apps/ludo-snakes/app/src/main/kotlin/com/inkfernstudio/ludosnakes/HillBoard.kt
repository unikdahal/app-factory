package com.inkfernstudio.ludosnakes

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.inkfernstudio.ludosnakes.logic.Hill
import com.inkfernstudio.ludosnakes.logic.HillLayout
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt

/** The skin of a snake: back, belly, marks. */
private class Skin(val back: Color, val deep: Color, val belly: Color, val mark: Color)

private val skins = listOf(
    Skin(Color(0xFF2E8C74), Color(0xFF12493E), Color(0xFFFFE9B8), Color(0xFFF6B73C)),
    Skin(Color(0xFFD9502F), Color(0xFF7E2010), Color(0xFFFFE7C2), Color(0xFFFFC95C)),
    Skin(Color(0xFF4468C4), Color(0xFF1C2F70), Color(0xFFE9EEFF), Color(0xFFF7A9A0)),
    Skin(Color(0xFFEBA01E), Color(0xFF8A4E05), Color(0xFFFFF5D6), Color(0xFFC63A24)),
    Skin(Color(0xFF8A4AA0), Color(0xFF47205A), Color(0xFFFBE6FF), Color(0xFFFFD166)),
    Skin(Color(0xFF6FA43A), Color(0xFF2F5512), Color(0xFFF7F8CF), Color(0xFF2D6B6E)),
)

/** A snakes and ladders board with everything but the pieces. */
fun DrawScope.hillBoard(p: Painted, hill: Hill) {
    frame(p)
    val w = size.width
    val f = w * FRAME
    val u = (w - f * 2) / hill.side
    val inside = roundRect(Rect(f, f, w - f, w - f), u * .2f)
    drawPath(inside, p.line)
    clipPath(inside) {
        for (square in 1..hill.last) {
            val m = HillLayout.middle(hill, square)
            val at = Offset(f + (m.x - .5f) * u, f + (m.y - .5f) * u)
            val top = square == hill.last
            val colour = when {
                top -> Ink.Saffron
                square % 2 == 0 -> p.paper
                (square / hill.side) % 2 == 0 -> p.other
                else -> lerp(p.other, p.paper, .35f)
            }
            val gap = u * .028f
            drawRoundRect(colour, Offset(at.x + gap, at.y + gap), Size(u - gap * 2, u - gap * 2), CornerRadius(u * .12f, u * .12f))
            val c = Offset(at.x + u * .5f, at.y + u * .5f)
            if (top) {
                repeat(16) { drawPath(petal(polar(c, u * .2f, it * 22.5f), u * .27f, u * .13f, it * 22.5f), if (it % 2 == 0) Ink.Vermilion else Ink.Ivory) }
                drawCircle(Ink.Vermilion, u * .24f, c)
                number(square, c, u * .19f, Ink.Ivory)
            } else {
                if (square % 7 == 3 && square !in hill.ladders && square !in hill.snakes) {
                    flower(Offset(at.x + u * .76f, at.y + u * .76f), u * .13f, 5, p.ink, p.paper, turn = square * 11f, fat = 1f)
                }
                number(square, Offset(at.x + u * (if (square > 9) .27f else .19f), at.y + u * .22f), u * .22f, p.ink)
            }
        }
        for ((foot, head) in hill.ladders) ladder(hill, foot, head, Offset(f, f), u)
        hill.snakes.entries.sortedBy { it.key - it.value }.asReversed().forEachIndexed { i, (head, tail) ->
            snake(hill, head, tail, Offset(f, f), u, i)
        }
    }
}

private fun DrawScope.ladder(hill: Hill, foot: Int, head: Int, at: Offset, u: Float) {
    val a = HillLayout.middle(hill, foot).let { Offset(at.x + (it.x + .16f) * u, at.y + (it.y + .16f) * u) }
    val b = HillLayout.middle(hill, head).let { Offset(at.x + (it.x + .16f) * u, at.y + (it.y - .1f) * u) }
    val d = b - a
    val length = d.getDistance()
    val n = Offset(-d.y / length, d.x / length)
    val half = u * .17f
    val wood = Color(0xFFC98A3C)
    val dark = Color(0xFF6E3F12)
    val shadow = Offset(u * .07f, u * .07f)
    for (side in listOf(-1f, 1f)) {
        drawLine(Color(0x40200E04), a + n * (half * side) + shadow, b + n * (half * side) + shadow, u * .1f, StrokeCap.Round)
    }
    val rungs = maxOf(2, (length / (u * .36f)).roundToInt())
    for (i in 1 until rungs) {
        val c = a + d * (i.toFloat() / rungs)
        drawLine(dark, c - n * half, c + n * half, u * .105f, StrokeCap.Round)
        drawLine(Color(0xFFF1C67A), c - n * half, c + n * half, u * .06f, StrokeCap.Round)
    }
    for (side in listOf(-1f, 1f)) {
        val p = a + n * (half * side)
        val q = b + n * (half * side)
        drawLine(dark, p, q, u * .125f, StrokeCap.Round)
        drawLine(wood, p, q, u * .085f, StrokeCap.Round)
        drawLine(Color(0xFFF3CC86), p - n * (u * .016f), q - n * (u * .016f), u * .024f, StrokeCap.Round)
        // Red cord where the rungs are tied.
        for (i in 1 until rungs) {
            val c = p + d * (i.toFloat() / rungs)
            drawLine(Ink.Vermilion, c - n * (u * .055f), c + n * (u * .055f), u * .04f, StrokeCap.Round)
        }
    }
}

/** How thick a snake is at [t] of the way from head to tail, as a part of its full width. */
private fun girth(t: Float): Float = when {
    t < .08f -> .72f + t / .08f * .28f
    t < .55f -> 1f
    else -> (1f - (t - .55f) / .45f).coerceAtLeast(0f).let { .1f + .9f * it }
}

private fun DrawScope.snake(hill: Hill, head: Int, tail: Int, at: Offset, u: Float, index: Int) {
    val skin = skins[index % skins.size]
    val a = HillLayout.middle(hill, head)
    val b = HillLayout.middle(hill, tail)
    val length = Offset(b.x - a.x, b.y - a.y).getDistance()
    val steps = (length * 14).roundToInt().coerceIn(28, 160)
    val spine = List(steps + 1) { i -> HillLayout.snake(hill, head, tail, i.toFloat() / steps).let { Offset(at.x + it.x * u, at.y + it.y * u) } }
    val thick = u * (.27f + (length * .012f).coerceAtMost(.09f))

    drawPath(taper(spine.map { it + Offset(u * .07f, u * .09f) }) { thick * 1.05f * girth(it) }, Color(0x4A1C0C04))
    drawPath(taper(spine) { thick * girth(it) + u * .05f }, skin.deep)
    drawPath(taper(spine) { thick * girth(it) }, skin.back)
    // A lit side and painted marks down the back.
    drawPath(taper(spine.map { it + Offset(-thick * .16f, -thick * .16f) }) { thick * girth(it) * .34f }, skin.back.light(.28f))
    val gap = maxOf(1, (steps / (length * 2.5f)).roundToInt())
    var i = gap + 2
    var turn = 0
    while (i < steps - 3) {
        val p = spine[i]
        val angle = atan2(spine[i + 1].y - spine[i - 1].y, spine[i + 1].x - spine[i - 1].x) * 180f / PI.toFloat()
        val r = thick * girth(i.toFloat() / steps)
        if (turn % 2 == 0) {
            drawPath(petal(polar(p, r * .42f, angle + 180f), r * .84f, r * .62f, angle), skin.mark)
            drawCircle(skin.deep, r * .13f, polar(p, r * .16f, angle))
        } else {
            drawCircle(skin.belly, r * .13f, p)
            drawCircle(skin.belly, r * .09f, polar(p, r * .3f, angle + 90f))
            drawCircle(skin.belly, r * .09f, polar(p, r * .3f, angle - 90f))
        }
        i += gap
        turn++
    }
    snakeHead(skin, spine, thick, u)
}

private fun DrawScope.snakeHead(skin: Skin, spine: List<Offset>, thick: Float, u: Float) {
    val neck = spine[minOf(4, spine.lastIndex)]
    val h = spine[0]
    val angle = atan2(h.y - neck.y, h.x - neck.x) * 180f / PI.toFloat()
    val r = maxOf(thick * .82f, u * .235f)
    rotate(angle, h) {
        // Everything here is drawn looking to the right.
        val tongue = Path()
        tongue.moveTo(h.x + r * .9f, h.y)
        tongue.quadraticTo(h.x + r * 1.3f, h.y - r * .16f, h.x + r * 1.5f, h.y)
        drawPath(tongue, Ink.Vermilion, style = Stroke(r * .13f, cap = StrokeCap.Round))
        drawLine(Ink.Vermilion, Offset(h.x + r * 1.5f, h.y), Offset(h.x + r * 1.75f, h.y - r * .18f), r * .11f, StrokeCap.Round)
        drawLine(Ink.Vermilion, Offset(h.x + r * 1.5f, h.y), Offset(h.x + r * 1.75f, h.y + r * .18f), r * .11f, StrokeCap.Round)
        fun skull(grow: Float): Path {
            val path = Path()
            val g = r * grow
            path.moveTo(h.x - g * 1.0f, h.y)
            path.cubicTo(h.x - g * .95f, h.y - g * .95f, h.x - g * .05f, h.y - g * 1.1f, h.x + g * .45f, h.y - g * .72f)
            path.cubicTo(h.x + g * .98f, h.y - g * .5f, h.x + g * 1.12f, h.y - g * .2f, h.x + g * 1.12f, h.y)
            path.cubicTo(h.x + g * 1.12f, h.y + g * .2f, h.x + g * .98f, h.y + g * .5f, h.x + g * .45f, h.y + g * .72f)
            path.cubicTo(h.x - g * .05f, h.y + g * 1.1f, h.x - g * .95f, h.y + g * .95f, h.x - g * 1.0f, h.y)
            path.close()
            return path
        }
        drawPath(skull(1.12f), skin.deep)
        drawPath(skull(1f), skin.back.light(.08f))
        drawPath(petal(Offset(h.x - r * .9f, h.y), r * .95f, r * .5f, 0f), skin.mark)
        for (side in listOf(-1f, 1f)) {
            val eye = Offset(h.x + r * .28f, h.y + side * r * .5f)
            drawCircle(skin.deep, r * .36f, eye)
            drawCircle(Color.White, r * .3f, eye)
            drawCircle(Ink.Soot, r * .17f, eye + Offset(r * .06f, -side * r * .02f))
            drawCircle(Color.White, r * .06f, eye + Offset(r * .11f, -r * .06f))
            drawCircle(Color(0x66FF8A70), r * .15f, Offset(h.x + r * .72f, h.y + side * r * .34f))
            drawCircle(skin.deep, r * .05f, Offset(h.x + r * .98f, h.y + side * r * .13f))
        }
    }
}
