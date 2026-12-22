package com.inkfernstudio.glowcolouring.logic

import kotlin.math.hypot
import kotlin.math.max
import kotlin.random.Random

/** One small shape that a brush leaves behind. */
data class Stamp(val x: Float, val y: Float, val size: Float, val turn: Float, val tone: Int)

object Strokes {
    /** Drops places that are too close together to matter, but always keeps the last one. */
    fun thin(spots: List<Spot>, gap: Float = 5f): List<Spot> {
        if (spots.size < 3) return spots
        val out = arrayListOf(spots.first())
        for (spot in spots) if (hypot(spot.x - out.last().x, spot.y - out.last().y) >= gap) out += spot
        if (out.last() != spots.last()) out += spots.last()
        return out
    }

    /** A soft line through the finger's path. A single touch becomes a dot. */
    fun outline(spots: List<Spot>): Outline {
        val first = spots.firstOrNull() ?: return Outline(emptyList())
        if (spots.size == 1) {
            return Outline(listOf(Track(first, listOf(Bend(first.x, first.y, first.x + .5f, first.y, first.x + .5f, first.y)), false)))
        }
        val bends = ArrayList<Bend>()
        var x = first.x
        var y = first.y
        for (i in 1 until spots.size) {
            val c = spots[i]
            // The curve runs from middle to middle, with the finger's own places as the pull.
            val end = if (i == spots.lastIndex) c else Spot((c.x + spots[i + 1].x) / 2, (c.y + spots[i + 1].y) / 2)
            bends += Bend(
                x + (c.x - x) * 2 / 3, y + (c.y - y) * 2 / 3,
                end.x + (c.x - end.x) * 2 / 3, end.y + (c.y - end.y) * 2 / 3,
                end.x, end.y,
            )
            x = end.x
            y = end.y
        }
        return Outline(listOf(Track(first, bends, false)))
    }

    /** Shapes at even steps along the path. The same path and [seed] always give the same shapes. */
    fun stamps(spots: List<Spot>, gap: Float, seed: Int, spread: Float = 0f): List<Stamp> {
        if (spots.isEmpty()) return emptyList()
        val random = Random(seed)
        val out = ArrayList<Stamp>()
        fun drop(x: Float, y: Float) {
            val dx = (random.nextFloat() - .5f) * 2 * spread
            val dy = (random.nextFloat() - .5f) * 2 * spread
            out += Stamp(x + dx, y + dy, .55f + random.nextFloat() * .45f, random.nextFloat() * 360, random.nextInt(1 shl 16))
        }
        drop(spots[0].x, spots[0].y)
        var left = max(gap, 1f)
        for (i in 1 until spots.size) {
            val a = spots[i - 1]
            val b = spots[i]
            val length = hypot(b.x - a.x, b.y - a.y)
            var at = left
            while (at <= length && out.size < MOST) {
                drop(a.x + (b.x - a.x) * at / length, a.y + (b.y - a.y) * at / length)
                at += max(gap, 1f)
            }
            left = at - length
        }
        return out
    }

    /** The first part of a path, for the replay. */
    fun part(spots: List<Spot>, share: Float): List<Spot> {
        if (share >= 1f || spots.size < 2) return spots
        return spots.take(max(1, (spots.size * share).toInt()))
    }

    private const val MOST = 1500
}
