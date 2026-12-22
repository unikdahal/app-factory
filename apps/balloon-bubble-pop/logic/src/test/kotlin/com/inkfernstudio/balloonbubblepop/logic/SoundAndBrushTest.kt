package com.inkfernstudio.balloonbubblepop.logic

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundAndBrushTest {
    @Test fun `every sound starts and ends quietly, is heard, and doesn't clip`() {
        for (tone in Tone.entries) {
            val s = Synth.render(tone)
            assertTrue("$tone starts at ${s[0]}", abs(s[0].toInt()) < 1500)
            assertEquals("$tone", 0, s.last().toInt())
            assertTrue("$tone", s.maxOf { abs(it.toInt()) } in 3000..28_300)
        }
    }

    @Test fun `a sound file says how long it is`() {
        val wav = Synth.wav(ShortArray(100) { 1 })
        assertEquals(244, wav.size)
        assertEquals("RIFF", String(wav, 0, 4))
        assertEquals("WAVE", String(wav, 8, 4))
        assertEquals(200, wav[40].toInt() and 0xff)
    }

    @Test fun `tunes go round and stay within what the player can do`() {
        for (place in Place.entries) {
            val tune = Tunes.of(place)
            assertEquals(tune[0], Tunes.note(place, tune.size))
            assertEquals(tune.last(), Tunes.note(place, -1))
            assertTrue(tune.all { Tunes.rate(it) in 0.5f..2f })
        }
    }

    @Test fun `there is a brush letter for everything a child can meet`() {
        for (c in ('A'..'Z') + ('a'..'z') + ('0'..'9')) {
            val g = Brush.of(c)
            assertTrue("$c", g.lines.isNotEmpty() && g.lines.all { it.size >= 4 && it.size % 2 == 0 })
            for (line in g.lines) for (i in line.indices) {
                if (i % 2 == 0) assertTrue("$c x ${line[i]}", line[i] in -0.3f..g.width + 0.4f)
                else assertTrue("$c y ${line[i]}", line[i] in 0.5f..15f)
            }
        }
        assertThrows(IllegalArgumentException::class.java) { Brush.of('€') }
        assertTrue(Brush.widthOf("20") > Brush.widthOf("2"))
        assertEquals(0f, Brush.widthOf(""), 0f)
    }
}
