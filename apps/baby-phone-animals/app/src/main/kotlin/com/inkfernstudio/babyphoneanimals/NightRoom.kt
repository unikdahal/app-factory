package com.inkfernstudio.babyphoneanimals

import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.inkfernstudio.babyphoneanimals.logic.Animal
import com.inkfernstudio.babyphoneanimals.logic.Lullaby
import com.inkfernstudio.babyphoneanimals.logic.Xylophone
import com.inkfernstudio.babyphoneanimals.logic.clay.Toys
import com.inkfernstudio.babyphoneanimals.logic.clay.ell
import com.inkfernstudio.babyphoneanimals.logic.clay.moved
import com.inkfernstudio.babyphoneanimals.logic.clay.snake
import com.inkfernstudio.babyphoneanimals.logic.sound.Effect
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Bedtime: three friends asleep, a music box in the moon and stars that ring softly. */
@Composable
fun NightRoom(askGrownUp: () -> Unit) {
    val den = LocalDen.current
    val scope = rememberCoroutineScope()
    var playing by remember { mutableStateOf(true) }
    val stars = remember { List(5) { Finger() } }
    val sleepers = remember {
        val first = den.friend.ordinal
        listOf(1, 0, 2).map { Animal.entries[(first + it) % Animal.entries.size] }
    }
    val states = remember { List(3) { PuppetState() } }
    LaunchedEffect(Unit) { states.forEach { launch { it.sleep.snapTo(1f) } } }
    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        delay(700)
        while (true) {
            Lullaby.notes.forEachIndexed { i, (bar, beats) ->
                den.speaker.effect(Effect.CHIME, Xylophone.pitch(bar).toFloat(), 0.8f)
                if (beats > 1) stars[i % stars.size].tap(scope)
                delay(Lullaby.BEAT * beats)
            }
            delay(4_000)
        }
    }
    CompositionLocalProvider(LocalEvening provides true) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth > maxHeight
            val moon = if (wide) maxHeight * 0.40f else maxWidth * 0.50f
            Box(
                Modifier.fillMaxSize().drawBehind {
                    val at = Offset(size.width * if (wide) 0.5f else 0.5f, size.height * if (wide) 0.26f else 0.27f)
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE3A0).copy(alpha = 0.34f), Color.Transparent), at, size.minDimension * 0.62f), size.minDimension * 0.62f, at)
                },
            )
            Lump("hill", 1000f, Modifier.align(Alignment.BottomCenter).size(maxWidth, maxHeight * if (wide) 0.40f else 0.30f), bakeAt = 0.7f) {
                val tall = 1000f * (if (wide) maxHeight * 0.40f else maxHeight * 0.30f).value / maxWidth.value
                Toys.sewn(ell(0f, tall * 0.62f, 640f, tall * 0.95f), 0xFF56648F, 0xFF98A5CC, 26f, 0.5f, 4f, 26f)
            }
            // Five stars on strings. Each has its own note.
            stars.forEachIndexed { i, finger ->
                val side = 72.dp
                val x = if (wide) maxWidth * listOf(0.10f, 0.24f, 0.70f, 0.82f, 0.36f)[i] else maxWidth * listOf(0.02f, 0.19f, 0.64f, 0.80f, 0.41f)[i]
                val y = if (wide) maxHeight * listOf(0.22f, 0.40f, 0.36f, 0.16f, 0.02f)[i] else maxHeight * listOf(0.23f, 0.06f, 0.05f, 0.21f, 0.43f)[i]
                Box(
                    Modifier.offset(x, y).graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, -1.5f)
                        rotationZ = (sin(den.time.floatValue * 0.9f + i * 1.3f) * 2.4f) * den.alive + finger.depth.value * 7f
                    }.drawBehind {
                        if (i != 4) drawLine(Color(0xFFCFC6DE).copy(alpha = 0.55f), Offset(size.width / 2, -y.toPx() - 40f), Offset(size.width / 2, size.height * 0.24f), 1.6.dp.toPx())
                    },
                ) {
                    Squishy(
                        "night-star-${i % 2}", stringResource(R.string.night_star, i + 1), 200f, Modifier.size(side), finger,
                        pieces = { listOf(Toys.clay(Toys.star(0f, 0f, if (i % 2 == 0) 78f else 66f), if (i % 2 == 0) 0xFFF7D47A else 0xFFF3EBDD, 34f, 0.6f, 0.6f)) },
                        onPress = { den.speaker.effect(Effect.CHIME, floatArrayOf(1f, 1.125f, 1.25f, 1.5f, 1.6818f)[i]) },
                    )
                }
            }
            Squishy(
                "moon-$playing", stringResource(if (playing) R.string.music_stop else R.string.music_start), 220f,
                Modifier.align(Alignment.TopCenter).offset(y = maxHeight * if (wide) 0.05f else 0.13f).size(moon),
                pieces = {
                    listOf(Toys.clay(moved(Toys.moon(98f), -14f, 0f), 0xFFF8D882, 46f, 0.8f, 1.1f)) + if (playing) {
                        listOf(
                            Toys.clay(snake(3.4f, 3.4f, -66f, -14f, -54f, -6f, -40f, -13f), 0xFF9A7434, 3f, 0.15f, 0f),
                            Toys.clay(snake(3f, 3f, -52f, 30f, -38f, 38f, -24f, 34f), 0xFF9A7434, 3f, 0.15f, 0f),
                            Toys.clay(ell(-74f, 18f, 11f, 8f), 0xFFF1AE73, 6f, 0.05f, 0f),
                        )
                    } else {
                        listOf(
                            Toys.clay(ell(-54f, -10f, 7f, 9f), 0xFF5C4430, 7f, 0.15f, 0f),
                            Toys.clay(snake(3f, 3f, -52f, 30f, -38f, 38f, -24f, 34f), 0xFF9A7434, 3f, 0.15f, 0f),
                            Toys.clay(ell(-74f, 18f, 11f, 8f), 0xFFF1AE73, 6f, 0.05f, 0f),
                        )
                    }
                },
                onPress = { playing = !playing },
            )
            sleepers.forEachIndexed { i, animal ->
                val big = i == 1
                val size = if (wide) maxHeight * (if (big) 0.58f else 0.46f) else maxWidth * (if (big) 0.56f else 0.44f)
                val x = when (i) {
                    0 -> maxWidth * if (wide) 0.20f else -0.04f
                    1 -> (maxWidth - size) / 2
                    else -> maxWidth * (if (wide) 0.80f else 1.04f) - size
                }
                val label = stringResource(R.string.sleeping, animal.label())
                Box(
                    Modifier.align(Alignment.BottomStart).offset(x, if (big) (-6).dp else (-34).dp).size(size).pokePuppet(label, animal, states[i], Frame.WHOLE) {
                        den.speaker.effect(Effect.SNORE, 1f + i * 0.12f)
                        scope.launch {
                            states[i].squash.animateTo(0.5f)
                            states[i].squash.animateTo(0f, spring(0.3f, 300f))
                        }
                    },
                ) { PuppetView(animal, states[i], Modifier.fillMaxSize(), Frame.WHOLE) }
            }
            if (den.clock.asleep) GrownUpKey(Modifier.align(Alignment.TopEnd).padding(8.dp), askGrownUp)
        }
    }
}

