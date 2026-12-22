package com.inkfernstudio.ludosnakes

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** The room by day and by night. */
@Immutable
class Look(
    val night: Boolean,
    val ground: Color,
    val groundLow: Color,
    val onGround: Color,
    val onGroundSoft: Color,
    val panel: Color,
    val edge: Color,
    val ink: Color,
    val soft: Color,
    val accent: Color,
    val well: Color,
)

private val day = Look(
    false, Color(0xFF125B60), Color(0xFF0A3D43), Ink.Ivory, Color(0xFFCFE4DB), Ink.Ivory, Color(0xFFDDBE82),
    Color(0xFF3A2216), Color(0xFF75553D), Color(0xFFC23621), Color(0xFFF3E1B9),
)
private val night = Look(
    true, Color(0xFF0A3138), Color(0xFF051D23), Ink.Ivory, Color(0xFFB4CEC6), Color(0xFF10404A), Color(0xFF2F6B70),
    Ink.Ivory, Color(0xFFBBD2C9), Color(0xFFC43D28), Color(0xFF0A2F37),
)

val LocalLook = staticCompositionLocalOf { day }
val look: Look
    @Composable @ReadOnlyComposable get() = LocalLook.current

/** Our own alphabet, for titles, names and numbers. Running text stays in the phone's own letters. */
val Hillbrush = FontFamily(Font(R.font.hillbrush))

@Composable
fun Room(dark: Boolean, content: @Composable () -> Unit) {
    val l = if (dark) night else day
    val base = if (dark) darkColorScheme() else lightColorScheme()
    MaterialTheme(
        colorScheme = base.copy(
            primary = l.accent, onPrimary = Ink.Ivory, background = l.ground, onBackground = l.onGround, surface = l.panel, onSurface = l.ink,
            surfaceVariant = l.well, onSurfaceVariant = l.soft, outline = l.soft, error = if (dark) Color(0xFFFFB3A3) else Color(0xFFA52414),
        ),
    ) { CompositionLocalProvider(LocalLook provides l, content = content) }
}

@Composable
fun Title(
    text: String, modifier: Modifier = Modifier, size: TextUnit = 26.sp, colour: Color = look.ink, align: TextAlign? = null, lines: Int = Int.MAX_VALUE,
) = Text(
    text, modifier, colour, textAlign = align, maxLines = lines, overflow = TextOverflow.Ellipsis,
    style = TextStyle(fontFamily = Hillbrush, fontSize = size, lineHeight = 1.12.em, letterSpacing = .01.em),
)

@Composable
fun Say(
    text: String, modifier: Modifier = Modifier, size: TextUnit = 15.sp, colour: Color = look.ink, weight: FontWeight = FontWeight.Normal,
    align: TextAlign? = null, lines: Int = Int.MAX_VALUE,
) = Text(
    text, modifier, colour, textAlign = align, maxLines = lines, overflow = TextOverflow.Ellipsis,
    style = TextStyle(fontSize = size, lineHeight = 1.38.em, fontWeight = weight),
)

/** A drawing that is painted once and then kept as a picture, until one of [keys] changes. */
@Composable
fun Picture(modifier: Modifier, vararg keys: Any?, paint: DrawScope.() -> Unit) {
    val build: CacheDrawScope.() -> DrawResult = remember(*keys) {
        {
            val w = size.width.toInt()
            val h = size.height.toInt()
            if (w < 1 || h < 1) {
                onDrawBehind { }
            } else {
                val picture = ImageBitmap(w, h)
                CanvasDrawScope().draw(this, layoutDirection, Canvas(picture), size, paint)
                onDrawBehind { drawImage(picture) }
            }
        }
    }
    Spacer(modifier.drawWithCache(build))
}

@Composable
fun FacePic(which: Int, size: Dp, modifier: Modifier = Modifier, rim: Color = Ink.Ivory) =
    Picture(modifier.size(size), which, rim) { face(which, Offset.Zero, this.size.width, rim) }

@Composable
fun PawnPic(side: Int, width: Dp, modifier: Modifier = Modifier) = Picture(modifier.size(width * 1.3f, width * 1.66f), side) {
    pawn(side, Offset(size.width / 2f, size.height * .95f), size.width / 1.3f)
}

@Composable
fun DiePic(value: Int, size: Dp, modifier: Modifier = Modifier) = Picture(modifier.size(size), value) {
    die(value, Offset(this.size.width * .5f, this.size.height * .47f), this.size.width * .62f)
}

/** Our own signs, drawn with the same fat round brush. */
enum class Sign(val data: String) {
    BACK("M15 5L8 12L15 19"),
    NEXT("M9 5L16 12L9 19"),
    UNDO("M8 5L4 9L8 13M4.5 9H14C22 9 22 19 14 19H9"),
    HINT("M9 17C9 14 6 13.5 6 9.5A6 6 0 0 1 18 9.5C18 13.5 15 14 15 17ZM10 21H14"),
    DICE("M6 4H18Q20 4 20 6V18Q20 20 18 20H6Q4 20 4 18V6Q4 4 6 4ZM8.5 8.5h.01M15.5 15.5h.01M12 12h.01"),
    CUP("M7 4H17V9C17 16 7 16 7 9ZM7 6H4C3.5 10 5 11 7.5 11M17 6H20C20.5 10 19 11 16.5 11M12 14.5V19M8 20H16"),
    BOOK("M12 7C9 4.5 5 4.5 3 5.5V18.5C5 17.5 9 17.5 12 20C15 17.5 19 17.5 21 18.5V5.5C19 4.5 15 4.5 12 7V20"),
    GEAR("M4 7H9.5M14.5 7H20M12 4.8A2.2 2.2 0 1 1 12 9.2A2.2 2.2 0 1 1 12 4.8M4 16.5H6.5M11.5 16.5H20M9 14.3A2.2 2.2 0 1 1 9 18.7A2.2 2.2 0 1 1 9 14.3"),
    LAMP("M9 7H15L18 14C18 18 6 18 6 14ZM12 7V3M9.5 21H14.5"),
    SUN("M12 8A4 4 0 1 1 12 16A4 4 0 1 1 12 8M12 3V4.5M12 19.5V21M3 12H4.5M19.5 12H21M5.8 5.8L6.8 6.8M17.2 17.2L18.2 18.2M5.8 18.2L6.8 17.2M17.2 6.8L18.2 5.8"),
    TICK("M5 12.5L10 17.5L19.5 7"),
    PLUS("M12 5V19M5 12H19"),
    CLOSE("M6 6L18 18M18 6L6 18"),
    PLAY("M8 5L19 12L8 19Z"),
    HOME("M4 11L12 4L20 11V20H14.5V14.5H9.5V20H4Z"),
    PEOPLE("M9 4.5A3.2 3.2 0 1 1 9 10.9A3.2 3.2 0 1 1 9 4.5M3 20C3 13 15 13 15 20M16 5.5C19.5 5.5 19.5 10.5 16 10.5M17.5 14C20 14.8 21 17 21 20"),
    PHONE("M8 3H16Q18 3 18 5V19Q18 21 16 21H8Q6 21 6 19V5Q6 3 8 3ZM11 18H13"),
    BIN("M5 7H19M10 7V4H14V7M7 7L8 20H16L17 7M10.5 11V16M13.5 11V16"),
    LOCK("M6 11H18V20H6ZM8.5 11V8C8.5 3.5 15.5 3.5 15.5 8V11"),
    COPY("M9 9H20V20H9ZM15 9V4H4V15H9"),
    EDIT("M4 20L5 15.5L16 4.5L19.5 8L8.5 19ZM13.5 7L17 10.5"),
}

@Composable
fun Mark(sign: Sign, size: Dp = 24.dp, tint: Color = look.ink, modifier: Modifier = Modifier) {
    // The path itself is enlarged. A small path under a scale is drawn in small steps and looks ragged.
    val px = with(LocalDensity.current) { size.toPx() }
    val path = remember(sign, px) { PathParser().parsePathString(sign.data).toPath().apply { transform(Matrix().apply { scale(px / 24f, px / 24f) }) } }
    Canvas(modifier.size(size)) { drawPath(path, tint, style = Stroke(px / 24f * 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
}

/** A press that sinks: 0 up, 1 down. */
@Composable
private fun sink(source: MutableInteractionSource): State<Float> {
    val down by source.collectIsPressedAsState()
    return animateFloatAsState(if (down) 1f else 0f, spring(dampingRatio = .55f, stiffness = 900f), label = "press")
}

/** The main button: a lacquered block with a painted line, which goes down under the finger. */
@Composable
fun Block(
    text: String, modifier: Modifier = Modifier, colour: Color = look.accent, ink: Color = Ink.Ivory, trim: Color = Ink.Saffron,
    sign: Sign? = null, size: TextUnit = 21.sp, height: Dp = 60.dp, enabled: Boolean = true, onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val down = sink(source)
    val feel = LocalFeel.current
    val shown = if (enabled) colour else look.edge
    Row(
        modifier.heightIn(min = height)
            .drawBehind {
                val deep = 6.dp.toPx()
                val by = down.value.coerceIn(0f, 1f) * deep * .75f
                translate(0f, by) { lacquer(Rect(0f, 0f, this.size.width, this.size.height - by), shown, 18.dp.toPx(), deep - by, trim) }
            }
            .clickable(source, null, enabled, role = Role.Button) { feel.tap(); onClick() }
            .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 14.dp),
        Arrangement.Center, Alignment.CenterVertically,
    ) {
        if (sign != null) {
            Mark(sign, 24.dp, ink)
            Spacer(Modifier.width(10.dp))
        }
        Title(text, size = size, colour = ink, align = TextAlign.Center)
    }
}

/** A round lacquered key with a sign on it. */
@Composable
fun Key(sign: Sign, label: String, modifier: Modifier = Modifier, colour: Color = look.ground, ink: Color = Ink.Ivory, size: Dp = 48.dp, enabled: Boolean = true, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val down = sink(source)
    val feel = LocalFeel.current
    Box(
        modifier.size(size)
            .drawBehind {
                val deep = 3.5.dp.toPx()
                val by = down.value.coerceIn(0f, 1f) * deep * .8f
                val pad = 2.dp.toPx()
                translate(0f, by) {
                    lacquer(Rect(pad, pad, this.size.width - pad, this.size.height - by - pad), colour.light(.10f), this.size.width / 2, deep - by, gleam = .22f)
                }
            }
            .clickable(source, null, enabled, role = Role.Button) { feel.tap(); onClick() }
            .semantics { contentDescription = label },
        Alignment.Center,
    ) { Mark(sign, size * .46f, if (enabled) ink else ink.copy(alpha = .38f), Modifier.padding(bottom = 3.dp)) }
}

/** A sheet of painted paper: the place for words. */
fun Modifier.sheet(l: Look, radius: Dp = 22.dp, fill: Color = l.panel, line: Color = l.edge): Modifier = drawBehind {
    val r = radius.toPx()
    val drop = 4.dp.toPx()
    drawRoundRect(Color(0x4D04161A), Offset(0f, drop), size, CornerRadius(r, r))
    drawRoundRect(fill, Offset.Zero, size, CornerRadius(r, r))
    val inset = 5.dp.toPx()
    drawRoundRect(
        line, Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2), CornerRadius(r - inset, r - inset), style = Stroke(1.3.dp.toPx()),
    )
}

@Composable
fun Sheet(modifier: Modifier = Modifier, pad: Dp = 18.dp, gap: Dp = 10.dp, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().sheet(look).padding(pad), Arrangement.spacedBy(gap), content = content)

/** One of a few answers, side by side. */
@Composable
fun <T> Pick(options: List<T>, chosen: T, name: @Composable (T) -> String, modifier: Modifier = Modifier, enabled: Boolean = true, onPick: (T) -> Unit) {
    val feel = LocalFeel.current
    val l = look
    FlowRow(modifier.selectableGroup(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
        for (option in options) {
            val on = option == chosen
            val fill by animateColorAsState2(if (on) l.accent else l.well)
            Box(
                Modifier.heightIn(min = 48.dp).widthIn(min = 56.dp)
                    .drawBehind {
                        val r = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                        drawRoundRect(fill, cornerRadius = r)
                        if (!on) drawRoundRect(l.edge, cornerRadius = r, style = Stroke(1.5.dp.toPx()))
                    }
                    .selectable(on, enabled = enabled, role = Role.RadioButton) { if (!on) { feel.tap(); onPick(option) } }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                Alignment.Center,
            ) {
                Title(name(option), size = 16.sp, colour = if (on) Ink.Ivory else if (enabled) l.ink else l.soft, align = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun animateColorAsState2(to: Color): State<Color> = androidx.compose.animation.animateColorAsState(to, tween(180), label = "colour")

/** A lamp that is lit or dark: on or off. */
@Composable
fun Lamp(title: String, why: String, on: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val feel = LocalFeel.current
    val l = look
    val t by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = .6f, stiffness = 500f), label = "switch")
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(on, enabled = enabled, role = Role.Switch) { feel.tap(); onChange(it) }.padding(vertical = 4.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Title(title, size = 17.sp, colour = if (enabled) l.ink else l.soft)
            Say(why, size = 14.sp, colour = l.soft)
        }
        Canvas(Modifier.size(58.dp, 34.dp)) {
            val r = size.height / 2
            drawRoundRect(androidx.compose.ui.graphics.lerp(l.edge.dark(.12f), Ink.Leaf, t.coerceIn(0f, 1f)), cornerRadius = CornerRadius(r, r), alpha = if (enabled) 1f else .45f)
            val c = Offset(r + (size.width - r * 2) * t, r)
            drawCircle(Color(0x55000000), r * .78f, c + Offset(0f, r * .12f))
            drawCircle(Ink.Ivory, r * .78f, c)
            flower(c, r * .56f, 6, androidx.compose.ui.graphics.lerp(l.edge, Ink.Saffron, t.coerceIn(0f, 1f)), Ink.Vermilion.copy(alpha = t.coerceIn(0f, 1f)))
        }
    }
}

/** The ground of every page that isn't a scene: lacquer with a faint row of petals along the top. */
@Composable
fun Ground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val l = look
    Box(modifier.fillMaxSize()) {
        Picture(Modifier.fillMaxSize(), l) {
            drawRect(Brush.verticalGradient(listOf(l.ground, l.groundLow), 0f, size.height))
            val step = 54.dp.toPx()
            var row = 0
            var y = step * .5f
            while (y < size.height + step) {
                var x = if (row % 2 == 0) step * .5f else step
                while (x < size.width + step) {
                    flower(Offset(x, y), step * .15f, 6, l.onGround.copy(alpha = .045f), l.onGround.copy(alpha = .03f))
                    x += step
                }
                y += step * .86f
                row++
            }
        }
        content()
    }
}

/** A page with a way back, a title and a column that scrolls. Wide screens keep the lines short. */
@Composable
fun Page(title: String, onBack: () -> Unit, action: (@Composable () -> Unit)? = null, foot: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Ground {
        Column(Modifier.fillMaxSize().statusBarsPadding().displayCutoutPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Key(Sign.BACK, stringResource(R.string.back), onClick = onBack)
                Title(title, Modifier.weight(1f).semantics { heading() }, 26.sp, look.onGround)
                action?.invoke()
            }
            Column(
                Modifier.weight(1f).widthIn(max = 720.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)
                    .then(if (foot == null) Modifier.navigationBarsPadding() else Modifier).padding(top = 4.dp, bottom = 20.dp),
                Arrangement.spacedBy(14.dp), content = content,
            )
            if (foot != null) Box(Modifier.widthIn(max = 720.dp).fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp)) { foot() }
        }
    }
}

/** A line of words between two painted petals, to open a part of a page. */
@Composable
fun Part(text: String, modifier: Modifier = Modifier, colour: Color = look.onGround) {
    Row(modifier.fillMaxWidth().padding(top = 6.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Title(text, Modifier.semantics { heading() }, 20.sp, colour)
        Canvas(Modifier.weight(1f).height(12.dp)) {
            petalRow(Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 34.dp.toPx(), 9.dp.toPx(), Ink.Saffron.copy(alpha = .8f), colour)
        }
    }
}
