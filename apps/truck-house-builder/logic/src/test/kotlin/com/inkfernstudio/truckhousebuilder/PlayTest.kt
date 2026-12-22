package com.inkfernstudio.truckhousebuilder

import com.inkfernstudio.truckhousebuilder.art.homeSlots
import com.inkfernstudio.truckhousebuilder.art.lights
import com.inkfernstudio.truckhousebuilder.art.slots
import com.inkfernstudio.truckhousebuilder.art.zones
import com.inkfernstudio.truckhousebuilder.logic.*
import com.inkfernstudio.truckhousebuilder.paper.*
import com.inkfernstudio.truckhousebuilder.play.*
import com.inkfernstudio.truckhousebuilder.sound.Sfx
import com.inkfernstudio.truckhousebuilder.sound.Synth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** Runs every picture without a screen, so a crash in a drawing shows up here. */
private class BlindPen : Pen() {
    var depth = 0
    override fun push() { depth++ }
    override fun pop() { depth-- }
    override fun move(x: Float, y: Float) = check(x.isFinite() && y.isFinite())
    override fun turn(degrees: Float) = check(degrees.isFinite())
    override fun zoom(sx: Float, sy: Float) = check(sx.isFinite() && sy.isFinite())
    override fun clip(s: Shape) = Unit
    override fun fill(s: Shape, color: Int) = check(s.points.all { it.isFinite() })
    override fun wash(s: Shape, top: Int, bottom: Int) = Unit
    override fun line(s: Shape, color: Int, width: Float, dash: Float, gap: Float) = check(width >= 0)
    override fun blur(s: Shape, color: Int, radius: Float) = Unit
    override fun grain(s: Shape, strength: Float) = Unit
    override fun glow(x: Float, y: Float, radius: Float, color: Int) = Unit
    override fun film(s: Shape, color: Int) = Unit
    private val seen = HashSet<Any>()
    override fun sprite(key: Any, box: Box, alpha: Float, draw: Pen.() -> Unit) {
        check(box.width > 0 && box.height > 0) { "$key has an empty box" }
        if (making) return draw()
        if (seen.add(key)) { making = true; draw(); making = false }
    }
}

private class Hand(room: Room, world: World = World()) : Phone {
    val said = ArrayList<String>()
    var finished = 0
    var kept = world
    val director = Director(world, this).also { it.fit(room) }
    private val pen = BlindPen()

    override fun say(word: Word) = word.name.replace('_', ' ')
    override fun play(sound: Sfx, pitch: Float, loud: Float) { said.add(sound.name) }
    override fun honk(truck: Truck) { said.add("honk") }
    override fun motor(speed: Float) = Unit
    override fun buzz(strong: Boolean) = Unit
    override fun keep(world: World) { kept = world }
    override fun grownUps() { said.add("grown") }
    override fun share(photo: Photo) { said.add("share") }
    override fun finished() { finished++ }

    fun wait(seconds: Float) {
        repeat((seconds * 30).toInt()) { director.update(1 / 30f) }
        director.draw(pen)
        assertEquals(0, pen.depth)
    }

    fun ids() = director.targets().map { it.id }

    fun tap(id: String, then: Float = 0.7f) {
        val t = director.targets().firstOrNull { it.id == id } ?: error("no $id in ${director.scene::class.simpleName}: ${ids()}")
        director.down(1, t.box.cx, t.box.cy)
        director.up(1, t.box.cx, t.box.cy)
        wait(then)
    }

    fun buildTruck() { while (ids().any { it.startsWith("piece") }) tap(ids().first { it.startsWith("piece") }, 0.5f) }
}

class PlayTest {
    private val rooms = listOf(
        Room(360f, 640f, 24f, 0f), Room(411f, 731f, 24f, 24f), Room(411f, 914f, 30f, 24f), Room(420f, 672f, 16f, 16f),
        Room(731f, 411f, 24f, 0f), Room(914f, 411f, 0f, 20f, 30f), Room(640f, 360f, 24f, 0f), Room(360f, 640f, 24f, 0f, 0f, 2f),
    )

    private fun rich(): World {
        var w = World(trips = 3, finds = setOf(Find.KITE))
        for (t in Truck.entries) w = w.with(TruckBuild(t, placed = slots(t).map { it.id }.toSet(), built = true).splash(t.ordinal, zones(t)))
        for (h in House.entries) {
            val (n, id) = w.start(h)
            w = n.with(n.house(id)!!.copy(stage = Stage.LIGHTS, poured = 1f, placed = homeSlots(h).map { it.id }.toSet(), finished = true, lit = lights(h).map { it.first }.toSet(), garden = Decor.entries.map { Planted(it, 30f * it.ordinal, 450f) }))
            w = w.snap(Photo(0, house = w.house(id), night = id % 2 == 0))
        }
        return w.snap(Photo(0, truck = Truck.VAN, livery = Livery(3)))
    }

    /** Every place a finger can go: big enough, on the screen, and not under another one. */
    private fun check(h: Hand, room: Room, where: String) {
        val all = h.director.targets()
        assertTrue("$where has nothing to touch", all.isNotEmpty())
        for (t in all) {
            assertTrue("$where: ${t.id} is ${t.box.width} by ${t.box.height}", t.box.width >= 55.9f && t.box.height >= 55.9f)
            assertTrue("$where: ${t.id} has no name", t.label.isNotBlank())
            assertTrue("$where: ${t.id} ${t.box} is off the screen $room", t.box.cx in 0f..room.w && t.box.cy in 0f..room.h)
        }
        assertEquals(where, all.size, all.map { it.id }.toSet().size)
        // Buttons that stay put never cover each other's middle.
        val fixed = all.filter { it.id in setOf("home", "go", "work", "horn", "next", "rinse", "sponge", "wash", "apart", "snap", "undo", "trucks", "houses", "photos", "grown", "scoop", "pour") || it.id.startsWith("tab") || it.id.startsWith("pick") || it.id.startsWith("sheet") || it.id.startsWith("face") || it.id.startsWith("step") }
        for (a in fixed) for (b in fixed) if (a !== b) assertTrue("$where: ${a.id} covers ${b.id}", !a.box.holds(b.box.cx, b.box.cy))
    }

    @Test fun `every screen fits every phone with targets of 56dp`() {
        for (room in rooms) {
            val h = Hand(room, rich())
            fun at(name: String) = check(h, room, "$name on ${room.w} x ${room.h}")
            h.wait(0.6f); at("town")
            h.tap("trucks", 1f); at("trucks")
            h.tap("cell0", 1f); at("paint")
            h.tap("tab1"); at("drivers")
            h.tap("tab2"); at("stickers")
            h.tap("wash", 1f); at("wash")
            h.tap("home", 1f)
            h.tap("photos", 1f); at("photos")
            h.tap(h.ids().first { it.startsWith("photo") }); at("photo")
            h.tap("shut"); h.tap("home", 1f)
            h.tap("houses", 1f); at("houses")
            h.tap("cell0", 1f); at("dig")
            repeat(HouseBuild.LUMPS) { h.tap("scoop", 0.8f) }
            at("pour")
            h.director.activate("pour"); h.director.activate("pour"); h.director.activate("pour"); h.wait(0.5f)
            at("build"); h.buildTruck(); h.wait(1f); at("paper")
            h.tap("next"); h.tap("decor0"); at("garden")
            h.tap("next"); h.tap("sky", 1.5f); at("lights")
            h.tap("snap", 3f); at("town again")
            assertEquals(1, h.finished)
        }
    }

    @Test fun `from the first tap to a clean truck, for all eight`() {
        for (t in Truck.entries) {
            val h = Hand(rooms[1], if (t == Truck.DIGGER) World() else World().with(TruckBuild(t, placed = setOf(slots(t).first().id))))
            h.wait(0.5f)
            h.tap("first", 1f)
            h.buildTruck()
            h.wait(3f)
            assertTrue("$t", h.director.world.truck(t).built)
            assertEquals(1, h.director.world.photos.size)
            h.tap("pick5"); h.tap("tab1"); h.tap("pick3"); h.tap("tab2"); h.tap("pick2")
            assertEquals(Livery(5, 1, Driver.CAT, Badge.BOLT), h.director.world.truck(t).livery)
            h.tap("go", 1f)
            repeat(3) { i ->
                h.tap("horn", 0.2f); h.tap("go", 14f)
                repeat(Trip.of(0, t).jobs[i].presses) { h.tap("work", 1.6f) }
            }
            h.tap("go", 1f); h.wait(12f)
            assertEquals("$t", 1, h.director.world.trips)
            assertTrue(h.director.scene is WashScene)
            assertTrue(h.director.world.truck(t).mud.isNotEmpty())
            var taps = 0
            while (h.director.world.truck(t).mud.isNotEmpty()) { h.tap("sponge", 0.1f); assertTrue(taps++ < 40) }
            h.tap("rinse", 3f)
            h.tap("town", 1f)
            assertEquals(1, h.finished)
            assertEquals(h.director.world, h.kept)
        }
    }

    @Test fun `every house can be built, and stands in the town`() {
        for (house in House.entries) {
            val h = Hand(rooms[1])
            h.wait(0.5f)
            h.tap("houses", 1f); h.tap("cell${house.ordinal}", 1f)
            repeat(HouseBuild.LUMPS) { h.tap(h.ids().first { it.startsWith("lump") }) }
            val pour = h.director.targets().first { it.id == "pour" }
            h.director.down(1, pour.box.cx, pour.box.cy); h.wait(3f); h.director.up(1, pour.box.cx, pour.box.cy)
            h.wait(0.6f); h.buildTruck(); h.wait(0.5f)
            h.tap("tab1"); h.tap("sheet8"); h.tap("next")
            for (i in 0..13) h.tap("decor$i", 0.1f)
            h.tap("next"); h.tap("sky", 1.5f)
            for (id in h.ids().filter { it.startsWith("light") }) h.director.activate(id)
            h.tap("snap", 3f)
            val b = h.director.world.town.single()
            assertEquals(lights(house).size, b.lit.size)
            assertEquals(8, b.look.roof)
            h.tap("house${b.id}", 1f)
            h.tap("step0"); h.tap("step1"); h.tap("step2"); h.tap("home", 1f)
        }
    }

    @Test fun `closing the game half way keeps the pieces that are in place`() {
        val h = Hand(rooms[1])
        h.wait(0.5f); h.tap("first", 1f)
        repeat(3) { h.tap(h.ids().first { it.startsWith("piece") }) }
        val again = Hand(rooms[1], h.kept)
        again.wait(0.5f); again.tap("first", 1f)
        assertEquals(3, again.director.world.truck(Truck.DIGGER).placed.size)
        again.buildTruck(); again.wait(0.3f)
        assertTrue(again.director.world.truck(Truck.DIGGER).built)
    }

    @Test fun `a piece dropped in the wrong place goes back, and dragging puts it in`() {
        val h = Hand(rooms[1])
        h.wait(0.5f); h.tap("first", 1f)
        val d = h.director
        fun drag(x: Float, y: Float) {
            val t = d.targets().first { it.id == "piece0" }
            d.down(1, t.box.cx, t.box.cy)
            for (i in 1..10) { d.move(1, t.box.cx + (x - t.box.cx) * i / 10, t.box.cy + (y - t.box.cy) * i / 10); d.update(1 / 60f) }
            d.up(1, x, y); h.wait(0.8f)
        }
        drag(400f, 560f)
        assertTrue(d.world.truck(Truck.DIGGER).placed.isEmpty())
        assertTrue("piece0" in h.ids())
        for (y in 200..460 step 20) for (x in 60..360 step 30) if (d.world.truck(Truck.DIGGER).placed.isEmpty()) drag(x.toFloat(), y.toFloat())
        assertEquals(1, d.world.truck(Truck.DIGGER).placed.size)
    }

    @Test fun `many fingers at once and wild swipes never break it`() {
        val r = java.util.Random(4)
        for (room in listOf(rooms[1], rooms[4])) {
            val h = Hand(room, rich())
            repeat(6000) {
                val f = r.nextInt(4).toLong()
                val x = r.nextFloat() * room.w
                val y = r.nextFloat() * room.h
                when (r.nextInt(8)) { 0, 1, 2 -> h.director.down(f, x, y); 3, 4 -> h.director.up(f, x, y); 5 -> h.director.move(f, x, y); 6 -> if (r.nextInt(30) == 0) h.director.back() else h.director.move(f, x, y); else -> if (r.nextInt(60) == 0) h.director.cancel() }
                h.director.update(0.05f)
                if (it % 25 == 0) h.wait(0.04f)
            }
        }
    }

    @Test fun `back always leads to the town`() {
        val h = Hand(rooms[1], rich())
        h.wait(0.5f)
        for (box in listOf("trucks", "houses", "photos")) {
            h.tap(box, 1f)
            assertTrue(h.director.back()); h.wait(1f)
            assertTrue(h.director.scene is TownScene)
        }
        assertTrue(!h.director.back())
    }

    @Test fun `a removed photo comes back with undo`() {
        val h = Hand(rooms[1], rich())
        h.wait(0.5f); h.tap("photos", 1f)
        val before = h.director.world
        h.tap(h.ids().first { it.startsWith("photo") }); h.tap("trash")
        assertEquals(before.photos.size - 1, h.director.world.photos.size)
        h.tap("undo")
        assertEquals(before, h.director.world)
    }

    @Test fun `every sound can be heard and none clips hard or clicks at the end`() {
        for (s in Sfx.entries.map { it.name to Synth.make(it) } + Truck.entries.map { it.name to Synth.horn(it) }) {
            val top = s.second.maxOf { abs(it.toInt()) }
            assertTrue("${s.first} $top", top in 1500..30000)
            assertTrue("${s.first} ends at ${s.second.last()}", abs(s.second.last().toInt()) < 900)
        }
    }

    @Test fun `the motor and the tune join up with themselves`() {
        for (loop in listOf(Synth.motor(), Synth.music())) {
            val biggest = (1 until loop.size).maxOf { abs(loop[it] - loop[it - 1]) }
            assertTrue(abs(loop.first() - loop.last()) <= biggest)
        }
    }
}
