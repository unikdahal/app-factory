package com.inkfernstudio.babyphoneanimals

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import com.inkfernstudio.babyphoneanimals.logic.Animal
import com.inkfernstudio.babyphoneanimals.logic.clay.Mood
import com.inkfernstudio.babyphoneanimals.logic.clay.Motion
import com.inkfernstudio.babyphoneanimals.logic.clay.Part
import kotlin.math.min

/** How a puppet stands in its box: all of it, from the chest up, or only the head. */
enum class Frame { WHOLE, BUST, FACE }

/** What one puppet is doing. Each value moves by itself, so several things can happen at once. */
@Stable
class PuppetState {
    var talk by mutableStateOf<Talk?>(null)
    val finger = Finger()
    val squash = Animatable(0f)
    val lift = Animatable(0f)
    val sleep = Animatable(0f)
    val wave = Animatable(0f)
    val dance = Animatable(0f)
    val listen = Animatable(0f)
    val chew = Animatable(0f)
    val lookX = Animatable(0f)
    val lookY = Animatable(0f)

    fun mood(time: Float, alive: Float, baby: Boolean = false) = Mood(
        time, talk?.mouth() ?: 0f, sleep.value, wave.value, dance.value, listen.value, chew.value,
        lookX.value, lookY.value, squash.value + finger.depth.value * 0.22f, lift.value, alive, if (baby) 1f else 0f,
    )

    /** Squash, jump, land. */
    suspend fun hop(height: Float = 95f) {
        squash.animateTo(0.75f, tween(85))
        squash.animateTo(-0.45f, tween(90))
        lift.animateTo(height, tween(170, easing = FastOutSlowInEasing))
        lift.animateTo(0f, tween(150))
        squash.snapTo(0.7f)
        squash.animateTo(0f, spring(0.32f, 420f))
    }

    suspend fun look(x: Float, y: Float) {
        lookX.animateTo(x.coerceIn(-1f, 1f), spring(0.8f, 260f))
        lookY.animateTo(y.coerceIn(-1f, 1f), spring(0.8f, 260f))
    }
}

/** Where a puppet's own 0,0 is in a box, and pixels for one unit. */
class Stand(val origin: Offset, val unit: Float)

fun stand(frame: Frame, w: Float, h: Float, faceY: Float, faceSize: Float): Stand = when (frame) {
    Frame.WHOLE -> min(w / 1060f, h / 1050f).let { Stand(Offset(w / 2, h - 34f * it), it) }.let { Stand(it.origin - Offset(0f, 1000f * it.unit), it.unit) }
    Frame.BUST -> min(w / 900f, h / (faceSize * 1.04f)).let { Stand(Offset(w / 2, h * 0.60f - faceY * 1.04f * it), it) }
    Frame.FACE -> (min(w, h) / (faceSize * 1.06f)).let { Stand(Offset(w / 2, h / 2 - (faceY - 8f) * it), it) }
}

fun smallScale(screenWidth: Float) = (screenWidth / 1080f * 0.42f).coerceIn(0.28f, 0.55f)

/** Touching a puppet dents it exactly where the finger is. */
fun Modifier.pokePuppet(label: String, animal: Animal, state: PuppetState, frame: Frame, onPress: () -> Unit): Modifier =
    poke(label, state.finger, 1000f, null, { at, size ->
        val puppet = Studio.known(animal)
        if (puppet == null) {
            Offset(0f, 500f)
        } else {
            val s = stand(frame, size.width.toFloat(), size.height.toFloat(), puppet.faceY, puppet.faceSize)
            (at - s.origin) / s.unit
        }
    }, onPress)

private val headOnly = setOf(Part.BACK, Part.EAR_LEFT, Part.EAR_RIGHT, Part.HEAD, Part.SMILE, Part.MOUTH, Part.NOSE, Part.EYES, Part.LIDS, Part.TOP)

@Composable
fun PuppetView(animal: Animal, state: PuppetState, modifier: Modifier = Modifier, frame: Frame = Frame.WHOLE, large: Boolean = false, size: Float = 1f, baby: Boolean = false) {
    val den = LocalDen.current
    val evening = LocalEvening.current
    val press = remember { ClayPress() }
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val screen = LocalConfiguration.current.smallestScreenWidthDp * density.density
        val quick by remember(animal) { Studio.small(animal, smallScale(screen)) }
        val fine = if (large) remember(animal) { Studio.large(animal, (screen / 1080f * 0.86f).coerceIn(0.5f, 1f)) }.value else null
        val live = fine ?: quick
        val pop = remember { Animatable(0.7f) }
        val here = live != null
        androidx.compose.runtime.LaunchedEffect(here) { if (here) pop.animateTo(1f, spring(0.42f, 260f)) }
        Box(
            Modifier.matchParentSize().drawBehind {
                val puppet = live ?: return@drawBehind
                val s = stand(frame, this.size.width, this.size.height, puppet.puppet.faceY, puppet.puppet.faceSize)
                val grow = pop.value * size
                val foot = if (frame == Frame.WHOLE) 1000f else puppet.puppet.faceY
                val unit = s.unit * grow
                val origin = Offset(s.origin.x, s.origin.y + foot * (s.unit - unit))
                val mood = state.mood(den.time.floatValue, den.alive, baby)
                if (frame == Frame.WHOLE) {
                    tableShadow(Offset(origin.x, origin.y + 992f * unit), 760f * unit * (1f - mood.lift / 420f), 1f - mood.lift / 260f)
                }
                with(press) {
                    for ((limb, image) in puppet.limbs) {
                        if (frame == Frame.FACE && limb.part !in headOnly) continue
                        val placed = Motion.place(animal, limb, mood)
                        if (placed.alpha <= 0f) continue
                        clay(image, origin, unit, placed.matrix, state.finger, 230f, evening, placed.alpha, if (large) 12 else 6)
                    }
                    hollow(state.finger, origin, unit, 170f)
                }
            },
        )
    }
}
