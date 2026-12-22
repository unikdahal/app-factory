package com.inkfernstudio.truckhousebuilder

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inkfernstudio.truckhousebuilder.art.Icon
import com.inkfernstudio.truckhousebuilder.art.Tint
import com.inkfernstudio.truckhousebuilder.art.icon
import com.inkfernstudio.truckhousebuilder.art.knob
import com.inkfernstudio.truckhousebuilder.logic.World
import com.inkfernstudio.truckhousebuilder.paper.Box as Bounds
import com.inkfernstudio.truckhousebuilder.paper.Pen
import com.inkfernstudio.truckhousebuilder.paper.board
import com.inkfernstudio.truckhousebuilder.paper.card
import com.inkfernstudio.truckhousebuilder.paper.disc
import com.inkfernstudio.truckhousebuilder.paper.paper
import com.inkfernstudio.truckhousebuilder.paper.rgb
import com.inkfernstudio.truckhousebuilder.play.desk

/** Draws paper behind a composable, in dp. */
@Composable
private fun Modifier.sheet(vararg keys: Any, draw: Pen.(Float, Float) -> Unit): Modifier {
    val drawer = remember { Drawer(24L shl 20) }
    val pen = remember { CanvasPen(drawer) }
    return drawBehind {
        drawIntoCanvas {
            val w = size.width / density
            val h = size.height / density
            pen.canvas = it.nativeCanvas
            pen.detail = 1f
            pen.save()
            pen.camera(density)
            pen.sprite(listOf(*keys, w, h), Bounds(-12f, -12f, w + 12, h + 16)) { draw(w, h) }
            pen.restore()
        }
    }
}

private class Inks(val desk: Int, val sheet: Int, val text: Color, val quiet: Color)

private val Day = Inks(rgb(0xC08F5C), Tint.cream, Color(0xFF33302F), Color(0xFF6A5644))
private val Night = Inks(rgb(0x3A2F29), rgb(0x54443A), Color(0xFFF8EDD6), Color(0xFFDCC7A8))

/** Everything for the grown-up, in ordinary text that follows the phone's text size. */
@Composable
fun GrownUps(world: World, canUndo: Boolean, adChoices: (() -> Unit)?, onChange: ((World) -> World) -> Unit, onPolicy: () -> Unit, onClear: () -> Unit, onUndo: () -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val ink = if (isSystemInDarkTheme()) Night else Day
    val body = TextStyle(color = ink.text, fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium)
    val back = stringResource(R.string.back)
    Box(Modifier.fillMaxSize().sheet("desk", ink.desk) { w, h -> desk(w + 24, h + 28, ink.desk) }, Alignment.TopCenter) {
        Column(
            Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).widthIn(max = 620.dp).fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    Modifier.size(60.dp).clickable(onClick = onClose, role = Role.Button).semantics { contentDescription = back }
                        .sheet("back") { w, h -> at(w / 2, h / 2) { knob(27f, Tint.cobalt, Icon.BACK) } },
                )
                Text(stringResource(R.string.grown_ups), Modifier.weight(1f).semantics { heading() }, style = body.copy(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Black, color = if (ink === Day) Color(0xFF2E1A0C) else ink.text))
            }
            Sheet(ink) {
                Switch(R.string.set_sound, R.string.set_sound_more, world.sound, body, ink) { on -> onChange { it.copy(sound = on) } }
                Switch(R.string.set_music, R.string.set_music_more, world.music, body, ink) { on -> onChange { it.copy(music = on) } }
                Switch(R.string.set_buzz, R.string.set_buzz_more, world.buzz, body, ink) { on -> onChange { it.copy(buzz = on) } }
                Switch(R.string.set_calm, R.string.set_calm_more, world.calm, body, ink) { on -> onChange { it.copy(calm = on) } }
            }
            Sheet(ink) {
                Title(R.string.how_title, body)
                for ((icon, text) in listOf(Icon.APART to R.string.how_trucks, Icon.GO to R.string.how_drive, Icon.DROP to R.string.how_wash, Icon.HOME to R.string.how_houses, Icon.UNDO to R.string.how_garden)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).sheet("how", icon) { w, h -> at(w / 2, h / 2) { paper(disc(0f, 0f, 20f), Tint.tomato, 0.8f); at(0f, 0f, 0f, 0.6f) { icon(icon) } } })
                        Text(stringResource(text), Modifier.weight(1f), style = body)
                    }
                }
            }
            Sheet(ink) {
                Title(R.string.safe_title, body)
                Text(stringResource(R.string.safe_text), style = body)
                Push(R.string.policy, Tint.cobalt, body, onPolicy)
                if (adChoices != null) Push(R.string.ad_choices, Tint.cobalt, body, adChoices)
            }
            Sheet(ink) {
                Title(R.string.clear_title, body)
                Text(stringResource(if (canUndo) R.string.cleared else R.string.clear_text), style = body)
                if (canUndo) Push(R.string.undo, Tint.leaf, body, onUndo) else Push(R.string.clear, Tint.tomato, body, onClear)
            }
            Text(stringResource(R.string.gate_note), style = body.copy(fontSize = 14.sp, lineHeight = 20.sp, color = if (ink === Day) Color(0xFF2E1A0C) else ink.quiet))
        }
    }
}

@Composable
private fun Sheet(ink: Inks, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().sheet("sheet", ink.sheet) { w, h -> board(card(0f, 0f, w, h - 5, 9f), ink.sheet, 5f, 1.4f) }.padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) { content() }
}

@Composable
private fun Title(text: Int, body: TextStyle) = Text(stringResource(text), Modifier.semantics { heading() }, style = body.copy(fontSize = 21.sp, lineHeight = 27.sp, fontWeight = FontWeight.Black))

@Composable
private fun Switch(title: Int, more: Int, on: Boolean, body: TextStyle, ink: Inks, set: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).toggleable(on, role = Role.Switch, onValueChange = set),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = body.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp))
            Text(stringResource(more), style = body.copy(fontSize = 14.sp, lineHeight = 19.sp, color = ink.quiet))
        }
        val x: Dp by animateDpAsState(if (on) 30.dp else 0.dp, label = "knob")
        val track by animateColorAsState(if (on) Color(Tint.leaf) else Color(0xFF9A8571), label = "track")
        Box(Modifier.size(66.dp, 38.dp).sheet("track", track) { w, h -> val c = track.value.shr(32).toInt(); paper(card(2f, 2f, w - 4, h - 6, 17f), c, 0.5f) }, Alignment.CenterStart) {
            Box(Modifier.offset(x = x).size(36.dp).sheet("thumb", on) { w, h -> paper(disc(w / 2, h / 2 - 1, 15f), Tint.white, 1.2f); if (on) at(w / 2, h / 2 - 1, 0f, 0.42f) { icon(Icon.TICK, Tint.leaf, 0f) } })
        }
    }
}

@Composable
private fun Push(text: Int, color: Int, body: TextStyle, click: () -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        Box(
            Modifier.weight(1f).heightIn(min = 60.dp).clickable(onClick = click, role = Role.Button)
                .sheet("push", color) { w, h -> board(card(1f, 1f, w - 2, h - 8, 12f), color, 5f, 1f) }.padding(horizontal = 16.dp, vertical = 12.dp),
            Alignment.Center,
        ) { Text(stringResource(text), Modifier.padding(bottom = 6.dp), style = body.copy(color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)) }
        Spacer(Modifier.size(1.dp))
    }
}
