package com.inkfernstudio.ludosnakes.logic

import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class LayoutTest {
    @Test fun `the road goes round once without a gap`() {
        val road = LudoLayout.road
        assertEquals(52, road.toSet().size)
        for (i in road.indices) {
            val (a, b) = road[i]
            val (c, d) = road[(i + 1) % 52]
            // Corners of the cross are stepped over diagonally, everything else is next door.
            assertEquals("$i", 1, maxOf(abs(a - c), abs(b - d)))
        }
    }

    @Test fun `each way home starts beside its turning and ends at the middle`() {
        for (colour in 0..3) {
            val turning = LudoLayout.road[Spot.square(colour, Spot.TURNING)!!]
            val lane = LudoLayout.lane(colour)
            assertEquals(1, abs(turning.first - lane[0].first) + abs(turning.second - lane[0].second))
            assertEquals(2, abs(lane.last().first - 7) + abs(lane.last().second - 7))
            assertTrue(lane.none { it in LudoLayout.road })
        }
    }

    @Test fun `every place is on the board and no two courtyard places are the same`() {
        assertEquals(16, (0..3).flatMap { c -> (0..3).map { LudoLayout.yard(c, it) } }.toSet().size)
        for (colour in 0..3) for (piece in 0..3) for (step in -1..57) {
            val p = LudoLayout.place(colour, piece, step)
            assertTrue(p.x in 0f..15f && p.y in 0f..15f)
        }
        // The start square of a colour is beside its own courtyard.
        assertEquals(Point(6.5f, 13.5f), LudoLayout.place(0, 0, 0))
        assertEquals(Point(1.5f, 6.5f), LudoLayout.place(1, 0, 0))
    }

    @Test fun `snakes start at the head, end at the tail and stay on the board`() {
        for (hill in Hill.ALL) for ((head, tail) in hill.snakes) {
            assertEquals(HillLayout.middle(hill, head).x, HillLayout.snake(hill, head, tail, 0f).x, .02f)
            assertEquals(HillLayout.middle(hill, tail).y, HillLayout.snake(hill, head, tail, 1f).y, .02f)
            for (i in 0..50) HillLayout.snake(hill, head, tail, i / 50f).let {
                assertTrue(it.x in 0f..hill.side.toFloat() && it.y in 0f..hill.side.toFloat())
            }
        }
    }
}
