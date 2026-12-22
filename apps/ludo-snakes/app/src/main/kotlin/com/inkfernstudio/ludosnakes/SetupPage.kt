package com.inkfernstudio.ludosnakes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.inkfernstudio.ludosnakes.logic.*

/** Who plays, by which rules, with which dice. Everything has an answer already, so Start can be the first tap. */
@Composable
fun SetupPage(app: App, kind: Kind) {
    val faces = stringArrayResource(R.array.face_names)
    val person = stringArrayResource(R.array.person_names)
    var how by remember {
        // The same people sit down again, also when they change to the other game.
        val people = (app.house.ludo ?: app.house.snakes)?.players ?: listOf(Player(person[0], 5), Player(faces[0], 0, Skill.STEADY))
        mutableStateOf((if (kind == Kind.LUDO) app.house.ludo else app.house.snakes) ?: Laid(people))
    }
    // The secret exists before anybody types a word, and its seal is on the screen.
    val secret = rememberSaveable { App.secret() }
    var word by rememberSaveable { mutableStateOf("") }
    var edit by rememberSaveable { mutableStateOf<Int?>(null) }

    fun seats(count: Int) {
        val now = how.players.toMutableList()
        while (now.size > count) now.removeAt(now.lastIndex)
        while (now.size < count) {
            val free = (0 until FACES).first { f -> now.none { it.face == f } }
            // More chairs get the same kind of player as the last one.
            now += if (now.last().person) Player(person[now.size], free) else Player(faces[free], free, now.last().skill)
        }
        how = how.copy(players = now)
    }

    Page(
        stringResource(if (kind == Kind.LUDO) R.string.ludo else R.string.snakes), app::back,
        foot = {
            Block(stringResource(R.string.start_game), Modifier.fillMaxWidth(), sign = Sign.PLAY, size = 24.sp, height = 66.dp) {
                app.start(kind, how, DiceBox(secret, DiceBox.tidy(word)))
            }
        },
    ) {
        Part(stringResource(R.string.who_plays))
        Sheet {
            Pick(listOf(2, 3, 4), how.players.size, { stringResource(R.string.players_count, it) }) { seats(it) }
            how.players.forEachIndexed { i, player ->
                val colour = Ludo.corners(how.players.size)[i]
                SeatRow(player, colour) { edit = i }
            }
        }

        if (kind == Kind.SNAKES) {
            Part(stringResource(R.string.which_board))
            Sheet { Boards(how.hill, app.house.manner.paint) { how = how.copy(hill = it) } }
        }

        Part(stringResource(R.string.house_rules))
        Sheet { if (kind == Kind.LUDO) LudoHouse(how.ludo) { how = how.copy(ludo = it) } else SnakeHouse(how.snakes) { how = how.copy(snakes = it) } }

        Part(stringResource(R.string.dice))
        Sheet {
            Pick(listOf(false, true), how.ownDice, { stringResource(if (it) R.string.own_dice else R.string.phone_dice) }) { how = how.copy(ownDice = it) }
            if (how.ownDice) {
                Say(stringResource(R.string.own_dice_why), colour = look.soft)
            } else {
                Say(stringResource(R.string.phone_dice_why), colour = look.soft)
                Seal(DiceBox(secret).seal)
                Field(word, { word = it.take(24) }, stringResource(R.string.word_label), Modifier.fillMaxWidth())
                Say(stringResource(R.string.word_why), size = 14.sp, colour = look.soft)
            }
        }
    }

    edit?.let { seat ->
        SeatDialog(
            how.players[seat], how.players.filterIndexed { i, _ -> i != seat }.map { it.face }, person[seat], faces,
            onDone = { player -> how = how.copy(players = how.players.toMutableList().also { it[seat] = player }); edit = null },
            onClose = { edit = null },
        )
    }
}

/** The first half of a seal, in groups that can be read out. */
@Composable
fun Seal(seal: String) {
    val l = look
    val label = stringResource(R.string.seal_label)
    Row(
        Modifier.fillMaxWidth().drawBehind { drawRoundRect(l.well, cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())) }.padding(12.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Picture(Modifier.size(44.dp)) {
            val c = Offset(size.width / 2, size.height / 2)
            repeat(12) { drawCircle(Ink.VermilionDeep, size.width * .11f, polar(c, size.width * .37f, it * 30f)) }
            drawCircle(Ink.Vermilion, size.width * .38f, c)
            drawCircle(Ink.VermilionDeep, size.width * .3f, c, style = Stroke(size.width * .03f))
            flower(c, size.width * .23f, 6, Ink.Ivory, Ink.Saffron)
        }
        Column(Modifier.weight(1f)) {
            Say(label, size = 13.sp, colour = l.soft)
            Title(seal.take(16).uppercase().chunked(4).joinToString(" "), size = 18.sp)
        }
    }
}

@Composable
private fun SeatRow(player: Player, colour: Int, onEdit: () -> Unit) {
    val l = look
    val feel = LocalFeel.current
    val kind = skillName(player.skill)
    val change = stringResource(R.string.change_player, player.name)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 68.dp)
            .drawBehind {
                val r = CornerRadius(18.dp.toPx(), 18.dp.toPx())
                drawRoundRect(androidx.compose.ui.graphics.lerp(l.well, Ink.sides[colour], .16f), cornerRadius = r)
                drawRoundRect(Ink.sides[colour], cornerRadius = r, style = Stroke(1.8.dp.toPx()))
            }
            .clickable(onClickLabel = change, role = Role.Button) { feel.tap(); onEdit() }.padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        FacePic(player.face, 52.dp, rim = Ink.sides[colour])
        Column(Modifier.weight(1f)) {
            Title(player.name, size = 19.sp, lines = 2)
            Say(kind, size = 14.sp, colour = l.soft)
        }
        PawnPic(colour, 24.dp)
        Mark(Sign.EDIT, 22.dp, l.soft)
    }
}

@Composable
fun skillName(skill: Skill?): String = stringResource(
    when (skill) {
        null -> R.string.person
        Skill.GENTLE -> R.string.phone_easy
        Skill.STEADY -> R.string.phone_medium
        Skill.SHARP -> R.string.phone_hard
    },
)

/** A line to type in, on the same paper as the rest. */
@Composable
fun Field(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, hint: String = label) {
    val l = look
    val focus = LocalFocusManager.current
    BasicTextField(
        value, onChange, modifier.semantics { contentDescription = label }, singleLine = true,
        textStyle = TextStyle(fontFamily = Hillbrush, fontSize = 20.sp, color = l.ink), cursorBrush = SolidColor(l.accent),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().heightIn(min = 54.dp).drawBehind {
                    val r = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    drawRoundRect(l.well, cornerRadius = r)
                    drawRoundRect(l.soft, cornerRadius = r, style = Stroke(1.5.dp.toPx()))
                }.padding(horizontal = 14.dp, vertical = 12.dp),
                Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Say(hint, size = 16.sp, colour = l.soft)
                inner()
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SeatDialog(start: Player, taken: List<Int>, blank: String, faces: Array<String>, onDone: (Player) -> Unit, onClose: () -> Unit) {
    // A name that the app gave is only a suggestion, so typing starts on an empty line.
    var name by rememberSaveable { mutableStateOf(if (start.name == blank || start.name in faces) "" else start.name) }
    var face by rememberSaveable { mutableIntStateOf(start.face) }
    var skill by rememberSaveable { mutableStateOf(start.skill) }
    val feel = LocalFeel.current
    val l = look
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.padding(14.dp).widthIn(max = 520.dp).fillMaxWidth().sheet(l, 26.dp).padding(18.dp).verticalScroll(rememberScrollState()),
            Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                FacePic(face, 78.dp)
                Field(name, { name = it.take(14) }, stringResource(R.string.name_label), Modifier.weight(1f), hint = if (skill == null) blank else faces[face])
            }
            Pick(listOf(null, Skill.GENTLE, Skill.STEADY, Skill.SHARP), skill, { skillName(it) }) {
                skill = it
            }
            Say(
                stringResource(
                    when (skill) {
                        null -> R.string.person_why
                        Skill.GENTLE -> R.string.easy_why
                        Skill.STEADY -> R.string.medium_why
                        Skill.SHARP -> R.string.hard_why
                    },
                ),
                size = 14.sp, colour = l.soft,
            )
            FlowRow(Modifier.fillMaxWidth().selectableGroup(), Arrangement.SpaceBetween, Arrangement.spacedBy(10.dp), maxItemsInEachRow = 4) {
                for (f in 0 until FACES) {
                    val on = f == face
                    val used = f in taken
                    val label = faces[f]
                    Box(
                        Modifier.size(64.dp).selectable(on, enabled = !used, role = Role.RadioButton) {
                            feel.tap()
                            face = f
                        }.semantics { contentDescription = label }
                            .drawBehind { if (on) drawCircle(l.accent, size.width / 2) },
                        Alignment.Center,
                    ) {
                        FacePic(f, 56.dp)
                        if (used) Canvas(Modifier.size(56.dp)) { drawCircle(l.panel, alpha = .72f) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                Block(stringResource(R.string.cancel), Modifier.weight(1f), colour = Ink.TealSoft, size = 18.sp, onClick = onClose)
                Block(stringResource(R.string.done), Modifier.weight(1f), size = 18.sp) { onDone(Player(name.trim().ifEmpty { if (skill == null) blank else faces[face] }, face, skill)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Boards(chosen: String, paint: Paint, onPick: (String) -> Unit) {
    val names = stringArrayResource(R.array.board_names)
    val notes = stringArrayResource(R.array.board_notes)
    val l = look
    val feel = LocalFeel.current
    FlowRow(Modifier.fillMaxWidth().selectableGroup(), Arrangement.spacedBy(10.dp), Arrangement.spacedBy(12.dp), maxItemsInEachRow = 2) {
        Hill.ALL.forEachIndexed { i, hill ->
            val on = hill.id == chosen
            Column(
                Modifier.weight(1f).drawBehind {
                    if (on) drawRoundRect(l.accent, cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()))
                }.selectable(on, role = Role.RadioButton) { feel.tap(); onPick(hill.id) }.padding(7.dp),
                Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally,
            ) {
                Picture(Modifier.fillMaxWidth().aspectRatio(1f / (1f + FRAME * .55f)), hill, paint) { hillBoard(painted(paint), hill) }
                Title(names[i], size = 16.sp, colour = if (on) Ink.Ivory else l.ink, align = TextAlign.Center)
                Say(notes[i], size = 13.sp, colour = if (on) Ink.Ivory else l.soft, align = TextAlign.Center)
            }
        }
    }
}

/** A question with a few answers, and what the chosen answer means. */
@Composable
private fun <T> Rule(title: String, options: List<T>, chosen: T, name: @Composable (T) -> String, why: String, onPick: (T) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp)) {
        Title(title, size = 17.sp)
        Pick(options, chosen, name, onPick = onPick)
        Say(why, size = 14.sp, colour = look.soft)
    }
}

/** The presets on top, and every single rule underneath for families who play their own way. */
@Composable
private fun <R> RuleBook(presets: List<R>, names: Array<String>, notes: Array<String>, rules: R, onChange: (R) -> Unit, each: @Composable () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val feel = LocalFeel.current
    val l = look
    val at = presets.indexOf(rules)
    Pick(presets.indices.toList(), at, { names[it] }) { onChange(presets[it]) }
    Say(if (at >= 0) notes[at] else stringResource(R.string.own_rules), colour = l.soft)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button) { feel.tap(); open = !open },
        Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
    ) {
        Mark(if (open) Sign.CLOSE else Sign.EDIT, 22.dp, l.accent.let { if (l.night) Ink.Saffron else it })
        Title(stringResource(if (open) R.string.hide_rules else R.string.change_rules), size = 18.sp, colour = if (l.night) Ink.Saffron else l.accent)
    }
    AnimatedVisibility(open) { Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { each() } }
}

@Composable
private fun LudoHouse(r: LudoRules, onChange: (LudoRules) -> Unit) {
    RuleBook(LudoRules.PRESETS, stringArrayResource(R.array.ludo_presets), stringArrayResource(R.array.ludo_preset_notes), r, onChange) {
        Rule(stringResource(R.string.rule_pieces), listOf(1, 2, 3, 4), r.pieces, { "$it" }, stringResource(R.string.rule_pieces_why)) { onChange(r.copy(pieces = it, startOut = minOf(r.startOut, it))) }
        Rule(stringResource(R.string.rule_out), (0..r.pieces).toList(), r.startOut, { "$it" }, stringResource(R.string.rule_out_why)) { onChange(r.copy(startOut = it)) }
        Rule(
            stringResource(R.string.rule_leave), Leave.entries, r.leave,
            { stringResource(when (it) { Leave.SIX -> R.string.leave_six; Leave.SIX_OR_ONE -> R.string.leave_six_one; Leave.ANY -> R.string.leave_any }) },
            stringResource(R.string.rule_leave_why),
        ) { onChange(r.copy(leave = it)) }
        Rule(
            stringResource(R.string.rule_capture), Capture.entries, r.capture,
            { stringResource(when (it) { Capture.YARD -> R.string.capture_yard; Capture.START -> R.string.capture_start; Capture.OFF -> R.string.capture_off }) },
            stringResource(when (r.capture) { Capture.YARD -> R.string.capture_yard_why; Capture.START -> R.string.capture_start_why; Capture.OFF -> R.string.capture_off_why }),
        ) { onChange(r.copy(capture = it)) }
        Lamp(stringResource(R.string.rule_six), stringResource(R.string.rule_six_why), r.sixAgain) { onChange(r.copy(sixAgain = it)) }
        Lamp(stringResource(R.string.rule_third), stringResource(R.string.rule_third_why), r.thirdSix == ThirdSix.LOSE_TURN) { onChange(r.copy(thirdSix = if (it) ThirdSix.LOSE_TURN else ThirdSix.NOTHING)) }
        Lamp(stringResource(R.string.rule_catch_again), stringResource(R.string.rule_catch_again_why), r.captureAgain, r.capture != Capture.OFF) { onChange(r.copy(captureAgain = it)) }
        Lamp(stringResource(R.string.rule_home_again), stringResource(R.string.rule_home_again_why), r.homeAgain) { onChange(r.copy(homeAgain = it)) }
        Lamp(stringResource(R.string.rule_stars), stringResource(R.string.rule_stars_why), r.stars) { onChange(r.copy(stars = it)) }
        Lamp(stringResource(R.string.rule_blocks), stringResource(R.string.rule_blocks_why), r.blocks) { onChange(r.copy(blocks = it)) }
        Lamp(stringResource(R.string.rule_first), stringResource(R.string.rule_first_why), r.mustCapture, r.capture != Capture.OFF) { onChange(r.copy(captureFirst = it)) }
        Lamp(stringResource(R.string.rule_exact), stringResource(R.string.rule_exact_why), r.exactHome) { onChange(r.copy(exactHome = it)) }
        Lamp(stringResource(R.string.rule_play_on), stringResource(R.string.rule_play_on_why), r.playOn) { onChange(r.copy(playOn = it)) }
    }
}

@Composable
private fun SnakeHouse(r: SnakeRules, onChange: (SnakeRules) -> Unit) {
    RuleBook(SnakeRules.PRESETS, stringArrayResource(R.array.snake_presets), stringArrayResource(R.array.snake_preset_notes), r, onChange) {
        Rule(
            stringResource(R.string.rule_finish), Finish.entries, r.finish,
            { stringResource(when (it) { Finish.WAIT -> R.string.finish_wait; Finish.BOUNCE -> R.string.finish_bounce; Finish.ANY -> R.string.finish_any }) },
            stringResource(when (r.finish) { Finish.WAIT -> R.string.finish_wait_why; Finish.BOUNCE -> R.string.finish_bounce_why; Finish.ANY -> R.string.finish_any_why }),
        ) { onChange(r.copy(finish = it)) }
        Lamp(stringResource(R.string.rule_pick), stringResource(R.string.rule_pick_why), r.pickOne) { onChange(r.copy(pickOne = it)) }
        Lamp(stringResource(R.string.rule_kind), stringResource(R.string.rule_kind_why), r.kindSnakes) { onChange(r.copy(kindSnakes = it)) }
        Lamp(stringResource(R.string.rule_bump), stringResource(R.string.rule_bump_why, Climb.BUMP), r.meet == Meet.BUMP) { onChange(r.copy(meet = if (it) Meet.BUMP else Meet.SHARE)) }
        Lamp(stringResource(R.string.rule_six), stringResource(R.string.rule_six_why), r.sixAgain) { onChange(r.copy(sixAgain = it)) }
        Lamp(stringResource(R.string.rule_third), stringResource(R.string.rule_third_why), r.thirdSix == ThirdSix.LOSE_TURN) { onChange(r.copy(thirdSix = if (it) ThirdSix.LOSE_TURN else ThirdSix.NOTHING)) }
        Lamp(stringResource(R.string.rule_six_start), stringResource(R.string.rule_six_start_why), r.sixToStart) { onChange(r.copy(sixToStart = it)) }
        Lamp(stringResource(R.string.rule_play_on), stringResource(R.string.rule_play_on_why), r.playOn) { onChange(r.copy(playOn = it)) }
    }
}
