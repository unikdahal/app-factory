package com.inkfernstudio.babyphoneanimals.logic.clay

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class Stuff { CLAY, FELT, GLASS }

/**
 * One lump of clay, a patch of felt or a glass bead.
 * [puff] is how far the rounded edge reaches, [press] how deep it sits on what is below (0 for no shadow).
 */
class Piece(
    val shape: Sdf,
    val color: Int,
    val puff: Float = 60f,
    val stuff: Stuff = Stuff.CLAY,
    val press: Float = 1f,
    val wear: Float = 1f,
    /** For slabs with a flat top: the rim runs into it without a line. */
    val flat: Boolean = false,
)

/** Pixels in ARGB, not premultiplied. [left] and [top] are in design units, [scale] is pixels for one unit. */
class Sprite(val pixels: IntArray, val width: Int, val height: Int, val left: Float, val top: Float, val scale: Float) {
    val right get() = left + width / scale
    val bottom get() = top + height / scale
}

/**
 * Turns lumps into a lit picture. Every lump gets a height, the height gives a direction, and one soft lamp at the
 * upper left does the rest. Nothing here knows about Android, so the art can be tested and looked at on any machine.
 */
object Kiln {
    private const val N = 512
    private const val MARGIN = 46f

    /** Thumb marks, small dents and grain, as one tile that repeats. */
    private val dents: FloatArray by lazy {
        val tile = FloatArray(N * N)
        addNoise(tile, 5, 11f, 1)
        addNoise(tile, 14, 4.2f, 2)
        addNoise(tile, 60, 0.62f, 3)
        val random = Random(4)
        // A few fingerprints: fine arcs that fade out.
        repeat(6) {
            val cx = random.nextInt(N)
            val cy = random.nextInt(N)
            val ox = random.nextFloat() * 60 - 30
            for (dy in -46..46) for (dx in -34..34) {
                val fade = 1f - (dx * dx / 1156f + dy * dy / 2116f)
                if (fade <= 0f) continue
                val ring = sqrt((dx - ox) * (dx - ox) + (dy + 60f) * (dy + 60f))
                tile[((cy + dy) and (N - 1)) * N + ((cx + dx) and (N - 1))] += sin(ring * 1.05f) * 0.30f * min(1f, fade * 2)
            }
        }
        tile
    }

    /** Short crossing fibres, from -1 to 1. */
    private val fibres: FloatArray by lazy { fibreTile(N, 26_000, 7) }

    private fun addNoise(tile: FloatArray, cells: Int, amount: Float, seed: Int) {
        val random = Random(seed)
        val grid = FloatArray(cells * cells) { random.nextFloat() * 2 - 1 }
        for (y in 0 until N) {
            val fy = y * cells / N.toFloat()
            val y0 = fy.toInt()
            val ty = smooth(fy - y0)
            for (x in 0 until N) {
                val fx = x * cells / N.toFloat()
                val x0 = fx.toInt()
                val tx = smooth(fx - x0)
                val a = grid[y0 * cells + x0]
                val b = grid[y0 * cells + (x0 + 1) % cells]
                val c = grid[(y0 + 1) % cells * cells + x0]
                val d = grid[(y0 + 1) % cells * cells + (x0 + 1) % cells]
                tile[y * N + x] += (a + (b - a) * tx + (c + (d - c) * tx - a - (b - a) * tx) * ty) * amount
            }
        }
    }

    private fun fibreTile(size: Int, count: Int, seed: Int): FloatArray {
        val tile = FloatArray(size * size)
        val random = Random(seed)
        repeat(count) {
            var x = random.nextFloat() * size
            var y = random.nextFloat() * size
            var angle = random.nextFloat() * 6.2832f
            val bend = (random.nextFloat() - 0.5f) * 0.16f
            val light = if (random.nextBoolean()) 0.34f else -0.34f
            repeat(10 + random.nextInt(22)) {
                val i = (floor(y).toInt() and (size - 1)) * size + (floor(x).toInt() and (size - 1))
                tile[i] = (tile[i] + light).coerceIn(-1f, 1f)
                x += kotlin.math.cos(angle)
                y += sin(angle)
                angle += bend
            }
        }
        // One light blur, so the threads are soft.
        val out = FloatArray(tile.size)
        for (y in 0 until size) for (x in 0 until size) {
            var sum = tile[y * size + x] * 2
            sum += tile[y * size + ((x + 1) and (size - 1))] + tile[y * size + ((x - 1) and (size - 1))]
            sum += tile[((y + 1) and (size - 1)) * size + x] + tile[((y - 1) and (size - 1)) * size + x]
            out[y * size + x] = sum / 6
        }
        return out
    }

    /** A repeating felt pattern: see-through black and white threads to lay over any colour. */
    fun feltTile(size: Int = 512): Sprite {
        val base = fibreTile(size, size * size / 6, 21)
        val px = IntArray(size * size) {
            val v = base[it]
            val a = (abs(v) * if (v < 0) 26 else 60).toInt().coerceIn(0, 90)
            (a shl 24) or if (v < 0) 0x1A0F08 else 0xFFF8EA
        }
        return Sprite(px, size, size, 0f, 0f, 1f)
    }

    private fun smooth(t: Float) = t * t * (3 - 2 * t)

    private fun sample(tile: FloatArray, x: Float, y: Float): Float {
        val fx = floor(x)
        val fy = floor(y)
        val tx = x - fx
        val ty = y - fy
        val x0 = fx.toInt() and (N - 1)
        val y0 = fy.toInt() and (N - 1)
        val x1 = (x0 + 1) and (N - 1)
        val y1 = (y0 + 1) and (N - 1)
        val a = tile[y0 * N + x0]
        val b = tile[y0 * N + x1]
        val c = tile[y1 * N + x0]
        val d = tile[y1 * N + x1]
        return a + (b - a) * tx + (c + (d - c) * tx - a - (b - a) * tx) * ty
    }

    /** [grain] is the size of threads and thumb marks: 1 for things about 200 units wide, less for a design in screen points. */
    fun bake(scale: Float, pieces: List<Piece>, grain: Float = 1f): Sprite {
        require(pieces.isNotEmpty()) { "nothing to bake" }
        require(scale > 0f) { "scale has to be more than zero" }
        val left = pieces.minOf { it.shape.left } - MARGIN
        val top = pieces.minOf { it.shape.top } - MARGIN
        val w = max(1, ((pieces.maxOf { it.shape.right } + MARGIN - left) * scale).toInt())
        val h = max(1, ((pieces.maxOf { it.shape.bottom } + MARGIN - top) * scale).toInt())
        // Straight colour and alpha as floats, so that many soft layers don't band.
        val canvas = FloatArray(w * h * 4)
        pieces.forEachIndexed { i, piece -> lay(canvas, w, h, left, top, scale, piece, i, grain) }
        val out = IntArray(w * h) {
            val a = canvas[it * 4 + 3]
            if (a <= 0.002f) {
                0
            } else {
                (channel(a) shl 24) or (channel(canvas[it * 4] / a) shl 16) or
                    (channel(canvas[it * 4 + 1] / a) shl 8) or channel(canvas[it * 4 + 2] / a)
            }
        }
        return Sprite(out, w, h, left, top, scale)
    }

    private fun channel(v: Float) = (v * 255f + 0.5f).toInt().coerceIn(0, 255)

    @Suppress("LongParameterList")
    private fun lay(canvas: FloatArray, w: Int, h: Int, left: Float, top: Float, scale: Float, p: Piece, order: Int, grain: Float) {
        val s = p.shape
        val reach = min(MARGIN, 10f + 40f * p.press)
        val x0 = max(0, ((s.left - reach - left) * scale).toInt())
        val y0 = max(0, ((s.top - reach - top) * scale).toInt())
        val x1 = min(w, ((s.right + reach - left) * scale).toInt() + 1)
        val y1 = min(h, ((s.bottom + reach - top) * scale).toInt() + 1)
        val bw = x1 - x0
        val bh = y1 - y0
        if (bw <= 2 || bh <= 2) return
        val unit = 1f / scale
        val shiftX = order * 97f + (p.color shr 6 and 255) * 1.9f
        val shiftY = order * 61f + (p.color and 255) * 2.3f
        val fine = 1f / grain
        val felt = p.stuff == Stuff.FELT
        val glass = p.stuff == Stuff.GLASS
        val dist = FloatArray(bw * bh)
        val high = FloatArray(bw * bh)
        for (y in 0 until bh) {
            val uy = top + (y + y0 + 0.5f) * unit
            for (x in 0 until bw) {
                val ux = left + (x + x0 + 0.5f) * unit
                var d = s.at(ux, uy)
                if (felt && abs(d) < 14f * grain) d += sample(fibres, ux * 0.55f * fine + shiftX, uy * 0.55f * fine + shiftY) * 3.4f * grain
                val i = y * bw + x
                dist[i] = d
                if (d < unit * 2) {
                    val t = (-d / p.puff).coerceIn(0f, 1f)
                    val u = 1f - t
                    var up = p.puff * 0.92f * sqrt(1f - u * u * if (p.flat) u else 1f)
                    up += when (p.stuff) {
                        Stuff.CLAY -> sample(dents, ux * 0.8f * fine + shiftX, uy * 0.8f * fine + shiftY) * p.wear * grain * min(1f, 0.15f + t)
                        Stuff.FELT -> sample(fibres, ux * 0.62f * fine + shiftX, uy * 0.62f * fine + shiftY) * 0.8f * grain
                        Stuff.GLASS -> 0f
                    }
                    high[i] = up
                }
            }
        }
        val r = (p.color shr 16 and 255) / 255f
        val g = (p.color shr 8 and 255) / 255f
        val b = (p.color and 255) / 255f
        // Shade isn't grey: it is the same clay with more colour in it, a little warmer.
        val grey = (r + g + b) / 3
        val dark = floatArrayOf(shade(r, grey, 0.50f), shade(g, grey, 0.37f), shade(b, grey, 0.40f))
        val lit = floatArrayOf(r + (1f - r) * 0.40f, g + (0.98f - g) * 0.36f, b + (0.92f - b) * 0.30f)
        val offX = (7f * p.press * scale).toInt()
        val offY = (15f * p.press * scale).toInt()
        val soft = 34f * p.press + 6f
        for (y in 1 until bh - 1) {
            for (x in 1 until bw - 1) {
                val i = y * bw + x
                val d = dist[i]
                val at = ((y + y0) * w + x + x0) * 4
                val cover = (0.5f - d * scale).coerceIn(0f, 1f)
                if (cover < 1f && p.press > 0f) {
                    val near = dist[max(0, y - offY) * bw + max(0, x - offX)]
                    val cast = 1f - smooth(((near + soft * 0.35f) / (soft * 1.35f)).coerceIn(0f, 1f))
                    val crease = 1f - smooth((d / (9f * min(1f, p.press) + 1f)).coerceIn(0f, 1f))
                    val dim = min(0.52f, cast * 0.36f + crease * 0.22f)
                    if (dim > 0.003f) over(canvas, at, 0.17f, 0.085f, 0.07f, dim)
                }
                if (cover <= 0f) continue
                val gx = (high[i + 1] - high[i - 1]) * scale * 0.5f
                val gy = (high[i + bw] - high[i - bw]) * scale * 0.5f
                val inv = 1f / sqrt(gx * gx + gy * gy + 1f)
                val nx = -gx * inv
                val ny = -gy * inv
                val lamp = nx * -0.43f + ny * -0.62f + inv * 0.66f
                if (glass) {
                    val up = (0.30f + 0.55f * max(0f, ny * 0.8f + nx * 0.3f)).coerceIn(0f, 1f)
                    val shine = max(0f, nx * -0.42f + ny * -0.50f + inv * 0.757f).pow(70f)
                    val second = max(0f, nx * 0.40f + ny * 0.48f + inv * 0.78f).pow(26f) * 0.22f
                    over(
                        canvas, at,
                        r * (0.75f + up) + shine * 0.96f + second,
                        g * (0.75f + up) + shine * 0.96f + second * 0.85f,
                        b * (0.75f + up) + shine * 0.93f + second * 0.75f,
                        cover,
                    )
                    continue
                }
                val light = ((lamp + 0.34f) / 1.34f).coerceIn(0f, 1f)
                val rim = max(0f, ny - 0.35f) * (1f - inv) * 0.17f // light that comes back from the table
                val glow = max(0f, nx * -0.27f + ny * -0.38f + inv * 0.885f).pow(18f) * if (felt) 0f else 0.15f
                val k = if (light < 0.70f) light / 0.70f else 1f
                val q = if (light > 0.70f) (light - 0.70f) / 0.30f else 0f
                val even = k * k * (3 - 2 * k) * 0.55f + k * 0.45f
                val mottle = if (felt) {
                    1f + sample(fibres, (left + (x + x0) * unit) * 0.62f * fine + shiftX, (top + (y + y0) * unit) * 0.62f * fine + shiftY) * 0.17f
                } else {
                    1f
                }
                over(
                    canvas, at,
                    tone(dark[0], r, lit[0], even, q, rim, glow) * mottle,
                    tone(dark[1], g, lit[1], even, q, rim, glow) * mottle,
                    tone(dark[2], b, lit[2], even, q, rim, glow * 0.9f) * mottle,
                    cover,
                )
            }
        }
    }

    private fun shade(v: Float, grey: Float, keep: Float) = max(0f, (v + (v - grey) * 0.35f) * keep + 0.015f)

    private fun tone(dark: Float, base: Float, lit: Float, k: Float, q: Float, rim: Float, glow: Float): Float {
        val body = if (q > 0f) base + (lit - base) * q else dark + (base - dark) * k
        return body + rim * base + glow
    }

    /** Premultiplied, over what is already there. */
    private fun over(c: FloatArray, at: Int, r: Float, g: Float, b: Float, a: Float) {
        val keep = 1f - a
        c[at] = min(1f, r) * a + c[at] * keep
        c[at + 1] = min(1f, g) * a + c[at + 1] * keep
        c[at + 2] = min(1f, b) * a + c[at + 2] * keep
        c[at + 3] = a + c[at + 3] * keep
    }

    /** Points of thread just inside the edge, for a sewn look. Each is a pair of ends. */
    fun stitches(shape: Sdf, inset: Float = 24f, dash: Float = 26f, gap: Float = 20f, thick: Float = 4.5f): List<Sdf> {
        // Walk in from the left until the line is reached, then follow it round.
        var x = shape.left
        var y = (shape.top + shape.bottom) / 2
        while (shape.at(x, y) > -inset) {
            x += 2f
            if (x > shape.right) return emptyList()
        }
        val startX = x
        val startY = y
        val parts = ArrayList<Sdf>()
        var run = 0f
        var fromX = x
        var fromY = y
        var drawing = true
        val step = 4f
        for (i in 0 until 4000) {
            var gx = shape.at(x + 1, y) - shape.at(x - 1, y)
            var gy = shape.at(x, y + 1) - shape.at(x, y - 1)
            val len = max(sqrt(gx * gx + gy * gy), 1e-4f)
            gx /= len
            gy /= len
            x += -gy * step
            y += gx * step
            val off = shape.at(x, y) + inset
            x -= gx * off * 0.6f
            y -= gy * off * 0.6f
            run += step
            if (drawing && run >= dash) {
                parts += roll(fromX, fromY, x, y, thick)
                drawing = false
                run = 0f
            } else if (!drawing && run >= gap) {
                fromX = x
                fromY = y
                drawing = true
                run = 0f
            }
            if (i > 20 && abs(x - startX) < 5f && abs(y - startY) < 5f) break
        }
        return parts
    }
}
