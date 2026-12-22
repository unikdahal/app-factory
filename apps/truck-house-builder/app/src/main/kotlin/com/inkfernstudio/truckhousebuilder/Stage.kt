package com.inkfernstudio.truckhousebuilder

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.inkfernstudio.truckhousebuilder.play.Director
import com.inkfernstudio.truckhousebuilder.play.Room
import com.inkfernstudio.truckhousebuilder.play.Target
import kotlin.math.min
import kotlin.math.roundToInt

/** Shows the game: one canvas that is drawn on every frame, with an invisible button over everything that can be touched. */
@Composable
fun Stage(director: Director, playing: Boolean, onNight: (Boolean) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val direction = LocalLayoutDirection.current
        // On a tablet everything grows, so it stays as easy to hit and to see.
        val unit = (min(maxWidth.value, maxHeight.value) / 420f).coerceAtLeast(1f)
        val pixels = unit * density.density
        val insets = WindowInsets.safeDrawing
        val room = Room(
            maxWidth.value / unit,
            maxHeight.value / unit,
            insets.getTop(density) / pixels,
            insets.getBottom(density) / pixels,
            maxOf(insets.getLeft(density, direction), insets.getRight(density, direction)) / pixels,
            density.fontScale,
        )
        SideEffect { director.fit(room) }
        val drawer = remember { Drawer() }
        val pen = remember { CanvasPen(drawer) }
        var frame by remember { mutableLongStateOf(0L) }
        var targets by remember { mutableStateOf(emptyList<Target>()) }

        LaunchedEffect(director, playing) {
            var last = 0L
            var seen = emptyList<Target>()
            var waited = 0
            while (playing) withFrameNanos { now ->
                if (last != 0L) director.update((now - last) / 1e9f)
                last = now
                frame++
                onNight(director.dusk > 0.5f)
                if (frame % 8 == 0L) {
                    // Things that move only get a new place for the screen reader when they rest, or now and then.
                    val found = director.targets().map(::rounded)
                    waited = if (found == targets) 0 else waited + 1
                    if (found != targets && (found == seen || waited > 6)) { targets = found; waited = 0 }
                    seen = found
                }
            }
        }

        Box(
            Modifier.fillMaxSize().pointerInput(director, unit) {
                fun Offset.x() = x / pixels
                fun Offset.y() = y / pixels
                awaitPointerEventScope {
                    try {
                        while (true) {
                            for (c in awaitPointerEvent().changes) {
                                when {
                                    c.changedToDownIgnoreConsumed() -> director.down(c.id.value, c.position.x(), c.position.y())
                                    c.changedToUpIgnoreConsumed() -> director.up(c.id.value, c.position.x(), c.position.y())
                                    c.pressed -> {
                                        for (h in c.historical) director.move(c.id.value, h.position.x(), h.position.y())
                                        director.move(c.id.value, c.position.x(), c.position.y())
                                    }
                                }
                                c.consume()
                            }
                        }
                    } finally {
                        director.cancel()
                    }
                }
            },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawer.frame = frame
                drawIntoCanvas {
                    pen.canvas = it.nativeCanvas
                    pen.detail = 1f
                    pen.save()
                    pen.camera(pixels)
                    director.draw(pen)
                    pen.restore()
                }
            }
            for (t in targets) key(t.id) {
                with(density) {
                    Box(
                        Modifier.offset((t.box.left * pixels).toDp(), (t.box.top * pixels).toDp())
                            .size((t.box.width * pixels).toDp(), (t.box.height * pixels).toDp())
                            .semantics {
                                contentDescription = t.label
                                role = Role.Button
                                if (t.on) selected = true
                                onClick { director.activate(t.id); true }
                            },
                    )
                }
            }
        }
    }
}

private fun rounded(t: Target): Target {
    fun r(v: Float) = (v / 4).roundToInt() * 4f
    return t.copy(box = com.inkfernstudio.truckhousebuilder.paper.Box(r(t.box.left), r(t.box.top), r(t.box.right), r(t.box.bottom)))
}
