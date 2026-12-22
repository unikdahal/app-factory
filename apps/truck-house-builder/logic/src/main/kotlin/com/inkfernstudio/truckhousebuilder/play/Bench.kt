package com.inkfernstudio.truckhousebuilder.play

import com.inkfernstudio.truckhousebuilder.art.*
import com.inkfernstudio.truckhousebuilder.logic.*
import com.inkfernstudio.truckhousebuilder.paper.*
import com.inkfernstudio.truckhousebuilder.sound.Sfx
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Loose pieces in a tray, and the places they click into. Used for trucks and for houses.
 * Drag a piece near its place, or just tap it and it flies there.
 */
class Bench<T>(private val d: Director, private val pieces: List<Piece<T>>, slots: List<Slot>, placed: Set<String>, private val order: List<String>, private val put: (String) -> Unit) {
    var assembly = Assembly(slots, placed)
        private set
    private val byId = pieces.associateBy { it.id }
    private var cells = List(4) { Box(0f, 0f, 1f, 1f) }
    private val lying = arrayOfNulls<String>(4)
    private val since = FloatArray(4)
    private var ox = 0f
    private var oy = 0f
    var scale = 1f
        private set
    private var idle = 0f

    private class Move(val id: String, var x: Float, var y: Float, var size: Float, val cell: Int, val to: Slot?, var t: Float = 0f, val fromX: Float = x, val fromY: Float = y, val fromSize: Float = size)

    private var held: Move? = null
    private val flying = ArrayList<Move>()
    private val landed = HashMap<String, Float>()

    fun place(x: Float, y: Float, s: Float, tray: List<Box>) {
        ox = x; oy = y; scale = s; cells = tray
        deal()
    }

    /** Pieces that are neither in place nor on their way there. */
    private fun deal() {
        val busy = lying.filterNotNull() + flying.map { it.id } + listOfNotNull(held?.id)
        val open = assembly.left.map { it.id }.filter { it !in busy }.sortedBy { order.indexOf(it) }.toMutableList()
        // One size of step at a time: the next group only comes when the one before is in place.
        val group = assembly.left.minOfOrNull { byId.getValue(it.id).group }
        open.removeAll { byId.getValue(it).group != group }
        for (i in lying.indices) if (lying[i] == null && open.isNotEmpty()) {
            lying[i] = open.removeAt(0)
            since[i] = -0.09f * i
        }
    }

    private fun small(id: String, cell: Box): Float {
        val p = byId.getValue(id)
        // A small piece lies there larger than life, so it can be seen and picked up.
        val large = max(scale, min(scale * 1.7f, 56f / max(p.w, p.h)))
        return min(large, min((cell.width - 12) / (p.w + 6), (cell.height - 12) / (p.h + 6)))
    }

    fun update(dt: Float) {
        idle += dt
        for (i in since.indices) since[i] += dt
        landed.keys.toList().forEach { k -> landed[k] = landed.getValue(k) + dt }
        val it = flying.iterator()
        var arrived: Move? = null
        while (it.hasNext()) {
            val m = it.next()
            m.t += dt / 0.34f
            val k = ease(m.t)
            val tx: Float
            val ty: Float
            val ts: Float
            if (m.to != null) { tx = ox + m.to.x * scale; ty = oy + m.to.y * scale; ts = scale } else { tx = cells[m.cell].cx; ty = cells[m.cell].cy; ts = small(m.id, cells[m.cell]) }
            m.x = m.fromX + (tx - m.fromX) * k
            m.y = m.fromY + (ty - m.fromY) * k - kotlin.math.sin(k * 3.14f) * 34
            m.size = m.fromSize + (ts - m.fromSize) * k
            if (m.t >= 1) { it.remove(); arrived = m }
        }
        arrived?.let { m -> if (m.to != null) click(m.id, m.to) else { lying[m.cell] = m.id; since[m.cell] = 1f } }
    }

    private fun click(id: String, to: Slot) {
        val now = assembly.place(id, to.id)
        if (now == assembly) return
        assembly = now
        // Two wheels changed places: the one still lying in the tray now stands for the open slot.
        if (id != to.id) for (i in lying.indices) if (lying[i] == to.id) lying[i] = id
        landed[to.id] = 0f
        idle = 0f
        d.phone.play(Sfx.SNAP, 0.94f + 0.03f * assembly.placed.size)
        d.phone.buzz(true)
        put(to.id)
        deal()
    }

    fun targets(label: String): List<Target> = cells.mapIndexedNotNull { i, c -> lying[i]?.let { Target("piece$i", "$label ${i + 1}", c, drags = true) } }

    private fun cell(id: String) = id.removePrefix("piece").toInt()

    fun tap(id: String) {
        val i = cell(id)
        val piece = lying[i] ?: return
        val home = assembly.homeFor(piece)?.takeIf { h -> flying.none { it.to?.id == h.id } }
            ?: assembly.left.firstOrNull { s -> s.fits == byId.getValue(piece).fits && flying.none { it.to?.id == s.id } } ?: return
        lying[i] = null
        idle = 0f
        d.phone.play(Sfx.PICK)
        flying.add(Move(piece, cells[i].cx, cells[i].cy, small(piece, cells[i]), i, home))
    }

    fun grab(id: String, x: Float, y: Float) {
        val i = cell(id)
        val piece = lying[i] ?: return
        if (held != null) return
        lying[i] = null
        idle = 0f
        d.phone.play(Sfx.PICK)
        held = Move(piece, x, y - 26, small(piece, cells[i]), i, null)
    }

    fun drag(x: Float, y: Float) {
        val m = held ?: return
        idle = 0f
        m.x = x
        // A little above the finger, so it can be seen.
        m.y = y - 26
        m.size += (scale - m.size) * 0.3f
        val s = near(m) ?: return
        if (hypot(ox + s.x * scale - m.x, oy + s.y * scale - m.y) < 26) { held = null; click(m.id, s) }
    }

    private fun near(m: Move) = assembly.slotFor(m.id, (m.x - ox) / scale, (m.y - oy) / scale)?.takeIf { s -> flying.none { it.to?.id == s.id } }

    fun drop() {
        val m = held ?: return
        held = null
        val s = near(m)
        if (s == null) d.phone.play(Sfx.BACK)
        flying.add(Move(m.id, m.x, m.y, m.size, m.cell, s))
        if (s == null) lying[m.cell]?.let { /* Its cell was filled meanwhile: that one waits. */ lying[m.cell] = null }
    }

    fun pop(id: String): Float = landed[id]?.let { t -> if (t < 0.4f) 1 + 0.13f * kotlin.math.sin(t / 0.4f * 3.14f * 2.5f) * (1 - t / 0.4f) else 1f } ?: 1f

    /** Outlines of the places that are still open. */
    fun ghosts(p: Pen, look: T, key: Any, edge: Int, body: Int, alpha: Float = 1f) {
        val group = assembly.left.minOfOrNull { byId.getValue(it.id).group } ?: return
        val glow = held?.let { near(it) }?.id
        for (s in assembly.left.sortedBy { byId.getValue(it.id).z }) {
            val piece = byId.getValue(s.id)
            if (piece.group != group) continue
            p.at(ox + s.x * scale, oy + s.y * scale, 0f, if (s.id == glow) 1.05f else 1f) {
                camera(scale)
                sprite(listOf("ghost", key, s.id, s.id == glow), piece.box, alpha) { ghost(if (s.id == glow) Tint.sun else edge, body) { piece.draw(this, look) } }
            }
        }
    }

    private fun Pen.loose(id: String, x: Float, y: Float, size: Float, look: T, key: Any, lift: Boolean) {
        val piece = byId.getValue(id)
        at(x, y) {
            if (lift) at(5f, 12f) { zoom(size / scale, size / scale); camera(scale); sprite(listOf("under", key, id), piece.box, 0.28f) { ghost(0, rgb(0x2A1406)) { piece.draw(this, look) } } }
            zoom(size / scale, size / scale)
            camera(scale)
            sprite(listOf("loose", key, id, look), piece.box) { piece.draw(this, look) }
        }
    }

    fun draw(p: Pen, look: T, key: Any) {
        for (i in cells.indices) {
            val id = lying[i] ?: continue
            val t = overshoot(since[i] / 0.35f)
            if (since[i] <= 0) continue
            p.loose(id, cells[i].cx, cells[i].cy, small(id, cells[i]) * t * (1 + 0.06f * d.press("piece$i")), look, key, false)
        }
        for (m in flying) p.loose(m.id, m.x, m.y, m.size, look, key, true)
        held?.let { p.loose(it.id, it.x, it.y, it.size, look, key, true) }
        val first = lying.indexOfFirst { it != null }
        if (idle > 3.2f && first >= 0 && held == null && flying.isEmpty()) hint(p, first)
    }

    /** A paper hand shows how, when nothing has happened for a while. */
    private fun hint(p: Pen, i: Int) {
        val home = assembly.homeFor(lying[i]!!) ?: return
        val t = ((idle - 3.2f) % 2.6f) / 2.6f
        val k = ease((t - 0.2f) / 0.55f)
        val a = min(1f, min(t * 8, (1 - t) * 6))
        val x = cells[i].cx + (ox + home.x * scale - cells[i].cx) * k
        val y = cells[i].cy + (oy + home.y * scale - cells[i].cy) * k + 24
        p.point(x, y - 24, a)
    }
}
