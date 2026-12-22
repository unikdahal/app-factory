package com.inkfernstudio.ludosnakes

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.inkfernstudio.ludosnakes.logic.*
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Paints the empty board of a table into the whole space, which is square but for the frame's lower edge. */
fun DrawScope.boardOf(table: Table, painted: Painted) {
    val climb = table.climb
    if (climb != null) hillBoard(painted, Hill.of(climb.hill)) else ludoBoard(painted, table.ludo!!.sides.map { it.colour }, table.ludo!!.rules.stars)
}

/** The board with its pieces. Taps go to the nearest piece that may move, so a small square is easy to hit. */
@Composable
fun BoardView(stage: Stage, side: Dp, modifier: Modifier = Modifier) {
    val table = stage.table
    val across = table.climb?.let { Hill.of(it.hill).side } ?: LudoLayout.SIZE
    val density = LocalDensity.current
    val px = with(density) { side.toPx() }
    val frame = px * FRAME
    val u = (px - frame * 2) / across
    val paint = remember(stage.manner.paint) { painted(stage.manner.paint) }
    val colours = remember { List(table.players.size) { table.colour(it) } }
    val choosing = stage.waiting && table.current.person && table.next == Next.CHOOSE && table.ludo != null
    val options = if (choosing) table.options else emptyList()
    val pulse = rememberInfiniteTransition(label = "options").animateFloat(0f, 1f, infiniteRepeatable(tween(760), RepeatMode.Reverse), label = "options")

    Box(modifier.size(side, side * (1f + FRAME * .55f))) {
        Picture(Modifier.fillMaxSize(), table.climb?.hill, colours, table.ludo?.rules?.stars, stage.manner.paint) { boardOf(table, paint) }
        // Where the pieces that may move would land.
        val ends = remember(options, table.ludo) { options.mapNotNull { piece -> table.ludo?.path(table.turn, piece, table.ludo!!.die ?: 1)?.last()?.let { LudoLayout.place(colours[table.turn], piece, it) } }.distinct() }
        Canvas(
            Modifier.fillMaxSize().pointerInput(stage) {
                detectTapGestures { at ->
                    val now = stage.table
                    if (!stage.waiting || !now.current.person) {
                        stage.hurry = true
                    } else if (now.next == Next.CHOOSE && now.ludo != null) {
                        val near = now.options.minByOrNull { stage.poses[now.turn][it].let { p -> hypot(frame + p.x * u - at.x, frame + (p.y - .25f) * u - at.y) } }
                        if (near != null) {
                            val p = stage.poses[now.turn][near]
                            if (hypot(frame + p.x * u - at.x, frame + (p.y - .25f) * u - at.y) < maxOf(u * 2.1f, 40.dp.toPx())) stage.ask(Act.Choose(near))
                        }
                    }
                }
            },
        ) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(u * .2f, u * .16f), pulse.value * u * .36f)
            for (p in ends) {
                val c = Offset(frame + p.x * u, frame + p.y * u)
                drawCircle(Ink.sides[colours[table.turn]], u * .4f, c, alpha = .28f)
                drawCircle(Ink.sidesDeep[colours[table.turn]], u * .4f, c, style = Stroke(u * .1f, pathEffect = dash))
            }
        }
        val width = if (table.ludo != null) u * .84f else minOf(u * .66f, with(density) { 34.dp.toPx() })
        for (seat in stage.poses.indices) for (piece in stage.poses[seat].indices) {
            val open = seat == table.turn && piece in options
            PieceView(stage, stage.poses[seat][piece], colours[seat], width, frame, u, open, open && stage.tip == piece, pulse)
        }
        // For TalkBack and for switches: one node for each piece that may move.
        for (piece in options) {
            val pose = stage.poses[table.turn][piece]
            val label = stringResource(R.string.move_piece, piece + 1, table.ludo?.die ?: 0)
            val reach = 48.dp
            Box(
                Modifier.zIndex(200f).offset { IntOffset((frame + pose.x * u - reach.toPx() / 2).roundToInt(), (frame + (pose.y - .2f) * u - reach.toPx() / 2).roundToInt()) }
                    .size(reach).semantics {
                        contentDescription = label
                        role = Role.Button
                        onClick { stage.ask(Act.Choose(piece)); true }
                    },
            )
        }
        for (s in stage.showers) Canvas(Modifier.fillMaxSize().zIndex(300f)) {
            val c = Offset(frame + s.x * u, frame + s.y * u)
            repeat(18) { i ->
                val a = i * 20f + (i % 3) * 7f
                val far = (.6f + (i % 4) * .28f) * size.width * .2f * s.t
                val at = polar(c, far, a) + Offset(0f, size.width * .12f * s.t * s.t)
                val shade = when (i % 3) { 0 -> Ink.sides[s.side]; 1 -> Ink.Saffron; else -> Ink.Ivory }
                drawPath(petal(at, size.width * .045f, size.width * .024f, a + s.t * 260f), shade, alpha = (1f - s.t * s.t).coerceIn(0f, 1f))
            }
        }
    }
}

@Composable
private fun PieceView(stage: Stage, pose: Pose, colour: Int, width: Float, frame: Float, u: Float, open: Boolean, tip: Boolean, pulse: State<Float>) {
    val density = LocalDensity.current
    val w = with(density) { (width * 1.5f).toDp() }
    val h = with(density) { (width * 1.75f).toDp() }
    Spacer(
        Modifier.zIndex(pose.front)
            .offset { IntOffset((frame + pose.x * u - width * .75f).roundToInt(), (frame + (pose.y + .36f) * u - width * 1.6f).roundToInt()) }
            .size(w, h)
            .drawBehind {
                val foot = Offset(size.width / 2, width * 1.6f)
                val bounce = if (open) pulse.value else 0f
                rotate(pose.tilt, foot - Offset(0f, width * .6f)) {
                    pawn(
                        colour, foot, width * pose.grow, pose.lift + bounce * .14f, pose.squash,
                        ring = if (tip) Ink.Ivory else if (open) Ink.Soot.copy(alpha = .5f + bounce * .4f) else null,
                    )
                }
                if (tip) flower(Offset(size.width / 2, width * .02f), width * .3f, 8, Ink.Ivory, Ink.Vermilion)
            },
    )
}
