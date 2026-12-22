package com.inkfernstudio.ludosnakes.logic

import kotlinx.serialization.Serializable

/** What a roll does that is too big for the last square. */
enum class Finish { WAIT, BOUNCE, ANY }

/** What happens when two players share a square. */
enum class Meet { SHARE, BUMP }

@Serializable
data class SnakeRules(
    val finish: Finish = Finish.WAIT,
    val sixAgain: Boolean = true,
    val thirdSix: ThirdSix = ThirdSix.LOSE_TURN,
    val sixToStart: Boolean = false,
    val pickOne: Boolean = false,
    val meet: Meet = Meet.SHARE,
    val kindSnakes: Boolean = false,
    val playOn: Boolean = false,
) {
    companion object {
        val CLASSIC = SnakeRules()
        val QUICK = SnakeRules(finish = Finish.ANY)
        val GENTLE = SnakeRules(finish = Finish.ANY, kindSnakes = true, playOn = true, thirdSix = ThirdSix.NOTHING)
        val THINKING = SnakeRules(finish = Finish.BOUNCE, pickOne = true, meet = Meet.BUMP)
        val PRESETS = listOf(CLASSIC, QUICK, GENTLE, THINKING)
    }
}

/** A board: [side] squares wide and high, and where its ladders and snakes lead. */
class Hill(val id: String, val side: Int, val ladders: Map<Int, Int>, val snakes: Map<Int, Int>) {
    val last: Int = side * side

    /** Column and row of a square, both from the bottom left. Rows run left to right and back again. */
    fun cell(square: Int): Pair<Int, Int> {
        require(square in 1..last)
        val row = (square - 1) / side
        val column = (square - 1) % side
        return (if (row % 2 == 0) column else side - 1 - column) to row
    }

    companion object {
        val ALL = listOf(
            // The long way up: nine ladders, ten snakes.
            Hill(
                "OLD_ROAD", 10,
                mapOf(2 to 23, 8 to 30, 15 to 44, 21 to 42, 28 to 74, 36 to 57, 51 to 67, 71 to 92, 78 to 98),
                mapOf(17 to 6, 33 to 12, 48 to 27, 54 to 34, 63 to 41, 69 to 49, 87 to 24, 91 to 72, 95 to 76, 99 to 61),
            ),
            // More ladders than snakes, and short snakes.
            Hill(
                "GARDEN", 8,
                mapOf(3 to 14, 9 to 24, 19 to 36, 27 to 43, 33 to 49, 45 to 60),
                mapOf(22 to 11, 40 to 25, 54 to 38, 62 to 47),
            ),
            // Many snakes.
            Hill(
                "MONSOON", 10,
                mapOf(4 to 25, 13 to 46, 20 to 41, 40 to 59, 43 to 77, 62 to 81, 74 to 93),
                mapOf(18 to 5, 30 to 9, 39 to 22, 52 to 31, 57 to 36, 65 to 44, 70 to 50, 85 to 63, 89 to 48, 94 to 66, 97 to 78, 99 to 80),
            ),
            // Five minutes.
            Hill(
                "QUICK_HILL", 6,
                mapOf(3 to 16, 11 to 23, 20 to 33),
                mapOf(14 to 4, 26 to 9, 34 to 22),
            ),
        )

        fun of(id: String): Hill = ALL.firstOrNull { it.id == id } ?: ALL.first()
    }
}

/** A whole snakes and ladders position. Square 0 is beside the board. [dice] holds the rolls waiting for a choice. */
@Serializable
data class Climb(
    val rules: SnakeRules,
    val hill: String,
    val squares: List<Int>,
    val turn: Int = 0,
    val dice: List<Int> = emptyList(),
    val sixes: Int = 0,
    val places: List<Int> = emptyList(),
) {
    private val board: Hill get() = Hill.of(hill)
    val over: Boolean get() = if (rules.playOn) places.size >= squares.size - 1 else places.isNotEmpty()

    /** Takes in one die, or two when the table plays "roll two, pick one". */
    fun roll(first: Int, second: Int? = null): Pair<Climb, List<Event>> {
        check(!over) { "the game is over" }
        check(dice.isEmpty()) { "a roll is waiting to be played" }
        require(first in 1..6 && (second == null || second in 1..6))
        require(rules.pickOne == (second != null)) { "this table rolls ${if (rules.pickOne) "two dice" else "one die"}" }
        val rolled = Event.Rolled(turn, first, second)
        if (second != null && second != first) return copy(dice = listOf(first, second)) to listOf(rolled)
        val (next, events) = walk(first)
        return next to listOf(rolled) + events
    }

    /** Picks one of the waiting dice. */
    fun pick(value: Int): Pair<Climb, List<Event>> {
        require(value in dice) { "$value wasn't rolled" }
        return copy(dice = emptyList()).walk(value)
    }

    /** Where a roll would end, for a hint and for the phone's choice. */
    fun landing(value: Int): Int {
        val path = steps(squares[turn], value)
        val stop = path.lastOrNull() ?: return squares[turn]
        return board.ladders[stop] ?: board.snakes[stop]?.let { slide(stop, it) } ?: stop
    }

    private fun slide(from: Int, tail: Int): Int = if (rules.kindSnakes) from - (from - tail + 1) / 2 else tail

    private fun steps(from: Int, value: Int): List<Int> {
        if (from == 0 && rules.sixToStart && value != 6) return emptyList()
        if (from == 0 && rules.sixToStart) return listOf(1)
        val path = ArrayList<Int>(value)
        var at = from
        var way = 1
        if (from + value > board.last && rules.finish == Finish.WAIT) return emptyList()
        repeat(value) {
            if (at == board.last && way == 1) {
                if (rules.finish == Finish.ANY) return path
                way = -1
            }
            at += way
            path += at
        }
        return path
    }

    private fun walk(value: Int): Pair<Climb, List<Event>> {
        val events = mutableListOf<Event>()
        val run = if (value == 6) sixes + 1 else 0
        if (run == 3 && rules.thirdSix == ThirdSix.LOSE_TURN) {
            events += Event.ThreeSixes(turn)
            return pass() to events
        }
        val from = squares[turn]
        val path = steps(from, value)
        val now = squares.toMutableList()
        if (path.isEmpty()) {
            events += if (from == 0) Event.Stuck(turn) else Event.Waited(turn, board.last - from)
        } else {
            events += Event.Walked(turn, path)
            var at = path.last()
            // One ladder or snake at a time: the end of one is never the start of another, a test sees to that.
            board.ladders[at]?.let {
                events += Event.Climbed(turn, at, it)
                at = it
            } ?: board.snakes[at]?.let {
                val stop = slide(at, it)
                events += Event.Slid(turn, at, stop)
                at = stop
            }
            now[turn] = at
            if (rules.meet == Meet.BUMP && at != board.last) {
                for (other in now.indices) if (other != turn && now[other] == at) {
                    val back = maxOf(0, at - BUMP)
                    events += Event.Bumped(turn, other, at, back)
                    now[other] = back
                }
            }
        }
        var order = places
        if (now[turn] == board.last) {
            order = order + turn
            events += Event.Finished(turn, order.size)
        }
        val after = copy(squares = now.toList(), dice = emptyList(), sixes = run, places = order)
        if (after.over) return after to events
        if (value == 6 && rules.sixAgain && turn !in order) {
            events += Event.Again(turn, Why.SIX)
            return after to events
        }
        return after.pass() to events
    }

    private fun pass(): Climb {
        var next = turn
        do next = (next + 1) % squares.size while (next in places)
        return copy(turn = next, dice = emptyList(), sixes = 0)
    }

    fun ranking(): List<Int> = places + squares.indices.filter { it !in places }.sortedByDescending { squares[it] }

    companion object {
        /** How many squares a bump costs. The piece doesn't ride a ladder or a snake from there. */
        const val BUMP = 5

        fun new(rules: SnakeRules, hill: String, players: Int, first: Int = 0): Climb {
            require(players in 2..4) { "two to four players" }
            return Climb(rules, Hill.of(hill).id, List(players) { 0 }, turn = first % players)
        }
    }
}
