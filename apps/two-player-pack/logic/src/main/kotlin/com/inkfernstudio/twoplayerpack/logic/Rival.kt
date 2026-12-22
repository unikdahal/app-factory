package com.inkfernstudio.twoplayerpack.logic

import kotlin.random.Random

/**
 * The phone's moves. It sees exactly what a person sees. The same position, level and seed give the same move.
 * Levels: 0 plays for fun, 1 sees threats, 2 plays to win. On 3x3 tic tac toe, level 2 can't be beaten.
 */
object Rival {
    const val LEVELS = 3

    fun move(position: Position, level: Int, seed: Long): Int {
        require(!position.over) { "The game is over" }
        require(level in 0 until LEVELS)
        val random = Random(seed * 31 + position.moves.size)
        return when (position) {
            is TicTacToe -> ticTacToe(position, level, random)
            is Dots -> DotsRival(position).move(level, random)
            is Four -> FourSearch(position).move(level, random)
        }
    }

    private fun ticTacToe(p: TicTacToe, level: Int, random: Random): Int {
        val free = p.legal()
        val win = free.firstOrNull { p.play(it).winner == p.turn }
        if (win != null && (level > 0 || random.nextInt(100) < 60)) return win
        if (level == 0) return free.random(random)
        val search = GridSearch(p)
        val depth = if (level == 1) 1 else when (p.size) {
            3 -> 9
            4 -> 6
            else -> 4
        }
        val block = free.firstOrNull { wouldWin(p, it) }
        if (level == 1 && block != null) return block
        return search.best(depth).random(random)
    }

    private fun wouldWin(p: TicTacToe, move: Int): Boolean =
        TicTacToe.lines(p.size).any { l -> move in l && l.all { it == move || p.cells[it] == p.turn.other } }
}

/** Alpha-beta search for tic tac toe on any size. */
private class GridSearch(p: TicTacToe) {
    private val lines = TicTacToe.lines(p.size)
    private val through = p.cells.indices.map { cell -> lines.filter { cell in it } }
    private val cells = IntArray(p.cells.size) { if (p.cells[it] == null) 0 else if (p.cells[it] == p.turn) 1 else -1 }

    // Cells on more lines first, which finds good moves sooner.
    private val order = cells.indices.sortedByDescending { through[it].size }.toIntArray()

    /** All moves that share the best score. */
    fun best(depth: Int): List<Int> {
        var top = -INFINITY
        val best = mutableListOf<Int>()
        for (move in order) {
            if (cells[move] != 0) continue
            cells[move] = 1
            val score = if (wins(move, 1)) WIN + depth else -search(-1, depth - 1, -INFINITY, -top + 1)
            cells[move] = 0
            if (score > top) best.clear()
            if (score >= top) best += move
            top = maxOf(top, score)
        }
        return best
    }

    private fun wins(move: Int, side: Int) = through[move].any { l -> l.all { cells[it] == side } }

    private fun search(side: Int, depth: Int, low: Int, high: Int): Int {
        if (cells.none { it == 0 }) return 0
        if (depth == 0) return side * value()
        var alpha = low
        for (move in order) {
            if (cells[move] != 0) continue
            cells[move] = side
            val score = if (wins(move, side)) WIN + depth else -search(-side, depth - 1, -high, -alpha)
            cells[move] = 0
            if (score >= high) return score
            if (score > alpha) alpha = score
        }
        return alpha
    }

    private fun value(): Int {
        var total = 0
        for (l in lines) {
            var mine = 0
            var theirs = 0
            for (cell in l) if (cells[cell] == 1) mine++ else if (cells[cell] == -1) theirs++
            if (theirs == 0) total += POWERS[mine] else if (mine == 0) total -= POWERS[theirs]
        }
        return total
    }

    private companion object {
        const val WIN = 100_000
        const val INFINITY = 1_000_000
        val POWERS = intArrayOf(0, 1, 8, 60, 0, 0)
    }
}

/** Four in a row on two bit boards. */
internal class FourSearch(p: Four) {
    private val columns = p.columns
    private val rows = p.rows
    private val masks = Four.masks(columns)
    private val mine = if (p.turn == Side.EMBER) p.ember else p.indigo
    private val theirs = if (p.turn == Side.EMBER) p.indigo else p.ember
    private val heights = IntArray(columns) { p.height(it) }
    private val order = (0 until columns).sortedBy { kotlin.math.abs(2 * it - (columns - 1)) }.toIntArray()
    private var nodes = 0

    fun move(level: Int, random: Random): Int {
        val free = order.filter { heights[it] < rows }
        val win = free.firstOrNull { won(mine or bit(it)) }
        if (win != null && (level > 0 || random.nextInt(100) < 75)) return win
        if (level == 0) {
            val block = free.firstOrNull { won(theirs or bit(it)) }
            if (block != null && random.nextInt(100) < 40) return block
            // The middle is a little likelier, as with a person who is new to the game.
            return List(2) { free.random(random) }.minBy { order.indexOf(it) }
        }
        val limit = if (level == 1) 3 else 14
        val budget = if (level == 1) 20_000 else 400_000
        var best = listOf(free.first())
        for (depth in 1..limit) {
            nodes = 0
            val found = scored(free, depth, budget) ?: break
            val top = found.maxOf { it.second }
            best = found.filter { it.second == top }.map { it.first }
            if (top > SURE || top < -SURE) break
        }
        return if (level == 1) best.random(random) else best.first()
    }

    /** Exact scores for equal best moves, so one can be picked at random. Null when the budget runs out. */
    private fun scored(free: List<Int>, depth: Int, budget: Int): List<Pair<Int, Int>>? {
        var top = -INFINITY
        val found = mutableListOf<Pair<Int, Int>>()
        for (col in free) {
            val bit = bit(col)
            heights[col]++
            val score = if (won(mine or bit)) WIN else -search(theirs, mine or bit, depth - 1, 1, -INFINITY, -top + 1, budget)
            heights[col]--
            if (nodes > budget) return null
            found += col to score
            top = maxOf(top, score)
        }
        return found
    }

    private fun search(me: Long, other: Long, depth: Int, ply: Int, low: Int, high: Int, budget: Int): Int {
        if (++nodes > budget) return 0
        if (heights.all { it == rows }) return 0
        for (col in order) if (heights[col] < rows && won(me or bit(col))) return WIN - ply
        if (depth <= 0) return value(me, other)
        var alpha = low
        for (col in order) {
            if (heights[col] >= rows) continue
            val bit = bit(col)
            heights[col]++
            val score = -search(other, me or bit, depth - 1, ply + 1, -high, -alpha, budget)
            heights[col]--
            if (score >= high) return score
            if (score > alpha) alpha = score
        }
        return alpha
    }

    private fun value(me: Long, other: Long): Int {
        var total = 0
        for (mask in masks) {
            val a = (me and mask).countOneBits()
            val b = (other and mask).countOneBits()
            if (b == 0) total += POWERS[a] else if (a == 0) total -= POWERS[b]
        }
        return total
    }

    private fun bit(col: Int) = 1L shl (col * columns + heights[col])

    private fun won(b: Long): Boolean {
        for (step in intArrayOf(1, columns, columns - 1, columns + 1)) {
            val pairs = b and (b ushr step)
            if (pairs and (pairs ushr (2 * step)) != 0L) return true
        }
        return false
    }

    private companion object {
        const val WIN = 100_000
        const val SURE = 90_000
        const val INFINITY = 1_000_000
        val POWERS = intArrayOf(0, 1, 6, 30, 0)
    }
}

/** Dots and boxes with chains: keeps control by leaving two boxes, and solves the last lines exactly. */
private class DotsRival(p: Dots) {
    private val size = p.size
    private val drawn = BooleanArray(p.lines.size) { p.lines[it] != null }
    private val touching = Array(p.lines.size) { Dots.boxesOf(size, it).toIntArray() }
    private val sides = IntArray(size * size) { box -> Dots.linesOf(size, box).count { drawn[it] } }

    fun move(level: Int, random: Random): Int {
        val free = drawn.indices.filter { !drawn[it] }
        val takes = free.filter { closes(it) }
        if (level == 0) return if (takes.isNotEmpty() && random.nextInt(100) < 70) takes.random(random) else free.random(random)
        if (level == 2 && free.size <= EXACT) return solve(free)
        val safe = free.filter { line -> touching[line].none { sides[it] >= 2 } }
        if (takes.isNotEmpty()) return (if (level == 2 && safe.isEmpty()) leaveTwo() else null) ?: takes.first()
        if (safe.isNotEmpty()) return safe.random(random)
        return cheapest(free)
    }

    private fun closes(line: Int) = touching[line].any { sides[it] == 3 }

    private fun draw(line: Int) {
        drawn[line] = true
        touching[line].forEach { sides[it]++ }
    }

    private fun erase(line: Int) {
        drawn[line] = false
        touching[line].forEach { sides[it]-- }
    }

    /** Takes everything that can be taken now, calls [then], and puts it all back. */
    private fun <T> afterTaking(then: (boxes: Int) -> T): T {
        val taken = mutableListOf<Int>()
        var boxes = 0
        while (true) {
            val box = sides.indexOf(3)
            if (box < 0) break
            val line = Dots.linesOf(size, box).first { !drawn[it] }
            boxes += touching[line].count { sides[it] == 3 }
            draw(line)
            taken += line
        }
        val result = then(boxes)
        taken.asReversed().forEach { erase(it) }
        return result
    }

    private fun gift(line: Int): Int {
        draw(line)
        val boxes = afterTaking { it }
        erase(line)
        return boxes
    }

    /** The line that gives away least. For two boxes, the one between them, which can't be handed back. */
    private fun cheapest(free: List<Int>): Int {
        val least = free.minOf { gift(it) }
        val options = free.filter { gift(it) == least }
        return options.firstOrNull { line -> touching[line].size == 2 && touching[line].all { sides[it] == 2 } } ?: options.first()
    }

    /** With exactly two boxes left to take and only long chains after them, hand those two back to stay in control. */
    private fun leaveTwo(): Int? {
        val next = afterTaking { boxes ->
            val rest = drawn.indices.filter { !drawn[it] }
            if (boxes != 2 || rest.isEmpty()) 0 else rest.minOf { gift(it) }
        }
        if (next < 3) return null
        val first = sides.indexOf(3)
        val shared = Dots.linesOf(size, first).first { !drawn[it] }
        val second = touching[shared].firstOrNull { it != first && sides[it] == 2 } ?: return null
        return Dots.linesOf(size, second).firstOrNull { !drawn[it] && it != shared }
    }

    /** Looks at every way the last lines can be drawn. */
    private fun solve(free: List<Int>): Int {
        val memo = IntArray(1 shl free.size) { UNKNOWN }
        fun value(mask: Int): Int {
            if (mask == memo.size - 1) return 0
            if (memo[mask] != UNKNOWN) return memo[mask]
            var best = -99
            for (i in free.indices) {
                if (mask and (1 shl i) != 0) continue
                val closed = touching[free[i]].count { sides[it] == 3 }
                draw(free[i])
                val rest = value(mask or (1 shl i))
                erase(free[i])
                best = maxOf(best, if (closed > 0) closed + rest else -rest)
            }
            memo[mask] = best
            return best
        }
        return free.indices.maxBy { i ->
            val closed = touching[free[i]].count { sides[it] == 3 }
            draw(free[i])
            val rest = value(1 shl i)
            erase(free[i])
            if (closed > 0) closed + rest else -rest
        }.let { free[it] }
    }

    private companion object {
        const val EXACT = 14
        const val UNKNOWN = Int.MIN_VALUE
    }
}
