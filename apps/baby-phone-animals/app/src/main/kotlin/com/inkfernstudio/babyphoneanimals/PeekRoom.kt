package com.inkfernstudio.babyphoneanimals

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.inkfernstudio.babyphoneanimals.logic.Animal
import com.inkfernstudio.babyphoneanimals.logic.Peek
import com.inkfernstudio.babyphoneanimals.logic.clay.Toys
import com.inkfernstudio.babyphoneanimals.logic.clay.join
import com.inkfernstudio.babyphoneanimals.logic.clay.slab
import com.inkfernstudio.babyphoneanimals.logic.sound.Effect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Peekaboo: six felt pockets, and the tips of some ears. When everyone is found they all dance, then hide again. */
@Composable
fun PeekRoom() {
    val den = LocalDen.current
    val peek = den.home.peek
    val stars = remember(peek.round) { List(Peek.POCKETS) { PuppetState() } }
    LaunchedEffect(peek.round, peek.everyoneFound) {
        if (!peek.everyoneFound) return@LaunchedEffect
        delay(1100)
        den.speaker.effect(Effect.BABY)
        stars.forEach { launch { it.dance.animateTo(1f, tween(250)) } }
        delay(3600)
        den.speaker.effect(Effect.RUSTLE)
        den.update { it.copy(peek = it.peek.again()) }
    }
    BoxWithConstraints(Modifier.fillMaxSize().padding(8.dp)) {
        val columns = if (maxWidth > maxHeight) 3 else 2
        Column(Modifier.fillMaxSize()) {
            (0 until Peek.POCKETS).chunked(columns).forEach { line ->
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    line.forEach { pocket ->
                        key(peek.round) {
                            Pocket(pocket, peek.hidden[pocket], pocket in peek.open, stars[pocket], Modifier.weight(1f).fillMaxHeight()) {
                                den.update { it.copy(peek = it.peek.tap(pocket)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val cloth = listOf(0xFF4E8C8CL, 0xFFD9785FL, 0xFFD9785FL, 0xFF4E8C8CL, 0xFF4E8C8CL, 0xFFD9785FL)

@Composable
private fun Pocket(index: Int, animal: Animal, open: Boolean, state: PuppetState, modifier: Modifier, found: () -> Unit) {
    val den = LocalDen.current
    val scope = rememberCoroutineScope()
    val out = remember { Animatable(if (open) 1f else 0f) }
    LaunchedEffect(open) { if (open) out.animateTo(1f, spring(0.48f, 230f)) }
    // Whoever still hides fidgets now and then.
    LaunchedEffect(open) {
        while (!open) {
            delay(2200L + index * 900L)
            if (den.alive > 0f) {
                out.animateTo(0.14f, tween(220))
                out.animateTo(0f, spring(0.4f, 300f))
            }
        }
    }
    val label = if (open) animal.label() else stringResource(R.string.pocket, index + 1)
    BoxWithConstraints(
        modifier.poke(label, remember { Finger() }, 200f) {
            if (!open) {
                den.speaker.effect(Effect.RUSTLE)
                found()
            }
            state.talk = den.speaker.voice(animal)
            scope.launch { state.hop(50f) }
        },
        Alignment.Center,
    ) {
        val side = min(maxWidth * 0.98f, maxHeight * 0.82f)
        val pocketHeight = side * 0.56f
        val face = side * 0.88f
        Box(Modifier.width(side).height(side * 1.2f)) {
            // Everything below the pocket's bottom edge stays out of sight.
            Box(Modifier.fillMaxWidth().height(side * 1.2f - 14.dp).clipToBounds()) {
                Box(
                    Modifier.align(Alignment.TopCenter).size(face).graphicsLayer {
                        val hidden = (side * 1.2f - pocketHeight - face * 0.17f).toPx()
                        val shown = (side * 1.2f - pocketHeight - face * 0.74f).toPx()
                        // A little smaller while hiding, so nothing sticks out at the sides.
                        val s = 0.82f + 0.18f * out.value
                        scaleX = s
                        translationY = hidden + (shown - hidden) * out.value - state.lift.value * density * 0.25f
                    },
                ) { PuppetView(animal, state, Modifier.fillMaxSize(), Frame.FACE) }
            }
            Lump("pocket-${cloth[index]}", 200f, Modifier.align(Alignment.BottomCenter).offset(y = 0.dp).size(side, pocketHeight)) {
                Toys.sewn(join(20f, slab(0f, -26f, 182f, 46f, 14f), slab(0f, 6f, 176f, 88f, 40f)), cloth[index], Toys.CREAM, 9f, 0.6f, 1.6f, 9f) +
                    Toys.clay(slab(0f, -40f, 190f, 17f, 8.5f), Toys.CREAM, 7f, 0.45f, 0.4f)
            }
        }
    }
}
