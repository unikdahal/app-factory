package com.inkfernstudio.logicbox.logic

import com.inkfernstudio.logicbox.logic.puzzles.*
import kotlin.random.Random
import kotlinx.serialization.Serializable

fun daily(day: Long) = Kind.entries.shuffled(Random(day)).take(5)

@Serializable
data class Session(
    val puzzle: Puzzle,
    val answer: List<Int>,
    val cells: List<Int> = puzzle.fixed,
    val history: List<List<Int>> = emptyList(),
    val seconds: Long = 0,
    val misses: Int = 0,
    val acknowledged: Boolean = false,
) {
    val complete
        get() = cells == answer

    val errors
        get() = cells.indices.count { cells[it] != 0 && cells[it] != answer[it] }

    fun set(i: Int, value: Int): Session {
        if (
            i !in cells.indices ||
                puzzle.fixed[i] != 0 ||
                cells[i] == value ||
                value !in 0..puzzle.max ||
                complete
        )
            return this
        return copy(
            cells = cells.toMutableList().apply { this[i] = value },
            history = history + listOf(cells),
        )
    }

    fun undo() =
        if (history.isEmpty() || complete) this
        else copy(cells = history.last(), history = history.dropLast(1))

    fun target() =
        cells.indices.firstOrNull { cells[it] != 0 && cells[it] != answer[it] } ?: cells.indexOf(0)

    fun checked() = copy(misses = misses + errors)

    fun hint(): Session {
        val i = target()
        return if (i < 0) this else set(i, answer[i])
    }
}

@Serializable
data class Journal(
    val previous: Puzzle? = null,
    val editor: Puzzle? = null,
    val lastStop: Int = 0,
    val version: Int = 1,
    val stack: List<String> = listOf("Today"),
    val days: Set<Long> = emptySet(),
    val kind: Kind = Kind.TENTS,
    val n: Int = 4,
    val level: Int = 0,
    val current: String = "",
    val serial: Long = 0,
    val learned: Set<Kind> = emptySet(),
) {
    fun visit(day: Long) = copy(days = days + day)
}
