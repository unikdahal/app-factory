package com.inkfernstudio.familybingo.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TicketsTest {
    private val sheets = (0 until 600).map { it * 28_001 % TicketId.SHEETS }

    @Test fun `every tambola ticket has three rows of five and one to three numbers a column`() {
        for (sheet in sheets) for (ticket in Sheets.tickets(Kind.NINETY, sheet)) {
            assertEquals(27, ticket.cells.size)
            assertEquals(15, ticket.numbers.toSet().size)
            for (row in 0 until 3) assertEquals("sheet $sheet", 5, ticket.row(row).count { it > 0 })
            for (column in 0 until 9) {
                val numbers = ticket.column(column).filter { it > 0 }
                assertTrue(numbers.size in 1..3)
                assertTrue(numbers.all { it in Kind.NINETY.range(column) })
                assertEquals("ascending down the column", numbers.sorted(), numbers)
            }
        }
    }

    @Test fun `a tambola strip holds every number from 1 to 90 once`() {
        for (sheet in sheets) {
            assertEquals((1..90).toList(), Sheets.tickets(Kind.NINETY, sheet).flatMap { it.numbers }.sorted())
        }
    }

    @Test fun `every card has five different numbers in each column and a free middle`() {
        for (sheet in sheets) for (card in Sheets.tickets(Kind.SEVENTY_FIVE, sheet)) {
            assertEquals(FREE, card.at(2, 2))
            assertEquals(24, card.numbers.toSet().size)
            for (column in 0 until 5) assertTrue(card.column(column).filter { it > 0 }.all { it in Kind.SEVENTY_FIVE.range(column) })
        }
    }

    @Test fun `column ranges are the printed ones`() {
        assertEquals(1..9, Kind.NINETY.range(0))
        assertEquals(10..19, Kind.NINETY.range(1))
        assertEquals(80..90, Kind.NINETY.range(8))
        assertEquals(31..45, Kind.SEVENTY_FIVE.range(2))
        assertEquals(8, Kind.NINETY.columnOf(90))
        assertEquals(0, Kind.SEVENTY_FIVE.columnOf(15))
    }

    @Test fun `the same code always prints the same ticket`() {
        val id = TicketId(4_812_377, 4)
        assertEquals(id.ticket(Kind.NINETY), id.ticket(Kind.NINETY))
        assertNotEquals(id.ticket(Kind.NINETY), TicketId(4_812_378, 4).ticket(Kind.NINETY))
    }

    @Test fun `a code can be read back however it is typed`() {
        for (sheet in sheets) for (place in 0 until 6) {
            val id = TicketId(sheet, place)
            assertEquals(id, TicketId.read(id.code))
            assertEquals(id, TicketId.read(" " + id.code.lowercase().replace("-", " ") + " "))
        }
        assertEquals(TicketId(0, 0), TicketId.read("BBBBB-1"))
        assertEquals(TicketId(TicketId.SHEETS - 1, 5), TicketId.read("99999-6"))
    }

    @Test fun `a wrong code is no ticket`() {
        for (text in listOf("", "B", "BBBBB", "BBBBB-0", "BBBBB-7", "ABBBB-1", "BBBB1-1", "BBBBBB-1", "₹%-", "×".repeat(5_000))) assertNull(text, TicketId.read(text))
    }

    @Test fun `chance is even and repeats itself`() {
        val chance = Chance(5)
        val counts = IntArray(6)
        repeat(60_000) { counts[chance.below(6)]++ }
        assertTrue(counts.toList().toString(), counts.all { it in 9_600..10_400 })
        assertEquals(Chance(9).shuffle(1..90), Chance(9).shuffle(1..90))
        assertEquals((1..90).toList(), Chance(9).shuffle(1..90).sorted())
    }

    /** Printed tickets must stay readable for ever. If this fails, the change breaks paper that people already have. */
    @Test fun `the generator is pinned`() {
        assertEquals(-2152535657050944081L, Chance(0).next())
        assertEquals("BBBBB-1", TicketId(0, 0).code)
    }
}
