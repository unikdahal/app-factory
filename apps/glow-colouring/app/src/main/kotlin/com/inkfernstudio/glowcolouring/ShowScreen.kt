package com.inkfernstudio.glowcolouring

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.inkfernstudio.glowcolouring.logic.Act
import com.inkfernstudio.glowcolouring.logic.Light
import com.inkfernstudio.glowcolouring.logic.Page
import com.inkfernstudio.glowcolouring.logic.PageBook
import com.inkfernstudio.glowcolouring.logic.Strokes
import com.inkfernstudio.glowcolouring.logic.Tune
import com.inkfernstudio.glowcolouring.logic.Voice
import dev.factory.ui.ParentalGate
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

/** A picture to look at. It moves, and it can play itself as a tune in the order it was made. */
@Composable
fun ShowScreen(studio: Studio, fresh: Boolean) {
    val whole = remember { studio.picture }
    val page = remember { studio.page }
    val entry = remember { studio.shelf.entries.find { it.id == whole.id } }
    val feel = LocalFeel.current
    val time = LocalTime.current
    val beats = remember { Tune.of(whole) }
    var shown by remember { mutableStateOf(whole) }
    var playing by remember { mutableStateOf(page == null && !feel.calm) }
    var gate by remember { mutableStateOf(false) }
    val awake = remember { Animatable(0f) }
    val live = remember { mutableStateListOf<Live>() }
    val tick = remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val insets = WindowInsets.safeDrawing
    val density = LocalDensity.current
    val way = LocalLayoutDirection.current
    val shareTitle = stringResource(R.string.share)

    LaunchedEffect(playing) {
        if (playing) {
            awake.snapTo(0f)
            shown = whole.copy(marks = emptyList())
            delay(350)
            beats.forEachIndexed { i, beat ->
                feel.chimes?.play(beat.note, Voice.Kind.PLUCK)
                if (beat.mark.act == Act.STROKE && !feel.calm) {
                    // The line grows as it did under the finger.
                    val spots = beat.mark.spots
                    val steps = (beat.length / 32).coerceIn(1, 60)
                    val line = Live(beat.mark, spots.take(1).toMutableList())
                    live += line
                    for (step in 1..steps) {
                        delay((beat.length / steps).toLong())
                        val part = Strokes.part(spots, step / steps.toFloat())
                        line.spots.clear()
                        line.spots += part
                        tick.intValue++
                    }
                } else {
                    delay(beat.length.toLong())
                }
                shown = whole.copy(marks = beats.take(i + 1).map { it.mark })
            }
            delay(400)
            shown = whole
            playing = false
        } else if (page != null) {
            shown = whole
            delay(250)
            if (!feel.calm) awake.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(tint(Night.PAGE))) {
        val size = IntSize(constraints.maxWidth, constraints.maxHeight)
        val wide = maxWidth > maxHeight
        val top = insets.getTop(density)
        val left = insets.getLeft(density, way)
        val right = insets.getRight(density, way)
        val title = page?.let { pageName(it) } ?: stringResource(R.string.my_drawing)
        val frame = remember(size, top, left, right) {
            with(density) {
                if (wide) {
                    Frame.fit(left + 220.dp.toPx(), top.toFloat(), size.width - right - 8.dp.toPx(), size.height - 26.dp.toPx())
                } else {
                    Frame.fit(0f, top + (if (page == null) 150.dp else 176.dp).toPx(), size.width.toFloat(), size.height - 48.dp.toPx())
                }
            }
        }
        if (page == null) NightScene(Modifier.fillMaxSize(), hills = 0f) {}
        GlassView(
            page, shown, size, frame, time,
            Modifier.fillMaxSize().semantics { contentDescription = title },
            live = live, tick = tick, awake = awake.asState(),
            onPainted = { count -> live.removeAll { line -> beats.take(count).any { it.mark === line.mark } } },
        )
        if (!playing && !feel.calm) Fireflies()
        val lamps = @Composable {
            GlassLamp(Sign.TUNE, stringResource(if (playing) R.string.stop else R.string.play_tune), on = playing, light = Light.LIME) {
                live.clear()
                playing = !playing
            }
            GlassLamp(Sign.BRUSH, stringResource(R.string.keep_going), light = Light.LAGOON) { studio.go(Route.Easel) }
            if (page != null) GlassLamp(Sign.AGAIN, stringResource(R.string.color_again), light = Light.ORCHID) { studio.again(page) }
            GlassLamp(Sign.SHARE, shareTitle, light = Light.HONEY) { gate = true }
            GlassLamp(Sign.TRASH, stringResource(R.string.take_down), light = Light.PETAL) {
                entry?.let {
                    studio.go(Route.Wall)
                    studio.remove(it)
                }
            }
        }
        if (wide) {
            Column(
                Modifier.align(Alignment.CenterStart).fillMaxHeight()
                    .padding(start = with(density) { left.toDp() } + 10.dp, top = with(density) { top.toDp() } + 4.dp, bottom = 26.dp),
                Arrangement.SpaceEvenly, Alignment.CenterHorizontally,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassLamp(Sign.BACK, stringResource(R.string.back)) { studio.back() }
                    NeonText(title, Light.HONEY, 13.dp, title = true)
                }
                if (page != null) Won(studio, page, fresh)
                FlowRow(Modifier.padding(0.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp), maxItemsInEachRow = 3) { lamps() }
            }
        } else {
            Column(
                Modifier.align(Alignment.TopCenter).fillMaxWidth()
                    .drawBehind { drawRect(Brush.verticalGradient(0f to tint(Night.DEEP, .8f), .8f to tint(Night.DEEP, .5f), 1f to Color.Transparent)) }
                    .padding(top = with(density) { top.toDp() } + 3.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
                    GlassLamp(Sign.BACK, stringResource(R.string.back)) { studio.back() }
                    NeonText(title, Light.HONEY, 20.dp, Modifier.align(Alignment.Center), title = true)
                }
                if (page != null) Won(studio, page, fresh)
                Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(12.dp)) { lamps() }
            }
        }
    }
    if (gate) {
        ParentalGate(
            onPassed = {
                gate = false
                studio.share(context, shareTitle)
            },
            onDismiss = { gate = false },
        )
    }
}

/** The stars of this world. The new one lands with a bounce. */
@Composable
private fun Won(studio: Studio, page: Page, fresh: Boolean) {
    val pages = remember(page) { PageBook.of(page.world) }
    val feel = LocalFeel.current
    val land = remember { Animatable(if (fresh && !feel.calm) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (land.value < 1f) {
            delay(500)
            feel.chimes?.play(Tune.scale(12), Voice.Kind.BELL)
            land.animateTo(1f, spring(.35f, Spring.StiffnessLow))
        }
    }
    val words = stringResource(R.string.world_progress, stringResource(page.world.title), studio.shelf.lit(page.world), pages.size)
    Row(Modifier.semantics(mergeDescendants = true) { contentDescription = words }, Arrangement.spacedBy(4.dp)) {
        for (each in pages) {
            val here = each.id == page.id
            Box(
                Modifier.graphicsLayer {
                    if (here) {
                        val size = 1 + 3f * (1 - land.value)
                        scaleX = size
                        scaleY = size
                        rotationZ = 160 * (1 - land.value)
                        translationY = 220.dp.toPx() * (1 - land.value)
                        alpha = (land.value * 3).coerceIn(0f, 1f)
                    }
                },
            ) { StarLight(each.id in studio.shelf.stars, page.world.light, 24.dp) }
        }
    }
}

/** Small lights that rise past a finished picture. */
@Composable
private fun BoxScope.Fireflies() {
    val time = LocalTime.current
    val flies = remember {
        val random = Random(11)
        List(22) { floatArrayOf(random.nextFloat(), random.nextFloat(), .04f + random.nextFloat() * .06f, random.nextFloat() * 6.3f, 2f + random.nextFloat() * 2.4f) }
    }
    Canvas(Modifier.matchParentSize()) {
        val now = time.value
        for (fly in flies) {
            val y = 1 - (fly[1] + now * fly[2]) % 1f
            val at = Offset((fly[0] + .03f * sin(now * .8f + fly[3])) * size.width, y * size.height)
            val glow = (.35f + .65f * sin(now * 1.7f + fly[3])).coerceIn(0f, 1f) * (4 * y * (1 - y)).coerceAtMost(1f)
            val r = fly[4].dp.toPx()
            drawCircle(Brush.radialGradient(listOf(tint(Light.LEMON.rgb, .55f * glow), tint(Light.LEMON.rgb, .16f * glow), Color.Transparent), at, r * 4.4f), r * 4.4f, at)
            drawCircle(tint(0xFFFDE0, .95f * glow), r, at)
        }
    }
}
