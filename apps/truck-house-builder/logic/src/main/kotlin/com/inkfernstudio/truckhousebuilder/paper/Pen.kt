package com.inkfernstudio.truckhousebuilder.paper

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

fun rgb(hex: Int) = hex or (0xFF shl 24)

fun alpha(c: Int, a: Float) = (c and 0xFFFFFF) or (((c ushr 24) * a.coerceIn(0f, 1f)).toInt() shl 24)

fun mix(a: Int, b: Int, t: Float): Int {
    val k = t.coerceIn(0f, 1f)
    fun ch(s: Int) = (((a ushr s) and 255) * (1 - k) + ((b ushr s) and 255) * k + 0.5f).toInt() shl s
    return ch(24) or ch(16) or ch(8) or ch(0)
}

/** Below 1 is darker and a little warmer, above 1 is lighter. */
fun tone(c: Int, k: Float) = if (k <= 1) mix(rgb(0x3A1F10), c, k).let { it and 0xFFFFFF or (c and (0xFF shl 24)) } else mix(c, rgb(0xFFF8EA), k - 1).let { it and 0xFFFFFF or (c and (0xFF shl 24)) }

/**
 * The surface everything is drawn on. The app draws on Android's canvas, and a desktop version can draw the same
 * pictures, so every screen can be looked at without a phone.
 */
abstract class Pen {
    /** Pixels per unit at which a [sprite] is made. Moves with [camera], not with [zoom]. */
    var detail = 1f
    private val details = ArrayList<Float>()

    fun save() {
        details.add(detail)
        push()
    }

    fun restore() {
        detail = details.removeAt(details.size - 1)
        pop()
    }

    fun camera(scale: Float) {
        detail *= scale
        zoom(scale, scale)
    }

    inline fun kept(block: Pen.() -> Unit) {
        save()
        block()
        restore()
    }

    inline fun at(x: Float, y: Float, turn: Float = 0f, sx: Float = 1f, sy: Float = sx, block: Pen.() -> Unit) {
        save()
        move(x, y)
        if (turn != 0f) turn(turn)
        if (sx != 1f || sy != 1f) zoom(sx, sy)
        block()
        restore()
    }

    protected abstract fun push()
    protected abstract fun pop()
    abstract fun move(x: Float, y: Float)
    abstract fun turn(degrees: Float)
    abstract fun zoom(sx: Float, sy: Float)
    abstract fun clip(s: Shape)
    abstract fun fill(s: Shape, color: Int)

    /** Top to bottom over the box of the shape. */
    abstract fun wash(s: Shape, top: Int, bottom: Int)
    abstract fun line(s: Shape, color: Int, width: Float, dash: Float = 0f, gap: Float = dash)

    /** A soft shadow. Only inside a [sprite]. */
    abstract fun blur(s: Shape, color: Int, radius: Float)

    /** Paper fibres over the shape. Only inside a [sprite]. */
    abstract fun grain(s: Shape, strength: Float)

    /** Light that adds to what is there. */
    abstract fun glow(x: Float, y: Float, radius: Float, color: Int)

    /** Darkens everything in the shape by a colour, like a sheet of tinted film. */
    abstract fun film(s: Shape, color: Int)

    /** True while a [sprite] is being made. One inside another is simply drawn. */
    protected var making = false

    /** Draws once at the current [detail], keeps the picture under [key], and shows it from then on. */
    abstract fun sprite(key: Any, box: Box, alpha: Float = 1f, draw: Pen.() -> Unit)
}

/** The noise in every sheet of paper: 256 by 256, repeats without a seam. */
fun fibres(): IntArray {
    val n = 256
    val r = Random(7)
    val v = FloatArray(n * n)
    for (cells in intArrayOf(8, 32, 128)) {
        val g = FloatArray(cells * cells) { r.nextFloat() - 0.5f }
        val step = n / cells
        val weight = when (cells) { 8 -> 0.16f; 32 -> 0.3f; else -> 0.8f }
        for (y in 0 until n) for (x in 0 until n) {
            val gx = x / step
            val gy = y / step
            val fx = (x % step) / step.toFloat()
            val fy = (y % step) / step.toFloat()
            fun at(i: Int, j: Int) = g[(j % cells) * cells + i % cells]
            val top = at(gx, gy) * (1 - fx) + at(gx + 1, gy) * fx
            val low = at(gx, gy + 1) * (1 - fx) + at(gx + 1, gy + 1) * fx
            v[y * n + x] += (top * (1 - fy) + low * fy) * weight
        }
    }
    repeat(260) {
        var x = r.nextFloat() * n
        var y = r.nextFloat() * n
        var a = r.nextFloat() * 6.28f
        val tint = if (r.nextInt(3) == 0) 0.5f else -0.42f
        repeat(6 + r.nextInt(16)) {
            v[(y.toInt() and 255) * n + (x.toInt() and 255)] += tint
            x += cos(a)
            y += sin(a)
            a += (r.nextFloat() - 0.5f) * 0.5f
        }
    }
    return IntArray(n * n) {
        val k = v[it].coerceIn(-1f, 1f)
        val a = (abs(k) * 105).toInt()
        if (k > 0) (a shl 24) or 0xFFF6E0 else (a shl 24) or 0x3A1F0C
    }
}

enum class Print { PLAIN, STRIPES, DOTS, ZIGZAG, CHECKS, STARS, NEWS, PLANKS, BRICKS, SCALES, WAVES }

private val SHADOW = 0x802A1406.toInt()

/** One sheet of cut paper, lying a little above what is under it. */
fun Pen.paper(s: Shape, color: Int, lift: Float = 1f, print: Print = Print.PLAIN, ink: Int = 0, scale: Float = 1f) {
    if (lift > 0) at(1.3f * lift, 3.2f * lift) { blur(s, SHADOW, 2.8f * lift) }
    at(0.4f, 1.3f) { fill(s, tone(color, 0.66f)) }
    fill(s, color)
    if (print != Print.PLAIN) kept {
        clip(s)
        pattern(s.box, print, ink, scale)
    }
    grain(s, 0.55f)
    kept {
        clip(s)
        at(-0.5f, -0.8f) { line(s, 0x24200A00, 1.5f) }
        at(0.7f, 1.0f) { line(s, 0x5CFFF9EC, 1.5f) }
    }
}

/** Thick corrugated cardboard, with the wavy layer showing along its lower edge. */
fun Pen.board(s: Shape, color: Int, thick: Float = 6f, lift: Float = 1.4f, print: Print = Print.PLAIN, ink: Int = 0, scale: Float = 1f) {
    if (lift > 0) at(1.5f * lift, thick + 2.8f * lift) { blur(s, SHADOW, 3.4f * lift) }
    var d = thick
    while (d > 0) {
        at(0f, d) { fill(s, rgb(0x6E4724)) }
        d -= 1.5f
    }
    kept {
        clip(s.moved(0f, thick - 1f))
        val b = s.box
        var x = b.left - 2
        while (x < b.right + 4) {
            line(open(x, b.top, x, b.bottom + thick), rgb(0xD2A671), 1.9f)
            x += 4.2f
        }
    }
    at(0f, thick) { line(s, rgb(0xA87848), 1.2f) }
    at(0f, 1.1f) { fill(s, tone(color, 0.62f)) }
    paper(s, color, 0f, print, ink, scale)
}

private fun Pen.pattern(b: Box, print: Print, ink: Int, k: Float) {
    fun rows(step: Float, act: (Float, Int) -> Unit) {
        var y = b.top - step
        var i = 0
        while (y < b.bottom + step) {
            act(y, i++)
            y += step
        }
    }
    fun cols(step: Float, from: Float = 0f, act: (Float) -> Unit) {
        var x = b.left - step + from
        while (x < b.right + step) {
            act(x)
            x += step
        }
    }
    when (print) {
        Print.PLAIN -> Unit
        Print.STRIPES -> cols(18f * k) { x -> fill(poly(x, b.top - 4, x + 8 * k, b.top - 4, x + 8 * k, b.bottom + 4, x, b.bottom + 4, round = 0f), ink) }
        Print.DOTS -> rows(11f * k) { y, i -> cols(22f * k, if (i % 2 == 0) 0f else 11f * k) { x -> fill(disc(x, y, 3.6f * k), ink) } }
        Print.ZIGZAG -> rows(17f * k) { y, _ ->
            val p = ArrayList<Float>()
            var i = 0
            cols(8f * k) { x -> p.add(x); p.add(y + if (i++ % 2 == 0) 0f else 8 * k) }
            line(open(*p.toFloatArray()), ink, 4.2f * k)
        }
        Print.CHECKS -> rows(12f * k) { y, i -> cols(24f * k, if (i % 2 == 0) 0f else 12f * k) { x -> fill(card(x, y, 12f * k, 12f * k, 0f, 0.4f), ink) } }
        Print.STARS -> rows(15f * k) { y, i -> cols(30f * k, if (i % 2 == 0) 0f else 15f * k) { x -> fill(star(x, y, 6f * k), ink) } }
        Print.NEWS -> rows(5.2f * k) { y, i ->
            if (i % 9 == 0) line(open(b.left, y + 1, b.right, y + 1), ink, 3.4f * k, 22f * k, 5f * k)
            else line(open(b.left + (i * 7) % 11, y, b.right, y), alpha(ink, 0.62f), 1.5f * k, 6f * k + (i * 5) % 7, 2.2f * k)
        }
        Print.PLANKS -> cols(17f * k) { x ->
            line(open(x, b.top, x, b.bottom), ink, 1.9f * k)
            line(open(x + 7 * k, b.top + 9, x + 6 * k, b.bottom - 14), alpha(ink, 0.3f), 1f * k, 26f, 17f)
        }
        Print.BRICKS -> rows(11f * k) { y, i ->
            line(open(b.left, y, b.right, y), ink, 1.8f * k)
            cols(24f * k, if (i % 2 == 0) 0f else 12f * k) { x -> line(open(x, y, x, y + 11 * k), ink, 1.8f * k) }
        }
        Print.SCALES -> rows(12f * k) { y, i ->
            cols(20f * k, if (i % 2 == 0) 0f else 10f * k) { x -> line(curve(x - 10 * k, y, x, y + 19 * k, x + 10 * k, y), ink, 2.1f * k) }
        }
        Print.WAVES -> rows(14f * k) { y, _ -> cols(20f * k) { x -> line(curve(x, y, x + 5 * k, y - 8 * k, x + 10 * k, y), ink, 2.4f * k); line(curve(x + 10 * k, y, x + 15 * k, y + 8 * k, x + 20 * k, y), ink, 2.4f * k) } }
    }
}

/** A wax crayon line: a few shaky strokes that miss the paper here and there. */
fun Pen.crayon(color: Int, width: Float, vararg p: Float) {
    for (pass in 0..2) {
        val out = ArrayList<Float>()
        for (i in 0 until p.size / 2 - 1) {
            val x0 = p[i * 2]
            val y0 = p[i * 2 + 1]
            val x1 = p[i * 2 + 2]
            val y1 = p[i * 2 + 3]
            val n = (hypot(x1 - x0, y1 - y0) / 6f).toInt().coerceIn(1, 60)
            for (k in 0..n) {
                val t = k / n.toFloat()
                val j = width * 0.24f
                out.add(x0 + (x1 - x0) * t + wobble(x0 + k, y0, pass) * j)
                out.add(y0 + (y1 - y0) * t + wobble(y0 + k, x0, pass + 5) * j)
            }
        }
        val s = open(*out.toFloatArray())
        if (pass == 0) line(s, alpha(color, 0.75f), width * 0.8f)
        else line(s, alpha(color, 0.6f), width * 0.45f, 7f + pass * 3, 2.5f)
    }
}

/** Shading with a crayon, back and forth inside a shape. */
fun Pen.scribble(s: Shape, color: Int, width: Float = 3f, gap: Float = 5f) = kept {
    clip(s)
    val b = s.box
    val h = b.height
    val p = ArrayList<Float>()
    var x = b.left - h
    var up = false
    while (x < b.right + 4) {
        val a = floatArrayOf(x, b.bottom, x + h, b.top)
        if (up) { p.add(a[2]); p.add(a[3]); p.add(a[0]); p.add(a[1]) } else a.forEach { p.add(it) }
        up = !up
        x += gap
    }
    line(open(*p.toFloatArray()), color, width)
}

fun Pen.tape(cx: Float, cy: Float, w: Float, h: Float, turn: Float, color: Int = 0xC8F3E3B0.toInt()) = at(cx, cy, turn) {
    val t = Trace()
    val teeth = 5
    t.m(-w / 2, -h / 2).l(w / 2, -h / 2)
    for (i in 1..teeth * 2) t.l(w / 2 + if (i % 2 == 1) 2.6f else 0f, -h / 2 + h * i / (teeth * 2))
    t.l(-w / 2, h / 2)
    for (i in 1..teeth * 2) t.l(-w / 2 + if (i % 2 == 1) 2.6f else 0f, h / 2 - h * i / (teeth * 2))
    val s = t.z().shape()
    at(0.8f, 1.4f) { blur(s, 0x40000000, 1.2f) }
    fill(s, color)
    kept {
        clip(s)
        fill(card(-w / 2, -h / 2, w, h * 0.3f, 0f), 0x38FFFFFF)
        line(open(-w * 0.18f, -h, -w * 0.2f, h), 0x24805010, 1f)
        line(open(w * 0.24f, -h, w * 0.27f, h), 0x24805010, 1f)
    }
}

/** Twisted string. */
fun Pen.string(s: Shape, width: Float = 2.4f, color: Int = rgb(0xEFE0C2)) {
    at(0.8f, 1.8f) { line(s, 0x40200E00, width) }
    line(s, tone(color, 0.6f), width + 0.8f)
    line(s, color, width)
    line(s, tone(color, 0.72f), width * 0.55f, 2.2f, 3.2f)
}

/** The brass pin that holds a paper wheel. */
fun Pen.brass(x: Float, y: Float, r: Float) {
    val s = disc(x, y, r)
    at(0.5f, 1.4f) { blur(s, 0x80200E00.toInt(), 1.2f) }
    fill(s, rgb(0x9A6A16))
    fill(disc(x, y - 0.4f, r * 0.9f), rgb(0xE4B545))
    fill(disc(x - r * 0.25f, y - r * 0.35f, r * 0.42f), 0xB0FFF3C4.toInt())
    line(open(x - r * 0.45f, y + r * 0.2f, x + r * 0.45f, y + r * 0.2f), 0x90704808.toInt(), r * 0.16f)
}

fun ease(t: Float): Float = t.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

/** Goes a little too far and settles. */
fun overshoot(t: Float): Float {
    val k = t.coerceIn(0f, 1f) - 1
    return 1 + 2.7f * k * k * k + 1.7f * k * k
}

fun wave(t: Float) = sin(t * 2 * PI.toFloat())
