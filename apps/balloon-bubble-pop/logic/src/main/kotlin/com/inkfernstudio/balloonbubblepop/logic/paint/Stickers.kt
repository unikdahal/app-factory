package com.inkfernstudio.balloonbubblepop.logic.paint

import com.inkfernstudio.balloonbubblepop.logic.Sticker
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The forty stickers, painted in layers on a sheet of 100 by 100 and cut out with a white edge. */
object Stickers {
    private class Dab(val form: Form, val ink: Ink, val flat: Boolean, val see: Float = 1f)

    private class Sheet {
        val dabs = ArrayList<Dab>()

        /** A round. */
        fun o(ink: Int, cx: Float, cy: Float, rx: Float, ry: Float = rx, turn: Float = 0f) { dabs += Dab(Oval(cx, cy, rx, ry, turn), Ink(ink), false) }

        /** A soft form through points. */
        fun b(ink: Int, vararg p: Int) { dabs += Dab(Trace(smooth(FloatArray(p.size) { p[it].toFloat() }, true, 5)), Ink(ink), false) }

        /** A form with corners. */
        fun p(ink: Int, vararg p: Int) { dabs += Dab(Trace(FloatArray(p.size) { p[it].toFloat() }), Ink(ink), false) }

        /** A brush line. */
        fun l(ink: Int, wide: Float, vararg p: Int) { dabs += Dab(Trace(smooth(FloatArray(p.size) { p[it].toFloat() }, false, 5), wide / 2), Ink(ink), wide < 3.4f) }

        fun dot(ink: Int, x: Float, y: Float, r: Float, ry: Float = r, see: Float = 1f) { dabs += Dab(Oval(x, y, r, ry), Ink(ink), true, see) }

        fun eye(x: Float, y: Float, r: Float = 3.1f) {
            dot(DARK, x, y, r, r * 1.12f)
            dot(0xFFFFFF, x - r * 0.3f, y - r * 0.4f, r * 0.36f)
        }

        fun eyes(x: Float, y: Float, apart: Float, r: Float = 3.1f) { eye(x - apart, y, r); eye(x + apart, y, r) }
        fun cheeks(x: Float, y: Float, apart: Float, r: Float = 3.6f) { dot(0xF58A8A, x - apart, y, r, r * 0.72f, 0.5f); dot(0xF58A8A, x + apart, y, r, r * 0.72f, 0.5f) }
        fun smile(x: Int, y: Int, half: Int = 4) = l(DARK, 1.7f, x - half, y, x, y + half * 2 / 3, x + half, y)
    }

    private const val DARK = 0x3E3346

    fun paint(size: Int, sticker: Sticker): Picture {
        val dabs = Sheet().apply { draw(sticker) }.dabs
        val soft = 60f / size
        val seed = sticker.ordinal * 7
        return paint(size, size) { px, py ->
            // The sheet has a margin of 7 on each side, for the white edge and its shadow.
            val x = (px + .5f) / size * 114f - 7f
            val y = (py + .5f) / size * 114f - 7f
            var near = 99f
            var k = Ink(1f, 1f, 1f)
            var pooled = 9f
            val wobble = Noise.cloud(x * 0.16f, y * 0.16f, seed, 3)
            for (d in dabs) {
                val f = d.form
                if (x < f.left - 11 || x > f.right + 11 || y < f.top - 11 || y > f.bottom + 11) continue
                val at = f.at(x, y)
                near = min(near, at)
                if (at > 2f) continue
                if (d.flat) {
                    k = k.to(d.ink, step(soft, -soft, at) * d.see)
                    continue
                }
                val e = at + wobble * 0.9f
                val cover = step(soft, -soft, e)
                if (cover <= 0f) continue
                if (pooled > 8f) pooled = Noise.cloud(x * 0.055f, y * 0.055f, seed + 3, 4)
                val rim = exp(min(0f, e) / 1.5f)
                val light = clamp(0.5f - (x - (f.left + f.right) / 2) / (f.right - f.left + 1f) * 0.5f - (y - (f.top + f.bottom) / 2) / (f.bottom - f.top + 1f) * 0.8f)
                val shade = Ink(d.ink.r * d.ink.r * 0.9f, d.ink.g * d.ink.g * 0.88f, d.ink.b * d.ink.b * 0.94f)
                var c = d.ink.to(Ink(1f, 1f, 1f), 0.24f * light + 0.20f * max(0f, pooled))
                c = c.to(shade, 0.38f * rim + 0.26f * max(0f, -pooled) + 0.14f * (1 - light))
                k = k.to(c, cover * 0.97f)
            }
            val cut = step(4.2f, 4.2f - 2 * soft, near)
            val shadow = 0.26f * step(7.4f, 3.2f, near)
            val a = max(cut, shadow)
            if (a <= 0f) 0 else Ink(0.22f, 0.20f, 0.36f).to(k, cut).let { pack(a, it.r, it.g, it.b) }
        }
    }

    private fun Sheet.draw(sticker: Sticker) {
        when (sticker) {
            Sticker.APPLE -> {
                l(0x8A5A3C, 4.4f, 50, 32, 51, 20, 56, 11)
                b(0x7CC05A, 56, 20, 66, 9, 82, 9, 76, 21, 64, 25)
                b(0xE64A4A, 50, 31, 66, 24, 84, 34, 86, 56, 76, 80, 60, 91, 50, 87, 40, 91, 24, 80, 14, 56, 16, 34, 34, 24)
                dot(0xFFFFFF, 30f, 43f, 5f, 8f, 0.55f)
                eyes(50f, 58f, 11f); cheeks(50f, 66f, 19f); smile(50, 65)
            }
            Sticker.BUTTERFLY -> {
                b(0xF7A03C, 50, 50, 40, 22, 18, 14, 8, 30, 16, 50, 34, 56)
                b(0xF7A03C, 50, 50, 60, 22, 82, 14, 92, 30, 84, 50, 66, 56)
                b(0xF26D8D, 49, 54, 32, 56, 18, 66, 22, 82, 36, 86, 47, 72)
                b(0xF26D8D, 51, 54, 68, 56, 82, 66, 78, 82, 64, 86, 53, 72)
                o(0xFFE08A, 24f, 32f, 7f); o(0xFFE08A, 76f, 32f, 7f); o(0xFFD1DA, 33f, 71f, 5f); o(0xFFD1DA, 67f, 71f, 5f)
                l(DARK, 1.8f, 48, 30, 43, 18, 36, 14); l(DARK, 1.8f, 52, 30, 57, 18, 64, 14)
                o(0x6B5480, 50f, 58f, 4.6f, 21f); o(0x7D6596, 50f, 35f, 8f)
                eyes(50f, 34f, 3.4f, 1.7f)
            }
            Sticker.LADYBIRD -> {
                for (s in intArrayOf(-1, 1)) { l(DARK, 2f, 50 + s * 6, 24, 50 + s * 10, 13, 50 + s * 17, 11); for (y in intArrayOf(46, 60, 74)) l(DARK, 3f, 50 + s * 30, y, 50 + s * 41, y + 3) }
                o(0x4A3E55, 50f, 30f, 20f, 15f)
                o(0xE8443E, 50f, 58f, 34f, 33f)
                l(0x4A3E55, 2.6f, 50, 27, 50, 60, 50, 90)
                for (s in intArrayOf(-1, 1)) { o(0x4A3E55, 50f + s * 16, 46f, 6f); o(0x4A3E55, 50f + s * 20, 65f, 5.4f); o(0x4A3E55, 50f + s * 9, 77f, 4.4f) }
                dot(0xFFFFFF, 43f, 25f, 4.6f); dot(0xFFFFFF, 57f, 25f, 4.6f); eyes(50f, 25.6f, 6.6f, 2.4f)
            }
            Sticker.SNAIL -> {
                l(0xE9C58E, 4f, 24, 50, 20, 34, 16, 28); l(0xE9C58E, 4f, 32, 50, 34, 34, 37, 28)
                b(0xE9C58E, 18, 58, 24, 46, 34, 48, 38, 66, 56, 74, 80, 74, 94, 84, 80, 88, 34, 88, 20, 78)
                o(0xC98BCB, 62f, 52f, 28f, 27f)
                l(0x8E5A9E, 4.2f, 74, 72, 84, 54, 74, 36, 56, 34, 45, 48, 52, 64, 66, 62, 69, 50, 60, 46)
                eye(16f, 28f, 3.4f); eye(37f, 28f, 3.4f); smile(26, 62, 4); cheeks(27f, 60f, 8f, 2.6f)
            }
            Sticker.MUSHROOM -> {
                b(0xFBEBD0, 36, 50, 34, 76, 38, 90, 62, 90, 66, 76, 64, 50)
                b(0xE5524A, 8, 52, 14, 30, 34, 12, 50, 9, 66, 12, 86, 30, 92, 52, 72, 60, 50, 62, 28, 60)
                o(0xFFF6E6, 32f, 32f, 7.5f, 7f); o(0xFFF6E6, 60f, 24f, 6f); o(0xFFF6E6, 74f, 42f, 7f, 6f); o(0xFFF6E6, 48f, 45f, 5f); o(0xFFF6E6, 18f, 48f, 4f)
                eyes(50f, 73f, 7f, 2.6f); cheeks(50f, 78f, 11f, 3f); smile(50, 78, 3)
            }
            Sticker.VIOLET -> {
                l(0x5FA556, 4.4f, 50, 52, 52, 74, 48, 94)
                b(0x7CC05A, 51, 82, 62, 66, 80, 66, 74, 80, 60, 86); b(0x6DB552, 49, 88, 38, 74, 22, 76, 28, 88)
                for (a in intArrayOf(-145, -35)) o(0x7A55C7, 50f + 19 * cos(a * RAD), 38f + 19 * sin(a * RAD), 17f, 13f, a.toFloat())
                for (a in intArrayOf(170, 10)) o(0x9B78E0, 50f + 20 * cos(a * RAD), 40f + 18 * sin(a * RAD), 16f, 12f, a.toFloat())
                o(0xB79BF0, 50f, 57f, 14f, 15f)
                o(0xFFD34F, 50f, 41f, 9.5f); eyes(50f, 40f, 3.4f, 1.5f); smile(50, 43, 2)
            }
            Sticker.QUEEN_BEE -> {
                o(0xD8ECFA, 36f, 30f, 18f, 12f, 45f); o(0xD8ECFA, 58f, 27f, 18f, 12f, -60f)
                p(0x5B4A60, 90, 62, 99, 64, 90, 68)
                o(0xFFC93C, 56f, 60f, 37f, 26f)
                for (x in intArrayOf(54, 69)) l(0x5B4A60, 6.5f, x, 37, x + 4, 60, x, 82)
                l(0x5B4A60, 4.5f, 83, 44, 86, 60, 82, 76)
                eyes(33f, 58f, 8f, 3f); cheeks(33f, 66f, 11f, 3.2f); smile(33, 65)
                p(0xF7A02C, 18, 38, 14, 18, 24, 27, 32, 13, 38, 27, 49, 19, 44, 39); dot(0xE8527C, 31f, 33f, 2.6f)
            }
            Sticker.HEDGEHOG -> {
                p(0x8D6B57, 28, 78, 24, 60, 18, 48, 30, 48, 28, 34, 40, 38, 42, 23, 53, 32, 62, 20, 67, 34, 80, 29, 79, 43, 92, 45, 85, 56, 97, 64, 86, 70, 93, 82, 80, 84)
                b(0xF3D2A6, 8, 70, 20, 58, 34, 56, 44, 66, 48, 80, 40, 88, 22, 87, 12, 80)
                for (q in listOf(44 to 46, 56 to 44, 68 to 47, 54 to 58, 66 to 60, 78 to 58, 62 to 72, 75 to 72)) l(0xB4917A, 2.4f, q.first, q.second, q.first + 4, q.second - 7)
                o(0xF3D2A6, 34f, 90f, 6f, 4f); o(0xF3D2A6, 72f, 87f, 7f, 4f)
                dot(DARK, 8.5f, 70f, 4f); eye(27f, 69f, 3f); cheeks(33f, 77f, 0f, 3.4f); smile(20, 78, 4)
            }
            Sticker.RABBIT -> {
                o(0xE9DDEA, 36f, 24f, 8.5f, 22f, -8f); o(0xE9DDEA, 64f, 24f, 8.5f, 22f, 8f); o(0xF7B3C2, 36f, 26f, 4f, 15f, -8f); o(0xF7B3C2, 64f, 26f, 4f, 15f, 8f)
                o(0xF3EAF2, 50f, 80f, 25f, 15f)
                o(0xF3EAF2, 50f, 58f, 29f, 24f)
                eyes(50f, 55f, 12f, 3.4f); cheeks(50f, 64f, 19f, 4.4f); dot(0xF08CA0, 50f, 62f, 3.2f, 2.4f); smile(50, 66, 4)
                o(0xFFFFFF, 36f, 90f, 7f, 5f); o(0xFFFFFF, 64f, 90f, 7f, 5f)
            }
            Sticker.EGG -> {
                b(0xFFE9C2, 50, 8, 68, 20, 80, 46, 80, 68, 68, 86, 50, 92, 32, 86, 20, 68, 20, 46, 32, 20)
                b(0x7FCBD6, 21, 46, 32, 38, 42, 47, 52, 38, 62, 47, 72, 39, 80, 46, 81, 56, 72, 50, 62, 58, 52, 49, 42, 58, 32, 49, 20, 56)
                o(0xF79AAE, 36f, 26f, 4f); o(0xF79AAE, 50f, 20f, 4f); o(0xF79AAE, 64f, 27f, 4f)
                eyes(50f, 66f, 10f); cheeks(50f, 73f, 17f); smile(50, 73)
            }
            Sticker.CRAB -> {
                for (s in intArrayOf(-1, 1)) {
                    for (i in 0..2) l(0xD9553A, 4.4f, 50 + s * 24, 66 + i * 7, 50 + s * 36, 68 + i * 9, 50 + s * 39, 77 + i * 7)
                    l(0xE8684A, 6f, 50 + s * 24, 52, 50 + s * 37, 44, 50 + s * 36, 32)
                    b(0xF27A56, 50 + s * 34, 36, 50 + s * 24, 24, 50 + s * 28, 9, 50 + s * 35, 20, 50 + s * 44, 8, 50 + s * 48, 24, 50 + s * 42, 34)
                    l(0xE8684A, 3.6f, 50 + s * 10, 48, 50 + s * 11, 32)
                }
                o(0xF27A56, 50f, 63f, 30f, 21f)
                for (s in intArrayOf(-1, 1)) { dot(0xFFFFFF, 50f + s * 11, 31f, 6.4f); eye(50f + s * 11, 31.5f, 3.6f) }
                cheeks(50f, 66f, 18f, 4.4f); smile(50, 64, 7)
            }
            Sticker.FISH -> {
                b(0xFF8E4F, 68, 50, 84, 30, 95, 26, 90, 50, 95, 74, 84, 70); b(0xFF8E4F, 40, 28, 52, 12, 66, 16, 64, 32); b(0xFF8E4F, 44, 72, 54, 86, 64, 80, 60, 68)
                b(0xFFB23E, 6, 52, 22, 32, 44, 25, 64, 34, 78, 50, 64, 68, 44, 76, 22, 70)
                l(0xFFF0C9, 6.5f, 42, 27, 48, 50, 42, 74); l(0xFFF0C9, 5f, 61, 34, 65, 50, 61, 67)
                eye(25f, 46f, 4f); cheeks(27f, 58f, 0f, 4f); smile(14, 57, 4)
            }
            Sticker.JELLYFISH -> {
                for ((i, x) in intArrayOf(28, 39, 50, 61, 72).withIndex()) l(if (i % 2 == 0) 0xC49BEA else 0xF29BC6, 5f, x, 50, x - 5, 64, x + 4, 76, x - 2, 92 - i % 2 * 6)
                b(0xB487E6, 14, 50, 18, 28, 34, 11, 50, 8, 66, 11, 82, 28, 86, 50, 77, 57, 68, 50, 59, 58, 50, 51, 41, 58, 32, 50, 23, 57)
                dot(0xFFFFFF, 32f, 25f, 7f, 4f, 0.5f); eyes(50f, 36f, 10f); cheeks(50f, 43f, 17f); smile(50, 42)
            }
            Sticker.OCTOPUS -> {
                for (s in intArrayOf(-1, 1)) {
                    l(0xE8688C, 9f, 50 + s * 18, 60, 50 + s * 34, 66, 50 + s * 42, 56); l(0xF07B9B, 9f, 50 + s * 15, 64, 50 + s * 28, 80, 50 + s * 41, 78); l(0xE8688C, 9f, 50 + s * 6, 66, 50 + s * 9, 86, 50 + s * 20, 91)
                }
                b(0xF58AA8, 50, 7, 72, 13, 82, 34, 76, 56, 66, 68, 50, 71, 34, 68, 24, 56, 18, 34, 28, 13)
                o(0xFFC2D0, 33f, 22f, 4f); o(0xFFC2D0, 43f, 16f, 2.8f); o(0xFFC2D0, 69f, 26f, 3.4f)
                eyes(50f, 42f, 12f, 3.8f); cheeks(50f, 51f, 20f, 4.4f); smile(50, 51, 5)
            }
            Sticker.TURTLE -> {
                o(0x9BD07A, 24f, 78f, 8f, 9f, 20f); o(0x9BD07A, 68f, 79f, 8f, 9f, -20f); p(0x9BD07A, 82, 68, 95, 74, 82, 78)
                o(0x9BD07A, 14f, 50f, 13f, 14f); b(0x9BD07A, 14, 54, 28, 54, 34, 74, 20, 70)
                b(0x3F9E77, 20, 68, 26, 42, 44, 26, 62, 28, 80, 46, 86, 70, 54, 78)
                p(0x7CC79A, 45, 37, 60, 37, 66, 49, 58, 60, 44, 60, 37, 49); l(0x2F7E5E, 2.6f, 37, 49, 25, 52); l(0x2F7E5E, 2.6f, 66, 49, 80, 52); l(0x2F7E5E, 2.6f, 45, 37, 41, 28); l(0x2F7E5E, 2.6f, 60, 37, 64, 29)
                l(0xE4D59A, 5f, 20, 70, 54, 79, 86, 71)
                eye(11f, 48f, 3f); cheeks(16f, 55f, 0f, 3f); smile(8, 56, 3)
            }
            Sticker.WHALE -> {
                l(0x8FD3F2, 4f, 38, 30, 36, 18, 26, 14); l(0x8FD3F2, 4f, 38, 30, 40, 16, 50, 12)
                b(0x4C93D9, 80, 48, 78, 34, 68, 24, 80, 24, 87, 30, 95, 21, 98, 32, 92, 46)
                b(0x5BA3E6, 5, 60, 10, 42, 28, 32, 50, 33, 68, 46, 82, 44, 92, 42, 88, 66, 70, 84, 42, 88, 16, 80)
                b(0xE4F3FB, 6, 66, 24, 74, 48, 76, 70, 72, 64, 84, 42, 88, 18, 81)
                b(0x4C93D9, 44, 70, 56, 72, 60, 86, 48, 82)
                eye(24f, 57f, 3.4f); cheeks(31f, 64f, 0f, 4f); smile(16, 65, 5)
            }
            Sticker.DUCK -> {
                b(0xFFD24A, 30, 48, 40, 60, 62, 58, 80, 52, 93, 44, 92, 66, 78, 86, 48, 90, 24, 82, 18, 64)
                o(0xFFD95E, 34f, 33f, 21f, 20f)
                b(0xF9BC2E, 46, 68, 62, 62, 80, 64, 70, 80, 54, 80)
                b(0xFF8A3C, 18, 34, 2, 35, 3, 43, 16, 45, 24, 40); l(0xE06D28, 1.6f, 5, 39, 14, 40, 20, 38)
                eye(30f, 28f, 3.4f); cheeks(35f, 38f, 0f, 4f); l(0xFFD95E, 4f, 36, 14, 40, 8, 46, 8)
            }
            Sticker.SHELL -> {
                b(0xF2A58C, 40, 82, 30, 92, 50, 88, 70, 92, 60, 82)
                b(0xFBC3A6, 50, 86, 30, 78, 10, 54, 12, 34, 26, 22, 38, 15, 50, 12, 62, 15, 74, 22, 88, 34, 90, 54, 70, 78)
                for (x in intArrayOf(20, 34, 50, 66, 80)) l(0xE88B72, 2.6f, 50 + (x - 50) / 5, 80, (x + 50) / 2, 50, x, if (x == 50) 18 else if (x in 30..70) 23 else 36)
                eyes(50f, 56f, 9f); cheeks(50f, 63f, 16f); smile(50, 62)
            }
            Sticker.STARFISH -> {
                dabs += Dab(Round(FloatArray(20) { val a = (-90 + 36 * (it / 2)) * RAD; val r = if (it / 2 % 2 == 0) 46f else 23f; if (it % 2 == 0) r * cos(a) else r * sin(a) }, 0.16f).moved(50f, 53f, 5f), Ink(0xF9A03F), false)
                for (i in 0..4) { val a = (-90 + 72 * i) * RAD; for (r in intArrayOf(24, 32)) o(0xFFD79A, 50 + r * cos(a), 53 + r * sin(a), 2.8f) }
                eyes(50f, 50f, 7.5f); cheeks(50f, 57f, 13f, 3.2f); smile(50, 56)
            }
            Sticker.FROG -> {
                o(0x67B356, 26f, 82f, 18f, 10f, -10f); o(0x67B356, 74f, 82f, 18f, 10f, 10f)
                b(0x7CC765, 50, 34, 78, 40, 88, 60, 76, 82, 50, 90, 24, 82, 12, 60, 22, 40)
                o(0xDDF0B8, 50f, 76f, 21f, 12f)
                for (s in intArrayOf(-1, 1)) { o(0x7CC765, 50f + s * 20, 30f, 13f); dot(0xFFFFFF, 50f + s * 20, 29f, 8f); eye(50f + s * 20, 29.5f, 4.4f) }
                l(DARK, 2f, 30, 54, 40, 62, 50, 64, 60, 62, 70, 54); cheeks(50f, 58f, 27f, 4.6f)
            }
            Sticker.RAINBOW -> {
                for ((i, c) in intArrayOf(0xF0605E, 0xFFA23F, 0xFFD84F, 0x6CC36B, 0x4FA8E8, 0x9A78DE).withIndex()) {
                    val r = 42 - i * 6
                    dabs += Dab(Trace(FloatArray(2 * 19) { val a = (180 + 10 * (it / 2)) * RAD; if (it % 2 == 0) 50 + r * cos(a) else 66 + r * sin(a) }, 3.7f), Ink(c), false)
                }
                for (x in intArrayOf(21, 79)) { o(0xF4F8FF, x - 9f, 74f, 10f, 9f); o(0xF4F8FF, x + 9f, 74f, 10f, 9f); o(0xFFFFFF, x.toFloat(), 70f, 12f, 12f) }
            }
            Sticker.KITE -> {
                l(0x8E7BA8, 2f, 46, 66, 38, 76, 50, 84, 40, 95); b(0xF26D8D, 38, 77, 30, 71, 29, 82); b(0x5BB6E8, 49, 84, 57, 79, 57, 90)
                p(0xF26D8D, 60, 5, 34, 32, 53, 36); p(0xFFC93C, 60, 5, 53, 36, 84, 40); p(0x5BB6E8, 34, 32, 53, 36, 46, 70); p(0x7CC765, 53, 36, 84, 40, 46, 70)
                eyes(55f, 32f, 6f, 2.6f); smile(55, 38, 3)
            }
            Sticker.UMBRELLA -> {
                l(0x8A5A3C, 4f, 50, 12, 50, 60, 50, 84, 58, 92, 66, 84)
                b(0xE8527C, 6, 54, 12, 30, 32, 14, 50, 10, 68, 14, 88, 30, 94, 54, 84, 48, 76, 54, 66, 48, 58, 54, 50, 48, 42, 54, 34, 48, 24, 54, 16, 48)
                b(0xFFC2D0, 34, 48, 36, 28, 50, 10, 64, 28, 66, 48, 58, 53, 50, 48, 42, 53)
                l(0x8A5A3C, 4f, 50, 5, 50, 10)
            }
            Sticker.NEST -> {
                for (x in intArrayOf(32, 50, 68)) o(intArrayOf(0x9BD8E0, 0xC6E6B4, 0xF7C6D0)[(x - 32) / 18], x.toFloat(), 40f, 12f, 16f)
                b(0xB98A5E, 6, 50, 24, 56, 50, 58, 76, 56, 94, 50, 88, 74, 68, 88, 50, 90, 32, 88, 12, 74)
                for (i in 0..5) l(if (i % 2 == 0) 0x8E6440 else 0xD9B083, 2.4f, 12 + i * 4, 58 + i * 5, 40, 65 + i * 4, 88 - i * 5, 57 + i * 5)
                eyes(50f, 40f, 4f, 2f); smile(50, 44, 2)
            }
            Sticker.BIRD -> {
                p(0x3F86CF, 74, 54, 97, 42, 95, 58, 78, 66)
                l(0xE08A35, 2.8f, 44, 80, 43, 93, 37, 94); l(0xE08A35, 2.8f, 54, 80, 55, 93, 49, 94)
                b(0x5BA9EA, 14, 38, 26, 18, 46, 16, 60, 32, 78, 50, 74, 72, 52, 84, 28, 76, 16, 58)
                b(0xFBE3C0, 17, 56, 30, 48, 46, 58, 48, 82, 28, 76)
                b(0x3F86CF, 48, 48, 66, 46, 80, 60, 66, 70, 52, 64)
                p(0xF9A03F, 14, 34, 1, 41, 15, 46); eye(31f, 34f, 3.6f); cheeks(31f, 45f, 0f, 4f)
            }
            Sticker.SUN -> {
                for (i in 0..11) { val a = i * 30 * RAD; dabs += Dab(Oval(50 + 38 * cos(a), 50 + 38 * sin(a), 9f, if (i % 2 == 0) 5f else 3.6f, i * 30f), Ink(if (i % 2 == 0) 0xFFA63A else 0xFFC04A), false) }
                o(0xFFD34F, 50f, 50f, 27f); eyes(50f, 47f, 9f, 3.2f); cheeks(50f, 55f, 16f, 4f); smile(50, 54, 5)
            }
            Sticker.CLOUD -> {
                for (x in intArrayOf(30, 50, 70)) l(0x6DB9EC, 4.4f, x, 76, x - 3, 88)
                b(0xDCEBFA, 14, 66, 8, 52, 18, 40, 28, 40, 34, 24, 52, 18, 68, 28, 72, 40, 86, 42, 94, 54, 86, 67, 50, 69)
                eyes(50f, 48f, 10f); cheeks(50f, 55f, 18f); smile(50, 54)
            }
            Sticker.AIR_BALLOON -> {
                l(0x8A5A3C, 1.8f, 38, 64, 42, 80); l(0x8A5A3C, 1.8f, 62, 64, 58, 80)
                b(0xE8527C, 50, 5, 72, 11, 84, 32, 76, 54, 60, 68, 40, 68, 24, 54, 16, 32, 28, 11)
                b(0xFFC93C, 50, 5, 63, 14, 68, 34, 62, 56, 55, 68, 45, 68, 38, 56, 32, 34, 37, 14); b(0xF7F0E0, 50, 5, 55, 16, 57, 34, 54, 56, 51, 68, 49, 68, 46, 56, 43, 34, 45, 16)
                p(0xB98A5E, 40, 79, 60, 79, 58, 94, 42, 94); l(0x8E6440, 2f, 41, 86, 59, 86)
            }
            Sticker.ICE_CREAM -> {
                p(0xE8B26A, 30, 50, 70, 50, 50, 96); l(0xC4873F, 1.8f, 38, 54, 55, 82); l(0xC4873F, 1.8f, 52, 52, 61, 70); l(0xC4873F, 1.8f, 62, 54, 45, 82); l(0xC4873F, 1.8f, 48, 52, 39, 70)
                o(0xF79AB6, 36f, 38f, 18f, 17f); o(0xA6DCC6, 64f, 38f, 18f, 17f); o(0xFFF0CE, 50f, 24f, 18f, 17f); o(0xE5484A, 53f, 6f, 5.4f)
                eyes(50f, 24f, 6.5f, 2.8f); cheeks(50f, 30f, 11f, 3.2f); smile(50, 29, 3)
            }
            Sticker.GRAPES -> {
                l(0x8A5A3C, 4.4f, 50, 26, 52, 8); b(0x7CC05A, 52, 20, 62, 7, 80, 8, 82, 20, 70, 27, 60, 26)
                for (q in listOf(28 to 34, 50 to 32, 72 to 34, 39 to 49, 61 to 49, 28 to 49, 72 to 50, 50 to 64, 34 to 64, 66 to 64, 42 to 78, 58 to 78, 50 to 90)) o(if ((q.first + q.second) % 4 < 2) 0x8E5FC9 else 0xA678DD, q.first.toFloat(), q.second.toFloat(), 11f)
                eyes(50f, 52f, 9f); cheeks(50f, 60f, 15f); smile(50, 59)
            }
            Sticker.MOON -> {
                b(0xFFDF7E, 62, 6, 40, 14, 22, 38, 24, 64, 42, 86, 66, 93, 84, 82, 66, 76, 52, 58, 52, 38, 62, 20, 78, 12)
                l(DARK, 1.9f, 33, 46, 37, 49, 41, 46); cheeks(35f, 56f, 0f, 4.4f); smile(42, 60, 4)
                o(0xFFF2C4, 80f, 40f, 4f); o(0xFFF2C4, 72f, 56f, 2.8f)
            }
            Sticker.STAR -> {
                dabs += Dab(Round(FloatArray(20) { val a = (-90 + 36 * (it / 2)) * RAD; val r = if (it / 2 % 2 == 0) 47f else 25f; if (it % 2 == 0) r * cos(a) else r * sin(a) }, 0.14f).moved(50f, 54f, 4.4f), Ink(0xFFD23F), false)
                eyes(50f, 52f, 8.5f, 3.2f); cheeks(50f, 60f, 15f, 4f); smile(50, 59, 5)
            }
            Sticker.PLANET -> {
                l(0xF7B267, 6.5f, 28, 56, 8, 70, 10, 78, 36, 70, 64, 56, 90, 34, 92, 24, 74, 28)
                o(0x6C8FE8, 50f, 50f, 29f); b(0x8FB0F5, 24, 40, 40, 36, 60, 40, 77, 38, 76, 47, 58, 50, 38, 46, 22, 50); b(0x8FB0F5, 28, 66, 44, 62, 62, 66, 72, 64, 64, 74, 42, 74)
                dabs += Dab(Trace(smooth(floatArrayOf(16f, 77f, 36f, 71f, 64f, 57f, 86f, 38f), false), 3.2f), Ink(0xFFCB85), false)
                eyes(49f, 42f, 9f); cheeks(49f, 50f, 15f); smile(49, 49)
            }
            Sticker.OWL -> {
                p(0x9A7358, 24, 32, 22, 9, 42, 20); p(0x9A7358, 76, 32, 78, 9, 58, 20)
                b(0x9A7358, 50, 16, 74, 22, 84, 48, 78, 78, 50, 91, 22, 78, 16, 48, 26, 22)
                b(0xF1DDBD, 50, 52, 66, 58, 68, 76, 50, 87, 32, 76, 34, 58)
                for (q in listOf(42 to 64, 58 to 64, 50 to 70, 42 to 76, 58 to 76)) l(0xC49A74, 2.2f, q.first - 4, q.second, q.first, q.second + 3, q.first + 4, q.second)
                o(0xFFF6E3, 36f, 38f, 15f); o(0xFFF6E3, 64f, 38f, 15f); eye(38f, 38f, 6.4f); eye(62f, 38f, 6.4f)
                p(0xF9A03F, 45, 44, 55, 44, 50, 54); b(0x7D5A44, 18, 48, 26, 52, 30, 74, 22, 72); b(0x7D5A44, 82, 48, 74, 52, 70, 74, 78, 72)
                for (x in intArrayOf(40, 60)) o(0xF9A03F, x.toFloat(), 90f, 6f, 3.6f)
            }
            Sticker.ROCKET -> {
                b(0xFFB13C, 40, 76, 60, 76, 57, 88, 50, 98, 43, 88); b(0xFFE27A, 45, 76, 55, 76, 50, 90)
                b(0xE5524A, 34, 52, 18, 68, 18, 84, 36, 76); b(0xE5524A, 66, 52, 82, 68, 82, 84, 64, 76)
                b(0xF3F4FA, 50, 4, 64, 20, 69, 46, 64, 78, 50, 80, 36, 78, 31, 46, 36, 20)
                b(0xE5524A, 50, 4, 60, 14, 64, 24, 50, 27, 36, 24, 40, 14)
                o(0x5B7FB8, 50f, 45f, 14f); o(0xBFE3F7, 50f, 45f, 10.5f); eyes(50f, 44f, 4.4f, 2f); smile(50, 48, 3); l(0xC9CCDC, 2.6f, 35, 67, 50, 70, 65, 67)
            }
            Sticker.LANTERN -> {
                l(0x6B5A72, 3f, 34, 26, 38, 9, 50, 5, 62, 9, 66, 26)
                p(0x7D6A88, 28, 24, 72, 24, 66, 32, 34, 32); b(0xFFB84A, 34, 32, 66, 32, 76, 54, 66, 78, 34, 78, 24, 54); p(0x7D6A88, 32, 78, 68, 78, 74, 88, 26, 88)
                b(0xFFF1B0, 50, 40, 58, 54, 57, 66, 50, 70, 43, 66, 42, 54)
                eyes(50f, 58f, 3.6f, 1.8f); smile(50, 62, 2); l(0xD9893A, 2f, 38, 34, 32, 54, 38, 76); l(0xD9893A, 2f, 62, 34, 68, 54, 62, 76)
            }
            Sticker.CAT -> {
                l(0x7C86A8, 8f, 74, 82, 91, 74, 92, 56, 84, 50)
                p(0x8D98BC, 22, 44, 21, 12, 44, 28); p(0x8D98BC, 78, 44, 79, 12, 56, 28); p(0xF7B3C2, 27, 34, 26, 20, 36, 28); p(0xF7B3C2, 73, 34, 74, 20, 64, 28)
                b(0x8D98BC, 32, 62, 68, 62, 78, 82, 66, 93, 34, 93, 22, 82); o(0x8D98BC, 50f, 47f, 32f, 26f)
                for (x in intArrayOf(42, 50, 58)) l(0x66708F, 2.8f, x, 23, x, 31)
                o(0xF3F1F7, 50f, 57f, 13f, 10f); eyes(50f, 46f, 14f, 3.8f); dot(0xF08CA0, 50f, 53f, 2.8f, 2f); smile(50, 57, 4); cheeks(50f, 56f, 21f, 4f)
                o(0xF3F1F7, 39f, 91f, 7f, 5f); o(0xF3F1F7, 61f, 91f, 7f, 5f)
            }
            Sticker.FOX -> {
                b(0xF08A3C, 68, 84, 84, 78, 88, 60, 96, 52, 98, 72, 90, 90, 74, 95); b(0xFFF6E8, 90, 62, 96, 52, 98, 68, 93, 72)
                p(0xF08A3C, 14, 44, 13, 8, 40, 26); p(0xF08A3C, 86, 44, 87, 8, 60, 26); p(0x5B4A60, 19, 28, 18, 15, 28, 22); p(0x5B4A60, 81, 28, 82, 15, 72, 22)
                b(0xE57C30, 34, 66, 66, 66, 74, 86, 62, 95, 38, 95, 26, 86)
                b(0xF59847, 50, 20, 74, 24, 88, 44, 72, 62, 50, 76, 28, 62, 12, 44, 26, 24)
                b(0xFFF6E8, 15, 46, 30, 46, 46, 60, 50, 76, 30, 64); b(0xFFF6E8, 85, 46, 70, 46, 54, 60, 50, 76, 70, 64)
                eyes(50f, 45f, 15f, 3.6f); dot(DARK, 50f, 70f, 4.4f, 3.6f); cheeks(50f, 56f, 22f, 4f)
            }
            Sticker.YARN -> {
                l(0xE8688C, 4f, 62, 82, 82, 92, 96, 82)
                o(0xF07B9B, 48f, 50f, 39f)
                l(0xC94F75, 2.6f, 17, 62, 34, 38, 60, 22); l(0xC94F75, 2.6f, 22, 74, 44, 52, 74, 34); l(0xC94F75, 2.6f, 33, 82, 56, 66, 81, 48)
                l(0xFFC2D0, 2.6f, 28, 24, 56, 36, 66, 72); l(0xFFC2D0, 2.6f, 44, 16, 70, 32, 80, 62)
                eyes(44f, 46f, 9f, 3.4f); smile(44, 53)
            }
            Sticker.ZEBRA -> {
                for (i in 0..4) l(DARK, 6f, 34 + i * 8, 24 - (if (i in 1..3) 6 else 0), 34 + i * 8, 8 + (if (i in 1..3) 0 else 6))
                b(0xF7F4F2, 26, 34, 12, 20, 18, 10, 32, 24); b(0xF7F4F2, 74, 34, 88, 20, 82, 10, 68, 24)
                b(0xF7F4F2, 50, 16, 74, 24, 78, 46, 68, 70, 62, 88, 50, 93, 38, 88, 32, 70, 22, 46, 26, 24)
                b(0x6E6278, 50, 72, 64, 74, 63, 88, 50, 94, 37, 88, 36, 74)
                for (s in intArrayOf(-1, 1)) { p(0x4C4056, 50 + s * 27, 38, 50 + s * 14, 34, 50 + s * 26, 31); p(0x4C4056, 50 + s * 26, 54, 50 + s * 15, 56, 50 + s * 23, 61); p(0x4C4056, 50 + s * 22, 64, 50 + s * 12, 66, 50 + s * 19, 71) }
                p(0x4C4056, 44, 18, 56, 18, 50, 34)
                eyes(50f, 45f, 13f, 3.8f); dot(DARK, 44f, 81f, 2f); dot(DARK, 56f, 81f, 2f); l(DARK, 1.8f, 44, 87, 50, 89, 56, 87)
            }
        }
    }

    /** The same form somewhere else, with [by] more room at the corners. */
    private fun Round.moved(dx: Float, dy: Float, by: Float): Form {
        val from = this
        return object : Form(left + dx - by, top + dy - by, right + dx + by, bottom + dy + by) {
            override fun at(x: Float, y: Float) = from.at(x - dx, y - dy) - by
        }
    }
}
