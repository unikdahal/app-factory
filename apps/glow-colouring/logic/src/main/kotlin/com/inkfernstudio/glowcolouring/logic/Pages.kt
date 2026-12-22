package com.inkfernstudio.glowcolouring.logic

import kotlin.math.PI
import kotlin.math.sqrt

enum class World { ANIMALS, VEHICLES, SPACE, GARDEN }

/** How a part of a picture moves once the picture wakes up. */
enum class Motion { STILL, SWAY, BOB, SPIN, FLAP, DRIFT, PULSE }

enum class Ink {
    /** Something a child lights up. */
    REGION,

    /** Scenery behind the picture. It lights up too, but dimmer, so the night stays a night. */
    BACKDROP,

    /** A thin line that belongs to the drawing. */
    WIRE,

    /** Always lit, such as the light in an eye. */
    GLINT,

    /** Always dark, such as the eye itself. */
    SHADE,
}

/** [region] is the number a fill is saved under, or -1 when the shape can't be filled. */
class Shape(val ink: Ink, val outline: Outline, val region: Int)

/** Shapes that move together, drawn from the first to the last. */
class Part(val motion: Motion, val pivot: Spot, val shapes: List<Shape>)

class Page(val id: String, val world: World, val parts: List<Part>) {
    val shapes: List<Shape> = parts.flatMap { it.shapes }
    val regions: List<Shape> = shapes.filter { it.region >= 0 }

    /** The region on top at this place. Shapes drawn later cover the ones before. */
    fun top(x: Float, y: Float): Int =
        regions.lastOrNull { it.outline.contains(x, y) }?.region ?: -1

    /** How much of each region can be seen, in page units squared. */
    val seen: IntArray by lazy {
        val count = IntArray(regions.size)
        var y = GRID / 2
        while (y < SIZE) {
            var x = GRID / 2
            while (x < SIZE) {
                val region = top(x, y)
                if (region >= 0) count[region] += (GRID * GRID).toInt()
                x += GRID
            }
            y += GRID
        }
        count
    }

    /** A good place for the first touch: on the largest shape that isn't scenery, as near its middle as it can be seen. */
    val start: Spot by lazy {
        val main = regions.filter { it.ink == Ink.REGION }.maxBy { seen[it.region] }
        val middle = main.outline.box.middle
        var best = middle
        var far = Float.MAX_VALUE
        for (x in 20 until SIZE.toInt() step 20) for (y in 20 until SIZE.toInt() step 20) {
            val dx = x - middle.x
            val dy = y - middle.y
            // Room for a finger around it, not only a sliver between two other shapes.
            val clear = listOf(0f to 0f, 45f to 0f, -45f to 0f, 0f to 45f, 0f to -45f).all { (a, b) -> top(x + a, y + b) == main.region }
            if (clear && dx * dx + dy * dy < far) {
                far = dx * dx + dy * dy
                best = Spot(x.toFloat(), y.toFloat())
            }
        }
        best
    }

    /** How far outside its edge each region may answer: just enough to become as big as a finger. */
    private val room: FloatArray by lazy {
        FloatArray(regions.size) { (FINGER / 2 + 4 - sqrt(seen[it] / PI.toFloat())).coerceIn(0f, PAD) }
    }

    private fun roomy(region: Int) = regions[region].ink == Ink.BACKDROP || seen[region] > ROOMY

    /**
     * The region a finger means. A small shape also answers a little outside its own edge, because a child's
     * finger covers it. It never takes that room from another small shape, only from a large one.
     */
    fun touched(x: Float, y: Float): Int {
        val exact = top(x, y)
        if (exact >= 0 && !roomy(exact)) return exact
        var best = exact
        var gap = 0f
        for (shape in regions) {
            if (shape.region == exact || roomy(shape.region)) continue
            val box = shape.outline.box
            if (x < box.left - PAD || x > box.right + PAD || y < box.top - PAD || y > box.bottom + PAD) continue
            // Only when it lies in front: a covered edge is no place to aim at.
            if (exact >= 0 && shape.region < exact) continue
            val left = room[shape.region] - shape.outline.distance(x, y)
            if (left > gap) {
                gap = left
                best = shape.region
            }
        }
        return best
    }

    companion object {
        const val SIZE = 1000f

        /** 56 dp on a phone that is 411 dp wide, where a page fills the width. */
        const val FINGER = 136f

        private const val PAD = 38f
        private const val ROOMY = 26_000
        private const val GRID = 20f
    }
}

class PageKit {
    private val parts = ArrayList<Part>()
    private var shapes = ArrayList<Shape>()
    private var motion = Motion.STILL
    private var pivot = Spot(500f, 500f)
    private var count = 0

    /** Everything that follows belongs to a part that moves like this. */
    fun move(motion: Motion, x: Number = 500, y: Number = 500) {
        close()
        this.motion = motion
        pivot = Spot(x.toFloat(), y.toFloat())
    }

    fun still() = move(Motion.STILL)

    fun fill(vararg outlines: Outline) = outlines.forEach { shapes += Shape(Ink.REGION, it, count++) }

    fun back(vararg outlines: Outline) = outlines.forEach { shapes += Shape(Ink.BACKDROP, it, count++) }

    /** The same shape on both sides, two regions. */
    fun both(outline: Outline) = fill(outline, outline.mirrored())

    fun wire(vararg outlines: Outline) = outlines.forEach { shapes += Shape(Ink.WIRE, it, -1) }

    fun glint(vararg outlines: Outline) = outlines.forEach { shapes += Shape(Ink.GLINT, it, -1) }

    fun shade(vararg outlines: Outline) = outlines.forEach { shapes += Shape(Ink.SHADE, it, -1) }

    fun eye(x: Number, y: Number, r: Number) {
        val cx = x.toFloat()
        val cy = y.toFloat()
        val size = r.toFloat()
        shade(oval(cx, cy, size, size * 1.12f))
        glint(oval(cx - size * .28f, cy - size * .38f, size * .34f), oval(cx + size * .34f, cy + size * .36f, size * .16f))
    }

    fun eyes(x1: Number, x2: Number, y: Number, r: Number) {
        eye(x1, y, r)
        eye(x2, y, r)
    }

    /** The whole sky. It runs far past the picture, so that any screen is filled to its edges. */
    fun sky() = back(slab(EDGE, EDGE, WIDE, WIDE))

    /** Ground with a skyline through these heights, from x = -800 to 1800. */
    fun ground(skyline: String) = back(
        Outline(
            curve(skyline).tracks.map { track ->
                val first = track.start
                val last = track.bends.last()
                fun to(ax: Float, ay: Float, bx: Float, by: Float) = Bend(ax, ay, bx, by, bx, by)
                val low = EDGE + WIDE
                Track(
                    first,
                    track.bends + to(last.x, last.y, last.x, low) + to(last.x, low, first.x, low) + to(first.x, low, first.x, first.y),
                    closed = true,
                )
            },
        ),
    )

    fun build(id: String, world: World): Page {
        close()
        return Page(id, world, parts.toList())
    }

    private fun close() {
        if (shapes.isNotEmpty()) parts += Part(motion, pivot, shapes)
        shapes = ArrayList()
    }

    private companion object {
        const val EDGE = -800f
        const val WIDE = 2600f
    }
}

fun page(id: String, world: World, draw: PageKit.() -> Unit): Page = PageKit().apply(draw).build(id, world)

object PageBook {
    val all: List<Page> by lazy { animalPages() + wheelPages() + spacePages() + gardenPages() }

    fun of(world: World): List<Page> = all.filter { it.world == world }

    fun find(id: String): Page? = all.find { it.id == id }
}
