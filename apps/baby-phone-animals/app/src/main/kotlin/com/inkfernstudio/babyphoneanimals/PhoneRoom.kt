package com.inkfernstudio.babyphoneanimals

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inkfernstudio.babyphoneanimals.logic.Animal
import com.inkfernstudio.babyphoneanimals.logic.Keypad
import com.inkfernstudio.babyphoneanimals.logic.clay.Piece
import com.inkfernstudio.babyphoneanimals.logic.clay.Toys
import com.inkfernstudio.babyphoneanimals.logic.clay.ball
import com.inkfernstudio.babyphoneanimals.logic.clay.cushion
import com.inkfernstudio.babyphoneanimals.logic.clay.cut
import com.inkfernstudio.babyphoneanimals.logic.clay.moved
import com.inkfernstudio.babyphoneanimals.logic.clay.slab
import com.inkfernstudio.babyphoneanimals.logic.sound.Effect
import kotlin.math.min
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun Animal.label(): String = stringResource(
    when (this) {
        Animal.COW -> R.string.cow
        Animal.PIG -> R.string.pig
        Animal.SHEEP -> R.string.sheep
        Animal.HORSE -> R.string.horse
        Animal.ROOSTER -> R.string.rooster
        Animal.DUCK -> R.string.duck
        Animal.DOG -> R.string.dog
        Animal.CAT -> R.string.cat
        Animal.MOUSE -> R.string.mouse
        Animal.FROG -> R.string.frog
        Animal.OWL -> R.string.owl
        Animal.MONKEY -> R.string.monkey
        Animal.LION -> R.string.lion
        Animal.ELEPHANT -> R.string.elephant
        Animal.BEAR -> R.string.bear
    },
)

/** The toy telephone. It is the first thing on the screen and works from the first touch. */
@Composable
fun PhoneRoom(askGrownUp: () -> Unit) {
    val den = LocalDen.current
    val scope = rememberCoroutineScope()
    val keys = remember { List(Keypad.KEYS) { Finger() } }
    val star = remember { PuppetState() }
    var beads by remember { mutableIntStateOf(0) }
    val counting = remember { Animatable(0f) }
    var tune by remember { mutableStateOf<Job?>(null) }
    val faces = den.home.faces

    fun press(key: Int, byHand: Boolean = true) {
        val friend = Keypad.friend(key)
        if (byHand) {
            tune?.cancel()
            den.update { it.dialled(key).copy(friend = friend.name) }
            beads = Keypad.beads(key)
            scope.launch {
                counting.snapTo(0f)
                counting.animateTo(beads.toFloat(), tween(beads * 85, easing = LinearEasing))
            }
            if (faces) star.talk = den.speaker.voice(friend) else den.speaker.key(key)
        } else {
            keys[key - 1].tap(scope)
            den.speaker.key(key)
        }
        scope.launch { star.hop(if (byHand) 60f else 30f) }
    }

    fun playTune() {
        tune?.cancel()
        tune = scope.launch {
            val notes = listOf(listOf(2, 4, 6, 7, 9, 7, 9, 12), listOf(6, 5, 6, 9, 6, 5, 4, 2), listOf(12, 10, 9, 7, 6, 7, 9, 7)).random()
            star.dance.animateTo(1f, tween(200))
            for (note in notes) {
                press(note, byHand = false)
                delay(230)
            }
            star.dance.animateTo(0f, tween(500))
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth.value
        val h = maxHeight.value
        val wide = w > h
        Lump("phone-${w.toInt()}x${h.toInt()}", w, Modifier.fillMaxSize(), bakeAt = 0.6f, grain = 0.7f) {
            listOf(Piece(cushion(0f, 0f, w - 12f, h - 8f, 9f), Toys.CORAL.toInt(), 44f, wear = 1.1f, flat = true))
        }
        val window: @Composable (Modifier) -> Unit = { modifier ->
            Window(den.friend, star, beads, counting, modifier) {
                star.talk = den.speaker.voice(den.friend)
                den.update { it.care(den.friend) }
                scope.launch { star.hop() }
            }
        }
        val pad: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier) {
                for (row in 0 until 4) Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (column in 0 until 3) {
                        val key = row * 3 + column + 1
                        Key(key, faces, den.home.settings.numerals, keys[key - 1], Modifier.weight(1f).fillMaxHeight()) { press(key) }
                    }
                }
            }
        }
        val forehead: @Composable () -> Unit = {
            Box(Modifier.fillMaxWidth().height(56.dp)) {
                Lump("holes", 200f, Modifier.align(Alignment.Center).width(120.dp).height(20.dp)) {
                    (-2..2).map { Toys.clay(ball(it * 28f, 0f, 8f), 0xFFB9553F, 7f, 0.1f, 0f) }
                }
                GrownUpKey(Modifier.align(Alignment.CenterEnd), askGrownUp)
            }
        }
        val row: @Composable () -> Unit = {
            CallRow(faces, den.friend, { den.update { it.copy(faces = !it.faces) }; den.speaker.effect(Effect.POP) }, den::ring, ::playTune)
        }
        if (wide) {
            Row(Modifier.fillMaxSize().padding(start = 24.dp, end = 20.dp, top = 12.dp, bottom = 14.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    forehead()
                    window(Modifier.weight(1f).fillMaxWidth())
                    row()
                }
                Spacer(Modifier.width(14.dp))
                pad(Modifier.weight(1.05f).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 14.dp)) {
                forehead()
                window(Modifier.weight(0.40f).fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                pad(Modifier.weight(0.60f).fillMaxWidth())
                row()
            }
        }
    }
}

/** A little window in the phone. Whoever was called last looks out, and beads count along with the keys. */
@Composable
private fun Window(animal: Animal, state: PuppetState, beads: Int, counting: Animatable<Float, *>, modifier: Modifier, onPress: () -> Unit) {
    val press = remember { ClayPress() }
    val evening = LocalEvening.current
    val density = LocalDensity.current.density
    val name = animal.label()
    val bead by remember(density) { Studio.image("bead", density * 0.5f) { listOf(Toys.clay(ball(0f, 0f, 24f), Toys.SUN, 23f, 0.4f, 0.4f)) } }
    BoxWithConstraints(modifier) {
        val w = maxWidth.value
        val h = maxHeight.value
        FeltTable(animal.ground, Modifier.fillMaxSize().padding(9.dp).clip(RoundedCornerShape(30.dp)).pokePuppet(name, animal, state, Frame.BUST, onPress)) {
            Hillside(animal.ground, 0.34f)
            key(animal) { PuppetView(animal, state, Modifier.fillMaxSize(), Frame.BUST) }
            if (beads > 0) Box(
                Modifier.fillMaxSize().drawBehind {
                    val image = bead ?: return@drawBehind
                    val gap = min(27f * density, (size.width - 40f * density) / 9f)
                    for (i in 0 until beads) {
                        val grown = (counting.value - i).coerceIn(0f, 1f)
                        if (grown <= 0f) continue
                        val x = size.width / 2 + (i - (beads - 1) / 2f) * gap
                        val y = size.height - 24f * density - (1f - grown) * 26f * density
                        with(press) { clay(image, Offset(x, y), gap / 56f * (0.5f + grown * 0.5f), evening = evening) }
                    }
                },
            )
        }
        Lump("frame-${w.toInt()}x${h.toInt()}", w, Modifier.fillMaxSize(), bakeAt = 0.9f, grain = POINTS) {
            listOf(Toys.clay(cut(slab(0f, 0f, w - 4f, h - 4f, 40f), slab(0f, 0f, w - 28f, h - 28f, 28f)), Toys.CREAM, 7f, 0.5f, 0.35f))
        }
    }
}

@Composable
private fun Key(key: Int, faces: Boolean, numerals: Boolean, finger: Finger, modifier: Modifier, onPress: () -> Unit) {
    val friend = Keypad.friend(key)
    val label = when {
        faces -> friend.label()
        key <= 9 -> pluralStringResource(R.plurals.key_dots, key, key)
        else -> stringResource(listOf(R.string.key_star, R.string.key_flower, R.string.key_heart)[key - 10])
    }
    BoxWithConstraints(modifier) {
        val w = maxWidth.value
        val h = maxHeight.value
        val style = if (faces) "face" else if (numerals) "number" else "dots"
        Squishy(
            "key-$key-$style-${w.toInt()}x${h.toInt()}", label, w, Modifier.fillMaxSize(), finger, grain = POINTS,
            pieces = {
                val small = min(w, h)
                listOf(Piece(cushion(0f, 0f, w - 8f, h - 8f, 3.4f), (if (faces) shade(friend.ground.day, 0.25f) else Toys.CREAM).toInt(), small * 0.40f, press = 0.5f, wear = 1.1f, flat = true)) + when {
                    faces -> emptyList()
                    key <= 9 && numerals -> listOf(Toys.clay(moved(Toys.numeral(key), 0f, -1f, small / 215f), Toys.TEAL, 5.5f, 0.3f, 0.3f))
                    key <= 9 -> {
                        val r = small * if (key > 6) 0.076f else 0.088f
                        Toys.pips(key).map { (x, y) -> Toys.clay(ball(x * small * 0.27f, y * small * 0.225f, r), Toys.TEAL, r * 0.9f, 0.25f, 0.2f) }
                    }
                    key == 10 -> listOf(Toys.clay(Toys.star(0f, 1f, small * 0.32f), Toys.SUN, small * 0.13f, 0.35f, 0.3f))
                    key == 11 -> Toys.flower(0f, 0f, small * 0.31f, Toys.PLUM, Toys.SUN)
                    else -> listOf(Toys.clay(Toys.heart(0f, 0f, small * 0.30f), Toys.BERRY, small * 0.12f, 0.35f, 0.3f))
                }
            },
            onPress = onPress,
            inside = { if (faces) PuppetView(friend, remember { PuppetState() }, Modifier.align(Alignment.Center).size(Dp(min(w, h) * 0.98f)), Frame.FACE) },
        )
    }
}

@Composable
private fun CallRow(faces: Boolean, friend: Animal, swap: () -> Unit, call: () -> Unit, play: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(78.dp).padding(top = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Squishy(
            if (faces) "swap-dots" else "swap-faces", stringResource(if (faces) R.string.keys_to_dots else R.string.keys_to_animals), 206f, Modifier.size(68.dp),
            pieces = { if (faces) pebble(Toys.CREAM, *Toys.pips(5).map { (x, y) -> Toys.clay(ball(x * 38f, y * 38f, 16f), Toys.TEAL, 14f, 0.25f, 0.2f) }.toTypedArray()) else pebble(Toys.SKY) },
            onPress = swap,
            inside = { if (!faces) PuppetView(if (friend == Animal.CAT) Animal.DOG else Animal.CAT, remember { PuppetState() }, Modifier.align(Alignment.Center).size(46.dp), Frame.FACE) },
        )
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 10.dp)) {
            val w = maxWidth.value
            val h = maxHeight.value
            Squishy(
                "call-${w.toInt()}", stringResource(R.string.call), w, Modifier.fillMaxSize(), grain = POINTS,
                pieces = {
                    listOf(Piece(slab(0f, 0f, w - 5f, h - 5f, (h - 5f) * 0.49f), Toys.GRASS.toInt(), (h - 5f) * 0.48f, press = 0.55f, wear = 1.1f, flat = true), Toys.clay(moved(Toys.handsetUp(100f), 0f, 0f, h / 190f), Toys.CREAM, 6f, 0.4f, 0.3f))
                },
                onPress = call,
            )
        }
        Squishy("tune", stringResource(R.string.play_a_tune), 206f, Modifier.size(68.dp), pieces = { pebble(Toys.PLUM, *Toys.note().toTypedArray()) }, onPress = play)
    }
}
