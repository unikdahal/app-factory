package com.inkfernstudio.logicbox.logic

import com.inkfernstudio.logicbox.logic.puzzles.*
import org.junit.Assert.*
import org.junit.Test

class ExamplesTest {
    private fun digits(s: String) = s.filter { it.isDigit() }.map { it.digitToInt() }

    private val blanks = List(16) { 0 }

    @Test
    fun exactSightLines() {
        val clues = listOf(4, 3, 2, 1, 4, 3, 2, 1, 1, 2, 2, 2, 1, 2, 2, 2).map { listOf(it) }
        val p = Puzzle(Kind.TOWERS, 4, blanks, side = clues)
        val c = digits("1234 2341 3412 4123")
        assertTrue(valid(p, c))
        assertFalse(valid(p, c.reversed()))
        assertFalse(valid(p.copy(kind = Kind.SUDOKU), c))
        assertTrue(valid(p.copy(kind = Kind.SUDOKU), digits("1234 3412 2341 4123")))
    }

    @Test
    fun minesAndShadows() {
        val c = digits("2122 1122 2222 2222")
        val m = Puzzle(Kind.MINES, 4, blanks, walls = listOf(3) + List(15) { -1 })
        assertTrue(valid(m, c))
        assertFalse(valid(m, c.mapIndexed { i, v -> if (i == 5) 2 else v }))
        val lights = Puzzle(Kind.LIGHTS, 4, blanks)
        val diagonal = digits("1222 2122 2212 2221")
        assertTrue(valid(lights, diagonal))
        assertFalse(valid(lights, diagonal.mapIndexed { i, v -> if (i == 5) 2 else v }))
        assertFalse(valid(lights, diagonal.mapIndexed { i, v -> if (i == 1) 1 else v }))
    }

    @Test
    fun touchingAndPairing() {
        val c = digits("2122 2221 1222 2212")
        val star = Puzzle(Kind.STARS, 4, blanks)
        assertTrue(valid(star, c))
        assertFalse(valid(star, digits("1222 2122 2212 2221")))
        val p =
            star.copy(
                kind = Kind.TENTS,
                walls = List(16) { if (it in listOf(0, 6, 9, 15)) 10 else -1 },
                side = List(16) { listOf(1) },
            )
        assertTrue(valid(p, c))
        assertFalse(
            valid(p.copy(walls = List(16) { if (it in listOf(0, 2, 6, 15)) 10 else -1 }), c)
        )
    }

    @Test
    fun pairsAndRuns() {
        val c = digits("1122 1212 2121 2211")
        assertTrue(valid(Puzzle(Kind.BINARY, 4, blanks), c))
        assertFalse(valid(Puzzle(Kind.BINARY, 4, blanks), digits("1122 1122 2211 2211")))
        val lines = listOf(listOf(2), listOf(1, 1), listOf(1, 1), listOf(2))
        val p = Puzzle(Kind.PICTURE, 4, blanks, side = lines + lines + List(8) { emptyList() })
        assertTrue(valid(p, c))
        assertFalse(valid(p, List(16) { 1 }))
    }
}
