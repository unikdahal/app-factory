package com.inkfernstudio.logicbox.logic

import com.inkfernstudio.logicbox.logic.puzzles.*
import org.junit.Assert.*
import org.junit.Test

class PathsTest {
    @Test
    fun route() {
        assertThrows(IllegalArgumentException::class.java) { journey(400) }
        for (i in 0..399) {
            val p = journey(i)
            assertEquals(i % 20, p.kind.ordinal)
            assertEquals(1, solve(p).count)
        }
    }

    @Test
    fun editors() {
        val p = generate(Kind.SUDOKU, 4, 0, 9)
        val answer = solve(p).answer
        val why = reason(Session(p, answer))
        assertEquals(3, why.eliminated.size)
        assertEquals(answer[why.i], why.value)
        assertEquals(p, p.edit(-1, 3))
        assertEquals(0, solve(p.edit(why.i, why.eliminated.first())).count)
        val saturday = java.time.LocalDate.of(2028, 2, 26).toEpochDay()
        assertEquals(mix(saturday), mix(saturday + 1))
        assertNotEquals(mix(saturday), mix(saturday + 7))
        assertEquals(1, solve(mix(saturday)).count)
        assertEquals(20, booklet(Kind.STARS, 4, 2, 4).size)
        val book = booklet(Kind.TENTS, 4, 0, 3)
        assertEquals(20, book.size)
        assertEquals(20, book.map { it.puzzle.copy(seed = 0) }.distinct().size)
        assertTrue(book.all { valid(it.puzzle, it.answer) })
    }

    @Test
    fun extra() {
        assertEquals(5, sandwich(listOf(1, 3, 2, 4)))
        assertTrue(weights(listOf(1, 2, 1, 2), 4))
        assertFalse(weights(listOf(1, 2, 1, 2), 5))
        assertEquals(2, groups(2, listOf(1, 2, 2, 1), 1).size)
        assertTrue(
            permutation(listOf(1, 2, 3, 0), true) in listOf(listOf(1, 3, 0, 2), listOf(2, 0, 3, 1))
        )
    }
}
