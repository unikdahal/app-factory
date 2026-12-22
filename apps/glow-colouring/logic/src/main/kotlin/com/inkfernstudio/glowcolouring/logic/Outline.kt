package com.inkfernstudio.glowcolouring.logic

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** A place on a page. The picture itself is always 1000 by 1000, and scenery runs on beyond it. */
data class Spot(val x: Float, val y: Float)

data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width get() = right - left
    val height get() = bottom - top
    val middle get() = Spot((left + right) / 2, (top + bottom) / 2)

    fun grow(by: Float) = Box(left - by, top - by, right + by, bottom + by)

    fun join(other: Box) =
        Box(min(left, other.left), min(top, other.top), max(right, other.right), max(bottom, other.bottom))
}

/** One piece of an outline: a cubic curve that ends at ([x], [y]). Straight lines are curves too. */
data class Bend(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val x: Float, val y: Float)

/** A run of curves from [start]. */
data class Track(val start: Spot, val bends: List<Bend>, val closed: Boolean)

/** Everything a page needs is made of these. Android draws the curves, and touches are tested against [flat]. */
class Outline(val tracks: List<Track>) {
    /** Each track as short straight steps. */
    val flat: List<FloatArray> by lazy { tracks.map(::flatten) }

    val box: Box by lazy {
        var left = Float.MAX_VALUE
        var top = Float.MAX_VALUE
        var right = -Float.MAX_VALUE
        var bottom = -Float.MAX_VALUE
        for (line in flat) for (i in line.indices step 2) {
            left = min(left, line[i])
            right = max(right, line[i])
            top = min(top, line[i + 1])
            bottom = max(bottom, line[i + 1])
        }
        Box(left, top, right, bottom)
    }

    operator fun plus(other: Outline) = Outline(tracks + other.tracks)

    /** Inside by the even-odd rule, the same rule the screen fills with. */
    fun contains(x: Float, y: Float): Boolean {
        if (x < box.left || x > box.right || y < box.top || y > box.bottom) return false
        var inside = false
        for (line in flat) {
            var j = line.size - 2
            for (i in line.indices step 2) {
                val yi = line[i + 1]
                val yj = line[j + 1]
                if ((yi > y) != (yj > y) && x < (line[j] - line[i]) * (y - yi) / (yj - yi) + line[i]) inside = !inside
                j = i
            }
        }
        return inside
    }

    /** How far a place is from the edge. */
    fun distance(x: Float, y: Float): Float {
        var best = Float.MAX_VALUE
        flat.forEachIndexed { t, line ->
            val last = line.size - 2
            for (i in 0 until last step 2) {
                best = min(best, gap(x, y, line[i], line[i + 1], line[i + 2], line[i + 3]))
            }
            if (tracks[t].closed && last > 0) best = min(best, gap(x, y, line[last], line[last + 1], line[0], line[1]))
        }
        return best
    }

    fun mirrored(axis: Float = 500f) = map { x, y -> Spot(2 * axis - x, y) }

    fun moved(dx: Float, dy: Float) = map { x, y -> Spot(x + dx, y + dy) }

    fun turned(degrees: Float, cx: Float, cy: Float): Outline {
        val a = degrees * PI.toFloat() / 180
        val c = cos(a)
        val s = sin(a)
        return map { x, y -> Spot(cx + (x - cx) * c - (y - cy) * s, cy + (x - cx) * s + (y - cy) * c) }
    }

    private fun map(place: (Float, Float) -> Spot) = Outline(
        tracks.map { track ->
            Track(
                place(track.start.x, track.start.y),
                track.bends.map {
                    val a = place(it.x1, it.y1)
                    val b = place(it.x2, it.y2)
                    val c = place(it.x, it.y)
                    Bend(a.x, a.y, b.x, b.y, c.x, c.y)
                },
                track.closed,
            )
        },
    )

    /** The outline as SVG path data. Used by the tests and for looking at pages outside Android. */
    fun svg(): String = buildString {
        for (track in tracks) {
            append("M${track.start.x} ${track.start.y}")
            for (b in track.bends) append("C${b.x1} ${b.y1} ${b.x2} ${b.y2} ${b.x} ${b.y}")
            if (track.closed) append("Z")
        }
    }

    private companion object {
        fun flatten(track: Track): FloatArray {
            val out = ArrayList<Float>()
            var x = track.start.x
            var y = track.start.y
            out += x
            out += y
            for (b in track.bends) {
                val rough = hypot(b.x1 - x, b.y1 - y) + hypot(b.x2 - b.x1, b.y2 - b.y1) + hypot(b.x - b.x2, b.y - b.y2)
                val steps = (rough / 14).toInt().coerceIn(1, 40)
                for (i in 1..steps) {
                    val t = i / steps.toFloat()
                    val u = 1 - t
                    out += u * u * u * x + 3 * u * u * t * b.x1 + 3 * u * t * t * b.x2 + t * t * t * b.x
                    out += u * u * u * y + 3 * u * u * t * b.y1 + 3 * u * t * t * b.y2 + t * t * t * b.y
                }
                x = b.x
                y = b.y
            }
            return out.toFloatArray()
        }

        fun gap(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
            val dx = bx - ax
            val dy = by - ay
            val length = dx * dx + dy * dy
            val t = if (length == 0f) 0f else (((px - ax) * dx + (py - ay) * dy) / length).coerceIn(0f, 1f)
            return hypot(px - ax - t * dx, py - ay - t * dy)
        }
    }
}

// The drawing kit. Points are written "x,y x,y". A point that ends in "c" is a sharp corner, the others are round.

private class Knot(val x: Float, val y: Float, val corner: Boolean)

private fun knots(text: String): List<Knot> = text.trim().split(Regex("\\s+")).map { word ->
    val corner = word.endsWith("c")
    val (x, y) = word.removeSuffix("c").split(",")
    Knot(x.toFloat(), y.toFloat(), corner)
}

private fun through(points: List<Knot>, closed: Boolean, tension: Float = 1f): Outline {
    val n = points.size
    fun at(i: Int) = if (closed) points[((i % n) + n) % n] else points[i.coerceIn(0, n - 1)]
    val bends = (0 until if (closed) n else n - 1).map { i ->
        val before = at(i - 1)
        val from = at(i)
        val to = at(i + 1)
        val after = at(i + 2)
        val reach = hypot(to.x - from.x, to.y - from.y)
        // Tangents are no longer than the step they belong to, so a short step next to a long one doesn't loop.
        fun pull(a: Knot, b: Knot): Spot {
            val dx = b.x - a.x
            val dy = b.y - a.y
            val length = hypot(dx, dy).coerceAtLeast(.001f)
            val k = min(length / 6, reach / 3) * tension / length
            return Spot(dx * k, dy * k)
        }
        val out = if (from.corner) Spot(0f, 0f) else pull(before, to)
        val into = if (to.corner) Spot(0f, 0f) else pull(from, after)
        Bend(from.x + out.x, from.y + out.y, to.x - into.x, to.y - into.y, to.x, to.y)
    }
    return Outline(listOf(Track(Spot(points[0].x, points[0].y), bends, closed)))
}

/** A closed soft shape through the points. */
fun blob(points: String) = through(knots(points), closed = true)

/** A closed shape with straight sides. */
fun sharp(points: String) = through(knots(points).map { Knot(it.x, it.y, true) }, closed = true)

/** An open line through the points. */
fun curve(points: String) = through(knots(points), closed = false)

/** Only the right half is given, from top to bottom. The left half is its reflection. */
fun even(half: String, axis: Float = 500f): Outline {
    val right = knots(half)
    val left = right.reversed().filter { abs(it.x - axis) > .5f }.map { Knot(2 * axis - it.x, it.y, it.corner) }
    return through(right + left, closed = true)
}

fun oval(cx: Float, cy: Float, rx: Float, ry: Float = rx, turn: Float = 0f): Outline {
    val k = .5523f
    val shape = Outline(
        listOf(
            Track(
                Spot(cx + rx, cy),
                listOf(
                    Bend(cx + rx, cy + k * ry, cx + k * rx, cy + ry, cx, cy + ry),
                    Bend(cx - k * rx, cy + ry, cx - rx, cy + k * ry, cx - rx, cy),
                    Bend(cx - rx, cy - k * ry, cx - k * rx, cy - ry, cx, cy - ry),
                    Bend(cx + k * rx, cy - ry, cx + rx, cy - k * ry, cx + rx, cy),
                ),
                closed = true,
            ),
        ),
    )
    return if (turn == 0f) shape else shape.turned(turn, cx, cy)
}

fun slab(x: Float, y: Float, w: Float, h: Float, round: Float = 0f): Outline {
    val r = min(round, min(w, h) / 2)
    val k = r * .4477f
    val x2 = x + w
    val y2 = y + h
    fun line(ax: Float, ay: Float, bx: Float, by: Float) = Bend(ax, ay, bx, by, bx, by)
    return Outline(
        listOf(
            Track(
                Spot(x + r, y),
                listOf(
                    line(x + r, y, x2 - r, y),
                    Bend(x2 - k, y, x2, y + k, x2, y + r),
                    line(x2, y + r, x2, y2 - r),
                    Bend(x2, y2 - k, x2 - k, y2, x2 - r, y2),
                    line(x2 - r, y2, x + r, y2),
                    Bend(x + k, y2, x, y2 - k, x, y2 - r),
                    line(x, y2 - r, x, y + r),
                    Bend(x, y + k, x + k, y, x + r, y),
                ),
                closed = true,
            ),
        ),
    )
}

/** A star, or with a large [waist] a flower-like cog. Round points keep it friendly. */
fun star(cx: Float, cy: Float, r: Float, points: Int = 5, waist: Float = .5f, turn: Float = 0f, soft: Boolean = true): Outline {
    val knots = (0 until points * 2).map { i ->
        val radius = if (i % 2 == 0) r else r * waist
        val a = (turn - 90 + i * 180f / points) * PI.toFloat() / 180
        Knot(cx + radius * cos(a), cy + radius * sin(a), !soft)
    }
    return through(knots, closed = true)
}

/** A flower head in one piece: round petals that meet in small notches. */
fun bloom(cx: Float, cy: Float, r: Float, petals: Int = 6, turn: Float = 0f): Outline {
    val step = 2 * PI.toFloat() / petals
    val first = turn * PI.toFloat() / 180 - PI.toFloat() / 2 - step / 2
    fun at(angle: Float, radius: Float) = Spot(cx + radius * cos(angle), cy + radius * sin(angle))
    return Outline(
        listOf(
            Track(
                at(first, r * .74f),
                (0 until petals).map { i ->
                    val a = first + i * step
                    val c1 = at(a - step * .02f, r * 1.12f)
                    val c2 = at(a + step * 1.02f, r * 1.12f)
                    val end = at(a + step, r * .74f)
                    Bend(c1.x, c1.y, c2.x, c2.y, end.x, end.y)
                },
                closed = true,
            ),
        ),
    )
}

/** One outward arc from corner to corner. [swell] is how far it bulges, as a share of its length. */
private fun puff(from: Spot, to: Spot, swell: Float): Bend {
    val dx = to.x - from.x
    val dy = to.y - from.y
    // Out is to the left of the way, seen in screen terms, when the shape is drawn clockwise.
    val ox = dy * swell
    val oy = -dx * swell
    return Bend(from.x + ox - dx * .08f, from.y + oy - dy * .08f, to.x + ox + dx * .08f, to.y + oy + dy * .08f, to.x, to.y)
}

/** A cloud of round puffs on a soft base. */
fun cloud(x: Float, y: Float, s: Float): Outline {
    fun at(dx: Float, dy: Float) = Spot(x + dx * s, y + dy * s)
    val corners = listOf(at(-.95f, .4f), at(-.78f, -.12f), at(-.18f, -.36f), at(.5f, -.2f), at(.95f, .4f))
    val swells = listOf(.62f, .62f, .55f, .66f)
    val bends = corners.zipWithNext().mapIndexed { i, (a, b) -> puff(a, b, swells[i]) }
    val base = Bend(x + .6f * s, y + .47f * s, x - .6f * s, y + .47f * s, corners[0].x, corners[0].y)
    return Outline(listOf(Track(corners[0], bends + base, closed = true)))
}

/** One half of a planet's ring, seen from the side: the [front] half, or the one behind the planet. */
fun ring(cx: Float, cy: Float, rx: Float, ry: Float, inner: Float, turn: Float, front: Boolean): Outline {
    val k = .5523f
    val down = if (front) 1f else -1f
    val ix = rx * inner
    // The hole sits a little higher than the ring, as it does from above.
    val iy = ry * inner * .82f
    fun half(from: Float, w: Float, h: Float) = listOf(
        Bend(cx + from * w, cy + down * k * h, cx + from * k * w, cy + down * h, cx, cy + down * h),
        Bend(cx - from * k * w, cy + down * h, cx - from * w, cy + down * k * h, cx - from * w, cy),
    )
    val across = Bend(cx + rx, cy, cx + ix, cy, cx + ix, cy)
    val home = Bend(cx - ix, cy, cx - rx, cy, cx - rx, cy)
    val shape = Outline(listOf(Track(Spot(cx - rx, cy), half(-1f, rx, ry) + across + half(1f, ix, iy) + home, closed = true)))
    return if (turn == 0f) shape else shape.turned(turn, cx, cy)
}
