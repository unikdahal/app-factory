package com.inkfernstudio.glowcolouring.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PictureTest {
    private val empty = Picture("a", "fox")

    @Test
    fun `undo and redo walk the same way back`() {
        val one = empty.fill(1, 3, Weave.PLAIN, 0, 0, 1)
        val two = one.fill(2, 4, Weave.DOTS, 0, 0, 2)
        assertEquals(one.marks, two.undo(3).marks)
        assertEquals(two.marks, two.undo(3).redo(4).marks)
        assertSame(empty, empty.undo(1))
        assertSame(empty, empty.redo(1))
        assertFalse(two.undo(3).add(Mark(Act.STROKE), 4).canRedo)
    }

    @Test
    fun `clearing is one undo away from everything`() {
        val full = (0 until 10).fold(empty) { p, i -> p.fill(i, i, Weave.PLAIN, 0, 0, 1) }
        val cleared = full.clear(2)
        assertTrue(cleared.blank)
        assertEquals(0, cleared.lit.size)
        assertEquals(10, cleared.undo(3).lit.size)
        assertSame(empty, empty.clear(1))
        assertSame(cleared, cleared.clear(3))
    }

    @Test
    fun `the same light in the same place is not a new step`() {
        val one = empty.fill(1, 3, Weave.PLAIN, 0, 0, 1)
        assertSame(one, one.fill(1, 3, Weave.PLAIN, 9, 9, 2))
        assertEquals(2, one.fill(1, 3, Weave.STARS, 0, 0, 2).marks.size)
        assertSame(empty, empty.fill(-1, 3, Weave.PLAIN, 0, 0, 1))
        // After a brush line on top, the same fill does change something.
        val drawn = one.add(Mark(Act.STROKE, region = 1), 2)
        assertEquals(3, drawn.fill(1, 3, Weave.PLAIN, 0, 0, 3).marks.size)
    }

    @Test
    fun `a page is finished when every shape has light, by fill or by brush`() {
        val fox = PageBook.find("fox")!!
        val almost = fox.regions.drop(1).fold(empty) { p, r -> p.fill(r.region, 1, Weave.PLAIN, 0, 0, 1) }
        assertFalse(almost.finished(fox))
        assertFalse(almost.add(Mark(Act.STROKE, region = 0, brush = Brush.DARK), 2).finished(fox))
        assertTrue(almost.add(Mark(Act.STROKE, region = 0), 2).finished(fox))
    }

    @Test
    fun `a path survives being packed`() {
        val spots = listOf(Spot(1.25f, 2.5f), Spot(-300f, 1400.75f))
        assertEquals(spots, Mark(Act.STROKE, path = Mark.pack(spots)).spots)
        assertEquals(0f, Mark(Act.STROKE).length, 0f)
        assertEquals(5f, Mark(Act.STROKE, path = Mark.pack(listOf(Spot(0f, 0f), Spot(3f, 4f)))).length, .001f)
    }

    @Test
    fun `thinning keeps both ends and huge paths stay small`() {
        val long = (0..20_000).map { Spot(it / 40f, 500f) }
        val thin = Strokes.thin(long)
        assertEquals(long.first(), thin.first())
        assertEquals(long.last(), thin.last())
        assertTrue(thin.size <= 102)
        assertEquals(1, Strokes.thin(listOf(Spot(0f, 0f))).size)
        assertEquals(0, Strokes.outline(emptyList()).tracks.size)
        assertEquals(1, Strokes.outline(listOf(Spot(5f, 5f))).tracks.size)
    }

    @Test
    fun `a line goes from the first place to the last`() {
        val track = Strokes.outline(listOf(Spot(0f, 0f), Spot(50f, 80f), Spot(100f, 0f))).tracks.single()
        assertEquals(Spot(0f, 0f), track.start)
        assertEquals(100f, track.bends.last().x, 0f)
    }

    @Test
    fun `stamps are the same for the same seed, evenly spaced and limited`() {
        val path = listOf(Spot(0f, 0f), Spot(100f, 0f), Spot(100f, 100f))
        val stamps = Strokes.stamps(path, 20f, 7)
        assertEquals(stamps, Strokes.stamps(path, 20f, 7))
        assertEquals(11, stamps.size)
        assertEquals(100f, stamps.last().y, .01f)
        assertTrue(stamps.all { it.size in .5f..1f })
        assertEquals(0, Strokes.stamps(emptyList(), 20f, 7).size)
        assertTrue(Strokes.stamps(listOf(Spot(0f, 0f), Spot(1e6f, 0f)), 0f, 7).size <= 1500)
        assertTrue(Strokes.stamps(path, 20f, 7, spread = 9f).zip(stamps).all { (a, b) -> kotlin.math.abs(a.x - b.x) <= 9.01f })
    }

    @Test
    fun `mirrors repeat a line as often as they say, around the middle`() {
        for (mirror in Mirror.entries) {
            val spot = Spot(560f, 210f)
            val places = mirror.turns.map { mirror.place(spot, it) }
            assertEquals(mirror.parts, places.map { "%.1f %.1f".format(it.x, it.y) }.toSet().size)
            assertEquals(spot, places.first())
            for (p in places) assertEquals(hyp(spot), hyp(p), .05f)
        }
        val four = Mirror.FOUR.turns.map { Mirror.FOUR.place(Spot(600f, 300f), it) }
        assertTrue(four.any { kotlin.math.abs(it.x - 400) < .1f && kotlin.math.abs(it.y - 300) < .1f })
        assertTrue(four.any { kotlin.math.abs(it.x - 600) < .1f && kotlin.math.abs(it.y - 700) < .1f })
    }

    private fun hyp(s: Spot) = kotlin.math.hypot(s.x - 500, s.y - 500)
}
