package com.inkfernstudio.balloonbubblepop.logic.paint

import com.inkfernstudio.balloonbubblepop.logic.BalloonForm
import com.inkfernstudio.balloonbubblepop.logic.Figure
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** The seven washes of colour: rose, amber, leaf, sea, sky, violet, coral. Clear on a pale sky and on a dark one. */
val HUES: IntArray = intArrayOf(0xE8527C, 0xF5B41C, 0x57B050, 0x1FA8A0, 0x3C8FE0, 0x8A63D6, 0xF0683C)

/** See-through things. Every sprite is square, and the form fills it to [REACH] of the half width. */
object Glass {
    const val REACH = 0.9f

    /** A soap bubble: almost nothing in the middle, thin colours swimming at the rim, a window of light. */
    fun bubble(size: Int, hue: Int): Picture = soap(size, Oval(0f, 0f, REACH, REACH), 1f, Ink(HUES[hue]), 0.10f, hue)

    /** A bubble in the form of a shape, with more colour, so that the shape is easy to see. */
    fun shape(size: Int, figure: Figure, hue: Int): Picture {
        val form = form(figure)
        return soap(size, form, if (figure == Figure.CIRCLE || figure == Figure.OVAL) 0.8f else 0.42f, Ink(HUES[hue]), 0.80f, hue)
    }

    /** Thin rubber with the light coming through it. The round part is centred, the knot hangs below. */
    fun balloon(size: Int, form: BalloonForm, hue: Int): Picture {
        val tint = Ink(HUES[hue])
        val body = form(form)
        // The knot is tied where the rubber really ends below the middle.
        var knotY = body.bottom
        while (body.at(0f, knotY) > 0f && knotY > 0f) knotY -= 0.01f
        val knot = Trace(floatArrayOf(-0.02f, knotY - 0.03f, 0.02f, knotY - 0.03f, 0.085f, knotY + 0.075f, 0f, knotY + 0.055f, -0.085f, knotY + 0.075f))
        val depth = when (form) {
            BalloonForm.ROUND, BalloonForm.LONG -> 0.62f
            BalloonForm.BEAR -> 0.5f
            else -> 0.4f
        }
        val soft = 3f / size
        return paint(size, size) { px, py ->
            val x = (px + .5f) / size * 2 - 1
            val y = (py + .5f) / size * 2 - 1
            val d = body.at(x, y)
            val k = knot.at(x, y)
            val cover = step(soft, -soft, d)
            if (cover <= 0f) {
                val c = step(soft, -soft, k)
                if (c <= 0f) 0 else deep(tint).let { pack(c * .92f, it.r, it.g, it.b) }
            } else {
                val e = clamp(-d / depth)
                val lift = sqrt(max(0f, 1 - (1 - e) * (1 - e)))
                // Watery patches in the colour, darker where it dries at the edge.
                val patch = Noise.cloud(x * 2.1f + hue * 5, y * 2.1f, 31, 3)
                val rim = (1 - e).pow(3f)
                var c = tint.to(Ink(1f, 1f, 1f), 0.03f + 0.17f * lift + 0.14f * patch)
                c = c.to(deep(tint), rim * 0.60f)
                // Light that has gone through and comes out low on the other side.
                val glow = exp(-((x - 0.30f) * (x - 0.30f) + (y - 0.42f) * (y - 0.42f)) * 7f) * e
                c = c.to(Ink(1f, 0.97f, 0.88f), glow * 0.40f)
                val shine = gloss(x, y, body, e)
                c = c.to(Ink(1f, 1f, 1f), shine)
                pack(cover * (0.86f + 0.10f * rim + 0.14f * shine), c.r, c.g, c.b)
            }
        }
    }

    /** Darker without going grey: the strongest part of the colour stays. */
    private fun deep(c: Ink) = Ink(c.r * c.r * 0.92f, c.g * c.g * 0.92f, c.b * c.b * 0.92f).to(c, 0.35f)

    private fun gloss(x: Float, y: Float, body: Form, e: Float): Float {
        // The bright mark sits high on the left of whatever the form is.
        val cx = mix(body.left, body.right, 0.29f)
        val cy = mix(body.top, body.bottom, 0.25f)
        val a = -0.62f
        val dx = x - cx
        val dy = y - cy
        val u = (dx * cos(a) - dy * sin(a)) / 0.17f
        val v = (dx * sin(a) + dy * cos(a)) / 0.085f
        val main = step(1.25f, 0.45f, sqrt(u * u + v * v)) * 0.86f
        val ex = (dx + 0.13f) / 0.04f
        val ey = (dy - 0.2f) / 0.04f
        return max(main, step(1.2f, 0.5f, sqrt(ex * ex + ey * ey)) * 0.7f) * step(0f, 0.12f, e)
    }

    private fun soap(size: Int, body: Form, deep: Float, tint: Ink, fill: Float, seed: Int): Picture {
        val soft = 2.6f / size
        val h = 0.012f
        return paint(size, size) { px, py ->
            val x = (px + .5f) / size * 2 - 1
            val y = (py + .5f) / size * 2 - 1
            val d = body.at(x, y)
            val cover = step(soft, -soft, d)
            if (cover <= 0f) return@paint 0
            val e = clamp(-d / (deep * REACH))
            val out = 1 - e
            // Which way the skin faces here, for the light.
            val nx = (body.at(x + h, y) - body.at(x - h, y)) / (2 * h) * out
            val ny = (body.at(x, y + h) - body.at(x, y - h)) / (2 * h) * out
            val rim = out.pow(2.6f)
            val edge = out.pow(9f)
            // The skin is thicker at the bottom and always moving a little: that is where the colours come from.
            val swirl = Noise.cloud(x * 1.7f + seed * 3.1f, y * 1.7f, 77, 4)
            val thick = 1.15f + out * 1.5f + y * 0.55f + swirl * 1.5f
            val film = Ink(wave(thick, 0f), wave(thick, 0.33f), wave(thick, 0.67f)).to(Ink(1f, 1f, 1f), 0.24f)
            var c = tint.to(film, max(0.05f, 0.42f - fill * 0.45f) + 0.2f * out)
            var a = fill * (0.75f + 0.25f * swirl) + rim * 0.52f + edge * 0.28f + 0.05f * max(0f, swirl)
            // A thin bright line just inside the edge, and a wide soft light at the bottom right.
            val line = exp(-((out - 0.9f) * (out - 0.9f)) / 0.0016f)
            val low = clamp(nx * 0.62f + ny * 0.78f)
            val bounce = low.pow(3f) * step(0.99f, 0.6f, out) * 0.55f
            // The window: a bent patch of light, high on the left, with a small one across from it.
            val high = clamp(-nx * 0.6f - ny * 0.8f)
            val across = -nx * 0.8f + ny * 0.6f
            val band = step(0.60f, 0.66f, out) * step(0.84f, 0.78f, out)
            val window = band * step(0.40f, 0.60f, high) * step(0.42f, 0.34f, kotlin.math.abs(across)) * step(0.018f, 0.032f, kotlin.math.abs(across + 0.08f))
            val small = step(0.70f, 0.74f, out) * step(0.82f, 0.78f, out) * step(0.66f, 0.74f, low) * 0.7f
            val white = max(window * 0.94f, max(small * 0.8f, max(line * 0.55f, bounce * 0.62f)))
            c = c.to(Ink(1f, 1f, 1f), white)
            a = max(a, white * 0.95f)
            pack(cover * min(0.96f, a), c.r, c.g, c.b)
        }
    }

    private fun wave(t: Float, shift: Float) = (0.5 + 0.5 * cos(2 * PI * (t + shift))).toFloat()

    internal fun form(figure: Figure): Form = when (figure) {
        Figure.CIRCLE -> Oval(0f, 0f, 0.86f, 0.86f)
        Figure.OVAL -> Oval(0f, 0f, 0.88f, 0.6f)
        Figure.SQUARE -> Round(box(0.74f, 0.74f), 0.16f)
        Figure.DIAMOND -> Round(floatArrayOf(0f, -0.88f, 0.68f, 0f, 0f, 0.88f, -0.68f, 0f), 0.12f)
        Figure.TRIANGLE -> Round(floatArrayOf(0f, -0.84f, 0.88f, 0.7f, -0.88f, 0.7f), 0.16f)
        Figure.HEXAGON -> Round(ring(6, 0.88f, 0.88f, 30f), 0.12f)
        Figure.STAR -> Round(ring(10, 0.92f, 0.46f, -90f, 0.05f), 0.13f)
        Figure.HEART -> heart(0.02f)
        Figure.CRESCENT -> Trace(smooth(floatArrayOf(0.30f, -0.84f, -0.34f, -0.68f, -0.70f, -0.02f, -0.36f, 0.66f, 0.30f, 0.84f, 0.62f, 0.66f, 0.18f, 0.44f, -0.02f, 0f, 0.18f, -0.44f, 0.62f, -0.66f), true))
    }

    internal fun form(form: BalloonForm): Form = when (form) {
        BalloonForm.ROUND -> Trace(smooth(floatArrayOf(0f, -0.88f, 0.46f, -0.76f, 0.72f, -0.36f, 0.66f, 0.12f, 0.36f, 0.56f, 0f, 0.78f, -0.36f, 0.56f, -0.66f, 0.12f, -0.72f, -0.36f, -0.46f, -0.76f), true))
        BalloonForm.LONG -> Trace(smooth(floatArrayOf(0f, -0.9f, 0.34f, -0.78f, 0.48f, -0.38f, 0.44f, 0.1f, 0.36f, 0.5f, 0f, 0.8f, -0.36f, 0.5f, -0.44f, 0.1f, -0.48f, -0.38f, -0.34f, -0.78f), true))
        BalloonForm.HEART -> heart(-0.06f)
        BalloonForm.STAR -> Round(ring(10, 0.9f, 0.5f, -90f, -0.02f), 0.2f)
        BalloonForm.BEAR -> Many(Trace(smooth(floatArrayOf(0f, -0.62f, 0.44f, -0.54f, 0.7f, -0.12f, 0.6f, 0.36f, 0f, 0.74f, -0.6f, 0.36f, -0.7f, -0.12f, -0.44f, -0.54f), true)), Oval(-0.48f, -0.58f, 0.27f, 0.27f), Oval(0.48f, -0.58f, 0.27f, 0.27f))
    }

    private fun heart(dy: Float) = Trace(
        smooth(
            floatArrayOf(0f, -0.42f, 0.2f, -0.68f, 0.52f, -0.76f, 0.82f, -0.54f, 0.84f, -0.14f, 0.52f, 0.34f, 0.03f, 0.8f, -0.03f, 0.8f, -0.52f, 0.34f, -0.84f, -0.14f, -0.82f, -0.54f, -0.52f, -0.76f, -0.2f, -0.68f)
                .mapIndexed { i, v -> if (i % 2 == 1) v + dy else v }.toFloatArray(),
            true,
        ),
    )

    private fun box(w: Float, h: Float) = floatArrayOf(-w, -h, w, -h, w, h, -w, h)

    private fun ring(n: Int, outer: Float, inner: Float, from: Float, dy: Float = 0f) = FloatArray(n * 2) {
        val i = it / 2
        val a = (from + 360f * i / n) * RAD
        val r = if (i % 2 == 0) outer else inner
        if (it % 2 == 0) r * cos(a) else r * sin(a) + dy
    }
}

/** Straight sides with round corners: the corner points are pulled in, and the edge is pushed out again. */
internal class Round(points: FloatArray, private val by: Float) : Form(
    points.filterIndexed { i, _ -> i % 2 == 0 }.min(), points.filterIndexed { i, _ -> i % 2 == 1 }.min(),
    points.filterIndexed { i, _ -> i % 2 == 0 }.max(), points.filterIndexed { i, _ -> i % 2 == 1 }.max(),
) {
    private val inner = Trace(points.map { it * (1 - by) }.toFloatArray())
    override fun at(x: Float, y: Float) = inner.at(x, y) - by * 0.62f
}

/** Several forms that have grown together. */
internal class Many(private vararg val all: Form) : Form(all.minOf { it.left }, all.minOf { it.top }, all.maxOf { it.right }, all.maxOf { it.bottom }) {
    override fun at(x: Float, y: Float): Float {
        var best = all[0].at(x, y)
        for (i in 1 until all.size) {
            val d = all[i].at(x, y)
            val h = clamp(0.5f + 0.5f * (d - best) / 0.12f)
            best = mix(d, best, h) - 0.12f * h * (1 - h)
        }
        return best
    }
}
