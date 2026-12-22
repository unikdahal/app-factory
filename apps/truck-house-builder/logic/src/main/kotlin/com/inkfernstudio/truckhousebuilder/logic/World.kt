package com.inkfernstudio.truckhousebuilder.logic

import kotlinx.serialization.Serializable
import kotlin.math.hypot
import kotlin.random.Random

/** A splash of mud. [left] goes from 1 to 0 while it is rubbed off. */
@Serializable
data class Splat(val x: Float, val y: Float, val r: Float, val left: Float = 1f)

/** A part of a truck that mud can stick to. */
data class Zone(val x: Float, val y: Float, val w: Float, val h: Float)

@Serializable
data class TruckBuild(
    val truck: Truck,
    val livery: Livery = Livery(paper = FIRST_PAPER[truck.ordinal], driver = Driver.entries[truck.ordinal % Driver.entries.size]),
    val placed: Set<String> = emptySet(),
    val built: Boolean = false,
    val mud: List<Splat> = emptyList(),
) {
    fun place(piece: String, all: Set<String>): TruckBuild {
        if (piece !in all) return this
        val next = placed + piece
        return copy(placed = next, built = built || next.containsAll(all))
    }

    /** Back to loose pieces, with the same paper and the same driver. */
    fun apart() = copy(placed = emptySet(), built = false)

    /** Driving through a puddle. More than [MOST_MUD] splashes would hide the truck. */
    fun splash(seed: Int, zones: List<Zone> = listOf(Zone(24f, 70f, 290f, 110f)), count: Int = 4): TruckBuild {
        val r = Random(seed)
        val more = List(count) { val z = zones[r.nextInt(zones.size)]; Splat(z.x + r.nextFloat() * z.w, z.y + r.nextFloat() * z.h, 13f + r.nextFloat() * 13f) }
        return copy(mud = (mud + more).takeLast(MOST_MUD))
    }

    /** One rub with the sponge. What is nearly gone goes, so nobody has to hunt for the last dot. */
    fun scrub(x: Float, y: Float, reach: Float = 46f, strength: Float = 0.3f): TruckBuild {
        if (mud.none { hypot(it.x - x, it.y - y) < reach + it.r }) return this
        return copy(
            mud = mud.mapNotNull {
                if (hypot(it.x - x, it.y - y) >= reach + it.r) it
                else (it.left - strength).let { left -> if (left <= 0.12f) null else it.copy(left = left) }
            },
        )
    }

    companion object {
        const val MOST_MUD = 18

        /** A yellow digger, a red fire engine: the colours a child expects, until it chooses others. */
        private val FIRST_PAPER = intArrayOf(1, 4, 2, 3, 0, 6, 10, 5)
    }
}

/** A picture in the album: a copy of what was built, on the day it was built. */
@Serializable
data class Photo(
    val id: Int,
    val truck: Truck? = null,
    val livery: Livery? = null,
    val house: HouseBuild? = null,
    val night: Boolean = false,
    val season: Season = Season.SPRING,
)

@Serializable
data class World(
    val version: Int = 1,
    val trucks: List<TruckBuild> = emptyList(),
    val houses: List<HouseBuild> = emptyList(),
    val photos: List<Photo> = emptyList(),
    val finds: Set<Find> = emptySet(),
    val trips: Int = 0,
    val nextId: Int = 1,
    val sound: Boolean = true,
    val music: Boolean = true,
    val buzz: Boolean = true,
    val calm: Boolean = false,
) {
    fun truck(t: Truck) = trucks.firstOrNull { it.truck == t } ?: TruckBuild(t)

    fun with(b: TruckBuild) = copy(trucks = (trucks.filter { it.truck != b.truck } + b).sortedBy { it.truck })

    fun house(id: Int) = houses.firstOrNull { it.id == id }

    fun with(h: HouseBuild) = copy(houses = if (houses.any { it.id == h.id }) houses.map { if (it.id == h.id) h else it } else houses + h)

    /** Carries on with a house of this kind that isn't finished, or starts one on the next plot. */
    fun start(kind: House): Pair<World, Int> {
        houses.firstOrNull { it.house == kind && !it.finished }?.let { return this to it.id }
        val new = HouseBuild(
            nextId,
            kind,
            look = HouseLook(WALLS[kind.ordinal], ROOFS[kind.ordinal], DOORS[kind.ordinal]),
            resident = Driver.entries[(nextId + 1) % Driver.entries.size],
        )
        val finished = houses.filter { it.finished }
        val room = if (finished.size >= MOST_HOUSES) houses - finished.first() else houses
        return copy(houses = room + new, nextId = nextId + 1) to new.id
    }

    val builtTrucks get() = trucks.filter { it.built }
    /** A house or a truck that was begun and not finished. The town shows it, so nothing is forgotten. */
    val begunHouse get() = houses.lastOrNull { !it.finished && it.dug.isNotEmpty() }
    val begunTruck get() = trucks.lastOrNull { !it.built && it.placed.isNotEmpty() }
    val town get() = houses.filter { it.finished }

    fun snap(photo: Photo): World = copy(photos = (listOf(photo.copy(id = nextId)) + photos).take(MOST_PHOTOS), nextId = nextId + 1)

    fun remove(photo: Int): World = copy(photos = photos.filter { it.id != photo })

    /** Puts a photo back where it was. Doing it twice changes nothing. */
    fun putBack(photo: Photo, index: Int): World {
        if (photos.any { it.id == photo.id }) return this
        return copy(photos = photos.toMutableList().also { it.add(index.coerceIn(0, it.size), photo) })
    }

    companion object {
        const val MOST_HOUSES = 24
        const val MOST_PHOTOS = 120
        private val WALLS = intArrayOf(10, 1, 0, 7, 11, 6)
        private val ROOFS = intArrayOf(0, 2, 3, 0, 5, 4)
        private val DOORS = intArrayOf(2, 0, 1, 2, 0, 1)
    }
}
