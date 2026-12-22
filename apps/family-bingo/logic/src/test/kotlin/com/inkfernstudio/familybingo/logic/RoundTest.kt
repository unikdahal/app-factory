package com.inkfernstudio.familybingo.logic

import java.io.File
import dev.factory.core.JsonStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class RoundTest {
    private fun solo(seed: Long, kind: Kind = Kind.NINETY, pace: Pace = Pace.STEADY, each: Int = 1) =
        Round.deal(kind, seed, listOf("Me"), listOf("Nima" to pace, "Olive" to pace, "Pip" to pace), each = each)

    /** Stamps and calls everything at once, as a quick person would. */
    private fun play(start: Round): Round {
        var round = start
        while (!round.finished) {
            round = round.draw().stampAll(0)
            for (prize in round.ready(0)) round = round.claim(0, prize)
            round = round.rivalsSpeak()
        }
        return round
    }

    @Test fun `the bag holds every number once`() {
        for (kind in Kind.entries) assertEquals((1..kind.numbers).toList(), solo(4, kind).order().sorted())
    }

    @Test fun `the same seed and moves give the same game`() {
        assertEquals(play(solo(12)), play(solo(12)))
        assertTrue(play(solo(12)) != play(solo(13)))
    }

    @Test fun `only called numbers on the ticket take ink`() {
        val fresh = solo(3)
        val number = fresh.tickets(0)[0].numbers.first()
        assertSame(fresh, fresh.stamp(0, 0, number))
        var round = fresh
        while (number !in round.calls()) round = round.draw()
        val stamped = round.stamp(0, 0, number)
        assertEquals(setOf(number), stamped.marks[0][0])
        assertSame(stamped, stamped.stamp(0, 0, number))
        assertFalse(number in stamped.missed(0, 0))
        val absent = round.calls().first { it !in round.tickets(0)[0].numbers }
        assertSame(round, round.stamp(0, 0, absent))
    }

    @Test fun `a prize needs ink, not only luck`() {
        var round = Round.deal(Kind.NINETY, 5, listOf("Me"))
        while (round.toGo(0, Prize.TOP) > 0 && round.called < 90) round = round.draw()
        assertEquals(Answer.NOT_YET, round.answer(0, Prize.TOP))
        round = round.stampAll(0)
        assertEquals(Answer.YES, round.answer(0, Prize.TOP))
        assertEquals(listOf(0), round.claim(0, Prize.TOP).winOf(Prize.TOP)!!.seats)
    }

    @Test fun `calling on the same number shares, a number later is too late`() {
        var round = solo(21, pace = Pace.SHARP)
        while (round.wins.isEmpty()) round = round.draw().stampAll(0).rivalsSpeak()
        val prize = round.wins.first().prize
        assertFalse(round.wins.first().seats.contains(0))
        // Give the person the same prize on the same call.
        val seats = round.seats.toMutableList().also { it[0] = it[0].copy(tickets = it[round.wins.first().seats[0]].tickets) }
        val same = round.copy(seats = seats).stampAll(0)
        assertEquals(Answer.YES, same.answer(0, prize))
        assertEquals(round.wins.first().seats + 0, same.claim(0, prize).winOf(prize)!!.seats)
        assertEquals(Answer.GONE, same.draw().answer(0, prize))
    }

    @Test fun `phone players are never early and sharp ones never late`() {
        for (seed in 0L until 40) for (pace in Pace.entries) {
            var round = solo(seed, pace = pace)
            while (!round.finished) {
                val next = round.draw().rivalsSpeak()
                for (win in next.wins.filter { it !in round.wins }) for (seat in win.seats) {
                    val done = next.tickets(seat).mapNotNull { win.prize.doneAt(it, next.calls().toSet(), next.order()) }.min()
                    assertTrue(win.call >= done)
                    assertTrue(win.call - done <= pace.slowest)
                }
                round = next
            }
        }
    }

    @Test fun `sharper players win more against a slower one`() {
        // Same tickets and bags, only the pace differs. A person who is always on time should do worse against sharp ones.
        fun mine(pace: Pace) = (0L until 120).sumOf { play(solo(it, pace = pace)).flowers(0) }
        val counts = Pace.entries.map(::mine)
        assertTrue(counts.toString(), counts[0] > counts[2])
    }

    @Test fun `a game ends with the full house and every prize has a winner`() {
        for (kind in Kind.entries) for (seed in 0L until 60) {
            val round = play(solo(seed, kind))
            assertTrue(round.wins.any { it.prize.last })
            assertSame(round, round.draw())
            assertEquals(round.wins.map { it.prize }.toSet().size, round.wins.size)
        }
    }

    @Test fun `alone at the table a game still ends`() {
        var round = Round.deal(Kind.SEVENTY_FIVE, 2, listOf("Me"))
        repeat(75) { round = round.draw() }
        assertFalse(round.finished)
        assertEquals(24, round.stampAll(0).marks[0][0].size)
        assertTrue(round.draw().finished)
    }

    @Test fun `several tickets belong to one sheet and share no number in tambola`() {
        val round = solo(8, each = 3)
        for (seat in round.seats) assertEquals(1, seat.tickets.map { it.sheet }.toSet().size)
        assertEquals(45, round.tickets(0).flatMap { it.numbers }.toSet().size)
    }

    @Test fun `handing the phone round`() {
        var round = Round.deal(Kind.NINETY, 31, listOf("Asha", "Ben", "Mira"))
        assertTrue(round.passing && round.between)
        var turns = 0
        while (!round.finished) {
            round = round.drawHandful()
            assertTrue(round.handful.size in 1..5)
            repeat(3) { seat ->
                assertEquals(seat, round.holder)
                round = round.stampAll(seat).passOn()
            }
            assertTrue(round.between || round.finished)
            turns++
        }
        assertTrue(turns <= 18)
        assertTrue(round.wins.any { it.prize == Prize.FULL_HOUSE })
        // The earliest call wins, whoever held the phone first.
        for (win in round.wins) {
            val best = (0..2).mapNotNull { win.prize.doneAt(round.tickets(it)[0], round.marks[it][0], round.order()) }.min()
            assertEquals(best, win.call)
        }
    }

    @Test fun `someone who stamps late can't win an old handful`() {
        var round = Round.deal(Kind.NINETY, 31, listOf("Asha", "Ben"), prizes = listOf(Prize.EARLY_FIVE, Prize.FULL_HOUSE))
        // Nobody looks until a lot has been called, then both catch up in the same handful.
        repeat(9) { round = round.drawHandful().passOn().passOn() }
        assertNull(round.winOf(Prize.EARLY_FIVE))
        round = round.drawHandful().stampAll(0).passOn().stampAll(1).passOn()
        assertEquals(listOf(0, 1), round.winOf(Prize.EARLY_FIVE)!!.seats)
        assertEquals(46, round.winOf(Prize.EARLY_FIVE)!!.call)
    }

    @Test fun `a saved evening comes back whole`() {
        val file = File.createTempFile("evening", ".json").also { it.delete() }
        val store = JsonStore(file, Evening.serializer(), Evening())
        assertEquals(Evening(), store.load())
        val round = play(solo(6, Kind.SEVENTY_FIVE, each = 2))
        val evening = Evening(rounds = mapOf(Kind.SEVENTY_FIVE to round), hand = Hand(Kind.NINETY, listOf(TicketId(5, 2))).toggle(0, TicketId(5, 2).ticket(Kind.NINETY).numbers[3]))
            .sew(round, 20_000)
        store.save(evening)
        assertEquals(evening, store.load())
        file.writeText("not json")
        assertEquals(Evening(), store.load())
        file.delete()
        assertNotNull(evening.stitches.single())
    }
}
