package com.inkfernstudio.babyphoneanimals.logic

import com.inkfernstudio.babyphoneanimals.logic.sound.Phrase
import dev.factory.core.JsonStore
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayTest {
    @Test fun `there are fifteen friends`() = assertEquals(15, Animal.entries.size)

    @Test fun `keys go up and stay in the range that a sound can be sped up`() {
        val pitches = (1..Keypad.KEYS).map(Keypad::pitch)
        assertEquals(pitches.sorted(), pitches)
        assertEquals(pitches.size, pitches.toSet().size)
        assertTrue("one sound for the low half, one an octave up", pitches.all { (if (it >= 2) it / 2 else it) in 0.5..2.0 })
    }

    @Test fun `keys outside the pad are refused`() {
        assertThrows(IllegalArgumentException::class.java) { Keypad.pitch(0) }
        assertThrows(IllegalArgumentException::class.java) { Keypad.friend(13) }
        assertEquals(0, Keypad.beads(-5))
    }

    @Test fun `a key counts out as many beads as it has dots`() {
        assertEquals((1..9).toList() + listOf(0, 0, 0), (1..12).map(Keypad::beads))
    }

    @Test fun `one key reaches its own friend`() {
        (1..12).forEach { assertEquals(Keypad.friend(it), PhoneBook.friend(listOf(it))) }
    }

    @Test fun `a number always reaches the same friend, and every friend has a number`() {
        assertNull(PhoneBook.friend(emptyList()))
        assertEquals(PhoneBook.friend(listOf(3, 1, 4)), PhoneBook.friend(listOf(3, 1, 4)))
        val reached = (1..12).flatMap { a -> (1..12).map { b -> PhoneBook.friend(listOf(a, b)) } }.toSet()
        assertEquals(15, reached.size)
    }

    @Test fun `mashing keys keeps the last nine`() {
        var number = emptyList<Int>()
        repeat(500) { number = PhoneBook.dial(number, it % 12 + 1) }
        assertEquals(9, number.size)
        assertEquals(500 % 12, number.last() % 12)
    }

    @Test fun `everyone rings once before anyone rings twice, and never twice running`() {
        val calls = (0 until 300).map(PhoneBook::surprise)
        calls.chunked(15).forEach { assertEquals(15, it.toSet().size) }
        calls.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b) }
        assertEquals(PhoneBook.surprise(0), PhoneBook.surprise(-4))
        PhoneBook.surprise(Int.MAX_VALUE)
    }

    @Test fun `a call says hello first and goodbye last, and leaves room to talk`() {
        repeat(200) { seed ->
            val turns = CallScript(Animal.PIG, seed).turns
            assertEquals(Phrase.HELLO, (turns.first() as Turn.Say).phrase)
            assertEquals(Phrase.BYE, (turns.last() as Turn.Say).phrase)
            assertTrue(turns.count { it is Turn.Listen } >= 3)
            assertTrue(turns.contains(Turn.Voice))
            assertTrue(turns.filterIsInstance<Turn.Listen>().all { it.millis in 1_500..4_000 })
            assertTrue(turns.size in 7..16)
        }
    }

    @Test fun `the same seed gives the same call`() =
        assertEquals(CallScript(Animal.COW, 9).turns, CallScript(Animal.COW, 9).turns)

    @Test fun `songs only use the eight bars and have a length for each note`() {
        Song.entries.forEach { song ->
            assertTrue(song.bars.all { it in 0 until Xylophone.BARS })
            assertEquals(song.bars.size, song.beats.size)
            assertTrue(song.bars.size >= 20)
            assertEquals("${song.name} ends at home", 0, song.bars.last())
        }
    }

    @Test fun `the lullaby fits the bars and ends at home`() {
        assertTrue(Lullaby.notes.all { (bar, beats) -> bar in 0 until Xylophone.BARS && beats in 1..6 })
        assertEquals(0, Lullaby.notes.last().first)
        assertTrue(Lullaby.notes.sumOf { it.second } * Lullaby.BEAT in 30_000..90_000)
    }

    @Test fun `another bar never moves the ladybird back`() {
        val song = Song.STAR
        assertEquals(1, song.next(0, song.bars[0]))
        assertEquals(5, song.next(5, (song.bars[5] + 1) % 8))
        assertTrue(song.isLast(song.bars.lastIndex, song.bars.last()))
        assertEquals("then it starts over", 0, song.next(song.bars.lastIndex, song.bars.last()))
    }

    @Test fun `a finger finds the bar under it`() {
        assertEquals(0, Xylophone.barAt(0f, 800f))
        assertEquals(7, Xylophone.barAt(799.9f, 800f))
        assertNull(Xylophone.barAt(800f, 800f))
        assertNull(Xylophone.barAt(-1f, 800f))
        assertNull(Xylophone.barAt(1f, 0f))
        assertEquals(2.0, Xylophone.pitch(7), 1e-9)
    }

    @Test fun `six different friends hide, and opening twice changes nothing`() {
        repeat(100) { assertEquals(6, Peek(it).hidden.toSet().size) }
        val once = Peek().tap(2)
        assertEquals(once, once.tap(2))
        assertEquals(once, once.tap(77))
        val all = (0..5).fold(Peek()) { peek, pocket -> peek.tap(pocket) }
        assertTrue(all.everyoneFound)
        assertEquals(Peek(1), all.again())
        assertNotEquals(all.hidden, all.again().hidden)
    }

    @Test fun `a baby comes with the sixth care and stays`() {
        var home = Home()
        repeat(5) { home = home.care(Animal.OWL) }
        assertFalse(home.hasBaby(Animal.OWL))
        assertTrue(home.bringsBaby(Animal.OWL))
        home = home.care(Animal.OWL)
        assertTrue(home.hasBaby(Animal.OWL))
        assertFalse(home.bringsBaby(Animal.OWL))
        repeat(100) { home = home.care(Animal.OWL) }
        assertEquals(listOf(Animal.OWL), home.babies)
        assertEquals(1, home.met)
    }

    @Test fun `counting can't run over`() =
        assertEquals(1_000_000, Home(cares = mapOf("COW" to 1_000_000)).care(Animal.COW).caresFor(Animal.COW))

    @Test fun `a call is a care and clears the number`() {
        val home = Home().dialled(3).dialled(4).called(Animal.DOG)
        assertEquals(emptyList<Int>(), home.number)
        assertEquals(1, home.calls)
        assertEquals(1, home.caresFor(Animal.DOG))
        assertEquals(2, home.notes)
    }

    @Test fun `starting again keeps what the grown-up chose`() {
        val chosen = Settings(sound = 1, napMinutes = 20)
        assertEquals(Home(settings = chosen), Home(calls = 9, cares = mapOf("COW" to 9), settings = chosen).startAgain())
    }

    @Test fun `play ends only when a grown-up set a time`() {
        var clock = NapClock(0)
        repeat(10_000) { clock = clock.tick(1_000) }
        assertFalse(clock.asleep)
        assertEquals(0f, clock.dusk, 0f)
        clock = NapClock(10)
        repeat(599) { clock = clock.tick(1_000) }
        assertFalse(clock.asleep)
        assertTrue(clock.dusk > 0.98f)
        assertTrue(clock.tick(1_000).asleep)
    }

    @Test fun `a night in a drawer isn't play time`() {
        assertEquals(2_000L, NapClock(10).tick(9 * 3_600_000L).playedMillis)
        assertEquals(0L, NapClock(10).tick(-50).playedMillis)
    }

    @Test fun `the loudest choice is still below full, and odd values are safe`() {
        assertEquals(0f, Settings(sound = 0).gain, 0f)
        assertEquals(0f, Settings(sound = -3).gain, 0f)
        assertTrue(Settings(sound = 99).gain < 1f)
    }

    @Test fun `everything comes back after closing, and a file from later doesn't crash`() {
        val dir = Files.createTempDirectory("home").toFile()
        val file = dir.resolve("home.json")
        val store = JsonStore(file, Home.serializer(), Home())
        val home = Home(cares = mapOf("PIG" to 7), number = listOf(1, 12), peek = Peek(3, setOf(1, 4)), friend = "PIG")
        store.save(home)
        assertEquals(home, store.load())
        file.writeText("""{"version":9,"cares":{"DRAGON":4,"PIG":7},"friend":"DRAGON","wings":true}""")
        val later = store.load()
        assertEquals(1, later.babies.size)
        assertEquals(Animal.COW, Home.animal(later.friend))
        file.writeText("not json")
        assertEquals(Home(), store.load())
        dir.deleteRecursively()
    }
}
