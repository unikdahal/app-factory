package com.inkfernstudio.drawinggrid.logic

import dev.factory.core.JsonStore
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class StudioTest {
    @Test
    fun dimensions() {
        assertEquals(listOf(148f, 210f, 297f, 215.9f, 200f), papers.map { it.w })
        assertEquals(listOf(210f, 297f, 420f, 279.4f, 200f), papers.map { it.h })
        for (bad in
            listOf("", "-1", "0", "x", "Infinity", "NaN", "10001", "1".repeat(10000))) assertNull(
            paper(bad, "100")
        )
        assertNull(paper("1", "6"))
        assertEquals(Paper(10000f, 2000f), paper("10000", "2000"))
        assertEquals(Crop(.25f, 0f, .5f, 1f), crop(2f, 1f))
        assertEquals(Crop(0f, .5f, 1f, .5f), crop(.5f, 1f, 1f, 1f))
    }

    @Test
    fun grid() {
        val d = Study("a")
        assertEquals(48, d.count)
        assertEquals(1f, d.copy(size = Paper(6f, 8f)).cellRatio, 0.0001f)
        assertEquals("B3", d.label(13))
        assertEquals("Z26", d.resize(26, 26).label(675))
        assertEquals(1, d.resize(0, -1).count)
        assertEquals(676, d.resize(Int.MAX_VALUE, 30).count)
        assertEquals(d, d.tick(48))
        assertEquals(d, d.tick(13).tick(13))
        assertEquals(13, d.focus(13).cell)
        assertNull(d.focus(-1).cell)
        val locked = d.copy(locked = true)
        assertEquals(locked, locked.tick(13).focus(13))
        assertTrue(d.tick(4).resize(1, 1).done.isEmpty())
        assertEquals(6, d.weight(99).stroke)
        assertEquals(1, d.weight(0).stroke)
    }

    @Test
    fun recentAndSave() {
        val book = (1..6).fold(Book()) { b, i -> b.put(Study("$i")) }.put(Study("1").elapsed(32))
        assertEquals(6, book.all.size)
        assertEquals(5, book.recent.size)
        assertEquals(32L, book.recent.first().seconds)
        val f = File.createTempFile("book", "json").apply { deleteOnExit() }
        val store = JsonStore(f, Book.serializer(), Book())
        store.save(book)
        assertEquals(book, store.load())
    }

    @Test
    fun allGridCountsPreserveAspectAndUniqueLabels() {
        for (columns in 1..26) for (rows in 1..26) {
            val d = Study("page", columns = columns, rows = rows)
            assertEquals(d.count, (0 until d.count).map(d::label).toSet().size)
            assertEquals(d.size.ratio, d.cellRatio * columns / rows, 0.00001f)
        }
        for (source in listOf(.01f, .5f, 1f, 2f, 100f)) for (target in papers) {
            for (position in listOf(-1f, .5f, 2f)) {
                val frame = crop(source, target.ratio, position, position)
                assertTrue(frame.x >= 0 && frame.y >= 0)
                assertTrue(frame.x + frame.w <= 1 && frame.y + frame.h <= 1)
                assertEquals(target.ratio, frame.w * source / frame.h, 0.00001f)
            }
        }
    }

    @Test
    fun grey() {
        assertEquals(85, grey(0xffff0000.toInt()))
    }
}
