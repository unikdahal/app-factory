package com.inkfernstudio.mancala.logic

import org.junit.Assert.*
import org.junit.Test

class LadderTest {
    @Test
    fun seededSeason() {
        val points = IntArray(5)
        val margins = IntArray(5)
        for (rule in listOf(Rule.KALAH, Rule.OWARE)) for (strong in 1..4) for (seed in
            0L until 24) {
            var b = Board(rule)
            var n = 0
            while (!b.over) {
                val level = if (b.turn == seed.toInt() % 2) strong else strong - 1
                val i = b.pick(level, seed * 1000 + n)
                if (n == 0) assertEquals(i, b.pick(level, seed * 1000))
                b = b.play(i)
                assertEquals(48, b.cups.sum())
                assertTrue(n++ < 4000)
            }
            if (b.winner >= 0) margins[strong] += if (b.winner == seed.toInt() % 2) 1 else -1
            if (b.winner >= 0) points[if (b.winner == seed.toInt() % 2) strong else strong - 1]++
        }
        println(points.toList())
        println(margins.toList())
        assertTrue(margins.drop(1).all { it > 0 })
        assertTrue(points.last() > points.first())
    }
}
