package com.inkfernstudio.ludosnakes

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inkfernstudio.ludosnakes.logic.*
import dev.factory.ui.Ads
import kotlin.math.PI
import kotlin.math.sin

/** Who won, how everybody did, and the next game one tap away. */
@Composable
fun ResultPage(app: App, id: Long) {
    val chapter = app.house.book.firstOrNull { it.id == id }
    if (chapter == null) {
        LaunchedEffect(id) { app.home() }
        Ground { }
        return
    }
    val names = stringArrayResource(R.array.face_names).toList() + stringResource(R.string.player_number, 1)
    val activity = LocalActivity.current
    val dark = look.night
    val colours = Ludo.corners(chapter.players.size)
    val lit = chapter.stop != null && chapter.ranking.first() == 0
    fun leave(then: () -> Unit) {
        // The result has been on the screen. An ad may come here, and nowhere else.
        activity?.let(Ads::onTaskFinished)
        then()
    }

    Box(Modifier.fillMaxSize()) {
        Ground { }
        Picture(Modifier.fillMaxWidth().height(330.dp), dark) { town(Light(dark), .82f, houses = false) }
        Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                Modifier.weight(1f).widthIn(max = 620.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 12.dp),
                Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally,
            ) {
                Winner(chapter)
                if (chapter.stop != null) {
                    Sheet {
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                            Lantern(lit)
                            Say(stringResource(if (lit) R.string.level_won else R.string.level_lost), Modifier.weight(1f))
                        }
                    }
                }
                Sheet(gap = 12.dp) {
                    chapter.ranking.forEachIndexed { place, seat ->
                        val player = chapter.players[seat]
                        val marks = chapter.marks[seat]
                        val sixes = chapter.log.count { it.seat == seat && it.value == 6 }
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                            Title("${place + 1}", Modifier.widthIn(min = 22.dp), 28.sp, if (dark) Ink.Saffron else look.accent)
                            FacePic(player.face, 46.dp, rim = Ink.sides[colours[seat]])
                            Column(Modifier.weight(1f)) {
                                Title(player.name, size = 19.sp)
                                Say(
                                    if (chapter.kind == Kind.LUDO) stringResource(R.string.ludo_marks, marks.caught, marks.lost, sixes)
                                    else stringResource(R.string.snake_marks, marks.climbs, marks.slides, sixes),
                                    size = 14.sp, colour = look.soft,
                                )
                            }
                        }
                    }
                }
                Sheet {
                    Title(stringResource(R.string.dice_this_game), size = 19.sp)
                    val tally = remember(id) { Tally.of(chapter.log) }
                    Towers(tally, 84.dp)
                    Block(stringResource(R.string.check_dice), Modifier.fillMaxWidth(), colour = Ink.TealSoft, sign = Sign.DICE, size = 18.sp) { app.go("check:$id") }
                }
            }
            Row(Modifier.widthIn(max = 620.dp).fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                Key(Sign.HOME, stringResource(R.string.home), colour = Ink.TealSoft, size = 60.dp) { leave { app.home() } }
                val next = chapter.stop?.takeIf { lit && it < Road.STOPS.size }
                if (next != null) {
                    Block(stringResource(R.string.next_level), Modifier.weight(1f), sign = Sign.PLAY, size = 21.sp, height = 64.dp) { leave { app.level(next + 1, names) } }
                } else {
                    Block(stringResource(if (chapter.stop != null) R.string.try_again else R.string.play_again), Modifier.weight(1f), sign = Sign.PLAY, size = 21.sp, height = 64.dp) { leave { app.again(chapter, names) } }
                }
            }
        }
        Petals()
    }
}

@Composable
private fun Winner(chapter: Chapter) {
    val winner = chapter.winner
    val colour = Ludo.corners(chapter.players.size)[chapter.ranking.first()]
    val rise = remember { Animatable(.6f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, spring(dampingRatio = .45f, stiffness = 260f)) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(190.dp), Alignment.Center) {
            Picture(Modifier.fillMaxSize().graphicsLayer { scaleX = rise.value; scaleY = rise.value }) {
                val c = Offset(size.width / 2, size.height / 2)
                val r = size.width * .42f
                // A wreath of marigolds round the winner.
                repeat(22) { i ->
                    val at = polar(c, r, i * 360f / 22)
                    val shade = if (i % 3 == 0) Ink.Vermilion else Ink.Saffron
                    flower(at, size.width * .068f, 8, shade.dark(.18f), shade.dark(.3f), turn = i * 9f)
                    flower(at, size.width * .055f, 8, shade, shade.light(.4f), turn = i * 9f + 12f)
                }
            }
            FacePic(winner.face, 136.dp, rim = Ink.sides[colour])
        }
        Painted(
            stringResource(R.string.wins, winner.name), 38.sp, if (look.night) Ink.Saffron else Ink.Vermilion, if (look.night) Color(0xFF0B2F3A) else Ink.Ivory,
            Modifier.fillMaxWidth().semantics { heading(); liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
fun Lantern(lit: Boolean, modifier: Modifier = Modifier) = Picture(modifier.size(40.dp, 52.dp), lit) {
    val w = size.width
    val h = size.height
    if (lit) drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0xCCFFC94D), Color(0x00FFC94D)), Offset(w / 2, h * .56f), w * .5f), w * .5f, Offset(w / 2, h * .56f))
    val glass = if (lit) Color(0xFFFFC94D) else Color(0xFF8A9A98)
    drawLine(Ink.VermilionDeep, Offset(w / 2, 0f), Offset(w / 2, h * .2f), w * .06f)
    drawPath(shape(listOf(Offset(w * .3f, h * .22f), Offset(w * .7f, h * .22f), Offset(w * .84f, h * .38f), Offset(w * .16f, h * .38f))), if (lit) Ink.Vermilion else Color(0xFF6B5A54))
    drawPath(shape(listOf(Offset(w * .2f, h * .38f), Offset(w * .8f, h * .38f), Offset(w * .7f, h * .78f), Offset(w * .3f, h * .78f))), glass)
    drawPath(petal(Offset(w / 2, h * .74f), h * .28f, w * .18f, -90f), if (lit) Color(0xFFFFF6D0) else glass.dark(.1f))
    drawRect(if (lit) Ink.Vermilion else Color(0xFF6B5A54), Offset(w * .26f, h * .78f), androidx.compose.ui.geometry.Size(w * .48f, h * .09f))
    for (i in -1..1) drawLine(Ink.Saffron, Offset(w * (.5f + i * .14f), h * .87f), Offset(w * (.5f + i * .14f), h * .98f), w * .045f)
}

/** Petals that drift down once and are gone. */
@Composable
private fun Petals() {
    val fall = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fall.animateTo(1f, tween(4200, easing = LinearEasing)) }
    if (fall.value >= 1f) return
    Canvas(Modifier.fillMaxSize()) {
        val t = fall.value
        repeat(46) { i ->
            val start = (i * 37 % 46) / 46f
            val y = (t * 1.7f - start * .7f) * size.height * 1.1f - 30f
            if (y > -30f && y < size.height) {
                val x = ((i * 61 % 97) / 97f) * size.width + sin(t * 9f + i) * 26.dp.toPx()
                val shade = when (i % 4) { 0 -> Ink.Vermilion; 1 -> Ink.Saffron; 2 -> Ink.Ivory; else -> Ink.Saffron.light(.3f) }
                drawPath(petal(Offset(x, y), 15.dp.toPx(), 9.dp.toPx() * (.4f + .6f * kotlin.math.abs(sin(t * 14f + i))), t * 700f + i * 40f), shade, alpha = (1f - t * t * .6f).coerceIn(0f, 1f) * sin(PI.toFloat() * .5f))
            }
        }
    }
}
