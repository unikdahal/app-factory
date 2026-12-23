package com.inkfernstudio.streettospace.art

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Everything that stands on a plot. A plot is ten by ten. [s] is how far the business has grown, from 0 to 4. */
object Models {
    private val cream = rgb(0xFFF1D6)
    private val white = rgb(0xF8F6FF)
    private val red = rgb(0xF0553F)
    private val coral = rgb(0xFF7F66)
    private val sun = rgb(0xFFC233)
    private val leaf = rgb(0x45B36B)
    private val teal = rgb(0x1FA8A0)
    private val sky = rgb(0x4AA8F0)
    private val blue = rgb(0x3566D6)
    private val plum = rgb(0x7B4BC4)
    private val pink = rgb(0xFF8FB4)
    private val brick = rgb(0xC9583F)
    private val wood = rgb(0xB57B4A)
    private val steel = rgb(0xA9B4CC)
    private val ink = rgb(0x3A3560)
    private val glass = rgb(0x9FD8F2)
    private val grey = rgb(0xC9CCDC)

    fun grown(level: Int) = when { level < 10 -> 0; level < 25 -> 1; level < 50 -> 2; level < 100 -> 3; else -> 4 }

    private fun Iso.house(c: Int, x: Float, y: Float, w: Float, d: Float, h: Float, across: Int = 3, rows: Int = 1, seed: Int = 1) {
        shadow(x, y, w, d, h)
        box(c, x, y, 0f, w, d, h)
        if (rows > 0) windows(x, y, .2f, w, d, h - .2f, across, rows, seed = seed)
    }
    private fun Iso.door(c: Int, y: Float, x: Float, w: Float = 1.2f, h: Float = 1.9f) = wallY(c, y + .02f, x, x + w, 0f, h)
    private fun Iso.rim(c: Int, x: Float, y: Float, z: Float, w: Float, d: Float, h: Float = .4f, o: Float = .2f) = box(c, x - o, y - o, z, w + 2 * o, d + 2 * o, h)
    private fun Iso.wheel(x: Float, y: Float, r: Float, z: Float = r) {
        val cx = sx(x, y); val cy = sy(x, y, z)
        pen.oval(tone(ink), cx, cy, r * k, r * k); pen.oval(tone(cream), cx, cy, r * .55f * k, r * .55f * k); pen.oval(tone(ink), cx, cy, r * .2f * k, r * .2f * k)
    }
    internal fun Iso.car(x: Float, y: Float, c: Int, alongX: Boolean = true, s: Float = 1f) {
        val l = 2.3f * s; val w = 1.15f * s
        val a = if (alongX) l else w; val b = if (alongX) w else l
        val q = rgb(0x1B1440).alpha(.18f)
        raw(q, x - .1f, y - .1f, 0f, x + a + .3f, y - .1f, 0f, x + a + .3f, y + b + .1f, 0f, x - .1f, y + b + .1f, 0f)
        box(c, x, y, .22f * s, a, b, .55f * s)
        if (alongX) box(rgb(0xBFE6F7), x + .5f * s, y + .1f * s, .77f * s, a - .95f * s, b - .2f * s, .45f * s, c.light(.2f)) else box(rgb(0xBFE6F7), x + .1f * s, y + .5f * s, .77f * s, a - .2f * s, b - .95f * s, .45f * s, c.light(.2f))
        val r = .24f * s
        for (i in listOf(.2f, .78f)) { val cx = if (alongX) sx(x + a * i, y + b) else sx(x + a, y + b * i); val cy = if (alongX) sy(x + a * i, y + b, r) else sy(x + a, y + b * i, r); pen.oval(tone(rgb(0x2A2547)), cx, cy, r * k, r * k * 1.1f) }
        if (night > .3f) { if (alongX) pen.glow(rgb(0xFFF1B0).alpha(.6f), sx(x + a + .2f, y + b / 2), sy(x + a + .2f, y + b / 2, .4f), k * 1.1f) else pen.glow(rgb(0xFFF1B0).alpha(.6f), sx(x + a / 2, y + b + .2f), sy(x + a / 2, y + b + .2f, .4f), k * 1.1f) }
    }
    private fun Iso.crate(x: Float, y: Float, c: Int, z: Float = 0f) { box(wood, x, y, z, 1.2f, 1.2f, .7f, wood.dark(.25f)); for (i in 0..1) for (j in 0..1) ball(c, x + .35f + i * .5f, y + .35f + j * .5f, z + .85f, .3f) }

    fun ground(place: Int) = when (place) { 0 -> rgb(0xF6DDB8); 1 -> rgb(0xA8DA7C); 2 -> rgb(0xCFD3E6); 3 -> rgb(0xE6D27A); 4 -> rgb(0x8ED8B0); 5 -> rgb(0xD5D7E6); else -> rgb(0x7666B8) }

    /** A plot that waits for its buyer. */
    fun lot(i: Iso, place: Int, open: Boolean) = with(i) {
        val g = ground(place)
        flat(g.dark(.10f), .6f, .6f, 9.4f, 9.4f)
        flat(g.dark(.04f), 1f, 1f, 9f, 9f)
        val c = if (open) sun else grey
        for (n in 0..4) { val a = 1f + n * 2f; for ((x, y) in listOf(a to 1f, 1f to a, a to 9f, 9f to a)) rod(c.dark(.2f), .2f, x, y, 0f, x, y, .9f) }
        rod(c, .14f, 1f, 9f, .7f, 9f, 9f, .7f); rod(c, .14f, 9f, 1f, .7f, 9f, 9f, .7f); rod(c, .14f, 1f, 1f, .7f, 9f, 1f, .7f); rod(c, .14f, 1f, 1f, .7f, 1f, 9f, .7f)
        if (open) { rod(wood, .3f, 5f, 5f, 0f, 5f, 5f, 2.4f); wallX(sun.dark(.3f), 6.9f, 5f, 5.2f, 1.9f, 3.7f); wallY(sun, 5.2f, 3.1f, 6.9f, 1.9f, 3.7f); wallY(ink, 5.22f, 3.7f, 6.3f, 2.95f, 3.2f); wallY(ink, 5.22f, 4.1f, 5.9f, 2.4f, 2.62f) }
        else { ball(g.dark(.18f), 3.2f, 4f, .1f, .5f); ball(g.dark(.14f), 6.4f, 6.8f, .1f, .7f) }
    }

    fun business(i: Iso, id: Int, s: Int) = with(i) { when (id) {
        0 -> { // fruit cart
            if (s >= 2) { house(cream, 1.2f, 1f, 7.6f, 3.2f, 3.2f, 3, 1); gable(leaf, 1.2f, 1f, 3.2f, 7.6f, 3.2f, 1.7f) }
            if (s >= 1) { crate(1.4f, 6.8f, sun); crate(7.6f, 4.9f, leaf) }
            if (s >= 3) { crate(1.2f, 5.2f, plum); crate(7.9f, 6.6f, coral); lamp(9f, 9f) }
            shadow(3f, 5f, 4.2f, 2.4f, 2f)
            box(wood, 3f, 5f, .8f, 4.2f, 2.4f, .9f, wood.dark(.3f))
            for (a in 0..4) for (b in 0..2) ball(listOf(red, sun, leaf, coral, plum)[(a + b) % 5], 3.5f + a * .8f, 5.4f + b * .75f, 1.95f, .42f)
            wheel(3.9f, 7.5f, .72f); wheel(6.5f, 7.5f, .72f)
            rod(wood.dark(.2f), .2f, 3.1f, 5.1f, 1.7f, 3.1f, 5.1f, 4.4f); rod(wood.dark(.2f), .2f, 7.1f, 5.1f, 1.7f, 7.1f, 5.1f, 4.4f); rod(wood.dark(.2f), .2f, 7.1f, 7.3f, 1.7f, 7.1f, 7.3f, 4.1f); rod(wood.dark(.2f), .2f, 3.1f, 7.3f, 1.7f, 3.1f, 7.3f, 4.1f)
            awning(red, cream, 5.9f, 2.7f, 7.5f, 5f, 1.9f, 6); face(red.light(.2f), 2.7f, 4.8f, 4.5f, 7.5f, 4.8f, 4.5f, 7.5f, 5.9f, 5f, 2.7f, 5.9f, 5f)
            if (s >= 4) flag(sun, 5f, 5.9f, 5f)
        }
        1 -> { // bike repair
            val h = 3.4f + if (s >= 2) 2.4f else 0f
            house(teal, 1.4f, 1.4f, 7f, 5f, h, 2, if (s >= 2) 2 else 1); rim(white, 1.4f, 1.4f, h, 7f, 5f)
            wallY(ink, 6.43f, 2f, 5f, 0f, 2.4f); for (n in 0..3) wallY(steel, 6.45f, 2f, 5f, .3f + n * .55f, .5f + n * .55f)
            awning(sun, white, 6.4f, 5.4f, 8.4f, 3f, .9f, 4)
            for (n in 0..min(s + 1, 3)) { val x = 2f + n * 1.7f; wheel(x, 8.3f, .5f); wheel(x + 1f, 8.3f, .5f); rod(listOf(red, blue, sun, plum)[n], .16f, x, 8.3f, .5f, x + .35f, 8.3f, 1.2f, x + .9f, 8.3f, 1.15f, x + 1f, 8.3f, .5f) }
            wheel(4.9f, 4f, 1.3f, h + 1.7f); if (s >= 4) flag(coral, 8f, 2f, h)
        }
        2 -> { // bakery
            val h = 3.2f + min(s, 3) * .8f
            house(rgb(0xF7B267), 1.4f, 1.6f, 7f, 5.4f, h, 3, if (s >= 2) 2 else 1, 3); gable(brick, 1.4f, 1.6f, h, 7f, 5.4f, 2.4f)
            box(brick.dark(.1f), 6.6f, 2.4f, h + .8f, .9f, .9f, 2.6f)
            door(wood.dark(.25f), 7f, 6.3f); wallY(glass, 7.02f, 2f, 5.6f, .7f, 2.1f)
            awning(pink, cream, 7f, 1.6f, 5.9f, 3f)
            for (n in 0..s) ball(rgb(0xE8A04C), 1.9f + n * .8f, 7.7f, .7f, .33f)
            if (s >= 1) { rod(ink, .14f, 4.9f, 7.2f, h + .5f, 4.9f, 7.2f, h + 1.4f); ball(rgb(0xE8A04C), 4.4f, 7.2f, h + 1.9f, .75f); ball(rgb(0xD98D3A), 5.3f, 7.2f, h + 1.9f, .7f) }
            if (s >= 3) { lamp(8.8f, 8.6f); tree(1.3f, 8.8f, .7f) }
        }
        3 -> { // barber
            val h = 3.6f + min(s, 3) * 1f
            house(white, 1.6f, 1.6f, 6.6f, 5.6f, h, 3, 1 + min(s, 3) / 2, 5); rim(blue, 1.6f, 1.6f, h, 6.6f, 5.6f, .6f)
            door(blue, 7.2f, 2.2f); wallY(glass, 7.22f, 4f, 7.6f, .6f, 2.2f); awning(blue, white, 7.2f, 3.6f, 8f, 3.2f)
            val x = 1.3f; drum(steel, x, 7.8f, 0f, .4f, .4f); drum(white, x, 7.8f, .4f, .32f, 2.6f); for (n in 0..3) rod(if (n % 2 == 0) red else blue, .22f, x - .1f, 8.1f, .7f + n * .6f, x + .3f, 7.9f, 1.1f + n * .6f); ball(sun, x, 7.8f, 3.3f, .4f)
            if (s >= 2) sign(red, white, 7f, 2.4f, 7.4f, h + .6f)
            if (s >= 4) { ball(ink, 4.9f, 4.4f, h + 2.2f, 1.3f); ball(rgb(0xF2B48A), 4.9f, 4.7f, h + 1.7f, 1.1f) }
        }
        4 -> { // corner shop
            val h = 3.4f + s * 1.1f
            house(rgb(0xE86FA0), 1.4f, 1.4f, 6.8f, 6.4f, h, 3, 1 + s / 2, 8); rim(cream, 1.4f, 1.4f, h, 6.8f, 6.4f)
            wallY(glass, 7.82f, 1.8f, 5f, .6f, 2.2f); door(ink, 7.8f, 5.7f); wallX(glass.dark(.1f), 8.22f, 2f, 6.6f, .6f, 2.2f)
            awning(leaf, white, 7.8f, 1.5f, 8.2f, 3.3f); awningX(leaf, white, 8.2f, 1.6f, 7.8f, 3.3f)
            crate(1.6f, 8.6f, red); if (s >= 1) crate(3.2f, 8.6f, sun)
            if (s >= 2) sign(sun, ink, 7.6f, 2f, 7.4f, h + .4f)
            if (s >= 4) flag(leaf, 2f, 2f, h, 3f)
        }
        5 -> { // farm
            for (r in 0..4) { flat(rgb(0x9C6B43), .8f, 6.1f + r * .75f, 9.2f, 6.5f + r * .75f, .05f); for (n in 0..(5 + s)) ball(if (r % 2 == 0) sun else leaf, 1.2f + n * .85f, 6.3f + r * .75f, .35f, .28f) }
            house(red, 1f, 1f, 5f, 4f, 3.2f, 2, 1, 2); gable(rgb(0x8E3B46), 1f, 1f, 3.2f, 5f, 4f, 2.2f); wallY(white, 5.02f, 2.6f, 4.2f, 0f, 2.2f); rod(red, .15f, 2.7f, 5.05f, .1f, 4.1f, 5.05f, 2.1f)
            if (s >= 1) { shadow(6.6f, 1.4f, 1.8f, 1.8f, 5f); drum(grey, 7.6f, 2.4f, 0f, 1f, 5f); dome(steel, 7.6f, 2.4f, 5f, 1f) }
            if (s >= 3) { drum(grey, 8.9f, 3.9f, 0f, .8f, 4f); dome(coral, 8.9f, 3.9f, 4f, .8f) }
            if (s >= 2) car(6.4f, 7.2f, leaf)
        }
        6 -> { // cinema
            val h = 5f + s * .8f
            house(plum, 1.2f, 1.2f, 7.4f, 6f, h, 4, 0); for (n in 0..2) { wallX(coral, 8.62f, 1.8f + n * 1.8f, 3.1f + n * 1.8f, 1.2f, 3.6f); wallX(cream, 8.64f, 2f + n * 1.8f, 2.9f + n * 1.8f, 1.5f, 2.6f) }; rim(sun, 1.2f, 1.2f, h, 7.4f, 6f)
            for (n in 0..4) door(if (n % 2 == 0) glass else ink, 7.2f, 2f + n * 1.2f, 1f, 2f)
            box(sun, 1.4f, 7.2f, 2.5f, 7f, 1.2f, 1.1f); wallY(white, 8.42f, 1.7f, 8.1f, 2.65f, 3.45f); for (n in 0..6) wallY(ink, 8.44f, 2f + n * .85f, 2.5f + n * .85f, 2.85f, 3.25f)
            for (n in 0..(1 + s)) { val x = 2f + n * 1.2f; ball(if (night > .3f) rgb(0xFFE9A8) else coral, x, 7.3f, 4.1f + h * .0f, .22f) }
            box(coral, 4.2f, 6.4f, 3.6f, 1.5f, 1f, h - 1.6f); for (n in 0..2) wallY(cream, 7.42f, 4.6f, 5.3f, 4f + n * (h - 2.4f) / 3, 4.5f + n * (h - 2.4f) / 3)
            if (s >= 2) { lamp(1f, 9.3f); lamp(9f, 9.3f) }
            if (s >= 4) ball(sun, 4.95f, 6.9f, h + 2.8f, .9f)
        }
        7 -> { // garage
            house(rgb(0xF2A541), 1f, 1.2f, 7.8f, 4.8f, 3.6f, 1, 0); rim(ink, 1f, 1.2f, 3.6f, 7.8f, 4.8f)
            for (n in 0..1) { wallY(ink, 6.02f, 1.6f + n * 3.6f, 4.6f + n * 3.6f, 0f, 2.7f); if (n > s) for (q in 0..3) wallY(steel, 6.04f, 1.6f + n * 3.6f, 4.6f + n * 3.6f, q * .68f, .5f + q * .68f) }
            car(2f, 6.4f, red, false); if (s >= 1) car(5.6f, 6.4f, sky, false)
            sign(white, red, 5.8f, 2.4f, 7.4f, 4f)
            if (s >= 2) { box(steel, 1.6f, 1.8f, 4f, 3f, 2.4f, 1.8f); windows(1.6f, 1.8f, 4f, 3f, 2.4f, 1.8f, 2, 1) }
            if (s >= 3) for (n in 0..2) { drum(ink, 9f, 7f + n * .1f, n * .45f, .55f, .4f, ink.light(.2f)) }
            if (s >= 4) { rod(ink, .3f, 7.5f, 3f, 4f, 7.5f, 3f, 6.5f); wheel(7.5f, 3f, 1.2f, 7.4f) }
        }
        8 -> { // supermarket
            val h = 3.6f + min(s, 2) * .6f
            house(white, .8f, .8f, 8.4f, 6.4f, h, 1, 0); wallY(leaf, 7.22f, .8f, 9.2f, h - 1.2f, h); wallX(leaf.dark(.2f), 9.22f, .8f, 7.2f, h - 1.2f, h)
            for (n in 0..4) pane(glass, n + 3) { c -> raw(c, 1.2f + n * 1.6f, 7.24f, .4f, 2.5f + n * 1.6f, 7.24f, .4f, 2.5f + n * 1.6f, 7.24f, 2.2f, 1.2f + n * 1.6f, 7.24f, 2.2f) }
            sign(sun, red, 6.9f, 2.4f, 7.6f, h, 1.7f)
            for (n in 0..min(s + 1, 3)) car(1f + (n % 3) * 2.8f, 8.2f, listOf(sky, coral, sun, plum)[n])
            if (s >= 3) { box(steel, 1.6f, 1.6f, h, 2f, 1.6f, .8f); box(steel, 4.4f, 1.6f, h, 2f, 1.6f, .8f) }
            if (s >= 4) { ball(red, 5f, 3.6f, h + 3f, 1.4f); rod(leaf, .3f, 5f, 3.6f, h + 4.3f, 5.3f, 3.4f, h + 5f) }
        }
        9 -> { // hotel
            val h = 5.5f + s * 1.5f
            house(rgb(0x5BB8C9), 1.6f, 1.4f, 6.6f, 5.4f, h, 4, 3 + s, 4); rim(cream, 1.6f, 1.4f, h, 6.6f, 5.4f, .5f)
            box(cream, 3f, 6.8f, 1.9f, 3.8f, 1.3f, .3f); drum(cream, 3.3f, 7.9f, 0f, .16f, 1.9f); drum(cream, 6.5f, 7.9f, 0f, .16f, 1.9f); wallY(ink, 6.82f, 4f, 5.8f, 0f, 1.8f); flat(red, 4f, 6.9f, 5.8f, 9.6f, .04f)
            sign(coral, white, 6.6f, 2.8f, 7f, h + .5f, 1.4f, 5); tree(1.6f, 8.4f, .8f); tree(8.4f, 8f, .8f)
            if (s >= 3) { disc(sky, 3.2f, 3f, h + .55f, 1.1f) }
        }
        10 -> { // taxis
            house(ink, 1f, 1f, 5.4f, 3.6f, 3.4f + min(s, 2), 3, 1 + min(s, 2) / 2, 9); rim(sun, 1f, 1f, 3.4f + min(s, 2), 5.4f, 3.6f)
            sign(sun, ink, 4.4f, 1.6f, 5.8f, 3.8f + min(s, 2), 1.3f)
            for (n in 0..min(4, s + 1)) { val x = 1f + (n % 3) * 2.8f; val y = 5.6f + (n / 3) * 2.1f; car(x, y, sun, true, 1.05f); box(white, x + 1f, y + .4f, 1.3f, .5f, .4f, .28f) }
            if (s >= 3) { drum(steel, 8f, 2.6f, 0f, .2f, 5f); ball(sun, 8f, 2.6f, 5.4f, .7f) }
        }
        11 -> { // tv
            val h = 4.5f + s * .9f
            house(rgb(0xE85D75), 1f, 1.4f, 6f, 5.6f, h, 3, 2 + s / 2, 6); rim(white, 1f, 1.4f, h, 6f, 5.6f)
            wallY(ink, 7.04f, 1.8f, 6.2f, h - 2.4f, h - .4f); pane(sky, 1) { c -> raw(c, 2f, 7.06f, h - 2.2f, 6f, 7.06f, h - 2.2f, 6f, 7.06f, h - .6f, 2f, 7.06f, h - .6f) }
            for (n in 0..3) rod(if (n % 2 == 0) red else white, .3f, 8.2f, 3f, n * (1.6f + s * .3f), 8.2f, 3f, (n + 1) * (1.6f + s * .3f)); rod(steel, .1f, 7.2f, 3f, 0f, 8.2f, 3f, 5f, 9.2f, 3f, 0f); ball(red, 8.2f, 3f, 6.6f + s * 1.2f, .3f)
            for (n in 0..min(s, 2)) { val x = 2.4f + n * 1.9f; rod(steel, .2f, x, 3.4f, h, x, 3.4f, h + 1f); disc(white, x, 3.4f, h + 1.3f, .8f); disc(grey, x, 3.4f, h + 1.4f, .5f) }
            if (s >= 2) car(6.4f, 8f, white)
        }
        12 -> { // hospital
            val h = 4.8f + s * 1f
            house(white, 1f, 1f, 5f, 5.4f, h, 3, 3 + s / 2, 2); house(white, 6f, 2.4f, 3f, 4.6f, 3f, 2, 1, 5); rim(teal, 1f, 1f, h, 5f, 5.4f); rim(teal, 6f, 2.4f, 3f, 3f, 4.6f, .3f, .1f)
            wallY(red, 6.44f, 3.1f, 3.9f, h - 2.3f, h - .3f); wallY(red, 6.44f, 2.5f, 4.5f, h - 1.65f, h - .95f)
            car(2f, 7.6f, white); if (s >= 1) car(5.6f, 7.8f, red)
            if (s >= 2) { disc(teal, 3.5f, 3.6f, h + .45f, 1.7f); disc(white, 3.5f, 3.6f, h + .46f, 1.3f); rod(red, .2f, 3f, 3.2f, h + .5f, 3f, 4.2f, h + .5f); rod(red, .2f, 4f, 3.2f, h + .5f, 4f, 4.2f, h + .5f); rod(red, .2f, 3f, 3.7f, h + .5f, 4f, 3.7f, h + .5f) }
            tree(8.8f, 8.4f, .8f)
        }
        13 -> { // stadium
            shadow(1f, 1f, 8f, 8f, 3f)
            val h = 2.6f + s * .45f
            drum(rgb(0x5B8DEF), 5f, 5f, 0f, 4.4f, h, white); disc(rgb(0xF0A23C), 5f, 5f, h - .2f, 3.7f); disc(rgb(0x3E9C57), 5f, 5f, h - .9f, 2.9f); disc(rgb(0x52B56B), 5f, 5f, h - .9f, 2.3f)
            rod(white, .1f, 5f, 3f, h - .9f, 5f, 7f, h - .9f); pen.oval(tone(white).alpha(.8f), sx(5f, 5f), sy(5f, 5f, h - .9f), .7f * k, .4f * k)
            for ((x, y) in listOf(1.4f to 1.4f, 8.6f to 1.4f, 1.4f to 8.6f, 8.6f to 8.6f).take(s + 1)) { rod(steel, .2f, x, y, 0f, x, y, h + 3f); box(if (night > .3f) rgb(0xFFF1B0) else white, x - .5f, y - .3f, h + 2.8f, 1f, .4f, .7f); if (night > .3f) pen.glow(rgb(0xFFF1B0).alpha(.5f), sx(x, y), sy(x, y, h + 3f), 2.4f * k) }
            for (n in 0..5) { val a = 2.2 + n * .42; flag(listOf(red, sun, sky)[n % 3], 5f + (cos(a - 1.4) * 4.2).toFloat(), 5f + (sin(a - 1.4) * 4.2).toFloat(), h, 1.4f, 1f) }
        }
        14 -> { // office tower
            val h = 8f + s * 1.9f
            house(rgb(0x4B7BE5), 2f, 2f, 5.4f, 5.4f, h, 4, 6 + s, 3); rim(white, 2f, 2f, h, 5.4f, 5.4f)
            box(rgb(0x3A62C4), 3.2f, 3.2f, h + .4f, 3f, 3f, 1.6f); rod(steel, .2f, 4.7f, 4.7f, h + 2f, 4.7f, 4.7f, h + 4f); ball(red, 4.7f, 4.7f, h + 4f, .25f)
            box(white, 2.6f, 7.4f, 0f, 4.2f, .8f, 2.2f); wallY(glass, 8.22f, 3f, 6.4f, .2f, 1.8f); tree(1.4f, 9f, .8f); tree(8.6f, 7.6f, .9f); if (s >= 2) lamp(8.8f, 9.2f)
        }
        15 -> { // railway
            for (n in 0..8) flat(wood.dark(.2f), .6f + n, 6.2f, 1.1f + n, 8.4f, .03f); rod(steel, .16f, .3f, 6.7f, .15f, 9.7f, 6.7f, .15f); rod(steel, .16f, .3f, 7.9f, .15f, 9.7f, 7.9f, .15f)
            house(brick, 1f, 1f, 7.6f, 3.6f, 3.4f, 4, 1, 4); gable(rgb(0x4A7C8C), 1f, 1f, 3.4f, 7.6f, 3.6f, 1.8f); box(brick, 4f, 3.4f, 3f, 1.8f, 1.6f, 3.6f); pyramid(rgb(0x4A7C8C), 3.8f, 3.2f, 6.6f, 2.2f, 2f, 1.8f); pen.oval(tone(white), sx(4.9f, 5f), sy(4.9f, 5f, 5.6f), .5f * k, .55f * k)
            flat(cream, .8f, 4.8f, 9.2f, 5.9f, .2f)
            for (n in 0..min(s, 3)) { val x = 6.6f - n * 2.1f; if (n == 0) { box(red, x, 6.6f, .4f, 2.6f, 1.4f, 1.1f); box(red.dark(.1f), x, 6.6f, 1.5f, 1f, 1.4f, .9f); drum(ink, x + 2.1f, 7.3f, 1.5f, .28f, .9f) } else { box(listOf(sky, sun, leaf)[n - 1], x, 6.6f, .4f, 1.9f, 1.4f, 1.6f); windows(x, 6.6f, .7f, 1.9f, 1.4f, 1.3f, 2, 1) } }
        }
        16 -> { // wind farm: the sails turn in live()
            for ((x, y) in sails(s)) { pen.oval(rgb(0x1B1440).alpha(.14f), sx(x, y) + k, sy(x, y, 0f), 1.5f * k, .5f * k); drum(white, x, y, 0f, .3f, 6.4f) }
            house(cream, 4f, 6.6f, 3f, 2f, 1.7f, 2, 1); gable(coral, 4f, 6.6f, 1.7f, 3f, 2f, 1f); for (n in 0..3) ball(rgb(0x7CC46A), 1.4f + n * 2f, 5f - n * .3f, .1f, .5f)
        }
        17 -> { // car factory
            house(rgb(0x8C97B8), .8f, 1f, 8.2f, 5f, 3.2f, 5, 1, 7); for (n in 0..3) { val x = .8f + n * 2.05f; face(coral, x, 6f, 3.2f, x + 2.05f, 6f, 3.2f, x, 6f, 4.8f); face(coral.light(.25f), x, 1f, 4.8f, x + 2.05f, 1f, 3.2f, x + 2.05f, 6f, 3.2f, x, 6f, 4.8f) }
            for (n in 0..min(s, 2)) { drum(brick, 1.8f + n * 1.6f, 1.8f, 3.4f, .42f, 4.2f + n * .4f); drum(white, 1.8f + n * 1.6f, 1.8f, 6.6f + n * .4f, .44f, .5f) }
            flat(rgb(0x5B5878), .8f, 7.2f, 9.4f, 8.8f, .1f); for (n in 0..min(s, 3)) car(6.8f - n * 2.05f, 7.4f, listOf(red, sky, sun, leaf)[n], true, .85f)
        }
        18 -> { // bank
            shadow(1f, 1f, 8f, 6.6f, 5f)
            box(cream, .8f, .8f, 0f, 8.4f, 7.6f, .5f); box(cream, 1.1f, 1.1f, .5f, 7.8f, 7f, .4f); box(rgb(0xE9DDC0), 1.6f, 1.6f, .9f, 6.8f, 5f, 3.8f + s * .2f)
            wallY(ink, 6.62f, 4.2f, 5.8f, .9f, 3.2f); val t = 4.7f + s * .2f
            for (n in 0..5) drum(white, 1.9f + n * 1.25f, 7.3f, .9f, .3f, t - .9f); for (n in 0..3) drum(white, 8.3f, 2f + n * 1.4f, .9f, .3f, t - .9f)
            box(cream, 1.3f, 1.3f, t, 7.4f, 6.5f, .6f); face(cream.light(.2f), 1.3f, 7.8f, t + .6f, 8.7f, 7.8f, t + .6f, 5f, 7.8f, t + 2.6f); face(teal, 5f, 7.8f, t + 2.6f, 8.7f, 7.8f, t + .6f, 8.7f, 1.3f, t + .6f, 5f, 1.3f, t + 2.6f); pen.oval(tone(sun), sx(5f, 7.8f), sy(5f, 7.8f, t + 1.4f), .5f * k, .55f * k)
            if (s >= 2) for (n in 0..min(s, 4)) drum(sun, 1f + n * .1f, 9.2f, n * .3f, .5f, .28f)
        }
        19 -> { // airport
            flat(rgb(0x5B5878), .4f, 6.4f, 9.8f, 9f, .04f); for (n in 0..4) flat(white, 1f + n * 1.9f, 7.6f, 2f + n * 1.9f, 7.8f, .06f)
            house(white, 1f, 1f, 6f, 3.6f, 2.6f, 5, 1, 3); face(sky, 1f, 4.6f, 2.6f, 7f, 4.6f, 2.6f, 7f, 1f, 3.8f, 1f, 1f, 3.8f); wallX(sky.dark(.3f), 7f, 1f, 4.6f, 2.6f, 2.62f)
            drum(white, 8.4f, 2.4f, 0f, .5f, 4.4f + s * .5f); drum(glass, 8.4f, 2.4f, 4.4f + s * .5f, .95f, .9f, coral); rod(steel, .12f, 8.4f, 2.4f, 5.3f + s * .5f, 8.4f, 2.4f, 6.8f + s * .5f)
            plane(this, 3f, 7.6f, .5f, white, red); if (s >= 2) plane(this, 6.6f, 5.4f, .4f, white, sky, .7f)
        }
        20 -> { // harbour
            flat(rgb(0x3C9BD6), .2f, 5.6f, 9.8f, 9.8f, .02f); for (n in 0..3) rod(rgb(0x9FD8F2), .1f, 1f + n * 2.2f, 9.2f - n % 2 * .7f, .05f, 2f + n * 2.2f, 9.2f - n % 2 * .7f, .05f)
            flat(grey, .4f, .4f, 9.6f, 5.6f, .3f); for (r in 0..min(s, 3)) for (n in 0..3) box(listOf(red, sky, sun, leaf, coral, teal)[(r * 3 + n) % 6], .8f + n * 1.25f, 1f, .3f + r * .75f, 1.15f, 2.2f, .7f)
            face(rgb(0x2E3A6E), 1f, 8.8f, 1.1f, 8.4f, 8.8f, 1.1f, 7.7f, 8.6f, 0f, 1.6f, 8.6f, 0f); box(red, 1f, 7f, .8f, 7.4f, 1.8f, .4f, rgb(0xD9DDEE)); box(white, 1.3f, 7.3f, 1.2f, 1.4f, 1.2f, 1.6f); drum(sun, 2f, 7.9f, 2.8f, .3f, .9f); for (n in 0..min(s + 1, 3)) box(listOf(sun, leaf, coral, sky)[n], 3.2f + n * 1.25f, 7.3f, 1.2f, 1.1f, 1.2f, .8f)
            for (n in 0..min(s / 2, 1)) { val x = 7f - n * 3f; rod(sun, .32f, x, 4.8f, .3f, x, 4.8f, 6f); rod(sun, .32f, x + 1.6f, 4.8f, .3f, x + 1.6f, 4.8f, 6f); rod(sun, .32f, x + .8f, 2f, 6f, x + .8f, 9f, 6f); rod(sun, .24f, x, 4.8f, 6f, x + 1.6f, 4.8f, 6f); rod(ink, .08f, x + .8f, 7.9f, 6f, x + .8f, 7.9f, 3f) }
        }
        21 -> { // airline
            val h = 4.4f + s * .7f
            house(rgb(0x2F55C9), 1f, 1f, 5.6f, 3.8f, h, 4, 3 + s / 2, 9); rim(white, 1f, 1f, h, 5.6f, 3.8f); sign(white, red, 4.8f, 2f, 5.8f, h + .4f)
            flat(rgb(0x5B5878), .5f, 5.6f, 9.7f, 9.4f, .04f); plane(this, 3.2f, 7.6f, .7f, white, blue, 1.25f); if (s >= 2) plane(this, 8f, 3.6f, .5f, white, coral, .75f)
        }
        22 -> { // phones
            val h = 4f + s * .8f
            house(white, 1f, 1.4f, 5f, 6.6f, h, 3, 2 + s / 2, 4); rim(ink, 1f, 1.4f, h, 5f, 6.6f, .3f); wallY(ink, 8.02f, 2.6f, 4.4f, 0f, 1.8f)
            shadow(6.8f, 4f, 2.2f, .6f, 7f); val t = 6.4f + s * .5f; box(ink, 6.7f, 4f, 0f, 2.7f, .55f, t, ink.light(.3f)); pane(sky, 2) { c -> raw(c, 6.9f, 4.57f, .5f, 9.2f, 4.57f, .5f, 9.2f, 4.57f, t - .4f, 6.9f, 4.57f, t - .4f) }
            for (r in 0..3) for (c in 0..2) wallY(listOf(sun, coral, leaf, white, pink, plum)[(r * 2 + c) % 6], 4.6f, 7.1f + c * .7f, 7.55f + c * .7f, 1f + r * 1.1f, 1.55f + r * 1.1f); tree(8.6f, 8.2f, .8f)
        }
        23 -> { // film studio
            house(rgb(0xF4B860), 1f, 1f, 5f, 4.6f, 3f, 1, 0); drumRoof(this, coral, 1f, 1f, 3f, 5f, 4.6f); wallY(ink, 5.62f, 2f, 5f, 0f, 2.4f); if (s >= 1) { house(rgb(0xE98A6D), 6.2f, 1.6f, 3f, 4f, 2.6f, 1, 0); drumRoof(this, teal, 6.2f, 1.6f, 2.6f, 3f, 4f); wallY(ink, 5.62f, 6.8f, 8.6f, 0f, 2f) }
            box(ink, 1.4f, 8f, 0f, 3f, .4f, 2f); for (n in 0..3) wallY(if (n % 2 == 0) white else ink, 8.42f, 1.4f + n * .75f, 2.15f + n * .75f, 2f, 2.5f); drum(ink, 7f, 7.6f, 1.5f, .3f, .5f); rod(ink, .14f, 7f, 7.6f, 1.5f, 6.4f, 8.2f, 0f); rod(ink, .14f, 7f, 7.6f, 1.5f, 7.6f, 8.2f, 0f); ball(ink, 7f, 7.6f, 2.5f, .55f); ball(ink, 7.7f, 7.6f, 2.6f, .4f)
            if (s >= 2) { ball(sun, 3.5f, 3.3f, 6f, 1f); rod(steel, .2f, 3.5f, 3.3f, 4.4f, 3.5f, 3.3f, 5.2f) }; if (s >= 3) { lamp(9.2f, 9.2f); lamp(5.4f, 9.4f) }
        }
        24 -> { // ocean lab
            flat(rgb(0x2F8FD0), .2f, .2f, 9.8f, 9.8f, .02f); for (n in 0..5) rod(rgb(0x9FD8F2), .1f, .8f + n * 1.4f, 9.2f - n % 3, .05f, 1.7f + n * 1.4f, 9.2f - n % 3, .05f)
            for ((x, y) in listOf(2.6f to 2.6f, 7.4f to 2.6f, 2.6f to 7.4f, 7.4f to 7.4f)) drum(sun, x, y, 0f, .35f, 1.6f); box(white, 2f, 2f, 1.6f, 6f, 6f, .5f); dome(glass, 5f, 5f, 2.1f, 2.2f); if (night > .2f) pen.glow(rgb(0x7FF0FF).alpha(night * .5f), sx(5f, 5f), sy(5f, 5f, 3f), 4f * k)
            if (s >= 1) { drum(coral, 7f, 3f, 2.1f, .6f, 2.4f); dome(white, 7f, 3f, 4.5f, .6f) }; if (s >= 2) { ball(sun, 8.6f, 9f, .3f, .8f); drum(sun, 8.6f, 9f, .7f, .2f, .6f) }; if (s >= 3) { drum(teal, 3f, 6.6f, 2.1f, .5f, 3f); rod(steel, .15f, 3f, 6.6f, 5f, 3f, 6.6f, 7f); ball(red, 3f, 6.6f, 7f, .25f) }
            if (s >= 4) { face(rgb(0x2A5C9E), .8f, 9.6f, 0f, 2.6f, 9.6f, 0f, 1.7f, 9.6f, 1.1f); face(rgb(0x2A5C9E), .2f, 9f, 1.2f, 1.7f, 9.4f, .9f, 3.2f, 9f, 1.2f, 1.7f, 9.4f, .5f) }
        }
        25 -> { // rocket yard
            flat(rgb(0x9A9CB4), 1f, 1f, 9f, 9f, .1f); disc(rgb(0x5B5878), 5.4f, 5f, .15f, 2.6f); disc(sun, 5.4f, 5f, .17f, 2f); disc(rgb(0x5B5878), 5.4f, 5f, .18f, 1.7f)
            for (n in 0..6 + s) rod(red, .18f, 2.4f, 3.4f, n * 1f, 3.4f, 3.4f, n * 1f + 1f, 2.4f, 3.4f, n * 1f + 1f); rod(red, .22f, 2.4f, 3.4f, 0f, 2.4f, 3.4f, 7f + s); rod(red, .22f, 3.4f, 3.4f, 0f, 3.4f, 3.4f, 7f + s)
            rocket(this, 5.4f, 5f, .4f, 1f + s * .12f); if (s >= 2) { drum(white, 8.4f, 3f, 0f, .7f, 2.4f); dome(white, 8.4f, 3f, 2.4f, .7f) }; if (s >= 3) { drum(white, 8.4f, 7.6f, 0f, .7f, 2.4f); dome(sky, 8.4f, 7.6f, 2.4f, .7f) }
        }
        26 -> { // moon hotel
            val h = 4.5f + s * 1.1f
            shadow(3f, 3f, 4f, 4f, h); drum(white, 5f, 5f, 0f, 2.6f, h); for (r in 0..3 + s) for (n in 0..5) { val a = PI * (.06 + n * .17); pane(rgb(0x7FC8F0), r * 5 + n) { c -> val x = sx(5f, 5f) + (cos(a) * 2.6 * 1.2247 * k).toFloat(); val y = sy(5f, 5f, .7f + r * 1f) + (sin(a) * 2.6 * .7071 * k).toFloat(); pen.oval(c, x, y, .3f * k * (.5f + sin(a).toFloat() * .5f), .32f * k) } }
            dome(glass, 5f, 5f, h, 2.3f); drum(coral, 5f, 5f, h - .3f, 2.75f, .35f, white); if (s >= 1) dome(sky, 8.4f, 7f, 0f, 1.2f); if (s >= 2) dome(pink, 1.8f, 7.6f, 0f, 1.2f); if (s >= 3) dome(sun, 8.2f, 2.4f, 0f, 1f)
        }
        27 -> { // moon farm
            for ((n, p) in listOf(3f to 3.4f, 7f to 3f, 5.4f to 7f, 1.8f to 7.4f, 8.6f to 7f).take(s + 1).withIndex()) { val r = if (n == 0) 2.2f else 1.6f; disc(rgb(0x8A5A3C), p.first, p.second, .05f, r); for (q in 0..6) ball(listOf(leaf, leaf, red, leaf, sun, leaf, leaf)[(q + n) % 7], p.first + (cos(q * .9) * r * .6).toFloat(), p.second + (sin(q * .9) * r * .6).toFloat(), .5f, .36f); val cx = sx(p.first, p.second); val cy = sy(p.first, p.second, 0f); half(this, rgb(0xC8F4FF).alpha(.38f), cx, cy, r); pen.oval(white.alpha(.55f), cx - r * .5f * k, cy - r * .72f * k, r * .26f * k, r * .16f * k); if (night > .2f) pen.glow(rgb(0xB8FF9E).alpha(.35f), cx, cy, r * 2f * k) }
        }
        28 -> { // helium mine
            disc(rgb(0xA7A9BF), 5.6f, 5.6f, .02f, 3.6f); disc(rgb(0x8587A2), 5.6f, 5.6f, .02f, 2.9f); disc(rgb(0x63658A), 5.6f, 5.6f, .02f, 2.1f); disc(rgb(0x45466E), 5.6f, 5.6f, .02f, 1.3f); if (s >= 2) pen.glow(rgb(0x7FF0FF).alpha(.8f), sx(5.6f, 5.6f), sy(5.6f, 5.6f, 0f), 2f * k)
            rod(sun, .34f, 2f, 3f, 0f, 3.2f, 3.4f, 6f, 4.4f, 3f, 0f); rod(sun, .26f, 3.2f, 3.4f, 6f, 6f, 5.6f, 5f); rod(ink, .1f, 6f, 5.6f, 5f, 6f, 5.6f, .8f); rod(sun, .2f, 2.5f, 3f, 2.4f, 3.9f, 3f, 2.4f)
            for (n in 0..s) { val y = 1.4f + n * 1.7f; drum(rgb(0x7FE0F0), 8.8f, y, 0f, .6f, 1.7f, white) }; if (s >= 1) { box(sun, 1f, 7.4f, .5f, 2.4f, 1.5f, .9f); wheel(1.5f, 8.9f, .45f); wheel(2.9f, 8.9f, .45f) }
        }
        29 -> { // moon train
            for (n in 0..3) { val x = 1.2f + n * 2.6f; drum(white, x, 6f, 0f, .25f, 3f) }; box(steel, .2f, 5.6f, 3f, 9.6f, .8f, .3f)
            for (n in 0..min(s, 2)) { val x = 6.4f - n * 2.8f; box(if (n == 0) coral else white, x, 5.3f, 3.35f, 2.6f, 1.4f, 1.3f); windows(x, 5.3f, 3.6f, 2.6f, 1.4f, 1f, 3, 1) }
            house(rgb(0xB7A7E8), 1.4f, 1.4f, 5f, 3f, 3.2f, 3, 1, 5); dome(plum, 3.9f, 2.9f, 3.2f, 1.5f); if (s >= 3) { drum(white, 8.2f, 2.4f, 0f, .4f, 5f); ball(sun, 8.2f, 2.4f, 5.5f, .7f) }
        }
        30 -> { // mars town
            disc(rgb(0xD9693F), 5f, 5f, .02f, 4.4f); disc(rgb(0xC4552F), 6f, 6.6f, .03f, 1.4f)
            for ((n, p) in listOf(4f to 4f, 7.4f to 4.4f, 3f to 7.4f, 7f to 7.8f, 5.6f to 1.8f).take(s + 1).withIndex()) { dome(if (n % 2 == 0) white else rgb(0xFFE2C4), p.first, p.second, 0f, if (n == 0) 2f else 1.3f); pane(sky, n) { c -> pen.oval(c, sx(p.first, p.second) + .3f * k, sy(p.first, p.second, .4f), .35f * k, .45f * k) } }
            pine(1.4f, 5f, .8f, rgb(0xE0483E)); pine(8.8f, 6.4f, .9f, rgb(0xE0483E)); if (s >= 2) pine(1.8f, 2.6f, 1f, rgb(0xF0683E)); if (s >= 3) flag(sun, 4f, 4f, 2.2f, 2.4f)
        }
        31 -> { // asteroid mine
            for ((n, p) in listOf(Triple(4.6f, 5f, 2.6f), Triple(8f, 2.6f, 1.2f), Triple(8f, 7.4f, 1.4f), Triple(1.8f, 8.2f, 1f), Triple(1.6f, 2.4f, .9f)).take(s + 1).withIndex()) rock(this, p.first, p.second, p.third + .6f, p.third, n)
            rod(sun, .3f, 3.6f, 5f, 5.4f, 4.4f, 5f, 7.4f, 5.4f, 5f, 5.2f); drum(steel, 4.4f, 5f, 5.8f, .5f, 1.2f); if (s >= 1) flag(coral, 5.6f, 4.4f, 4.6f, 2f)
        }
        32 -> { // ring resort
            val cx = sx(5f, 5f); val cy = sy(5f, 5f, 4.2f); val r = (2.4f + s * .15f) * k
            fun ring(from: Int, to: Int, c: Int, q: Float) { val p = FloatArray((to - from + 1) * 2); for (n in from..to) { val a = n * PI / 24; p[(n - from) * 2] = cx + (cos(a) * r * q).toFloat(); p[(n - from) * 2 + 1] = cy + (sin(a) * r * q * .32 - cos(a) * r * .28).toFloat() }; pen.line(tone(c), .32f * k, *p) }
            ring(24, 48, rgb(0xFFE2A8), 1.5f); ring(24, 48, coral, 1.75f); if (s >= 2) ring(24, 48, sky, 2f); ball(rgb(0xF3B36B), 5f, 5f, 4.2f, 2.4f + s * .15f); for (n in -1..1) pen.oval(tone(rgb(0xD98D4A)).alpha(.5f), cx, cy + n * r * .42f, r * (.9f - kotlin.math.abs(n) * .14f), r * .07f); ring(0, 24, rgb(0xFFE2A8), 1.5f); ring(0, 24, coral, 1.75f); if (s >= 2) ring(0, 24, sky, 2f)
            for (n in 0..s) { val a = .35 + n * .55; pane(white, n) { c -> pen.oval(c, cx + (cos(a) * r * 1.62).toFloat(), cy + (sin(a) * r * 1.62 * .32 - cos(a) * r * .28).toFloat() - .2f * k, .42f * k, .42f * k) } }
        }
        33 -> { // comet post
            val cx = sx(6f, 6f); val cy = sy(6f, 6f, 3.4f)
            for (n in 0..3 + s) { val w = 1.5f * k; val o = (n - (3 + s) / 2f) * .5f * k; pen.poly(listOf(rgb(0x7FF0FF), rgb(0xB9A6FF), rgb(0xFFD66B))[n % 3].alpha(.34f), cx - w * .3f, cy + o * .8f - .3f * k, cx + w * .2f, cy + o * .8f + .4f * k, cx - (5.6f + n % 3 * .7f) * k, cy - (3.6f + n % 2 * .6f) * k + o * 2.2f) }
            pen.glow(rgb(0xBFF6FF).alpha(.8f), cx, cy, 3f * k); ball(rgb(0xBDEBFF), 6f, 6f, 3.4f, 1.6f); box(red, 5.6f, 5.6f, 4.8f, 1.3f, 1.1f, 1.5f); wallY(white, 6.72f, 5.8f, 6.7f, 5.7f, 5.9f); if (s >= 1) flag(sun, 5.4f, 5.4f, 4.8f, 2.8f); if (s >= 3) for (n in 0..2) { val x = cx - (1.6f + n * 1.4f) * k; val y = cy - (1.6f + n * .5f) * k; pen.poly(tone(white), x, y, x + .9f * k, y - .2f * k, x + 1f * k, y + .4f * k, x + .1f * k, y + .6f * k); pen.line(tone(red), .08f * k, x, y, x + .55f * k, y + .25f * k, x + .9f * k, y - .2f * k) }
        }
        else -> { // star mirror
            val n0 = 5 + s; for (n in 0 until n0) { val a = PI * 2 * n / n0 + .4; val x = 5f + (cos(a) * 3.3).toFloat(); val y = 5f + (sin(a) * 3.3).toFloat(); if (y + x < 10f) hexes(this, x, y, 3.4f, n) }
            pen.glow(rgb(0xFFD66B).alpha(.75f), sx(5f, 5f), sy(5f, 5f, 4f), 4.6f * k); drum(steel, 5f, 5f, 0f, .4f, 2.4f); ball(rgb(0xFFC233), 5f, 5f, 4f, 1.5f)
            for (n in 0 until n0) { val a = PI * 2 * n / n0 + .4; val x = 5f + (cos(a) * 3.3).toFloat(); val y = 5f + (sin(a) * 3.3).toFloat(); if (y + x >= 10f) hexes(this, x, y, 2.2f, n) }
        }
    } }

    private fun half(i: Iso, c: Int, cx: Float, cy: Float, r: Float) {
        val rx = r * 1.2247f * i.k; val p = FloatArray(52)
        for (n in 0..12) { val a = PI * (1 + n / 12.0); p[n * 2] = cx + (cos(a) * rx).toFloat(); p[n * 2 + 1] = cy + (sin(a) * rx * .92).toFloat() }
        for (n in 0..12) { val a = PI * n / 12.0; p[26 + n * 2] = cx + (cos(a) * rx).toFloat(); p[27 + n * 2] = cy + (sin(a) * r * .7071f * i.k).toFloat() }
        i.pen.poly(c, *p)
    }
    private fun hexes(i: Iso, x: Float, y: Float, z: Float, n: Int) = with(i) {
        val cx = sx(x, y); val cy = sy(x, y, z); val r = 1.15f * k; rod(steel, .16f, x, y, 0f, x, y, z - .6f)
        fun hex(q: Float) = FloatArray(12) { j -> val a = PI / 3 * (j / 2) + PI / 6; if (j % 2 == 0) cx + (cos(a) * r * q * .86).toFloat() else cy + (sin(a) * r * q).toFloat() }
        pen.poly(rgb(0xB8791F), *hex(1.12f)); pen.poly(if (n % 2 == 0) rgb(0xFFE08A) else rgb(0xFFCF5C), *hex(1f)); pen.line(rgb(0xFFF6D8), .14f * k, cx - r * .4f, cy + r * .2f, cx + r * .1f, cy - r * .5f)
    }
    private fun rock(i: Iso, x: Float, y: Float, z: Float, r: Float, n: Int) = with(i) {
        val cx = sx(x, y); val cy = sy(x, y, z)
        fun ring(q: Float, dx: Float, dy: Float) = FloatArray(18) { j -> val a = PI * 2 * (j / 2) / 9; val w = r * k * q * (.86f + .16f * sin((j / 2) * 2.3 + n).toFloat()); if (j % 2 == 0) cx + dx * k * r + (cos(a) * w).toFloat() else cy + dy * k * r + (sin(a) * w * .92).toFloat() }
        val c = rgb(0x9C7FA8); pen.blob(tone(c.dark(.3f)), *ring(1.12f, 0f, 0f)); pen.blob(tone(c), *ring(.92f, -.12f, -.12f)); pen.blob(tone(c.light(.25f)), *ring(.45f, -.38f, -.42f))
        for (q in 0..3) { val a = q * 1.7 + n; pen.oval(rgb(0xFFC233), cx + (cos(a) * r * .55 * k).toFloat(), cy + (sin(a) * r * .5 * k).toFloat(), r * .13f * k, r * .11f * k) }
    }
    private fun drumRoof(i: Iso, c: Int, x: Float, y: Float, z: Float, w: Float, d: Float) = with(i) {
        val n = 8; val h = d * .34f
        fun p(j: Int): Pair<Float, Float> { val a = PI * j / n; return (y + d / 2 - cos(a).toFloat() * d / 2) to (z + sin(a).toFloat() * h) }
        for (j in 0 until n) { val a = p(j); val b = p(j + 1); face(c.light(.35f).dark(.05f + .05f * j), x, a.first, a.second, x + w, a.first, a.second, x + w, b.first, b.second, x, b.first, b.second) }
        val e = FloatArray((n + 1) * 3); for (j in 0..n) { val q = p(j); e[j * 3] = x + w; e[j * 3 + 1] = q.first; e[j * 3 + 2] = q.second }; face(c.dark(.25f), *e)
    }
    fun plane(i: Iso, x: Float, y: Float, z: Float, c: Int, tail: Int, s: Float = 1f) = with(i) {
        val q = rgb(0x1B1440).alpha(.16f); raw(q, x - 1.8f * s, y - .3f * s, 0f, x + 2.2f * s, y - .3f * s, 0f, x + 2.2f * s, y + .4f * s, 0f, x - 1.8f * s, y + .4f * s, 0f)
        face(c.dark(.12f), x - .3f * s, y, z + .3f * s, x + .9f * s, y, z + .3f * s, x - .1f * s, y - 2.3f * s, z + .4f * s, x - .7f * s, y - 2.3f * s, z + .4f * s)
        box(c, x - 1.9f * s, y - .35f * s, z, 3.7f * s, .7f * s, .7f * s); face(c.dark(.1f), x + 1.8f * s, y - .35f * s, z, x + 1.8f * s, y + .35f * s, z, x + 2.5f * s, y, z + .2f * s); face(c.light(.1f), x + 1.8f * s, y + .35f * s, z, x + 1.8f * s, y + .35f * s, z + .7f * s, x + 2.5f * s, y, z + .2f * s)
        for (n in 0..5) wallY(rgb(0x5AB6EA), y + .37f * s, x + (-1.3f + n * .5f) * s, x + (-1.05f + n * .5f) * s, z + .35f * s, z + .55f * s)
        face(c, x - .3f * s, y + .35f * s, z + .15f * s, x + .9f * s, y + .35f * s, z + .15f * s, x - .1f * s, y + 2.4f * s, z + .3f * s, x - .7f * s, y + 2.4f * s, z + .3f * s)
        face(tail, x - 1.9f * s, y, z + .7f * s, x - 1.1f * s, y, z + .7f * s, x - 1.7f * s, y, z + 1.7f * s, x - 2.2f * s, y, z + 1.7f * s)
    }
    fun rocket(i: Iso, x: Float, y: Float, z: Float, s: Float) = with(i) {
        val q = s; face(red.dark(.2f), x, y, z + 2f * q, x + 1.7f * q, y - .1f, z, x, y, z + .4f * q); drum(white, x, y, z, .85f * q, 5.2f * q); drum(red, x, y, z + 3.4f * q, .87f * q, .5f * q, white); drum(red, x, y, z + .5f * q, .87f * q, .35f * q, white)
        cone(red, x, y, z + 5.2f * q, .85f * q, 1.9f * q); pen.oval(tone(ink), sx(x, y), sy(x, y, z + 4.2f * q) + .1f * k, .48f * q * k, .48f * q * k); pen.oval(tone(sky), sx(x, y), sy(x, y, z + 4.2f * q) + .1f * k, .34f * q * k, .34f * q * k)
        val cx = sx(x, y); val cy = sy(x, y, z); val u = q * k; pen.poly(tone(red), cx - .95f * u, cy - 1.8f * u, cx - 1.9f * u, cy + .5f * u, cx - .85f * u, cy + .2f * u); pen.poly(tone(red.dark(.25f)), cx + .95f * u, cy - 1.8f * u, cx + 1.9f * u, cy + .5f * u, cx + .85f * u, cy + .2f * u)
    }
    private fun sails(s: Int) = listOf(3f to 4f, 7.4f to 2.4f, 8.6f to 6f, 1.6f to 8f, 4.8f to 1.2f).take(s + 1)

    /** The tallest thing in a place. Grey-blue until it's yours, then in full colour with a flag. */
    fun landmark(i: Iso, place: Int, mine: Boolean) = with(i) { when (place) {
        0 -> { house(rgb(0xD9694F), 1f, 1.4f, 8f, 6f, 4.4f, 4, 2, 4); rim(cream, 1f, 1.4f, 4.4f, 8f, 6f); for (n in 0..3) { wallY(ink, 7.42f, 1.5f + n * 1.9f, 2.9f + n * 1.9f, 0f, 1.7f) }
            box(brick, 3.6f, 3.2f, 4.8f, 2.8f, 2.8f, 5f); rim(cream, 3.6f, 3.2f, 9.8f, 2.8f, 2.8f, .4f); pyramid(teal, 3.4f, 3f, 10.2f, 3.2f, 3.2f, 3f); ball(sun, 5f, 4.6f, 13.3f, .35f); clock(this, 5f, 6.02f, 8.4f, 1f) }
        1 -> { house(cream, 1f, 1.4f, 8f, 5.6f, 4.8f, 5, 2, 6); gable(rgb(0x5C7FB8), 1f, 1.4f, 4.8f, 8f, 5.6f, 2.4f); for (n in 0..3) drum(white, 3.2f + n * 1.2f, 7.6f, 0f, .25f, 3.4f); box(white, 2.8f, 7f, 3.4f, 4.4f, 1.1f, .5f); face(white, 2.8f, 8.1f, 3.9f, 7.2f, 8.1f, 3.9f, 5f, 8.1f, 5.4f)
            box(cream, 4f, 3.4f, 6.4f, 2f, 2f, 3f); clock(this, 5f, 5.42f, 8.2f, .7f); dome(teal, 5f, 4.4f, 9.4f, 1.3f); rod(sun, .2f, 5f, 4.4f, 10.8f, 5f, 4.4f, 12.4f) }
        2 -> { shadow(1f, 1f, 8f, 7f, 9f); box(cream, .8f, .8f, 0f, 8.4f, 7.8f, .6f); box(rgb(0xF0E3C4), 1.4f, 1.4f, .6f, 7.2f, 6f, 5f); for (n in 0..5) drum(white, 1.9f + n * 1.25f, 7.9f, .6f, .32f, 4.6f); box(cream, 1.2f, 1.2f, 5.2f, 7.6f, 7.2f, .7f); windows(1.4f, 1.4f, .8f, 7.2f, 6f, 4f, 5, 2)
            drum(cream, 5f, 4.6f, 5.9f, 2.6f, 1.6f); dome(rgb(0xE8B33A), 5f, 4.6f, 7.5f, 2.5f); drum(white, 5f, 4.6f, 10.3f, .4f, .8f); rod(sun, .2f, 5f, 4.6f, 11f, 5f, 4.6f, 13f) }
        3 -> { house(rgb(0x8FA3C7), .8f, .8f, 8.4f, 7f, 4.6f, 6, 2, 8); rim(sun, .8f, .8f, 4.6f, 8.4f, 7f, .5f); for (n in 0..2) { box(rgb(0x7389B5), 1.6f + n * 2.4f, 1.8f, 5.1f, 1.8f, 4.4f, 2.6f + n % 2 * 2f); rim(sun, 1.6f + n * 2.4f, 1.8f, 7.7f + n % 2 * 2f, 1.8f, 4.4f, .3f, .1f) }
            drum(sun, 5f, 8.8f, 0f, 1f, .4f); val cx = sx(5f, 7.8f); val cy = sy(5f, 7.8f, 3.3f); pen.oval(tone(sun.dark(.25f)), cx + .1f * k, cy + .1f * k, 1.35f * k, 1.45f * k); pen.oval(tone(sun), cx, cy, 1.3f * k, 1.4f * k); pen.oval(tone(sun.light(.4f)), cx, cy, .95f * k, 1.02f * k); pen.line(tone(sun.dark(.35f)), .2f * k, cx, cy - .6f * k, cx, cy + .6f * k) }
        4 -> { shadow(2f, 2f, 6f, 6f, 14f); box(rgb(0x2B2A5C), 1.6f, 1.6f, 0f, 6.8f, 6.8f, 3f); box(rgb(0x34347A), 2.2f, 2.2f, 3f, 5.6f, 5.6f, 6f); windows(2.2f, 2.2f, 3f, 5.6f, 5.6f, 6f, 5, 6, rgb(0x7FB4FF), 2, .5f); rim(sun, 2.2f, 2.2f, 8.8f, 5.6f, 5.6f, .3f, .1f); box(rgb(0x3E3F92), 3f, 3f, 9.1f, 4f, 4f, 4.4f); windows(3f, 3f, 9f, 4f, 4f, 4.4f, 4, 5, rgb(0x7FB4FF), 5, .5f); pyramid(sun, 3f, 3f, 13.4f, 4f, 4f, 3f); wallY(sun, 8.42f, 4f, 6f, 0f, 2.4f); wallY(ink, 8.44f, 4.2f, 5.8f, 0f, 2.1f) }
        5 -> { shadow(2f, 2f, 6f, 6f, 5f); drum(white, 5f, 5f, 0f, 3.4f, 2.6f); drum(coral, 5f, 5f, 2.6f, 3.5f, .4f, white); dome(rgb(0xDCE0F2), 5f, 5f, 3f, 3.2f); val cx = sx(5f, 5f); val cy = sy(5f, 5f, 5f); pen.poly(tone(ink), cx - .2f * k, cy + 1.2f * k, cx + 1f * k, cy + .9f * k, cx + 1.2f * k, cy - 2.4f * k, cx + .5f * k, cy - 2.6f * k); pen.line(tone(sun), .9f * k, cx + .5f * k, cy - .4f * k, cx + 2.8f * k, cy - 3.8f * k); pen.line(tone(white), 1.15f * k, cx + 2.4f * k, cy - 3.2f * k, cx + 3.1f * k, cy - 4.2f * k); drum(white, 1.6f, 8f, 0f, .7f, 1.4f); dome(sky, 1.6f, 8f, 1.4f, .7f) }
        else -> { val cx = sx(5f, 5f); val cy = sy(5f, 5f, 6.5f); pen.glow(rgb(0xFFB02E).alpha(.9f), cx, cy, 11f * k); pen.glow(rgb(0xFFE48A).alpha(.9f), cx, cy, 7.5f * k)
            for (n in 0..11) { val a = PI * n / 6; val r0 = 4.6 * k; val r1 = (6.0 + n % 2 * .9) * k; val w = .13; pen.poly(rgb(0xFFC233), cx + (cos(a - w) * r0).toFloat(), cy + (sin(a - w) * r0).toFloat(), cx + (cos(a) * r1).toFloat(), cy + (sin(a) * r1).toFloat(), cx + (cos(a + w) * r0).toFloat(), cy + (sin(a + w) * r0).toFloat()) }
            pen.oval(rgb(0xFF9A2E), cx, cy, 4.2f * k, 4.2f * k); pen.oval(rgb(0xFFC233), cx - .3f * k, cy - .3f * k, 3.7f * k, 3.7f * k); pen.oval(rgb(0xFFE48A), cx - 1f * k, cy - 1.1f * k, 1.7f * k, 1.6f * k); pen.line(rgb(0xB85A1E), .24f * k, cx - 1.3f * k, cy + .1f * k, cx - 1f * k, cy - .15f * k, cx - .7f * k, cy + .1f * k); pen.line(rgb(0xB85A1E), .24f * k, cx + .7f * k, cy + .1f * k, cx + 1f * k, cy - .15f * k, cx + 1.3f * k, cy + .1f * k); pen.line(rgb(0xB85A1E), .24f * k, cx - .7f * k, cy + 1f * k, cx, cy + 1.4f * k, cx + .7f * k, cy + 1f * k) }
    }
        if (mine) flag(leaf, 1.2f, 9.2f, 0f, 3.6f, 2f)
    }
    private fun clock(i: Iso, x: Float, y: Float, z: Float, r: Float) = with(i) {
        val cx = sx(x, y); val cy = sy(x, y, z); pen.oval(tone(ink), cx, cy, r * k, r * 1.12f * k); pen.oval(if (night > .3f) rgb(0xFFE9A8) else tone(white), cx, cy, r * .82f * k, r * .92f * k); pen.line(tone(ink), .14f * k, cx, cy, cx, cy - r * .6f * k); pen.line(tone(ink), .14f * k, cx, cy, cx + r * .4f * k, cy + r * .2f * k)
    }

    /** The parts that move: sails, smoke, beacons. Drawn over the still picture on every frame. */
    fun live(i: Iso, id: Int, s: Int, t: Float) = with(i) {
        fun smoke(x: Float, y: Float, z: Float, c: Int = white) { for (n in 0..3) { val a = (t * .35f + n * .25f) % 1f; pen.oval(tone(c).alpha((1 - a) * .55f), sx(x, y) + sin(a * 5 + n) * .3f * k + a * k, sy(x, y, z + a * 3.4f), (.3f + a * .6f) * k, (.28f + a * .5f) * k) } }
        when (id) {
            2 -> smoke(7f, 2.8f, 3.2f + min(s, 3) * .8f + 3.4f)
            16 -> for ((n, p) in sails(s).withIndex()) { val cx = sx(p.first, p.second); val cy = sy(p.first, p.second, 6.6f); for (b in 0..2) { val a = t * (1.6 + n * .2) + b * PI * 2 / 3 + n; val r = 2.7f * k; val w = .16; pen.poly(tone(white), cx, cy, cx + (cos(a - w) * r * .5).toFloat(), cy + (sin(a - w) * r * .5).toFloat(), cx + (cos(a) * r).toFloat(), cy + (sin(a) * r).toFloat(), cx + (cos(a + .05) * r * .5).toFloat(), cy + (sin(a + .05) * r * .5).toFloat()) }; pen.oval(tone(coral), cx, cy, .3f * k, .3f * k) }
            17 -> for (n in 0..min(s, 2)) smoke(1.8f + n * 1.6f, 1.8f, 7.6f + n * .4f)
            15 -> smoke(8.7f, 7.3f, 2.6f)
            20 -> smoke(2f, 7.9f, 3.8f)
            25 -> if ((t * .5f).toInt() % 5 == 0) smoke(5.4f, 5f, .2f)
            11, 14, 24 -> { val z = when (id) { 11 -> 6.6f + s * 1.2f; 14 -> 12f + s * 1.9f; else -> 7f }; val (x, y) = when (id) { 11 -> 8.2f to 3f; 14 -> 4.7f to 4.7f; else -> 3f to 6.6f }; if (id != 24 || s >= 3) pen.glow(red.alpha(.5f + .5f * sin(t * 3)), sx(x, y), sy(x, y, z), 1.3f * k) }
            else -> Unit
        }
    }
}
