package com.inkfernstudio.ludosnakes

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inkfernstudio.ludosnakes.logic.*
import kotlin.math.sin

private val STEP = 122.dp
private val SKY = 206.dp
private val FOOT = 54.dp

/** How far across the page level [n] stands. */
private fun across(n: Int): Float = .5f + .27f * sin(n * 1.22f)

/** The road up the hill: eighteen houses, each with its own rules and a lamp to light. */
@Composable
fun LevelsPage(app: App) {
    val house = app.house
    val names = stringArrayResource(R.array.face_names).toList() + stringResource(R.string.player_number, 1)
    val titles = stringArrayResource(R.array.level_names)
    val notes = stringArrayResource(R.array.level_notes)
    var chosen by rememberSaveable { mutableIntStateOf(house.nextStop ?: Road.STOPS.size) }
    val stop = Road.of(chosen)
    val l = look
    val light = remember(l.night) { Light(l.night) }
    val count = Road.STOPS.size
    val list = rememberLazyListState((count - chosen - 1).coerceAtLeast(0))

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight
        // Each level is a tile of its own, so only what can be seen is painted and kept.
        val road: @Composable (Modifier) -> Unit = { m ->
            LazyColumn(m, list) {
                item(key = "sky") { Picture(Modifier.fillMaxWidth().height(SKY), l.night) { hillside(light, 0.dp) } }
                items(count, key = { count - it }) { row ->
                    val n = count - row
                    BoxWithConstraints(Modifier.fillMaxWidth().height(STEP)) {
                        val w = maxWidth
                        Picture(Modifier.fillMaxSize(), l.night, n) { hillside(light, SKY + STEP * row) }
                        val lit = n in house.lamps
                        val open = house.opened(n)
                        val label = stringResource(if (lit) R.string.level_label_done else if (open) R.string.level_label_open else R.string.level_label_closed, n, titles[n - 1])
                        val feel = LocalFeel.current
                        Box(
                            Modifier.offset(x = w * across(n) - 62.dp).size(124.dp, STEP)
                                .clickable(role = Role.Button) { feel.tap(); chosen = n }.clearAndSetSemantics {
                                    contentDescription = label
                                    role = Role.Button
                                    selected = chosen == n
                                    onClick { chosen = n; true }
                                },
                        ) {
                            Picture(Modifier.fillMaxSize(), lit, open, chosen == n, l.night) {
                                val foot = Offset(size.width / 2, size.height * .84f)
                                if (chosen == n) drawOval(Ink.Saffron, Offset(foot.x - 54.dp.toPx(), foot.y - 13.dp.toPx()), androidx.compose.ui.geometry.Size(108.dp.toPx(), 32.dp.toPx()))
                                drawOval(light.hills[1].light(.12f), Offset(foot.x - 48.dp.toPx(), foot.y - 9.dp.toPx()), androidx.compose.ui.geometry.Size(96.dp.toPx(), 24.dp.toPx()))
                                if (lit) drawCircle(Brush.radialGradient(listOf(Color(0x88FFC94D), Color(0x00FFC94D)), foot - Offset(0f, 34.dp.toPx()), 60.dp.toPx()), 60.dp.toPx(), foot - Offset(0f, 34.dp.toPx()))
                                house(foot, 45.dp.toPx(), 2, light, if (open) (if (n % 2 == 0) Ink.Vermilion else Color(0xFFB4532A)) else Color(0xFF5E6F70), lit)
                            }
                            // The number stands on a lacquered plate at the door.
                            Box(Modifier.align(Alignment.BottomCenter).size(38.dp, 30.dp), Alignment.Center) {
                                Picture(Modifier.fillMaxSize(), lit, open) {
                                    lacquer(Rect(0f, 0f, size.width, size.height), if (lit) Ink.Saffron else if (open) Ink.Vermilion else Color(0xFF51605F), 9.dp.toPx(), 3.dp.toPx())
                                    number(n, Offset(size.width / 2, size.height * .45f), 13.dp.toPx(), if (lit) Ink.Soot else Ink.Ivory)
                                }
                            }
                        }
                    }
                }
                item(key = "foot") { Picture(Modifier.fillMaxWidth().height(FOOT), l.night) { hillside(light, SKY + STEP * count) } }
            }
        }
        val card: @Composable (Modifier) -> Unit = { m ->
            Column(m.sheet(l, 24.dp).padding(18.dp), Arrangement.spacedBy(10.dp)) {
                val open = house.opened(chosen)
                val lit = chosen in house.lamps
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Lantern(lit)
                    Column(Modifier.weight(1f)) {
                        Say(stringResource(R.string.level_line, chosen, stringResource(if (stop.kind == Kind.LUDO) R.string.ludo else R.string.snakes)), size = 14.sp, colour = l.soft)
                        Title(titles[chosen - 1], size = 23.sp)
                    }
                }
                Say(notes[chosen - 1])
                Say(stop.foes.map { skillName(it) }.joinToString(" · "), size = 14.sp, colour = l.soft)
                val waiting = house.tables.any { it.stop == chosen }
                Block(
                    stringResource(if (!open) R.string.level_shut else if (waiting) R.string.carry_on else if (lit) R.string.play_again else R.string.play), Modifier.fillMaxWidth(),
                    sign = if (open) Sign.PLAY else Sign.LOCK, enabled = open,
                ) { app.level(chosen, names) }
                if (!open) Say(stringResource(R.string.level_shut_why), Modifier.fillMaxWidth(), 14.sp, l.soft, align = TextAlign.Center)
            }
        }
        val top: @Composable (Modifier) -> Unit = { m ->
            Row(m.padding(horizontal = 12.dp, vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Key(Sign.BACK, stringResource(R.string.back)) { app.back() }
                Row(Modifier.sheet(l, 18.dp).padding(horizontal = 16.dp, vertical = 9.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    Title(stringResource(R.string.levels), Modifier.semantics { heading() }, 19.sp)
                    Say(stringResource(R.string.levels_done, house.lamps.size, count), size = 14.sp, colour = l.soft)
                }
            }
        }
        if (wide) {
            Row(Modifier.fillMaxSize().background(l.groundLow)) {
                road(Modifier.weight(1f).fillMaxHeight())
                Box(Modifier.weight(1f).fillMaxHeight().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(12.dp)) { card(Modifier.fillMaxWidth()) }
            }
            top(Modifier.align(Alignment.TopStart).safeDrawingPadding())
        } else {
            Column(Modifier.fillMaxSize().background(light.hills[3])) {
                road(Modifier.weight(1f).fillMaxWidth())
                card(Modifier.fillMaxWidth().padding(horizontal = 10.dp).navigationBarsPadding().padding(bottom = 10.dp))
            }
            top(Modifier.align(Alignment.TopStart).statusBarsPadding())
        }
    }
}

/** The whole hillside, of which one tile shows the part that begins at [from]. */
private fun DrawScope.hillside(light: Light, from: Dp) {
    val levels = Road.STOPS.size
    val wide = size.width
    val tall = (SKY + STEP * levels + FOOT).toPx()
    translate(0f, -from.toPx()) {
        drawRect(Brush.verticalGradient(0f to light.skyTop, .07f to light.skyLow, .10f to light.hills[0], .5f to light.hills[2], 1f to light.hills[3], startY = 0f, endY = tall), Offset.Zero, Size(wide, tall))
        val high = 200.dp.toPx()
        val sun = Offset(wide * .5f, high * .62f)
        repeat(18) { drawPath(petal(polar(sun, high * .24f, it * 20f), high * .17f, high * .085f, it * 20f), if (light.night) light.ray else Ink.Saffron) }
        drawCircle(light.sun, high * .24f, sun)
        drawPath(shape(listOf(Offset(0f, high * 1.35f), Offset(wide * .22f, high * .62f), Offset(wide * .5f, high * 1.35f))), light.far)
        drawPath(shape(listOf(Offset(wide * .22f, high * .62f), Offset(wide * .30f, high * .83f), Offset(wide * .22f, high * .79f), Offset(wide * .14f, high * .85f))), light.snow)
        drawPath(shape(listOf(Offset(wide * .5f, high * 1.35f), Offset(wide * .82f, high * .52f), Offset(wide * 1.1f, high * 1.35f))), light.far.light(.12f))
        drawPath(shape(listOf(Offset(wide * .82f, high * .52f), Offset(wide * .92f, high * .81f), Offset(wide * .82f, high * .74f), Offset(wide * .72f, high * .79f))), light.snow)
        drawRect(Brush.verticalGradient(listOf(light.hills[0], light.hills[0].copy(alpha = 0f)), high * 1.3f, high * 1.9f), Offset(0f, high * 1.3f), Size(wide, high * .6f))
        // Broad hills, one behind the other.
        for (n in 0..8) {
            val top = high * 1.7f + n * STEP.toPx() * 2.1f
            val ridge = androidx.compose.ui.graphics.Path()
            ridge.moveTo(0f, tall)
            for (i in 0..24) ridge.lineTo(wide * i / 24, top - sin(i * .17f + n * 1.9f) * 40.dp.toPx() - sin(i * .4f + n) * 12.dp.toPx())
            ridge.lineTo(wide, tall)
            ridge.close()
            drawPath(ridge, if (n % 2 == 0) light.hills[1] else light.hills[2], alpha = .34f)
        }
        // Terraces.
        val gap = 46.dp.toPx()
        var y = high * 1.5f
        var row = 0
        while (y < tall) {
            val path = androidx.compose.ui.graphics.Path()
            for (i in 0..24) {
                val x = wide * i / 24
                val yy = y + sin(i * .42f + row * .5f) * 13.dp.toPx()
                if (i == 0) path.moveTo(x, yy) else path.lineTo(x, yy)
            }
            drawPath(path, Ink.Ivory, alpha = .09f, style = androidx.compose.ui.graphics.drawscope.Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
            y += gap
            row++
        }
        // Gardens on the side where no house stands.
        for (n in 1..levels) {
            val side = if (across(n) > .5f) .1f else .9f
            val at = Offset(wide * (side + sin(n * 2.7f) * .06f), tall - (STEP * n - 40.dp).toPx())
            val leaf = if (light.night) Color(0xFF123F2C) else Ink.LeafDeep
            val bloom = listOf(Ink.Vermilion, Ink.Saffron, Color(0xFFF2B9B0))[n % 3].let { if (light.night) it.dark(.35f) else it }
            bush(at, (34 + n % 3 * 9).dp.toPx(), leaf, bloom, if (n % 3 == 1) Ink.Vermilion else Ink.Saffron)
            if (n % 2 == 0) bush(at + Offset((if (side < .5f) 46 else -46).dp.toPx(), 22.dp.toPx()), 24.dp.toPx(), leaf.light(.08f), bloom.light(.2f), Ink.Saffron)
        }
        // The road: laid stones from house to house.
        val way = androidx.compose.ui.graphics.Path()
        for (i in 0..(levels - 1) * 12) {
            val n = 1 + i / 12f
            val at = Offset(wide * (.5f + .27f * sin(n * 1.22f)), tall - (STEP * n - 62.dp).toPx())
            if (i == 0) way.moveTo(at.x, at.y) else way.lineTo(at.x, at.y)
        }
        drawPath(way, Color(0x55031A1E), style = androidx.compose.ui.graphics.drawscope.Stroke(24.dp.toPx(), cap = StrokeCap.Round))
        drawPath(way, Ink.IvoryDeep.dark(if (light.night) .45f else .05f), style = androidx.compose.ui.graphics.drawscope.Stroke(17.dp.toPx(), cap = StrokeCap.Round))
        drawPath(
            way, Ink.SaffronDeep.dark(.25f), alpha = .5f,
            style = androidx.compose.ui.graphics.drawscope.Stroke(17.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.6.dp.toPx(), 11.dp.toPx()))),
        )
    }
}
