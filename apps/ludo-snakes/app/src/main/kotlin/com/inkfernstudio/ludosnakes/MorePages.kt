package com.inkfernstudio.ludosnakes

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inkfernstudio.ludosnakes.logic.*
import dev.factory.ui.rememberPrivacyLinks
import java.text.DateFormat
import java.util.Date

/** Who has won how often, and every finished game. */
@Composable
fun BookPage(app: App) {
    val house = app.house
    val standings = remember(house.book) { house.standings() }
    val l = look
    val gone = stringResource(R.string.game_removed)
    var shown by rememberSaveable { mutableIntStateOf(12) }
    Page(stringResource(R.string.scores), app::back) {
        if (house.book.isEmpty()) {
            Sheet(pad = 24.dp, gap = 14.dp) {
                Row(Modifier.fillMaxWidth(), Arrangement.Center) { for (f in listOf(5, 0, 2)) FacePic(f, 76.dp, Modifier.padding(horizontal = 2.dp)) }
                Title(stringResource(R.string.no_games), Modifier.fillMaxWidth(), 22.sp, align = TextAlign.Center)
                Say(stringResource(R.string.no_games_why), Modifier.fillMaxWidth(), colour = l.soft, align = TextAlign.Center)
                Block(stringResource(R.string.ludo), Modifier.fillMaxWidth(), sign = Sign.PLAY) { app.go("setup:LUDO") }
                Block(stringResource(R.string.snakes), Modifier.fillMaxWidth(), colour = Ink.TealSoft, sign = Sign.PLAY) { app.go("setup:SNAKES") }
            }
            return@Page
        }
        Part(stringResource(R.string.players))
        Sheet(gap = 14.dp) {
            standings.take(12).forEachIndexed { i, s ->
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    FacePic(s.face, 52.dp, rim = if (i == 0) Ink.Saffron else Ink.IvoryDeep)
                    Column(Modifier.weight(1f)) {
                        Title(s.name, size = 19.sp)
                        Say(stringResource(R.string.person_marks, s.games, s.catches, s.sixes), size = 14.sp, colour = l.soft)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Title("${s.wins}", size = 28.sp, colour = if (l.night) Ink.Saffron else l.accent)
                        Say(stringResource(R.string.wins_label), size = 13.sp, colour = l.soft)
                    }
                }
            }
        }
        Part(stringResource(R.string.finished_games))
        val date = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
        for (chapter in house.book.take(shown)) {
            Row(Modifier.fillMaxWidth().sheet(l, 20.dp).padding(12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                FacePic(chapter.winner.face, 46.dp, rim = Ink.sides[Ludo.corners(chapter.players.size)[chapter.ranking.first()]])
                Column(Modifier.weight(1f).clickable(role = Role.Button) { app.go("result:${chapter.id}") }) {
                    Title(stringResource(R.string.wins, chapter.winner.name), size = 18.sp)
                    val name = when {
                        chapter.stop != null -> stringResource(R.string.level_number, chapter.stop!!)
                        chapter.day != null -> stringResource(R.string.today_title)
                        chapter.kind == Kind.LUDO -> stringResource(R.string.ludo)
                        else -> stringResource(R.string.snakes)
                    }
                    Say(stringResource(R.string.game_line, name, date.format(Date(chapter.at))), size = 14.sp, colour = l.soft)
                }
                Key(Sign.BIN, stringResource(R.string.remove_game), colour = l.soft) {
                    val before = app.house.book
                    app.set(app.house.copy(book = before.filterNot { it.id == chapter.id }))
                    app.notice = Notice(gone) { app.set(app.house.copy(book = before)) }
                }
            }
        }
        if (house.book.size > shown) Block(stringResource(R.string.show_more), Modifier.fillMaxWidth(), colour = Ink.TealSoft, size = 18.sp) { shown += 20 }
    }
}

/** A small painted scene for a step of the rules, on a piece of the real board. */
private fun DrawScope.scene(index: Int, snakes: Boolean) {
    val w = size.width
    val h = size.height
    val clip = roundRect(Rect(0f, 0f, w, h), 16.dp.toPx())
    val inner = CanvasDrawScope()
    /** Shows the board so large that the square at ([x], [y]) is in the middle. */
    fun DrawScope.board(zoom: Float, x: Float, y: Float) {
        val side = w * zoom
        withTransform({ translate(w / 2 - x * side, h / 2 - y * side) }) {
            inner.draw(this, layoutDirection, drawContext.canvas, Size(side, side)) {
                if (snakes) hillBoard(painted(Paint.COURTYARD), Hill.of("QUICK_HILL")) else ludoBoard(painted(Paint.COURTYARD), listOf(0, 1, 2, 3))
            }
        }
    }
    clipPath(clip) {
        val p = w * .13f
        if (snakes) {
            when (index) {
                0 -> { board(1.25f, .3f, .86f); pawn(0, Offset(w * .30f, h * .86f), p); die(4, Offset(w * .8f, h * .45f), w * .17f) }
                1 -> { board(1.5f, .77f, .72f); pawn(1, Offset(w * .42f, h * .62f), p) }
                2 -> { board(1.5f, .36f, .24f); pawn(2, Offset(w * .72f, h * .5f), p) }
                else -> { board(1.4f, .2f, .13f); pawn(0, Offset(w * .37f, h * .75f), p); pawn(3, Offset(w * .75f, h * .85f), p) }
            }
        } else {
            when (index) {
                0 -> {
                    board(1.7f, .30f, .82f)
                    for (x in listOf(.26f, .47f)) pawn(0, Offset(w * x, h * .72f), w * .11f)
                    pawn(0, Offset(w * .735f, h * .84f), w * .11f)
                    die(6, Offset(w * .89f, h * .32f), w * .13f)
                }
                1 -> { board(2.1f, .42f, .74f); pawn(0, Offset(w * .55f, h * .62f), p) }
                2 -> { board(2.1f, .2f, .57f); pawn(0, Offset(w * .60f, h * .62f), p); pawn(2, Offset(w * .36f, h * .72f), p, lift = .5f) }
                3 -> { board(2.6f, .195f, .565f); pawn(1, Offset(w * .5f, h * .66f), p) }
                else -> { board(2.1f, .5f, .55f); pawn(0, Offset(w * .5f, h * .8f), p) }
            }
        }
    }
}

@Composable
fun HelpPage(app: App, start: String) {
    var snakes by rememberSaveable { mutableStateOf(start == Kind.SNAKES.name) }
    val titles = stringArrayResource(if (snakes) R.array.help_snakes_titles else R.array.help_ludo_titles)
    val texts = stringArrayResource(if (snakes) R.array.help_snakes_texts else R.array.help_ludo_texts)
    Page(stringResource(R.string.how_to_play), app::back) {
        Sheet { Pick(listOf(false, true), snakes, { stringResource(if (it) R.string.snakes else R.string.ludo) }) { snakes = it } }
        titles.forEachIndexed { i, title ->
            Sheet {
                Picture(Modifier.fillMaxWidth().height(150.dp), i, snakes) { scene(i, snakes) }
                Title("${i + 1}. $title", size = 20.sp)
                Say(texts[i])
            }
        }
        Block(stringResource(R.string.play), Modifier.fillMaxWidth(), sign = Sign.PLAY) { app.go(if (snakes) "setup:SNAKES" else "setup:LUDO") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsPage(app: App) {
    val m = app.house.manner
    val l = look
    val feel = LocalFeel.current
    val links = rememberPrivacyLinks(stringResource(R.string.privacy_url))
    Page(stringResource(R.string.settings), app::back) {
        Sheet {
            Lamp(stringResource(R.string.set_sound), stringResource(R.string.set_sound_why), m.sound) { on -> app.manner { it.copy(sound = on) } }
            Lamp(stringResource(R.string.set_touch), stringResource(R.string.set_touch_why), m.touch) { on -> app.manner { it.copy(touch = on) } }
            Lamp(stringResource(R.string.set_quick), stringResource(R.string.set_quick_why), m.quickMoves) { on -> app.manner { it.copy(quickMoves = on) } }
            Lamp(stringResource(R.string.set_facing), stringResource(R.string.set_facing_why), m.facing) { on -> app.manner { it.copy(facing = on) } }
        }
        Part(stringResource(R.string.set_speed))
        Sheet {
            Pick(Speed.entries, m.speed, { stringResource(when (it) { Speed.CALM -> R.string.speed_calm; Speed.NORMAL -> R.string.speed_normal; Speed.QUICK -> R.string.speed_quick }) }) { s -> app.manner { it.copy(speed = s) } }
            Say(stringResource(R.string.set_speed_why), size = 14.sp, colour = l.soft)
        }
        Part(stringResource(R.string.set_light))
        Sheet {
            Pick(Night.entries, m.night, { stringResource(when (it) { Night.PHONE -> R.string.light_phone; Night.DAY -> R.string.light_day; Night.NIGHT -> R.string.light_night }) }) { n -> app.manner { it.copy(night = n) } }
        }
        Part(stringResource(R.string.set_paint))
        Sheet {
            val names = stringArrayResource(R.array.paint_names)
            FlowRow(Modifier.fillMaxWidth().selectableGroup(), Arrangement.spacedBy(10.dp), Arrangement.spacedBy(12.dp), maxItemsInEachRow = 2) {
                Paint.entries.forEachIndexed { i, paint ->
                    val on = m.paint == paint
                    val open = app.house.owns(paint)
                    Column(
                        Modifier.weight(1f).drawBehind { if (on) drawRoundRect(l.accent, cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())) }
                            .selectable(on, enabled = open, role = Role.RadioButton) { feel.tap(); app.manner { it.copy(paint = paint) } }.padding(7.dp),
                        Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally,
                    ) {
                        Picture(Modifier.fillMaxWidth().aspectRatio(1f / (1f + FRAME * .55f)), paint, open, l) {
                            ludoBoard(painted(paint), listOf(0, 1, 2, 3))
                            if (!open) drawRoundRect(l.panel, cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()), alpha = .55f)
                        }
                        Title(names[i], size = 16.sp, colour = if (on) Ink.Ivory else l.ink, align = TextAlign.Center)
                        if (!open) Say(stringResource(R.string.paint_shut, paint.lamps), size = 13.sp, colour = l.soft, align = TextAlign.Center)
                    }
                }
            }
        }
        Part(stringResource(R.string.set_privacy))
        Sheet {
            Say(stringResource(R.string.privacy_why), colour = l.soft)
            Block(stringResource(R.string.privacy_policy), Modifier.fillMaxWidth(), colour = Ink.TealSoft, size = 18.sp) { links.policy() }
            links.adChoices?.let { Block(stringResource(R.string.ad_choices), Modifier.fillMaxWidth(), colour = Ink.TealSoft, size = 18.sp) { it() } }
        }
    }
}
