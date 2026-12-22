package com.inkfernstudio.glowcolouring

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import com.inkfernstudio.glowcolouring.logic.Act
import com.inkfernstudio.glowcolouring.logic.Brush as Pen
import com.inkfernstudio.glowcolouring.logic.Light
import com.inkfernstudio.glowcolouring.logic.Mark
import com.inkfernstudio.glowcolouring.logic.Mirror
import com.inkfernstudio.glowcolouring.logic.Nib
import com.inkfernstudio.glowcolouring.logic.PageBook
import com.inkfernstudio.glowcolouring.logic.Props
import com.inkfernstudio.glowcolouring.logic.Spot
import com.inkfernstudio.glowcolouring.logic.World
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val World.light: Light
    get() = when (this) {
        World.ANIMALS -> Light.TANGERINE
        World.VEHICLES -> Light.LAGOON
        World.SPACE -> Light.VIOLET
        World.GARDEN -> Light.LEAF
    }

val World.title: Int
    get() = when (this) {
        World.ANIMALS -> R.string.world_animals
        World.VEHICLES -> R.string.world_vehicles
        World.SPACE -> R.string.world_space
        World.GARDEN -> R.string.world_garden
    }

@Composable
fun HomeScreen(studio: Studio) {
    NightScene(Modifier.fillMaxSize(), hills = .15f) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding(), Alignment.TopCenter) {
            if (maxWidth > maxHeight) Wide(studio, maxWidth, maxHeight) else Tall(studio, maxWidth, maxHeight)
        }
    }
}

@Composable
private fun Tall(studio: Studio, width: Dp, height: Dp) {
    val column = width.coerceAtMost(620.dp)
    // Everything is measured from the room there is, so that small phones and tablets get the same picture.
    val unit = (height / 100).coerceAtMost(column / 52)
    // Larger words need more of the height, so the panes give some up.
    val pane = if (LocalDensity.current.fontScale > 1.15f) unit * 20.8f else unit * 22.4f
    Column(Modifier.widthIn(max = 620.dp).fillMaxSize().padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        Box(Modifier.fillMaxWidth()) {
            NameSign(unit * 2.55f, Modifier.align(Alignment.Center))
            Moth(unit * 10f, Modifier.align(Alignment.CenterEnd).offset(x = 6.dp, y = unit * 2.4f))
            Speaker(studio, Modifier.align(Alignment.TopStart))
        }
        DrawTile(studio, Modifier.fillMaxWidth().height(unit * 16.5f))
        for (pair in World.entries.chunked(2)) {
            Row(Modifier.fillMaxWidth().height(pane), Arrangement.spacedBy(14.dp)) {
                for (world in pair) WorldTile(studio, world, Modifier.weight(1f).fillMaxHeight())
            }
        }
        Row(Modifier.fillMaxWidth().height(unit * 13.5f), Arrangement.SpaceBetween, Alignment.Bottom) {
            WallHouse(studio, unit * 13.5f)
            GoOn(studio, unit * 11.5f)
            GlassLamp(Sign.GROWN_UP, stringResource(R.string.grown_ups), light = Light.HONEY) { studio.go(Route.GrownUps) }
        }
    }
}

@Composable
private fun Wide(studio: Studio, width: Dp, height: Dp) {
    val unit = (height / 50).coerceAtMost(width / 90)
    Row(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 4.dp), Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1.05f).fillMaxHeight(), Arrangement.SpaceBetween, Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth()) {
                NameSign(unit * 2.3f, Modifier.align(Alignment.Center))
                Speaker(studio, Modifier.align(Alignment.TopStart))
                Moth(unit * 9f, Modifier.align(Alignment.CenterEnd))
            }
            DrawTile(studio, Modifier.fillMaxWidth().height(unit * 19f))
            Row(Modifier.fillMaxWidth().height(unit * 13f), Arrangement.SpaceBetween, Alignment.Bottom) {
                WallHouse(studio, unit * 13f)
                GoOn(studio, unit * 11.5f)
                GlassLamp(Sign.GROWN_UP, stringResource(R.string.grown_ups), light = Light.HONEY) { studio.go(Route.GrownUps) }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(10.dp)) {
            for (pair in World.entries.chunked(2)) {
                Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(12.dp)) {
                    for (world in pair) WorldTile(studio, world, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

/** The name of the app as a neon sign. */
@Composable
private fun NameSign(size: Dp, modifier: Modifier) {
    val name = stringResource(R.string.app_name)
    val words = name.split(" ", limit = 2)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        NeonText(words[0], Light.HONEY, size * 1.12f, title = true)
        if (words.size > 1) NeonText(words[1], Light.ROSE, size * 1.12f, Modifier.offset(y = -size * .75f))
    }
}

@Composable
private fun Speaker(studio: Studio, modifier: Modifier) {
    val on = studio.shelf.wishes.sound
    GlassLamp(if (on) Sign.SOUND else Sign.QUIET, stringResource(if (on) R.string.sound_off else R.string.sound_on), modifier) {
        studio.wish { copy(sound = !sound) }
    }
}

/** A pane of coloured light around something to open. */
fun DrawScope.pane(light: Light, corner: Float, edge: Boolean = true) {
    val round = CornerRadius(corner)
    for ((grow, alpha) in listOf(9f to .05f, 6f to .08f, 3f to .15f)) {
        val by = grow.dp.toPx()
        drawRoundRect(tint(light.rgb, alpha), Offset(-by / 2, -by / 2), Size(size.width + by, size.height + by), CornerRadius(corner + by / 2), Stroke(by))
    }
    drawRoundRect(Brush.verticalGradient(listOf(tint(mix(light.rgb, Night.PAGE, .72f)), tint(mix(light.rgb, Night.PAGE, .88f)))), cornerRadius = round)
    if (edge) edge(light, corner)
}

private fun DrawScope.edge(light: Light, corner: Float) =
    drawRoundRect(tint(mix(light.rgb, Night.WHITE, .45f)), cornerRadius = CornerRadius(corner), style = Stroke(3.dp.toPx()))

/** A picture behind coloured glass: the light around it, the picture, and the frame over its edge. */
fun Modifier.framed(light: Light, corner: Dp): Modifier = drawWithContent {
    pane(light, corner.toPx(), edge = false)
    drawContent()
    edge(light, corner.toPx())
}.clip(RoundedCornerShape(corner))

@Composable
private fun DrawTile(studio: Studio, modifier: Modifier) {
    val time = LocalTime.current
    val feel = LocalFeel.current
    val px = with(LocalDensity.current) { 170.dp.roundToPx() }
    val art by produceState<ImageBitmap?>(null) { value = withContext(Dispatchers.Default) { rosette(px).asImageBitmap() } }
    Box(
        modifier
            .lamp(stringResource(R.string.draw), Light.MINT.note) { studio.draw() }
            .framed(Light.ROSE, 30.dp),
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).fillMaxHeight(), Alignment.Center) { NeonText(stringResource(R.string.draw), Light.LEMON, 30.dp) }
            Box(Modifier.fillMaxHeight().aspectRatio(1.25f), Alignment.Center) {
                art?.let {
                    Image(
                        it, null,
                        Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true).graphicsLayer {
                            scaleX = 1.34f
                            scaleY = 1.34f
                            rotationZ = if (feel.calm) 0f else time.value * 5f
                        },
                        contentScale = ContentScale.Fit,
                    )
                }
            }
        }
    }
}

/** What the mirrors can do, in one look. */
private fun rosette(size: Int): android.graphics.Bitmap {
    val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.scale(size / 1000f, size / 1000f)
    fun petal(from: Float, to: Float, bend: Float) = (0..16).map {
        val t = it / 16f
        val r = from + (to - from) * t
        val a = -1.57f + bend * sin(t * 3.14f)
        Spot(500 + r * cos(a), 500 + r * sin(a))
    }
    val marks = listOf(
        Mark(Act.STROKE, Light.ROSE.ordinal, brush = Pen.GLOW, nib = Nib.MIDDLE, mirror = Mirror.TWELVE, path = Mark.pack(petal(90f, 420f, .42f))),
        Mark(Act.STROKE, Light.LAGOON.ordinal, brush = Pen.GLOW, nib = Nib.SMALL, mirror = Mirror.TWELVE, path = Mark.pack(petal(60f, 300f, .26f))),
        Mark(Act.STROKE, Light.HONEY.ordinal, brush = Pen.STARS, nib = Nib.MIDDLE, mirror = Mirror.SIX, path = Mark.pack(listOf(Spot(500f, 60f))), seed = 4),
        Mark(Act.STROKE, Light.LEMON.ordinal, brush = Pen.GLOW, nib = Nib.LARGE, mirror = Mirror.ONE, path = Mark.pack(listOf(Spot(500f, 500f)))),
    )
    for (mark in marks) Glow.stroke(canvas, mark.spots, mark, onPage = false)
    return bitmap
}

@Composable
private fun WorldTile(studio: Studio, world: World, modifier: Modifier) {
    val title = stringResource(world.title)
    val lit = studio.shelf.lit(world)
    val stars = PageBook.of(world).size
    Box(
        modifier
            .lamp(stringResource(R.string.world_progress, title, lit, stars), world.light.note) { studio.go(Route.Book(world)) }
            .framed(world.light, 28.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val room = constraints
            val image by produceState<ImageBitmap?>(null, world, room) {
                value = withContext(Dispatchers.Default) { sample(world, room.maxWidth, room.maxHeight).asImageBitmap() }
            }
            image?.let { Image(it, null, Modifier.fillMaxSize()) }
        }
        // A shade at the foot, so that the name can always be read.
        Box(
            Modifier.fillMaxWidth().align(Alignment.BottomCenter).height(74.dp)
                .drawBehind { drawRect(Brush.verticalGradient(0f to Color.Transparent, .5f to tint(Night.DEEP, .62f), 1f to tint(Night.DEEP, .92f))) },
        )
        Column(Modifier.align(Alignment.BottomCenter), horizontalAlignment = Alignment.CenterHorizontally) {
            NeonText(title, world.light, 13.5.dp)
            StarRow(lit, stars, world.light, Modifier.padding(bottom = 9.dp).offset(y = (-5).dp))
        }
    }
}

/** The whole picture above the name of its world. Sky and ground run on to the edges. */
private fun sample(world: World, width: Int, height: Int): android.graphics.Bitmap {
    val page = Props.hero(world)
    val lights = Props.samples.getValue(page.id)
    val bitmap = android.graphics.Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val scale = minOf(height * .9f, width * 1f) / 1000
    canvas.translate((width - 1000 * scale) / 2, height * .01f)
    canvas.scale(scale, scale)
    for (group in groups(page)) Glow.group(canvas, group.shapes, Glow.sample(lights, group.region))
    return bitmap
}

/** One small star for each page. It's lit once the page has been finished. */
@Composable
fun StarRow(lit: Int, all: Int, light: Light, modifier: Modifier = Modifier, side: Dp = 13.dp) {
    Row(modifier, Arrangement.spacedBy(3.dp)) {
        repeat(all) { i -> StarLight(i < lit, light, side) }
    }
}

@Composable
fun StarLight(on: Boolean, light: Light, side: Dp) {
    val px = with(LocalDensity.current) { side.roundToPx() }.coerceAtLeast(4)
    val image = remember(on, light, px) {
        Painted.get("star$on$light", px, px) { canvas ->
            canvas.scale(px / 124f, px / 124f)
            canvas.translate(12f, 12f)
            val path = Sign.STAR.solid
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            if (on) {
                Glow.halo(canvas, path, Light.HONEY.rgb, 6f, .8f)
                paint.color = Light.HONEY.rgb.at(1f)
                canvas.drawPath(path, paint)
            }
            paint.style = android.graphics.Paint.Style.STROKE
            paint.strokeJoin = android.graphics.Paint.Join.ROUND
            paint.strokeWidth = 8f
            paint.color = (if (on) mix(Light.HONEY.rgb, Night.WHITE, .7f) else mix(light.rgb, Night.WHITE, .35f)).at(if (on) 1f else .75f)
            canvas.drawPath(path, paint)
        }
    }
    Image(image, null, Modifier.size(side))
}

/** The house on the hill. Its windows are the way to everything made so far. */
@Composable
private fun WallHouse(studio: Studio, side: Dp) {
    val px = with(LocalDensity.current) { side.roundToPx() }
    val house = rememberProp(Props.cottage, Props.cottageLights, px.coerceAtLeast(32))
    Box(Modifier.size(side).lamp(stringResource(R.string.my_pictures), Light.ORCHID.note) { studio.go(Route.Wall) }, Alignment.BottomCenter) {
        house?.let { Image(it, null, Modifier.fillMaxSize().offset(y = side * .06f)) }
    }
}

/** The newest picture that isn't finished yet, on a small easel. Without one, the fox waits there. */
@Composable
private fun GoOn(studio: Studio, side: Dp) {
    val shelf = studio.shelf
    val entry = remember(shelf.entries) { shelf.hung.firstOrNull { !it.done && it.page.isNotEmpty() } }
    val page = remember(entry) {
        entry?.let { PageBook.find(it.page) } ?: PageBook.all.firstOrNull { it.id !in shelf.stars } ?: PageBook.all.first()
    }
    val name = pageName(page)
    val label = if (entry == null) stringResource(R.string.start_page, name) else stringResource(R.string.go_on_page, name)
    Box(
        Modifier.size(side)
            .lamp(label, Light.LIME.note) { studio.color(page) }
            .drawBehind {
                val pen = 5.dp.toPx()
                val wood = tint(0x6E7FD6)
                drawLine(wood, Offset(size.width * .2f, size.height * .5f), Offset(size.width * .06f, size.height * 1.1f), pen, StrokeCap.Round)
                drawLine(wood, Offset(size.width * .8f, size.height * .5f), Offset(size.width * .94f, size.height * 1.1f), pen, StrokeCap.Round)
            }
            .framed(Light.LIME, 18.dp),
    ) {
        Thumb(studio, page, entry, side, Modifier.fillMaxSize())
    }
}
