package com.inkfernstudio.mancala.logic

import com.inkfernstudio.mancala.logic.boardgames.choose
import kotlin.random.Random
import kotlinx.serialization.Serializable

enum class Rule(val n: Int = 6, val seeds: Int = 4, val oware: Boolean = false) {
    KALAH,
    OWARE(oware = true),
    SHORT(seeds = 3),
    DEEP(seeds = 6),
    LONE,
    SINGLE(oware = true),
    PALLANGUZHI(7, 5),
    CONGKAK(7, 7),
}

@Serializable
data class Board(
    val rule: Rule = Rule.KALAH,
    val cups: List<Int> =
        List(2 * (rule.n + 1)) { if ((it + 1) % (rule.n + 1) == 0) 0 else rule.seeds },
    val turn: Int = 0,
    val quiet: Int = 0,
) {
    init {
        require(
            turn in 0..1 &&
                cups.size == 2 * (rule.n + 1) &&
                cups.all { it in 0..128 } &&
                cups.sum() <= 128
        )
    }

    fun store(side: Int) = (side + 1) * (rule.n + 1) - 1

    fun row(side: Int) = store(side) - rule.n until store(side)

    fun score(side: Int) = cups[store(side)]

    fun held(side: Int) = row(side).sumOf { cups[it] }

    val winner
        get() =
            when {
                score(0) > score(1) -> 0
                score(1) > score(0) -> 1
                else -> -1
            }

    // Relay variants can lift more than one pit in a single turn.
    private fun sow(pit: Int, p: MutableList<Int>, show: ((Int, List<Int>) -> Unit)? = null): Int {
        var i = pit
        var hand = p[i]
        p[i] = 0
        var drops = 0
        fun next(from: Int): Int {
            var k = from
            do {
                k = (k + 1) % cups.size
            } while (k == store(1 - turn) || k == store(turn) && rule == Rule.PALLANGUZHI)
            return k
        }
        while (hand > 0) {
            i = next(i)
            p[i]++
            hand--
            show?.invoke(i, p)
            drops++
            if (hand == 0 && drops < 512) {
                when (rule) {
                    Rule.CONGKAK ->
                        if (i != store(turn) && p[i] > 1) {
                            hand = p[i]
                            p[i] = 0
                        }
                    Rule.PALLANGUZHI -> {
                        val k = next(i)
                        if (p[k] == 0) {
                            val target = next(k)
                            p[store(turn)] += p[target]
                            p[target] = 0
                        } else {
                            i = k
                            hand = p[i]
                            p[i] = 0
                        }
                    }
                    else -> Unit
                }
            }
        }
        return i
    }

    fun frames(pit: Int): List<Pair<Int, Board>> {
        val frames = mutableListOf<Pair<Int, Board>>()
        if (rule == Rule.PALLANGUZHI || rule == Rule.CONGKAK) {
            sow(pit, cups.toMutableList()) { i, p -> frames.add(i to copy(cups = p.toList())) }
        } else {
            val p = cups.toMutableList()
            p[pit] = 0
            for (i in trace(pit)) {
                p[i]++
                frames.add(i to copy(cups = p.toList()))
            }
        }
        return frames
    }

    fun trace(pit: Int): List<Int> {
        var i = pit
        return List(cups[pit]) {
            do {
                i = (i + 1) % cups.size
            } while (i == store(1 - turn) || rule.oware && (i == pit || i == store(turn)))
            i
        }
    }

    fun legal(): List<Int> {
        if (quiet >= 80) return emptyList()
        val empty = held(1 - turn) == 0
        if (!rule.oware && empty) return emptyList()
        if (rule.oware && (score(0) > 24 || score(1) > 24 || score(0) == 24 && score(1) == 24))
            return emptyList()
        return row(turn).filter {
            cups[it] > 0 && (!empty || trace(it).any { j -> j in row(1 - turn) })
        }
    }

    val over
        get() = legal().isEmpty()

    fun play(pit: Int): Board {
        require(pit in legal())
        val p = cups.toMutableList()
        val last =
            if (rule.oware) {
                p[pit] = 0
                val path = trace(pit)
                path.forEach { p[it]++ }
                path.last()
            } else sow(pit, p)
        val home = store(turn)
        val opposite = 2 * rule.n - last
        if (rule.oware) {
            val harvest =
                (last downTo row(1 - turn).first)
                    .takeWhile { it in row(1 - turn) && p[it] in 2..3 }
                    .take(if (rule == Rule.SINGLE) 1 else rule.n)
            if (row(1 - turn).any { it !in harvest && p[it] > 0 })
                harvest.forEach {
                    p[home] += p[it]
                    p[it] = 0
                }
        } else if (
            rule != Rule.PALLANGUZHI &&
                last in row(turn) &&
                p[last] == 1 &&
                (p[opposite] > 0 || rule == Rule.LONE)
        ) {
            p[home] += 1 + p[opposite]
            p[last] = 0
            p[opposite] = 0
        }
        val next =
            copy(
                cups = p,
                turn = if (last == home) turn else 1 - turn,
                quiet = if (p[home] == score(turn)) quiet + 1 else 0,
            )
        if (!next.over) return next
        val swept = p.toMutableList()
        for (side in 0..1) for (i in row(side)) {
            swept[store(side)] += p[i]
            swept[i] = 0
        }
        return next.copy(cups = swept)
    }
}

fun Board.pick(level: Int, seed: Long, check: () -> Unit = {}): Int {
    val random = Random(seed)
    require(level in 0..4)
    if (level == 0 || level == 1 && random.nextInt(100) < 55) return legal().random(random)
    return choose(
        this,
        listOf(0, 1, 1, 3, 5)[level],
        3500,
        seed,
        Board::legal,
        Board::play,
        { it.turn == turn },
        { b ->
            val diff = b.score(turn) - b.score(1 - turn)
            if (b.over) diff * 200
            else diff * 16 + (if (b.turn == turn) 5 else -5) + b.held(turn) - b.held(1 - turn)
        },
        check,
    )
}
