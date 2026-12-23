package com.inkfernstudio.streettospace.art

import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The few strokes all pictures are made of. The phone draws them on its canvas, the desk preview on another. Colours are ARGB. */
interface Pen {
    fun poly(color: Int, vararg xy: Float)
    fun oval(color: Int, cx: Float, cy: Float, rx: Float, ry: Float)
    fun line(color: Int, width: Float, vararg xy: Float)
    /** A closed soft shape through all points. */
    fun blob(color: Int, vararg xy: Float)
    fun fade(top: Int, bottom: Int, l: Float, t: Float, r: Float, b: Float)
    /** Light that is strongest in the middle and gone at the edge. */
    fun glow(color: Int, cx: Float, cy: Float, r: Float)
    fun round(color: Int, l: Float, t: Float, r: Float, b: Float, corner: Float)
}

fun rgb(hex: Long): Int = (0xFF000000 or hex).toInt()
fun Int.alpha(a: Float): Int = (this and 0xFFFFFF) or (((this ushr 24) * a.coerceIn(0f, 1f)).toInt() shl 24)
fun mix(a: Int, b: Int, t: Float): Int {
    fun c(s: Int) = (((a ushr s) and 255) + ((((b ushr s) and 255) - ((a ushr s) and 255)) * t)).toInt().coerceIn(0, 255) shl s
    return c(24) or c(16) or c(8) or c(0)
}
fun Int.light(t: Float) = mix(this, (0xFFFFFF or (this and -0x1000000)), t)
fun Int.dark(t: Float) = mix(this, (0x1B1440 or (this and -0x1000000)), t)

/** Solid shapes seen from a corner. x goes down to the right, y down to the left, z up. One unit is [k] pixels. */
class Iso(val pen: Pen, val ox: Float, val oy: Float, val k: Float, val night: Float = 0f) {
    fun sx(x: Float, y: Float) = ox + (x - y) * .866f * k
    fun sy(x: Float, y: Float, z: Float) = oy + (x + y) * .5f * k - z * k
    fun at(x: Float, y: Float) = Iso(pen, sx(x, y), sy(x, y, 0f), k, night)
    fun sized(s: Float) = Iso(pen, ox, oy, k * s, night)

    /** Colour in the light of the hour. */
    fun tone(c: Int): Int = if (night <= 0f) c else mix(c, moon(c), night)
    /** Moonlight takes the red and green out and leaves the blue, so colours stay apart. */
    private fun moon(c: Int): Int = (c and -0x1000000) or ((((c ushr 16) and 255) * .42f + 8).toInt() shl 16) or ((((c ushr 8) and 255) * .46f + 10).toInt() shl 8) or ((c and 255) * .62f + 34).toInt()
    fun raw(c: Int, vararg p: Float) {
        val out = FloatArray(p.size / 3 * 2)
        for (i in 0 until p.size / 3) { out[i * 2] = sx(p[i * 3], p[i * 3 + 1]); out[i * 2 + 1] = sy(p[i * 3], p[i * 3 + 1], p[i * 3 + 2]) }
        pen.poly(c, *out)
    }
    fun face(c: Int, vararg p: Float) = raw(tone(c), *p)

    /** A wall that looks down-left, on the plane y. */
    fun wallY(c: Int, y: Float, x0: Float, x1: Float, z0: Float, z1: Float) = face(c, x0, y, z0, x1, y, z0, x1, y, z1, x0, y, z1)
    /** A wall that looks down-right, on the plane x. */
    fun wallX(c: Int, x: Float, y0: Float, y1: Float, z0: Float, z1: Float) = face(c, x, y0, z0, x, y1, z0, x, y1, z1, x, y0, z1)
    fun flat(c: Int, x0: Float, y0: Float, x1: Float, y1: Float, z: Float = 0f) = face(c, x0, y0, z, x1, y0, z, x1, y1, z, x0, y1, z)

    fun box(c: Int, x: Float, y: Float, z: Float, w: Float, d: Float, h: Float, top: Int = c.light(.30f)) {
        wallY(c, y + d, x, x + w, z, z + h)
        wallX(c.dark(.22f), x + w, y, y + d, z, z + h)
        flat(top, x, y, x + w, y + d, z + h)
    }

    fun shadow(x: Float, y: Float, w: Float, d: Float, h: Float) {
        val s = min(h * .4f, 3.6f)
        val c = rgb(0x1B1440).alpha(.17f)
        raw(c, x, y + d, 0f, x, y, 0f, x + s, y - s * .35f, 0f, x + w + s, y - s * .35f, 0f, x + w + s, y + d - s * .35f, 0f, x + w, y + d, 0f)
    }

    /** Rows of windows on both walls of a box. */
    fun windows(x: Float, y: Float, z: Float, w: Float, d: Float, h: Float, across: Int, rows: Int, glass: Int = rgb(0x9FD8F2), seed: Int = 0, wide: Float = .6f) {
        for (r in 0 until rows) for (i in 0 until across) {
            val z0 = z + h * (r + .28f) / rows
            val z1 = z + h * (r + .28f + .5f) / rows
            pane(glass, seed + r * 7 + i * 3) { c ->
                val a = x + w * (i + .5f - wide / 2) / across
                raw(c, a, y + d, z0, a + w * wide / across, y + d, z0, a + w * wide / across, y + d, z1, a, y + d, z1)
            }
            pane(glass.dark(.16f), seed + r * 5 + i * 11 + 4) { c ->
                val a = y + d * (i + .5f - wide / 2) / across
                raw(c, x + w, a, z0, x + w, a + d * wide / across, z0, x + w, a + d * wide / across, z1, x + w, a, z1)
            }
        }
    }

    /** Most windows light up in the evening. */
    fun pane(glass: Int, seed: Int, draw: (Int) -> Unit) =
        draw(if (night > .3f && (seed * 2654435 ushr 5) % 10 < 7) mix(tone(glass), rgb(0xFFD66B), min(1f, night * 1.3f)) else tone(glass))

    /** Saddle roof, ridge along x. */
    fun gable(c: Int, x: Float, y: Float, z: Float, w: Float, d: Float, h: Float, o: Float = .35f) {
        val m = y + d / 2
        face(c.dark(.32f), x + w, y, z, x + w, y + d, z, x + w, m, z + h)
        face(c.dark(.10f), x - o, y - o, z - .1f, x + w + o, y - o, z - .1f, x + w + o, m, z + h, x - o, m, z + h)
        face(c, x - o, y + d + o, z - .15f, x + w + o, y + d + o, z - .15f, x + w + o, m, z + h, x - o, m, z + h)
        face(c.light(.35f), x - o, m, z + h, x + w + o, m, z + h, x + w + o, m + .25f, z + h - .12f, x - o, m + .25f, z + h - .12f)
    }

    fun pyramid(c: Int, x: Float, y: Float, z: Float, w: Float, d: Float, h: Float) {
        val mx = x + w / 2
        val my = y + d / 2
        face(c, x, y + d, z, x + w, y + d, z, mx, my, z + h)
        face(c.dark(.25f), x + w, y, z, x + w, y + d, z, mx, my, z + h)
    }

    /** Striped awning over the front wall. */
    fun awning(a: Int, b: Int, y: Float, x0: Float, x1: Float, z: Float, out: Float = 1.1f, n: Int = 6) {
        for (i in 0 until n) {
            val l = x0 + (x1 - x0) * i / n
            val r = x0 + (x1 - x0) * (i + 1) / n
            val c = if (i % 2 == 0) a else b
            face(c, l, y, z, r, y, z, r, y + out, z - .75f, l, y + out, z - .75f)
            face(c.dark(.12f), l, y + out, z - .75f, r, y + out, z - .75f, r, y + out, z - 1.05f, l, y + out, z - 1.05f)
        }
    }
    fun awningX(a: Int, b: Int, x: Float, y0: Float, y1: Float, z: Float, out: Float = 1.1f, n: Int = 6) {
        for (i in 0 until n) {
            val l = y0 + (y1 - y0) * i / n
            val r = y0 + (y1 - y0) * (i + 1) / n
            val c = (if (i % 2 == 0) a else b).dark(.12f)
            face(c, x, l, z, x, r, z, x + out, r, z - .75f, x + out, l, z - .75f)
            face(c.dark(.14f), x + out, l, z - .75f, x + out, r, z - .75f, x + out, r, z - 1.05f, x + out, l, z - 1.05f)
        }
    }

    fun disc(c: Int, x: Float, y: Float, z: Float, r: Float) = pen.oval(tone(c), sx(x, y), sy(x, y, z), r * 1.2247f * k, r * .7071f * k)

    fun drum(c: Int, x: Float, y: Float, z: Float, r: Float, h: Float, top: Int = c.light(.3f)) {
        val cx = sx(x, y)
        val rx = r * 1.2247f * k
        val ry = r * .7071f * k
        val b = sy(x, y, z)
        val t = sy(x, y, z + h)
        val shades = intArrayOf(c.light(.10f), c, c.dark(.10f), c.dark(.20f), c.dark(.28f))
        val n = 15
        for (i in 0 until n) {
            val a0 = Math.PI * (1 - i / n.toDouble())
            val a1 = Math.PI * (1 - (i + 1.35) / n).coerceAtLeast(0.0)
            pen.poly(
                tone(shades[i / 3]), cx + (cos(a0) * rx).toFloat(), t + (sin(a0) * ry).toFloat(), cx + (cos(a1) * rx).toFloat(), t + (sin(a1) * ry).toFloat(),
                cx + (cos(a1) * rx).toFloat(), b + (sin(a1) * ry).toFloat(), cx + (cos(a0) * rx).toFloat(), b + (sin(a0) * ry).toFloat(),
            )
        }
        pen.oval(tone(top), cx, t, rx, ry)
    }

    fun cone(c: Int, x: Float, y: Float, z: Float, r: Float, h: Float) {
        val cx = sx(x, y)
        val rx = r * 1.2247f * k
        val ry = r * .7071f * k
        val b = sy(x, y, z)
        val t = sy(x, y, z + h)
        val n = 12
        for (i in 0 until n) {
            val a0 = Math.PI * (1 - i / n.toDouble())
            val a1 = Math.PI * (1 - (i + 1.2) / n).coerceAtLeast(0.0)
            pen.poly(tone(c.light(.15f).dark(.34f * i / n)), cx, t, cx + (cos(a0) * rx).toFloat(), b + (sin(a0) * ry).toFloat(), cx + (cos(a1) * rx).toFloat(), b + (sin(a1) * ry).toFloat())
        }
    }

    /** Half a ball on a flat ground. */
    fun dome(c: Int, x: Float, y: Float, z: Float, r: Float, flat: Float = 1f) {
        val cx = sx(x, y)
        val cy = sy(x, y, z)
        val rx = r * 1.2247f * k
        fun half(col: Int, s: Float, dx: Float) {
            val p = FloatArray(52)
            for (i in 0..12) { val a = Math.PI * (1 + i / 12.0); p[i * 2] = cx + dx + (cos(a) * rx * s).toFloat(); p[i * 2 + 1] = cy + (sin(a) * rx * s * flat * .92f).toFloat() }
            for (i in 0..12) { val a = Math.PI * i / 12.0; p[26 + i * 2] = cx + dx + (cos(a) * rx * s).toFloat(); p[27 + i * 2] = cy + (sin(a) * r * .7071f * k * s).toFloat() }
            pen.poly(col, *p)
        }
        half(tone(c.dark(.2f)), 1f, 0f)
        half(tone(c), .86f, -rx * .11f)
        half(tone(c.light(.28f)), .5f, -rx * .3f)
    }

    fun ball(c: Int, x: Float, y: Float, z: Float, r: Float) {
        val cx = sx(x, y)
        val cy = sy(x, y, z)
        val q = r * k
        pen.oval(tone(c.dark(.2f)), cx, cy, q, q)
        pen.oval(tone(c), cx - q * .12f, cy - q * .12f, q * .86f, q * .86f)
        pen.oval(tone(c.light(.3f)), cx - q * .32f, cy - q * .36f, q * .4f, q * .36f)
    }

    fun rod(c: Int, w: Float, vararg p: Float) {
        val out = FloatArray(p.size / 3 * 2)
        for (i in 0 until p.size / 3) { out[i * 2] = sx(p[i * 3], p[i * 3 + 1]); out[i * 2 + 1] = sy(p[i * 3], p[i * 3 + 1], p[i * 3 + 2]) }
        pen.line(tone(c), max(1f, w * k), *out)
    }

    fun tree(x: Float, y: Float, s: Float = 1f, c: Int = rgb(0x3FA35B)) {
        pen.oval(rgb(0x1B1440).alpha(.15f), sx(x, y) + s * k * .5f, sy(x, y, 0f), s * k * 1.1f, s * k * .5f)
        rod(rgb(0x7A5238), .28f * s, x, y, 0f, x, y, 1.2f * s)
        ball(c, x, y, 2f * s, 1.05f * s)
    }
    fun pine(x: Float, y: Float, s: Float = 1f, c: Int = rgb(0x2F8063)) {
        pen.oval(rgb(0x1B1440).alpha(.15f), sx(x, y) + s * k * .4f, sy(x, y, 0f), s * k, s * k * .45f)
        rod(rgb(0x6B4932), .28f * s, x, y, 0f, x, y, .8f * s)
        for (i in 0..2) cone(c.light(i * .07f), x, y, (.6f + i * .85f) * s, (1.05f - i * .25f) * s, 1.5f * s)
    }
    fun lamp(x: Float, y: Float, h: Float = 2.6f) {
        rod(rgb(0x3E3A5E), .16f, x, y, 0f, x, y, h)
        val cx = sx(x, y)
        val cy = sy(x, y, h)
        if (night > .2f) pen.glow(rgb(0xFFD66B).alpha(night * .55f), cx, cy, 2.6f * k)
        pen.oval(if (night > .2f) rgb(0xFFE9A8) else tone(rgb(0xFFF3CF)), cx, cy, .32f * k, .32f * k)
    }
    fun flag(c: Int, x: Float, y: Float, z: Float, h: Float = 2.4f, w: Float = 1.7f) {
        rod(rgb(0x5A5678), .13f, x, y, z, x, y, z + h)
        face(c, x, y, z + h, x + w, y, z + h - .15f, x + w * .8f, y, z + h - .55f, x + w, y, z + h - 1f, x, y, z + h - 1.05f)
    }
    /** A board on two posts above the front edge of a roof. */
    fun sign(c: Int, ink: Int, y: Float, x0: Float, x1: Float, z: Float, h: Float = 1.3f, marks: Int = 4) {
        wallX(c.dark(.35f), x1, y - .25f, y, z, z + h)
        wallY(c, y, x0, x1, z, z + h)
        val w = (x1 - x0) / (marks + .8f)
        for (i in 0 until marks) wallY(ink, y + .02f, x0 + w * (i + .55f), x0 + w * (i + 1.2f), z + h * .28f, z + h * (.72f - (i * 5 % 3) * .08f))
    }
}
