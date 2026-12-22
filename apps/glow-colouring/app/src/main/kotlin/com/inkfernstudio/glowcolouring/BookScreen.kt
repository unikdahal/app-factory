package com.inkfernstudio.glowcolouring

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.inkfernstudio.glowcolouring.logic.Light
import com.inkfernstudio.glowcolouring.logic.Page
import com.inkfernstudio.glowcolouring.logic.PageBook
import com.inkfernstudio.glowcolouring.logic.World

@Composable
fun pageName(page: Page): String = stringResource(
    when (page.id) {
        "fox" -> R.string.page_fox
        "owl" -> R.string.page_owl
        "turtle" -> R.string.page_turtle
        "elephant" -> R.string.page_elephant
        "whale" -> R.string.page_whale
        "hedgehog" -> R.string.page_hedgehog
        "camper" -> R.string.page_camper
        "train" -> R.string.page_train
        "sailboat" -> R.string.page_sailboat
        "tractor" -> R.string.page_tractor
        "balloon" -> R.string.page_balloon
        "helicopter" -> R.string.page_helicopter
        "rocket" -> R.string.page_rocket
        "planets" -> R.string.page_planet
        "astronaut" -> R.string.page_astronaut
        "saucer" -> R.string.page_saucer
        "robot" -> R.string.page_robot
        "moon" -> R.string.page_moon
        "sunflower" -> R.string.page_flower
        "butterfly" -> R.string.page_butterfly
        "toadstool" -> R.string.page_mushroom
        "tree" -> R.string.page_tree
        "snail" -> R.string.page_snail
        else -> R.string.page_rainbow
    },
)

/** The top of every screen with a list: the way home and a neon title. */
@Composable
fun Header(title: String, light: Light, onHome: () -> Unit, extra: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)).padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassLamp(Sign.HOME, stringResource(R.string.home), light = light, onClick = onHome)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            NeonText(title, light, 22.dp, title = true)
            extra()
        }
        Gap(56.dp, 56.dp)
    }
}

@Composable
fun BookScreen(studio: Studio, world: World) {
    val pages = remember(world) { PageBook.of(world) }
    val shelf = studio.shelf
    NightScene(Modifier.fillMaxSize(), hills = .1f) {
        Column(Modifier.fillMaxSize()) {
            Header(stringResource(world.title), world.light, { studio.go(Route.Home) }) {
                StarRow(shelf.lit(world), pages.size, world.light, side = 22.dp)
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), Alignment.TopCenter) {
                val columns = if (maxWidth > maxHeight) 3 else if (maxWidth > 600.dp) 3 else 2
                val side = (maxWidth - 28.dp - 16.dp * (columns - 1)) / columns
                val foot = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
                LazyVerticalGrid(
                    GridCells.Fixed(columns),
                    Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                    contentPadding = PaddingValues(14.dp, 14.dp, 14.dp, foot + 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    items(pages, key = { it.id }) { page ->
                        val open = shelf.open(page.id)
                        val entry = open ?: shelf.latest(page.id)
                        val done = page.id in shelf.stars
                        val name = pageName(page)
                        val label = when {
                            entry == null -> name
                            entry.done -> stringResource(R.string.page_done, name)
                            else -> stringResource(R.string.page_begun, name)
                        }
                        Box(
                            Modifier.aspectRatio(1f)
                                .lamp(label, Light.entries[pages.indexOf(page) + 4].note) { if (entry != null) studio.open(entry) else studio.color(page) }
                                .drawBehind {
                                    // Two loops of string that the picture hangs from.
                                    for (x in listOf(.28f, .72f)) {
                                        drawLine(tint(0x5A6BC0), Offset(size.width * x, -22.dp.toPx()), Offset(size.width * x, 0f), 2.2.dp.toPx(), StrokeCap.Round)
                                    }
                                    pane(world.light, 26.dp.toPx())
                                }
                                .clip(RoundedCornerShape(26.dp)),
                        ) {
                            Thumb(studio, page, entry, side, Modifier.fillMaxSize())
                            Box(Modifier.fillMaxSize().border(2.4.dp, tint(mix(world.light.rgb, Night.WHITE, .45f)), RoundedCornerShape(26.dp)))
                            if (done) Box(Modifier.align(Alignment.BottomEnd).padding(9.dp)) { StarLight(true, Light.HONEY, 30.dp) }
                        }
                    }
                }
            }
        }
    }
}
