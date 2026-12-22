package com.inkfernstudio.drawinggrid

import android.graphics.BitmapFactory
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringArrayResource as names
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import com.inkfernstudio.drawinggrid.logic.*
import dev.factory.ui.*
import kotlinx.coroutines.*

@Composable
fun DrawingTheme(night: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CollectionTheme(
        Palette(0xfffaf9f3, 0xffffffff, 0xff163531, 0xff116253, 0xffd9eee3),
        Palette(0xff0e201e, 0xff182e2a, 0xfff4f0df, 0xff9cdec8, 0xff23463e),
        night,
        content,
    )
}

@Composable
fun Plume() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val accent = MaterialTheme.colorScheme.primary
        Box(
            Modifier.size(31.dp).background(accent, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(Symbol.Grid, 20.dp, MaterialTheme.colorScheme.onPrimary)
            Box(
                Modifier.size(11.dp)
                    .align(Alignment.BottomEnd)
                    .background(Color(0xfff2aa6b), CircleShape)
            )
        }
        Text(
            str(R.string.brand),
            fontSize = 25.sp,
            letterSpacing = (-.8).sp,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun Art(id: Int, description: String, modifier: Modifier) {
    val resources = LocalResources.current
    val art by
        produceState<ImageBitmap?>(null, id) {
            value =
                withTimeoutOrNull(5000) {
                    withContext(Dispatchers.IO) {
                        BitmapFactory.decodeResource(
                                resources,
                                id,
                                BitmapFactory.Options().apply {
                                    inSampleSize = if (id == R.drawable.ridgeline) 1 else 2
                                },
                            )
                            ?.asImageBitmap()
                    }
                }
        }
    Box(modifier.background(Color(0xfffff6de))) {
        val lift = remember(id) { androidx.compose.animation.core.Animatable(0f) }
        LaunchedEffect(art) {
            if (art != null) lift.animateTo(1f, androidx.compose.animation.core.tween(360))
        }
        art?.let {
            Image(
                it,
                description,
                Modifier.fillMaxSize().graphicsLayer {
                    val t = 1f - lift.value
                    scaleX = 1f + .05f * t
                    scaleY = scaleX
                    rotationX = 9f * t
                    cameraDistance = density * 14f
                    alpha = lift.value
                },
                contentScale =
                    if (id == R.drawable.ridgeline) ContentScale.Crop else ContentScale.Fit,
            )
        }
    }
}

@Composable
fun Gallery(home: Boolean, open: (Int) -> Unit) {
    val labels = names(R.array.subjects)
    if (home) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val single =
                maxWidth < 330.dp ||
                    androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f
            FlowRow(
                Modifier.fillMaxWidth(),
                maxItemsInEachRow = if (single) 1 else 2,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (i in listOf(0, 12)) {
                    Row(
                        Modifier.weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable(role = Role.Button) { open(i) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Art(
                            subjects[i],
                            labels[i],
                            Modifier.size(62.dp).clip(RoundedCornerShape(12.dp)),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(labels[i], style = MaterialTheme.typography.titleMedium)
                            Text(
                                str(R.string.cellsize, lessons[i], lessons[i]),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        return
    }
    for (row in labels.indices step 2) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(2) { off ->
                val i = row + off
                val name = labels[i]
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).clickable { open(i) },
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box {
                        Art(
                            subjects[i],
                            name,
                            Modifier.fillMaxWidth()
                                .aspectRatio(1.3f)
                                .clip(RoundedCornerShape(18.dp)),
                        )
                        Text(
                            str(R.string.cellsize, lessons[i], lessons[i]),
                            Modifier.align(Alignment.BottomStart)
                                .padding(7.dp)
                                .background(Color(0xf5ffffff), CircleShape)
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xff163531),
                        )
                    }
                    Text(
                        name,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 5.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun EaselHome(
    recent: Boolean,
    pick: () -> Unit,
    sample: () -> Unit,
    course: () -> Unit,
    lesson: (Int) -> Unit,
    projects: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    AdaptivePair(
        primary = {
            Column(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xff103e37))
            ) {
                val compact =
                    androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 500
                val choosePhoto: @Composable () -> Unit = {
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(onClick = pick, role = Role.Button)
                            .heightIn(min = 72.dp)
                            .padding(15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier.size(42.dp).background(Color(0xfff6cb97), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Glyph(Symbol.Plus, 22.dp, Color(0xff103e37))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                str(R.string.choose),
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                color = Color.White,
                            )
                            Text(
                                str(R.string.photo_title),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xffb3dace),
                            )
                        }
                        Glyph(Symbol.Next, 18.dp, Color.White)
                    }
                }
                if (compact) choosePhoto()
                val scene = if (compact) Modifier.height(78.dp) else Modifier.aspectRatio(1.92f)
                Box(Modifier.fillMaxWidth().then(scene).clickable(onClick = sample)) {
                    Art(R.drawable.ridgeline, str(R.string.scene_title), Modifier.fillMaxSize())
                    Canvas(Modifier.fillMaxSize()) {
                        val ink = Color.White.copy(.66f)
                        for (i in 1..5) drawLine(
                            ink,
                            Offset(size.width * i / 6, 0f),
                            Offset(size.width * i / 6, size.height),
                            1.dp.toPx(),
                        )
                        for (i in 1..2) drawLine(
                            ink,
                            Offset(0f, size.height * i / 3),
                            Offset(size.width, size.height * i / 3),
                            1.dp.toPx(),
                        )
                    }
                    Row(
                        Modifier.align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .background(Color(0xd4133231), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            str(R.string.try_scene),
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Glyph(Symbol.UpRight, 14.dp, Color.White)
                    }
                }
                if (!compact) choosePhoto()
            }
        },
        secondary = {
            if (recent) {
                Text(
                    str(R.string.recent),
                    fontFamily = FontFamily.Serif,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp),
                )
                projects()
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    str(R.string.lesson_heading),
                    Modifier.weight(1f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-.5).sp,
                )
                TextButton(onClick = course) {
                    Text(str(R.string.all_lessons))
                    Glyph(Symbol.Next, 16.dp, scheme.primary)
                }
            }
            Gallery(true, lesson)
        },
    )
}
