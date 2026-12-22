package com.inkfernstudio.twoplayerpack.logic

import dev.factory.core.JsonStore
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ClubTest {
    @get:Rule val tmp = TemporaryFolder()
    private val ttt = Game.TICTACTOE

    private fun Club.at(game: Game) = checkNotNull(table(game))

    private fun Club.all(game: Game, vararg moves: Int) = moves.fold(this) { c, m -> c.play(c.at(game), m, 1) }

    /** Whoever starts wins with the top row. */
    private fun Club.quick() = all(ttt, 0, 3, 1, 4, 2)

    @Test fun `a win is counted once and the board stays for a look`() {
        val c = Club().sit(ttt).quick()
        assertTrue(c.at(ttt).counted && c.at(ttt).matchOver)
        assertEquals(1, c.won(Side.EMBER, solo = false))
        assertEquals(0, c.won(Side.EMBER, solo = true))
        assertEquals(1, c.past.size)
        assertSame(c, c.play(c.at(ttt), 5, 2))
        assertEquals(c.past[0].winner, replay(ttt, 3, c.past[0].first, c.past[0].moves).winner)
    }

    @Test fun `the other seat starts the next match`() {
        val c = Club().sit(ttt)
        assertEquals(Side.EMBER, c.at(ttt).first)
        assertEquals(Side.INDIGO, c.sit(ttt).at(ttt).first)
        assertEquals(Side.INDIGO, c.quick().let { it.next(it.at(ttt)) }.at(ttt).first)
    }

    @Test fun `best of three needs two wins`() {
        var c = Club().configure(Setup(ttt, 3, 3)).sit(ttt).quick()
        assertFalse(c.at(ttt).matchOver)
        assertNull(c.at(ttt).matchWinner)
        c = c.next(c.at(ttt)).quick() // Indigo starts and wins
        assertFalse(c.at(ttt).matchOver)
        c = c.next(c.at(ttt)).quick()
        assertEquals(Side.EMBER, c.at(ttt).matchWinner)
        val again = c.next(c.at(ttt)).at(ttt)
        assertEquals(0, again.rounds)
        assertFalse(again.counted)
    }

    @Test fun `draws can't make a match endless`() {
        var c = Club().configure(Setup(ttt, 3, 3)).sit(ttt)
        repeat(5) { round ->
            assertFalse(c.at(ttt).matchOver)
            c = c.all(ttt, 0, 1, 2, 4, 3, 5, 7, 6, 8)
            if (round < 4) c = c.next(c.at(ttt))
        }
        assertTrue(c.at(ttt).matchOver)
        assertNull(c.at(ttt).matchWinner)
        assertEquals(5, c.won(null, solo = false, ttt))
    }

    @Test fun `undo takes one move between people, and gives the turn back against the phone`() {
        val duo = Club().sit(ttt).all(ttt, 0, 1, 2)
        assertEquals(listOf(0, 1), duo.undo(duo.at(ttt)).at(ttt).moves)
        val solo = Club(solo = true).sit(ttt).all(ttt, 0, 1)
        assertEquals(emptyList<Int>(), solo.undo(solo.at(ttt)).at(ttt).moves)
        val opened = Club(solo = true, serial = 1).sit(ttt).all(ttt, 4)
        assertEquals(Side.INDIGO, opened.at(ttt).first)
        assertSame(opened, opened.undo(opened.at(ttt)))
        assertSame(duo, duo.undo(Club().sit(ttt).at(ttt)))
    }

    @Test fun `games wait for each other, alone and together`() {
        val c = Club().sit(ttt).all(ttt, 4).sit(Game.FOUR).all(Game.FOUR, 3)
        assertTrue(c.waiting(ttt) && c.waiting(Game.FOUR))
        assertFalse(c.waiting(Game.DOTS))
        assertFalse(c.waiting(ttt, solo = true))
    }

    @Test fun `an evening goes through all four games`() {
        var c = Club().configure(Setup(ttt, 3, 5)).startEvening()
        assertEquals(1, c.at(ttt).setup.bestOf)
        assertSame(c, c.continueEvening())
        c = c.quick().continueEvening()
        val dots = c.at(Game.DOTS)
        assertTrue(dots.evening)
        c = c.all(Game.DOTS, *(0 until 40).toList().toIntArray())
        c = c.continueEvening()
        c = c.all(Game.FOUR, 0, 1, 0, 1, 0, 1, 0).continueEvening()
        assertFalse(checkNotNull(c.evening).over)
        val pong = c.at(Game.PONG)
        c = c.keep(pong, checkNotNull(pong.pong).copy(emberScore = 5), 3)
        val evening = checkNotNull(c.evening)
        assertTrue(evening.over)
        assertEquals(8, evening.points(Side.EMBER) + evening.points(Side.INDIGO))
        assertTrue(Feather.EVENING in c.feathers && Feather.ALL_FOUR in c.feathers && Feather.CLEAN in c.feathers)
        assertNull(evening.next)
    }

    @Test fun `an ordinary game doesn't count for the evening`() {
        var c = Club().startEvening()
        c = c.sit(ttt).quick()
        assertEquals(0, checkNotNull(c.evening).results.size)
    }

    @Test fun `feathers come from what happened`() {
        val calm = Club(solo = true).configure(Setup(ttt, 3, level = 2)).sit(ttt).all(ttt, 0, 1, 2, 4, 3, 5, 7, 6, 8)
        assertTrue(Feather.CALM in calm.feathers && Feather.FIRST in calm.feathers)
        val swift = Club().sit(Game.FOUR).all(Game.FOUR, 0, 1, 0, 1, 0, 1, 0)
        assertTrue(Feather.SWIFT in swift.feathers)
        val lost = Club(solo = true, serial = 1).sit(Game.FOUR).all(Game.FOUR, 0, 1, 0, 1, 0, 1, 0)
        assertFalse(Feather.SWIFT in lost.feathers)
        var c = Club()
        repeat(10) { c = c.solve(it + 1) }
        assertTrue(Feather.PUZZLER in c.feathers)
    }

    @Test fun `the longest turn at dots is found`() {
        val end = replay(Game.DOTS, 4, Side.EMBER, (0 until 40).toList()) as Dots
        assertEquals(4, Club.longestTurn(Dots(4, Side.EMBER), Side.EMBER, null) + 4)
        assertTrue(Club.longestTurn(end, Side.EMBER, null) >= 1)
    }

    @Test fun `names are kept short and clean, and the ledger has an end`() {
        assertEquals("abcdefghijkl", Club().rename(Side.EMBER, "abc\ndefghijklmnop").emberName)
        var c = Club().sit(ttt)
        repeat(Club.KEPT + 5) { c = c.quick().let { d -> d.next(d.at(ttt)) } }
        assertEquals(Club.KEPT, c.past.size)
        assertEquals(Club.KEPT + 5, c.played)
        assertTrue(Feather.FIFTY in c.feathers)
    }

    @Test fun `everything survives being saved`() {
        val store = JsonStore(File(tmp.root, "club.json"), Club.serializer(), Club())
        val c = Club(solo = true).startEvening().sit(Game.PONG).sit(Game.FOUR).all(Game.FOUR, 3, 3)
        store.save(c)
        assertEquals(c, store.load())
    }
}
