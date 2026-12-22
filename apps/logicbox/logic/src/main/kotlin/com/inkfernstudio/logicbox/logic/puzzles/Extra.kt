package com.inkfernstudio.logicbox.logic.puzzles

import kotlin.math.abs
import kotlin.random.Random

val latin = setOf(Kind.SUDOKU, Kind.TOWERS, Kind.FUTOSHIKI, Kind.DOTS, Kind.SANDWICH)

fun sandwich(row: List<Int>): Int {
    val a = row.indexOf(1)
    val b = row.indexOf(row.size)
    return row.subList(minOf(a, b) + 1, maxOf(a, b)).sum()
}

fun weights(row: List<Int>, goal: Int): Boolean {
    val sum = row.indices.sumOf { if (row[it] == 1) it + 1 else 0 }
    return goal in sum..sum + row.indices.sumOf { if (row[it] == 0) it + 1 else 0 }
}

fun permutation(order: List<Int>, queens: Boolean): List<Int> {
    fun search(xs: List<Int>): List<Int>? {
        if (xs.size == order.size) return xs
        for (x in order) if (
            x !in xs &&
                xs.indices.none {
                    (queens || it == xs.lastIndex) && abs(xs[it] - x) == xs.size - it
                }
        ) {
            search(xs + x)?.let {
                return it
            }
        }
        return null
    }
    return requireNotNull(search(emptyList()))
}

fun groups(n: Int, c: List<Int>, target: Int): List<List<Int>> {
    val seen = BooleanArray(c.size)
    return buildList {
        for (i in c.indices) if (c[i] == target && !seen[i]) {
            val region = mutableListOf(i)
            seen[i] = true
            var j = 0
            while (j < region.size) for (k in around(n, region[j++])) if (
                !seen[k] && c[k] == target
            ) {
                seen[k] = true
                region.add(k)
            }
            add(region)
        }
    }
}

private fun sight(n: Int, c: List<Int>, i: Int): Int {
    var total = 1
    for (step in listOf(-1, 1, -n, n)) {
        var j = i + step
        while (j in c.indices && c[j] == 2 && (abs(step) > 1 || i / n == j / n)) {
            total++
            j += step
        }
    }
    return total
}

private fun boxes(n: Int) = buildList {
    for (y in 0 until n - 1) for (x in 0 until n - 1) {
        val i = y * n + x
        add(listOf(i, i + 1, i + n, i + n + 1))
    }
}

fun construct(
    k: Kind,
    n: Int,
    c: MutableList<Int>,
    w: MutableList<Int>,
    m: MutableList<Int>,
    rng: Random,
) {
    val order = c.indices.shuffled(rng)
    when (k) {
        Kind.KAKURASU,
        Kind.MOSAIC -> {
            for (i in order.take(n * n / 2)) c[i] = 1
            if (k == Kind.MOSAIC)
                for (i in order.take(n * n * 2 / 3)) m[i] =
                    1 + (around(n, i, true) + i).count { c[it] == 1 }
        }
        Kind.ISLANDS -> {
            c.fill(1)
            // Carve islands out of a connected sea. A checker pattern is a safe fallback.
            for (square in boxes(n).shuffled(rng)) if (square.all { c[it] == 1 }) {
                for (i in square.shuffled(rng)) {
                    c[i] = 2
                    if (groups(n, c, 1).size == 1) break
                    c[i] = 1
                }
            }
            if (boxes(n).any { it.all { j -> c[j] == 1 } })
                for (i in order) c[i] = if (i % n % 2 == 0 && i / n % 2 == 0) 2 else 1
            groups(n, c, 2).forEach { w[it.random(rng)] = it.size }
        }
        Kind.RECTANGLES -> {
            val parts = mutableListOf(c.indices.toList())
            repeat(n - 1) {
                val region = parts.maxBy { it.size }
                parts.remove(region)
                val horizontal =
                    region.first() / n != region.last() / n &&
                        (region.first() % n == region.last() % n || rng.nextBoolean())
                fun axis(i: Int) = if (horizontal) i / n else i % n
                val cut = rng.nextInt(axis(region.first()) + 1, axis(region.last()) + 1)
                val (a, b) = region.partition { axis(it) < cut }
                parts.add(a)
                parts.add(b)
            }
            parts.shuffled(rng).forEachIndexed { id, r ->
                r.forEach { c[it] = id + 1 }
                m[r.random(rng)] = r.size
            }
        }
        Kind.SIGHT,
        Kind.HITORI -> {
            for (i in order.take(n * n / 3)) {
                if (around(n, i).none { c[it] == 1 }) {
                    c[i] = 1
                    if (groups(n, c, 2).size != 1) c[i] = 2
                }
            }
            val digits = (1..n).shuffled(rng)
            for (i in order) {
                if (k == Kind.HITORI) m[i] = digits[(i % n + i / n + if (c[i] == 1) 1 else 0) % n]
                else if (c[i] == 2 && rng.nextBoolean()) w[i] = sight(n, c, i)
            }
        }
        Kind.DOMINO,
        Kind.MAGNETS -> {
            for (i in c.indices step 2) {
                if (k == Kind.DOMINO) {
                    c[i] = 2
                    c[i + 1] = 4
                } else {
                    val first = if ((i / n) % 2 == 0) 1 else 2
                    if (rng.nextInt(4) == 0) {
                        c[i] = 3
                        c[i + 1] = 3
                    } else {
                        c[i] = first
                        c[i + 1] = 3 - first
                    }
                }
            }
            if (k == Kind.DOMINO)
                repeat(n * n) {
                    val i = rng.nextInt(n - 1) * n + 2 * rng.nextInt(n / 2)
                    if (c[i] == 2 && c[i + n] == 2) {
                        c[i] = 3
                        c[i + 1] = 3
                        c[i + n] = 1
                        c[i + n + 1] = 1
                    }
                }
        }
        else -> error("No construction")
    }
}

fun extended(p: Puzzle, c: List<Int>): Boolean {
    val n = p.n
    val full = 0 !in c
    when (p.kind) {
        Kind.FUTOSHIKI,
        Kind.DOTS ->
            for (i in c.indices) if (i % n != n - 1 && c[i] != 0 && c[i + 1] != 0) {
                if (p.kind == Kind.DOTS) {
                    if ((abs(c[i] - c[i + 1]) == 1) != (p.marks[i] == 1)) return false
                } else if ((c[i] > c[i + 1]) != (p.marks[i] == 1)) return false
            }
        Kind.MOSAIC ->
            for (i in c.indices) if (p.marks[i] > 0) {
                val cells = around(n, i, true) + i
                val goal = p.marks[i] - 1
                if (cells.count { c[it] == 1 } > goal || cells.count { c[it] != 2 } < goal)
                    return false
            }
        Kind.ISLANDS -> {
            if (boxes(n).any { it.all { j -> c[j] == 1 } }) return false
            for (r in groups(n, c, 2)) {
                val clues = r.filter { p.walls[it] > 0 }
                if (clues.size > 1 || clues.size == 1 && p.walls[clues.first()] < r.size)
                    return false
                if (full && (clues.size != 1 || p.walls[clues.first()] != r.size)) return false
            }
            if (full && groups(n, c, 1).size != 1) return false
        }
        Kind.RECTANGLES ->
            for (anchor in c.indices) if (p.marks[anchor] > 0) {
                val id = c[anchor]
                if (id == 0) return false
                val cells = c.indices.filter { c[it] == id }
                val top = cells.first() / n
                val bottom = cells.last() / n
                val left = cells.minOf { it % n }
                val right = cells.maxOf { it % n }
                val area = (right - left + 1) * (bottom - top + 1)
                if (area > p.marks[anchor] || full && area != p.marks[anchor]) return false
                for (y in top..bottom) for (x in left..right) if (
                    c[y * n + x] != 0 && c[y * n + x] != id
                )
                    return false
            }
        Kind.QUEENS ->
            for (i in c.indices) if (c[i] == 1)
                for (j in 0 until i) if (c[j] == 1 && abs(i % n - j % n) == i / n - j / n)
                    return false
        Kind.SIGHT,
        Kind.HITORI -> {
            if (c.indices.any { i -> c[i] == 1 && around(n, i).any { c[it] == 1 } }) return false
            if (full && groups(n, c, 2).size != 1) return false
            if (p.kind == Kind.SIGHT)
                for (i in c.indices) if (p.walls[i] >= 0) {
                    val count = sight(n, c, i)
                    if (count > p.walls[i] || full && count != p.walls[i]) return false
                }
        }
        Kind.DOMINO ->
            for (i in c.indices) if (c[i] != 0) {
                val j = i + intArrayOf(0, -n, 1, n, -1)[c[i]]
                if (j !in around(n, i) || c[j] != 0 && c[j] != (c[i] + 1) % 4 + 1) return false
            }
        Kind.MAGNETS ->
            for (i in c.indices) if (c[i] != 0) {
                if (c[i] != 3 && around(n, i).any { c[it] == c[i] }) return false
                val other = c[i xor 1]
                if (other != 0 && other != (if (c[i] == 3) 3 else 3 - c[i])) return false
            }
        else -> Unit
    }
    return true
}
