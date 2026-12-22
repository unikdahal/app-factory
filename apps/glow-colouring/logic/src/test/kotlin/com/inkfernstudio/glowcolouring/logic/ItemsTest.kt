package com.inkfernstudio.glowcolouring.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemsTest {
    private val fox = PageBook.find("fox")!!

    private fun lit(id: String, page: Page, at: Long) = page.regions.fold(Picture(id, page.id)) { p, r ->
        p.fill(r.region, r.region % 16, Weave.PLAIN, 0, 0, at)
    }

    @Test
    fun `a blank picture is never kept`() {
        assertEquals(0, Shelf().file(Picture("a"), null).entries.size)
        val filed = Shelf().file(Picture("a").add(Mark(Act.STROKE), 5), null)
        assertEquals(1, filed.entries.size)
        assertEquals(0, filed.file(Picture("a"), null).entries.size)
    }

    @Test
    fun `filing twice keeps one entry and the newest hangs first`() {
        val a = Picture("a").add(Mark(Act.STROKE), 1)
        val b = Picture("b").add(Mark(Act.STROKE), 2)
        val shelf = Shelf().file(a, null).file(b, null).file(a.add(Mark(Act.STROKE), 3), null)
        assertEquals(listOf("a", "b"), shelf.hung.map { it.id })
    }

    @Test
    fun `a finished page lights a star that never goes out`() {
        val done = lit("a", fox, 1)
        val shelf = Shelf().file(done, fox)
        assertEquals(setOf("fox"), shelf.stars)
        assertEquals(1, shelf.lit(World.ANIMALS))
        assertEquals(setOf("fox"), shelf.file(done.undo(2), fox).stars)
        assertEquals(setOf("fox"), shelf.remove("a").stars)
    }

    @Test
    fun `a page opens its unfinished picture, and a finished one is left alone`() {
        val shelf = Shelf().file(lit("a", fox, 1), fox)
        assertNull(shelf.open("fox"))
        assertEquals("a", shelf.latest("fox")?.id)
        val again = shelf.file(Picture("b", "fox").fill(0, 1, Weave.PLAIN, 0, 0, 2), fox)
        assertEquals("b", again.open("fox")?.id)
    }

    @Test
    fun `deleting can be undone and the oldest leave the trash first`() {
        var shelf = Shelf().file(Picture("a").add(Mark(Act.STROKE), 1), null)
        assertEquals(shelf.hung, shelf.remove("a").restore("a").hung)
        assertSame(shelf, shelf.remove("nobody"))
        assertSame(shelf, shelf.restore("nobody"))
        repeat(Shelf.KEEP + 5) { shelf = shelf.file(Picture("p$it").add(Mark(Act.STROKE), it + 2L), null).remove("p$it") }
        assertEquals(Shelf.KEEP, shelf.trash.size)
        assertEquals("p5", shelf.trash.first().id)
    }

    @Test
    fun `bedtime counts use, comes softly, and is over by morning`() {
        var rest = Rest()
        var now = 1_000L
        repeat(9) {
            now += 60_000
            rest = rest.tick(60_000, now)
        }
        assertFalse(rest.asleep(10, now))
        assertEquals(0f, rest.drowsy(10), .001f)
        rest = rest.tick(30_000, now + 30_000)
        assertEquals(.5f, rest.drowsy(10), .001f)
        rest = rest.tick(30_000, now + 60_000)
        assertTrue(rest.asleep(10, now + 60_000))
        assertFalse(rest.asleep(0, now + 60_000))
        assertTrue(rest.asleep(10, now + 3_600_000))
        assertFalse(rest.asleep(10, now + 60_000 + Rest.NIGHT + 1))
        assertEquals(1_000L, rest.tick(1_000, now + 60_000 + Rest.NIGHT + 1).used)
        assertFalse(rest.wake(now).asleep(10, now))
    }

    @Test
    fun `a clock that jumps can't use up an evening`() {
        assertEquals(60_000L, Rest().tick(86_400_000, 1).used)
        assertEquals(0L, Rest().tick(-5, 1).used)
    }
}
