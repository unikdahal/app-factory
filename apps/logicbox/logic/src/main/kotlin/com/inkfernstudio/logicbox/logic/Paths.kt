package com.inkfernstudio.logicbox.logic

import com.inkfernstudio.logicbox.logic.puzzles.*

fun journey(index: Int, check: () -> Unit = {}): Puzzle {
    require(index in 0..399)
    val kind = Kind.entries[index % 20]
    val n = if (index < 140) 4 else if (index < 280 && !kind.even) 5 else 6
    return generate(
        kind,
        n,
        if (index < 140) 0 else if (index < 280) 1 else 2,
        2000L + index,
        false,
        check,
    )
}

fun weekend(day: Long) = Math.floorDiv(day + 3, 7L)

fun mix(day: Long, check: () -> Unit = {}) = generate(Kind.SUDOKU, 4, 2, weekend(day), true, check)

fun booklet(k: Kind, n: Int, level: Int, seed: Long, check: () -> Unit = {}): List<Session> {
    val pages = linkedMapOf<Puzzle, Session>()
    var index = 0
    while (pages.size < 20 && index < 500) {
        check()
        val p = generate(k, n, level, seed + index++, false, check)
        val proof = solve(p, 12000, check)
        if (proof.count == 1) {
            var board = p
            val random = kotlin.random.Random(seed + index)
            while (board.copy(seed = 0) in pages && board.fixed.count { it == 0 } > 1) {
                val i = board.fixed.indices.filter { board.fixed[it] == 0 }.random(random)
                board = board.edit(i, proof.answer[i])
            }
            pages[board.copy(seed = 0)] = Session(board, proof.answer)
        }
    }
    kotlin.check(pages.size == 20)
    return pages.values.toList()
}

data class Reason(val i: Int, val eliminated: List<Int>, val value: Int, val repair: Boolean)

fun reason(s: Session, check: () -> Unit = {}): Reason {
    val i = s.target()
    require(i in s.cells.indices)
    if (s.errors != 0) return Reason(i, listOf(s.cells[i]), s.answer[i], true)
    val eliminated =
        (1..s.puzzle.max)
            .filter { it != s.answer[i] }
            .onEach { v ->
                val trial = s.puzzle.copy(fixed = s.cells.toMutableList().apply { this[i] = v })
                kotlin.check(solve(trial, 32000, check).count == 0)
            }
    return Reason(i, eliminated, s.answer[i], false)
}

fun Puzzle.edit(i: Int, v: Int): Puzzle {
    if (
        i !in fixed.indices ||
            v !in 0..max ||
            walls[i] >= 0 ||
            kind == Kind.RECTANGLES && marks[i] > 0
    )
        return this
    return copy(fixed = fixed.toMutableList().apply { this[i] = v })
}
