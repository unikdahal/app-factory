package com.inkfernstudio.truckhousebuilder

import com.inkfernstudio.truckhousebuilder.art.*
import com.inkfernstudio.truckhousebuilder.logic.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {
    // Building a truck

    @Test fun `there are eight trucks and each has four to eight loose pieces`() {
        assertEquals(8, Truck.entries.size)
        for (t in Truck.entries) assertTrue("$t has ${slots(t).size}", slots(t).size in 4..8)
    }

    @Test fun `piece names are unique in every truck and house`() {
        for (t in Truck.entries) assertEquals(pieces(t).size, pieces(t).map { it.id }.toSet().size)
        for (h in House.entries) assertEquals(parts(h).size, parts(h).map { it.id }.toSet().size)
    }

    @Test fun `a piece clicks in from a good way off, but not from the other side`() {
        for (t in Truck.entries) for (s in slots(t)) {
            val a = Assembly(slots(t))
            assertTrue(s.reach >= 74)
            assertNotNull(a.slotFor(s.id, s.x + 50, s.y + 50))
            assertNull(a.slotFor(s.id, s.x + 900, s.y))
        }
    }

    @Test fun `any wheel fits any wheel place, and the nearest one wins`() {
        val a = Assembly(slots(Truck.TIPPER))
        val last = a.slots.first { it.id == "wheel3" }
        assertEquals("wheel3", a.slotFor("wheel1", last.x, last.y)?.id)
        val b = a.place("wheel1", "wheel3")
        assertEquals(setOf("wheel3"), b.placed)
        assertEquals("wheel1", b.homeFor("wheel3")?.id)
    }

    @Test fun `a cab doesn't fit where a wheel goes`() {
        val a = Assembly(slots(Truck.TIPPER))
        assertEquals(a, a.place("cab", "wheel1"))
        assertEquals(a, a.place("nothing", "wheel1"))
        assertNull(a.homeFor("nothing"))
    }

    @Test fun `every truck and every house can be finished by tapping only`() {
        for (all in Truck.entries.map { slots(it) } + House.entries.map { homeSlots(it) }) {
            var a = Assembly(all)
            var steps = 0
            while (!a.done) {
                val p = a.left.first().id
                a = a.place(p, a.homeFor(p)!!.id)
                assertTrue(steps++ < 20)
            }
        }
    }

    @Test fun `a truck is built when the last piece is in, and stays so`() {
        val all = slots(Truck.VAN).map { it.id }.toSet()
        var b = TruckBuild(Truck.VAN)
        for (p in all) { assertFalse(b.built); b = b.place(p, all) }
        assertTrue(b.built)
        assertEquals(b, b.place("nonsense", all))
        val loose = b.copy(livery = Livery(paper = 7)).apart()
        assertFalse(loose.built)
        assertEquals(7, loose.livery.paper)
    }

    // Mud and washing

    @Test fun `mud adds up to a limit and all of it can be washed off`() {
        var b = TruckBuild(Truck.DIGGER)
        repeat(20) { b = b.splash(it) }
        assertEquals(TruckBuild.MOST_MUD, b.mud.size)
        assertEquals(b.mud, TruckBuild(Truck.DIGGER).let { var c = it; repeat(20) { i -> c = c.splash(i) }; c.mud })
        var rubs = 0
        while (b.mud.isNotEmpty()) { b = b.scrub(b.mud.first().x, b.mud.first().y); assertTrue(rubs++ < 200) }
    }

    @Test fun `mud only sticks to a piece of the truck`() {
        for (t in Truck.entries) {
            assertTrue("$t", zones(t).size >= 2)
            // The bed tips, and mud on it would be left hanging in the air.
            assertTrue("$t", pieces(t).filter { it.id in setOf("bed", "boom", "ladder", "arm", "bucket", "hook") }.none { p -> zones(t).any { z -> z.x + z.w / 2 == p.x && z.y == p.y - p.h * 0.3f } })
            for (seed in 0..60) for (m in TruckBuild(t).splash(seed, zones(t)).mud) {
                assertTrue("$t $m", pieces(t).any { kotlin.math.abs(m.x - it.x) <= it.w / 2 && kotlin.math.abs(m.y - it.y) <= it.h / 2 })
            }
        }
    }

    @Test fun `rubbing somewhere else changes nothing`() {
        val b = TruckBuild(Truck.DIGGER).splash(1)
        assertEquals(b, b.scrub(-900f, -900f))
        assertEquals(TruckBuild(Truck.DIGGER), TruckBuild(Truck.DIGGER).scrub(100f, 100f))
    }

    // Driving

    @Test fun `the same seed and truck give the same road`() {
        assertEquals(Trip.of(41, Truck.CRANE), Trip.of(41, Truck.CRANE))
        assertTrue(Trip.of(41, Truck.CRANE) != Trip.of(42, Truck.CRANE))
    }

    @Test fun `every road has three jobs in order, on flat ground, with nothing in the way`() {
        for (seed in 0..200) for (t in Truck.entries) {
            val trip = Trip.of(seed, t)
            assertEquals(3, trip.jobs.size)
            assertEquals(trip.jobs.sortedBy { it.x }, trip.jobs)
            assertTrue(trip.jobs.last().x < trip.length)
            for (j in trip.jobs) {
                assertEquals(0f, trip.road(j.x), 0.001f)
                assertEquals(0f, trip.road(j.x + 200), 0.001f)
                assertTrue(trip.props.none { it.x > j.x - 240 && it.x < j.x + 640 })
            }
        }
    }

    @Test fun `the four seasons come round`() {
        assertEquals(Season.entries, (0..3).map { Trip.of(it, Truck.VAN).season })
        assertEquals(Season.WINTER, Trip.of(-1, Truck.VAN).season)
    }

    private fun Drive.go(seconds: Float, leaving: Int? = null): Drive { var d = this; repeat((seconds * 60).toInt()) { d = d.step(1 / 60f, true, leaving) }; return d }

    @Test fun `the truck stops at a job by itself and gets home in the end`() {
        for (t in Truck.entries) {
            var d = Drive(Trip.of(5, t))
            for (i in 0..2) {
                d = d.go(12f)
                assertEquals(i, d.job)
                assertEquals(0f, d.speed, 0f)
                repeat(d.trip.jobs[i].presses) { d = d.work() }
                assertTrue(d.finished(i))
                assertNull(d.job)
            }
            d = d.go(12f)
            assertTrue(d.home)
            assertEquals(d.x, d.go(1f).x, 0f)
            assertEquals(3, d.splashed.size)
        }
    }

    @Test fun `a job can be left undone`() {
        var d = Drive(Trip.of(5, Truck.DIGGER)).go(12f)
        d = d.go(12f, leaving = 0)
        assertEquals(1, d.job)
        assertFalse(d.finished(0))
    }

    @Test fun `working away from a job does nothing, and standing still goes nowhere`() {
        val d = Drive(Trip.of(5, Truck.DIGGER))
        assertEquals(d, d.work())
        assertEquals(d, d.step(0.1f, false, null))
        assertEquals(0f, d.step(0f, true, null).x, 0f)
    }

    // Houses

    @Test fun `a house goes from soil to lights`() {
        val all = homeSlots(House.COTTAGE).map { it.id }.toSet()
        var b = HouseBuild(1, House.COTTAGE)
        assertEquals(b, b.pour(1f))
        assertEquals(b, b.dig(99))
        repeat(HouseBuild.LUMPS) { b = b.dig(it); b = b.dig(it) }
        assertEquals(Stage.POUR, b.stage)
        assertEquals(b, b.pour(-1f))
        b = b.pour(0.4f)
        assertEquals(Stage.POUR, b.stage)
        b = b.pour(9f)
        assertEquals(1f, b.poured, 0f)
        assertEquals(b, b.place("chimney pot", all))
        for (p in all) b = b.place(p, all)
        assertEquals(Stage.PAPER, b.stage)
        b = b.next().next().next()
        assertEquals(Stage.LIGHTS, b.stage)
    }

    @Test fun `walls come before the roof, and the roof before the windows`() {
        for (h in House.entries) {
            val groups = parts(h).map { it.group }
            assertEquals("$h", groups.sorted(), groups)
            assertEquals(4, groups.toSet().size)
            assertTrue(parts(h).any { it.id == "door" })
        }
    }

    @Test fun `every house has two windows or more to light`() {
        for (h in House.entries) assertTrue("$h", lights(h).size >= 2)
    }

    @Test fun `plants always stand on the plot`() {
        for (x in floatArrayOf(-900f, 0f, 250f, 9000f)) for (y in floatArrayOf(-900f, 470f, 9000f)) {
            val (px, py) = Garden.stand(x, y)
            assertTrue(px in Garden.LEFT..Garden.RIGHT && py in Garden.BACK..Garden.FRONT)
        }
    }

    @Test fun `a full garden makes room for the newest thing`() {
        var b = HouseBuild(1, House.BARN)
        repeat(Garden.MOST + 5) { b = b.plant(Decor.entries[it % 14], it * 10f, 450f) }
        assertEquals(Garden.MOST, b.garden.size)
        assertEquals(Decor.entries[(Garden.MOST + 4) % 14], b.garden.last().decor)
        assertEquals(b, b.move(999, 0f, 0f))
        assertEquals(b, b.unplant(-1))
        assertEquals(Garden.MOST - 1, b.unplant(3).garden.size)
    }

    @Test fun `a window goes on and off`() {
        val b = HouseBuild(1, House.SHOP).toggleLight("win1")
        assertEquals(setOf("win1"), b.lit)
        assertEquals(emptySet<String>(), b.toggleLight("win1").lit)
    }

    // The town and the album

    @Test fun `starting the same house again carries on with it`() {
        val (w, id) = World().start(House.CASTLE)
        assertEquals(w to id, w.start(House.CASTLE))
        val done = w.with(w.house(id)!!.copy(finished = true))
        val (w2, id2) = done.start(House.CASTLE)
        assertTrue(id2 != id)
        assertEquals(2, w2.houses.size)
    }

    @Test fun `the town has room for a limited number of houses`() {
        var w = World()
        repeat(World.MOST_HOUSES + 6) { val (n, id) = w.start(House.entries[it % 6]); w = n.with(n.house(id)!!.copy(finished = true)) }
        assertEquals(World.MOST_HOUSES, w.town.size)
    }

    @Test fun `a removed photo goes back to its place`() {
        var w = World()
        repeat(5) { w = w.snap(Photo(0, truck = Truck.VAN)) }
        assertEquals(5, w.photos.map { it.id }.toSet().size)
        val gone = w.photos[2]
        assertEquals(w, w.remove(gone.id).putBack(gone, 2))
        assertEquals(w, w.putBack(gone, 2))
        assertEquals(w, w.remove(-1))
        assertEquals(gone, World().putBack(gone, 99).photos.single())
    }

    @Test fun `the album keeps the newest pictures`() {
        var w = World()
        repeat(World.MOST_PHOTOS + 3) { w = w.snap(Photo(0)) }
        assertEquals(World.MOST_PHOTOS, w.photos.size)
        assertTrue(w.photos.first().id > w.photos.last().id)
    }

    @Test fun `papers wrap around, so an odd number is still a paper`() {
        assertEquals(sheet(0), sheet(SHEETS.size))
        assertEquals(sheet(SHEETS.size - 1), sheet(-1))
    }
}
