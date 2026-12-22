package com.inkfernstudio.babyphoneanimals.logic

import com.inkfernstudio.babyphoneanimals.logic.sound.Effect
import com.inkfernstudio.babyphoneanimals.logic.sound.Effects
import com.inkfernstudio.babyphoneanimals.logic.sound.Phrase
import com.inkfernstudio.babyphoneanimals.logic.sound.RATE
import com.inkfernstudio.babyphoneanimals.logic.sound.Singer
import com.inkfernstudio.babyphoneanimals.logic.sound.Synth
import com.inkfernstudio.babyphoneanimals.logic.sound.Voices
import com.inkfernstudio.babyphoneanimals.logic.sound.track
import kotlin.math.abs
import kotlin.math.sqrt
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundTest {
    private fun peak(s: ShortArray) = s.maxOf { abs(it.toInt()) } / 32767.0
    private fun loud(s: ShortArray) = sqrt(s.sumOf { (it / 32767.0) * (it / 32767.0) } / s.size)

    private fun gentle(name: String, s: ShortArray, shortest: Double, longest: Double) {
        val seconds = s.size / RATE.toDouble()
        assertTrue("$name lasts $seconds", seconds in shortest..longest)
        assertTrue("$name peaks at ${peak(s)}", peak(s) in 0.04..0.81)
        assertEquals("$name starts from silence", 0, s.first().toInt())
        assertEquals("$name ends in silence", 0, s.last().toInt())
    }

    @Test fun `every animal has its own voice, none startles`() {
        val voices = Animal.entries.associateWith(Voices::of)
        voices.forEach { (animal, sound) -> gentle(animal.name, sound, 0.4, 1.9) }
        val levels = voices.values.map(::loud)
        assertTrue("loud ones aren't much louder", levels.max() / levels.min() < 2.2)
        assertEquals(15, voices.values.map { it.toList().hashCode() }.toSet().size)
    }

    @Test fun `every effect is short, soft and clean`() = Effect.entries.forEach { gentle(it.name, Effects.of(it), 0.08, 3.0) }

    /** Counts how well the sound repeats after one wave of [hz], compared with a semitone beside it. */
    private fun repeats(s: ShortArray, hz: Double): Double {
        val lag = (RATE / hz).toInt()
        val from = s.size / 4
        var same = 0.0
        var all = 1.0
        for (i in from until from + 6000) {
            same += s[i].toDouble() * s[i + lag]
            all += s[i].toDouble() * s[i]
        }
        return same / all
    }

    @Test fun `singers hold their note in tune`() = Singer.entries.forEach { singer ->
        val note = singer.note()
        gentle(singer.name, note, 0.5, 0.7)
        val hz = if (singer == Singer.CAT) Effects.HIGH else Effects.LOW
        assertTrue("$singer", repeats(note, hz) > 0.8)
        assertTrue("$singer", repeats(note, hz) > repeats(note, hz * 1.06) && repeats(note, hz) > repeats(note, hz / 1.06))
    }

    @Test fun `every friend can say everything, and the same seed says the same`() {
        Animal.entries.forEach { animal -> Phrase.entries.forEach { gentle("$animal $it", Voices.say(animal, it, 5), 0.4, 3.0) } }
        assertArrayEquals(Voices.say(Animal.DUCK, Phrase.STORY, 3), Voices.say(Animal.DUCK, Phrase.STORY, 3))
        assertFalse(Voices.say(Animal.DUCK, Phrase.STORY, 3).contentEquals(Voices.say(Animal.DUCK, Phrase.STORY, 4)))
    }

    @Test fun `the mouth follows the voice`() {
        val duck = Synth.envelope(Voices.of(Animal.DUCK))
        assertTrue(duck.all { it in 0f..1f })
        assertEquals(1f, duck.max(), 0.001f)
        assertTrue("closed between two quacks", duck.min() < 0.1f)
        assertEquals(0, Synth.envelope(ShortArray(0)).size)
        assertTrue(Synth.envelope(ShortArray(5000)).all { it == 0f })
    }

    @Test fun `silence stays silent and doesn't break`() {
        assertEquals(0, Synth.finish(FloatArray(0)).size)
        assertTrue(Synth.finish(FloatArray(4000)).all { it.toInt() == 0 })
    }

    @Test fun `a wav file says what is in it`() {
        val bytes = Synth.wav(ShortArray(100) { it.toShort() })
        assertEquals(244, bytes.size)
        assertEquals("RIFF", String(bytes, 0, 4))
        assertEquals(99, bytes[242].toInt())
    }

    @Test fun `a track holds its ends and is straight between`() {
        val t = track(1.0 to 10.0, 2.0 to 20.0)
        assertEquals(10.0, t.at(-5.0), 0.0)
        assertEquals(15.0, t.at(1.5), 1e-9)
        assertEquals(20.0, t.at(99.0), 0.0)
    }
}
