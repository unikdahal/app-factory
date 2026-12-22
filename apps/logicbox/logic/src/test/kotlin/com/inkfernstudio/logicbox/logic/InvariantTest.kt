package com.inkfernstudio.logicbox.logic

import com.inkfernstudio.logicbox.logic.puzzles.*
import org.junit.Assert.*
import org.junit.Test

class InvariantTest {
    @Test fun extraConstraints() {
        val all = List(16) { 0 }
        val latin = List(16) { (it / 4 + it % 4) % 4 + 1 }
        val dots = List(16) { if (latin[it] == 4 || it % 4 == 3) 0 else 1 }
        val p = Puzzle(Kind.DOTS, 4, all, marks = dots)
        assertTrue(valid(p, latin))
        assertFalse(valid(p.copy(marks = all), latin))
        val f = p.copy(kind = Kind.FUTOSHIKI, marks = dots.map { if (it == 1) 2 else 1 })
        assertTrue(valid(f, latin))
        assertFalse(valid(f, latin.reversed()))
        val domino = p.copy(kind = Kind.DOMINO)
        assertTrue(valid(domino, List(16) { if (it % 2 == 0) 2 else 4 }))
        assertFalse(valid(domino, List(16) { 2 }))
        val magnets = p.copy(kind = Kind.MAGNETS, side = List(16) { listOf(2) })
        assertTrue(valid(magnets, List(16) { 1 + (it / 4 + it) % 2 }))
        assertFalse(valid(magnets, List(16) { 3 }))
        val mosaic = p.copy(kind = Kind.MOSAIC, marks = List(16) { 1 })
        assertTrue(valid(mosaic, List(16) { 2 }))
        assertFalse(valid(mosaic, List(16) { 1 }))
        val regions = List(16) { it / 4 + 1 }
        val rectangles = p.copy(kind = Kind.RECTANGLES, marks = List(16) { if (it % 4 == 0) 4 else 0 })
        assertTrue(valid(rectangles, regions))
        assertFalse(valid(rectangles, List(16) { 1 }))
        val sight = p.copy(kind = Kind.SIGHT, walls = List(16) { 7 })
        assertTrue(valid(sight, List(16) { 2 }))
        assertFalse(valid(sight.copy(walls = List(16) { 6 }), List(16) { 2 }))
        assertFalse(valid(p.copy(kind = Kind.ISLANDS), List(16) { 1 }))
        val hitori = p.copy(kind = Kind.HITORI, marks = latin)
        assertTrue(valid(hitori, List(16) { 2 }))
        assertFalse(valid(hitori.copy(marks = List(16) { 3 }), List(16) { 2 }))
    }
}
