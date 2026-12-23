package com.inkfernstudio.streettospace

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.inkfernstudio.streettospace.logic.*
import dev.factory.core.JsonStore
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.random.Random

/** Keeps the empire on disk. Writing happens beside the screen and in order. */
class Vault(private val file: File) {
    private val fresh = Empire.new(System.currentTimeMillis(), Random.nextLong())
    private val store = JsonStore(file, Empire.serializer(), fresh)
    private val writer = Executors.newSingleThreadExecutor()

    fun load(): Empire = try {
        store.load().takeIf { it.levels.size == BUSINESSES && it.shares.size == COMPANIES.size } ?: fresh
    } catch (_: IllegalArgumentException) {
        file.copyTo(File(file.path + ".bad"), overwrite = true)
        fresh
    }

    fun save(e: Empire) {
        if (writer.isShutdown) return
        writer.execute {
            try {
                store.save(e)
            } catch (_: IOException) {
                // A full phone. The next save tries again.
            }
        }
    }

    fun flush() {
        try {
            writer.submit { }.get(2, TimeUnit.SECONDS)
        } catch (_: TimeoutException) {
            // The writer goes on by itself.
        }
    }

    fun close() = writer.shutdown()
}

enum class Page(val title: String) { EMPIRE("Build"), IDEAS("Upgrades"), SHARES("Stocks"), HOME("Home"), FAMILY("Family") }
enum class Amount(val title: String) { ONE("×1"), TEN("×10"), NEXT("to ×2"), MOST("max") }

/** What lies over the game. */
sealed interface Sheet {
    data class Tale(val scene: Scene) : Sheet
    data object Knock : Sheet
    data class Answered(val who: Int, val text: String, val money: Double, val times: Double, val last: Int, val name: Int) : Sheet
    data object Haggle : Sheet
    data class Bought(val place: Int, val part: Double) : Sheet
    data class Away(val back: Return) : Sheet
    data class Shop(val business: Int) : Sheet
    data class Thought(val idea: Int) : Sheet
    data object News : Sheet
    data class Unbox(val big: Boolean) : Sheet
    data class Fought(val won: Boolean) : Sheet
    data object Heirs : Sheet
    data object Setup : Sheet
    data object Medals : Sheet
    data object Memories : Sheet
    data object Restart : Sheet
}

/** A number that floats up from where something was earned. */
class Pop(val x: Float, val y: Float, val at: Long, val text: String, val color: Int, val big: Boolean = false)
/** A golden customer, or a bill, over one of the plots during a rush. */
class Runner(val cell: Int, val dx: Float, val born: Long, val bill: Boolean, val face: Int, val bag: Boolean = false)
class Burst(val x: Float, val y: Float, val at: Long, val seed: Int, val count: Int)

@Stable
class Game(private val vault: Vault, val feel: Feel) {
    var e by mutableStateOf(vault.load())
        private set

    /** Money at this moment. It moves ten times a second, everything else only when something happens. */
    var cash by mutableDoubleStateOf(e.money)
        private set
    var clock by mutableLongStateOf(now())
        private set
    var page by mutableStateOf(Page.EMPIRE)
    var view by mutableIntStateOf(e.place)
    var sheet by mutableStateOf<Sheet?>(null)
    var heat by mutableFloatStateOf(0f)
        private set
    var amount by mutableStateOf(Amount.ONE)
    var forward = true

    /** When the parcel left, or 0. */
    var parcel by mutableLongStateOf(0L)
        private set
    private var nextParcel = now() + 45_000
    val medals = mutableStateListOf<Award>()
    var word by mutableStateOf<String?>(null)
    val pops = ArrayList<Pop>()
    val bursts = ArrayList<Burst>()
    val bumps = LongArray(9)
    val runners = ArrayList<Runner>()
    /** Golden customers caught in a row, and what this rush has brought in. */
    var row by mutableIntStateOf(0)
        private set
    private var rushSum = 0.0
    private var rushCount = 0
    private var rushing = false
    /** How a race ended, until there is room on the screen to say so. */
    private var fought: Boolean? = null
    private var nextRunner = 0L
    private var nextBag = 0L
    private var knownPowers = Power.entries.filter { Powers.open(e, it) }.toSet()
    private var lastSave = 0L
    private var lastTick = now()
    private var quietUntil = 0L
    private var undo: Empire? = null

    /** The phone run needs a sky that doesn't depend on the hour, and so do some players. */
    val night: Float get() {
        val sky = e.manner.sky
        if (sky != 0) return sky - 1f
        val h = java.time.LocalTime.now().let { it.hour + it.minute / 60f }
        return when { h < 5f || h >= 20.5f -> 1f; h < 7f -> .5f; h >= 19f -> .5f; else -> 0f }
    }

    init {
        settle()
    }

    private fun settle() {
        feel.sound = e.manner.sound
        feel.touch = e.manner.touch
        if (feel.music != e.manner.music) feel.music = e.manner.music
    }

    fun m(v: Double) = Format.money(v, e.manner.longNumbers)

    private fun set(next: Empire) {
        e = next
        cash = next.money
        clock = next.clock
    }

    /** Lets time pass, then does one thing. True when it changed something. */
    fun act(change: (Empire) -> Empire): Boolean {
        val before = Rules.advance(e, now())
        val after = change(before)
        set(after)
        return after !== before
    }

    fun back() {
        val from = e.clock
        val back = Rules.comeBack(e, now())
        set(Paper.newDay(back.empire, LocalDate.now().toEpochDay()))
        if (back.earned > 0 && now() - from > 120_000) sheet = Sheet.Away(back)
        lastTick = now()
        feel.wake()
    }

    fun leave() {
        act { it }
        vault.save(e)
        vault.flush()
        feel.sleep()
    }

    fun save() {
        vault.save(e)
        lastSave = now()
    }

    fun tick() {
        val now = now()
        val dt = (now - lastTick).coerceIn(0, 1000) / 1000f
        lastTick = now
        if (heat > 0) heat = (heat - dt * .07f).coerceAtLeast(0f)
        val live = Rules.advance(e, now)
        cash = live.money
        clock = now
        if (live.boosts.size != e.boosts.size) e = live
        val knock = Cards.knock(live, now)
        if (knock !== live) {
            set(knock)
            feel.knock()
        }
        val fresh = Awards.fresh(live)
        if (fresh.isNotEmpty()) {
            act { x -> x.copy(awards = x.awards + fresh.map { it.id }) }
            medals += fresh
            feel.yes()
        }
        if (parcel == 0L && now > nextParcel && live.allLevels > 0) parcel = now
        if (parcel != 0L && now - parcel > FLIGHT) endParcel()
        pops.removeAll { now - it.at > 1100 }
        bursts.removeAll { now - it.at > 1500 }
        run(now)
        if (e.quest == null && e.counts.levels >= 6) act(Quests::next)
        val won = Duels.result(live, now)
        if (won != null) {
            act { Duels.finish(it, now) }
            if (won) feel.fanfare() else feel.no()
            fought = won
            save()
        }
        fought?.let { if (sheet == null) { sheet = Sheet.Fought(it); fought = null } }
        val powers = Power.entries.filter { Powers.open(e, it) }.toSet()
        (powers - knownPowers).firstOrNull()?.let { word = "New power, ${it.title}: ${it.line.replaceFirstChar(Char::lowercase)}"; feel.step() }
        knownPowers = powers
        if (sheet == null && now > quietUntil && e.duel == null && !rushing) story()
        if (now - lastSave > 10_000) {
            act { Paper.newDay(it, LocalDate.now().toEpochDay()) }
            save()
        }
    }

    /** The rush: people with full purses pop up for as long as it lasts. */
    private fun run(now: Long) {
        val on = e.boosts.any { it.name == Rules.RUSH && it.until > now }
        if (on && !rushing) { runners.clear(); row = 0; rushSum = 0.0; rushCount = 0; feel.tempo(true) }
        if (!on && rushing) {
            feel.tempo(false)
            if (rushCount > 0) word = "Rush over: $rushCount gold customers, ${m(rushSum)} coins"
            runners.clear()
        }
        rushing = on
        runners.removeAll { now - it.born > if (it.bag) BAG else LINGER }
        // Between two rushes, money bags wait over the shops.
        if (!on && now > nextBag && page == Page.EMPIRE && sheet == null && e.counts.levels >= 5) {
            val free = (0 until PER_PLACE).filter { e.levels[view * PER_PLACE + it] > 0 }.map { SLOT_CELLS[it] }.filter { c -> runners.none { it.cell == c } }
            if (free.isNotEmpty()) runners += Runner(free.random(), 0f, now, false, 0, true)
            nextBag = now + 3_500 + Random.nextInt(2_500)
        }
        if (on && now > nextRunner && page == Page.EMPIRE && sheet == null) {
            val free = (0..8).filter { c -> runners.none { it.cell == c } }
            if (free.isNotEmpty()) runners += Runner(free.random(), Random.nextFloat() * 4 - 2, now, Random.nextFloat() < .2f, Random.nextInt(60))
            nextRunner = now + 430 - minOf(row, 12) * 14
        }
    }

    fun catch(r: Runner, x: Float, y: Float) {
        runners.remove(r)
        val n = now()
        if (r.bag) {
            val worth = Gold.bag(e)
            act { Rules.pay(it, worth) }
            pops += Pop(x, y, n, "+" + m(worth), 0xFFFFE27A.toInt(), true)
            bursts += Burst(x, y, n, Random.nextInt(), 8)
            heat = (heat + .07f).coerceAtMost(.97f)
            feel.buy()
            return
        }
        if (r.bill) {
            row = 0
            pops += Pop(x, y, n, "Bill!", 0xFFFF9A8A.toInt(), true)
            feel.no()
            return
        }
        val worth = Gold.worth(e, row)
        act { Gold.take(it, row) }
        row += 1
        rushSum += worth
        rushCount += 1
        pops += Pop(x, y, n, "+" + m(worth), 0xFFFFE27A.toInt(), true)
        bursts += Burst(x, y, n, Random.nextInt(), 9)
        feel.gold(row)
    }

    fun use(p: Power) {
        if (!act { Powers.use(it, p, now()) }) { feel.no(); word = "${p.title} is ready in ${Format.time(Powers.rest(e, p, now()))}"; return }
        feel.rush()
        word = when (p) {
            Power.FLYERS -> "Rush! Tap the gold customers, not the red bills"
            Power.SHIFT -> "Fast cash: +${m(Rules.minutes(e, 5.0))}"
            else -> "${p.title}: ${p.line.replaceFirstChar(Char::lowercase)}"
        }
    }
    fun fight() { if (act { Duels.start(it, now()) }) { feel.rush(); go(Page.EMPIRE); view = e.place; word = "Earn it before Crane does!" } }
    fun claimQuest() { if (act(Quests::claim)) feel.yes() }
    fun unbox(big: Boolean): List<Crates.Find> {
        var finds = emptyList<Crates.Find>()
        act { val (x, f) = Crates.open(it, big); finds = f; x }
        save()
        return finds
    }
    fun spread() { if (act(Rules::spread)) { feel.step(); save() } else feel.no() }

    private fun story() {
        // The camera goes to the new place once the farewell to the old one is over.
        if (view < e.place && e.place * 4 - 1 in e.told && e.place * 4 !in e.told) {
            go(Page.EMPIRE)
            view = e.place
            quietUntil = now() + 2600
            return
        }
        Story.next(e)?.let { sheet = Sheet.Tale(it) }
    }

    fun told(scene: Scene) {
        act { Story.tell(it, scene.id) }
        sheet = null
        quietUntil = now() + 500
        save()
    }

    fun go(next: Page) {
        forward = next.ordinal > page.ordinal
        page = next
    }

    /** Shares and the home need a little money first. A family that has been there before has them at once. */
    fun open(p: Page) = p == Page.EMPIRE || p == Page.FAMILY || p == Page.IDEAS || e.landmarks > 0 || e.generation > 1

    fun tap(x: Float, y: Float, cell: Int) {
        val n = now()
        val worth = Rules.tapWorth(e, n)
        act { Rules.tap(it, n) }
        if (cell in 0..8) bumps[cell] = n
        if (pops.size < 26) pops += Pop(x + Random.nextInt(-30, 30), y, n, "+" + m(worth), 0xFFFFE27A.toInt())
        feel.coin()
        if (e.boosts.none { it.name == Rules.RUSH && it.until > n }) {
            heat += .024f
            if (heat >= 1f) {
                heat = 0f
                act { Rules.rush(it, n) }
                feel.rush()
                word = if (e.counts.rushes < 3) "Rush! Tap the gold customers, not the red bills" else "Rush!"
            }
        }
    }

    /** How many levels one press buys right now. */
    fun count(b: Int): Int = if (e.levels[b] == 0) 1 else when (amount) {
        Amount.ONE -> 1
        Amount.TEN -> 10
        Amount.NEXT -> stepAfter(e.levels[b]) - e.levels[b]
        Amount.MOST -> Rules.most(e, b, cash).coerceAtLeast(1)
    }

    fun buy(b: Int, count: Int = count(b)): Boolean {
        val was = e.levels[b]
        if (!act { Rules.buy(it, b, count) }) {
            feel.no()
            return false
        }
        val cell = SLOT_CELLS[b % PER_PLACE]
        if (!rushing) heat = (heat + .03f).coerceAtMost(.97f)
        bumps[cell] = now()
        if (was == 0 || steps(was) < steps(was + count)) {
            feel.step()
            cheer(cell, if (was == 0) "Open!" else "×2")
        } else {
            feel.buy()
        }
        if (was == 0) save()
        return true
    }

    /** Where the scene last drew each cell, so that confetti knows where to go. */
    val spots = Array(9) { 0f to 0f }
    private fun cheer(cell: Int, text: String) {
        val (x, y) = spots[cell]
        pops += Pop(x, y, now(), text, 0xFFFFFFFF.toInt(), true)
        bursts += Burst(x, y, now(), Random.nextInt(), 26)
    }

    fun hire(b: Int, s: Skill) = reply(act { Rules.hire(it, b, s) })
    fun think(i: Idea): Boolean = act { Rules.think(it, i) }.also { if (it) { feel.step(); save() } else feel.no() }
    fun learn(p: Perk) = reply(act { Rules.learn(it, p) })
    fun treasure(i: Int) = reply(act { Rules.treasure(it, i) })
    fun moveHome(): Boolean = act { Rules.moveHome(it) }.also { if (it) { feel.fanfare(); save() } else feel.no() }
    fun claim() { if (act(Goals::claim)) { feel.yes(); save() } }
    fun claimJob(i: Int) = reply(act { Paper.claim(it, i) })
    fun invest(c: Int, amount: Double) = reply(act { Market.buy(it, c, amount, now()) })
    fun sell(c: Int) = reply(act { Market.sell(it, c, now()) })
    private fun reply(ok: Boolean): Boolean { if (ok) feel.yes() else feel.no(); return ok }

    fun openDeal() {
        val n = now()
        if (e.deal == null && !act { Deals.start(it, n) }) {
            feel.no()
            if (n < e.dealRest) word = "${PEOPLE[Catalog.places[e.landmarks].owner]} needs ${Format.time(e.dealRest - n)} to calm down"
            return
        }
        feel.page()
        sheet = Sheet.Haggle
    }

    /** Nothing, or 1 for a good answer and -1 for a bad one. */
    fun haggle(move: Move) {
        val owner = Catalog.places[e.landmarks].owner
        act { Deals.answer(it, move, now()) }
        val d = e.deal
        when {
            d == null -> {
                feel.no()
                sheet = null
                word = "${PEOPLE[owner]} walked out. Try again in 2 minutes"
            }
            d.last > 0 -> feel.yes()
            else -> feel.no()
        }
    }

    fun shake() {
        val d = e.deal ?: return
        if (!act(Deals::shake)) {
            feel.no()
            return
        }
        feel.fanfare()
        sheet = Sheet.Bought(d.place, d.part)
        save()
    }

    fun answer(first: Boolean) {
        val card = e.card?.let(Cards::of) ?: return
        val c = if (first) card.a else card.b
        val amount = Cards.money(e.copy(money = cash), c)
        act { Cards.answer(it, first, now()) }
        if (amount >= 0) feel.yes() else feel.buy()
        sheet = Sheet.Answered(card.who, c.result, amount, c.times, c.last, c.name)
        save()
    }

    fun catchParcel(x: Float, y: Float) {
        val worth = Rules.parcelWorth(e)
        act(Rules::parcel)
        pops += Pop(x, y, now(), "+" + m(worth), 0xFFFFFFFF.toInt(), true)
        bursts += Burst(x, y, now(), Random.nextInt(), 30)
        feel.step()
        endParcel()
    }

    private fun endParcel() {
        parcel = 0
        nextParcel = now() + 70_000 + Random.nextLong(60_000)
    }

    fun handOver(heir: Int) {
        val stars = Rules.starsFor(e.earned)
        if (!act { Rules.handOver(it, heir, now()) }) return
        view = 0
        go(Page.EMPIRE)
        sheet = null
        feel.fanfare()
        word = "${e.leader} begins with $stars more stars. Spend them under Family"
        save()
    }

    fun boost(times: Double, minutes: Int) {
        act { it.copy(boosts = it.boosts + Boost(times, now() + minutes * 60_000L, "Gift")) }
        feel.rush()
    }
    fun gift(amount: Double) {
        act { Rules.pay(it, amount) }
        feel.fanfare()
    }

    fun manner(change: (Manner) -> Manner) {
        act { it.copy(manner = change(it.manner)) }
        settle()
        save()
    }

    /** For testers only: a believable family that has just got to [place]. */
    fun jump(place: Int) {
        val old = e
        val levels = List(BUSINESSES) { b -> val d = place - b / PER_PLACE; if (d < 0) 0 else if (d > 0) 95 + d * 45 - b % PER_PLACE * 9 else listOf(38, 26, 17, 6, 0)[b % PER_PLACE] }
        val far = place >= 3
        val base = Empire.new(now(), 77).copy(
            levels = levels, landmarks = place, home = place.coerceAtMost(7), treasures = (0 until (place * 2 + 1)).toSet(), name = 14, told = (0..place * 4 + 1).toSet(), manner = old.manner, day = Day(LocalDate.now().toEpochDay()),
            ideas = Ideas.all.filter { it.place < place || it.place == place && it.kind == IdeaKind.FIRST && it.business!!.slot < 2 }.map { it.id }.toSet(),
            managers = (0 until place * PER_PLACE + 1).associateWith { Skill.entries[it % 3] }, goal = listOf(8, 15, 22, 29, 33, 37, 41)[place],
            counts = Counts(taps = 4210, levels = 1800, cards = 24, parcels = 31, deals = place, rushes = 40, bestDeal = .61, trades = 6, longestAway = 9 * 3_600_000L), cardDue = now() + 20_000, crates = 3, bigCrates = 1, duelDue = now() + 5_000, cards = List(BUSINESSES) { b -> if (b / PER_PLACE > place) 0 else (b * 7 + 3) % 14 + (place - b / PER_PLACE) * 6 },
            generation = if (far) 3 else 1, leader = if (far) "Maya" else "You", face = 5, gift = if (far) Gift.TALKER else null, stars = if (far) 64 else 0, spent = if (far) 38 else 0,
            perks = if (far) mapOf(Perk.BLOOD to 2, Perk.HANDS to 2, Perk.SLEEP to 1) else emptyMap(),
            family = if (far) listOf(Ancestor("You", 0, null, 3, 4.2e16, 22, now(), now()), Ancestor("Hugo", 4, Gift.BUILDER, 4, 9.1e21, 42, now(), now())) else emptyList(),
        )
        val price = Rules.cost(base.copy(boosts = emptyList()), place * PER_PLACE + 4, 1)
        val full = base.copy(money = price * 1.4, earned = price * 60, total = price * 80)
        val goal = Goals.all.indices.first { it >= full.goal && Goals.all[it].now(full) < Goals.all[it].need }
        set(full.copy(goal = goal, awards = Awards.all.filter { it.done(full) }.map { it.id }.toSet()).note("Opened the first ${Catalog.businesses[place * PER_PLACE].name}"))
        view = place
        sheet = null
        go(Page.EMPIRE)
        save()
    }

    fun pile() { act { Rules.pay(it, Catalog.places[it.place].price * 1.3) }; sheet = null }

    fun restart() {
        undo = e
        set(Empire.new(now(), Random.nextLong()).copy(manner = e.manner))
        view = 0
        go(Page.EMPIRE)
        sheet = null
        save()
    }
    val canUndo get() = undo != null && e.generation == 1 && e.allLevels < 30
    fun undoRestart() {
        undo?.let { set(it.copy(clock = now())); view = e.place }
        undo = null
        sheet = null
        save()
    }

    companion object {
        const val FLIGHT = 15_000L
        const val LINGER = 1_900L
        const val BAG = 9_000L
        /** Column + 3 * row of the five businesses, as in World. */
        val SLOT_CELLS = intArrayOf(4, 6, 2, 3, 1)
        fun now() = System.currentTimeMillis()
    }
}
