package com.inkfernstudio.glowcolouring

import android.animation.ValueAnimator
import android.util.LruCache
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inkfernstudio.glowcolouring.logic.Entry
import com.inkfernstudio.glowcolouring.logic.Lantern
import com.inkfernstudio.glowcolouring.logic.Light
import com.inkfernstudio.glowcolouring.logic.Page
import com.inkfernstudio.glowcolouring.logic.Props
import com.inkfernstudio.glowcolouring.logic.Tubes
import com.inkfernstudio.glowcolouring.logic.Voice
import com.inkfernstudio.glowcolouring.logic.curve
import com.inkfernstudio.glowcolouring.logic.oval
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun tint(rgb: Int, alpha: Float = 1f) = Color(rgb.at(alpha))

/**
 * Small art, painted once in full quality and kept. Phones draw small curves roughly when they're drawn again for
 * every frame, and a painted picture is quicker too.
 */
object Painted {
    private val kept = LruCache<String, ImageBitmap>(260)

    fun get(key: String, width: Int, height: Int, draw: (android.graphics.Canvas) -> Unit): ImageBitmap {
        val name = "$key $width $height"
        kept.get(name)?.let { return it }
        val bitmap = android.graphics.Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888)
        draw(android.graphics.Canvas(bitmap))
        return bitmap.asImageBitmap().also { kept.put(name, it) }
    }
}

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
    // The size is that of a small x. Tall letters and tails need room above and below.
    val unit = size.value * scale / 100
    val edge = 34f
    val wide = word.width + edge * 2
    val high = Tubes.LOW - Tubes.TOP + edge * 2
    Box(label.width((wide * unit).dp).aspectRatio(wide / high)) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Light reaches further than the word's own room, so the painting is larger than its place.
            val fit = constraints.maxWidth / wide
            val more = (70 * fit).toInt()
            val image = remember(small, light, on, constraints) {
                Painted.get("t$small$light$on", constraints.maxWidth + more * 2, constraints.maxHeight + more * 2) { canvas ->
                    canvas.translate(more.toFloat(), more.toFloat())
                    canvas.scale(fit, fit)
                    canvas.translate(edge, edge - Tubes.TOP)
                    val path = android.graphics.Path()
                    word.lines.forEach { path.addPath(it.path()) }
                    Glow.tube(canvas, path, light.rgb, 11.5f, on)
                }
            }
            Canvas(Modifier.fillMaxSize()) { drawImage(image, Offset(-more.toFloat(), -more.toFloat())) }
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
    Box(modifier.lamp(label, light.note, chosen, onClick = onClick), Alignment.TopCenter) {
        BoxWithConstraints(
            Modifier.fillMaxSize().graphicsLayer {
                transformOrigin = TransformOrigin(.5f, 0f)
                rotationZ = 2.2f * sin(time.value * 1.5f + light.ordinal * .9f)
            },
        ) {
            // The lantern itself, in a box of 200 by 200 around its middle.
            val side = min(constraints.maxWidth / 108f, constraints.maxHeight * .72f / 128f) * 200f
            val px = side.toInt().coerceAtLeast(8)
            val dim = remember(light, px) { Painted.get("l$light", px, px) { lantern(it, px, light, 0f) } }
            val lit = remember(light, px) { Painted.get("L$light", px, px) { lantern(it, px, light, 1f) } }
            Canvas(Modifier.fillMaxSize()) {
                val drop = size.height * (.13f + .13f * bright)
                val x = size.width / 2
                val grown = .86f + .14f * bright
                val middle = drop + 62f * grown * px / 200f
                drawLine(tint(Night.MOON, .55f), Offset(x, 0f), Offset(x, drop + 5f), 1.6.dp.toPx())
                translate(x - px / 2f, middle - px / 2f) {
                    scale(grown, Offset(px / 2f, px / 2f)) {
                        drawImage(dim, alpha = 1f)
                        if (bright > .01f) drawImage(lit, alpha = bright.coerceIn(0f, 1f))
                    }
                }
            }
        }
    }
}

private fun lantern(canvas: android.graphics.Canvas, size: Int, light: Light, on: Float) {
    canvas.scale(size / 200f, size / 200f)
    canvas.translate(100f, 100f)
    val outlines = Props.lantern(light.lantern)
    val paper = outlines.first().path()
    val ribs = android.graphics.Path().apply { outlines.drop(1).forEach { addPath(it.path()) } }
    val rgb = light.rgb
    fun pen(color: Int, width: Float) = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = width
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
        this.color = color
    }
    if (light.lantern != Lantern.STAR) {
        canvas.drawLine(0f, 52f, 0f, 74f, pen(mix(rgb, Night.PAGE, .25f).at(1f), 4f))
        canvas.drawCircle(0f, 66f, 4.5f, pen(mix(rgb, Night.WHITE, .3f).at(1f), 3f))
    }
    Glow.halo(canvas, paper, rgb, 3.5f + 3f * on, .3f + .6f * on)
    val fill = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    fill.shader = android.graphics.RadialGradient(
        0f, 4f, 66f,
        intArrayOf(mix(rgb, Night.WHITE, .22f + .55f * on).at(1f), mix(rgb, Night.PAGE, .16f - .16f * on).at(1f), mix(rgb, Night.PAGE, .44f - .16f * on).at(1f)),
        floatArrayOf(0f, .6f, 1f), android.graphics.Shader.TileMode.CLAMP,
    )
    canvas.drawPath(paper, fill)
    canvas.save()
    canvas.clipPath(paper)
    canvas.drawPath(ribs, pen(mix(rgb, Night.PAGE, .6f).at(.5f), 2.4f))
    canvas.restore()
    canvas.drawPath(paper, pen(mix(rgb, Night.WHITE, .3f + .5f * on).at(1f), 2.8f + 1.4f * on))
    canvas.drawLine(-13f, -55f, 13f, -55f, pen(mix(rgb, Night.WHITE, .45f).at(1f), 7f))
}

/** A round glass lamp with a picture sign in it. It's lit while [on]. */
@Composable
fun GlassLamp(sign: Sign, label: String, modifier: Modifier = Modifier, on: Boolean = false, light: Light = Light.LAGOON, enabled: Boolean = true, size: Dp = 56.dp, onClick: () -> Unit) {
    val lit by animateFloatAsState(if (on) 1f else 0f, spring(.6f, 350f), label = "lit")
    val there by animateFloatAsState(if (enabled) 1f else .32f, label = "there")
    val base = modifier.size(size)
    val touch = if (enabled) {
        base.lamp(label, light.note, if (on) true else null, onClick = onClick)
    } else {
        base.semantics(mergeDescendants = true) {
            contentDescription = label
            role = Role.Button
            disabled()
        }
    }
    val px = with(LocalDensity.current) { size.roundToPx() }.coerceAtLeast(8)
    val dim = remember(sign, light, px) { Painted.get("g$sign$light", px * 2, px * 2) { glass(it, px * 2, sign, light, false) } }
    val bright = remember(sign, light, px) { Painted.get("G$sign$light", px * 2, px * 2) { glass(it, px * 2, sign, light, true) } }
    // The painting is twice as wide as the lamp, because light goes past its edge.
    Canvas(touch) {
        val whole = IntSize((this.size.width * 2).toInt(), (this.size.height * 2).toInt())
        val corner = IntOffset((-this.size.width / 2).toInt(), (-this.size.height / 2).toInt())
        if (lit < .99f) drawImage(dim, dstOffset = corner, dstSize = whole, alpha = there)
        if (lit > .01f) drawImage(bright, dstOffset = corner, dstSize = whole, alpha = (lit * there).coerceIn(0f, 1f))
    }
}

private fun glass(canvas: android.graphics.Canvas, size: Int, sign: Sign, light: Light, on: Boolean) {
    canvas.scale(size / 400f, size / 400f)
    canvas.translate(200f, 200f)
    val rgb = light.rgb
    val ring = oval(0f, 0f, 91f).path()
    Glow.halo(canvas, ring, rgb, if (on) 13f else 5f, if (on) .8f else .32f)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    val inner = if (on) mix(rgb, Night.WHITE, .42f) else mix(0x232E68, rgb, .14f)
    val outer = if (on) mix(rgb, Night.PAGE, .08f) else mix(0x0F1538, rgb, .07f)
    paint.shader = android.graphics.RadialGradient(0f, -34f, 128f, inner.at(1f), outer.at(1f), android.graphics.Shader.TileMode.CLAMP)
    canvas.drawPath(ring, paint)
    val pen = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
        strokeWidth = 5f
        color = mix(rgb, Night.WHITE, if (on) .75f else .25f).at(if (on) 1f else .85f)
    }
    canvas.drawPath(ring, pen)
    // A reflection on the glass.
    pen.strokeWidth = 6f
    pen.color = Night.WHITE.at(if (on) .55f else .16f)
    canvas.drawPath(curve("-60,-36 -34,-60 0,-70").path(), pen)
    canvas.scale(1.06f, 1.06f)
    canvas.translate(-50f, -50f)
    val tone = if (on) Night.EYE else mix(rgb, Night.WHITE, .5f)
    paint.shader = null
    paint.color = tone.at(1f)
    canvas.drawPath(sign.solid, paint)
    pen.color = tone.at(1f)
    pen.strokeWidth = 9f
    canvas.drawPath(sign.lines, pen)
}

/** A sign on its own. */
@Composable
fun SignMark(sign: Sign, rgb: Int, side: Dp, modifier: Modifier = Modifier) {
    val px = with(LocalDensity.current) { side.roundToPx() }
    val image = remember(sign, rgb, px) {
        Painted.get("s$sign$rgb", px, px) { canvas ->
            canvas.scale(px / 100f, px / 100f)
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = rgb.at(1f) }
            canvas.drawPath(sign.solid, paint)
            paint.style = android.graphics.Paint.Style.STROKE
            paint.strokeWidth = 10f
            paint.strokeCap = android.graphics.Paint.Cap.ROUND
            paint.strokeJoin = android.graphics.Paint.Join.ROUND
            canvas.drawPath(sign.lines, paint)
        }
    }
    Image(image, null, modifier.size(side))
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
fun Moth(side: Dp, modifier: Modifier = Modifier, asleep: Boolean = false) {
    val px = with(LocalDensity.current) { side.roundToPx() }
    val image = rememberProp(if (asleep) Props.mothAsleep else Props.moth, Props.mothLights, px.coerceAtLeast(32))
    val time = LocalTime.current
    if (image != null) {
        Image(
            image, null,
            modifier.size(side).graphicsLayer {
                translationY = 5.dp.toPx() * sin(time.value * 2f)
                rotationZ = 4f * sin(time.value * 1.3f)
                scaleX = if (asleep) 1f else 1 - .06f * (1 + sin(time.value * 9f))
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
    moveTo(-12f, height + 12)
    var x = -12f
    while (x <= width + 16) {
        lineTo(x, height * (at + swell * .5f * sin(shift + x / width * 2 * PI.toFloat() * waves * .5f)))
        x += 8
    }
    lineTo(width + 16, height + 12)
    close()
}

/** A strip of dark meadow with a few fireflies in the grass. */
@Composable
fun NightGround(modifier: Modifier = Modifier) {
    val blades = remember {
        val random = Random(5)
        List(120) { floatArrayOf(random.nextFloat(), 8f + random.nextFloat() * 20f, random.nextFloat() * 2 - 1, random.nextFloat()) }
    }
    Canvas(modifier.fillMaxWidth().height(170.dp)) {
        drawRect(Brush.verticalGradient(listOf(tint(0x1B2767), tint(0x0D1440), tint(Night.DEEP))))
        for (blade in blades) {
            val x = blade[0] * size.width
            val y = size.height * (.3f + .62f * blade[3])
            val high = blade[1].dp.toPx()
            val path = Path().apply {
                moveTo(x, y)
                quadraticTo(x, y - high * .6f, x + blade[2] * high * .5f, y - high)
            }
            drawPath(path, tint(0x3C4FA8, .55f), style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
        }
        for (blade in blades.take(14)) {
            val at = Offset(blade[3] * size.width, size.height * (.3f + .6f * blade[0]))
            drawCircle(Brush.radialGradient(listOf(tint(Light.LEMON.rgb, .5f), Color.Transparent), at, 11.dp.toPx()), 11.dp.toPx(), at)
            drawCircle(tint(0xFFFDE0, .9f), 1.7.dp.toPx(), at)
        }
    }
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
