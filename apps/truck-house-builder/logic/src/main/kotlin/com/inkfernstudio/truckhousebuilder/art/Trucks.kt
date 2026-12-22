package com.inkfernstudio.truckhousebuilder.art

import com.inkfernstudio.truckhousebuilder.logic.*
import com.inkfernstudio.truckhousebuilder.paper.*

/**
 * One cut-out piece of a truck or a house. A truck is 340 wide, faces right, and stands on y = 210.
 * [x], [y] is the middle of the piece on the finished truck. It is drawn around its own middle.
 */
class Piece<T>(
    val id: String,
    val fits: String,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val z: Int,
    val given: Boolean = false,
    val group: Int = 0,
    val draw: Pen.(T) -> Unit,
) {
    val box = boxAt(0f, 0f, w, h).grow(9f)
    val wheel get() = fits == "wheel" || fits == "drum" || fits == "wheels"
}

const val TRUCK_W = 340f
const val GROUND = 210f

private fun wheel(id: String, x: Float, r: Float = 32f, z: Int = 6) = Piece<Livery>(id, "wheel", x, GROUND - r, r * 2, r * 2, z) { tyre(r, it) }

fun Pen.tyre(r: Float, livery: Livery) {
    paper(disc(0f, 0f, r), Tint.coal, 0.9f)
    for (i in 0 until 14) at(0f, 0f, i * 360f / 14) { line(open(0f, -r * 0.98f, 0f, -r * 0.84f), rgb(0x625A56), r * 0.07f) }
    paper(disc(0f, 0f, r * 0.66f), Tint.kraftLight, 0.6f)
    val hub = sheet(livery.paper).pair
    for (i in 0 until 5) at(0f, 0f, i * 72f) { paper(disc(0f, -r * 0.38f, r * 0.13f), hub, 0.3f) }
    brass(0f, 0f, r * 0.17f)
}

/** The driver looking out of a window cut into the cab. */
private fun Pen.window(s: Shape, livery: Livery, size: Float = 0.62f) {
    fill(s, rgb(0x6B4A35))
    kept {
        clip(s)
        wash(s, rgb(0xDDF0EC), rgb(0xA9CFCB))
        at(s.box.cx - 2, s.box.cy + s.box.height * 0.16f, 0f, size) { head(livery.driver, lift = 0.8f) }
        at(1f, 2.6f) { line(s, 0x66301400, 5f) }
        line(open(s.box.right - 9, s.box.top - 2, s.box.right - 21, s.box.bottom + 2), 0x59FFFFFF, 5f)
    }
    line(s, 0x40200A00, 1.4f)
}

/** A sticker is cream when it would vanish on paper of its own colour. */
private fun stickerColor(l: Livery, on: Int = sheet(l.paper).color) = badgeColor(l.badge).let { if (it == on) Tint.cream else it }

private fun Pen.headlight(x: Float, y: Float) {
    paper(disc(x, y, 7f), Tint.white, 0.5f)
    fill(disc(x, y, 4.4f), rgb(0xFFD873))
}

private fun Pen.beacon(x: Float, y: Float) {
    paper(card(x - 9, y - 12, 18f, 13f, 5f), Tint.orange, 0.6f)
    paper(card(x - 12, y - 1, 24f, 5f, 2f), Tint.coal, 0.4f)
}

private fun Pen.handle(x: Float, y: Float) = line(open(x, y, x + 9, y), Tint.coal, 3f)

private fun Pen.stripes(s: Shape) = paper(s, Tint.sun, 0.4f).also {
    kept {
        clip(s)
        var x = s.box.left - s.box.height
        while (x < s.box.right) {
            fill(poly(x, s.box.bottom + 2, x + s.box.height + 4, s.box.top - 2, x + s.box.height + 13, s.box.top - 2, x + 9, s.box.bottom + 2, round = 0f), Tint.coal)
            x += 19
        }
    }
}

/** A plain truck cab with the front on the right. Drawn around the middle of an 86 by 112 card. */
private fun cab(x: Float, y: Float = 122f, beacon: Boolean = false, z: Int = 5) = Piece<Livery>("cab", "cab", x, y, 92f, 118f + if (beacon) 24 else 0, z) { l ->
    val s = sheet(l.paper)
    if (beacon) beacon(-6f, -56f)
    paper(poly(-42f, -56f, 20f, -56f, 38f, -8f, 43f, -2f, 43f, 52f, -42f, 52f, round = 8f), s, 1f)
    window(poly(-31f, -45f, 15f, -45f, 29f, -6f, -31f, -6f, round = 6f), l)
    line(open(-34f, 2f, -34f, 46f, 14f, 46f, 14f, 2f), tone(s.color, 0.72f), 1.8f, 5f, 4f)
    handle(0f, 14f)
    headlight(34f, 22f)
    paper(card(-46f, 42f, 94f, 13f, 4f), s.pair, 0.6f)
}

private fun chassis(from: Float, to: Float, y: Float = 172f) = Piece<Livery>("chassis", "chassis", (from + to) / 2, y, to - from, 26f, 1, given = true) {
    board(card(-(to - from) / 2, -10f, to - from, 14f, 4f), Tint.kraft, 6f, 0.8f)
}

fun pieces(t: Truck): List<Piece<Livery>> = PIECES.getValue(t)

private val PIECES: Map<Truck, List<Piece<Livery>>> = mapOf(
    Truck.DIGGER to listOf(
        Piece("tracks", "tracks", 122f, 180f, 196f, 62f, 2, given = true) {
            paper(smooth(-96f, -26f, 96f, -26f, 104f, 0f, 92f, 29f, -92f, 29f, -104f, 0f), Tint.coal, 1f)
            line(smooth(-88f, -20f, 88f, -20f, 96f, 0f, 84f, 23f, -84f, 23f, -96f, 0f), rgb(0x7A706A), 4f, 7f, 6f)
            for (i in -2..2) { paper(disc(i * 34f, 3f, 14f), Tint.kraftLight, 0.5f); brass(i * 34f, 3f, 4.5f) }
        },
        Piece("engine", "engine", 68f, 112f, 96f, 82f, 3) { l ->
            val s = sheet(l.paper)
            paper(card(-34f, -40f, 12f, 26f, 4f), Tint.coal, 0.6f)
            paper(poly(-44f, -14f, -30f, -24f, 46f, -24f, 46f, 38f, -40f, 38f, round = 9f), s, 1f)
            for (i in 0..3) line(open(-30f, -8f + i * 9, 0f, -8f + i * 9), tone(s.color, 0.62f), 3.4f)
            stripes(card(-42f, 24f, 88f, 13f, 3f))
        },
        Piece("cab", "cab", 142f, 98f, 88f, 112f, 5) { l ->
            val s = sheet(l.paper)
            paper(poly(-34f, -52f, 26f, -52f, 38f, 0f, 38f, 52f, -36f, 52f, round = 8f), s, 1f)
            window(poly(-24f, -42f, 19f, -42f, 28f, 4f, -24f, 4f, round = 6f), l)
            handle(-20f, 18f)
            at(8f, 28f) { badge(l.badge, 14f, stickerColor(l)) }
        },
        Piece("boom", "boom", 226f, 74f, 134f, 110f, 4) { l ->
            val s = sheet(l.paper)
            paper(poly(-60f, 46f, -40f, 50f, 0f, -26f, 58f, -34f, 58f, -52f, -12f, -48f, -30f, -32f, round = 8f), s, 1f)
            line(open(-34f, 30f, -4f, -28f), tone(s.color, 0.62f), 3f, 7f, 5f)
            brass(-48f, 40f, 6f)
        },
        Piece("bucket", "bucket", 283f, 98f, 84f, 128f, 5) {
            paper(poly(-8f, -58f, 8f, -58f, 6f, 22f, -10f, 22f, round = 5f), Tint.kraftLight, 0.8f)
            paper(poly(-34f, 12f, 20f, 8f, 24f, 34f, 10f, 54f, -20f, 54f, -36f, 34f, round = 6f), Tint.coal, 1f)
            for (i in 0..3) paper(poly(-34f + i * 12, 48f, -25f + i * 12, 48f, -30f + i * 12, 62f, round = 1f), Tint.cream, 0.4f)
            brass(0f, -48f, 5.5f)
            brass(-2f, 18f, 5f)
        },
        Piece("lamp", "lamp", 142f, 36f, 40f, 24f, 6) { beacon(0f, 8f) },
    ),
    Truck.TIPPER to listOf(
        chassis(14f, 318f),
        Piece("bed", "bed", 112f, 104f, 210f, 112f, 4) { l ->
            val s = sheet(l.paper)
            paper(smooth(-84f, -18f, -60f, -44f, -30f, -36f, 0f, -58f, 34f, -40f, 58f, -46f, 80f, -18f, 80f, 0f, -84f, 0f), rgb(0xA9774A), 0.8f)
            for (i in 0..8) paper(disc(-62f + i * 15f, -24f + wobble(i.toFloat(), 1f) * 9, 6f), if (i % 2 == 0) Tint.kraftDark else Tint.kraftLight, 0.3f)
            paper(poly(-100f, -22f, 92f, -22f, 98f, -50f, 104f, -50f, 100f, 46f, -78f, 46f, round = 7f), s, 1f)
            for (i in 0..3) paper(card(-62f + i * 40f, -14f, 9f, 52f, 3f), s.pair, 0.5f)
            paper(card(-100f, -26f, 200f, 10f, 3f), s.pair, 0.6f)
            at(74f, 14f) { badge(l.badge, 14f, stickerColor(l)) }
        },
        cab(268f),
        wheel("wheel1", 62f), wheel("wheel2", 134f), wheel("wheel3", 264f),
        Piece("pipe", "pipe", 214f, 70f, 20f, 74f, 3) { paper(card(-6f, -34f, 12f, 68f, 5f), Tint.kraftLight, 0.7f); paper(card(-8f, -36f, 16f, 10f, 3f), Tint.coal, 0.5f) },
    ),
    Truck.MIXER to listOf(
        chassis(14f, 318f),
        Piece("stand", "stand", 118f, 138f, 170f, 60f, 2) {
            paper(poly(-80f, 26f, -66f, -24f, -46f, -24f, -40f, 10f, 46f, 10f, 54f, -4f, 76f, -4f, 80f, 26f, round = 5f), Tint.kraftDark, 0.8f)
        },
        Piece("drum", "drumbody", 118f, 88f, 196f, 118f, 4) { drum(it, 0f) },
        cab(268f),
        Piece("chute", "chute", 22f, 118f, 62f, 74f, 5) {
            paper(poly(18f, -34f, 30f, -26f, -8f, 32f, -26f, 34f, -28f, 22f, round = 4f), Tint.kraftLight, 0.9f)
            line(open(20f, -24f, -14f, 26f), Tint.kraftDark, 3f)
        },
        wheel("wheel1", 62f), wheel("wheel2", 134f), wheel("wheel3", 264f),
    ),
    Truck.CRANE to listOf(
        chassis(10f, 326f),
        Piece("deck", "deck", 104f, 146f, 184f, 44f, 3) { l ->
            val s = sheet(l.paper)
            paper(card(-90f, -18f, 180f, 38f, 7f), s, 1f)
            stripes(card(-88f, 4f, 176f, 13f, 3f))
        },
        Piece("turret", "turret", 76f, 104f, 90f, 62f, 4) { l ->
            val s = sheet(l.paper)
            paper(poly(-40f, 26f, -40f, -12f, -20f, -26f, 38f, -26f, 38f, 26f, round = 8f), s.pair, 1f)
            at(-8f, 2f) { badge(l.badge, 15f, stickerColor(l, s.pair).let { if (it == s.pair) Tint.tomato else it }) }
            brass(24f, -10f, 6f)
        },
        Piece("boom", "boom", 182f, 58f, 220f, 92f, 7) { l ->
            val s = sheet(l.paper)
            paper(poly(-100f, 26f, -94f, 42f, 104f, -24f, 98f, -42f, round = 5f), s, 1f)
            for (i in 0..6) line(open(-82f + i * 25f, 32f - i * 8.3f, -72f + i * 25f, 14f - i * 8.3f, -58f + i * 25f, 24f - i * 8.3f), s.pair, 3f)
            paper(disc(98f, -32f, 9f), Tint.coal, 0.5f)
            brass(98f, -32f, 4.5f)
        },
        cab(272f, 126f),
        Piece("hook", "hook", 284f, 52f, 34f, 62f, 8) {
            string(open(0f, -30f, 0f, 6f))
            paper(card(-9f, 2f, 18f, 12f, 4f), Tint.sun, 0.6f)
            line(svg("M0 14V18C0 22 9 20 9 26C9 33 -8 33 -8 25"), Tint.coal, 5f)
        },
        wheel("wheel1", 56f), wheel("wheel2", 126f), wheel("wheel3", 270f),
    ),
    Truck.FIRE to listOf(
        chassis(12f, 326f),
        Piece("body", "body", 116f, 126f, 208f, 92f, 3) { l ->
            val s = sheet(l.paper)
            paper(card(-100f, -40f, 200f, 82f, 8f), s, 1f)
            for (i in 0..1) { paper(card(-88f + i * 62f, -28f, 54f, 42f, 4f), Tint.kraftPale, 0.6f); for (k in 0..3) line(open(-84f + i * 62f, -20f + k * 9, -38f + i * 62f, -20f + k * 9), Tint.kraftDark, 1.8f) }
            paper(disc(66f, -6f, 23f), Tint.sun, 0.8f)
            for (r in intArrayOf(17, 12, 7)) line(disc(66f, -6f, r.toFloat()), tone(Tint.sun, 0.72f), 2.4f)
            brass(66f, -6f, 4f)
            paper(card(-100f, 22f, 200f, 11f, 3f), s.pair, 0.5f)
        },
        cab(270f, beacon = true),
        Piece("ladder", "ladder", 116f, 68f, 226f, 34f, 5) {
            for (i in 0..8) line(open(-96f + i * 24f, -9f, -96f + i * 24f, 9f), Tint.kraftDark, 4f)
            paper(card(-108f, -14f, 216f, 7f, 3f), Tint.cream, 0.7f)
            paper(card(-108f, 7f, 216f, 7f, 3f), Tint.cream, 0.7f)
        },
        Piece("bell", "bell", 224f, 98f, 32f, 36f, 6) {
            paper(smooth(-14f, 12f, -9f, -14f, 0f, -18f, 9f, -14f, 14f, 12f), Tint.brass, 0.8f)
            paper(card(-14f, 7f, 28f, 6f, 3f), tone(Tint.brass, 0.8f), 0.4f)
            fill(disc(0f, 15f, 3f), Tint.coal)
        },
        wheel("wheel1", 66f, 34f), wheel("wheel2", 266f, 34f),
    ),
    Truck.TOW to listOf(
        chassis(14f, 322f),
        Piece("body", "body", 116f, 146f, 200f, 52f, 3) { l ->
            val s = sheet(l.paper)
            paper(poly(-98f, -10f, -70f, -10f, -64f, -22f, 98f, -22f, 98f, 24f, -98f, 24f, round = 6f), s, 1f)
            stripes(card(-96f, 10f, 192f, 12f, 3f))
            at(66f, -6f) { badge(l.badge, 13f, stickerColor(l)) }
        },
        Piece("arm", "arm", 96f, 84f, 176f, 96f, 4) { l ->
            val s = sheet(l.paper)
            paper(poly(50f, 44f, 72f, 44f, 56f, -18f, 40f, -18f, round = 4f), s.pair, 0.8f)
            paper(poly(80f, 40f, 70f, 28f, -76f, -42f, -82f, -28f, round = 5f), Tint.kraftLight, 1f)
            line(open(60f, 26f, -66f, -34f), Tint.kraftDark, 2.4f, 8f, 6f)
            brass(-74f, -34f, 5f)
            brass(48f, -8f, 5f)
        },
        cab(262f, beacon = true),
        Piece("hook", "hook", 22f, 88f, 34f, 74f, 8) {
            string(open(0f, -36f, 0f, 12f))
            paper(card(-9f, 8f, 18f, 11f, 4f), Tint.tomato, 0.6f)
            line(svg("M0 19V23C0 27 9 25 9 31C9 38 -8 38 -8 30"), Tint.coal, 5f)
        },
        wheel("wheel1", 78f, 33f), wheel("wheel2", 260f, 33f),
    ),
    Truck.ROLLER to listOf(
        Piece("frame", "frame", 176f, 160f, 268f, 40f, 1, given = true) {
            board(poly(-128f, -12f, 128f, -12f, 128f, 8f, -128f, 8f, round = 5f), Tint.kraft, 6f, 0.8f)
        },
        Piece("engine", "engine", 82f, 116f, 122f, 86f, 3) { l ->
            val s = sheet(l.paper)
            paper(poly(-56f, 40f, -56f, -8f, -40f, -24f, 58f, -24f, 58f, 40f, round = 10f), s, 1f)
            paper(card(-30f, -42f, 11f, 24f, 4f), Tint.coal, 0.6f)
            for (i in 0..3) line(open(-42f, -8f + i * 9, -14f, -8f + i * 9), tone(s.color, 0.62f), 3.4f)
            at(24f, 6f) { badge(l.badge, 17f, stickerColor(l)) }
        },
        Piece("cab", "cab", 180f, 96f, 104f, 120f, 4) { l ->
            val s = sheet(l.paper)
            paper(card(-40f, -40f, 8f, 60f, 2f), Tint.coal, 0.6f)
            paper(card(34f, -40f, 8f, 60f, 2f), Tint.coal, 0.6f)
            at(-2f, -10f, 0f, 0.72f) { head(l.driver) }
            paper(card(-46f, 12f, 92f, 44f, 7f), s, 1f)
            line(open(24f, 14f, 30f, -8f), Tint.coal, 4f)
            line(open(20f, -10f, 40f, -6f), Tint.coal, 5f)
            paper(card(-50f, -54f, 102f, 17f, 7f), s.pair, 1f)
        },
        Piece("fork", "fork", 262f, 146f, 86f, 56f, 7) { l ->
            val s = sheet(l.paper)
            paper(poly(-40f, -24f, 6f, -24f, 32f, 10f, 24f, 24f, 8f, 20f, -10f, -4f, -40f, -4f, round = 6f), s, 1f)
        },
        Piece("drum", "drum", 278f, 162f, 96f, 96f, 5) { l ->
            paper(disc(0f, 0f, 47f), Tint.kraftLight, 1f)
            line(disc(0f, 0f, 41f), Tint.kraftDark, 3f)
            for (i in 0 until 4) at(0f, 0f, i * 90f) { paper(poly(-8f, -33f, 8f, -33f, 5f, -14f, -5f, -14f, round = 4f), sheet(l.paper).pair, 0.5f) }
            brass(0f, 0f, 7f)
        },
        Piece("wheel1", "wheel", 78f, 168f, 84f, 84f, 6) { tyre(42f, it) },
    ),
    Truck.VAN to listOf(
        chassis(14f, 318f),
        Piece("body", "body", 122f, 108f, 220f, 122f, 3) { l ->
            val s = sheet(l.paper)
            paper(poly(-104f, -52f, 104f, -52f, 104f, 56f, -104f, 56f, round = 10f), s, 1f)
            paper(card(-104f, 34f, 208f, 12f, 3f), s.pair, 0.5f)
            line(open(-88f, -40f, -88f, 26f), tone(s.color, 0.7f), 2f, 6f, 5f)
        },
        Piece("sign", "sign", 128f, 98f, 96f, 72f, 4) { l ->
            paper(card(-42f, -30f, 84f, 60f, 8f), Tint.cream, 0.9f)
            at(0f, 0f) { badge(if (l.badge == Badge.NONE) Badge.SMILE else l.badge, 20f, stickerColor(l)) }
            tape(-38f, -28f, 28f, 11f, -38f)
            tape(38f, -28f, 28f, 11f, 38f)
        },
        Piece("cab", "cab", 268f, 122f, 104f, 122f, 5) { l ->
            val s = sheet(l.paper)
            paper(poly(-44f, -56f, 8f, -56f, 30f, -10f, 48f, 0f, 48f, 52f, -44f, 52f, round = 10f), s, 1f)
            window(poly(-33f, -45f, 4f, -45f, 21f, -6f, -33f, -6f, round = 6f), l, 0.56f)
            handle(-28f, 12f)
            headlight(39f, 20f)
            paper(card(-46f, 42f, 98f, 13f, 4f), s.pair, 0.6f)
        },
        Piece("parcel", "parcel", 96f, 32f, 88f, 54f, 2) {
            board(card(-38f, -20f, 76f, 38f, 3f), Tint.kraftLight, 4f, 0.7f)
            paper(card(-6f, -20f, 12f, 42f, 1f), Tint.tomato, 0.3f)
            paper(smooth(0f, -20f, -20f, -30f, -18f, -14f), Tint.tomato, 0.4f)
            paper(smooth(0f, -20f, 20f, -30f, 18f, -14f), Tint.tomato, 0.4f)
        },
        wheel("wheel1", 70f), wheel("wheel2", 262f),
    ),
)

/** The concrete drum. [spin] from 0 to 1 slides the stripes round it. */
fun Pen.drum(l: Livery, spin: Float) = at(0f, 0f, -9f) {
    val s = sheet(l.paper)
    val shape = smooth(-92f, -22f, -40f, -50f, 34f, -56f, 78f, -28f, 86f, 0f, 78f, 28f, 34f, 52f, -40f, 44f, -92f, 20f)
    paper(shape, s.color, 1f)
    kept {
        clip(shape)
        for (i in -3..3) {
            val x = i * 52f + spin * 52f
            paper(poly(x - 30, -70f, x - 8, -70f, x + 26, 70f, x + 4, 70f, round = 0f), s.pair, 0.6f)
        }
        at(-0.5f, -3f) { line(shape, 0x30200A00, 9f) }
        at(1f, 3f) { line(shape, 0x4DFFF9EC, 4f) }
    }
    paper(poly(-96f, -26f, -82f, -28f, -82f, 26f, -96f, 24f, round = 4f), Tint.kraftLight, 0.6f)
}

/** The places the pieces of a truck belong. Big pieces click from further away. */
fun slots(t: Truck): List<Slot> = pieces(t).filterNot { it.given }.map { Slot(it.id, it.fits, it.x, it.y, maxOf(74f, maxOf(it.w, it.h) * 0.62f)) }

/** Where mud lands: on the big flat pieces, not in the air between them and not on the part that moves. */
fun zones(t: Truck): List<Zone> = pieces(t).filter { it.id in setOf("engine", "cab", "body", "deck", "tracks", "stand") || (it.id == "bed") }.map { p ->
    val top = if (p.id == "bed") p.h * 0.5f else p.h * 0.2f
    Zone(p.x - p.w * 0.36f, p.y - p.h / 2 + top, p.w * 0.72f, p.h * 0.85f - top)
}

private class Pivot(val x: Float, val y: Float, val turn: Float = 0f, val dx: Float = 0f, val dy: Float = 0f, val parent: String? = null)

/** How the working part of a truck moves. [act] goes from 0 to 1 and back again. */
private fun pivot(t: Truck, id: String, act: Float): Pivot? = when (t) {
    Truck.DIGGER -> when (id) {
        "boom" -> Pivot(178f, 114f, act * 26f)
        "bucket" -> Pivot(283f, 50f, wave(act * 0.5f) * 48f, parent = "boom")
        else -> null
    }
    Truck.TIPPER -> if (id == "bed") Pivot(24f, 150f, -act * 38f) else null
    Truck.CRANE -> when (id) {
        "boom" -> Pivot(98f, 92f, 0f, act * 74f, -act * 24f)
        "hook" -> Pivot(284f, 26f, 0f, 0f, act * 104f, "boom")
        else -> null
    }
    Truck.FIRE -> if (id == "ladder") Pivot(12f, 76f, -act * 11f) else null
    Truck.TOW -> when (id) {
        "arm" -> Pivot(168f, 124f, -act * 9f)
        "hook" -> Pivot(22f, 52f, act * 9f, 0f, act * 44f, "arm")
        else -> null
    }
    else -> null
}

/**
 * Draws a truck, standing on y = [GROUND]. [roll] is how far the wheels have turned, in degrees.
 * Only the pieces in [show] are drawn, or all of them when it is null.
 */
fun Pen.truck(t: Truck, l: Livery, roll: Float = 0f, act: Float = 0f, show: Set<String>? = null, bounce: Float = 0f, pop: (String) -> Float = { 1f }) {
    for (p in pieces(t).sortedBy { it.z }) {
        if (show != null && !p.given && p.id !in show) continue
        if (t == Truck.CRANE && act > 0.02f) {
            // The boom slides out of a second one, and the string gets longer.
            if (p.id == "boom") at(p.x, p.y + bounce) { sprite(PieceKey(t, p.id, l), p.box) { p.draw(this, l) } }
            if (p.id == "hook") string(open(p.x + act * 74f, 26f - act * 24f, p.x + act * 74f, 34f + act * 82f))
        }
        kept {
            val chain = generateSequence(pivot(t, p.id, act)) { v -> v.parent?.let { pivot(t, it, act) } }.toList().asReversed()
            for (v in chain) {
                move(v.x + v.dx, v.y + v.dy)
                turn(v.turn)
                move(-v.x, -v.y)
            }
            move(p.x, p.y + if (p.wheel) 0f else bounce)
            if (p.wheel) turn(roll)
            pop(p.id).let { if (it != 1f) zoom(it, it) }
            if (t == Truck.MIXER && p.id == "drum") {
                val step = (((act * 3) % 1f) * 10).toInt() % 10
                sprite("drum$step$l", p.box) { drum(l, step / 10f) }
            } else sprite(PieceKey(t, p.id, l), p.box) { p.draw(this, l) }
        }
    }
}

data class PieceKey(val truck: Truck, val piece: String, val livery: Livery)
