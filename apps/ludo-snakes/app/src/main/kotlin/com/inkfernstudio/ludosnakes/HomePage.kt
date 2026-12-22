package com.inkfernstudio.ludosnakes

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.inkfernstudio.ludosnakes.logic.*
import java.time.LocalDate

/** Words painted on the sky: a pale outline first, then the colour. */
@Composable
fun Painted(text: String, size: TextUnit, colour: Color, edge: Color, modifier: Modifier = Modifier) {
    val style = TextStyle(fontFamily = Hillbrush, fontSize = size, lineHeight = 1.em, textAlign = TextAlign.Center)
    val wide = with(LocalDensity.current) { size.toPx() } * .2f
    Box(modifier, Alignment.Center) {
        Text(text, Modifier.clearAndSetSemantics { }, edge, style = style.copy(drawStyle = Stroke(wide, join = StrokeJoin.Round)))
        Text(text, color = colour, style = style)
    }
}

@Composable
fun HomePage(app: App) {
    val dark = look.night
    Box(Modifier.fillMaxSize()) {
        Picture(Modifier.fillMaxSize(), dark) {
            val tall = size.height > size.width
            town(Light(dark), if (tall) .36f else .62f, houses = !tall)
            val bead = 7.5.dp.toPx()
            val half = size.width / 2
            garland(Offset(-bead, bead), Offset(half, bead), 34.dp.toPx(), bead)
            garland(Offset(half, bead), Offset(size.width + bead, bead), 34.dp.toPx(), bead)
        }
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            if (maxWidth > maxHeight) {
                val tall = minOf(maxHeight - 122.dp, (maxWidth * .5f - 30.dp) / 2 * 1.4f)
                Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), Arrangement.spacedBy(18.dp), Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
                        Name(.8f)
                        CarryOn(app)
                        Doors(app)
                    }
                    Column(Modifier.weight(1.05f).verticalScroll(rememberScrollState()).padding(top = 26.dp), Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth().height(tall), Arrangement.spacedBy(12.dp)) {
                            Lid(app, Kind.LUDO, Modifier.weight(1f).fillMaxHeight())
                            Lid(app, Kind.SNAKES, Modifier.weight(1f).fillMaxHeight())
                        }
                        Ways(app)
                    }
                }
            } else {
                val wide = minOf(maxWidth, 620.dp)
                val space = maxHeight
                Column(
                    Modifier.align(Alignment.TopCenter).width(wide).heightIn(min = maxHeight).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 24.dp, bottom = 8.dp),
                    Arrangement.SpaceBetween, Alignment.CenterHorizontally,
                ) {
                    Name(1f)
                    Spacer(Modifier.height(10.dp))
                    CarryOn(app)
                    Spacer(Modifier.height(12.dp))
                    if (LocalDensity.current.fontScale > 1.3f) {
                        // Large text gets a whole row for each game, with the name beside the board.
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            LongLid(app, Kind.LUDO)
                            LongLid(app, Kind.SNAKES)
                        }
                    } else {
                        // The lids give way a little, so that everything fits when games are waiting.
                        val taken = when (app.house.tables.size) { 0 -> 318.dp; 1 -> 402.dp; else -> 452.dp }
                        val half = (wide - 44.dp) / 2
                        Row(Modifier.fillMaxWidth().height((space - taken).coerceIn(half * 1.02f, half * 1.34f)), Arrangement.spacedBy(12.dp)) {
                            Lid(app, Kind.LUDO, Modifier.weight(1f).fillMaxHeight())
                            Lid(app, Kind.SNAKES, Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Doors(app)
                    Spacer(Modifier.height(12.dp))
                    Ways(app)
                }
            }
        }
    }
}

@Composable
private fun Name(scale: Float) {
    val edge = if (look.night) Color(0xFF0B2F3A) else Ink.Ivory
    val label = stringResource(R.string.store_name)
    Column(Modifier.clearAndSetSemantics { contentDescription = label; heading() }, horizontalAlignment = Alignment.CenterHorizontally) {
        // The name is a picture. It keeps its size when the phone's text grows, and TalkBack reads it once.
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
            Painted(stringResource(R.string.name_top), (66 * scale).sp, if (look.night) Ink.Saffron else Ink.Vermilion, edge)
            Painted(stringResource(R.string.name_low), (29 * scale).sp, if (look.night) Ink.Ivory else Ink.TealDeep, edge, Modifier.offset(y = (-7).dp))
        }
    }
}

/** The game that was left standing: one tap and everybody is back at the table. */
@Composable
private fun CarryOn(app: App) {
    val table = app.house.tables.firstOrNull() ?: return
    val l = look
    val others = app.house.tables.size - 1
    val gone = stringResource(R.string.game_removed)
    var more by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().sheet(l).padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = if (others > 0) 4.dp else 12.dp), Arrangement.spacedBy(2.dp)) {
        TableRow(table) { app.go("table:${table.id}") }
        if (others > 0) {
            val feel = LocalFeel.current
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { feel.tap(); more = !more }.padding(horizontal = 6.dp),
                Arrangement.SpaceBetween, Alignment.CenterVertically,
            ) {
                Title(stringResource(if (more) R.string.fewer_games else R.string.more_games, others), size = 16.sp, colour = l.soft)
            }
        }
        if (more) for (other in app.house.tables.drop(1)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { TableRow(other) { app.go("table:${other.id}") } }
                Key(Sign.BIN, stringResource(R.string.remove_game), colour = l.soft) {
                    val before = app.house
                    app.set(before.clear(other.id))
                    app.notice = Notice(gone) { app.set(app.house.copy(tables = before.tables)) }
                }
            }
        }
    }
}

@Composable
private fun TableRow(table: Table, onClick: () -> Unit) {
    val l = look
    val narrow = LocalDensity.current.fontScale > 1.4f
    val words: @Composable (Modifier) -> Unit = { m ->
        Column(m) {
            Title(gameName(table), size = 18.sp, lines = 2)
            Say(stringResource(R.string.turn_of, table.current.name), size = 14.sp, colour = l.soft, lines = 2)
        }
    }
    val row = Modifier.fillMaxWidth().clickable(onClickLabel = stringResource(R.string.carry_on), onClick = onClick)
    if (narrow) {
        Column(row, Arrangement.spacedBy(8.dp)) {
            words(Modifier.fillMaxWidth())
            Block(stringResource(R.string.carry_on), Modifier.fillMaxWidth(), sign = Sign.PLAY, size = 18.sp, onClick = onClick)
        }
    } else {
        Row(row, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Box(Modifier.width((34 + 20 * (table.players.size - 1)).dp)) {
                table.players.forEachIndexed { i, p -> FacePic(p.face, 36.dp, Modifier.offset(x = (i * 20).dp), Ink.sides[table.colour(i)]) }
            }
            words(Modifier.weight(1f))
            Block(stringResource(R.string.carry_on), size = 17.sp, height = 52.dp, onClick = onClick)
        }
    }
}

/** A game box with its board on the lid. */
@Composable
private fun Lid(app: App, kind: Kind, modifier: Modifier) {
    val l = look
    val feel = LocalFeel.current
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val size by animateFloatAsState(if (down) .965f else 1f, spring(dampingRatio = .5f, stiffness = 700f), label = "lid")
    val name = stringResource(if (kind == Kind.LUDO) R.string.ludo else R.string.snakes)
    val players = stringResource(R.string.two_to_four)
    val paint = app.house.manner.paint
    Box(modifier.scale(size).clickable(source, null, role = Role.Button) { feel.tap(); app.go("setup:${kind.name}") }.clearAndSetSemantics { contentDescription = name; role = Role.Button; onClick { app.go("setup:${kind.name}"); true } }) {
        Picture(Modifier.fillMaxSize(), kind, paint, l) {
            val w = this.size.width
            val h = this.size.height
            val colour = if (kind == Kind.LUDO) Ink.Vermilion else Color(0xFF1C7C6B)
            lacquer(androidx.compose.ui.geometry.Rect(0f, 0f, w, h), colour, 24.dp.toPx(), 7.dp.toPx(), Ink.Ivory, gleam = .12f)
            // The name needs the lower end of the lid, whatever its height.
            val board = minOf(w * .88f, h * .945f - 68.dp.toPx())
            val inner = androidx.compose.ui.graphics.drawscope.CanvasDrawScope()
            withTransform({
                translate((w - board) / 2, h * .055f)
                rotate(if (kind == Kind.LUDO) -3.5f else 3.5f, Offset(board / 2, board / 2))
            }) {
                inner.draw(this, layoutDirection, drawContext.canvas, androidx.compose.ui.geometry.Size(board, board)) {
                    if (kind == Kind.LUDO) ludoBoard(painted(paint), listOf(0, 1, 2, 3)) else hillBoard(painted(paint), Hill.of("QUICK_HILL"))
                }
            }
            val s = board / 352f
            val left = (w - board) / 2
            val foot = h * .055f + board
            if (kind == Kind.LUDO) {
                pawn(0, Offset(left + 50f * s, foot * .985f), 74f * s)
                pawn(1, Offset(left + 114f * s, foot * 1.01f), 74f * s)
                die(6, Offset(left + 298f * s, foot - board * .1f), 64f * s)
            } else {
                pawn(2, Offset(left + 306f * s, foot * .99f), 74f * s)
                pawn(3, Offset(left + 244f * s, foot * 1.01f), 74f * s)
                die(5, Offset(left + 48f * s, foot - board * .1f), 64f * s)
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 21.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Title(name, size = if (kind == Kind.LUDO) 24.sp else 16.sp, colour = Ink.Ivory, align = TextAlign.Center, lines = 2)
            Say(players, size = 13.sp, colour = Ink.Ivory, align = TextAlign.Center, lines = 1)
        }
    }
}

@Composable
private fun LongLid(app: App, kind: Kind) {
    val feel = LocalFeel.current
    val paint = app.house.manner.paint
    val colour = if (kind == Kind.LUDO) Ink.Vermilion else Color(0xFF1C7C6B)
    Row(
        Modifier.fillMaxWidth().drawBehind { lacquer(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height), colour, 24.dp.toPx(), 7.dp.toPx(), Ink.Ivory, gleam = .12f) }
            .clickable(role = Role.Button) { feel.tap(); app.go("setup:${kind.name}") }.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 25.dp),
        Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
    ) {
        Picture(Modifier.size(112.dp, 114.dp), kind, paint) {
            if (kind == Kind.LUDO) ludoBoard(painted(paint), listOf(0, 1, 2, 3)) else hillBoard(painted(paint), Hill.of("QUICK_HILL"))
        }
        Column(Modifier.weight(1f)) {
            Title(stringResource(if (kind == Kind.LUDO) R.string.ludo else R.string.snakes), size = 20.sp, colour = Ink.Ivory)
            Say(stringResource(R.string.two_to_four), size = 13.sp, colour = Ink.Ivory)
        }
    }
}

/** The levels and today's game. */
@Composable
private fun Doors(app: App) {
    val names = stringArrayResource(R.array.face_names).toList() + stringResource(R.string.player_number, 1)
    val today = LocalDate.now().toString()
    val house = app.house
    val stacked = LocalDensity.current.fontScale > 1.3f
    val levels: @Composable (Modifier) -> Unit = { m ->
        Door(Sign.LAMP, stringResource(R.string.levels), stringResource(R.string.levels_done, house.lamps.size, Road.STOPS.size), m) { app.go("levels") }
    }
    val daily: @Composable (Modifier) -> Unit = { m ->
        val place = house.days[today]
        val note = if (place == null) stringResource(R.string.today_note) else stringResource(R.string.today_place, place)
        Door(Sign.SUN, stringResource(R.string.today_title), note, m) { app.today(today, names) }
    }
    if (stacked) {
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
            levels(Modifier.fillMaxWidth())
            daily(Modifier.fillMaxWidth())
        }
    } else {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
            levels(Modifier.weight(1f).fillMaxHeight())
            daily(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun Door(sign: Sign, title: String, note: String, modifier: Modifier, onClick: () -> Unit) {
    val feel = LocalFeel.current
    val l = look
    Row(
        modifier.heightIn(min = 64.dp).sheet(l, 20.dp).clickable(role = Role.Button) { feel.tap(); onClick() }.padding(horizontal = 14.dp, vertical = 10.dp),
        Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
    ) {
        Mark(sign, 28.dp, if (l.night) Ink.Saffron else l.accent)
        Column(Modifier.weight(1f)) {
            Title(title, size = 18.sp, lines = 2)
            Say(note, size = 13.sp, colour = l.soft, lines = 2)
        }
    }
}

/** The smaller ways: scores, dice, help, settings. */
@Composable
private fun Ways(app: App) {
    FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Arrangement.spacedBy(10.dp), maxItemsInEachRow = if (LocalDensity.current.fontScale > 1.3f) 2 else 4) {
        Way(Sign.CUP, stringResource(R.string.scores)) { app.go("book") }
        Way(Sign.DICE, stringResource(R.string.dice_count)) { app.go("dice") }
        Way(Sign.BOOK, stringResource(R.string.how_to_play)) { app.go("help") }
        Way(Sign.GEAR, stringResource(R.string.settings)) { app.go("settings") }
    }
}

@Composable
private fun RowScope.Way(sign: Sign, label: String, onClick: () -> Unit) {
    val feel = LocalFeel.current
    Column(
        Modifier.weight(1f).clickable(role = Role.Button) { feel.tap(); onClick() }.semantics(mergeDescendants = true) { },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(54.dp), Alignment.Center) {
            Picture(Modifier.fillMaxSize(), look) {
                lacquer(androidx.compose.ui.geometry.Rect(2f, 2f, size.width - 2f, size.height - 2f), Ink.Teal.light(.12f), size.width / 2, 4.dp.toPx(), Ink.Saffron, gleam = .2f)
            }
            Mark(sign, 25.dp, Ink.Ivory, Modifier.offset(y = (-2).dp))
        }
        Title(label, Modifier.fillMaxWidth().padding(top = 3.dp), 14.sp, Ink.Ivory, TextAlign.Center, 2)
    }
}
