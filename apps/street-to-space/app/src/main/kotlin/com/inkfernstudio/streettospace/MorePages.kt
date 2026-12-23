package com.inkfernstudio.streettospace

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.inkfernstudio.streettospace.art.*
import com.inkfernstudio.streettospace.logic.*
import kotlin.math.abs

@Composable
private fun Purse(game: Game, title: String, color: Color = skin.ink, extra: @Composable () -> Unit = {}) = Dense(1.3f) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 18.dp, end = 14.dp, top = 12.dp, bottom = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Head(title, Modifier.weight(1f), 27.sp, color, lines = 1)
        extra()
        Row(Modifier.clip(CircleShape).background(Color(0xFF2A2350)).padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            Coin(26.dp)
            Bold(game.m(game.cash), size = 17.sp, color = Color.White, lines = 1)
        }
    }
}

// ---- Ideas: a string of lamps for every place, against the night

private val dusk = Brush.verticalGradient(listOf(Color(0xFF17123F), Color(0xFF3A2470), Color(0xFF5E2F7E)))

@Composable
fun IdeasPage(game: Game) {
    val e = game.e
    val list = rememberLazyListState(0)
    var cards by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(dusk)) {
        Purse(game, if (cards) "Cards" else "Ideas", Color.White)
        Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp).clip(CircleShape).background(Color.White.copy(alpha = .14f)).padding(3.dp)) {
            for (on in listOf(false, true)) Box(Modifier.clip(CircleShape).background(if (cards == on) Color.White else Color.Transparent).clickable(role = Role.Tab) { game.feel.tap(); cards = on }.heightIn(min = 42.dp).padding(horizontal = 20.dp), Alignment.Center) { Bold(if (on) "Business cards" else "Ideas", color = if (cards == on) Color(0xFF2A2350) else Color.White) }
        }
        if (cards) { CardAlbum(game); return@Column }
        LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            for (p in e.place downTo 0) item(p) { Lamps(game, p) }
            if (e.place < PLACES - 1) item("next") { Say("More ideas wait in ${Catalog.places[e.place + 1].name}", Modifier.padding(horizontal = 24.dp, vertical = 8.dp), color = Color.White.copy(alpha = .7f), align = TextAlign.Center) }
        }
    }
}

/** All 35 cards. A place that isn't open yet shows only shadows, so there's something to look forward to. */
@Composable
private fun CardAlbum(game: Game) = LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    val e = game.e
    item("about") { Say("Each rank makes a business earn 1.5 times more, for good. Cards come in crates: from goals, small jobs, parcels and races against Crane.", Modifier.widthIn(max = 600.dp), 14.sp, Color.White.copy(alpha = .85f)) }
    for (p in (e.place downTo 0) + ((e.place + 1) until PLACES)) item(p) {
        val open = p <= e.place
        Column(Modifier.widthIn(max = 620.dp), Arrangement.spacedBy(6.dp)) {
            Head(if (open) Catalog.places[p].name else "???", size = 18.sp, color = Color.White)
            Dense(1.1f) {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                    for (b in Catalog.inPlace(p)) {
                        val copies = e.cards[b.id]
                        val rank = Crates.rank(copies)
                        val from = if (rank == 0) 0 else Crates.RANKS[rank - 1]
                        val to = Crates.RANKS.getOrNull(rank)
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (rank > 0) Color.White else Color.White.copy(alpha = .16f)).semantics(mergeDescendants = true) { contentDescription = if (open) "${b.name}, rank $rank" else "Not found yet" }.padding(5.dp), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                            Box {
                                if (rank > 0) Thumb(b.id, 40, 54.dp) else Box(Modifier.size(54.dp), Alignment.Center) { Sign(if (open) Mark.SHOP else Mark.LOCK, 24.dp, Color.White.copy(alpha = .4f)) }
                                if (rank > 0) RankMark(rank, Modifier.align(Alignment.TopStart).offset((-5).dp, (-5).dp))
                            }
                            Bold(if (open) b.name else "???", size = 10.sp, color = if (rank > 0) Color(0xFF2A2350) else Color.White.copy(alpha = .7f), align = TextAlign.Center, lines = 1)
                            if (to != null) Meter((copies - from).toFloat() / (to - from), Modifier.fillMaxWidth(), Color(0xFF7352D9), Color(0x337352D9), 6.dp)
                            Bold(if (to == null) "Full" else "${copies - from}/${to - from}", size = 10.sp, color = if (rank > 0) Color(0xFF6A6392) else Color.White.copy(alpha = .7f), lines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Lamps(game: Game, place: Int) = Dense(1.15f) {
    val e = game.e
    val ideas = Ideas.inPlace(place)
    Column(Modifier.widthIn(max = 620.dp).fillMaxWidth().padding(horizontal = 10.dp)) {
        Row(Modifier.padding(horizontal = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Head(Catalog.places[place].name, Modifier.weight(1f), 19.sp, Color.White, lines = 1)
            Bold("${ideas.count { it.id in e.ideas }} of 13", color = Color(0xFFFFE27A), lines = 1)
        }
        Box(Modifier.fillMaxWidth()) {
            Canvas(Modifier.matchParentSize()) {
                val w = size.width / 5
                val wire = Color(0xFFB9A6FF).copy(alpha = .45f)
                val y0 = 14.dp.toPx()
                val path = Path().apply { moveTo(0f, y0 * .5f); for (n in 0 until 5) quadraticTo(w * (n + .5f), y0 * 2.2f, w * (n + 1), y0 * .6f) }
                drawPath(path, wire, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                for (n in 0 until 5) drawLine(wire, Offset(w * (n + .5f), y0 * 1.4f), Offset(w * (n + .5f), size.height * .55f), 2.5.dp.toPx())
            }
            Column(Modifier.padding(top = 26.dp), Arrangement.spacedBy(10.dp)) {
                for (row in 0..1) Row(Modifier.fillMaxWidth()) { for (n in 0 until 5) Lamp(game, ideas[n * 2 + row], Modifier.weight(1f)) }
                Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) { for (n in 0..2) Lamp(game, ideas[10 + n], Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Lamp(game: Game, idea: Idea, modifier: Modifier) {
    val e = game.e
    val mine = idea.id in e.ideas
    val open = Rules.ideaOpen(e, idea)
    val price = Rules.ideaCost(e, idea)
    val can by remember(price, open) { derivedStateOf { open && game.cash >= price } }
    val pulse = rememberInfiniteTransition(label = "lamp").animateFloat(.35f, 1f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "glow")
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { game.feel.page(); game.sheet = Sheet.Thought(idea.id) }
            .clearAndSetSemantics { contentDescription = "${idea.name}. ${if (mine) "Yours" else if (open) "Costs ${game.m(price)}" else "Not open yet"}"; role = Role.Button; onClick { game.sheet = Sheet.Thought(idea.id); true } }.padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(Modifier.size(62.dp), Alignment.Center) {
            Drawn(Modifier.matchParentSize()) { p ->
                val c = size.width / 2
                val r = c * .74f
                if (mine) p.glow(rgb(0xFFD66B).alpha(.75f), c, c, c) else if (can) p.glow(rgb(0x5FF0A8).alpha(.8f * pulse.value), c, c, c)
                p.oval(rgb(if (mine) 0xFFB01F else if (can) 0x14A860 else if (open) 0x8D7FD0 else 0x3E356E), c, c, r, r)
                p.oval(rgb(if (mine) 0xFFE28A else if (open) 0xF6F3FF else 0x2C2658), c, c, r * .86f, r * .86f)
            }
            val b = idea.business
            if (b != null && (open || mine)) Drawn(Modifier.size(38.dp)) { Models.business(Iso(it, size.width / 2, size.height * .42f, size.width / 19f), b.id, if (idea.kind == IdeaKind.SECOND) 2 else 0) }
            else Sign(if (!open && !mine) Mark.LOCK else when (idea.kind) { IdeaKind.TAPS -> Mark.HAND; IdeaKind.AWAY -> Mark.CLOCK; else -> Mark.SHOP }, 24.dp, if (open || mine) Color(0xFF6A3FC0) else Color(0xFF7468B4))
            if (mine) Box(Modifier.align(Alignment.BottomEnd).padding(3.dp).size(19.dp).background(Color(0xFF14A860), CircleShape), Alignment.Center) { Sign(Mark.TICK, 12.dp, Color.White) }
        }
        Bold(if (mine) "×3".takeIf { idea.business != null } ?: "On" else if (open) game.m(price) else if (idea.business != null) "Level ${idea.needs}" else "Own ${idea.owned}", Modifier.background(Color(0xFF2B1C5E), CircleShape).padding(horizontal = 6.dp), 12.sp, color = if (can) Color(0xFF7CF5B8) else Color.White.copy(alpha = if (mine || open) .9f else .6f), align = TextAlign.Center, lines = 1)
    }
}

// ---- Shares

@Composable
fun SharesPage(game: Game) {
    val e = game.e
    val time = game.clock / Market.TICK * Market.TICK
    var chosen by remember { mutableIntStateOf(0) }
    val (about, up) = remember(time / 3_600_000, e.seed) { Paper.tip(e, time) }
    Column(Modifier.fillMaxSize().background(skin.panel)) {
        Purse(game, "Shares")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp).padding(bottom = 20.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
            Column(Modifier.widthIn(max = 620.dp), Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(skin.sunk).padding(12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    Portrait(13, 42.dp, .5f)
                    Say("\"I hear ${COMPANIES[about].name} will go ${if (up) "up" else "down"} this hour.\" She's right four times out of five.", Modifier.weight(1f), 14.sp)
                }
                for (c in COMPANIES.indices) CompanyRow(game, c, time, chosen == c) { game.feel.page(); chosen = if (chosen == c) -1 else c }
                Say("Buy low, sell high. Up to ${game.m(Market.limit(e))} fits in one company, and that grows with your earnings. These companies are made up, and so is the money.", size = 13.sp, color = skin.soft)
            }
        }
    }
}

@Composable
private fun CompanyRow(game: Game, c: Int, time: Long, open: Boolean, toggle: () -> Unit) {
    val e = game.e
    val company = COMPANIES[c]
    val past = remember(time, c, e.seed, open) { val span = if (open) 180 else 60; (0..60).map { Market.price(e, c, time - (60 - it) * span * 60_000L / 60) } }
    val price = past.last()
    val change = price / past.first() - 1
    val held = e.shares[c]
    val worth = Market.worth(e, c, time)
    val tone = if (change >= 0) skin.good else skin.bad
    Tile(Modifier.fillMaxWidth(), pad = 0.dp) {
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = toggle).padding(14.dp).semantics(mergeDescendants = true) { stateDescription = if (open) "Open" else "Closed" }, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Bold(company.name, size = 17.sp, lines = 1)
                Say(if (held.units > 0) "Yours: ${game.m(worth)}" else company.line, size = 13.sp, color = if (held.units > 0) skin.ink else skin.soft, lines = 1)
            }
            if (!open) Curve(past, tone, Modifier.size(84.dp, 34.dp), false)
            Column(horizontalAlignment = Alignment.End) {
                Bold(Format.money(price).let { if (price < 1000) "%.1f".format(java.util.Locale.ROOT, price) else it }, size = 17.sp, lines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) { Sign(if (change >= 0) Mark.UP else Mark.DOWN, 10.dp, tone); Bold("${abs(change * 100).toInt()}%", size = 13.sp, color = tone, lines = 1) }
            }
        }
        if (open) Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp), Arrangement.spacedBy(10.dp)) {
            Curve(past, tone, Modifier.fillMaxWidth().height(120.dp), true, if (held.units > 0) held.paid / held.units else null)
            Say(if (held.units > 0) { val gain = worth - held.paid; "You paid ${game.m(held.paid)}. ${if (gain >= 0) "Up" else "Down"} ${game.m(abs(gain))}. The dashed line is your price." } else "The last 3 hours. ${company.line}.", size = 13.sp, color = skin.soft)
            val room = Market.room(e.copy(money = game.cash), c)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Press("Buy half", Modifier.weight(1f), enabled = room >= 1, size = 15.sp, label = "Buy half of ${company.name}") { game.invest(c, room / 2) }
                Press("Buy all", Modifier.weight(1f), enabled = room >= 1, size = 15.sp, label = "Buy as much ${company.name} as allowed") { game.invest(c, room) }
                Press("Sell", Modifier.weight(1f), skin.coral, held.units > 0, 15.sp, "Sell ${company.name}") { game.sell(c) }
            }
        }
    }
}

@Composable
private fun Curve(p: List<Double>, color: Color, modifier: Modifier, fill: Boolean, mark: Double? = null) = Canvas(modifier) {
    val lo = minOf(p.min(), mark ?: Double.MAX_VALUE) * .98
    val hi = maxOf(p.max(), mark ?: 0.0) * 1.02
    fun y(v: Double) = (size.height * (1 - (v - lo) / (hi - lo))).toFloat()
    val line = Path().apply { p.forEachIndexed { i, v -> val x = size.width * i / p.lastIndex; if (i == 0) moveTo(x, y(v)) else lineTo(x, y(v)) } }
    if (fill) {
        val area = Path().apply { addPath(line); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
        drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = .32f), color.copy(alpha = 0f))))
    }
    drawPath(line, color, style = Stroke((if (fill) 3 else 2.4).toFloat().dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    if (mark != null) drawLine(color, Offset(0f, y(mark)), Offset(size.width, y(mark)), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f)))
    drawCircle(color, (if (fill) 5 else 3.5).toFloat().dp.toPx(), Offset(size.width - 2.dp.toPx(), y(p.last())))
}

// ---- Home

@Composable
fun HomePage(game: Game, wide: Boolean) {
    val e = game.e
    val picture: @Composable (Modifier) -> Unit = { m ->
        val night = if (e.home >= 6) 0f else game.night
        val sky = if (e.home == 6) 5 else 0
        Drawn(m.clearAndSetSemantics { contentDescription = "Your home: ${Catalog.homes[e.home]}" }) { p ->
            World.sky(p, size.width, size.height, sky, night, 12f)
            val k = minOf(size.width / 41f, size.height / 41f)
            val i = Iso(p, size.width / 2, size.height * .5f - 5.5f * k + 4 * k * (if (e.home == 7) 1 else 0), k, night)
            Homes.ground(i, e.home)
            Homes.house(i, e.home)
            for (t in e.treasures.sortedBy { Homes.spots[it].let { s -> s.first + s.second } }) Homes.treasure(i, t, Homes.spots[t].first, Homes.spots[t].second)
        }
    }
    val below: @Composable ColumnScope.() -> Unit = {
        val next = e.home + 1
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Head(Catalog.homes[e.home], size = 23.sp)
                Say("You earn for ${Rules.awayHours(e)} hours while away. All earnings +${e.home * 10}%", size = 14.sp, color = skin.soft)
            }
        }
        if (next < Catalog.homes.size) {
            val price = Catalog.homeCost(next)
            Tile(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Drawn(Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF7CC8F2))) { val i = Iso(it, size.width / 2, size.height * .40f, size.width / 27f); i.flat(Homes.lawn(next), -20f, -20f, 40f, 40f); Homes.house(i, next) }
                    Column(Modifier.weight(1f)) {
                        Bold(Catalog.homes[next], size = 17.sp)
                        Say("${Catalog.homeHours[next]} hours while away, earnings +10%", size = 13.sp, color = skin.soft)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Press("Move in for ${game.m(price)}", Modifier.fillMaxWidth(), enabled = game.cash >= price) { game.moveHome() }
            }
        } else Tile(Modifier.fillMaxWidth()) { Bold("There is no finer home than this.") }
        Head("Treasures", size = 20.sp)
        Say("Nobody needs them. Each one stands in your garden, stays in the family, and adds 5% to all earnings.", size = 14.sp, color = skin.soft)
        for (row in Catalog.treasures.indices.chunked(2)) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(10.dp)) {
            for (t in row) {
                val mine = t in e.treasures
                val price = Catalog.treasureCost(t)
                val near = mine || price < e.earned * 1e6 + 1e6
                Tile(Modifier.weight(1f).fillMaxHeight(), pad = 10.dp) {
                    Drawn(Modifier.fillMaxWidth().height(92.dp).clip(RoundedCornerShape(14.dp)).background(if (mine) Color(0xFFFFE9B0) else skin.sunk)) { Homes.treasure(Iso(it, size.width / 2, size.height * .80f, size.height / 5.4f), t, 0f, 0f) }
                    Bold(Catalog.treasures[t], Modifier.padding(top = 7.dp, bottom = 5.dp), 15.sp)
                    Spacer(Modifier.weight(1f))
                    if (mine) Row(Modifier.heightIn(min = 40.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) { Sign(Mark.TICK, 16.dp, skin.good); Bold("Yours", size = 14.sp, color = skin.good) }
                    else Press(if (near) game.m(price) else "Some day", Modifier.fillMaxWidth(), skin.gold, game.cash >= price, 15.sp, "Buy ${Catalog.treasures[t]} for ${game.m(price)}") { game.treasure(t) }
                }
            }
        }
    }
    if (wide) Row(Modifier.fillMaxSize().background(skin.panel)) {
        picture(Modifier.weight(1f).fillMaxHeight())
        Column(Modifier.weight(1f)) { Purse(game, "Home"); Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(12.dp), content = below) }
    } else Box(Modifier.fillMaxSize().background(skin.panel)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            picture(Modifier.fillMaxWidth().aspectRatio(1f))
            Column(Modifier.offset(y = (-22).dp).clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(skin.panel).padding(horizontal = 16.dp).padding(top = 18.dp), Arrangement.spacedBy(12.dp), content = below)
        }
        Purse(game, "", Color.White)
    }
}

// ---- Family

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamilyPage(game: Game) {
    val e = game.e
    Column(Modifier.fillMaxSize().background(skin.panel)) {
        Purse(game, "Family")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp).padding(bottom = 22.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            Column(Modifier.widthIn(max = 620.dp), Arrangement.spacedBy(12.dp)) {
                Tile(Modifier.fillMaxWidth()) {
                    Row(Modifier, Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                        Portrait(0, 84.dp, (e.name / 40f).coerceIn(-.7f, .9f) + .1f, other = e.face)
                        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                            Head(e.leader, size = 22.sp)
                            Say("Generation ${e.generation}" + (e.gift?.let { ". ${it.title}: ${it.line.replaceFirstChar(Char::lowercase)}" } ?: ""), size = 14.sp, color = skin.soft)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Bold("Your name in town", Modifier.weight(1f)); Bold(Cards.nameOf(e.name), color = if (e.name > 5) skin.good else if (e.name < -5) skin.bad else skin.ink) }
                    Canvas(Modifier.fillMaxWidth().padding(vertical = 7.dp).height(14.dp)) {
                        drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF5B2A7A), Color(0xFFCBC5E4), Color(0xFFFF7F9A))), cornerRadius = CornerRadius(size.height / 2))
                        val x = size.width * (.03f + .94f * (e.name + 50) / 100f)
                        drawCircle(Color.White, size.height * .82f, Offset(x, size.height / 2))
                        drawCircle(Color(0xFF2A2350), size.height * .5f, Offset(x, size.height / 2))
                    }
                    Say(
                        when { e.name > 0 -> "People like you: all earnings +${"%.1f".format(java.util.Locale.ROOT, e.name * .8)}%"; e.name < 0 -> "People fear you: every level costs ${"%.1f".format(java.util.Locale.ROOT, -e.name * .4)}% less"; else -> "Kind choices raise what you earn. Hard ones lower what you pay." },
                        size = 14.sp, color = skin.soft,
                    )
                }
                HandOver(game)
                if (e.generation > 1 || e.stars > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Head("What the family knows", Modifier.weight(1f), 20.sp); StarMark(22.dp); Head("${e.stars - e.spent}", size = 20.sp) }
                    for (p in Perk.entries) PerkRow(game, p)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tile(Modifier.weight(1f), onClick = { game.feel.page(); game.sheet = Sheet.Medals }, label = "Awards") { Sign(Mark.MEDAL, 28.dp, skin.gold); Bold("Awards", Modifier.padding(top = 6.dp), 17.sp); Say("${e.awards.size} of ${Awards.all.size}. Earnings +${e.awards.size * 2}%", size = 13.sp, color = skin.soft) }
                    Tile(Modifier.weight(1f), onClick = { game.feel.page(); game.sheet = Sheet.Memories }, label = "Family book") { Sign(Mark.BOOK, 28.dp, skin.violet); Bold("Family book", Modifier.padding(top = 6.dp), 17.sp); Say("The story so far", size = 13.sp, color = skin.soft) }
                }
                if (e.family.isNotEmpty()) {
                    Head("On the wall", size = 20.sp)
                    for (a in e.family.asReversed()) Tile(Modifier.fillMaxWidth(), pad = 10.dp) {
                        Row(Modifier, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                            Box(Modifier.background(Color(0xFFB57B4A), RoundedCornerShape(10.dp)).padding(5.dp).background(Color(0xFFFFF1D6))) { Portrait(0, 54.dp, .4f, Modifier.padding(3.dp), a.face) }
                            Column(Modifier.weight(1f)) { Bold(a.name, size = 17.sp); Say("Got as far as ${if (a.place >= PLACES) "everything" else Catalog.places[a.place].name}, earned ${game.m(a.earned)}", size = 13.sp, color = skin.soft) }
                            StarMark(18.dp); Bold("${a.stars}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HandOver(game: Game) {
    val e = game.e
    val stars = Rules.starsFor(e.earned)
    val may = Rules.mayHandOver(e)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(Color(0xFF3B2A8C), Color(0xFF7A3FB0), Color(0xFFC85A8E)))).padding(16.dp), Arrangement.spacedBy(8.dp)) {
        Row(Modifier, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Head("Hand over to an heir", Modifier.weight(1f), 20.sp, Color.White); StarMark(24.dp); Head("$stars", size = 22.sp, color = Color.White) }
        Say(
            if (may) "A new generation starts again on Corner Street, with $stars new stars. Each star adds 3% to all earnings for good, and buys what the family knows. Money, businesses, home, managers and ideas stay behind. Treasures and awards come along."
            else "Once the Grand Exchange in Big City is yours, an heir can take over. They start again on Corner Street, but with stars that make the whole family stronger.",
            size = 14.sp, color = Color.White.copy(alpha = .92f),
        )
        if (e.stars > 0) Say("The family has ${e.stars} stars: earnings +${e.stars * 3}%", size = 14.sp, color = Color(0xFFFFE27A))
        Press(if (may) "Meet the heirs" else "Not yet", Modifier.fillMaxWidth(), skin.gold, may) { game.feel.page(); game.sheet = Sheet.Heirs }
    }
}

@Composable
private fun PerkRow(game: Game, p: Perk) {
    val e = game.e
    val level = e.perk(p)
    val full = level >= p.max
    val price = p.cost(level)
    Tile(Modifier.fillMaxWidth(), pad = 11.dp) {
        Row(Modifier, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                Bold(p.title, size = 16.sp)
                Say(p.line, size = 13.sp, color = skin.soft)
                Say("Level $level of ${p.max}", size = 12.sp, color = skin.soft)
            }
            if (full) Tag("Full", skin.go) else Block("Learn ${p.title} for $price stars", color = skin.violet, enabled = price <= e.stars - e.spent, onClick = { game.learn(p) }) {
                Row(Modifier, Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { StarMark(17.dp); Bold("$price", size = 16.sp, color = onto(skin.violet, price <= e.stars - e.spent)) }
            }
        }
    }
}
