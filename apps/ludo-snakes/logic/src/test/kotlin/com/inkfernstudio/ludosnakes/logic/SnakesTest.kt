package com.inkfernstudio.ludosnakes.logic

import org.junit.Assert.*
import org.junit.Test

class SnakesTest {
    private fun game(vararg at: Int, rules: SnakeRules = SnakeRules(), hill: String = "OLD_ROAD", turn: Int = 0) =
        Climb.new(rules, hill, at.size).copy(squares = at.toList(), turn = turn)

    @Test fun `every board is sound`() {
        assertEquals(Hill.ALL.size, Hill.ALL.map { it.id }.toSet().size)
        for (hill in Hill.ALL) {
            val starts = hill.ladders.keys + hill.snakes.keys
            val ends = hill.ladders.values + hill.snakes.values
            assertEquals("${hill.id}: a square starts two things", hill.ladders.size + hill.snakes.size, starts.size)
            assertEquals("${hill.id}: two things end on one square", ends.size, ends.toSet().size)
            assertTrue("${hill.id}: one leads into the next", ends.none { it in starts })
            assertTrue(hill.ladders.all { (from, to) -> to > from && hill.cell(from).second < hill.cell(to).second })
            assertTrue(hill.snakes.all { (from, to) -> to < from && hill.cell(from).second > hill.cell(to).second })
            assertTrue(hill.last !in starts && hill.last !in ends && 1 !in ends)
            // Never six snakes side by side, or somebody could be stuck for good.
            assertTrue((1..hill.last).windowed(6).none { six -> six.all { it in hill.snakes } })
        }
    }

    @Test fun `rows run back and forth`() {
        val hill = Hill.of("OLD_ROAD")
        assertEquals(0 to 0, hill.cell(1))
        assertEquals(9 to 0, hill.cell(10))
        assertEquals(9 to 1, hill.cell(11))
        assertEquals(0 to 9, hill.cell(100))
        assertEquals(100, (1..100).map(hill::cell).toSet().size)
        assertThrows(IllegalArgumentException::class.java) { hill.cell(101) }
        assertEquals("OLD_ROAD", Hill.of("nowhere").id)
    }

    @Test fun `ladders lift and snakes slide`() {
        val (up, climbed) = game(1, 0).roll(1)
        assertEquals(23, up.squares[0])
        assertEquals(Event.Climbed(0, 2, 23), climbed.filterIsInstance<Event.Climbed>().single())
        val (down, slid) = game(15, 0).roll(2)
        assertEquals(6, down.squares[0])
        assertEquals(Event.Slid(0, 17, 6), slid.filterIsInstance<Event.Slid>().single())
        assertEquals(1, down.turn)
    }

    @Test fun `kind snakes slide half as far`() {
        assertEquals(11, game(15, 0, rules = SnakeRules(kindSnakes = true)).roll(2).first.squares[0])
    }

    @Test fun `the last square needs the exact number, turns you back, or takes anything`() {
        val (wait, events) = game(97, 0).roll(5)
        assertEquals(97, wait.squares[0])
        assertEquals(Event.Waited(0, 3), events[1])
        val (back, bounced) = game(98, 0, rules = SnakeRules(finish = Finish.BOUNCE)).roll(5)
        assertEquals(listOf(99, 100, 99, 98, 97), (bounced[1] as Event.Walked).path)
        assertEquals(97, back.squares[0])
        assertTrue(game(98, 0, rules = SnakeRules(finish = Finish.ANY)).roll(5).first.over)
        assertTrue(game(98, 0).roll(2).first.over)
    }

    @Test fun `a six rolls again and the third one passes`() {
        val one = game(1, 1, rules = SnakeRules()).roll(6).first
        assertEquals(0, one.turn)
        val three = one.copy(sixes = 2).roll(6)
        assertEquals(1, three.first.turn)
        assertEquals(one.squares, three.first.squares)
        assertEquals(1, game(1, 1, rules = SnakeRules(sixAgain = false)).roll(6).first.turn)
    }

    @Test fun `a six to start`() {
        val rules = SnakeRules(sixToStart = true)
        assertEquals(0, game(0, 0, rules = rules).roll(5).first.squares[0])
        assertEquals(1, game(0, 0, rules = rules).roll(6).first.squares[0])
        assertEquals(6, game(3, 0, rules = rules).roll(3).first.squares[0])
    }

    @Test fun `roll two and pick one`() {
        val rules = SnakeRules(pickOne = true)
        val waiting = game(15, 0, rules = rules).roll(2, 3).first
        assertEquals(listOf(2, 3), waiting.dice)
        assertEquals(18, waiting.pick(3).first.squares[0])
        assertEquals(6, waiting.landing(2))
        assertThrows(IllegalArgumentException::class.java) { waiting.pick(5) }
        assertThrows(IllegalStateException::class.java) { waiting.roll(1, 2) }
        assertThrows(IllegalArgumentException::class.java) { game(15, 0, rules = rules).roll(2) }
        // Two of the same leave nothing to pick.
        assertEquals(19, game(15, 0, rules = rules).roll(4, 4).first.squares[0])
    }

    @Test fun `bumping costs five squares and never goes under the board`() {
        val rules = SnakeRules(meet = Meet.BUMP)
        val (next, events) = game(10, 12, rules = rules).roll(2)
        assertEquals(listOf(12, 7), next.squares)
        assertEquals(Event.Bumped(0, 1, 12, 7), events.filterIsInstance<Event.Bumped>().single())
        assertEquals(listOf(3, 0), game(0, 3, rules = rules).roll(3).first.squares)
        assertEquals(listOf(12, 12), game(10, 12).roll(2).first.squares)
    }

    @Test fun `playing on finds every place`() {
        val on = game(99, 98, 50, rules = SnakeRules(playOn = true)).roll(1).first
        assertFalse(on.over)
        assertEquals(1, on.turn)
        val end = on.roll(2).first
        assertTrue(end.over)
        assertEquals(listOf(0, 1, 2), end.ranking())
    }

    @Test fun `every board ends in a sensible number of rolls`() {
        val range = mapOf("QUICK_HILL" to 6..40, "GARDEN" to 14..70, "OLD_ROAD" to 20..90, "MONSOON" to 20..110)
        for (hill in Hill.ALL) {
            val lengths = (1..300).map { round ->
                val box = DiceBox("length $round ${hill.id}")
                var g = Climb.new(SnakeRules(sixAgain = false), hill.id, 2)
                var n = 0
                while (!g.over) g = g.roll(box.face(++n)).first
                n / 2
            }
            assertTrue("${hill.id}: ${lengths.average()}", lengths.average().toInt() in range.getValue(hill.id))
        }
    }
}
