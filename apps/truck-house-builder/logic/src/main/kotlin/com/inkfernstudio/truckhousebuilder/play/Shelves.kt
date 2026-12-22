package com.inkfernstudio.truckhousebuilder.play

import com.inkfernstudio.truckhousebuilder.art.*
import com.inkfernstudio.truckhousebuilder.logic.*
import com.inkfernstudio.truckhousebuilder.paper.*
import com.inkfernstudio.truckhousebuilder.sound.Sfx
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Rows of things on cardboard, with a sign above. Scrolls when a small phone needs it. */
abstract class Shelf(d: Director, private val title: Word, private val count: Int, private val columns: (Boolean) -> Int, private val lean: Float) : Scene(d) {
    private var y0 = 0f
    protected var cellW = 0f
    protected var cellH = 0f
    protected var offset = 0f
    private var push = 0f
    private var most = 0f
    private var since = 0f
    override val scrolls get() = most > 0
    override val night get() = false

    override fun layout() {
        val cols = columns(wide)
        val rows = (count + cols - 1) / cols
        y0 = top + 78
        cellW = (right - left) / cols
        cellH = max(cellW * lean, 96f).coerceAtMost(max(96f, (foot - y0) / rows))
        if (cellW * lean > (foot - y0) / rows * 1.18f || wide) cellH = max(cellW * lean * if (wide) 0.86f else 0.9f, 96f)
        most = max(0f, y0 + rows * cellH - foot)
        offset = offset.coerceIn(0f, most)
    }

    protected fun cell(i: Int): Box {
        val cols = columns(wide)
        val x = left + (i % cols) * cellW
        val y = y0 + (i / cols) * cellH - offset
        return Box(x, y, x + cellW, y + cellH)
    }

    override fun scroll(dx: Float, dy: Float) {
        offset = (offset - dy).coerceIn(0f, most)
        push = -dy * 40
    }

    override fun update(dt: Float) {
        since += dt
        if (abs(push) > 4) { offset = (offset + push * dt).coerceIn(0f, most); push *= 1 - min(1f, dt * 4) }
    }

    protected abstract fun label(i: Int): String
    protected abstract fun Pen.thing(i: Int, b: Box)
    protected abstract fun open(i: Int)
    protected open fun Pen.wall() = desk(w, h, DESK)

    override fun draw(p: Pen) = with(p) {
        wall()
        for (i in 0 until count) {
            val b = cell(i)
            if (b.bottom < y0 - 40 || b.top > h) continue
            val t = overshoot((since - 0.2f - i * 0.045f) / 0.4f).coerceAtLeast(0f)
            at(b.cx, b.cy + (1 - t) * 60, 0f, 1 - 0.05f * d.press("cell$i")) { thing(i, b.moved(-b.cx, -b.cy)) }
        }
        sprite(listOf("head", w, y0), Box(0f, 0f, w, y0 + 16)) { board(card(-20f, -20f, w + 40, y0 + 6, 0f), Tint.kraft, 6f, 1.6f) }
        sign((w + if (wide) 0f else 40f) / 2, top + 6, min(wordWidth(say(title), 28f) + 54, right - left - 76), 54f, -10f) { label(say(title), 0f, 14f, 27f, PARTY, right - left - 120) }
        knob("home", left + 30, top + 32, 27f, Tint.cobalt, Icon.HOME)
    }

    override fun targets() = buildList {
        for (i in 0 until count) { val b = cell(i); if (b.top > y0 - 30 && b.bottom < h + 30) add(Target("cell$i", label(i), b.grow(-3f))) }
        add(round("home", Word.HOME, left + 30, top + 32, 28f))
    }

    override fun tap(id: String) {
        if (id == "home") d.go { TownScene(d) } else open(id.removePrefix("cell").toInt())
    }

    override fun back(): Boolean { d.go { TownScene(d) }; return true }
}

class TruckShelf(d: Director) : Shelf(d, Word.TRUCKS, Truck.entries.size, { if (it) 4 else 2 }, 0.8f) {
    override fun label(i: Int) = say(name(Truck.entries[i]))

    override fun open(i: Int) {
        val t = Truck.entries[i]
        d.phone.play(Sfx.RUSTLE)
        if (world.truck(t).built) d.go { PaintScene(d, t) } else d.go { WorkshopScene(d, t) }
    }

    override fun Pen.thing(i: Int, b: Box) {
        val t = Truck.entries[i]
        val build = world.truck(t)
        val k = min((b.width - 34) / 340f, (b.height - 52) / 205f)
        val tag = 13f * min(room.text, 1.3f)
        sprite(listOf("cubby", b.width, b.height, build.built), b.grow(4f)) {
            val c = card(b.left + 5, b.top + 5, b.width - 10, b.height - 16, 7f)
            if (build.built) { board(c, Tint.kraftPale, 5f, 1.1f) } else {
                board(c, rgb(0x2F6794), 5f, 1.1f)
                kept { clip(c); for (g in 1..20) { line(open(b.left + g * 14f, b.top, b.left + g * 14f, b.bottom), 0x1CFFFFFF, 1f); line(open(b.left, b.top + g * 14f, b.right, b.top + g * 14f), 0x1CFFFFFF, 1f) } }
            }
        }
        val base = b.bottom - 26 - tag
        at(-170 * k, base - GROUND * k) {
            camera(k)
            if (build.built) {
                at(170f, GROUND) { shadow(0f, 0f, 150f) }
                truck(t, build.livery)
            } else {
                sprite(listOf("plan", t), Box(-12f, -12f, 352f, 222f)) { ghost(Tint.white, rgb(0x4A7FA9)) { truck(t, Livery()) } }
                if (build.placed.isNotEmpty()) truck(t, build.livery, show = build.placed)
            }
        }
        label(label(i), 0f, base + 5, tag, if (build.built) INK else intArrayOf(Tint.white), b.width - 36, 0.35f)
    }
}

class HouseShelf(d: Director) : Shelf(d, Word.HOUSES, House.entries.size, { if (it) 3 else 2 }, 1.05f) {
    override fun label(i: Int) = say(name(House.entries[i]))

    override fun open(i: Int) {
        d.phone.play(Sfx.RUSTLE)
        var id = 0
        d.change { w -> w.start(House.entries[i]).let { (new, n) -> id = n; new } }
        d.go { HouseScene(d, id) }
    }

    override fun Pen.thing(i: Int, b: Box) {
        val house = House.entries[i]
        val started = world.houses.firstOrNull { it.house == house && !it.finished }
        val look = started?.look ?: World().start(house).first.houses.first().look
        val tag = 13f * min(room.text, 1.3f)
        val lean = wobble(i.toFloat(), 4f) * 1.6f
        turn(lean)
        sprite(listOf("pin", i, b.width, b.height), b.grow(6f)) {
            val c = card(b.left + 8, b.top + 6, b.width - 16, b.height - 16, 3f)
            paper(c, Tint.white, 1.8f)
            val inn = card(b.left + 17, b.top + 15, b.width - 34, b.height - 44 - tag, 2f, 0.4f)
            val land = land(Season.entries[i % 4])
            kept {
                clip(inn)
                wash(inn, land.skyTop, land.skyLow)
                paper(disc(b.left + 40, b.bottom - tag - 14, b.width * 0.5f, 44f), land.hill, 0.8f)
                paper(card(b.left, b.bottom - tag - 42, b.width, 60f, 0f), land.ground, 0.8f)
                val k = min((b.width - 46) / 340f, (b.height - 62 - tag) / 400f)
                at(0f, b.bottom - tag - 40) { camera(k); at(-180f, -430f) { if (started != null) { ghost(Tint.white, 0x99FFF8E8.toInt()) { house(house, look) }; house(house, look, started.placed) } else house(house, look) } }
            }
        }
        label(label(i), 0f, b.bottom - 21 - tag, tag, INK, b.width - 40, 0.3f)
        at(0f, b.top + 12) { sprite("pinhead", boxAt(0f, 0f, 26f, 26f)) { paper(disc(0f, 0f, 8f), Tint.tomato, 1.2f); fill(disc(-2.6f, -3f, 2.6f), 0x99FFFFFF.toInt()) } }
        if (started != null) at(b.right - 34, b.top + 32) { sprite("busy", boxAt(0f, 0f, 60f, 60f)) { paper(disc(0f, 0f, 20f), Tint.sun, 0.9f); at(0f, 0f, 0f, 0.62f) { icon(Icon.APART, Tint.coal) } } }
    }
}
