package com.inkfernstudio.truckhousebuilder.art

import com.inkfernstudio.truckhousebuilder.logic.Badge
import com.inkfernstudio.truckhousebuilder.logic.Driver
import com.inkfernstudio.truckhousebuilder.paper.*

/** A paper animal head, about 64 wide, with its middle at 0, 0. */
fun Pen.head(who: Driver, asleep: Boolean = false, happy: Boolean = true, lift: Float = 0.7f) {
    fun ears(color: Int, inner: Int, vararg spots: Shape) = spots.forEach { paper(it, color, lift); fill(it.moved(it.box.cx * 0.45f, it.box.cy * 0.45f + 1, 0.55f), inner) }
    val coat: Int
    val face: Shape
    when (who) {
        Driver.BEAR -> {
            coat = rgb(0x9C6238)
            ears(coat, rgb(0xE3B98C), disc(-22f, -21f, 11f), disc(22f, -21f, 11f))
            face = smooth(-30f, -8f, -22f, -29f, 0f, -33f, 22f, -29f, 30f, -8f, 30f, 16f, 15f, 29f, -15f, 29f, -30f, 16f)
        }
        Driver.FOX -> {
            coat = rgb(0xE5752C)
            ears(coat, Tint.coal, poly(-31f, -36f, -7f, -23f, -28f, -6f, round = 3f), poly(31f, -36f, 28f, -6f, 7f, -23f, round = 3f))
            face = smooth(-34f, -10f, -18f, -28f, 18f, -28f, 34f, -10f, 28f, 10f, 9f, 29f, 0f, 31f, -9f, 29f, -28f, 10f)
        }
        Driver.RABBIT -> {
            coat = rgb(0xEFE4D2)
            ears(coat, rgb(0xEBA9A4), smooth(-20f, -24f, -26f, -54f, -15f, -62f, -5f, -50f, -5f, -24f), smooth(20f, -24f, 23f, -52f, 14f, -61f, 4f, -50f, 5f, -24f))
            face = smooth(-28f, -10f, -18f, -29f, 18f, -29f, 28f, -10f, 29f, 14f, 14f, 29f, -14f, 29f, -29f, 14f)
        }
        Driver.CAT -> {
            coat = rgb(0x6F7B86)
            ears(coat, rgb(0xEBA9A4), poly(-30f, -37f, -4f, -26f, -28f, -8f, round = 3f), poly(30f, -37f, 28f, -8f, 4f, -26f, round = 3f))
            face = smooth(-32f, -8f, -20f, -28f, 20f, -28f, 32f, -8f, 31f, 14f, 14f, 28f, -14f, 28f, -31f, 14f)
        }
        Driver.FROG -> {
            coat = rgb(0x6EA84F)
            paper(disc(-17f, -24f, 13f), coat, lift)
            paper(disc(17f, -24f, 13f), coat, lift)
            face = smooth(-34f, -2f, -28f, -24f, 0f, -22f, 28f, -24f, 34f, -2f, 32f, 17f, 14f, 28f, -14f, 28f, -32f, 17f)
        }
        Driver.CHICK -> {
            coat = rgb(0xF5C23D)
            paper(poly(-6f, -26f, -13f, -42f, -2f, -34f, 3f, -46f, 6f, -33f, 15f, -38f, 7f, -25f, round = 2f), Tint.orange, lift)
            face = disc(0f, 0f, 30f, 30f)
        }
    }
    paper(face, coat, lift)
    when (who) {
        Driver.BEAR -> paper(disc(0f, 12f, 15f, 11.5f), rgb(0xE9C79C), 0.4f)
        Driver.FOX -> kept { clip(face); paper(smooth(-40f, 2f, -14f, 6f, 0f, 16f, 14f, 6f, 40f, 2f, 40f, 40f, -40f, 40f), Tint.cream, 0.4f) }
        Driver.CAT -> { paper(disc(0f, 12f, 13f, 10f), rgb(0xD9DEE0), 0.4f); crayon(rgb(0x4B555E), 2.6f, 0f, -26f, 0f, -14f); crayon(rgb(0x4B555E), 2.4f, -9f, -25f, -8f, -16f); crayon(rgb(0x4B555E), 2.4f, 9f, -25f, 8f, -16f) }
        Driver.FROG -> { fill(disc(-17f, -25f, 8.5f), Tint.white); fill(disc(17f, -25f, 8.5f), Tint.white) }
        else -> Unit
    }
    val eyeY = if (who == Driver.FROG) -25f else -5f
    val eyeX = if (who == Driver.FROG) 16f else 12.5f
    for (side in intArrayOf(-1, 1)) {
        if (asleep) line(curve(side * eyeX - 5, eyeY, side * eyeX, eyeY + 5, side * eyeX + 5, eyeY), Tint.ink, 2.6f)
        else {
            fill(disc(side * eyeX, eyeY, 4.6f, 5.4f), Tint.ink)
            fill(disc(side * eyeX - 1.4f, eyeY - 2f, 1.7f), Tint.white)
        }
        kept { clip(face); scribble(disc(side * 21f, 9f, 6.5f, 5f), 0x8CE0605A.toInt(), 2.2f, 3.2f) }
    }
    when (who) {
        Driver.CHICK -> paper(poly(-9f, 6f, 0f, 2f, 9f, 6f, 0f, 16f, round = 2f), Tint.orange, 0.5f)
        Driver.FROG -> line(curve(-17f, 5f, 0f, if (happy) 20f else 9f, 17f, 5f), Tint.ink, 2.8f)
        else -> {
            val ny = if (who == Driver.FOX) 15f else 6f
            fill(smooth(-5.5f, ny - 2, 0f, ny - 4, 5.5f, ny - 2, 0f, ny + 5), if (who == Driver.RABBIT) rgb(0xD9736E) else Tint.ink)
            line(curve(-7f, ny + 7, -3.5f, ny + 13, 0f, ny + 6), Tint.ink, 2.3f)
            line(curve(7f, ny + 7, 3.5f, ny + 13, 0f, ny + 6), Tint.ink, 2.3f)
        }
    }
}

/** The whole animal, standing, with its feet at 0, 0. About 110 tall. */
fun Pen.folk(who: Driver, shirt: Sheet, wave: Boolean = false) {
    val coat = when (who) {
        Driver.BEAR -> rgb(0x9C6238); Driver.FOX -> rgb(0xE5752C); Driver.RABBIT -> rgb(0xEFE4D2)
        Driver.CAT -> rgb(0x6F7B86); Driver.FROG -> rgb(0x6EA84F); Driver.CHICK -> rgb(0xF5C23D)
    }
    paper(card(-15f, -13f, 12f, 13f, 3f), coat, 0.5f)
    paper(card(3f, -13f, 12f, 13f, 3f), coat, 0.5f)
    if (wave) at(18f, -40f, -140f) { paper(card(-5f, 0f, 10f, 26f, 5f), coat, 0.5f) } else at(18f, -40f, -18f) { paper(card(-5f, 0f, 10f, 26f, 5f), coat, 0.5f) }
    at(-18f, -40f, 18f) { paper(card(-5f, 0f, 10f, 26f, 5f), coat, 0.5f) }
    paper(poly(-16f, -48f, 16f, -48f, 21f, -10f, -21f, -10f, round = 6f), shirt, 0.7f, 0.6f)
    at(0f, -68f) { head(who) }
}

fun Pen.badge(b: Badge, r: Float, color: Int, lift: Float = 0.6f) {
    val s = when (b) {
        Badge.NONE -> return
        Badge.STAR -> star(0f, 0f, r * 1.1f)
        Badge.HEART -> smooth(0f, r * 1.2f, -r * 1.25f, 0f, -r * 0.9f, -r * 1.05f, 0f, -r * 0.35f, r * 0.9f, -r * 1.05f, r * 1.25f, 0f)
        Badge.BOLT -> poly(r * 0.2f, -r * 1.1f, -r * 0.8f, r * 0.2f, -r * 0.1f, r * 0.2f, -r * 0.3f, r * 1.1f, r * 0.8f, -r * 0.3f, r * 0.1f, -r * 0.3f, r * 0.7f, -r * 1.1f, round = r * 0.08f)
        Badge.FLOWER -> {
            for (i in 0 until 6) at(0f, 0f, i * 60f) { paper(disc(0f, -r * 0.62f, r * 0.42f), color, lift * 0.7f) }
            return paper(disc(0f, 0f, r * 0.4f), Tint.sun, lift * 0.7f)
        }
        Badge.MOON -> svgAt("M20 -90C-60 -90 -90 -40 -90 0C-90 50 -50 90 10 90C50 90 80 65 90 35C20 55 -30 10 -20 -40C-15 -65 0 -82 20 -90Z", r / 95f)
        Badge.LEAF -> smooth(0f, r * 1.2f, -r * 0.95f, r * 0.2f, -r * 0.7f, -r * 0.8f, 0f, -r * 1.35f, r * 0.7f, -r * 0.8f, r * 0.95f, r * 0.2f)
        Badge.DROP -> svgAt("M0 -105C30 -50 70 -10 70 32C70 75 38 100 0 100C-38 100 -70 75 -70 32C-70 -10 -30 -50 0 -105Z", r / 100f)
        Badge.SMILE -> disc(0f, 0f, r)
    }
    paper(s, color, lift)
    when (b) {
        Badge.LEAF -> line(open(0f, r, 0f, -r * 0.6f), tone(color, 0.7f), r * 0.1f)
        Badge.SMILE -> {
            fill(disc(-r * 0.32f, -r * 0.2f, r * 0.12f, r * 0.16f), Tint.ink)
            fill(disc(r * 0.32f, -r * 0.2f, r * 0.12f, r * 0.16f), Tint.ink)
            line(curve(-r * 0.45f, r * 0.2f, 0f, r * 0.75f, r * 0.45f, r * 0.2f), Tint.ink, r * 0.13f)
        }
        else -> Unit
    }
}

fun svgAt(d: String, scale: Float, dx: Float = 0f, dy: Float = 0f) = svg(d).moved(dx, dy, scale)

fun badgeColor(b: Badge) = when (b) {
    Badge.STAR, Badge.SMILE, Badge.MOON -> Tint.sun
    Badge.HEART -> Tint.tomato
    Badge.BOLT -> Tint.sun
    Badge.FLOWER -> Tint.white
    Badge.LEAF -> Tint.leaf
    Badge.DROP -> Tint.cobalt
    Badge.NONE -> Tint.cream
}
