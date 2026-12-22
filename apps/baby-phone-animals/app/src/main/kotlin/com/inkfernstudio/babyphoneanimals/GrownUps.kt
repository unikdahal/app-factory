package com.inkfernstudio.babyphoneanimals

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inkfernstudio.babyphoneanimals.logic.Animal
import com.inkfernstudio.babyphoneanimals.logic.Ground
import com.inkfernstudio.babyphoneanimals.logic.Home
import com.inkfernstudio.babyphoneanimals.logic.clay.Piece
import com.inkfernstudio.babyphoneanimals.logic.clay.Toys
import dev.factory.ui.CollectionTheme
import dev.factory.ui.Palette
import dev.factory.ui.rememberPrivacyLinks

/** The only place with words, so the only place with a type scale: cocoa ink on oat paper, headings in deep teal. */
@Composable
fun GrownUpTheme(content: @Composable () -> Unit) = CollectionTheme(
    light = Palette(0xFFF3E8D6, 0xFFFFFAF1, 0xFF3E2C27, 0xFF1F6466, 0xFFD9E8E2),
    dark = Palette(0xFF2A2422, 0xFF38302D, 0xFFF5E9D9, 0xFF8FCFC8, 0xFF2F4A4A),
    content = content,
)

@Composable
fun GrownUps() {
    val den = LocalDen.current
    val settings = den.home.settings
    val links = rememberPrivacyLinks(stringResource(R.string.privacy_url))
    var undo by remember { mutableStateOf<Home?>(null) }
    GrownUpTheme {
        FeltTable(Ground.OAT, Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
                Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally,
            ) {
                Row(Modifier.widthIn(max = 640.dp).fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Squishy(
                        "done", stringResource(R.string.back_to_play), 200f, Modifier.size(60.dp),
                        pieces = { pebble(Toys.TEAL, Toys.clay(Toys.arrow(92f, false), Toys.CREAM, 17f)) }, onPress = den::leaveGrownUps,
                    )
                    Text(
                        stringResource(R.string.for_grown_ups), Modifier.weight(1f).semantics { heading() },
                        color = MaterialTheme.colorScheme.onSurface, fontSize = 27.sp, lineHeight = 31.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.6).sp,
                    )
                }

                if (den.clock.asleep) Card(R.string.nap_over) {
                    Body(stringResource(R.string.nap_over_text))
                    Big(stringResource(R.string.play_more)) {
                        den.playMore()
                        den.leaveGrownUps()
                        den.go(Room.PHONE)
                    }
                }

                Card(R.string.sound) {
                    Choices(listOf(R.string.sound_none, R.string.sound_quiet, R.string.sound_normal, R.string.sound_loud).map { stringResource(it) }, settings.sound) { level ->
                        den.unhush()
                        den.choose { it.copy(sound = level) }
                        den.speaker.voice(den.friend)
                    }
                    Body(stringResource(R.string.sound_hint))
                }

                Card(R.string.nap) {
                    val minutes = listOf(0, 10, 20, 30)
                    Choices(minutes.map { if (it == 0) stringResource(R.string.nap_none) else pluralStringResource(R.plurals.minutes, it, it) }, minutes.indexOf(settings.napMinutes)) { i -> den.choose { it.copy(napMinutes = minutes[i]) } }
                    Body(stringResource(R.string.nap_hint))
                }

                Card(R.string.play) {
                    Toggle(R.string.numerals, R.string.numerals_hint, settings.numerals) { on -> den.choose { it.copy(numerals = on) } }
                    Toggle(R.string.touch, R.string.touch_hint, settings.touch) { on -> den.choose { it.copy(touch = on) } }
                    Toggle(R.string.calm, R.string.calm_hint, settings.calm) { on -> den.choose { it.copy(calm = on) } }
                }

                Card(R.string.inside) {
                    Game(Room.PHONE, R.string.room_phone, R.string.phone_about)
                    Game(Room.MEADOW, R.string.room_animals, R.string.animals_about)
                    Game(Room.MUSIC, R.string.room_music, R.string.music_about)
                    Game(Room.PEEK, R.string.room_peek, R.string.peek_about)
                    Game(Room.NIGHT, R.string.room_night, R.string.night_about)
                }

                Card(R.string.stay) { Body(stringResource(R.string.stay_text)) }

                Card(R.string.so_far) {
                    val home = den.home
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                        Count(home.met, R.string.friends_met)
                        Count(home.calls, R.string.calls_made)
                        Count(home.babies.size, R.string.babies_here)
                    }
                    Body(stringResource(R.string.baby_hint, Home.BABY_AFTER))
                    val before = undo
                    if (before == null) {
                        if (home.met > 0) Quiet(stringResource(R.string.start_again)) {
                            undo = home
                            den.update { it.startAgain() }
                        }
                    } else {
                        Body(stringResource(R.string.started_again))
                        Big(stringResource(R.string.undo)) {
                            // What was changed since then stays: only the friends come back.
                            den.update { before.copy(settings = it.settings) }
                            undo = null
                        }
                    }
                }

                Card(R.string.privacy) {
                    Body(stringResource(R.string.privacy_text))
                    Quiet(stringResource(R.string.privacy_policy), links.policy)
                    links.adChoices?.let { Quiet(stringResource(R.string.ad_choices), it) }
                }
            }
        }
    }
}

@Composable
private fun Card(title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.widthIn(max = 640.dp).fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(MaterialTheme.colorScheme.surface).padding(20.dp),
        Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(title), Modifier.semantics { heading() }, color = MaterialTheme.colorScheme.primary, fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.ExtraBold)
        content()
    }
}

@Composable
private fun Body(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.5.sp, lineHeight = 22.sp, letterSpacing = 0.sp)

@Composable
private fun Choices(names: List<String>, chosen: Int, pick: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    FlowRow(Modifier.fillMaxWidth().selectableGroup(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
        names.forEachIndexed { i, name ->
            val on = i == chosen
            Box(
                Modifier.weight(1f).widthIn(min = 72.dp).heightIn(min = 56.dp).clip(RoundedCornerShape(20.dp))
                    .background(if (on) colors.primary else colors.primaryContainer).selectable(on, role = Role.RadioButton) { pick(i) }.padding(horizontal = 6.dp, vertical = 10.dp),
                Alignment.Center,
            ) {
                Text(name, color = if (on) colors.onPrimary else colors.onSurface, fontSize = 15.5.sp, lineHeight = 20.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun Toggle(title: Int, hint: Int, on: Boolean, change: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).toggleable(on, role = Role.Switch, onValueChange = change).heightIn(min = 60.dp).padding(vertical = 4.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), color = colors.onSurface, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
            Body(stringResource(hint))
        }
        Switch(on, null, colors = SwitchDefaults.colors(checkedTrackColor = colors.primary, uncheckedTrackColor = colors.primaryContainer))
    }
}

@Composable
private fun Game(room: Room, title: Int, about: Int) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Box(Modifier.size(56.dp)) {
            Lump("about-$room", 210f, Modifier.fillMaxSize()) {
                when (room) {
                    Room.PHONE -> pebble(Toys.CORAL, Toys.clay(Toys.handsetUp(84f), Toys.CREAM, 14f))
                    Room.MEADOW -> pebble(Toys.GRASS)
                    Room.MUSIC -> pebble(Toys.PLUM, *Toys.xylophoneIcon().toTypedArray())
                    Room.PEEK -> pebble(Toys.SUN, *Toys.pocketIcon().toTypedArray())
                    else -> pebble(0xFF3F4C74, *Toys.moonIcon().toTypedArray<Piece>())
                }
            }
            if (room == Room.MEADOW) PuppetView(Animal.PIG, remember { PuppetState() }, Modifier.align(Alignment.Center).size(38.dp), Frame.FACE)
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), color = MaterialTheme.colorScheme.onSurface, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
            Body(stringResource(about))
        }
    }
}

@Composable
private fun Count(number: Int, name: Int) {
    Column(Modifier.semantics(mergeDescendants = true) {}.widthIn(max = 110.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(number.toString(), color = MaterialTheme.colorScheme.primary, fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Black)
        Body(stringResource(name))
    }
}

@Composable
private fun Big(text: String, act: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 58.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary).clickable(role = Role.Button, onClick = act).padding(horizontal = 20.dp, vertical = 12.dp),
        Alignment.Center,
    ) { Text(text, color = MaterialTheme.colorScheme.onPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center) }
}

@Composable
private fun Quiet(text: String, act: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer).clickable(role = Role.Button, onClick = act).padding(horizontal = 20.dp, vertical = 12.dp),
        Alignment.Center,
    ) { Text(text, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
}
