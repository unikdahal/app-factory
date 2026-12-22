package com.inkfernstudio.truckhousebuilder.play

import com.inkfernstudio.truckhousebuilder.art.*
import com.inkfernstudio.truckhousebuilder.logic.*
import com.inkfernstudio.truckhousebuilder.paper.*
import com.inkfernstudio.truckhousebuilder.sound.Sfx
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** One plot of land, from the first scoop to lights in the windows. */
class HouseScene(d: Director, private val id: Int) : Scene(d) {
    private var b = world.house(id) ?: HouseBuild(id, House.COTTAGE)
    private val visiting = b.finished
    private val all = homeSlots(b.house).map { it.id }.toSet()
    private var s = 0.8f
    private var ox = 0f
    private var ground = 0f
    private var box = Box(0f, 0f, 1f, 1f)
    private var dark = false
    private var tab = 0
    private var pouring = false
    private var pressedAt = 0f
    private var digAt = 201f
    private var digWork = -1f
    private var since = 0f
    private var idle = 0f
    private var held: Pair<Int, Pair<Float, Float>>? = null
    private var newborn: Decor? = null
    private var undo: HouseBuild? = null
    private var wiggle = -1 to 0f
    private var bye = -1f
    private var hello = 0f
    private val lumps = ArrayList<FloatArray>()
    private val season = Season.entries[(id + 1) % 4]
    override val night get() = b.stage == Stage.LIGHTS && dark

    private val order = parts(b.house).map { it.id }
    private val bench = Bench(d, parts(b.house), homeSlots(b.house), b.placed, order) { part ->
        save(b.place(part, all))
        if (b.stage == Stage.PAPER) { d.phone.play(Sfx.TADA); d.celebrate(w / 2, ground - 200); since = 0f }
    }

    private fun save(n: HouseBuild) { b = n; d.change { it.with(n) } }

    override fun layout() {
        if (wide) {
            box = Box(w - room.side - 12 - (w * 0.42f).coerceIn(326f, 350f), top + 74, w - room.side - 12, foot - 6)
            val area = box.left - 8 - room.side
            s = min(area / 480f, (h - top - 20) / 520f)
            ground = foot - 92 * s
            ox = room.side + (area - 480 * s) / 2
        } else {
            box = Box(left, foot - max(206f, h * 0.27f).coerceAtMost(280f), right, foot - 6)
            s = min((w - 6) / 480f, (box.top - top - 78) / 490f)
            ground = box.top - 100 * s - 8
            ox = (w - 480 * s) / 2
        }
        val cw = (box.width - 30) / 2
        val ch = (box.height - 30) / 2
        bench.place(ox + 60 * s, ground - HOUSE_FLOOR * s, s, List(4) { Box(box.left + 15 + (it % 2) * cw, box.top + 15 + (it / 2) * ch, box.left + 15 + (it % 2 + 1) * cw, box.top + 15 + (it / 2 + 1) * ch) })
    }

    private fun lumpX(i: Int) = 122f + i * 79f

    override fun update(dt: Float) {
        since += dt
        idle += dt
        hello = max(0f, hello - dt)
        if (wiggle.second > 0) wiggle = wiggle.first to wiggle.second - dt
        bench.update(dt)
        if (b.stage == Stage.DIG) {
            if (digWork >= 0) { digWork += dt; if (digWork > 0.7f) digWork = -1f }
        }
        lumps.forEach { it[0] += it[2] * dt; it[1] += it[3] * dt; it[3] += 900 * dt; it[4] += dt * 260 }
        lumps.removeAll { it[1] > h }
        if (pouring && b.stage == Stage.POUR) {
            val was = b.poured
            b = b.pour(dt / 2.4f)
            if ((was * 3).toInt() != (b.poured * 3).toInt()) d.phone.play(Sfx.POUR)
            if (b.stage != Stage.POUR) { pouring = false; since = 0f; idle = 0f; save(b); d.phone.play(Sfx.TADA); d.celebrate(w / 2, ground - 60, 24) }
        }
        if (bye >= 0) {
            val was = bye
            bye += dt
            if (was < 1.7f && bye >= 1.7f) { d.go { TownScene(d, id) }; d.phone.finished() }
        }
    }

    private fun px(x: Float) = ox + x * s
    private fun py(y: Float) = ground + (y - HOUSE_FLOOR) * s

    override fun draw(p: Pen) = with(p) {
        val land = land(season)
        val dusk = d.dusk
        val aw = if (wide) box.left - 8 else w
        kept {
            clip(card(-1f, -1f, aw + 2, h + 2, 0f, 0f))
            sky(land, aw, h, dusk, d.time, d.calm)
            clouds(aw, top + 92, d.time, d.calm, dusk)
            hillRow("hfar", land.far, id * 90f, aw, ground - 2, 320f, 170 * s, id)
            hillRow("hnear", land.hill, id * 50f, aw, ground + 2, 300f, 92 * s, id + 3)
            sprite(listOf("yard", land.ground, aw, ground), Box(0f, ground - 40, aw, h)) {
                paper(card(-20f, ground - 9 * s, aw + 40, h, 0f), land.ground, 1.8f)
                for (i in 0..12) { val x = aw * i / 12f + (i * 13 % 9); val y = ground + 30 + (i * 23) % 60; crayon(tone(land.ground, 0.8f), 2.6f, x, y, x + 4, y - 9, x + 8, y, x + 12, y - 7) }
            }
            when (b.stage) {
                Stage.DIG, Stage.POUR -> hole()
                Stage.BUILD -> building()
                else -> finished()
            }
            dim(aw, h, dusk)
            stars(aw, h, dusk, d.time, d.calm)
            if (b.stage == Stage.LIGHTS) sunAndMoon(sunX, top + 48, 25f, dusk, d.time, d.calm, d.press("sky"))
            if (dusk > 0.02f) at(px(0f), py(0f)) { camera(s); plotLights(b, dusk) }
            if (b.stage == Stage.LIGHTS && dusk > 0.6f) invite()
        }
        tools()
        head()
        if (bye >= 0) snapshot()
    }

    /** Dark windows glimmer a little, so it is clear that they can be touched. */
    private fun Pen.invite() {
        if (d.calm) return
        for ((i, l) in lights(b.house).withIndex()) if (l.first !in b.lit) {
            val a = max(0f, sin(d.time * 2.4f - i * 0.8f))
            glow(px(60 + l.second.cx), py(l.second.cy), l.second.width * s, alpha(rgb(0xFFD070), 0.34f * a))
        }
    }

    private fun Pen.hole() {
        at(px(0f), py(0f)) {
            camera(s)
            sprite("hole", Box(60f, 400f, 440f, 500f)) {
                val h = poly(82f, 420f, 398f, 420f, 392f, 470f, 88f, 470f, round = 7f)
                fill(h, rgb(0x55371F))
                kept { clip(h); at(0f, 7f) { line(h, 0x80200A00.toInt(), 14f) }; grain(h, 1f); for (i in 0..9) paper(disc(100f + i * 32, 460f - i % 3 * 9, 5f), Tint.kraftDark, 0.3f) }
                line(h, tone(Tint.soil, 0.8f), 2f)
            }
            if (b.poured > 0.01f) {
                val y = 470 - 50 * b.poured
                fill(poly(88f, y, 392f, y, 392f, 468f, 88f, 468f, round = 4f), rgb(0xC9C2B4))
                line(open(92f, y + 1.5f, 388f, y + 1.5f), rgb(0xE4DFD4), 4f)
            }
            for (i in 0 until HouseBuild.LUMPS) if (i !in b.dug) at(lumpX(i), 444f, 0f, 1.32f + 0.08f * d.press("lump$i")) {
                sprite("lump${i % 2}", Box(-44f, -58f, 44f, 36f)) {
                    paper(smooth(-36f, 26f, -38f, -14f, -20f, -40f, 4f, -46f, 26f, -34f, 38f, -8f, 34f, 27f), Tint.soil, 1.2f)
                    for (k in 0..3) paper(disc(-20f + k * 13, -20f + (k * 17 + i * 5) % 37, 3f + k % 2 * 2f), if (k % 2 == 0) Tint.kraft else Tint.kraftDark, 0.3f)
                }
            }
        }
        for (l in lumps) at(l[0], l[1], l[4]) { camera(s); sprite("clod", boxAt(0f, 0f, 64f, 60f)) { paper(smooth(-20f, 12f, -20f, -12f, 0f, -20f, 20f, -10f, 18f, 14f), Tint.soil, 1f) } }
        if (b.stage == Stage.DIG) {
            val k = 0.86f * s
            val act = if (digWork >= 0) sin(digWork / 0.7f * 3.14f) else 0f
            val x = px(digAt) - 262 * k
            shadow(x + 122 * k, ground - 2, 100 * k)
            at(x, ground - 2 - GROUND * k) { camera(k); truck(Truck.DIGGER, world.truck(Truck.DIGGER).livery, act = act, bounce = if (d.calm) 0f else sin(d.time * 30) * 0.8f) }
        } else {
            val k = 0.78f * s
            val x = px(268f)
            shadow(x + 170 * k, ground - 2, 150 * k)
            if (pouring) line(curve(x - 4 * k, ground - 66 * k, x - 22 * k, ground - 58 * k, x - 24 * k, py(468 - 50 * b.poured)), rgb(0xC9C2B4), 17 * k)
            at(x, ground - 2 - GROUND * k) { camera(k); truck(Truck.MIXER, world.truck(Truck.MIXER).livery, act = if (pouring) (d.time * 0.3f) % 1f else 0f, bounce = if (d.calm) 0f else sin(d.time * 30) * 0.8f) }
        }
    }

    private fun Pen.building() {
        at(px(60f), py(0f)) { camera(s); house(b.house, b.look, b.placed, pop = bench::pop) }
        bench.ghosts(this, b.look, b.house, Tint.white, rgb(0xFFF8E8), 0.66f)
    }

    private fun Pen.finished() {
        val here = held
        at(px(0f), py(0f)) {
            camera(s)
            val hop = if (b.stage == Stage.PAPER && since < 0.6f) sin(since * 18) * 5 * (0.6f - since) else 0f
            fun things(front: Boolean) = b.garden.withIndex().filter { (it.value.y > 452) == front && it.index != here?.first }.sortedBy { it.value.y }.forEach { (i, g) ->
                val lean = if (wiggle.first == i && wiggle.second > 0) sin(wiggle.second * 26) * 9 * wiggle.second else 0f
                at(g.x, g.y, lean) { sprite(g.decor, decorBox(g.decor)) { decor(g.decor) } }
            }
            things(false)
            at(60f, hop) { house(b.house, b.look) }
            if (hello > 0) at(60f + (parts(b.house).first { it.id == "door" }.x), HOUSE_FLOOR + 20 - abs(sin(hello * 9)) * 12) { sprite(listOf("hello", b.resident), Box(-44f, -136f, 60f, 10f), min(1f, hello * 4)) { folk(b.resident, sheet(b.look.door), wave = true) } }
            things(true)
        }
    }

    private val sunX get() = (if (wide) box.left - 8 else w) - 52
    private val nextX get() = (if (wide) w - room.side - 44 else right - 36)
    private val nextY get() = top + 36

    private fun Pen.head() {
        knob("home", left + 30, top + 32, 27f, Tint.cobalt, Icon.HOME)
        if (visiting) {
            for (i in 0..2) {
                val on = b.stage.ordinal == i + 3
                at(stepX(i), top + 32, 0f, (if (on) 1.08f else 0.94f) * (1 - 0.08f * d.press("step$i"))) {
                    sprite(listOf("step", i, on), boxAt(0f, 3f, 66f, 72f)) {
                        board(disc(0f, 0f, 26f), if (on) Tint.cream else Tint.kraftLight, 4f, 1f)
                        when (i) { 0 -> at(0f, 0f, 0f, 0.86f) { icon(Icon.PAPER) }; 1 -> at(0f, 19f, 0f, 0.36f) { decor(Decor.SUNFLOWER) }; else -> badge(Badge.MOON, 16f, Tint.sun) }
                    }
                }
            }
        } else {
            val x0 = left + 82
            val x1 = (if (b.stage == Stage.LIGHTS) sunX - 58 else if (wide) box.left - 80 else nextX - 60)
            string(curve(x0, top + 28, (x0 + x1) / 2, top + 42, x1, top + 28), 2.6f)
            for (i in 0..5) {
                val q = i / 5f
                val done = i < b.stage.ordinal
                val now = i == b.stage.ordinal
                at(x0 + (x1 - x0) * q, top + 28 + 28 * q * (1 - q), 0f, if (now) 1.25f else 1f) {
                    sprite(listOf("bead", done, now), boxAt(0f, 0f, 36f, 36f)) { if (done) paper(star(0f, 0f, 13f), Tint.sun, 0.8f) else paper(disc(0f, 0f, 9f), if (now) Tint.tomato else Tint.cream, 0.8f) }
                }
            }
            if (b.stage == Stage.PAPER || b.stage == Stage.GARDEN) at(nextX, nextY, 0f, if (d.calm) 1f else 1 + 0.05f * abs(sin(d.time * 3))) { kept { move(-nextX, -nextY); knob("next", nextX, nextY, 29f, Tint.leaf, Icon.NEXT) } }
        }
    }

    private fun stepX(i: Int) = if (wide) box.left + 40 + i * 70 else left + 104 + i * 66f
    private val decors get() = Decor.entries

    private fun decorCell(i: Int): Box {
        val cols = 5
        val inn = box.grow(-11f)
        val cw = inn.width / cols
        val ch = inn.height / 3
        return Box(inn.left + i % cols * cw, inn.top + i / cols * ch, inn.left + (i % cols + 1) * cw, inn.top + (i / cols + 1) * ch)
    }

    private fun swatch(i: Int): Box {
        val inn = Box(box.left + 82, box.top + 13, box.right - 13, box.bottom - 13)
        val cw = inn.width / 4
        val ch = inn.height / 3
        return Box(inn.left + i % 4 * cw, inn.top + i / 4 * ch, inn.left + (i % 4 + 1) * cw, inn.top + (i / 4 + 1) * ch)
    }

    private fun tabBox(i: Int): Box { val e = (box.height - 20) / 3; return Box(box.left + 10, box.top + 10 + i * e, box.left + 76, box.top + 10 + (i + 1) * e) }
    private fun faceBox(i: Int): Box {
        val room = if (wide) box.width - 24 else box.width - 122
        val cw = room / 3
        val ch = (box.height - (if (wide) 120 else 24)) / 2
        return Box(box.left + 12 + i % 3 * cw, box.top + 12 + i / 3 * ch, box.left + 12 + (i % 3 + 1) * cw, box.top + 12 + (i / 3 + 1) * ch)
    }
    private val snapX get() = if (wide) box.cx else box.right - 58
    private val snapY get() = if (wide) box.bottom - 58 else box.cy
    private val pourX get() = box.cx
    private val pourY get() = box.cy

    private fun Pen.tools() {
        if (wide) sprite(listOf("sidedesk", w, box.left), Box(box.left - 20, 0f, w, h)) { paper(card(box.left - 9, -20f, w, h + 40, 0f), DESK, 2.2f) }
        else sprite(listOf("lowdesk", w, box.top), Box(0f, box.top - 30, w, h)) { paper(card(-20f, box.top - 12, w + 40, h, 0f), DESK, 2.2f) }
        tray(box)
        when (b.stage) {
            Stage.DIG -> { hint(px(lumpX((0 until HouseBuild.LUMPS).first { it !in b.dug })), py(440f)); knob("scoop", pourX, pourY, min(62f, box.height * 0.36f), Tint.tomato, Icon.DIG) }
            Stage.POUR -> { knob("pour", pourX, pourY, min(62f, box.height * 0.36f), Tint.tomato, Icon.POUR); if (!pouring) hint(pourX + 12, pourY + 34) }
            Stage.BUILD -> bench.draw(this, b.look, b.house)
            Stage.PAPER -> {
                listOf(Icon.WALL, Icon.ROOF, Icon.DOOR).forEachIndexed { i, icon ->
                    val c = tabBox(i)
                    at(c.cx, c.cy, 0f, 1 - 0.07f * d.press("tab$i")) { sprite(listOf("htab", i, tab == i, c.height), boxAt(0f, 0f, c.width + 6, c.height + 6)) { paper(card(-c.width / 2 + 2, -c.height / 2 + 3, c.width - 4, c.height - 7, 8f), if (tab == i) Tint.cream else Tint.kraftDark, if (tab == i) 1.2f else 0.4f); at(0f, 0f, 0f, 0.95f) { icon(icon, if (tab == i) Tint.tomato else Tint.kraftPale) } } }
                }
                val on = when (tab) { 0 -> b.look.wall; 1 -> b.look.roof; else -> b.look.door }
                SHEETS.indices.forEach { i ->
                    val c = swatch(i)
                    val size = min(c.width, c.height)
                    at(c.cx, c.cy, if (on == i) -5f else 0f, (if (on == i) 1.12f else 1f) * (1 - 0.08f * d.press("sheet$i"))) {
                        if (on == i) sprite(listOf("schosen", c.width, c.height), boxAt(0f, 0f, c.width + 8, c.height + 8)) { paper(card(-c.width / 2 + 3, -c.height / 2 + 1, c.width - 6, c.height - 2, 8f), Tint.cream, 1f) }
                        sprite(listOf("roll", i, size), boxAt(0f, 0f, size, size)) { camera(size / 82f); paperRoll(sheet(i)) }
                    }
                }
            }
            Stage.GARDEN -> decors.forEachIndexed { i, g ->
                val c = decorCell(i)
                val gb = decorBox(g)
                val z = min((c.width - 8) / gb.width, (c.height - 6) / gb.height)
                at(c.cx - gb.cx * z, c.cy - gb.cy * z, 0f, 1 + 0.1f * d.press("decor$i")) { camera(z); sprite(listOf("tool", g), gb) { decor(g) } }
            }.also { val c = decorCell(14); if (undo != null) knob("undo", c.cx, c.cy, 25f, Tint.orange, Icon.UNDO) else at(c.cx, c.cy) { sprite("bin", boxAt(0f, 0f, 56f, 56f), if (held != null) 1f else 0.4f) { icon(Icon.TRASH, Tint.kraftPale) } } }
            Stage.LIGHTS -> {
                Driver.entries.forEachIndexed { i, who ->
                    val c = faceBox(i)
                    val on = b.resident == who
                    val z = min((c.width - 6) / 92f, (c.height - 2) / 112f)
                    at(c.cx, c.cy, if (on) -4f else 0f, (if (on) 1.1f else 1f) * (1 - 0.08f * d.press("face$i"))) {
                        if (on) sprite(listOf("fchosen", z), boxAt(0f, 0f, 110 * z, 118 * z)) { paper(disc(0f, 0f, 49 * z), Tint.cream, 1f) }
                        at(0f, 14 * z) { camera(z * 0.94f); sprite(listOf("face", i), Box(-46f, -72f, 46f, 42f)) { head(who) } }
                    }
                }
                val beat = if (b.lit.isEmpty() || d.calm) 1f else 1 + 0.05f * abs(sin(d.time * 3))
                at(snapX, snapY, 0f, beat) { kept { move(-snapX, -snapY); camera(snapX, snapY) } }
                if (!dark && !visiting) hint(sunX + 8, top + 118)
            }
        }
        if (b.stage == Stage.GARDEN) held?.let { (i, at) ->
            val g = newborn ?: b.garden.getOrNull(i)?.decor ?: return@let
            at(at.first, at.second) { at(4f, 10f) { camera(s); sprite(listOf("under", g), decorBox(g), 0.28f) { ghost(0, rgb(0x2A1406)) { decor(g) } } }; camera(s); sprite(g, decorBox(g)) { decor(g) } }
        }
    }

    private fun Pen.camera(x: Float, y: Float) {
        val push = d.press("snap")
        at(x, y, 0f, 1 - 0.08f * push) {
            sprite("camera", boxAt(0f, 4f, 116f, 106f)) {
                board(card(-46f, -28f, 92f, 62f, 9f), Tint.tomato, 6f, 1.4f)
                paper(card(-34f, -40f, 28f, 16f, 4f), Tint.coal, 0.7f)
                paper(disc(2f, 3f, 25f), Tint.white, 0.9f)
                paper(disc(2f, 3f, 18f), rgb(0x35566B), 0.6f)
                fill(disc(-4f, -4f, 5f), 0xAAFFFFFF.toInt())
                paper(disc(34f, -17f, 5f), Tint.sun, 0.5f)
            }
        }
    }

    private fun Pen.hint(x: Float, y: Float) {
        if (idle < 1.6f) return
        val t = if (d.calm) 0f else sin(d.time * 5)
        at(x, y + 14 + t * 8) { sprite("hand", Box(-40f, -52f, 44f, 48f)) { hand() } }
    }

    /** The flash, and the picture that comes out of the camera. */
    private fun Pen.snapshot() {
        val k = overshoot((bye - 0.12f) / 0.5f)
        if (bye > 0.12f) at(w / 2, h * 0.42f, -5f, k.coerceAtLeast(0.01f)) { sprite(listOf("result", b, w), boxAt(0f, 14f, 300f, 340f)) { polaroid(230f) { photo(Photo(0, house = b, night = dark, season = season)) } } }
        if (bye < 0.35f) fill(page(w, h), alpha(Tint.white, 1 - bye / 0.35f))
    }

    override fun targets(): List<Target> = buildList {
        if (bye >= 0) return@buildList
        when (b.stage) {
            Stage.DIG -> { add(Target("scoop", say(Word.DIG), boxAt(pourX, pourY, 130f, min(130f, box.height)))); for (i in 0 until HouseBuild.LUMPS) if (i !in b.dug) add(Target("lump$i", say(Word.DIG) + " ${i + 1}", boxAt(px(lumpX(i)), py(438f), max(78 * s, 56f), max(110 * s, 72f)))) }
            Stage.POUR -> { add(Target("pour", say(Word.POUR), boxAt(pourX, pourY, 130f, min(130f, box.height)), holds = true)) }
            Stage.BUILD -> addAll(bench.targets(say(Word.PIECE)))
            Stage.PAPER -> {
                SHEETS.indices.forEach { add(Target("sheet$it", say(Word.PAPER_NUMBER) + " ${it + 1}", swatch(it))) }
                listOf(Word.WALLS, Word.ROOF, Word.DOOR).forEachIndexed { i, x -> add(Target("tab$i", say(x), tabBox(i), on = tab == i)) }
            }
            Stage.GARDEN -> {
                b.garden.withIndex().sortedBy { it.value.y }.forEach { (i, g) ->
                    val gb = decorBox(g.decor)
                    add(Target("plant$i", say(name(g.decor)), boxAt(px(g.x), py(g.y + gb.cy), max(60f, gb.width * s), max(60f, gb.height * s)), drags = true))
                }
                decors.forEachIndexed { i, g -> add(Target("decor$i", say(name(g)), decorCell(i), drags = true)) }
                if (undo != null) { val c = decorCell(14); add(Target("undo", say(Word.UNDO), c)) }
            }
            Stage.LIGHTS -> {
                val door = parts(b.house).first { it.id == "door" }
                add(Target("door", say(Word.SAY_HELLO), boxAt(px(60 + door.x), py(door.y), max(58f, door.w * s), max(60f, door.h * s))))
                if (dark) lights(b.house).forEachIndexed { i, (n, l) -> add(Target("light$n", say(Word.WINDOW_LIGHT) + " ${i + 1}", boxAt(px(60 + l.cx), py(l.cy), max(58f, l.width * s), max(58f, l.height * s)), on = n in b.lit)) }
                Driver.entries.forEachIndexed { i, who -> add(Target("face$i", say(name(who)), faceBox(i), on = b.resident == who)) }
                add(Target("snap", say(Word.PHOTO), boxAt(snapX, snapY, 104f, 94f)))
                add(Target("sky", say(if (dark) Word.DAY else Word.NIGHT), boxAt(sunX, top + 58, 88f, 110f)))
            }
        }
        if (visiting) listOf(Word.PAPER, Word.GARDEN, Word.LIGHTS).forEachIndexed { i, x -> add(round("step$i", x, stepX(i), top + 32, 29f)) }
        else if (b.stage == Stage.PAPER || b.stage == Stage.GARDEN) add(round("next", Word.NEXT, nextX, nextY, 30f))
        add(round("home", Word.HOME, left + 30, top + 32, 28f))
    }

    override fun hold(id: String, down: Boolean) {
        // A quick tap pours a little too.
        if (!down && pouring && since - pressedAt < 0.3f) b = b.pour(0.12f)
        if (down) pressedAt = since
        pouring = down && b.stage == Stage.POUR
        idle = 0f
        if (pouring) d.phone.play(Sfx.POUR)
        if (!down) save(b)
    }

    private fun dig(i: Int) {
        val now = b.dig(i)
        if (now == b) return
        digAt = lumpX(i)
        digWork = 0f
        idle = 0f
        lumps.add(floatArrayOf(px(lumpX(i)), py(420f), 260f + i * 20, -460f, 0f))
        lumps.add(floatArrayOf(px(lumpX(i)), py(420f), 180f + i * 9, -380f, 90f))
        d.phone.play(Sfx.DIG, 0.9f + i * 0.07f); d.phone.buzz(true)
        save(now)
        if (b.stage == Stage.POUR) { since = 0f; d.phone.play(Sfx.SPARKLE); d.celebrate(w / 2, ground - 40, 20) }
    }

    // Digging also works by rubbing across the whole plot.
    override fun touch(x: Float, y: Float, down: Boolean) { if (down) rub(x, y) }
    override fun rub(x: Float, y: Float) {
        if (b.stage == Stage.DIG && abs(y - py(440f)) < 64) (0 until HouseBuild.LUMPS).firstOrNull { it !in b.dug && abs(px(lumpX(it)) - x) < 40 * s }?.let(::dig)
    }

    override fun grab(id: String, x: Float, y: Float) {
        idle = 0f
        when {
            id.startsWith("piece") -> bench.grab(id, x, y)
            id.startsWith("decor") -> { newborn = decors[id.removePrefix("decor").toInt()]; held = -1 to (x to y); d.phone.play(Sfx.PICK) }
            id.startsWith("plant") -> { held = id.removePrefix("plant").toInt() to (x to y); d.phone.play(Sfx.PICK) }
        }
    }

    override fun drag(id: String, x: Float, y: Float) {
        if (id.startsWith("piece")) return bench.drag(x, y)
        // The thing hangs under the finger by its middle.
        held?.let { h -> val g = newborn ?: b.garden.getOrNull(h.first)?.decor ?: return; held = h.first to (x to y - decorBox(g).cy * s - 14) }
    }

    override fun drop(id: String, x: Float, y: Float) {
        if (id.startsWith("piece")) return bench.drop()
        val (i, at) = held ?: return
        val g = newborn
        held = null
        newborn = null
        val inTray = if (wide) x > box.left - 10 else y > box.top - 6
        val gx = (at.first - ox) / s
        val gy = HOUSE_FLOOR + (at.second - ground) / s
        when {
            inTray && g == null -> { undo = b; save(b.unplant(i)); d.phone.play(Sfx.RUSTLE) }
            inTray -> d.phone.play(Sfx.BACK)
            g != null -> { save(b.plant(g, gx, gy)); undo = null; d.phone.play(Sfx.SNAP); wiggle = b.garden.lastIndex to 0.5f }
            else -> { save(b.move(i, gx, gy)); d.phone.play(Sfx.SNAP); wiggle = i to 0.5f }
        }
        d.phone.buzz(true)
    }

    override fun tap(id: String) {
        idle = 0f
        when {
            id == "home" -> d.go { TownScene(d, this.id.takeIf { b.finished }) }
            id == "next" -> { save(b.next()); since = 0f; d.phone.play(Sfx.RUSTLE); undo = null }
            id.startsWith("step") -> { save(b.copy(stage = Stage.entries[3 + id.last().digitToInt()])); dark = false; d.phone.play(Sfx.RUSTLE) }
            id == "scoop" -> (0 until HouseBuild.LUMPS).firstOrNull { it !in b.dug }?.let(::dig)
            id.startsWith("lump") -> dig(id.last().digitToInt())
            // For a screen reader, where holding is hard.
            id == "pour" -> { save(b.pour(0.34f)); d.phone.play(Sfx.POUR) }
            id.startsWith("piece") -> bench.tap(id)
            id.startsWith("tab") -> { tab = id.last().digitToInt(); d.phone.play(Sfx.TAP) }
            id.startsWith("sheet") -> {
                val i = id.removePrefix("sheet").toInt()
                save(b.copy(look = when (tab) { 0 -> b.look.copy(wall = i); 1 -> b.look.copy(roof = i); else -> b.look.copy(door = i) }))
                since = 0f
                d.phone.play(Sfx.TAPE, 0.9f + i * 0.03f)
            }
            id.startsWith("decor") -> {
                val spots = floatArrayOf(44f, 436f, 90f, 390f, 240f, 150f, 330f, 24f, 456f)
                val n = b.garden.size
                save(b.plant(decors[id.removePrefix("decor").toInt()], spots[n % spots.size], if (n % spots.size < 2) 440f else 474f + n * 11 % 40))
                undo = null
                wiggle = b.garden.lastIndex to 0.5f
                d.phone.play(Sfx.SNAP)
            }
            id.startsWith("plant") -> { wiggle = id.removePrefix("plant").toInt() to 0.6f; d.phone.play(Sfx.HOP) }
            id == "undo" -> { undo?.let(::save); undo = null; d.phone.play(Sfx.SNAP) }
            id == "sky" -> { dark = !dark; d.phone.play(Sfx.STRING, if (dark) 0.85f else 1.15f) }
            id.startsWith("light") -> { save(b.toggleLight(id.removePrefix("light"))); d.phone.play(Sfx.SWITCH, if (id.removePrefix("light") in b.lit) 1.1f else 0.8f) }
            id.startsWith("face") -> { save(b.copy(resident = Driver.entries[id.last().digitToInt()])); hello = 1.6f; d.phone.play(Sfx.HELLO, 0.85f + id.last().digitToInt() * 0.07f) }
            id == "door" -> { hello = 1.8f; d.phone.play(Sfx.KNOCK) }
            id == "snap" -> {
                bye = 0f
                d.phone.play(Sfx.SHUTTER); d.phone.play(Sfx.TADA); d.phone.buzz(true)
                d.celebrate(w / 2, h * 0.3f)
                save(b.copy(finished = true))
                d.change { it.snap(Photo(0, house = b, night = dark, season = season)) }
            }
        }
    }

    override fun leave() { d.change { it.with(b) } }
    override fun pause() { pouring = false; d.change { it.with(b) } }
    override fun back(): Boolean { d.go { TownScene(d, id.takeIf { b.finished }) }; return true }
}

/** A picture on its own page, for sharing. */
fun Pen.polaroidPage(f: Photo, w: Float, h: Float) {
    fill(page(w, h), DESK)
    grain(page(w, h), 0.8f)
    at(w / 2, h * 0.44f, -1.5f) { polaroid(w * 0.86f) { photo(f) } }
}

/** What an album picture shows, in the square from -50 to 50. */
fun Pen.photo(f: Photo) {
    val land = land(f.season)
    val frame = card(-50f, -50f, 100f, 100f, 0f, 0f)
    kept {
        clip(frame)
        if (f.night) wash(frame, rgb(0x4E5EA8), rgb(0x9C8FC4)) else wash(frame, land.skyTop, land.skyLow)
        if (!f.night) at(24f, -31f) { camera(0.24f); sunFace() }
        paper(disc(-30f, 34f, 48f, 26f), land.hill, 0.6f)
        paper(disc(40f, 38f, 46f, 22f), mix(land.hill, Tint.white, 0.1f), 0.6f)
        paper(card(-60f, 24f, 120f, 40f, 0f), land.ground, 0.7f)
        val house = f.house
        val truck = f.truck
        if (house != null) at(-50.4f, 30f) { camera(0.21f); at(0f, -424f) { plotOf(house, whole = true) } }
        else if (truck != null) { paper(card(-60f, 31f, 120f, 11f, 0f), rgb(0x8B8178), 0.4f); at(-47f, 38f) { camera(0.277f); at(0f, -GROUND) { truck(truck, f.livery ?: Livery()) } } }
        if (f.night) {
            film(frame, NIGHT_FILM)
            glow(27f, -31f, 26f, 0x66BFC8FF)
            at(27f, -31f) { camera(0.24f); moonFace() }
            for (q in listOf(-34f to -38f, -14f to -28f, 5f to -41f)) fill(star(q.first, q.second, 3f), rgb(0xFFF0B8))
            if (house != null) at(-50.4f, 30f) { camera(0.21f); at(0f, -424f) { plotLights(house, 1f) } }
            else if (truck != null) at(-47f, 38f) { camera(0.277f); at(0f, -GROUND) { beam(truck, 1f) } }
        }
        grain(frame, 0.25f)
    }
}
