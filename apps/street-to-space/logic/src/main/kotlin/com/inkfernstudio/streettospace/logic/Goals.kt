package com.inkfernstudio.streettospace.logic

/** One clear thing to do next. [now] and [need] fill the bar. */
class Goal(val text: String, val need: Double, val place: Int = 0, val now: (Empire) -> Double)

object Goals {
    private fun level(b: Int, n: Int) = Goal(if (n == 1) "Open the ${Catalog.businesses[b].name}" else "${Catalog.businesses[b].name}: level $n", n.toDouble(), b / PER_PLACE) { e -> e.levels[b].toDouble() }
    private fun count(text: String, n: Int, f: (Empire) -> Number) = Goal(text, n.toDouble()) { f(it).toDouble() }
    private fun name(p: Int) = Catalog.places[p].landmark.let { if (it.startsWith("The ")) it.lower() else "the $it" }
    private fun landmark(p: Int) = Goal("Buy ${name(p)}", p + 1.0, p) { it.landmarks.toDouble() }

    val all: List<Goal> = buildList {
        add(count("Tap the street 10 times", 10) { it.counts.taps })
        add(level(0, 5))
        add(level(0, 10))
        add(count("Buy your first upgrade", 1) { it.ideas.size.coerceAtLeast(if (it.generation > 1) 1 else 0) })
        add(level(1, 1))
        add(count("Fill the rush bar", 1) { it.counts.rushes })
        add(level(1, 10))
        add(count("Hire a manager", 1) { it.managers.size })
        add(level(2, 5))
        add(count("Talk to a visitor", 1) { it.counts.cards })
        add(level(3, 1))
        add(level(0, 50))
        add(level(4, 1))
        add(landmark(0))
        add(level(5, 10))
        add(count("Move out of the tent", 1) { it.home })
        add(count("Catch 3 parcels", 3) { it.counts.parcels })
        add(level(7, 10))
        add(count("Buy a stock", 1) { it.counts.trades })
        add(level(9, 1))
        add(count("Buy 12 upgrades", 12) { it.ideas.size })
        add(landmark(1))
        add(level(10, 10))
        add(count("Buy a treasure", 1) { it.treasures.size })
        add(count("Hire 8 managers", 8) { it.managers.size })
        add(level(14, 10))
        add(landmark(2))
        add(count("Pass it on to an heir", 2) { it.generation })
        for (p in 3 until PLACES) {
            val b = p * PER_PLACE
            add(level(b, 10))
            add(level(b + 2, 10))
            add(level(b + 4, 1))
            add(landmark(p))
        }
    }

    /** An heir starts far behind the family's next goal. Until they get there, the way leads through each landmark. */
    fun current(e: Empire): Goal? {
        val goal = all.getOrNull(e.goal) ?: return null
        return if (goal.place <= e.place) goal else Goal("On the way: buy ${name(e.place)}", PER_PLACE + 1.0, e.place) { it.owned(it.place).toDouble() }
    }
    fun done(e: Empire): Boolean = current(e)?.let { it.now(e) >= it.need } ?: false
    fun reward(e: Empire): Double = if (e.goal == 0) 15.0 else Rules.minutes(e, 2.0)
    fun claim(e: Empire): Empire = if (!done(e)) e else Rules.pay(e, reward(e)).copy(goal = e.goal + 1, crates = e.crates + 1)
}

class Award(val id: Int, val name: String, val line: String, val done: (Empire) -> Boolean)

object Awards {
    val all: List<Award> = buildList {
        fun put(name: String, line: String, done: (Empire) -> Boolean) = add(Award(size, name, line, done))
        put("First coin", "Serve a customer") { it.counts.taps >= 1 }
        put("Busy hands", "Tap 1,000 times") { it.counts.taps >= 1_000 }
        put("Golden thumbs", "Tap 10,000 times") { it.counts.taps >= 10_000 }
        put("Up a step", "Buy 100 levels") { it.counts.levels >= 100 }
        put("Up the stairs", "Buy 1,000 levels") { it.counts.levels >= 1_000 }
        put("Up the tower", "Buy 5,000 levels") { it.counts.levels >= 5_000 }
        put("Up and away", "Buy 20,000 levels") { it.counts.levels >= 20_000 }
        for (p in Catalog.places) put(p.name, "Buy ${p.landmark.let { if (it.startsWith("The ")) it.lower() else "the $it" }}") { e -> e.landmarks > p.id || e.family.any { it.place > p.id } }
        put("A thousand", "Earn 1,000 in all") { it.total >= 1e3 }
        put("A million", "Earn a million in all") { it.total >= 1e6 }
        put("A billion", "Earn a billion in all") { it.total >= 1e9 }
        put("A trillion", "Earn a trillion in all") { it.total >= 1e12 }
        put("Too many zeros", "Earn 1 with 18 zeros") { it.total >= 1e18 }
        put("Far too many zeros", "Earn 1 with 27 zeros") { it.total >= 1e27 }
        put("Out of zeros", "Earn 1 with 36 zeros") { it.total >= 1e36 }
        put("Half a hundred", "Bring one business to level 50") { e -> e.levels.any { it >= 50 } }
        put("Landmark business", "Bring one business to level 200") { e -> e.levels.any { it >= 200 } }
        put("Legend", "Bring one business to level 500") { e -> e.levels.any { it >= 500 } }
        put("Good door", "Talk to 10 visitors") { it.counts.cards >= 10 }
        put("Open house", "Talk to 100 visitors") { it.counts.cards >= 100 }
        put("Heart of gold", "Be adored") { it.counts.kindest >= 35 }
        put("Heart of coal", "Be dreaded") { it.counts.coldest <= -35 }
        put("Fair price", "Buy a landmark for 30% less") { it.counts.bestDeal <= .70 }
        put("Silver tongue", "Buy a landmark for half price") { it.counts.bestDeal <= .53 }
        put("Good catch", "Catch 10 parcels") { it.counts.parcels >= 10 }
        put("Post office", "Catch 200 parcels") { it.counts.parcels >= 200 }
        put("Rush hour", "Start 25 rushes") { it.counts.rushes >= 25 }
        put("Full speed", "Start 250 rushes") { it.counts.rushes >= 250 }
        put("Buy low", "Trade stocks 10 times") { it.counts.trades >= 10 }
        put("Sell high", "Make a profit on stocks") { it.counts.shareProfit > 0 }
        put("A roof", "Move out of the tent") { it.home >= 1 }
        put("Castle in the air", "Live in the palace in the sky") { it.home >= 7 }
        put("Collector", "Own 5 treasures") { it.treasures.size >= 5 }
        put("Museum", "Own every treasure") { it.treasures.size >= Catalog.treasures.size }
        put("Good boss", "Have 20 managers at once") { it.managers.size >= 20 }
        put("Good head", "Have 40 upgrades at once") { it.ideas.size >= 40 }
        put("Slept well", "Stay away for 8 hours") { it.counts.longestAway >= 8 * 3_600_000L }
        put("In the family", "Hand over to an heir") { it.generation >= 2 }
        put("Old family", "Reach generation 5") { it.generation >= 5 }
        put("Dynasty", "Reach generation 15") { it.generation >= 15 }
    }

    /** Awards that have just been earned. */
    fun fresh(e: Empire): List<Award> = all.filter { it.id !in e.awards && it.done(e) }
}

object Format {
    private val short = listOf("", "K", "M", "B", "T", "Qa", "Qi", "Sx", "Sp", "Oc", "No", "Dc", "Ud", "Dd", "Td", "Qd", "Qn", "Sd", "St", "Od", "Nd", "Vg")
    private val long = listOf(
        "", "thousand", "million", "billion", "trillion", "quadrillion", "quintillion", "sextillion", "septillion", "octillion", "nonillion", "decillion", "undecillion",
        "duodecillion", "tredecillion", "quattuordecillion", "quindecillion", "sexdecillion", "septendecillion", "octodecillion", "novemdecillion", "vigintillion",
    )

    /** 1234 is 1,234 and 12,345,678 is 12.3M, or 12.3 million in words. */
    fun money(v: Double, words: Boolean = false): String {
        if (v.isNaN()) return "0"
        if (v < 0) return "-" + money(-v, words)
        if (v < 100 && v != kotlin.math.floor(v) && v < 10) return (kotlin.math.floor(v * 10) / 10).toString()
        if (v < 100_000 && (!words || v < 1e6)) return v.toLong().toString().reversed().chunked(3).joinToString(",").reversed()
        var x = v
        var i = 0
        while (x >= 1000 && i < short.lastIndex) { x /= 1000; i++ }
        if (x >= 1000) return "%.2e".format(java.util.Locale.ROOT, v).replace("e+", "e")
        val d = if (x >= 100) 0 else if (x >= 10) 1 else 2
        val p = Math.pow(10.0, d.toDouble())
        val n = "%.${d}f".format(java.util.Locale.ROOT, kotlin.math.floor(x * p + 1e-9) / p)
        // Two letters get a small gap: 116Oc would read like 1160c.
        return if (words) "$n ${long[i]}" else if (short[i].length > 1) "$n\u00A0${short[i]}" else n + short[i]
    }

    fun time(ms: Long): String {
        val s = ms / 1000
        return when {
            s < 60 -> "${s}s"
            s < 3600 -> "${s / 60}m ${(s % 60).toString().padStart(2, '0')}s"
            s < 86_400 -> "${s / 3600}h ${s % 3600 / 60}m"
            else -> "${s / 86_400}d ${s % 86_400 / 3600}h"
        }
    }
}
