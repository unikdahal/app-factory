package com.inkfernstudio.truckhousebuilder.paper

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width get() = right - left
    val height get() = bottom - top
    val cx get() = (left + right) / 2
    val cy get() = (top + bottom) / 2
    fun holds(x: Float, y: Float) = x in left..right && y in top..bottom
    fun grow(by: Float) = Box(left - by, top - by, right + by, bottom + by)
    fun moved(dx: Float, dy: Float) = Box(left + dx, top + dy, right + dx, bottom + dy)
    fun join(o: Box) = Box(min(left, o.left), min(top, o.top), max(right, o.right), max(bottom, o.bottom))
}

fun boxAt(cx: Float, cy: Float, w: Float, h: Float) = Box(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2)

/** An outline as it was cut out. Filled with the even-odd rule, so an inner outline is a hole. */
class Shape internal constructor(val ops: ByteArray, val points: FloatArray) {
    /** The drawing surface keeps its own version here. */
    @Volatile var native: Any? = null

    val box: Box by lazy {
        var l = Float.MAX_VALUE
        var t = Float.MAX_VALUE
        var r = -Float.MAX_VALUE
        var b = -Float.MAX_VALUE
        for (i in points.indices step 2) {
            l = min(l, points[i]); r = max(r, points[i])
            t = min(t, points[i + 1]); b = max(b, points[i + 1])
        }
        if (points.isEmpty()) Box(0f, 0f, 0f, 0f) else Box(l, t, r, b)
    }

    operator fun plus(other: Shape) = Shape(ops + other.ops, points + other.points)

    fun moved(dx: Float, dy: Float, scale: Float = 1f) =
        Shape(ops, FloatArray(points.size) { points[it] * scale + if (it % 2 == 0) dx else dy })

    companion object {
        const val MOVE: Byte = 0
        const val LINE: Byte = 1
        const val QUAD: Byte = 2
        const val CUBIC: Byte = 3
        const val CLOSE: Byte = 4
    }
}

class Trace {
    private val ops = ArrayList<Byte>()
    private val pts = ArrayList<Float>()
    private fun add(op: Byte, vararg p: Float) = apply {
        ops.add(op)
        p.forEach(pts::add)
    }

    fun m(x: Float, y: Float) = add(Shape.MOVE, x, y)
    fun l(x: Float, y: Float) = add(Shape.LINE, x, y)
    fun q(a: Float, b: Float, x: Float, y: Float) = add(Shape.QUAD, a, b, x, y)
    fun c(a: Float, b: Float, c: Float, d: Float, x: Float, y: Float) = add(Shape.CUBIC, a, b, c, d, x, y)
    fun z() = add(Shape.CLOSE)
    fun shape() = Shape(ops.toByteArray(), pts.toFloatArray())
}

/** A steady pseudo-random number from -1 to 1, so a hand-cut edge looks the same every time. */
fun wobble(a: Float, b: Float, salt: Int = 0): Float {
    var h = a.toRawBits() * 73856093 xor b.toRawBits() * 19349663 xor salt * 83492791
    h = h xor (h ushr 13)
    h *= 1274126177
    h = h xor (h ushr 16)
    return (h and 0xffff) / 32767.5f - 1f
}

/** A polygon with every corner cut a little round, and not quite straight. */
fun poly(vararg p: Float, round: Float = 5f, rough: Float = 0.7f): Shape {
    val n = p.size / 2
    val x = FloatArray(n) { p[it * 2] + wobble(p[it * 2], p[it * 2 + 1], it) * rough }
    val y = FloatArray(n) { p[it * 2 + 1] + wobble(p[it * 2 + 1], p[it * 2], it + 7) * rough }
    val t = Trace()
    for (i in 0 until n) {
        val a = (i + n - 1) % n
        val b = (i + 1) % n
        val la = hypot(x[a] - x[i], y[a] - y[i]).coerceAtLeast(0.001f)
        val lb = hypot(x[b] - x[i], y[b] - y[i]).coerceAtLeast(0.001f)
        val r = min(round, min(la, lb) * 0.48f)
        val sx = x[i] + (x[a] - x[i]) / la * r
        val sy = y[i] + (y[a] - y[i]) / la * r
        if (i == 0) t.m(sx, sy) else t.l(sx, sy)
        t.q(x[i], y[i], x[i] + (x[b] - x[i]) / lb * r, y[i] + (y[b] - y[i]) / lb * r)
    }
    return t.z().shape()
}

fun card(x: Float, y: Float, w: Float, h: Float, round: Float = 6f, rough: Float = 0.8f) =
    poly(x, y, x + w, y, x + w, y + h, x, y + h, round = round, rough = rough)

/** A smooth closed line past the given points. */
fun smooth(vararg p: Float): Shape {
    val n = p.size / 2
    fun mx(i: Int) = (p[i % n * 2] + p[(i + 1) % n * 2]) / 2
    fun my(i: Int) = (p[i % n * 2 + 1] + p[(i + 1) % n * 2 + 1]) / 2
    val t = Trace().m(mx(n - 1), my(n - 1))
    for (i in 0 until n) t.q(p[i * 2], p[i * 2 + 1], mx(i), my(i))
    return t.z().shape()
}

/** A circle cut with scissors: round, with small flats. */
fun disc(cx: Float, cy: Float, rx: Float, ry: Float = rx, rough: Float = 0.018f): Shape {
    val n = if (max(rx, ry) < 6) 10 else 18
    val grow = 1f / cos(PI.toFloat() / n) * 1.0f
    val p = FloatArray(n * 2)
    for (i in 0 until n) {
        val a = 2 * PI.toFloat() * i / n
        val k = grow * (1 + wobble(rx + i, cx, i) * rough)
        p[i * 2] = cx + cos(a) * rx * k
        p[i * 2 + 1] = cy + sin(a) * ry * k
    }
    return smooth(*p)
}

fun star(cx: Float, cy: Float, r: Float, points: Int = 5, inner: Float = 0.5f, round: Float = r * 0.12f): Shape {
    val p = FloatArray(points * 4)
    for (i in 0 until points * 2) {
        val a = PI.toFloat() * i / points - PI.toFloat() / 2
        val k = if (i % 2 == 0) r else r * inner
        p[i * 2] = cx + cos(a) * k
        p[i * 2 + 1] = cy + sin(a) * k
    }
    return poly(*p, round = round, rough = r * 0.02f)
}

/** An open line through points. */
fun open(vararg p: Float): Shape {
    val t = Trace().m(p[0], p[1])
    for (i in 2 until p.size step 2) t.l(p[i], p[i + 1])
    return t.shape()
}

fun curve(x0: Float, y0: Float, cx: Float, cy: Float, x1: Float, y1: Float) = Trace().m(x0, y0).q(cx, cy, x1, y1).shape()

/** Reads M, L, H, V, Q, C and Z with absolute numbers. */
fun svg(d: String): Shape {
    val t = Trace()
    val tokens = Regex("[MLHVQCZ]|-?\\d*\\.?\\d+").findAll(d).map { it.value }.toList()
    var i = 0
    var op = 'M'
    var x = 0f
    var y = 0f
    fun n() = tokens[i++].toFloat()
    while (i < tokens.size) {
        if (tokens[i][0].isLetter()) {
            op = tokens[i++][0]
            if (op == 'Z') {
                t.z()
                continue
            }
        }
        when (op) {
            'M' -> { x = n(); y = n(); t.m(x, y); op = 'L' }
            'L' -> { x = n(); y = n(); t.l(x, y) }
            'H' -> { x = n(); t.l(x, y) }
            'V' -> { y = n(); t.l(x, y) }
            'Q' -> { val a = n(); val b = n(); x = n(); y = n(); t.q(a, b, x, y) }
            'C' -> { val a = n(); val b = n(); val c = n(); val e = n(); x = n(); y = n(); t.c(a, b, c, e, x, y) }
        }
    }
    return t.shape()
}
