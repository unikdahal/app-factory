package com.inkfernstudio.babyphoneanimals

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.inkfernstudio.babyphoneanimals.logic.Animal
import com.inkfernstudio.babyphoneanimals.logic.Home
import com.inkfernstudio.babyphoneanimals.logic.clay.Toys
import com.inkfernstudio.babyphoneanimals.logic.clay.ball
import com.inkfernstudio.babyphoneanimals.logic.sound.Effect
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** All fifteen friends at once. A baby that has moved in peeks out beside its parent. */
@Composable
fun MeadowRoom() {
    val den = LocalDen.current
    val scope = rememberCoroutineScope()
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 8.dp)) {
        val wide = maxWidth > maxHeight
        val columns = if (wide) 5 else 3
        val rows = Animal.entries.size / columns
        val side = min(maxWidth / columns, maxHeight / rows)
        Column(Modifier.fillMaxSize()) {
            Animal.entries.chunked(columns).forEach { line ->
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    line.forEach { animal ->
                        val state = remember { PuppetState() }
                        Box(Modifier.weight(1f).fillMaxHeight(), Alignment.Center) {
                            Squishy(
                                "badge-$animal", animal.label(), 240f, Modifier.size(side - 4.dp), state.finger,
                                pieces = { Toys.sewn(ball(0f, 0f, 112f), shade(animal.ground.day, 0.22f), shade(animal.ground.day, -0.22f), 9f, 0.6f, 1.5f, 9f) },
                                onPress = {
                                    state.talk = den.speaker.voice(animal)
                                    scope.launch {
                                        delay(170)
                                        den.meet(animal)
                                    }
                                },
                                inside = {
                                    // The finger's dent belongs to the patch, so the face gets a state of its own.
                                    val face = remember { PuppetState() }
                                    face.talk = state.talk
                                    PuppetView(animal, face, Modifier.align(Alignment.Center).size(side * 0.80f), Frame.FACE)
                                    if (den.home.hasBaby(animal)) {
                                        PuppetView(animal, remember { PuppetState() }, Modifier.align(Alignment.BottomEnd).size(side * 0.38f), Frame.FACE)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** One friend, as big as it gets: to stroke, to feed and to put to bed. */
@Composable
fun FriendRoom() {
    val den = LocalDen.current
    val scope = rememberCoroutineScope()
    val animal = den.friend
    val star = remember(animal) { PuppetState() }
    val child = remember(animal) { PuppetState() }
    var asleep by remember(animal) { mutableStateOf(false) }
    val bite = remember(animal) { Animatable(1f) }
    var act by remember(animal) { mutableStateOf<Job?>(null) }
    val sparkle = remember(animal) { Animatable(1f) }
    val density = LocalDensity.current.density
    val starImage by remember(density) { Studio.image("sparkle", density * 0.4f) { listOf(Toys.clay(Toys.star(0f, 0f, 40f), Toys.SUN, 18f, 0.3f, 0.3f)) } }
    val press = remember { ClayPress() }

    fun care() {
        val baby = den.home.bringsBaby(animal)
        den.update { it.care(animal) }
        if (baby) scope.launch {
            delay(500)
            den.speaker.effect(Effect.BABY)
            sparkle.snapTo(0f)
            launch { star.dance.animateTo(1f, tween(250)) }
            sparkle.animateTo(1f, tween(1700, easing = LinearEasing))
            star.dance.animateTo(0f, tween(400))
        }
    }

    suspend fun wake() {
        asleep = false
        star.sleep.animateTo(0f, tween(260))
    }

    fun stroke() {
        act?.cancel()
        act = scope.launch {
            if (asleep) wake()
            star.chew.snapTo(0f)
            star.talk = den.speaker.voice(animal)
            launch { star.look(star.finger.x / 420f, (star.finger.y - 400f) / 500f) }
            star.hop()
            delay(700)
            star.look(0f, 0f)
        }
        care()
    }

    fun feed() {
        act?.cancel()
        act = scope.launch {
            if (asleep) wake()
            star.look(0f, 0.8f)
            den.speaker.effect(Effect.POP)
            bite.snapTo(0f)
            star.talk = Talk(FloatArray(16) { 0.9f }, 1f)
            bite.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
            star.talk = null
            den.speaker.effect(Effect.MUNCH)
            star.chew.animateTo(1f, tween(80))
            delay(900)
            star.chew.animateTo(0f, tween(120))
            den.speaker.effect(Effect.GULP)
            launch { star.look(0f, 0f) }
            star.hop(50f)
        }
        care()
    }

    fun bed() {
        act?.cancel()
        act = scope.launch {
            if (asleep) {
                wake()
                star.talk = den.speaker.voice(animal)
                star.hop(60f)
            } else {
                asleep = true
                star.talk = Talk(FloatArray(34) { i -> sin(i / 34f * 3.14f) }, 1f)
                den.speaker.effect(Effect.YAWN)
                delay(1100)
                star.sleep.animateTo(1f, tween(700))
                while (true) {
                    den.speaker.effect(Effect.SNORE)
                    delay(3600)
                }
            }
        }
    }

    // Snoring stops with the room, and when the next friend comes.
    DisposableEffect(animal) { onDispose { act?.cancel() } }
    LaunchedEffect(animal) { star.hop(60f) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight
        Hillside(animal.ground, if (wide) 0.36f else 0.34f)
        val stage: @Composable (Modifier) -> Unit = { modifier ->
            BoxWithConstraints(modifier) {
                val patch = min(maxWidth * 0.98f, maxHeight * 0.92f)
                val cloth = animal.ground.cloth()
        Lump("patch-$cloth", 1000f, Modifier.align(Alignment.BottomCenter).offset(y = (-6).dp).size(patch), bakeAt = 0.8f) {
                    Toys.sewn(ball(0f, 0f, 480f), shade(cloth, 0.30f), shade(cloth, -0.25f), 34f, 0.5f, 5f, 34f)
                }
                val label = animal.label()
                Box(Modifier.fillMaxSize().pokePuppet(label, animal, star, Frame.WHOLE, ::stroke)) {
                    key(animal) { PuppetView(animal, star, Modifier.fillMaxSize(), Frame.WHOLE, large = true) }
                }
                if (den.home.hasBaby(animal)) {
                    val size = min(maxWidth * 0.40f, maxHeight * 0.42f)
                    val babyLabel = stringResource(R.string.baby_of, label)
                    Box(
                        Modifier.align(Alignment.BottomEnd).offset(x = (-4).dp, y = 10.dp).size(size).pokePuppet(babyLabel, animal, child, Frame.WHOLE) {
                            child.talk = den.speaker.voice(animal, baby = true)
                            scope.launch { child.hop(150f) }
                        },
                    ) { PuppetView(animal, child, Modifier.fillMaxSize(), Frame.WHOLE, baby = true) }
                }
                Box(
                    Modifier.fillMaxSize().drawBehind {
                        val image = starImage ?: return@drawBehind
                        val t = sparkle.value
                        if (t >= 1f) return@drawBehind
                        for (i in 0 until 14) {
                            val a = i * 0.4488f
                            val far = size.minDimension * (0.12f + 0.48f * (1f - (1f - t) * (1f - t)))
                            val at = Offset(center.x + cos(a) * far, center.y + sin(a) * far + t * t * size.height * 0.22f)
                            with(press) { clay(image, at, density * (0.40f + (i % 3) * 0.14f), alpha = (1f - t * t * t)) }
                        }
                    },
                )
                val flying = bite.value
                if (flying < 1f) {
                    Lump("food-${animal.food}", 220f, Modifier.align(Alignment.Center).size(96.dp).graphicsLayer {
                        translationY = (1f - flying) * this@BoxWithConstraints.maxHeight.toPx() * 0.52f - 190f * flying * (1f - flying) * density + flying * -10f * density
                        translationX = (1f - flying) * -90f * density
                        val s = 1.1f - flying * 0.75f
                        scaleX = s
                        scaleY = s
                        rotationZ = flying * 200f
                    }) { Toys.food(animal.food) }
                }
                if (!den.home.hasBaby(animal)) Hearts(den.home.caresFor(animal), Modifier.align(Alignment.TopCenter))
            }
        }
        val controls: @Composable () -> Unit = {
            val all = Animal.entries
            val big = Modifier.size(76.dp)
            Squishy("before", stringResource(R.string.friend_before), 200f, big, pieces = { pebble(Toys.CREAM, Toys.clay(Toys.arrow(92f, false), Toys.TEAL, 17f)) }, onPress = {
                den.speaker.effect(Effect.POP)
                den.show(all[(animal.ordinal + all.size - 1) % all.size])
            })
            Squishy("feed-${animal.food}", stringResource(R.string.feed), 200f, Modifier.size(84.dp), pieces = {
                pebble(Toys.CREAM) + Toys.food(animal.food).map { p -> com.inkfernstudio.babyphoneanimals.logic.clay.Piece(com.inkfernstudio.babyphoneanimals.logic.clay.moved(p.shape, 0f, 0f, 0.66f), p.color, p.puff * 0.66f, p.stuff, p.press * 0.8f, p.wear) }
            }, onPress = ::feed)
            Squishy(if (asleep) "wake" else "bed", stringResource(if (asleep) R.string.wake_up else R.string.put_to_bed), 200f, Modifier.size(84.dp), pieces = {
                if (asleep) pebble(Toys.SKY, *Toys.sun(74f).toTypedArray()) else pebble(0xFF3F4C74, *Toys.moonIcon().toTypedArray())
            }, onPress = ::bed)
            Squishy("after", stringResource(R.string.friend_after), 200f, big, pieces = { pebble(Toys.CREAM, Toys.clay(Toys.arrow(92f, true), Toys.TEAL, 17f)) }, onPress = {
                den.speaker.effect(Effect.POP)
                den.show(all[(animal.ordinal + 1) % all.size])
            })
        }
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                stage(Modifier.weight(1f).fillMaxHeight())
                Box(Modifier.width(184.dp).fillMaxHeight()) {
                    // Two and two, so that all four are large on a low screen.
                    Column(Modifier.fillMaxSize().padding(end = 8.dp), Arrangement.SpaceEvenly, Alignment.CenterHorizontally) {
                        androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Arrangement.spacedBy(24.dp), maxItemsInEachRow = 2) { controls() }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                stage(Modifier.weight(1f).fillMaxWidth().padding(top = 10.dp))
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth().height(92.dp).padding(horizontal = 10.dp), Arrangement.SpaceEvenly, Alignment.CenterVertically) { controls() }
            }
        }
    }
}

/** Fills up with every stroke and snack. When all are red, a baby moves in. */
@Composable
private fun Hearts(cares: Int, modifier: Modifier) {
    Row(modifier.padding(top = 4.dp), Arrangement.spacedBy(3.dp)) {
        for (i in 0 until Home.BABY_AFTER) {
            val full = i < cares
            Lump(if (full) "heart-full" else "heart-empty", 100f, Modifier.size(30.dp)) {
                listOf(if (full) Toys.clay(Toys.heart(0f, 0f, 40f), Toys.BERRY, 18f, 0.4f, 0.3f) else Toys.felt(Toys.heart(0f, 0f, 38f), 0xFFF4E9D8, 0.25f))
            }
        }
    }
}
