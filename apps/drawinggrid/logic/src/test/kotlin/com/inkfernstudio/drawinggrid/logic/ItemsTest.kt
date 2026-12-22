package com.inkfernstudio.drawinggrid.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ItemsTest {
    @Test
    fun `new items go first and are trimmed`() {
        val items = Items().add("one", 1).add("  two ", 2)
        assertEquals(listOf("two", "one"), items.all.map { it.text })
    }

    @Test
    fun `ids stay unique after a delete`() {
        val items = Items().add("a", 1).add("b", 2).remove(1).add("c", 3)
        assertEquals(listOf(3L, 2L), items.all.map { it.id })
    }

    @Test
    fun `blank text is refused`() {
        assertThrows(IllegalArgumentException::class.java) { Items().add("  ", 1) }
    }
}
