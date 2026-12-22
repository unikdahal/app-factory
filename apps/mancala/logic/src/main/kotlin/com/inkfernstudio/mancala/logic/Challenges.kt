package com.inkfernstudio.mancala.logic

import kotlin.random.Random

data class Exercise(val b: Board, val answer: Int, val goal: Int, val difficulty: Int)

fun exercises(check: () -> Unit = {}): List<Exercise> {
    val found = linkedMapOf<List<Int>, Exercise>()
    val random = Random(722)
    repeat(200) {
        var b = Board()
        while (!b.over) {
            check()
            val moves = b.legal()
            if (b.turn == 0 && moves.size >= 3) {
                val scores = moves.associateWith { b.play(it).score(0) - b.score(0) }
                val goal = scores.values.max()
                val answers = moves.filter { scores[it] == goal }
                if (goal >= 2 && answers.size == 1) {
                    val i = answers.first()
                    val rank = 2 * moves.size + b.cups[i] + scores.values.count { it == goal - 1 }
                    found[b.cups] = Exercise(b, i, goal, rank)
                    if (found.size == 200) return found.values.sortedBy { it.difficulty }
                }
            }
            b = b.play(moves.random(random))
        }
    }
    error("Insufficient positions")
}

data class Tip(val index: Int, val played: Int, val best: Int, val cost: Int, val board: Board)

fun coach(m: Match, check: () -> Unit = {}): List<Tip> {
    val tips = mutableListOf<Tip>()
    var b = m.start
    for ((index, i) in m.moves.withIndex()) {
        check()
        val side = b.turn
        if (!m.solo || side == 0) {
            fun margin(next: Board) = next.score(side) - next.score(1 - side)
            val scores =
                b.legal().associateWith { pit ->
                    val next = b.play(pit)
                    val responses = next.legal().map { margin(next.play(it)) }
                    if (responses.isEmpty()) margin(next)
                    else if (next.turn == side) responses.max() else responses.min()
                }
            val best = scores.maxBy { it.value }
            tips.add(Tip(index, i, best.key, best.value - scores.getValue(i), b))
        }
        b = b.play(i)
    }
    return tips.sortedByDescending { it.cost }.take(2)
}

fun strength(id: Int) = listOf(0, 1, 2, 2, 3, 3, 4, 4)[id]

private fun duel(a: Int, b: Int, seed: Long, check: () -> Unit): Int {
    var board = Board()
    var turn = 0
    while (!board.over) {
        check()
        val level = strength(if (board.turn == 0) a else b)
        board = board.play(board.pick(level.coerceAtMost(3), seed * 1000 + turn++, check))
    }
    return if (board.winner == 1) b else a
}

// Two contenders play for the last seat. The remaining seven meet the human.
fun draw(seed: Long, check: () -> Unit = {}): List<Int> {
    val ids = (0..7).shuffled(Random(seed))
    return ids.take(6) + duel(ids[6], ids[7], seed, check)
}

fun advance(field: List<Int>, seed: Long, check: () -> Unit = {}): List<Int> {
    require(field.size in listOf(3, 7))
    return field.drop(1).chunked(2).mapIndexed { i, p -> duel(p[0], p[1], seed + i, check) }
}
