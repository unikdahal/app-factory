package com.inkfernstudio.truckhousebuilder.logic

import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

enum class Season { SPRING, SUMMER, AUTUMN, WINTER }

/** Small paper things to spot along the road. */
enum class Find { KITE, BALLOON, SNAIL, MUSHROOM, ACORN, BOAT, BUTTERFLY, TEAPOT, ROCKET, FISH, CROWN, PEAR }

enum class Scenery { TREE, CRITTER, HOUSE, MILL, PLANT }

/** Something beside the road. [kind] picks one of its versions. */
data class Prop(val what: Scenery, val x: Float, val kind: Int, val depth: Float)

data class Job(val x: Float, val presses: Int)

data class Found(val find: Find, val x: Float, val y: Float)

/** One drive. The same seed and truck always give the same road. */
data class Trip(
    val seed: Int,
    val season: Season,
    val jobs: List<Job>,
    val puddles: List<Float>,
    val finds: List<Found>,
    val props: List<Prop>,
    val length: Float,
) {
    /** How high the road is at a place. Flat where there is work to do, and at both ends. */
    fun road(x: Float): Float {
        val raw = sin(x / 210f + seed % 7) * 17f + sin(x / 93f + seed % 5) * 6f
        val flat = (jobs.map { it.x } + 0f + length).minOf { abs(it - x) }
        return raw * ((flat - 230f) / 260f).coerceIn(0f, 1f)
    }

    companion object {
        const val JOBS = 3

        fun of(seed: Int, truck: Truck): Trip {
            val r = Random(seed * 31 + truck.ordinal)
            val presses = if (truck == Truck.TOW || truck == Truck.VAN) 1 else 3
            val jobs = List(JOBS) { Job(1250f + it * 1450f + r.nextInt(-90, 90), presses) }
            val length = 1250f + JOBS * 1450f
            val puddles = List(JOBS) { jobs[it].x - 620f + r.nextInt(-60, 60) }
            val order = Find.entries.shuffled(r)
            val finds = List(2) { Found(order[it], jobs[it].x + 560f + r.nextInt(-50, 50), 250f + r.nextInt(0, 60)) }
            val props = ArrayList<Prop>()
            var x = -300f
            while (x < length + 700) {
                val roll = r.nextInt(100)
                val what = when {
                    roll < 52 -> Scenery.TREE
                    roll < 68 -> Scenery.CRITTER
                    roll < 76 -> Scenery.HOUSE
                    roll < 81 -> Scenery.MILL
                    else -> Scenery.PLANT
                }
                // Nothing stands in front of or right behind the work, on either end of the truck.
                if (jobs.none { x > it.x - 240f && x < it.x + 640f }) props.add(Prop(what, x, r.nextInt(1000), r.nextFloat()))
                x += when (what) { Scenery.HOUSE -> 250f; Scenery.MILL -> 190f; else -> 95f + r.nextInt(80) }
            }
            return Trip(seed, Season.entries[seed.mod(Season.entries.size)], jobs, puddles, finds, props, length)
        }
    }
}

/** What has happened on a drive so far. */
data class Drive(val trip: Trip, val x: Float = 0f, val speed: Float = 0f, val done: Map<Int, Int> = emptyMap(), val splashed: Set<Int> = emptySet(), val found: Set<Find> = emptySet()) {
    val home get() = x >= trip.length

    /** The unfinished job the truck is standing at. */
    val job: Int? get() = trip.jobs.indices.firstOrNull { abs(trip.jobs[it].x - x) < 6f && !finished(it) }

    fun finished(i: Int) = (done[i] ?: 0) >= trip.jobs[i].presses

    fun progress(i: Int) = (done[i] ?: 0) / trip.jobs[i].presses.toFloat()

    fun work(): Drive = job?.let { copy(done = done + (it to (done[it] ?: 0) + 1)) } ?: this

    /** Drives for [dt] seconds. The truck stops by itself at a job, and never rolls past the end. */
    fun step(dt: Float, go: Boolean, leaving: Int?): Drive {
        val goal = if (go) TOP_SPEED else 0f
        val v = if (go) (speed + 420f * dt).coerceAtMost(goal) else (speed - 640f * dt).coerceAtLeast(0f)
        val stop = trip.jobs.indices.filter { it != leaving && !finished(it) && trip.jobs[it].x >= x - 0.5f }.minOfOrNull { trip.jobs[it].x }
        val end = minOf(trip.length, stop ?: trip.length)
        val gap = end - x
        // Slows down in time, as a careful driver does.
        val safe = minOf(v, 40f + gap * 2.2f)
        val next = minOf(x + safe * dt, end)
        val stopped = next >= end - 0.5f
        return copy(
            x = if (stopped) end else next,
            speed = if (stopped) 0f else safe,
            splashed = splashed + trip.puddles.indices.filter { trip.puddles[it] in x..next },
        )
    }

    companion object {
        const val TOP_SPEED = 330f
    }
}
