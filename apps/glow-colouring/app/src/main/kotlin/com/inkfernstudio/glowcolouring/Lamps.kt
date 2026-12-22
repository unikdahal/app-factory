package com.inkfernstudio.glowcolouring

import android.animation.ValueAnimator
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inkfernstudio.glowcolouring.logic.Entry
import com.inkfernstudio.glowcolouring.logic.Lantern
import com.inkfernstudio.glowcolouring.logic.Light
import com.inkfernstudio.glowcolouring.logic.Page
import com.inkfernstudio.glowcolouring.logic.Props
import com.inkfernstudio.glowcolouring.logic.Tubes
import com.inkfernstudio.glowcolouring.logic.Voice
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun tint(rgb: Int, alpha: Float = 1f) = Color(rgb.at(alpha))

/** What every lamp needs to answer a touch. */
class Feel(val chimes: Chimes?, val buzz: Boolean, val calm: Boolean)

val LocalFeel = staticCompositionLocalOf { Feel(null, buzz = false, calm = true) }

/** Seconds since the screen opened. It stands still when someone wants calm, here or in the phone's settings. */
val LocalTime = staticCompositionLocalOf<State<Float>> { mutableFloatStateOf(0f) }

@Composable
fun Alive(feel: Feel, content: @Composable () -> Unit) {
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(feel.calm) {
        if (feel.calm) return@LaunchedEffect
        val start = withFrameNanos { it } - (time.floatValue * 1e9).toLong()
        while (true) withFrameNanos { time.floatValue = (it - start) / 1e9f }
    }
    CompositionLocalProvider(LocalFeel provides feel, LocalTime provides time, content = content)
}

fun stillWanted(calm: Boolean) = calm || !ValueAnimator.areAnimatorsEnabled()

@Composable
fun rememberTouch(): (Int, Voice.Kind) -> Unit {
    val feel = LocalFeel.current
    val view = LocalView.current
    return remember(feel, view) {
        { note, kind ->
            feel.chimes?.play(note, kind)
            if (feel.buzz) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }
}

/** Draws a line as a glowing tube, without blur, so that it can be drawn on the screen itself. */
fun DrawScope.tube(path: Path, rgb: Int, width: Float, on: Float = 1f) {
    fun line(size: Float, alpha: Float, tone: Int) =
        drawPath(path, tint(tone), alpha, Stroke(size, cap = StrokeCap.Round, join = StrokeJoin.Round))
    if (on > 0) {
        line(width * 5.2f, .05f * on, rgb)
        line(width * 4f, .06f * on, rgb)
        line(width * 3f, .09f * on, rgb)
        line(width * 2.1f, .16f * on, rgb)
    }
    line(width, 1f, mix(mix(rgb, Night.PAGE, .55f), rgb, on))
    if (on > 0) line(width * .45f, .9f * on, mix(rgb, Night.WHITE, .8f))
}

/** Words bent from glass. Other languages and signs fall back to the phone's own letters. */
@Composable
fun NeonText(text: String, light: Light, size: Dp, modifier: Modifier = Modifier, on: Float = 1f, title: Boolean = false) {
    val scale = LocalDensity.current.fontScale.coerceIn(.9f, 1.35f)
    val small = text.lowercase()
    val label = modifier.semantics(mergeDescendants = true) {
        contentDescription = text
        if (title) heading()
    }
    if (!Tubes.covers(small)) {
        Text(text, label, color = tint(mix(light.rgb, Night.WHITE, .5f)), fontSize = (size.value * .9f).sp, fontWeight = FontWeight.Medium)
        return
    }
    val word = remember(small) { Tubes.write(small) }
    val path = remember(small) { Path().apply { word.lines.forEach { addPath(it.path().asComposePath()) } } }
    // The size is that of a small x. Tall letters and tails need room above and below.
    val unit = size.value * scale / 100
    val edge = 22f
    Canvas(label.size(((word.width + edge * 2) * unit).dp, ((Tubes.LOW - Tubes.TOP + edge * 2) * unit).dp)) {
        val fit = min(this.size.width / (word.width + edge * 2), this.size.height / (Tubes.LOW - Tubes.TOP + edge * 2))
        translate((this.size.width - (word.width + edge * 2) * fit) / 2, 0f) {
            scale(fit, Offset.Zero) { translate(edge, edge - Tubes.TOP) { tube(path, light.rgb, 11f, on) } }
        }
    }
}

/** A lamp that swings when it's touched. The swing starts with a kick and dies away like a real one. */
@Composable
fun Modifier.lamp(label: String, note: Int, selected: Boolean? = null, tab: Boolean = false, onClick: () -> Unit): Modifier {
    val touch = rememberTouch()
    val feel = LocalFeel.current
    val scope = rememberCoroutineScope()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val size by animateFloatAsState(if (pressed) .9f else 1f, spring(.45f, Spring.StiffnessMedium), label = "press")
    val swing = remember { Animatable(0f) }
    return this
        .graphicsLayer {
            scaleX = size
            scaleY = size
            rotationZ = swing.value
            transformOrigin = TransformOrigin(.5f, 0f)
        }
        .semantics(mergeDescendants = true) {
            contentDescription = label
            if (selected != null) this.selected = selected
        }
        .clickable(source, indication = null, role = if (tab) Role.Tab else Role.Button) {
            touch(note, Voice.Kind.PLUCK)
            if (!feel.calm) {
                scope.launch {
                    swing.snapTo(if (swing.value > 0) -9f else 9f)
                    swing.animateTo(0f, spring(.18f, 90f))
                }
            }
            onClick()
        }
}

/** The paper lantern of one colour. The chosen one burns brighter and hangs lower. */
@Composable
fun PaperLantern(light: Light, chosen: Boolean, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val bright by animateFloatAsState(if (chosen) 1f else 0f, spring(.55f, 300f), label = "bright")
    val time = LocalTime.current
    val outlines = remember(light) { Props.lantern(light.lantern) }
    val paper = remember(light) { outlines.first().path().asComposePath() }
    val ribs = remember(light) { Path().apply { outlines.drop(1).forEach { addPath(it.path().asComposePath()) } } }
    Box(modifier.lamp(label, light.note, chosen, onClick = onClick), Alignment.TopCenter) {
        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                transformOrigin = TransformOrigin(.5f, 0f)
                rotationZ = 2.2f * sin(time.value * 1.5f + light.ordinal * .9f)
            },
        ) {
            val drop = size.height * (.13f + .13f * bright)
            val fit = min(size.width / 108f, size.height * .72f / 128f) * (.86f + .14f * bright)
            val x = size.width / 2
            drawLine(tint(Night.MOON, .55f), Offset(x, 0f), Offset(x, drop + 6f), 1.6.dp.toPx())
            val middle = drop + 62f * fit
            val glow = light.rgb
            drawCircle(
                Brush.radialGradient(listOf(tint(glow, .2f + .42f * bright), tint(glow, .07f + .16f * bright), Color.Transparent), Offset(x, middle), 92f * fit),
                92f * fit, Offset(x, middle),
            )
            withTransform({
                translate(x, middle)
                scale(fit, fit, Offset.Zero)
            }) {
                drawPath(
                    paper,
                    Brush.radialGradient(
                        0f to tint(mix(glow, Night.WHITE, .25f + .5f * bright)),
                        .6f to tint(mix(glow, Night.PAGE, .22f - .22f * bright)),
                        1f to tint(mix(glow, Night.PAGE, .5f - .2f * bright)),
                        center = Offset(0f, 4f), radius = 66f,
                    ),
                )
                drawPath(ribs, tint(mix(glow, Night.PAGE, .6f), .5f), style = Stroke(2.4f, cap = StrokeCap.Round))
                drawPath(paper, tint(mix(glow, Night.WHITE, .3f + .5f * bright)), style = Stroke(2.6f + 1.6f * bright, join = StrokeJoin.Round))
                drawLine(tint(mix(glow, Night.WHITE, .4f)), Offset(-13f, -55f), Offset(13f, -55f), 7f, StrokeCap.Round)
                if (light.lantern != Lantern.STAR) {
                    drawLine(tint(mix(glow, Night.PAGE, .25f)), Offset(0f, 58f), Offset(0f, 72f), 4f, StrokeCap.Round)
                }
            }
        }
    }
}

/** A round glass lamp with a picture sign in it. It's lit while [on]. */
@Composable
fun GlassLamp(sign: Sign, label: String, modifier: Modifier = Modifier, on: Boolean = false, light: Light = Light.LAGOON, enabled: Boolean = true, size: Dp = 56.dp, onClick: () -> Unit) {
    val lit by animateFloatAsState(if (on) 1f else 0f, spring(.6f, 350f), label = "lit")
    val there by animateFloatAsState(if (enabled) 1f else .32f, label = "there")
    val base = modifier.size(size)
    val touch = if (enabled) base.lamp(label, light.note, if (on) true else null, onClick = onClick) else base
    Canvas(touch) {
        val r = this.size.minDimension / 2
        val middle = Offset(this.size.width / 2, this.size.height / 2)
        if (lit > 0) {
            drawCircle(Brush.radialGradient(listOf(tint(light.rgb, .55f * lit), Color.Transparent), middle, r * 1.45f), r * 1.45f, middle)
        }
        drawCircle(
            Brush.radialGradient(
                listOf(tint(mix(0x26326E, mix(light.rgb, Night.WHITE, .35f), lit), .96f * there), tint(mix(0x141B45, light.rgb, lit), .96f * there)),
                Offset(middle.x, middle.y - r * .3f), r * 1.2f,
            ),
            r * .92f, middle,
        )
        drawCircle(tint(mix(Night.MOON, mix(light.rgb, Night.WHITE, .7f), lit), (.5f + .5f * lit) * there), r * .92f, middle, style = Stroke(1.6.dp.toPx()))
        val unit = r * 1.06f / 100f
        withTransform({
            translate(middle.x - 50 * unit, middle.y - 50 * unit)
            scale(unit, unit, Offset.Zero)
        }) { drawSign(sign, mix(0xDCE4FF, Night.EYE, lit), there) }
    }
}

/** Painted away from the main thread and kept. */
@Composable
fun rememberProp(page: Page, lights: List<Int>, size: Int): ImageBitmap? {
    val image by produceState<ImageBitmap?>(null, page, size) {
        value = withContext(Dispatchers.Default) { Glow.prop(page, lights, size).asImageBitmap() }
    }
    return image
}

/** A small painting of a page or a drawing. */
@Composable
fun Thumb(studio: Studio, page: Page?, entry: Entry?, side: Dp, modifier: Modifier = Modifier) {
    val px = with(LocalDensity.current) { side.roundToPx() }.coerceIn(64, 720)
    val image by produceState(studio.thumb(page, entry, px)?.asImageBitmap(), page, entry, px) {
        if (value == null || studio.thumb(page, entry, px) == null) value = studio.paint(page, entry, px).asImageBitmap()
    }
    val seen by animateFloatAsState(if (image == null) 0f else 1f, label = "seen")
    Box(modifier) {
        image?.let { Image(it, null, Modifier.fillMaxSize().graphicsLayer { alpha = seen }, contentScale = ContentScale.Crop) }
    }
}

/** The moth. She floats a little, and she's never in the way of a touch. */
@Composable
fun Moth(side: Dp, modifier: Modifier = Modifier) {
    val px = with(LocalDensity.current) { side.roundToPx() }
    val image = rememberProp(Props.moth, Props.mothLights, px.coerceAtLeast(32))
    val time = LocalTime.current
    if (image != null) {
        Image(
            image, null,
            modifier.size(side).graphicsLayer {
                translationY = 5.dp.toPx() * sin(time.value * 2f)
                rotationZ = 4f * sin(time.value * 1.3f)
                scaleX = 1 - .06f * (1 + sin(time.value * 9f))
            },
        )
    }
}

/** The night outside: sky, stars that breathe, and hills. */
@Composable
fun NightScene(modifier: Modifier = Modifier, hills: Float = .16f, moon: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    val time = LocalTime.current
    val stars = remember {
        val random = Random(23)
        List(90) { floatArrayOf(random.nextFloat(), random.nextFloat() * .82f, .5f + random.nextFloat() * 1.4f, random.nextFloat() * 6.3f) }
    }
    Box(modifier) {
        Box(
            Modifier.fillMaxSize().drawWithCache {
                val sky = Brush.verticalGradient(0f to tint(0x080A22), .45f to tint(0x101744), .8f to tint(0x1F2A6B), 1f to tint(0x2C3A86))
                val far = hill(size.width, size.height, 1 - hills * 1.35f, hills * .3f, 1.4f, .4f)
                val near = hill(size.width, size.height, 1 - hills * .8f, hills * .26f, 1.0f, 2.6f)
                val farTint = Brush.verticalGradient(listOf(tint(0x26337C), tint(0x18215A)), size.height * (1 - hills * 1.7f), size.height)
                val nearTint = Brush.verticalGradient(listOf(tint(0x141C50), tint(0x0A0E2C)), size.height * (1 - hills), size.height)
                onDrawBehind {
                    drawRect(sky)
                    val now = time.value
                    for (star in stars) {
                        val breath = .55f + .45f * sin(now * 1.1f + star[3])
                        drawCircle(tint(0xDDE6FF, .75f * breath), star[2].dp.toPx(), Offset(star[0] * size.width, star[1] * size.height))
                    }
                    if (moon) moon(Offset(size.width * .84f, size.height * .1f), min(size.width, size.height) * .075f)
                    if (hills > 0) {
                        drawPath(far, farTint)
                        drawPath(far, tint(0x5C72D8, .35f), style = Stroke(1.5.dp.toPx()))
                        drawPath(near, nearTint)
                        drawPath(near, tint(0x5C72D8, .5f), style = Stroke(1.5.dp.toPx()))
                    }
                }
            },
        )
        content()
    }
}

private fun DrawScope.moon(at: Offset, r: Float) {
    drawCircle(Brush.radialGradient(listOf(tint(0xFFF3C4, .4f), Color.Transparent), at, r * 3f), r * 3f, at)
    drawCircle(Brush.radialGradient(listOf(tint(0xFFFDF0), tint(0xFFE9A8)), at + Offset(-r * .3f, -r * .3f), r * 1.4f), r, at)
    drawCircle(tint(0xF0CF86, .55f), r * .2f, at + Offset(r * .3f, -r * .25f))
    drawCircle(tint(0xF0CF86, .45f), r * .14f, at + Offset(-r * .35f, r * .3f))
}

private fun hill(width: Float, height: Float, at: Float, swell: Float, waves: Float, shift: Float) = Path().apply {
    moveTo(0f, height)
    var x = 0f
    while (x <= width + 8) {
        lineTo(x, height * (at + swell * .5f * sin(shift + x / width * 2 * PI.toFloat() * waves * .5f)))
        x += 8
    }
    lineTo(width, height)
    close()
}

/** A rope from edge to edge that sags in the middle. */
fun DrawScope.rope(from: Offset, to: Offset, sag: Float) {
    val path = Path().apply {
        moveTo(from.x, from.y)
        quadraticTo((from.x + to.x) / 2, (from.y + to.y) / 2 + sag * 2, to.x, to.y)
    }
    drawPath(path, tint(0x5A6BC0), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
}

@Composable
fun Gap(width: Dp = 0.dp, height: Dp = 0.dp) = Box(Modifier.width(width).height(height))
