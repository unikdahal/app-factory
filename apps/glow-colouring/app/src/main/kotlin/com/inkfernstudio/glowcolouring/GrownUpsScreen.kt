package com.inkfernstudio.glowcolouring

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inkfernstudio.glowcolouring.logic.Light
import com.inkfernstudio.glowcolouring.logic.PageBook
import dev.factory.ui.ParentalGate
import dev.factory.ui.rememberPrivacyLinks

private val INK = 0xE6EBFF
private val SOFT = 0xB9C4F0

/** Settings and small print, in the phone's own letters because these are for reading. */
@Composable
fun GrownUpsScreen(studio: Studio) {
    val wishes = studio.shelf.wishes
    val links = rememberPrivacyLinks(stringResource(R.string.privacy_url))
    var leave by remember { mutableStateOf<(() -> Unit)?>(null) }
    NightScene(Modifier.fillMaxSize(), hills = 0f) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Header(stringResource(R.string.grown_ups), Light.HONEY, { studio.go(Route.Home) })
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 72.dp),
                Arrangement.spacedBy(14.dp),
            ) {
                Card(stringResource(R.string.set_sound)) {
                    Switch(R.string.set_sounds, R.string.set_sounds_more, wishes.sound, Light.LAGOON) { studio.wish { copy(sound = it) } }
                    Switch(R.string.set_humming, R.string.set_humming_more, wishes.humming, Light.MINT) { studio.wish { copy(humming = it) } }
                    Switch(R.string.set_buzz, R.string.set_buzz_more, wishes.buzz, Light.LIME) { studio.wish { copy(buzz = it) } }
                    Switch(R.string.set_calm, R.string.set_calm_more, wishes.calm, Light.ORCHID) { studio.wish { copy(calm = it) } }
                }
                Card(stringResource(R.string.set_bedtime)) {
                    Words(stringResource(R.string.set_bedtime_more))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (minutes in listOf(0, 10, 20, 30, 45, 60)) {
                            val chosen = wishes.bedtime == minutes
                            Text(
                                if (minutes == 0) stringResource(R.string.bedtime_off) else stringResource(R.string.bedtime_minutes, minutes),
                                Modifier.clip(RoundedCornerShape(28.dp))
                                    .background(if (chosen) tint(Light.HONEY.rgb) else tint(0x26326E))
                                    .border(1.5.dp, if (chosen) tint(0xFFF3C4) else tint(Night.MOON, .5f), RoundedCornerShape(28.dp))
                                    .selectable(chosen, role = Role.RadioButton) {
                                        studio.wish { copy(bedtime = minutes) }
                                        studio.rest { com.inkfernstudio.glowcolouring.logic.Rest(if (minutes == 60) 3_600_000 else 0, System.currentTimeMillis()) }
                                    }
                                    .heightIn(min = 56.dp).padding(horizontal = 20.dp, vertical = 16.dp),
                                color = if (chosen) tint(Night.EYE) else tint(INK), fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                val trash = studio.shelf.trash.reversed()
                if (trash.isNotEmpty()) {
                    Card(stringResource(R.string.set_trash)) {
                        Words(pluralStringResource(R.plurals.set_trash_more, trash.size, trash.size))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (entry in trash) {
                                val page = PageBook.find(entry.page)
                                val name = page?.let { pageName(it) } ?: stringResource(R.string.my_drawing)
                                Thumb(
                                    studio, page, entry, 72.dp,
                                    Modifier.size(72.dp).lamp(stringResource(R.string.put_back_named, name), Light.LIME.note) { studio.restore(entry) }
                                        .clip(RoundedCornerShape(16.dp)).border(1.5.dp, tint(Night.MOON, .6f), RoundedCornerShape(16.dp)),
                                )
                            }
                        }
                    }
                }
                Card(stringResource(R.string.set_about)) {
                    Words(stringResource(R.string.about_text))
                    Link(stringResource(R.string.privacy)) { leave = links.policy }
                    links.adChoices?.let { choices -> Link(stringResource(R.string.ad_choices)) { leave = choices } }
                }
            }
        }
    }
    leave?.let { action ->
        ParentalGate(
            onPassed = {
                leave = null
                action()
            },
            onDismiss = { leave = null },
        )
    }
}

@Composable
private fun Card(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(tint(0x1B2560, .95f), tint(0x131B49, .95f))))
            .border(1.2.dp, tint(Night.MOON, .35f), RoundedCornerShape(26.dp)).padding(18.dp),
        Arrangement.spacedBy(12.dp),
    ) {
        Text(title, Modifier.semantics { heading() }, color = tint(mix(Light.HONEY.rgb, Night.WHITE, .3f)), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
private fun Words(text: String) = Text(text, color = tint(SOFT), fontSize = 16.sp, lineHeight = 23.sp)

@Composable
private fun Link(text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp)).background(tint(0x26326E, .7f)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        Arrangement.SpaceBetween, Alignment.CenterVertically,
    ) {
        Text(text, Modifier.weight(1f), color = tint(INK), fontSize = 17.sp, fontWeight = FontWeight.Medium)
        SignMark(Sign.BACK, SOFT, 22.dp, Modifier.graphicsLayer { scaleX = -1f })
    }
}

/** A light switch that is a small lantern on a wire. */
@Composable
private fun Switch(title: Int, more: Int, on: Boolean, light: Light, onChange: (Boolean) -> Unit) {
    val at by animateFloatAsState(if (on) 1f else 0f, label = "switch")
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp)).toggleable(on, role = Role.Switch, onValueChange = onChange).padding(vertical = 4.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), color = tint(INK), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(more), color = tint(SOFT), fontSize = 15.sp, lineHeight = 20.sp)
        }
        Canvas(Modifier.padding(horizontal = 10.dp).size(62.dp, 36.dp)) {
            val r = size.height / 2
            drawRoundRect(tint(mix(0x10173F, mix(light.rgb, Night.PAGE, .55f), at)), cornerRadius = CornerRadius(r))
            drawRoundRect(tint(mix(Night.MOON, light.rgb, at), .5f + .5f * at), cornerRadius = CornerRadius(r), style = Stroke(1.6.dp.toPx()))
            val middle = Offset(r + (size.width - 2 * r) * at, r)
            drawCircle(Brush.radialGradient(listOf(tint(light.rgb, .8f * at), Color.Transparent), middle, r * 1.45f), r * 1.45f, middle)
            drawCircle(tint(mix(0x7180C4, mix(light.rgb, Night.WHITE, .55f), at)), r * .72f, middle)
        }
    }
}

/** The end of the evening. Only a grown-up starts a new one. */
@Composable
fun GoodNight(onWake: () -> Unit) {
    var gate by remember { mutableStateOf(false) }
    val page = remember { PageBook.find("moon")!! }
    val lights = listOf(10, 3, 4, 15, 3, 1, 11, 8, 15, 10, 11, 9)
    Box(Modifier.fillMaxSize().background(tint(Night.PAGE)).clickable(enabled = true, onClickLabel = null) {}) {
        NightScene(Modifier.fillMaxSize(), hills = .12f) {
            BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp)) {
                val wide = maxWidth > maxHeight
                val half = maxWidth * .5f
                val side = if (wide) minOf(maxHeight, maxWidth * .45f) else minOf(maxWidth, maxHeight * .5f, 380.dp)
                val image = rememberProp(page, lights, with(LocalDensity.current) { side.roundToPx() })
                val moon = @Composable {
                    Box(Modifier.size(side)) {
                        image?.let { Image(it, null, Modifier.fillMaxSize().clip(CircleShape)) }
                        Moth(side * .28f, Modifier.align(Alignment.BottomEnd), asleep = true)
                    }
                }
                val words = @Composable {
                    NeonText(stringResource(R.string.good_night), Light.HONEY, 26.dp, title = true)
                    GlassLamp(Sign.GROWN_UP, stringResource(R.string.grown_ups), light = Light.HONEY, size = 64.dp) { gate = true }
                }
                if (wide) {
                    Row(Modifier.fillMaxSize(), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                        moon()
                        Column(Modifier.widthIn(max = half), Arrangement.spacedBy(28.dp), Alignment.CenterHorizontally) { words() }
                    }
                } else {
                    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(28.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                        moon()
                        words()
                    }
                }
            }
        }
    }
    if (gate) {
        ParentalGate(
            onPassed = {
                gate = false
                onWake()
            },
            onDismiss = { gate = false },
        )
    }
}
