package com.inkfernstudio.glowcolouring

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inkfernstudio.glowcolouring.logic.Entry
import com.inkfernstudio.glowcolouring.logic.Light
import com.inkfernstudio.glowcolouring.logic.PageBook

/** Everything made so far, hung up on strings. */
@Composable
fun WallScreen(studio: Studio) {
    val hung = studio.shelf.hung
    NightScene(Modifier.fillMaxSize(), hills = .1f) {
        Column(Modifier.fillMaxSize()) {
            Header(stringResource(R.string.my_pictures), Light.ORCHID, { studio.go(Route.Home) })
            if (hung.isEmpty()) {
                Nothing(studio, Modifier.weight(1f))
            } else {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), Alignment.TopCenter) {
                    val columns = if (maxWidth > maxHeight) 4 else if (maxWidth > 600.dp) 3 else 2
                    val side = (maxWidth - 28.dp - 16.dp * (columns - 1)) / columns
                    val foot = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
                    LazyVerticalGrid(
                        GridCells.Fixed(columns),
                        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                        contentPadding = PaddingValues(14.dp, 16.dp, 14.dp, foot + 110.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(22.dp),
                    ) {
                        items(hung, key = { it.id }) { entry ->
                            val page = PageBook.find(entry.page)
                            val light = page?.world?.light ?: Light.ROSE
                            val name = page?.let { pageName(it) } ?: stringResource(R.string.my_drawing)
                            Box(
                                Modifier.animateItem().aspectRatio(1f)
                                    .lamp(name, light.note) { studio.show(entry) }
                                    .drawBehind {
                                        for (x in listOf(.28f, .72f)) {
                                            drawLine(tint(0x5A6BC0), Offset(size.width * x, -24.dp.toPx()), Offset(size.width * x, 0f), 2.2.dp.toPx(), StrokeCap.Round)
                                        }
                                        pane(light, 26.dp.toPx())
                                    }
                                    .clip(RoundedCornerShape(26.dp)),
                            ) {
                                Thumb(studio, page, entry, side, Modifier.fillMaxSize())
                                Box(Modifier.fillMaxSize().border(2.4.dp, tint(mix(light.rgb, Night.WHITE, .45f)), RoundedCornerShape(26.dp)))
                                if (entry.done) Box(Modifier.align(Alignment.BottomEnd).padding(9.dp)) { StarLight(true, Light.HONEY, 30.dp) }
                            }
                        }
                    }
                }
            }
        }
        PutBack(studio, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun Nothing(studio: Studio, modifier: Modifier) {
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp), Arrangement.spacedBy(14.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        Moth(150.dp)
        NeonText(stringResource(R.string.wall_empty), Light.HONEY, 20.dp)
        Text(stringResource(R.string.wall_empty_more), color = tint(0xC3CCF2), fontSize = 18.sp, textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            GlassLamp(Sign.BRUSH, stringResource(R.string.draw), on = true, light = Light.ROSE, size = 84.dp) { studio.draw() }
            GlassLamp(Sign.FILL, stringResource(R.string.start_page, pageName(PageBook.all.first())), on = true, light = Light.LAGOON, size = 84.dp) { studio.color(PageBook.all.first()) }
        }
    }
}

/** Shows up after a picture was taken down, and stays until the child leaves the wall. */
@Composable
private fun PutBack(studio: Studio, modifier: Modifier) {
    var last by remember { mutableStateOf<Entry?>(null) }
    studio.removed?.let { last = it }
    AnimatedVisibility(studio.removed != null, modifier, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
        val entry = last ?: return@AnimatedVisibility
        val foot = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
        Row(
            Modifier.padding(start = 14.dp, end = 14.dp, bottom = foot + 14.dp).height(84.dp)
                .lamp(stringResource(R.string.put_back), Light.LIME.note) { studio.restore(entry) }
                .drawBehind { pane(Light.LIME, 28.dp.toPx()) }
                .padding(horizontal = 14.dp),
            Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
        ) {
            Thumb(studio, PageBook.find(entry.page), entry, 60.dp, Modifier.size(60.dp).clip(RoundedCornerShape(14.dp)))
            NeonText(stringResource(R.string.put_back), Light.LIME, 18.dp)
        }
    }
}
