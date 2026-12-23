package com.inkfernstudio.streettospace.logic

import kotlinx.serialization.Serializable

@Serializable
data class Boost(val times: Double, val until: Long, val name: String)

/** A choice whose consequence comes back later. */
@Serializable
data class Later(val card: Int, val at: Long)

@Serializable
data class Holding(val units: Double = 0.0, val paid: Double = 0.0)

@Serializable
data class Day(val number: Long = -1, val done: List<Int> = listOf(0, 0, 0), val claimed: List<Boolean> = listOf(false, false, false), val read: Boolean = false)

@Serializable
data class Counts(
    val taps: Long = 0, val levels: Long = 0, val cards: Int = 0, val parcels: Int = 0, val deals: Int = 0, val rushes: Int = 0,
    val bestDeal: Double = 1.0, val shareProfit: Double = 0.0, val trades: Int = 0, val longestAway: Long = 0, val kindest: Int = 0, val coldest: Int = 0, val starts: Int = 0,
    val gold: Int = 0, val bestRow: Int = 0, val doubles: Int = 0, val powers: Int = 0, val duels: Int = 0,
)

@Serializable
data class Entry(val at: Long, val text: String)

/** Somebody who ran the family before you, for the wall. */
@Serializable
data class Ancestor(val name: String, val face: Int, val gift: Gift?, val place: Int, val earned: Double, val stars: Int, val from: Long, val to: Long)

@Serializable
data class Manner(val sound: Boolean = true, val music: Boolean = true, val touch: Boolean = true, val calm: Boolean = false, /** 0 follows the clock, 1 is always day, 2 always night. */ val sky: Int = 0, val longNumbers: Boolean = false)

/** Everything there is to know about one family. Never changed in place. */
@Serializable
data class Empire(
    val clock: Long,
    val seed: Long,
    val born: Long = clock,
    val money: Double = 0.0,
    /** Earned by the person running it now. */
    val earned: Double = 0.0,
    /** Earned by the whole family. */
    val total: Double = 0.0,
    val levels: List<Int> = List(BUSINESSES) { 0 },
    val managers: Map<Int, Skill> = emptyMap(),
    val ideas: Set<Int> = emptySet(),
    /** How many landmarks are bought. The next place opens with each. */
    val landmarks: Int = 0,
    val deal: Deal? = null,
    /** An owner who walked out comes back at this time. */
    val dealRest: Long = 0,
    val boosts: List<Boost> = emptyList(),
    /** From -50, feared, to 50, loved. */
    val name: Int = 0,
    val card: Int? = null,
    val cardDue: Long = 0,
    val later: List<Later> = emptyList(),
    val seen: List<Int> = emptyList(),
    val shares: List<Holding> = List(COMPANIES.size) { Holding() },
    val day: Day = Day(),
    val home: Int = 0,
    val treasures: Set<Int> = emptySet(),
    val leader: String = "You",
    val face: Int = 0,
    val gift: Gift? = null,
    val generation: Int = 1,
    /** Stars the family has earned in all, and how many are spent. */
    val stars: Int = 0,
    val spent: Int = 0,
    val perks: Map<Perk, Int> = emptyMap(),
    val awards: Set<Int> = emptySet(),
    val goal: Int = 0,
    val told: Set<Int> = emptySet(),
    val book: List<Entry> = emptyList(),
    val family: List<Ancestor> = emptyList(),
    val counts: Counts = Counts(),
    val manner: Manner = Manner(),
    /** Copies of each business card. */
    val cards: List<Int> = List(BUSINESSES) { 0 },
    val crates: Int = 0,
    val bigCrates: Int = 0,
    val opened: Int = 0,
    val powers: Map<Power, Long> = emptyMap(),
    val duel: Duel? = null,
    val duelDue: Long = 0,
    val quest: Quest? = null,
    val quests: Int = 0,
) {
    /** The furthest place that is open. */
    val place: Int get() = landmarks.coerceAtMost(PLACES - 1)
    val won: Boolean get() = landmarks >= PLACES
    fun perk(p: Perk) = perks[p] ?: 0
    fun owned(place: Int) = Catalog.inPlace(place).count { levels[it.id] > 0 }
    val allLevels: Int get() = levels.sum()

    companion object {
        fun new(now: Long, seed: Long) = Empire(clock = now, seed = seed, cardDue = now + 150_000)
    }
}

/** The same numbers in always give the same number out. From 0 up to 1. */
fun chance(vararg parts: Long): Double {
    var h = -0x61c8864680b583ebL
    for (p in parts) {
        h = (h xor p) * -0x40a7b892e31b1a47L
        h = h xor (h ushr 31)
        h *= -0x6b2fb644ecceee15L
        h = h xor (h ushr 29)
    }
    return (h ushr 11).toDouble() / (1L shl 53)
}
