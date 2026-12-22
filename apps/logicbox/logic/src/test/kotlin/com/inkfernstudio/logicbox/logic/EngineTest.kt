package com.inkfernstudio.logicbox.logic

import com.inkfernstudio.logicbox.logic.puzzles.*
import org.junit.Assert.*
import org.junit.Test

class EngineTest {
    @Test
    fun examples() {
        assertEquals(2, visible(listOf(2, 1, 4, 3)))
        assertEquals(listOf(2, 1), runs(listOf(1, 1, 2, 1)))
        assertEquals(listOf(0), runs(List(6) { 2 }))
        assertTrue(balanced(listOf(1, 1, 2, 2)))
        assertFalse(balanced(listOf(1, 1, 1, 2)))
        assertEquals(3, around(4, 0, true).size)
        assertEquals(2, around(4, 0).size)
        assertEquals(8, around(4, 5, true).size)
        assertThrows(IllegalArgumentException::class.java) {
            generate(Kind.TENTS, Int.MAX_VALUE, 1, 42)
        }
        assertThrows(IllegalArgumentException::class.java) { generate(Kind.SUDOKU, 5, 1, 42) }
        val p = generate(Kind.SUDOKU, 4, 1, 42)
        assertFalse(valid(p, emptyList()))
        assertFalse(valid(p, List(16) { Int.MAX_VALUE }))
        assertFalse(valid(p, List(16) { 1 }))
        assertEquals(2, solve(p.copy(fixed = List(16) { 0 })).count)
        assertEquals(0, solve(p.copy(fixed = List(16) { 1 })).count)
        assertEquals(-1, solve(p, 0).count)
    }

    @Test
    fun generated() {
        for (k in Kind.entries) for (n in k.sizes) for (d in 0..2) for (seed in 1L..4L) {
            val puzzle = generate(k, n, d, seed)
            assertEquals(puzzle, generate(k, n, d, seed))
            val proof = solve(puzzle)
            assertEquals("$k $n $seed $d", 1, proof.count)
            assertTrue(valid(puzzle, proof.answer))
            assertTrue(puzzle.fixed.contains(0))
        }
    }

    @Test
    fun datesAndMoves() {
        val day = java.time.LocalDate.of(2028, 2, 29).toEpochDay()
        assertEquals(5, daily(day).distinct().size)
        assertEquals(daily(day), daily(day))
        assertEquals(1, Journal().visit(day).visit(day).days.size)
        val p = generate(Kind.LIGHTS, 4, 0, 1)
        val s = Session(p, solve(p).answer)
        val i = s.cells.indexOf(0)
        val clue = s.cells.indexOfFirst { it != 0 }
        if (clue >= 0) assertEquals(s, s.set(clue, 1))
        assertEquals(s, s.set(-1, 1))
        assertEquals(s, s.set(i, Int.MAX_VALUE))
        assertEquals(s, s.set(i, 1).undo())
        val bad = s.set(i, 3 - s.answer[i])
        assertEquals(1, bad.errors)
        assertEquals(2,bad.checked().checked().misses)
        assertEquals(0, bad.hint().errors)
        assertTrue(s.copy(cells = s.answer).complete)
        assertFalse(s.complete)
    }
}
