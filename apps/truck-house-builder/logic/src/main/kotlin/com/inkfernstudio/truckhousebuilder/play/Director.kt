package com.inkfernstudio.truckhousebuilder.play

import com.inkfernstudio.truckhousebuilder.art.*
import com.inkfernstudio.truckhousebuilder.logic.*
import com.inkfernstudio.truckhousebuilder.paper.*
import com.inkfernstudio.truckhousebuilder.sound.Sfx
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** What the phone does for the game. */
interface Phone {
    fun say(word: Word): String
    fun play(sound: Sfx, pitch: Float = 1f, loud: Float = 1f)
    fun honk(truck: Truck)

    /** 0 is off. */
    fun motor(speed: Float)
    fun buzz(strong: Boolean)
    fun keep(world: World)
    fun grownUps()
    fun share(photo: Photo)

    /** Something was finished and its result has been seen. */
    fun finished()
}

/** Something a finger or a screen reader can use. */
data class Target(val id: String, val label: String, val box: Box, val drags: Boolean = false, val holds: Boolean = false, val on: Boolean = false)

data class Room(val w: Float, val h: Float, val top: Float = 0f, val bottom: Float = 0f, val side: Float = 0f, val text: Float = 1f) {
    val wide get() = w > h
}

abstract class Scene(val d: Director) {
    var room = Room(411f, 731f)
        private set
    val w get() = room.w
    val h get() = room.h
    val wide get() = room.wide
    val top get() = room.top + 8
    val foot get() = room.h - room.bottom - 8
    val left get() = room.side + 10
    val right get() = room.w - room.side - 10
    val world get() = d.world

    fun fit(r: Room) {
        room = r
        layout()
    }

    protected open fun layout() = Unit
    open fun update(dt: Float) = Unit
    abstract fun draw(p: Pen)
    abstract fun targets(): List<Target>
    abstract fun tap(id: String)
    open fun hold(id: String, down: Boolean) = Unit
    open fun grab(id: String, x: Float, y: Float) = Unit
    open fun drag(id: String, x: Float, y: Float) = Unit
    open fun drop(id: String, x: Float, y: Float) = Unit

    /** A finger on nothing in particular. */
    open fun touch(x: Float, y: Float, down: Boolean) = Unit
    open fun rub(x: Float, y: Float) = Unit
    open fun scroll(dx: Float, dy: Float) = Unit
    open val scrolls: Boolean get() = false
    open fun back(): Boolean = false
    open fun leave() = Unit

    /** The app goes to the background: nothing may be lost. */
    open fun pause() = Unit
    open val night: Boolean get() = d.night

    fun say(w: Word) = d.phone.say(w)

    protected fun Pen.knob(id: String, x: Float, y: Float, r: Float, color: Int, icon: Icon) {
        val push = d.press(id)
        at(x, y + push * r * 0.07f, 0f, 1 - push * 0.09f) { sprite(Triple("knob", icon, color to r), boxAt(4f, r * 0.08f + 6, r * 2.16f + 34, r * 2.2f + 40)) { knob(r, color, icon) } }
    }

    protected fun round(id: String, w: Word, x: Float, y: Float, r: Float, holds: Boolean = false) =
        Target(id, say(w), boxAt(x, y, max(56f, r * 2), max(56f, r * 2)), holds = holds)

    protected fun Pen.label(text: String, x: Float, y: Float, height: Float, colors: IntArray, wide: Float, lift: Float = 0.7f) {
        val size = min(height * min(room.text, 1.3f), height * wide / wordWidth(text, height))
        val long = wordWidth(text, size)
        at(x, y + (height - size) / 2) { sprite(listOf("word", text, size, colors.contentHashCode()), Box(-long / 2 - 8, -8f, long / 2 + 8, size + 12)) { word(text, 0f, 0f, size, colors, lift) } }
    }
}

private class Finger(val target: Target?, val x0: Float, val y0: Float) {
    var x = x0
    var y = y0
    var moved = false
    var scrolling = false
}

private class Scrap(var x: Float, var y: Float, var vx: Float, var vy: Float, var turn: Float, val spin: Float, val color: Int, val kind: Int, var age: Float = 0f)

/** Runs one scene at a time: fingers, time, night, paper scraps and the two cardboard flaps between scenes. */
class Director(world: World, val phone: Phone, dark: Boolean = false, still: Boolean = false) {
    var world = world
        private set
    var time = 0f
        private set
    var night = dark
        private set

    /** 0 by day, 1 at night, and on its way in between. */
    var dusk = if (dark) 1f else 0f
        private set
    val still = still
    val calm get() = still || world.calm
    private var room = Room(411f, 731f)
    var scene: Scene = TownScene(this)
        private set
    private var next: (() -> Scene)? = null
    // The box is closed when the game starts, and opens on the town.
    private var flap = 1f
    private var opening = true
    private val fingers = HashMap<Long, Finger>()
    private val pressed = HashMap<String, Float>()
    private val scraps = ArrayList<Scrap>()
    private val random = Random(3)

    val moving get() = next != null || flap > 0

    fun change(edit: (World) -> World) {
        val new = edit(world)
        if (new == world) return
        world = new
        phone.keep(new)
    }

    fun fit(r: Room) {
        if (r == room && time > 0) return
        room = r
        scene.fit(r)
    }

    fun setNight(on: Boolean) {
        if (night == on) return
        night = on
        phone.play(Sfx.STRING, if (on) 0.85f else 1.15f)
        phone.buzz(false)
    }

    /** Two flaps of a cardboard box close, and open again on the next scene. */
    fun go(make: () -> Scene) {
        if (next != null) return
        next = make
        opening = false
        phone.play(Sfx.LIDS, 1f, 0.6f)
    }

    /** A slow phone draws fewer pictures, but the game doesn't run slower. */
    fun update(seconds: Float) {
        var left = seconds.coerceIn(0f, 0.25f)
        val flapTime = min(left, 0.034f)
        var first = true
        do {
            val dt = min(left, 0.04f)
            step(dt, if (first) flapTime else 0f)
            left -= dt
            first = false
        } while (left > 0.001f)
    }

    /** The flaps never jump, because drawing a new scene for the first time takes a moment. */
    private fun step(dt: Float, flapTime: Float) {
        time += dt
        dusk += ((if (scene.night) 1f else 0f) - dusk) * (1 - exp(-dt * 4.5f))
        if (abs(dusk - if (scene.night) 1f else 0f) < 0.01f) dusk = if (scene.night) 1f else 0f
        if (next != null) {
            flap = min(1f, flap + flapTime / 0.26f)
            if (flap >= 1f) {
                scene.leave()
                fingers.clear()
                scene = next!!.invoke().also { it.fit(room) }
                opening = true
                next = null
            }
        } else if (flap > 0) flap = max(0f, flap - flapTime / 0.34f)
        if (flap <= 0) opening = false
        val held = fingers.values.mapNotNullTo(HashSet()) { f -> f.target?.id?.takeIf { !f.scrolling } }
        for (id in held) pressed[id] = min(1f, (pressed[id] ?: 0f) + dt * 14)
        pressed.keys.filter { it !in held }.forEach { id -> (pressed.getValue(id) - dt * 7).let { if (it <= 0) pressed.remove(id) else pressed[id] = it } }
        val it = scraps.iterator()
        while (it.hasNext()) {
            val s = it.next()
            s.age += dt
            s.vy = min(170f, s.vy + 420 * dt)
            s.vx *= 1 - dt * 1.4f
            s.x += (s.vx + sin(s.age * 5 + s.spin) * 26) * dt
            s.y += s.vy * dt
            s.turn += s.spin * dt * 60
            if (s.y > room.h + 30 || s.age > 5) it.remove()
        }
        scene.update(dt)
    }

    fun press(id: String) = ease(pressed[id] ?: 0f)

    fun celebrate(x: Float, y: Float, many: Int = if (calm) 14 else 46) {
        val colors = intArrayOf(Tint.tomato, Tint.sun, Tint.cobalt, Tint.leaf, Tint.cream, Tint.orange)
        repeat(many) {
            val a = random.nextFloat() * 6.28f
            val v = 90 + random.nextFloat() * 260
            scraps.add(Scrap(x, y, cos(a) * v, sin(a) * v - 230, random.nextFloat() * 360, random.nextFloat() * 8 - 4, colors[it % colors.size], it % 3))
        }
    }

    fun draw(p: Pen) {
        scene.draw(p)
        for (s in scraps) p.at(s.x, s.y, s.turn, 1f, 0.45f + 0.55f * abs(cos(s.age * 6 + s.spin))) {
            fill(SCRAPS[s.kind].moved(1f, 2f), 0x33200A00)
            fill(SCRAPS[s.kind], s.color)
        }
        if (flap > 0) flaps(p, ease(flap))
    }

    private fun flaps(p: Pen, t: Float) {
        val w = room.w / 2 + 14
        val h = room.h
        for (side in 0..1) p.at(if (side == 0) (t - 1) * (w + 20) else room.w - w - 14 + (1 - t) * (w + 20), 0f) {
            sprite(listOf("flap", side, w, h), Box(-30f, -10f, w + 44, h + 20)) {
                board(card(if (side == 0) -24f else 0f, -20f, w + 38, h + 40, 3f), Tint.kraft, 4f, 2.4f)
                val edge = if (side == 0) w + 14 else 0f
                val dir = if (side == 0) -1 else 1
                line(open(edge + dir * 16, -10f, edge + dir * 16, h + 10), tone(Tint.kraft, 0.8f), 2f, 12f, 9f)
                at(w / 2 + 7, h / 2) { if (side == 0) badge(Badge.STAR, 34f, tone(Tint.kraft, 0.82f), 0f) else badge(Badge.HEART, 32f, tone(Tint.kraft, 0.82f), 0f) }
                for (k in 0..2) tape(edge + dir * 4, h * (0.2f + k * 0.3f), 56f, 24f, 0f)
            }
        }
    }

    /** What can be touched now. Something half off the screen counts for the part that can be seen. */
    fun targets(): List<Target> = if (next != null) emptyList() else scene.targets().mapNotNull { t ->
        val b = Box(max(0f, t.box.left), max(0f, t.box.top), min(room.w, t.box.right), min(room.h, t.box.bottom))
        if (b == t.box) t else t.copy(box = b).takeIf { b.width >= 56 && b.height >= 56 }
    }

    fun activate(id: String) {
        if (moving && next != null) return
        phone.buzz(false)
        scene.tap(id)
    }

    private fun hit(x: Float, y: Float): Target? {
        val all = targets()
        return all.lastOrNull { it.box.holds(x, y) } ?: all.filter { it.box.grow(12f).holds(x, y) }.minByOrNull { hypot(it.box.cx - x, it.box.cy - y) }
    }

    fun down(finger: Long, x: Float, y: Float) {
        if (next != null) return
        val f = Finger(hit(x, y), x, y)
        fingers[finger] = f
        val t = f.target
        if (t == null) scene.touch(x, y, true)
        else if (t.holds) { phone.buzz(false); scene.hold(t.id, true) }
    }

    fun move(finger: Long, x: Float, y: Float) {
        val f = fingers[finger] ?: return
        val dx = x - f.x
        val dy = y - f.y
        f.x = x
        f.y = y
        val far = hypot(x - f.x0, y - f.y0)
        val t = f.target
        when {
            f.scrolling -> scene.scroll(dx, dy)
            t != null && t.drags -> {
                if (!f.moved && far > 9) { f.moved = true; scene.grab(t.id, x, y) }
                if (f.moved) scene.drag(t.id, x, y)
            }
            t != null && t.holds -> Unit
            scene.scrolls && far > 14 -> { f.scrolling = true; scene.scroll(x - f.x0, y - f.y0) }
            t == null -> scene.rub(x, y)
        }
    }

    fun up(finger: Long, x: Float, y: Float) {
        val f = fingers.remove(finger) ?: return
        val t = f.target
        when {
            f.scrolling -> Unit
            t == null -> scene.touch(x, y, false)
            t.holds -> scene.hold(t.id, false)
            t.drags && f.moved -> scene.drop(t.id, x, y)
            // A small hand slips. Letting go near the button still counts.
            t.box.grow(36f).holds(x, y) -> activate(t.id)
        }
    }

    fun cancel() {
        fingers.values.forEach { f -> f.target?.let { if (it.holds) scene.hold(it.id, false) else if (f.moved) scene.drop(it.id, f.x, f.y) } }
        fingers.clear()
    }

    /** True when there was somewhere to go back to. */
    fun back(): Boolean = next != null || scene.back()

    private companion object {
        val SCRAPS = arrayOf(poly(-6f, -4f, 6f, -5f, 5f, 4f, -5f, 5f, round = 1f), poly(0f, -7f, 6f, 5f, -6f, 5f, round = 1f), poly(-9f, -2f, 9f, -2f, 9f, 2f, -9f, 2f, round = 1f))
    }
}
