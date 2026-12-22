package com.inkfernstudio.familybingo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.inkfernstudio.familybingo.logic.Ink
import com.inkfernstudio.familybingo.logic.Kind
import com.inkfernstudio.familybingo.logic.Linen
import com.inkfernstudio.familybingo.logic.Mark
import com.inkfernstudio.familybingo.logic.Prize
import com.inkfernstudio.familybingo.logic.Stitch
import com.inkfernstudio.familybingo.logic.TicketId
import dev.factory.ui.rememberPrivacyLinks
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Every finished game is a motif on the family's cloth. Nothing here is ever taken away. */
@Composable
fun PastPage(app: App) {
    val look = table
    val games = app.evening.stitches
    var open by rememberSaveable { mutableStateOf(games.lastOrNull()?.seed) }
    ScrollPage(stringResource(R.string.past_title), { app.back() }, 760.dp) {
        if (games.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(top = 30.dp), Arrangement.spacedBy(18.dp), Alignment.CenterHorizontally) {
                Hoop(Modifier.size(210.dp))
                Text(stringResource(R.string.past_empty), color = look.thread, style = Type.head, textAlign = TextAlign.Center)
                Text(stringResource(R.string.past_empty_note), color = look.thread, style = Type.body, textAlign = TextAlign.Center)
                PatchButton(stringResource(R.string.home), onTap = { app.home() })
            }
            return@ScrollPage
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
            Fact(games.size.toString(), pluralStringResource(R.plurals.games, games.size), Modifier.weight(1f))
            Fact(games.sumOf { it.flowers }.toString(), stringResource(R.string.flowers), Modifier.weight(1f))
            Fact(games.minOf { it.calls }.toString(), stringResource(R.string.quickest), Modifier.weight(1f))
        }
        Text(stringResource(R.string.past_note), color = look.thread, style = Type.body)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val across = (maxWidth / 84.dp).toInt().coerceIn(3, 8)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Band()
                // The next empty places are marked out, so there is always somewhere to go
                val places = games.asReversed() + List((across - games.size % across) % across + if (games.size < across * 3) across else 0) { null }
                for (row in places.chunked(across)) Row(Modifier.fillMaxWidth()) {
                    for (game in row) Box(Modifier.weight(1f).aspectRatio(1f).padding(7.dp), Alignment.Center) {
                        if (game == null) BarePlace(Modifier.fillMaxSize()) else {
                            val words = stringResource(R.string.past_open, date(game.day))
                            MotifArt(game.seed, Modifier.fillMaxSize().press { open = if (open == game.seed) null else game.seed }.semantics { contentDescription = words })
                        }
                    }
                }
                Band()
            }
        }
        games.find { it.seed == open }?.let { GameNote(it) }
    }
}

@Composable
private fun BarePlace(modifier: Modifier) {
    val look = table
    Box(modifier.drawBehind {
        val arm = size.minDimension * .1f
        val color = look.thread.copy(alpha = .28f)
        drawLine(color, center - Offset(arm, arm), center + Offset(arm, arm), 2.dp.toPx(), StrokeCap.Round)
        drawLine(color, center - Offset(-arm, arm), center + Offset(-arm, arm), 2.dp.toPx(), StrokeCap.Round)
    })
}

/** An embroidery hoop with the cloth still bare. */
@Composable
private fun Hoop(modifier: Modifier) {
    val look = table
    androidx.compose.foundation.Canvas(modifier) {
        val r = size.minDimension * .42f
        drawCircle(look.clothLight.copy(alpha = .55f), r)
        drawCircle(Color.Black.copy(alpha = .25f), r, center + Offset(0f, 6.dp.toPx()), style = Stroke(13.dp.toPx()))
        drawCircle(Color(0xFFC98E4E), r, style = Stroke(13.dp.toPx()))
        drawCircle(Color(0xFFE6B679), r + 3.dp.toPx(), style = Stroke(2.5f.dp.toPx()))
        drawCircle(Color(0xFF8A5A2B), r - 6.dp.toPx(), style = Stroke(1.5f.dp.toPx()))
        val side = r * 1.05f
        val dots = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 6.dp.toPx()))
        drawRect(look.thread.copy(alpha = .35f), center - Offset(side / 2, side / 2), androidx.compose.ui.geometry.Size(side, side), style = Stroke(1.5f.dp.toPx(), pathEffect = dots))
        crosses(listOf(Offset(0f, 0f), Offset(1f, 1f), Offset(2f, 0f)), side / 12, look.gold, center - Offset(side / 8, side / 12))
        // The needle, with its thread still in it
        val tip = center + Offset(side * .1f, side * .02f)
        val eye = center + Offset(side * .52f, -side * .4f)
        drawLine(Color.Black.copy(alpha = .3f), tip + Offset(2f, 8f), eye + Offset(2f, 8f), 4.dp.toPx(), StrokeCap.Round)
        drawLine(Color(0xFFDDE1EA), tip, eye, 3.5f.dp.toPx(), StrokeCap.Round)
        val thread = androidx.compose.ui.graphics.Path().apply {
            moveTo(eye.x, eye.y)
            cubicTo(eye.x + side * .3f, eye.y - side * .2f, eye.x + side * .1f, center.y + side * .3f, center.x + side * .05f, center.y + side * .22f)
        }
        drawPath(thread, look.gold, style = Stroke(2.4f.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun Fact(value: String, label: String, modifier: Modifier) {
    val look = table
    Column(modifier.paper(look).padding(horizontal = 8.dp, vertical = 12.dp).semantics(mergeDescendants = true) { }, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = look.print, style = Type.head)
        Text(label, color = look.printSoft, style = Type.small, textAlign = TextAlign.Center)
    }
}

private fun date(day: Long): String = LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

@Composable
private fun GameNote(game: Stitch) {
    Sheet(date(game.day)) {
        Text(stringResource(R.string.past_line, nameOf(game.kind), game.calls), color = table.print, style = Type.strong)
        if (game.winners.isNotEmpty()) Note(stringResource(R.string.past_winner, game.winners.joinToString(" + ")))
        if (game.prizes.isNotEmpty()) Choices {
            for (prize in game.prizes) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Marigold(Modifier.size(20.dp))
                Text(nameOf(prize), Modifier.padding(end = 8.dp), color = table.print, style = Type.small)
            }
        }
    }
}

/** Shapes to play for on the five by five card. The ones the family has made are inked in. */
@Composable
fun PatternsPage(app: App) {
    val look = table
    val you = stringResource(R.string.you)
    val others = stringArrayResource(R.array.players).toList()
    val won = Prize.book.count { it in app.evening.won }
    val large = LocalDensity.current.fontScale > 1.35f
    ScrollPage(stringResource(R.string.patterns_title), { app.back() }, 860.dp) {
        Text(stringResource(R.string.patterns_note), color = look.thread, style = Type.body)
        Text(stringResource(R.string.patterns_done, won, Prize.book.size), color = look.gold, style = Type.title)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val across = if (large) 2 else (maxWidth / 112.dp).toInt().coerceIn(2, 6)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for (row in Prize.book.chunked(across)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                    for (prize in row) {
                        val done = prize in app.evening.won
                        val state = stringResource(if (done) R.string.pattern_done else R.string.pattern_open)
                        Column(
                            Modifier.weight(1f).press {
                                app.deal(Kind.SEVENTY_FIVE, you, others, prizes = listOf(prize, Prize.FULL_CARD))
                                app.go("play:${Kind.SEVENTY_FIVE.name}")
                            }.paper(look, tint = if (done) look.paper else look.paperShade).padding(12.dp),
                            Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally,
                        ) {
                            PrizeArt(prize, Modifier.fillMaxWidth(.82f).aspectRatio(1f), if (done) inkColor(app.settings.ink) else look.print.copy(alpha = .75f), look.print.copy(alpha = .13f))
                            Text(nameOf(prize), color = look.print, style = Type.strong, textAlign = TextAlign.Center)
                            Text(state, color = look.printSoft, style = Type.small, textAlign = TextAlign.Center)
                        }
                    }
                    repeat(across - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
fun RulesPage(app: App) {
    val look = table
    val ink = stamping(app)
    ScrollPage(stringResource(R.string.rules_title), { app.back() }, 920.dp) {
        TwoSides(
            first = {
                Sheet(stringResource(R.string.tambola)) {
                    val ticket = remember { TicketId(5_210_033, 2).ticket(Kind.NINETY) }
                    TicketPaper(ticket, ticket.row(0).filter { it > 0 }.toSet(), ink, tall = 34.dp)
                    Note(stringResource(R.string.rules_90))
                    for (prize in Prize.of(Kind.NINETY)) PrizeLine(prize)
                }
            },
            second = {
                Sheet(stringResource(R.string.bingo)) {
                    val card = remember { TicketId(9_120_477, 0).ticket(Kind.SEVENTY_FIVE) }
                    TicketPaper(card, (0 until 5).map { card.at(it, it) }.filter { it > 0 }.toSet(), ink, Modifier.fillMaxWidth(.7f).align(Alignment.CenterHorizontally), tall = 32.dp)
                    Note(stringResource(R.string.rules_75))
                    for (prize in listOf(Prize.LINE, Prize.CORNERS, Prize.CROSS, Prize.FULL_CARD)) PrizeLine(prize)
                }
                Sheet(stringResource(R.string.rules_fair)) { Note(stringResource(R.string.rules_fair_note)) }
            },
        )
    }
}

@Composable
private fun PrizeLine(prize: Prize) {
    val look = table
    Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        PrizeArt(prize, Modifier.size(58.dp, if (prize.kind == Kind.NINETY) 24.dp else 44.dp), look.print, look.paperShade)
        Column(Modifier.weight(1f)) {
            Text(nameOf(prize), color = look.print, style = Type.strong)
            Text(stringArrayResource(R.array.prize_rules)[prize.ordinal], color = look.printSoft, style = Type.small)
        }
    }
}

@Composable
fun SettingsPage(app: App) {
    val look = table
    val settings = app.settings
    val feel = LocalFeel.current
    val voice = LocalVoice.current
    val speak = rememberSpeaker(app)
    val links = rememberPrivacyLinks(stringResource(R.string.privacy_url))
    androidx.compose.runtime.LaunchedEffect(settings.voice) { if (settings.voice) voice.wake() }
    val inks = stringArrayResource(R.array.inks)
    val marks = stringArrayResource(R.array.marks)
    val linens = stringArrayResource(R.array.linens)

    @Composable
    fun Pick(name: String, needed: Int, chosen: Boolean, onTap: () -> Unit, art: @Composable () -> Unit) {
        val open = app.evening.games >= needed
        Choice(chosen, onTap, enabled = open) {
            art()
            Column {
                Text(name, style = Type.strong)
                if (!open) Text(pluralStringResource(R.plurals.after_games, needed, needed), style = Type.small)
            }
        }
    }
    ScrollPage(stringResource(R.string.settings_title), { app.back() }, 920.dp) {
        TwoSides(
            first = {
                Sheet(stringResource(R.string.set_stamp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) { for (seed in listOf(3, 8, 21)) InkSample(stamping(app), 58.dp, seed) }
                    Choices { for (mark in Mark.entries) Pick(marks[mark.ordinal], mark.games, settings.mark == mark, { app.change(settings.copy(mark = mark)); feel.play(Sound.DAB) }) { InkSample(Stamping(if (settings.mark == mark) look.gold else look.print, mark, settings.mark == mark), 30.dp) } }
                    Text(stringResource(R.string.set_ink), color = look.print, style = Type.strong)
                    Choices { for (ink in Ink.entries) Pick(inks[ink.ordinal], ink.games, settings.ink == ink, { app.change(settings.copy(ink = ink)); feel.play(Sound.DAB) }) { Dot(inkColor(ink)) } }
                }
                Sheet(stringResource(R.string.set_cloth)) {
                    Choices { for (linen in Linen.entries) Pick(linens[linen.ordinal], linen.games, settings.linen == linen, { app.change(settings.copy(linen = linen)) }) { Dot(clothColor(linen)) } }
                    Note(stringResource(R.string.set_earned))
                }
            },
            second = {
                Sheet(stringResource(R.string.set_sound)) {
                    Switch(stringResource(R.string.sounds), null, settings.sound) { app.change(settings.copy(sound = it)) }
                    Switch(stringResource(R.string.over_music), stringResource(R.string.over_music_note), settings.overMusic) { app.change(settings.copy(overMusic = it)) }
                    Switch(stringResource(R.string.touch), null, settings.touch) { app.change(settings.copy(touch = it)) }
                }
                VoiceSheet(app) { speak(Kind.NINETY, 22) }
                Sheet(stringResource(R.string.privacy)) {
                    Note(stringResource(R.string.privacy_note))
                    PatchButton(stringResource(R.string.privacy_open), Modifier.fillMaxWidth(), bright = false, icon = Icon.LINK, onTap = links.policy)
                    links.adChoices?.let { PatchButton(stringResource(R.string.ad_choices), Modifier.fillMaxWidth(), bright = false, onTap = it) }
                }
            },
        )
    }
}

@Composable
private fun Dot(color: Color) {
    val look = table
    androidx.compose.foundation.Canvas(Modifier.size(24.dp)) {
        drawCircle(color)
        drawCircle(look.paper, style = Stroke(1.5f.dp.toPx()))
    }
}
