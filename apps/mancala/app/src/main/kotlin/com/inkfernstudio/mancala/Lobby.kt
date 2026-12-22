package com.inkfernstudio.mancala

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.stringArrayResource as names
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import com.inkfernstudio.mancala.logic.*
import dev.factory.ui.*

@Composable
fun ClubTheme(night: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CollectionTheme(
        Palette(0xfff7f2e7, 0xfffffcf6, 0xff192f27, 0xff125344, 0xffd7e8d9),
        Palette(0xff0a211e, 0xff15312b, 0xfffff5df, 0xfff7c481, 0xff493822),
        night,
        content,
    )
}

@Composable
fun Seedhush() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val ink = MaterialTheme.colorScheme.primary
        Canvas(Modifier.size(30.dp)) {
            val w = size.width
            for (i in 0..2) {
                rotate(i * 120f) {
                    drawOval(
                        if (i == 1) Color(0xffce833c) else ink,
                        Offset(w * .36f, 0f),
                        Size(w * .28f, w * .46f),
                    )
                }
            }
        }
        Text(
            str(R.string.seedhush),
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            fontFamily = FontFamily.Serif,
            letterSpacing = (-.7).sp,
        )
    }
}

@Composable
private fun SetupCard(icon: Symbol, title: String, value: String, m: Modifier, click: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        m.clip(RoundedCornerShape(19.dp))
            .background(colors.surface)
            .clickable(onClick = click, role = Role.Button)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Glyph(icon, 18.dp, colors.primary)
            Spacer(Modifier.width(6.dp))
            Text(
                title,
                Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                value,
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Glyph(Symbol.Next, 15.dp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Lobby(c: Club, save: (Club) -> Unit, start: (Boolean) -> Unit, go: (Screen) -> Unit) {
    val ongoing = c.match?.takeUnless { it.board.over }
    val b = ongoing?.board ?: Board(c.rule)
    var picker by rememberSaveable { mutableIntStateOf(0) }
    val levels = names(R.array.levels)
    val games = names(R.array.names)
    val colors = MaterialTheme.colorScheme
    AdaptivePair(
        primary = { DisplayBoard(b, c.wood, c.seedType) },
        secondary = {
            if (ongoing != null) {
                Text(
                    str(R.string.active_game),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                )
                Text(
                    games[b.rule.ordinal] + "  " + str(R.string.score, b.score(0), b.score(1)),
                    fontSize = 28.sp,
                    fontFamily = FontFamily.Serif,
                )
                Lead(R.string.resume) { go(Screen.Play) }
                Text(str(R.string.prompt))
            } else {
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SetupCard(
                        Symbol.Table,
                        str(R.string.variation),
                        games[c.rule.ordinal],
                        Modifier.weight(1f).fillMaxHeight(),
                    ) {
                        picker = 1
                    }
                    SetupCard(
                        Symbol.User,
                        str(R.string.difficulty),
                        levels[c.strength],
                        Modifier.weight(1f).fillMaxHeight(),
                    ) {
                        picker = 2
                    }
                }
                Button(
                    { start(true) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 62.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Glyph(Symbol.Play, 21.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        str(R.string.versus_phone),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                OutlinedButton(
                    { start(false) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, colors.outline),
                ) {
                    Glyph(Symbol.Pair, 20.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(str(R.string.play_local), style = MaterialTheme.typography.titleMedium)
                }
                if (c.match != null)
                    ChoiceRow(Symbol.Clock, str(R.string.historic)) { go(Screen.Result) }
            }
            ChoiceRow(
                Symbol.Book,
                str(R.string.rules),
                str(R.string.play_set, b.rule.n, b.rule.seeds),
            ) {
                go(Screen.Rules)
            }
        },
    )
    if (picker != 0)
        ModalBottomSheet(
            onDismissRequest = { picker = 0 },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            val rules = picker == 1
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                Title(str(if (rules) R.string.variation else R.string.strength))
                (if (rules) games else levels).forEachIndexed { i, label ->
                    val selected = if (rules) c.rule.ordinal == i else c.strength == i
                    val rule = Rule.entries[i]
                    val info =
                        if (rules) str(R.string.play_set, rule.n, rule.seeds)
                        else str(R.string.won, c.wins[c.rule.name + i] ?: 0)
                    ChoiceRow(
                        if (selected) Symbol.Tick else if (rules) Symbol.Table else Symbol.User,
                        label,
                        info,
                    ) {
                        save(if (rules) c.copy(rule = rule) else c.copy(strength = i))
                        picker = 0
                    }
                }
            }
        }
}

@Composable
fun Explore(c: Club, go: (Screen) -> Unit) {
    val choices =
        listOf(
            Triple(Screen.Map, Symbol.Route, str(R.string.passport, c.stamps.size)),
            Triple(Screen.Tactics, Symbol.Hint, str(R.string.progress, c.solved.size)),
            Triple(Screen.Cup, Symbol.Cup, str(R.string.cupcount, c.cups)),
            Triple(Screen.Rules, Symbol.Book, str(R.string.animate)),
        )
    choices.forEachIndexed { i, (screen, icon, info) ->
        val tint = listOf(0xff124d42, 0xff703924, 0xff33435d, 0xff3e5330)[i]
        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(tint))
                .clickable { go(screen) }
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier.size(56.dp).background(Color(0x1fffffff), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Glyph(icon, 30.dp, Color(0xffffd798))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    str(screen.id),
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Text(info, style = MaterialTheme.typography.bodyMedium, color = Color(0xfff1eadc))
            }
            Glyph(Symbol.Next, 18.dp, Color.White)
        }
    }
}

@Composable
fun ScoreRow(b: Board, side: Int, solo: Boolean, piece: Int) {
    val colors = MaterialTheme.colorScheme
    val active = b.turn == side
    val player =
        if (side == 0) {
            if (solo) R.string.player_one else R.string.you
        } else if (solo) R.string.phone else R.string.them
    Row(
        Modifier.fillMaxWidth()
            .background(
                if (active) colors.primaryContainer else colors.surface,
                RoundedCornerShape(18.dp),
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (active) Glyph(Symbol.Play, 19.dp, colors.primary)
        Text(
            str(player),
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        if (androidx.compose.ui.platform.LocalDensity.current.fontScale < 1.5f) {
            Canvas(Modifier.width(112.dp).height(32.dp)) {
                val radius = 12.dp.toPx()
                drawRoundRect(Color(0xff403125), cornerRadius = CornerRadius(radius))
                drawRoundRect(
                    Brush.verticalGradient(listOf(Color(0xff241b17), Color(0xff75452c))),
                    topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                    size = Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()),
                    cornerRadius = CornerRadius(radius),
                )
                val count = b.score(side).coerceAtMost(20)
                repeat(count) { j ->
                    val at =
                        Offset(
                            (10f + (j % 10) * 10.1f).dp.toPx(),
                            (if (j < 10) 10.dp else 22.dp).toPx(),
                        )
                    gem(at, 5.5.dp.toPx(), if (side == 0) piece else (piece + 1) % 3, j * 143f)
                }
            }
        }
        Text(
            b.score(side).toString(),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
        )
    }
}

@Composable
fun ResultPanel(m: Match, c: Club) {
    val b = m.board
    val victory = b.winner == 0 || (!m.solo && b.winner == 1)
    val text =
        when {
            b.winner < 0 -> str(R.string.drawn)
            !m.solo -> str(R.string.winner, str(if (b.winner == 0) R.string.you else R.string.them))
            victory -> str(R.string.winning)
            else -> str(R.string.lost)
        }
    Column(
        Modifier.fillMaxWidth()
            .background(Color(0xff113f37), RoundedCornerShape(24.dp))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Glyph(if (victory) Symbol.Cup else Symbol.Table, 36.dp, Color(0xffffcd81))
        Text(
            text,
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium,
            fontFamily = FontFamily.Serif,
        )
        Text(
            str(R.string.score, b.score(0), b.score(1)),
            color = Color(0xffffda96),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
        )
    }
    PitBoard(b, wood = c.wood, seed = c.seedType)
    Text(str(R.string.turn_hint))
}
