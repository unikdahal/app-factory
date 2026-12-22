package com.inkfernstudio.ludosnakes.logic

import dev.factory.core.JsonStore
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class HouseTest {
    private val you = Player("Maya", 0)
    private val rivals = List(3) { Player("Rival $it", it + 1) }

    private fun Table.finish(): Table {
        var t = this
        var guard = 0
        while (!t.over) {
            check(++guard < 50_000)
            t = if (t.next == Next.ROLL) t.roll(if (t.ownDice) List(t.diceNeeded) { guard % 6 + 1 } else null).first
            else t.choose(if (t.current.person) t.options.last() else t.phoneChoice()).first
        }
        return t
    }

    private fun quick(id: Long, name: String = "Maya") =
        Table(id, listOf(Player(name, 0), Player("Asha", 1)), DiceBox("game $id"), climb = Climb.new(SnakeRules.QUICK, "QUICK_HILL", 2))

    @Test fun `every house on the road can be played and won`() {
        assertEquals((1..18).toList(), Road.STOPS.map { it.number })
        for (stop in Road.STOPS) {
            val wins = (0 until 60).count { tries ->
                val table = stop.table(1, you.copy(skill = Skill.SHARP), rivals.take(stop.foes.size), tries, 0)
                table.finish().winner == 0
            }
            println("house ${stop.number}: $wins of 60")
            assertTrue("house ${stop.number} is won $wins times in 60", wins >= 8)
        }
    }

    @Test fun `the first try has the same dice for everybody and the next one doesn't`() {
        val stop = Road.of(1)
        assertEquals((1..50).map(stop.box(0)::face), (1..50).map(Road.of(1).box(0)::face))
        assertNotEquals((1..50).map(stop.box(0)::face), (1..50).map(stop.box(1)::face))
        assertEquals(18, Road.of(99).number)
        assertEquals(1, Road.of(-4).number)
    }

    @Test fun `set positions break no rule`() {
        for (stop in Road.STOPS) {
            val table = stop.table(1, you, rivals.take(stop.foes.size), 0, 0)
            val g = table.ludo ?: continue
            for (side in g.sides.indices) for (step in g.sides[side].steps) {
                assertTrue(step in -1..56)
                val square = Spot.square(g.sides[side].colour, step) ?: continue
                if (!g.isSafe(square)) assertTrue("house ${stop.number} shares square $square", g.sides.indices.none { it != side && g.on(it, square).isNotEmpty() })
            }
        }
    }

    @Test fun `a day has one table, leap days included`() {
        for (day in listOf("2026-12-22", "2028-02-29", "2027-01-01")) {
            assertEquals(Daily.table(1, day, you, rivals, 0), Daily.table(1, day, you, rivals, 0))
            assertTrue(Daily.table(1, day, you, rivals, 0).finish().over)
        }
        val kinds = (1..28).map { Daily.kind("2027-02-" + it.toString().padStart(2, '0')) }
        assertTrue(Kind.LUDO in kinds && Kind.SNAKES in kinds)
    }

    @Test fun `several tables stay standing and the last one played is in front`() {
        var house = House()
        for (id in 1L..8L) house = house.put(quick(id), id)
        assertEquals(House.KEEP_TABLES, house.tables.size)
        assertEquals(8, house.tables.first().id)
        house = house.put(house.table(5)!!, 99)
        assertEquals(5, house.tables.first().id)
        assertEquals(99, house.tables.first().touched)
        assertNull(house.clear(5).table(5))
        assertEquals(8, house.lastId)
    }

    @Test fun `a finished game is written down once, with its dice`() {
        val end = quick(3).finish()
        val house = House().put(end, 1).finish(end, 2)
        assertTrue(house.tables.isEmpty())
        val chapter = house.book.single()
        assertEquals(end.log, chapter.log)
        assertEquals(emptyList<Int>(), chapter.box.mismatches(chapter.log))
        assertEquals(end.log.size, house.dice.total)
        assertEquals(house, house.finish(end, 3))
        assertThrows(IllegalStateException::class.java) { House().finish(quick(4), 1) }
    }

    @Test fun `own dice have their own count`() {
        val end = quick(3).copy(ownDice = true).finish()
        val house = House().finish(end, 1)
        assertEquals(0, house.dice.total)
        assertEquals(end.log.size, house.ownDice.total)
        assertEquals(end.log, house.book.single().log)
    }

    @Test fun `winning lights the lamp and two tries open the next house`() {
        assertEquals(listOf(1, 2, 3), (1..18).filter { House().opened(it) })
        assertEquals(1, House().nextStop)
        assertTrue(House(lamps = setOf(3)).opened(4))
        assertEquals(2, House(lamps = setOf(1)).nextStop)
        assertFalse(House(tries = mapOf(3 to 1)).opened(4))
        assertTrue(House(tries = mapOf(3 to 2)).opened(4))
        assertNull(House(lamps = (1..18).toSet()).nextStop)
        val won = generateSequence(0) { it + 1 }.map { Road.of(1).table(9, you, rivals.take(1), it, 0).finish() }.first { it.winner == 0 }
        val house = House().finish(won, 1)
        assertEquals(setOf(1), house.lamps)
        assertEquals(1, house.tries[1])
    }

    @Test fun `a day keeps the first result`() {
        val end = Daily.table(1, "2026-12-22", you, rivals, 0).finish()
        val once = House().finish(end, 1)
        val place = once.days.getValue("2026-12-22")
        assertTrue(place in 1..3)
        assertEquals(place, once.finish(end.copy(id = 2), 2).days["2026-12-22"])
    }

    @Test fun `paintings open with lamps`() {
        assertTrue(House().owns(Paint.COURTYARD))
        assertFalse(House().owns(Paint.MONSOON))
        assertTrue(House(lamps = setOf(1, 2, 3)).owns(Paint.MONSOON))
        assertTrue(Paint.entries.all { it.lamps <= Road.STOPS.size })
    }

    @Test fun `people are told apart by name and phone players aren't counted`() {
        var house = House()
        house = house.finish(quick(1, "Maya").finish(), 1)
        house = house.finish(quick(2, " maya ").finish(), 2)
        val all = house.standings()
        assertEquals(2, all.size)
        assertEquals(2, all.sumOf { it.wins })
        assertEquals(setOf(2), all.map { it.games }.toSet())
        assertEquals(house.dice.total, all.sumOf { it.rolls })
        assertEquals(emptyList<Standing>(), House().standings())
    }

    @Test fun `a hundred long games stay a small file`() {
        val file = File.createTempFile("house", ".json")
        val four = List(4) { Player("Somebody $it", it) }
        val end = Table(1, four, DiceBox("s".repeat(32)), ludo = Ludo.new(LudoRules.CLASSIC, 4)).finish()
        var house = House()
        for (id in 1L..120L) house = house.finish(end.copy(id = id), id)
        assertEquals(House.KEEP_CHAPTERS, house.book.size)
        val store = JsonStore(file, House.serializer(), House())
        store.save(house)
        assertEquals(house, store.load())
        assertTrue("${file.length()}", file.length() < 400_000)
        file.delete()
    }

    @Test fun `a broken file starts clean and is kept aside`() {
        val file = File.createTempFile("house", ".json")
        file.writeText("{\"version\":1,\"tables\":[{")
        assertEquals(House(), JsonStore(file, House.serializer(), House()).load())
        assertTrue(File(file.path + ".bad").delete())
        file.delete()
    }
}
