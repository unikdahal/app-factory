package com.inkfernstudio.twoplayerpack.logic

import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PongTest {
    private val frame = 1 / 60f

    private fun play(start: Pong, level: Int, seconds: Int, near: (Pong) -> Float): Pong {
        var p = start
        repeat(seconds * 60) { p = p.step(frame, near(p), p.rivalGoal(level, frame)) }
        return p
    }

    @Test fun `the ball waits, then goes to the side that serves next`() {
        var p = Pong(5, serveTo = Side.INDIGO)
        repeat(30) { p = p.step(frame, .5f, .5f) }
        assertEquals(0f, p.vy, 0f)
        repeat(40) { p = p.step(frame, .5f, .5f) }
        assertTrue(p.vy < 0)
    }

    @Test fun `a missed ball is a point, and the other side gets the serve`() {
        var p = Pong(5, vx = 0f, vy = 1f, x = .9f, y = 1.5f, wait = 0f)
        repeat(30) { if (p.emberScore + p.indigoScore == 0) p = p.step(frame, .2f, .5f) }
        assertEquals(1, p.indigoScore)
        assertEquals(Side.EMBER, p.serveTo)
        assertEquals(Pong.Event.POINT, p.event)
        assertEquals(.5f, p.x, 0f)
    }

    @Test fun `a hit sends the ball back faster, and the edge of the bat gives an angle`() {
        val coming = Pong(5, vx = 0f, vy = 1f, x = .58f, y = 1.4f, wait = 0f)
        var p = coming
        repeat(10) { if (p.rally == 0) p = p.step(frame, .5f, .5f) }
        assertEquals(1, p.rally)
        assertTrue(p.vy < 0 && p.vx > 0)
        assertTrue(hypot(p.vx, p.vy) >= Pong.SPEED)
    }

    @Test fun `the ball stays on the table and keeps moving in every arena`() {
        for (arena in Pong.ARENAS.indices) {
            var p = Pong(11, arena, seed = 9)
            repeat(60 * 90) {
                p = p.step(frame, if (it % 400 < 300) p.x else .2f, p.x)
                assertTrue(p.x in 0f..1f && p.y in -.1f..Pong.LENGTH + .1f)
                if (p.wait == 0f && p.vy != 0f) assertTrue(hypot(p.vx, p.vy) in .5f..2.5f)
            }
        }
    }

    @Test fun `it ends at the target and then stands still`() {
        val p = play(Pong(5, seed = 3), 2, 240) { .13f }
        assertTrue(p.over)
        assertEquals(Side.INDIGO, p.winner)
        assertEquals(5, p.indigoScore)
        assertEquals(p, p.step(frame, .5f, .5f))
        assertNull(Pong(5).winner)
        assertFalse(Pong(5).over)
    }

    @Test fun `the phone gets better with each level and can still be beaten`() {
        val lost = (0..2).map { level ->
            (1L..4L).sumOf { seed ->
                play(Pong(11, seed = seed), level, 120) { q ->
                    // A steady player who aims for the corners.
                    if (q.vy > 0) q.x + (if (q.rally % 2 == 0) .1f else -.1f) else .5f
                }.emberScore
            }
        }
        assertTrue("points won against each level: $lost", lost[0] > lost[2] && lost[0] >= lost[1])
        assertTrue("points won against each level: $lost", lost[2] > 0)
    }

    @Test fun `the same rally twice is the same rally`() {
        assertEquals(play(Pong(7, 2, 5), 1, 20) { it.x }, play(Pong(7, 2, 5), 1, 20) { it.x })
    }

    @Test fun `a long pause doesn't throw the ball through a bat`() {
        val p = Pong(5, vx = 0f, vy = 1f, x = .5f, y = 1.4f, wait = 0f)
        assertTrue(p.step(60f, .5f, .5f).y < 1.45f)
    }
}
