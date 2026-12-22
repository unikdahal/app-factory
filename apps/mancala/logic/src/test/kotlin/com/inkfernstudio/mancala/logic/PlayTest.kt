package com.inkfernstudio.mancala.logic

import org.junit.Assert.*
import org.junit.Test

class PlayTest {
    fun board(vararg pits: Int, rule: Rule = Rule.KALAH) = Board(rule, pits.toList())

    @Test
    fun opening() {
        val b = Board()
        assertEquals(48, b.cups.sum())
        assertEquals((0..5).toList(), b.legal())
        for (i in listOf(-1, 6, 7, Int.MAX_VALUE)) assertThrows(
            IllegalArgumentException::class.java
        ) {
            b.play(i)
        }
        assertThrows(IllegalArgumentException::class.java) { Board(cups = emptyList()) }
        assertThrows(IllegalArgumentException::class.java) {
            Board(cups = List(14) { Int.MAX_VALUE })
        }
        assertEquals(listOf(0, 5, 5, 5, 5, 4), b.play(0).cups.take(6))
        assertEquals(0, b.play(2).turn)
        assertEquals(1, b.play(2).score(0))
        assertEquals(listOf(3, 4, 5, 6), b.trace(2))
        assertTrue(0 !in b.play(0).legal())
    }

    @Test
    fun captureAndEnd() {
        val b = board(1, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 4, 0, 0)
        assertEquals(5, b.play(0).score(0))
        val end = board(1, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 4, 0, 0).play(0)
        assertTrue(end.over)
        assertEquals(1, end.score(1))
        assertEquals(0, end.winner)
        val lap = board(0, 0, 0, 0, 0, 12, 0, 1, 0, 0, 0, 4, 0, 0)
        assertTrue(13 !in lap.trace(5))
    }

    @Test
    fun oware() {
        val b = board(1, 0, 0, 0, 0, 2, 0, 1, 2, 4, 0, 0, 0, 0, rule = Rule.OWARE)
        assertEquals(5, b.play(5).score(0))
        assertEquals(
            0,
            b.copy(cups = b.cups.mapIndexed { i, v -> if (i == 9) 0 else v }).play(5).score(0),
        )
        val feed = board(1, 0, 0, 0, 0, 2, 0, 0, 0, 0, 0, 0, 0, 0, rule = Rule.OWARE)
        assertEquals(listOf(5), feed.legal())
        assertTrue(feed.copy(cups = listOf(1) + List(13) { 0 }).over)
        val lap = b.copy(cups = b.cups.mapIndexed { i, v -> if (i == 0) 12 else v })
        assertTrue(lap.trace(0).none { it == 0 || it == 6 || it == 13 })
        assertTrue(Board(Rule.OWARE, quiet = 79).play(0).over)
        assertTrue(b.copy(cups = b.cups.mapIndexed { i, v -> if (i == 6) 25 else v }).over)
    }

    @Test
    fun history() {
        val m = Match().move(2).move(0)
        assertEquals(m.board, m.at(2))
        assertEquals(Board(), m.at(0))
        val end =
            Board(
                cups =
                    List(14) {
                        when (it) {
                            6 -> 25
                            13 -> 23
                            else -> 0
                        }
                    }
            )
        assertEquals(0, end.winner)
        val s = Club().finish(Match(board = end))
        assertEquals(1, s.wins.values.sum())
        assertEquals(s.wins, s.finish(s.match!!).wins)
        assertTrue(Club().finish(Match(board = end, solo = false)).wins.isEmpty())
    }
}
