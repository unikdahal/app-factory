package com.inkfernstudio.familybingo.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class TableTest {
    @Test fun `the caller never repeats a number and stops at the end`() {
        for (kind in Kind.entries) {
            var calling = Calling(kind, 9)
            assertNull(calling.current)
            repeat(kind.numbers) { calling = calling.draw() }
            assertEquals((1..kind.numbers).toList(), calling.calls().sorted())
            assertTrue(calling.empty)
            assertSame(calling, calling.draw())
        }
    }

    @Test fun `a step back gives the same number again and drops what was won on it`() {
        val calling = Calling(Kind.NINETY, 3).draw().draw().note(Prize.TOP, " Maya ")
        assertEquals("Maya", calling.wins.single().name)
        val back = calling.back()
        assertTrue(back.wins.isEmpty())
        assertEquals(calling.current, back.draw().current)
        assertSame(Calling(Kind.NINETY, 3).called, Calling(Kind.NINETY, 3).back().called)
    }

    @Test fun `a claimed ticket is checked against what was called`() {
        val ticket = TicketId(123_456, 2).ticket(Kind.NINETY)
        var calling = Calling(Kind.NINETY, 14)
        val first = calling.check(ticket, Prize.MIDDLE)
        assertFalse(first.good)
        assertEquals(ticket.row(1).filter { it > 0 }, first.missing)
        assertNull(first.call)
        while (!calling.check(ticket, Prize.MIDDLE).good) calling = calling.draw()
        assertEquals(calling.called, calling.check(ticket, Prize.MIDDLE).call)
        // Two numbers later it is still good, and the caller can see that it was late.
        assertEquals(calling.called, calling.draw().draw().check(ticket, Prize.MIDDLE).call)
    }

    @Test fun `numbers from a shop ticket are checked too`() {
        var calling = Calling(Kind.NINETY, 2)
        repeat(10) { calling = calling.draw() }
        val out = calling.calls()
        assertTrue(calling.checkNumbers(out.take(5).toSet()).good)
        assertEquals(5, calling.checkNumbers(out.take(5).toSet()).call)
        val wrong = calling.checkNumbers(setOf(out[0], calling.order()[40]))
        assertFalse(wrong.good)
        assertEquals(listOf(calling.order()[40]), wrong.missing)
        assertFalse(calling.checkNumbers(emptySet()).good)
    }

    @Test fun `a hand of tickets takes ink, gives it back and undoes`() {
        val id = TicketId(9, 0)
        val number = id.ticket(Kind.NINETY).numbers[7]
        val hand = Hand(Kind.NINETY, listOf(id))
        assertSame(hand, hand.toggle(0, 0))
        assertSame(hand, hand.undo())
        val inked = hand.toggle(0, number)
        assertEquals(setOf(number), inked.marks[0])
        assertTrue(inked.toggle(0, number).marks[0].isEmpty())
        assertTrue(inked.undo().marks[0].isEmpty())
        assertEquals(inked.marks, inked.wipe().undo().marks)
    }

    @Test fun `motifs look the same from every side and are never bare`() {
        for (seed in 0L until 2_000) {
            val motif = Motif.of(seed)
            assertEquals(motif, Motif.of(seed))
            val n = Motif.SIZE
            for (r in 0 until n) for (c in 0 until n) {
                assertEquals(motif[r * n + c], motif[c * n + r])
                assertEquals(motif[r * n + c], motif[r * n + n - 1 - c])
            }
            assertTrue(motif.count { it > 0 } >= 9)
            assertTrue(motif.all { it in 0..3 })
        }
        assertTrue((0L until 500).map { Motif.of(it) }.toSet().size > 480)
    }

    @Test fun `a finished round is sewn once`() {
        var round = Round.deal(Kind.NINETY, 40, listOf("Me"), listOf("Nima" to Pace.SLEEPY))
        val evening = Evening()
        assertSame(evening, evening.sew(round, 5))
        while (!round.finished) {
            round = round.draw().stampAll(0)
            for (prize in round.ready(0)) round = round.claim(0, prize)
        }
        val sewn = evening.sew(round, 5)
        assertEquals(1, sewn.games)
        assertEquals(listOf("Me"), sewn.stitches.single().winners)
        assertEquals(7, sewn.stitches.single().flowers)
        assertEquals(Prize.usual(Kind.NINETY).toSet(), sewn.won)
        assertSame(sewn, sewn.sew(round, 6))
    }

    @Test fun `everyone gets the same table on the same day, also on a leap day`() {
        val leap = java.time.LocalDate.of(2028, 2, 29).toEpochDay()
        assertEquals(Daily.seed(leap), Daily.seed(leap))
        assertTrue(Daily.seed(leap) != Daily.seed(leap + 1))
        assertTrue(Daily.kind(leap) != Daily.kind(leap + 1))
        assertTrue((0L until 400).map(Daily::seed).toSet().size == 400)
    }

    @Test fun `prizes can be chosen but the last one stays`() {
        val settings = Settings()
        assertFalse(Prize.TOP in settings.toggle(Prize.TOP).prizes90)
        assertEquals(settings, settings.toggle(Prize.TOP).toggle(Prize.TOP))
        assertSame(settings, settings.toggle(Prize.FULL_HOUSE))
        assertEquals(Prize.of(Kind.NINETY), Prize.of(Kind.NINETY).filter { !it.last }.fold(settings.copy(prizes90 = listOf(Prize.FULL_HOUSE))) { s, p -> s.toggle(p) }.prizes90)
    }
}
