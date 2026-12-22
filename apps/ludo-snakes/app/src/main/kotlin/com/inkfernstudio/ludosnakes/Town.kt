package com.inkfernstudio.ludosnakes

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
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** The light in the hills: morning or night. */
class Light(val night: Boolean) {
    val skyTop = if (night) Color(0xFF071F33) else Color(0xFFF7B64A)
    val skyLow = if (night) Color(0xFF1E5560) else Color(0xFFFDE7B8)
    val sun = if (night) Color(0xFFFFF1C9) else Color(0xFFE8502F)
    val ray = if (night) Color(0xFF2A6470) else Color(0xFFFBCB6B)
    val snow = if (night) Color(0xFFB9D3DD) else Color(0xFFFFFBF0)
    val far = if (night) Color(0xFF214D63) else Color(0xFF7FB2AE)
    val hills = if (night) {
        listOf(Color(0xFF15484F), Color(0xFF0F3A41), Color(0xFF0A2C33), Color(0xFF07232A))
    } else {
        listOf(Color(0xFF4F9C8F), Color(0xFF2A7F78), Color(0xFF166067), Color(0xFF0E4F55))
    }
    val wall = if (night) Color(0xFFCDB890) else Color(0xFFFFF3DC)
    val window = if (night) Color(0xFFFFC94D) else Color(0xFF7A3B1C)
}

/** The outline of a hill as painted: two slow waves, the same every time. */
private fun ridge(x: Float, seed: Float): Float =
    sin((x * 1.7f + seed) * PI.toFloat()) * .55f + sin((x * 3.9f + seed * 2.3f) * PI.toFloat()) * .25f

private fun DrawScope.hill(top: Float, swell: Float, seed: Float, colour: Color, line: Color, rows: Int) {
    val w = size.width
    val path = Path()
    path.moveTo(0f, size.height)
    for (i in 0..48) path.lineTo(w * i / 48f, top - ridge(i / 48f, seed) * swell)
    path.lineTo(w, size.height)
    path.close()
    drawPath(path, Brush.verticalGradient(listOf(lerp(colour, line, .22f), colour), top - swell, top + swell * 3f))
    // Terraces follow the hill and fade downwards.
    clipPath(path) {
        for (row in 1..rows) {
            val terrace = Path()
            for (i in 0..48) {
                val y = top - ridge(i / 48f, seed) * swell * (1f - row * .1f) + row * swell * .46f
                if (i == 0) terrace.moveTo(0f, y) else terrace.lineTo(w * i / 48f, y)
            }
            drawPath(terrace, line, alpha = .5f - row * .06f, style = Stroke(w * .0045f, cap = StrokeCap.Round))
        }
    }
}

/** A tall hill-town house with tiered roofs. [foot] is the middle of its lower edge. */
fun DrawScope.house(foot: Offset, width: Float, floors: Int, light: Light, roof: Color, lit: Boolean = light.night) {
    val storey = width * .62f
    var w = width
    var y = foot.y
    val edge = maxOf(1f, width * .025f)
    for (floor in 0 until floors) {
        val left = foot.x - w / 2
        drawRect(light.wall.dark(.25f), Offset(left - edge, y - storey), Size(w + edge * 2, storey))
        drawRect(Brush.horizontalGradient(listOf(light.wall, light.wall.dark(.12f)), left, left + w), Offset(left, y - storey), Size(w, storey))
        val pane = if (lit) Color(0xFFFFC94D) else light.window
        if (floor == 0) {
            val door = Rect(foot.x - w * .13f, y - storey * .66f, foot.x + w * .13f, y)
            drawPath(roundRect(door, w * .12f), roof.dark(.35f))
            drawPath(roundRect(Rect(door.left + w * .03f, door.top + w * .03f, door.right - w * .03f, door.bottom), w * .1f), pane)
            for (s in listOf(-1f, 1f)) window(Offset(foot.x + s * w * .33f, y - storey * .42f), w * .15f, pane, roof)
        } else {
            for (i in -1..1) window(Offset(foot.x + i * w * .29f, y - storey * .42f), w * .15f, pane, roof)
        }
        // The roof reaches past the walls and turns up at its ends.
        val eave = y - storey + w * .05f
        val reach = w * .74f
        val high = w * (if (floor == floors - 1) .46f else .2f)
        val up = Path()
        up.moveTo(foot.x - reach, eave - w * .1f)
        up.quadraticTo(foot.x - reach * .72f, eave + w * .03f, foot.x, eave + w * .03f)
        up.quadraticTo(foot.x + reach * .72f, eave + w * .03f, foot.x + reach, eave - w * .1f)
        up.quadraticTo(foot.x + reach * .55f, eave - w * .1f, foot.x + w * .22f, eave - high)
        up.lineTo(foot.x - w * .22f, eave - high)
        up.quadraticTo(foot.x - reach * .55f, eave - w * .1f, foot.x - reach, eave - w * .1f)
        up.close()
        drawPath(up, Brush.verticalGradient(listOf(roof.light(.16f), roof.dark(.18f)), eave - high, eave + w * .04f))
        for (i in -3..3) drawCircle(Ink.Saffron, w * .022f, Offset(foot.x + i * reach * .25f, eave - w * .012f - abs(i) * w * .008f))
        y -= storey + high - w * .05f
        w *= .72f
    }
    // A finial.
    drawLine(Ink.Saffron, Offset(foot.x, y + width * .06f), Offset(foot.x, y - width * .14f), width * .045f, StrokeCap.Round)
    drawCircle(Ink.Saffron, width * .05f, Offset(foot.x, y - width * .05f))
}

private fun DrawScope.window(c: Offset, w: Float, pane: Color, frame: Color) {
    drawRect(frame.dark(.3f), Offset(c.x - w * .68f, c.y - w * .8f), Size(w * 1.36f, w * 1.6f))
    drawRect(pane, Offset(c.x - w * .46f, c.y - w * .58f), Size(w * .92f, w * 1.16f))
    drawLine(frame.dark(.3f), Offset(c.x, c.y - w * .6f), Offset(c.x, c.y + w * .6f), w * .14f)
}

/** A bush of round flowers for the foreground. */
fun DrawScope.bush(centre: Offset, r: Float, leaf: Color, bloom: Color, core: Color) {
    for (i in 0..10) drawPath(petal(centre, r * (1f + (i % 3) * .12f), r * .5f, -186f + i * 19.2f), leaf.dark((i % 3) * .1f))
    for ((i, at) in listOf(Offset(-.55f, -.45f), Offset(.05f, -.78f), Offset(.62f, -.42f), Offset(-.08f, -.2f)).withIndex()) {
        flower(centre + at * r, r * (.32f - (i % 2) * .05f), 5, if (i % 2 == 0) bloom else bloom.light(.25f), core, turn = i * 25f - 90f)
    }
}

/** A string of marigolds that hangs from one edge to the other. */
fun DrawScope.garland(from: Offset, to: Offset, sag: Float, bead: Float) {
    val d = to - from
    val n = maxOf(6, (d.getDistance() / (bead * 1.55f)).toInt())
    for (i in 0..n) {
        val t = i.toFloat() / n
        val at = Offset(from.x + d.x * t, from.y + d.y * t + sin(t * PI.toFloat()) * sag)
        val colour = if (i % 3 == 0) Ink.Vermilion else Ink.Saffron
        drawCircle(colour.dark(.3f), bead * .84f, at + Offset(0f, bead * .16f))
        repeat(8) { drawPath(petal(at, bead * .86f, bead * .5f, it * 45f), colour) }
        drawCircle(colour.light(.3f), bead * .28f, at)
    }
}

/**
 * The hill town. The scene fills whatever space it gets: sky and mountains above [horizon] (a part of the height), hills
 * with houses below it.
 */
fun DrawScope.town(light: Light, horizon: Float = .5f, houses: Boolean = true) {
    val w = size.width
    val h = size.height
    val u = minOf(w, h * .8f)
    val base = h * horizon
    drawRect(Brush.verticalGradient(listOf(light.skyTop, light.skyLow), 0f, base * 1.1f), Offset.Zero, size)

    val sun = Offset(w * .5f, base - u * .2f)
    if (light.night) {
        for (i in 0..44) {
            val x = (i * 61 % 97) / 97f * w
            val y = (i * 37 % 89) / 89f * base * .85f
            drawCircle(light.snow, u * (.0022f + (i % 4) * .0009f), Offset(x, y), alpha = .8f)
        }
        drawCircle(light.ray, u * .25f, sun, alpha = .45f)
        drawCircle(light.ray, u * .2f, sun, alpha = .6f)
        drawCircle(light.sun, u * .135f, sun)
        drawCircle(lerp(light.sun, light.ray, .25f), u * .03f, sun + Offset(-u * .04f, -u * .03f))
        drawCircle(lerp(light.sun, light.ray, .2f), u * .018f, sun + Offset(u * .05f, u * .03f))
    } else {
        // A painted sun: rings of petals, the outer ones paler.
        repeat(24) { drawPath(petal(polar(sun, u * .24f, it * 15f), u * .14f, u * .055f, it * 15f), light.ray) }
        repeat(18) { drawPath(petal(polar(sun, u * .145f, it * 20f), u * .1f, u * .052f, it * 20f), Ink.Saffron) }
        drawCircle(light.sun, u * .15f, sun)
        drawCircle(light.sun.light(.25f), u * .118f, sun, style = Stroke(u * .007f))
    }

    // Snow mountains.
    val peaks = listOf(-.08f to .2f, .16f to .3f, .5f to .06f, .36f to .17f, .66f to .2f, .86f to .33f, 1.08f to .22f)
    for ((i, p) in peaks.withIndex()) {
        val top = Offset(w * p.first, base - u * p.second)
        val wide = u * (.30f + (i % 2) * .07f)
        drawPath(shape(listOf(top, Offset(top.x + wide, base + u * .08f), Offset(top.x - wide, base + u * .08f))), if (i % 2 == 0) light.far else light.far.light(.12f))
        val s = wide * .34f
        val d = (base + u * .08f - top.y) * .34f
        drawPath(
            shape(listOf(top, Offset(top.x + s, top.y + d), Offset(top.x + s * .45f, top.y + d * .78f), Offset(top.x + s * .1f, top.y + d * 1.12f), Offset(top.x - s * .35f, top.y + d * .76f), Offset(top.x - s, top.y + d))),
            light.snow,
        )
    }

    val deep = h - base
    val line = if (light.night) Color(0xFF3F8C8C) else Color(0xFFCDE6CF)
    hill(base + u * .035f, u * .035f, .15f, light.hills[0], line, 7)
    if (houses) {
        house(Offset(w * .13f, base + u * .08f), u * .085f, 2, light, Ink.Vermilion)
        house(Offset(w * .27f, base + u * .05f), u * .075f, 3, light, Color(0xFFB4532A))
        house(Offset(w * .74f, base + u * .085f), u * .09f, 2, light, Color(0xFFB4532A))
        house(Offset(w * .89f, base + u * .09f), u * .082f, 3, light, Ink.Vermilion)
    }
    hill(base + minOf(deep * .3f, u * .2f), u * .06f, .95f, light.hills[1], line, 5)
    hill(base + minOf(deep * .55f, u * .42f), u * .07f, 1.7f, light.hills[2], line, 5)
    hill(base + minOf(deep * .85f, u * .74f), u * .06f, .5f, light.hills[3], line, 4)
}
