package com.inkfernstudio.familybingo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inkfernstudio.familybingo.logic.FREE
import com.inkfernstudio.familybingo.logic.Kind
import com.inkfernstudio.familybingo.logic.Mark
import com.inkfernstudio.familybingo.logic.Ticket
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val LocalLetters = staticCompositionLocalOf<TextMeasurer> { error("No letters") }

/** How ink looks on the tickets: its colour and the shape of the stamp. */
class Stamping(val color: Color, val mark: Mark, private val onDark: Boolean = false) {
    /** Ink darkens paper. On something dark it has to cover instead, or it would vanish. */
    val blend: BlendMode get() = if (onDark) BlendMode.SrcOver else BlendMode.Multiply
}

/**
 * A printed ticket. Without [onTap] it is only a picture, and TalkBack skips its squares.
 * [ring] gets a dotted ring, [bold] is the set of numbers that won something.
 */
@Composable
fun TicketPaper(
    ticket: Ticket,
    marked: Set<Int>,
    stamping: Stamping,
    modifier: Modifier = Modifier,
    code: String? = null,
    ring: Set<Int> = emptySet(),
    bold: Set<Int> = emptySet(),
    tall: Dp = 60.dp,
    onTap: ((Int) -> Unit)? = null,
) {
    val look = table
    val letters = rememberTextMeasurer(64)
    val ninety = ticket.kind == Kind.NINETY
    Column(modifier.paper(look, TornEdges()).padding(horizontal = if (ninety) 7.dp else 12.dp, vertical = if (ninety) 6.dp else 10.dp).then(if (onTap == null) Modifier.clearAndSetSemantics { } else Modifier)) {
        if (code != null) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 3.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(stringResource(if (ninety) R.string.tambola else R.string.bingo), color = look.printSoft, style = fixed(Type.title.copy(fontWeight = FontWeight.Bold), 13.dp))
                Text(stringResource(R.string.ticket_code, code), color = look.printSoft, style = fixed(Type.small, 12.dp))
            }
        }
        if (!ninety) {
            Row(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
                Voice.LETTERS.forEachIndexed { i, letter ->
                    Text(letter, Modifier.weight(1f), color = buttonColor(ticket.kind, i * 15 + 1), textAlign = TextAlign.Center, style = fixed(Type.number, minOf(tall * .56f, 32.dp)))
                }
            }
        }
        val rule = look.print.copy(alpha = .62f)
        val gap = lerp(look.paper, look.gold, .3f)
        Column(
            Modifier.fillMaxWidth().drawBehind {
                val w = size.width / ticket.kind.columns
                val h = size.height / ticket.kind.rows
                // Empty squares are hatched, as on paper tickets
                for (r in 0 until ticket.kind.rows) for (c in 0 until ticket.kind.columns) if (ticket.at(r, c) == 0) {
                    drawRect(gap.copy(alpha = .55f), Offset(c * w, r * h), Size(w, h))
                    val step = 5.dp.toPx()
                    var x = step
                    while (x < w + h) {
                        val a = Offset(c * w + minOf(x, w), r * h + maxOf(0f, x - w))
                        val b = Offset(c * w + maxOf(0f, x - h), r * h + minOf(x, h))
                        drawLine(look.paperShade.copy(alpha = .85f), a, b, .8f.dp.toPx())
                        x += step
                    }
                }
                val thin = 1.dp.toPx()
                for (c in 1 until ticket.kind.columns) drawLine(rule.copy(alpha = .4f), Offset(c * w, 0f), Offset(c * w, size.height), thin)
                for (r in 1 until ticket.kind.rows) drawLine(rule.copy(alpha = .4f), Offset(0f, r * h), Offset(size.width, r * h), thin)
                drawRect(rule, style = Stroke(2.dp.toPx()))
            },
        ) {
            CompositionLocalProvider(LocalLetters provides letters) {
                for (r in 0 until ticket.kind.rows) Row(Modifier.fillMaxWidth().height(tall)) {
                    for (c in 0 until ticket.kind.columns) {
                        val number = ticket.at(r, c)
                        Box(Modifier.weight(1f).fillMaxSize(), Alignment.Center) {
                            when {
                                number > 0 -> Square(number, number in marked, number in ring, number in bold, stamping, look, onTap)
                                number == FREE -> Canvas(Modifier.fillMaxSize(.78f)) { marigold(center, size.minDimension / 2) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Letters whose size follows the paper, not the text setting. The paper itself is already as large as the screen allows. */
@Composable
fun fixed(style: TextStyle, height: Dp): TextStyle {
    val size = with(LocalDensity.current) { height.toSp() }
    return style.copy(fontSize = size, lineHeight = size * 1.2f)
}

@Composable
private fun Square(number: Int, marked: Boolean, ring: Boolean, bold: Boolean, stamping: Stamping, look: Table, onTap: ((Int) -> Unit)?) {
    val feel = LocalFeel.current
    // A stamp that was there from the start is dry. A new one lands and spreads.
    val ink = remember { Animatable(if (marked) 1f else 0f) }
    LaunchedEffect(marked) {
        if (marked) ink.animateTo(1f, spring(dampingRatio = .58f, stiffness = Spring.StiffnessMediumLow)) else ink.snapTo(0f)
    }
    val name = stringResource(R.string.number_on_ticket, number)
    val state = stringResource(if (marked) R.string.stamped else R.string.not_stamped)
    val touch = if (onTap == null) Modifier else Modifier
        .clickable(remember { MutableInteractionSource() }, null, role = Role.Button) {
            if (!marked) feel.play(Sound.DAB)
            onTap(number)
        }.semantics {
            contentDescription = name
            stateDescription = state
        }
    val letters = LocalLetters.current
    Box(Modifier.fillMaxSize().then(touch)) {
        Canvas(Modifier.fillMaxSize()) {
            val high = minOf(size.width * .6f, size.height * .6f)
            val text = letters.measure(number.toString(), Type.number.copy(color = look.print, fontSize = high.toSp()), maxLines = 1, softWrap = false)
            drawText(text, topLeft = Offset((size.width - text.size.width) / 2f, (size.height - text.size.height) / 2f))
            val side = size.minDimension
            if (ring) {
                val dots = PathEffect.dashPathEffect(floatArrayOf(side * .07f, side * .1f))
                drawCircle(stamping.color, side * .45f, style = Stroke(side * .055f, cap = StrokeCap.Round, pathEffect = dots))
            }
            val t = ink.value
            if (t > 0f) stamp(number, stamping, side * .47f, t)
            if (bold) drawCircle(look.gold, side * .47f, style = Stroke(side * .06f))
        }
    }
}

/** Ink that blots: an uneven edge, a darker rim where it dried last, a few drops beside it. */
fun DrawScope.stamp(seed: Int, stamping: Stamping, radius: Float, spread: Float) {
    val random = Random(seed * 7919 + stamping.mark.ordinal)
    val at = center + Offset(random.nextFloat() - .5f, random.nextFloat() - .5f) * (radius * .16f)
    val turn = random.nextFloat() * 50f - 25f
    val shape = blot(stamping.mark, random)
    val grown = radius * (.55f + .45f * spread)
    val wet = (1.35f - .35f * spread).coerceIn(.6f, 1.35f)
    translate(at.x, at.y) {
        scale(grown, Offset.Zero) {
            rotateBy(turn) {
                drawPath(shape, stamping.color.copy(alpha = (.66f * wet).coerceAtMost(.9f)), blendMode = stamping.blend)
                drawPath(shape, stamping.color.copy(alpha = .5f), style = Stroke(.085f), blendMode = stamping.blend)
                if (stamping.mark == Mark.LEAF) {
                    val vein = Color.White.copy(alpha = .45f)
                    drawLine(vein, Offset(-.86f, 0f), Offset(.8f, 0f), .055f, StrokeCap.Round)
                    for (x in listOf(-.45f, -.05f, .35f)) for (side in listOf(-1f, 1f)) drawLine(vein, Offset(x, 0f), Offset(x + .2f, side * .24f), .04f, StrokeCap.Round)
                } else {
                    scale(.62f, Offset(-.12f, -.1f)) { drawPath(shape, Color.White.copy(alpha = .11f)) }
                }
            }
            repeat(3) {
                val a = random.nextFloat() * 2 * PI.toFloat()
                val far = 1.0f + random.nextFloat() * .16f
                drawCircle(stamping.color.copy(alpha = .6f * spread.coerceIn(0f, 1f)), .03f + random.nextFloat() * .045f, Offset(cos(a), sin(a)) * far, blendMode = stamping.blend)
            }
        }
    }
}

private fun DrawScope.rotateBy(degrees: Float, block: DrawScope.() -> Unit) {
    drawContext.canvas.save()
    drawContext.canvas.rotate(degrees)
    block()
    drawContext.canvas.restore()
}

/** The outline of a stamp, about one unit across from the middle. */
private fun blot(mark: Mark, random: Random): Path {
    val points = 40
    val wobble = FloatArray(6) { random.nextFloat() * 2 * PI.toFloat() }
    val path = Path()
    val spots = List(points) { i ->
        val a = 2 * PI.toFloat() * i / points
        val rough = .022f * sin(a * 3 + wobble[0]) + .018f * sin(a * 5 + wobble[1]) + .014f * sin(a * 9 + wobble[2])
        val r = when (mark) {
            Mark.DAB -> .92f
            Mark.FLOWER -> .6f + .38f * kotlin.math.sqrt(kotlin.math.abs(cos(a * 2.5f)))
            Mark.STAR -> {
                // Between points and valleys, a little rounded, as a cut potato would print it
                val part = (a / (2 * PI.toFloat()) * 5 + .25f) % 1f
                val up = kotlin.math.abs(part - .5f) * 2
                .56f + .46f * up * up * (3 - 2 * up)
            }
            Mark.LEAF, Mark.HEART -> 0f
        }
        if (mark == Mark.HEART) {
            val x = sin(a) * sin(a) * sin(a)
            val y = (13 * cos(a) - 5 * cos(2 * a) - 2 * cos(3 * a) - cos(4 * a)) / 15.5f
            Offset(x, -y) * (.94f + rough)
        } else if (mark == Mark.LEAF) {
            // Two arcs that meet in a point, fuller towards the stem
            val y = sin(a) * kotlin.math.abs(sin(a))
            Offset(cos(a) * 1.04f, y * (.56f - .14f * cos(a)) + rough * .5f)
        } else {
            Offset(cos(a), sin(a)) * (r + rough)
        }
    }
    fun mid(a: Offset, b: Offset) = (a + b) / 2f
    val start = mid(spots.last(), spots.first())
    path.moveTo(start.x, start.y)
    for (i in spots.indices) {
        val end = mid(spots[i], spots[(i + 1) % points])
        path.quadraticTo(spots[i].x, spots[i].y, end.x, end.y)
    }
    path.close()
    return path
}

/** The caller's sheet: every number, with ink on the ones that are out. */
@Composable
fun CalledBoard(kind: Kind, called: List<Int>, stamping: Stamping, modifier: Modifier = Modifier, tall: Dp = 32.dp) {
    val look = table
    val out = remember(called) { called.toSet() }
    val across = if (kind == Kind.NINETY) 10 else 15
    val last = called.lastOrNull()
    val words = stringResource(R.string.board_words, called.size, kind.numbers)
    Column(modifier.paper(look, TornEdges()).padding(10.dp).semantics { contentDescription = words }) {
        for (first in 1..kind.numbers step across) Row(Modifier.fillMaxWidth()) {
            if (kind == Kind.SEVENTY_FIVE) Text(
                Voice.LETTERS[(first - 1) / 15], Modifier.weight(1.2f).clearAndSetSemantics { }, color = buttonColor(kind, first), style = fixed(Type.number, tall * .58f),
            )
            for (number in first until first + across) Box(Modifier.weight(1f).height(tall), Alignment.Center) {
                if (number in out) Canvas(Modifier.fillMaxSize()) { stamp(number, if (number == last) Stamping(look.gold, Mark.DAB) else stamping, size.minDimension * .5f, 1f) }
                Text(
                    number.toString(), Modifier.clearAndSetSemantics { }, color = if (number in out) look.print else look.printSoft.copy(alpha = .62f),
                    style = fixed(if (number in out) Type.number else Type.number.copy(fontWeight = FontWeight.Normal), if (kind == Kind.NINETY) tall * .5f else tall * .4f), maxLines = 1, softWrap = false,
                )
            }
        }
    }
}

@Composable
fun InkSample(stamping: Stamping, size: Dp, seed: Int = 5) = Canvas(Modifier.size(size)) { stamp(seed, stamping, this.size.minDimension * .44f, 1f) }
