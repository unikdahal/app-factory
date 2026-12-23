package com.inkfernstudio.streettospace.art

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Where you live, and what you collect. The lawn is twenty by twenty, the house stands on its back half. */
object Homes {
    const val LAWN = 20f
    private val white = rgb(0xF8F6FF)
    private val red = rgb(0xF0553F)
    private val sun = rgb(0xFFC233)
    private val teal = rgb(0x1FA8A0)
    private val sky = rgb(0x4AA8F0)
    private val ink = rgb(0x3A3560)
    private val leaf = rgb(0x45B36B)
    private val wood = rgb(0xB57B4A)
    private val glass = rgb(0x9FD8F2)
    private val cream = rgb(0xFFF1D6)

    fun lawn(home: Int) = when (home) { 0, 1 -> rgb(0xB9DD8A); 2 -> rgb(0xA8DA7C); 3 -> rgb(0xCFD3E6); 4 -> rgb(0x9AD673); 5 -> rgb(0xF7E3A8); 6 -> rgb(0xD5D7E6); else -> rgb(0xF6F0FF) }

    fun ground(i: Iso, home: Int) = with(i) {
        val g = lawn(home); val s = if (home == 5) rgb(0x2F8FC8) else if (home >= 6) rgb(0x9A9BB8) else rgb(0x9C6B43)
        if (home == 7) { for (n in 0..8) { val a = PI * n / 8; ball(white, 10f + (cos(a) * 12).toFloat(), 10f + (cos(PI / 2 + a) * -1 * 9).toFloat() + 4f, -2.4f, 3.4f) }; for (n in 0..5) ball(white, 2f + n * 3.6f, 20.5f, -2f, 2.6f); for (n in 0..5) ball(white, 20.5f, 2f + n * 3.6f, -2f, 2.6f) }
        else { World.rocks(this, s, -1f, 21f, 7f); box(s, -1f, -1f, -2.4f, 22f, 22f, 1.9f) }
        box(g.dark(.06f), -1f, -1f, -.5f, 22f, 22f, .5f, g)
        if (home == 5) { disc(rgb(0x5CB8E8), 15f, 4.6f, .03f, 3f) }
        flat(if (home < 3) rgb(0xD9BE94) else g.light(.4f), 9f, 11f, 11f, 21f, .02f)
    }

    fun house(i: Iso, home: Int) = with(i) { when (home) {
        0 -> { val t = at(3.4f, 2.4f).sized(1.35f); t.tentOnly() }
        1 -> { shadow(5f, 3f, 9f, 7f, 7f); box(rgb(0xD98D6A), 5f, 3f, 0f, 9f, 7f, 7f); windows(5f, 3f, .3f, 9f, 7f, 6.6f, 4, 3, seed = 3); gable(rgb(0x6A5A8C), 5f, 3f, 7f, 9f, 7f, 2.6f); wallY(teal, 10.03f, 9f, 10.6f, 0f, 2.4f); pane(rgb(0xFFE48A), 0) { c -> raw(c, 6f, 10.04f, 5.2f, 7.4f, 10.04f, 5.2f, 7.4f, 10.04f, 6.5f, 6f, 10.04f, 6.5f) } }
        2 -> { for (n in 0..2) { val x = 3f + n * 4.4f; shadow(x, 3f, 4.4f, 7f, 6f); box(listOf(rgb(0x8FBCE8), rgb(0xF0785F), rgb(0xFFD98A))[n], x, 3f, 0f, 4.4f, 7f, 6f); windows(x, 3f, 2.4f, 4.4f, 7f, 3.4f, 2, 1, seed = n); gable(rgb(0x4A5A8C), x, 3f, 6f, 4.4f, 7f, 2.6f, .1f); wallY(ink, 10.03f, x + .5f, x + 1.7f, 0f, 2.2f) }; box(wood, 8.9f, 5f, 8f, 1f, 1f, 2f); flag(sun, 9.6f, 10f, 2.4f, 2f, 1.3f) }
        3 -> { shadow(5f, 3f, 8f, 7f, 14f); box(rgb(0x5B7BE0), 5f, 3f, 0f, 8f, 7f, 14f); windows(5f, 3f, .6f, 8f, 7f, 13f, 5, 7, seed = 2); for (n in 0..3) box(white, 5.6f + n % 2 * 3.6f, 10f, 2.2f + n * 2.8f, 2.8f, .9f, .5f); box(white, 4.7f, 2.7f, 14f, 8.6f, 7.6f, .5f); box(rgb(0xBFE6F7), 6.4f, 4f, 14.5f, 5f, 4f, 2f, rgb(0xE8F6FF)); }
        4 -> { shadow(3f, 3f, 14f, 6f, 6f); box(cream, 3f, 3f, 0f, 14f, 6f, 5f); windows(3f, 3f, .5f, 14f, 6f, 4.2f, 7, 2, seed = 5); gable(rgb(0xD9694F), 3f, 3f, 5f, 14f, 6f, 2.8f); box(cream, 7.6f, 7f, 0f, 4.8f, 3f, 5.6f); face(cream.light(.3f), 7.6f, 10f, 5.6f, 12.4f, 10f, 5.6f, 10f, 10f, 7.8f); for (n in 0..3) drum(white, 8f + n * 1.35f, 10.4f, 0f, .26f, 5f); wallY(ink, 10.03f, 9.2f, 10.8f, 0f, 2.8f); drum(rgb(0xC9CCDC), 10f, 14.5f, 0f, 1.6f, .5f); disc(sky, 10f, 14.5f, .55f, 1.3f); drum(white, 10f, 14.5f, .5f, .3f, 1.4f) }
        5 -> { drum(rgb(0xB9A98A), 8f, 6f, 0f, 5f, 1f, leaf); shadow(5f, 3f, 6f, 6f, 6f); box(white, 4.6f, 3f, 1f, 7f, 6f, 3f); box(rgb(0xBFE6F7), 5f, 9f, 1.4f, 6.2f, .1f, 2.2f); box(white, 5.4f, 3.4f, 4f, 5f, 4.6f, 2.6f); windows(5.4f, 3.4f, 4.2f, 5f, 4.6f, 2.2f, 3, 1, seed = 1); box(teal, 5f, 3f, 6.6f, 5.8f, 5.4f, .4f); for ((x, y) in listOf(3f to 9.6f, 13.4f to 8f, 16.6f to 9f)) palm(this, x, y); box(wood, 13.6f, 1.4f, .1f, 1f, 3f, .2f) }
        6 -> { dome(rgb(0xBFE6F7), 8f, 7f, 0f, 5.2f); box(rgb(0xFF7F66), 6f, 5f, 1f, 4f, 4f, 2.6f); dome(rgb(0xFFC233), 14.4f, 4.4f, 0f, 2.8f); dome(white, 3f, 13f, 0f, 2.4f); box(white, 7f, 11.6f, 0f, 2.4f, 2.4f, 2f); wallY(ink, 14.03f, 7.6f, 8.8f, 0f, 1.6f); rod(white, .3f, 15f, 4f, 3f, 15f, 4f, 7f); disc(white, 15f, 4f, 7.2f, 1.2f) }
        else -> { shadow(3f, 2f, 14f, 8f, 8f); box(white, 3f, 3f, 0f, 14f, 7f, 5f); windows(3f, 3f, .5f, 14f, 7f, 4f, 7, 2, rgb(0xFFD98A), 5); box(sun, 2.8f, 2.8f, 5f, 14.4f, 7.4f, .5f)
            for ((x, y, h) in listOf(Triple(4f, 9f, 8f), Triple(16f, 9f, 8f), Triple(7f, 5f, 11f), Triple(13f, 5f, 11f))) { drum(white, x, y, 0f, 1.3f, h); cone(rgb(0xFF8FB4), x, y, h, 1.7f, 3.2f); ball(sun, x, y, h + 3.3f, .3f) }; drum(white, 10f, 6f, 5f, 2.4f, 7f); dome(sun, 10f, 6f, 12f, 2.5f); rod(sun, .24f, 10f, 6f, 14.6f, 10f, 6f, 17f); World.star(pen, sun, sx(10f, 6f), sy(10f, 6f, 17.4f), 1.1f * k); wallY(rgb(0xFF8FB4), 10.03f, 8.8f, 11.2f, 0f, 3.4f) }
    } }
    private fun Iso.tentOnly() { val c = rgb(0xFFB03A); tree(-1f, .4f, 1.3f); tree(9f, .6f, 1f); shadow(1f, 1f, 6f, 5f, 3f); face(c.dark(.2f), 7f, 1f, 0f, 7f, 6f, 0f, 7f, 3.5f, 4f); face(c, 1f, 6f, 0f, 7f, 6f, 0f, 7f, 3.5f, 4f, 1f, 3.5f, 4f); face(c.light(.25f), 3.4f, 6f, 0f, 4.6f, 6f, 0f, 4.6f, 3.5f, 4f, 3.4f, 3.5f, 4f); face(ink, 7.03f, 2.6f, 0f, 7.03f, 4.4f, 0f, 7.03f, 3.5f, 2.8f); box(wood, 8.4f, 5f, 0f, 1.4f, 1.2f, .7f) }
    private fun palm(i: Iso, x: Float, y: Float) = with(i) { rod(rgb(0x9C6B43), .36f, x, y, 0f, x + .4f, y, 4f); val cx = sx(x + .4f, y); val cy = sy(x + .4f, y, 4f); for (n in 0..6) { val a = n * PI * 2 / 7 + .3; pen.poly(tone(leaf.light(n % 2 * .15f)), cx, cy, cx + (cos(a - .3) * 1.3 * k).toFloat(), cy + (sin(a - .3) * .8 * k).toFloat(), cx + (cos(a) * 2.5 * k).toFloat(), cy + (sin(a) * 1.3 * k).toFloat() + .6f * k) } }

    /** Where each treasure stands around the house. */
    val spots = listOf(6f to 13f, 13f to 12.6f, 17.6f to 12.4f, 5f to 17.4f, 13.4f to 16.4f, 17.6f to 16.4f, 2f to 9f, 18.4f to 8f, 1.6f to 13.4f, 12.4f to 19.4f, 18f to 19.6f, 7.6f to 19.6f, 8f to 16f, 16f to 14.4f)

    /** One treasure, standing on its spot, about three units wide. */
    fun treasure(i: Iso, id: Int, x: Float, y: Float) = with(i) {
        val cx = sx(x, y); val cy = sy(x, y, 0f)
        fun o(c: Int, a: Float, b: Float, w: Float, h: Float) = pen.oval(tone(c), cx + a * k, cy + b * k, w * k, h * k)
        fun l(c: Int, w: Float, vararg v: Float) = pen.line(tone(c), w * k, *FloatArray(v.size) { if (it % 2 == 0) cx + v[it] * k else cy + v[it] * k })
        fun s(c: Int, vararg v: Float) = pen.poly(tone(c), *FloatArray(v.size) { if (it % 2 == 0) cx + v[it] * k else cy + v[it] * k })
        fun b(c: Int, vararg v: Float) = pen.blob(tone(c), *FloatArray(v.size) { if (it % 2 == 0) cx + v[it] * k else cy + v[it] * k })
        o(rgb(0x1B1440).alpha(.18f), .2f, 0f, 1.5f, .5f)
        when (id) {
            0 -> { for (d in listOf(-.95f, .95f)) { Faces.ring(pen, tone(ink), cx + d * k, cy - .7f * k, .62f * k, .14f * k) }; l(red, .18f, -.95f, -.7f, -.35f, -1.6f, .65f, -1.6f, .95f, -.7f, .1f, -.7f, -.35f, -1.6f); l(ink, .14f, -.55f, -1.9f, -.15f, -1.9f); l(ink, .14f, .65f, -1.6f, .6f, -2.1f, .95f, -2.2f) }
            1 -> { box(wood, x - 1f, y - .8f, 0f, 2f, 1.6f, 1.1f); disc(ink, x, y, 1.15f, .6f); disc(red, x, y, 1.16f, .2f); l(sun, .16f, .4f, -1.2f, .9f, -2f); s(sun, .5f, -2f, 1.4f, -3f, 1.9f, -2.2f, .9f, -1.7f) }
            2 -> { for (d in listOf(-.8f, .1f, .9f)) l(wood, .16f, 0f, -1.8f, d, 0f); l(sun.dark(.15f), .55f, -1f, -1.5f, .8f, -2.5f); l(sun, .7f, .6f, -2.4f, 1.2f, -2.74f) }
            3 -> with(Models) { car(x - 1.4f, y - .7f, rgb(0xFFC233), true, 1.25f) }
            4 -> { box(ink, x - 1.2f, y - 1f, .8f, 2.4f, 2f, .5f); for (d in listOf(-1f to .8f, 1f to .8f, 1f to -.8f)) rod(ink, .16f, x + d.first, y + d.second, 0f, x + d.first, y + d.second, .8f); face(white, x - 1.1f, y + 1.02f, .95f, x + 1.1f, y + 1.02f, .95f, x + 1.1f, y + 1.02f, 1.2f, x - 1.1f, y + 1.02f, 1.2f); face(rgb(0x5A5488), x - 1.2f, y - 1f, 1.3f, x + 1.2f, y - 1f, 1.3f, x + 1.1f, y - 1.6f, 3f, x - 1.3f, y - 1.6f, 3f) }
            5 -> { val c = rgb(0x8E4A2C); for (d in listOf(-.7f, -.4f, .5f, .8f)) l(c.dark(.2f), .2f, d, -1f, d - .05f, 0f); b(c, -1f, -1.2f, -.7f, -1.75f, .6f, -1.7f, 1f, -1.3f, .7f, -.85f, -.7f, -.85f); b(c, .5f, -1.6f, 1f, -2.6f, 1.5f, -2.9f, 1.9f, -2.3f, 1.4f, -2.2f, 1.1f, -1.3f); l(ink, .22f, .6f, -1.9f, 1.1f, -2.8f); l(ink, .24f, -1f, -1.5f, -1.3f, -.7f); o(white, 1.45f, -2.55f, .09f, .09f) }
            6 -> { val q = -2.2f; for (n in 0..4) { val w = 1.7f - n * .42f; o(if (n % 2 == 0) red else sun, 0f, q - 2.2f, w.coerceAtLeast(.1f), 1.95f) }; l(ink, .07f, -.8f, q - .7f, -.35f, q + .4f); l(ink, .07f, .8f, q - .7f, .35f, q + .4f); pen.round(tone(wood), cx - .45f * k, cy + (q + .35f) * k, cx + .45f * k, cy + (q + 1f) * k, .1f * k) }
            7 -> { s(red, -1.5f, -.7f, 1.6f, -.7f, 1f, .1f, -1f, .1f); s(white, -1.5f, -.8f, 1.6f, -.8f, 1.5f, -.6f, -1.4f, -.6f); l(wood, .14f, 0f, -.7f, 0f, -3.6f); s(white, .1f, -3.5f, 1.3f, -1f, .1f, -1f); s(sky, -.1f, -3.2f, -1.1f, -1f, -.1f, -1f) }
            8 -> { val c = rgb(0xF3E8CC); l(c, .3f, -1.4f, -1f, -.4f, -1.6f, .6f, -1.5f, 1.3f, -2.6f); for (n in 0..3) l(c, .16f, -.5f + n * .3f, -1.5f, -.6f + n * .3f, -.8f); l(c, .22f, -.3f, -1.4f, -.4f, 0f); l(c, .22f, .5f, -1.4f, .6f, 0f); b(c, 1f, -2.9f, 1.5f, -3.2f, 2.3f, -2.7f, 2.2f, -2.4f, 1.2f, -2.4f); o(ink, 1.45f, -2.8f, .12f, .12f) }
            9 -> Models.plane(this, x, y, .4f, white, rgb(0x7B4BC4), .8f)
            10 -> { b(sun, -1.6f, -1f, -1f, -1.6f, .8f, -1.6f, 1.6f, -1f, .8f, -.3f, -1f, -.3f); s(sun.dark(.1f), -.4f, -1.5f, -.3f, -2.2f, .5f, -2.2f, .6f, -1.5f); l(ink, .14f, .3f, -2.2f, .3f, -2.8f, .7f, -2.8f); for (d in listOf(-.8f, 0f, .8f)) { o(ink, d, -.95f, .27f, .27f); o(glass, d, -.95f, .18f, .18f) }; l(red, .2f, -1.7f, -1.4f, -1.7f, -.5f) }
            11 -> { box(white, x - 1.2f, y - .8f, .6f, 2.4f, 1.6f, .5f); box(sun, x - .3f, y - .5f, 1.1f, .8f, 1f, .7f); for (d in listOf(-.9f, .8f)) { val a = sx(x + d, y + .9f); val e = sy(x + d, y + .9f, .45f); pen.oval(tone(ink), a, e, .45f * k, .45f * k); pen.oval(tone(rgb(0xC9CCDC)), a, e, .2f * k, .2f * k) }; rod(ink, .08f, x - 1f, y, 1.1f, x - 1f, y, 2.6f); disc(red, x - 1f, y, 2.7f, .4f) }
            12 -> { box(rgb(0x8FD0E0), x - .6f, y - .5f, .5f, 1.2f, 1f, 1.5f); box(rgb(0xBFE6F7), x - .5f, y - .4f, 2.1f, 1f, .8f, .8f); wallY(ink, y + .42f, x - .38f, x + .38f, 2.3f, 2.7f); for (d in listOf(-.18f, .18f)) { val a = sx(x + d, y + .44f); pen.oval(sun, a, sy(x + d, y + .44f, 2.5f), .09f * k, .11f * k) }; l(ink, .12f, 0f, -2.9f, 0f, -3.4f); o(red, 0f, -3.5f, .16f, .16f); l(ink, .24f, -.3f, -.5f, -.3f, 0f); l(ink, .24f, .4f, -.5f, .4f, 0f); s(red, -.3f, -1.75f, .0f, -1.6f, -.3f, -1.4f) }
            else -> { val q = -2.4f; pen.glow(rgb(0xFF8FB4).alpha(.5f), cx, cy + q * k, 2.4f * k); l(sun, .2f, -1.7f, q + .5f, 0f, q + .2f, 1.7f, q - .5f); o(rgb(0xD96A9A), 0f, q, 1.1f, 1.1f); o(rgb(0xFF8FB4), -.12f, q - .12f, .94f, .94f); o(rgb(0xFFD0DE), -.36f, q - .4f, .34f, .3f); l(sun, .2f, -1.7f, q + .5f, -.4f, q + .5f, 1.7f, q - .5f) }
        }
    }
}
