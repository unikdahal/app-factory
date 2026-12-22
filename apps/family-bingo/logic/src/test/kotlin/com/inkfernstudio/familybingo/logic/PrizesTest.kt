package com.inkfernstudio.familybingo.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrizesTest {
    private val card = TicketId(77, 1).ticket(Kind.SEVENTY_FIVE)
    private val slip = TicketId(77, 1).ticket(Kind.NINETY)

    @Test fun `any row, column or diagonal is a line and the middle is free`() {
        assertEquals(12, Prize.LINE.ways(card).size)
        val middle = card.row(2).filter { it > 0 }.toSet()
        assertEquals(4, middle.size)
        assertTrue(Prize.LINE.done(card, middle))
        assertTrue(Prize.LINE.done(card, card.column(0).toSet()))
        assertFalse(Prize.LINE.done(card, card.column(0).drop(1).toSet()))
        assertEquals(1, Prize.LINE.toGo(card, card.column(0).drop(1).toSet()))
    }

    @Test fun `corners, cross and the full card`() {
        val corners = setOf(card.at(0, 0), card.at(0, 4), card.at(4, 0), card.at(4, 4))
        assertTrue(Prize.CORNERS.done(card, corners))
        assertEquals(listOf(corners), Prize.CORNERS.ways(card))
        assertEquals(8, Prize.CROSS.ways(card).single().size)
        assertEquals(24, Prize.FULL_CARD.ways(card).single().size)
        assertEquals(24, Prize.FULL_CARD.toGo(card, emptySet()))
    }

    @Test fun `every shape is five by five and mirrors what is drawn`() {
        for (prize in Prize.book) {
            val cells = (0 until 25).filter { prize.shows(it / 5, it % 5) }
            assertTrue("$prize", cells.size in 4..24)
            assertEquals(cells.map { card.cells[it] }.filter { it > 0 }.toSet(), prize.ways(card).single())
        }
        assertEquals(14, Prize.book.size)
        assertEquals("no two shapes alike", 14, Prize.book.map { it.ways(card).single() }.toSet().size)
    }

    @Test fun `tambola rows, five and house`() {
        assertEquals(slip.row(0).filter { it > 0 }.toSet(), Prize.TOP.ways(slip).single())
        assertTrue(Prize.EARLY_FIVE.done(slip, slip.numbers.takeLast(5).toSet()))
        assertEquals(1, Prize.EARLY_FIVE.toGo(slip, slip.numbers.take(4).toSet()))
        assertEquals(0, Prize.EARLY_FIVE.toGo(slip, slip.numbers.toSet()))
        assertEquals(15, Prize.FULL_HOUSE.ways(slip).single().size)
    }

    @Test fun `tambola corners are the outer numbers of the top and bottom rows`() {
        val top = slip.row(0).filter { it > 0 }
        val bottom = slip.row(2).filter { it > 0 }
        assertEquals(setOf(top.first(), top.last(), bottom.first(), bottom.last()), Prize.FOUR_CORNERS.ways(slip).single())
    }

    @Test fun `the three meals share the ticket out`() {
        val meals = listOf(Prize.BREAKFAST, Prize.LUNCH, Prize.DINNER).flatMap { it.ways(slip).single() }
        assertEquals(slip.numbers.sorted(), meals.sorted())
        assertTrue(Prize.LUNCH.ways(slip).single().all { it in 30..59 })
    }

    @Test fun `a prize knows the call that completed it`() {
        val row = slip.row(1).filter { it > 0 }
        val order = listOf(99) + row + slip.row(0).filter { it > 0 }
        assertEquals(6, Prize.MIDDLE.doneAt(slip, slip.numbers.toSet(), order))
        assertEquals(6, Prize.EARLY_FIVE.doneAt(slip, slip.numbers.toSet(), order))
        assertNull(Prize.MIDDLE.doneAt(slip, row.drop(1).toSet(), order))
    }

    @Test fun `each game has its own prizes and one that ends it`() {
        for (kind in Kind.entries) {
            assertEquals(1, Prize.of(kind).count { it.last })
            assertTrue(Prize.usual(kind).all { it.kind == kind } && Prize.usual(kind).last().last)
        }
    }
}
