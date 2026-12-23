package com.inkfernstudio.streettospace.art

import com.inkfernstudio.streettospace.logic.PER_PLACE
import com.inkfernstudio.streettospace.logic.chance
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** What a picture of a place needs to know. [plots] holds how far each business has grown, or -1. */
class Look(val place: Int, val plots: List<Int>, val open: List<Boolean>, val landmark: Boolean, val before: List<Look> = emptyList())

/**
 * A place is an island of nine plots with roads between them. The landmark stands at the back, five businesses around it,
 * and in the front corner lies the whole place before this one, small. That is how the camera gets from a street to the Sun.
 */
object World {
    const val SIZE = 36f
    const val PLOT = 10f
    private const val STEP = 12f

    /** Column and row of the five businesses. */
    private val slots = listOf(1 to 1, 0 to 2, 2 to 0, 0 to 1, 1 to 0)
    val LANDMARK = 0 to 0
    val BEFORE = 2 to 2
    private val PARK = 2 to 1
    private val YARD = 1 to 2
    fun corner(cell: Pair<Int, Int>) = (cell.first * STEP + 1f) to (cell.second * STEP + 1f)
    fun slot(n: Int) = slots[n]

    /** Cells from back to front, each with its depth. */
    val order: List<Pair<Int, Int>> = (0..2).flatMap { a -> (0..2).map { a to it } }.sortedBy { it.first + it.second }
    fun depth(cell: Pair<Int, Int>) = STEP * (cell.first + cell.second) + STEP

    private fun skies(place: Int) = when (place) {
        0 -> rgb(0x7CC8F2) to rgb(0xFFE7C9); 1 -> rgb(0x6CC5F5) to rgb(0xE3F7D4); 2 -> rgb(0x8AA8F2) to rgb(0xFFD9D2); 3 -> rgb(0x72C4EE) to rgb(0xFFF0B8)
        4 -> rgb(0x3FA9E8) to rgb(0xC9F5EA); 5 -> rgb(0x141238) to rgb(0x3B3A78); else -> rgb(0x1A0E3C) to rgb(0x6A2F7A)
    }
    /** The colour that the sky ends in, for what lies around the picture. */
    fun horizon(place: Int, night: Float) = mix(skies(place).second, if (place < 5) rgb(0x3B3F86) else skies(place).second, if (place < 5) night else 0f)
    fun zenith(place: Int, night: Float) = mix(skies(place).first, if (place < 5) rgb(0x12143C) else skies(place).first, if (place < 5) night else 0f)

    fun sky(pen: Pen, w: Float, h: Float, place: Int, night: Float, t: Float) {
        val dark = if (place >= 5) 1f else night
        pen.fade(zenith(place, night), horizon(place, night), 0f, 0f, w, h)
        val u = w / 100
        if (dark > .15f) for (n in 0 until 60) {
            val x = chance(9, n.toLong()).toFloat() * w; val y = chance(8, n.toLong()).toFloat() * h * if (place >= 5) 1f else .7f
            val s = .16f + chance(7, n.toLong()).toFloat() * .3f
            pen.oval(rgb(0xFFFFFF).alpha(dark * (.45f + .4f * sin(t * (1 + n % 3) + n))), x, y, s * u, s * u)
        }
        when {
            place == 5 -> { // the Earth over the Moon
                val x = w * .85f; val y = h * .33f; val r = u * 8
                pen.glow(rgb(0x6FC8FF).alpha(.5f), x, y, r * 1.7f); pen.oval(rgb(0x2F7FD8), x, y, r, r)
                pen.blob(rgb(0x58B96B), x - r * .7f, y - r * .3f, x - r * .1f, y - r * .75f, x + r * .15f, y - r * .3f, x - r * .2f, y + r * .1f, x - r * .5f, y + r * .15f)
                pen.blob(rgb(0x58B96B), x + r * .1f, y + r * .2f, x + r * .6f, y + r * .05f, x + r * .55f, y + r * .5f, x + r * .15f, y + r * .7f)
                pen.line(rgb(0xFFFFFF).alpha(.75f), r * .14f, x - r * .6f, y + r * .42f, x - r * .1f, y + r * .36f); pen.line(rgb(0xFFFFFF).alpha(.75f), r * .12f, x + r * .1f, y - r * .55f, x + r * .55f, y - r * .42f)
            }
            place == 6 -> { pen.glow(rgb(0xFF7AA8).alpha(.35f), w * .2f, h * .3f, u * 38); pen.glow(rgb(0x6F7BFF).alpha(.4f), w * .9f, h * .15f, u * 34) }
            night > .4f -> { pen.glow(rgb(0xFFF3C9).alpha(.4f * night), w * .84f, h * .30f, u * 13); pen.oval(rgb(0xFFF3C9).alpha(night), w * .84f, h * .30f, u * 4.6f, u * 4.6f); pen.oval(zenith(place, night).alpha(night), w * .84f + u * 2f, h * .30f - u * 1.2f, u * 4f, u * 4f) }
            else -> { pen.glow(rgb(0xFFF6C8).alpha(.85f * (1 - night)), w * .85f, h * .29f, u * 20); pen.oval(rgb(0xFFF1B0).alpha(1 - night), w * .85f, h * .29f, u * 4.4f, u * 4.4f) }
        }
        if (place < 5) for (n in 0..4) {
            val s = u * (3.4f + n % 3 * 1.3f); val x = ((chance(5, n.toLong()).toFloat() * 1.3f + t * (.0035f + n * .0011f)) % 1.3f - .15f) * w; val y = h * (.10f + n * .085f)
            val c = mix(rgb(0xFFFFFF), rgb(0x5A5FA8), night).alpha(.72f)
            pen.round(c, x - s * 1.7f, y - s * .1f, x + s * 1.7f, y + s * .62f, s * .36f); pen.oval(c, x - s * .55f, y - s * .15f, s * .72f, s * .6f); pen.oval(c, x + s * .45f, y - s * .05f, s * .6f, s * .46f)
        }
    }

    private fun road(place: Int) = when (place) { 0 -> rgb(0x8D86A6); 1 -> rgb(0xC9A77C); 2 -> rgb(0x595678); 3 -> rgb(0x8A7F78); 4 -> rgb(0x5E7F9E); 5 -> rgb(0x9A9CB6); else -> rgb(0x4A3C8C) }
    private fun soil(place: Int) = when (place) { 0 -> rgb(0xC98A5E); 1 -> rgb(0x9C6B43); 2 -> rgb(0x8B8FB4); 3 -> rgb(0xB9824A); 4 -> rgb(0x2F8FC8); 5 -> rgb(0x9A9BB8); else -> rgb(0x54449A) }

    /** The island without anything on it. */
    fun land(i: Iso, place: Int) = with(i) {
        val e = 1.2f; val a = -e; val b = SIZE + e; val g = Models.ground(place); val s = soil(place)
        // Rock that hangs below
        rocks(this, s, a, b, 9f)
        box(s, a, a, -2.6f, b - a, b - a, 2f); box(g.dark(.06f), a, a, -.6f, b - a, b - a, .6f, g)
        val r = road(place)
        for (l in listOf(11f, 23f)) { flat(r, l, a, l + 2f, b, .02f); flat(r, a, l, b, l + 2f, .02f) }
        if (place != 1) for (l in listOf(12f, 24f)) for (n in 0..11) { val p = .6f + n * 3f; if (abs(p + .7f - 12f) > 1.6f && abs(p + .7f - 24f) > 1.6f) { flat(rgb(0xFFFFFF).alpha(.8f), l - .1f, p, l + .1f, p + 1.4f, .03f); flat(rgb(0xFFFFFF).alpha(.8f), p, l - .1f, p + 1.4f, l + .1f, .03f) } }
        for ((x, y) in order.map(::corner)) flat(g.light(.16f), x - .1f, y - .1f, x + PLOT + .1f, y + PLOT + .1f, .03f)
    }

    /** One ragged rock below the whole island, deepest under the front corner. */
    fun rocks(i: Iso, c: Int, a: Float, b: Float, deep: Float) {
        val lx = i.sx(a, b); val mx = i.sx(b, b); val rx = i.sx(b, a); val side = i.sy(a, b, -2f); val front = i.sy(b, b, -2f)
        fun half(from: Float, tone: Int, seed: Int, scale: Float) {
            val n = 9; val p = FloatArray((n + 1) * 2 + 2)
            for (q in 0..n) { val t = q / n.toFloat(); val jag = if (q == 0 || q == n) 0f else (q * 7 + seed) % 5 / 5f * 2.6f * i.k * scale; p[q * 2] = from + (mx - from) * t; p[q * 2 + 1] = side + (front - side) * t + (deep * scale * sin((t * PI / 2).toFloat()) * i.k * .62f) + jag }
            p[(n + 1) * 2] = mx; p[(n + 1) * 2 + 1] = front
            i.pen.poly(i.tone(tone), from, side, *p)
        }
        half(lx, c.dark(.16f), 1, 1f); half(rx, c.dark(.42f), 3, 1f); half(lx, c.dark(.05f), 4, .5f); half(rx, c.dark(.34f), 2, .5f)
    }

    fun cell(i: Iso, look: Look, cell: Pair<Int, Int>) {
        when (cell) {
            LANDMARK -> Models.landmark(i, look.place, look.landmark)
            BEFORE -> { val b = look.before.firstOrNull(); if (b != null) small(i, b) else tent(i) }
            PARK -> park(i, look.place, false)
            YARD -> park(i, look.place, true)
            else -> { val n = slots.indexOf(cell); if (look.plots[n] >= 0) Models.business(i, look.place * PER_PLACE + n, look.plots[n]) else Models.lot(i, look.place, look.open[n]) }
        }
    }

    /** The whole island at the size of a plot. */
    fun small(i: Iso, look: Look) {
        val s = i.sized(PLOT / SIZE)
        land(s, look.place)
        for (c in order) { val (x, y) = corner(c); cell(s.at(x, y), look, c) }
    }

    private fun tent(i: Iso) = with(i) {
        shadow(3f, 3.4f, 4f, 3.6f, 2.4f); val c = rgb(0xFFB03A)
        face(c.dark(.2f), 7f, 3f, 0f, 7f, 7f, 0f, 7f, 5f, 3f); face(c, 3f, 7f, 0f, 7f, 7f, 0f, 7f, 5f, 3f, 3f, 5f, 3f); face(c.light(.2f), 4.6f, 7f, 0f, 5.4f, 7f, 0f, 5.4f, 5f, 3f, 4.6f, 5f, 3f); face(rgb(0x3A3560), 7.02f, 4.3f, 0f, 7.02f, 5.7f, 0f, 7.02f, 5f, 2f)
        for (n in 0..4) ball(rgb(0x9A97B0), 8.2f + (cos(n * 1.26) * .6).toFloat(), 7.6f + (sin(n * 1.26) * .6).toFloat(), .15f, .26f)
        pen.glow(rgb(0xFFB02E).alpha(.6f), sx(8.2f, 7.6f), sy(8.2f, 7.6f, .5f), 1.8f * k); val x = sx(8.2f, 7.6f); val y = sy(8.2f, 7.6f, 0f); pen.poly(rgb(0xF0553F), x - .5f * k, y, x, y - 1.3f * k, x + .5f * k, y); pen.poly(rgb(0xFFC233), x - .26f * k, y, x, y - .7f * k, x + .26f * k, y)
        tree(1.8f, 2.4f); tree(8.6f, 2.2f, .8f); pine(1.6f, 8.4f, .9f)
    }

    private fun park(i: Iso, place: Int, other: Boolean) = with(i) { when (place) {
        0 -> if (other) { flat(rgb(0x8FCB76), 1f, 1f, 9f, 9f, .04f); tree(2.4f, 2.6f, 1.1f); tree(7.4f, 2.4f, 1.3f); rod(rgb(0xF0553F), .22f, 3f, 6f, 0f, 3.8f, 6f, 2.6f, 6.4f, 6f, 2.6f, 7.2f, 6f, 0f); rod(rgb(0x3A3560), .1f, 4.6f, 6f, 2.6f, 4.6f, 6f, .8f); rod(rgb(0x3A3560), .1f, 5.6f, 6f, 2.6f, 5.6f, 6f, .8f); box(rgb(0xFFC233), 4.5f, 5.8f, .7f, 1.2f, .4f, .16f); tree(8f, 8f, .8f) }
            else { house2(this, rgb(0x8FBCE8), rgb(0x7B4BC4), 1.4f, 1.6f, 3.4f, 6.4f, 4.4f); house2(this, rgb(0xFFD98A), rgb(0xF0553F), 5.6f, 1.6f, 3.2f, 6.4f, 3.6f); tree(9f, 9f, .7f) }
        1 -> if (other) { disc(rgb(0x5CB8E8), 5f, 5f, .03f, 3.4f); disc(rgb(0x7FD0F4), 4.8f, 4.8f, .04f, 2.4f); for (n in 0..2) { ball(rgb(0xFFFFFF), 4f + n * 1.2f, 4.6f + n * .5f, .3f, .3f); ball(rgb(0xFFC233), 4.25f + n * 1.2f, 4.7f + n * .5f, .5f, .16f) }; tree(1.4f, 2f); tree(8.6f, 2f, 1.2f); tree(1.6f, 8.6f, .8f); pine(8.8f, 8.4f) }
            else for ((x, y, s) in listOf(Triple(2f, 2f, 1.2f), Triple(5f, 1.8f, 1f), Triple(8f, 2.4f, 1.3f), Triple(2.4f, 5f, 1f), Triple(5.4f, 5f, 1.4f), Triple(8.4f, 5.6f, 1f), Triple(3f, 8.2f, 1.1f), Triple(6.6f, 8.4f, .9f))) if ((x + y).toInt() % 3 == 0) pine(x, y, s) else tree(x, y, s)
        2 -> if (other) { disc(rgb(0xF8F6FF), 5f, 5f, .05f, 3f); disc(rgb(0x5CB8E8), 5f, 5f, .08f, 2.5f); drum(rgb(0xF8F6FF), 5f, 5f, 0f, .5f, 1.6f); disc(rgb(0x9FD8F2), 5f, 5f, 1.7f, 1f); for (n in 0..6) { val a = n * .9; pen.oval(rgb(0xDDF4FF), sx(5f, 5f) + (cos(a) * 1.2 * k).toFloat(), sy(5f, 5f, 2.1f) - (sin(a) * .5 * k).toFloat(), .16f * k, .16f * k) }; for ((x, y) in listOf(1.4f to 1.4f, 8.6f to 1.4f, 1.4f to 8.6f, 8.6f to 8.6f)) tree(x, y, .9f) }
            else { house2(this, rgb(0xE8A0B8), null, 1.2f, 1.4f, 3.4f, 7f, 7f); house2(this, rgb(0x8FD0C0), null, 5.4f, 1.4f, 3.6f, 7f, 5f) }
        3 -> if (other) { for ((x, y, r) in listOf(Triple(3f, 3f, 2.6f), Triple(7f, 4f, 2.1f), Triple(4.4f, 7f, 1.8f))) dome(rgb(0x8BC46A), x, y, 0f, r, .62f); pine(8.6f, 8f); pine(7f, 8.8f, .8f); for (n in 0..3) { ball(rgb(0xFFFFFF), 1.6f + n * 1f, 9f - n % 2 * .7f, .4f, .34f); ball(rgb(0x3A3560), 1.9f + n * 1f, 9f - n % 2 * .7f, .5f, .15f) } }
            else { for (r in 0..5) flat(if (r % 2 == 0) rgb(0xF2C14A) else rgb(0x7CC46A), .8f, .9f + r * 1.4f, 9.2f, 2.3f + r * 1.4f, .05f); for (n in 0..3) drum(rgb(0xE8B33A), 2f + n * 2f, 3f + n % 2 * 3.6f, 0f, .6f, .8f) }
        4 -> { flat(rgb(0x3C9BD6), .2f, .2f, 9.8f, 9.8f, .04f); if (other) { disc(rgb(0xF7E3A8), 5f, 5f, .06f, 3f); for ((x, y) in listOf(4f to 4.4f, 6.2f to 5.6f)) { rod(rgb(0x9C6B43), .3f, x, y, 0f, x + .3f, y, 2.8f); val cx = sx(x + .3f, y); val cy = sy(x + .3f, y, 2.8f); for (n in 0..5) { val a = n * PI / 3 + .3; pen.poly(tone(rgb(0x45B36B).light(n % 2 * .15f)), cx, cy, cx + (cos(a - .3) * k).toFloat(), cy + (sin(a - .3) * .6 * k).toFloat(), cx + (cos(a) * 1.9 * k).toFloat(), cy + (sin(a) * k).toFloat() + .4f * k) } } }
            else { disc(rgb(0xB9A98A), 5f, 5f, .06f, 2.2f); drum(rgb(0xF8F6FF), 5f, 5f, 0f, .95f, 2f); drum(rgb(0xF0553F), 5f, 5f, 2f, .85f, 1.6f); drum(rgb(0xF8F6FF), 5f, 5f, 3.6f, .75f, 1.6f); drum(rgb(0xFFE48A), 5f, 5f, 5.2f, .55f, .9f); cone(rgb(0xF0553F), 5f, 5f, 6.1f, .8f, 1f); if (night > .2f) pen.glow(rgb(0xFFE48A).alpha(night), sx(5f, 5f), sy(5f, 5f, 5.7f), 4f * k) } }
        5 -> { for ((x, y, r) in if (other) listOf(Triple(3f, 3f, 1.6f), Triple(7f, 6.4f, 2.2f), Triple(3f, 8f, .9f)) else listOf(Triple(7.4f, 3f, 1.4f), Triple(2.4f, 7.6f, 1.2f))) { disc(rgb(0xF0F1FA), x, y, .03f, r); disc(rgb(0xAEB0CC), x + .1f, y + .1f, .04f, r * .84f); disc(rgb(0xC2C4DA), x + .25f, y + .25f, .05f, r * .6f) }
            if (!other) { for ((x, y) in listOf(3.4f to 4f, 6.6f to 4f, 5f to 6.6f)) rod(rgb(0xFFC233), .2f, 5f, 4.8f, 1.8f, x, y, 0f); box(rgb(0xFFC233), 4f, 3.9f, 1f, 2f, 1.8f, 1.2f); box(rgb(0xF8F6FF), 4.2f, 4.1f, 2.2f, 1.6f, 1.4f, 1.2f); flag(rgb(0xFF7F66), 8f, 7.4f, 0f, 2.8f) } }
        else -> for ((n, p) in listOf(Triple(3f, 3.4f, 2.6f), Triple(6.8f, 3f, 1.8f), Triple(5f, 6.8f, 3.2f), Triple(8.4f, 7.4f, 1.6f), Triple(1.8f, 7.6f, 1.6f)).withIndex()) { val c = listOf(rgb(0x7FF0FF), rgb(0xFF9AD0), rgb(0xB9A6FF))[(n + if (other) 1 else 0) % 3]; val cx = sx(p.first, p.second); val cy = sy(p.first, p.second, 0f); val h = p.third * k; pen.glow(c.alpha(.4f), cx, cy - h * .4f, h); pen.poly(c.dark(.25f), cx, cy, cx + h * .3f, cy - h * .5f, cx, cy - h * 1.1f); pen.poly(c, cx, cy, cx - h * .3f, cy - h * .45f, cx, cy - h * 1.1f); pen.poly(c.light(.5f), cx - h * .3f, cy - h * .45f, cx, cy - h * 1.1f, cx - h * .06f, cy - h * .5f) }
    } }

    private fun house2(i: Iso, c: Int, roof: Int?, x: Float, y: Float, w: Float, d: Float, h: Float) = with(i) { shadow(x, y, w, d, h); box(c, x, y, 0f, w, d, h); windows(x, y, .3f, w, d, h - .3f, 2, (h / 1.7f).toInt(), seed = (x * 7).toInt()); if (roof != null) gable(roof, x, y, h, w, d, 1.8f) else box(rgb(0xF8F6FF), x - .15f, y - .15f, h, w + .3f, d + .3f, .35f) }

    /** Something that moves along the roads. */
    class Mover(val depth: Float, val draw: (Iso) -> Unit)

    fun movers(place: Int, t: Float, crowd: Int): List<Mover> {
        val out = ArrayList<Mover>()
        val span = SIZE + 2.4f
        val colors = listOf(rgb(0xF0553F), rgb(0x4AA8F0), rgb(0xFFC233), rgb(0x45B36B), rgb(0xFFFFFF), rgb(0x7B4BC4))
        for (n in 0 until (2 + crowd).coerceAtMost(7)) {
            val lane = if (n % 2 == 0) 11.05f else 23.05f; val back = n % 4 >= 2; val speed = 2.6f + n * .35f
            val q = (n * 9.7f + t * speed) % span; val p = (if (back) span - q else q) - 1.2f; val off = if (back) .0f else .95f; val along = n % 3 != 0
            val c = if (place == 5) colors[4] else colors[(n * 5 + place) % 6]
            val x = if (along) p else lane + off; val y = if (along) lane + off else p
            if (p < -.8f || p > SIZE - 1.4f) continue
            out += Mover(x + y + 1f) { i -> with(Models) { if (place == 6) { val cx = i.sx(x, y); val cy = i.sy(x, y, 1.4f); i.pen.glow(c.alpha(.6f), cx, cy, 1.6f * i.k); i.pen.oval(c, cx, cy, .7f * i.k, .42f * i.k); i.pen.oval(rgb(0xDDF4FF), cx, cy - .3f * i.k, .36f * i.k, .3f * i.k) } else i.car(x, y, c, along, .86f) } }
        }
        val shirts = listOf(rgb(0xFF7F66), rgb(0x1FA8A0), rgb(0xFFC233), rgb(0x7B4BC4), rgb(0x3566D6), rgb(0xF8F6FF)); val skins = listOf(rgb(0xF6C9A2), rgb(0xC98B5E), rgb(0x8A5A3C), rgb(0xE8B08A))
        if (place < 6) for (n in 0 until (4 + crowd * 2).coerceAtMost(14)) {
            val edge = listOf(10.7f, 13.3f, 22.7f, 25.3f)[n % 4]; val q = (n * 5.3f + t * (.55f + n % 5 * .09f)) % (SIZE * 2); val p = if (q < SIZE) q else SIZE * 2 - q; val along = n % 2 == 0
            val x = if (along) p else edge; val y = if (along) edge else p; val hop = abs(sin(t * 5 + n)) * if (place == 5) .7f else .14f
            out += Mover(x + y) { i -> val cx = i.sx(x, y); val cy = i.sy(x, y, hop); val k = i.k; i.pen.oval(rgb(0x1B1440).alpha(.2f), cx, i.sy(x, y, 0f), .3f * k, .15f * k); i.pen.round(i.tone(shirts[n % 6]), cx - .24f * k, cy - .95f * k, cx + .24f * k, cy, .22f * k); i.pen.oval(i.tone(skins[n * 3 % 4]), cx, cy - 1.18f * k, .24f * k, .26f * k); if (place == 5) i.pen.oval(rgb(0xDDF4FF).alpha(.5f), cx, cy - 1.18f * k, .36f * k, .36f * k) }
        }
        return out
    }

    /** A parcel under a balloon. */
    fun parcel(pen: Pen, x: Float, y: Float, u: Float) {
        pen.oval(rgb(0xD43D2C), x, y - u * 2.3f, u * 1.15f, u * 1.3f); pen.oval(rgb(0xF0553F), x - u * .12f, y - u * 2.4f, u * .98f, u * 1.12f); pen.oval(rgb(0xFFB3A6), x - u * .42f, y - u * 2.85f, u * .24f, u * .32f)
        pen.line(rgb(0x3A3560), u * .08f, x - u * .5f, y - u * 1.15f, x - u * .5f, y - u * .3f); pen.line(rgb(0x3A3560), u * .08f, x + u * .5f, y - u * 1.15f, x + u * .5f, y - u * .3f)
        pen.round(rgb(0xB57B4A), x - u * .85f, y - u * .4f, x + u * .85f, y + u * .9f, u * .12f); pen.round(rgb(0xD29A63), x - u * .85f, y - u * .4f, x + u * .85f, y + u * .05f, u * .12f); pen.round(rgb(0xFFC233), x - u * .2f, y - u * .4f, x + u * .2f, y + u * .9f, 0f)
    }
    /** A box of cards. The big one is a chest. [lid] goes from 0, shut, to 1, open. */
    fun crate(pen: Pen, x: Float, y: Float, u: Float, big: Boolean, lid: Float = 0f) {
        val body = if (big) rgb(0x7B4BC4) else rgb(0xB57B4A); val band = if (big) rgb(0xFFC233) else rgb(0x8A5630); val i = Iso(pen, x, y - .1f * u, u * .62f)
        pen.oval(rgb(0x1B1440).alpha(.2f), x + .1f * u, y + 1.02f * u, 1.5f * u, .5f * u)
        i.box(body, -1f, -1f, -1f, 2f, 2f, 1.5f, body.dark(.55f))
        i.wallY(band, 1.02f, -1f, 1f, -.95f, -.7f); i.wallX(band.dark(.2f), 1.02f, -1f, 1f, -.95f, -.7f); i.wallY(band, 1.02f, -.2f, .2f, -1f, .5f); i.wallX(band.dark(.2f), 1.02f, -.2f, .2f, -1f, .5f)
        if (lid > 0f) pen.glow(rgb(0xFFE48A).alpha(lid), x, y - .5f * u, 2.6f * u)
        val t = Iso(pen, x - lid * .5f * u, y - .1f * u - lid * 1.5f * u, u * .62f)
        t.box(body.light(.14f), -1.1f, -1.1f, .5f, 2.2f, 2.2f, .5f); t.wallY(band, 1.12f, -.22f, .22f, .5f, 1f); t.wallX(band.dark(.2f), 1.12f, -.22f, .22f, .5f, 1f)
        t.flat(band, -.22f, -1.1f, .22f, 1.1f, 1.01f); t.flat(band, -1.1f, -.22f, 1.1f, .22f, 1.01f)
    }

    fun bag(pen: Pen, x: Float, y: Float, u: Float) {
        pen.glow(rgb(0xFFF1B0).alpha(.8f), x, y, u * 1.7f)
        pen.blob(rgb(0x0B6B3E), x - u * .3f, y - u * .55f, x + u * .3f, y - u * .55f, x + u * .92f, y + u * .35f, x + u * .5f, y + u * .98f, x - u * .5f, y + u * .98f, x - u * .92f, y + u * .35f)
        pen.blob(rgb(0x1DB86C), x - u * .28f, y - u * .58f, x + u * .28f, y - u * .58f, x + u * .82f, y + u * .3f, x + u * .44f, y + u * .86f, x - u * .44f, y + u * .86f, x - u * .82f, y + u * .3f)
        pen.poly(rgb(0x1DB86C), x - u * .24f, y - u * .5f, x - u * .46f, y - u * .98f, x, y - u * .84f, x + u * .46f, y - u * .98f, x + u * .24f, y - u * .5f)
        pen.line(rgb(0xFFC233), u * .16f, x - u * .3f, y - u * .52f, x + u * .3f, y - u * .52f); coin(pen, x, y + u * .22f, u * .36f)
    }

    /** A pointing hand for the very first steps. */
    fun hand(pen: Pen, x: Float, y: Float, u: Float) {
        val ink = rgb(0x2A2350); val skin = rgb(0xFFFFFF)
        for ((c, w) in listOf(ink to .24f, skin to 0f)) { val g = w * u; pen.round(c, x - .28f * u - g, y - g, x + .28f * u + g, y + 1.9f * u + g, .3f * u + g); pen.round(c, x - .85f * u - g, y + 1.1f * u - g, x + 1.1f * u + g, y + 2.5f * u + g, .5f * u + g) }
        for (n in 0..1) pen.line(ink.alpha(.35f), .08f * u, x + (.42f + n * .36f) * u, y + 1.25f * u, x + (.42f + n * .36f) * u, y + 1.75f * u)
    }

    /** A customer with a full purse, or a bill that breaks the row. */
    fun golden(pen: Pen, x: Float, y: Float, u: Float, bill: Boolean, n: Int) {
        if (bill) { pen.round(rgb(0x8E1F1F), x - u * .72f, y - u * .86f, x + u * .72f, y + u * .96f, u * .16f); pen.round(rgb(0xF0553F), x - u * .72f, y - u * .92f, x + u * .72f, y + u * .86f, u * .16f); for (q in 0..2) pen.line(rgb(0xFFFFFF), u * .13f, x - u * .42f, y - u * .5f + q * u * .34f, x + u * (.42f - q * .16f), y - u * .5f + q * u * .34f); pen.line(rgb(0xFFFFFF), u * .16f, x - u * .3f, y + u * .55f, x + u * .3f, y + u * .55f) }
        else { pen.glow(rgb(0xFFD66B).alpha(.9f), x, y, u * 1.9f); pen.oval(rgb(0xE8930F), x, y + u * .08f, u * 1.04f, u * 1.04f); pen.oval(rgb(0xFFC233), x, y, u, u); Faces.draw(pen, Faces.anyone(n), x, y, u * .86f, 1f) }
    }
    fun coin(pen: Pen, x: Float, y: Float, r: Float, turn: Float = 1f) {
        val w = r * abs(turn).coerceAtLeast(.14f)
        pen.oval(rgb(0xC77A12), x, y + r * .1f, w, r); pen.oval(rgb(0xFFB01F), x, y, w, r); pen.oval(rgb(0xFFDE6A), x, y - r * .03f, w * .74f, r * .74f); pen.round(rgb(0xE8930F), x - w * .13f, y - r * .42f, x + w * .13f, y + r * .42f, w * .1f)
    }
    fun star(pen: Pen, color: Int, x: Float, y: Float, r: Float) = pen.poly(color, *FloatArray(20) { j -> val n = j / 2; val a = -PI / 2 + n * PI / 5; val q = if (n % 2 == 0) r else r * .5f; if (j % 2 == 0) x + (cos(a) * q).toFloat() else y + (sin(a) * q).toFloat() })
}
