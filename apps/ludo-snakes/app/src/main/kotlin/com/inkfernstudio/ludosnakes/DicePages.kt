package com.inkfernstudio.ludosnakes

import android.content.ClipData
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inkfernstudio.ludosnakes.logic.*
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One face of a die, flat: for lists and small places. */
fun DrawScope.flatDie(value: Int, topLeft: Offset, size: Float) {
    drawRoundRect(Ink.IvoryDeep.dark(.3f), topLeft + Offset(0f, size * .06f), Size(size, size), CornerRadius(size * .22f, size * .22f))
    drawRoundRect(Color(0xFFFFF8E8), topLeft, Size(size, size), CornerRadius(size * .22f, size * .22f))
    val c = topLeft + Offset(size / 2, size / 2)
    val d = size * .25f
    val at = when (value) {
        1 -> listOf(0 to 0)
        2 -> listOf(-1 to -1, 1 to 1)
        3 -> listOf(-1 to -1, 0 to 0, 1 to 1)
        4 -> listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1)
        5 -> listOf(-1 to -1, 1 to -1, 0 to 0, -1 to 1, 1 to 1)
        else -> listOf(-1 to -1, -1 to 0, -1 to 1, 1 to -1, 1 to 0, 1 to 1)
    }
    for ((x, y) in at) drawCircle(if (value == 1) Ink.Vermilion else Ink.TealDeep, size * (if (value == 1) .15f else .095f), c + Offset(x * d, y * d))
}

/** Six towers, one for each face, and a line where they would all end if chance were perfectly even. */
@Composable
fun Towers(tally: Tally, height: Dp = 150.dp) {
    val l = look
    if (tally.total == 0) {
        // Nothing to count yet: the dice wait in a row.
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) { for (value in 1..6) DiePic(value, 46.dp) }
        return
    }
    val words = stringResource(R.string.tally_words, tally.total, tally.faces[0], tally.faces[1], tally.faces[2], tally.faces[3], tally.faces[4], tally.faces[5])
    val top = maxOf(tally.faces.max(), ceil(tally.total / 6.0).toInt(), 1)
    Column(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = words }) {
        Row(Modifier.fillMaxWidth()) {
            for (i in 0..5) Title("${tally.faces[i]}", Modifier.weight(1f), 17.sp, align = TextAlign.Center, lines = 1)
        }
        Picture(Modifier.fillMaxWidth().height(height + 44.dp), tally, l) {
            val w = size.width / 6
            val floor = height.toPx()
            for (i in 0..5) {
                val tall = (floor - 10.dp.toPx()) * tally.faces[i] / top
                val wide = w * .56f
                val x = w * (i + .5f)
                if (tally.faces[i] > 0) {
                    lacquer(Rect(x - wide / 2, floor - maxOf(tall, 6.dp.toPx()), x + wide / 2, floor), if (i == 5) Ink.Vermilion else Ink.Saffron, 7.dp.toPx(), 0f, gleam = .2f)
                }
                flatDie(i + 1, Offset(x - 15.dp.toPx(), floor + 8.dp.toPx()), 30.dp.toPx())
            }
            drawLine(l.ink, Offset(0f, floor), Offset(size.width, floor), 1.5.dp.toPx(), alpha = .5f)
            if (tally.total > 0) {
                val even = floor - (floor - 10.dp.toPx()) * (tally.total / 6f) / top
                drawLine(l.ink, Offset(0f, even), Offset(size.width, even), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))
            }
        }
    }
    Say(stringResource(R.string.even_line), size = 13.sp, colour = l.soft)
}

@Composable
fun verdict(tally: Tally): String = stringResource(
    when (tally.verdict) {
        Verdict.TOO_FEW -> R.string.verdict_few
        Verdict.EVEN -> R.string.verdict_even
        Verdict.LUMPY -> R.string.verdict_lumpy
        Verdict.RARE -> R.string.verdict_rare
    },
)

/** Every roll the phone has made in finished games, a test that anybody can start, and how the dice work. */
@Composable
fun DicePage(app: App) {
    val house = app.house
    val scope = rememberCoroutineScope()
    var test by remember { mutableStateOf<Tally?>(null) }
    var busy by remember { mutableStateOf(false) }
    Page(stringResource(R.string.dice_count), app::back) {
        Sheet {
            Title(stringResource(R.string.all_rolls, house.dice.total), size = 20.sp)
            Towers(house.dice)
            Say(if (house.dice.total == 0) stringResource(R.string.no_rolls) else verdict(house.dice))
        }
        Sheet {
            Title(stringResource(R.string.test_title), size = 20.sp)
            Say(stringResource(R.string.test_why), colour = look.soft)
            test?.let {
                Towers(it, 110.dp)
                Say(verdict(it))
            }
            Block(stringResource(if (busy) R.string.test_busy else if (test == null) R.string.test_start else R.string.test_again), Modifier.fillMaxWidth(), colour = Ink.TealSoft, sign = Sign.DICE, size = 19.sp, enabled = !busy) {
                busy = true
                scope.launch {
                    test = withContext(Dispatchers.Default) { Tally.sample(DiceBox(App.secret()), 6000) }
                    busy = false
                }
            }
        }
        if (house.ownDice.total > 0) {
            Sheet {
                Title(stringResource(R.string.own_rolls, house.ownDice.total), size = 20.sp)
                Towers(house.ownDice, 110.dp)
                Say(verdict(house.ownDice))
            }
        }
        Part(stringResource(R.string.dice_how))
        Sheet {
            for ((n, text) in listOf(R.string.dice_how_1, R.string.dice_how_2, R.string.dice_how_3, R.string.dice_how_4).withIndex()) {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                    Title("${n + 1}", size = 24.sp, colour = if (look.night) Ink.Saffron else look.accent)
                    Say(stringResource(text), Modifier.weight(1f))
                }
            }
        }
    }
}

/** The dice of one game: who rolled what, the seal, and the check. */
@Composable
fun CheckPage(app: App, id: Long) {
    val table = app.house.table(id)
    val chapter = app.house.book.firstOrNull { it.id == id }
    val players = table?.players ?: chapter?.players ?: return LaunchedEffect(Unit) { app.back() }
    val log = remember(id, table, chapter) { table?.log ?: chapter!!.log }
    val box = table?.box ?: chapter!!.box
    val own = table?.ownDice ?: chapter!!.ownDice
    val back = table?.takenBack ?: chapter!!.takenBack
    val over = chapter != null
    val colours = Ludo.corners(players.size)
    val all = remember(log) { Tally.of(log) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    var wrong by remember(id) { mutableStateOf<List<Int>?>(null) }
    val l = look

    Page(stringResource(R.string.dice_of_game), app::back) {
        Sheet {
            Title(stringResource(R.string.rolls_in_game, log.size), size = 20.sp)
            Towers(all, 110.dp)
            Say(if (all.total == 0) stringResource(R.string.no_rolls_here) else verdict(all))
            if (back > 0) Say(stringResource(R.string.taken_back, back), size = 14.sp, colour = l.soft)
        }
        Sheet {
            Title(stringResource(R.string.each_player), size = 20.sp)
            players.forEachIndexed { seat, player ->
                val mine = remember(log) { log.filter { it.seat == seat } }
                val sixes = mine.count { it.value == 6 }
                val mean = if (mine.isEmpty()) 0f else mine.sumOf { it.value }.toFloat() / mine.size
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    FacePic(player.face, 44.dp, rim = Ink.sides[colours[seat]])
                    Column(Modifier.weight(1f)) {
                        Title(player.name, size = 17.sp)
                        Say(stringResource(R.string.player_rolls, mine.size, sixes, (mean * 10).roundToInt() / 10f, droughts(log, seat)), size = 14.sp, colour = l.soft)
                    }
                }
            }
        }
        if (!own) {
            Sheet {
                Title(stringResource(R.string.seal_title), size = 20.sp)
                Seal(box.seal)
                Say(
                    stringResource(if (box.open) R.string.seal_open else if (over) R.string.seal_over else R.string.seal_running),
                    colour = l.soft,
                )
                if (box.word.isNotEmpty()) Say(stringResource(R.string.seal_word, box.word), weight = FontWeight.Medium)
                if (over || box.open) {
                    Say(stringResource(R.string.seal_secret, box.secret), weight = FontWeight.Medium)
                    val result = wrong
                    if (result != null) {
                        Row(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                            Mark(if (result.isEmpty()) Sign.TICK else Sign.CLOSE, 30.dp, if (result.isEmpty()) Ink.Leaf else l.accent)
                            Title(
                                if (result.isEmpty()) stringResource(R.string.check_good, log.size) else stringResource(R.string.check_bad, result.joinToString()),
                                Modifier.weight(1f), 18.sp,
                            )
                        }
                    }
                    Block(stringResource(R.string.check_now), Modifier.fillMaxWidth(), sign = Sign.TICK, size = 19.sp) {
                        scope.launch { wrong = withContext(Dispatchers.Default) { box.mismatches(log) } }
                    }
                    Say(stringResource(R.string.check_self, box.recipe(1)), size = 14.sp, colour = l.soft)
                    val label = stringResource(R.string.dice_of_game)
                    Block(stringResource(R.string.copy_check), Modifier.fillMaxWidth(), colour = Ink.TealSoft, sign = Sign.COPY, size = 17.sp) {
                        val text = "seal ${box.seal}\nsecret ${box.secret}\nword ${box.word}\nrolls ${log.joinToString(" ") { "${it.value}" }}"
                        scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(label, text))) }
                    }
                }
            }
        }
        if (log.isNotEmpty()) {
            Sheet {
                Title(stringResource(R.string.every_roll), size = 20.sp)
                Rolls(log, colours)
            }
        }
    }
}

/** The dice book: each roll with its number and the sign of whoever threw it. */
@Composable
private fun Rolls(log: List<Roll>, colours: List<Int>) {
    val l = look
    val words = stringResource(R.string.rolls_words, log.takeLast(12).joinToString { "${it.value}" })
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cell = 40.dp
        val across = (maxWidth / cell).toInt().coerceAtLeast(1)
        val rows = (log.size + across - 1) / across
        Canvas(Modifier.fillMaxWidth().height((rows * 60).dp).semantics { contentDescription = words }) {
            val step = size.width / across
            log.forEachIndexed { i, roll ->
                val x = step * (i % across)
                val y = 60.dp.toPx() * (i / across)
                val edge = 30.dp.toPx()
                flatDie(roll.value, Offset(x + (step - edge) / 2, y), edge)
                sign(colours[roll.seat], Offset(x + step / 2 - 9.dp.toPx(), y + 43.dp.toPx()), 6.dp.toPx(), Ink.sides[colours[roll.seat]], l.panel)
                number(i + 1, Offset(x + step / 2 + 7.dp.toPx(), y + 43.dp.toPx()), 9.dp.toPx(), l.soft)
            }
        }
    }
}
