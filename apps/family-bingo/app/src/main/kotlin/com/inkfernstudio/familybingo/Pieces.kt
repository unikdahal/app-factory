package com.inkfernstudio.familybingo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inkfernstudio.familybingo.logic.Kind
import com.inkfernstudio.familybingo.logic.Prize
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Anything that can be pressed sinks a little, clicks, and comes back. */
@Composable
fun Modifier.press(label: String? = null, enabled: Boolean = true, role: Role = Role.Button, onTap: () -> Unit): Modifier {
    val feel = LocalFeel.current
    val touch = remember { MutableInteractionSource() }
    val down by touch.collectIsPressedAsState()
    val sink by animateFloatAsState(if (down) .955f else 1f, spring(dampingRatio = .55f, stiffness = Spring.StiffnessMediumLow), label = "press")
    return graphicsLayer {
        scaleX = sink
        scaleY = sink
    }.clickable(touch, null, enabled, label, role) {
        feel.play(Sound.TAP)
        onTap()
    }
}

/** A sewn-on patch that can be pressed. [bright] is for the one thing to do next. */
@Composable
fun PatchButton(text: String, modifier: Modifier = Modifier, bright: Boolean = true, enabled: Boolean = true, icon: Icon? = null, onTap: () -> Unit) {
    val look = table
    val color = if (bright) look.gold else look.patch
    val ink = if (bright) look.print else look.thread
    Row(
        modifier.graphicsLayer { alpha = if (enabled) 1f else .45f }.press(enabled = enabled, onTap = onTap)
            .patch(look, color, if (bright) lerp(look.gold, Color(0xFF7A3B08), .62f) else look.thread.copy(alpha = .75f))
            .defaultMinSize(minHeight = 54.dp).padding(horizontal = 20.dp, vertical = 12.dp),
        Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        if (icon != null) Drawn(icon, 22.dp, ink)
        Text(text, color = ink, style = Type.title, textAlign = TextAlign.Center)
    }
}

/** A round patch with a drawing on it. */
@Composable
fun RoundPatch(icon: Icon, label: String, modifier: Modifier = Modifier, size: Dp = 48.dp, onTap: () -> Unit) {
    val look = table
    Box(
        modifier.size(size).press(onTap = onTap).semantics { contentDescription = label }
            .patch(look, look.patch, look.thread.copy(alpha = .6f), RoundedCornerShape(50), 1.dp),
        Alignment.Center,
    ) { Drawn(icon, size * .46f, look.thread) }
}

/** A choice out of a few. Chosen is filled and has a tick as well, so colour isn't the only sign. */
@Composable
fun Choice(chosen: Boolean, onTap: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) {
    val look = table
    val ink = if (chosen) look.paper else look.print
    Row(
        modifier.graphicsLayer { alpha = if (enabled) 1f else .62f }.press(enabled = enabled, role = Role.RadioButton, onTap = onTap)
            .semantics { selected = chosen }
            .then(
                if (chosen) Modifier.patch(look, look.print, look.gold, lift = 0.dp)
                else Modifier.patch(look.copy(weave = look.fibre), lerp(look.paper, look.paperShade, .55f), look.printSoft.copy(alpha = .4f), lift = 0.dp),
            ).defaultMinSize(minWidth = 52.dp, minHeight = 50.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides ink) {
            if (chosen) Drawn(Icon.TICK, 15.dp, look.gold)
            content()
        }
    }
}

// Numbers come out of the bag as turned wooden counters, like the ones in an old family lotto set.
// A painted ring tells the column. No marks on the rim: those would make it look like a casino chip.

private val BUTTON_DYES = listOf(0xFFC4472F, 0xFFE09A1E, 0xFF4256B4, 0xFF3F7F5B, 0xFF93407F, 0xFFD1693F, 0xFF2F7C8C, 0xFF7A4FA0, 0xFF9A5A2A)

fun buttonColor(kind: Kind, number: Int): Color = Color(BUTTON_DYES[kind.columnOf(number) % BUTTON_DYES.size])

@Composable
fun NumberButton(kind: Kind, number: Int, size: Dp, modifier: Modifier = Modifier, letter: String? = null, timer: (() -> Float)? = null) {
    val look = table
    val color = buttonColor(kind, number)
    Box(modifier.size(size), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            counter(color, number)
            if (timer != null) {
                val left = timer().coerceIn(0f, 1f)
                val line = this.size.minDimension * .035f
                val inset = line / 2
                drawArc(
                    look.gold, -90f, 360f * left, false, Offset(inset, inset),
                    Size(this.size.width - line, this.size.height - line), style = Stroke(line, cap = StrokeCap.Round),
                )
            }
        }
        val scale = LocalDensity.current
        val digits = with(scale) { (size * if (letter != null) .37f else .44f).toSp() }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (letter != null) {
                val small = with(scale) { (size * .15f).toSp() }
                Text(letter, color = color, style = Type.number.copy(fontSize = small, lineHeight = small))
            }
            Text(number.toString(), color = look.print, style = Type.number.copy(fontSize = digits, lineHeight = digits), maxLines = 1, softWrap = false)
        }
    }
}

private fun DrawScope.counter(color: Color, seed: Int) {
    val r = size.minDimension / 2 * .93f
    val c = center
    val wood = Color(0xFFE3B877)
    drawCircle(Color.Black.copy(alpha = .15f), r, c + Offset(r * .03f, r * .12f))
    drawCircle(Color.Black.copy(alpha = .16f), r * .99f, c + Offset(r * .02f, r * .07f))
    // The side of the disc shows below, because the lamp hangs above the table
    drawCircle(Color(0xFF9A6633), r, c + Offset(0f, r * .035f))
    drawCircle(Brush.linearGradient(listOf(lerp(wood, Color.White, .4f), wood, lerp(wood, Color(0xFF8A5523), .34f)), c - Offset(r, r), c + Offset(r, r)), r * .985f, c - Offset(0f, r * .02f))
    val face = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c - Offset(0f, r * .02f), r * .975f)) }
    clipPath(face) {
        // Growth rings, off to one side, a little different on every counter
        val random = Random(seed * 31)
        val heart = c + Offset(-r * (1.5f + random.nextFloat() * .7f), r * (random.nextFloat() * 1.6f - .8f))
        var far = r * .55f
        while (far < r * 3.6f) {
            drawCircle(Color(0xFF9C6430).copy(alpha = .1f + random.nextFloat() * .14f), far, heart, style = Stroke(r * (.012f + random.nextFloat() * .025f)))
            far += r * (.07f + random.nextFloat() * .11f)
        }
    }
    val middle = c - Offset(0f, r * .02f)
    drawCircle(color, r * .82f, middle, style = Stroke(r * .085f))
    drawCircle(Color.Black.copy(alpha = .16f), r * .865f, middle, style = Stroke(r * .014f))
    drawCircle(Color.White.copy(alpha = .3f), r * .775f, middle, style = Stroke(r * .014f))
}

/** The bag the numbers come out of, tied with a cord. */
@Composable
fun Pouch(modifier: Modifier = Modifier, full: Float = 1f) {
    val look = table
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val body = Path().apply {
            moveTo(w * .36f, h * .3f)
            cubicTo(w * .08f, h * .46f, w * (.02f + .05f * (1 - full)), h * .95f, w * .24f, h * .96f)
            lineTo(w * .76f, h * .96f)
            cubicTo(w * (.98f - .05f * (1 - full)), h * .95f, w * .92f, h * .46f, w * .64f, h * .3f)
            close()
        }
        val frill = Path().apply {
            moveTo(w * .37f, h * .3f)
            lineTo(w * .24f, h * .08f)
            quadraticTo(w * .33f, h * .13f, w * .4f, h * .04f)
            quadraticTo(w * .5f, h * .13f, w * .6f, h * .04f)
            quadraticTo(w * .67f, h * .13f, w * .76f, h * .08f)
            lineTo(w * .63f, h * .3f)
            close()
        }
        drawOval(Color.Black.copy(alpha = .25f), Offset(w * .1f, h * .88f), Size(w * .84f, h * .13f))
        val brick = Color(0xFFBF4A30)
        drawPath(body, Brush.horizontalGradient(listOf(lerp(brick, Color.White, .12f), brick, lerp(brick, Color.Black, .35f))))
        drawPath(frill, Brush.verticalGradient(listOf(lerp(brick, Color.White, .2f), lerp(brick, Color.Black, .25f)), 0f, h * .3f))
        clipPath(body) {
            val cell = w * .035f
            val row = (0 until 14).flatMap { n -> listOf(Offset(n * 2f, (n % 2).toFloat()), Offset(n * 2f + 1f, 1f - n % 2)) }
            crosses(row, cell, look.gold, Offset(w * .01f, h * .6f))
            crosses(row, cell, look.thread, Offset(w * .01f, h * .69f))
        }
        val cord = Stroke(h * .035f, cap = StrokeCap.Round)
        drawLine(look.gold, Offset(w * .35f, h * .3f), Offset(w * .65f, h * .3f), h * .045f, StrokeCap.Round)
        drawPath(Path().apply { moveTo(w * .6f, h * .3f); quadraticTo(w * .82f, h * .3f, w * .78f, h * .46f) }, look.gold, style = cord)
        drawPath(Path().apply { moveTo(w * .6f, h * .3f); quadraticTo(w * .7f, h * .38f, w * .64f, h * .5f) }, look.gold, style = cord)
    }
}

private val CUP_DYES = listOf(0xFFF3E3BE to 0xFFC4472F, 0xFFE9A52B to 0xFF2A3674, 0xFF5B78C9 to 0xFFF8EDD3, 0xFFC95A41 to 0xFFF8D9A0, 0xFF5F9A74 to 0xFFF8EDD3, 0xFFA65C95 to 0xFFF6C45A)

/** Everyone at the table is a teacup. It steams when they need one more number. */
@Composable
fun Cup(index: Int, modifier: Modifier = Modifier, steaming: Boolean = false) {
    val (glaze, line) = CUP_DYES[index % CUP_DYES.size]
    val rise by if (steaming) {
        rememberInfiniteTransition(label = "steam").animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart), label = "steam")
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    Canvas(modifier) {
        val s = min(size.width, size.height)
        scale(s / 100f, Offset.Zero) {
            val color = Color(glaze)
            val band = Color(line)
            drawOval(Color.Black.copy(alpha = .28f), Offset(8f, 83f), Size(88f, 15f))
            drawOval(lerp(color, Color.Black, .22f), Offset(6f, 79f), Size(88f, 16f))
            drawOval(color, Offset(6f, 76f), Size(88f, 16f))
            drawOval(band.copy(alpha = .8f), Offset(13f, 78f), Size(74f, 11.5f), style = Stroke(1.8f))
            drawArc(lerp(color, Color.Black, .1f), -80f, 170f, false, Offset(64f, 44f), Size(26f, 24f), style = Stroke(6.5f, cap = StrokeCap.Round))
            val body = Path().apply {
                moveTo(18f, 36f)
                lineTo(78f, 36f)
                cubicTo(78f, 62f, 70f, 84f, 48f, 84f)
                cubicTo(26f, 84f, 18f, 62f, 18f, 36f)
                close()
            }
            drawPath(body, Brush.horizontalGradient(listOf(lerp(color, Color.White, .35f), color, lerp(color, Color.Black, .25f)), 18f, 78f))
            clipPath(body) {
                val row = (0 until 8).flatMap { n -> listOf(Offset(n * 2f, 1f), Offset(n * 2f + 1f, 0f), Offset(n * 2f + 1f, 2f)) }
                crosses(row, 4f, band, Offset(16f, 48f))
            }
            drawOval(lerp(color, Color.White, .3f), Offset(18f, 29f), Size(60f, 14f))
            drawOval(Color(0xFF8A4A20), Offset(22f, 31.5f), Size(52f, 10f))
            drawArc(Color(0xFFD08A45), 190f, 110f, false, Offset(25f, 33f), Size(46f, 7f), style = Stroke(1.4f, cap = StrokeCap.Round))
            if (steaming) for (i in 0..2) {
                val x = 34f + i * 14f
                val sway = 4f * sin(2 * PI.toFloat() * (rise + i * .33f))
                val wisp = Path().apply {
                    moveTo(x, 28f)
                    cubicTo(x - 7f + sway, 20f, x + 8f - sway, 13f, x + sway * .5f, 3f + (i % 2) * 4f)
                }
                drawPath(wisp, Color.White.copy(alpha = .72f), style = Stroke(3.4f, cap = StrokeCap.Round))
            }
        }
    }
}

fun DrawScope.marigold(c: Offset, r: Float, turn: Float = 0f) {
    fun ring(count: Int, far: Float, petal: Float, color: Color, shift: Float) {
        for (i in 0 until count) {
            val a = 2 * PI.toFloat() * i / count + shift + turn
            drawCircle(color, r * petal, c + Offset(cos(a), sin(a)) * (r * far))
        }
    }
    drawCircle(Color.Black.copy(alpha = .18f), r, c + Offset(0f, r * .12f))
    ring(11, .72f, .29f, Color(0xFFDE7414), 0f)
    ring(10, .52f, .27f, Color(0xFFF29A1F), .3f)
    ring(8, .31f, .23f, Color(0xFFFBBB3C), .1f)
    drawCircle(Color(0xFFFFD671), r * .2f, c)
    drawCircle(Color(0xFFC9611A), r * .09f, c)
}

/** A prize is a marigold, never money. */
@Composable
fun Marigold(modifier: Modifier = Modifier) = Canvas(modifier) { marigold(center, size.minDimension / 2 * .96f) }

/** Petals drift down once when somebody at this phone wins something. */
@Composable
fun Petals(key: Any, modifier: Modifier = Modifier, count: Int = 46) {
    val fall = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { fall.animateTo(1f, tween(2600, easing = LinearEasing)) }
    val petals = remember(key) {
        val random = Random(key.hashCode())
        List(count) { listOf(random.nextFloat(), random.nextFloat() * .5f, .6f + random.nextFloat() * .6f, random.nextFloat() * 6f, 5f + random.nextFloat() * 6f, random.nextInt(3).toFloat()) }
    }
    Canvas(modifier.fillMaxSize()) {
        val t = fall.value
        if (t <= 0f || t >= 1f) return@Canvas
        for ((x, late, speed, sway, wide, dye) in petals.map { Petal(it) }) {
            val go = ((t - late * .5f) * 1.6f * speed).coerceAtLeast(0f)
            if (go <= 0f) continue
            val at = Offset(size.width * x + sin(go * 6 + sway) * 18.dp.toPx(), -20.dp.toPx() + go * size.height * 1.1f)
            val color = when (dye.toInt()) { 0 -> Color(0xFFF29A1F); 1 -> Color(0xFFFBBB3C); else -> Color(0xFFE2592F) }
            rotate(go * 260f + sway * 60f, at) {
                drawOval(color.copy(alpha = (1.25f - t).coerceIn(0f, 1f)), at - Offset(wide.dp.toPx() * .5f, wide.dp.toPx() * .3f), Size(wide.dp.toPx(), wide.dp.toPx() * .62f))
            }
        }
    }
}

private class Petal(private val v: List<Float>) {
    operator fun component1() = v[0]
    operator fun component2() = v[1]
    operator fun component3() = v[2]
    operator fun component4() = v[3]
    operator fun component5() = v[4]
    operator fun component6() = v[5]
}

/** Our own line drawings on a 24 grid, a little uneven, like chalk on cloth. */
enum class Icon(internal val path: String) {
    BACK("M19.5 12.2H5M11 5.6L4.6 12L11.2 18.6"),
    NEXT("M9 5L16 12L9 19"),
    PAUSE("M8 5.5V18.5M16 5.5V18.5"),
    PLAY("M7 4.6L19 12L7 19.4Z"),
    TICK("M4.5 12.6L10 18L19.5 6"),
    CROSS("M6 6L18 18M18 6L6 18"),
    UNDO("M9 5L4 10L9 15M4.4 10H14A5.2 5.2 0 0 1 14 20.4H9"),
    VOICE("M4 9.5V14.5H7.5L12.5 19V5L7.5 9.5ZM16 9Q18 12 16 15M18.6 6.4Q22 12 18.6 17.6"),
    MUTE("M4 9.5V14.5H7.5L12.5 19V5L7.5 9.5ZM16.5 9.5L21.5 14.5M21.5 9.5L16.5 14.5"),
    PLUS("M12 5V19M5 12H19"),
    MINUS("M5 12H19"),
    PRINT("M7 8.5V3.5H17V8.5M7 17H3.5V8.5H20.5V17H17M7 13.5H17V20.5H7ZM17 11.2H17.4"),
    TICKET("M3 6.5H21V10A2 2 0 0 0 21 14V17.5H3V14A2 2 0 0 0 3 10ZM9 6.8V8.4M9 11.2V12.8M9 15.6V17.2"),
    SPOOL("M6 4H18M6 20H18M8 4V20M16 4V20M8 8.5L16 6.8M8 12L16 10.3M8 15.5L16 13.8M16 16Q20 15 20.5 20"),
    BOOK("M12 6Q8 3.5 3.5 5V19Q8 17.5 12 20Q16 17.5 20.5 19V5Q16 3.5 12 6V20"),
    BASKET("M3.5 10H20.5L18.5 20H5.5ZM8 10Q8 3.5 12 3.5Q16 3.5 16 10M9 13.4V16.6M12 13.4V16.6M15 13.4V16.6"),
    PEOPLE("M8.5 11.5A3.5 3.5 0 1 0 8.5 4.5A3.5 3.5 0 1 0 8.5 11.5ZM2.5 20Q3 14 8.5 14Q14 14 14.5 20M16 5A3.3 3.3 0 0 1 16 11.4M17 14.2Q21 15 21.5 20"),
    SUN("M8 12A4 4 0 1 0 16 12A4 4 0 1 0 8 12M12 2.5V4.5M12 19.5V21.5M2.5 12H4.5M19.5 12H21.5M5.3 5.3L6.7 6.7M17.3 17.3L18.7 18.7M5.3 18.7L6.7 17.3M17.3 6.7L18.7 5.3"),
    HELP("M8.6 9A3.6 3.6 0 1 1 12.4 12.6Q12 13 12 15M12 18.9V19.1"),
    GRID("M4 4H20V20H4ZM4 9.3H20M4 14.7H20M9.3 4V20M14.7 4V20"),
    SEARCH("M4 10.5A6.5 6.5 0 1 0 17 10.5A6.5 6.5 0 1 0 4 10.5M15.4 15.4L20.5 20.5"),
    LINK("M10 5H5V19H19V14M13.5 4.5H19.5V10.5M19 5L11 13"),
}

@Composable
fun Drawn(icon: Icon, size: Dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val path = remember(icon) { PathParser().parsePathString(icon.path).toPath() }
    Canvas(modifier.size(size)) {
        scale(this.size.width / 24f, Offset.Zero) { drawPath(path, tint, style = Stroke(2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
    }
}

/** The small drawing of a prize: which squares it needs. */
@Composable
fun PrizeArt(prize: Prize, modifier: Modifier = Modifier, on: Color, off: Color) {
    Canvas(modifier) {
        val kind = prize.kind
        val five = prize == Prize.EARLY_FIVE
        val columns = if (five) 5 else kind.columns
        val rows = if (five) 1 else kind.rows
        val step = min(size.width / columns, size.height / rows)
        val left = (size.width - step * columns) / 2
        val top = (size.height - step * rows) / 2
        for (r in 0 until rows) for (c in 0 until columns) {
            val lit = five || prize.shows(r, c)
            drawRoundRect(if (lit) on else off, Offset(left + c * step + step * .1f, top + r * step + step * .1f), Size(step * .8f, step * .8f), CornerRadius(step * .2f))
        }
    }
}

/** A lamp's worth of light behind something important. */
fun DrawScope.halo(color: Color, reach: Float = size.maxDimension * .7f) =
    drawRect(Brush.radialGradient(listOf(color.copy(alpha = .5f), Color.Transparent), center, reach), Offset(-reach, -reach), Size(size.width + reach * 2, size.height + reach * 2))
