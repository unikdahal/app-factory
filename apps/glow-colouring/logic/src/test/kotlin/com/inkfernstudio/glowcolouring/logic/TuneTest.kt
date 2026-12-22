package com.inkfernstudio.glowcolouring.logic

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TuneTest {
    @Test
    fun `every light has its own note, rising along the string`() {
        val notes = Light.entries.map { it.note }
        assertEquals(notes.sorted().distinct(), notes)
        assertEquals(listOf(0, 2, 4, 7, 9, 12), notes.take(6))
        assertEquals(-3, Tune.scale(-1))
    }

    @Test
    fun `the tune follows the order of the fills`() {
        val picture = Picture("a").fill(0, 5, Weave.PLAIN, 0, 0, 1).fill(1, 0, Weave.PLAIN, 0, 0, 2)
        val beats = Tune.of(picture)
        assertEquals(listOf(12, 0), beats.map { it.note })
        assertEquals(beats[0].start + beats[0].length, beats[1].start)
        assertEquals(0, Tune.of(Picture("a")).size)
        assertEquals(0, Tune.length(emptyList()))
    }

    @Test
    fun `a picture with a thousand marks still ends in time`() {
        val mark = Mark(Act.STROKE, path = Mark.pack(listOf(Spot(0f, 0f), Spot(900f, 0f))))
        val beats = Tune.of(Picture("a", marks = List(1000) { mark }))
        assertTrue(Tune.length(beats) <= Tune.LONGEST + 1000)
        assertTrue(beats.zipWithNext().all { (a, b) -> a.start <= b.start })
    }

    @Test
    fun `sounds are soft and start and end in silence`() {
        for (kind in Voice.Kind.entries) for (note in listOf(-12, 0, 33)) {
            val sound = Voice.render(note, kind)
            assertEquals(0, sound.first().toInt())
            assertEquals(0, sound.last().toInt())
            assertTrue(sound.maxOf { abs(it.toInt()) } in 500..22_000)
        }
        assertEquals(523.26, Voice.hertz(12), .01)
    }
}
