package com.inkfernstudio.streettospace

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.inkfernstudio.streettospace.art.*
import com.inkfernstudio.streettospace.logic.*
import dev.factory.ui.Ads
import dev.factory.ui.rememberPrivacyLinks
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay
import kotlin.math.sin

@Composable
fun Sheets(game: Game) = AnimatedContent(
    game.sheet,
    transitionSpec = { (fadeIn(tween(180)) + slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 5 }) togetherWith (fadeOut(tween(140)) + slideOutVertically(tween(180)) { it / 6 }) },
    contentKey = { it?.javaClass },
    label = "sheet",
) { s ->
    val close: () -> Unit = { game.sheet = null }
    if (s != null) BackHandler { if (s is Sheet.Tale) game.told(s.scene) else close() }
    when (s) {
        null -> Spacer(Modifier.size(0.dp))
        is Sheet.Tale -> Tale(game, s.scene)
        Sheet.Knock -> Knock(game, close)
        is Sheet.Answered -> Answered(game, s, close)
        Sheet.Haggle -> Haggle(game)
        is Sheet.Bought -> Bought(game, s)
        is Sheet.Away -> Away(game, s.back, close)
        is Sheet.Shop -> ShopSheet(game, Catalog.businesses[s.business], close)
        is Sheet.Thought -> Thought(game, Ideas.all[s.idea], close)
        Sheet.News -> News(game, close)
        is Sheet.Unbox -> Unbox(game, s.big)
        is Sheet.Fought -> Fought(game, s.won, close)
        Sheet.Heirs -> Heirs(game, close)
        Sheet.Setup -> Setup(game, close)
        Sheet.Medals -> Medals(game, close)
        Sheet.Memories -> Memories(game, close)
        Sheet.Restart -> Drawer(close) {
            Head("Start all over?")
            Say("Everything goes back to one fruit cart, the family and its stars too. You can take it back for a short while in the settings.", align = TextAlign.Center)
            Press("Keep playing", Modifier.fillMaxWidth()) { close() }
            Press("Start all over", Modifier.fillMaxWidth(), skin.coral) { game.restart() }
        }
    }
}

// ---- Story

@Composable
private fun Tale(game: Game, scene: Scene) {
    var at by remember(scene.id) { mutableIntStateOf(0) }
    val line = scene.lines[at]
    var shown by remember(scene.id, at) { mutableIntStateOf(0) }
    LaunchedEffect(scene.id, at) { while (shown < line.text.length) { delay(17); shown += 1 } }
    val next: () -> Unit = {
        if (shown < line.text.length) shown = line.text.length
        else if (at < scene.lines.lastIndex) { game.feel.page(); at += 1 } else game.told(scene)
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x00120B33), Color(0x99120B33), Color(0xEE120B33)))).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onClickLabel = "Next", onClick = next), Alignment.BottomCenter) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                AnimatedContent(line.who, transitionSpec = { (slideInHorizontally { -it / 2 } + fadeIn()) togetherWith fadeOut(tween(90)) }, label = "who") { who ->
                    Box(Modifier.offset(x = 6.dp, y = 16.dp).background(Color.White, CircleShape).padding(5.dp)) { Portrait(who, 118.dp, if (shown < line.text.length) .85f else .45f) }
                }
                Spacer(Modifier.weight(1f))
                if (at < scene.lines.lastIndex) Box(Modifier.padding(bottom = 26.dp).clip(CircleShape).background(Color(0x66000000)).clickable(role = Role.Button) { game.told(scene) }.heightIn(min = 48.dp).padding(horizontal = 18.dp), Alignment.Center) { Bold("Skip", color = Color.White) }
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(skin.card).padding(start = 18.dp, end = 18.dp, top = 24.dp, bottom = 14.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(6.dp)) {
                Bold(PEOPLE[line.who], size = 15.sp, color = if (skin.night) Color(0xFFB9A6FF) else skin.violet)
                Box(Modifier.semantics { contentDescription = line.text }) { // The full text keeps its room from the start, so nothing jumps while it's written.
                    Say(line.text, Modifier.alpha(0f).clearAndSetSemantics { }, 18.sp)
                    Say(line.text.take(shown), Modifier.clearAndSetSemantics { }, 18.sp)
                }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { for (n in scene.lines.indices) Box(Modifier.size(if (n == at) 18.dp else 7.dp, 7.dp).background(if (n == at) skin.violet else skin.off, CircleShape)) }
                    Press(if (at < scene.lines.lastIndex) "Next" else "Let's go", color = skin.violet, size = 15.sp, onClick = next)
                }
            }
        }
    }
}

// ---- Knocks at the door

@Composable
private fun Effects(game: Game, c: Choice, light: Boolean) {
    val money = Cards.money(game.e.copy(money = game.cash), c)
    val ink = if (light) Color.White else skin.ink
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (money != 0.0) Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) { Coin(16.dp); Bold((if (money > 0) "+" else "") + game.m(money), size = 13.sp, color = ink) }
        if (c.times > 1) Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) { Sign(Mark.BOLT, 14.dp, if (light) Color(0xFFFFE27A) else skin.coral); Bold("×${c.times.toString().removeSuffix(".0")} for ${c.last} min", size = 13.sp, color = ink) }
        if (c.name != 0) Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) { Sign(Mark.HEART, 14.dp, if (light) Color(0xFFFFC4D0) else skin.coral); Bold(if (c.name > 0) "+${c.name}" else "${c.name}", size = 13.sp, color = ink) }
        if (c.then >= 0) Bold("…", size = 13.sp, color = ink)
    }
}

@Composable
private fun Knock(game: Game, close: () -> Unit) {
    val card = remember { game.e.card?.let(Cards::of) }
    if (card == null) { LaunchedEffect(Unit) { close() }; return }
    Drawer(close) {
        Portrait(card.who, 120.dp, .6f)
        Bold(PEOPLE[card.who], size = 16.sp, color = skin.soft)
        Say(card.text, Modifier.padding(horizontal = 6.dp), 20.sp, align = TextAlign.Center)
        Spacer(Modifier.height(2.dp))
        for ((c, first) in listOf(card.a to true, card.b to false)) Block(c.label, Modifier.fillMaxWidth(), if (first) skin.violet else Color(0xFF3D6FD8), min = 62.dp, onClick = { game.answer(first) }) {
            Bold(c.label, size = 18.sp, color = Color.White, align = TextAlign.Center)
            Effects(game, c, true)
        }
        Say("They'll wait outside if you close this.", size = 13.sp, color = skin.soft)
    }
}

@Composable
private fun Answered(game: Game, s: Sheet.Answered, close: () -> Unit) = Drawer(close) {
    Portrait(s.who, 104.dp, if (s.name < 0) -.5f else .95f)
    Say(s.text, Modifier.padding(horizontal = 6.dp), 20.sp, align = TextAlign.Center)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (s.money != 0.0) Tag((if (s.money > 0) "+" else "") + game.m(s.money), if (s.money > 0) skin.go else skin.coral, size = 15.sp)
        if (s.times > 1) Tag("×${s.times.toString().removeSuffix(".0")} for ${s.last} min", Color(0xFFD9441F), size = 15.sp)
        if (s.name != 0) Tag("Name ${if (s.name > 0) "+" else ""}${s.name}", skin.violet, size = 15.sp)
    }
    Press("Carry on", Modifier.fillMaxWidth(), onClick = close)
}

// ---- Crates and races

/** One tap opens it, then the cards turn over one by one. */
@Composable
private fun Unbox(game: Game, first: Boolean) {
    var big by remember { mutableStateOf(first) }
    var finds by remember { mutableStateOf<List<Crates.Find>>(emptyList()) }
    val lid = remember { Animatable(0f) }
    val shake = rememberInfiniteTransition(label = "shake").animateFloat(-1f, 1f, infiniteRepeatable(tween(110), RepeatMode.Reverse), label = "shake")
    var shown by remember { mutableIntStateOf(0) }
    fun open() { finds = game.unbox(big); shown = 0; game.feel.step() }
    LaunchedEffect(finds) {
        if (finds.isEmpty()) return@LaunchedEffect
        lid.snapTo(0f)
        lid.animateTo(1f, spring(dampingRatio = .5f, stiffness = 260f))
        for (f in finds) { shown += 1; if (f.ranked) game.feel.yes() else game.feel.tap(); delay(if (f.ranked) 330 else 190) }
    }
    val more = game.e.crates + game.e.bigCrates
    val next: () -> Unit = { if (finds.isEmpty()) open() else if (shown < finds.size) shown = finds.size else if (more > 0) { big = game.e.bigCrates > 0; open() } else game.sheet = null }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1B1450), Color(0xFF5A2F9E), Color(0xFFC85A8E)))).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onClick = next), Alignment.Center) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            Head(if (big) "A chest of cards" else "A crate of cards", size = 26.sp, color = Color.White)
            Drawn(Modifier.weight(1f).fillMaxWidth().heightIn(min = 90.dp).graphicsLayer { rotationZ = if (finds.isEmpty() && !game.e.manner.calm) shake.value * 2.2f else 0f }) { World.crate(it, size.width / 2, size.height * .56f, minOf(size.width, size.height) * .22f, big, if (finds.isEmpty()) 0f else lid.value.coerceIn(0f, 1.2f)) }
            if (finds.isEmpty()) Say("Cards make a business stronger for good. They even stay when an heir takes over.", size = 16.sp, color = Color.White, align = TextAlign.Center)
            else Dense(1.2f) {
                for (line in finds.withIndex().toList().chunked(3)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                    for ((n, f) in line) {
                        val turn by animateFloatAsState(if (n < shown) 1f else 0f, spring(dampingRatio = .6f, stiffness = 300f), label = "card")
                        Column(Modifier.width(108.dp).graphicsLayer { rotationY = (1 - turn) * 90f; alpha = turn.coerceIn(0f, 1f); cameraDistance = 12f * density }.clip(RoundedCornerShape(18.dp)).background(if (f.ranked) Color(0xFFFFE9B0) else Color.White).padding(8.dp), Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) {
                            Thumb(f.business, 40, 78.dp)
                            Bold(Catalog.businesses[f.business].name, size = 13.sp, color = Color(0xFF2A2350), align = TextAlign.Center, lines = 1)
                            if (f.ranked) Tag("Rank ${Crates.rank(game.e, f.business)}: ×1.5", Color(0xFF5B3CC4), size = 11.sp) else Bold("+${f.copies}", size = 14.sp, color = Color(0xFF6A6392))
                        }
                    }
                }
            }
            Press(if (finds.isEmpty()) "Open it" else if (more > 0) "Open the next one ($more)" else "Lovely", Modifier.fillMaxWidth(), skin.gold, size = 19.sp, onClick = next)
        }
    }
}

@Composable
private fun Fought(game: Game, won: Boolean, close: () -> Unit) = Drawer(close) {
    Portrait(5, 116.dp, if (won) -.8f else .7f)
    Head(if (won) "You beat Crane!" else "Crane was faster", size = 27.sp)
    Say(if (won) listOf("\"Hm. Enjoy it. It won't happen again.\"", "\"I wasn't really trying.\"", "\"You've got fast hands. I had fast hands once.\"")[game.e.counts.duels % 3] else "\"Rushes, powers, taps. Use all of them next time.\"", size = 18.sp, align = TextAlign.Center)
    Drawn(Modifier.size(92.dp)) { World.crate(it, size.width / 2, size.height * .56f, size.width * .27f, won) }
    Say(if (won) "He leaves a chest of cards behind." else "You keep a crate for the effort. He'll be back in a few minutes.", color = skin.soft, align = TextAlign.Center)
    Press("Open it", Modifier.fillMaxWidth(), skin.gold, size = 18.sp) { game.sheet = Sheet.Unbox(won) }
}

// ---- Haggling

@Composable
private fun Haggle(game: Game) {
    val d = game.e.deal
    val last = remember { mutableStateOf(d) }
    if (d != null) last.value = d
    val deal = last.value ?: return
    val place = Catalog.places[deal.place]
    val shake = remember { Animatable(0f) }
    LaunchedEffect(deal.round) { if (deal.last < 0) { shake.snapTo(1f); shake.animateTo(0f, tween(420)) } }
    val mood = if (deal.last < 0) -.8f else if (deal.last > 0) .95f else .4f
    val price by animateFloatAsState(deal.part.toFloat(), tween(500), label = "price")
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF2B1B66), Color(0xFF6A35A8), Color(0xFFB04C94)))), Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Head(place.landmark, size = 24.sp, color = Color.White); Say("${PEOPLE[place.owner]} is the owner", size = 14.sp, color = Color.White.copy(alpha = .8f)) }
                RoundButton(Mark.CLOSE, "Leave the table") { game.act(Deals::leave); game.feel.page(); game.sheet = null }
            }
            Portrait(place.owner, 116.dp, mood, Modifier.graphicsLayer { translationX = sin(shake.value * 30f) * 14f * shake.value })
            Row(Modifier.semantics(mergeDescendants = true) { contentDescription = "Patience: ${deal.patience} of ${deal.most}" }, Arrangement.spacedBy(5.dp)) { for (n in 0 until deal.most) Sign(Mark.HEART, 24.dp, if (n < deal.patience) Color(0xFFFF6F8E) else Color.White.copy(alpha = .22f)) }
            AnimatedContent(if (deal.done) "I've heard enough. That's my price." else deal.words, transitionSpec = { (scaleIn(initialScale = .8f) + fadeIn()) togetherWith fadeOut(tween(90)) }, label = "words") { words ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.size(26.dp, 12.dp)) { drawPath(Path().apply { moveTo(size.width / 2, 0f); lineTo(size.width, size.height); lineTo(0f, size.height); close() }, Color.White) }
                    Say("\"$words\"", Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).padding(16.dp).semantics { liveRegion = LiveRegionMode.Polite }, 19.sp, Color(0xFF2A2350), align = TextAlign.Center)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Coin(34.dp)
                    Head(game.m(place.price * price), size = 36.sp, color = Color.White, lines = 1)
                    val off = Math.round((1 - deal.part) * 100).toInt()
                    if (off != 0) Tag(if (off > 0) "-$off%" else "+${-off}%", if (off > 0) skin.go else skin.coral, size = 16.sp)
                }
                Say("You have ${game.m(game.cash)}", size = 14.sp, color = Color.White.copy(alpha = .8f))
            }
            if (!deal.done) {
                Bold("How do they feel? Pick what fits.", size = 14.sp, color = Color.White.copy(alpha = .9f))
                for (pair in Move.entries.chunked(2)) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(10.dp)) {
                    for (m in pair) Block(m.title, Modifier.weight(1f).fillMaxHeight(), Color(0xFF4A2F9E), min = 66.dp, onClick = { game.haggle(m) }) {
                        Bold(m.title, size = 17.sp, color = Color.White, align = TextAlign.Center)
                        Say(m.line, size = 12.sp, color = Color.White.copy(alpha = .8f), align = TextAlign.Center)
                    }
                }
            }
            val can = game.cash >= deal.price
            Press(if (can) "Shake hands" else "You need ${game.m(deal.price - game.cash)} more", Modifier.fillMaxWidth(), skin.gold, can, 19.sp) { game.shake() }
            Say("Each right answer takes 12% off. A wrong one costs a heart and adds 4%.", size = 13.sp, color = Color.White.copy(alpha = .75f), align = TextAlign.Center)
        }
    }
}

@Composable
private fun Bought(game: Game, s: Sheet.Bought) {
    val activity = LocalActivity.current
    val place = Catalog.places[s.place]
    val rise = remember { Animatable(0f) }
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, spring(dampingRatio = .55f, stiffness = 140f)) }
    LaunchedEffect(Unit) { val from = withFrameMillis { it }; while (true) withFrameMillis { t = (it - from) / 1000f } }
    val calm = game.e.manner.calm
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF3B2A8C), Color(0xFFD0588A), Color(0xFFFFB55C)))), Alignment.Center) {
        Drawn(Modifier.fillMaxSize()) { p ->
            val cx = size.width / 2
            val cy = size.height * .36f
            val r = size.height
            if (!calm) for (n in 0 until 14) { val a = n * Math.PI / 7 + t * .12; p.poly(rgb(0xFFFFFF).alpha(.09f), cx, cy, cx + (Math.cos(a) * r).toFloat(), cy + (Math.sin(a) * r).toFloat(), cx + (Math.cos(a + .2) * r).toFloat(), cy + (Math.sin(a + .2) * r).toFloat()) }
            p.glow(rgb(0xFFF3C9).alpha(.8f), cx, cy, size.minDimension * .5f)
            val k = minOf(size.width / 24f, size.height / 42f) * rise.value.coerceAtLeast(.01f)
            val i = Iso(p, cx, cy - 1.5f * k, k)
            i.box(Models.ground(s.place), -1f, -1f, -1.2f, 12f, 12f, 1.2f)
            Models.landmark(i, s.place, true)
            if (!calm) for (n in 0 until 46) {
                val fall = (t * (.16f + n % 5 * .035f) + chance(3, n.toLong()).toFloat()) % 1.1f - .05f
                val x = chance(4, n.toLong()).toFloat() * size.width + sin(t * 2 + n) * 22
                val y = fall * size.height
                val q = size.width * .012f
                if (n % 4 == 0) World.coin(p, x, y, q * 1.5f, sin(t * 5 + n)) else p.poly(listOf(rgb(0xF0553F), rgb(0x4AA8F0), rgb(0x45B36B), rgb(0xFFFFFF))[n % 4], x - q, y - q * sin(t * 6 + n), x + q * .4f, y - q, x + q, y + q * sin(t * 6 + n), x - q * .4f, y + q)
            }
        }
        Column(Modifier.widthIn(max = 520.dp).fillMaxHeight().navigationBarsPadding().padding(20.dp), Arrangement.spacedBy(8.dp, Alignment.Bottom), Alignment.CenterHorizontally) {
            Head(if (s.place == PLACES - 1) "The Sun is yours!" else "${place.landmark.let { if (it.startsWith("The ")) it else "The $it" }} is yours!", size = 32.sp, color = Color.White, align = TextAlign.Center)
            Say(if (s.part < .995) "You paid ${Math.round((1 - s.part) * 100)}% less than they asked." else "You paid what they asked.", size = 17.sp, color = Color.White, align = TextAlign.Center)
            Tag("All earnings +50%, for good", Color(0xFF2A2350), size = 16.sp)
            if (s.place < PLACES - 1) Tag("New: ${Catalog.places[s.place + 1].name}", Color(0xFF2A2350), size = 16.sp)
            Spacer(Modifier.height(6.dp))
            Press("Wonderful", Modifier.fillMaxWidth(), size = 19.sp) { game.sheet = null; if (activity != null && s.place > 0) Ads.onTaskFinished(activity) }
        }
    }
}

// ---- Back again

@Composable
private fun Away(game: Game, back: Return, close: () -> Unit) {
    val activity = LocalActivity.current
    var twice by remember { mutableStateOf(false) }
    val count = remember { Animatable(0f) }
    LaunchedEffect(Unit) { count.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    Drawer(close) {
        Portrait(0, 104.dp, .95f)
        Head("Welcome back", size = 25.sp)
        Say("You were away for ${Format.time(back.away)}. The empire kept going${if (back.counted < back.away) " for ${Format.time(back.counted)}, as long as your home allows" else ""}.", align = TextAlign.Center, color = skin.soft, size = 16.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { Coin(44.dp); Head(game.m(back.earned * count.value * if (twice) 2 else 1), size = 38.sp, lines = 1) }
        if (back.away >= 3_600_000) Tag("And a chest of cards is waiting", skin.violet, size = 15.sp)
        if (Rewards.ready && !twice && activity != null) Press("Watch a video for as much again", Modifier.fillMaxWidth(), skin.violet) { Rewards.show(activity) { twice = true; game.gift(back.earned) } }
        Press("Thank you", Modifier.fillMaxWidth(), size = 18.sp) { game.feel.yes(); close() }
    }
}

// ---- One business

@Composable
private fun ShopSheet(game: Game, b: Business, close: () -> Unit) {
    val e = game.e
    val level = e.levels[b.id]
    Drawer(close) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Thumb(b.id, level, 104.dp)
            Column(Modifier.weight(1f)) {
                Head(b.name, size = 24.sp)
                Say(if (level == 0) "Not open yet" else "Level $level. Earns ${game.m(Rules.rateOf(e, b.id))} a second", size = 15.sp, color = skin.soft)
                val rank = Crates.rank(e, b.id)
                if (rank > 0) Say("Card rank $rank: ×${game.m(Math.pow(Crates.PER_RANK, rank.toDouble()))}", size = 14.sp, color = skin.soft)
                val all = Rules.rate(e)
                if (level > 0 && all > 0) Say("${Math.round(Rules.rateOf(e, b.id) / all * 100)}% of everything you earn", size = 14.sp, color = skin.soft)
            }
        }
        Tile(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Bold("Next doubling"); Bold("Level ${stepAfter(level)}", color = skin.soft) }
            Meter((level - stepBefore(level)).toFloat() / (stepAfter(level) - stepBefore(level)), Modifier.fillMaxWidth().padding(vertical = 8.dp), height = 12.dp)
            val n = stepAfter(level) - level
            val price = Rules.cost(e, b.id, n)
            Press("Buy $n for ${game.m(price)}", Modifier.fillMaxWidth(), enabled = game.cash >= price && Rules.open(e, b.id)) { game.buy(b.id, n) }
        }
        val price = Rules.managerCost(e, b.id)
        val now = e.managers[b.id]
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Head(if (now == null) "Pick a manager" else "The manager", size = 19.sp)
            Say(if (level < Rules.MANAGER_AT) "From level ${Rules.MANAGER_AT}. You choose one of three, and each changes how this business works." else if (now == null) "One of three, for ${game.m(price)}. You can change your mind later, but it costs more." else "Someone new costs ${game.m(price)}.", size = 14.sp, color = skin.soft)
            for (s in Skill.entries) {
                val on = now == s
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (on) skin.violet.copy(alpha = .22f) else skin.card).then(if (on) Modifier.border(2.dp, skin.violet, RoundedCornerShape(18.dp)) else Modifier).padding(9.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    Portrait(0, 52.dp, if (on) .9f else .4f, Modifier.alpha(if (level < Rules.MANAGER_AT) .45f else 1f), managerFace(b.id, s))
                    Column(Modifier.weight(1f)) { Bold("${managerName(b.id, s)}, ${s.title.lowercase()}"); Say(s.line, size = 13.sp, color = skin.soft) }
                    if (on) Tag("Hired", skin.violet) else Press("Hire", enabled = level >= Rules.MANAGER_AT && game.cash >= price, size = 15.sp, label = "Hire ${managerName(b.id, s)}, ${s.title.lowercase()}") { game.hire(b.id, s) }
                }
            }
        }
    }
}

@Composable
private fun Thought(game: Game, idea: Idea, close: () -> Unit) {
    val e = game.e
    val mine = idea.id in e.ideas
    val open = Rules.ideaOpen(e, idea)
    val price = Rules.ideaCost(e, idea)
    Drawer(close) {
        if (idea.business != null) Thumb(idea.business!!.id, if (idea.kind == IdeaKind.SECOND) 50 else 10, 112.dp) else Box(Modifier.size(100.dp).background(skin.gold, CircleShape), Alignment.Center) { Sign(when (idea.kind) { IdeaKind.TAPS -> Mark.HAND; IdeaKind.AWAY -> Mark.CLOCK; else -> Mark.SHOP }, 52.dp, Color(0xFF3B2A00)) }
        Head(idea.name, size = 25.sp, align = TextAlign.Center)
        Say(idea.line, size = 17.sp, color = skin.soft, align = TextAlign.Center)
        when {
            mine -> Tag("Yours", skin.go, size = 16.sp)
            !open -> Bold(
                if (idea.business != null) { if (idea.kind == IdeaKind.SECOND && idea.id - 1 !in e.ideas) "First comes \"${idea.business!!.firstIdea}\"" else "Opens at level ${idea.needs} of the ${idea.business!!.name}" } else "Opens with ${idea.owned} businesses in ${Catalog.places[idea.place].name}",
                color = skin.soft, align = TextAlign.Center,
            )
            else -> Press("Do it for ${game.m(price)}", Modifier.fillMaxWidth(), enabled = game.cash >= price, size = 18.sp) { if (game.think(idea)) close() }
        }
    }
}

// ---- The morning paper

@Composable
private fun News(game: Game, close: () -> Unit) {
    val e = game.e
    val activity = LocalActivity.current
    LaunchedEffect(Unit) { game.act { if (it.day.read) it else it.copy(day = it.day.copy(read = true)) } }
    val page = Color(0xFFF7F4EA)
    val ink = Color(0xFF29253A)
    val boom = Paper.boom(e, e.day.number).coerceAtLeast(0)
    Drawer(close, page) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Head("The Morning Crate", size = 29.sp, color = ink, lines = 1)
            Canvas(Modifier.fillMaxWidth().padding(vertical = 5.dp).height(6.dp)) { drawRect(ink, size = Size(size.width, 3.dp.toPx())); drawRect(ink, Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx())) }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Say(DateFormat.getDateInstance(DateFormat.LONG).format(Date(game.clock)), size = 12.sp, color = ink); Say("One coin", size = 12.sp, color = ink) }
        }
        Head(Paper.headline(e, e.day.number), Modifier.fillMaxWidth(), 25.sp, ink)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
            Thumb(boom, 50, 112.dp)
            Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) {
                Bold("${Catalog.businesses[boom].name} earns 2 times more all day.", color = ink)
                for (o in Paper.oddments(e, e.day.number)) Say(o + ".", size = 13.sp, color = Color(0xFF5E5870))
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(ink))
        Head("Small jobs", Modifier.fillMaxWidth(), 20.sp, ink)
        Paper.tasks(e, e.day.number).forEachIndexed { n, t ->
            val done = e.day.done[n]
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                    Bold(t.line, size = 15.sp, color = ink)
                    Meter(done.toFloat() / t.need, Modifier.fillMaxWidth(), Color(0xFF14A860), Color(0xFFE2DCC8))
                }
                if (e.day.claimed[n]) Box(Modifier.width(96.dp), Alignment.Center) { Sign(Mark.TICK, 26.dp, Color(0xFF0B7F47)) }
                else Press(if (done >= t.need) game.m(Rules.minutes(e, Paper.JOB_MINUTES)) else "$done/${t.need}", Modifier.width(96.dp), enabled = done >= t.need, size = 15.sp, label = if (done >= t.need) "Collect for: ${t.line}" else "$done of ${t.need}") { game.claimJob(n) }
            }
        }
        Say(if (e.day.claimed.all { it }) "All done. A new paper comes tomorrow." else "Do all three for an extra hour of earnings. New jobs come every day, and nothing is lost if you skip some.", Modifier.fillMaxWidth(), 13.sp, Color(0xFF5E5870))
        if (Rewards.ready && activity != null) Press("Watch a video: everything ×2 for 10 minutes", Modifier.fillMaxWidth(), skin.violet) { Rewards.show(activity) { game.boost(2.0, 10) } }
        Press("Back to work", Modifier.fillMaxWidth()) { close() }
    }
}

// ---- Family matters

@Composable
private fun Heirs(game: Game, close: () -> Unit) {
    val e = game.e
    val activity = LocalActivity.current
    var chosen by remember { mutableIntStateOf(-1) }
    val heirs = remember { Rules.heirs(e) }
    Drawer(close) {
        Head("Who takes over?", size = 26.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Say("They start with", size = 16.sp, color = skin.soft); StarMark(20.dp); Bold("${Rules.starsFor(e.earned)} new stars", size = 16.sp) }
        heirs.forEachIndexed { n, (name, gift) ->
            val on = chosen == n
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(if (on) skin.violet else skin.card).selectable(on, role = Role.RadioButton) { game.feel.tap(); chosen = n }.padding(12.dp),
                Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
            ) {
                Portrait(0, 76.dp, if (on) .95f else .4f, other = n + e.generation * 3)
                Column(Modifier.weight(1f)) {
                    Head(name, size = 20.sp, color = if (on) Color.White else skin.ink)
                    Bold(gift.title, color = if (on) Color(0xFFFFE27A) else skin.good)
                    Say(gift.line, size = 14.sp, color = if (on) Color.White.copy(alpha = .9f) else skin.soft)
                }
            }
        }
        Say("You can't go back after this. Businesses, money, home, managers and ideas start again. Stars, treasures and awards stay.", size = 13.sp, color = skin.soft, align = TextAlign.Center)
        Press(if (chosen < 0) "Choose an heir" else "Hand over to ${heirs[chosen].first}", Modifier.fillMaxWidth(), skin.gold, chosen >= 0, 18.sp) { game.handOver(chosen); if (activity != null) Ads.onTaskFinished(activity) }
        Press("Not yet", Modifier.fillMaxWidth(), Color(0xFF6A6392)) { close() }
    }
}

@Composable
private fun Medals(game: Game, close: () -> Unit) = Drawer(close) {
    Head("Awards", size = 26.sp)
    Say("${game.e.awards.size} of ${Awards.all.size}. Each one adds 2% to all earnings.", color = skin.soft)
    for (a in Awards.all) {
        val mine = a.id in game.e.awards
        Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { stateDescription = if (mine) "Earned" else "Not yet" }, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).background(if (mine) skin.gold else skin.sunk, CircleShape), Alignment.Center) { Sign(Mark.MEDAL, 25.dp, if (mine) Color(0xFF8A4B00) else skin.off) }
            Column(Modifier.weight(1f)) { Bold(a.name, size = 16.sp, color = if (mine) skin.ink else skin.soft); Say(a.line, size = 13.sp, color = skin.soft) }
            if (mine) Sign(Mark.TICK, 20.dp, skin.good)
        }
    }
}

@Composable
private fun Memories(game: Game, close: () -> Unit) = Drawer(close) {
    val e = game.e
    val c = e.counts
    Head("Family book", size = 26.sp)
    Tile(Modifier.fillMaxWidth()) {
        for ((a, b) in listOf(
            "Earned by the family" to game.m(e.total), "Earned by ${if (e.generation == 1) "you" else e.leader}" to game.m(e.earned), "Customers served by hand" to game.m(c.taps.toDouble()), "Levels bought" to game.m(c.levels.toDouble()),
            "Doors answered" to "${c.cards}", "Parcels caught" to "${c.parcels}", "Best price at the table" to if (c.deals == 0) "None yet" else "${Math.round((1 - c.bestDeal) * 100)}% off", "Won and lost on shares" to game.m(c.shareProfit),
        )) Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.SpaceBetween) { Say(a, Modifier.weight(1f), color = skin.soft); Bold(b) }
    }
    if (e.book.isEmpty()) Say("Nothing has happened yet. Open a business, and the first page is written.", color = skin.soft, align = TextAlign.Center)
    val format = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    for (n in e.book.asReversed()) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        Box(Modifier.padding(top = 6.dp).size(10.dp).background(skin.violet, CircleShape))
        Column(Modifier.weight(1f)) { Bold(n.text); Say(format.format(Date(n.at)), size = 12.sp, color = skin.soft) }
    }
    val told = Story.scenes.filter { it.id in e.told }
    if (told.isNotEmpty()) Head("The story so far", Modifier.fillMaxWidth(), 20.sp)
    for (s in told) Column(Modifier.fillMaxWidth()) { Bold(s.title, color = if (skin.night) Color(0xFFB9A6FF) else skin.violet); for (l in s.lines) Say("${PEOPLE[l.who]}: ${l.text}", size = 14.sp, color = skin.soft) }
}

@Composable
private fun Setup(game: Game, close: () -> Unit) {
    val m = game.e.manner
    val links = rememberPrivacyLinks(stringResource(R.string.privacy_url))
    Drawer(close) {
        Head("Settings", size = 26.sp)
        Tile(Modifier.fillMaxWidth(), pad = 6.dp) {
            Switch("Sounds", m.sound) { v -> game.manner { it.copy(sound = v) } }
            Switch("Music", m.music) { v -> game.manner { it.copy(music = v) } }
            Switch("Vibration", m.touch) { v -> game.manner { it.copy(touch = v) } }
            Switch("Less movement", m.calm) { v -> game.manner { it.copy(calm = v) } }
            Switch("Numbers in words", m.longNumbers) { v -> game.manner { it.copy(longNumbers = v) } }
        }
        Tile(Modifier.fillMaxWidth()) {
            Bold("Sky", size = 16.sp)
            Row(Modifier.padding(top = 8.dp).fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                listOf("By the clock", "Always day", "Always night").forEachIndexed { n, t ->
                    val on = m.sky == n
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (on) skin.violet else skin.sunk).selectable(on, role = Role.RadioButton) { game.feel.tap(); game.manner { it.copy(sky = n) } }.heightIn(min = 48.dp).padding(6.dp), Alignment.Center) { Bold(t, size = 14.sp, color = if (on) Color.White else skin.ink, align = TextAlign.Center) }
                }
            }
        }
        if (game.canUndo) Press("Take back the new start", Modifier.fillMaxWidth(), skin.gold) { game.undoRestart() }
        Press("Privacy policy", Modifier.fillMaxWidth(), Color(0xFF6A6392), onClick = links.policy)
        links.adChoices?.let { Press("Ad choices", Modifier.fillMaxWidth(), Color(0xFF6A6392), onClick = it) }
        Press("Start all over", Modifier.fillMaxWidth(), skin.coral) { game.sheet = Sheet.Restart }
        if (BuildConfig.TESTING) Tile(Modifier.fillMaxWidth()) {
            Bold("For testers: jump to")
            for (row in Catalog.places.chunked(2)) Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(8.dp)) { for (p in row) Press(p.name, Modifier.weight(1f), skin.violet, size = 14.sp, label = "Jump to ${p.name}") { game.jump(p.id) } }
        }
        if (BuildConfig.TESTING) Press("For testers: a pile of money", Modifier.fillMaxWidth(), skin.violet) { game.pile() }
        Say("Everything is saved on this phone only. The game works without internet.", size = 13.sp, color = skin.soft, align = TextAlign.Center)
    }
}

@Composable
private fun Switch(label: String, on: Boolean, set: (Boolean) -> Unit) {
    val x by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = .6f, stiffness = 600f), label = "switch")
    val go = skin.go
    val off = skin.off
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).toggleable(on, role = Role.Switch, onValueChange = set).heightIn(min = 52.dp).padding(horizontal = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Bold(label, Modifier.weight(1f), 16.sp)
        Canvas(Modifier.size(50.dp, 30.dp)) {
            drawRoundRect(lerp(off, go, x.coerceIn(0f, 1f)), cornerRadius = CornerRadius(size.height / 2))
            drawCircle(Color.White, size.height * .39f, Offset(size.height / 2 + (size.width - size.height) * x, size.height / 2))
        }
    }
}
