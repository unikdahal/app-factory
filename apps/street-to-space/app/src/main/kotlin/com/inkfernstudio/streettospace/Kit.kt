package com.inkfernstudio.streettospace

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import com.inkfernstudio.streettospace.art.*
import com.inkfernstudio.streettospace.logic.*
import kotlinx.coroutines.delay

/** Toy-bright world, calm paper around it. Green means you can, gold is money, coral wants something from you. */
@Immutable
class Skin(val night: Boolean) {
    val panel = if (night) Color(0xFF1E1A40) else Color(0xFFF3F0FF)
    val card = if (night) Color(0xFF2C2758) else Color(0xFFFFFFFF)
    val sunk = if (night) Color(0xFF17143A) else Color(0xFFE4DFF8)
    val ink = if (night) Color(0xFFF6F3FF) else Color(0xFF2A2350)
    val soft = if (night) Color(0xFFB9B2E0) else Color(0xFF6A6392)
    val go = Color(0xFF14A860)
    val gold = Color(0xFFFFC233)
    val coral = Color(0xFFF0553F)
    val violet = Color(0xFF7352D9)
    val off = if (night) Color(0xFF4A447A) else Color(0xFFCBC5E4)
    val good = if (night) Color(0xFF5FE0A0) else Color(0xFF0B7F47)
    val bad = if (night) Color(0xFFFF9A8A) else Color(0xFFC2361F)
}

val LocalSkin = staticCompositionLocalOf { Skin(false) }
val skin: Skin @Composable get() = LocalSkin.current

private val rubik = FontFamily(Font(R.font.rubik_500, FontWeight.Medium), Font(R.font.rubik_700, FontWeight.Bold), Font(R.font.rubik_900, FontWeight.Black))

@Composable
fun Say(
    text: String, modifier: Modifier = Modifier, size: TextUnit = 15.sp, color: Color = skin.ink, weight: FontWeight = FontWeight.Medium,
    align: TextAlign = TextAlign.Start, lines: Int = Int.MAX_VALUE,
) = Text(
    text, modifier, color = color, fontSize = size, fontWeight = weight, fontFamily = rubik, textAlign = align, maxLines = lines, overflow = TextOverflow.Ellipsis,
    lineHeight = size * 1.28f, style = TextStyle(fontFeatureSettings = "tnum"),
)

@Composable fun Head(text: String, modifier: Modifier = Modifier, size: TextUnit = 22.sp, color: Color = skin.ink, align: TextAlign = TextAlign.Start, lines: Int = Int.MAX_VALUE) = Say(text, modifier.semantics { heading() }, size, color, FontWeight.Black, align, lines)
@Composable fun Bold(text: String, modifier: Modifier = Modifier, size: TextUnit = 15.sp, color: Color = skin.ink, align: TextAlign = TextAlign.Start, lines: Int = Int.MAX_VALUE) = Say(text, modifier, size, color, FontWeight.Bold, align, lines)

/** Dense rows stay whole up to this text size. Everything that is there to be read grows all the way. */
@Composable
fun Dense(max: Float = 1.25f, content: @Composable () -> Unit) {
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceAtMost(max)), content = content)
}

/** Draws with the pen of the pictures. */
@Composable
fun Drawn(modifier: Modifier, draw: DrawScope.(Ink) -> Unit) {
    val ink = remember { Ink(android.graphics.Canvas()) }
    Canvas(modifier) { drawIntoCanvas { ink.canvas = it.nativeCanvas; draw(ink) } }
}

@Composable
fun Coin(size: Dp, modifier: Modifier = Modifier) = Drawn(modifier.size(size)) { World.coin(it, this.size.width / 2, this.size.height * .48f, this.size.width * .45f) }

@Composable
fun StarMark(size: Dp, modifier: Modifier = Modifier, color: Int = rgb(0xFFC233)) = Drawn(modifier.size(size)) { World.star(it, color, this.size.width / 2, this.size.height * .54f, this.size.width * .5f) }

@Composable
fun Portrait(who: Int, size: Dp, mood: Float = .5f, modifier: Modifier = Modifier, other: Int? = null) {
    var blink by remember { mutableStateOf(false) }
    LaunchedEffect(who, other) {
        while (true) {
            delay(2300L + (who * 517 + (other ?: 0) * 311) % 1900)
            blink = true
            delay(130)
            blink = false
        }
    }
    val m by animateFloatAsState(mood, tween(250), label = "mood")
    Drawn(modifier.size(size)) { Faces.draw(it, if (other != null) Faces.anyone(other) else Faces.cast[who], this.size.width / 2, this.size.height / 2, this.size.width / 2, m, blink) }
}

/** A building on its own piece of ground. */
@Composable
fun Thumb(business: Int, level: Int, size: Dp, modifier: Modifier = Modifier, dim: Boolean = false) {
    val stage = Models.grown(level)
    val place = business / PER_PLACE
    Drawn(modifier.size(size).clip(RoundedCornerShape(size * .24f)).background(Color(World.zenith(place, 0f))).alpha(if (dim) .45f else 1f)) {
        val tall = business in setOf(9, 14, 25, 26) && stage > 1
        val tiny = business == 0 && stage < 2
        val k = this.size.width / if (tall) 24f else if (tiny) 11.5f else 18.5f
        val i = Iso(it, this.size.width / 2, this.size.height * (if (tall) .60f else if (tiny) .20f else .44f), k)
        i.flat(Models.ground(place), -30f, -30f, 40f, 40f)
        Models.business(i, business, stage)
    }
}

/** A thick button that goes down under the finger. With [again] it repeats while held. */
@Composable
fun Block(
    label: String, modifier: Modifier = Modifier, color: Color = skin.go, enabled: Boolean = true, again: Boolean = false, corner: Dp = 16.dp, min: Dp = 50.dp, inside: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
    onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val down by animateFloatAsState(if (pressed) 1f else 0f, spring(dampingRatio = .55f, stiffness = 1400f), label = "down")
    val body by animateColorAsStateOf(if (enabled) color else skin.off)
    val click by rememberUpdatedState(onClick)
    var held by remember { mutableStateOf(false) }
    if (again) LaunchedEffect(pressed) {
        if (!pressed) return@LaunchedEffect
        held = false
        delay(420)
        held = true
        while (true) { click(); delay(85) }
    }
    val lip = 4.dp
    Box(
        modifier.semantics(mergeDescendants = true) { if (label.isNotEmpty()) contentDescription = label; if (!enabled) stateDescription = "Not enough yet" }
            .clickable(source, null, role = Role.Button) { if (!held) onClick() }
            .drawBehind {
                val r = CornerRadius(corner.toPx())
                val l = lip.toPx()
                drawRoundRect(lerp(body, Color(0xFF150C3A), .30f), Offset(0f, l), Size(size.width, size.height - l), r)
                drawRoundRect(body, Offset(0f, l * down), Size(size.width, size.height - l), r)
                drawRoundRect(Color.White.copy(alpha = .16f), Offset(corner.toPx() * .5f, l * down + 2.dp.toPx()), Size(size.width - corner.toPx(), 3.dp.toPx()), CornerRadius(3.dp.toPx()))
            }.heightIn(min = min).padding(bottom = lip).graphicsLayer { translationY = lip.toPx() * down },
        Alignment.Center,
    ) { Column(Modifier.padding(inside), Arrangement.Center, Alignment.CenterHorizontally, content) }
}

@Composable private fun animateColorAsStateOf(c: Color) = androidx.compose.animation.animateColorAsState(c, tween(160), label = "colour")

/** The word on a gold button is dark, on every other one it's white. */
@Composable
fun Press(text: String, modifier: Modifier = Modifier, color: Color = skin.go, enabled: Boolean = true, size: TextUnit = 16.sp, label: String = text, onClick: () -> Unit) =
    Block(label, modifier, color, enabled, onClick = onClick) { Bold(text, size = size, color = onto(color, enabled), align = TextAlign.Center) }

@Composable fun onto(color: Color, enabled: Boolean = true) = if (!enabled) skin.soft else if (color == skin.gold) Color(0xFF3B2A00) else Color.White

@Composable
fun Tile(modifier: Modifier = Modifier, color: Color = skin.card, corner: Dp = 20.dp, pad: Dp = 14.dp, onClick: (() -> Unit)? = null, label: String = "", content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(corner)
    Column(modifier.clip(shape).background(color).then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick).semantics { if (label.isNotEmpty()) contentDescription = label } else Modifier).padding(pad), content = content)
}

@Composable
fun Meter(part: Float, modifier: Modifier = Modifier, color: Color = skin.gold, back: Color = skin.sunk, height: Dp = 8.dp) {
    val p by animateFloatAsState(part.coerceIn(0f, 1f), spring(stiffness = 300f), label = "meter")
    Canvas(modifier.height(height)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(back, cornerRadius = r)
        if (p > 0) drawRoundRect(color, size = Size((size.width * p).coerceAtLeast(size.height), size.height), cornerRadius = r)
        if (p > .06f) drawRoundRect(Color.White.copy(alpha = .3f), Offset(size.height / 2, size.height * .18f), Size((size.width * p - size.height).coerceAtLeast(0f), size.height * .22f), r)
    }
}

@Composable
fun Tag(text: String, color: Color, ink: Color = Color.White, modifier: Modifier = Modifier, size: TextUnit = 12.sp) =
    Bold(text, modifier.clip(CircleShape).background(color).padding(horizontal = 9.dp, vertical = 3.dp), size, ink, lines = 1)

enum class Mark { SHOP, BULB, CHART, HOUSE, PEOPLE, PAPER, GEAR, LEFT, RIGHT, TICK, LOCK, HEART, BOLT, CLOSE, HAND, CLOCK, UP, DOWN, MEDAL, BOOK, GIFT, SUN }

/** Small filled signs on a grid of 24. */
@Composable
fun Sign(mark: Mark, size: Dp = 24.dp, tint: Color = skin.ink, modifier: Modifier = Modifier) = Drawn(modifier.size(size)) { p ->
    val u = this.size.width / 24
    val c = tint.toArgb()
    fun poly(vararg v: Float) = p.poly(c, *FloatArray(v.size) { v[it] * u })
    fun line(w: Float, vararg v: Float) = p.line(c, w * u, *FloatArray(v.size) { v[it] * u })
    fun dot(x: Float, y: Float, r: Float) = p.oval(c, x * u, y * u, r * u, r * u)
    fun box(l: Float, t: Float, r: Float, b: Float, q: Float = 1.5f) = p.round(c, l * u, t * u, r * u, b * u, q * u)
    when (mark) {
        Mark.SHOP -> { poly(4f, 3f, 20f, 3f, 22.5f, 10f, 1.5f, 10f); box(4f, 11.5f, 8f, 21f); box(4f, 11.5f, 20f, 14f); box(16f, 11.5f, 20f, 21f); box(10f, 16f, 14f, 21f, .5f) }
        Mark.BULB -> { dot(12f, 9.5f, 7f); poly(7.5f, 13f, 16.5f, 13f, 14.5f, 18f, 9.5f, 18f); box(9f, 19f, 15f, 22.5f) }
        Mark.CHART -> { line(2.6f, 3f, 17f, 9f, 10f, 13f, 14f, 20.5f, 5.5f); poly(15.5f, 3f, 22f, 3f, 22f, 9.5f); box(3f, 20f, 21f, 22f, 1f) }
        Mark.HOUSE -> { poly(12f, 2f, 23f, 11.5f, 1f, 11.5f); box(4.5f, 10.5f, 10f, 21.5f); box(14f, 10.5f, 19.5f, 21.5f); box(4.5f, 10.5f, 19.5f, 15f) }
        Mark.PEOPLE -> { dot(8.5f, 7f, 4.2f); p.blob(c, 1f * u, 21f * u, 2.5f * u, 14f * u, 8.5f * u, 12.4f * u, 14.5f * u, 14f * u, 16f * u, 21f * u, 8.5f * u, 22f * u); dot(17f, 8.5f, 3.2f); p.blob(c, 17.4f * u, 20.6f * u, 16.8f * u, 14.2f * u, 19f * u, 13.4f * u, 22.6f * u, 15.6f * u, 23f * u, 20.4f * u) }
        Mark.PAPER -> { line(2.2f, 4f, 4f, 20f, 4f, 20f, 20f, 4f, 20f, 4f, 4f); box(6.8f, 7f, 12f, 12.5f, .6f); line(1.6f, 14.4f, 8f, 17.2f, 8f); line(1.6f, 14.4f, 11.6f, 17.2f, 11.6f); line(1.6f, 7.4f, 16f, 17f, 16f) }
        Mark.GEAR -> { for (n in 0..7) { val a = Math.PI * n / 4; p.line(c, 4.2f * u, 12 * u, 12 * u, (12 + Math.cos(a) * 8.4).toFloat() * u, (12 + Math.sin(a) * 8.4).toFloat() * u) }; dot(12f, 12f, 7.4f) }
        Mark.LEFT -> line(3.2f, 15f, 5f, 8f, 12f, 15f, 19f)
        Mark.RIGHT -> line(3.2f, 9f, 5f, 16f, 12f, 9f, 19f)
        Mark.TICK -> line(3.4f, 4.5f, 12.5f, 10f, 18f, 20f, 6.5f)
        Mark.LOCK -> { line(2.6f, 7.5f, 12f, 7.5f, 7.5f, 9f, 4.6f, 12f, 3.6f, 15f, 4.6f, 16.5f, 7.5f, 16.5f, 12f); box(4.5f, 10.5f, 19.5f, 21.5f, 3f) }
        Mark.HEART -> { dot(7.6f, 8.6f, 5.1f); dot(16.4f, 8.6f, 5.1f); poly(3.3f, 11.4f, 20.7f, 11.4f, 12f, 21.5f); poly(6f, 8f, 18f, 8f, 12f, 16f) }
        Mark.BOLT -> poly(14f, 1.5f, 4f, 13.5f, 11f, 13.5f, 9.5f, 22.5f, 20f, 9.8f, 13f, 9.8f)
        Mark.CLOSE -> { line(3.2f, 6f, 6f, 18f, 18f); line(3.2f, 18f, 6f, 6f, 18f) }
        Mark.HAND -> { box(3f, 9f, 9f, 17f, 2f); box(8f, 7.5f, 21f, 11.5f, 2f); box(8f, 11f, 19f, 15f, 2f); box(8f, 14.4f, 17f, 18.4f, 2f) }
        Mark.CLOCK -> { Faces.ring(p, c, 12 * u, 12 * u, 9 * u, 2.4f * u); line(2.2f, 12f, 7f, 12f, 12.4f, 15.6f, 14.4f) }
        Mark.UP -> poly(12f, 4f, 21f, 18f, 3f, 18f)
        Mark.DOWN -> poly(12f, 20f, 21f, 6f, 3f, 6f)
        Mark.MEDAL -> { poly(6f, 1.5f, 11f, 1.5f, 14f, 9f, 9f, 9f); poly(13f, 1.5f, 18f, 1.5f, 15f, 9f, 10f, 9f); dot(12f, 15f, 7f) }
        Mark.GIFT -> { box(3f, 8f, 21f, 12f, 1f); box(4.5f, 13f, 11f, 21.5f, 1f); box(13f, 13f, 19.5f, 21.5f, 1f); line(2.2f, 12f, 8f, 7.5f, 3.4f, 5.6f, 6f, 12f, 8f, 18.4f, 6f, 16.5f, 3.4f, 12f, 8f) }
        Mark.SUN -> { dot(12f, 12f, 5f); for (n in 0..7) { val a = Math.PI * n / 4; p.line(c, 2.2f * u, (12 + Math.cos(a) * 7.6).toFloat() * u, (12 + Math.sin(a) * 7.6).toFloat() * u, (12 + Math.cos(a) * 10).toFloat() * u, (12 + Math.sin(a) * 10).toFloat() * u) } }
        Mark.BOOK -> { poly(2f, 4f, 11.2f, 6f, 11.2f, 21f, 2f, 19f); poly(22f, 4f, 12.8f, 6f, 12.8f, 21f, 22f, 19f) }
    }
}

@Composable
fun RoundButton(mark: Mark, label: String, modifier: Modifier = Modifier, dot: Boolean = false, onClick: () -> Unit) = Box(modifier.size(48.dp), Alignment.Center) {
    Box(Modifier.size(42.dp).clip(CircleShape).background(Color(0xFF2A2350).copy(alpha = .62f)).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label }, Alignment.Center) { Sign(mark, 21.dp, Color.White) }
    if (dot) Box(Modifier.align(Alignment.TopEnd).padding(3.dp).size(13.dp).background(skin.coral, CircleShape).border(2.dp, Color.White, CircleShape))
}

/** A sheet from below. A tap beside it closes it. */
@Composable
fun Drawer(close: (() -> Unit)?, color: Color = skin.panel, pad: Dp = 18.dp, content: @Composable ColumnScope.() -> Unit) {
    val shut by rememberUpdatedState(close)
    Box(Modifier.fillMaxSize().background(Color(0xFF120B33).copy(alpha = .58f)).pointerInput(Unit) { detectTapGestures { shut?.invoke() } }, Alignment.BottomCenter) {
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().statusBarsPadding().padding(top = 24.dp).clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)).background(color)
                .pointerInput(Unit) { detectTapGestures { } }.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = pad).padding(top = 12.dp, bottom = 18.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally,
        ) {
            if (close != null) Box(Modifier.size(44.dp, 5.dp).background(skin.off, CircleShape))
            content()
        }
    }
}
