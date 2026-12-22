package com.inkfernstudio.babyphoneanimals

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.inkfernstudio.babyphoneanimals.logic.Animal
import com.inkfernstudio.babyphoneanimals.logic.Song
import com.inkfernstudio.babyphoneanimals.logic.Xylophone
import com.inkfernstudio.babyphoneanimals.logic.clay.Affine
import com.inkfernstudio.babyphoneanimals.logic.clay.Piece
import com.inkfernstudio.babyphoneanimals.logic.clay.Toys
import com.inkfernstudio.babyphoneanimals.logic.clay.ball
import com.inkfernstudio.babyphoneanimals.logic.clay.roll
import com.inkfernstudio.babyphoneanimals.logic.clay.slab
import com.inkfernstudio.babyphoneanimals.logic.sound.Effect
import com.inkfernstudio.babyphoneanimals.logic.sound.Singer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val barColors = listOf(Toys.BERRY, 0xFFEE8B42, Toys.SUN, Toys.GRASS, 0xFF3F9C93, Toys.SKY, 0xFF6379B8, Toys.PLUM)

/** One bar: where it was struck and how it still swings. */
private class Bar {
    val finger = Finger()
    val swing = Animatable(0f)
}

/** A xylophone for as many fingers as there are. Friends can sing the notes, and a ladybird knows five old songs. */
@Composable
fun MusicRoom() {
    val den = LocalDen.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val bars = remember { List(Xylophone.BARS) { Bar() } }
    var singer by remember { mutableStateOf<Singer?>(null) }
    val faces = remember { Singer.entries.associateWith { PuppetState() } }
    val song = Song.entries.getOrNull(den.home.song)
    var step by remember(song) { mutableStateOf(0) }
    var party by remember { mutableStateOf(false) }

    fun strike(bar: Int, x: Float = 0f, y: Float = 0f, byHand: Boolean = true) {
        val b = bars[bar]
        b.finger.x = x
        b.finger.y = y
        scope.launch {
            b.finger.down()
            b.finger.up()
        }
        scope.launch {
            b.swing.snapTo(1f)
            b.swing.animateTo(0f, spring(0.12f, 900f))
        }
        val who = singer
        if (who == null) {
            den.speaker.effect(Effect.BAR, Xylophone.pitch(bar).toFloat())
        } else {
            faces.getValue(who).talk = den.speaker.sing(who, bar)
            scope.launch { faces.getValue(who).hop(40f) }
        }
        if (!byHand) return
        den.touch(view)
        den.update { it.copy(notes = it.notes + 1) }
        val now = song ?: return
        if (party) return
        val last = now.isLast(step, bar)
        step = now.next(step, bar)
        if (last) scope.launch {
            party = true
            delay(500)
            den.speaker.effect(Effect.STAR)
            for (i in 0 until Xylophone.BARS) {
                strike(i, byHand = false)
                delay(95)
            }
            delay(700)
            party = false
        }
    }

    val hit by rememberUpdatedState(::strike)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight
        Column(Modifier.fillMaxSize().padding(8.dp)) {
            Row(Modifier.fillMaxWidth().height(82.dp), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                val here = 76.dp
                val there = 62.dp
                val stick by animateDpAsState(if (singer == null) here else there, spring(0.45f, 420f), label = "stick")
                Squishy("mallet", stringResource(R.string.play_with_mallet), 206f, Modifier.size(stick), chosen = singer == null, pieces = { pebble(Toys.CORAL, *Toys.mallet().toTypedArray()) }, onPress = {
                    singer = null
                    den.speaker.effect(Effect.BAR)
                })
                Singer.entries.forEach { who ->
                    val size by animateDpAsState(if (singer == who) here else there, spring(0.45f, 420f), label = "singer")
                    Squishy(
                        "singer-$who", stringResource(R.string.sings, who.animal.label()), 206f, Modifier.size(size), chosen = singer == who,
                        pieces = { pebble(listOf(Toys.GRASS, Toys.SUN, Toys.SKY)[who.ordinal]) },
                        onPress = {
                            singer = who
                            faces.getValue(who).talk = den.speaker.sing(who, 4)
                        },
                        inside = { PuppetView(who.animal, faces.getValue(who), Modifier.align(Alignment.Center).size(size * 0.70f), Frame.FACE) },
                    )
                }
                Squishy(
                    "song-${song ?: "none"}", stringResource(if (song == null) R.string.song_none else R.string.song_next), 206f, Modifier.size(70.dp),
                    pieces = {
                        when (song) {
                            null -> pebble(Toys.CREAM, *Toys.ladybird().toTypedArray())
                            Song.STAR -> pebble(0xFF3F4C74, Toys.clay(Toys.star(0f, 0f, 62f), Toys.SUN, 28f, 0.5f, 0.3f))
                            Song.LAMB -> pebble(Toys.CREAM)
                            Song.BOAT -> pebble(Toys.SKY, *Toys.boat().toTypedArray())
                            Song.SUN -> pebble(Toys.SKY, *Toys.sun().toTypedArray())
                            Song.BRIDGE -> pebble(Toys.TEAL, *Toys.bridge().toTypedArray())
                        }
                    },
                    onPress = {
                        den.speaker.effect(Effect.POP)
                        den.update { it.copy(song = if (it.song >= Song.entries.lastIndex) -1 else it.song + 1) }
                    },
                    inside = { if (song == Song.LAMB) PuppetView(Animal.SHEEP, remember { PuppetState() }, Modifier.align(Alignment.Center).size(52.dp), Frame.FACE) },
                )
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 4.dp)) {
                val w = maxWidth.value
                val h = maxHeight.value
                val density = LocalDensity.current.density
                val thick = (if (wide) w else h) / Xylophone.BARS
                val long = if (wide) h else w
                // Two wooden rails under the bars.
                Lump("rails-$wide-${w.toInt()}x${h.toInt()}", w, Modifier.fillMaxSize(), bakeAt = 0.7f, grain = POINTS) {
                    if (wide) {
                        listOf(-1f, 1f).map { s -> Toys.clay(roll(-w / 2 + 26f, s * h * 0.36f, w / 2 - 26f, s * h * 0.24f, 13f), 0xFFB9855A, 12f, 0.7f, 1f) }
                    } else {
                        listOf(-1f, 1f).map { s -> Toys.clay(roll(s * w * 0.36f, h / 2 - 26f, s * w * 0.24f, -h / 2 + 26f, 13f), 0xFFB9855A, 12f, 0.7f, 1f) }
                    }
                }
                fun length(bar: Int) = long * (0.97f - bar * 0.052f)
                val names = List(Xylophone.BARS) { stringResource(R.string.bar, it + 1) }
                Box(
                    Modifier.fillMaxSize().pointerInput(wide) {
                        awaitEachGesture {
                            val held = HashMap<PointerId, Int>()
                            do {
                                val event = awaitPointerEvent()
                                event.changes.forEach { change ->
                                    val all = if (wide) size.width else size.height
                                    val along = if (wide) change.position.x else size.height - 1 - change.position.y
                                    val bar = if (change.pressed) Xylophone.barAt(along, all.toFloat()) else null
                                    if (bar != null && held[change.id] != bar) {
                                        val middle = (bar + 0.5f) * all / Xylophone.BARS
                                        val x = if (wide) change.position.x - middle else change.position.x - size.width / 2f
                                        val y = if (wide) change.position.y - size.height / 2f else change.position.y - (size.height - middle)
                                        hit(bar, x / density, y / density, true)
                                    }
                                    if (bar != null) held[change.id] = bar else held.remove(change.id)
                                    change.consume()
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    },
                ) {
                    for (bar in 0 until Xylophone.BARS) {
                        val at = if (wide) bar else Xylophone.BARS - 1 - bar
                        val place = if (wide) Modifier.offset(x = (thick * at).dp).size(thick.dp, h.dp) else Modifier.offset(y = (thick * at).dp).size(w.dp, thick.dp)
                        BarView(
                            bars[bar], "bar-$bar-$wide-${thick.toInt()}x${long.toInt()}",
                            place.semantics {
                                role = Role.Button
                                contentDescription = names[bar]
                                onClick {
                                    hit(bar, 0f, 0f, true)
                                    true
                                }
                            },
                        ) {
                            val l = length(bar)
                            val t = thick - 8f
                            val shape = if (wide) slab(0f, 0f, t, l, t * 0.44f) else slab(0f, 0f, l, t, t * 0.44f)
                            val pins = l * (0.36f - bar * 0.006f)
                            listOf(Piece(shape, barColors[bar].toInt(), t * 0.44f, press = 0.5f, wear = 1.2f, flat = true)) + listOf(-1f, 1f).map { s ->
                                Toys.clay(if (wide) ball(0f, s * pins, 8f) else ball(s * pins, 0f, 8f), Toys.CREAM, 7f, 0.25f, 0.1f)
                            }
                        }
                    }
                }
                if (song != null) {
                    // The ladybird waits on the bar that comes next. She only watches: every other bar is right too.
                    val bar = song.bars[step]
                    val spot = 58f
                    val across = (long - length(bar)) / 2 + length(bar) * 0.5f - spot / 2
                    val x by animateDpAsState((if (wide) thick * bar + (thick - spot) / 2 else across).dp, spring(0.6f, 500f), label = "x")
                    val y by animateDpAsState((if (wide) across else thick * (Xylophone.BARS - 1 - bar) + (thick - spot) / 2).dp, spring(0.6f, 500f), label = "y")
                    Lump("ladybird", 130f, Modifier.offset(x, y).size(spot.dp), pieces = Toys::ladybird)
                }
            }
        }
    }
}

@Composable
private fun BarView(bar: Bar, name: String, modifier: Modifier, pieces: () -> List<Piece>) {
    val press = remember { ClayPress() }
    val evening = LocalEvening.current
    val density = LocalDensity.current.density
    val image by remember(name) { Studio.image(name, density, POINTS, pieces) }
    Box(
        modifier.drawBehind {
            val ready = image ?: return@drawBehind
            val s = bar.swing.value
            with(press) {
                clay(ready, center + Offset(0f, s * 3f * density), density, Affine.around(0f, 0f, s * 0.8f, 1f - s * 0.01f, 1f + s * 0.05f), bar.finger, 70f, evening, cells = 14)
                hollow(bar.finger, center, density, 46f)
            }
        },
    )
}
