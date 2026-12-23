import com.inkfernstudio.streettospace.logic.*
// A player who plays greedily: sessions of 8 minutes, breaks that grow.
fun main(a: Array<String>) {
    var now = 1_000_000_000L
    var e = Empire.new(now, 42)
    var active = 0L; val t0 = now
    var marks = 0; var opened=-1
    val breaks = longArrayOf(30,60,120,180,60,480)
    var s = 0
    fun d(ms: Long) = Format.time(ms)
    while (s < 700 && !(e.won && e.generation>3)) {
        val len = if (s == 0) 30*60 else 8 * 60
        var heat=0
        for (sec in 0 until len) {
            now += 1000; active += 1000
            e = Rules.advance(e, now)
            repeat(3) { e = Rules.tap(e, now) }; heat++
            if (heat>=30) { e = Rules.rush(e, now); heat=-20 }
            if (sec % 90 == 0) e = Rules.parcel(e)
            e = Cards.knock(e, now); if (e.card != null) e = Cards.answer(e, true, now)
            while (Goals.done(e)) e = Goals.claim(e)
            Awards.fresh(e).forEach { w -> e = e.copy(awards = e.awards + w.id) }
            // cheapest first with payback
            for (k in 0 until 40) {
                val before = e
                for (i in Ideas.all) if (Rules.ideaOpen(e, i) && Rules.ideaCost(e, i) < e.money) e = Rules.think(e, i)
                e = Rules.moveHome(e)
                for (t in 0 until 14) if (Catalog.treasureCost(t) < e.money * .3) e = Rules.treasure(e, t)
                var best = -1; var bs = 0.0
                for (b in 0 until 35) if (Rules.open(e, b)) {
                    if (e.levels[b] >= 15 && b !in e.managers && Rules.managerCost(e, b) < e.money*.5) e = Rules.hire(e, b, Skill.SELLER)
                    val c = Rules.cost(e, b, 1)
                    if (c <= e.money) { val g = Rules.rateOf(e.copy(levels = e.levels.toMutableList().also { it[b]++ }), b) - Rules.rateOf(e, b); val v = g / c * (if (e.levels[b]==0) 1e9 else 1.0); if (v > bs) { bs = v; best = b } }
                }
                if (Deals.ready(e) && Catalog.places[e.landmarks].price*.8 <= e.money) { e = Deals.start(e, now); repeat(2) { e.deal?.let { q -> e = Deals.answer(e, Move.entries.first { it.suits == q.mood }, now) } }; e = Deals.shake(e); if(e.deal!=null) e=Deals.leave(e) }
                else if (Deals.ready(e) && Catalog.places[e.landmarks].price < Rules.rate(e)*900) break
                if (best >= 0) e = Rules.buy(e, best, 1)
                if (e === before) break
            }
            if (e.landmarks != marks) { marks = e.landmarks; println("gen ${e.generation} place ${marks} at real ${d(now - t0)} active ${d(active)} rate ${Format.money(Rules.rate(e))} earned ${Format.money(e.earned)} stars ${Rules.starsFor(e.earned)} levels ${e.levels.max()}") }
        }
        // hand over if it at least 1.5x the stars or stuck
        val st = Rules.starsFor(e.earned)
        if (Rules.mayHandOver(e) && !e.won && st >= maxOf(20, (e.stars * 1.2).toInt())) {
            println("== hand over gen ${e.generation} real ${d(now - t0)} active ${d(active)} place ${e.landmarks} stars +$st had ${e.stars}")
            e = Rules.handOver(e, 0, now); 
            var go = true
            while (go) { go = false; for (p in listOf(Perk.BLOOD, Perk.START, Perk.HANDS, Perk.SLEEP, Perk.BULK, Perk.THINK)) { val n = Rules.learn(e, p); if (n !== e) { e = n; go = true } } }
            marks = 0
        }
        now += breaks[s % breaks.size] * 60_000; s++
        e = Rules.comeBack(e, now).empire
    }
    println("end gen ${e.generation} place ${e.landmarks} real ${d(now - t0)} active ${d(active)} levels ${e.levels}")
}
