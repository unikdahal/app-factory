package com.inkfernstudio.familybingo.logic

import kotlinx.serialization.Serializable

@Serializable
enum class Kind(val numbers: Int, val rows: Int, val columns: Int) {
    /** Five by five with a free square in the middle. */
    SEVENTY_FIVE(75, 5, 5),

    /** Tambola, also called housie: three rows of nine, fifteen numbers. */
    NINETY(90, 3, 9),
    ;

    /** The numbers a column may hold. */
    fun range(column: Int): IntRange = when (this) {
        SEVENTY_FIVE -> column * 15 + 1..column * 15 + 15
        NINETY -> when (column) {
            0 -> 1..9
            8 -> 80..90
            else -> column * 10..column * 10 + 9
        }
    }

    fun columnOf(number: Int): Int = (0 until columns).first { number in range(it) }
}

const val BLANK = 0
const val FREE = -1

/** Cells row by row. [BLANK] is an empty square, [FREE] the middle of a five by five card. */
data class Ticket(val kind: Kind, val cells: List<Int>) {
    val numbers: List<Int> get() = cells.filter { it > 0 }

    fun at(row: Int, column: Int): Int = cells[row * kind.columns + column]

    fun row(row: Int): List<Int> = (0 until kind.columns).map { at(row, it) }

    fun column(column: Int): List<Int> = (0 until kind.rows).map { at(it, column) }
}

/** Which sheet, and which of its six tickets. This is all that has to be saved or printed to get a ticket back. */
@Serializable
data class TicketId(val sheet: Int, val place: Int) {
    /** Such as "K7MQ2-3", small enough to read out across a table. */
    val code: String get() {
        var rest = sheet
        val letters = CharArray(CODE_LENGTH)
        for (i in CODE_LENGTH - 1 downTo 0) {
            letters[i] = ALPHABET[rest % ALPHABET.length]
            rest /= ALPHABET.length
        }
        return String(letters) + "-" + (place + 1)
    }

    fun ticket(kind: Kind): Ticket = Sheets.tickets(kind, sheet)[place]

    companion object {
        /** No vowels, so a code never spells a word. No 0, 1, I, L or O, so it can't be misread. */
        const val ALPHABET = "BCDFGHJKMNPQRSTVWXYZ23456789"
        const val CODE_LENGTH = 5
        val SHEETS: Int = (1..CODE_LENGTH).fold(1) { n, _ -> n * ALPHABET.length }

        /** Reads a code however it was typed: spaces, dashes and small letters are fine. Null when it can't be one. */
        fun read(text: String): TicketId? {
            val clean = text.uppercase().filter { it.isLetterOrDigit() }
            if (clean.length != CODE_LENGTH + 1) return null
            val place = clean.last() - '1'
            if (place !in 0 until Sheets.SIZE) return null
            var sheet = 0
            for (letter in clean.dropLast(1)) {
                val digit = ALPHABET.indexOf(letter)
                if (digit < 0) return null
                sheet = sheet * ALPHABET.length + digit
            }
            return TicketId(sheet, place)
        }
    }
}

object Sheets {
    /** Tickets on a sheet, for both games. */
    const val SIZE = 6

    private const val KEPT = 24
    private val recent = LinkedHashMap<Pair<Kind, Int>, List<Ticket>>()

    /** A table asks for the same few sheets again and again, so the last ones are kept. */
    @Synchronized
    fun tickets(kind: Kind, sheet: Int): List<Ticket> {
        val key = kind to sheet
        recent[key]?.let { return it }
        if (recent.size >= KEPT) recent.remove(recent.keys.first())
        return make(kind, sheet).also { recent[key] = it }
    }

    private fun make(kind: Kind, sheet: Int): List<Ticket> {
        val chance = Chance(mix(sheet.toLong(), kind.numbers.toLong()))
        return when (kind) {
            Kind.SEVENTY_FIVE -> List(SIZE) { card(chance) }
            Kind.NINETY -> strip(chance)
        }
    }

    private fun card(chance: Chance): Ticket {
        val columns = (0 until 5).map { chance.shuffle(Kind.SEVENTY_FIVE.range(it)).take(5) }
        return Ticket(Kind.SEVENTY_FIVE, List(25) { if (it == 12) FREE else columns[it % 5][it / 5] })
    }

    /** Six tickets that hold every number from 1 to 90 once, like a printed strip. */
    private fun strip(chance: Chance): List<Ticket> {
        val counts = shares(chance)
        val piles = (0 until 9).map { ArrayDeque(chance.shuffle(Kind.NINETY.range(it))) }
        return counts.map { perColumn ->
            val rows = rowsFor(perColumn, chance)
            val cells = MutableList(27) { BLANK }
            for (column in 0 until 9) {
                val numbers = List(perColumn[column]) { piles[column].removeFirst() }.sorted()
                rows[column].sorted().forEachIndexed { i, row -> cells[row * 9 + column] = numbers[i] }
            }
            Ticket(Kind.NINETY, cells)
        }
    }

    /**
     * How many numbers each ticket gets from each column: one to three, fifteen in all,
     * with every column used up over the six tickets.
     */
    private fun shares(chance: Chance): List<IntArray> {
        while (true) {
            val counts = List(SIZE) { IntArray(9) { 1 } }
            val room = IntArray(SIZE) { 6 }
            var stuck = false
            for (column in chance.shuffle(0 until 9)) {
                val extra = Kind.NINETY.range(column).count() - SIZE
                repeat(extra) {
                    val open = (0 until SIZE).filter { room[it] > 0 && counts[it][column] < 3 }
                    if (open.isEmpty()) {
                        stuck = true
                    } else {
                        // Fuller tickets wait, or the last columns have nowhere to go.
                        val most = open.maxOf { room[it] }
                        val near = open.filter { room[it] >= most - 1 }
                        val ticket = near[chance.below(near.size)]
                        counts[ticket][column]++
                        room[ticket]--
                    }
                }
            }
            if (!stuck && room.all { it == 0 }) return counts
        }
    }

    /** The rows each column uses, so that every row ends up with five numbers. */
    private fun rowsFor(perColumn: IntArray, chance: Chance): List<List<Int>> {
        val room = IntArray(3) { 5 }
        val rows = MutableList(9) { emptyList<Int>() }
        // Fullest columns first, always into the rows with the most room. That can't run into a dead end.
        for (column in chance.shuffle(0 until 9).sortedByDescending { perColumn[it] }) {
            val picked = chance.shuffle(0 until 3).sortedByDescending { room[it] }.take(perColumn[column])
            picked.forEach { room[it]-- }
            rows[column] = picked
        }
        return rows
    }
}
