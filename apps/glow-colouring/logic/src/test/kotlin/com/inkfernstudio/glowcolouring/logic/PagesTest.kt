package com.inkfernstudio.glowcolouring.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PagesTest {
    @Test
    fun `there are 24 pages, six in each world`() {
        assertEquals(24, PageBook.all.size)
        assertEquals(24, PageBook.all.map { it.id }.toSet().size)
        for (world in World.entries) assertEquals(6, PageBook.of(world).size)
        assertEquals(null, PageBook.find("nothing"))
    }

    @Test
    fun `regions are numbered in order, because pictures are saved by number`() {
        for (page in PageBook.all) {
            assertEquals(page.id, page.regions.indices.toList(), page.regions.map { it.region })
            assertTrue(page.id, page.regions.size in 10..30)
        }
    }

    /** The number of regions is part of the save format. A page may change its look, not its count. */
    @Test
    fun `the size of each page is fixed`() {
        val sizes = PageBook.all.joinToString(" ") { "${it.id}:${it.regions.size}" }
        assertEquals(
            "fox:18 owl:19 turtle:18 elephant:17 whale:14 hedgehog:16 camper:21 train:25 sailboat:16 tractor:24 balloon:13 " +
                "helicopter:18 rocket:18 planets:13 astronaut:22 saucer:18 robot:24 moon:12 sunflower:20 butterfly:19 " +
                "toadstool:21 tree:18 snail:17 rainbow:14",
            sizes,
        )
    }

    /** 56 dp, on a phone 411 dp wide, is 136 units. A round target of that size has an area of 14,500. */
    @Test
    fun `every region can be hit by a small finger`() {
        val small = ArrayList<String>()
        for (page in PageBook.all) {
            val area = IntArray(page.regions.size)
            for (x in 5 until 1000 step 10) for (y in 5 until 1000 step 10) {
                val region = page.touched(x.toFloat(), y.toFloat())
                if (region >= 0) area[region] += 100
            }
            area.forEachIndexed { i, a -> if (a < 12_600) small += "${page.id} $i $a" }
        }
        assertEquals(emptyList<String>(), small)
    }

    @Test
    fun `the first hint points at the shape it means`() {
        for (page in PageBook.all) {
            val region = page.touched(page.start.x, page.start.y)
            assertEquals(page.id, Ink.REGION, page.regions[region].ink)
            assertEquals(page.id, page.regions.filter { it.ink == Ink.REGION }.maxOf { page.seen[it.region] }, page.seen[region])
        }
    }

    @Test
    fun `any touch on a page means something`() {
        for (page in PageBook.all) {
            for (x in -600..1600 step 100) for (y in -600..1600 step 100) {
                assertTrue("${page.id} $x $y", page.touched(x.toFloat(), y.toFloat()) >= 0)
            }
        }
    }

    @Test
    fun `sample lights fit their pages`() {
        for ((id, lights) in Props.samples) {
            assertEquals(id, PageBook.find(id)!!.regions.size, lights.size)
            assertTrue(id, lights.all { it in Light.entries.indices })
        }
        assertEquals(Props.moth.regions.size, Props.mothLights.size)
        assertEquals(Props.cottage.regions.size, Props.cottageLights.size)
    }

    @Test
    fun `an outline knows its inside and its edge`() {
        val circle = oval(500f, 500f, 100f)
        assertTrue(circle.contains(500f, 590f))
        assertTrue(!circle.contains(500f, 610f))
        assertEquals(20f, circle.distance(500f, 620f), 1f)
        assertEquals(100f, circle.distance(500f, 500f), 1f)
        assertEquals(200f, circle.box.width, 1f)
        val box = slab(0f, 0f, 100f, 50f)
        assertTrue(box.contains(99f, 49f))
        val twin = blob("300,100 200,200 300,300").mirrored().box
        assertEquals(blob("700,100 800,200 700,300").box.left, twin.left, .01f)
        assertEquals(800f, twin.right, .01f)
    }

    @Test
    fun `neon letters cover the alphabet and keep their width`() {
        assertTrue(Tubes.covers("abcdefghijklmnopqrstuvwxyz my lights"))
        assertTrue(!Tubes.covers("Déjà vu"))
        assertTrue(!Tubes.covers(""))
        assertEquals(0f, Tubes.write("").width, 0f)
        assertTrue(Tubes.write("moon").width > Tubes.write("mo").width)
    }
}
