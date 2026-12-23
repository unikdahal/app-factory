package com.inkfernstudio.streettospace.logic

import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Levels at which a business earns twice as much. */
fun steps(level: Int): Int = when {
    level < 10 -> 0
    level < 25 -> 1
    level < 50 -> 2
    else -> 3 + (level - 50) / 50
}

fun stepAfter(level: Int): Int = when {
    level < 10 -> 10
    level < 25 -> 25
    else -> (level / 50 + 1) * 50
}

fun stepBefore(level: Int): Int = when {
    level < 10 -> 0
    level < 25 -> 10
    level < 50 -> 25
    else -> level / 50 * 50
}

/** What an idea does. */
enum class IdeaKind { FIRST, SECOND, PLACE, TAPS, AWAY }

class Idea(val id: Int, val kind: IdeaKind, val place: Int, val business: Business?, val name: String) {
    val needs: Int get() = when (kind) {
        IdeaKind.FIRST -> 10
        IdeaKind.SECOND -> 50
        else -> 0
    }

    /** How many of the place's businesses have to be yours first. */
    val owned: Int get() = when (kind) {
        IdeaKind.TAPS -> 2
        IdeaKind.PLACE -> 4
        IdeaKind.AWAY -> 5
        else -> 0
    }
    val cost: Double get() = when (kind) {
        IdeaKind.FIRST -> business!!.cost * 28
        IdeaKind.SECOND -> business!!.cost * 5200
        IdeaKind.TAPS -> Catalog.inPlace(place)[1].cost * 30
        IdeaKind.PLACE -> Catalog.inPlace(place)[3].cost * 55
        IdeaKind.AWAY -> Catalog.inPlace(place)[4].cost * 60
    }
    val line: String get() = when (kind) {
        IdeaKind.FIRST, IdeaKind.SECOND -> "${business!!.name} earns 3 times more"
        IdeaKind.PLACE -> "Everything in ${Catalog.places[place].name} earns 2 times more"
        IdeaKind.TAPS -> "Taps earn 2 times more"
        IdeaKind.AWAY -> "Earn 25% more while you are away"
    }
}

object Ideas {
    val all: List<Idea> = Catalog.places.flatMap { p ->
        val base = p.id * 13
        Catalog.inPlace(p.id).flatMapIndexed { i, b ->
            listOf(Idea(base + i * 2, IdeaKind.FIRST, p.id, b, b.firstIdea), Idea(base + i * 2 + 1, IdeaKind.SECOND, p.id, b, b.secondIdea))
        } + listOf(
            Idea(base + 10, IdeaKind.PLACE, p.id, null, p.ideas[0]),
            Idea(base + 11, IdeaKind.TAPS, p.id, null, p.ideas[1]),
            Idea(base + 12, IdeaKind.AWAY, p.id, null, p.ideas[2]),
        )
    }

    fun inPlace(place: Int) = all.subList(place * 13, place * 13 + 13)
}

/** What happened while nobody looked. */
class Return(val empire: Empire, val earned: Double, val away: Long, val counted: Long)

object Rules {
    const val RUSH_TIMES = 3.0
    const val RUSH = "Rush"
    const val MANAGER_AT = 15

    // ---- prices

    private fun half(e: Empire) = if (e.boosts.any { it.name == Powers.HALF }) .5 else 1.0

    fun discount(e: Empire, business: Int): Double {
        var d = 1.0
        if (e.managers[business] == Skill.SAVER) d *= .80
        if (e.gift == Gift.BUILDER) d *= .85
        d *= 1 - .04 * e.perk(Perk.BULK)
        if (e.name < 0) d *= 1 + e.name * .004
        return d * half(e)
    }

    fun cost(e: Empire, business: Int, count: Int): Double {
        val b = Catalog.businesses[business]
        return b.cost * GROWTH.pow(e.levels[business]) * (GROWTH.pow(count) - 1) / (GROWTH - 1) * discount(e, business)
    }

    /** How many levels this much money buys. */
    fun most(e: Empire, business: Int, money: Double = e.money): Int {
        val first = cost(e, business, 1)
        if (money < first) return 0
        var n = floor(ln(money / first * (GROWTH - 1) + 1) / ln(GROWTH)).toInt().coerceIn(1, 1000)
        while (n > 1 && cost(e, business, n) > money) n--
        while (n < 1000 && cost(e, business, n + 1) <= money) n++
        return n
    }

    fun managerCost(e: Empire, business: Int): Double =
        Catalog.businesses[business].cost * 45 * (1 - .2 * e.perk(Perk.FRIENDS)) * half(e) * if (business in e.managers) 4 else 1

    fun ideaCost(e: Empire, idea: Idea): Double = idea.cost * half(e) * (1 - .1 * e.perk(Perk.THINK)) * if (e.gift == Gift.SPARK) .6 else 1.0

    fun ideaOpen(e: Empire, idea: Idea): Boolean {
        if (idea.id in e.ideas || idea.place > e.place) return false
        if (idea.kind == IdeaKind.SECOND && idea.id - 1 !in e.ideas) return false
        return if (idea.business != null) e.levels[idea.business.id] >= idea.needs else e.owned(idea.place) >= idea.owned
    }

    // ---- earning

    /** What helps every business at once, without short boosts. */
    fun everywhere(e: Empire): Double =
        (1 + .02 * e.awards.size) *
            (1 + .03 * e.stars) *
            1.5.pow(e.landmarks) *
            (1 + .5 * e.perk(Perk.BLOOD)) *
            (1 + .10 * e.home) *
            (1 + .05 * e.treasures.size) *
            (1 + max(0, e.name) * .008)

    fun rateOf(e: Empire, business: Int, away: Boolean = false, all: Double = everywhere(e)): Double {
        val level = e.levels[business]
        if (level == 0) return 0.0
        val b = Catalog.businesses[business]
        val at = b.place * 13 + b.slot * 2
        var r = b.income * level * 2.0.pow(steps(level)) * all
        if (at in e.ideas) r *= 3
        if (at + 1 in e.ideas) r *= 3
        if (b.place * 13 + 10 in e.ideas) r *= 2
        when (e.managers[business]) {
            Skill.SELLER -> r *= 2
            Skill.NIGHT -> if (away) r *= 4
            else -> Unit
        }
        r *= Crates.PER_RANK.pow(Crates.rank(e.cards[business]))
        if (Paper.boom(e, e.day.number) == business) r *= 2
        return r
    }

    /** Coins a second without short boosts. */
    fun rate(e: Empire, away: Boolean = false): Double {
        val all = everywhere(e)
        var sum = 0.0
        for (i in 0 until BUSINESSES) if (e.levels[i] > 0) sum += rateOf(e, i, away, all)
        if (away) {
            sum *= 1 + .25 * Catalog.places.count { it.id * 13 + 12 in e.ideas }
            if (e.gift == Gift.DREAMER) sum *= 2
        }
        return sum
    }

    fun boost(e: Empire, now: Long): Double = e.boosts.filter { it.until > now }.fold(1.0) { a, b -> a * b.times }

    fun nowRate(e: Empire, now: Long): Double = rate(e) * boost(e, now)

    private fun gain(e: Empire, amount: Double) = e.copy(money = e.money + amount, earned = e.earned + amount, total = e.total + amount)

    /** Lets time pass up to [now]. A boost that ends on the way counts only until then. A clock set back earns nothing. */
    fun advance(e: Empire, now: Long): Empire {
        if (now <= e.clock) return if (now < e.clock) e.copy(clock = now) else e
        val marks = (e.boosts.map { it.until }.filter { it in (e.clock + 1) until now } + now).sorted()
        val rate = rate(e)
        var from = e.clock
        var sum = 0.0
        for (to in marks) {
            sum += rate * boost(e, from) * (to - from) / 1000.0
            from = to
        }
        val left = if (e.boosts.any { it.until <= now }) e.boosts.filter { it.until > now } else e.boosts
        return gain(e, sum).copy(clock = now, boosts = left)
    }

    fun awayHours(e: Empire): Int = Catalog.homeHours[e.home] + 2 * e.perk(Perk.SLEEP)

    /** Back after a while. Earnings are paid in full, up to the hours that the home allows. */
    fun comeBack(e: Empire, now: Long): Return {
        val away = now - e.clock
        if (away < 60_000) return Return(advance(e, now), 0.0, 0, 0)
        val counted = min(away, awayHours(e) * 3_600_000L)
        val sum = rate(e, away = true) * counted / 1000.0
        val next = gain(e, sum).copy(
            clock = now, boosts = e.boosts.filter { it.until > now }, duel = null, bigCrates = e.bigCrates + if (away >= 3_600_000 && sum > 0) 1 else 0,
            counts = e.counts.copy(longestAway = max(e.counts.longestAway, away)),
        )
        return Return(next, sum, away, counted)
    }

    fun tapWorth(e: Empire, now: Long): Double {
        var t = 1.0 + rate(e) * .04
        t *= 2.0.pow(Catalog.places.count { it.id * 13 + 11 in e.ideas })
        t *= 2.0.pow(e.perk(Perk.HANDS))
        if (e.gift == Gift.CHARMER) t *= 5
        if (e.boosts.any { it.name == Powers.TAPS && it.until > now }) t *= 15
        return t * boost(e, now)
    }

    // ---- actions. Each one returns the same empire when it isn't allowed.

    fun tap(e: Empire, now: Long): Empire =
        gain(e, tapWorth(e, now)).copy(counts = e.counts.copy(taps = e.counts.taps + 1)).work(Task.TAPS, 1)

    fun rushSeconds(e: Empire) = 20 + 5 * e.perk(Perk.STREAK)

    /** The bar is full: everything earns more for a short while. */
    fun rush(e: Empire, now: Long): Empire =
        if (e.boosts.any { it.name == RUSH && it.until > now }) e
        else e.copy(boosts = e.boosts + Boost(RUSH_TIMES, now + rushSeconds(e) * 1000L, RUSH), counts = e.counts.copy(rushes = e.counts.rushes + 1)).work(Task.RUSH, 1)

    /** A place opens its businesses one after another. */
    fun open(e: Empire, business: Int): Boolean {
        val b = Catalog.businesses[business]
        return b.place <= e.place && (b.slot == 0 || e.levels[business] > 0 || e.levels[business - 1] > 0)
    }

    fun buy(e: Empire, business: Int, count: Int): Empire {
        if (count <= 0 || !open(e, business)) return e
        val price = cost(e, business, count)
        if (price > e.money) return e
        val was = e.levels[business]
        val next = e.copy(
            money = e.money - price,
            levels = e.levels.toMutableList().also { it[business] = was + count },
            counts = e.counts.copy(levels = e.counts.levels + count, doubles = e.counts.doubles + steps(was + count) - steps(was)),
        ).work(Task.LEVELS, count)
        return if (was == 0) next.note("Opened the first ${Catalog.businesses[business].name}") else next
    }

    /** The affordable business whose next level pays for itself soonest, counting the doubling it leads to. */
    fun best(e: Empire, place: Int, money: Double = e.money): Int? = (place * PER_PLACE until (place + 1) * PER_PLACE).filter { open(e, it) && cost(e, it, 1) <= money }.maxByOrNull {
        val n = stepAfter(e.levels[it]) - e.levels[it]
        val more = rateOf(e.copy(levels = e.levels.toMutableList().also { l -> l[it] += n }), it) - rateOf(e, it)
        more / cost(e, it, n) * if (e.levels[it] == 0) 1e6 else 1.0
    }

    /** Spends on every open business, always the cheapest next doubling first. For places that need no more thought. */
    fun spread(e: Empire): Empire {
        var x = e
        repeat(60) {
            val b = (0 until BUSINESSES).filter { x.levels[it] > 0 }.minByOrNull { cost(x, it, stepAfter(x.levels[it]) - x.levels[it]) } ?: return x
            val next = buy(x, b, stepAfter(x.levels[b]) - x.levels[b])
            if (next === x) return x
            x = next
        }
        return x
    }

    fun hire(e: Empire, business: Int, skill: Skill): Empire {
        val price = managerCost(e, business)
        if (e.levels[business] < MANAGER_AT || e.managers[business] == skill || price > e.money) return e
        return e.copy(money = e.money - price, managers = e.managers + (business to skill))
    }

    fun think(e: Empire, idea: Idea): Empire {
        val price = ideaCost(e, idea)
        if (!ideaOpen(e, idea) || price > e.money) return e
        return e.copy(money = e.money - price, ideas = e.ideas + idea.id)
    }

    fun moveHome(e: Empire): Empire {
        val next = e.home + 1
        if (next >= Catalog.homes.size || Catalog.homeCost(next) > e.money) return e
        return e.copy(money = e.money - Catalog.homeCost(next), home = next).note("Moved into ${Catalog.homes[next].lower()}")
    }

    fun treasure(e: Empire, i: Int): Empire {
        if (i in e.treasures || Catalog.treasureCost(i) > e.money) return e
        return e.copy(money = e.money - Catalog.treasureCost(i), treasures = e.treasures + i).note("Bought: ${Catalog.treasures[i].lower()}")
    }

    /** Minutes of earnings, but never nothing: a new family has no earnings yet. */
    fun minutes(e: Empire, minutes: Double): Double = max(rate(e) * 60 * minutes, 10 * minutes)

    fun pay(e: Empire, amount: Double): Empire = gain(e, amount)

    fun parcelWorth(e: Empire) = minutes(e, 1.5) * 2.0.pow(e.perk(Perk.PARCEL))
    fun parcel(e: Empire): Empire = gain(e, parcelWorth(e)).copy(counts = e.counts.copy(parcels = e.counts.parcels + 1)).copy(crates = e.crates + if (e.counts.parcels % 2 == 0) 1 else 0).work(Task.PARCELS, 1)

    // ---- generations

    /** Stars for what this life has earned so far. */
    fun starsFor(earned: Double): Int = if (earned < 1e11) 0 else floor(6 * (earned / 1e11).pow(.075)).toInt()

    /** Handing over needs a city that is yours, and at least one star. */
    fun mayHandOver(e: Empire) = e.landmarks >= 3 && starsFor(e.earned) > 0

    fun heirs(e: Empire): List<Pair<String, Gift>> {
        val g = e.generation.toLong()
        val gifts = Gift.entries.sortedBy { chance(e.seed, g, 50L + it.ordinal) }.take(3)
        val names = Catalog.firstNames.filter { it != e.leader }.sortedBy { chance(e.seed, g, it.hashCode().toLong()) }
        return gifts.mapIndexed { i, gift -> names[i] to gift }
    }

    fun handOver(e: Empire, heir: Int, now: Long): Empire {
        if (!mayHandOver(e)) return e
        val (name, gift) = heirs(e)[heir]
        val stars = starsFor(e.earned)
        val start = 10 * e.perk(Perk.START)
        return Empire(
            clock = now, seed = e.seed, born = now, money = 0.0, total = e.total,
            levels = List(BUSINESSES) { if (it < PER_PLACE) start else 0 },
            cardDue = now + 120_000, day = e.day, seen = e.seen, treasures = e.treasures,
            leader = name, face = heir + e.generation * 3, gift = gift, generation = e.generation + 1,
            stars = e.stars + stars, spent = e.spent, perks = e.perks, awards = e.awards, goal = e.goal, told = e.told, book = e.book,
            cards = e.cards, crates = e.crates, bigCrates = e.bigCrates + 1, opened = e.opened, quests = e.quests, duelDue = now + 300_000,
            family = e.family + Ancestor(e.leader, e.face, e.gift, e.landmarks, e.earned, stars, e.born, now), counts = e.counts, manner = e.manner,
        ).note("$name takes over the family with $stars new stars")
    }

    fun learn(e: Empire, perk: Perk): Empire {
        val level = e.perk(perk)
        if (level >= perk.max || perk.cost(level) > e.stars - e.spent) return e
        return e.copy(spent = e.spent + perk.cost(level), perks = e.perks + (perk to level + 1))
    }
}

fun Empire.note(text: String): Empire = copy(book = (book + Entry(clock, text)).takeLast(200))
internal fun String.lower() = replaceFirstChar { it.lowercase() }
