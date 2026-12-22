package com.inkfernstudio.truckhousebuilder.logic

import kotlinx.serialization.Serializable
import kotlin.math.hypot

enum class Truck { DIGGER, TIPPER, MIXER, CRANE, FIRE, TOW, ROLLER, VAN }

enum class Driver { BEAR, FOX, RABBIT, CAT, FROG, CHICK }

enum class Badge { NONE, STAR, HEART, BOLT, FLOWER, MOON, LEAF, DROP, SMILE }

/** How one truck looks. Numbers point into the paper drawer and wrap around, so an old save can never break. */
@Serializable
data class Livery(val paper: Int = 0, val trim: Int = 1, val driver: Driver = Driver.BEAR, val badge: Badge = Badge.STAR)

/** Where a piece belongs. [fits] is shared by pieces that can swap places, such as the wheels. */
data class Slot(val id: String, val fits: String, val x: Float, val y: Float, val reach: Float)

/** Putting something together piece by piece. There is no wrong move: a piece that finds no place stays loose. */
data class Assembly(val slots: List<Slot>, val placed: Set<String> = emptySet()) {
    val done get() = slots.all { it.id in placed }
    val left get() = slots.filter { it.id !in placed }

    /** The slot a loose piece would click into when it is let go at this place, or null. */
    fun slotFor(piece: String, x: Float, y: Float): Slot? {
        val fits = slots.firstOrNull { it.id == piece }?.fits ?: return null
        return left.filter { it.fits == fits && hypot(it.x - x, it.y - y) <= it.reach }.minByOrNull { hypot(it.x - x, it.y - y) }
    }

    /** The place a piece flies to by itself when it is only tapped. */
    fun homeFor(piece: String): Slot? {
        val fits = slots.firstOrNull { it.id == piece }?.fits ?: return null
        return left.firstOrNull { it.id == piece } ?: left.firstOrNull { it.fits == fits }
    }

    /**
     * Fills [slot] with [piece]. When two wheels swap, the slot of the one that was used stays open, so the
     * pieces still loose always match the places still open.
     */
    fun place(piece: String, slot: String): Assembly {
        val from = slots.firstOrNull { it.id == piece } ?: return this
        val to = left.firstOrNull { it.id == slot } ?: return this
        return if (from.fits == to.fits) copy(placed = placed + to.id) else this
    }
}
