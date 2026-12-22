package com.inkfernstudio.mancala.logic

import org.junit.Assert.*
import org.junit.Test

class RewindTest {
    @Test
    fun movesAndReplies() {
        val start = Match()
        assertEquals(start, start.rewind())
        assertEquals(start, start.move(2).rewind())
        val reply = start.move(0)
        assertEquals(start, reply.move(9).move(7).rewind())
        val local = reply.copy(solo = false)
        assertEquals(local, local.move(9).rewind())
        val closed = local.copy(recorded = true)
        assertEquals(closed, closed.rewind())
    }

    @Test
    fun longHistory() {
        var game = Match(solo = false)
        for (step in 0..149) {
            if (game.board.over) {
                assertEquals(game, game.rewind())
                break
            }
            val next = game.move(game.board.legal().first())
            if (!next.board.over) assertEquals(game, next.rewind())
            game = next
        }
    }
}
