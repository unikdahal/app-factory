package com.inkfernstudio.balloonbubblepop

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.inkfernstudio.balloonbubblepop.logic.BalloonForm
import com.inkfernstudio.balloonbubblepop.logic.Drifter
import com.inkfernstudio.balloonbubblepop.logic.Figure
import com.inkfernstudio.balloonbubblepop.logic.Kind
import com.inkfernstudio.balloonbubblepop.logic.Letters
import com.inkfernstudio.balloonbubblepop.logic.Place
import com.inkfernstudio.balloonbubblepop.logic.Sky
import com.inkfernstudio.balloonbubblepop.logic.Sticker
import com.inkfernstudio.balloonbubblepop.logic.Tone
import com.inkfernstudio.balloonbubblepop.logic.Tunes
import com.inkfernstudio.balloonbubblepop.logic.paint.Glass
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** Something that happened and is still being seen. Places are dp. */
private class Trace(val kind: Seen, val x: Float, val y: Float, val r: Float, val hue: Int, val at: Long, val seed: Int, val sticker: Sticker? = null, val count: Int = 0) {
    val life: Long get() = kind.life
}

private enum class Seen(val life: Long) { RUBBER(620), SOAP(560), RIPPLE(520), BLOOM(26_000), PICTURE(1900), COUNT(2300), GLOW(900), REVEAL(3400) }

/** A bubble that is still on the wand. */
private class Breath(var x: Float, var y: Float, val from: Long, val hue: Int)

/** What the words for the voice are. */
class Words(val stickers: List<String>, val shapes: List<String>, val colours: List<String>)

@Composable
fun words() = Words(
    stringArrayResource(R.array.stickers).toList(), stringArrayResource(R.array.shapes).toList(), stringArrayResource(R.array.colours).toList(),
)

/** One open sky and everything that fingers do to it. */
private class Table(private val app: App, private val place: Place, private val words: Words) {
    val traces = ArrayList<Trace>()
    val breaths = HashMap<PointerId, Breath>()
    private val lastPop = HashMap<PointerId, Offset>()
    private var note = 0
    var clock by mutableLongStateOf(0L)
        private set
    private var touchedAt = 0L

    fun size(w: Float, h: Float) {
        val open = app.sky?.takeIf { it.place == place }
        app.sky = open?.resize(w, h) ?: run {
            val kept = app.journey.skies[place]?.takeIf { it.rules == app.journey.settings.rules && it.drifters.isNotEmpty() }
            kept?.resize(w, h) ?: Sky.open(place, app.journey.seed + app.journey.pops * 31L + place.ordinal, w, h, app.journey.settings.rules)
        }
    }

    fun tick(millis: Long) {
        clock += millis
        val s = app.sky ?: return
        var next = s.advance(s.now + millis)
        if (app.journey.giftReady && next.gift == null) app.journey.nextSticker()?.let { next = next.offer(it) }
        app.sky = next
        traces.removeAll { clock - it.at > it.life }
    }

    /** The one nearest the middle nods when nobody has touched the sky for a while. */
    fun nod(): Int {
        val s = app.sky ?: return -1
        if (clock - touchedAt < 6000) return -1
        return s.drifters.minByOrNull { hypot(it.xAt(s.now) - s.width / 2, it.yAt(s.now) - s.height / 2) }?.id ?: -1
    }

    fun down(id: PointerId, x: Float, y: Float) {
        touchedAt = clock
        if (pop(x, y)) {
            lastPop[id] = Offset(x, y)
            return
        }
        if (place == Place.WAND) {
            breaths[id] = Breath(x, y, clock, note)
            app.feel.play(Tone.MISS)
        } else {
            miss(x, y)
        }
    }

    fun move(id: PointerId, x: Float, y: Float) {
        val breath = breaths[id]
        if (breath != null) {
            // A finger that travels leaves a string of bubbles behind.
            if (hypot(x - breath.x, y - breath.y) > 74f) {
                let(breath)
                breaths[id] = Breath(x, y, clock, note)
            } else if (clock - breath.from > 200) {
                breath.x = x
                breath.y = y
            }
            return
        }
        if (place == Place.WAND) return
        val last = lastPop.getOrPut(id) { Offset(x, y) }
        // Sweeping over them works too, but the small ones that have just been made are left alone.
        if (hypot(x - last.x, y - last.y) > 26f) {
            lastPop[id] = Offset(x, y)
            pop(x, y)
        }
    }

    fun up(id: PointerId) {
        breaths.remove(id)?.let { let(it) }
        lastPop.remove(id)
    }

    fun radius(b: Breath) = Sky.SMALLEST + (Sky.LARGEST - Sky.SMALLEST) * ((clock - b.from) / 1500f).coerceIn(0f, 1f)

    private fun let(b: Breath) {
        val s = app.sky ?: return
        app.sky = s.blow(b.x, b.y, radius(b))
        app.feel.play(Tone.BUBBLE, -4)
        app.feel.play(Tone.BELL, Tunes.note(place, note++), 0.5f)
        app.feel.buzz()
    }

    private fun miss(x: Float, y: Float) {
        traces += Trace(Seen.RIPPLE, x, y, 26f, 0, clock, traces.size)
        app.feel.play(Tone.MISS)
    }

    /** For TalkBack: pops the one nearest the middle. */
    fun popOne(): Boolean {
        val s = app.sky ?: return false
        val d = s.drifters.minByOrNull { hypot(it.xAt(s.now) - s.width / 2, it.yAt(s.now) - s.height / 2) } ?: return false
        return pop(d.xAt(s.now), d.yAt(s.now))
    }

    private fun pop(x: Float, y: Float): Boolean {
        val s = app.sky ?: return false
        val touched = s.touch(x, y)
        val d = touched.popped ?: return false
        val before = app.journey
        app.sky = touched.sky
        app.change(before.popped(d))
        val px = d.xAt(s.now)
        val py = d.yAt(s.now)
        val rubber = d.kind == Kind.BALLOON
        traces += Trace(if (rubber) Seen.RUBBER else if (d.kind == Kind.LANTERN) Seen.GLOW else Seen.SOAP, px, py, d.r, d.hue, clock, d.id)
        if (d.kind != Kind.LANTERN) {
            traces += Trace(Seen.BLOOM, px, py, d.r, d.hue, clock, d.id)
            val blooms = traces.filter { it.kind == Seen.BLOOM }
            if (blooms.size > 18) traces.remove(blooms.first())
        }
        val tune = Tunes.note(place, note++)
        when (d.kind) {
            Kind.BALLOON -> app.feel.play(Tone.POP, d.id % 5 - 2)
            Kind.LANTERN -> app.feel.play(Tone.CHIME, tune)
            else -> app.feel.play(Tone.BUBBLE, ((60f - d.r) / 6f).toInt())
        }
        if (d.kind != Kind.LANTERN && d.kind != Kind.GIFT) app.feel.play(Tone.BELL, tune, 0.8f)
        app.feel.buzz()
        when (d.kind) {
            Kind.LETTER -> Sticker.forLetter(d.figure).let {
                traces += Trace(Seen.PICTURE, px, py, d.r, d.hue, clock, d.id, it)
                app.feel.say("${'A' + d.figure}. ${words.stickers[it.ordinal]}")
            }
            Kind.NUMBER -> {
                traces += Trace(Seen.COUNT, px, py, d.r, d.hue, clock, d.id, count = d.figure)
                app.feel.say("${d.figure}")
            }
            Kind.SHAPE -> app.feel.say("${words.colours[d.hue]} ${words.shapes[d.figure]}")
            Kind.GIFT -> d.sticker?.let {
                traces += Trace(Seen.REVEAL, px, py, d.r, d.hue, clock, d.id, it)
                app.feel.play(Tone.GIFT)
                app.feel.buzz(firm = true)
                app.feel.warmVoice()
                app.feel.say(words.stickers[it.ordinal])
            }
            else -> Unit
        }
        // A new morning has a sound of its own.
        if (before.days != app.journey.days && app.journey.settings.sunset == 0) app.feel.play(Tone.DAWN)
        return true
    }
}

@Composable
fun PlayPage(app: App, clock: () -> Long) {
    val place = app.place
    val words = words()
    val table = remember(place) { Table(app, place, words) }
    val names = stringArrayResource(R.array.places)
    val about = stringResource(R.string.sky_about, names[place.ordinal])
    val popOne = stringResource(R.string.pop_one)
    val density = LocalDensity.current.density
    var nudge by remember { mutableIntStateOf(0) }
    BackHandler { nudge++ }
    LaunchedEffect(table) {
        var last = withFrameMillis { it }
        while (true) withFrameMillis {
            table.tick((it - last).coerceIn(0, 50))
            last = it
        }
    }
    val string = remember { Path() }
    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier.fillMaxSize()
                .onSizeChanged { table.size(it.width / density, it.height / density) }
                .semantics {
                    contentDescription = about
                    onClick(popOne) { table.popOne() }
                }
                .pointerInput(table) {
                    awaitPointerEventScope {
                        // Each finger is on its own. Nothing here waits for another finger to lift.
                        while (true) for (c in awaitPointerEvent().changes) {
                            val x = c.position.x / density
                            val y = c.position.y / density
                            when {
                                c.changedToDown() -> table.down(c.id, x, y)
                                c.pressed -> table.move(c.id, x, y)
                                else -> table.up(c.id)
                            }
                            c.consume()
                        }
                    }
                },
        ) {
            val sky = app.sky ?: return@Canvas
            val now = table.clock
            clock()
            val calm = app.journey.settings.calm
            for (t in table.traces) if (t.kind == Seen.BLOOM) bloom(app, t, now, density)
            for (star in sky.stars) ownStar(Offset(star.x * size.width, star.y * size.height), star.size * density, now)
            val nod = table.nod()
            // The one with the sticker is always in front.
            for (d in sky.drifters.sortedBy { it.kind == Kind.GIFT }) {
                val nodding = if (d.id == nod) 1f + 0.07f * sin(now / 240f) else 1f
                drifter(app, sky, d, density, nodding, calm, string)
            }
            for (b in table.breaths.values) {
                val r = table.radius(b) * density
                val at = Offset(b.x * density, b.y * density)
                val tremble = if (calm) 1f else 1f + 0.025f * sin(now / 38f)
                sprite(app.paints.bubble(b.hue % Sky.HUES), at, 2 * r / Glass.REACH, squash = tremble)
            }
            for (t in table.traces) if (t.kind != Seen.BLOOM && t.kind != Seen.REVEAL) seen(app, t, now, density, calm)
            for (t in table.traces) if (t.kind == Seen.REVEAL) reveal(app, t, now, density, calm)
        }
        HoldButton(
            Mark.HOME, stringResource(R.string.go_home), stringResource(R.string.hold_home), app.feel,
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(6.dp).align(Alignment.TopStart), nudge,
        ) { app.go(Route.HOME) }
    }
}

private fun DrawScope.drifter(app: App, sky: Sky, d: Drifter, density: Float, grow: Float, calm: Boolean, string: Path) {
    val now = sky.now
    val at = Offset(d.xAt(now) * density, d.yAt(now) * density)
    val young = ((now - d.born) / 260f).coerceIn(0f, 1f)
    val swell = if (d.kind == Kind.DROP) 0.55f + 0.45f * young * (2 - young) else 1f
    val wide = 2 * d.r / Glass.REACH * density * grow * swell
    if (at.y - wide > size.height || at.y + wide * 2 < 0) return
    val tilt = d.tiltAt(now)
    val breathe = if (calm) 1f else 1f + 0.018f * sin(now / 420f + d.lean * 3)
    when (d.kind) {
        Kind.BALLOON -> {
            val turn = tilt * 5f
            // The string hangs from the knot and trails behind the way it moves.
            val a = turn / 180f * PI.toFloat()
            val low = wide * when (BalloonForm.entries[d.figure]) {
                BalloonForm.STAR -> 0.28f
                BalloonForm.BEAR -> 0.39f
                else -> 0.41f
            }
            val knot = at + Offset(-sin(a) * low, cos(a) * low)
            string.reset()
            string.moveTo(knot.x, knot.y)
            val lag = -tilt * wide * 0.10f
            string.cubicTo(knot.x + lag * 1.4f, knot.y + wide * 0.26f, knot.x - lag * 1.8f, knot.y + wide * 0.44f, knot.x + lag, knot.y + wide * 0.74f)
            drawPath(string, Color.White, 0.85f, Stroke(1.7f * density, cap = StrokeCap.Round))
            sprite(app.paints.balloon(BalloonForm.entries[d.figure], d.hue), at, wide, turn, breathe)
        }
        Kind.LANTERN -> sprite(app.paints.lantern(d.hue), at, wide * 1.12f, tilt * 4f)
        Kind.SHAPE -> sprite(app.paints.shape(Figure.entries[d.figure], d.hue), at, wide, tilt * 6f)
        Kind.LETTER, Kind.NUMBER -> {
            sprite(app.paints.bubble(d.hue), at, wide, squash = breathe)
            val text = if (d.kind == Kind.NUMBER) "${d.figure}" else letter(d.figure, app.journey.settings.letters)
            write(text, at, d.r * density * (if (text.length > 1) 0.80f else 0.98f) * grow, deepHue(d.hue))
        }
        Kind.GIFT -> {
            for (i in 0 until 6) {
                val b = now / 900f + i * PI.toFloat() / 3
                sparkle(at + Offset(cos(b), sin(b)) * (wide * 0.56f), (3.2f + 1.6f * sin(now / 210f + i * 2)) * density, Color(0xFFFFF0B0))
            }
            d.sticker?.let { sprite(app.paints.sticker(it), at, wide * 0.62f, tilt * 7f) }
            sprite(app.paints.bubble(d.hue), at, wide * (1f + 0.02f * sin(now / 260f)), squash = breathe)
        }
        else -> sprite(app.paints.bubble(d.hue), at, wide, squash = breathe)
    }
}

private fun letter(index: Int, style: Letters): String {
    val big = 'A' + index
    val small = 'a' + index
    return when (style) {
        Letters.CAPITAL -> "$big"
        Letters.SMALL -> "$small"
        Letters.BOTH -> "$big$small"
    }
}

private fun DrawScope.bloom(app: App, t: Trace, now: Long, density: Float) {
    val age = (now - t.at) / 1000f
    val spread = 1f - 1f / (1f + age * 5f)
    val fade = (1f - age / (Seen.BLOOM.life / 1000f)).coerceIn(0f, 1f)
    val dark = com.inkfernstudio.balloonbubblepop.logic.paint.Scenery.starlight(app.light.coerceAtLeast(0f))
    sprite(
        app.paints.bloom(t.seed % 3), Offset(t.x, t.y) * density, t.r * density * (1.5f + 2.0f * spread), (t.seed * 67 % 360).toFloat(),
        alpha = min(1f, age * 7f) * fade * (0.62f - 0.2f * dark), tint = hue(t.hue),
    )
}

private fun DrawScope.ownStar(at: Offset, k: Float, now: Long) {
    val blink = 0.75f + 0.25f * sin(now / 500f + at.x)
    drawCircle(Color(0xFFFFE9A8), 9f * k, at, alpha = 0.16f * blink)
    sparkle(at, 7f * k * (0.85f + 0.15f * blink), Color(0xFFFFF3C4))
}

/** A star with four soft points. */
fun DrawScope.sparkle(at: Offset, r: Float, color: Color, alpha: Float = 1f) {
    val p = Path()
    val w = r * 0.16f
    p.moveTo(at.x, at.y - r)
    p.quadraticTo(at.x + w, at.y - w, at.x + r, at.y)
    p.quadraticTo(at.x + w, at.y + w, at.x, at.y + r)
    p.quadraticTo(at.x - w, at.y + w, at.x - r, at.y)
    p.quadraticTo(at.x - w, at.y - w, at.x, at.y - r)
    drawPath(p, color, alpha.coerceIn(0f, 1f))
}

private fun out(t: Float) = 1f - (1f - t) * (1f - t) * (1f - t)

/** Comes up a little too far and settles. */
private fun spring(t: Float): Float = if (t >= 1f) 1f else 1f - (1f - t) * (1f - t) * cos(t * 7.5f)

private fun DrawScope.seen(app: App, t: Trace, now: Long, density: Float, calm: Boolean) {
    val p = ((now - t.at).toFloat() / t.life).coerceIn(0f, 1f)
    val at = Offset(t.x, t.y) * density
    val r = t.r * density
    when (t.kind) {
        Seen.RUBBER -> {
            val n = if (calm) 6 else 11
            for (i in 0 until n) {
                val a = i * 2 * PI.toFloat() / n + t.seed
                val far = r * (0.55f + (0.75f + 0.3f * sin(i * 5f)) * out(p))
                val place = at + Offset(cos(a) * far, sin(a) * far + r * 1.1f * p * p)
                val size = r * 0.20f * (1f - p * 0.6f)
                drawOval(hue(t.hue), place - Offset(size, size * 0.6f), androidx.compose.ui.geometry.Size(size * 2, size * 1.2f), alpha = (1f - p) * 0.95f)
            }
            drawCircle(Color.White, r * (0.7f + 0.7f * out(p)), at, alpha = (1 - p) * 0.75f, style = Stroke(r * 0.12f * (1 - p)))
        }
        Seen.SOAP -> {
            for (k in 0..2) {
                val from = k * 120f - now % 1000 * 0.1f
                val ring = r * (0.98f + 0.32f * out(p) + 0.03f * k)
                val box = androidx.compose.ui.geometry.Size(ring * 2, ring * 2)
                drawArc(lighter(hue(t.hue + k * 2)), from, 78f * (1 - p), false, at - Offset(ring, ring), box, (1 - p) * 0.9f, Stroke(2.2f * density, cap = StrokeCap.Round))
            }
            val n = if (calm) 6 else 12
            for (i in 0 until n) {
                val a = i * 2 * PI.toFloat() / n + t.seed
                val far = r * (0.9f + (0.55f + 0.25f * sin(i * 3f)) * out(p))
                val place = at + Offset(cos(a) * far, sin(a) * far + r * 0.5f * p * p)
                drawCircle(Color.White, r * 0.055f * (1 - p * 0.5f) * (1 + i % 3 * 0.4f), place, alpha = (1 - p) * 0.95f)
            }
        }
        Seen.GLOW -> {
            for (i in 0 until 10) {
                val a = i * 2 * PI.toFloat() / 10 + t.seed
                sparkle(at + Offset(cos(a), sin(a)) * (r * (0.3f + 1.3f * out(p))), r * 0.20f * (1 - p), Color(0xFFFFDC8A), 1 - p)
            }
            drawCircle(Color(0xFFFFE9A8), r * (0.5f + 1.2f * out(p)), at, alpha = (1 - p) * 0.28f)
        }
        Seen.RIPPLE -> for (k in 0..1) {
            drawCircle(Color.White, r * (0.35f + (0.9f + 0.35f * k) * out(p)), at, alpha = (1 - p) * (0.8f - 0.3f * k), style = Stroke(2.4f * density))
        }
        Seen.PICTURE -> {
            val fade = ((1f - p) / 0.22f).coerceIn(0f, 1f)
            val pop = spring((p / 0.26f).coerceAtMost(1f))
            sprite(app.paints.sticker(t.sticker ?: return), keepIn(at + Offset(0f, -26f * density * out(p)), r * 1.2f), r * 2.35f * pop, 5f * sin(p * 14f) * (1 - p), alpha = fade)
        }
        Seen.COUNT -> {
            // The number, shown as things that can be counted: rows of five.
            val fade = ((1f - p) / 0.2f).coerceIn(0f, 1f)
            val rows = (t.count + 4) / 5
            val step = 25f * density
            val columns = min(5, t.count)
            val middle = keepIn(at, step * 2.7f)
            for (i in 0 until t.count) {
                val here = ((p * t.life - i * 60f) / 260f).coerceIn(0f, 1f)
                val spot = middle + Offset((i % 5 - (columns - 1) / 2f) * step, (i / 5 - (rows - 1) / 2f) * step - 20f * density * out(p))
                val dot = step * 0.40f * spring(here)
                if (here > 0f) {
                    drawCircle(Color.White, dot + 2.4f * density, spot, alpha = fade)
                    drawCircle(hue(t.hue), dot, spot, alpha = fade)
                    drawCircle(Color.White, dot * 0.26f, spot - Offset(dot * 0.32f, dot * 0.36f), alpha = fade * 0.9f)
                }
            }
        }
        else -> Unit
    }
}

private fun lighter(c: Color) = androidx.compose.ui.graphics.lerp(c, Color.White, 0.35f)

private fun DrawScope.keepIn(at: Offset, margin: Float) = Offset(
    at.x.coerceIn(min(margin, size.width / 2), (size.width - margin).coerceAtLeast(size.width / 2)),
    at.y.coerceIn(min(margin, size.height / 2), (size.height - margin).coerceAtLeast(size.height / 2)),
)

/** A new sticker: it comes to the middle, is looked at, and flies off to the book. Play goes on underneath. */
private fun DrawScope.reveal(app: App, t: Trace, now: Long, density: Float, calm: Boolean) {
    val sticker = t.sticker ?: return
    val age = (now - t.at) / 1000f
    val from = Offset(t.x, t.y) * density
    val middle = Offset(size.width / 2, size.height * 0.40f)
    val home = Offset(size.width / 2, size.height + 60f * density)
    val big = min(size.width, size.height) * 0.60f
    val come = out((age / 0.55f).coerceIn(0f, 1f))
    val go = ((age - 2.6f) / 0.75f).coerceIn(0f, 1f).let { it * it }
    val at = from + (middle - from) * come + (home - middle) * go
    val wide = (t.r * 1.2f * density + (big - t.r * 1.2f * density) * spring((age / 0.8f).coerceIn(0f, 1f))) * (1f - 0.7f * go)
    val shine = come * (1f - go)
    for (i in 0 until 12) {
        val a = i * PI.toFloat() / 6 + (if (calm) 0f else age * 0.35f)
        val dir = Offset(cos(a), sin(a))
        drawLine(Color(0xFFFFF1B8), at + dir * (wide * 0.50f), at + dir * (wide * (0.66f + (if (calm) 0f else 0.05f * sin(age * 5 + i)))), wide * 0.035f, StrokeCap.Round, alpha = 0.8f * shine)
    }
    drawCircle(Color.White, wide * 0.52f, at, alpha = 0.40f * shine)
    sprite(app.paints.sticker(sticker), at, wide, (if (calm) 0f else 5f * sin(age * 4.2f)) + go * 40f)
    for (i in 0 until 9) {
        val a = i * 0.7f + age * 0.9f
        sparkle(at + Offset(cos(a), sin(a)) * (wide * (0.52f + 0.09f * sin(age * 3 + i * 2))), wide * 0.035f * (1.3f + sin(age * 6 + i)), hue(i), shine)
    }
}

/** The end of a day with a sunset: nothing left to pop, a sleeping moon, and a star for every touch. */
@Composable
fun GoodNightPage(app: App, clock: () -> Long) {
    val sparks = remember { ArrayList<Triple<Float, Float, Long>>() }
    var note by remember { mutableIntStateOf(0) }
    var nudge by remember { mutableIntStateOf(0) }
    val text = stringResource(R.string.good_night)
    BackHandler { nudge++ }
    LaunchedEffect(Unit) { app.feel.play(Tone.DAWN, -5) }
    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier.fillMaxSize().semantics { contentDescription = text }.pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) for (c in awaitPointerEvent().changes) {
                        if (c.changedToDown()) {
                            sparks += Triple(c.position.x, c.position.y, clock())
                            if (sparks.size > 60) sparks.removeAt(0)
                            app.feel.play(Tone.CHIME, Tunes.note(Place.NIGHT, note++), 0.6f)
                        }
                        c.consume()
                    }
                }
            },
        ) {
            val now = clock()
            for ((x, y, at) in sparks) ownStar(Offset(x, y), density * (0.4f + 0.8f * out(((now - at) / 700f).coerceIn(0f, 1f))), now)
            val breath = 1f + 0.022f * sin(now / 1500f)
            val wide = min(size.width * 1.02f, size.height * 0.92f)
            val middle = Offset(size.width / 2, size.height * 0.34f)
            sprite(app.paints.moon(true), middle, wide * breath)
            for (i in 0..2) {
                val p = ((now / 3600f) + i / 3f) % 1f
                write("z", middle + Offset(wide * (0.20f + 0.16f * p), -wide * (0.18f + 0.18f * p)), wide * (0.035f + 0.035f * p), Color(0xFFDDE6FF), null, alpha = sin(p * PI.toFloat()) * 0.9f)
            }
            val room = size.width * 0.72f / com.inkfernstudio.balloonbubblepop.logic.Brush.widthOf(text) * 10
            write(text, Offset(size.width / 2, middle.y + wide * 0.36f), min(room, wide * 0.105f), Color(0xFFFFF3CF), Color(0xFF26315F))
        }
        HoldButton(
            Mark.HOME, stringResource(R.string.new_morning), stringResource(R.string.hold_home), app.feel,
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(6.dp).align(Alignment.TopStart), nudge,
        ) { app.go(Route.HOME) }
    }
}
