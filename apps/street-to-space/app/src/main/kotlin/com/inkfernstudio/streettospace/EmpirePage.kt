package com.inkfernstudio.streettospace

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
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
        Box(Modifier.weight(1.1f).fillMaxHeight()) { Outlook(game) }
        Column(Modifier.weight(1f).fillMaxHeight().background(skin.panel).statusBarsPadding().navigationBarsPadding()) { Counter(game) }
    } else BoxWithConstraints(Modifier.fillMaxSize()) {
        val scene = (maxHeight * .56f).coerceAtMost(maxWidth * 1.16f)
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
                        Tag("+${game.m(Rules.rate(e) * times)} a second", if (times > 1) Color(0xFFD9441F) else Color(0xFF2A2350).copy(alpha = .62f), size = 13.sp)
                        val left = e.boosts.filter { it.until > game.clock }.minByOrNull { it.until }
                        if (left != null) Tag("×${times.toString().removeSuffix(".0")}  ${Format.time(left.until - game.clock)}", Color(0xFFD9441F), size = 13.sp)
                    }
                }
                RoundButton(Mark.PAPER, "Newspaper", dot = !e.day.read || (0..2).any { !e.day.claimed[it] && e.day.done[it] >= Paper.tasks(e, e.day.number)[it].need }) { game.feel.page(); game.sheet = Sheet.News }
                RoundButton(Mark.GEAR, "Settings") { game.feel.page(); game.sheet = Sheet.Setup }
            }
            // Somebody at the door
            AnimatedVisibility(e.card != null, Modifier.align(Alignment.CenterStart).padding(start = 8.dp), enter = slideInHorizontally(spring(dampingRatio = .6f, stiffness = 300f)) { -it * 2 }, exit = slideOutHorizontally { -it * 2 }) {
                val who = remember { mutableIntStateOf(0) }
                e.card?.let(Cards::of)?.let { who.intValue = it.who }
                val swing = rememberInfiniteTransition(label = "knock").animateFloat(-5f, 5f, infiniteRepeatable(tween(240), RepeatMode.Reverse), label = "swing")
                Box(Modifier.size(66.dp).graphicsLayer { rotationZ = if (game.e.manner.calm) 0f else swing.value }.clip(CircleShape).background(Color.White).clickable(role = Role.Button) { game.feel.page(); game.sheet = Sheet.Knock }.semantics { contentDescription = "Someone is at the door" }, Alignment.Center) { Portrait(who.intValue, 58.dp, .8f) }
                Box(Modifier.offset(50.dp, (-2).dp).size(22.dp).background(skin.coral, CircleShape), Alignment.Center) { Head("!", size = 14.sp, color = Color.White) }
            }
            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = below + 6.dp, start = 4.dp, end = 4.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
                if (game.view > 0) RoundButton(Mark.LEFT, "Go to ${Catalog.places[game.view - 1].name}") { game.view-- } else Spacer(Modifier.size(48.dp))
                Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) { Rush(game) }
                if (game.view < e.place) RoundButton(Mark.RIGHT, "Go to ${Catalog.places[game.view + 1].name}") { game.view++ } else Spacer(Modifier.size(48.dp))
            }
        }
    }
}

@Composable
private fun Rush(game: Game) {
    val on = game.e.boosts.firstOrNull { it.name == Rules.RUSH && it.until > game.clock }
    val part = if (on != null) (on.until - game.clock) / (Rules.rushSeconds(game.e) * 1000f) else game.heat
    Row(Modifier.clip(CircleShape).background(Color(0xFF2A2350).copy(alpha = .72f)).padding(horizontal = 12.dp, vertical = 7.dp).semantics(mergeDescendants = true) { }, Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
        Sign(Mark.BOLT, 16.dp, skin.gold)
        Bold(if (on != null) "Rush ×3" else "Rush", size = 13.sp, color = Color.White, lines = 1)
        Meter(part, Modifier.width(120.dp), if (on != null) skin.coral else skin.gold, Color.White.copy(alpha = .22f), 10.dp)
    }
}

/** The part with the prices. */
@Composable
private fun Counter(game: Game) = Dense(1.3f) {
    val e = game.e
    val place = Catalog.places[game.view]
    GoalRow(game)
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Head(place.name, size = 20.sp, lines = 1)
            Say(if (e.landmarks > game.view) "All yours" else "${e.owned(game.view)} of 5 businesses", size = 13.sp, color = skin.soft, lines = 1)
        }
        Row(Modifier.clip(CircleShape).background(skin.sunk).padding(3.dp)) {
            for (a in Amount.entries) {
                val on = game.amount == a
                Box(Modifier.clip(CircleShape).background(if (on) skin.violet else Color.Transparent).selectable(on, role = Role.RadioButton) { game.feel.tap(); game.amount = a }.defaultMinSize(minWidth = 44.dp, minHeight = 40.dp).padding(horizontal = 6.dp), Alignment.Center) { Bold(a.title, size = 13.sp, color = if (on) Color.White else skin.soft, lines = 1) }
            }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp)) {
        Landmark(game, place)
        for (b in Catalog.inPlace(game.view).sortedBy { if (e.levels[it.id] == 0 && Rules.open(e, it.id)) -1 else it.slot }) key(b.id) { Shop(game, b) }
    }
}

@Composable
private fun GoalRow(game: Game) {
    val e = game.e
    val goal = Goals.current(e)
    if (goal == null) { Spacer(Modifier.height(12.dp)); return }
    val done = Goals.done(e)
    val glow by animateColorAsState(if (done) skin.gold else skin.card, label = "goal")
    Row(
        Modifier.padding(start = 12.dp, end = 12.dp, top = 11.dp, bottom = 5.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(glow)
            .then(if (done) Modifier.clickable(role = Role.Button, onClick = game::claim).semantics { contentDescription = "Collect the reward: ${goal.text}" } else Modifier).heightIn(min = 46.dp).padding(horizontal = 12.dp, vertical = 6.dp),
        Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
    ) {
        val ink = if (done) Color(0xFF3B2A00) else skin.ink
        if (done) Coin(26.dp) else StarMark(24.dp)
        Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
            Bold(goal.text, size = 15.sp, color = ink, lines = 1)
            if (!done) Meter((goal.now(e) / goal.need).toFloat(), Modifier.fillMaxWidth(), height = 6.dp)
        }
        Bold(if (done) "Collect ${game.m(Goals.reward(e))}" else "${game.m(goal.now(e).coerceAtMost(goal.need))} / ${game.m(goal.need)}", size = 14.sp, color = if (done) ink else skin.soft, lines = 1)
    }
}

@Composable
private fun Landmark(game: Game, place: Place) {
    val e = game.e
    if (e.landmarks > place.id) return
    val ready = Deals.ready(e)
    val rest = e.dealRest - game.clock
    if (!ready) return Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Sign(Mark.LOCK, 16.dp, skin.soft)
        Say("Own all 5 businesses to make an offer for ${place.landmark.let { if (it.startsWith("The ")) it.replaceFirstChar(Char::lowercase) else "the $it" }}", size = 13.sp, color = skin.soft)
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF5B3CC4), Color(0xFF9A4BD0)))).padding(10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Portrait(place.owner, 56.dp, if (rest > 0) -.6f else .5f)
        Column(Modifier.weight(1f)) {
            Head(place.landmark, size = 17.sp, color = Color.White, lines = 1)
            Say(if (rest > 0) "${PEOPLE[place.owner]} is cross for ${Format.time(rest)}" else "${PEOPLE[place.owner]} asks for ${game.m(place.price)}", size = 13.sp, color = Color.White.copy(alpha = .85f), lines = 2)
        }
        Press("Make an offer", color = skin.gold, enabled = rest <= 0, size = 14.sp) { game.openDeal() }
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
    if (!open) return Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(skin.card.copy(alpha = .55f)).padding(9.dp), Arrangement.spacedBy(11.dp), Alignment.CenterVertically) {
        Thumb(b.id, 0, 48.dp, dim = true)
        Column(Modifier.weight(1f)) { Bold(b.name, color = skin.soft, lines = 1); Say("Opens after the ${Catalog.businesses[b.id - 1].name}", size = 13.sp, color = skin.soft, lines = 1) }
        Sign(Mark.LOCK, 20.dp, skin.off, Modifier.padding(end = 10.dp))
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(skin.card).padding(start = 9.dp, top = 8.dp, bottom = 8.dp, end = 9.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Row(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { game.feel.page(); game.sheet = Sheet.Shop(b.id) }.semantics { contentDescription = "About ${b.name}, level $level" }, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Box {
                Thumb(b.id, level, 60.dp)
                e.managers[b.id]?.let { Box(Modifier.align(Alignment.BottomEnd).offset(4.dp, 4.dp).size(26.dp).background(skin.card, CircleShape), Alignment.Center) { Portrait(0, 23.dp, .6f, other = managerFace(b.id, it)) } }
            }
            Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
                Bold(b.name, size = 16.sp, lines = 1)
                if (level == 0) Say("Earns ${game.m(b.income * Rules.everywhere(e))} a second", size = 13.sp, color = skin.soft, lines = 1)
                else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Meter((level - stepBefore(level)).toFloat() / (stepAfter(level) - stepBefore(level)), Modifier.weight(1f), height = 9.dp)
                        Bold("$level/${stepAfter(level)}", size = 12.sp, color = skin.soft, lines = 1)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Bold("+${game.m(Rules.rateOf(e, b.id))}/s", size = 13.sp, color = skin.good, lines = 1)
                        if (Paper.boom(e, e.day.number) == b.id) Tag("×2 today", skin.coral, size = 11.sp)
                        else if (level >= Rules.MANAGER_AT && b.id !in e.managers) Tag("Needs a manager", skin.violet, size = 11.sp)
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
