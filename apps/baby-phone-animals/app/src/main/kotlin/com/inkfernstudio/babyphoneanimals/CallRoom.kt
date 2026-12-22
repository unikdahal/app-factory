package com.inkfernstudio.babyphoneanimals

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.inkfernstudio.babyphoneanimals.logic.CallScript
import com.inkfernstudio.babyphoneanimals.logic.Turn
import com.inkfernstudio.babyphoneanimals.logic.clay.Toys
import com.inkfernstudio.babyphoneanimals.logic.clay.ball
import com.inkfernstudio.babyphoneanimals.logic.sound.Effect
import com.inkfernstudio.babyphoneanimals.logic.sound.Phrase
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A pretend call: it rings, a friend answers, chats, listens with a tilted head and waves goodbye. */
@Composable
fun CallRoom() {
    val den = LocalDen.current
    val scope = rememberCoroutineScope()
    val animal = remember { den.caller }
    val script = remember { CallScript(animal, den.home.calls * 31 + animal.ordinal) }
    val star = remember { PuppetState() }
    val rise = remember { Animatable(1f) }
    val ripple = remember { Animatable(0f) }
    var answered by remember { mutableStateOf(false) }
    var tickled by remember { mutableStateOf(false) }

    DisposableEffect(script) {
        den.speaker.rehearse(script)
        onDispose { den.speaker.forget(script) }
    }

    suspend fun speak(talk: Talk) {
        star.talk = talk
        delay(talk.millis + 170)
        star.talk = null
    }

    suspend fun laughIfTickled() {
        if (!tickled) return
        tickled = false
        scope.launch { star.hop(70f) }
        speak(den.speaker.say(animal, Phrase.LAUGH, 0))
    }

    LaunchedEffect(script) {
        for (ring in 0 until CallScript.RINGS) {
            if (answered) break
            den.speaker.effect(Effect.RING)
            scope.launch {
                ripple.snapTo(0f)
                ripple.animateTo(1f, tween(1300))
            }
            var waited = 0
            while (waited < 1900 && !answered) {
                delay(50)
                waited += 50
            }
        }
        answered = true
        den.speaker.effect(Effect.POP)
        rise.animateTo(0f, spring(0.55f, 190f))
        for (turn in script.turns) {
            laughIfTickled()
            when (turn) {
                is Turn.Say -> {
                    if (turn.phrase == Phrase.HELLO || turn.phrase == Phrase.BYE) scope.launch { star.wave.animateTo(1f, spring(0.6f, 260f)) }
                    speak(den.speaker.say(animal, turn.phrase, turn.seed))
                    if (turn.phrase == Phrase.BYE) delay(700)
                    scope.launch { star.wave.animateTo(0f, tween(300)) }
                }
                Turn.Voice -> {
                    scope.launch { star.hop(70f) }
                    speak(den.speaker.voice(animal))
                }
                is Turn.Listen -> {
                    scope.launch { star.listen.animateTo(1f, spring(0.6f, 200f)) }
                    var waited = 0L
                    while (waited < turn.millis && !tickled) {
                        delay(80)
                        waited += 80
                    }
                    star.listen.animateTo(0f, tween(220))
                }
            }
        }
        den.speaker.effect(Effect.HANG_UP)
        rise.animateTo(1f, tween(380))
        den.update { it.called(animal).copy(friend = animal.name) }
        den.go(Room.PHONE)
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight
        // A hill, a big round patch behind the friend, and rings of sound while it rings.
        Hillside(animal.ground, if (wide) 0.34f else 0.36f)
        val cloth = animal.ground.cloth()
        Lump("patch-$cloth", 1000f, Modifier.align(if (wide) Alignment.Center else Alignment.BottomCenter).offset(y = if (wide) 0.dp else (-150).dp).size(if (wide) maxHeight * 0.96f else maxWidth * 0.98f), bakeAt = 0.8f) {
            Toys.sewn(ball(0f, 0f, 480f), shade(cloth, 0.30f), shade(cloth, -0.25f), 34f, 0.5f, 5f, 34f)
        }
        Box(
            Modifier.fillMaxSize().drawBehind {
                val at = ripple.value
                if (!answered && at > 0f) for (i in 0..2) {
                    val r = (at * 1.3f - i * 0.16f).coerceIn(0f, 1f)
                    if (r > 0f) drawCircle(Color(0xFFFDF4E4).copy(alpha = (1f - r) * 0.8f), size.minDimension * (0.16f + r * 0.5f), center, style = Stroke(size.minDimension * 0.022f))
                }
            },
        )
        val label = animal.label()
        Box(
            Modifier.fillMaxSize().padding(bottom = if (wide) 0.dp else 136.dp, top = if (wide) 6.dp else 40.dp)
                .graphicsLayer { translationY = rise.value * size.height * 0.72f }
                .pokePuppet(label, animal, star, Frame.WHOLE) {
                    if (answered) tickled = true else answered = true
                },
        ) { PuppetView(animal, star, Modifier.fillMaxSize(), Frame.WHOLE, large = true) }
        Row(
            Modifier.align(if (wide) Alignment.CenterEnd else Alignment.BottomCenter).then(if (wide) Modifier.padding(end = 28.dp) else Modifier.fillMaxWidth().padding(bottom = 28.dp)),
            Arrangement.spacedBy(44.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
        ) {
            Squishy(
                "hang-up", stringResource(R.string.hang_up), 200f, Modifier.size(92.dp), pieces = { pebble(Toys.BERRY, Toys.clay(Toys.handset(84f), Toys.CREAM, 13f)) },
                onPress = {
                    den.speaker.effect(Effect.HANG_UP)
                    if (answered) den.update { it.called(animal).copy(friend = animal.name) }
                    den.go(Room.PHONE)
                },
            )
            if (!answered) Box(Modifier.graphicsLayer { val s = 1f + 0.10f * kotlin.math.abs(kotlin.math.sin(den.time.floatValue * 5f)) * den.alive; scaleX = s; scaleY = s }) {
                Squishy("answer", stringResource(R.string.answer), 200f, Modifier.size(92.dp), pieces = { pebble(Toys.GRASS, Toys.clay(Toys.handsetUp(88f), Toys.CREAM, 13f)) }, onPress = { answered = true })
            }
        }
    }
}
