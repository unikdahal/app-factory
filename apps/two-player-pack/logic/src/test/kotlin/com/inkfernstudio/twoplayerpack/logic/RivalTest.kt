package com.inkfernstudio.twoplayerpack.logic

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RivalTest {
    private fun match(game: Game, size: Int, first: Side, seed: Long, ember: Int, indigo: Int): Position {
        var p = newPosition(game, size, first)
        while (!p.over) p = p.play(Rival.move(p, if (p.turn == Side.EMBER) ember else indigo, seed))
        return p
    }

    private fun wins(game: Game, size: Int, games: Int): Pair<Int, Int> {
        var strong = 0
        var weak = 0
        repeat(games) { n ->
            val first = if (n % 2 == 0) Side.EMBER else Side.INDIGO
            when (match(game, size, first, n * 97L + 5, 2, if (game == Game.FOUR) 1 else 1).winner) {
                Side.EMBER -> strong++
                Side.INDIGO -> weak++
                null -> Unit
            }
        }
        return strong to weak
    }

    @Test fun `the strongest level never loses on 3x3, whatever is played`() {
        fun explore(p: Position) {
            if (p.over) {
                assertTrue(p.winner != Side.EMBER)
                return
            }
            if (p.turn == Side.INDIGO) explore(p.play(Rival.move(p, 2, 11))) else p.legal().forEach { explore(p.play(it)) }
        }
        explore(newPosition(Game.TICTACTOE, 3, Side.EMBER))
        explore(newPosition(Game.TICTACTOE, 3, Side.INDIGO))
    }

    @Test fun `the same seed gives the same move, and every move is legal`() {
        for (game in listOf(Game.TICTACTOE, Game.DOTS, Game.FOUR)) for (size in game.sizes) for (level in 0..2) {
            var p = newPosition(game, size, Side.INDIGO)
            val random = Random(size + level)
            repeat(6) { if (!p.over) p = p.play(p.legal().random(random)) }
            if (p.over) continue
            val move = Rival.move(p, level, 42)
            assertTrue(move in p.legal())
            assertEquals(move, Rival.move(p, level, 42))
        }
    }

    @Test fun `from the middle level up it takes a win and stops a loss`() {
        for (level in 1..2) {
            assertEquals(3, Rival.move(replay(Game.FOUR, 7, Side.EMBER, listOf(0, 0, 1, 1, 2, 2)), level, 1))
            val threat = replay(Game.FOUR, 7, Side.EMBER, listOf(0, 6, 0, 6, 0))
            assertEquals(0, Rival.move(threat, level, 1))
            assertEquals(2, Rival.move(replay(Game.TICTACTOE, 3, Side.EMBER, listOf(0, 8, 1)), level, 1))
        }
    }

    @Test fun `higher levels win more`() {
        val (fourStrong, fourWeak) = wins(Game.FOUR, 7, 8)
        assertTrue("four: $fourStrong to $fourWeak", fourStrong > fourWeak)
        val (dotStrong, dotWeak) = wins(Game.DOTS, 5, 40)
        assertTrue("dots: $dotStrong to $dotWeak", dotStrong > dotWeak * 3 / 2)
        val easy = (0 until 20).count { match(Game.DOTS, 4, Side.EMBER, it * 13L, 1, 0).winner == Side.EMBER }
        assertTrue("easy dots: $easy", easy >= 16)
    }

    @Test fun `a move comes quickly on the largest boards`() {
        val began = System.nanoTime()
        Rival.move(newPosition(Game.FOUR, 8, Side.EMBER), 2, 1)
        Rival.move(newPosition(Game.TICTACTOE, 5, Side.EMBER), 2, 1)
        Rival.move(newPosition(Game.DOTS, 6, Side.EMBER), 2, 1)
        val seconds = (System.nanoTime() - began) / 1e9
        assertTrue("took $seconds s", seconds < 8)
    }

    @Test fun `every puzzle has one first move that wins in two`() {
        for (n in 1..Puzzles.COUNT) {
            val puzzle = Puzzles.get(n)
            val p = puzzle.position()
            assertEquals(Side.EMBER, p.turn)
            assertEquals(listOf(puzzle.answer), p.legal().filter { Puzzles.winsInTwo(p, it) })
            assertTrue(p.legal().none { p.play(it).winner != null })
            val after = p.play(puzzle.answer)
            val reply = after.play(Puzzles.reply(after))
            assertTrue(reply.legal().any { reply.play(it).winner == Side.EMBER })
        }
        assertEquals(Puzzles.get(7), Puzzles.get(7))
        assertEquals(Puzzles.COUNT, (1..Puzzles.COUNT).map { Puzzles.get(it).moves }.toSet().size)
    }
}
