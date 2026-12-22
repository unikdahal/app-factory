package com.inkfernstudio.ludosnakes.logic

import org.junit.Assert.*
import org.junit.Test

class LudoTest {
    private fun game(vararg steps: List<Int>, rules: LudoRules = LudoRules(), turn: Int = 0): Ludo {
        val base = Ludo.new(rules, steps.size)
        return base.copy(turn = turn, sides = base.sides.mapIndexed { i, s -> s.copy(steps = steps[i]) })
    }

    private fun Ludo.play(value: Int, piece: Int) = roll(value).first.move(piece)
    private val yard = List(4) { -1 }

    @Test fun `corners sit opposite for two`() {
        assertEquals(listOf(0, 2), Ludo.new(LudoRules(), 2).sides.map { it.colour })
        assertThrows(IllegalArgumentException::class.java) { Ludo.new(LudoRules(), 1) }
        assertThrows(IllegalArgumentException::class.java) { Ludo.new(LudoRules(), 5) }
    }

    @Test fun `only a six leaves the courtyard, or a one when the house says so, or anything`() {
        assertEquals(emptyList<Int>(), Ludo.new(LudoRules(), 2).choices(1))
        assertEquals(listOf(0, 1, 2, 3), Ludo.new(LudoRules(), 2).choices(6))
        assertEquals(4, Ludo.new(LudoRules(leave = Leave.SIX_OR_ONE), 2).choices(1).size)
        assertEquals(0, Ludo.new(LudoRules(leave = Leave.SIX_OR_ONE), 2).choices(2).size)
        assertEquals(4, Ludo.new(LudoRules(leave = Leave.ANY), 2).choices(3).size)
    }

    @Test fun `pieces can start on the road`() {
        assertEquals(listOf(0, 0, -1, -1), Ludo.new(LudoRules(startOut = 2), 3).sides[1].steps)
        assertThrows(IllegalArgumentException::class.java) { LudoRules(pieces = 2, startOut = 3) }
        assertThrows(IllegalArgumentException::class.java) { LudoRules(pieces = 0) }
    }

    @Test fun `a roll with no move passes the turn`() {
        val (next, events) = Ludo.new(LudoRules(), 2).roll(3)
        assertEquals(1, next.turn)
        assertNull(next.die)
        assertTrue(events.any { it is Event.Stuck })
    }

    @Test fun `a six rolls again, and not when the house says no`() {
        assertEquals(0, game(listOf(0, -1, -1, -1), yard).play(6, 0).first.turn)
        assertEquals(1, game(listOf(0, -1, -1, -1), yard, rules = LudoRules(sixAgain = false)).play(6, 0).first.turn)
    }

    @Test fun `the third six in a row loses the turn and isn't played`() {
        val two = game(listOf(0, -1, -1, -1), yard).play(6, 0).first.play(6, 0).first
        val (third, events) = two.roll(6)
        assertEquals(1, third.turn)
        assertEquals(12, third.sides[0].steps[0])
        assertTrue(events.any { it is Event.ThreeSixes })
        val free = game(listOf(0, -1, -1, -1), yard, rules = LudoRules(thirdSix = ThirdSix.NOTHING))
        assertEquals(6, free.play(6, 0).first.play(6, 0).first.roll(6).first.die)
    }

    @Test fun `the run of sixes is forgotten after another number`() {
        var g = game(listOf(0, -1, -1, -1), listOf(0, -1, -1, -1))
        g = g.play(6, 0).first.play(6, 0).first.play(2, 0).first
        assertEquals(0, g.sixes)
        assertEquals(1, g.turn)
    }

    @Test fun `landing on a rival sends it to its courtyard and rolls again`() {
        // Colour 2 starts 26 squares on. Its step 1 is square 27.
        val (next, events) = game(listOf(25, -1, -1, -1), listOf(1, -1, -1, -1)).play(2, 0)
        assertEquals(-1, next.sides[1].steps[0])
        assertTrue(next.sides[0].captured)
        assertEquals(0, next.turn)
        assertEquals(Event.Caught(0, 1, 0, 1, -1), events.filterIsInstance<Event.Caught>().single())
        val calm = game(listOf(25, -1, -1, -1), listOf(1, -1, -1, -1), rules = LudoRules(captureAgain = false))
        assertEquals(1, calm.play(2, 0).first.turn)
    }

    @Test fun `gentler captures`() {
        val start = game(listOf(25, -1, -1, -1), listOf(1, -1, -1, -1), rules = LudoRules(capture = Capture.START))
        assertEquals(0, start.play(2, 0).first.sides[1].steps[0])
        val off = game(listOf(25, -1, -1, -1), listOf(1, -1, -1, -1), rules = LudoRules(capture = Capture.OFF)).play(2, 0)
        assertEquals(1, off.first.sides[1].steps[0])
        assertTrue(off.second.none { it is Event.Caught })
    }

    @Test fun `stars and start squares are safe`() {
        // Square 34 is a star: step 34 for colour 0, step 8 for colour 2.
        val star = game(listOf(32, -1, -1, -1), listOf(8, -1, -1, -1))
        assertEquals(8, star.play(2, 0).first.sides[1].steps[0])
        val noStars = game(listOf(32, -1, -1, -1), listOf(8, -1, -1, -1), rules = LudoRules(stars = false))
        assertEquals(-1, noStars.play(2, 0).first.sides[1].steps[0])
        val start = game(listOf(24, -1, -1, -1), listOf(0, -1, -1, -1), rules = LudoRules(stars = false))
        assertEquals(0, start.play(2, 0).first.sides[1].steps[0])
    }

    @Test fun `two of a colour shut the road when the house says so`() {
        val open = game(listOf(25, -1, -1, -1), listOf(1, 1, -1, -1))
        assertEquals(listOf(-1, -1, -1, -1), open.play(2, 0).first.sides[1].steps)
        val shut = game(listOf(25, -1, -1, -1), listOf(1, 1, -1, -1), rules = LudoRules(blocks = true))
        assertEquals(emptyList<Int>(), shut.choices(2))
        assertEquals(emptyList<Int>(), shut.choices(5))
        assertEquals(listOf(0), shut.choices(1))
    }

    @Test fun `a start square is never shut to its owner`() {
        // Colour 0 stands twice on square 26, the start of colour 2.
        val g = game(listOf(26, 26, -1, -1), yard, rules = LudoRules(blocks = true), turn = 1)
        assertEquals(listOf(0, 1, 2, 3), g.choices(6))
    }

    @Test fun `home needs the exact number, or not`() {
        val g = game(listOf(54, -1, -1, -1), yard)
        assertEquals(emptyList<Int>(), g.choices(3))
        val (next, events) = g.play(2, 0)
        assertEquals(56, next.sides[0].steps[0])
        assertTrue(events.any { it is Event.Home })
        assertEquals(0, next.turn)
        val loose = game(listOf(54, -1, -1, -1), yard, rules = LudoRules(exactHome = false)).play(5, 0)
        assertEquals(56, loose.first.sides[0].steps[0])
        assertEquals(2, (loose.second.first() as Event.Moved).path.size)
        assertEquals(1, game(listOf(54, -1, -1, -1), yard, rules = LudoRules(homeAgain = false)).play(2, 0).first.turn)
    }

    @Test fun `without a capture a piece goes round again when the house says so`() {
        val rules = LudoRules(captureFirst = true)
        val round = game(listOf(49, -1, -1, -1), yard, rules = rules).roll(4).first
        assertEquals(listOf(50, 57, 0, 1), round.path(0, 0, 4))
        val earned = round.copy(sides = listOf(round.sides[0].copy(captured = true), round.sides[1]))
        assertEquals(listOf(50, 51, 52, 53), earned.path(0, 0, 4))
        assertFalse(LudoRules(captureFirst = true, capture = Capture.OFF).mustCapture)
    }

    @Test fun `the road is shared and every square is on it once`() {
        for (colour in 0..3) {
            val squares = ((0..50) + Spot.ROUND).map { Spot.square(colour, it) }
            assertEquals((0..51).toSet(), squares.toSet())
        }
        assertNull(Spot.square(1, 51))
        assertNull(Spot.square(1, -1))
        assertEquals(8, (0..51).count { Spot.isStart(it) || Spot.isStar(it) })
    }

    @Test fun `the first to bring all home wins, or the rest play on`() {
        val g = game(listOf(56, 56, 56, 55), listOf(3, -1, -1, -1), listOf(4, -1, -1, -1))
        val (won, events) = g.play(1, 3)
        assertTrue(won.over)
        assertEquals(listOf(0, 2, 1), won.ranking())
        assertTrue(events.none { it is Event.Again })
        assertThrows(IllegalStateException::class.java) { won.roll(1) }
        val on = game(listOf(56, 56, 56, 55), listOf(3, -1, -1, -1), listOf(4, -1, -1, -1), rules = LudoRules(playOn = true)).play(1, 3).first
        assertFalse(on.over)
        assertEquals(1, on.turn)
        // Seat 0 is finished, so after seat 2 it is seat 1 again.
        assertEquals(1, on.play(1, 0).first.play(1, 0).first.turn)
    }

    @Test fun `wrong calls are refused`() {
        val g = Ludo.new(LudoRules(), 2)
        assertThrows(IllegalStateException::class.java) { g.move(0) }
        assertThrows(IllegalArgumentException::class.java) { g.roll(7) }
        val waiting = g.roll(6).first
        assertThrows(IllegalStateException::class.java) { waiting.roll(2) }
        assertThrows(IllegalArgumentException::class.java) { game(listOf(0, -1, -1, -1), yard).roll(2).first.move(1) }
    }
}
