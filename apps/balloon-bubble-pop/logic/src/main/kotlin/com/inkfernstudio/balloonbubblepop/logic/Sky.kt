package com.inkfernstudio.balloonbubblepop.logic

import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlinx.serialization.Serializable

/** The seven skies a child can open. */
enum class Place { BALLOONS, BUBBLES, WAND, LETTERS, NUMBERS, SHAPES, NIGHT }

enum class Kind { BALLOON, BUBBLE, DROP, LETTER, NUMBER, SHAPE, LANTERN, GIFT }

enum class Pace(val factor: Float) { SLOW(0.62f), NORMAL(1f), LIVELY(1.45f) }

/** What a grown-up can change about a sky. */
@Serializable
data class Rules(val pace: Pace = Pace.NORMAL, val upTo: Int = 10)

/**
 * Something that floats. It is stored once, when it is born, and where it is now follows from the time alone.
 * So the motion is the same at 60 or 120 pictures a second. All lengths are dp, all times milliseconds.
 */
@Serializable
data class Drifter(
    val id: Int,
    val kind: Kind,
    val born: Long,
    val x: Float,
    val y: Float,
    val r: Float,
    val rise: Float,
    val sway: Float,
    val beat: Float,
    val lean: Float,
    val hue: Int,
    val figure: Int = 0,
    val kickX: Float = 0f,
    val kickY: Float = 0f,
    val sticker: Sticker? = null,
    /** A light wind to the right, dp a second. */
    val wind: Float = 0f,
) {
    private fun age(now: Long) = (now - born) / 1000f
    private fun kick(now: Long) = 1f - exp(-2.4f * age(now))
    fun xAt(now: Long): Float = x + wind * age(now) + kickX * kick(now) + sway * (sin(beat * age(now) + lean) - sin(lean))
    fun yAt(now: Long): Float = y + kickY * kick(now) - rise * age(now)

    /** How far it leans, -1 to 1. For drawing. */
    fun tiltAt(now: Long): Float = sin(beat * age(now) + lean + 0.9f)

    /** A finger is generous: at least 56dp across, and a little room around that. */
    val reach: Float get() = max(r, Sky.SMALLEST) + 10f
}

@Serializable
data class Star(val x: Float, val y: Float, val size: Float)

class Touched(val sky: Sky, val popped: Drifter?)

/** One sky. Immutable: every call gives the next one back. Nothing in it can be lost or failed. */
@Serializable
data class Sky(
    val place: Place,
    val width: Float,
    val height: Float,
    val rules: Rules = Rules(),
    val dice: Long = 0,
    val now: Long = 0,
    val nextSpawn: Long = 0,
    val nextId: Int = 1,
    val turn: Int = 0,
    val lanes: List<Int> = emptyList(),
    val drifters: List<Drifter> = emptyList(),
    /** Night only: a lantern that is touched becomes a star and stays. */
    val stars: List<Star> = emptyList(),
) {
    /** How many are meant to be up at once. More on a tablet, never a crowd. */
    val crowd: Int get() = if (place == Place.WAND) 3 else (width * height / 41_000f).toInt().coerceIn(5, 14)

    val gift: Drifter? get() = drifters.find { it.kind == Kind.GIFT }

    fun advance(to: Long): Sky {
        if (to <= now) return this
        var sky = this
        while (sky.nextSpawn <= to) {
            val at = max(sky.nextSpawn, sky.now)
            val present = sky.copy(now = at, drifters = sky.drifters.filter { it.isUp(at) })
            val floating = present.drifters.count { it.kind != Kind.GIFT && (place == Place.WAND || it.kind != Kind.DROP) }
            sky = (if (floating < crowd) present.spawn(at, height + 90f) else present).copy(nextSpawn = at + gap())
        }
        return sky.copy(now = to, drifters = sky.drifters.filter { it.isUp(to) })
    }

    /** One finger comes down at a place. The nearest thing within reach pops. A miss changes nothing. */
    fun touch(px: Float, py: Float): Touched {
        fun away(it: Drifter) = hypot(it.xAt(now) - px, it.yAt(now) - py)
        val hit = drifters.filter { away(it) <= it.reach }.minByOrNull { away(it) - it.r } ?: return Touched(this, null)
        return Touched(pop(hit), hit)
    }

    fun pop(hit: Drifter): Sky {
        if (drifters.none { it.id == hit.id }) return this
        val hx = hit.xAt(now)
        val hy = hit.yAt(now)
        // The sky never stays empty: a pop calls the next one sooner.
        var sky = copy(drifters = drifters.filter { it.id != hit.id }, nextSpawn = min(nextSpawn, now + 450))
        if (hit.kind == Kind.BUBBLE) sky = sky.split(hit, hx, hy)
        if (hit.kind == Kind.LANTERN) sky = sky.copy(stars = (stars + Star(hx / width, hy / height, 0.6f + hit.r / 90f)).takeLast(MOST_STARS))
        return sky
    }

    /** The wand: a bubble grows for as long as the finger stays, from 28dp to 84dp. */
    fun blow(px: Float, py: Float, radius: Float): Sky {
        if (drifters.size >= MOST) return this
        val d = Dice(dice)
        val r = radius.coerceIn(SMALLEST, LARGEST)
        val made = Drifter(
            nextId, Kind.DROP, now, px, py, r, (24f + 900f / r) * rules.pace.factor, d.between(8f, 18f), d.between(0.7f, 1.3f),
            d.between(0f, 6.2f), d.below(HUES), kickX = d.between(-14f, 14f), kickY = -6f,
        )
        return copy(drifters = drifters + made, nextId = nextId + 1, dice = d.state)
    }

    /** A bubble with a sticker inside. There is never more than one, and it comes back if it floats away. */
    fun offer(sticker: Sticker): Sky {
        if (gift != null) return this
        val d = Dice(dice)
        val r = GIFT_SIZE
        val x = d.between(r + 8f, max(r + 9f, width - r - 8f))
        val made = Drifter(nextId, Kind.GIFT, now, x, height + r, r, 40f * rules.pace.factor, min(26f, width / 16f), 0.7f, 0f, d.below(HUES), sticker = sticker)
        return copy(drifters = drifters + made, nextId = nextId + 1, dice = d.state)
    }

    /** The phone was turned, or the window changed. Everything keeps its relative place and floats on. */
    fun resize(w: Float, h: Float): Sky {
        if (w <= 0f || h <= 0f || (w == width && h == height)) return this
        val moved = drifters.map {
            it.copy(
                born = now, wind = 0f, kickX = 0f, kickY = 0f, lean = it.lean + it.beat * (now - it.born) / 1000f,
                x = (it.xAt(now) / width * w).coerceIn(min(it.r, w / 2), max(w - it.r, w / 2)), y = it.yAt(now) / height * h,
            )
        }
        return copy(width = w, height = h, drifters = moved, lanes = emptyList())
    }

    private fun Drifter.isUp(at: Long) = yAt(at) > -(r * 2.4f)

    private fun gap(): Long = ((height + 180f) / (58f * rules.pace.factor) / crowd * 1000f).toLong().coerceIn(500L, 4000L)

    private fun split(from: Drifter, hx: Float, hy: Float): Sky {
        if (drifters.size + 3 > MOST) return this
        val d = Dice(dice)
        val made = List(3) { i ->
            val r = max(SMALLEST, from.r * d.between(0.46f, 0.6f))
            val kickX = (i - 1) * from.r * 1.15f + d.between(-8f, 8f)
            Drifter(
                nextId + i, Kind.DROP, now, hx, hy, r, d.between(34f, 52f) * rules.pace.factor, d.between(6f, 16f), d.between(0.8f, 1.4f),
                d.between(0f, 6.2f), (from.hue + i + 1) % HUES,
                // Small ones stay on the screen, so that they can be reached.
                kickX = kickX.coerceIn(min(0f, r - hx), max(0f, width - r - hx)), kickY = if (i == 1) -from.r * 0.95f else from.r * 0.2f,
            )
        }
        return copy(drifters = drifters + made, nextId = nextId + 3, dice = d.state)
    }

    private fun spawn(at: Long, y: Float): Sky {
        val d = Dice(dice)
        val kind = when (place) {
            Place.BALLOONS -> Kind.BALLOON
            Place.BUBBLES -> Kind.BUBBLE
            Place.WAND -> Kind.DROP
            Place.LETTERS -> Kind.LETTER
            Place.NUMBERS -> Kind.NUMBER
            Place.SHAPES -> Kind.SHAPE
            Place.NIGHT -> Kind.LANTERN
        }
        val learning = kind == Kind.LETTER || kind == Kind.NUMBER || kind == Kind.SHAPE
        val r = when {
            learning -> 54f
            kind == Kind.BUBBLE -> d.between(48f, 70f)
            kind == Kind.LANTERN -> d.between(38f, 48f)
            kind == Kind.DROP -> d.between(34f, 52f)
            else -> d.between(46f, 56f)
        }
        // Lanes keep them apart. The last two lanes are left alone where there is room.
        val count = max(2, (width / (2 * r + 14f)).toInt())
        val open = (0 until count).filter { it !in lanes.takeLast(min(2, count - 1)) }
        val lane = open[d.below(open.size)]
        val step = width / count
        val slack = max(0f, step / 2 - r)
        val sway = min(if (kind == Kind.BUBBLE || kind == Kind.DROP) 20f else 13f, slack + 6f)
        val lean = d.between(0f, 6.2f)
        val edge = min(r + sway, width / 2)
        // It swings round the middle of its lane, and the whole swing stays on the screen.
        val x = (step * (lane + 0.5f) + d.between(-0.5f, 0.5f) * slack).coerceIn(edge, width - edge) + sway * sin(lean)
        val speed = when {
            learning -> 52f
            kind == Kind.BUBBLE -> d.between(34f, 48f)
            kind == Kind.LANTERN -> d.between(26f, 36f)
            else -> d.between(48f, 68f)
        }
        val figure = when (kind) {
            Kind.LETTER -> turn % 26
            Kind.NUMBER -> turn % rules.upTo.coerceIn(1, 20) + 1
            Kind.SHAPE -> turn * 4 % Figure.entries.size
            Kind.BALLOON -> if (turn % 3 == 2) 1 + d.below(BalloonForm.entries.size - 1) else 0
            else -> 0
        }
        val made = Drifter(
            nextId, kind, at, x, y, r, speed * rules.pace.factor, sway, d.between(0.6f, 1.1f), lean,
            // Neighbours never share a colour.
            turn * 3 % HUES, figure,
            // What comes up at the very left is carried past the button in the top corner, so nothing hides behind it.
            wind = if (place == Place.WAND || x - r > CORNER) 0f else ((CORNER + r - x) * speed * rules.pace.factor / max(120f, y - CORNER_LOW)).coerceAtMost(MOST_WIND),
        )
        return copy(drifters = drifters + made, nextId = nextId + 1, turn = turn + 1, dice = d.state, lanes = (lanes + lane).takeLast(2))
    }

    companion object {
        const val HUES = 7
        const val SMALLEST = 28f
        const val LARGEST = 84f
        const val GIFT_SIZE = 62f
        /** The button in the top corner: how far it reaches from the left, and how far down. */
        const val CORNER = 88f
        const val CORNER_LOW = 150f
        const val MOST_WIND = 16f
        const val MOST = 40
        const val MOST_STARS = 60

        /** A sky that is already full when it opens, so there is something to touch at once. */
        fun open(place: Place, seed: Long, width: Float, height: Float, rules: Rules = Rules()): Sky {
            var sky = Sky(place, width, height, rules, dice = seed)
            val n = sky.crowd
            for (i in 0 until n) sky = sky.spawn(0, height * (0.24f + 0.62f * (i + 0.5f) / n))
            return sky.copy(nextSpawn = sky.gap())
        }
    }
}

/** The shapes in the shapes sky. The order is the order of the words in the app. */
enum class Figure { CIRCLE, SQUARE, TRIANGLE, STAR, HEART, DIAMOND, OVAL, HEXAGON, CRESCENT }

enum class BalloonForm { ROUND, LONG, HEART, STAR, BEAR }
