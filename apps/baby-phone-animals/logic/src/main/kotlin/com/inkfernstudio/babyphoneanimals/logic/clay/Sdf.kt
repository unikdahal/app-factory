package com.inkfernstudio.babyphoneanimals.logic.clay

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** A shape as a signed distance: negative inside, in design units. The box is where it can be inside. */
abstract class Sdf(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    abstract fun at(x: Float, y: Float): Float
}

private class Fn(l: Float, t: Float, r: Float, b: Float, val f: (Float, Float) -> Float) : Sdf(l, t, r, b) {
    override fun at(x: Float, y: Float) = f(x, y)
}

private fun rad(degrees: Float) = (degrees * Math.PI / 180).toFloat()

/** An egg or a ball. [turn] is in degrees. */
fun ell(cx: Float, cy: Float, rx: Float, ry: Float, turn: Float = 0f): Sdf {
    val c = cos(rad(turn))
    val s = sin(rad(turn))
    val w = sqrt(rx * rx * c * c + ry * ry * s * s)
    val h = sqrt(rx * rx * s * s + ry * ry * c * c)
    val small = min(rx, ry)
    return Fn(cx - w, cy - h, cx + w, cy + h) { x, y ->
        val dx = x - cx
        val dy = y - cy
        val u = (dx * c + dy * s) / rx
        val v = (-dx * s + dy * c) / ry
        val k = sqrt(u * u + v * v)
        // Outside, the gradient is used so that edges and shadows have the same width all round.
        if (k < 1f) {
            (k - 1f) * small
        } else {
            val g = sqrt(u * u / (rx * rx) + v * v / (ry * ry))
            if (g == 0f) -small else k * (k - 1f) / g
        }
    }
}

fun ball(cx: Float, cy: Float, r: Float) = ell(cx, cy, r, r)

/** A rolled piece from one point to another that can be thicker at one end. */
fun roll(x1: Float, y1: Float, x2: Float, y2: Float, r1: Float, r2: Float = r1): Sdf {
    val bx = x2 - x1
    val by = y2 - y1
    val len = max(bx * bx + by * by, 1e-4f)
    val r = max(r1, r2)
    return Fn(min(x1, x2) - r, min(y1, y2) - r, max(x1, x2) + r, max(y1, y2) + r) { x, y ->
        val px = x - x1
        val py = y - y1
        val h = ((px * bx + py * by) / len).coerceIn(0f, 1f)
        hypot(px - bx * h, py - by * h) - (r1 + (r2 - r1) * h)
    }
}

/** A rolled piece along a curve of points (x, y, x, y, ...), smoothed, from [r1] to [r2]. */
fun snake(r1: Float, r2: Float, vararg p: Float): Sdf {
    val n = p.size / 2
    require(n >= 2) { "a snake needs two points" }
    val steps = 7
    val xs = ArrayList<Float>()
    val ys = ArrayList<Float>()
    fun px(i: Int) = p[i.coerceIn(0, n - 1) * 2]
    fun py(i: Int) = p[i.coerceIn(0, n - 1) * 2 + 1]
    fun spline(a: Float, b: Float, c: Float, d: Float, t: Float) =
        0.5f * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t)
    for (i in 0 until n - 1) {
        for (s in 0 until steps) {
            val t = s / steps.toFloat()
            xs += spline(px(i - 1), px(i), px(i + 1), px(i + 2), t)
            ys += spline(py(i - 1), py(i), py(i + 1), py(i + 2), t)
        }
    }
    xs += px(n - 1)
    ys += py(n - 1)
    val x0 = xs.toFloatArray()
    val y0 = ys.toFloatArray()
    val m = x0.size - 1
    val r = max(r1, r2)
    return Fn(x0.min() - r, y0.min() - r, x0.max() + r, y0.max() + r) { x, y ->
        var best = Float.MAX_VALUE
        for (i in 0 until m) {
            val bx = x0[i + 1] - x0[i]
            val by = y0[i + 1] - y0[i]
            val qx = x - x0[i]
            val qy = y - y0[i]
            val h = ((qx * bx + qy * by) / max(bx * bx + by * by, 1e-4f)).coerceIn(0f, 1f)
            val ex = qx - bx * h
            val ey = qy - by * h
            val d = sqrt(ex * ex + ey * ey) - (r1 + (r2 - r1) * (i + h) / m)
            if (d < best) best = d
        }
        best
    }
}

/** A slab with round corners. */
fun slab(cx: Float, cy: Float, w: Float, h: Float, corner: Float, turn: Float = 0f): Sdf {
    val c = cos(rad(turn))
    val s = sin(rad(turn))
    val hw = w / 2
    val hh = h / 2
    val ex = abs(hw * c) + abs(hh * s)
    val ey = abs(hw * s) + abs(hh * c)
    return Fn(cx - ex, cy - ey, cx + ex, cy + ey) { x, y ->
        val dx = x - cx
        val dy = y - cy
        val qx = abs(dx * c + dy * s) - hw + corner
        val qy = abs(-dx * s + dy * c) - hh + corner
        min(max(qx, qy), 0f) + hypot(max(qx, 0f), max(qy, 0f)) - corner
    }
}

/**
 * A cushion: between an egg ([full] = 2) and a slab (8 and more), without a flat top or a ridge anywhere.
 * This is what a finger wants to press.
 */
fun cushion(cx: Float, cy: Float, w: Float, h: Float, full: Float = 3f): Sdf {
    val hw = w / 2
    val hh = h / 2
    val small = min(hw, hh)
    return Fn(cx - hw, cy - hh, cx + hw, cy + hh) { x, y ->
        val u = abs(x - cx) / hw
        val v = abs(y - cy) / hh
        val sum = u.pow(full) + v.pow(full)
        if (sum <= 0f) {
            -small
        } else {
            val k = sum.pow(1 / full)
            // How far it is to the edge along the slope, so rims and shadows are even all round.
            val gu = (u / k).pow(full - 1) / hw
            val gv = (v / k).pow(full - 1) / hh
            (k - 1f) / max(sqrt(gu * gu + gv * gv), 1e-6f)
        }
    }
}

/** A croissant: a bent roll around (cx, cy), thickest at [facing] degrees and thin at both tips. */
fun crescent(cx: Float, cy: Float, around: Float, thick: Float, facing: Float): Sdf {
    val far = around + thick
    val reach = 2.06f // radians from the thickest place to each tip
    val c = cos(rad(facing))
    val s = sin(rad(facing))
    val tip = thick * 0.14f
    return Fn(cx - far, cy - far, cx + far, cy + far) { x, y ->
        val u = (x - cx) * c + (y - cy) * s
        val v = abs(-(x - cx) * s + (y - cy) * c)
        val angle = atan2(v, u)
        if (angle < reach) {
            abs(hypot(u, v) - around) - (tip + (thick - tip) * cos(angle / reach * 1.5708f))
        } else {
            hypot(u - around * cos(reach), v - around * sin(reach)) - tip
        }
    }
}

/** Corner points, rounded by [round] on the outside. */
fun poly(round: Float, vararg p: Float): Sdf {
    val n = p.size / 2
    require(n >= 3) { "a polygon needs three points" }
    val xs = FloatArray(n) { p[it * 2] }
    val ys = FloatArray(n) { p[it * 2 + 1] }
    return Fn(xs.min() - round, ys.min() - round, xs.max() + round, ys.max() + round) { x, y ->
        var d = Float.MAX_VALUE
        var sign = 1f
        var j = n - 1
        for (i in 0 until n) {
            val ex = xs[j] - xs[i]
            val ey = ys[j] - ys[i]
            val wx = x - xs[i]
            val wy = y - ys[i]
            val t = ((wx * ex + wy * ey) / max(ex * ex + ey * ey, 1e-4f)).coerceIn(0f, 1f)
            val bx = wx - ex * t
            val by = wy - ey * t
            d = min(d, bx * bx + by * by)
            val a = y >= ys[i]
            val b = y < ys[j]
            val c = ex * wy > ey * wx
            if ((a && b && c) || (!a && !b && !c)) sign = -sign
            j = i
        }
        sign * sqrt(d) - round
    }
}

/** Pieces squeezed together. [k] is how wide the seam is smoothed. */
fun join(k: Float, vararg parts: Sdf): Sdf = Fn(
    parts.minOf { it.left } - k / 4,
    parts.minOf { it.top } - k / 4,
    parts.maxOf { it.right } + k / 4,
    parts.maxOf { it.bottom } + k / 4,
) { x, y ->
    var d = parts[0].at(x, y)
    for (i in 1 until parts.size) {
        val e = parts[i].at(x, y)
        d = if (k <= 0f) {
            min(d, e)
        } else {
            val h = max(k - abs(d - e), 0f) / k
            min(d, e) - h * h * k / 4
        }
    }
    d
}

/** What is left of [a] where [b] also is. */
fun both(a: Sdf, b: Sdf): Sdf =
    Fn(max(a.left, b.left), max(a.top, b.top), min(a.right, b.right), min(a.bottom, b.bottom)) { x, y -> max(a.at(x, y), b.at(x, y)) }

/** [a] with [b] cut away. */
fun cut(a: Sdf, b: Sdf): Sdf = Fn(a.left, a.top, a.right, a.bottom) { x, y -> max(a.at(x, y), -b.at(x, y)) }

/** The other side of the face. */
fun mirror(a: Sdf): Sdf = Fn(-a.right, a.top, -a.left, a.bottom) { x, y -> a.at(-x, y) }

fun moved(a: Sdf, dx: Float, dy: Float, scale: Float = 1f): Sdf =
    Fn(a.left * scale + dx, a.top * scale + dy, a.right * scale + dx, a.bottom * scale + dy) { x, y ->
        a.at((x - dx) / scale, (y - dy) / scale) * scale
    }
