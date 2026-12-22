package com.inkfernstudio.familybingo.logic

import kotlinx.serialization.Serializable

/** What one finished game leaves behind: a motif on the family's own cloth. */
@Serializable
data class Stitch(
    val seed: Long,
    val kind: Kind,
    val day: Long,
    val calls: Int,
    val flowers: Int,
    val winners: List<String>,
    val prizes: List<Prize> = emptyList(),
    val daily: Boolean = false,
)

/** A small folk motif, nine by nine, the same from every side. 0 is bare cloth, 1 to 3 are threads. */
object Motif {
    const val SIZE = 9

    fun of(seed: Long): List<Int> {
        val chance = Chance(mix(seed, 23))
        val centre = SIZE / 2
        // One eighth is chosen, the rest is mirrored. Keys are distances from the middle, the larger one first.
        val eighth = HashMap<Pair<Int, Int>, Int>()
        for (far in 0..centre) for (near in 0..far) {
            val likely = when {
                far == 0 -> 100
                far == centre && near == centre -> 25
                near == 0 || near == far -> 74
                else -> 46
            }
            eighth[far to near] = if (chance.below(100) < likely) 1 + chance.below(3) else 0
        }
        // An arm from the middle to the edge holds every motif together.
        val arm = 1 + chance.below(3)
        val diagonal = chance.below(2) == 0
        for (d in 1 until centre) eighth[d to if (diagonal) d else 0] = arm
        return List(SIZE * SIZE) { i ->
            val a = kotlin.math.abs(i / SIZE - centre)
            val b = kotlin.math.abs(i % SIZE - centre)
            eighth.getValue(maxOf(a, b) to minOf(a, b))
        }
    }
}

@Serializable enum class Ink(val games: Int) { BRICK(0), INDIGO(0), MARIGOLD(2), LEAF(5), PLUM(10) }

@Serializable enum class Mark(val games: Int) { DAB(0), FLOWER(1), STAR(4), LEAF(8), HEART(14) }

@Serializable enum class Linen(val games: Int) { INDIGO(0), BRICK(3), FOREST(7), PLUM(15) }

@Serializable
data class Settings(
    val sound: Boolean = true,
    /** Off: the table stays quiet when the person's own music is on. */
    val overMusic: Boolean = false,
    val touch: Boolean = true,
    val voice: Boolean = true,
    val verses: Boolean = true,
    /** A language tag such as "ne" for the phone's voice. Empty for the phone's own language. */
    val language: String = "",
    /** Seconds between two numbers. 0 waits for a tap. */
    val seconds: Int = 7,
    val callerSeconds: Int = 0,
    val help: Boolean = true,
    val stampForMe: Boolean = false,
    val ink: Ink = Ink.BRICK,
    val mark: Mark = Mark.DAB,
    val linen: Linen = Linen.INDIGO,
    val rivals: Int = 3,
    val pace: Pace = Pace.STEADY,
    val each: Int = 1,
    val names: List<String> = emptyList(),
    val people: Int = 2,
    val prizes75: List<Prize> = Prize.usual(Kind.SEVENTY_FIVE),
    val prizes90: List<Prize> = Prize.usual(Kind.NINETY),
) {
    fun prizes(kind: Kind): List<Prize> = if (kind == Kind.SEVENTY_FIVE) prizes75 else prizes90

    /** Adds or drops a prize. The one that ends the game always stays. */
    fun toggle(prize: Prize): Settings {
        if (prize.last) return this
        val now = prizes(prize.kind)
        val next = Prize.of(prize.kind).filter { if (it == prize) it !in now else it in now }
        return if (prize.kind == Kind.SEVENTY_FIVE) copy(prizes75 = next) else copy(prizes90 = next)
    }
}

/** Everything the app remembers, in one file. */
@Serializable
data class Evening(
    val version: Int = 1,
    val rounds: Map<Kind, Round> = emptyMap(),
    val passed: Round? = null,
    val calling: Calling? = null,
    val hand: Hand? = null,
    val stitches: List<Stitch> = emptyList(),
    val won: Set<Prize> = emptySet(),
    val taught: Set<Kind> = emptySet(),
    val settings: Settings = Settings(),
) {
    /** A finished round goes onto the cloth, once. [day] counts from 1 January 1970. */
    fun sew(round: Round, day: Long): Evening {
        if (!round.finished || stitches.any { it.seed == round.seed && it.kind == round.kind }) return this
        val people = round.seats.indices.filter { round.seats[it].pace == null }
        val best = round.seats.indices.maxOf { round.flowers(it) }
        val mine = people.flatMap { seat -> round.wins.filter { seat in it.seats }.map { it.prize } }.distinct()
        val stitch = Stitch(
            round.seed, round.kind, day, round.called, people.sumOf { round.flowers(it) },
            round.seats.indices.filter { best > 0 && round.flowers(it) == best }.map { round.seats[it].name }, mine, round.daily != null,
        )
        return copy(stitches = stitches + stitch, won = won + mine)
    }

    val games: Int get() = stitches.size

    fun sewnToday(day: Long): Stitch? = stitches.find { it.daily && it.day == day }
}

object Daily {
    /** Everyone who opens the app on the same day gets the same table. */
    fun seed(day: Long): Long = mix(day, 2026)

    /** The two games take turns. */
    fun kind(day: Long): Kind = if (day % 2 == 0L) Kind.NINETY else Kind.SEVENTY_FIVE
}
