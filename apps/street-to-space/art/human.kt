import com.inkfernstudio.streettospace.logic.*
// An ordinary player: looks around, buys something every few seconds, taps now and then, answers most knocks, ignores half of the extras.
fun main(a: Array<String>) {
    var now = 1_000_000_000L; var e = Empire.new(now, 42); val t0 = now; var active = 0L
    var lastNew = 0L; val gaps = ArrayList<Triple<Long, Long, String>>(); var place = 0; var duels = 0; var fights = 0; var minute = ArrayList<String>()
    fun d(ms: Long) = Format.time(ms)
    fun mark(what: String) { val g = active - lastNew; gaps += Triple(active, g, what); lastNew = active }
    val sessions = listOf(40, 12, 10, 15, 8, 20, 10, 10, 12, 15, 8, 20, 10, 10, 12, 15, 8, 20, 40, 12, 10, 15, 8, 20, 10, 10, 12, 15, 8, 20, 10, 10, 12, 15, 8, 20); val breaks = listOf(180, 240, 600, 120, 300, 660)
    for ((s, len) in sessions.withIndex()) {
        var idle = 0; var beats = 0
        for (sec in 0 until len * 60) {
            now += 1000; active += 1000; e = Rules.advance(e, now)
            if (sec % 60 < 25) repeat(3) { e = Rules.tap(e, now) }
            // About one rush in 80 seconds, with 14 of the golden customers caught
            if (sec % 80 == 40) { e = Rules.rush(e, now); repeat(14) { r -> e = Gold.take(e, r) } }
            if (sec % 15 == 0) { for (p in Power.entries) if (Powers.open(e, p) && Powers.rest(e, p, now) == 0L && (sec / 15) % 2 == 0) { e = Powers.use(e, p, now); if (p == Power.FLYERS) repeat(14) { r -> e = Gold.take(e, r) }; beats++; mark("power"); break } }
            if (e.quest == null) e = Quests.next(e); if (sec % 10 == 0 && Quests.done(e)) { e = Quests.claim(e); beats++; mark("job") }
            if (sec % 20 == 0 && Duels.ready(e, now)) e = Duels.start(e, now)
            Duels.result(e, now)?.let { w -> e = Duels.finish(e, now); beats++; duels += if (w) 1 else 0; fights++; mark("duel") }
            if (sec % 10 == 5) { if (e.bigCrates > 0) { e = Crates.open(e, true).first; beats++; mark("crate") } else if (e.crates > 0) { e = Crates.open(e, false).first; beats++; mark("crate") } }
            if (sec % 200 == 150) e = Rules.parcel(e)
            e = Cards.knock(e, now); if (e.card != null && sec % 20 == 0) e = Cards.answer(e, sec % 40 == 0, now)
            if (sec % 4 != 0) continue
            while (Goals.done(e)) { e = Goals.claim(e); mark("goal") ; beats++ }
            var did = false
            for (i in Ideas.all) if (!did && Rules.ideaOpen(e, i) && Rules.ideaCost(e, i) < e.money) { e = Rules.think(e, i); mark("idea ${i.name}"); did = true; beats++ }
            if (!did && e.home + 1 < 8 && Catalog.homeCost(e.home + 1) < e.money * .6 && e.landmarks > 0) { e = Rules.moveHome(e); mark("home"); did = true; beats++ }
            if (!did && Deals.ready(e) && Catalog.places[e.landmarks].price * .85 < e.money) { e = Deals.start(e, now); e.deal?.let { q -> e = Deals.answer(e, Move.entries.first { it.suits == q.mood }, now) }; e = Deals.shake(e); if (e.deal != null) e = Deals.leave(e) else { mark("LANDMARK $place"); println("place ${++place} after active ${d(active)}, real ${d(now - t0)}, session ${s + 1}"); did = true; beats++ } }
            if (!did) { val open = (0 until 35).filter { Rules.open(e, it) }
                val nw = open.firstOrNull { e.levels[it] == 0 && Rules.cost(e, it, 1) <= e.money }
                if (nw != null) { e = Rules.buy(e, nw, 1); mark("opened ${Catalog.businesses[nw].name}"); did = true; beats++ }
                else { val m = open.firstOrNull { e.levels[it] >= 15 && it !in e.managers && Rules.managerCost(e, it) < e.money * .6 }
                    if (m != null) { e = Rules.hire(e, m, Skill.SELLER); mark("manager"); did = true; beats++ }
                    else { val saving = open.firstOrNull { e.levels[it] == 0 && Rules.cost(e, it, 1) < Rules.rate(e) * 60 }
                        val b = if (saving != null) null else open.filter { Rules.cost(e, it, 1) <= e.money }.maxByOrNull { Rules.rateOf(e, it) / e.levels[it].coerceAtLeast(1) / Rules.cost(e, it, 1) }
                        if (b != null) { val was = e.levels[b]; e = Rules.buy(e, b, minOf(Rules.most(e, b), stepAfter(was) - was)); if (steps(e.levels[b]) > steps(was)) { mark("x2 ${Catalog.businesses[b].name}"); beats++ }; did = true } } } }
            if (!did) idle += 4
        }
        println("session ${s + 1}: $len min, new things $beats, nothing to do ${idle * 100 / (len * 60)}% of the time, in ${Catalog.places[e.place].name}, owned ${e.owned(e.place)}, longest wait ${d(gaps.filter { it.first > active - len * 60000L }.maxOfOrNull { it.second } ?: 0)}")
        now += breaks[s % 6] * 60_000L; e = Rules.comeBack(e, now).empire
    }
    println("duels won $duels of $fights, crates ${e.opened}, best rank ${(0 until 35).maxOf { Crates.rank(e, it) }}")
    println("longest waits in the first 40 min: " + gaps.filter { it.first < 2_400_000 }.sortedByDescending { it.second }.take(8).sortedBy { it.first }.joinToString { "${d(it.second)} until ${it.third} at ${d(it.first)}" })
}
