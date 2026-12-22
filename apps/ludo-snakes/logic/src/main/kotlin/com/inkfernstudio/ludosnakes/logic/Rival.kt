package com.inkfernstudio.ludosnakes.logic

import kotlinx.serialization.Serializable

/**
 * How well a phone player chooses. It sees the same board and the same roll as everyone else, never a coming roll, and
 * it has no say in the dice.
 */
@Serializable
enum class Skill { GENTLE, STEADY, SHARP }

/** Why a move is a good one, for the hint. */
enum class Reason { CATCH, HOME, LEAVE, SAFE, ESCAPE, AHEAD, CLIMB, AVOID }

object Rival {
    /** The piece a phone player moves. [key] makes whims repeatable: the same game and key give the same choice. */
    fun choose(game: Ludo, skill: Skill, key: String): Int {
        val options = game.choices
        check(options.isNotEmpty()) { "nothing to choose" }
        if (options.size == 1) return options.first()
        if (skill == Skill.GENTLE) {
            // Plays along without hunting: it only catches a piece when it has no other move.
            val kind = options.filter { piece -> game.move(piece).second.none { it is Event.Caught } }.ifEmpty { options }
            return kind[whim("$key|gentle", kind.size)]
        }
        return options.maxBy { value(game, it, careful = skill == Skill.SHARP) }
    }

    fun pick(game: Climb, skill: Skill, key: String): Int {
        val options = game.dice
        check(options.isNotEmpty()) { "nothing to choose" }
        return when (skill) {
            Skill.GENTLE -> options[whim("$key|gentle", options.size)]
            // Looks at the first square only, so it can walk on to a snake.
            Skill.STEADY -> if (whim("$key|steady", 3) == 0) options.max() else options.maxBy { game.landing(it) }
            Skill.SHARP -> options.maxBy { worth(game, it) }
        }
    }

    private fun worth(game: Climb, die: Int): Double {
        val at = game.landing(die)
        val hill = Hill.of(game.hill)
        if (at == hill.last) return 1e6
        // What the next roll is worth from there, over all six faces.
        val ahead = (1..6).sumOf { next -> (at + next).let { hill.ladders[it] ?: hill.snakes[it] ?: minOf(it, hill.last) } } / 6.0
        val bump = if (game.rules.meet == Meet.BUMP && game.squares.withIndex().any { (i, s) -> i != game.turn && s == at }) 5 else 0
        return at * .5 + ahead * .5 + bump + if (die == 6 && game.rules.sixAgain) 3.5 else 0.0
    }

    private fun value(game: Ludo, piece: Int, careful: Boolean): Double {
        val me = game.turn
        val (next, events) = game.move(piece)
        var score = 0.0
        val from = game.sides[me].steps[piece]
        val to = next.sides[me].steps[piece]
        if (next.over) return 1e6
        for (event in events) when (event) {
            is Event.Caught -> score += 14 + Spot.progress(event.from) + if (game.rules.mustCapture && !game.sides[me].captured) 24 else 0
            is Event.Home -> score += 18
            is Event.Again -> score += 4
            else -> Unit
        }
        if (from == Spot.YARD) score += 13
        if (to > Spot.TURNING && to < Spot.HOME && Spot.onRoad(from)) score += 8
        if (!careful) return score + Spot.progress(to) * .15
        score += (Spot.progress(to) - Spot.progress(from)) * .4
        score -= risk(next, me) - risk(game, me)
        if (game.rules.blocks) Spot.square(game.sides[me].colour, to)?.let { if (next.on(me, it).size == 2) score += 5 }
        // A piece just behind somebody is worth having.
        score += threat(next, me) * .35
        return score
    }

    /** What the side expects to lose before its next turn: for each piece, the chance of being caught times its journey. */
    fun risk(game: Ludo, side: Int): Double {
        if (game.rules.capture == Capture.OFF) return 0.0
        val mine = game.sides[side]
        return mine.steps.sumOf { step ->
            val square = Spot.square(mine.colour, step)
            if (square == null || game.isSafe(square)) 0.0 else chance(game, side, square) * (Spot.progress(step) + 6)
        }
    }

    /** The chance that one roll by each rival catches a piece on [square]. */
    fun chance(game: Ludo, side: Int, square: Int): Double {
        var safe = 1.0
        for (other in game.sides.indices) if (other != side && other !in game.places) {
            val hits = (1..6).count { die ->
                game.sides[other].steps.indices.any { piece ->
                    game.path(other, piece, die)?.last()?.let { Spot.square(game.sides[other].colour, it) } == square
                }
            }
            safe *= 1 - hits / 6.0
        }
        return 1 - safe
    }

    private fun threat(game: Ludo, side: Int): Double {
        if (game.rules.capture == Capture.OFF) return 0.0
        return game.sides.indices.filter { it != side }.sumOf { other ->
            game.sides[other].steps.sumOf { step ->
                val square = Spot.square(game.sides[other].colour, step)
                if (square == null || game.isSafe(square)) {
                    0.0
                } else {
                    val hits = (1..6).count { die ->
                        game.sides[side].steps.indices.any { piece ->
                            game.path(side, piece, die)?.last()?.let { Spot.square(game.sides[side].colour, it) } == square
                        }
                    }
                    hits / 6.0 * Spot.progress(step)
                }
            }
        }
    }

    /** The careful choice, with the one reason that a person would give for it. */
    fun hint(game: Ludo): Pair<Int, Reason> {
        val piece = choose(game, Skill.SHARP, "hint")
        val me = game.turn
        val (next, events) = game.move(piece)
        val from = game.sides[me].steps[piece]
        val reason = when {
            events.any { it is Event.Caught } -> Reason.CATCH
            events.any { it is Event.Home } -> Reason.HOME
            from == Spot.YARD -> Reason.LEAVE
            else -> {
                val before = Spot.square(game.sides[me].colour, from)
                val after = Spot.square(game.sides[me].colour, next.sides[me].steps[piece])
                val was = if (before == null || game.isSafe(before)) 0.0 else chance(game, me, before)
                when {
                    after == null || game.isSafe(after) -> Reason.SAFE
                    was > chance(next, me, after) -> Reason.ESCAPE
                    else -> Reason.AHEAD
                }
            }
        }
        return piece to reason
    }

    fun hint(game: Climb): Pair<Int, Reason> {
        val die = pick(game, Skill.SHARP, "hint")
        val hill = Hill.of(game.hill)
        val here = game.squares[game.turn]
        val reason = when {
            here + die in hill.ladders -> Reason.CLIMB
            game.dice.any { here + it in hill.snakes } -> Reason.AVOID
            else -> Reason.AHEAD
        }
        return die to reason
    }
}
