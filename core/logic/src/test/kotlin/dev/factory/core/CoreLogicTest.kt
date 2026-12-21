package dev.factory.core

import java.io.File
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CoreLogicTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun store(file: File) = JsonStore(file, ListSerializer(String.serializer()), emptyList())

    @Test fun `store returns the default, then what was saved`() {
        val s = store(File(tmp.root, "sub/items.json"))
        assertEquals(emptyList<String>(), s.load())
        s.save(listOf("a", "ख"))
        s.save(listOf("b", "ख"))
        assertEquals(listOf("b", "ख"), s.load())
    }

    @Test fun `store keeps a copy of a broken file`() {
        val f = File(tmp.root, "items.json").apply { writeText("[\"a\",") }
        assertEquals(emptyList<String>(), store(f).load())
        assertEquals("[\"a\",", File(f.path + ".bad").readText())
    }

    @Test fun `no ad in the first sessions or before enough tasks`() {
        val p = AdPacing()
        repeat(5) { p.onTaskFinished() }
        assertFalse(p.mayShow(session = 1, nowMillis = 0))
        assertFalse(p.mayShow(session = 2, nowMillis = 0))
        assertTrue(p.mayShow(session = 3, nowMillis = 0))
        assertFalse(AdPacing().mayShow(session = 9, nowMillis = 0))
    }

    @Test fun `ads need both a gap and new tasks`() {
        val p = AdPacing()
        repeat(3) { p.onTaskFinished() }
        p.onShown(1_000)
        assertFalse(p.mayShow(3, 10_000_000))
        repeat(3) { p.onTaskFinished() }
        assertFalse(p.mayShow(3, 1_000 + 179_999))
        assertTrue(p.mayShow(3, 1_000 + 180_000))
    }
}
