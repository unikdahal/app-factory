package com.inkfernstudio.twoplayerpack

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.inkfernstudio.twoplayerpack.logic.Side

/** One set of colours. Every screen draws only with these, so a table look changes the whole app. */
@Immutable
data class Palette(
    val dark: Boolean,
    val page: Color,
    val tray: Color,
    val card: Color,
    val cardLip: Color,
    val ink: Color,
    val soft: Color,
    val plate: Color,
    val plateLip: Color,
    val ember: Color,
    val emberLip: Color,
    val indigo: Color,
    val indigoLip: Color,
    val sun: Color,
    val sunLip: Color,
    val mint: Color,
    val mintLip: Color,
) {
    fun of(side: Side) = if (side == Side.EMBER) ember else indigo

    fun lip(side: Side) = if (side == Side.EMBER) emberLip else indigoLip
}

private fun light(page: Long, tray: Long, cardLip: Long, plate: Long, plateLip: Long, ink: Long, soft: Long) = Palette(
    dark = false, page = Color(page), tray = Color(tray), card = Color.White, cardLip = Color(cardLip),
    ink = Color(ink), soft = Color(soft), plate = Color(plate), plateLip = Color(plateLip),
    ember = Color(0xFFE8412D), emberLip = Color(0xFFAE2A1A), indigo = Color(0xFF3B5BFF), indigoLip = Color(0xFF2338BC),
    sun = Color(0xFFFFC23C), sunLip = Color(0xFFD8931A), mint = Color(0xFF5FD0A5), mintLip = Color(0xFF349C76),
)

private fun dark(page: Long, tray: Long, card: Long, cardLip: Long, plate: Long, plateLip: Long, soft: Long) = Palette(
    dark = true, page = Color(page), tray = Color(tray), card = Color(card), cardLip = Color(cardLip),
    ink = Color(0xFFFFF4E4), soft = Color(soft), plate = Color(plate), plateLip = Color(plateLip),
    ember = Color(0xFFEE4D39), emberLip = Color(0xFF9A2616), indigo = Color(0xFF5470FF), indigoLip = Color(0xFF2A3CB4),
    sun = Color(0xFFFFC94F), sunLip = Color(0xFFBF8017), mint = Color(0xFF58C79C), mintLip = Color(0xFF2B7F60),
)

/** Parlour, Orchard, Harbour, Dusk. Each has a day and a night version. */
private val DAY = listOf(
    light(0xFFFFF3E0, 0xFFFFDFB5, 0xFFEBCFA6, 0xFFFFBF45, 0xFFD48E1C, 0xFF2A1A3E, 0xFF6B5A76),
    light(0xFFEAF7E6, 0xFFC5E8C0, 0xFFB4D6AF, 0xFF7ED09B, 0xFF439A64, 0xFF16321F, 0xFF4C6A55),
    light(0xFFE6F4FB, 0xFFB9DFF0, 0xFFAACFE1, 0xFFF4D58A, 0xFFC79C3F, 0xFF10293B, 0xFF486577),
    light(0xFFFFECF1, 0xFFFFC9D6, 0xFFEBB6C4, 0xFFFFA9BE, 0xFFD36E89, 0xFF3A1430, 0xFF7A5069),
)
private val NIGHT = listOf(
    dark(0xFF1E1430, 0xFF150D23, 0xFF33244C, 0xFF120A20, 0xFFE3A02F, 0xFF97620F, 0xFFC3B3D4),
    dark(0xFF10241A, 0xFF0A1811, 0xFF1F3D2D, 0xFF07130D, 0xFF4FA772, 0xFF27653F, 0xFFAFCBBA),
    dark(0xFF0E2030, 0xFF081521, 0xFF1C3850, 0xFF06111B, 0xFFCDA557, 0xFF836428, 0xFFA9C4D6),
    dark(0xFF2B1226, 0xFF1D0A19, 0xFF47213F, 0xFF170713, 0xFFDC7E98, 0xFF8E3E56, 0xFFDDB6CB),
)
val LOOKS = DAY.size

fun palette(look: Int, dark: Boolean): Palette = (if (dark) NIGHT else DAY)[look.coerceIn(0, LOOKS - 1)]

val LocalPalette = staticCompositionLocalOf { DAY[0] }
val LocalFeel = staticCompositionLocalOf<Feel?> { null }

@Composable
fun GameTheme(look: Int, content: @Composable () -> Unit) {
    val p = palette(look, isSystemInDarkTheme())
    val base = if (p.dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = p.indigo, onPrimary = Color.White, background = p.page, onBackground = p.ink, surface = p.page,
        onSurface = p.ink, onSurfaceVariant = p.soft, outline = p.soft, surfaceContainerHigh = p.card, error = if (p.dark) Color(0xFFFFB4A8) else p.emberLip,
    )
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(14.dp), small = RoundedCornerShape(16.dp), medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(26.dp), extraLarge = RoundedCornerShape(32.dp),
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, shapes = shapes, content = content)
    }
}

/** Heavy, tight and friendly. The app has only this voice and a plain one. */
fun loud(size: Int) = TextStyle(fontSize = size.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.02).em, lineHeight = (size * 1.1f).sp)

fun plain(size: Int) = TextStyle(fontSize = size.sp, fontWeight = FontWeight.Medium, lineHeight = (size * 1.4f).sp)

@Composable
fun Loud(text: String, size: Int, modifier: Modifier = Modifier, color: Color = LocalPalette.current.ink, align: TextAlign? = null, lines: Int = Int.MAX_VALUE) =
    Text(text, modifier, color = color, style = loud(size), textAlign = align, maxLines = lines, overflow = TextOverflow.Ellipsis)

@Composable
fun Plain(text: String, size: Int = 16, modifier: Modifier = Modifier, color: Color = LocalPalette.current.soft, align: TextAlign? = null, lines: Int = Int.MAX_VALUE) =
    Text(text, modifier, color = color, style = plain(size), textAlign = align, maxLines = lines, overflow = TextOverflow.Ellipsis)

@Composable
fun Heading(text: String, modifier: Modifier = Modifier, size: Int = 22) = Loud(text, size, modifier.semantics { heading() })

/** A block with a thicker lower edge, like a painted wooden toy. */
fun Modifier.block(face: Color, lip: Color, radius: Dp = 24.dp, depth: Dp = 6.dp, sink: Dp = 0.dp): Modifier = drawBehind {
    val r = CornerRadius(radius.toPx())
    val d = depth.toPx()
    drawRoundRect(lip, Offset(0f, d), Size(size.width, size.height - d), r)
    drawRoundRect(face, Offset(0f, sink.toPx()), Size(size.width, size.height - d), r)
}

@Composable
fun Card(modifier: Modifier = Modifier, face: Color = LocalPalette.current.card, lip: Color = LocalPalette.current.cardLip, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.block(face, lip, 26.dp).padding(bottom = 6.dp), content = content)
}

/** The button everything is pressed with. It really goes down. */
@Composable
fun Toy(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    face: Color = LocalPalette.current.card,
    lip: Color = LocalPalette.current.cardLip,
    radius: Dp = 22.dp,
    enabled: Boolean = true,
    label: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val feel = LocalFeel.current
    val touches = remember { MutableInteractionSource() }
    val pressed by touches.collectIsPressedAsState()
    val sink by animateDpAsState(if (pressed) 5.dp else 0.dp, spring(dampingRatio = 0.55f, stiffness = 1400f), label = "sink")
    val shown by animateColorAsState(if (enabled) face else face.copy(alpha = 0.45f), label = "face")
    Box(
        modifier
            .clickable(touches, null, enabled, role = Role.Button) {
                feel?.play(Note.TAP)
                onClick()
            }
            .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)
            .block(shown, if (enabled) lip else lip.copy(alpha = 0.3f), radius, sink = sink)
            .padding(bottom = 6.dp)
            .offset { IntOffset(0, sink.roundToPx()) },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** The one main action on a screen. */
@Composable
fun MainButton(text: String, modifier: Modifier = Modifier, side: Side? = null, onClick: () -> Unit) {
    val p = LocalPalette.current
    Toy(
        onClick,
        modifier.heightIn(min = 68.dp),
        face = side?.let { p.of(it) } ?: p.sun,
        lip = side?.let { p.lip(it) } ?: p.sunLip,
        radius = 28.dp,
    ) {
        Loud(text, 22, Modifier.padding(horizontal = 20.dp, vertical = 12.dp), color = if (side == null) DARK_INK else Color.White, align = TextAlign.Center)
    }
}

@Composable
fun SmallButton(text: String, glyph: Glyph? = null, modifier: Modifier = Modifier, sunk: Boolean = false, onClick: () -> Unit) {
    val p = LocalPalette.current
    // On a card of the same colour, a button needs a colour of its own.
    Toy(onClick, modifier.heightIn(min = 56.dp), if (sunk) p.tray else p.card, if (sunk && p.dark) p.soft.copy(alpha = 0.35f) else p.cardLip, radius = 20.dp) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (glyph != null) Icon(glyph, p.ink, 22.dp)
            Loud(text, 16, align = TextAlign.Center)
        }
    }
}

@Composable
fun RoundTool(glyph: Glyph, label: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Toy(onClick, modifier.size(52.dp, 56.dp), radius = 26.dp, enabled = enabled, label = label) {
        Icon(glyph, LocalPalette.current.ink.copy(alpha = if (enabled) 1f else 0.4f), 24.dp)
    }
}

/** Pick one of a few. The chosen one is raised and coloured. */
@Composable
fun Picker(options: List<String>, chosen: Int, modifier: Modifier = Modifier, face: Color = LocalPalette.current.ink, onPick: (Int) -> Unit) {
    val p = LocalPalette.current
    val feel = LocalFeel.current
    Row(
        modifier.selectableGroup().block(p.tray, p.tray, 24.dp, 0.dp).padding(5.dp).height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, text ->
            val on = index == chosen
            val back by animateColorAsState(if (on) face else Color.Transparent, label = "pick")
            Box(
                Modifier.weight(1f).fillMaxHeight().heightIn(min = 50.dp)
                    .selectable(on, role = Role.RadioButton, interactionSource = null, indication = null) {
                        feel?.play(Note.TAP)
                        onPick(index)
                    }
                    .block(back, back, 19.dp, 0.dp)
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                Alignment.Center,
            ) {
                Loud(text, 16, color = if (on) (if (face == p.ink) p.page else Color.White) else p.ink, align = TextAlign.Center)
            }
        }
    }
}

val DARK_INK = Color(0xFF2A1A3E)

enum class Glyph { BACK, UNDO, RULES, GEAR, TROPHY, PAUSE, PLAY, CLOSE, CHECK, NEXT, PREVIOUS, MOON, PUZZLE, TUNE, HOME }

@Composable
fun Icon(glyph: Glyph, color: Color, size: Dp, modifier: Modifier = Modifier) = Canvas(modifier.size(size)) { glyph(glyph, color) }

/** Icons on a 24 by 24 grid, all with the same round pen. */
fun DrawScope.glyph(glyph: Glyph, color: Color) = scale(size.width / 24f, size.height / 24f, Offset.Zero) {
    val pen = Stroke(2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun line(vararg xy: Float) {
        val path = Path().apply {
            moveTo(xy[0], xy[1])
            for (i in 2 until xy.size step 2) lineTo(xy[i], xy[i + 1])
        }
        drawPath(path, color, style = pen)
    }
    when (glyph) {
        Glyph.BACK -> line(15f, 4.5f, 7.5f, 12f, 15f, 19.5f)
        Glyph.UNDO -> {
            line(8f, 4f, 4f, 8.5f, 8.5f, 12.5f)
            drawPath(
                Path().apply {
                    moveTo(4.5f, 8.5f)
                    lineTo(13f, 8.5f)
                    cubicTo(22f, 8.5f, 22f, 20f, 13f, 20f)
                    lineTo(8f, 20f)
                },
                color, style = pen,
            )
        }
        Glyph.RULES -> {
            line(12f, 6f, 12f, 20f)
            drawPath(
                Path().apply {
                    moveTo(12f, 6f)
                    cubicTo(9f, 3.5f, 5.5f, 3.5f, 3f, 5f)
                    lineTo(3f, 18.5f)
                    cubicTo(5.5f, 17f, 9f, 17f, 12f, 20f)
                    cubicTo(15f, 17f, 18.5f, 17f, 21f, 18.5f)
                    lineTo(21f, 5f)
                    cubicTo(18.5f, 3.5f, 15f, 3.5f, 12f, 6f)
                },
                color, style = pen,
            )
        }
        Glyph.GEAR -> {
            drawCircle(color, 5.1f, Offset(12f, 12f), style = Stroke(3.6f))
            for (i in 0 until 8) {
                val a = (i + 0.5f) * Math.PI.toFloat() / 4
                val dx = kotlin.math.cos(a)
                val dy = kotlin.math.sin(a)
                drawLine(color, Offset(12 + dx * 6.4f, 12 + dy * 6.4f), Offset(12 + dx * 9.6f, 12 + dy * 9.6f), 4.2f, StrokeCap.Butt)
            }
        }
        Glyph.TROPHY -> {
            drawPath(
                Path().apply {
                    moveTo(7f, 3.5f)
                    lineTo(17f, 3.5f)
                    lineTo(17f, 8.5f)
                    cubicTo(17f, 15.5f, 7f, 15.5f, 7f, 8.5f)
                    close()
                },
                color,
            )
            line(7f, 5.5f, 3.4f, 5.5f, 4.2f, 9.5f, 7.6f, 11f)
            line(17f, 5.5f, 20.6f, 5.5f, 19.8f, 9.5f, 16.4f, 11f)
            line(12f, 13f, 12f, 18f)
            line(7.5f, 20f, 16.5f, 20f)
        }
        Glyph.PAUSE -> {
            line(8f, 5f, 8f, 19f)
            line(16f, 5f, 16f, 19f)
        }
        Glyph.PLAY -> drawPath(
            Path().apply {
                moveTo(8f, 5f)
                lineTo(19f, 12f)
                lineTo(8f, 19f)
                close()
            },
            color,
        )
        Glyph.CLOSE -> {
            line(6f, 6f, 18f, 18f)
            line(18f, 6f, 6f, 18f)
        }
        Glyph.CHECK -> line(5f, 12.5f, 10f, 17.5f, 19.5f, 6.5f)
        Glyph.NEXT -> line(9f, 4.5f, 16.5f, 12f, 9f, 19.5f)
        Glyph.PREVIOUS -> line(15f, 4.5f, 7.5f, 12f, 15f, 19.5f)
        Glyph.MOON -> drawPath(
            Path().apply {
                moveTo(14f, 3.5f)
                cubicTo(6.5f, 3f, 2.5f, 10f, 5.5f, 15.5f)
                cubicTo(9f, 22f, 18.5f, 21.5f, 20.5f, 15f)
                cubicTo(13.5f, 16.5f, 9.5f, 9.5f, 14f, 3.5f)
            },
            color,
        )
        Glyph.PUZZLE -> {
            drawCircle(color, 3.4f, Offset(7f, 17f))
            drawCircle(color, 3.4f, Offset(17f, 7f))
            drawCircle(color, 2.6f, Offset(7f, 7f), style = Stroke(2.4f))
            drawCircle(color, 2.6f, Offset(17f, 17f), style = Stroke(2.4f))
        }
        Glyph.TUNE -> {
            line(4f, 8f, 20f, 8f)
            line(4f, 16f, 20f, 16f)
            drawCircle(color, 3.4f, Offset(15f, 8f))
            drawCircle(color, 3.4f, Offset(9f, 16f))
        }
        Glyph.HOME -> {
            line(3.5f, 11.5f, 12f, 4f, 20.5f, 11.5f)
            line(6f, 11f, 6f, 20f, 18f, 20f, 18f, 11f)
        }
    }
}
