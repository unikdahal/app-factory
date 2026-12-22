package com.inkfernstudio.balloonbubblepop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush as Fill
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inkfernstudio.balloonbubblepop.logic.Brush
import com.inkfernstudio.balloonbubblepop.logic.Tone
import com.inkfernstudio.balloonbubblepop.logic.paint.HUES
import kotlin.math.sin
import kotlinx.coroutines.delay

val Ink = Color(0xFF3E3346)
val Cream = Color(0xFFFFF8EA)
val Rose = Color(0xFFC93A66)
fun hue(i: Int) = Color(HUES[i.mod(HUES.size)]).copy(alpha = 1f)

/** A colour dark enough to be read on white. */
fun deepHue(i: Int) = hue(i).let { Color(it.red * 0.66f, it.green * 0.60f, it.blue * 0.66f) }

/** For the page of the grown-ups and the question in front of it. The skies bring their own colours. */
@Composable
fun PaperTheme(dark: Boolean, content: @Composable () -> Unit) {
    val colors = if (dark) {
        darkColorScheme(
            primary = Color(0xFFFFB0C4), onPrimary = Color(0xFF4A1026), primaryContainer = Color(0xFF6B2A42), onPrimaryContainer = Color(0xFFFFE3EA),
            background = Color(0xFF171E3C), onBackground = Color(0xFFF4EEE4), surface = Color(0xFF222B4F), onSurface = Color(0xFFF4EEE4),
            surfaceVariant = Color(0xFF2F3A66), onSurfaceVariant = Color(0xFFCBD0E6), outline = Color(0xFF7C87B4), surfaceContainerHigh = Color(0xFF27315A),
            surfaceTint = Color.Transparent,
        )
    } else {
        lightColorScheme(
            primary = Rose, onPrimary = Color.White, primaryContainer = Color(0xFFFFDCE5), onPrimaryContainer = Color(0xFF7A1D3B),
            background = Color(0xFFDDF0F7), onBackground = Ink, surface = Cream, onSurface = Ink,
            surfaceVariant = Color(0xFFF1E7D4), onSurfaceVariant = Color(0xFF655A6B), outline = Color(0xFF9C8FA0), surfaceContainerHigh = Cream,
            surfaceTint = Color.Transparent,
        )
    }
    val round = RoundedCornerShape(28.dp)
    MaterialTheme(colors, shapes = Shapes(RoundedCornerShape(10.dp), RoundedCornerShape(16.dp), RoundedCornerShape(22.dp), round, round), content = content)
}

/** Milliseconds that only run while the app is in front. Read it while drawing, not while composing. */
@Composable
fun rememberClock(): State<Long> {
    val time = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        var last = withFrameMillis { it }
        while (true) withFrameMillis {
            time.longValue += (it - last).coerceIn(0, 60)
            last = it
        }
    }
    return time
}

/** Draws a square sprite around a place, at any size, without snapping to whole pixels. */
fun DrawScope.sprite(
    image: ImageBitmap?, center: Offset, width: Float, turn: Float = 0f, squash: Float = 1f, alpha: Float = 1f, tint: Color? = null, flip: Boolean = false,
) {
    if (image == null || width <= 0f || alpha <= 0f) return
    val k = width / image.width
    withTransform({
        translate(center.x, center.y)
        rotate(turn, Offset.Zero)
        scale(k * squash * (if (flip) -1f else 1f), k / squash, Offset.Zero)
        translate(-image.width / 2f, -image.height / 2f)
    }) {
        drawImage(image, alpha = alpha.coerceIn(0f, 1f), colorFilter = tint?.let { ColorFilter.tint(it) }, filterQuality = FilterQuality.Medium)
    }
}

private val paths = HashMap<Char, Path>()

private fun pathOf(c: Char): Path = paths.getOrPut(c) {
    Path().apply {
        for (line in Brush.of(c).lines) for (i in line.indices step 2) if (i == 0) moveTo(line[0], line[1]) else lineTo(line[i], line[i + 1])
    }
}

/** Writes with the app's own brush, centred on a place. [height] is the height of a capital letter. */
fun DrawScope.write(text: String, center: Offset, height: Float, ink: Color, edge: Color? = Color.White, weight: Float = 1.75f, alpha: Float = 1f) {
    val k = height / 10f
    val wide = Brush.widthOf(text) * k
    for (pass in 0..1) {
        val color = (if (pass == 0) edge ?: continue else ink)
        val stroke = Stroke(if (pass == 0) weight + 1.5f else weight, cap = StrokeCap.Round, join = StrokeJoin.Round)
        var x = center.x - wide / 2
        for (c in text) {
            withTransform({
                translate(x, center.y - 6f * k)
                scale(k, k, Offset.Zero)
            }) { drawPath(pathOf(c), color, alpha, stroke) }
            x += (Brush.of(c).width + Brush.GAP) * k
        }
    }
}

/** A heading or a label in the brush writing. It grows with the phone's text size and is read out as normal text. */
@Composable
fun Lettering(text: String, height: Dp, modifier: Modifier = Modifier, ink: Color = Ink, edge: Color? = Color.White, title: Boolean = false, silent: Boolean = false) {
    val tall = height * LocalDensity.current.fontScale.coerceIn(1f, 1.5f)
    val k = tall / 10f
    Canvas(
        modifier.size(k * (Brush.widthOf(text) + 3.6f), k * 15.2f).semantics {
            if (!silent) contentDescription = text
            if (title) heading()
        },
    ) { write(text, Offset(size.width / 2, k.toPx() * 7.4f), tall.toPx(), ink, edge) }
}

enum class Mark { HOME, DOOR, GEAR, UNDO, BACK, SHARE }

fun DrawScope.mark(mark: Mark, center: Offset, size: Float, ink: Color) {
    withTransform({
        translate(center.x - size / 2, center.y - size / 2)
        scale(size / 24f, size / 24f, Offset.Zero)
    }) {
        val line = Stroke(2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path()
        when (mark) {
            Mark.HOME -> path.apply { moveTo(3f, 11.5f); lineTo(12f, 3.5f); lineTo(21f, 11.5f); moveTo(5.5f, 10f); lineTo(5.5f, 20f); lineTo(18.5f, 20f); lineTo(18.5f, 10f); moveTo(12f, 20f); lineTo(12f, 14.5f) }
            Mark.DOOR -> path.apply { moveTo(13f, 3.5f); lineTo(5f, 3.5f); lineTo(5f, 20.5f); lineTo(13f, 20.5f); moveTo(11f, 12f); lineTo(21f, 12f); moveTo(17f, 8f); lineTo(21f, 12f); lineTo(17f, 16f) }
            Mark.UNDO -> path.apply { moveTo(9f, 5f); lineTo(4f, 10f); lineTo(9f, 15f); moveTo(4f, 10f); lineTo(14f, 10f); cubicTo(21f, 10f, 21f, 19f, 14f, 19f); lineTo(10f, 19f) }
            Mark.BACK -> path.apply { moveTo(20f, 12f); lineTo(4f, 12f); moveTo(11f, 5f); lineTo(4f, 12f); lineTo(11f, 19f) }
            Mark.SHARE -> path.apply { moveTo(12f, 15f); lineTo(12f, 3f); moveTo(7.5f, 7.5f); lineTo(12f, 3f); lineTo(16.5f, 7.5f); moveTo(5f, 12f); lineTo(5f, 20.5f); lineTo(19f, 20.5f); lineTo(19f, 12f) }
            Mark.GEAR -> {
                drawCircle(ink, 3.2f, Offset(12f, 12f), style = line)
                drawCircle(ink, 6.8f, Offset(12f, 12f), style = line)
                for (i in 0 until 8) {
                    val a = i * 0.785398f
                    val c = kotlin.math.cos(a)
                    val s = sin(a)
                    drawLine(ink, Offset(12 + 7.6f * c, 12 + 7.6f * s), Offset(12 + 10.2f * c, 12 + 10.2f * s), 3f, StrokeCap.Round)
                }
            }
        }
        drawPath(path, ink, style = line)
    }
}

/** A drop of milky glass that a mark sits on. */
fun DrawScope.pebble(center: Offset, r: Float, color: Color = Cream) {
    drawCircle(Fill.radialGradient(listOf(Ink.copy(alpha = 0.26f), Color.Transparent), center + Offset(0f, r * 0.10f), r * 1.18f), r * 1.18f, center + Offset(0f, r * 0.10f))
    drawCircle(Fill.radialGradient(listOf(Color.White, color), center - Offset(r * 0.3f, r * 0.4f), r * 1.5f), r, center, alpha = 0.94f)
    drawCircle(Color.White, r * 0.94f, center, style = Stroke(r * 0.06f), alpha = 0.9f)
}

/** A round picture button, 64dp. It sinks a little under a finger. */
@Composable
fun PebbleButton(mark: Mark, label: String, modifier: Modifier = Modifier, enabled: Boolean = true, onTap: () -> Unit) {
    var down by remember { mutableStateOf(false) }
    val tap by rememberUpdatedState(onTap)
    val on by rememberUpdatedState(enabled)
    Canvas(
        modifier.size(64.dp)
            .semantics {
                contentDescription = label
                role = Role.Button
                if (enabled) onClick { tap(); true }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    down = true
                    val up = waitForUpOrCancellation()
                    down = false
                    if (up != null && on) tap()
                }
            },
    ) {
        val r = size.width * (if (down) 0.40f else 0.44f)
        pebble(center, r)
        mark(mark, center, r * 1.05f, Ink.copy(alpha = if (enabled) 1f else 0.3f))
    }
}

/**
 * The way out. It takes a long press, so a small hand can't leave by accident. A short tap shows how.
 * With TalkBack a double tap is enough, because that can't happen by accident.
 */
@Composable
fun HoldButton(mark: Mark, label: String, hint: String, feel: Feel, modifier: Modifier = Modifier, nudge: Int = 0, onHeld: () -> Unit) {
    var held by remember { mutableFloatStateOf(0f) }
    var pressing by remember { mutableStateOf(false) }
    var telling by remember { mutableStateOf(false) }
    val leave by rememberUpdatedState(onHeld)
    LaunchedEffect(nudge) { if (nudge > 0) telling = true }
    LaunchedEffect(telling, pressing) {
        if (telling && !pressing) {
            delay(2600)
            telling = false
        }
    }
    LaunchedEffect(pressing) {
        var last = withFrameMillis { it }
        while (pressing || held > 0f) withFrameMillis {
            held = (held + (it - last) / (if (pressing) HOLD_MILLIS else -220f)).coerceIn(0f, 1f)
            last = it
        }
    }
    Box(modifier) {
        Canvas(
            Modifier.size(72.dp)
                .semantics {
                    contentDescription = label
                    role = Role.Button
                    onClick { leave(); true }
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown().consume()
                        pressing = true
                        feel.play(Tone.HOLD)
                        val early = withTimeoutOrNull(HOLD_MILLIS.toLong()) { waitForUpOrCancellation(); true } != null
                        pressing = false
                        if (early) telling = true else {
                            held = 0f
                            feel.buzz(firm = true)
                            leave()
                        }
                    }
                },
        ) {
            val r = size.width * (0.40f - 0.03f * held)
            pebble(center, r)
            mark(mark, center, r * 1.02f, Ink)
            val ring = Size(r * 2.12f, r * 2.12f)
            val from = center - Offset(ring.width / 2, ring.height / 2)
            if (held > 0f) drawArc(hue(0), -90f, 360f * held, false, from, ring, style = Stroke(r * 0.17f, cap = StrokeCap.Round))
        }
        if (telling) Hint(hint, Modifier.align(Alignment.CenterStart).padding(start = 76.dp))
    }
}

const val HOLD_MILLIS = 900f

@Composable
private fun Hint(text: String, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(22.dp), color = Cream, contentColor = Ink, shadowElevation = 4.dp) {
        Text(text, Modifier.padding(16.dp, 11.dp), style = MaterialTheme.typography.titleMedium)
    }
}
