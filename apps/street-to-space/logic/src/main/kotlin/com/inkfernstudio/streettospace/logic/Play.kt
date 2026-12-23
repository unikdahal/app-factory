package com.inkfernstudio.streettospace.logic

import kotlin.math.max
import kotlinx.serialization.Serializable

/**
 * Cards of the 35 businesses, found in crates. Enough copies raise the rank, and each rank makes the business
 * earn 1.5 times more for good. They stay in the family, so nothing that was found is ever lost.
 */
object Crates {
    /** Copies in all that each rank needs. */
    val RANKS = listOf(1, 3, 6, 11, 19, 31, 49, 75, 111, 161, 230, 330)
    const val PER_RANK = 1.5

    fun rank(copies: Int): Int = RANKS.count { copies >= it }
    fun rank(e: Empire, business: Int) = rank(e.cards[business])

    class Find(val business: Int, val copies: Int, val ranked: Boolean)

    /** What is inside is fixed by the family's seed and the number of the crate. Opening it at another time changes nothing but the place. */
    fun open(e: Empire, big: Boolean): Pair<Empire, List<Find>> {
        if (big && e.bigCrates <= 0 || !big && e.crates <= 0) return e to emptyList()
        val n = e.opened.toLong()
        val cards = e.cards.toMutableList()
        val picks = LinkedHashMap<Int, Int>()
        for (i in 0 until if (big) 5 else 3) {
            val here = e.place == 0 || chance(e.seed, n, 100L + i) < .6
            val place = if (here) e.place else (chance(e.seed, n, 200L + i) * e.place).toInt()
            val b = place * PER_PLACE + (chance(e.seed, n, 300L + i) * PER_PLACE).toInt()
            val luck = chance(e.seed, n, 400L + i)
            picks[b] = (picks[b] ?: 0) + (if (luck > .95) 5 else if (luck > .75) 2 else 1) * if (big) 2 else 1
        }
        val finds = picks.map { (b, c) ->
            val was = rank(cards[b])
            cards[b] += c
            Find(b, c, rank(cards[b]) > was)
        }
        return e.copy(cards = cards, opened = e.opened + 1, crates = e.crates - if (big) 0 else 1, bigCrates = e.bigCrates - if (big) 1 else 0) to finds
    }
}

/** One power for each place. A press does something at once, then it rests. */
enum class Power(val title: String, val line: String, val rest: Long) {
    FLYERS("Rush now", "Starts a rush", 150_000),
    MARKET("4× money", "Earn 4 times more for 30 seconds", 210_000),
    SHIFT("Fast cash", "Get 5 minutes of money now", 270_000),
    EXPRESS("Half price", "Everything you build costs half for 20 seconds", 330_000),
    DROP("Free crate", "Get a crate of cards", 390_000),
    FLOAT("Super taps", "Taps earn 15 times more for 20 seconds", 300_000),
    NOON("Recharge", "All your other powers are ready again", 600_000),
}

object Powers {
    const val HALF = "Half price"
    const val TAPS = "Super taps"
    fun open(e: Empire, p: Power) = e.landmarks > p.ordinal || e.place == p.ordinal && e.owned(p.ordinal) >= 3
    fun rest(e: Empire, p: Power, now: Long): Long = ((e.powers[p] ?: 0) - now).coerceIn(0, p.rest)

    fun use(e: Empire, p: Power, now: Long): Empire {
        if (!open(e, p) || rest(e, p, now) > 0) return e
        val next = e.copy(powers = e.powers + (p to now + p.rest), counts = e.counts.copy(powers = e.counts.powers + 1))
        return when (p) {
            Power.FLYERS -> Rules.rush(next, now)
            Power.MARKET -> next.copy(boosts = next.boosts + Boost(4.0, now + 30_000, p.title))
            Power.SHIFT -> Rules.pay(next, Rules.minutes(next, 5.0))
            Power.EXPRESS -> next.copy(boosts = next.boosts + Boost(1.0, now + 20_000, HALF))
            Power.DROP -> next.copy(crates = next.crates + 1)
            Power.FLOAT -> next.copy(boosts = next.boosts + Boost(1.0, now + 20_000, TAPS))
            Power.NOON -> next.copy(powers = mapOf(p to now + p.rest))
        }
    }
}

/** Crane opens a shop across the road. Whoever earns the sum first keeps the customers. */
@Serializable
data class Duel(val target: Double, val from: Double, val start: Long, val until: Long)

object Duels {
    const val LENGTH = 60_000L
    fun ready(e: Empire, now: Long) = e.duel == null && e.landmarks > 0 && !e.won && now >= e.duelDue
    /** More than the empire makes by itself, so it takes rushes, taps and powers. Each win makes him try a little harder. */
    fun target(e: Empire) = Rules.rate(e) * (LENGTH / 1000) * (2.4 + minOf(e.counts.duels, 25) * .14)

    fun start(e: Empire, now: Long): Empire = if (!ready(e, now)) e else e.copy(duel = Duel(target(e), e.earned, now, now + LENGTH))
    fun mine(e: Empire, earned: Double = e.earned): Double = e.duel?.let { ((earned - it.from) / it.target).coerceIn(0.0, 1.0) } ?: 0.0
    fun his(e: Empire, now: Long): Double = e.duel?.let { ((now - it.start) / LENGTH.toDouble()).coerceIn(0.0, 1.0) } ?: 0.0

    /** Null while it goes on, then whether you won. */
    fun result(e: Empire, now: Long): Boolean? = if (e.duel == null) null else if (mine(e) >= 1) true else if (now >= e.duel.until) false else null

    fun finish(e: Empire, now: Long): Empire {
        val won = result(e, now) ?: return e
        val next = e.copy(duel = null, duelDue = now + 270_000 + (chance(e.seed, now, 91) * 90_000).toLong())
        return if (won) next.copy(bigCrates = next.bigCrates + 1, counts = next.counts.copy(duels = next.counts.duels + 1)) else next.copy(crates = next.crates + 1)
    }
}

enum class Errand(val line: String) {
    TAPS("Tap %d times"),
    LEVELS("Buy %d levels"),
    GOLD("Catch %d gold customers"),
    DOUBLES("Reach %d ×2 levels"),
    RUSHES("Start %d rushes"),
    POWERS("Use %d powers"),
}

/** Small jobs without end, beside the big goal. Each takes a minute or three and pays a crate. */
@Serializable
data class Quest(val kind: Errand, val need: Int, val from: Long)

object Quests {
    private val START = listOf(Errand.LEVELS, Errand.RUSHES, Errand.GOLD)

    fun count(e: Empire, k: Errand): Long = when (k) {
        Errand.TAPS -> e.counts.taps
        Errand.LEVELS -> e.counts.levels
        Errand.GOLD -> e.counts.gold.toLong()
        Errand.DOUBLES -> e.counts.doubles.toLong()
        Errand.RUSHES -> e.counts.rushes.toLong()
        Errand.POWERS -> e.counts.powers.toLong()
    }

    /** The next job is never the same kind as the last. */
    fun next(e: Empire): Empire {
        val fits = Errand.entries.filter { it != e.quest?.kind && (it != Errand.POWERS || Powers.open(e, Power.FLYERS)) }
        // The first ones teach: buy, rush, catch.
        val k = START.getOrNull(e.quests) ?: fits[(chance(e.seed, e.quests.toLong(), 81) * fits.size).toInt()]
        val need = if (e.quests < START.size) listOf(8, 1, 6)[e.quests] else when (k) { Errand.TAPS -> 60; Errand.LEVELS -> 15 + 5 * minOf(e.place, 5); Errand.GOLD -> 12; Errand.DOUBLES -> 2; Errand.RUSHES -> 2; Errand.POWERS -> 2 }
        return e.copy(quest = Quest(k, need, count(e, k)))
    }
    fun now(e: Empire): Int = e.quest?.let { (count(e, it.kind) - it.from).coerceIn(0, it.need.toLong()).toInt() } ?: 0
    fun done(e: Empire) = e.quest != null && now(e) >= e.quest.need
    fun claim(e: Empire): Empire = if (!done(e)) e else next(Rules.pay(e, Rules.minutes(e, 1.0)).copy(crates = e.crates + 1, quests = e.quests + 1))
}

/** Golden customers run through the place during a rush. Each one in a row is worth more, a bill breaks the row. */
object Gold {
    const val MOST = 20
    /** A bag of money over a shop, between two rushes. */
    fun bag(e: Empire): Double = max(3.0, Rules.rate(e) * 6)
    fun worth(e: Empire, row: Int): Double = max(1.0, Rules.rate(e) * 1.6) * (1 + minOf(row, MOST) * .15)
    fun take(e: Empire, row: Int): Empire = Rules.pay(e, worth(e, row)).copy(counts = e.counts.copy(gold = e.counts.gold + 1, bestRow = max(e.counts.bestRow, row + 1)))
}
