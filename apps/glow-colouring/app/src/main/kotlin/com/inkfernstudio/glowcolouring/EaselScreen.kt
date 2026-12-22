package com.inkfernstudio.glowcolouring

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush as Shine
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.inkfernstudio.glowcolouring.logic.Act
import com.inkfernstudio.glowcolouring.logic.Brush
import com.inkfernstudio.glowcolouring.logic.Ink
import com.inkfernstudio.glowcolouring.logic.Light
import com.inkfernstudio.glowcolouring.logic.Mark
import com.inkfernstudio.glowcolouring.logic.Mirror
import com.inkfernstudio.glowcolouring.logic.Nib
import com.inkfernstudio.glowcolouring.logic.Page
import com.inkfernstudio.glowcolouring.logic.Picture
import com.inkfernstudio.glowcolouring.logic.Shape
import com.inkfernstudio.glowcolouring.logic.Spot
import com.inkfernstudio.glowcolouring.logic.Strokes
import com.inkfernstudio.glowcolouring.logic.Tune
import com.inkfernstudio.glowcolouring.logic.Voice
import com.inkfernstudio.glowcolouring.logic.Weave
import com.inkfernstudio.glowcolouring.logic.oval
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Tool { FILL, BRUSH, DARK }

private enum class Tray { WEAVES, BRUSHES, SIZES, MIRRORS }

/** A burst of light where a finger lit something. */
private class Spark(val at: Offset, val rgb: Int, val size: Float) {
    var age by mutableFloatStateOf(0f)
}

/** What the child is working with right now. */
private class Hand(start: Tool) {
    var tool by mutableStateOf(start)
    var weave by mutableStateOf(Weave.PLAIN)
    var tray by mutableStateOf<Tray?>(null)
    val live = mutableStateListOf<Live>()
    val lifted = ArrayList<Live>()
    val moved = mutableIntStateOf(0)
    val sparks = mutableStateListOf<Spark>()
}

@Composable
fun EaselScreen(studio: Studio) {
    // Kept while this screen fades out, when the studio may already hold another picture.
    val id = remember { studio.picture.id }
    var kept by remember { mutableStateOf(studio.picture) }
    if (studio.picture.id == id) kept = studio.picture
    val picture = kept
    val page = remember { studio.page }
    val hand = remember { Hand(if (page == null) Tool.BRUSH else Tool.FILL) }
    val insets = WindowInsets.safeDrawing
    val density = LocalDensity.current
    val way = LocalLayoutDirection.current
    BoxWithConstraints(Modifier.fillMaxSize().background(tint(Night.PAGE))) {
        val size = IntSize(constraints.maxWidth, constraints.maxHeight)
        val wide = maxWidth > maxHeight
        val top = insets.getTop(density)
        val bottom = maxOf(insets.getBottom(density), with(density) { FOOT.roundToPx() })
        val left = insets.getLeft(density, way)
        val right = insets.getRight(density, way)
        val frame = remember(size, top, bottom, left, right) {
            with(density) {
                if (wide) {
                    Frame.fit(left + 136.dp.toPx(), top + 4.dp.toPx(), size.width - right - 142.dp.toPx(), size.height - bottom - 4.dp.toPx())
                } else {
                    // The same room at the top with and without a camera hole, so that the page never moves under a finger.
                    Frame.fit(0f, maxOf(top.toFloat(), 40.dp.toPx()) + 62.dp.toPx(), size.width.toFloat(), size.height - bottom - PANEL.toPx())
                }
            }
        }
        Paper(studio, picture, page, hand, size, frame)
        if (picture.marks.isEmpty() && picture.undone.isEmpty()) Start(page, frame, first = studio.shelf.stars.isEmpty())
        Sparks(hand)
        if (wide) WideTools(studio, picture, page, hand) else TallTools(studio, picture, page, hand)
    }
}

private val PANEL = 168.dp

/** Room below the tools, where a swipe goes home. */
private val FOOT = 20.dp

@Composable
private fun Paper(studio: Studio, picture: Picture, page: Page?, hand: Hand, size: IntSize, frame: Frame) {
    val touch = rememberTouch()
    val feel = LocalFeel.current
    val scope = rememberCoroutineScope()
    val time = LocalTime.current
    val id = picture.id

    // The studio's own copy, because two fingers can lift within one frame.
    fun now() = studio.picture

    fun burst(at: Offset, rgb: Int, big: Float) {
        if (feel.calm) return
        val spark = Spark(at, rgb, big)
        hand.sparks += spark
        scope.launch {
            animate(0f, 1f, animationSpec = tween(620)) { value, _ -> spark.age = value }
            hand.sparks -= spark
        }
    }

    fun finished() {
        scope.launch {
            for (step in listOf(5, 7, 9, 10)) {
                feel.chimes?.play(Tune.scale(step), Voice.Kind.BELL, .8f)
                delay(150)
            }
            delay(500)
            if (studio.route == Route.Easel) studio.finish(fresh = true)
        }
    }

    fun fill(region: Int, at: Spot) {
        if (now().id != id) return
        val light = Light.entries[studio.shelf.light]
        val next = now().fill(region, light.ordinal, hand.weave, at.x.toInt(), at.y.toInt(), System.currentTimeMillis())
        touch(light.note, Voice.Kind.PLUCK)
        burst(frame.toScreen(at), light.rgb, 1f)
        if (studio.change(next)) finished()
    }

    val name = page?.let { pageName(it) }
    val describe = if (name != null) stringResource(R.string.page_state, name, picture.lit.size, page.regions.size) else stringResource(R.string.drawing_state, picture.visible.size)
    val nextPart = stringResource(R.string.light_next)

    if (page == null) {
        NightScene(Modifier.fillMaxSize(), hills = 0f) {}
    }
    GlassView(
        page, picture, size, frame, time,
        Modifier.fillMaxSize()
            // A line that starts at the edge is a line, not a way back.
            .systemGestureExclusion()
            .semantics {
                contentDescription = describe
                if (page != null) {
                    customActions = listOf(
                        CustomAccessibilityAction(nextPart) {
                            val region = page.regions.map { it.region }.firstOrNull { it !in now().lit }
                            if (region != null) fill(region, page.regions[region].outline.box.middle)
                            region != null
                        },
                    )
                }
            }
            .pointerInput(frame, id) {
                val fingers = HashMap<PointerId, Live>()
                val sung = HashMap<PointerId, Float>()

                fun lift(finger: PointerId) {
                    val line = fingers.remove(finger) ?: return
                    sung.remove(finger)
                    if (now().id != id) return
                    hand.lifted += line
                    val spots = Strokes.thin(line.spots)
                    val mark = line.mark.copy(path = Mark.pack(spots))
                    if (studio.change(now().add(mark, System.currentTimeMillis()))) finished()
                }

                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        for (change in event.changes) {
                            val at = frame.toPage(change.position)
                            if (change.changedToDown() && !change.isConsumed) {
                                hand.tray = null
                                val region = page?.touched(at.x, at.y) ?: -1
                                if (hand.tool == Tool.FILL && page != null) {
                                    fill(region, at)
                                } else {
                                    val shelf = studio.shelf
                                    val dark = hand.tool == Tool.DARK
                                    val mark = Mark(
                                        Act.STROKE, shelf.light, region,
                                        brush = if (dark) Brush.DARK else shelf.brush,
                                        nib = shelf.nib,
                                        mirror = if (page == null) shelf.mirror else Mirror.ONE,
                                        seed = (now().marks.size + 1) * 7919,
                                        x = at.x.toInt(), y = at.y.toInt(),
                                    )
                                    val line = Live(mark, arrayListOf(at))
                                    fingers[change.id] = line
                                    sung[change.id] = 0f
                                    hand.live += line
                                    hand.moved.intValue++
                                    if (!dark) touch(Light.entries[shelf.light].note, Voice.Kind.HUSH)
                                }
                                change.consume()
                            } else if (change.changedToUp()) {
                                lift(change.id)
                                change.consume()
                            } else if (change.pressed) {
                                val line = fingers[change.id] ?: continue
                                for (past in change.historical) line.add(frame.toPage(past.position))
                                val before = line.spots.last()
                                line.add(at)
                                val far = (sung[change.id] ?: 0f) + hypot(at.x - before.x, at.y - before.y)
                                if (far > 110 && line.mark.brush != Brush.DARK) {
                                    sung[change.id] = 0f
                                    if (studio.shelf.wishes.humming) {
                                        feel.chimes?.play(Tune.scale(((1000 - at.y) / 1000 * 15).toInt().coerceIn(0, 15)), Voice.Kind.HUSH, .7f)
                                    }
                                } else {
                                    sung[change.id] = far
                                }
                                hand.moved.intValue++
                                change.consume()
                            }
                        }
                    }
                }
            },
        live = hand.live,
        tick = hand.moved,
        onPainted = { count ->
            // The page has the line now, so the one under the finger can go.
            if (count == now().marks.size && hand.lifted.isNotEmpty()) {
                hand.live.removeAll(hand.lifted)
                hand.lifted.clear()
            }
        },
    )
}

private fun Live.add(spot: Spot) {
    val last = spots.last()
    if (hypot(spot.x - last.x, spot.y - last.y) >= 4f) spots += spot
}

/** Where to begin: the moth waits next to the largest shape, or in the middle of an empty page. */
@Composable
private fun BoxScope.Start(page: Page?, frame: Frame, first: Boolean) {
    if (page != null && !first) return
    val time = LocalTime.current
    val density = LocalDensity.current
    val spot = remember(page) {
        if (page == null) return@remember Spot(500f, 480f)
        page.start
    }
    val at = frame.toScreen(spot)
    if (page != null) {
        Canvas(Modifier.fillMaxSize()) {
            val beat = (time.value * .7f) % 1f
            val r = 24.dp.toPx() + 22.dp.toPx() * beat
            drawCircle(tint(Light.HONEY.rgb, .95f), 22.dp.toPx(), at, style = Stroke(4.dp.toPx()))
            drawCircle(tint(Light.HONEY.rgb, .7f * (1 - beat)), r, at, style = Stroke(3.dp.toPx()))
        }
    }
    val side = 92.dp
    with(density) {
        val x = if (page == null) at.x - side.toPx() / 2 else (at.x + 30.dp.toPx()).coerceAtMost(at.x * 2)
        val y = if (page == null) at.y - side.toPx() * 1.2f else at.y + 6.dp.toPx()
        Moth(side, Modifier.offset { IntOffset(x.toInt(), y.toInt()) })
    }
    if (page == null) {
        Box(Modifier.offset { IntOffset(0, (at.y + 4.dp.toPx()).toInt()) }.fillMaxWidth(), Alignment.Center) {
            NeonText(stringResource(R.string.draw_here), Light.HONEY, 22.dp)
        }
    }
}

@Composable
private fun Sparks(hand: Hand) {
    Canvas(Modifier.fillMaxSize()) {
        for (spark in hand.sparks) {
            val left = 1 - spark.age
            val reach = 92.dp.toPx() * spark.size * (1 - left * left * left)
            drawCircle(Shine.radialGradient(listOf(tint(spark.rgb, .5f * left), Color.Transparent), spark.at, reach + 1), reach + 1, spark.at)
            repeat(12) { i ->
                val angle = i * .5236f + (i % 3) * .13f
                val far = reach * (if (i % 2 == 0) 1f else .68f)
                val at = spark.at + Offset(cos(angle) * far, sin(angle) * far + 26.dp.toPx() * spark.age * spark.age)
                drawCircle(tint(mix(spark.rgb, Night.WHITE, .55f), left), (if (i % 2 == 0) 4.2f else 2.8f).dp.toPx() * left, at)
            }
        }
    }
}

@Composable
private fun BoxScope.TallTools(studio: Studio, picture: Picture, page: Page?, hand: Hand) {
    val density = LocalDensity.current
    val insets = WindowInsets.safeDrawing
    val top = with(density) { insets.getTop(this).toDp() }
    val bottom = with(density) { insets.getBottom(this).toDp() }.coerceAtLeast(FOOT)
    Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = top + 3.dp), Arrangement.SpaceBetween) {
        HomeLamp(studio)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { UndoLamps(studio, picture, hand) }
        DoneLamp(studio, picture, page)
    }
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
        TrayRow(studio, hand)
        Column(
            Modifier.fillMaxWidth()
                .drawBehind { drawRect(Shine.verticalGradient(0f to Color.Transparent, .16f to tint(Night.DEEP, .82f), 1f to tint(Night.DEEP, .96f))) }
                .padding(bottom = bottom),
        ) {
            LanternString(studio, hand)
            Row(Modifier.fillMaxWidth().height(68.dp).padding(horizontal = 12.dp), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                ToolLamps(studio, picture, page, hand)
            }
        }
    }
}

@Composable
private fun BoxScope.WideTools(studio: Studio, picture: Picture, page: Page?, hand: Hand) {
    val density = LocalDensity.current
    val way = LocalLayoutDirection.current
    val insets = WindowInsets.safeDrawing
    val edge = with(density) {
        PaddingValues(insets.getLeft(this, way).toDp() + 6.dp, insets.getTop(this).toDp() + 4.dp, insets.getRight(this, way).toDp() + 4.dp, insets.getBottom(this).toDp() + 4.dp)
    }
    Row(Modifier.align(Alignment.CenterStart).fillMaxHeight().padding(edge), Arrangement.spacedBy(8.dp)) {
        Column(Modifier.fillMaxHeight(), Arrangement.SpaceBetween) {
            HomeLamp(studio)
            UndoLamps(studio, picture, hand)
            DoneLamp(studio, picture, page)
        }
        Column(Modifier.fillMaxHeight(), Arrangement.SpaceBetween) { ToolLamps(studio, picture, page, hand) }
    }
    LazyVerticalGrid(
        GridCells.Fixed(2),
        Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(136.dp + with(density) { insets.getRight(this, way).toDp() }).padding(end = with(density) { insets.getRight(this, way).toDp() }),
        state = rememberLazyGridState((studio.shelf.light - 4).coerceAtLeast(0)),
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        items(Light.entries) { light -> OneLantern(studio, hand, light, Modifier.height(84.dp)) }
    }
    Box(Modifier.align(Alignment.BottomCenter).padding(bottom = with(density) { insets.getBottom(this).toDp() } + 6.dp, start = 140.dp, end = 140.dp)) { TrayRow(studio, hand) }
}

@Composable
private fun HomeLamp(studio: Studio) = GlassLamp(Sign.BACK, stringResource(R.string.back), light = Light.LAGOON) { studio.back() }

@Composable
private fun UndoLamps(studio: Studio, picture: Picture, hand: Hand) {
    GlassLamp(Sign.UNDO, stringResource(R.string.undo), enabled = picture.canUndo) {
        hand.tray = null
        studio.change(picture.undo(System.currentTimeMillis()))
    }
    GlassLamp(Sign.REDO, stringResource(R.string.redo), enabled = picture.canRedo, light = Light.SKY) {
        hand.tray = null
        studio.change(picture.redo(System.currentTimeMillis()))
    }
}

/** Always there, because a picture is ready whenever a child says so. */
@Composable
private fun DoneLamp(studio: Studio, picture: Picture, page: Page?) {
    GlassLamp(Sign.STAR, stringResource(R.string.done), on = page != null && picture.finished(page), enabled = !picture.blank, light = Light.HONEY) { studio.finish(fresh = false) }
}

@Composable
private fun ToolLamps(studio: Studio, picture: Picture, page: Page?, hand: Hand) {
    val light = Light.entries[studio.shelf.light]

    fun toggle(tray: Tray) {
        hand.tray = if (hand.tray == tray) null else tray
    }
    if (page != null) {
        GlassLamp(Sign.FILL, stringResource(R.string.tool_fill), on = hand.tool == Tool.FILL, light = light) {
            if (hand.tool == Tool.FILL) toggle(Tray.WEAVES) else hand.tray = Tray.WEAVES
            hand.tool = Tool.FILL
        }
    }
    GlassLamp(Sign.BRUSH, stringResource(R.string.tool_brush), on = hand.tool == Tool.BRUSH, light = light) {
        if (hand.tool == Tool.BRUSH) toggle(Tray.BRUSHES) else hand.tray = Tray.BRUSHES
        hand.tool = Tool.BRUSH
    }
    if (page == null) {
        GlassLamp(Sign.MIRROR, stringResource(R.string.tool_mirror), on = studio.shelf.mirror != Mirror.ONE, light = Light.ORCHID) { toggle(Tray.MIRRORS) }
    }
    GlassLamp(Sign.SIZE, stringResource(R.string.tool_size), on = hand.tray == Tray.SIZES, light = Light.MINT) { toggle(Tray.SIZES) }
    GlassLamp(Sign.DARK, stringResource(R.string.tool_dark), on = hand.tool == Tool.DARK, light = Light.BLUE) {
        hand.tray = null
        hand.tool = Tool.DARK
    }
    GlassLamp(Sign.CLEAR, stringResource(R.string.tool_clear), enabled = !picture.blank, light = Light.PETAL) {
        hand.tray = null
        studio.change(picture.clear(System.currentTimeMillis()))
    }
}

/** Sixteen lanterns on a rope. */
@Composable
private fun LanternString(studio: Studio, hand: Hand) {
    val state = rememberLazyListState((studio.shelf.light - 2).coerceAtLeast(0))
    Box(
        Modifier.fillMaxWidth().height(100.dp).padding(top = 6.dp)
            .drawBehind { rope(Offset(-4f, 2.dp.toPx()), Offset(size.width + 4f, 2.dp.toPx()), 3.dp.toPx()) },
    ) {
        LazyRow(Modifier.fillMaxSize(), state, PaddingValues(horizontal = 8.dp)) {
            items(Light.entries) { light -> OneLantern(studio, hand, light, Modifier.width(62.dp).fillMaxHeight()) }
        }
    }
}

@Composable
private fun OneLantern(studio: Studio, hand: Hand, light: Light, modifier: Modifier) {
    PaperLantern(light, studio.shelf.light == light.ordinal, stringResource(light.title), modifier) {
        studio.tools { copy(light = light.ordinal) }
        // A colour in the hand means that the child wants to colour, not to rub out.
        if (hand.tool == Tool.DARK) hand.tool = Tool.BRUSH
    }
}

private val Light.title: Int
    get() = when (this) {
        Light.EMBER -> R.string.light_red
        Light.CORAL -> R.string.light_coral
        Light.TANGERINE -> R.string.light_orange
        Light.HONEY -> R.string.light_gold
        Light.LEMON -> R.string.light_yellow
        Light.LIME -> R.string.light_lime
        Light.LEAF -> R.string.light_green
        Light.MINT -> R.string.light_mint
        Light.LAGOON -> R.string.light_turquoise
        Light.SKY -> R.string.light_sky
        Light.BLUE -> R.string.light_blue
        Light.VIOLET -> R.string.light_violet
        Light.ORCHID -> R.string.light_purple
        Light.ROSE -> R.string.light_pink
        Light.PETAL -> R.string.light_rose
        Light.MOON -> R.string.light_white
    }

/** What a tool can do, shown and not told: each choice is painted with the real thing. */
@Composable
private fun TrayRow(studio: Studio, hand: Hand) {
    val shelf = studio.shelf
    // Stays the same while it slides away.
    var last by remember { mutableStateOf(Tray.WEAVES) }
    hand.tray?.let { last = it }
    AnimatedVisibility(hand.tray != null, enter = slideInVertically { it / 2 } + fadeIn(), exit = slideOutVertically { it / 2 } + fadeOut()) {
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
                .drawBehind { pane(Light.BLUE, 28.dp.toPx()) }.padding(8.dp),
            Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(6.dp),
            // Seven brushes look better as four and three than as six and one.
            maxItemsInEachRow = if (last == Tray.BRUSHES) 4 else 6,
        ) {
            when (last) {
                Tray.WEAVES -> for (weave in Weave.entries) {
                    Choice(stringResource(weave.title), hand.weave == weave, "w$weave${shelf.light}", { weave(it, weave, shelf.light) }) {
                        hand.weave = weave
                        hand.tray = null
                    }
                }
                Tray.BRUSHES -> for (brush in Brush.entries.filter { it != Brush.DARK }) {
                    Choice(stringResource(brush.title), shelf.brush == brush, "b$brush${shelf.light}", { brush(it, brush, shelf.light) }) {
                        studio.tools { copy(brush = brush) }
                        hand.tray = null
                    }
                }
                Tray.SIZES -> for (nib in Nib.entries) {
                    Choice(stringResource(nib.title), shelf.nib == nib, "n$nib${shelf.light}", { nib(it, nib, shelf.light) }) {
                        studio.tools { copy(nib = nib) }
                        hand.tray = null
                    }
                }
                Tray.MIRRORS -> for (mirror in Mirror.entries) {
                    Choice(if (mirror == Mirror.ONE) stringResource(R.string.mirror_off) else stringResource(R.string.mirror_parts, mirror.parts), shelf.mirror == mirror, "m$mirror${shelf.light}", { mirror(it, mirror, shelf.light) }) {
                        studio.tools { copy(mirror = mirror) }
                        if (hand.tool == Tool.DARK) hand.tool = Tool.BRUSH
                        hand.tray = null
                    }
                }
            }
        }
    }
}

private val Weave.title: Int
    get() = when (this) {
        Weave.PLAIN -> R.string.weave_plain
        Weave.RAINBOW -> R.string.weave_rainbow
        Weave.DOTS -> R.string.weave_dots
        Weave.STRIPES -> R.string.weave_stripes
        Weave.STARS -> R.string.weave_stars
        Weave.WAVES -> R.string.weave_waves
    }

private val Brush.title: Int
    get() = when (this) {
        Brush.GLOW -> R.string.brush_glow
        Brush.RAINBOW -> R.string.brush_rainbow
        Brush.FAIRY -> R.string.brush_lights
        Brush.STARDUST -> R.string.brush_glitter
        Brush.STARS -> R.string.brush_stars
        Brush.HEARTS -> R.string.brush_hearts
        Brush.BUBBLES -> R.string.brush_bubbles
        Brush.DARK -> R.string.tool_dark
    }

private val Nib.title: Int
    get() = when (this) {
        Nib.SMALL -> R.string.size_small
        Nib.MIDDLE -> R.string.size_middle
        Nib.LARGE -> R.string.size_large
    }

@Composable
private fun Choice(label: String, chosen: Boolean, key: String, paint: (Int) -> Bitmap, onClick: () -> Unit) {
    val side: Dp = 56.dp
    val px = with(LocalDensity.current) { side.roundToPx() }
    val image by produceState<ImageBitmap?>(null, key) { value = withContext(Dispatchers.Default) { paint(px).asImageBitmap() } }
    Box(
        Modifier.size(side).lamp(label, Light.LIME.note, chosen, onClick = onClick)
            .background(tint(Night.PAGE), RoundedCornerShape(18.dp))
            .drawBehind {
                val round = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx())
                if (chosen) drawRoundRect(tint(Light.HONEY.rgb, .35f), cornerRadius = round, style = Stroke(9.dp.toPx()))
                drawRoundRect(if (chosen) tint(Light.HONEY.rgb) else tint(Night.MOON, .5f), cornerRadius = round, style = Stroke((if (chosen) 3 else 1).dp.toPx()))
            },
        Alignment.Center,
    ) { image?.let { Image(it, null, Modifier.fillMaxSize()) } }
}

private fun sample(size: Int, zoom: Float = 1f, draw: (android.graphics.Canvas) -> Unit): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.scale(size / 1000f * zoom, size / 1000f * zoom)
    draw(canvas)
    return bitmap
}

private fun weave(size: Int, weave: Weave, light: Int) = sample(size, 3.4f) {
    Glow.group(it, listOf(Shape(Ink.REGION, oval(147f, 147f, 100f), 0)), listOf(Mark(Act.FILL, light, 0, weave)))
}

private fun line(brush: Brush, nib: Nib, mirror: Mirror, light: Int, spots: List<Spot>) =
    Mark(Act.STROKE, light, brush = brush, nib = nib, mirror = mirror, path = Mark.pack(spots), seed = 5)

private fun brush(size: Int, brush: Brush, light: Int) = sample(size, 3.4f) {
    val wave = (0..14).map { i -> Spot(58f + i * 12.8f, 147f + 52f * sin(i * .45f)) }
    val mark = line(brush, Nib.SMALL, Mirror.ONE, light, wave)
    Glow.stroke(it, mark.spots, mark, onPage = true)
}

private fun nib(size: Int, nib: Nib, light: Int) = sample(size, 3.4f) {
    val mark = line(Brush.GLOW, nib, Mirror.ONE, light, listOf(Spot(147f, 147f)))
    Glow.stroke(it, mark.spots, mark, onPage = true)
}

private fun mirror(size: Int, mirror: Mirror, light: Int) = sample(size) {
    val leaf = (0..8).map { i -> Spot(545f + 130f * sin(i * .39f), 420f - i * 40f) }
    val mark = line(Brush.GLOW, Nib.LARGE, mirror, light, leaf)
    Glow.stroke(it, mark.spots, mark, onPage = false)
}
