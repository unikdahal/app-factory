package com.inkfernstudio.logicbox.logic.puzzles

import kotlinx.serialization.Serializable

enum class Kind(val numbers: Boolean = false, val even: Boolean = false) {
    TENTS,
    LIGHTS,
    TOWERS(true),
    PICTURE,
    BINARY(even = true),
    MINES,
    SUDOKU(true, true),
    STARS,
    FUTOSHIKI(true),
    DOTS(true),
    SANDWICH(true),
    KAKURASU,
    MOSAIC,
    ISLANDS,
    RECTANGLES(true),
    QUEENS,
    HITORI,
    DOMINO(true, true),
    MAGNETS(true, true),
    SIGHT;

    val sizes
        get() = if (even) listOf(4, 6) else listOf(4, 5, 6)
}

@Serializable
data class Puzzle(
    val kind: Kind,
    val n: Int,
    val fixed: List<Int>,
    val walls: List<Int> = List(n * n) { -1 },
    val side: List<List<Int>> = List(n * 4) { emptyList() },
    val seed: Long = 0,
    val marks: List<Int> = emptyList(),
    val mix: Boolean = false,
) {
    val max
        get() =
            when (kind) {
                Kind.DOMINO -> 4
                Kind.MAGNETS -> 3
                else -> if (kind.numbers) n else 2
            }
}

fun around(n: Int, i: Int, diagonal: Boolean = false): List<Int> {
    val result = ArrayList<Int>(8)
    for (dy in -1..1) for (dx in -1..1) {
        if (dx == 0 && dy == 0 || !diagonal && dx * dy != 0) continue
        val x = i % n + dx
        val y = i / n + dy
        if (x in 0 until n && y in 0 until n) result.add(y * n + x)
    }
    return result
}

fun visible(line: List<Int>): Int {
    var top = 0
    var total = 0
    for (i in line) if (i > top) {
        total++
        top = i
    }
    return total
}

fun runs(line: List<Int>): List<Int> {
    var count = 0
    val out = mutableListOf<Int>()
    for (i in line + 2) if (i == 1) count++
    else if (count > 0) {
        out.add(count)
        count = 0
    }
    return out.ifEmpty { listOf(0) }
}

fun balanced(line: List<Int>) =
    line.count { it == 1 } <= line.size / 2 &&
        line.count { it == 2 } <= line.size / 2 &&
        (2 until line.size).none {
            line[it] != 0 && line[it] == line[it - 1] && line[it] == line[it - 2]
        }

fun line(n: Int, k: Int) = List(n) { if (k < n) k * n + it else it * n + k - n }

fun rays(p: Puzzle, i: Int): List<Int> {
    val n = p.n
    val result = mutableListOf<Int>()
    for (step in listOf(-n, -1, 1, n)) {
        var j = i + step
        while (
            j in p.walls.indices && (kotlin.math.abs(step) != 1 || j / n == i / n) && p.walls[j] < 0
        ) {
            result.add(j)
            j += step
        }
    }
    return result
}

private fun possible(line: List<Int>, goal: Int) =
    line.count { it == 1 } <= goal && line.count { it == 0 || it == 1 } >= goal

private fun unique(line: List<Int>): Boolean {
    var used = 0
    for (v in line) if (v != 0) {
        val mask = 1 shl v
        if (used and mask != 0) return false
        used = used or mask
    }
    return true
}

private fun paired(p: Puzzle, c: List<Int>): Boolean {
    val owner = IntArray(c.size) { -1 }
    fun augment(tree: Int, seen: MutableSet<Int>): Boolean {
        for (i in around(p.n, tree)) if (c[i] == 1 && seen.add(i)) {
            if (owner[i] < 0 || augment(owner[i], seen)) {
                owner[i] = tree
                return true
            }
        }
        return false
    }
    return p.walls.indices.filter { p.walls[it] >= 0 }.all { augment(it, mutableSetOf()) } &&
        c.count { it == 1 } == p.walls.count { it >= 0 }
}

fun valid(p: Puzzle, c: List<Int>): Boolean {
    val n = p.n
    if (
        n !in p.kind.sizes ||
            c.size != n * n ||
            p.walls.size != c.size ||
            p.fixed.size != c.size ||
            p.side.size != 4 * n
    )
        return false
    if (
        c.indices.any {
            c[it] !in 0..p.max ||
                p.fixed[it] != 0 && c[it] != p.fixed[it] ||
                p.walls[it] >= 0 && c[it] != 2
        }
    )
        return false
    val k = p.kind
    val seen = mutableSetOf<List<Int>>()
    for (j in 0 until 2 * n) {
        if (j == n) seen.clear()
        val row = line(n, j).map { c[it] }
        if (k in latin && !unique(row)) return false
        if (k == Kind.TOWERS || p.mix)
            if (
                0 !in row &&
                    (visible(row) != p.side[j].firstOrNull() ||
                        visible(row.reversed()) != p.side[j + 2 * n].firstOrNull())
            )
                return false
        when (k) {
            Kind.SANDWICH -> if (0 !in row && sandwich(row) != p.side[j].first()) return false
            Kind.KAKURASU -> if (!weights(row, p.side[j].first())) return false
            Kind.MAGNETS ->
                if (
                    !possible(row, p.side[j].first()) ||
                        !possible(
                            row.map { if (it == 2) 1 else if (it == 0) 0 else 2 },
                            p.side[j + 2 * n].first(),
                        )
                )
                    return false
            Kind.HITORI ->
                if (!unique(line(n, j).map { if (c[it] == 2) p.marks[it] else 0 })) return false
            Kind.PICTURE -> if (0 !in row && runs(row) != p.side[j]) return false
            Kind.TENTS -> if (!possible(row, p.side[j].firstOrNull() ?: return false)) return false
            Kind.STARS,
            Kind.QUEENS -> if (!possible(row, 1)) return false
            Kind.BINARY -> if (!balanced(row) || 0 !in row && !seen.add(row)) return false
            else -> Unit
        }
    }
    when (k) {
        Kind.SUDOKU ->
            for (y in 0 until n step 2) for (x in 0 until n step n / 2) {
                if (!unique(List(n) { c[(y + it / (n / 2)) * n + x + it % (n / 2)] })) return false
            }
        Kind.TENTS,
        Kind.STARS,
        Kind.QUEENS -> {
            for (i in c.indices) if (c[i] == 1) {
                if (around(n, i, true).any { c[it] == 1 }) return false
                if (k == Kind.TENTS && around(n, i).none { p.walls[it] >= 0 }) return false
            }
            if (k == Kind.TENTS && 0 !in c && !paired(p, c)) return false
        }
        Kind.MINES,
        Kind.LIGHTS ->
            for (i in c.indices) {
                if (
                    p.walls[i] in 0..8 &&
                        !possible(around(n, i, k == Kind.MINES).map { c[it] }, p.walls[i])
                )
                    return false
                if (k == Kind.LIGHTS && p.walls[i] < 0) {
                    val ray = rays(p, i)
                    if (c[i] == 1 && ray.any { c[it] == 1 }) return false
                    if (c[i] == 2 && ray.none { c[it] != 2 }) return false
                }
            }
        else -> Unit
    }
    return extended(p, c)
}
