package com.inkfernstudio.balloonbubblepop.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyTest {
    private fun open(place: Place, seed: Long = 7, rules: Rules = Rules()) = Sky.open(place, seed, 411f, 840f, rules)

    /** Any float, because the JVM's float maths may differ in the last digit after a different number of steps. */
    private fun places(sky: Sky) = sky.drifters.map { Triple(it.id, it.figure, it.hue) }

    @Test fun `every sky is full of things to touch when it opens, all on the screen`() {
        for (place in Place.entries) {
            val sky = open(place)
            assertTrue("$place", sky.drifters.size >= 3)
            for (d in sky.drifters) {
                assertTrue("$place x ${d.x}", d.x >= d.r - 0.01f && d.x <= 411f - d.r + 0.01f)
                assertTrue("$place y ${d.y}", d.y > 100f && d.y < 840f)
            }
        }
    }

    @Test fun `the same seed and the same touches give the same sky`() {
        fun play() = (1..200).fold(open(Place.BUBBLES)) { sky, i -> sky.advance(i * 100L).touch((i * 37 % 411).toFloat(), (i * 91 % 840).toFloat()).sky }
        assertEquals(play(), play())
        assertNotEquals(open(Place.BALLOONS, 1), open(Place.BALLOONS, 2))
    }

    @Test fun `the number of pictures a second changes nothing`() {
        val slow = (1..40).fold(open(Place.LETTERS)) { sky, i -> sky.advance(i * 1000L) }
        val fast = (1..4800).fold(open(Place.LETTERS)) { sky, i -> sky.advance(i * 40_000L / 4800) }
        assertEquals(slow.now, fast.now)
        assertEquals(places(slow), places(fast))
    }

    @Test fun `the sky never runs empty and never crowds, however long it's left`() {
        for (place in Place.entries) for (pace in Pace.entries) {
            var sky = open(place, rules = Rules(pace))
            for (i in 1..600) {
                sky = sky.advance(i * 500L)
                assertTrue("$place $pace is empty at $i", sky.drifters.isNotEmpty())
                assertTrue("$place $pace has ${sky.drifters.size}", sky.drifters.size <= Sky.MOST)
            }
        }
    }

    @Test fun `popping everything at once brings new ones within two seconds`() {
        var sky = open(Place.BALLOONS)
        for (d in sky.drifters) sky = sky.pop(d)
        assertTrue(sky.drifters.isEmpty())
        assertTrue(sky.advance(sky.now + 2000).drifters.isNotEmpty())
    }

    @Test fun `a touch near the edge of the smallest one still counts, a far one changes nothing`() {
        val sky = Sky(Place.WAND, 400f, 800f, nextSpawn = 99_999).blow(200f, 400f, 5f)
        assertEquals(28f, sky.drifters.single().r, 0f)
        assertNotNull(sky.touch(237f, 400f).popped)
        val miss = sky.touch(260f, 400f)
        assertNull(miss.popped)
        assertSame(sky, miss.sky)
    }

    @Test fun `three fingers pop three balloons in the same moment`() {
        val sky = open(Place.BALLOONS)
        val three = sky.drifters.take(3)
        val after = three.fold(sky) { s, d -> s.touch(d.xAt(s.now), d.yAt(s.now)).sky }
        assertEquals(sky.drifters.size - 3, after.drifters.size)
    }

    @Test fun `the same one can't pop twice`() {
        val sky = open(Place.BALLOONS)
        val once = sky.pop(sky.drifters[0])
        assertSame(once, once.pop(sky.drifters[0]))
    }

    @Test fun `a soap bubble becomes three small ones that stay within reach, and those are the last`() {
        val sky = open(Place.BUBBLES)
        val big = sky.drifters.minByOrNull { it.x }!!
        val after = sky.pop(big)
        val small = after.drifters.filter { it.kind == Kind.DROP }
        assertEquals(3, small.size)
        for (d in small) {
            assertTrue(d.r >= Sky.SMALLEST && d.r < big.r)
            assertTrue(d.x + d.kickX >= d.r - 0.01f || d.kickX >= 0f)
        }
        assertEquals(after.drifters.size - 1, after.pop(small[0]).drifters.size)
    }

    @Test fun `letters come in the order of the alphabet and start again after Z`() {
        var sky = open(Place.LETTERS)
        val seen = sky.drifters.map { it.figure }.toMutableList()
        var last = sky.nextId
        var t = 0L
        while (seen.size < 30) {
            t += 200
            sky = sky.advance(t)
            sky.drifters.filter { it.id >= last }.forEach { seen += it.figure }
            last = sky.nextId
        }
        assertEquals((0 until seen.size).map { it % 26 }, seen)
    }

    @Test fun `what comes from below goes past the button in the corner, not behind it`() {
        for (place in listOf(Place.LETTERS, Place.NUMBERS, Place.SHAPES, Place.BALLOONS)) {
            var sky = open(place)
            val first = sky.nextId
            for (i in 1..900) {
                sky = sky.advance(i * 100L)
                for (d in sky.drifters) if (d.id >= first && d.yAt(sky.now) in 60f..150f) {
                    assertTrue("$place ${d.xAt(sky.now)}", d.xAt(sky.now) - d.r > 60f)
                    assertTrue(d.xAt(sky.now) + d.r < 412f)
                }
            }
        }
    }

    @Test fun `nothing that comes from below swings off the side`() {
        for (place in Place.entries) {
            var sky = open(place)
            val first = sky.nextId
            for (i in 1..900) {
                sky = sky.advance(i * 100L)
                for (d in sky.drifters) if (d.id >= first) assertTrue("$place ${d.xAt(sky.now)}", d.xAt(sky.now) - d.r > -1f && d.xAt(sky.now) + d.r < 412f)
            }
        }
    }

    @Test fun `numbers count from one to the number that was chosen`() {
        for (upTo in listOf(5, 10, 20)) {
            var sky = open(Place.NUMBERS, rules = Rules(upTo = upTo))
            assertEquals(1, sky.drifters[0].figure)
            for (i in 1..200) {
                sky = sky.advance(i * 500L)
                assertTrue(sky.drifters.all { it.figure in 1..upTo })
            }
        }
        assertTrue(open(Place.NUMBERS, rules = Rules(upTo = 0)).drifters.all { it.figure == 1 })
    }

    @Test fun `all nine shapes come before one comes again`() {
        var sky = open(Place.SHAPES)
        val seen = LinkedHashMap<Int, Int>()
        for (i in 0..200) {
            sky = sky.advance(i * 300L)
            sky.drifters.forEach { seen[it.id] = it.figure }
        }
        assertEquals(Figure.entries.indices.toSet(), seen.values.take(9).toSet())
    }

    @Test fun `neighbours have different colours`() {
        for (place in Place.entries) {
            val hues = open(place).drifters.map { it.hue }
            assertTrue("$place $hues", hues.zipWithNext().all { (a, b) -> a != b })
            assertTrue(hues.all { it in 0 until Sky.HUES })
        }
    }

    @Test fun `a lantern that is touched stays as a star, and the oldest star goes first`() {
        var sky = open(Place.NIGHT)
        var t = 0L
        var touched = 0
        while (touched < Sky.MOST_STARS + 5) {
            t += 500
            sky = sky.advance(t)
            sky.drifters.firstOrNull { it.yAt(t) < 840f }?.let { sky = sky.pop(it); touched++ }
        }
        assertEquals(Sky.MOST_STARS, sky.stars.size)
        assertTrue(sky.stars.all { it.x in 0f..1f })
    }

    @Test fun `the wand keeps its sizes and stops at forty`() {
        var sky = open(Place.WAND)
        assertEquals(84f, sky.blow(10f, 10f, 500f).drifters.last().r, 0f)
        repeat(100) { sky = sky.blow(200f, 400f, 40f) }
        assertEquals(Sky.MOST, sky.drifters.size)
    }

    @Test fun `one gift at a time, it stays on the screen, and it leaves if nobody wants it`() {
        val sky = open(Place.BALLOONS).offer(Sticker.OWL)
        assertSame(sky, sky.offer(Sticker.CAT))
        assertEquals(Sticker.OWL, sky.gift?.sticker)
        for (i in 1..50) sky.gift!!.xAt(i * 300L).let { assertTrue("$it", it > 0f && it < 411f) }
        assertNull(sky.advance(60_000).gift)
    }

    @Test fun `turning the phone keeps everything and its place`() {
        val sky = open(Place.BALLOONS).advance(3000)
        val wide = sky.resize(840f, 411f)
        assertEquals(sky.drifters.map { it.id }, wide.drifters.map { it.id })
        sky.drifters.zip(wide.drifters).forEach { (a, b) ->
            assertEquals(a.yAt(3000) / 840f, b.yAt(3000) / 411f, 0.001f)
            assertTrue(b.xAt(3000) in b.r - 0.01f..840f - b.r + 0.01f)
        }
        assertSame(sky, sky.resize(0f, 0f))
    }

    @Test fun `a very narrow window still works`() {
        for (place in Place.entries) {
            var sky = Sky.open(place, 3, 90f, 200f)
            for (i in 1..50) sky = sky.advance(i * 700L)
            assertTrue(sky.drifters.all { it.x.isFinite() && it.y.isFinite() })
        }
    }
}
