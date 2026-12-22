package com.inkfernstudio.twoplayerpack.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PositionsTest {
    private val e = Side.EMBER
    private val i = Side.INDIGO

    @Test fun `three in a row wins on the small board`() {
        val p = replay(Game.TICTACTOE, 3, e, listOf(0, 3, 1, 4, 2))
        assertEquals(e, p.winner)
        assertEquals(listOf(0, 1, 2), p.line)
        assertTrue(p.over)
        assertTrue(p.legal().isEmpty())
        assertThrows(IllegalArgumentException::class.java) { p.play(8) }
    }

    @Test fun `a full board without a line is a draw`() {
        val p = replay(Game.TICTACTOE, 3, e, listOf(0, 1, 2, 4, 3, 5, 7, 6, 8))
        assertTrue(p.over)
        assertNull(p.winner)
    }

    @Test fun `larger boards need four`() {
        val three = replay(Game.TICTACTOE, 5, e, listOf(6, 0, 7, 1, 8, 2))
        assertFalse(three.over)
        val four = three.play(9)
        assertEquals(e, four.winner)
        assertEquals(10, TicTacToe.lines(4).size)
        assertEquals(28, TicTacToe.lines(5).size)
        assertEquals(8, TicTacToe.lines(3).size)
    }

    @Test fun `diagonals don't wrap around the edge`() {
        TicTacToe.lines(5).forEach { l ->
            val step = kotlin.math.abs(l[1] % 5 - l[0] % 5)
            assertTrue(l.toList().zipWithNext().all { (a, b) -> kotlin.math.abs(b % 5 - a % 5) == step && step <= 1 })
        }
    }

    @Test fun `taken cells, cells off the board and unknown sizes are refused`() {
        val p = newPosition(Game.TICTACTOE, 3, e).play(4)
        listOf(4, -1, 9, Int.MAX_VALUE).forEach { assertThrows(IllegalArgumentException::class.java) { p.play(it) } }
        assertThrows(IllegalArgumentException::class.java) { newPosition(Game.TICTACTOE, 9, e) }
        assertThrows(IllegalArgumentException::class.java) { newPosition(Game.FOUR, 7, e).play(7) }
        assertThrows(IllegalArgumentException::class.java) { newPosition(Game.DOTS, 4, e).play(40) }
    }

    @Test fun `closing a box keeps the turn`() {
        val (top, bottom, left, right) = Dots.linesOf(4, 0).toList()
        var p = replay(Game.DOTS, 4, e, listOf(top, bottom, left)) as Dots
        assertEquals(i, p.turn)
        p = p.play(right)
        assertEquals(1, p.score(i))
        assertEquals(i, p.turn)
        assertEquals(i, p.boxes[0])
    }

    @Test fun `one line can close two boxes`() {
        val shared = Dots.linesOf(4, 0)[3]
        assertEquals(listOf(0, 1), Dots.boxesOf(4, shared))
        val rest = (Dots.linesOf(4, 0).toList() + Dots.linesOf(4, 1).toList()).distinct() - shared
        val p = replay(Game.DOTS, 4, e, rest + shared) as Dots
        assertEquals(2, p.score(Side.EMBER) + p.score(Side.INDIGO))
    }

    @Test fun `lines and boxes agree on every size`() {
        for (size in Game.DOTS.sizes) {
            val touches = (0 until size * size).flatMap { box -> Dots.linesOf(size, box).map { it to box } }
            for (line in 0 until 2 * size * (size + 1)) {
                assertEquals(touches.filter { it.first == line }.map { it.second }.sorted(), Dots.boxesOf(size, line).sorted())
            }
        }
    }

    @Test fun `a finger picks the closest free line`() {
        val b = Dots(4, e)
        val top = Dots.linesOf(4, 5)[0]
        assertEquals(top, Dots.nearest(b, 1.5f, 1.1f))
        assertEquals(Dots.linesOf(4, 5)[2], Dots.nearest(b, 1.05f, 1.5f))
        assertTrue(Dots.nearest(b.play(top), 1.5f, 1.1f) != top)
        assertEquals(0, Dots.nearest(b, -3f, -3f))
        assertNull(Dots.nearest(replay(Game.DOTS, 4, e, (0 until 40).toList()) as Dots, 1f, 1f))
    }

    @Test fun `every finished dots game shares out all boxes`() {
        for (size in Game.DOTS.sizes) {
            val end = replay(Game.DOTS, size, e, (0 until 2 * size * (size + 1)).toList()) as Dots
            assertTrue(end.over)
            assertEquals(size * size, end.score(e) + end.score(i))
        }
    }

    @Test fun `stones fall and columns fill up`() {
        var p: Position = newPosition(Game.FOUR, 7, e)
        repeat(6) { p = p.play(3) }
        assertFalse(3 in p.legal())
        assertThrows(IllegalArgumentException::class.java) { p.play(3) }
        assertEquals(e, (p as Four).at(3, 0))
        assertEquals(i, (p as Four).at(3, 5))
        assertNull((p as Four).at(2, 0))
    }

    @Test fun `four in a line wins in each direction`() {
        assertEquals(listOf(0, 1, 2, 3), replay(Game.FOUR, 7, e, listOf(0, 0, 1, 1, 2, 2, 3)).line)
        assertEquals(e, replay(Game.FOUR, 7, e, listOf(0, 1, 0, 1, 0, 1, 0)).winner)
        assertEquals(e, replay(Game.FOUR, 7, e, listOf(0, 1, 1, 2, 2, 3, 2, 3, 3, 6, 3)).winner)
        assertEquals(e, replay(Game.FOUR, 7, e, listOf(6, 5, 5, 4, 4, 3, 4, 3, 3, 0, 3)).winner)
        assertEquals(e, replay(Game.FOUR, 8, e, listOf(7, 0, 7, 0, 7, 0, 7)).winner)
    }

    @Test fun `the number of lines of four is right`() {
        assertEquals(69, Four.masks(7).size)
        assertEquals(107, Four.masks(8).size)
    }
}
