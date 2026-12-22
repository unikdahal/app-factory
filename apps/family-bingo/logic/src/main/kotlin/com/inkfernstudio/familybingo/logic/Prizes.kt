package com.inkfernstudio.familybingo.logic

import kotlinx.serialization.Serializable

/** What can be called on a ticket. A shape is five rows of five, with # for a square that counts. */
@Serializable
enum class Prize(val kind: Kind, val flowers: Int = 1, private val shape: String = "") {
    LINE(Kind.SEVENTY_FIVE),
    CORNERS(Kind.SEVENTY_FIVE, shape = "#...# ..... ..... ..... #...#"),
    CROSS(Kind.SEVENTY_FIVE, shape = "#...# .#.#. ..#.. .#.#. #...#"),
    PLUS(Kind.SEVENTY_FIVE, shape = "..#.. ..#.. ##### ..#.. ..#.."),
    DIAMOND(Kind.SEVENTY_FIVE, shape = "..#.. .#.#. #...# .#.#. ..#.."),
    FRAME(Kind.SEVENTY_FIVE, 2, "##### #...# #...# #...# #####"),
    WINDOW(Kind.SEVENTY_FIVE, shape = "..... .###. .#.#. .###. ....."),
    KITE(Kind.SEVENTY_FIVE, shape = "...## ...## ..#.. .#... #...."),
    HEART(Kind.SEVENTY_FIVE, 2, ".#.#. ##### ##### .###. ..#.."),
    COTTAGE(Kind.SEVENTY_FIVE, 2, "..#.. .###. ##### .#.#. .#.#."),
    TREE(Kind.SEVENTY_FIVE, shape = "..#.. .###. ##### ..#.. ..#.."),
    TEACUP(Kind.SEVENTY_FIVE, 2, "..... ####. ##### ####. .##.."),
    HOURGLASS(Kind.SEVENTY_FIVE, 2, "##### .###. ..#.. .###. #####"),
    BUTTERFLY(Kind.SEVENTY_FIVE, 2, "#...# ##.## ##### ##.## #...#"),
    FLOWER(Kind.SEVENTY_FIVE, shape = ".#.#. #.#.# .#.#. ..#.. ..#.."),
    FULL_CARD(Kind.SEVENTY_FIVE, 3),

    EARLY_FIVE(Kind.NINETY),
    TOP(Kind.NINETY),
    MIDDLE(Kind.NINETY),
    BOTTOM(Kind.NINETY),
    FOUR_CORNERS(Kind.NINETY),
    BREAKFAST(Kind.NINETY),
    LUNCH(Kind.NINETY),
    DINNER(Kind.NINETY),
    FULL_HOUSE(Kind.NINETY, 3),
    ;

    /** The one that ends the game. */
    val last: Boolean get() = this == FULL_CARD || this == FULL_HOUSE

    /** True for the shapes in the pattern book. */
    val pattern: Boolean get() = shape.isNotEmpty()

    /** For a small drawing of the prize: does this square count? Any row stands in for "any line". */
    fun shows(row: Int, column: Int): Boolean = when (this) {
        LINE -> row == 2
        FULL_CARD, FULL_HOUSE -> true
        EARLY_FIVE -> false
        TOP -> row == 0
        MIDDLE -> row == 1
        BOTTOM -> row == 2
        FOUR_CORNERS -> row != 1 && (column == 0 || column == 8)
        BREAKFAST -> column in 0..2
        LUNCH -> column in 3..5
        DINNER -> column in 6..8
        else -> shape[row * 6 + column] == '#'
    }

    /** Sets of numbers. Having any one of them whole wins the prize. Empty for [EARLY_FIVE], which only counts. */
    fun ways(ticket: Ticket): List<Set<Int>> {
        require(ticket.kind == kind) { "$this isn't played on a ${ticket.kind} ticket" }
        fun of(cells: List<Int>) = cells.filter { it > 0 }.toSet()
        return when (this) {
            LINE -> (0 until 5).map { of(ticket.row(it)) } + (0 until 5).map { of(ticket.column(it)) } +
                listOf(of((0 until 5).map { ticket.at(it, it) }), of((0 until 5).map { ticket.at(it, 4 - it) }))
            EARLY_FIVE -> emptyList()
            FULL_CARD, FULL_HOUSE -> listOf(ticket.numbers.toSet())
            TOP -> listOf(of(ticket.row(0)))
            MIDDLE -> listOf(of(ticket.row(1)))
            BOTTOM -> listOf(of(ticket.row(2)))
            // The outermost numbers of the top and bottom rows, wherever they were printed.
            FOUR_CORNERS -> listOf(listOf(0, 2).flatMap { of(ticket.row(it)).let { row -> listOf(row.first(), row.last()) } }.toSet())
            BREAKFAST, LUNCH, DINNER -> {
                val first = (ordinal - BREAKFAST.ordinal) * 3
                listOf(of((first..first + 2).flatMap { ticket.column(it) }))
            }
            else -> listOf(of(ticket.cells.filterIndexed { i, _ -> shows(i / 5, i % 5) }))
        }
    }

    /** The smallest set of numbers that is still missing. Empty when the prize is complete. */
    fun missing(ticket: Ticket, marked: Set<Int>): Set<Int> {
        if (this == EARLY_FIVE) {
            val open = ticket.numbers.filter { it !in marked }
            return open.take((5 - (ticket.numbers.size - open.size)).coerceAtLeast(0)).toSet()
        }
        return ways(ticket).map { it - marked }.minBy { it.size }
    }

    fun toGo(ticket: Ticket, marked: Set<Int>): Int = missing(ticket, marked).size

    fun done(ticket: Ticket, marked: Set<Int>): Boolean = toGo(ticket, marked) == 0

    /** How many calls it took for the marked numbers to complete this prize, or null if they don't. */
    fun doneAt(ticket: Ticket, marked: Set<Int>, order: List<Int>): Int? {
        if (!done(ticket, marked)) return null
        val at = HashMap<Int, Int>()
        order.forEachIndexed { i, number -> at[number] = i + 1 }
        if (this == EARLY_FIVE) return ticket.numbers.filter { it in marked }.map { at[it] ?: Int.MAX_VALUE }.sorted()[4]
        return ways(ticket).filter { marked.containsAll(it) }.minOf { way -> way.maxOf { at[it] ?: Int.MAX_VALUE } }
    }

    companion object {
        fun of(kind: Kind): List<Prize> = entries.filter { it.kind == kind }

        fun usual(kind: Kind): List<Prize> = when (kind) {
            Kind.SEVENTY_FIVE -> listOf(LINE, CORNERS, CROSS, FULL_CARD)
            Kind.NINETY -> listOf(EARLY_FIVE, TOP, MIDDLE, BOTTOM, FULL_HOUSE)
        }

        val book: List<Prize> = entries.filter { it.pattern }
    }
}
