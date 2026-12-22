package com.inkfernstudio.babyphoneanimals

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.inkfernstudio.babyphoneanimals.logic.Animal
import com.inkfernstudio.babyphoneanimals.logic.Ground
import com.inkfernstudio.babyphoneanimals.logic.clay.Toys
import com.inkfernstudio.babyphoneanimals.logic.clay.ball
import com.inkfernstudio.babyphoneanimals.logic.clay.moved
import com.inkfernstudio.babyphoneanimals.logic.clay.slab
import com.inkfernstudio.babyphoneanimals.logic.sound.Effect
import dev.factory.ui.ParentalGate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** The felt table that everything lies on: one room at a time, and the row of pictures that leads to the others. */
@Composable
fun Table() {
    val den = LocalDen.current
    val scope = rememberCoroutineScope()
    var asking by rememberSaveable { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    val room = den.room

    val density = LocalDensity.current.density
    val screen = LocalConfiguration.current.smallestScreenWidthDp * density
    LaunchedEffect(Unit) {
        // Friends are shaped in the background, the one in the window first.
        delay(150)
        // One after another, so they never hold up what is on the screen.
        (listOf(den.friend) + Animal.entries).forEach { friend ->
            val made = Studio.small(friend, smallScale(screen))
            snapshotFlow { made.value }.first { it != null }
        }
    }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) withFrameNanos { now ->
            if (last != 0L) den.time.floatValue += ((now - last) / 1e9f).coerceIn(0f, 0.1f)
            last = now
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            den.tick(1_000)
        }
    }
    // One press on Back only leads home, so a small hand doesn't close the app by accident.
    BackHandler(room != Room.PHONE || !leaving) {
        when (room) {
            Room.GROWN_UPS -> den.leaveGrownUps()
            Room.FRIEND -> den.go(Room.MEADOW)
            Room.PHONE -> {
                leaving = true
                scope.launch {
                    delay(2_000)
                    leaving = false
                }
            }
            Room.NIGHT -> if (den.clock.asleep) asking = true else den.go(Room.PHONE)
            else -> den.go(Room.PHONE)
        }
    }

    if (room == Room.GROWN_UPS) {
        GrownUps()
        return
    }
    val ground = when (room) {
        Room.PHONE -> Ground.OAT
        Room.MEADOW -> Ground.SAGE
        Room.MUSIC -> Ground.OAT
        Room.PEEK -> Ground.BUTTER
        Room.NIGHT -> Ground.NIGHT
        Room.FRIEND -> den.friend.ground
        else -> den.caller.ground
    }
    CompositionLocalProvider(LocalEvening provides (LocalEvening.current || room == Room.NIGHT)) { FeltTable(ground, Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth > maxHeight
            val dock = room != Room.CALL && !den.clock.asleep
            val rooms: @Composable (Modifier) -> Unit = { modifier ->
                AnimatedContent(
                    room, modifier,
                    transitionSpec = { (fadeIn() + scaleIn(spring(0.7f, 380f), 0.94f)) togetherWith fadeOut() }, label = "room",
                ) { here ->
                    // A camera hole at the top only matters where something to touch would be under it.
                    val clear = !wide && here in setOf(Room.MEADOW, Room.MUSIC, Room.PEEK)
                    Box(Modifier.fillMaxSize().then(if (clear) Modifier.displayCutoutPadding() else Modifier)) {
                        when (here) {
                            Room.PHONE -> PhoneRoom(askGrownUp = { asking = true })
                            Room.MEADOW -> MeadowRoom()
                            Room.MUSIC -> MusicRoom()
                            Room.PEEK -> PeekRoom()
                            Room.NIGHT -> NightRoom(askGrownUp = { asking = true })
                            Room.FRIEND -> FriendRoom()
                            Room.CALL -> CallRoom()
                            Room.GROWN_UPS -> Unit
                        }
                    }
                }
            }
            if (wide) {
                Row(Modifier.fillMaxSize().displayCutoutPadding()) {
                    // Above the room, whose hill may reach under it.
                    if (dock) Box(Modifier.zIndex(1f)) { Dock(room, wide = true) }
                    rooms(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    rooms(Modifier.weight(1f).fillMaxWidth())
                    if (dock) Box(Modifier.zIndex(1f)) { Dock(room, wide = false) }
                }
            }
            if (den.hushed && den.home.settings.sound > 0) {
                Squishy(
                    "hushed", stringResource(R.string.sound_on), 200f, Modifier.align(if (wide) Alignment.TopEnd else Alignment.TopStart).padding(8.dp).size(60.dp),
                    pieces = { pebble(Toys.BERRY, *Toys.speaker().toTypedArray()) }, onPress = den::unhush,
                )
            }
            val dusk = den.clock.dusk
            if (dusk > 0f) Box(Modifier.fillMaxSize().drawWithContent { drawRect(Color(0xFF141B38).copy(alpha = dusk * 0.34f)) })
        }
    } }
    if (asking) {
        GrownUpTheme {
            ParentalGate(
                onPassed = {
                    asking = false
                    den.go(Room.GROWN_UPS)
                },
                onDismiss = { asking = false },
            )
        }
    }
}

@Composable
private fun Dock(room: Room, wide: Boolean) {
    val den = LocalDen.current
    BoxWithConstraints(if (wide) Modifier.width(92.dp).fillMaxHeight() else Modifier.fillMaxWidth().height(92.dp)) {
        val long = if (wide) maxHeight.value else maxWidth.value
        Lump("dock-$wide-${long.toInt()}", maxWidth.value, Modifier.fillMaxSize(), bakeAt = 0.9f, grain = POINTS) {
            if (wide) Toys.sewn(slab(2f, 0f, 78f, long - 12f, 30f), 0xFFF6EAD5, Toys.CORAL, 9f, 0.5f, 1.3f, 8f) else Toys.sewn(slab(0f, 0f, long - 12f, 78f, 30f), 0xFFF6EAD5, Toys.CORAL, 9f, 0.5f, 1.3f, 8f)
        }
        val tiles: @Composable (Modifier) -> Unit = { modifier ->
            Room.entries.take(5).forEach { target -> Box(modifier, Alignment.Center) { DockTile(target, room == target || (room == Room.FRIEND && target == Room.MEADOW)) { den.go(target) } } }
        }
        if (wide) {
            Column(Modifier.fillMaxSize().padding(vertical = 16.dp), Arrangement.SpaceEvenly, Alignment.CenterHorizontally) { tiles(Modifier.weight(1f).fillMaxWidth()) }
        } else {
            Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), Arrangement.SpaceEvenly, Alignment.CenterVertically) { tiles(Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

@Composable
private fun DockTile(target: Room, here: Boolean, go: () -> Unit) {
    val den = LocalDen.current
    val size by animateDpAsState(if (here) 74.dp else 58.dp, spring(0.45f, 420f), label = "tile")
    val label = stringResource(
        when (target) {
            Room.PHONE -> R.string.room_phone
            Room.MEADOW -> R.string.room_animals
            Room.MUSIC -> R.string.room_music
            Room.PEEK -> R.string.room_peek
            else -> R.string.room_night
        },
    )
    Squishy(
        "tile-$target", label, 206f, Modifier.size(size), chosen = here,
        pieces = {
            when (target) {
                Room.PHONE -> pebble(Toys.CORAL, Toys.clay(Toys.handsetUp(84f), Toys.CREAM, 14f))
                Room.MEADOW -> pebble(Toys.GRASS)
                Room.MUSIC -> pebble(Toys.PLUM, *Toys.xylophoneIcon().toTypedArray())
                Room.PEEK -> pebble(Toys.SUN, *Toys.pocketIcon().toTypedArray())
                else -> pebble(0xFF3F4C74, *Toys.moonIcon().toTypedArray())
            }
        },
        onPress = {
            den.speaker.effect(Effect.POP)
            go()
        },
        inside = { if (target == Room.MEADOW) PuppetView(Animal.PIG, remember { PuppetState() }, Modifier.align(Alignment.Center).size(size * 0.66f), Frame.FACE) },
    )
}

/** The way to the grown-ups' page: quiet, in the colour of the table. What it opens is behind a sum. */
@Composable
fun GrownUpKey(modifier: Modifier = Modifier, open: () -> Unit) {
    Squishy(
        "grown-up", stringResource(R.string.for_grown_ups), 200f, modifier.size(56.dp), grain = 0.6f,
        pieces = { listOf(Toys.felt(ball(0f, 0f, 84f), 0xFFF0E1C8, 0.4f)) + Toys.key().map { p -> com.inkfernstudio.babyphoneanimals.logic.clay.Piece(moved(p.shape, -12f, 0f, 0.86f), p.color, p.puff, p.stuff, p.press, p.wear) } },
        onPress = open,
    )
}
