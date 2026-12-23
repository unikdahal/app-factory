package com.inkfernstudio.streettospace

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.inkfernstudio.streettospace.art.*
import com.inkfernstudio.streettospace.logic.*

/** The game itself: the island above, everything there is to buy below. */
@Composable
fun EmpirePage(game: Game, wide: Boolean) {
    if (wide) Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxHeight()) { Outlook(game) }
        Column(Modifier.weight(1.2f).fillMaxHeight().background(skin.panel).statusBarsPadding().navigationBarsPadding()) { Counter(game) }
    } else BoxWithConstraints(Modifier.fillMaxSize()) {
        val scene = (maxHeight * if (maxHeight < 700.dp) .49f else .54f).coerceAtMost(maxWidth * 1.16f)
        Box(Modifier.fillMaxWidth().height(scene + 26.dp)) { Outlook(game, 26.dp) }
        Column(Modifier.padding(top = scene).fillMaxSize().clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(skin.panel)) { Counter(game) }
    }
}

@Composable
private fun Outlook(game: Game, below: Dp = 0.dp) {
    val e = game.e
    val bar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(Modifier.fillMaxSize()) {
        Stage(game, bar + 58.dp, Modifier.fillMaxSize().padding(bottom = below))
        Dense(1.2f) {
            Row(Modifier.fillMaxWidth().padding(top = bar + 6.dp, start = 12.dp, end = 6.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.clip(CircleShape).background(Color(0xFF2A2350).copy(alpha = .78f)).padding(start = 5.dp, end = 15.dp, top = 4.dp, bottom = 4.dp).semantics(mergeDescendants = true) { }, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                        Coin(32.dp)
                        Head(game.m(game.cash), size = 24.sp, color = Color.White, lines = 1)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val times = Rules.boost(e, game.clock)
                        Tag("+${game.m(Rules.rate(e) * times)}/sec", if (times > 1) Color(0xFFD9441F) else Color(0xFF2A2350).copy(alpha = .62f), size = 13.sp)
                        for (b in e.boosts) if (b.times == 1.0 && b.until > game.clock) Tag("${b.name} ${Format.time(b.until - game.clock)}", skin.go, size = 13.sp)
                        val left = e.boosts.filter { it.until > game.clock && it.times > 1 }.minByOrNull { it.until }
                        if (left != null) Tag("×${times.toString().removeSuffix(".0")}  ${Format.time(left.until - game.clock)}", Color(0xFFD9441F), size = 13.sp)
                    }
                }
                RoundButton(Mark.PAPER, "Newspaper", dot = !e.day.read || (0..2).any { !e.day.claimed[it] && e.day.done[it] >= Paper.tasks(e, e.day.number)[it].need }) { game.feel.page(); game.sheet = Sheet.News }
                RoundButton(Mark.GEAR, "Settings") { game.feel.page(); game.sheet = Sheet.Setup }
            }
            // Everything that waits for you, in one column
            Column(Modifier.padding(start = 10.dp, top = bar + 84.dp), Arrangement.spacedBy(7.dp), Alignment.CenterHorizontally) {
                AnimatedVisibility(e.card != null, enter = slideInHorizontally(spring(dampingRatio = .6f, stiffness = 300f)) { -it * 2 } + expandVertically(), exit = slideOutHorizontally { -it * 2 } + shrinkVertically()) {
                    val who = remember { mutableIntStateOf(0) }
                    e.card?.let(Cards::of)?.let { who.intValue = it.who }
                    val swing = rememberInfiniteTransition(label = "knock").animateFloat(-5f, 5f, infiniteRepeatable(tween(240), RepeatMode.Reverse), label = "swing")
                    Box(Modifier.size(58.dp).clickable(role = Role.Button) { game.feel.page(); game.sheet = Sheet.Knock }.semantics { contentDescription = "Someone wants to talk" }) {
                        Box(Modifier.size(54.dp).graphicsLayer { rotationZ = if (game.e.manner.calm) 0f else swing.value }.background(Color.White, CircleShape), Alignment.Center) { Portrait(who.intValue, 48.dp, .8f) }
                        Box(Modifier.align(Alignment.TopEnd).size(21.dp).background(skin.coral, CircleShape), Alignment.Center) { Head("!", size = 13.sp, color = Color.White) }
                    }
                }
                CrateButton(game)
                if (Duels.ready(e, game.clock) && e.allLevels > 0) Box(Modifier.size(58.dp).clickable(role = Role.Button) { game.fight() }.semantics { contentDescription = "Race Sterling Crane" }) {
                    Box(Modifier.align(Alignment.TopCenter).size(50.dp).background(skin.coral, CircleShape), Alignment.Center) { Portrait(5, 44.dp, -.6f) }
                    Tag("Race", skin.coral, modifier = Modifier.align(Alignment.BottomCenter), size = 11.sp)
                }
            }
            PowerColumn(game, Modifier.align(Alignment.TopEnd).padding(end = 6.dp, top = bar + 62.dp))
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = below + 6.dp)) { Rush(game) }
        }
    }
}

@Composable
private fun Rush(game: Game) {
    val on = game.e.boosts.firstOrNull { it.name == Rules.RUSH && it.until > game.clock }
    val part = if (on != null) (on.until - game.clock) / (Rules.rushSeconds(game.e) * 1000f) else game.heat
    Row(Modifier.clip(CircleShape).background(Color(0xFF2A2350).copy(alpha = .72f)).padding(horizontal = 12.dp, vertical = 7.dp).semantics(mergeDescendants = true) { }, Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
        Sign(Mark.BOLT, 16.dp, skin.gold)
        Bold(if (on != null) (if (game.row > 1) "${game.row} in a row" else "Rush ×3") else "Rush", size = 13.sp, color = Color.White, lines = 1)
        Meter(part, Modifier.width(120.dp), if (on != null) skin.coral else skin.gold, Color.White.copy(alpha = .22f), 10.dp)
    }
}

/** The part with the prices. */
@Composable
private fun Counter(game: Game) = Dense(1.3f) {
    val e = game.e
    val place = Catalog.places[game.view]
    if (e.duel != null) DuelRow(game) else GoalRow(game)
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        if (e.place > 0) Step(Mark.LEFT, if (game.view > 0) "Go to ${Catalog.places[game.view - 1].name}" else null) { game.view-- }
        Column(Modifier.weight(1f), horizontalAlignment = if (e.place > 0) Alignment.CenterHorizontally else Alignment.Start) {
            Head(place.name, size = 20.sp, lines = 1)
            Say(if (e.landmarks > game.view) "All yours!" else if (e.owned(game.view) == PER_PLACE) "Now buy the ${place.landmark.removePrefix("The ")}!" else "${e.owned(game.view)} of 5 shops", size = 13.sp, color = skin.soft, lines = 1)
        }
        if (e.place > 0) Step(Mark.RIGHT, if (game.view < e.place) "Go to ${Catalog.places[game.view + 1].name}" else null) { game.view++ }
        Spacer(Modifier.width(4.dp))
        // One button that goes round: 1, 10, up to the next doubling, as many as possible.
        Block("Buy amount: ${game.amount.title}", Modifier.width(98.dp), skin.violet, min = 48.dp, onClick = { game.feel.tap(); game.amount = Amount.entries[(game.amount.ordinal + 1) % Amount.entries.size] }) { Bold("Buy ${game.amount.title}", size = 15.sp, color = Color.White, lines = 1) }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp)) {
        Landmark(game, place)
        for (b in Catalog.inPlace(game.view).sortedBy { if (e.levels[it.id] == 0 && Rules.open(e, it.id)) -1 else it.slot }) key(b.id) { Shop(game, b) }
        if (e.landmarks > 0) Press("Upgrade everything", Modifier.fillMaxWidth(), skin.violet, label = "Upgrade everything I can afford") { game.spread() }
    }
}

@Composable
private fun Step(mark: Mark, label: String?, go: () -> Unit) = Box(Modifier.size(44.dp).clip(CircleShape).background(if (label != null) skin.card else Color.Transparent).then(if (label != null) Modifier.clickable(role = Role.Button, onClick = go).semantics { contentDescription = label } else Modifier), Alignment.Center) { Sign(mark, 20.dp, if (label != null) skin.violet else skin.off) }

@Composable
private fun GoalRow(game: Game) {
    val e = game.e
    Row(Modifier.padding(start = 12.dp, end = 12.dp, top = 9.dp, bottom = 3.dp).fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(8.dp)) {
        Goals.current(e)?.let { g -> Aim(g.text, (g.now(e) / g.need).toFloat(), "${game.m(g.now(e).coerceAtMost(g.need))}/${game.m(g.need)}", Goals.done(e), false, Modifier.weight(1f), game::claim) }
        e.quest?.let { q -> Aim(q.kind.line.format(q.need), Quests.now(e).toFloat() / q.need, "${Quests.now(e)}/${q.need}", Quests.done(e), true, Modifier.weight(1f), game::claimQuest) }
    }
}

/** Something to aim for. When it's done, the whole tile is the button. */
@Composable
private fun Aim(text: String, part: Float, count: String, done: Boolean, small: Boolean, modifier: Modifier, claim: () -> Unit) {
    val back by animateColorAsState(if (done) skin.gold else skin.card, label = "aim")
    val ink = if (done) Color(0xFF3B2A00) else skin.ink
    Row(
        modifier.fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(back).then(if (done) Modifier.clickable(role = Role.Button, onClick = claim).semantics { contentDescription = "Collect the reward: $text" } else Modifier.semantics(mergeDescendants = true) { })
            .heightIn(min = 52.dp).padding(horizontal = 9.dp, vertical = 6.dp),
        Arrangement.spacedBy(7.dp), Alignment.CenterVertically,
    ) {
        if (done) Drawn(Modifier.size(28.dp)) { World.crate(it, size.width / 2, size.height * .55f, size.width * .33f, false) } else if (small) Sign(Mark.TICK, 18.dp, skin.violet) else StarMark(21.dp)
        Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
            Bold(if (done) "Collect!" else text, size = if (done) 16.sp else 13.sp, color = ink, lines = 2)
            if (!done) Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) { Meter(part, Modifier.weight(1f), if (small) skin.violet else skin.gold, height = 6.dp); Bold(count, size = 11.sp, color = skin.soft, lines = 1) }
        }
    }
}

/** You against Crane, side by side, for one minute. */
@Composable
private fun DuelRow(game: Game) {
    val e = game.e
    val d = e.duel ?: return
    val earned = e.earned + (game.cash - e.money).coerceAtLeast(0.0)
    val mine = Duels.mine(e, earned).toFloat()
    val his = Duels.his(e, game.clock).toFloat()
    Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 9.dp, bottom = 3.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF2B2A5C), Color(0xFF7A2F6E)))).padding(horizontal = 10.dp, vertical = 7.dp).semantics(mergeDescendants = true) { }, Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Bold("First to earn ${game.m(d.target)}", size = 13.sp, color = Color.White, lines = 1); Bold(Format.time((d.until - game.clock).coerceAtLeast(0)), size = 13.sp, color = Color(0xFFFFE27A), lines = 1) }
        Row(Modifier, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { if (e.generation == 1) Portrait(0, 24.dp, if (mine > his) .95f else .2f, other = e.face) else Portrait(0, 24.dp, .5f, other = e.face); Meter(mine, Modifier.weight(1f), Color(0xFF35D98A), Color.White.copy(alpha = .2f), 11.dp) }
        Row(Modifier, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Portrait(5, 24.dp, if (mine > his) -.8f else .6f); Meter(his, Modifier.weight(1f), skin.coral, Color.White.copy(alpha = .2f), 11.dp) }
    }
}

@Composable
private fun CrateButton(game: Game) {
    val n = game.e.crates + game.e.bigCrates
    if (n == 0) return
    val big = game.e.bigCrates > 0
    val hop = rememberInfiniteTransition(label = "crate").animateFloat(0f, 1f, infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "hop")
    Box(Modifier.size(56.dp).clickable(role = Role.Button) { game.feel.page(); game.sheet = Sheet.Unbox(big) }.semantics { contentDescription = "Open a crate, $n waiting" }) {
        Drawn(Modifier.fillMaxSize()) { World.crate(it, size.width / 2, size.height * (.60f - if (game.e.manner.calm) 0f else hop.value * .1f), size.width * .30f, big) }
        Tag("$n", skin.coral, modifier = Modifier.align(Alignment.TopEnd))
    }
}

/** Up to four powers, the ready ones first. The ring fills while one rests. */
@Composable
private fun PowerColumn(game: Game, modifier: Modifier) {
    val e = game.e
    val open = Power.entries.filter { Powers.open(e, it) }.sortedBy { Powers.rest(e, it, game.clock) / 1000 }.take(3)
    Column(modifier, Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally) {
        for (p in open) key(p) {
            val rest = Powers.rest(e, p, game.clock)
            Column(Modifier.widthIn(min = 52.dp).clickable(role = Role.Button) { game.use(p) }.semantics(mergeDescendants = true) { }, horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(46.dp).semantics { contentDescription = "${p.title}. ${p.line}"; stateDescription = if (rest > 0) "Ready in ${Format.time(rest)}" else "Ready" }, Alignment.Center) {
                val color = POWER_COLORS[p.ordinal]
                Canvas(Modifier.size(44.dp)) {
                    drawCircle(if (rest > 0) Color(0xFF2A2350).copy(alpha = .75f) else Color.White)
                    drawCircle(if (rest > 0) color.copy(alpha = .35f) else color, size.minDimension * .43f)
                    if (rest > 0) drawArc(Color.White, -90f, 360f * (1 - rest / p.rest.toFloat()), false, style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx(), cap = StrokeCap.Round), topLeft = androidx.compose.ui.geometry.Offset(1.5.dp.toPx(), 1.5.dp.toPx()), size = androidx.compose.ui.geometry.Size(size.width - 3.dp.toPx(), size.height - 3.dp.toPx()))
                }
                if (rest > 0) Bold(if (rest >= 60_000) "${rest / 60_000 + 1}m" else "${rest / 1000}", size = 13.sp, color = Color.White, lines = 1) else Sign(POWER_MARKS[p.ordinal], 23.dp, Color.White)
            }
            Tag(p.title, Color(0xFF2A2350).copy(alpha = .72f), size = 10.sp)
            }
        }
    }
}
val POWER_COLORS = listOf(Color(0xFFD9441F), Color(0xFF0E8A50), Color(0xFF3D6FD8), Color(0xFFB03A8C), Color(0xFF9A5A1E), Color(0xFF5B3CC4), Color(0xFFC77A12))
val POWER_MARKS = listOf(Mark.BOLT, Mark.SHOP, Mark.CLOCK, Mark.DOWN, Mark.GIFT, Mark.HAND, Mark.SUN)

@Composable
fun RankMark(rank: Int, modifier: Modifier = Modifier) = Box(modifier.size(22.dp).background(Color.White, CircleShape).padding(2.dp).background(Color(0xFF5B3CC4), CircleShape), Alignment.Center) { Bold("$rank", size = 11.sp, color = Color.White, lines = 1) }

@Composable
private fun Landmark(game: Game, place: Place) {
    val e = game.e
    if (e.landmarks > place.id) return
    val ready = Deals.ready(e)
    val rest = e.dealRest - game.clock
    if (!ready) return
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF5B3CC4), Color(0xFF9A4BD0)))).padding(10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Portrait(place.owner, 56.dp, if (rest > 0) -.6f else .5f)
        Column(Modifier.weight(1f)) {
            Head(place.landmark, size = 17.sp, color = Color.White, lines = 1)
            Say(if (rest > 0) "${PEOPLE[place.owner]} is cross for ${Format.time(rest)}" else "${PEOPLE[place.owner]} asks for ${game.m(place.price)}", size = 13.sp, color = Color.White.copy(alpha = .85f), lines = 2)
        }
        Press("Make a deal", color = skin.gold, enabled = rest <= 0, size = 14.sp) { game.openDeal() }
    }
}

@Composable
private fun Shop(game: Game, b: Business) {
    val e = game.e
    val level = e.levels[b.id]
    val open = Rules.open(e, b.id)
    val count = game.count(b.id)
    val price = Rules.cost(e, b.id, count)
    val can by remember(price, open) { derivedStateOf { open && game.cash >= price } }
    val best by remember(e) { derivedStateOf { Rules.best(e, b.place, game.cash) == b.id } }
    if (!open) return Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(skin.card.copy(alpha = .55f)).padding(9.dp), Arrangement.spacedBy(11.dp), Alignment.CenterVertically) {
        Thumb(b.id, 0, 48.dp, dim = true)
        Column(Modifier.weight(1f)) { Bold(b.name, color = skin.soft, lines = 1); Say("Opens after the ${Catalog.businesses[b.id - 1].name}", size = 13.sp, color = skin.soft, lines = 1) }
        Sign(Mark.LOCK, 20.dp, skin.off, Modifier.padding(end = 10.dp))
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(skin.card).padding(start = 9.dp, top = 8.dp, bottom = 8.dp, end = 9.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Row(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { game.feel.page(); game.sheet = Sheet.Shop(b.id) }.semantics { contentDescription = "About ${b.name}, level $level" }, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Box {
                Thumb(b.id, level, 60.dp)
                val rank = Crates.rank(e, b.id)
                if (rank > 0) RankMark(rank, Modifier.align(Alignment.TopStart))
                e.managers[b.id]?.let { Box(Modifier.align(Alignment.BottomEnd).offset(4.dp, 4.dp).size(26.dp).background(skin.card, CircleShape), Alignment.Center) { Portrait(0, 23.dp, .6f, other = managerFace(b.id, it)) } }
            }
            Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
                Bold(b.name, size = 16.sp, lines = 1)
                if (level == 0) Say("Earns ${game.m(b.income * Rules.everywhere(e))}/sec", size = 13.sp, color = skin.soft, lines = 1)
                else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Meter((level - stepBefore(level)).toFloat() / (stepAfter(level) - stepBefore(level)), Modifier.weight(1f), height = 9.dp)
                        Bold("$level/${stepAfter(level)}", size = 12.sp, color = skin.soft, lines = 1)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Bold("+${game.m(Rules.rateOf(e, b.id))}/s", size = 13.sp, color = skin.good, lines = 1)
                        if (Paper.boom(e, e.day.number) == b.id) Tag("×2 today", skin.coral, size = 11.sp)
                        else if (level >= Rules.MANAGER_AT && b.id !in e.managers) Tag("Hire a manager", skin.violet, size = 11.sp)
                        else if (best) Tag("Best buy", skin.go, size = 11.sp)
                    }
                }
            }
        }
        Block(if (level == 0) "Open the ${b.name}" else "Buy $count for ${b.name}", Modifier.width(98.dp), enabled = can, again = true, min = 56.dp, inside = PaddingValues(horizontal = 6.dp, vertical = 5.dp), onClick = { game.buy(b.id) }) {
            val ink = if (can) Color.White else skin.soft
            Say(if (level == 0) "Open" else "+$count", size = 12.sp, color = ink.copy(alpha = .9f), lines = 1)
            Bold(game.m(price), size = 17.sp, color = ink, align = TextAlign.Center, lines = 1)
        }
    }
}

fun managerFace(business: Int, s: Skill) = business * 3 + s.ordinal + 1
fun managerName(business: Int, s: Skill) = Catalog.firstNames[(business * 5 + s.ordinal * 7) % Catalog.firstNames.size]
