package com.inkfernstudio.truckhousebuilder.art

import com.inkfernstudio.truckhousebuilder.logic.*
import com.inkfernstudio.truckhousebuilder.paper.*

enum class Icon { HOME, BACK, GO, STOP, HORN, TICK, NEXT, UNDO, TRASH, SHARE, DROP, APART, PAPER, PLUS, GEAR, DIG, TIP, POUR, LIFT, SPRAY, TOW, ROLL, PARCEL, WALL, ROOF, DOOR, SPONGE }

fun workIcon(t: Truck) = when (t) {
    Truck.DIGGER -> Icon.DIG
    Truck.TIPPER -> Icon.TIP
    Truck.MIXER -> Icon.POUR
    Truck.CRANE -> Icon.LIFT
    Truck.FIRE -> Icon.SPRAY
    Truck.TOW -> Icon.TOW
    Truck.ROLLER -> Icon.ROLL
    Truck.VAN -> Icon.PARCEL
}

/** A picture cut from cream paper, about 40 by 40 around 0, 0. */
fun Pen.icon(i: Icon, c: Int = Tint.white, lift: Float = 0.5f) {
    fun p(s: Shape, color: Int = c) = paper(s, color, lift)
    when (i) {
        Icon.HOME -> { p(poly(-20f, 0f, 0f, -20f, 20f, 0f, 14f, 1f, 14f, 18f, 5f, 18f, 5f, 6f, -5f, 6f, -5f, 18f, -14f, 18f, -14f, 1f, round = 3f)) }
        Icon.BACK -> p(poly(-20f, 0f, 0f, -18f, 0f, -8f, 19f, -8f, 19f, 8f, 0f, 8f, 0f, 18f, round = 3f))
        Icon.NEXT -> p(poly(20f, 0f, 0f, -18f, 0f, -8f, -19f, -8f, -19f, 8f, 0f, 8f, 0f, 18f, round = 3f))
        Icon.GO -> p(poly(-12f, -19f, 21f, 0f, -12f, 19f, round = 5f))
        Icon.STOP -> p(card(-15f, -15f, 30f, 30f, 5f))
        Icon.HORN -> { p(poly(-19f, -6f, -9f, -6f, 5f, -17f, 5f, 17f, -9f, 6f, -19f, 6f, round = 3f)); for (k in 0..1) line(curve(11f + k * 6, -7f - k * 5, 17f + k * 7, 0f, 11f + k * 6, 7f + k * 5), c, 4f) }
        Icon.TICK -> p(poly(-20f, 1f, -12f, -7f, -5f, 1f, 13f, -17f, 21f, -8f, -5f, 17f, round = 3f))
        Icon.UNDO -> { p(poly(-20f, -6f, -4f, -19f, -4f, -11f, 8f, -11f, 19f, -2f, 19f, 10f, 9f, 18f, -8f, 18f, -8f, 9f, 6f, 9f, 9f, 5f, 9f, 1f, 5f, -2f, -4f, -2f, -4f, 7f, round = 3f)) }
        Icon.TRASH -> { p(poly(-13f, -8f, 13f, -8f, 10f, 19f, -10f, 19f, round = 3f)); p(card(-17f, -15f, 34f, 6f, 2f)); p(card(-5f, -20f, 10f, 5f, 1f)); for (x in intArrayOf(-4, 4)) line(open(x.toFloat(), -2f, x * 0.8f, 13f), tone(c, 0.6f), 2.4f) }
        Icon.SHARE -> { p(poly(0f, -22f, 13f, -8f, 5f, -8f, 5f, 7f, -5f, 7f, -5f, -8f, -13f, -8f, round = 2f)); p(poly(-18f, -1f, -11f, -1f, -11f, 12f, 11f, 12f, 11f, -1f, 18f, -1f, 18f, 19f, -18f, 19f, round = 2f)) }
        Icon.DROP -> p(svgAt("M0 -105C30 -50 70 -10 70 32C70 75 38 100 0 100C-38 100 -70 75 -70 32C-70 -10 -30 -50 0 -105Z", 0.2f))
        Icon.APART -> at(0f, 0f, 42f) { p(poly(-5f, -22f, -5f, -12f, 5f, -12f, 5f, -22f, 12f, -16f, 12f, -7f, 5f, -1f, 5f, 21f, -5f, 21f, -5f, -1f, -12f, -7f, -12f, -16f, round = 3f)) }
        Icon.PAPER -> { p(card(-17f, -15f, 22f, 30f, 3f), Tint.tomato); at(5f, 0f, 12f) { p(card(-9f, -15f, 21f, 30f, 3f), Tint.sun) } }
        Icon.PLUS -> p(poly(-6f, -20f, 6f, -20f, 6f, -6f, 20f, -6f, 20f, 6f, 6f, 6f, 6f, 20f, -6f, 20f, -6f, 6f, -20f, 6f, -20f, -6f, -6f, -6f, round = 2f))
        Icon.GEAR -> { p(star(0f, 0f, 21f, 8, 0.72f, 3f) + disc(0f, 0f, 6.5f)) }
        Icon.DIG -> { p(poly(-4f, -23f, 6f, -23f, 6f, -4f, -4f, -4f, round = 2f)); p(poly(-20f, -8f, 14f, -8f, 19f, 6f, 9f, 16f, -11f, 16f, -21f, 5f, round = 3f)); for (k in 0..2) p(poly(-11f + k * 9, 14f, -4f + k * 9, 14f, -8f + k * 9, 22f, round = 1f)) }
        Icon.TIP -> { at(0f, 0f, -24f) { p(poly(-22f, -11f, 18f, -11f, 15f, 7f, -14f, 7f, round = 3f)) }; for (k in 0..2) p(disc(-19f + k * 7, 13f + (k % 2) * 5, 3.6f)) }
        Icon.POUR -> { at(0f, -5f, -14f) { p(smooth(-20f, -7f, -4f, -14f, 14f, -13f, 21f, 0f, 14f, 13f, -4f, 12f, -20f, 7f)); line(open(-4f, -12f, 2f, 11f), tone(c, 0.7f), 3f); line(open(8f, -12f, 14f, 9f), tone(c, 0.7f), 3f) }; p(poly(-20f, 8f, -13f, 5f, -15f, 21f, -21f, 21f, round = 2f)) }
        Icon.LIFT -> { line(open(0f, -23f, 0f, -6f), c, 4f); p(card(-8f, -9f, 16f, 9f, 3f)); line(svg("M0 0V4C0 8 11 7 11 13C11 22 -10 22 -10 12"), c, 6f) }
        Icon.SPRAY -> { p(poly(-22f, 12f, -7f, 3f, -2f, 11f, -17f, 20f, round = 2f)); for (k in 0..2) { val y = -13f + k * 8; line(curve(0f, 3f, 8f + k, y - 4, 19f, y), c, 3.6f, 5f, 6f) } }
        Icon.TOW -> { line(svg("M-2 -21V-7C-2 -1 12 -1 12 9C12 23 -14 23 -14 8"), c, 7f); p(disc(-2f, -20f, 5f)) }
        Icon.ROLL -> { p(disc(0f, -2f, 18f) + disc(0f, -2f, 6f)); p(card(-23f, 17f, 46f, 5f, 2f)) }
        Icon.PARCEL -> { p(card(-18f, -10f, 36f, 27f, 3f)); p(card(-4f, -10f, 8f, 27f, 0f), Tint.tomato); p(smooth(0f, -10f, -13f, -21f, -13f, -8f), Tint.tomato); p(smooth(0f, -10f, 13f, -21f, 13f, -8f), Tint.tomato) }
        Icon.WALL -> { p(card(-19f, -15f, 38f, 30f, 3f)); for (y in intArrayOf(-5, 5)) line(open(-19f, y.toFloat(), 19f, y.toFloat()), tone(c, 0.62f), 2.4f); for (q in listOf(-6f to -15f, 8f to -5f, -9f to -5f, -2f to 5f)) line(open(q.first, q.second, q.first, q.second + 10), tone(c, 0.62f), 2.4f) }
        Icon.ROOF -> p(poly(-23f, 11f, 0f, -15f, 23f, 11f, 13f, 11f, 0f, -3f, -13f, 11f, round = 3f))
        Icon.DOOR -> { p(svg("M-12 20V-8C-12 -26 12 -26 12 -8V20Z")); fill(disc(6f, 4f, 2.6f), tone(c, 0.5f)) }
        Icon.SPONGE -> { p(card(-20f, -8f, 40f, 24f, 8f), Tint.sun); for (q in listOf(-10f to 1f, 3f to 7f, 11f to -1f)) fill(disc(q.first, q.second, 2.6f), tone(Tint.sun, 0.7f)); for (q in listOf(-9f to -13f, 3f to -17f, 13f to -12f)) p(disc(q.first, q.second, 6f), Tint.white) }
    }
}

/** A thick round knob of cardboard with a coloured face. */
fun Pen.knob(r: Float, color: Int, picture: Icon) {
    board(disc(0f, 0f, r), Tint.kraft, r * 0.13f, 1.2f)
    paper(disc(0f, 0f, r * 0.84f), color, 0.7f)
    at(0f, 0f, 0f, r / 38f) { icon(picture) }
}

fun Pen.hand() {
    val s = svg("M-7 -34C-7 -42 7 -42 7 -34V-12L10 -13C14 -15 18 -13 19 -9L22 -8C26 -8 28 -5 28 -1L25 20C23 32 14 36 4 36H0C-8 36 -13 32 -17 26L-28 8C-31 2 -24 -4 -19 1L-7 10Z")
    paper(s, Tint.white, 1.6f)
    for (x in floatArrayOf(7f, 17f)) line(open(x + 1, -8f, x + 1, 4f), 0x55402010, 2.2f)
}
