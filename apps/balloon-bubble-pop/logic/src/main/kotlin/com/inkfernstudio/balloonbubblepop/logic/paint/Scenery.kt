package com.inkfernstudio.balloonbubblepop.logic.paint

import com.inkfernstudio.balloonbubblepop.logic.Page
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** The colours of one time of day. */
internal class Hour(top: Int, middle: Int, low: Int, far: Int, mid: Int, near: Int, meadow: Int, val lamp: Float, val stars: Float) {
    val top = Ink(top)
    val middle = Ink(middle)
    val low = Ink(low)
    val far = Ink(far)
    val mid = Ink(mid)
    val near = Ink(near)
    val meadow = Ink(meadow)
}

/** The land under the sky: the same hills, trees, house and puddles at every hour, so one hour can fade into the next. */
object Scenery {
    internal val hours = listOf(
        Hour(0xB9B4E3, 0xF6C6CE, 0xFFE6C4, 0xC9B4D2, 0xA9C4B2, 0x82B78F, 0xA0CD88, 0.5f, 0.1f), // dawn
        Hour(0x79BEEA, 0xB9E1F3, 0xFDF1D8, 0xA9CBD9, 0x9CCBA6, 0x76B878, 0x9CCB6A, 0f, 0f), // morning
        Hour(0x55A9E6, 0x9AD4F2, 0xE4F6F4, 0x93C3DC, 0x84C49A, 0x5CAE6B, 0x86C45A, 0f, 0f), // noon
        Hour(0x7DB6DC, 0xF3DCAE, 0xFFCE8A, 0xC6B79C, 0xB9BF7C, 0x8FAE55, 0xC0BE55, 0f, 0f), // late afternoon
        Hour(0x6F6CB4, 0xEE8F8E, 0xFFC078, 0xA8799F, 0x8F7488, 0x6E7D6C, 0x929457, 0.85f, 0.15f), // sunset
        Hour(0x37407F, 0x7C6BAA, 0xD693A6, 0x625C92, 0x4E5681, 0x3D4F6C, 0x47606A, 1f, 0.55f), // dusk
        Hour(0x141C46, 0x273768, 0x46598C, 0x2C3B69, 0x233459, 0x1C2D4C, 0x22384F, 1f, 1f), // night
    )

    /** How dark an hour is, 0 to 1, for things that are drawn on top. */
    fun starlight(light: Float): Float {
        val i = light.toInt().coerceIn(0, 6)
        return mix(hours[i].stars, hours[(i + 1) % 7].stars, clamp(light - i))
    }

    const val HORIZON = 0.80f

    /** [horizon] is where the meadow starts, as a share of the height. */
    fun paint(width: Int, height: Int, hour: Int, horizon: Float = HORIZON): Picture {
        val c = hours[hour]
        // All the drawing below is in units of the shorter side, so a wide screen gets more land, not wider hills.
        val unit = min(width.toFloat(), height * 0.9f)
        val across = width / unit
        val tall = height / unit
        val ground = tall * horizon
        val warm = Ink(0xFFD98A)
        val white = Ink(1f, 1f, 1f)
        val houseX = across * 0.5f + min(across * 0.5f - 0.2f, 0.30f)
        val houseY = ground + 0.018f
        val trees = trees(across, ground)
        fun sky(x: Float, y: Float): Ink {
            val warp = Noise.cloud(x * 1.3f, y * 1.3f, 5, 4)
            val v = clamp(y / ground + warp * 0.20f)
            var s = if (v < 0.52f) c.top.to(c.middle, step(0f, 0.52f, v)) else c.middle.to(c.low, step(0.52f, 1f, v))
            // Where one wet wash ran into another, the colour gathers in a soft line.
            val run = Noise.cloud(x * 0.9f + 7 + warp * 0.8f, y * 1.5f, 23, 4)
            val back = exp(-(run * run) / 0.014f)
            s = s.to(c.top, 0.07f * back * (1 - c.stars * 0.5f))
            s = s.to(white, (0.16f - 0.10f * c.stars) * step(0.05f, 0.5f, run))
            return s.to(c.top.times(0.93f), 0.16f * step(0.05f, 0.5f, -run))
        }
        /** A hill: a soft wet edge above, more colour along it, thinner below. */
        fun hill(base: Ink, colour: Ink, x: Float, y: Float, edge: Float, seed: Int): Ink {
            val e = edge + Noise.cloud(x * 9f, y * 9f, seed, 3) * 0.008f
            val d = y - e
            val cover = step(-0.002f, 0.004f, d)
            if (cover <= 0f) return base
            val patch = Noise.cloud(x * 3f, y * 5f, seed + 3, 4)
            val rim = exp(-d / 0.012f)
            val ink = colour.to(white, 0.10f + 0.10f * patch - 0.02f).to(colour.times(0.84f), rim * 0.55f + 0.18f * max(0f, -patch)).to(c.low, 0.22f * step(0.02f, 0.16f, d) * (1 - c.stars * .6f))
            return base.to(ink, cover * 0.96f)
        }
        return paint(width, height) { px, py ->
            val x = px / unit
            val y = py / unit
            var k = sky(x, y)
            if (y > ground - 0.42f) {
                val far = ground - 0.135f - 0.050f * sin(x * 3.1f + 0.6f) - 0.030f * sin(x * 7.3f + 2f)
                k = hill(k, c.far, x, y, far, 41)
                val mid = ground - 0.052f - 0.036f * sin(x * 4.1f + 3.7f) - 0.014f * sin(x * 9.7f)
                k = hill(k, c.mid, x, y, mid, 43)
                for (t in trees) {
                    if (t.near) continue
                    k = t.on(k, x, y, c)
                }
                k = house(k, x, y, houseX, houseY, c, warm)
                val near = ground + 0.022f + 0.020f * sin(x * 3.3f + 5.2f) - 0.008f * sin(x * 11f)
                k = hill(k, c.near, x, y, near, 47)
                for (t in trees) if (t.near) k = t.on(k, x, y, c)
                val lawn = ground + 0.085f + 0.014f * sin(x * 2.7f + 1f)
                k = hill(k, c.meadow, x, y, lawn, 53)
                // Grass: short strokes, in rows that get longer towards the viewer.
                val depth = y - lawn
                if (depth > 0.01f) {
                    k = tuft(k, x, y, depth, c)
                    k = flowers(k, x, y, depth, c)
                }
                // Puddles: the sky lies in the grass.
                for (i in PUDDLES.indices step 4) {
                    val cx = across * PUDDLES[i]
                    val cy = ground + PUDDLES[i + 1] * (tall - ground)
                    val rx = PUDDLES[i + 2] * min(1f, across)
                    val ry = PUDDLES[i + 3]
                    val dx = (x - cx) / rx
                    val dy = (y - cy) / ry
                    if (abs(dx) > 1.3f || abs(dy) > 1.3f) continue
                    val d = sqrt(dx * dx + dy * dy) - 1f + Noise.cloud(x * 5f, y * 9f, 61 + i, 3) * 0.34f
                    val cover = step(0.05f, -0.02f, d)
                    if (cover <= 0f) continue
                    val mirror = sky(x, ground * (0.62f - dy * 0.30f)).to(c.top, 0.12f)
                    val glint = step(0.72f, 0.9f, Noise.soft(x * 7f, y * 70f, 67)) * 0.35f
                    val wet = mirror.to(c.meadow.times(0.62f), 0.55f * exp(-d * d / 0.010f)).to(white, glint * step(0f, -0.4f, d) * (1 - .6f * c.stars))
                    k = k.to(wet, cover * 0.97f)
                }
            }
            pack(1f, k.r, k.g, k.b)
        }
    }

    /** The four pages of the sticker book. */
    fun page(width: Int, height: Int, page: Page): Picture = when (page) {
        Page.GARDEN -> paint(width, height, 1, 0.42f)
        Page.WATER -> sea(width, height)
        Page.SKY -> paint(width, height, 2, 0.93f)
        Page.NIGHT -> paint(width, height, 6, 0.74f).also { starry(it) }
    }

    /** Stars that belong to the picture, because the night page has no sky moving behind it. */
    private fun starry(night: Picture) {
        val unit = min(night.width, night.height).toFloat()
        for (i in 0 until 46) {
            val cx = (i * 0.6180340f) % 1f * night.width
            val cy = (i * 0.7548777f) % 1f * night.height * 0.56f
            val r = unit * (0.0022f + 0.0009f * (i * 7 % 5))
            val reach = (r * 4).toInt() + 1
            for (y in max(0, cy.toInt() - reach)..min(night.height - 1, cy.toInt() + reach)) for (x in max(0, cx.toInt() - reach)..min(night.width - 1, cx.toInt() + reach)) {
                val d = sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy)) / r
                val shine = max(step(1.3f, 0.7f, d), 0.16f * step(4f, 0.5f, d))
                val at = y * night.width + x
                val k = Ink(night.argb[at] and 0xFFFFFF).to(Ink(0xFFFBEE), shine)
                night.argb[at] = pack(1f, k.r, k.g, k.b)
            }
        }
    }

    /** Below the waves: light from above, sand and weeds at the bottom. */
    private fun sea(width: Int, height: Int): Picture {
        val unit = min(width, height).toFloat()
        val across = width / unit
        val tall = height / unit
        val white = Ink(1f, 1f, 1f)
        val weeds = List(9) { i ->
            val x = across * (i + 0.5f + 0.3f * sin(i * 4.1f)) / 9
            val top = tall - 0.13f - 0.11f * abs(sin(i * 2.3f + 1))
            Trace(smooth(FloatArray(12) { k -> if (k % 2 == 0) x + 0.018f * sin(k * 0.9f + i) else mix(tall - 0.02f, top, k / 11f) }, false, 5), 0.0085f) to Ink(if (i % 3 == 0) 0xE27C8C else if (i % 3 == 1) 0x3E9F86 else 0x6DBB7A)
        }
        return paint(width, height) { px, py ->
            val x = px / unit
            val y = py / unit
            val wave = tall * 0.17f + 0.012f * sin(x * 13f) + 0.006f * sin(x * 29f + 1)
            val n = Noise.cloud(x * 2.2f, y * 2.2f, 503, 4)
            var k = Ink(0x9AD4F2).to(Ink(0xFFF3DA), step(0f, tall * 0.17f, y + n * 0.05f))
            val d = y - wave
            if (d > -0.004f) {
                val deep = clamp(d / (tall * 0.83f) + n * 0.12f)
                var w = Ink(0x7FD4DC).to(Ink(0x3FA9CF), step(0f, 0.55f, deep)).to(Ink(0x2F7FB8), step(0.5f, 1f, deep))
                val ray = step(0.15f, 0.7f, Noise.soft((x + d * 0.5f) * 7f, 0.5f, 509)) * (1 - deep)
                w = w.to(white, 0.24f * ray * step(0f, 0.1f, d)).to(white, 0.5f * exp(-(d * d) / 0.00006f)).to(white, 0.09f * step(0.1f, 0.5f, n))
                val sand = y - (tall - 0.085f - 0.02f * sin(x * 5f + 1))
                for ((form, ink) in weeds) {
                    if (x < form.left - .02f || x > form.right + .02f || y < form.top - .02f) continue
                    val e = form.at(x, y)
                    w = w.to(ink.to(Ink(0x3FA9CF), 0.22f).to(white, 0.12f + n * 0.2f), step(0.002f, -0.002f, e))
                }
                if (sand > -0.003f) w = w.to(Ink(0xF3DDAE).to(Ink(0xD9B87E), 0.5f * exp(-max(0f, sand) / 0.01f) + 0.3f * step(0.3f, 0.8f, Noise.soft(x * 60f, y * 60f, 521))), step(-0.003f, 0.003f, sand))
                k = k.to(w, step(-0.003f, 0.002f, d))
            }
            pack(1f, k.r, k.g, k.b)
        }
    }

    // Centre across, depth into the meadow, half width, half height.
    private val PUDDLES = floatArrayOf(0.30f, 0.70f, 0.235f, 0.040f, 0.84f, 0.90f, 0.15f, 0.024f)

    private fun house(k: Ink, x: Float, y: Float, hx: Float, hy: Float, c: Hour, warm: Ink): Ink {
        if (abs(x - hx) > 0.12f || y < hy - 0.17f || y > hy + 0.02f) return k
        val u = x - hx
        val v = y - hy
        val soft = 0.003f
        val rough = Noise.cloud(x * 30f, y * 30f, 71, 2) * 0.003f
        val shade = 1f - 0.72f * c.stars
        fun box(cx: Float, cy: Float, w: Float, h: Float) = step(soft, -soft, max(abs(u - cx) - w, abs(v - cy) - h) + rough)
        var out = k
        out = out.to(Ink(0xB98A78).times(shade), box(0.036f, -0.108f, 0.0085f, 0.022f))
        out = out.to(Ink(0xFFF3E0).times(mix(1f, 0.46f, c.stars)).to(c.low, 0.12f), box(0f, -0.030f, 0.052f, 0.038f))
        val roof = max(-(v + 0.122f) + abs(u) * 0.86f, v + 0.062f)
        out = out.to(Ink(0xD9705E).times(shade).to(c.middle, 0.14f), step(soft, -soft, roof + rough))
        val glow = c.lamp
        val pane = Ink(0x8FB2C4).times(shade).to(warm, glow)
        out = out.to(pane, box(-0.024f, -0.036f, 0.012f, 0.012f))
        out = out.to(Ink(0x9B6A58).times(shade), box(0.018f, -0.022f, 0.0115f, 0.024f))
        val halo = exp(-((u + 0.024f) * (u + 0.024f) + (v + 0.036f) * (v + 0.036f)) / 0.0011f)
        return out.to(warm, halo * 0.42f * glow)
    }

    private class Tree(val x: Float, val y: Float, val size: Float, val seed: Int, val near: Boolean, val round: Boolean) {
        fun on(k: Ink, px: Float, py: Float, c: Hour): Ink {
            val u = (px - x) / size
            val v = (py - y) / size
            if (abs(u) > 1.2f || v < -2.9f || v > 0.1f) return k
            val base = if (near) c.near else c.mid
            val edge = Noise.cloud(px * 34f, py * 34f, seed, 3)
            val trunk = step(0.05f, -0.02f, max(abs(u) - 0.09f, max(v, -v - 1.3f)))
            var out = k.to(Ink(0x7A5A4C).to(base, 0.45f + 0.4f * c.stars).times(1f - .35f * c.stars), trunk * 0.9f)
            val crown = if (round) sqrt(u * u + (v + 1.55f) * (v + 1.55f) * 0.62f) - 0.80f else max(abs(u) * 1.75f + (-v - 2.7f) * 0.62f, -(-v - 0.42f) * 1.2f)
            val d = crown + edge * 0.24f
            val cover = step(0.07f, -0.03f, d)
            val light = clamp(0.5f - u * 0.4f + (-v - 1.5f) * 0.3f + edge * 0.7f)
            val leaf = base.times(0.80f).to(base.to(c.low, 0.42f), light).to(base.times(0.62f), 0.5f * exp(-d * d / 0.012f))
            out = out.to(leaf, cover * 0.95f)
            return out
        }
    }

    private fun trees(across: Float, ground: Float): List<Tree> {
        val list = ArrayList<Tree>()
        val spots = floatArrayOf(0.06f, 0.050f, 0.16f, 0.036f, 0.30f, 0.030f, 0.47f, 0.034f, 0.60f, 0.028f, 0.93f, 0.046f)
        for (i in spots.indices step 2) {
            val x = spots[i] * across
            list += Tree(x, ground - 0.006f - 0.036f * sin(x * 4.1f + 3.7f), spots[i + 1], 100 + i, false, i % 4 != 0)
        }
        list += Tree(across * 0.045f, ground + 0.075f, 0.082f, 131, true, true)
        list += Tree(across * 0.965f, ground + 0.070f, 0.070f, 137, true, false)
        return list
    }

    /** Here and there three blades of grass that grow from one spot. */
    private fun tuft(k: Ink, x: Float, y: Float, depth: Float, c: Hour): Ink {
        val cell = 0.058f
        val ix = kotlin.math.floor(x / cell)
        val iy = kotlin.math.floor(y / cell)
        if (Noise.soft(ix * 4.3f + 0.5f, iy * 3.1f + 0.5f, 59) < -0.12f) return k
        val size = 0.013f + min(0.4f, depth) * 0.030f
        val u = (x - (ix + 0.5f + 0.26f * Noise.soft(ix * 1.9f, iy * 2.9f, 61)) * cell) / size
        val v = ((iy + 0.72f) * cell - y) / size
        if (v < 0f || v > 1f) return k
        var on = 0f
        for (b in -1..1) {
            val tall = if (b == 0) 1f else 0.74f
            if (v < tall) on = max(on, step(0.17f, 0.06f, abs(u - b * (0.12f + 0.55f * v * v)) / (1.05f - v / tall)))
        }
        return k.to(c.near, on * 0.5f * step(0.01f, 0.05f, depth))
    }

    private fun flowers(k: Ink, x: Float, y: Float, depth: Float, c: Hour): Ink {
        // One flower at most in each square of the meadow.
        val cell = 0.052f
        val ix = kotlin.math.floor(x / cell)
        val iy = kotlin.math.floor(y / cell)
        val pick = Noise.soft(ix * 3.7f + 0.5f, iy * 5.1f + 0.5f, 83)
        if (pick < 0.02f) return k
        val cx = (ix + 0.5f + 0.3f * Noise.soft(ix * 2.3f, iy * 1.9f, 89)) * cell
        val cy = (iy + 0.5f + 0.3f * Noise.soft(ix * 1.1f, iy * 2.7f, 97)) * cell
        val r = 0.0052f + depth * 0.018f
        val dx = x - cx
        val dy = (y - cy) * 1.25f
        val a = kotlin.math.atan2(dy, dx)
        val d = sqrt(dx * dx + dy * dy) - r * (0.86f + 0.24f * kotlin.math.cos(a * 5))
        val petal = PETALS[((pick * 97).toInt()).mod(PETALS.size)]
        val lit = petal.to(c.meadow, 0.12f + 0.55f * c.stars)
        val out = k.to(lit, step(0.0016f, -0.0012f, d) * 0.95f)
        return out.to(Ink(0xF6C445).times(1f - 0.5f * c.stars), step(0.0012f, -0.0012f, sqrt(dx * dx + dy * dy) - r * 0.32f))
    }

    private val PETALS = listOf(Ink(0xFFFFFF), Ink(0xF7A6B8), Ink(0xFFF3C4), Ink(0xC9B4F2), Ink(0xFF8E72))
}

/** Lantern paper is always a warm colour, because of the light in it. */
private val EMBERS = intArrayOf(0xFF7A6B, 0xFFA930, 0xF9C74A, 0xFF8F4A, 0xF77F9E, 0xE88BD0, 0xFF6F4E)

/** Loose pieces of the sky. White with alpha unless they say otherwise, so that the app can tint them. */
object Aloft {
    /** A cloud left white by the brush, wider than it's high. */
    fun cloud(width: Int, height: Int, seed: Int): Picture = paint(width, height) { px, py ->
        val x = (px + .5f) / width * 2 - 1
        val y = (py + .5f) / height * 2 - 1
        var d = 9f
        for (i in 0 until 5) {
            val cx = -0.56f + i * 0.28f
            val r = 0.40f + 0.20f * sin(seed * 1.7f + i * 2.1f) * 0.5f + if (i == 2) 0.16f else 0f
            val cy = 0.22f - 0.10f * sin(seed + i * 1.3f)
            val ex = (x - cx) * 1.55f
            val ey = y - cy
            d = min(d, sqrt(ex * ex + ey * ey) - r)
        }
        d = max(d, (y - 0.44f) * 0.8f)
        val n = Noise.cloud(x * 3.2f, y * 2.2f, seed * 13 + 5, 5)
        val e = d + n * 0.34f
        val body = step(0.10f, -0.24f, e)
        val dry = exp(-(e * e) / 0.0016f) * 0.22f
        val thin = 0.66f + 0.34f * step(0.6f, -0.5f, y + n * 0.5f)
        val fade = step(1f, 0.82f, abs(x)) * step(1f, 0.8f, abs(y))
        pack(clamp(body * thin * 0.86f + dry) * fade, 1f, 1f, 1f)
    }

    /** The mark a pop leaves: colour that ran into wet paper and dried with a dark edge. */
    fun bloom(size: Int, seed: Int): Picture = paint(size, size) { px, py ->
        val x = (px + .5f) / size * 2 - 1
        val y = (py + .5f) / size * 2 - 1
        val r = sqrt(x * x + y * y)
        val ux = x / max(r, 0.001f)
        val uy = y / max(r, 0.001f)
        val lobes = Noise.cloud(ux * 1.5f + seed * 9f, uy * 1.5f, 201 + seed, 3) * 0.30f
        val feather = Noise.cloud(ux * 7f, uy * 7f + seed, 211 + seed, 3) * 0.045f
        val d = r - 0.62f - lobes - feather
        val inside = step(0.02f, -0.02f, d)
        val pool = Noise.cloud(x * 2.4f + seed, y * 2.4f, 223, 4)
        val second = r - 0.36f - Noise.cloud(ux * 1.1f, uy * 1.1f + seed * 3, 227, 2) * 0.22f
        val v = 0.34f + 0.20f * pool + 0.44f * exp(d / 0.045f) + 0.10f * exp(-(second * second) / 0.0030f)
        // A few loose drops outside.
        var drop = 0f
        for (i in 0 until 7) {
            val b = seed * 2.3f + i * 0.9f + 0.3f * sin(i * 5f + seed)
            val q = 0.80f + 0.12f * sin(i * 3.1f + seed)
            val s = 0.022f + 0.022f * abs(sin(i * 7.7f + seed * 1.3f))
            val dx = x - q * kotlin.math.cos(b)
            val dy = y - q * sin(b)
            drop = max(drop, step(s, s * 0.6f, sqrt(dx * dx + dy * dy)) * 0.6f)
        }
        pack(max(inside * clamp(v), drop), 1f, 1f, 1f)
    }

    /** The sun in its own colours, with a wide warm wash around it. */
    fun sun(size: Int): Picture = paint(size, size) { px, py ->
        val x = (px + .5f) / size * 2 - 1
        val y = (py + .5f) / size * 2 - 1
        val r = sqrt(x * x + y * y)
        val n = Noise.cloud(x * 4f, y * 4f, 301, 4)
        val disc = step(0.40f, 0.375f, r + n * 0.022f)
        val halo = step(1f, 0.30f, r + n * 0.10f)
        val c = Ink(0xFFD25C).to(Ink(0xFFF4C2), step(0.36f, 0f, r) * 0.7f + n * 0.2f).to(Ink(0xF6A53C), 0.55f * exp(-((r - 0.375f) * (r - 0.375f)) / 0.0011f))
        val glow = Ink(0xFFE9A8)
        val k = glow.to(c, disc)
        pack(max(disc * 0.97f, halo * halo * 0.62f), k.r, k.g, k.b)
    }

    /** A full moon that sleeps. The face is only painted when it's asked for. */
    fun moon(size: Int, face: Boolean): Picture {
        val lids = listOf(
            Trace(smooth(floatArrayOf(-0.215f, -0.03f, -0.145f, 0.025f, -0.075f, -0.03f), false), 0.011f),
            Trace(smooth(floatArrayOf(0.075f, -0.03f, 0.145f, 0.025f, 0.215f, -0.03f), false), 0.011f),
            Trace(smooth(floatArrayOf(-0.055f, 0.115f, 0f, 0.15f, 0.055f, 0.115f), false), 0.011f),
        )
        return paint(size, size) { px, py ->
            val x = (px + .5f) / size * 2 - 1
            val y = (py + .5f) / size * 2 - 1
            val r = sqrt(x * x + y * y)
            val n = Noise.cloud(x * 4f, y * 4f, 311, 4)
            val disc = step(0.462f, 0.44f, r + n * 0.018f)
            val halo = step(1f, 0.34f, r + n * 0.08f)
            val seas = step(0.08f, 0.36f, Noise.cloud(x * 3.1f + 3, y * 3.1f, 317, 4))
            var c = Ink(0xFFF6DA).to(Ink(0xE4D3B4), seas * if (face) 0.28f else 0.6f).to(Ink(0xD9C59C), 0.6f * exp(-((r - 0.445f) * (r - 0.445f)) / 0.0011f))
            if (face) {
                for (l in lids) c = c.to(Ink(0x6B5A72), step(0.006f, -0.004f, l.at(x, y)))
                for (s in floatArrayOf(-1f, 1f)) {
                    val dx = x - s * 0.225f
                    val dy = y - 0.075f
                    c = c.to(Ink(0xF3A79C), 0.55f * step(0.075f, 0.01f, sqrt(dx * dx + dy * dy)))
                }
            }
            val k = Ink(0xCFDCFF).to(c, disc)
            pack(max(disc * 0.98f, halo * halo * 0.40f), k.r, k.g, k.b)
        }
    }

    /** A paper lantern with a light inside. */
    fun lantern(size: Int, hue: Int): Picture {
        val tint = Ink(EMBERS[hue])
        val body = Trace(smooth(floatArrayOf(-0.42f, -0.68f, 0f, -0.76f, 0.42f, -0.68f, 0.62f, -0.2f, 0.50f, 0.34f, 0.34f, 0.60f, -0.34f, 0.60f, -0.50f, 0.34f, -0.62f, -0.2f), true))
        return paint(size, size) { px, py ->
            val x = (px + .5f) / size * 2 - 1
            val y = (py + .5f) / size * 2 - 1
            val d = body.at(x, y)
            val halo = step(1f, 0.2f, sqrt(x * x + y * y)) * 0.42f
            val cover = step(0.012f, -0.012f, d + Noise.cloud(x * 9f, y * 9f, 401, 2) * 0.012f)
            val flame = exp(-(x * x * 5f + (y - 0.36f) * (y - 0.36f) * 2.6f))
            val rib = exp(-(abs(sin(x * 1.55f / (1f - 0.18f * y * y) * 3.1416f)).let { it * it }) / 0.012f)
            var c = tint.to(Ink(0xFFF0B8), flame * 0.92f)
            c = c.to(tint.times(0.70f), 0.26f * rib + 0.42f * exp(d / 0.05f))
            c = c.to(Ink(0x7A3B22), step(0.52f, 0.56f, y) * 0.6f)
            val k = Ink(0xFFC56B).to(c, cover)
            pack(max(cover * 0.96f, halo * halo * 2.2f * 0.55f), k.r, k.g, k.b)
        }
    }
}
