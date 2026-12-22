package com.inkfernstudio.truckhousebuilder.art

import com.inkfernstudio.truckhousebuilder.logic.*
import com.inkfernstudio.truckhousebuilder.paper.*
import kotlin.math.cos
import kotlin.math.sin

/** The colours of the land in one season. */
class Land(val skyTop: Int, val skyLow: Int, val far: Int, val hill: Int, val ground: Int, val crowns: IntArray, val snow: Boolean = false)

fun land(s: Season): Land = when (s) {
    Season.SPRING -> Land(rgb(0xAEDAE0), rgb(0xE3F0E0), rgb(0xA9CFB4), rgb(0x93BE76), rgb(0x79AB5A), intArrayOf(rgb(0xE79BAF), rgb(0x86B75E), rgb(0xF2C0C6)))
    Season.SUMMER -> Land(rgb(0x9FD2DD), rgb(0xF4E9C6), rgb(0x8EBFA6), rgb(0x7DAF60), rgb(0x629A4C), intArrayOf(rgb(0x4F8E4B), rgb(0x6EA84F), rgb(0x3F7E52)))
    Season.AUTUMN -> Land(rgb(0xA9D3D8), rgb(0xFBE3B4), rgb(0xE0B878), rgb(0xE2A146), rgb(0xA3A748), intArrayOf(rgb(0xDD6B2F), rgb(0xF0AB31), rgb(0xBF4A2E)))
    Season.WINTER -> Land(rgb(0xA8C6D6), rgb(0xE8EEEC), rgb(0xBCD3D9), rgb(0xDDE8E8), rgb(0xF1F3EE), intArrayOf(rgb(0x5E9184), rgb(0x477A70), rgb(0x7FA99B)), snow = true)
}

fun Pen.tree(crown: Int, snow: Boolean, kind: Int) {
    when (kind % 3) {
        0 -> {
            paper(poly(-7f, 0f, -5f, -52f, 5f, -52f, 8f, 0f, round = 2f), Tint.kraftDark, 0.7f)
            line(open(0f, -46f, 14f, -66f), Tint.kraftDark, 5f)
            paper(disc(0f, -98f, 44f, 48f, 0.035f), crown, 1.2f)
            for (i in 0..6) crayon(tone(crown, 0.78f), 3f, -24f + i * 9, -84f - (i % 3) * 16, -19f + i * 9, -78f - (i % 3) * 16, -14f + i * 9, -84f - (i % 3) * 16)
            if (snow) paper(smooth(-42f, -112f, -30f, -142f, 0f, -150f, 30f, -142f, 42f, -112f, 22f, -120f, 8f, -112f, -10f, -122f, -26f, -112f), Tint.white, 0.6f)
        }
        1 -> {
            paper(card(-6f, -26f, 12f, 26f, 2f), Tint.kraftDark, 0.7f)
            for (i in 0..2) {
                val w = 44f - i * 10
                val y = -20f - i * 34
                paper(poly(-w, y, 0f, y - 56, w, y, w * 0.5f, y - 5, 0f, y + 2, -w * 0.5f, y - 5, round = 4f), mix(crown, Tint.white, i * 0.07f), 1f)
                if (snow) paper(poly(-w * 0.42f, y - 32, 0f, y - 56, w * 0.42f, y - 32, w * 0.12f, y - 36, -w * 0.1f, y - 31, round = 3f), Tint.white, 0.5f)
            }
        }
        else -> {
            paper(card(-6f, -60f, 12f, 60f, 2f), Tint.kraftDark, 0.7f)
            paper(disc(-20f, -62f, 24f, 24f, 0.04f), tone(crown, 0.9f), 1f)
            paper(disc(22f, -68f, 25f, 25f, 0.04f), tone(crown, 0.9f), 1f)
            paper(disc(0f, -92f, 32f, 30f, 0.04f), crown, 1.1f)
            if (!snow) for (p in listOf(-30f to -58f, -8f to -104f, 14f to -84f, 33f to -72f, -12f to -76f)) fill(disc(p.first, p.second, 3.6f), if (s(crown)) Tint.cream else Tint.tomato)
            if (snow) paper(smooth(-30f, -98f, -18f, -120f, 0f, -125f, 18f, -120f, 30f, -98f, 10f, -106f, -10f, -98f), Tint.white, 0.6f)
        }
    }
}

/** Red berries can't be seen on a red tree. */
private fun s(crown: Int) = ((crown shr 16) and 255) > 170 && ((crown shr 8) and 255) < 120

fun decorBox(d: Decor): Box = when (d) {
    Decor.TREE -> Box(-60f, -164f, 60f, 14f)
    Decor.PINE -> Box(-60f, -160f, 60f, 14f)
    Decor.BUSH -> Box(-50f, -58f, 50f, 14f)
    Decor.TULIPS -> Box(-46f, -62f, 46f, 14f)
    Decor.SUNFLOWER -> Box(-36f, -124f, 36f, 14f)
    Decor.FENCE -> Box(-64f, -62f, 64f, 14f)
    Decor.MAILBOX -> Box(-30f, -84f, 44f, 14f)
    Decor.BENCH -> Box(-56f, -66f, 56f, 14f)
    Decor.LAMP -> Box(-28f, -154f, 28f, 14f)
    Decor.POND -> Box(-76f, -56f, 76f, 26f)
    Decor.KENNEL -> Box(-54f, -84f, 54f, 14f)
    Decor.SWING -> Box(-66f, -136f, 66f, 14f)
    Decor.SNOWMAN -> Box(-44f, -118f, 44f, 14f)
    Decor.PUMPKIN -> Box(-40f, -58f, 40f, 14f)
}

fun Pen.decor(d: Decor) {
    when (d) {
        Decor.TREE -> tree(Tint.leaf, false, 0)
        Decor.PINE -> tree(rgb(0x3F7E62), false, 1)
        Decor.BUSH -> {
            paper(smooth(-40f, 2f, -42f, -26f, -22f, -42f, 0f, -34f, 20f, -46f, 42f, -26f, 40f, 2f), rgb(0x6EA84F), 1f)
            for (i in 0..4) paper(disc(-26f + i * 13, -14f - (i % 2) * 14, 4.2f), Tint.berry, 0.4f)
        }
        Decor.TULIPS -> for (i in 0..3) at(-30f + i * 20, 0f, wobble(i.toFloat(), 2f) * 6) {
            line(open(0f, 0f, 0f, -36f), Tint.leaf, 4f)
            paper(smooth(0f, 0f, -13f, -12f, -10f, -26f, -1f, -8f), Tint.leaf, 0.4f)
            paper(poly(-9f, -32f, -11f, -52f, -4f, -45f, 0f, -54f, 4f, -45f, 11f, -52f, 9f, -32f, 0f, -27f, round = 3f), intArrayOf(Tint.tomato, Tint.sun, Tint.berry, Tint.orange)[i], 0.7f)
        }
        Decor.SUNFLOWER -> {
            line(open(0f, 0f, 1f, -74f), Tint.leaf, 5f)
            paper(smooth(0f, -20f, -26f, -34f, -28f, -50f, -4f, -32f), Tint.leaf, 0.5f)
            paper(smooth(0f, -30f, 24f, -42f, 28f, -56f, 4f, -42f), Tint.leaf, 0.5f)
            at(0f, -88f) {
                for (i in 0 until 12) at(0f, 0f, i * 30f) { paper(smooth(-7f, -10f, 0f, -34f, 7f, -10f), if (i % 2 == 0) Tint.sun else Tint.orange, 0.4f) }
                paper(disc(0f, 0f, 14f), rgb(0x6B4326), 0.6f)
            }
        }
        Decor.FENCE -> {
            for (y in floatArrayOf(-36f, -16f)) paper(card(-58f, y, 116f, 8f, 2f), Tint.cream, 0.6f)
            for (i in 0..4) paper(poly(-52f + i * 23, 0f, -52f + i * 23, -44f, -45f + i * 23, -54f, -38f + i * 23, -44f, -38f + i * 23, 0f, round = 2f), Tint.white, 0.8f)
        }
        Decor.MAILBOX -> {
            paper(card(-4f, -44f, 8f, 44f, 2f), Tint.kraftDark, 0.7f)
            paper(svg("M-24 -42V-58C-24 -78 6 -78 10 -78H20C34 -78 36 -64 36 -58V-42Z"), Tint.tomato, 1f)
            paper(card(-18f, -58f, 24f, 14f, 2f), Tint.white, 0.4f)
            paper(card(28f, -76f, 5f, 24f, 1f), Tint.sun, 0.6f)
        }
        Decor.BENCH -> {
            for (x in floatArrayOf(-40f, 32f)) paper(card(x, -26f, 8f, 26f, 2f), Tint.coal, 0.7f)
            for (y in floatArrayOf(-58f, -44f)) paper(card(-50f, y, 100f, 10f, 3f), Tint.cobalt, 0.7f)
            board(card(-54f, -30f, 108f, 9f, 3f), Tint.kraftLight, 4f, 0.7f)
        }
        Decor.LAMP -> {
            paper(card(-14f, -7f, 28f, 8f, 2f), Tint.coal, 0.6f)
            paper(card(-3.5f, -108f, 7f, 104f, 2f), Tint.coal, 0.7f)
            paper(poly(-13f, -140f, 13f, -140f, 9f, -108f, -9f, -108f, round = 3f), rgb(0xFFE7A6), 0.7f)
            paper(poly(-18f, -138f, 0f, -150f, 18f, -138f, round = 2f), Tint.coal, 0.7f)
        }
        Decor.POND -> {
            paper(smooth(-66f, 4f, -50f, -18f, 0f, -22f, 52f, -17f, 66f, 4f, 40f, 18f, -40f, 18f), rgb(0xD8C294), 0.8f)
            paper(smooth(-56f, 2f, -42f, -13f, 0f, -16f, 44f, -12f, 56f, 3f, 34f, 12f, -34f, 12f), rgb(0x77B7C4), 0.4f, Print.WAVES, 0x80E9F7F5.toInt())
            at(6f, -6f) { duck() }
        }
        Decor.KENNEL -> {
            paper(poly(-36f, 0f, -36f, -44f, 0f, -72f, 36f, -44f, 36f, 0f, round = 3f), Tint.sun, 1f)
            fill(svg("M-17 0V-24C-17 -46 17 -46 17 -24V0Z"), rgb(0x4A2F1F))
            at(0f, -15f, 0f, 0.48f) { dog() }
            paper(poly(-48f, -36f, 0f, -78f, 48f, -36f, 40f, -28f, 0f, -62f, -40f, -28f, round = 3f), Tint.tomato, 1f)
        }
        Decor.SWING -> {
            for (x in floatArrayOf(-46f, 46f)) { line(open(x - 12, 0f, x, -124f), Tint.kraftDark, 7f); line(open(x + 12, 0f, x, -124f), Tint.kraft, 7f) }
            paper(card(-58f, -130f, 116f, 10f, 4f), Tint.tomato, 1f)
            string(open(-16f, -122f, -16f, -34f), 2f)
            string(open(18f, -122f, 18f, -34f), 2f)
            board(card(-23f, -36f, 48f, 7f, 2f), Tint.kraftLight, 4f, 0.8f)
        }
        Decor.SNOWMAN -> {
            paper(disc(0f, -24f, 29f, 26f), Tint.white, 1f)
            paper(disc(0f, -64f, 21f, 20f), Tint.white, 1f)
            paper(poly(-22f, -54f, 22f, -54f, 20f, -45f, 26f, -28f, 14f, -26f, 10f, -44f, -20f, -45f, round = 3f), Tint.tomato, 0.6f)
            for (i in 0..1) { fill(disc(0f, -32f + i * 14, 3f), Tint.coal); fill(disc(-7f + i * 14, -70f, 2.6f), Tint.coal) }
            paper(poly(-2f, -66f, 18f, -61f, -2f, -58f, round = 1f), Tint.orange, 0.5f)
            paper(card(-20f, -87f, 40f, 6f, 2f), Tint.coal, 0.6f)
            paper(card(-13f, -110f, 26f, 25f, 2f), Tint.coal, 0.6f)
        }
        Decor.PUMPKIN -> {
            for (x in floatArrayOf(-18f, 18f, 0f)) paper(disc(x, -20f, 16f, 21f), if (x == 0f) Tint.orange else tone(Tint.orange, 0.9f), 0.7f)
            paper(poly(-4f, -38f, -1f, -52f, 8f, -50f, 4f, -38f, round = 2f), Tint.leaf, 0.6f)
        }
    }
}

fun Pen.duck() {
    paper(smooth(-20f, -8f, -12f, -14f, 6f, -12f, 10f, -26f, 22f, -26f, 22f, -12f, 14f, 2f, -10f, 3f), Tint.white, 0.6f)
    paper(poly(22f, -20f, 32f, -17f, 22f, -13f, round = 1f), Tint.orange, 0.4f)
    fill(disc(16f, -20f, 2f), Tint.ink)
    line(curve(-10f, -7f, -2f, 0f, 6f, -7f), Tint.kraftDark, 2f)
}

fun Pen.dog() {
    paper(smooth(-26f, -8f, -16f, -26f, 16f, -26f, 26f, -8f, 24f, 16f, 8f, 26f, -8f, 26f, -24f, 16f), rgb(0xE7CDA5), 0.6f)
    paper(smooth(-22f, -24f, -36f, -16f, -34f, 10f, -22f, 4f), rgb(0x8A5A36), 0.6f)
    paper(smooth(22f, -24f, 36f, -16f, 34f, 10f, 22f, 4f), rgb(0x8A5A36), 0.6f)
    for (x in floatArrayOf(-10f, 10f)) fill(disc(x, -4f, 3.6f), Tint.ink)
    fill(disc(0f, 7f, 5.5f, 4f), Tint.ink)
    line(curve(-7f, 14f, 0f, 20f, 7f, 14f), Tint.ink, 2.4f)
}

/** Animals beside the road. Feet at 0, 0. */
fun Pen.critter(kind: Int) {
    when (kind % 4) {
        0 -> { // sheep
            for (x in floatArrayOf(-16f, -6f, 8f, 17f)) paper(card(x - 3, -15f, 6f, 15f, 2f), Tint.coal, 0.4f)
            paper(smooth(-30f, -20f, -32f, -36f, -18f, -48f, 0f, -46f, 16f, -50f, 30f, -38f, 30f, -20f, 14f, -10f, -14f, -10f), Tint.white, 1f)
            for (i in 0..5) line(curve(-20f + i * 8, -30f + (i % 2) * 8, -16f + i * 8, -36f + (i % 2) * 8, -12f + i * 8, -30f + (i % 2) * 8), rgb(0xD5C8AE), 2f)
            paper(smooth(24f, -46f, 40f, -48f, 47f, -36f, 40f, -24f, 28f, -28f), Tint.coal, 0.7f)
            fill(disc(37f, -38f, 2.6f), Tint.white)
        }
        1 -> { // cow
            for (x in floatArrayOf(-26f, -14f, 12f, 22f)) paper(card(x - 4, -18f, 8f, 18f, 2f), Tint.cream, 0.4f)
            val b = smooth(-36f, -20f, -36f, -52f, 0f, -54f, 30f, -52f, 32f, -20f, 0f, -14f)
            paper(b, Tint.cream, 1f)
            kept { clip(b); paper(disc(-18f, -42f, 13f, 10f), Tint.coal, 0.3f); paper(disc(12f, -28f, 11f, 9f), Tint.coal, 0.3f) }
            paper(smooth(16f, -64f, 48f, -70f, 56f, -48f, 46f, -34f, 20f, -34f), Tint.cream, 0.8f)
            paper(disc(46f, -44f, 10f, 7.5f), rgb(0xEBA9A4), 0.4f)
            fill(disc(38f, -56f, 3f), Tint.ink)
            paper(poly(26f, -63f, 12f, -70f, 20f, -54f, round = 2f), Tint.coal, 0.4f)
        }
        2 -> { // hen
            line(open(-3f, -10f, -3f, 0f), Tint.orange, 3f); line(open(6f, -10f, 6f, 0f), Tint.orange, 3f)
            paper(smooth(-26f, -36f, -14f, -26f, 4f, -28f, 10f, -44f, 22f, -42f, 22f, -20f, 8f, -6f, -12f, -8f), rgb(0xC96F3C), 0.9f)
            paper(poly(10f, -42f, 9f, -51f, 14f, -47f, 18f, -53f, 20f, -42f, round = 1f), Tint.tomato, 0.4f)
            paper(poly(22f, -36f, 31f, -32f, 22f, -29f, round = 1f), Tint.sun, 0.4f)
            fill(disc(17f, -36f, 2.3f), Tint.ink)
        }
        else -> at(0f, -3f, 0f, 1.25f) { duck() }
    }
}

fun Pen.cloud(k: Int) {
    val s = if (k % 2 == 0) smooth(-52f, 12f, -58f, -6f, -36f, -18f, -20f, -34f, 6f, -32f, 18f, -20f, 40f, -22f, 56f, -4f, 48f, 13f)
    else smooth(-38f, 10f, -44f, -6f, -24f, -16f, -6f, -28f, 16f, -20f, 38f, -14f, 42f, 8f)
    paper(s, Tint.white, 1.6f)
}

fun Pen.sunFace(r: Float = 34f) {
    for (i in 0 until 12) at(0f, 0f, i * 30f) { paper(poly(-r * 0.17f, -r * 1.06f, 0f, -r * (if (i % 2 == 0) 1.5f else 1.34f), r * 0.17f, -r * 1.06f, round = 2f), if (i % 2 == 0) Tint.orange else Tint.sun, 0.7f) }
    paper(disc(0f, 0f, r), Tint.sun, 1.4f)
    for (x in intArrayOf(-1, 1)) { fill(disc(x * r * 0.32f, -r * 0.1f, r * 0.09f, r * 0.12f), Tint.ink); scribble(disc(x * r * 0.56f, r * 0.2f, r * 0.17f, r * 0.13f), 0x99E0605A.toInt(), 2f, 3f) }
    line(curve(-r * 0.28f, r * 0.22f, 0f, r * 0.5f, r * 0.28f, r * 0.22f), Tint.ink, r * 0.075f)
}

fun Pen.moonFace(r: Float = 34f) {
    paper(disc(0f, 0f, r), rgb(0xF7E9BE), 1.4f)
    for (c in listOf(Triple(-0.45f, -0.5f, 0.15f), Triple(0.5f, -0.35f, 0.11f), Triple(0.35f, 0.62f, 0.13f))) fill(disc(r * c.first, r * c.second, r * c.third), rgb(0xE5D19B))
    for (x in intArrayOf(-1, 1)) line(curve(x * r * 0.34f - r * 0.12f, -r * 0.05f, x * r * 0.34f, r * 0.1f, x * r * 0.34f + r * 0.12f, -r * 0.05f), Tint.ink, r * 0.075f)
    line(curve(-r * 0.16f, r * 0.3f, 0f, r * 0.44f, r * 0.16f, r * 0.3f), Tint.ink, r * 0.07f)
}

/** Windmill body, foot at 0, 0. Its sails turn, so they are drawn by [sails]. */
fun Pen.mill() {
    paper(poly(-34f, 0f, -22f, -110f, 22f, -110f, 34f, 0f, round = 3f), Tint.cream, 1.2f)
    paper(svg("M-27 -106C-22 -142 22 -142 27 -106Z"), Tint.tomato, 1f)
    paper(svg("M-11 0V-24C-11 -38 11 -38 11 -24V0Z"), Tint.cobalt, 0.6f)
    paper(card(-8f, -78f, 16f, 18f, 3f), rgb(0x9CC8C6), 0.4f)
}

fun Pen.sails() {
    for (i in 0..3) at(0f, 0f, i * 90f) {
        paper(card(-2.5f, -78f, 5f, 76f, 1f), Tint.kraftDark, 0.6f)
        paper(card(2f, -76f, 18f, 58f, 2f), Tint.white, 0.8f, Print.CHECKS, 0x409A6B3F, 0.7f)
    }
    brass(0f, 0f, 7f)
}

fun Pen.kiteShape(c: Int) {
    paper(poly(0f, -26f, 18f, -4f, 0f, 26f, -18f, -4f, round = 2f), c, 0.8f)
    line(open(0f, -24f, 0f, 24f), Tint.cream, 2f)
    line(open(-16f, -4f, 16f, -4f), Tint.cream, 2f)
}

/** Small things to spot on a drive. They end up on the string in the album. */
fun Pen.find(f: Find) {
    when (f) {
        Find.KITE -> kiteShape(Tint.tomato)
        Find.BALLOON -> { paper(smooth(-20f, -14f, -14f, -34f, 14f, -34f, 20f, -14f, 6f, 8f, 0f, 12f, -6f, 8f), Tint.cobalt, 1f); paper(poly(-5f, 14f, 0f, 8f, 5f, 14f, round = 1f), Tint.cobalt, 0.4f); string(svg("M0 14Q8 22 0 30"), 1.6f) }
        Find.SNAIL -> { paper(smooth(-28f, 16f, 18f, 16f, 28f, -6f, 22f, -10f, 14f, 4f, -20f, 8f), rgb(0xE7CDA5), 0.7f); paper(disc(-4f, -4f, 17f), Tint.orange, 0.9f); line(svg("M-4 -4C2 -4 2 -12 -6 -12C-16 -12 -16 4 -4 5C10 6 10 -14 0 -17"), Tint.cream, 3f); fill(disc(23f, -6f, 2f), Tint.ink) }
        Find.MUSHROOM -> { paper(poly(-8f, 24f, -6f, -4f, 6f, -4f, 8f, 24f, round = 4f), Tint.cream, 0.6f); paper(svg("M-27 0C-24 -34 24 -34 27 0Z"), Tint.tomato, 1f); for (p in listOf(-12f to -10f, 4f to -18f, 14f to -7f)) fill(disc(p.first, p.second, 4f), Tint.white) }
        Find.ACORN -> { paper(smooth(-15f, -6f, 15f, -6f, 12f, 14f, 0f, 28f, -12f, 14f), Tint.kraft, 0.9f); paper(svg("M-20 -4C-18 -24 18 -24 20 -4Z"), Tint.kraftDark, 0.8f, Print.SCALES, 0x55000000, 0.6f); line(open(0f, -20f, 3f, -28f), Tint.kraftDark, 4f) }
        Find.BOAT -> { paper(poly(-28f, 6f, 28f, 6f, 16f, 22f, -16f, 22f, round = 4f), Tint.cobalt, 0.9f); paper(poly(-2f, 2f, -2f, -30f, -22f, 2f, round = 2f), Tint.white, 0.7f); paper(poly(4f, 2f, 4f, -24f, 20f, 2f, round = 2f), Tint.sun, 0.7f) }
        Find.BUTTERFLY -> { for (s in intArrayOf(-1, 1)) at(0f, 0f, 0f, s.toFloat(), 1f) { paper(smooth(2f, -4f, 10f, -26f, 28f, -22f, 24f, 0f, 6f, 2f), Tint.berry, 0.8f); paper(smooth(2f, 2f, 20f, 2f, 20f, 20f, 6f, 16f), Tint.sun, 0.7f); fill(disc(17f, -13f, 4f), Tint.cream) }; paper(card(-3f, -14f, 6f, 32f, 3f), Tint.coal, 0.5f) }
        Find.TEAPOT -> { paper(disc(0f, 4f, 21f, 17f), Tint.mint, 0.9f); line(svg("M18 -2C34 -6 34 14 18 13"), tone(Tint.mint, 0.8f), 5f); paper(poly(-18f, 2f, -34f, -12f, -28f, -14f, -14f, -4f, round = 2f), Tint.mint, 0.6f); paper(card(-10f, -18f, 20f, 6f, 3f), Tint.tomato, 0.5f); fill(disc(0f, -21f, 4f), Tint.tomato) }
        Find.ROCKET -> { paper(poly(-18f, 22f, -8f, 0f, 8f, 0f, 18f, 22f, round = 2f), Tint.tomato, 0.7f); paper(smooth(-11f, 18f, -12f, -12f, 0f, -34f, 12f, -12f, 11f, 18f), Tint.white, 0.9f); fill(disc(0f, -7f, 6f), Tint.cobalt); paper(poly(-6f, 20f, 6f, 20f, 0f, 34f, round = 1f), Tint.sun, 0.4f) }
        Find.FISH -> { paper(poly(14f, 0f, 32f, -15f, 28f, 0f, 32f, 15f, round = 3f), Tint.orange, 0.6f); paper(smooth(-30f, 0f, -14f, -18f, 10f, -14f, 22f, 0f, 10f, 14f, -14f, 18f), Tint.orange, 0.9f, Print.SCALES, 0x60FFF0D0, 0.6f); fill(disc(-16f, -4f, 3f), Tint.ink) }
        Find.CROWN -> { paper(poly(-26f, 18f, -28f, -16f, -13f, 0f, 0f, -24f, 13f, 0f, 28f, -16f, 26f, 18f, round = 2f), Tint.sun, 0.9f); for (x in intArrayOf(-14, 0, 14)) fill(disc(x.toFloat(), 9f, 3.6f), Tint.tomato) }
        Find.PEAR -> { paper(smooth(0f, 28f, -22f, 20f, -20f, 0f, -9f, -14f, 0f, -24f, 9f, -14f, 20f, 0f, 22f, 20f), rgb(0xA9BF45), 0.9f); line(open(0f, -20f, 3f, -31f), Tint.kraftDark, 4f); paper(smooth(4f, -26f, 18f, -36f, 20f, -26f), Tint.leaf, 0.4f) }
    }
}

/** A hot-air balloon cut from three sheets, hanging on a string. */
fun Pen.airship(a: Int, b: Int) {
    paper(poly(-12f, 58f, 12f, 58f, 10f, 76f, -10f, 76f, round = 3f), Tint.kraft, 0.8f)
    for (x in intArrayOf(-1, 1)) line(open(x * 11f, 58f, x * 20f, 34f), Tint.kraftDark, 2f)
    val s = smooth(0f, -58f, -44f, -52f, -56f, -8f, -34f, 26f, -14f, 42f, 14f, 42f, 34f, 26f, 56f, -8f, 44f, -52f)
    paper(s, a, 1.6f)
    kept { clip(s); paper(smooth(0f, -70f, -24f, -40f, -24f, 0f, -10f, 50f, 10f, 50f, 24f, 0f, 24f, -40f), b, 0.7f); paper(card(-70f, -14f, 140f, 11f, 1f), Tint.cream, 0.4f) }
}

fun ray(a: Float, r: Float) = cos(a) * r to sin(a) * r
