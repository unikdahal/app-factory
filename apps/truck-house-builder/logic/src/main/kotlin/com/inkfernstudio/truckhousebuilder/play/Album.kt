package com.inkfernstudio.truckhousebuilder.play

import com.inkfernstudio.truckhousebuilder.art.*
import com.inkfernstudio.truckhousebuilder.logic.*
import com.inkfernstudio.truckhousebuilder.paper.*
import com.inkfernstudio.truckhousebuilder.sound.Sfx
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Instant pictures of everything that was built, and the finds from the road on a string above them. */
class AlbumScene(d: Director) : Scene(d) {
    private var offset = 0f
    private var push = 0f
    private var open: Photo? = null
    private var since = 0f
    private var gone: Pair<Photo, Int>? = null
    private var goneAt = 0f
    override val night get() = false
    override val scrolls get() = open == null && most > 0

    private val cols get() = if (wide) 4 else 2
    private val cw get() = (right - left) / cols
    private val ch get() = cw * 1.24f
    private val y0 get() = top + if (wide) 128 else 178
    private val most get() = max(0f, y0 + (world.photos.size + cols - 1) / cols * ch + 20 - foot)

    private fun cell(i: Int): Box {
        val x = left + i % cols * cw
        val y = y0 + i / cols * ch - offset
        return Box(x, y, x + cw, y + ch)
    }

    override fun scroll(dx: Float, dy: Float) { offset = (offset - dy).coerceIn(0f, most); push = -dy * 40 }

    override fun update(dt: Float) {
        since += dt
        if (abs(push) > 4) { offset = (offset + push * dt).coerceIn(0f, most); push *= 1 - min(1f, dt * 4) }
        offset = offset.coerceIn(0f, most)
        if (gone != null) { goneAt += dt; if (goneAt > 8) gone = null }
    }

    override fun draw(p: Pen) = with(p) {
        desk(w, h, rgb(0xA8743F))
        sprite(listOf("bookpage", w, h), Box(0f, 0f, w, h)) {
            paper(card(6f, -20f, w - 12, h + 40, 3f), tone(Tint.kraftPale, 0.94f), 2f)
            if (!wide) for (i in 0..11) { fill(disc(16f, h * i / 11.5f + 14, 4f), rgb(0x7A5230)) }
        }
        if (world.photos.isEmpty()) nothing()
        world.photos.forEachIndexed { i, f ->
            val b = cell(i)
            if (b.bottom < y0 - 60 || b.top > h) return@forEachIndexed
            val t = overshoot((since - 0.2f - min(i, 6) * 0.06f) / 0.4f).coerceAtLeast(0.01f)
            at(b.cx, b.cy - 4, wobble(f.id.toFloat(), 2f) * 3.4f, t * (1 - 0.05f * d.press("photo${f.id}"))) { picture(f, cw - 26); at(0f, -(cw - 26) * 0.5f) { sprite("tape${f.id % 3}", boxAt(0f, 0f, 74f, 40f)) { tape(0f, 0f, 50f, 17f, (f.id % 3 - 1) * 7f, intArrayOf(0xC8F3E3B0.toInt(), 0xC88CC3AC.toInt(), 0xC8E9A0A0.toInt())[f.id % 3]) } } }
        }
        header()
        open?.let { big(it) }
        if (gone != null && open == null) knob("undo", right - 38, foot - 42, 33f, Tint.orange, Icon.UNDO)
    }

    private fun Pen.picture(f: Photo, wide: Float) {
        val hh = wide * 138 / 116
        sprite(listOf("photo", f, wide), Box(-wide / 2 - 8, -wide / 2 - 8, wide / 2 + 10, -wide / 2 + hh + 12)) {
            polaroid(wide) { photo(f) }
            val word = f.truck?.let { name(it) } ?: f.house?.let { name(it.house) } ?: return@sprite
            val text = say(word)
            val size = min(wide * 0.075f, wide * 0.075f * wide * 0.8f / wordWidth(text, wide * 0.075f))
            word(text, 0f, wide * 0.5f + (wide * 0.19f - size) / 2 - 2, size, INK, 0.25f)
        }
    }

    private fun Pen.header() {
        sprite(listOf("albumhead", w, y0), Box(0f, 0f, w, y0 + 16)) { board(card(-20f, -20f, w + 40, y0 + 8, 0f), Tint.kraft, 6f, 1.6f) }
        knob("home", left + 30, top + 32, 27f, Tint.cobalt, Icon.HOME)
        sign((w + if (wide) 0f else 40f) / 2, top + 6, min(wordWidth(say(Word.PHOTOS), 27f) + 54, right - left - 76), 52f, -10f) { label(say(Word.PHOTOS), 0f, 14f, 26f, PARTY, right - left - 120) }
        // The finds. What hasn't been found yet is only an outline.
        val y = top + if (wide) 82 else 84
        val shown = Find.entries
        val rows = if (wide) 1 else 2
        val per = shown.size / rows
        for (r in 0 until rows) {
            val yy = y + r * 42
            string(curve(left - 14, yy - 4, w / 2, yy + 6, right + 14, yy - 4), 2f)
            for (k in 0 until per) {
                val f = shown[r * per + k]
                val x = left + (right - left) * (k + 0.5f) / per
                val sway = if (d.calm) 0f else sin(d.time * 1.3f + k + r) * 4
                at(x, yy + 1, sway) { at(0f, 18f) { camera(0.56f); if (f in world.finds) sprite(f, boxAt(0f, 0f, 92f, 92f)) { find(f) } else sprite(listOf("nofind", f), boxAt(0f, 0f, 92f, 92f)) { ghost(0xA0FFF8E8.toInt(), tone(Tint.kraft, 0.88f)) { find(f) } } } }
            }
        }
    }

    private fun Pen.nothing() {
        val cy = (y0 + foot) / 2 - 20
        val wide = min(230f, (foot - y0) * 0.62f)
        at(w / 2, cy - 14, -4f) {
            sprite(listOf("empty", wide), Box(-wide / 2 - 10, -wide / 2 - 10, wide / 2 + 12, wide * 0.72f)) {
                ghost(Tint.white, rgb(0xE3C79C)) { paper(card(-wide / 2, -wide / 2, wide, wide * 1.18f, 4f), Tint.white) }
                kept { camera(wide / 116f); at(-47f, 40f) { camera(0.277f); at(0f, -GROUND) { ghost(Tint.kraftDark, rgb(0xEDD9B5)) { truck(Truck.TIPPER, Livery()) } } } }
            }
        }
        label(say(Word.EMPTY_ALBUM), w / 2, cy + wide * 0.36f + 2, 13f, intArrayOf(Tint.kraftDark), wide * 0.86f, 0.3f)
        knob("start", w / 2, min(cy + wide * 0.68f + 34, foot - 44), 38f, Tint.leaf, Icon.PLUS)
    }

    private val bigW get() = min(right - left - 24, (foot - top - 130) * 0.8f)

    private fun Pen.big(f: Photo) {
        fill(page(w, h), 0x99301A08.toInt())
        at(w / 2, h * (if (wide) 0.4f else 0.42f), -2f) { picture(f, bigW) }
        val y = foot - 48
        knob("shut", left + 30, top + 32, 27f, Tint.cobalt, Icon.BACK)
        knob("trash", w / 2 - 96, y, 32f, Tint.kraftDark, Icon.TRASH)
        knob("goto", w / 2, y - 2, 40f, Tint.leaf, Icon.GO)
        knob("share", w / 2 + 96, y, 32f, Tint.sun, Icon.SHARE)
    }

    override fun targets() = buildList {
        val f = open
        if (f != null) {
            val y = foot - 48
            add(round("shut", Word.BACK, left + 30, top + 32, 28f)); add(round("trash", Word.REMOVE, w / 2 - 96, y, 32f)); add(round("goto", Word.CARRY_ON, w / 2, y, 40f)); add(round("share", Word.SHARE, w / 2 + 96, y, 32f))
            return@buildList
        }
        world.photos.forEachIndexed { i, q -> val b = cell(i); if (b.bottom > y0 + 30 && b.top < h - 30) add(Target("photo${q.id}", say(q.truck?.let { name(it) } ?: q.house?.let { name(it.house) } ?: Word.PHOTO), Box(b.left + 6, max(b.top, y0 + 4), b.right - 6, b.bottom - 6))) }
        if (world.photos.isEmpty()) add(round("start", Word.BUILD_NEW, w / 2, min((y0 + foot) / 2 - 20 + min(230f, (foot - y0) * 0.62f) * 0.68f + 34, foot - 44), 38f))
        add(round("home", Word.HOME, left + 30, top + 32, 28f))
        if (gone != null) add(round("undo", Word.UNDO, right - 38, foot - 42, 33f))
    }

    override fun tap(id: String) {
        when {
            id == "home" -> d.go { TownScene(d) }
            id == "start" -> d.go { TruckShelf(d) }
            id == "shut" -> { open = null; d.phone.play(Sfx.RUSTLE) }
            id == "undo" -> { gone?.let { (f, i) -> d.change { it.putBack(f, i) } }; gone = null; d.phone.play(Sfx.SNAP) }
            id == "trash" -> open?.let { f -> gone = f to world.photos.indexOf(f); goneAt = 0f; open = null; d.change { it.remove(f.id) }; d.phone.play(Sfx.RUSTLE) }
            id == "share" -> open?.let { d.phone.share(it) }
            id == "goto" -> open?.let { f ->
                f.truck?.let { t -> d.go { if (world.truck(t).built) DriveScene(d, t) else WorkshopScene(d, t) } }
                f.house?.let { b -> d.go { if (world.house(b.id) != null) HouseScene(d, b.id) else HouseShelf(d) } }
            }
            id.startsWith("photo") -> { open = world.photos.firstOrNull { "photo${it.id}" == id }; d.phone.play(Sfx.PICK) }
        }
    }

    override fun back(): Boolean { if (open != null) open = null else d.go { TownScene(d) }; return true }
}
