package com.inkfernstudio.ludosnakes

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inkfernstudio.ludosnakes.logic.*
import kotlinx.coroutines.delay

/** The game itself. Everybody has a tray beside their own corner of the board, with their dice in it. */
@Composable
fun TablePage(app: App, id: Long) {
    val start = remember(id) { app.house.table(id) }
    if (start == null) {
        // The game has moved to the book: its result is the place to be.
        LaunchedEffect(id) { if (app.house.book.any { it.id == id }) app.swap("result:$id") else app.home() }
        Ground { }
        return
    }
    val stage = remember(id) { Stage(start, app.feel) { app.keep(it) } }
    stage.manner = app.house.manner
    LaunchedEffect(stage) {
        stage.run()
        delay(700)
        app.swap("result:$id")
    }
    val table = stage.table
    val density = LocalDensity.current
    Ground {
        // The board and the trays share one screen, so their words grow only as far as the trays have room.
        CompositionLocalProvider(LocalDensity provides Density(density.density, minOf(density.fontScale, 1.3f))) {
            BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
                if (maxWidth > maxHeight) Wide(app, stage, table, maxWidth, maxHeight) else Tall(app, stage, table, maxWidth, maxHeight)
            }
        }
        if (table.ownDice && table.next == Next.ROLL && stage.waiting) OwnDice(stage, Modifier.align(Alignment.BottomCenter))
    }
}

/** The seat in a corner: 0 bottom left, 1 top left, 2 top right, 3 bottom right. */
private fun Table.seatAt(corner: Int): Int? = players.indices.firstOrNull { colour(it) == corner }

@Composable
private fun Tall(app: App, stage: Stage, table: Table, width: Dp, height: Dp) {
    val tray = if (height > 700.dp) 92.dp else 80.dp
    val board = minOf(width - 12.dp, height - 56.dp - tray * 2 - 62.dp - 18.dp)
    Column(Modifier.fillMaxSize(), Arrangement.SpaceEvenly, Alignment.CenterHorizontally) {
        Bar(app, stage, table)
        Trays(stage, table, table.seatAt(1), table.seatAt(2), tray, width, stage.manner.facing)
        BoardView(stage, board)
        Trays(stage, table, table.seatAt(0), table.seatAt(3), tray, width, false)
        Line(stage, table, Modifier.padding(horizontal = 10.dp).fillMaxWidth())
    }
}

@Composable
private fun Trays(stage: Stage, table: Table, left: Int?, right: Int?, height: Dp, width: Dp, turned: Boolean) {
    Row(Modifier.width(minOf(width, 640.dp)).padding(horizontal = 8.dp).height(height), Arrangement.spacedBy(8.dp)) {
        // Two people have a whole side each. An empty chair takes no room.
        for (seat in listOfNotNull(left, right)) Tray(stage, table, seat, Modifier.weight(1f).fillMaxHeight(), turned)
    }
}

@Composable
private fun Wide(app: App, stage: Stage, table: Table, width: Dp, height: Dp) {
    // Beside the board each tray needs room for a whole name and the dish.
    val side = 180.dp
    val board = minOf(height * .95f, width - side * 2 - 36.dp)
    val tray = if (table.diceNeeded == 2) 118.dp else 86.dp
    Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f).fillMaxHeight().padding(vertical = 6.dp), Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Key(Sign.BACK, stringResource(R.string.back)) { app.back() }
                Title(gameName(table), Modifier.weight(1f), 20.sp, look.onGround, lines = 2)
            }
            table.seatAt(1)?.let { Tray(stage, table, it, Modifier.fillMaxWidth().height(tray), turned = false, narrow = true) }
            table.seatAt(0)?.let { Tray(stage, table, it, Modifier.fillMaxWidth().height(tray), turned = false, narrow = true) }
        }
        BoardView(stage, board)
        Column(Modifier.weight(1f).fillMaxHeight().padding(vertical = 6.dp), Arrangement.SpaceBetween) {
            table.seatAt(2)?.let { Tray(stage, table, it, Modifier.fillMaxWidth().height(tray), turned = false, narrow = true) }
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                Words(stage, table, Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    BackKey(stage, table)
                    Key(Sign.DICE, stringResource(R.string.check_dice)) { app.go("check:${table.id}") }
                    HintKey(stage, table)
                }
            }
            table.seatAt(3)?.let { Tray(stage, table, it, Modifier.fillMaxWidth().height(tray), turned = false, narrow = true) }
        }
    }
}

@Composable
private fun Bar(app: App, stage: Stage, table: Table) {
    Row(Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Key(Sign.BACK, stringResource(R.string.back)) { app.back() }
        Column(Modifier.weight(1f)) {
            Title(gameName(table), size = 20.sp, colour = look.onGround, lines = 1)
            Say(tableNote(table), size = 13.sp, colour = look.onGroundSoft, lines = 1)
        }
        Key(Sign.DICE, stringResource(R.string.check_dice)) { app.go("check:${table.id}") }
    }
}

@Composable
fun gameName(table: Table): String = when {
    table.stop != null -> stringResource(R.string.level_number, table.stop!!)
    table.day != null -> stringResource(R.string.today_title)
    table.kind == Kind.LUDO -> stringResource(R.string.ludo)
    else -> stringResource(R.string.snakes)
}

@Composable
private fun tableNote(table: Table): String {
    val climb = table.climb
    return when {
        table.stop != null -> stringArrayResource(R.array.level_names)[table.stop!! - 1]
        climb != null -> stringResource(R.string.first_to, Hill.of(climb.hill).last)
        else -> stringResource(R.string.all_home, table.ludo!!.rules.pieces)
    }
}

/** A player's tray: the face, the name, how far they are, and the dish with their dice. */
@Composable
private fun Tray(stage: Stage, table: Table, seat: Int, modifier: Modifier, turned: Boolean, narrow: Boolean = table.players.size > 2) {
    val l = look
    val player = table.players[seat]
    val active = table.turn == seat && !table.over
    val colour = table.colour(seat)
    val glow by animateFloatAsState(if (active) 1f else 0f, tween(260), label = "active")
    val plate = modifier.then(if (turned) Modifier.rotate(180f) else Modifier)
        .drawBehind {
            val r = CornerRadius(20.dp.toPx(), 20.dp.toPx())
            val drop = 4.dp.toPx()
            val main = Ink.sides[colour]
            drawRoundRect(Color(0x55021418), Offset(0f, drop), size, r)
            drawRoundRect(androidx.compose.ui.graphics.lerp(l.panel, if (l.night) Ink.sidesDeep[colour] else main, if (l.night) .14f + glow * .5f else .06f + glow * .14f), Offset.Zero, size, r)
            val line = 2.dp.toPx() + glow * 2.dp.toPx()
            drawRoundRect(androidx.compose.ui.graphics.lerp(l.edge, main, glow), Offset(line / 2, line / 2), Size(size.width - line, size.height - line), r, style = Stroke(line))
        }
        .alpha(.84f + glow * .16f)
        .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
    BoxWithConstraints(plate) {
        val room = maxWidth
        val two = table.diceNeeded == 2
        when {
            // Two dice beside the board: they get a line of their own.
            narrow && two && room < 200.dp && maxHeight > 90.dp -> Column(Modifier.fillMaxSize(), Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    FacePic(player.face, 38.dp, rim = Ink.sides[colour])
                    Title(player.name, Modifier.weight(1f), 16.sp, lines = 1)
                    Standing(table, seat, colour, true)
                }
                DishView(stage, table, seat, active, Modifier.fillMaxWidth().weight(1f))
            }
            // Half a row: the name gets the whole width, the face goes underneath.
            narrow -> Row(Modifier.fillMaxSize(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                    Title(player.name, size = if (two) 14.sp else 16.sp, lines = 1)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        FacePic(player.face, if (two) 28.dp else 38.dp, rim = Ink.sides[colour])
                        Standing(table, seat, colour, true)
                    }
                }
                DishView(stage, table, seat, active, Modifier.fillMaxHeight().width(if (two) 90.dp else if (room < 165.dp) 62.dp else 72.dp))
            }
            else -> Row(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                FacePic(player.face, 52.dp, rim = Ink.sides[colour])
                Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
                    Title(player.name, size = 20.sp, lines = 1)
                    Standing(table, seat, colour, false)
                }
                DishView(stage, table, seat, active, Modifier.fillMaxHeight().width(if (two) 116.dp else 76.dp))
            }
        }
    }
}

/** Ludo shows a small sign for each piece that is home. Snakes and ladders shows the square. */
@Composable
private fun Standing(table: Table, seat: Int, colour: Int, narrow: Boolean) {
    val l = look
    val climb = table.climb
    if (climb != null) {
        val square = climb.squares[seat]
        val words = if (square == 0) stringResource(R.string.not_started) else stringResource(R.string.on_square, square)
        if (!narrow) {
            Say(words, size = 14.sp, colour = l.soft, lines = 1)
        } else {
            // No room for the word: the number stands on a square of the board.
            Box(
                Modifier.size(37.dp, 32.dp).drawBehind {
                    val r = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    drawRoundRect(Ink.IvoryDeep.dark(.18f), cornerRadius = r)
                    drawRoundRect(Color(0xFFFDF4DF), Offset(1.5.dp.toPx(), 1.5.dp.toPx()), Size(size.width - 3.dp.toPx(), size.height - 3.dp.toPx()), r)
                }.clearAndSetSemantics { contentDescription = words },
                Alignment.Center,
            ) { Title("$square", size = 17.sp, colour = Color(0xFF7A3B1C), lines = 1) }
        }
        return
    }
    val side = table.ludo!!.sides[seat]
    val label = stringResource(R.string.pieces_home, side.home, side.steps.size)
    // One row where there is room. Two by two where the tray is narrow.
    val across = if (narrow) minOf(2, side.steps.size) else side.steps.size
    val down = (side.steps.size + across - 1) / across
    Canvas(Modifier.size((across * 17).dp, (down * 17).dp).semantics { contentDescription = label }) {
        repeat(side.steps.size) { i ->
            val c = Offset((8.5f + i % across * 17).dp.toPx(), (8.5f + i / across * 17).dp.toPx())
            drawCircle(l.edge, 7.dp.toPx(), c, style = Stroke(1.5.dp.toPx()))
            if (i < side.home) sign(colour, c, 6.6.dp.toPx(), Ink.sides[colour], Ink.Ivory)
        }
    }
}

@Composable
private fun DishView(stage: Stage, table: Table, seat: Int, active: Boolean, modifier: Modifier) {
    val dish = stage.dishes[seat]
    val player = table.players[seat]
    val two = table.diceNeeded == 2
    val mayRoll = active && stage.waiting && table.next == Next.ROLL && player.person && !table.ownDice
    val mayPick = active && stage.waiting && table.next == Next.CHOOSE && player.person && table.climb != null
    val source = remember { MutableInteractionSource() }
    val pulse = rememberInfiniteTransition(label = "roll").animateFloat(0f, 1f, infiniteRepeatable(tween(820), RepeatMode.Reverse), label = "roll")
    val label = when {
        mayRoll -> stringResource(R.string.roll_for, player.name)
        dish.values.isEmpty() -> stringResource(R.string.no_roll_yet, player.name)
        else -> stringResource(R.string.rolled, player.name, dish.values.joinToString(" + "))
    }
    Box(
        modifier
            .drawBehind {
                val r = CornerRadius(size.height * .42f, size.height * .42f)
                // A shallow lacquered dish.
                drawRoundRect(Color(0xFF6E2013), cornerRadius = r)
                val rim = 3.dp.toPx()
                drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF7C1D10), Color(0xFFB5371F))), Offset(rim, rim), Size(size.width - rim * 2, size.height - rim * 2), r)
                drawRoundRect(Ink.Saffron, Offset(rim * 2, rim * 2), Size(size.width - rim * 4, size.height - rim * 4), r, style = Stroke(1.2.dp.toPx()), alpha = .7f)
                if (mayRoll) drawRoundRect(Ink.Saffron, cornerRadius = r, style = Stroke(2.dp.toPx() + pulse.value * 3.dp.toPx()))
            }
            .then(if (mayPick) Modifier else Modifier.clickable(source, null, enabled = mayRoll, role = Role.Button) { stage.ask(Act.Roll) }.semantics { contentDescription = label }),
        Alignment.Center,
    ) {
        // An empty dish stays empty until its owner is about to roll.
        val shown = dish.values.ifEmpty { if (!mayRoll) emptyList() else if (two) listOf(1, 6) else listOf(6) }
        Row(Modifier.fillMaxSize(), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
            shown.forEachIndexed { i, value ->
                val pickable = mayPick && value in table.options
                val pick = if (pickable) stringResource(R.string.take_die, value, table.climb!!.landing(value)) else ""
                Box(
                    Modifier.weight(1f).fillMaxHeight()
                        .then(if (pickable) Modifier.clickable(role = Role.Button) { stage.ask(Act.Choose(value)) }.semantics { contentDescription = pick } else Modifier)
                        .drawBehind {
                            val edge = minOf(size.width, size.height) * (if (two) .5f else .54f)
                            val c = Offset(size.width / 2, size.height * .5f)
                            if (pickable) drawCircle(if (stage.tip == value) Ink.Ivory else Ink.Saffron, edge * (.82f + pulse.value * .06f), c, style = Stroke(2.5.dp.toPx()))
                            val idle = if (mayRoll) pulse.value * .12f else 0f
                            die(value, c, edge, dish.spin * (if (i == 0) 1f else 1.22f), dish.lift + idle)
                        },
                )
            }
        }
    }
}

/** One line that says what is going on, with going back on its left and a hint on its right. */
@Composable
private fun Line(stage: Stage, table: Table, modifier: Modifier) {
    Row(modifier.widthIn(max = 640.dp).heightIn(min = 58.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        BackKey(stage, table)
        Words(stage, table, Modifier.weight(1f))
        HintKey(stage, table)
    }
}

@Composable
private fun BackKey(stage: Stage, table: Table) =
    Key(Sign.UNDO, stringResource(R.string.take_back), enabled = table.mayTakeBack && stage.waiting, onClick = { stage.ask(Act.Back) })

@Composable
private fun HintKey(stage: Stage, table: Table) = Key(
    Sign.HINT, stringResource(R.string.hint),
    enabled = stage.waiting && table.next == Next.CHOOSE && table.current.person && table.options.size > 1, onClick = { stage.showTip() },
)

@Composable
private fun Words(stage: Stage, table: Table, modifier: Modifier) {
    AnimatedContent(
        newsText(stage.news, table), modifier,
        transitionSpec = { (fadeIn(tween(160)) + slideInVertically(tween(200)) { it / 3 }) togetherWith fadeOut(tween(90)) },
        contentAlignment = Alignment.Center, label = "news",
    ) { text ->
        Title(text, Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, 18.sp, look.onGround, TextAlign.Center, 2)
    }
}

@Composable
private fun newsText(news: News?, table: Table): String {
    fun name(seat: Int) = table.players[seat].name
    return when (news) {
        null -> ""
        is News.Turn -> if (table.ownDice) stringResource(R.string.news_own, name(news.seat)) else if (table.players[news.seat].person) stringResource(if (table.diceNeeded == 2) R.string.news_turn_two else R.string.news_turn, name(news.seat)) else stringResource(R.string.news_thinks, name(news.seat))
        is News.Choose -> stringResource(R.string.news_choose, news.value)
        is News.ChooseDie -> stringResource(R.string.news_choose_die)
        is News.Thinks -> stringResource(R.string.news_thinks, name(news.seat))
        is News.Stuck -> stringResource(R.string.news_stuck, news.value)
        is News.Sixes -> stringResource(R.string.news_sixes)
        is News.Again -> when (news.why) {
            Why.SIX -> stringResource(R.string.news_again_six, name(news.seat))
            Why.CAUGHT -> stringResource(R.string.news_again_caught, name(news.seat))
            Why.HOME -> stringResource(R.string.news_again_home, name(news.seat))
        }
        is News.Caught -> stringResource(if (news.toStart) R.string.news_caught_start else R.string.news_caught, name(news.seat), name(news.victim))
        is News.Home -> stringResource(R.string.news_home, name(news.seat))
        is News.Up -> stringResource(R.string.news_up, news.to)
        is News.Down -> stringResource(R.string.news_down, news.to)
        is News.Need -> stringResource(R.string.news_need, news.need)
        is News.Bump -> stringResource(R.string.news_bump, name(news.seat), name(news.victim))
        is News.Done -> if (news.place == 1) stringResource(R.string.news_wins, name(news.seat)) else stringResource(R.string.news_done, name(news.seat), news.place)
        is News.Tip -> stringResource(
            when (news.reason) {
                Reason.CATCH -> R.string.tip_catch
                Reason.HOME -> R.string.tip_home
                Reason.LEAVE -> R.string.tip_leave
                Reason.SAFE -> R.string.tip_safe
                Reason.ESCAPE -> R.string.tip_escape
                Reason.AHEAD -> R.string.tip_ahead
                Reason.CLIMB -> R.string.tip_climb
                Reason.AVOID -> R.string.tip_avoid
            },
        )
    }
}

/** For a table that rolls a real die: six faces to say what came up. */
@Composable
private fun OwnDice(stage: Stage, modifier: Modifier) {
    val table = stage.table
    val feel = LocalFeel.current
    var first by remember(table.log.size) { mutableStateOf<Int?>(null) }
    Column(
        modifier.widthIn(max = 560.dp).fillMaxWidth().padding(8.dp).navigationBarsPadding().sheet(look, 24.dp).padding(12.dp),
        Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally,
    ) {
        Title(
            if (table.diceNeeded == 2) stringResource(if (first == null) R.string.own_first else R.string.own_second, table.current.name) else stringResource(R.string.own_what, table.current.name),
            size = 18.sp, align = TextAlign.Center,
        )
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
            for (value in 1..6) {
                val label = stringResource(R.string.we_rolled, value)
                Box(
                    Modifier.weight(1f).heightIn(min = 56.dp).clickable(role = Role.Button) {
                        feel.tap()
                        val one = first
                        when {
                            table.diceNeeded == 1 -> stage.ask(Act.Own(listOf(value)))
                            one == null -> first = value
                            else -> stage.ask(Act.Own(listOf(one, value)))
                        }
                    }.semantics { contentDescription = label },
                    Alignment.Center,
                ) { DiePic(value, 52.dp) }
            }
        }
    }
}
