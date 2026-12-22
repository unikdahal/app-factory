package com.inkfernstudio.truckhousebuilder.play

import com.inkfernstudio.truckhousebuilder.art.*
import com.inkfernstudio.truckhousebuilder.logic.*
import com.inkfernstudio.truckhousebuilder.paper.*
import kotlin.math.floor
import kotlin.math.sin

val NIGHT_FILM = rgb(0x7480B8)
val DESK = rgb(0xC08F5C)

fun page(w: Float, h: Float) = card(-6f, -6f, w + 12, h + 12, 0f, 0f)

/** The sheet of sky at the back, with a night sky over it as it gets dark. */
fun Pen.sky(land: Land, w: Float, h: Float, dusk: Float, time: Float, calm: Boolean) {
    sprite(listOf("sky", land.skyTop, w, h), Box(0f, 0f, w, h)) {
        val s = page(w, h)
        wash(s, land.skyTop, land.skyLow)
        grain(s, 0.5f)
    }
    sprite(listOf("night", w, h), Box(0f, 0f, w, h), dusk) {
        val s = page(w, h)
        wash(s, rgb(0x4E5EA8), rgb(0x9C8FC4))
        grain(s, 0.5f)
    }
}

/** Paper stars on strings. Comes after the night film, so they shine. */
fun Pen.stars(w: Float, h: Float, dusk: Float, time: Float, calm: Boolean) {
    if (dusk > 0.02f) for (i in 0..6) {
        val x = w * (0.06f + i * 0.147f)
        val y = h * (0.08f + 0.17f * ((i * 5) % 7) / 7f) - (1 - ease(dusk)) * h * 0.45f
        val sway = if (calm) 0f else sin(time * 0.9f + i) * 3
        at(x, 0f, sway * 0.4f) {
            line(open(0f, -10f, 0f, y), 0x40EFE0C2, 1.2f)
            at(0f, y) { sprite("star${i % 2}", boxAt(0f, 0f, 40f, 40f)) { paper(star(0f, 0f, if (i % 2 == 0) 12f else 9f), rgb(0xFFF0B8), 0.8f) } }
        }
    }
}

/** The sun hangs from a string. Pulling the bead brings down the moon. */
fun Pen.sunAndMoon(x: Float, y: Float, r: Float, dusk: Float, time: Float, calm: Boolean, push: Float) {
    val away = y + r * 3
    for (moon in 0..1) {
        val gone = ease(if (moon == 0) dusk else 1 - dusk)
        if (gone > 0.98f) continue
        val sway = if (calm) 0f else sin(time * 1.1f + moon) * 2.4f
        at(x, -20f, sway) {
            val cy = y + 20 - gone * away + push * 9
            string(open(0f, 0f, 0f, cy - r * 0.9f), 2f)
            string(open(0f, cy + r, 0f, cy + r * 1.75f), 2f)
            at(0f, cy) {
                if (moon == 1) glow(0f, 0f, r * 3.2f, alpha(rgb(0xBFC8FF), 0.4f * dusk))
                sprite(Triple("sun", moon, r), boxAt(0f, 0f, r * 3.6f, r * 3.6f)) { if (moon == 0) sunFace(r) else moonFace(r * 1.05f) }
                at(0f, r * 1.95f) { sprite("bead$r", boxAt(0f, 0f, 26f, 26f)) { paper(disc(0f, 0f, 8f), Tint.tomato, 0.8f); fill(disc(-2.4f, -2.8f, 2.4f), 0x99FFFFFF.toInt()) } }
            }
        }
    }
}

fun Pen.clouds(w: Float, y: Float, time: Float, calm: Boolean, dusk: Float) {
    for (i in 0..2) {
        val span = w + 220
        val x = (w * (0.16f + i * 0.42f) + if (calm) 0f else time * (5 + i * 2)) % span - 110
        val cy = y + (i * 37 % 60)
        line(open(x, -10f, x, cy - 20), 0x66EFE0C2, 1.4f)
        at(x, cy) { sprite("cloud$i", Box(-66f, -44f, 66f, 26f), 1 - dusk * 0.35f) { cloud(i) } }
    }
}

/** A row of paper hills, one behind the other, that goes on for ever. */
fun Pen.hillRow(name: String, color: Int, cam: Float, w: Float, y: Float, wide: Float, tall: Float, seed: Int) {
    val step = wide * 0.62f
    var i = floor((cam - wide) / step).toInt()
    while (i * step - cam < w + wide * 0.2f) {
        val v = Math.floorMod(i, 4)
        at(i * step - cam, y) {
            sprite(listOf(name, v, color, wide, tall), Box(-12f, -tall * 1.12f, wide + 12, 14f)) {
                kept {
                    clip(card(-20f, -tall * 2, wide + 40, tall * 2 + 6, 0f, 0f))
                    val k = 0.82f + 0.16f * wobble(v.toFloat(), 4f, seed)
                    paper(smooth(0f, 40f, wide * 0.08f, -tall * 0.3f * k, wide * (0.32f + 0.05f * v), -tall * 1.12f * k, wide * 0.66f, -tall * 0.96f * k, wide * 0.94f, -tall * 0.28f * k, wide, 40f), if (v % 2 == 0) color else mix(color, Tint.white, 0.07f), 1.8f)
                }
            }
        }
        i++
    }
}

fun Pen.shadow(cx: Float, y: Float, rx: Float) = at(cx, y) { val r = rx.toInt().coerceAtLeast(4) * 0.92f; sprite("shadow$r", boxAt(0f, 0f, r * 2.4f, r * 0.5f)) { blur(disc(0f, 0f, r, r * 0.07f), 0x702A1406, 3f) } }

/** The paper hand, with the tip of its finger at a place. */
fun Pen.point(x: Float, y: Float, alpha: Float = 1f) = at(x, y + 30) { camera(0.76f); sprite("hand", Box(-40f, -52f, 44f, 48f), alpha) { hand() } }

/** The shadow under a truck that stands at 0, 0 in its own space. */
fun Pen.truckShadow(t: Truck, scale: Float, thin: Float = 1f) = when (t) {
    Truck.DIGGER -> shadow(122 * scale, GROUND * scale, 112 * scale * thin)
    Truck.ROLLER -> shadow(180 * scale, GROUND * scale, 150 * scale * thin)
    else -> shadow(168 * scale, GROUND * scale, 158 * scale * thin)
}

fun Pen.dim(w: Float, h: Float, dusk: Float) {
    if (dusk > 0.01f) film(page(w, h), mix(rgb(0xFFFFFF), NIGHT_FILM, dusk))
}

/** A brown desk made of two sheets of cardboard. */
fun Pen.desk(w: Float, h: Float, color: Int = DESK) = sprite(listOf("desk", w, h, color), Box(0f, 0f, w, h)) {
    val s = page(w, h)
    wash(s, tone(color, 1.12f), color)
    grain(s, 0.9f)
    var x = 5f
    while (x < w) { line(open(x, 0f, x, h), 0x0E3A1F0C, 2.4f); x += 9f }
}

/** Blue drawing paper with a white grid, taped to the desk. */
fun Pen.blueprint(b: Box) = at(b.left, b.top) {
    sprite(listOf("blue", b.width, b.height), Box(-14f, -14f, b.width + 14, b.height + 18)) {
        val s = card(0f, 0f, b.width, b.height, 4f)
        paper(s, rgb(0x2F6794), 1.6f)
        kept {
            clip(s)
            var x = 12f
            var i = 0
            while (x < maxOf(b.width, b.height)) {
                val c = if (i++ % 4 == 0) 0x30FFFFFF else 0x18FFFFFF
                line(open(x, 0f, x, b.height), c, 1.2f)
                line(open(0f, x, b.width, x), c, 1.2f)
                x += 18f
            }
        }
        tape(8f, 8f, 52f, 18f, -40f); tape(b.width - 8, 8f, 52f, 18f, 40f)
        tape(8f, b.height - 8, 52f, 18f, 40f); tape(b.width - 8, b.height - 8, 52f, 18f, -40f)
    }
}

/** The inside of a flat cardboard box, where loose pieces lie. */
fun Pen.tray(b: Box) = at(b.left, b.top) {
    sprite(listOf("tray", b.width, b.height), Box(-14f, -14f, b.width + 14, b.height + 20)) {
        val out = card(0f, 0f, b.width, b.height, 12f)
        board(out, Tint.kraft, 7f, 1.6f)
        val inn = card(9f, 9f, b.width - 18, b.height - 18, 8f)
        fill(inn, rgb(0x9C6D41))
        kept {
            clip(inn)
            at(0f, 5f) { line(inn, 0x59301400, 10f) }
            grain(inn, 0.9f)
        }
        line(inn, tone(Tint.kraft, 1.25f), 1.4f)
    }
}

/** A cardboard name plate with cut-out letters, hung on two strings. */
fun Pen.sign(cx: Float, y: Float, wide: Float, tall: Float, from: Float, draw: Pen.() -> Unit) {
    string(open(cx - wide * 0.36f, from, cx - wide * 0.36f, y + 8), 2.4f)
    string(open(cx + wide * 0.36f, from, cx + wide * 0.36f, y + 8), 2.4f)
    at(cx, y) {
        sprite(listOf("sign", wide, tall), Box(-wide / 2 - 10, -8f, wide / 2 + 14, tall + 22)) {
            board(card(-wide / 2, 0f, wide, tall, 8f), Tint.kraftLight, 6f, 1.6f)
            line(card(-wide / 2 + 7, 7f, wide - 14, tall - 14, 5f), tone(Tint.kraftLight, 0.8f), 1.6f, 6f, 5f)
            for (s in intArrayOf(-1, 1)) brass(s * wide * 0.36f, 9f, 4.5f)
        }
        draw()
    }
}

val PARTY = intArrayOf(Tint.tomato, Tint.sun, Tint.cobalt, Tint.leaf)
val INK = intArrayOf(Tint.ink)

fun name(t: Truck) = Word.valueOf(t.name)
fun name(h: House) = Word.valueOf(h.name)
fun name(d: Driver) = Word.valueOf(d.name)
fun name(d: Decor) = Word.valueOf(d.name)
fun name(b: Badge) = Word.valueOf(b.name)
