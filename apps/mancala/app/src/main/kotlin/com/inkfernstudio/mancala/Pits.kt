package com.inkfernstudio.mancala

import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.semantics.*
import com.inkfernstudio.mancala.logic.*
import dev.factory.ui.*
import kotlin.math.*
import kotlinx.coroutines.*

class Flight(val from: Int, val to: Int, val fraction: () -> Float)

@Composable
fun Drops(
    b: Board,
    pit: Int,
    delayMs: Int,
    repeatMove: Boolean = false,
    wood: Int = 0,
    seed: Int = 0,
    sound: Boolean = false,
    finish: () -> Unit = {},
) {
    var frame by remember(b, pit) { mutableStateOf(b) }
    var mark by remember(b, pit) { mutableStateOf(pit) }
    var step by remember { mutableIntStateOf(0) }
    val travel = remember { androidx.compose.animation.core.Animatable(0f) }
    var flight by remember { mutableStateOf<Flight?>(null) }
    if (sound) DropSound(seed, step)
    val latest by rememberUpdatedState(finish)
    LaunchedEffect(b, pit) {
        do {
            mark = pit
            frame = b
            delay(delayMs.toLong() * 2)
            val frames = b.frames(pit)
            for ((i, view) in frames) {
                val duration = minOf(delayMs, 8000 / frames.size)
                travel.snapTo(0f)
                flight = Flight(mark, i) { travel.value }
                travel.animateTo(
                    1f,
                    androidx.compose.animation.core.tween(
                        duration * 4 / 5,
                        easing = androidx.compose.animation.core.LinearEasing,
                    ),
                )
                flight = null
                mark = i
                frame = view
                step++
                delay(duration.toLong() / 5)
            }
            frame = b.play(pit)
            delay(if (repeatMove) 1200L else 100L)
        } while (repeatMove)
        latest()
    }
    PitBoard(frame, mark = mark, wood = wood, seed = seed, flight = flight, inMatch = !repeatMove)
}
