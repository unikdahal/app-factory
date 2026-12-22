package com.inkfernstudio.drawinggrid.logic

import org.junit.Assert.*
import org.junit.Test

class EffectsTest {
    @Test
    fun shading() {
        for (steps in listOf(2, 3, 5)) {
            val ramp = (0..255).map { tone(it, steps) }.toSet()
            assertEquals(steps, ramp.size)
            assertTrue(0 in ramp && 255 in ramp)
        }
        assertEquals(0, tone(-1, 2))
        assertEquals(255, tone(Int.MAX_VALUE, 2))
        assertEquals(128, tone(128, 3))
        assertEquals(255, edge(12, 13, 14, 30))
        assertEquals(0, edge(12, 13, 80, 30))
        assertEquals(0, Effects(contrast = 200).pixel(0x202020) and 255)
        assertEquals(255, Effects(key = 0x121212).pixel(0x101010) and 255)
        assertEquals(0, Effects(key = 0xffffff).pixel(0) and 255)
    }

    @Test
    fun pigments() {
        assertTrue(palette(emptyList()).isEmpty())
        assertEquals(2, palette(List(10000) { if (it == 0) 0 else 0xffff00 }).size)
        assertEquals(0xffff00, palette(listOf(0xffff00, 0xffff00, 0)).first())
        assertEquals(0, mix(0))
        assertEquals(1, mix(0xffffff))
        assertEquals(2, mix(0xff0000))
        assertEquals(4, mix(0x0000ff))
        assertEquals(5, mix(0x00ff00))
    }

    @Test
    fun lessons() {
        assertEquals(20, lessons.size)
        assertEquals(4, lessons.first())
        assertEquals(10, lessons.last())
        assertTrue(lessons.all { it in 4..10 })
    }
}
