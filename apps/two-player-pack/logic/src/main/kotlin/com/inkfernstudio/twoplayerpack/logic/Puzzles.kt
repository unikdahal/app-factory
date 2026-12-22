package com.inkfernstudio.twoplayerpack.logic

import kotlin.random.Random

/** Four in a row: Ember to play and win in two, with only one first move that works. */
data class Puzzle(val number: Int, val first: Side, val moves: List<Int>, val answer: Int) {
    fun position(): Position = replay(Game.FOUR, 7, first, moves)
}

object Puzzles {
    const val COUNT = 60

    /** The same number always gives the same puzzle. Later ones have fuller boards. */
    fun get(number: Int): Puzzle {
        require(number in 1..COUNT)
        val random = Random(number * 7717L)
        val stones = 8 + (number - 1) / 6 * 2
        while (true) {
            val first = if (stones % 2 == 0) Side.EMBER else Side.INDIGO
            var at: Position = Four(7, first)
            while (!at.over && at.moves.size < stones) at = at.play(natural(at, random))
            if (at.over) continue
            val answers = at.legal().filter { winsInTwo(at, it) }
            if (answers.size == 1 && at.legal().none { at.play(it).winner != null }) return Puzzle(number, first, at.moves, answers[0])
        }
    }

    /** After [move], whatever comes back, there is a winning stone. */
    fun winsInTwo(position: Position, move: Int): Boolean {
        val after = position.play(move)
        if (after.over) return false
        return after.legal().all { reply ->
            val answer = after.play(reply)
            !answer.over && answer.legal().any { answer.play(it).winner == position.turn }
        }
    }

    /** The reply that makes the solver look: it blocks if it can. */
    fun reply(position: Position): Int {
        val free = position.legal()
        return free.firstOrNull { wouldComplete(position as Four, it, position.turn.other) } ?: free.first()
    }

    private fun natural(p: Position, random: Random): Int {
        val free = p.legal()
        free.firstOrNull { wouldComplete(p as Four, it, p.turn) }?.let { return it }
        free.firstOrNull { wouldComplete(p as Four, it, p.turn.other) }?.let { return it }
        return List(2) { free.random(random) }.minBy { kotlin.math.abs(it - 3) }
    }

    private fun wouldComplete(p: Four, column: Int, side: Side): Boolean {
        val stones = (if (side == Side.EMBER) p.ember else p.indigo) or (1L shl (column * p.columns + p.height(column)))
        return Four.masks(p.columns).any { stones and it == it }
    }
}
