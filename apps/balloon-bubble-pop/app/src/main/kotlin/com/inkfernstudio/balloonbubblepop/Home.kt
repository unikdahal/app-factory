package com.inkfernstudio.balloonbubblepop

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.inkfernstudio.balloonbubblepop.logic.BalloonForm
import com.inkfernstudio.balloonbubblepop.logic.Brush
import com.inkfernstudio.balloonbubblepop.logic.Figure
import com.inkfernstudio.balloonbubblepop.logic.Place
import com.inkfernstudio.balloonbubblepop.logic.Sticker
import com.inkfernstudio.balloonbubblepop.logic.Tone
import com.inkfernstudio.balloonbubblepop.logic.Tunes
import dev.factory.ui.ParentalGate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/** The first screen is a toy already: every game waits in a bubble, and popping the bubble opens it. */
@Composable
fun HomePage(app: App, clock: () -> Long, dark: Boolean, onClose: () -> Unit) {
    var nudge by remember { mutableIntStateOf(0) }
    var asking by remember { mutableStateOf(false) }
    var popping by remember { mutableStateOf<Place?>(null) }
    BackHandler { nudge++ }
    LaunchedEffect(popping) {
        val place = popping ?: return@LaunchedEffect
        delay(300)
        app.open(place)
    }
    val names = stringArrayResource(R.array.places)
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        val wide = maxWidth > maxHeight
        // Text at 200% makes the labels larger, so the bubbles give a little room.
        val label = 14.5.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.5f)
        val rows = if (wide) listOf(4, 3) else listOf(2, 3, 2)
        val top = if (wide) 8.dp else 84.dp
        val floor = maxHeight * (if (wide) 0.98f else 0.825f)
        val rowHeight = (floor - top) / rows.size
        val across = if (wide) maxWidth - 176.dp else maxWidth
        val cell = min(min(across / rows.max() * 0.98f, rowHeight - label * 2.1f), 196.dp)
        var index = 0
        rows.forEachIndexed { r, count ->
            val step = if (count == 2 && !wide) across * 0.44f else across / rows.max()
            repeat(count) { c ->
                val place = Place.entries[index]
                val x = maxWidth / 2 + step * (c - (count - 1) / 2f) - cell / 2
                // Neighbours don't stand in a straight line.
                val lift = rowHeight * (if (c % 2 == 0) 0.045f else -0.045f)
                val y = top + rowHeight * r + (rowHeight - cell - label * 1.5f) / 2 + lift
                GameBubble(app, place, names[place.ordinal], cell, label, clock, popping == place, Modifier.offset(x, y)) { if (popping == null) popping = place }
                index++
            }
        }
        BookButton(app, stringResource(R.string.sticker_book), clock, Modifier.align(if (wide) Alignment.BottomEnd else Alignment.BottomCenter).padding(bottom = 6.dp, end = if (wide) 4.dp else 0.dp), if (wide) min(150.dp, maxHeight * 0.42f) else min(164.dp, maxHeight * 0.18f)) {
            app.feel.play(Tone.STICK)
            app.go(Route.BOOK)
        }
        HoldButton(Mark.DOOR, stringResource(R.string.close_app), stringResource(R.string.hold_close), app.feel, Modifier.padding(6.dp).align(Alignment.TopStart), nudge, onClose)
        PebbleButton(Mark.GEAR, stringResource(R.string.grown_ups), Modifier.padding(10.dp).align(Alignment.TopEnd)) { asking = true }
    }
    if (asking) PaperTheme(dark) {
        ParentalGate(onPassed = { asking = false; app.go(Route.GROWN_UPS) }, onDismiss = { asking = false })
    }
}

@Composable
private fun GameBubble(app: App, place: Place, name: String, cell: Dp, label: Dp, clock: () -> Long, popped: Boolean, modifier: Modifier, onPop: () -> Unit) {
    var poppedAt by remember { mutableLongStateOf(-1L) }
    val calm = app.journey.settings.calm
    val room = label * 1.5f
    val pop = {
        poppedAt = clock()
        app.feel.play(Tone.BUBBLE, -3)
        app.feel.play(Tone.BELL, Tunes.note(Place.WAND, place.ordinal))
        app.feel.buzz()
        onPop()
    }
    Canvas(
        modifier.size(cell, cell + room)
            .graphicsLayer {
                val t = clock() / 1000f
                val i = place.ordinal
                if (!calm) {
                    translationY = 5.dp.toPx() * sin(t * 0.9f + i * 1.7f)
                    translationX = 3.dp.toPx() * sin(t * 0.6f + i * 2.3f)
                }
            }
            .semantics {
                contentDescription = name
                role = Role.Button
                onClick { pop(); true }
            }
            .pointerInput(place) {
                awaitEachGesture {
                    awaitFirstDown().consume()
                    if (poppedAt < 0) pop()
                }
            },
    ) {
        val t = clock()
        val at = Offset(size.width / 2, size.width / 2)
        val wide = size.width * 0.99f
        val p = if (popped && poppedAt >= 0) ((t - poppedAt) / 300f).coerceIn(0f, 1f) else 0f
        toy(app, place, at, wide * 0.5f * (1f + 0.25f * p), t)
        if (p == 0f) sprite(app.paints.bubble(place.ordinal), at, wide, squash = if (calm) 1f else 1f + 0.012f * sin(t / 500f + place.ordinal))
        else for (i in 0 until 14) {
            val a = i * 2 * PI.toFloat() / 14
            drawCircle(Color.White, wide * 0.022f * (1 + i % 3 * 0.4f), at + Offset(cos(a), sin(a)) * (wide * (0.45f + 0.16f * p)), alpha = 1 - p)
        }
        // A plain word, for the grown-up who is reading along.
        val fit = kotlin.math.min(label.toPx(), size.width * 0.94f / (Brush.widthOf(name) + 3f) * 10f)
        write(name, Offset(size.width / 2, size.width + room.toPx() * 0.34f), fit, Ink, Color.White.copy(alpha = 0.92f))
    }
}

/** What is inside the bubble: the game itself, small. */
private fun DrawScope.toy(app: App, place: Place, at: Offset, r: Float, t: Long) {
    val sway = sin(t / 700f)
    when (place) {
        Place.BALLOONS -> {
            for ((i, q) in listOf(Triple(-0.42f, -0.02f, 3), Triple(0.42f, 0.02f, 1), Triple(0f, -0.20f, 0)).withIndex()) {
                val c = at + Offset(q.first * r + sway * r * 0.02f * (i + 1), q.second * r)
                drawLine(Color.White, c + Offset(0f, r * 0.42f), at + Offset(0f, r * 0.72f), r * 0.03f, StrokeCap.Round)
                sprite(app.paints.balloon(BalloonForm.ROUND, q.third), c, r * 1.02f, q.first * 20f)
            }
        }
        Place.BUBBLES -> {
            sprite(app.paints.bubble(4), at + Offset(-r * 0.18f, r * 0.12f), r * 1.02f)
            sprite(app.paints.bubble(1), at + Offset(r * 0.42f, -r * 0.26f + sway * r * 0.03f), r * 0.68f)
            sprite(app.paints.bubble(5), at + Offset(-r * 0.30f, -r * 0.52f - sway * r * 0.03f), r * 0.42f)
        }
        Place.WAND -> {
            val ring = at + Offset(-r * 0.16f, -r * 0.10f)
            val stroke = Stroke(r * 0.13f, cap = StrokeCap.Round)
            drawLine(Color.White, ring + Offset(-r * 0.2f, r * 0.3f), at + Offset(-r * 0.58f, r * 0.72f), r * 0.22f, StrokeCap.Round)
            drawLine(hue(0), ring + Offset(-r * 0.2f, r * 0.3f), at + Offset(-r * 0.58f, r * 0.72f), r * 0.13f, StrokeCap.Round)
            drawCircle(Color.White, r * 0.36f, ring, style = Stroke(r * 0.21f))
            drawCircle(hue(0), r * 0.36f, ring, style = stroke)
            sprite(app.paints.bubble(3), ring, r * 0.74f)
            sprite(app.paints.bubble(1), at + Offset(r * 0.50f, -r * 0.34f + sway * r * 0.04f), r * 0.52f)
            sprite(app.paints.bubble(4), at + Offset(r * 0.46f, r * 0.28f - sway * r * 0.03f), r * 0.34f)
        }
        Place.LETTERS -> {
            write("A", at + Offset(-r * 0.42f, -r * 0.16f), r * 0.62f, deepHue(0))
            write("B", at + Offset(r * 0.34f, -r * 0.26f), r * 0.62f, deepHue(4))
            write("C", at + Offset(r * 0.02f, r * 0.46f), r * 0.62f, deepHue(2))
        }
        Place.NUMBERS -> {
            write("1", at + Offset(-r * 0.46f, -r * 0.14f), r * 0.62f, deepHue(6))
            write("2", at + Offset(r * 0.20f, -r * 0.28f), r * 0.62f, deepHue(3))
            write("3", at + Offset(r * 0.06f, r * 0.46f), r * 0.62f, deepHue(5))
        }
        Place.SHAPES -> {
            // Laid twice, so that they stay clear inside another bubble.
            repeat(2) {
                sprite(app.paints.shape(Figure.STAR, 1), at + Offset(-r * 0.32f, -r * 0.24f), r * 0.86f, sway * 5f)
                sprite(app.paints.shape(Figure.HEART, 0), at + Offset(r * 0.42f, -r * 0.08f), r * 0.72f, -sway * 5f)
                sprite(app.paints.shape(Figure.SQUARE, 4), at + Offset(-r * 0.06f, r * 0.48f), r * 0.68f, sway * 4f)
            }
        }
        Place.NIGHT -> {
            drawCircle(Color(0xFF26356B), r * 0.92f, at, alpha = 0.92f)
            sprite(app.paints.moon(false), at + Offset(-r * 0.10f, -r * 0.08f), r * 1.55f)
            sprite(app.paints.lantern(1), at + Offset(r * 0.46f, r * 0.34f + sway * r * 0.03f), r * 0.60f)
            for ((x, y) in listOf(0.52f to -0.44f, -0.62f to 0.36f, -0.08f to 0.66f)) sparkle(at + Offset(x * r, y * r), r * 0.10f, Color(0xFFFFF0B8))
        }
    }
}

/** The open book on the grass, with the newest stickers on its pages. */
@Composable
private fun BookButton(app: App, name: String, clock: () -> Long, modifier: Modifier, wide: Dp, onTap: () -> Unit) {
    val newest = app.journey.earned.takeLast(2)
    Box(modifier) {
        Canvas(
            Modifier.size(wide, wide * 0.78f)
                .semantics {
                    contentDescription = name
                    role = Role.Button
                    onClick { onTap(); true }
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown().consume()
                        app.feel.buzz()
                        onTap()
                    }
                },
        ) {
            val w = size.width
            val h = w * 0.54f
            val y = h * 0.10f
            drawOval(Color(0xFF2B4A3A), Offset(w * 0.04f, h * 0.86f), Size(w * 0.92f, h * 0.26f), alpha = 0.26f)
            fun leaf(side: Float, inset: Float, color: Color) {
                val c = w / 2
                val far = c + side * w * (0.47f - inset)
                val path = Path().apply {
                    moveTo(c, y + h * (0.10f + inset))
                    cubicTo(c + side * w * 0.12f, y - h * 0.08f + h * inset, c + side * w * 0.34f, y - h * 0.02f + h * inset, far, y + h * (0.06f + inset))
                    lineTo(far, y + h * (0.86f - inset))
                    cubicTo(c + side * w * 0.34f, y + h * (0.78f - inset), c + side * w * 0.12f, y + h * (0.74f - inset), c, y + h * (0.93f - inset))
                    close()
                }
                drawPath(path, color)
            }
            for (s in listOf(-1f, 1f)) {
                leaf(s, -0.02f, hue(0))
                leaf(s, 0.02f, Color(0xFFFFFBF1))
            }
            drawLine(Color(0xFFD9CDB8), Offset(w / 2, y + h * 0.13f), Offset(w / 2, y + h * 0.90f), w * 0.012f)
            val show = newest.ifEmpty { listOf(Sticker.DUCK, Sticker.STAR) }
            show.forEachIndexed { i, s ->
                val at = Offset(w * (if (i == 0) 0.27f else 0.73f), y + h * 0.42f)
                if (newest.isEmpty()) sprite(app.paints.sticker(s), at, h * 0.62f, tint = Color(0xFFE6DAC5))
                else sprite(app.paints.sticker(s), at, h * 0.74f, 4f * sin(clock() / 800f + i))
            }
            val tall = w * 0.092f
            val fit = kotlin.math.min(tall, w * 0.98f / (Brush.widthOf(name) + 3f) * 10f)
            write(name, Offset(w / 2, h * 1.27f), fit, Ink, Color.White.copy(alpha = 0.92f))
        }
    }
}
