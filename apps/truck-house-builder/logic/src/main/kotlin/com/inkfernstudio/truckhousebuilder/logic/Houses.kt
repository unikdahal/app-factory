package com.inkfernstudio.truckhousebuilder.logic

import kotlinx.serialization.Serializable

enum class House { COTTAGE, TALL, BARN, LIGHTHOUSE, CASTLE, SHOP }

enum class Decor { TREE, PINE, BUSH, TULIPS, SUNFLOWER, FENCE, MAILBOX, BENCH, LAMP, POND, KENNEL, SWING, SNOWMAN, PUMPKIN }

/** Papers of a house. Numbers point into the paper drawer and wrap around. */
@Serializable
data class HouseLook(val wall: Int = 10, val roof: Int = 0, val door: Int = 2)

/** [x] and [y] are the foot of the thing on the plot, see [Garden]. */
@Serializable
data class Planted(val decor: Decor, val x: Float, val y: Float)

/** The steps of building a house, in order. */
enum class Stage { DIG, POUR, BUILD, PAPER, GARDEN, LIGHTS }

object Garden {
    const val LEFT = 0f
    const val RIGHT = 480f
    const val BACK = 432f
    const val FRONT = 520f
    const val MOST = 24

    /** Anything let go over the plot stands on it, even when the finger was in the sky. */
    fun stand(x: Float, y: Float) = x.coerceIn(LEFT + 24, RIGHT - 24) to y.coerceIn(BACK, FRONT)
}

@Serializable
data class HouseBuild(
    val id: Int,
    val house: House,
    val look: HouseLook = HouseLook(),
    val stage: Stage = Stage.DIG,
    val dug: Set<Int> = emptySet(),
    val poured: Float = 0f,
    val placed: Set<String> = emptySet(),
    val garden: List<Planted> = emptyList(),
    val lit: Set<String> = emptySet(),
    val resident: Driver = Driver.RABBIT,
    val finished: Boolean = false,
) {
    fun dig(lump: Int): HouseBuild {
        if (stage != Stage.DIG || lump !in 0 until LUMPS) return this
        val next = copy(dug = dug + lump)
        return if (next.dug.size == LUMPS) next.copy(stage = Stage.POUR) else next
    }

    fun pour(amount: Float): HouseBuild {
        if (stage != Stage.POUR || amount <= 0) return this
        val full = (poured + amount).coerceAtMost(1f)
        return copy(poured = full, stage = if (full >= 1f) Stage.BUILD else stage)
    }

    fun place(part: String, all: Set<String>): HouseBuild {
        if (stage != Stage.BUILD || part !in all) return this
        val next = copy(placed = placed + part)
        return if (next.placed.containsAll(all)) next.copy(stage = Stage.PAPER) else next
    }

    fun next(): HouseBuild = when (stage) {
        Stage.PAPER -> copy(stage = Stage.GARDEN)
        Stage.GARDEN -> copy(stage = Stage.LIGHTS)
        else -> this
    }

    /** When the garden is full, the oldest thing makes room for the new one. A child never hears no. */
    fun plant(decor: Decor, x: Float, y: Float): HouseBuild {
        val (px, py) = Garden.stand(x, y)
        return copy(garden = (garden + Planted(decor, px, py)).takeLast(Garden.MOST))
    }

    fun move(index: Int, x: Float, y: Float): HouseBuild {
        if (index !in garden.indices) return this
        val (px, py) = Garden.stand(x, y)
        return copy(garden = garden.toMutableList().also { it[index] = it[index].copy(x = px, y = py) })
    }

    fun unplant(index: Int): HouseBuild = if (index in garden.indices) copy(garden = garden.filterIndexed { i, _ -> i != index }) else this

    fun toggleLight(window: String): HouseBuild = copy(lit = if (window in lit) lit - window else lit + window)

    companion object {
        const val LUMPS = 4
    }
}
