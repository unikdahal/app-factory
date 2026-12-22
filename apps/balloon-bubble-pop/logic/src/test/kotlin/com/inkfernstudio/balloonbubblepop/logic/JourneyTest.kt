package com.inkfernstudio.balloonbubblepop.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class JourneyTest {
    private val plain = Drifter(1, Kind.BALLOON, 0, 0f, 0f, 40f, 0f, 0f, 0f, 0f, 0)
    private fun gift(s: Sticker) = plain.copy(kind = Kind.GIFT, sticker = s)
    private fun Journey.pops(n: Int) = (1..n).fold(this) { j, _ -> j.popped(plain) }

    @Test fun `every letter has one picture`() {
        assertEquals(40, Sticker.entries.size)
        assertEquals(26, (0 until 26).map { Sticker.forLetter(it) }.toSet().size)
        for (page in Page.entries) assertEquals(10, Sticker.on(page).size)
    }

    @Test fun `the first sticker comes after eight pops, the next one takes a little longer`() {
        assertFalse(Journey().pops(7).giftReady)
        val ready = Journey().pops(8)
        assertTrue(ready.giftReady)
        val got = ready.popped(gift(ready.nextSticker()!!))
        assertEquals(1, got.earned.size)
        assertEquals(12, got.giftAfter)
        assertFalse(got.pops(11).giftReady)
        assertTrue(got.pops(12).giftReady)
    }

    @Test fun `forty gifts give forty different stickers, and the first four are from four pages`() {
        var j = Journey()
        while (true) j = j.popped(gift(j.nextSticker() ?: break))
        assertEquals(Sticker.entries.toSet(), j.earned.toSet())
        assertEquals(40, j.earned.size)
        assertEquals(4, j.earned.take(4).map { it.page }.toSet().size)
        assertNull(j.nextSticker())
        assertFalse(j.pops(1000).giftReady)
    }

    @Test fun `the same sticker twice is still one`() {
        val j = Journey().popped(gift(Sticker.OWL)).popped(gift(Sticker.OWL))
        assertEquals(listOf(Sticker.OWL), j.earned)
    }

    @Test fun `eighty four pops make a day, and the light goes round without a jump`() {
        assertEquals(0f, Light.ofPops(0), 0f)
        assertEquals(6f, Light.ofPops(72), 0.001f)
        assertEquals(0f, Light.ofPops(84), 0f)
        assertEquals(2, Journey(pops = 170).days)
        for (p in 0..300) {
            val step = (Light.ofPops(p + 1) - Light.ofPops(p)).mod(7f)
            assertTrue(step < 0.1f || step > 6.9f)
        }
    }

    @Test fun `the sunset is over exactly when the minutes are`() {
        assertEquals(0f, Light.ofClock(0, 10), 0f)
        assertEquals(3f, Light.ofClock(300_000, 10), 0.001f)
        assertEquals(6f, Light.ofClock(9_000_000, 10), 0f)
        assertFalse(Light.isBedtime(599_999, 10))
        assertTrue(Light.isBedtime(600_000, 10))
        assertFalse(Light.isBedtime(Long.MAX_VALUE, 0))
        assertEquals(0f, Light.ofClock(5000, 0), 0f)
    }

    @Test fun `dark mode stays between sunset and night`() {
        for (i in 0..70) assertTrue(Light.dimmed(i / 10f) in 4f..6f)
        assertEquals(Light.dimmed(0f), Light.dimmed(7f), 0.001f)
    }

    @Test fun `stickers go on a page, move, turn round, come off, and every step can be undone`() {
        val start = Sheet()
        val put = start.put(Sticker.CAT, 0.5f, 2f).put(Sticker.OWL, 0.1f, 0.1f)
        assertEquals(1f, put.stuck[0].y, 0f)
        val moved = put.move(0, 0.2f, 0.3f)
        assertEquals(listOf(Sticker.OWL, Sticker.CAT), moved.stuck.map { it.sticker })
        val gone = moved.flip(1).take(0)
        assertEquals(listOf(Stuck(Sticker.CAT, 0.2f, 0.3f, true)), gone.stuck)
        assertEquals(put.stuck, gone.undo().undo().undo().stuck)
        assertEquals(start.stuck, gone.undo().undo().undo().undo().undo().stuck)
        assertSame(start, start.undo())
        assertSame(put, put.take(9))
        assertSame(put, put.move(-1, 0f, 0f))
    }

    @Test fun `a full page makes room, and undo brings the old one back`() {
        val full = (1..40).fold(Sheet()) { s, _ -> s.put(Sticker.FISH, 0.5f, 0.5f) }
        val more = full.put(Sticker.WHALE, 0.5f, 0.5f)
        assertEquals(Sheet.MOST, more.stuck.size)
        assertEquals(full.stuck, more.undo().stuck)
        assertTrue(more.past.size <= Sheet.UNDO_STEPS)
    }

    @Test fun `starting again keeps the settings`() {
        val j = Journey(pops = 500, earned = listOf(Sticker.OWL), settings = Settings(sunset = 10)).fresh()
        assertEquals(0, j.pops)
        assertTrue(j.earned.isEmpty())
        assertEquals(10, j.settings.sunset)
    }
}
