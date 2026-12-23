package com.inkfernstudio.balloonbubblepop

import android.content.ActivityNotFoundException
import android.content.Intent
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.inkfernstudio.balloonbubblepop.logic.Journey
import com.inkfernstudio.balloonbubblepop.logic.Letters
import com.inkfernstudio.balloonbubblepop.logic.Loudness
import com.inkfernstudio.balloonbubblepop.logic.Pace
import com.inkfernstudio.balloonbubblepop.logic.Page
import com.inkfernstudio.balloonbubblepop.logic.Place
import com.inkfernstudio.balloonbubblepop.logic.Settings
import com.inkfernstudio.balloonbubblepop.logic.Sticker
import com.inkfernstudio.balloonbubblepop.logic.Tone
import com.inkfernstudio.balloonbubblepop.logic.Tunes
import dev.factory.ui.AdConfig
import dev.factory.ui.Ads
import dev.factory.ui.rememberPrivacyLinks
import java.io.IOException
import kotlinx.coroutines.launch

/**
 * Settings, links and the only ad in the app. It's reached through the parental gate, so a child never sees it.
 * The ads software isn't even started before a grown-up is here.
 */
@Composable
fun GrownUpsPage(app: App, adConfig: AdConfig) {
    val activity = LocalActivity.current
    LaunchedEffect(Unit) { activity?.let { Ads.start(it, adConfig) } }
    BackHandler { app.go(Route.HOME) }
    val s = app.journey.settings
    fun set(next: Settings) {
        app.set(next)
        app.feel.play(Tone.STICK)
        app.feel.buzz()
    }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background.copy(alpha = 0.42f)), Alignment.TopCenter) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.safeDrawing).widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 16.dp),
            Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                PebbleButton(Mark.BACK, stringResource(R.string.back_to_game)) { app.go(Route.HOME) }
                Lettering(stringResource(R.string.grown_ups), 21.dp, title = true, ink = MaterialTheme.colorScheme.onBackground, edge = MaterialTheme.colorScheme.surface)
            }
            Card(R.string.set_time) {
                Note(R.string.set_time_why)
                Choice(listOf(0, 5, 10, 15, 20), s.sunset, { if (it == 0) stringResource(R.string.no_limit) else stringResource(R.string.minutes, it) }) { set(s.copy(sunset = it)) }
            }
            Card(R.string.set_sound) {
                Choice(Loudness.entries, s.sound, { stringArrayResource(R.array.loudness)[it.ordinal] }) {
                    set(s.copy(sound = it))
                    app.feel.play(Tone.BELL, Tunes.note(Place.WAND, it.ordinal))
                }
                Toggle(R.string.set_voice, R.string.set_voice_why, s.voice) { set(s.copy(voice = it)) }
                Toggle(R.string.set_music, R.string.set_music_why, s.overMusic) { set(s.copy(overMusic = it)) }
                Toggle(R.string.set_buzz, null, s.buzz) { set(s.copy(buzz = it)) }
            }
            Card(R.string.set_learning) {
                Label(R.string.set_letters)
                Choice(Letters.entries, s.letters, { stringArrayResource(R.array.letter_styles)[it.ordinal] }) { set(s.copy(letters = it)) }
                Label(R.string.set_numbers)
                Choice(listOf(5, 10, 20), s.upTo, { stringResource(R.string.up_to, it) }) { set(s.copy(upTo = it)) }
            }
            Card(R.string.set_motion) {
                Label(R.string.set_speed)
                Choice(Pace.entries, s.pace, { stringArrayResource(R.array.speeds)[it.ordinal] }) { set(s.copy(pace = it)) }
                Toggle(R.string.set_calm, R.string.set_calm_why, s.calm) { set(s.copy(calm = it)) }
            }
            Stickers(app)
            Card(R.string.stay_title) {
                Note(R.string.stay_corner)
                Note(R.string.stay_pin)
            }
            Card(R.string.about_title) {
                Note(R.string.about_ads)
                Note(R.string.about_data)
                // The ad choices are only known once the consent question has been looked up.
                val ready by Ads.ready.collectAsState()
                key(ready) {
                    val links = rememberPrivacyLinks(stringResource(R.string.privacy_url))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill(stringResource(R.string.privacy_policy), links.policy)
                        links.adChoices?.let { Pill(stringResource(R.string.ad_choices), it) }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun Stickers(app: App) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val names = stringArrayResource(R.array.pages)
    var before by remember { mutableStateOf<Journey?>(null) }
    var making by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val j = app.journey
    Card(R.string.stickers_title) {
        Text(stringResource(R.string.stickers_found, j.earned.size, Sticker.entries.size), style = MaterialTheme.typography.bodyLarge)
        // The whole collection at a glance, each page in its own colour.
        val found = MaterialTheme.colorScheme.primary
        val open = MaterialTheme.colorScheme.surfaceVariant
        Canvas(Modifier.fillMaxWidth().height(20.dp)) {
            val step = size.width / Sticker.entries.size
            for (i in Sticker.entries.indices) drawCircle(if (i < j.earned.size) found else open, step * 0.40f, Offset(step * (i + 0.5f), size.height / 2))
        }
        Text(stringResource(R.string.record, j.pops, j.days), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
        val full = Page.entries.filter { j.sheet(it).stuck.isNotEmpty() }
        if (full.isEmpty()) Note(R.string.share_none) else {
            Label(R.string.share_title)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (page in full) Pill(names[page.ordinal]) {
                    if (!making) scope.launch {
                        making = true
                        failed = try {
                            context.startActivity(Intent.createChooser(picture(context, page, j.sheet(page)), null))
                            false
                        } catch (e: IOException) {
                            Log.w("Share", "No picture: ${e.message}")
                            true
                        } catch (e: ActivityNotFoundException) {
                            Log.w("Share", "No app to share with: ${e.message}")
                            true
                        }
                        making = false
                    }
                }
            }
            if (making) Text(stringResource(R.string.share_making), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyLarge)
            if (failed) Text(stringResource(R.string.share_failed), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error)
        }
        val old = before
        if (old == null) {
            if (j.pops > 0) Pill(stringResource(R.string.start_again)) {
                before = j
                app.change(j.fresh())
            }
        } else {
            Text(stringResource(R.string.started_again), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyLarge)
            Pill(stringResource(R.string.undo)) {
                app.change(old.copy(settings = app.journey.settings))
                before = null
            }
        }
    }
}

@Composable
private fun Card(title: Int, content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), RoundedCornerShape(28.dp), MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
        Column(Modifier.padding(20.dp), Arrangement.spacedBy(12.dp)) {
            Text(stringResource(title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun Note(text: Int) = Text(stringResource(text), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)

@Composable
private fun Label(text: Int) = Text(stringResource(text), Modifier.padding(top = 2.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

@Composable
private fun <T> Choice(all: List<T>, chosen: T, name: @Composable (T) -> String, onChoose: (T) -> Unit) {
    FlowRow(Modifier.selectableGroup(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
        for (item in all) {
            val on = item == chosen
            val color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
            Box(
                Modifier.clip(RoundedCornerShape(20.dp)).background(color).selectable(on, role = Role.RadioButton) { onChoose(item) }
                    .heightIn(min = 56.dp).widthIn(min = 64.dp).padding(horizontal = 18.dp, vertical = 10.dp),
                Alignment.Center,
            ) {
                Text(name(item), color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium)
            }
        }
    }
}

/** A switch whose knob is a bubble that floats across. */
@Composable
private fun Toggle(title: Int, why: Int?, on: Boolean, onChange: (Boolean) -> Unit) {
    val way by animateFloatAsState(if (on) 1f else 0f, label = "switch")
    val track = lerp(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.primary, way)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).toggleable(on, role = Role.Switch, onValueChange = onChange).heightIn(min = 60.dp).padding(vertical = 6.dp),
        Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (why != null) Note(why)
        }
        Canvas(Modifier.size(60.dp, 34.dp)) {
            val r = size.height / 2
            drawRoundRect(track, cornerRadius = androidx.compose.ui.geometry.CornerRadius(r))
            val at = Offset(r + (size.width - 2 * r) * way, r)
            drawCircle(Color.White, r * 0.78f, at)
            drawCircle(track.copy(alpha = 0.25f), r * 0.52f, at + Offset(r * 0.1f, r * 0.12f))
            drawCircle(Color.White, r * 0.20f, at - Offset(r * 0.26f, r * 0.30f))
        }
    }
}

@Composable
private fun Pill(text: String, onTap: () -> Unit) {
    val color = MaterialTheme.colorScheme.primaryContainer
    Surface(onTap, Modifier.heightIn(min = 56.dp), shape = RoundedCornerShape(20.dp), color = color, contentColor = contentColorFor(color)) {
        Box(Modifier.heightIn(min = 56.dp).padding(horizontal = 20.dp, vertical = 10.dp), Alignment.Center) {
            Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}
