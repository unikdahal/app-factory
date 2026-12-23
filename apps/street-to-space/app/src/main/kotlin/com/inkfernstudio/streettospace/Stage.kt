package com.inkfernstudio.streettospace

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.inkfernstudio.streettospace.art.*
import com.inkfernstudio.streettospace.logic.*
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** Pictures of what stands still. They are drawn once and thrown away when the size or the light changes. */
private class Sprites {
    private val all = object : LinkedHashMap<String, Bitmap>(64, .75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>) = size > 44
    }
    private var k = 0f
    private var night = 0f
    private fun fit(k: Float, night: Float) { if (k != this.k || night != this.night) { all.clear(); this.k = k; this.night = night } }

    fun land(place: Int, k: Float, night: Float): Bitmap {
        fit(k, night)
        return all.getOrPut("land$place") { Ink.picture((67 * k).toInt(), (54 * k).toInt()) { World.land(Iso(it, 33.5f * k, 2f * k, k, dim(place, night)), place) } }
    }
    fun cell(look: Look, cell: Pair<Int, Int>, key: String, k: Float, night: Float): Bitmap {
        fit(k, night)
        return all.getOrPut("${look.place}/${cell.first}${cell.second}/$key") { Ink.picture((W * k).toInt(), (H * k).toInt()) { World.cell(Iso(it, X * k, Y * k, k, dim(look.place, night)), look, cell) } }
    }
    companion object {
        const val W = 28f
        const val H = 34f
        const val X = 13f
        const val Y = 20f
        fun dim(place: Int, night: Float) = if (place >= 5) 0f else night
    }
}

private fun look(e: Empire, place: Int): Look {
    val plots = Catalog.inPlace(place).map { b -> if (e.levels[b.id] == 0) -1 else Models.grown(e.levels[b.id]) }
    return Look(place, plots, Catalog.inPlace(place).map { Rules.open(e, it.id) }, e.landmarks > place, if (place > 0) listOf(look(e, place - 1)) else emptyList())
}

private fun flatKey(l: Look): String = l.plots.joinToString("") + l.landmark + (l.before.firstOrNull()?.let(::flatKey) ?: "")

/** The living picture: island, traffic, weather, and the camera that pulls back from a street to the Sun. */
@Composable
fun Stage(game: Game, top: Dp, modifier: Modifier = Modifier) {
    val e = game.e
    val zoom = remember { Animatable(game.view.toFloat()) }
    LaunchedEffect(game.view) {
        val to = game.view.toFloat()
        if (zoom.value == to) return@LaunchedEffect
        game.feel.whoosh()
        zoom.animateTo(to, tween((1300 * abs(to - zoom.value).coerceAtMost(2.4f)).toInt(), easing = CubicBezierEasing(.45f, 0f, .2f, 1f)))
    }
    var frame by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) withFrameMillis { frame = it } }
    val looks = remember(e.levels, e.landmarks) { (0..e.place).map { look(e, it) } }
    val keys = remember(looks) { looks.map(::flatKey) }
    val sprites = remember { Sprites() }
    val ink = remember { Ink(android.graphics.Canvas()) }
    val context = LocalContext.current
    val face = remember { ResourcesCompat.getFont(context, R.font.rubik_900) ?: Typeface.DEFAULT_BOLD }
    val words = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = face } }
    val smooth = remember { Paint(Paint.FILTER_BITMAP_FLAG) }
    val calm = e.manner.calm
    val night = game.night
    val name = Catalog.places[game.view].name
    BoxWithConstraints(
        modifier.clearAndSetSemantics {
            contentDescription = "$name. Tap to serve customers"
            role = Role.Button
            onClick { game.tap(400f, 500f, 4); true }
        },
    ) {
        val density = LocalDensity.current.density
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val hud = with(LocalDensity.current) { top.toPx() }
        val k = min(w / 66.5f, (h - hud) / 52f).coerceAtLeast(2f)
        val ox = w / 2
        val oy = hud + 13.5f * k + ((h - hud - 52f * k) * .5f).coerceAtLeast(0f)

        fun hit(x: Float, y: Float): Int {
            // From the screen back to the ground, a little lower because buildings are tall.
            val u = (x - ox) / (.866f * k)
            val v = (y + 2.2f * k - oy) / (.5f * k)
            val gx = (u + v) / 2
            val gy = (v - u) / 2
            if (gx < -1 || gy < -1 || gx > World.SIZE + 1 || gy > World.SIZE + 1) return -1
            return (gx / 12).toInt().coerceIn(0, 2) + 3 * (gy / 12).toInt().coerceIn(0, 2)
        }
        fun runner(r: Runner): Pair<Float, Float> { val (cx, cy) = game.spots[r.cell]; return cx + r.dx * k to cy + 2 * k }
        fun parcelAt(t: Long): Pair<Float, Float>? {
            if (game.parcel == 0L) return null
            val q = (t - game.parcel) / Game.FLIGHT.toFloat()
            return (-.12f + q * 1.24f) * w to hud + h * .12f + sin(q * 13f) * h * .05f
        }

        androidx.compose.foundation.Canvas(
            Modifier.fillMaxSize().pointerInput(game, k, ox, oy) {
                awaitEachGesture {
                    fun press(x: Float, y: Float) {
                        val r = game.runners.minByOrNull { val (rx, ry) = runner(it); abs(rx - x) + abs(ry - y) }
                        if (r != null) { val (rx, ry) = runner(r); if (abs(rx - x) < 34 * density && abs(ry - y) < 36 * density) return game.catch(r, rx, ry) }
                        val p = parcelAt(Game.now())
                        if (p != null && abs(p.first - x) < 40 * density && abs(p.second - 12 * density - y) < 56 * density) return game.catchParcel(p.first, p.second)
                        val cell = hit(x, y)
                        val slot = Game.SLOT_CELLS.indexOf(cell)
                        if (cell == 0 && game.view == game.e.landmarks && Deals.ready(game.e)) return game.openDeal()
                        // The very first coins open the cart, wherever the finger lands.
                        if (game.e.allLevels == 0 && Rules.cost(game.e, 0, 1) <= game.cash) { game.buy(0, 1); return }
                        if (slot >= 0) {
                            val b = game.view * PER_PLACE + slot
                            if (game.e.levels[b] == 0 && Rules.open(game.e, b) && Rules.cost(game.e, b, 1) <= game.cash) { game.buy(b, 1); return }
                        }
                        game.tap(x, y - 12 * density, cell)
                    }
                    val first = awaitFirstDown(requireUnconsumed = false)
                    press(first.position.x, first.position.y)
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        event.changes.filter { it.changedToDown() }.forEach { press(it.position.x, it.position.y) }
                    } while (event.changes.any { it.pressed })
                }
            },
        ) {
            val t = (frame % 86_400_000L) / 1000f
            val now = Game.now()
            drawIntoCanvas { c ->
                val canvas = c.nativeCanvas
                ink.canvas = canvas
                val z = zoom.value.coerceIn(0f, looks.lastIndex.toFloat())
                val lo = floor(z).toInt()
                val f = z - lo
                if (f < .002f) World.sky(ink, w, h, lo, night, t)
                else ink.fade(mix(World.zenith(lo, night), World.zenith(lo + 1, night), f), mix(World.horizon(lo, night), World.horizon(lo + 1, night), f), 0f, 0f, w, h)

                fun island(place: Int, s: Float) {
                    canvas.save()
                    canvas.scale(s, s, ox, oy + 34.6f * k)
                    val dim = Sprites.dim(place, night)
                    val iso = Iso(ink, ox, oy + if (f == 0f && !calm) sin(t * .8f) * .25f * k else 0f, k, dim)
                    canvas.drawBitmap(sprites.land(place, k, night), iso.ox - 33.5f * k, iso.oy - 2f * k, smooth)
                    val l = looks[place]
                    val still = f > .002f
                    val movers = if (still || calm) emptyList() else World.movers(place, t, l.plots.count { it >= 0 } + if (l.landmark) 2 else 0).sortedBy { it.depth }
                    var n = 0
                    for (cell in World.order) {
                        while (n < movers.size && movers[n].depth < World.depth(cell)) movers[n++].draw(iso)
                        val (cx, cy) = World.corner(cell)
                        val at = iso.at(cx, cy)
                        val id = cell.first + 3 * cell.second
                        val slot = Game.SLOT_CELLS.indexOf(id)
                        val key = when {
                            slot >= 0 -> if (l.plots[slot] >= 0) "b${l.plots[slot]}" else "o${l.open[slot]}"
                            cell == World.LANDMARK -> "l${l.landmark}"
                            cell == World.BEFORE -> if (place > 0) keys[place - 1] else "t"
                            else -> "p"
                        }
                        val picture = sprites.cell(l, cell, key, k, night)
                        val age = (now - game.bumps[id]) / 1000f
                        val squash = if (!still && age in 0f..0.45f) sin(age * 21f) * .085f * (1 - age / .45f) else 0f
                        if (!still) game.spots[id] = at.sx(5f, 5f) to at.sy(5f, 5f, 5f)
                        if (squash != 0f) {
                            canvas.save()
                            canvas.scale(1 - squash * .5f, 1 + squash, at.sx(5f, 5f), at.sy(5f, 5f, 0f) + 2 * k)
                        }
                        canvas.drawBitmap(picture, at.ox - Sprites.X * k, at.oy - Sprites.Y * k, smooth)
                        if (slot >= 0 && l.plots[slot] >= 0 && !still) Models.live(at, place * PER_PLACE + slot, l.plots[slot], if (calm) 0f else t)
                        if (squash != 0f) canvas.restore()
                    }
                    while (n < movers.size) movers[n++].draw(iso)
                    if (!still) tags(game, l, iso, t, canvas, words, ink, density)
                    canvas.restore()
                }
                if (f < .002f) island(lo, 1f)
                else {
                    val s = (World.SIZE / World.PLOT).pow(1 - f)
                    island(lo + 1, s)
                    island(lo, s / (World.SIZE / World.PLOT))
                }

                if (f < .002f) for (r in game.runners) {
                    val a = (now - r.born) / (if (r.bag) Game.BAG else Game.LINGER).toFloat()
                    if (a !in 0f..1f) continue
                    val (x, y) = runner(r)
                    val s = if (r.bag) minOf(1f, (now - r.born) / 220f) * minOf(1f, (1 - a) * 12f) else if (a < .12f) a / .12f * 1.15f else if (a > .85f) (1 - a) / .15f else 1f
                    if (r.bag) { World.bag(ink, x, y - (8 + abs(sin(t * 3 + r.cell)) * 5) * density, 15 * density * s.coerceAtLeast(.05f)); continue }
                    World.golden(ink, x, y - abs(sin(t * 7 + r.face)) * 5 * density, 17 * density * s.coerceAtLeast(.05f), r.bill, r.face)
                }
                parcelAt(now)?.let { (x, y) -> World.parcel(ink, x, y, 13 * density) }
                for (b in game.bursts) {
                    val a = (now - b.at) / 1000f
                    if (a in 0f..1.5f && !calm) for (n in 0 until b.count) {
                        val r = chance(b.seed.toLong(), n.toLong())
                        val dir = chance(b.seed.toLong(), n.toLong(), 2) * Math.PI * 2
                        val speed = (110 + r * 190) * density
                        val x = b.x + (Math.cos(dir) * speed * a * .62).toFloat()
                        val y = b.y + (Math.sin(dir) * speed * a * .5).toFloat() - 120 * density * a + 230 * density * a * a
                        val fade = (1.5f - a).coerceAtMost(1f)
                        if (n % 3 == 0) World.coin(ink, x, y, 5.5f * density, sin(a * 9 + n))
                        else { val q = 4f * density; val turn = sin(a * 8 + n) * q; ink.poly(CONFETTI[n % CONFETTI.size].alpha(fade), x - q, y - turn, x + q * .4f, y - q, x + q, y + turn, x - q * .4f, y + q) }
                    }
                }
                // Until the first shop has five levels, a hand shows where to press.
                if (game.view == 0 && game.e.generation == 1 && game.e.counts.taps < 10 && game.sheet == null) { val (x, y) = game.spots[4]; World.hand(ink, x + 4 * density, y + (26 + abs(sin(t * 5)) * 11) * density, 13 * density) }
                for (p in game.pops) {
                    val a = (now - p.at) / 1100f
                    if (a !in 0f..1f) continue
                    val grow = if (a < .12f) .6f + a / .12f * .4f else 1f
                    words.textSize = (if (p.big) 30f else 19f) * density * grow
                    val y = p.y - (34 + 46 * a) * density
                    words.style = Paint.Style.STROKE
                    words.strokeWidth = 4f * density
                    words.strokeJoin = Paint.Join.ROUND
                    words.color = 0xFF2A2350.toInt().alpha((1 - a) * 2f)
                    canvas.drawText(p.text, p.x, y, words)
                    words.style = Paint.Style.FILL
                    words.color = p.color.alpha((1 - a) * 2f)
                    canvas.drawText(p.text, p.x, y, words)
                }
            }
        }
    }
}

private val CONFETTI = intArrayOf(rgb(0xF0553F), rgb(0x4AA8F0), rgb(0x45B36B), rgb(0xFF8FB4), rgb(0x7B4BC4))

/** Prices over empty plots, and the owner who waits at the landmark. */
private fun tags(game: Game, l: Look, iso: Iso, t: Float, canvas: android.graphics.Canvas, words: Paint, ink: Ink, d: Float) {
    val e = game.e
    for (slot in 0 until PER_PLACE) {
        if (l.plots[slot] >= 0 || !l.open[slot]) continue
        val b = l.place * PER_PLACE + slot
        val price = Rules.cost(e, b, 1)
        val can = price <= game.cash
        val (cx, cy) = World.corner(World.slot(slot))
        val x = iso.at(cx, cy).sx(5f, 5f)
        val y = iso.at(cx, cy).sy(5f, 5f, 7f) - if (can) abs(sin(t * 4)) * 7 * d else 0f
        words.style = Paint.Style.FILL
        words.textSize = 14 * d
        val text = game.m(price)
        val half = words.measureText(text) / 2 + 9 * d
        val c = if (can) rgb(0x14A860) else rgb(0x3A3560)
        ink.round(c.dark(.3f), x - half, y - 11 * d, x + half, y + 14 * d, 12 * d)
        ink.poly(c, x - 6 * d, y + 9 * d, x + 6 * d, y + 9 * d, x, y + 19 * d)
        ink.round(c, x - half, y - 13 * d, x + half, y + 11 * d, 12 * d)
        words.color = 0xFFFFFFFF.toInt()
        canvas.drawText(text, x, y + 4 * d, words)
    }
    if (l.place == e.landmarks && Deals.ready(e)) {
        val at = iso.at(1f, 1f)
        val x = at.sx(5f, 5f) + 9 * iso.k
        val y = at.sy(5f, 5f, 9f) + sin(t * 3) * 3 * d
        val r = 21 * d
        ink.poly(rgb(0xFFFFFF), x - r * .7f, y + r * .5f, x - r * .1f, y + r * .9f, x - r * 1.3f, y + r * 1.5f)
        ink.oval(rgb(0xFFFFFF), x, y, r * 1.14f, r * 1.14f)
        Faces.draw(ink, Faces.cast[Catalog.places[l.place].owner], x, y, r, .5f)
    }
}
