package com.inkfernstudio.mancala.logic

import org.junit.Assert.*
import org.junit.Test

class ExtraTest {
    @Test fun savedAwards() {
        val b = Board(cups=listOf(1,0,1,0,0,0,0,1,0,0,0,7,0,0))
        val game = Club().register(Match(b),0).register(Match(),2)
        assertEquals(setOf(0,1,2),game.badges)
        val file = java.io.File.createTempFile("match","json").apply { deleteOnExit() }
        val store = dev.factory.core.JsonStore(file,Club.serializer(),Club())
        store.save(game)
        assertEquals(game,store.load())
    }
    @Test
    fun variants() {
        assertEquals(8, Rule.entries.size)
        assertEquals(36, Board(Rule.SHORT).cups.sum())
        assertEquals(72, Board(Rule.DEEP).cups.sum())
        assertEquals(
            1,
            Board(Rule.LONE, listOf(1, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0)).play(0).score(0),
        )
        assertEquals(
            3,
            Board(Rule.SINGLE, listOf(1, 0, 0, 0, 0, 2, 0, 1, 2, 4, 0, 0, 0, 0)).play(5).score(0),
        )
        val p = Board(Rule.PALLANGUZHI, listOf(1, 0, 0, 6, 1, 1, 1, 0, 1, 1, 1, 1, 1, 1, 1, 0))
        assertEquals(6, p.play(0).score(0))
        assertEquals(0, Board(Rule.CONGKAK).play(0).turn)
        for (r in Rule.entries) for (seed in 0L..3L) {
            var b = Board(r)
            val total = b.cups.sum()
            var count = 0
            while (!b.over) {
                val i = b.pick(0, seed * 500 + count)
                b = b.play(i)
                assertEquals(total, b.cups.sum())
                assertTrue(count++ < 5000)
            }
        }
    }

    @Test
    fun challengeBank() {
        val all = exercises()
        assertEquals(200, all.map { it.b.cups }.distinct().size)
        all.forEach { p ->
            assertEquals(
                listOf(p.answer),
                p.b.legal().filter { p.b.play(it).score(0) - p.b.score(0) == p.goal },
            )
        }
        assertEquals(all, exercises())
        assertTrue(all.zipWithNext().all { it.first.difficulty <= it.second.difficulty })
    }

    @Test
    fun coachAndCup() {
        val m = Match().move(2).move(0).move(7)
        assertEquals(2, coach(m).size)
        assertTrue(coach(m).all { it.best in m.at(it.index).legal() && it.cost >= 0 })
        val start = draw(1)
        assertEquals(7, start.size)
        assertEquals(7, start.distinct().size)
        assertEquals(start, draw(1))
        assertEquals(3, advance(start, 2).size)
        assertEquals(1, advance(advance(start, 2), 3).size)
        val final =
            Match(
                board = Board(cups = List(14) { if (it == 6) 48 else 0 }),
                field = listOf(1),
                country = 1,
            )
        val s = Club().finish(final)
        assertEquals(1, s.cups)
        assertEquals(1, s.level)
        assertEquals(setOf(1), s.stamps)
        assertEquals(1, s.finish(s.match!!).cups)
        assertEquals(2, s.copy(solved = (0..9).toSet()).level)
    }
}
