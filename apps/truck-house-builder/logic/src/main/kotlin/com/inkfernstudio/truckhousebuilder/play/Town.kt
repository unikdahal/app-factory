package com.inkfernstudio.truckhousebuilder.play

import com.inkfernstudio.truckhousebuilder.art.*
import com.inkfernstudio.truckhousebuilder.logic.*
import com.inkfernstudio.truckhousebuilder.paper.*
import com.inkfernstudio.truckhousebuilder.sound.Sfx
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The first screen: a cardboard town that fills up with what the child has built, and three toy boxes in front of it. */
class TownScene(d: Director, private val show: Int? = null) : Scene(d) {
    private var cam = 0f
    private var push = 0f
    private var ground = 0f
    private var s = 0.6f
    private var stage = 0f
    private var road = 0f
    private var boxes = listOf<Box>()
    private var leaving: Truck? = null
    private var gone = 0f
    private val season get() = Season.entries[(world.trips / 3) % 4]
    override val scrolls get() = true

    /** The first truck waits in the middle of the first view. */
    private val first get() = start + stage * 0.24f
    private val start get() = max(0f, plot(0) - stage * 0.66f)
    /** A truck that still needs pieces. On the very first day that is the digger. */
    private val waiting get() = world.begunTruck ?: TruckBuild(Truck.DIGGER, placed = setOf("engine")).takeIf { world.builtTrucks.isEmpty() }
    private val waitingX get() = if (world.builtTrucks.isEmpty()) first else parked(world.builtTrucks.size) - TRUCK_W * truckScale / 2
    private val pitch get() = 440 * s
    private fun plot(i: Int) = 150 * s + 40 + pitch * (i + 0.86f)
    private val length get() = plot(world.town.size) + pitch * 1.05f
    private fun parked(i: Int) = start + 96f + i * TRUCK_W * truckScale * 1.16f
    private val truckScale get() = if (wide) 0.34f else 0.42f

    override fun layout() {
        stage = if (wide) w - room.side - 178 else w
        ground = if (wide) h * 0.66f else h * 0.585f
        s = if (wide) (ground - top - 6) / 424f * 0.96f else min((ground - top - 118) / 380f, 0.72f)
        road = ground + if (wide) 74 else 88
        boxes = if (wide) {
            val each = (foot - top - 16) / 3
            List(3) { Box(stage + 12, top + it * (each + 8), w - room.side - 12, top + it * (each + 8) + each) }
        } else {
            val each = (right - left - 16) / 3
            val y = road + 26
            List(3) { Box(left + it * (each + 8), y, left + it * (each + 8) + each, foot) }
        }
        val i = world.town.indexOfFirst { it.id == show }
        cam = if (i >= 0) plot(i) - stage / 2 else start
        keepIn()
    }

    private fun keepIn() {
        val most = max(max(0f, length - stage), parked(world.builtTrucks.size) + (if (waiting != null) 40f else -20f) - stage)
        cam = cam.coerceIn(0f, most)
    }

    override fun scroll(dx: Float, dy: Float) {
        cam -= dx
        push = -dx * 40
        keepIn()
    }

    override fun update(dt: Float) {
        if (abs(push) > 4) { cam += push * dt; push *= 1 - min(1f, dt * 4); keepIn() }
        if (leaving != null) gone += dt * (90 + gone * 2.6f)
    }

    override fun targets(): List<Target> = buildList {
        world.town.forEachIndexed { i, b ->
            val x = plot(i) - cam
            if (x > 40 && x < stage - 40) add(Target("house${b.id}", say(name(b.house)), Box(x - 150 * s, ground - 330 * s, x + 150 * s, ground + 14)))
        }
        val x = plot(world.town.size) - cam
        if (x > 30 && x < stage - 30) add(Target("plot", say(if (world.begunHouse == null) Word.BUILD_NEW else Word.CARRY_ON), Box(max(4f, x - 130 * s), ground - 240 * s, min(stage - 4, x + 130 * s), ground + 10)))
        waiting?.let { b -> val at = waitingX - cam; if (at > -60 && at < stage - 60) add(Target("first", say(name(b.truck)), Box(at, road - 210 * truckScale, at + TRUCK_W * truckScale + 16, road + 8))) }
        world.builtTrucks.forEachIndexed { i, t ->
            val tx = parked(i) - cam
            val half = TRUCK_W * truckScale / 2
            if (tx > 20 && tx < stage - 20) add(Target("truck${t.truck.name}", say(Word.DRIVE) + " " + say(name(t.truck)), Box(tx - half, road - 200 * truckScale, tx + half, road + 6)))
        }
        add(Target("trucks", say(Word.TRUCKS), boxes[0]))
        add(Target("houses", say(Word.HOUSES), boxes[1]))
        add(Target("photos", say(Word.PHOTOS), boxes[2]))
        add(Target("sky", say(if (d.night) Word.DAY else Word.NIGHT), sunBox))
        add(Target("grown", say(Word.GROWN_UPS), boxAt(left + 26, top + 26, 60f, 60f)))
    }

    private val sunR get() = if (wide) 24f else 27f
    private val sunX get() = stage - 52
    private val sunY get() = if (wide) top + 52 else top + 52
    private val sunBox get() = Box(sunX - 42, sunY - 44, sunX + 42, sunY + sunR * 2.5f)

    override fun tap(id: String) {
        when {
            id == "sky" -> d.setNight(!d.night)
            id == "grown" -> d.phone.grownUps()
            id == "trucks" -> d.go { TruckShelf(d) }
            id == "plot" && world.begunHouse != null -> d.go { HouseScene(d, world.begunHouse!!.id) }
            id == "houses" || id == "plot" -> d.go { HouseShelf(d) }
            id == "photos" -> d.go { AlbumScene(d) }
            id == "first" -> waiting?.let { b -> d.go { WorkshopScene(d, b.truck) } }
            id.startsWith("house") -> { val n = id.removePrefix("house").toInt(); d.phone.play(Sfx.KNOCK); d.go { HouseScene(d, n) } }
            id.startsWith("truck") && leaving == null -> {
                val t = Truck.valueOf(id.removePrefix("truck"))
                leaving = t
                d.phone.honk(t)
                d.go { DriveScene(d, t) }
            }
        }
    }

    override fun draw(p: Pen) = with(p) {
        val land = land(season)
        val dusk = d.dusk
        kept {
            clip(card(-1f, -1f, stage + 1, h + 2, 0f, 0f))
            sky(land, stage, h, dusk, d.time, d.calm)
            clouds(stage, if (wide) top + 50 else top + 140, d.time, d.calm, dusk)
            hillRow("far", land.far, cam * 0.25f, stage, ground + 6, 330f, if (wide) 110f else 150f, 1)
            hillRow("near", land.hill, cam * 0.55f, stage, ground + 12, 300f, if (wide) 56f else 74f, 2)
            at(-cam, 0f) { trees(land); garage() }
            lawn(land)
            at(-cam, 0f) { town() }
            street()
            dim(stage, h, dusk)
            stars(stage, h, dusk, d.time, d.calm)
            sunAndMoon(sunX, sunY, sunR, dusk, d.time, d.calm, d.press("sky"))
            at(-cam, 0f) { lamps(dusk) }
        }
        title()
        gear()
        toyBoxes()
    }

    private fun Pen.trees(land: Land) {
        for (i in 0..world.town.size + 1) for (k in 0..1) {
            val x = plot(i) - pitch * (0.5f - k * 0.1f) + (i * 37 % 20)
            if (x - cam < -70 || x - cam > stage + 70) continue
            at(x, ground + 4 - k * 6, 0f, 1f) {
                camera(if (wide) 0.62f else 0.78f + k * 0.12f)
                sprite(listOf("tree", land.crowns[(i + k) % 3], (i + k) % 3, land.snow), Box(-60f, -164f, 60f, 14f)) { tree(land.crowns[(i + k) % 3], land.snow, (i + k) % 3) }
            }
        }
        val mx = plot(world.town.size) + pitch * 0.72f
        if (mx - cam < stage + 90) at(mx, ground + 4) {
            camera(s * 1.5f)
            sprite("mill", Box(-44f, -150f, 44f, 10f)) { mill() }
            at(0f, -106f, if (d.calm) 12f else d.time * 22) { sprite("sails", boxAt(0f, 0f, 176f, 176f)) { sails() } }
        }
    }

    private fun Pen.lawn(land: Land) = sprite(listOf("lawn", land.ground, stage, h), Box(0f, ground - 12, stage, h)) {
        paper(card(-20f, ground - 4, stage + 40, h, 0f), land.ground, 1.2f)
        for (i in 0..12) { val x = stage * i / 12f + (i * 13 % 9); val y = ground + 12 + (i * 7) % 24; crayon(tone(land.ground, 0.8f), 2.4f, x, y, x + 3, y - 7, x + 6, y, x + 10, y - 6) }
        val y = road - 24
        board(card(-20f, y, stage + 40, 44f, 0f), rgb(0x8B8178), 9f, 1.2f)
        line(open(0f, y + 24, stage, y + 24), Tint.cream, 3.6f, 20f, 16f)
        if (!wide) {
            val s = card(-20f, road + 17, stage + 40, h, 0f)
            paper(s, DESK, 2.2f)
        }
    }

    private fun Pen.garage() {
        at(24f, ground - 236 * s) {
            camera(s)
            sprite("garage", Box(-24f, -40f, 260f, 256f)) {
                board(poly(0f, 40f, 110f, -10f, 220f, 40f, 220f, 236f, 0f, 236f, round = 3f), Tint.kraft, 5f, 1.4f)
                paper(card(26f, 92f, 168f, 144f, 4f), rgb(0x5B4637), 0.2f)
                paper(card(26f, 88f, 168f, 46f, 3f), Tint.cobalt, 1f, Print.STRIPES, 0x00000000)
                for (i in 0..3) line(open(28f, 98f + i * 11, 192f, 98f + i * 11), tone(Tint.cobalt, 0.72f), 2f)
                at(112f, 178f) { camera(0.44f); at(-170f, -90f) { truck(Truck.TIPPER, Livery(1, 0, Driver.FOX)) } }
                at(110f, 40f) { paper(disc(0f, 8f, 27f), Tint.cream, 0.9f); at(0f, 8f) { icon(Icon.APART, Tint.tomato) } }
                paper(poly(-18f, 52f, 110f, -26f, 238f, 52f, 226f, 64f, 110f, -4f, -6f, 64f, round = 4f), Tint.tomato, 1.2f)
            }
        }
    }

    private fun Pen.town() {
        world.town.forEachIndexed { i, b ->
            val x = plot(i)
            if (x - cam < -260 * s || x - cam > stage + 260 * s) return@forEachIndexed
            at(x - 240 * s, ground - 430 * s) { camera(s); plotOf(b, whole = true) }
        }
        val x = plot(world.town.size)
        val begun = world.begunHouse
        if (begun != null && x - cam < stage + 260 * s) at(x - 240 * s, ground - 430 * s) {
            camera(s)
            sprite("yardhole", Box(60f, 400f, 440f, 500f)) { paper(poly(82f, 422f, 398f, 422f, 394f, 446f, 86f, 446f, round = 6f), if (begun.stage < Stage.BUILD) Tint.soil else rgb(0xC9C2B4), 0.6f) }
            if (begun.placed.isNotEmpty()) plotOf(begun)
            at(240f, 300f, 0f, (if (d.calm) 1f else 1 + 0.045f * sin(d.time * 3.4f)) * (1 - 0.08f * d.press("plot"))) { sprite("goon", boxAt(3f, 8f, 146f, 152f)) { knob(48f, Tint.sun, Icon.APART) } }
        } else if (x - cam < stage + 200) at(x, ground) {
            camera(s)
            sprite("plot", Box(-150f, -270f, 150f, 20f)) {
                ghost(Tint.white, 0x66FFF8E8) { paper(poly(-104f, 0f, -104f, -120f, -130f, -120f, 0f, -236f, 130f, -120f, 104f, -120f, 104f, 0f, round = 6f), Tint.white) }
                for (k in intArrayOf(-1, 1)) { paper(card(k * 112f - 6, -40f, 12f, 48f, 2f), Tint.kraftDark, 0.8f) }
                string(curve(-112f, -30f, 0f, -14f, 112f, -30f), 3f)
                for (k in 0..5) paper(poly(-92f + k * 34, -25f + (if (k in 1..4) 4 else 0), -76f + k * 34, -24f + (if (k in 1..4) 4 else 0), -84f + k * 34, -6f, round = 1f), PARTY[k % 4], 0.5f)
            }
            val beat = if (d.calm) 1f else 1 + 0.045f * sin(d.time * 3.4f)
            at(0f, -84f, 0f, beat * (1 - 0.08f * d.press("plot"))) { sprite("plus", boxAt(3f, 8f, 146f, 152f)) { knob(48f, Tint.leaf, Icon.PLUS) } }
        }
    }

    private fun Pen.street() {
        val built = world.builtTrucks
        waiting?.let { b ->
            at(waitingX - cam, road - GROUND * truckScale) {
                camera(truckScale)
                sprite(listOf("begun", b.truck), Box(-10f, -10f, 350f, 220f)) { ghost(Tint.white, 0x88FFF8E8.toInt()) { truck(b.truck, b.livery) } }
                truck(b.truck, b.livery, show = b.placed)
            }
        }
        if (built.isEmpty()) {
            val t = if (d.calm) 0f else sin(d.time * 3.2f)
            point(waitingX - cam + 250 * truckScale, road - 34 + t * 6)
        }
        built.forEachIndexed { i, b ->
            val x = parked(i) - cam + if (leaving == b.truck) gone else 0f
            if (x < -100 || x > stage + 100) return@forEachIndexed
            val hum = if (d.calm) 0f else abs(sin(d.time * 9 + i)) * 1.4f
            at(x - 170 * truckScale, road - GROUND * truckScale) { truckShadow(b.truck, truckScale); camera(truckScale); truck(b.truck, b.livery, roll = if (leaving == b.truck) gone * 2.4f else 0f, bounce = -hum) }
        }
    }

    private fun Pen.lamps(dusk: Float) {
        if (dusk < 0.02f) return
        world.town.forEachIndexed { i, b ->
            val x = plot(i)
            if (x - cam < -260 * s || x - cam > stage + 260 * s) return@forEachIndexed
            at(x - 240 * s, ground - 430 * s) { camera(s); plotLights(b, dusk) }
        }
        world.builtTrucks.forEachIndexed { i, b -> at(parked(i) - 170 * truckScale + if (leaving == b.truck) gone else 0f, road - GROUND * truckScale) { camera(truckScale); beam(b.truck, dusk) } }
    }

    private fun Pen.title() {
        val big = if (wide) 21f else 29f
        val wideSign = min(wordWidth(say(Word.TITLE_HOUSES), big) + 40, (if (wide) stage * 0.42f else sunX - 50) - left - 58)
        val cx = if (wide) left + 62 + wideSign / 2 else (left + 56 + sunX - 46) / 2
        sign(cx, top + 4, wideSign, big * 2 + 34, -10f) {
            label(say(Word.TITLE_TRUCKS), 0f, 13f, big, intArrayOf(Tint.tomato, Tint.cobalt, Tint.leaf), wideSign - 30)
            label(say(Word.TITLE_HOUSES), 0f, 21f + big, big, intArrayOf(Tint.cobalt, Tint.leaf, Tint.tomato), wideSign - 30)
        }
    }

    private fun Pen.gear() = at(left + 26, top + 26, 0f, 1 - 0.1f * d.press("grown")) {
        sprite("gear", boxAt(1f, 3f, 74f, 76f)) { paper(disc(0f, 0f, 24f), Tint.kraftLight, 1f); icon(Icon.GEAR, Tint.kraftDark, 0.3f) }
    }

    private fun Pen.toyBoxes() {
        if (wide) sprite(listOf("side", w - stage, h), Box(stage - 12, 0f, w, h)) { paper(card(stage, -20f, w - stage + 40, h + 40, 0f), DESK, 2.2f) }
        val names = listOf(Word.TRUCKS, Word.HOUSES, Word.PHOTOS)
        val ids = listOf("trucks", "houses", "photos")
        boxes.forEachIndexed { i, b ->
            val push = d.press(ids[i])
            at(b.cx, b.bottom, 0f, 1 - 0.04f * push) {
                val bw = b.width
                val bh = b.height
                sprite(listOf("toybox", i, bw, bh, room.text), Box(-bw / 2 - 12, -bh - 12, bw / 2 + 14, 12f)) { toyBox(i, bw - 8, bh - 14, say(names[i])) }
            }
        }
    }

    private fun Pen.toyBox(kind: Int, bw: Float, bh: Float, label: String) {
        val front = min(bh * 0.5f, 74f)
        // The back and the inside.
        paper(poly(-bw / 2 + 6, -bh * 0.74f, bw / 2 - 6, -bh * 0.74f, bw / 2, 0f, -bw / 2, 0f, round = 3f), rgb(0x8A5F38), 1f)
        val inside = bh - front
        when (kind) {
            0 -> {
                at(-bw * 0.08f, -front + 14, -8f) { val k = min(bw / 420f, inside / 175f); camera(k); at(-190f, -205f) { truck(Truck.FIRE, Livery(0, 1, Driver.BEAR)) } }
                at(bw * 0.17f, -front + 18, 7f) { val k = min(bw / 470f, inside / 210f); camera(k); at(-160f, -200f) { truck(Truck.TIPPER, Livery(1, 0, Driver.FOX, Badge.NONE)) } }
            }
            1 -> {
                at(-bw * 0.17f, -front + 26, -6f) { val k = min(bw / 560f, inside / 330f); camera(k); at(-180f, -424f) { house(House.TALL, HouseLook(1, 2, 0), slab = false) } }
                at(bw * 0.16f, -front + 28, 5f) { val k = min(bw / 500f, inside / 270f); camera(k); at(-180f, -424f) { house(House.COTTAGE, HouseLook(10, 0, 2), slab = false) } }
            }
            else -> {
                at(-bw * 0.16f, -front - inside * 0.36f, -11f) { polaroid(bw * 0.42f) { kept { clip(card(-50f, -50f, 100f, 100f, 0f)); fill(card(-50f, -50f, 100f, 100f, 0f), Tint.sky); at(0f, 48f, 0f) { camera(0.27f); at(-180f, -424f) { house(House.CASTLE, HouseLook(11, 5, 0)) } } } } }
                at(bw * 0.17f, -front - inside * 0.28f, 9f) { polaroid(bw * 0.42f) { kept { clip(card(-50f, -50f, 100f, 100f, 0f)); fill(card(-50f, -50f, 100f, 100f, 0f), rgb(0xF6DFA8)); at(0f, 40f) { camera(0.28f); at(-170f, -210f) { truck(Truck.MIXER, Livery(2, 1, Driver.RABBIT)) } } } } }
            }
        }
        // The front, with a flap folded out on both sides.
        board(poly(-bw / 2, -front, bw / 2, -front, bw / 2 - 3, 0f, -bw / 2 + 3, 0f, round = 4f), Tint.kraftLight, 6f, 1.6f)
        val size = min(front * 0.27f * min(room.text, 1.3f), front * 0.27f * (bw - 22) / wordWidth(label, front * 0.27f))
        val plate = wordWidth(label, size) + 16
        paper(card(-plate / 2, -front / 2 - size / 2 - 5, plate, size + 16, 3f), Tint.cream, 0.5f)
        word(label, 0f, -front / 2 - size / 2 + 3, size, intArrayOf(PARTY[if (kind == 0) 0 else kind + 1]), 0.4f, 0.8f)
        tape(-bw / 2 + 12, -front + 3, 34f, 13f, -14f)
        tape(bw / 2 - 12, -front + 3, 34f, 13f, 12f)
    }
}

/** An instant picture. The picture itself is drawn in a square from -50 to 50. */
fun Pen.polaroid(wide: Float, picture: Pen.() -> Unit) = kept {
    camera(wide / 116f)
    paper(card(-58f, -58f, 116f, 138f, 3f), Tint.white, 1.4f)
    picture()
    line(card(-50f, -50f, 100f, 100f, 1f), 0x33201000, 1.4f)
}

/** A plot 480 wide with its house and garden, floor at y = 424. */
fun Pen.plotOf(b: HouseBuild, whole: Boolean = false) {
    fun things(front: Boolean) = b.garden.filter { (it.y > 452) == front }.sortedBy { it.y }.forEach { g -> at(g.x, g.y) { sprite(g.decor, decorBox(g.decor)) { decor(g.decor) } } }
    things(false)
    at(60f, 0f) { if (whole) houseWhole(b.house, b.look) else house(b.house, b.look, b.placed) }
    things(true)
}

/** Windows and garden lamps, after dark. */
fun Pen.plotLights(b: HouseBuild, power: Float) {
    at(60f, 0f) { houseLights(b.house, b.lit, b.resident, power) }
    b.garden.filter { it.decor == Decor.LAMP }.forEach { g -> at(g.x, g.y) { fill(poly(-11f, -136f, 11f, -136f, 8f, -110f, -8f, -110f, round = 2f), alpha(rgb(0xFFE79A), power)); glow(0f, -122f, 96f, alpha(rgb(0xFFB045), 0.5f * power)) } }
}

/** Headlights. Drawn after the night film. */
fun Pen.beam(t: Truck, power: Float) {
    val y = when (t) { Truck.DIGGER -> 30f; Truck.ROLLER -> 100f; else -> 146f }
    val x = when (t) { Truck.DIGGER -> 156f; Truck.ROLLER -> 232f; Truck.VAN -> 307f; Truck.CRANE -> 306f; Truck.TOW -> 296f; Truck.FIRE -> 304f; else -> 302f }
    // The light thins out: each layer reaches a little further than the one before.
    for (i in 0..6) {
        val far = 80f + i * 26
        fill(poly(x, y - 3, x + far, y - 3 + far * 0.08f, x + far, y + 4 + far * 0.36f, x, y + 4, round = 7f), alpha(rgb(0xFFE08A), 0.055f * power))
    }
    glow(x + 4, y, 34f, alpha(rgb(0xFFD070), 0.8f * power))
}
