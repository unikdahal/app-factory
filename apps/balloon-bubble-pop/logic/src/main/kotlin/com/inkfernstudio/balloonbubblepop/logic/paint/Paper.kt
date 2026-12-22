package com.inkfernstudio.balloonbubblepop.logic.paint

import java.util.stream.IntStream
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Watercolour, worked out pixel by pixel. No Android in here, so the pictures can be looked at and tested anywhere.
 * A picture is an IntArray of ARGB, not premultiplied, as Android's Bitmap.createBitmap wants it.
 */
class Picture(val width: Int, val height: Int, val argb: IntArray)

internal fun clamp(v: Float) = if (v < 0f) 0f else if (v > 1f) 1f else v
internal fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
internal fun step(from: Float, to: Float, v: Float): Float {
    val t = clamp((v - from) / (to - from))
    return t * t * (3f - 2f * t)
}

/** A colour as three numbers from 0 to 1. */
internal class Ink(val r: Float, val g: Float, val b: Float) {
    constructor(hex: Int) : this((hex shr 16 and 255) / 255f, (hex shr 8 and 255) / 255f, (hex and 255) / 255f)

    fun to(o: Ink, t: Float) = Ink(mix(r, o.r, t), mix(g, o.g, t), mix(b, o.b, t))
    fun times(f: Float) = Ink(r * f, g * f, b * f)
}

internal fun pack(a: Float, r: Float, g: Float, b: Float): Int =
    ((clamp(a) * 255f + .5f).toInt() shl 24) or ((clamp(r) * 255f + .5f).toInt() shl 16) or
        ((clamp(g) * 255f + .5f).toInt() shl 8) or (clamp(b) * 255f + .5f).toInt()

/** Works on several rows at once, on as many cores as there are. */
internal inline fun paint(width: Int, height: Int, crossinline at: (Int, Int) -> Int): Picture {
    val out = IntArray(width * height)
    IntStream.range(0, height).parallel().forEach { y -> for (x in 0 until width) out[y * width + x] = at(x, y) }
    return Picture(width, height, out)
}

internal object Noise {
    private fun hash(x: Int, y: Int, seed: Int): Float {
        var n = x * 374_761_393 + y * 668_265_263 + seed * 1_274_126_177
        n = (n xor (n ushr 13)) * 1_274_126_177
        return ((n xor (n ushr 16)) and 0xffff) / 65_535f
    }

    /** Soft noise from -1 to 1. */
    fun soft(x: Float, y: Float, seed: Int): Float {
        val fx = floor(x)
        val fy = floor(y)
        val ix = fx.toInt()
        val iy = fy.toInt()
        val tx = (x - fx).let { it * it * (3 - 2 * it) }
        val ty = (y - fy).let { it * it * (3 - 2 * it) }
        val top = mix(hash(ix, iy, seed), hash(ix + 1, iy, seed), tx)
        val low = mix(hash(ix, iy + 1, seed), hash(ix + 1, iy + 1, seed), tx)
        return mix(top, low, ty) * 2f - 1f
    }

    fun cloud(x: Float, y: Float, seed: Int, octaves: Int = 4): Float {
        var sum = 0f
        var size = 0.5f
        var px = x
        var py = y
        for (i in 0 until octaves) {
            sum += soft(px, py, seed + i * 17) * size
            val qx = px * 1.6f - py * 1.2f
            py = px * 1.2f + py * 1.6f
            px = qx
            size *= 0.5f
        }
        return sum
    }
}

/** The distance to the edge of a form: negative inside. The box is where it can be. */
internal abstract class Form(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    abstract fun at(x: Float, y: Float): Float
}

internal class Oval(private val cx: Float, private val cy: Float, private val rx: Float, private val ry: Float, turn: Float = 0f) :
    Form(cx - max(rx, ry), cy - max(rx, ry), cx + max(rx, ry), cy + max(rx, ry)) {
    private val c = kotlin.math.cos(turn * RAD)
    private val s = kotlin.math.sin(turn * RAD)
    override fun at(x: Float, y: Float): Float {
        val dx = x - cx
        val dy = y - cy
        val px = (dx * c + dy * s) / rx
        val py = (dy * c - dx * s) / ry
        val k = sqrt(px * px + py * py)
        if (k < 0.001f) return -min(rx, ry)
        val g = sqrt(px * px / (rx * rx) + py * py / (ry * ry))
        return k * (k - 1f) / g
    }
}

/** Closed and filled, or an open line with a width. [points] are x, y, x, y. */
internal class Trace(private val points: FloatArray, private val half: Float = 0f) : Form(
    points.filterIndexed { i, _ -> i % 2 == 0 }.min() - half, points.filterIndexed { i, _ -> i % 2 == 1 }.min() - half,
    points.filterIndexed { i, _ -> i % 2 == 0 }.max() + half, points.filterIndexed { i, _ -> i % 2 == 1 }.max() + half,
) {
    override fun at(x: Float, y: Float): Float {
        val n = points.size / 2
        val closed = half == 0f
        var best = Float.MAX_VALUE
        var inside = false
        var ax = points[if (closed) 2 * n - 2 else 0]
        var ay = points[if (closed) 2 * n - 1 else 1]
        for (i in (if (closed) 0 else 1) until n) {
            val bx = points[2 * i]
            val by = points[2 * i + 1]
            val ex = bx - ax
            val ey = by - ay
            val wx = x - ax
            val wy = y - ay
            val len = ex * ex + ey * ey
            val t = if (len == 0f) 0f else clamp((wx * ex + wy * ey) / len)
            val dx = wx - ex * t
            val dy = wy - ey * t
            val d = dx * dx + dy * dy
            if (d < best) best = d
            if (closed && (ay > y) != (by > y) && x < (bx - ax) * (y - ay) / (by - ay) + ax) inside = !inside
            ax = bx
            ay = by
        }
        val d = sqrt(best)
        return if (closed) (if (inside) -d else d) else d - half
    }
}

internal const val RAD = 0.017453292f

/** A smooth line through all points. */
internal fun smooth(points: FloatArray, closed: Boolean, parts: Int = 7): FloatArray {
    val n = points.size / 2
    val out = ArrayList<Float>()
    fun p(i: Int, k: Int): Float = points[2 * (if (closed) i.mod(n) else i.coerceIn(0, n - 1)) + k]
    for (i in 0 until if (closed) n else n - 1) for (s in 0 until parts) {
        val t = s / parts.toFloat()
        for (k in 0..1) {
            val a = p(i - 1, k)
            val b = p(i, k)
            val c = p(i + 1, k)
            val d = p(i + 2, k)
            out += 0.5f * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t)
        }
    }
    if (!closed) {
        out += p(n - 1, 0)
        out += p(n - 1, 1)
    }
    return out.toFloatArray()
}

/** The tooth of cold-pressed paper. A tile that repeats without a seam: grey with alpha, to be laid over everything. */
fun paperGrain(size: Int = 256): Picture = paint(size, size) { x, y ->
    fun wrapped(scale: Int, seed: Int): Float {
        // Mixed with itself from the other side, so that the edges meet.
        val u = x.toFloat() / size
        val v = y.toFloat() / size
        fun n(a: Float, b: Float) = Noise.soft(a * scale, b * scale, seed)
        return mix(mix(n(u, v), n(u - 1, v), step(0.75f, 1f, u)), mix(n(u, v - 1), n(u - 1, v - 1), step(0.75f, 1f, u)), step(0.75f, 1f, v))
    }
    val tooth = wrapped(96, 3) * 0.5f + wrapped(128, 9) * 0.5f
    val shade = if (tooth > 0) 1f else 0.25f
    pack(abs(tooth) * if (tooth > 0) 0.085f else 0.07f, shade, shade, if (tooth > 0) 1f else 0.4f)
}
