package com.inkfernstudio.ludosnakes.logic

import org.junit.Assert.*
import org.junit.Test

class DiceTest {
    private val box = DiceBox("a secret", "mango")

    @Test fun `a roll depends on nothing but the box and its number`() {
        val again = DiceBox("a secret", "mango")
        assertEquals((1..200).map(box::face), (200 downTo 1).map(again::face).reversed())
    }

    @Test fun `the recipe can be followed by hand`() {
        // The first two hex digits that are under 252 as a number, the rest after dividing by six, plus one.
        val print = DiceBox.sha256("a secret|mango|1")
        val byte = print.chunked(2).map { it.toInt(16) }.first { it < 252 }
        assertEquals(byte % 6 + 1, box.face(1))
        assertEquals("a secret|mango|1", box.recipe(1))
    }

    @Test fun `the fingerprint is ordinary SHA-256`() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", DiceBox.sha256("abc"))
        assertEquals(DiceBox.sha256("a secret"), box.seal)
    }

    @Test fun `the word of the table changes the dice and not the seal`() {
        val other = box.copy(word = "papaya")
        assertEquals(box.seal, other.seal)
        assertNotEquals((1..40).map(box::face), (1..40).map(other::face))
    }

    @Test fun `words are tidied so that they can be typed again`() {
        assertEquals("big mango", DiceBox.tidy("  Big \n Mango "))
        assertEquals("a b", DiceBox.tidy("A|B"))
        assertEquals("", DiceBox.tidy("   "))
        assertEquals(24, DiceBox.tidy("x".repeat(500)).length)
    }

    @Test fun `sixty thousand rolls are even, and so is what follows a six`() {
        val rolls = (1..60_000).map(box::face)
        val tally = Tally.of(rolls.map { Roll(0, it) })
        assertTrue("spread ${tally.spread}", tally.spread < 20.5)
        val after = rolls.zipWithNext().filter { it.first == 6 }.map { Roll(0, it.second) }
        assertTrue(Tally.of(after).spread < 20.5)
    }

    @Test fun `different boxes roll fairly on their first roll too`() {
        val first = Tally.of((1..12_000).map { Roll(0, DiceBox("box $it").face(1)) })
        assertTrue("spread ${first.spread}", first.spread < 20.5)
    }

    @Test fun `rolls are counted from one`() {
        assertThrows(IllegalArgumentException::class.java) { box.face(0) }
    }

    @Test fun `a tally counts, adds and refuses a seven`() {
        val tally = Tally().add(6).add(6).add(1)
        assertEquals(listOf(1, 0, 0, 0, 0, 2), tally.faces)
        assertEquals(6, (tally + tally).total)
        assertEquals(2 / 3f, tally.share(6), 1e-6f)
        assertEquals(0f, Tally().share(3), 0f)
        assertThrows(IllegalArgumentException::class.java) { tally.add(7) }
    }

    @Test fun `the verdict says nothing about a few rolls and notices a loaded die`() {
        assertEquals(Verdict.TOO_FEW, Tally().verdict)
        assertEquals(Verdict.TOO_FEW, Tally(listOf(0, 0, 0, 0, 0, 29)).verdict)
        assertEquals(Verdict.EVEN, Tally(listOf(10, 11, 9, 10, 12, 8)).verdict)
        assertEquals(Verdict.LUMPY, Tally(listOf(10, 10, 10, 10, 10, 24)).verdict)
        assertEquals(Verdict.RARE, Tally(listOf(5, 5, 5, 5, 5, 60)).verdict)
    }

    @Test fun `a changed roll is found`() {
        val log = (1..30).map { Roll(it % 2, box.face(it), it) }
        assertEquals(emptyList<Int>(), box.mismatches(log))
        val forged = log.toMutableList().also { it[11] = it[11].copy(value = it[11].value % 6 + 1) }
        assertEquals(listOf(12), box.mismatches(forged))
        assertEquals(emptyList<Int>(), box.mismatches(listOf(Roll(0, 6))))
    }

    @Test fun `the longest wait for a six belongs to one seat`() {
        val log = listOf(1, 2, 6, 3, 4, 5, 1).map { Roll(0, it) } + Roll(1, 2)
        assertEquals(4, droughts(log, 0))
        assertEquals(1, droughts(log, 1))
        assertEquals(0, droughts(emptyList(), 0))
    }
}
