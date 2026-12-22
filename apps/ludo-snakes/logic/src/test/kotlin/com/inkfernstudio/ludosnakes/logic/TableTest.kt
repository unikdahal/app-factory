package com.inkfernstudio.ludosnakes.logic

import dev.factory.core.JsonStore
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class TableTest {
    private val people = listOf(Player("Maya", 0), Player("Asha", 1), Player("Tiger", 2, Skill.SHARP))

    private fun ludo(key: String = "t", players: List<Player> = people, rules: LudoRules = LudoRules.QUICK) =
        Table(1, players, DiceBox(key, "w"), ludo = Ludo.new(rules, players.size))

    private fun snakes(rules: SnakeRules = SnakeRules.THINKING, players: List<Player> = people, key: String = "t") =
        Table(2, players, DiceBox(key, "w"), climb = Climb.new(rules, "GARDEN", players.size))

    /** Plays with [chooser] for everybody until the end. */
    private fun Table.finish(limit: Int = 60_000, chooser: (Table) -> Int = { if (it.current.person) it.options.first() else it.phoneChoice() }): Table {
        var t = this
        var guard = 0
        while (!t.over) {
            check(++guard < limit) { "the game never ends" }
            t = if (t.next == Next.ROLL) t.roll().first else t.choose(chooser(t)).first
        }
        return t
    }

    @Test fun `the same box and choices give the same game`() {
        assertEquals(ludo().finish(), ludo().finish())
        assertEquals(snakes().finish(), snakes().finish())
        assertNotEquals(ludo().finish().log, ludo("other").finish().log)
    }

    @Test fun `every die in a finished game is the one that was promised`() {
        for (table in listOf(ludo().finish(), snakes().finish(), snakes(SnakeRules.CLASSIC).finish())) {
            assertEquals(emptyList<Int>(), table.box.mismatches(table.log))
            assertEquals((1..table.log.size).toList(), table.log.map { it.number })
        }
    }

    @Test fun `every house rule and preset comes to an end`() {
        val rules = LudoRules.PRESETS + listOf(
            LudoRules(pieces = 4, leave = Leave.ANY, stars = false, blocks = true, captureFirst = true),
            LudoRules(pieces = 1, sixAgain = false, captureFirst = true),
            LudoRules(capture = Capture.START, captureFirst = true, blocks = true, startOut = 4),
        )
        for ((i, r) in rules.withIndex()) for (n in 2..4) {
            val players = List(n) { Player("P$it", it, Skill.entries[(it + i) % 3]) }
            val end = ludo("rules $i $n", players, r).finish()
            assertEquals(n, end.ranking().toSet().size)
            if (r.playOn) assertEquals(n - 1, end.ludo!!.places.size)
        }
        for ((i, r) in SnakeRules.PRESETS.withIndex()) for (n in 2..4) {
            assertEquals(n, snakes(r, List(n) { Player("P$it", it) }, "s $i $n").finish().ranking().toSet().size)
        }
    }

    @Test fun `a table is saved in the middle of a choice and read back the same`() {
        val file = File.createTempFile("house", ".json")
        val store = JsonStore(file, House.serializer(), House())
        var t = ludo(rules = LudoRules(startOut = 2))
        while (t.next != Next.CHOOSE || t.options.size < 2) t = if (t.next == Next.ROLL) t.roll().first else t.choose(t.options.first()).first
        store.save(House().put(t, 5))
        val back = store.load().tables.single()
        assertEquals(t.copy(touched = 5), back)
        assertEquals(t.copy(touched = 5).finish(), back.finish())
        file.delete()
    }

    @Test fun `own dice are typed in, counted and never mixed with the phone's`() {
        val table = snakes(SnakeRules.CLASSIC).copy(ownDice = true)
        assertThrows(IllegalArgumentException::class.java) { table.roll() }
        assertThrows(IllegalArgumentException::class.java) { table.roll(listOf(7)) }
        assertThrows(IllegalArgumentException::class.java) { table.roll(listOf(1, 2)) }
        val next = table.roll(listOf(5)).first
        assertEquals(Roll(0, 5, null), next.log.single())
        assertEquals(5, next.climb!!.squares[0])
        assertThrows(IllegalArgumentException::class.java) { ludo().roll(listOf(3)) }
    }

    @Test fun `a choice can be taken back with the same roll, until a person rolls again`() {
        var t = ludo(rules = LudoRules(startOut = 2, sixAgain = false, captureAgain = false))
        while (t.next != Next.CHOOSE || t.options.size < 2) t = if (t.next == Next.ROLL) t.roll().first else t.choose(t.options.first()).first
        assertTrue(t.current.person)
        val moved = t.choose(t.options.last()).first
        assertTrue(moved.mayTakeBack)
        val again = moved.takeBack()
        assertEquals(t.ludo, again.ludo)
        assertEquals(t.log, again.log)
        assertEquals(1, again.takenBack)
        assertFalse(again.mayTakeBack)
        var on = moved
        while (!(on.next == Next.ROLL && on.current.person)) on = if (on.next == Next.ROLL) on.roll().first else on.choose(on.phoneChoice()).first
        assertTrue(on.mayTakeBack)
        assertFalse(on.roll().first.mayTakeBack)
    }

    @Test fun `phone rolls stay in the dice book after a choice is taken back`() {
        val two = listOf(Player("Maya", 0), Player("Tiger", 2, Skill.STEADY))
        var t = snakes(players = two)
        while (t.next != Next.CHOOSE) t = t.roll().first
        while (!t.current.person || t.next != Next.CHOOSE) t = if (t.next == Next.ROLL) t.roll().first else t.choose(t.phoneChoice()).first
        var on = t.choose(t.options.min()).first
        while (on.current.person && on.next == Next.CHOOSE) on = on.choose(on.options.min()).first
        if (!on.current.person) {
            on = on.roll().first
            val rolls = on.log.size
            val back = on.takeBack()
            assertEquals(rolls, back.log.size)
            assertEquals(rolls + 1, back.nextNumber)
        }
    }

    @Test fun `a careful player beats a gentle one, and a steady one too`() {
        fun wins(a: Skill, b: Skill, games: Int = 240) = (1..games).count { n ->
            // Both take the first seat equally often.
            val first = n % 2
            val players = if (first == 0) listOf(Player("a", 0, a), Player("b", 1, b)) else listOf(Player("b", 1, b), Player("a", 0, a))
            ludo("skill $n", players, LudoRules(startOut = 1)).finish().winner == first
        }
        val gentle = wins(Skill.SHARP, Skill.GENTLE)
        val steady = wins(Skill.SHARP, Skill.STEADY)
        val middle = wins(Skill.STEADY, Skill.GENTLE)
        println("sharp-gentle $gentle, sharp-steady $steady, steady-gentle $middle of 240")
        assertTrue("$gentle", gentle > 160)
        assertTrue("$steady", steady > 126)
        assertTrue("$middle", middle > 140)
    }

    @Test fun `picking well matters in snakes and ladders`() {
        val wins = (1..300).count { n ->
            val first = n % 2
            val players = if (first == 0) listOf(Player("a", 0, Skill.SHARP), Player("b", 1, Skill.GENTLE)) else listOf(Player("b", 1, Skill.GENTLE), Player("a", 0, Skill.SHARP))
            snakes(players = players, key = "pick $n").finish().winner == first
        }
        println("snakes sharp-gentle $wins of 300")
        assertTrue("$wins", wins > 200)
    }

    @Test fun `a hint is always a legal move with a reason`() {
        var t = ludo(rules = LudoRules(startOut = 2, blocks = true))
        var seen = 0
        while (!t.over) t = if (t.next == Next.ROLL) t.roll().first else {
            val (piece, _) = Rival.hint(t.ludo!!)
            assertTrue(piece in t.options)
            seen++
            t.choose(piece).first
        }
        assertTrue(seen > 20)
    }

    @Test fun `phone players think quickly`() {
        val start = System.nanoTime()
        val end = ludo("speed", List(4) { Player("P$it", it, Skill.SHARP) }, LudoRules()).finish()
        val each = (System.nanoTime() - start) / 1e6 / end.log.size
        assertTrue("$each ms a turn", each < 20)
    }

    @Test fun `events add up to the marks`() {
        var t = ludo("marks", List(4) { Player("P$it", it, Skill.SHARP) }, LudoRules(startOut = 2))
        var caught = 0
        while (!t.over) {
            val (next, events) = if (t.next == Next.ROLL) t.roll() else t.choose(t.phoneChoice())
            caught += events.count { it is Event.Caught }
            t = next
        }
        assertTrue(caught > 0)
        assertEquals(caught, t.marks.sumOf { it.caught })
        assertEquals(caught, t.marks.sumOf { it.lost })
    }
}
