package com.inkfernstudio.ludosnakes.logic

import kotlinx.serialization.Serializable

/** Which roll lets a piece leave its courtyard. */
enum class Leave { SIX, SIX_OR_ONE, ANY }

/** What happens to a piece that is landed on. */
enum class Capture { YARD, START, OFF }

/** What a third six in a row does. */
enum class ThirdSix { NOTHING, LOSE_TURN }

/** The house rules. Each one is chosen on its own and explained where it is chosen. */
@Serializable
data class LudoRules(
    val pieces: Int = 4,
    val leave: Leave = Leave.SIX,
    val startOut: Int = 0,
    val sixAgain: Boolean = true,
    val thirdSix: ThirdSix = ThirdSix.LOSE_TURN,
    val capture: Capture = Capture.YARD,
    val captureAgain: Boolean = true,
    val homeAgain: Boolean = true,
    val stars: Boolean = true,
    val blocks: Boolean = false,
    val exactHome: Boolean = true,
    val captureFirst: Boolean = false,
    val playOn: Boolean = false,
) {
    init {
        require(pieces in 1..4) { "one to four pieces" }
        require(startOut in 0..pieces) { "can't start more pieces than there are" }
    }

    /** Without captures nobody could ever earn the way home. */
    val mustCapture: Boolean get() = captureFirst && capture != Capture.OFF

    companion object {
        val CLASSIC = LudoRules()
        val QUICK = LudoRules(pieces = 2, leave = Leave.SIX_OR_ONE, startOut = 1, exactHome = false)
        val GENTLE = LudoRules(leave = Leave.SIX_OR_ONE, startOut = 1, capture = Capture.OFF, exactHome = false, playOn = true, thirdSix = ThirdSix.NOTHING)
        val OLD_HOUSE = LudoRules(blocks = true, captureFirst = true, playOn = true)
        val PRESETS = listOf(CLASSIC, QUICK, GENTLE, OLD_HOUSE)
    }
}

/**
 * Where a piece is, counted from its own start square:
 * -1 in the courtyard, 0 to 50 on the road, 51 to 55 on its own way home, 56 home.
 * 57 is the one road square between the turning and its start. A piece crosses it only when it has to go round again.
 */
object Spot {
    const val YARD = -1
    const val START = 0
    const val TURNING = 50
    const val HOME = 56
    const val ROUND = 57
    const val ROAD = 52

    fun onRoad(step: Int): Boolean = step in 0..TURNING || step == ROUND

    /** The square on the shared road, or null when the piece isn't on it. */
    fun square(colour: Int, step: Int): Int? = when {
        step == ROUND -> (colour * 13 + 51) % ROAD
        step in 0..TURNING -> (colour * 13 + step) % ROAD
        else -> null
    }

    fun next(step: Int, mayEnter: Boolean): Int = when {
        step == TURNING && !mayEnter -> ROUND
        step == ROUND -> START
        else -> step + 1
    }

    /** Start squares are 0, 13, 26 and 39. The stars are eight further on. */
    fun isStart(square: Int): Boolean = square % 13 == 0
    fun isStar(square: Int): Boolean = square % 13 == 8

    /** How far a piece has come, for comparing. */
    fun progress(step: Int): Int = if (step == ROUND) 0 else step + 1
}

/** One player's pieces. [colour] is 0 to 3 and says which corner is theirs. */
@Serializable
data class LudoSide(val colour: Int, val steps: List<Int>, val captured: Boolean = false) {
    val done: Boolean get() = steps.all { it == Spot.HOME }
    val home: Int get() = steps.count { it == Spot.HOME }
    val progress: Int get() = steps.sumOf { Spot.progress(it) }
}

/**
 * A whole ludo position. [turn] points into [sides]. [die] is the roll waiting to be played, or null when the next thing
 * to do is roll. It never changes in place: [roll] and [move] give a new one and say what happened.
 */
@Serializable
data class Ludo(
    val rules: LudoRules,
    val sides: List<LudoSide>,
    val turn: Int = 0,
    val die: Int? = null,
    val sixes: Int = 0,
    val places: List<Int> = emptyList(),
) {
    val over: Boolean get() = if (rules.playOn) places.size >= sides.size - 1 else places.isNotEmpty()

    /** Pieces that may use the waiting die. */
    val choices: List<Int> get() = die?.let { choices(it) }.orEmpty()

    fun choices(value: Int): List<Int> = sides[turn].steps.indices.filter { path(turn, it, value) != null }

    /** Every spot the piece touches, the last one is where it stops. Null when the move isn't allowed. */
    fun path(side: Int, piece: Int, value: Int): List<Int>? {
        val me = sides[side]
        val from = me.steps[piece]
        if (from == Spot.HOME) return null
        if (from == Spot.YARD) {
            val out = when (rules.leave) {
                Leave.SIX -> value == 6
                Leave.SIX_OR_ONE -> value == 6 || value == 1
                Leave.ANY -> true
            }
            return if (out) listOf(Spot.START) else null
        }
        val mayEnter = !rules.mustCapture || me.captured
        val path = ArrayList<Int>(value)
        var at = from
        repeat(value) {
            if (at == Spot.HOME) return if (rules.exactHome) null else path
            at = Spot.next(at, mayEnter)
            if (rules.blocks && blocked(side, at)) return null
            path += at
        }
        return path
    }

    /** Two pieces of one rival on a road square shut it. A start square is never shut to its own colour. */
    private fun blocked(side: Int, step: Int): Boolean {
        val square = Spot.square(sides[side].colour, step) ?: return false
        if (step == Spot.START) return false
        return sides.indices.any { it != side && it !in places && on(it, square).size >= 2 }
    }

    /** The pieces of a side that stand on a road square. */
    fun on(side: Int, square: Int): List<Int> =
        sides[side].steps.indices.filter { Spot.square(sides[side].colour, sides[side].steps[it]) == square }

    fun isSafe(square: Int): Boolean = Spot.isStart(square) || (rules.stars && Spot.isStar(square))

    /** Takes in a roll. When nothing can move, the turn passes at once. */
    fun roll(value: Int): Pair<Ludo, List<Event>> {
        check(!over) { "the game is over" }
        check(die == null) { "a roll is waiting to be played" }
        require(value in 1..6)
        val events = mutableListOf<Event>(Event.Rolled(turn, value))
        val run = if (value == 6) sixes + 1 else 0
        if (run == 3 && rules.thirdSix == ThirdSix.LOSE_TURN) {
            events += Event.ThreeSixes(turn)
            return pass() to events
        }
        if (choices(value).isEmpty()) {
            events += Event.Stuck(turn)
            // A six still earns its extra roll, or a piece one step from home would be punished for good luck.
            if (value == 6 && rules.sixAgain) {
                events += Event.Again(turn, Why.SIX)
                return copy(sixes = run) to events
            }
            return pass() to events
        }
        return copy(die = value, sixes = run) to events
    }

    /** Plays the waiting die with one piece. */
    fun move(piece: Int): Pair<Ludo, List<Event>> {
        val value = checkNotNull(die) { "roll first" }
        val path = requireNotNull(path(turn, piece, value)) { "piece $piece can't move $value" }
        val events = mutableListOf<Event>()
        val from = sides[turn].steps[piece]
        val to = path.last()
        events += Event.Moved(turn, piece, from, path)
        var next = sides.toMutableList()
        next[turn] = next[turn].copy(steps = next[turn].steps.toMutableList().also { it[piece] = to })

        val square = Spot.square(sides[turn].colour, to)
        var hits = 0
        if (square != null && rules.capture != Capture.OFF && !isSafe(square)) {
            for (other in sides.indices) if (other != turn) for (victim in on(other, square)) {
                val back = if (rules.capture == Capture.START) Spot.START else Spot.YARD
                events += Event.Caught(turn, other, victim, sides[other].steps[victim], back)
                next[other] = next[other].copy(steps = next[other].steps.toMutableList().also { it[victim] = back })
                hits++
            }
        }
        if (hits > 0) next[turn] = next[turn].copy(captured = true)
        if (to == Spot.HOME) events += Event.Home(turn, piece)

        var order = places
        if (next[turn].done) {
            order = order + turn
            events += Event.Finished(turn, order.size)
        }
        val after = copy(sides = next.toList(), die = null, places = order)
        if (after.over) return after to events
        val why = when {
            next[turn].done -> null
            hits > 0 && rules.captureAgain -> Why.CAUGHT
            to == Spot.HOME && rules.homeAgain -> Why.HOME
            value == 6 && rules.sixAgain -> Why.SIX
            else -> null
        }
        if (why != null) {
            events += Event.Again(turn, why)
            return after to events
        }
        return after.pass() to events
    }

    private fun pass(): Ludo {
        var next = turn
        do next = (next + 1) % sides.size while (next in places)
        return copy(turn = next, die = null, sixes = 0)
    }

    /** Everyone in the order they finished, then the rest by how far they came. */
    fun ranking(): List<Int> = places + sides.indices.filter { it !in places }.sortedByDescending { sides[it].progress }

    companion object {
        /** Two players sit opposite each other, so that both have the same way to go. */
        fun corners(players: Int): List<Int> = when (players) {
            2 -> listOf(0, 2)
            3 -> listOf(0, 1, 2)
            4 -> listOf(0, 1, 2, 3)
            else -> throw IllegalArgumentException("two to four players")
        }

        fun new(rules: LudoRules, players: Int, first: Int = 0): Ludo {
            val steps = List(rules.pieces) { if (it < rules.startOut) Spot.START else Spot.YARD }
            return Ludo(rules, corners(players).map { LudoSide(it, steps) }, turn = first % players)
        }
    }
}

enum class Why { SIX, CAUGHT, HOME }
