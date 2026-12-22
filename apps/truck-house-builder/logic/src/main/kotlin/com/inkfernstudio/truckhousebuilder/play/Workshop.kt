package com.inkfernstudio.truckhousebuilder.play

import com.inkfernstudio.truckhousebuilder.art.*
import com.inkfernstudio.truckhousebuilder.logic.*
import com.inkfernstudio.truckhousebuilder.paper.*
import com.inkfernstudio.truckhousebuilder.sound.Sfx
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

/** Putting a truck together on blue drawing paper. */
class WorkshopScene(d: Director, private val t: Truck) : Scene(d) {
    private val all = slots(t).map { it.id }.toSet()
    private val livery = world.truck(t).livery
    private var sheet = Box(0f, 0f, 1f, 1f)
    private var box = Box(0f, 0f, 1f, 1f)
    private var k = 1f
    private var ox = 0f
    private var oy = 0f
    private var done = -1f
    private var cheer = 0f
    override val night get() = false
    private val order = pieces(t).filterNot { it.given }.sortedBy { if (it.fits == "wheel") 2 else if (it.w * it.h > 7000) 0 else 1 }.map { it.id }
    private val bench = Bench(d, pieces(t), slots(t), world.truck(t).placed.takeIf { !world.truck(t).built }.orEmpty(), order) { id ->
        cheer = 0.5f
        d.change { it.with(it.truck(t).place(id, all)) }
    }

    override fun layout() {
        if (wide) {
            box = Box(w - room.side - 14 - min(300f, w * 0.38f), top + 4, w - room.side - 14, foot - 8)
            sheet = Box(left + 4, top + 70, box.left - 18, foot - 8)
        } else {
            box = Box(left, foot - min(264f, h * 0.35f), right, foot - 6)
            sheet = Box(left + 4, top + 76, right - 4, box.top - 16)
        }
        k = min((sheet.width - 26) / TRUCK_W, (sheet.height - (if (wide) 24 else 130)) / 218f)
        ox = sheet.cx - 170 * k
        oy = if (wide) sheet.cy - 112 * k else sheet.top + (sheet.height - 96) / 2 - 110 * k
        val cw = (box.width - 30) / 2
        val ch = (box.height - 30) / 2
        bench.place(ox, oy, k, List(4) { Box(box.left + 15 + (it % 2) * cw, box.top + 15 + (it / 2) * ch, box.left + 15 + (it % 2 + 1) * cw, box.top + 15 + (it / 2 + 1) * ch) })
    }

    override fun update(dt: Float) {
        bench.update(dt)
        cheer = maxOf(0f, cheer - dt)
        if (bench.assembly.done && done < 0) {
            done = 0f
            d.phone.play(Sfx.TADA)
            d.phone.honk(t)
            d.celebrate(sheet.cx, sheet.cy)
            d.change { it.snap(Photo(0, truck = t, livery = livery)) }
        }
        if (done >= 0) {
            val was = done
            done += dt
            if (was < 1.9f && done >= 1.9f) d.go { PaintScene(d, t) }
        }
    }

    override fun draw(p: Pen) = with(p) {
        desk(w, h)
        blueprint(sheet)
        val hop = if (done in 0f..1.2f) -abs(sin(done * 8)) * 16 * (1.2f - done) else 0f
        at(ox, oy + hop) { camera(k); truck(t, livery, roll = if (done > 0) done * 300 else 0f, show = bench.assembly.placed, pop = bench::pop) }
        if (done < 0) bench.ghosts(this, livery, t, Tint.white, rgb(0x4A7FA9))
        // The driver can't wait to get in.
        if (!wide) at(sheet.left + 54, sheet.bottom - 8 - if (cheer > 0) abs(sin(cheer * 12)) * 16 else 0f) {
            camera(0.86f)
            sprite(listOf("fan", livery.driver, cheer > 0), Box(-44f, -136f, 60f, 10f)) { folk(livery.driver, sheet(livery.paper), wave = cheer > 0 || done > 0) }
        }
        if (!wide) progress(sheet.right - 26, sheet.bottom - 26)
        tray(box)
        bench.draw(this, livery, t)
        sign((w + 40) / 2 - if (wide) (w - sheet.right) / 2 else 0f, top + 6, min(wordWidth(say(name(t)), 26f) + 54, sheet.width - 84), 52f, -10f) { label(say(name(t)), 0f, 14f, 25f, PARTY, sheet.width - 130) }
        knob("home", left + 30, top + 32, 27f, Tint.cobalt, Icon.BACK)
    }

    /** One brass pin for every piece that is in place. */
    private fun Pen.progress(x: Float, y: Float) = bench.assembly.slots.indices.forEach { i ->
        val on = i < bench.assembly.placed.size
        at(x - i * 24f, y) { sprite("pin$on", boxAt(0f, 0f, 26f, 26f)) { if (on) brass(0f, 0f, 9f) else line(disc(0f, 0f, 7f), 0x99FFFFFF.toInt(), 2f, 4f, 4f) } }
    }

    override fun targets() = if (done >= 0) emptyList() else bench.targets(say(Word.PIECE)) + round("home", Word.BACK, left + 30, top + 32, 28f)

    override fun tap(id: String) = if (id == "home") d.go { TruckShelf(d) } else bench.tap(id)
    override fun grab(id: String, x: Float, y: Float) = bench.grab(id, x, y)
    override fun drag(id: String, x: Float, y: Float) = bench.drag(x, y)
    override fun drop(id: String, x: Float, y: Float) = bench.drop()
    override fun back(): Boolean { d.go { TruckShelf(d) }; return true }
}

/** Choosing the paper, the driver and a sticker. */
class PaintScene(d: Director, private val t: Truck) : Scene(d) {
    private var tab = 0
    private var floor = 0f
    private var k = 1f
    private var drawer = Box(0f, 0f, 1f, 1f)
    private var hop = 0f
    private var since = 0f
    private var cx = 0f
    override val night get() = false
    private val badges = Badge.entries.drop(1)

    override fun layout() {
        drawer = if (wide) Box(w * 0.5f, top + 72, w - room.side - 12, foot - 6) else Box(left, foot - 280, right, foot - 6)
        val area = if (wide) Box(left, top + 60, drawer.left - 12, foot - 84) else Box(left, top + 66, right, drawer.top - 92)
        k = min((area.width - 16) / TRUCK_W, (area.height - 30) / 214f)
        floor = if (wide) area.bottom - 10 else area.cy + 118 * k
        cx = area.cx
    }

    private val livery get() = world.truck(t).livery
    private val tabY get() = if (wide) top + 36 else drawer.top - 36
    private fun tabX(i: Int) = if (wide) drawer.left + 36 + i * 70f else left + 38 + i * 74f
    private val goX get() = if (wide) left + 60 + (drawer.left - left) * 0.5f else right - 48
    private val goY get() = if (wide) foot - 48 else drawer.top - 46

    private fun cells(): List<Box> {
        val (cols, rows) = when (tab) { 0 -> 4 to 3; 1 -> 3 to 2; else -> 4 to 2 }
        val inn = drawer.grow(-15f)
        val cw = inn.width / cols
        val ch = inn.height / rows
        return List(cols * rows) { Box(inn.left + it % cols * cw, inn.top + it / cols * ch, inn.left + (it % cols + 1) * cw, inn.top + (it / cols + 1) * ch) }
    }

    override fun update(dt: Float) { hop = maxOf(0f, hop - dt); since += dt }

    override fun draw(p: Pen) = with(p) {
        desk(w, h)
        // A round table that the truck stands on.
        at(cx, floor) {
            sprite(listOf("table", k), Box(-210 * k, -34f, 210 * k, 60f)) { board(disc(0f, 4f, 178 * k, 20f), Tint.kraftPale, 13f, 1.8f); line(disc(0f, 3f, 166 * k, 15f), tone(Tint.kraftPale, 0.8f), 2f, 8f, 6f) }
        }
        at(cx - 170 * k, floor - GROUND * k + 2) { truckShadow(t, k) }
        val up = if (hop > 0) -abs(sin(hop * 9)) * 26 * hop else 0f
        at(cx - 170 * k, floor - GROUND * k + up) { camera(k); truck(t, livery); mud(world.truck(t).mud) }
        for (i in 0..2) knobTab(i)
        tray(drawer)
        val on = when (tab) { 0 -> livery.paper % SHEETS.size; 1 -> livery.driver.ordinal; else -> badges.indexOf(livery.badge) }
        cells().forEachIndexed { i, c ->
            val push = d.press("pick$i")
            val lift = if (i == on) 1.1f else 1f
            at(c.cx, c.cy, if (i == on) -4f else 0f, lift * (1 - 0.08f * push)) {
                val size = min(c.width, c.height)
                if (i == on) sprite(listOf("chosen", size), boxAt(0f, 0f, size + 12, size + 12)) { paper(disc(0f, 0f, size * 0.5f), Tint.cream, 0.8f); line(disc(0f, 0f, size * 0.44f), Tint.tomato, 3f, 7f, 6f) }
                when (tab) {
                    0 -> sprite(listOf("roll", i, size), boxAt(0f, 0f, size, size)) { camera(size / 82f); paperRoll(sheet(i)) }
                    1 -> { val z = min(size / 92f, 1.2f); at(0f, 8 * z) { camera(z); sprite(listOf("face", i), Box(-46f, -72f, 46f, 42f)) { head(Driver.entries[i]) } } }
                    else -> sprite(listOf("stick", i, size), boxAt(0f, 0f, size, size)) { badge(badges[i], size * 0.3f, badgeColor(badges[i]), 1f) }
                }
            }
        }
        sign((w + 40) / 2 - if (wide) (w - drawer.left) / 2 else 0f, top + 6, min(wordWidth(say(name(t)), 26f) + 54, w * 0.5f), 52f, -10f) { label(say(name(t)), 0f, 14f, 25f, PARTY, w * 0.5f - 40) }
        knob("home", left + 30, top + 32, 27f, Tint.cobalt, Icon.HOME)
        knob("apart", apartX, apartY, 25f, Tint.kraftDark, Icon.APART)
        if (world.truck(t).mud.isNotEmpty()) knob("wash", left + 32, top + 98, 29f, Tint.cobalt, Icon.DROP)
        val beat = if (d.calm) 1f else 1 + 0.04f * sin(since * 4)
        at(goX, goY, 0f, beat) { kept { move(-goX, -goY); knob("go", goX, goY, 42f, Tint.leaf, Icon.GO) } }
    }

    private val apartX get() = if (wide) left + 30 else right - 30
    private val apartY get() = if (wide) foot - 34 else top + 32

    private fun Pen.knobTab(i: Int) {
        val on = tab == i
        val push = d.press("tab$i")
        at(tabX(i), tabY + if (on) 0f else 5f, 0f, (if (on) 1.06f else 0.94f) * (1 - push * 0.08f)) {
            sprite(listOf("tab", i, on), Box(-36f, -34f, 36f, 50f)) {
                board(poly(-31f, -26f, 31f, -26f, 34f, 34f, -34f, 34f, round = 9f), if (on) Tint.cream else Tint.kraftLight, 4f, 1f)
                when (i) { 0 -> icon(Icon.PAPER); 1 -> at(0f, 4f, 0f, 0.62f) { head(Driver.BEAR) }; else -> badge(Badge.STAR, 19f, Tint.sun) }
            }
        }
    }

    override fun targets() = buildList {
        val names = when (tab) { 0 -> List(12) { say(Word.PAPER_NUMBER) + " ${it + 1}" }; 1 -> Driver.entries.map { say(name(it)) }; else -> badges.map { say(name(it)) } }
        val on = when (tab) { 0 -> livery.paper % SHEETS.size; 1 -> livery.driver.ordinal; else -> badges.indexOf(livery.badge) }
        cells().forEachIndexed { i, c -> add(Target("pick$i", names[i], c.grow(-1f), on = i == on)) }
        listOf(Word.PAPER, Word.DRIVERS, Word.STICKERS).forEachIndexed { i, x -> add(Target("tab$i", say(x), boxAt(tabX(i), tabY, 66f, 66f), on = tab == i)) }
        add(round("home", Word.HOME, left + 30, top + 32, 28f))
        add(round("apart", Word.TAKE_APART, apartX, apartY, 28f))
        if (world.truck(t).mud.isNotEmpty()) add(round("wash", Word.WASH, left + 32, top + 98, 29f))
        add(round("go", Word.DRIVE, goX, goY, 42f))
        add(Target("truck", say(name(t)), Box(cx - 130 * k, floor - 200 * k, cx + 130 * k, floor)))
    }

    override fun tap(id: String) {
        when {
            id == "home" -> d.go { TownScene(d) }
            id == "go" -> { d.phone.honk(t); d.go { DriveScene(d, t) } }
            id == "wash" -> d.go { WashScene(d, t) }
            id == "truck" -> { hop = 0.5f; d.phone.honk(t) }
            id == "apart" -> { d.phone.play(Sfx.TAPE); d.change { it.with(it.truck(t).apart()) }; d.go { WorkshopScene(d, t) } }
            id.startsWith("tab") -> { tab = id.last().digitToInt(); d.phone.play(Sfx.RUSTLE) }
            id.startsWith("pick") -> {
                val i = id.removePrefix("pick").toInt()
                val now = when (tab) {
                    0 -> livery.copy(paper = i)
                    1 -> livery.copy(driver = Driver.entries[i])
                    else -> livery.copy(badge = if (livery.badge == badges[i]) Badge.NONE else badges[i])
                }
                d.change { it.with(it.truck(t).copy(livery = now)) }
                d.phone.play(if (tab == 1) Sfx.HELLO else Sfx.TAPE, 0.9f + i * 0.03f)
                hop = 0.45f
            }
        }
    }

    override fun back(): Boolean { d.go { TruckShelf(d) }; return true }
}

/** A roll of paper from the drawer, about 76 wide. */
fun Pen.paperRoll(s: Sheet) {
    paper(card(-24f, -22f, 48f, 54f, 3f), s, 1f, 0.62f)
    paper(card(-32f, -33f, 64f, 17f, 7f), tone(s.color, 0.9f), 1f, s.print, s.ink, 0.5f)
    paper(disc(-32f, -24.5f, 5f, 8.5f), Tint.kraftPale, 0.5f)
    fill(disc(-32f, -24.5f, 2.2f, 4.4f), Tint.kraftDark)
}

fun Pen.mud(all: List<Splat>) {
    for (m in all) at(m.x, m.y) {
        val v = (m.x.toInt() + m.y.toInt()) % 3
        val r = m.r
        sprite(listOf("mud", v, r.toInt()), boxAt(0f, 0f, r * 3.4f, r * 3.4f), 0.25f + 0.75f * m.left) {
            val s = FloatArray(32)
            for (i in 0 until 16) { val (x, y) = ray(i * 0.3927f, r * (1 + 0.2f * wobble(i.toFloat(), v + 2f) + if (i % 3 == v) 0.3f else 0f)); s[i * 2] = x; s[i * 2 + 1] = y }
            paper(smooth(*s), Tint.soil, 0.5f)
            for (i in 0..2) { val (x, y) = ray(i * 2.1f + v, r * 1.4f); paper(disc(x, y, r * 0.17f), Tint.soil, 0.3f) }
        }
    }
}
