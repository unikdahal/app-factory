package com.inkfernstudio.truckhousebuilder.art

import com.inkfernstudio.truckhousebuilder.logic.*
import com.inkfernstudio.truckhousebuilder.paper.*

/** A house is drawn in a space 360 wide and stands on y = 424. */
const val HOUSE_W = 360f
const val HOUSE_FLOOR = 424f

private val WALL = 0
private val ROOF = 1
private val OPENING = 2
private val EXTRA = 3

private fun part(id: String, fits: String, l: Float, t: Float, r: Float, b: Float, z: Int, group: Int, draw: Pen.(HouseLook) -> Unit) =
    Piece<HouseLook>(id, fits, (l + r) / 2, (t + b) / 2, r - l, b - t, z, group = group) { look ->
        // Written in the space of the house, moved to the middle of the piece.
        at(-(l + r) / 2, -(t + b) / 2) { draw(look) }
    }

private fun Pen.pane(s: Shape) {
    fill(s, rgb(0x5B3E2C))
    kept {
        clip(s)
        wash(s, rgb(0xD8EEEB), rgb(0x9CC8C6))
        at(1.2f, 3f) { line(s, 0x70301400, 5f) }
        val b = s.box
        line(open(b.left + b.width * 0.2f, b.bottom, b.left + b.width * 0.6f, b.top), 0x66FFFFFF, b.width * 0.11f)
    }
}

/** A window with a paper frame, a cross and two little curtains. */
private fun win(id: String, l: Float, t: Float, w: Float = 54f, h: Float = 56f, fits: String = "window", z: Int = 6) =
    part(id, fits, l - 6, t - 6, l + w + 6, t + h + 10, z, OPENING) { look ->
        paper(card(l - 6, t - 6, w + 12, h + 12, 5f), Tint.white, 0.8f)
        pane(card(l, t, w, h, 3f, 0.3f))
        kept {
            clip(card(l, t, w, h, 3f, 0.3f))
            val c = sheet(look.door)
            paper(smooth(l - 4, t - 6, l + w * 0.42f, t - 6, l + w * 0.2f, t + h * 0.42f, l - 4, t + h * 0.62f), c, 0.5f, 0.45f)
            paper(smooth(l + w + 4, t - 6, l + w * 0.58f, t - 6, l + w * 0.8f, t + h * 0.42f, l + w + 4, t + h * 0.62f), c, 0.5f, 0.45f)
        }
        paper(card(l + w / 2 - 2, t, 4f, h, 0f, 0.3f), Tint.white, 0.3f)
        paper(card(l, t + h / 2 - 2, w, 4f, 0f, 0.3f), Tint.white, 0.3f)
        paper(card(l - 9, t + h + 3, w + 18, 7f, 2f), Tint.kraftLight, 0.6f)
    }

private fun round(id: String, cx: Float, cy: Float, r: Float, z: Int = 6) = part(id, "round", cx - r - 5, cy - r - 5, cx + r + 5, cy + r + 5, z, OPENING) {
    paper(disc(cx, cy, r + 5), Tint.white, 0.8f)
    pane(disc(cx, cy, r))
    paper(card(cx - 1.8f, cy - r, 3.6f, r * 2, 0f, 0.3f), Tint.white, 0.3f)
    paper(card(cx - r, cy - 1.8f, r * 2, 3.6f, 0f, 0.3f), Tint.white, 0.3f)
}

private fun door(l: Float, t: Float, w: Float = 54f, arch: Boolean = false) = part("door", "door", l - 6, t - 6, l + w + 6, HOUSE_FLOOR + 4, 6, OPENING) { look ->
    val h = HOUSE_FLOOR - t
    val c = sheet(look.door)
    fun leaf(g: Float) = if (arch) svg("M${l - g} ${t + h}V${t + w / 2}C${l - g} ${t - w * 0.17f - g} ${l + w + g} ${t - w * 0.17f - g} ${l + w + g} ${t + w / 2}V${t + h}Z") else card(l - g, t - g, w + g * 2, h + g, 4f, 0.5f)
    paper(leaf(6f), Tint.white, 0.8f)
    paper(leaf(0f), c, 0.6f, 0.7f)
    line(card(l + 9, t + h * 0.52f, w - 18, h * 0.36f, 3f), tone(c.color, 0.7f), 2f)
    fill(disc(l + w / 2, t + h * 0.27f, 9f), rgb(0x9CC8C6))
    line(disc(l + w / 2, t + h * 0.27f, 9f), Tint.white, 3f)
    brass(l + w - 9, t + h * 0.55f, 3.6f)
    paper(card(l - 9, HOUSE_FLOOR - 4, w + 18, 8f, 2f), Tint.kraftLight, 0.6f)
}

private fun Pen.shade(s: Shape, x: Float) = kept { clip(s); scribble(card(x, s.box.top, 400f, s.box.height, 0f), 0x1F3A1F10, 3f, 7f) }

private fun chimney(x: Float, t: Float, b: Float) = part("chimney", "chimney", x - 19, t - 8, x + 19, b, 2, ROOF) {
    paper(card(x - 14, t, 28f, b - t, 3f), rgb(0xB9603F), 0.8f, Print.BRICKS, 0x99F3D9B8.toInt(), 0.75f)
    paper(card(x - 19, t - 7, 38f, 11f, 3f), Tint.kraftPale, 0.7f)
}

fun parts(h: House): List<Piece<HouseLook>> = PARTS.getValue(h)

private val PARTS: Map<House, List<Piece<HouseLook>>> = mapOf(
    House.COTTAGE to listOf(
        part("wall", "wall", 52f, 236f, 308f, 424f, 1, WALL) {
            val s = poly(56f, 240f, 304f, 240f, 304f, 424f, 56f, 424f, round = 5f)
            paper(s, sheet(it.wall), 1f, 1.1f); shade(s, 230f)
        },
        chimney(256f, 122f, 214f),
        part("roof", "roof", 24f, 116f, 336f, 258f, 3, ROOF) {
            val s = sheet(it.roof)
            board(poly(28f, 250f, 76f, 162f, 106f, 122f, 254f, 122f, 284f, 162f, 332f, 250f, round = 14f), s.color, 6f, 1f, if (s.print == Print.PLAIN) Print.SCALES else s.print, if (s.print == Print.PLAIN) tone(s.color, 0.78f) else s.ink, 1.3f)
        },
        door(153f, 318f, arch = true), win("win1", 80f, 312f), win("win2", 226f, 312f),
        round("round", 180f, 192f, 24f),
        part("box", "box", 74f, 372f, 140f, 398f, 7, EXTRA) {
            for (i in 0..3) at(86f + i * 14, 378f) { fill(disc(0f, 0f, 7f), Tint.leaf); paper(disc(0f, -4f, 5f), if (i % 2 == 0) Tint.tomato else Tint.sun, 0.4f) }
            paper(card(76f, 382f, 62f, 14f, 3f), Tint.kraftDark, 0.6f)
        },
    ),
    House.TALL to listOf(
        part("floor1", "floor1", 82f, 318f, 278f, 424f, 1, WALL) { val s = card(86f, 322f, 188f, 102f, 3f); paper(s, sheet(it.wall), 1f, 1.1f); shade(s, 216f) },
        part("floor2", "floor2", 82f, 214f, 278f, 326f, 2, WALL) { val s = card(86f, 218f, 188f, 104f, 3f); paper(s, sheet(it.wall), 1f, 1.1f); shade(s, 216f); paper(card(82f, 316f, 196f, 9f, 2f), Tint.white, 0.6f) },
        chimney(244f, 60f, 140f),
        part("gable", "gable", 78f, 62f, 282f, 224f, 3, ROOF) {
            val s = poly(86f, 220f, 86f, 150f, 108f, 150f, 108f, 122f, 130f, 122f, 130f, 94f, 154f, 94f, 154f, 70f, 206f, 70f, 206f, 94f, 230f, 94f, 230f, 122f, 252f, 122f, 252f, 150f, 274f, 150f, 274f, 220f, round = 3f)
            paper(s, sheet(it.roof), 1.2f, 1.1f); shade(s, 216f)
            for (c in listOf(82f to 150f, 104f to 122f, 126f to 94f, 230f to 94f, 252f to 122f, 256f to 150f)) paper(card(c.first - 2, c.second - 6, 30f, 9f, 2f), Tint.white, 0.6f)
            paper(card(148f, 62f, 64f, 11f, 2f), Tint.white, 0.6f)
            paper(card(82f, 212f, 196f, 9f, 2f), Tint.white, 0.6f)
        },
        door(104f, 332f, 52f), win("win1", 188f, 342f, 62f, 46f), win("win2", 104f, 240f), win("win3", 202f, 240f),
        win("win4", 153f, 150f), round("round", 180f, 110f, 14f),
        part("lantern", "lantern", 160f, 338f, 182f, 376f, 8, EXTRA) { line(open(171f, 340f, 171f, 350f), Tint.coal, 3f); paper(poly(163f, 350f, 179f, 350f, 176f, 370f, 166f, 370f, round = 3f), Tint.coal, 0.6f); fill(card(167f, 354f, 8f, 12f, 2f), rgb(0xFFD873)) },
    ),
    House.BARN to listOf(
        part("silo", "silo", 270f, 168f, 344f, 424f, 1, WALL) {
            paper(card(278f, 210f, 58f, 214f, 4f), Tint.kraftPale, 1f, Print.PLANKS, 0x669A6B3F, 1.1f)
            for (y in intArrayOf(260, 320, 380)) paper(card(275f, y.toFloat(), 64f, 6f, 2f), Tint.kraftDark, 0.4f)
            paper(svg("M274 214C276 160 338 160 340 214Z"), Tint.cobalt, 0.9f)
        },
        part("wall", "wall", 34f, 146f, 290f, 424f, 2, WALL) {
            val s = poly(40f, 424f, 40f, 266f, 86f, 190f, 162f, 152f, 238f, 190f, 284f, 266f, 284f, 424f, round = 4f)
            val c = sheet(it.wall)
            paper(s, c.color, 1.1f, if (c.print == Print.PLAIN) Print.PLANKS else c.print, if (c.print == Print.PLAIN) tone(c.color, 0.76f) else c.ink, 1.2f); shade(s, 216f)
        },
        part("roof", "roof", 16f, 126f, 308f, 288f, 4, ROOF) {
            val c = sheet(it.roof)
            board(poly(20f, 270f, 72f, 176f, 162f, 130f, 252f, 176f, 304f, 270f, 282f, 280f, 238f, 200f, 162f, 162f, 86f, 200f, 42f, 280f, round = 4f), c.color, 6f, 1f, c.print, c.ink)
        },
        part("door", "door", 100f, 304f, 224f, 428f, 6, OPENING) { look ->
            val c = sheet(look.door)
            paper(card(102f, 306f, 120f, 118f, 3f), Tint.white, 0.9f)
            for (x in floatArrayOf(109f, 165f)) {
                paper(card(x, 313f, 50f, 111f, 2f), c, 0.5f, 0.8f)
                crayon(Tint.white, 6f, x + 5, 320f, x + 45, 417f)
                crayon(Tint.white, 6f, x + 45, 320f, x + 5, 417f)
            }
            brass(156f, 372f, 3.4f); brass(168f, 372f, 3.4f)
        },
        win("win1", 137f, 226f, 50f, 46f), win("win2", 56f, 318f, 36f, 40f, "small"), win("win3", 233f, 318f, 36f, 40f, "small"),
        part("vane", "vane", 132f, 70f, 194f, 136f, 3, EXTRA) {
            line(open(162f, 136f, 162f, 96f), Tint.coal, 4f)
            line(open(142f, 116f, 182f, 116f), Tint.coal, 3.4f)
            paper(poly(136f, 100f, 146f, 78f, 154f, 90f, 168f, 90f, 176f, 74f, 188f, 80f, 182f, 100f, 164f, 108f, 146f, 106f, round = 3f), Tint.sun, 0.8f)
        },
    ),
    House.LIGHTHOUSE to listOf(
        part("hut", "hut", 206f, 286f, 344f, 424f, 1, WALL) {
            paper(card(216f, 336f, 116f, 88f, 3f), Tint.cream, 0.9f)
            paper(poly(208f, 344f, 232f, 290f, 318f, 290f, 342f, 344f, round = 6f), sheet(it.roof), 1f)
        },
        part("low", "low", 82f, 300f, 238f, 424f, 2, WALL) { paper(poly(86f, 424f, 101f, 304f, 219f, 304f, 234f, 424f, round = 3f), sheet(it.wall), 1.1f, 1.2f) },
        part("mid", "mid", 98f, 188f, 222f, 312f, 3, WALL) { paper(poly(102f, 308f, 116f, 192f, 204f, 192f, 218f, 308f, round = 3f), Tint.white, 1.1f) },
        part("deck", "deck", 92f, 90f, 228f, 200f, 4, ROOF) {
            pane(card(128f, 108f, 64f, 66f, 2f))
            fill(disc(160f, 146f, 13f), rgb(0xFFD873))
            for (x in floatArrayOf(126f, 157f, 188f)) paper(card(x, 106f, 6f, 70f, 1f), Tint.coal, 0.4f)
            for (i in 0..7) line(open(102f + i * 16.6f, 156f, 102f + i * 16.6f, 182f), Tint.coal, 2.6f)
            line(open(100f, 156f, 220f, 156f), Tint.coal, 3.4f)
            board(card(96f, 176f, 128f, 12f, 3f), Tint.kraft, 5f, 0.8f)
        },
        part("dome", "dome", 114f, 40f, 206f, 114f, 5, ROOF) {
            line(open(160f, 44f, 160f, 66f), Tint.coal, 3f)
            fill(disc(160f, 45f, 4.5f), Tint.brass)
            paper(svg("M118 110C122 46 198 46 202 110Z"), sheet(it.roof), 1.1f)
        },
        door(134f, 350f, 50f, arch = true), round("round", 160f, 254f, 19f), win("win1", 252f, 362f, 46f, 38f),
        part("ring", "ring", 176f, 324f, 220f, 368f, 7, EXTRA) {
            paper(disc(198f, 346f, 18f) + disc(198f, 346f, 9f), Tint.tomato, 0.8f)
            for (i in 0..3) at(198f, 346f, 45f + i * 90) { paper(card(-4f, -18.4f, 8f, 9.6f, 1f), Tint.white, 0.2f) }
        },
    ),
    House.CASTLE to listOf(
        part("keep", "keep", 88f, 222f, 272f, 424f, 1, WALL) {
            val s = poly(92f, 424f, 92f, 228f, 116f, 228f, 116f, 248f, 140f, 248f, 140f, 228f, 168f, 228f, 168f, 248f, 192f, 248f, 192f, 228f, 220f, 228f, 220f, 248f, 244f, 248f, 244f, 228f, 268f, 228f, 268f, 424f, round = 2f)
            paper(s, sheet(it.wall), 1f, 1.2f)
        },
        part("tower1", "tower", 28f, 182f, 116f, 424f, 2, WALL) { castleTower(72f, it) },
        part("tower2", "tower", 244f, 182f, 332f, 424f, 2, WALL) { castleTower(288f, it) },
        part("cone1", "cone", 20f, 72f, 124f, 204f, 3, ROOF) { cone(72f, it) },
        part("cone2", "cone", 236f, 72f, 340f, 204f, 3, ROOF) { cone(288f, it) },
        door(143f, 316f, 74f, arch = true), round("round", 180f, 280f, 15f), win("win1", 56f, 246f, 32f, 46f, "small"), win("win2", 272f, 246f, 32f, 46f, "small"),
        part("flag", "flag", 174f, 148f, 236f, 246f, 0, EXTRA) {
            line(open(180f, 246f, 180f, 154f), Tint.coal, 4f)
            paper(poly(182f, 156f, 232f, 160f, 218f, 174f, 230f, 190f, 182f, 188f, round = 3f), sheet(it.door), 0.9f)
        },
    ),
    House.SHOP to listOf(
        part("wall", "wall", 40f, 280f, 320f, 424f, 1, WALL) { val s = card(44f, 284f, 272f, 140f, 4f); paper(s, sheet(it.wall), 1f, 1.1f) },
        part("upper", "upper", 66f, 156f, 294f, 292f, 2, WALL) { val s = card(70f, 160f, 220f, 128f, 4f); paper(s, sheet(it.wall), 1f, 1.1f); shade(s, 226f) },
        part("roof", "roof", 52f, 104f, 308f, 178f, 4, ROOF) {
            board(poly(56f, 170f, 76f, 112f, 284f, 112f, 304f, 170f, round = 7f), sheet(it.roof).color, 6f, 1f, sheet(it.roof).print, sheet(it.roof).ink)
        },
        part("awning", "awning", 30f, 270f, 330f, 334f, 8, ROOF) { look ->
            val c = sheet(look.roof)
            for (i in 0 until 9) {
                val x = 38f + i * 31.6f
                paper(svg("M$x 276H${x + 32}V314C${x + 32} 334 $x 334 $x 314Z"), if (i % 2 == 0) c.color else Tint.white, 0.6f)
            }
            paper(card(34f, 272f, 292f, 9f, 3f), Tint.kraftDark, 0.8f)
        },
        door(238f, 336f, 50f),
        part("shopwin", "shopwin", 58f, 330f, 222f, 418f, 6, OPENING) {
            paper(card(62f, 334f, 156f, 78f, 5f), Tint.white, 0.8f)
            pane(card(69f, 341f, 142f, 64f, 3f))
            for (i in 0..2) at(94f + i * 46, 398f) { cupcake(i) }
            paper(card(60f, 402f, 160f, 9f, 2f), Tint.kraftLight, 0.6f)
        },
        win("win1", 92f, 196f), win("win2", 214f, 196f),
        part("sign", "sign", 136f, 60f, 224f, 144f, 9, EXTRA) {
            paper(disc(180f, 102f, 38f), Tint.cream, 1.2f)
            line(disc(180f, 102f, 32f), Tint.kraftDark, 2f, 6f, 5f)
            at(180f, 124f, 0f, 1.35f) { cupcake(0) }
        },
    ),
)

private fun Pen.castleTower(x: Float, look: HouseLook) {
    val s = card(x - 36, 196f, 72f, 228f, 3f)
    paper(s, sheet(look.wall), 1.1f, 1.2f)
    shade(s, x + 8)
    paper(card(x - 42, 188f, 84f, 14f, 3f), Tint.kraftLight, 0.8f)
}

private fun Pen.cone(x: Float, look: HouseLook) {
    line(open(x, 78f, x, 104f), Tint.coal, 3f)
    paper(poly(x + 1, 76f, x + 26, 84f, x + 1, 93f, round = 2f), Tint.sun, 0.6f)
    val s = sheet(look.roof)
    paper(poly(x, 96f, x + 48, 194f, x - 48, 194f, round = 5f), s.color, 1.2f, if (s.print == Print.PLAIN) Print.SCALES else s.print, if (s.print == Print.PLAIN) tone(s.color, 0.78f) else s.ink)
}

private fun Pen.cupcake(i: Int) {
    val top = intArrayOf(Tint.berry, Tint.mint, Tint.sun)[i % 3]
    paper(poly(-13f, -16f, 13f, -16f, 9f, 0f, -9f, 0f, round = 2f), Tint.kraftLight, 0.5f)
    paper(smooth(-17f, -15f, -14f, -27f, -4f, -37f, 4f, -37f, 14f, -27f, 17f, -15f), top, 0.5f)
    fill(disc(0f, -36f, 4f), Tint.tomato)
}

fun homeSlots(h: House): List<Slot> = parts(h).map { Slot(it.id, it.fits, it.x, it.y, maxOf(74f, maxOf(it.w, it.h) * 0.55f)) }

/** Windows that can be lit, and where the light shows. */
fun lights(h: House): List<Pair<String, Box>> = parts(h).filter { it.id.startsWith("win") || it.id == "round" || it.id == "shopwin" }.map {
    it.id to when {
        it.id == "round" -> boxAt(it.x, it.y, it.w - 10, it.h - 10)
        it.id == "shopwin" -> Box(69f, 341f, 211f, 402f)
        else -> Box(it.x - it.w / 2 + 6, it.y - it.h / 2 + 6, it.x + it.w / 2 - 6, it.y + it.h / 2 - 10)
    }
} + if (h == House.LIGHTHOUSE) listOf("lamp" to Box(130f, 110f, 190f, 172f)) else emptyList()

/** The slab every house stands on. */
fun Pen.slab() = board(card(24f, HOUSE_FLOOR, 312f, 16f, 4f), rgb(0xC9C2B4), 8f, 0.9f)

fun Pen.house(h: House, look: HouseLook, show: Set<String>? = null, slab: Boolean = true, pop: (String) -> Float = { 1f }) {
    if (slab) sprite("slab", Box(10f, HOUSE_FLOOR - 8, 350f, HOUSE_FLOOR + 40)) { slab() }
    for (p in parts(h).sortedBy { it.z }) if (show == null || p.id in show) at(p.x, p.y, 0f, pop(p.id)) { sprite(PartKey(h, p.id, look), p.box) { p.draw(this, look) } }
}

/** The whole house as one picture, for places where it is small or far away. */
fun Pen.houseWhole(h: House, look: HouseLook) =
    sprite(Triple("house", h, look), Box(0f, 30f, HOUSE_W, HOUSE_FLOOR + 40)) {
        slab()
        for (p in parts(h).sortedBy { it.z }) at(p.x, p.y) { p.draw(this, look) }
    }

/** Warm light behind the windows. Comes after the night film. */
fun Pen.houseLights(h: House, lit: Set<String>, resident: Driver? = null, power: Float = 1f) {
    if (power <= 0.02f) return
    lights(h).filter { it.first in lit }.forEachIndexed { i, (id, b) ->
        val round = id == "round"
        at(b.cx, b.cy) {
            sprite(Triple("light", b.width.toInt() to b.height.toInt(), if (i == 0 && !round) resident else round), boxAt(0f, 0f, b.width, b.height).grow(2f), power) {
                val s = if (round) disc(0f, 0f, b.width / 2) else card(-b.width / 2, -b.height / 2, b.width, b.height, 3f, 0.3f)
                wash(s, rgb(0xFFE79A), rgb(0xFFB84D))
                kept {
                    clip(s)
                    if (i == 0 && !round && resident != null) at(0f, b.height * 0.24f, 0f, (b.height / 78f).coerceAtMost(0.9f)) { head(resident) }
                    if (id != "lamp") {
                        fill(card(-1.8f, -b.height, 3.6f, b.height * 2, 0f), rgb(0xC98A3C))
                        fill(card(-b.width, -1.8f, b.width * 2, 3.6f, 0f), rgb(0xC98A3C))
                    }
                }
            }
        }
        glow(b.cx, b.cy, b.width * 1.5f, alpha(rgb(0xFFB045), 0.42f * power))
    }
    if (h == House.LIGHTHOUSE && "lamp" in lit) glow(160f, 146f, 230f, alpha(rgb(0xFFD070), 0.45f * power))
}

data class PartKey(val house: House, val part: String, val look: HouseLook)
