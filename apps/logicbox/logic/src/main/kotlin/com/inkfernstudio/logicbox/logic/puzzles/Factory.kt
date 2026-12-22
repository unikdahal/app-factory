package com.inkfernstudio.logicbox.logic.puzzles

import kotlin.random.Random

fun generate(
    kind: Kind,
    n: Int,
    level: Int,
    seed: Long,
    mix: Boolean = false,
    check: () -> Unit = {},
): Puzzle {
    require(n in kind.sizes && level in 0..2)
    val rng = Random(seed)
    val board = MutableList(n * n) { 2 }
    val walls = MutableList(n * n) { -1 }
    val sides = MutableList<List<Int>>(4 * n) { emptyList() }
    val marks = MutableList(n * n) { 0 }
    val base = Puzzle(kind, n, board, walls, sides, seed, marks, mix)
    val order = board.indices.shuffled(rng)
    when (kind) {
        Kind.TENTS -> {
            for (i in order) {
                if (walls[i] >= 0 || around(n, i, true).any { board[it] == 1 }) continue
                val tree =
                    around(n, i).filter { walls[it] < 0 && board[it] != 1 }.randomOrNull(rng)
                        ?: continue
                board[i] = 1
                walls[tree] = 10
            }
        }
        Kind.LIGHTS -> {
            order.take(n * n / 4).forEach { walls[it] = 9 }
            for (i in order) if (walls[i] < 0 && rays(base, i).none { board[it] == 1 }) board[i] = 1
            for (i in order) if (walls[i] >= 0) walls[i] = around(n, i).count { board[it] == 1 }
        }
        Kind.TOWERS,
        Kind.SUDOKU,
        Kind.FUTOSHIKI,
        Kind.DOTS,
        Kind.SANDWICH -> {
            val digits = (1..n).shuffled(rng)
            val cols = (0 until n).toList()
            val xs =
                if (kind == Kind.SUDOKU)
                    cols.chunked(n / 2).shuffled(rng).flatMap { it.shuffled(rng) }
                else cols.shuffled(rng)
            val ys =
                if (kind == Kind.SUDOKU) cols.chunked(2).shuffled(rng).flatMap { it.shuffled(rng) }
                else cols.shuffled(rng)
            for (i in order) {
                val y = ys[i / n]
                val shift = if (kind == Kind.SUDOKU) y / 2 + (y % 2) * (n / 2) else y
                board[i] = digits[(xs[i % n] + shift) % n]
            }
        }
        Kind.PICTURE -> order.take(n * n / 2).forEach { board[it] = 1 }
        Kind.BINARY -> {
            val pattern = if (n == 4) "1122121221212211" else "112122112212221121121122212211221211"
            val flip = rng.nextBoolean()
            val swap = rng.nextBoolean()
            for (i in order) {
                val v = pattern[if (flip) i % n * n + i / n else i].digitToInt()
                board[i] = if (swap) 3 - v else v
            }
        }
        Kind.MINES -> {
            order.take(n * n / 4).forEach { board[it] = 1 }
            for (i in order) if (
                board[i] == 2 && around(n, i, true).any { board[it] == 1 } && rng.nextInt(4) != 0
            )
                walls[i] = around(n, i, true).count { board[it] == 1 }
        }
        Kind.STARS,
        Kind.QUEENS -> {
            val xs = (0 until n).toList()
            val perm = permutation(xs.shuffled(rng), kind == Kind.QUEENS)
            perm.forEachIndexed { y, x -> board[y * n + x] = 1 }
        }
        else -> construct(kind, n, board, walls, marks, rng)
    }
    if (kind == Kind.FUTOSHIKI || kind == Kind.DOTS) {
        for (i in order) if (i % n != n - 1) {
            val a = board[i]
            val b = board[i + 1]
            marks[i] =
                if (kind == Kind.DOTS) {
                    if (kotlin.math.abs(a - b) == 1) 1 else 0
                } else if (a > b) 1 else 2
        }
    }
    for (j in 0 until 2 * n) {
        val values = line(n, j).map { board[it] }
        if (kind == Kind.TOWERS || mix) {
            sides[j] = listOf(visible(values))
            sides[j + 2 * n] = listOf(visible(values.reversed()))
        }
        when (kind) {
            Kind.SANDWICH -> sides[j] = listOf(sandwich(values))
            Kind.KAKURASU ->
                sides[j] = listOf(values.indices.sumOf { if (values[it] == 1) it + 1 else 0 })
            Kind.MAGNETS -> {
                sides[j] = listOf(values.count { it == 1 })
                sides[j + 2 * n] = listOf(values.count { it == 2 })
            }
            Kind.TENTS -> sides[j] = listOf(values.count { it == 1 })
            Kind.PICTURE -> sides[j] = runs(values)
            else -> Unit
        }
    }
    kotlin.check(valid(base, board))
    var result = base
    val open = order.filter { walls[it] < 0 && !(kind == Kind.RECTANGLES && marks[it] > 0) }
    val target = listOf(maxOf(2, open.size / 3), open.size * 2 / 3, open.size)[level]
    var removed = 0
    for (i in open.shuffled(rng)) {
        check()
        val trial = result.copy(fixed = result.fixed.toMutableList().apply { this[i] = 0 })
        if (solve(trial, if (level == 2) 420 else 220, check).count == 1) {
            result = trial
            removed++
        }
        if (removed >= target) break
    }
    return result
}
