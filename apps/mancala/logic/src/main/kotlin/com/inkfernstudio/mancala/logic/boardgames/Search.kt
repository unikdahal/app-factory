package com.inkfernstudio.mancala.logic.boardgames

import kotlin.random.Random

/** Every expanded edge costs one unit. Cancellation never produces a partial answer. */
fun <S> choose(
    state: S,
    depth: Int,
    budget: Int,
    seed: Long,
    actions: (S) -> List<Int>,
    step: (S, Int) -> S,
    ours: (S) -> Boolean,
    score: (S) -> Int,
    check: () -> Unit,
): Int {
    val moves = actions(state).shuffled(Random(seed))
    require(moves.isNotEmpty())
    var left = budget
    fun evaluate(s: S, d: Int, alpha: Int, beta: Int): Int {
        if (d == 0 || left <= 0) return score(s)
        val options = actions(s)
        if (options.isEmpty()) return score(s)
        val maximize = ours(s)
        var a = alpha
        var b = beta
        var best = if (maximize) Int.MIN_VALUE else Int.MAX_VALUE
        for (i in options) {
            if (left-- <= 0) break
            if (left % 32 == 0) check()
            val value = evaluate(step(s, i), d - 1, a, b)
            if (maximize) {
                best = maxOf(best, value)
                a = maxOf(a, best)
            } else {
                best = minOf(best, value)
                b = minOf(b, best)
            }
            if (a >= b) break
        }
        return best
    }
    var best = moves.first()
    for (d in 1..depth) {
        var high = Int.MIN_VALUE
        var pick = best
        for (i in moves) {
            check()
            val v = evaluate(step(state, i), d - 1, high, Int.MAX_VALUE)
            if (v > high) {
                high = v
                pick = i
            }
        }
        if (left <= 0) break
        best = pick
    }
    return best
}
