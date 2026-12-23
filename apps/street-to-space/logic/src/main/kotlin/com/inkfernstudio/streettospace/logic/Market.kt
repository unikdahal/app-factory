package com.inkfernstudio.streettospace.logic

import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.min

class Company(val name: String, val line: String, val wild: Double)

val COMPANIES = listOf(
    Company("Gull & Sons", "Ferries and fish", .7),
    Company("Moss Paper", "Notebooks, napkins, news", .85),
    Company("Bright Kettle", "Things that boil", 1.0),
    Company("Hoop Motors", "Fast, mostly", 1.25),
    Company("Zed Labs", "Nobody knows", 1.6),
)

/** Invented companies. A price depends only on the family's seed and the time, so it goes on while the app is closed. */
object Market {
    const val TICK = 10_000L

    /** No more than this many minutes of earnings may be in one company, so skill helps but never replaces the empire. */
    const val STAKE_MINUTES = 12.0

    private fun wave(seed: Long, company: Int, layer: Int, x: Double): Double {
        val i = floor(x)
        val f = x - i
        val s = f * f * (3 - 2 * f)
        fun at(n: Double) = chance(seed, company.toLong(), layer.toLong(), n.toLong()) * 2 - 1
        return at(i) * (1 - s) + at(i + 1) * s
    }

    fun price(e: Empire, company: Int, time: Long): Double {
        val t = (time / TICK * TICK) / 60_000.0
        val w = wave(e.seed, company, 1, t / 170) * .5 + wave(e.seed, company, 2, t / 31) * .32 + wave(e.seed, company, 3, t / 6.5) * .13 + wave(e.seed, company, 4, t / 1.4) * .035
        return 100 * exp(w * COMPANIES[company].wild)
    }

    fun limit(e: Empire): Double = Rules.minutes(e, STAKE_MINUTES)
    fun worth(e: Empire, company: Int, time: Long) = e.shares[company].units * price(e, company, time)
    fun room(e: Empire, company: Int): Double = min(e.money, (limit(e) - e.shares[company].paid).coerceAtLeast(0.0))

    fun buy(e: Empire, company: Int, amount: Double, time: Long): Empire {
        val a = min(amount, room(e, company))
        if (a <= 0) return e
        val h = e.shares[company]
        return e.copy(
            money = e.money - a, counts = e.counts.copy(trades = e.counts.trades + 1),
            shares = e.shares.toMutableList().also { it[company] = Holding(h.units + a / price(e, company, time), h.paid + a) },
        )
    }

    fun sell(e: Empire, company: Int, time: Long): Empire {
        val h = e.shares[company]
        if (h.units <= 0) return e
        val got = h.units * price(e, company, time)
        val profit = got - h.paid
        val next = e.copy(
            money = e.money + got, shares = e.shares.toMutableList().also { it[company] = Holding() },
            counts = e.counts.copy(shareProfit = e.counts.shareProfit + profit),
        )
        return if (profit > 0) next.copy(earned = next.earned + profit, total = next.total + profit).work(Task.PROFIT, 1) else next
    }
}

enum class Task(val need: Int, val line: String) {
    TAPS(150, "Serve 150 customers by tapping"),
    LEVELS(60, "Buy 60 levels"),
    RUSH(3, "Start a rush 3 times"),
    PARCELS(2, "Catch 2 parcels"),
    CARDS(3, "Answer 3 knocks at the door"),
    PROFIT(1, "Sell shares at a profit"),
}

/** The morning paper: one business that does well all day, a word about shares, and three small jobs. */
object Paper {
    fun boom(e: Empire, day: Long): Int {
        if (day < 0) return -1
        return (chance(e.seed, day, 11) * PER_PLACE).toInt() + PER_PLACE * e.place
    }

    fun tasks(e: Empire, day: Long): List<Task> = Task.entries.sortedBy { chance(e.seed, day, 20L + it.ordinal) }.take(3)

    /** Which company the paper talks about, and whether it says up. It is right four times out of five. */
    fun tip(e: Empire, time: Long): Pair<Int, Boolean> {
        val hour = time / 3_600_000
        val c = (chance(e.seed, hour, 31) * COMPANIES.size).toInt()
        val up = Market.price(e, c, (hour + 1) * 3_600_000) > Market.price(e, c, hour * 3_600_000)
        return c to (up xor (chance(e.seed, hour, 32) < .2))
    }

    fun newDay(e: Empire, day: Long): Empire = if (day <= e.day.number) e else e.copy(day = Day(day))

    const val JOB_MINUTES = 15.0
    fun claim(e: Empire, slot: Int): Empire {
        val task = tasks(e, e.day.number)[slot]
        if (e.day.claimed[slot] || e.day.done[slot] < task.need) return e
        val claimed = e.day.claimed.toMutableList().also { it[slot] = true }
        val all = claimed.all { it }
        return Rules.pay(e, Rules.minutes(e, if (all) JOB_MINUTES + 60 else JOB_MINUTES)).copy(day = e.day.copy(claimed = claimed), bigCrates = e.bigCrates + if (all) 1 else 0)
    }

    private val openings = listOf("%s opens at dawn, queue goes round the block", "Everybody wants a piece of %s", "Talk of the town: %s", "%s: is there anything it can't do?", "Crowds outside %s again")
    fun headline(e: Empire, day: Long): String {
        val b = boom(e, day).coerceAtLeast(0)
        return openings[(chance(e.seed, day, 41) * openings.size).toInt()].format(Catalog.businesses[b].name)
    }

    private val small = listOf(
        "Lost: one umbrella, sentimental value", "Goose blocks high road, refuses to comment", "Choir seeks tenor, any tenor", "Cloud shaped like a boot seen over the hills",
        "Local man finishes crossword", "Pigeon elected, again", "Weather: yes", "Twins open rival bakeries, share an oven", "Statue moved slightly to the left", "Record marrow stolen, returned, eaten",
    )
    fun oddments(e: Empire, day: Long) = small.sortedBy { chance(e.seed, day, it.hashCode().toLong()) }.take(2)
}

/** Counts work towards today's jobs. */
internal fun Empire.work(task: Task, count: Int): Empire {
    if (day.number < 0) return this
    val i = Paper.tasks(this, day.number).indexOf(task)
    if (i < 0 || day.done[i] >= task.need) return this
    return copy(day = day.copy(done = day.done.toMutableList().also { it[i] = (it[i] + count).coerceAtMost(task.need) }))
}
