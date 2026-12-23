package com.inkfernstudio.streettospace.logic

import dev.factory.core.JsonStore
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class EmpireTest {
    private val t0 = 1_800_000_000_000L
    private val new = Empire.new(t0, 7)
    private fun rich(money: Double = 1e60, place: Int = 0) = new.copy(money = money, landmarks = place)
    private fun Empire.with(vararg levels: Pair<Int, Int>) = copy(levels = this.levels.toMutableList().also { l -> levels.forEach { (b, n) -> l[b] = n } })

    @Test fun `a new family has nothing and can buy the cart after a few taps`() {
        assertEquals(0.0, Rules.rate(new), 0.0)
        var e = new
        repeat(5) { e = Rules.tap(e, t0) }
        e = Rules.buy(e, 0, 1)
        assertEquals(1, e.levels[0])
        assertTrue(Rules.rate(e) > 0)
    }

    @Test fun `buying needs the money, a positive count and an open business`() {
        assertSame(new, Rules.buy(new, 0, 1))
        val r = rich()
        assertSame(r, Rules.buy(r, 0, 0))
        assertSame(r, Rules.buy(r, 0, -3))
        assertSame(r, Rules.buy(r, 1, 1))
        assertSame(r, Rules.buy(r, 5, 1))
        assertEquals(3, Rules.buy(r, 0, 3).levels[0])
    }

    @Test fun `ten levels at once cost the same as one by one`() {
        var one = rich(1e9)
        repeat(10) { one = Rules.buy(one, 0, 1) }
        assertEquals(one.money, Rules.buy(rich(1e9), 0, 10).money, 1e-3)
    }

    @Test fun `most is the largest count that can be paid`() {
        for (money in listOf(0.0, 4.9, 5.0, 5.1, 123.0, 1e6, 1e12)) {
            val e = rich(money)
            val n = Rules.most(e, 0)
            assertTrue(n == 0 || Rules.cost(e, 0, n) <= money)
            assertTrue(Rules.cost(e, 0, n + 1) > money || n == 1000)
        }
    }

    @Test fun `earnings double at 10, 25, 50 and then every 50`() {
        assertEquals(listOf(0, 0, 1, 2, 3, 3, 4, 5), listOf(0, 9, 10, 25, 50, 99, 100, 150).map(::steps))
        for (l in 0..400) {
            assertTrue(stepBefore(l) <= l && l < stepAfter(l))
            assertEquals(steps(l) + 1, steps(stepAfter(l)))
        }
    }

    @Test fun `time pays, a boost only until it ends, and a clock set back pays nothing`() {
        val e = new.with(0 to 10)
        val r = Rules.rate(e)
        assertEquals(r * 10, Rules.advance(e, t0 + 10_000).money, 1e-6)
        val b = e.copy(boosts = listOf(Boost(3.0, t0 + 4_000, "x")))
        val after = Rules.advance(b, t0 + 10_000)
        assertEquals(r * (3 * 4 + 6), after.money, 1e-6)
        assertTrue(after.boosts.isEmpty())
        val back = Rules.advance(e, t0 - 5_000)
        assertEquals(0.0, back.money, 0.0)
        assertEquals(t0 - 5_000, back.clock)
    }

    @Test fun `many small steps give the same as one large step`() {
        val e = new.with(0 to 30, 1 to 12).copy(boosts = listOf(Boost(2.0, t0 + 3_333, "a"), Boost(3.0, t0 + 7_777, "b")))
        var s = e
        for (ms in 100L..10_000L step 100) s = Rules.advance(s, t0 + ms)
        assertEquals(Rules.advance(e, t0 + 10_000).money, s.money, 1e-6)
    }

    @Test fun `away time is paid up to the hours of the home`() {
        val e = new.with(0 to 10)
        val hour = 3_600_000L
        assertEquals(Rules.rate(e) * 3600, Rules.comeBack(e, t0 + hour).earned, 1e-3)
        val long = Rules.comeBack(e, t0 + 100 * hour)
        assertEquals(2 * hour, long.counted)
        assertEquals(Rules.rate(e) * 7200, long.earned, 1e-3)
        assertEquals(0.0, Rules.comeBack(e, t0 + 5_000).earned, 0.0)
        assertEquals(0.0, Rules.comeBack(e, t0 - hour).earned, 0.0)
    }

    @Test fun `a night owl earns more only while away`() {
        val e = rich().with(0 to 20)
        val owl = Rules.hire(e, 0, Skill.NIGHT)
        assertEquals(Rules.rate(e), Rules.rate(owl), 1e-9)
        assertEquals(Rules.rate(e) * 4, Rules.rate(owl, away = true), 1e-6)
        assertEquals(Rules.rate(e) * 2, Rules.rate(Rules.hire(e, 0, Skill.SELLER)), 1e-6)
        assertSame(new, Rules.hire(new, 0, Skill.SELLER))
    }

    @Test fun `ideas have different numbers, open in order and work`() {
        assertEquals(91, Ideas.all.size)
        assertEquals((0 until 91).toList(), Ideas.all.map { it.id })
        val e = rich().with(0 to 50)
        val (first, second) = Ideas.all
        assertFalse(Rules.ideaOpen(e, second))
        val one = Rules.think(e, first)
        assertEquals(Rules.rate(e) * 3, Rules.rate(one), 1e-6)
        assertEquals(Rules.rate(e) * 9, Rules.rate(Rules.think(one, second)), 1e-6)
        assertSame(one, Rules.think(one, first))
        assertTrue(Ideas.all.map { it.name }.toSet().size == 91)
    }

    @Test fun `rush does not stack with itself`() {
        val e = Rules.rush(new, t0)
        assertSame(e, Rules.rush(e, t0 + 1000))
        assertEquals(3.0, Rules.boost(e, t0 + 1000), 0.0)
        assertEquals(1.0, Rules.boost(e, t0 + 60_000), 0.0)
    }

    @Test fun `a deal needs all five businesses, and the right answer lowers the price`() {
        assertSame(new, Deals.start(new, t0))
        var e = Deals.start(rich().with(0 to 1, 1 to 1, 2 to 1, 3 to 1, 4 to 1), t0)
        while (!e.deal!!.done) e = Deals.answer(e, Move.entries.first { it.suits == e.deal!!.mood }, t0)
        assertEquals(Math.pow(.88, 6.0), e.deal!!.part, 1e-9)
        assertSame(e, Deals.answer(e, Move.WALK, t0))
        val done = Deals.shake(e)
        assertEquals(1, done.landmarks)
        assertNull(done.deal)
        assertEquals(e.money - e.deal!!.price, done.money, e.money * 1e-9)
    }

    @Test fun `three wrong answers send the owner away for a while`() {
        var e = Deals.start(rich().with(0 to 1, 1 to 1, 2 to 1, 3 to 1, 4 to 1), t0)
        repeat(3) { e = Deals.answer(e, Move.entries.first { it.suits != e.deal!!.mood }, t0) }
        assertNull(e.deal)
        assertNull(Deals.start(e, t0 + 1000).deal)
        assertNotNull(Deals.start(e, t0 + Deal.REST).deal)
        val poor = Deals.start(e, t0 + Deal.REST).copy(money = 1.0)
        assertSame(poor, Deals.shake(poor))
    }

    @Test fun `every mood is spoken by every kind of line`() {
        assertEquals(Mood.entries.toSet(), Deal.LINES.keys)
        assertEquals(Mood.entries.toSet(), Move.entries.map { it.suits }.toSet())
        val moods = (0L until 200).map { Deal(0, it).mood }.toSet()
        assertEquals(4, moods.size)
    }

    @Test fun `knocks come when due, never take more than there is, and old choices return`() {
        val e = rich(100.0).with(0 to 5).copy(cardDue = t0)
        val k = Cards.knock(e, t0)
        assertNotNull(k.card)
        assertSame(k, Cards.knock(k, t0))
        val lend = Cards.answer(e.copy(card = 0), true, t0)
        assertTrue(lend.money in 0.0..100.0)
        assertEquals(3, lend.name)
        assertEquals(100, lend.later.single().card)
        val again = Cards.knock(lend, t0 + 900_000)
        assertEquals(100, again.card)
        assertTrue(again.later.isEmpty())
    }

    @Test fun `cards are complete`() {
        assertEquals(Cards.all.size, Cards.all.map { it.id }.toSet().size)
        for (c in Cards.all) {
            assertTrue(c.who in PEOPLE.indices)
            for (o in listOf(c.a, c.b)) if (o.then >= 0) assertTrue(Cards.of(o.then)!!.sequel)
        }
        val asked = Cards.all.flatMap { listOf(it.a.then, it.b.then) }.filter { it >= 0 }.toSet()
        assertEquals(asked, Cards.all.filter { it.sequel }.map { it.id }.toSet())
    }

    @Test fun `no card repeats before all that fit were seen`() {
        var e = rich(place = 6).with(0 to 5)
        val seen = mutableListOf<Int>()
        var now = t0
        repeat(34) {
            now += 400_000
            e = Cards.knock(e.copy(later = emptyList()), now)
            seen += e.card!!
            e = Cards.answer(e, it % 2 == 0, now)
        }
        assertEquals(34, seen.toSet().size)
        assertTrue(e.name in -50..50)
    }

    @Test fun `share prices are the same every time, move, and stay sane`() {
        for (c in COMPANIES.indices) {
            val p = (0 until 5000).map { Market.price(new, c, t0 + it * 60_000L) }
            assertEquals(p, (0 until 5000).map { Market.price(new, c, t0 + it * 60_000L) })
            assertTrue(p.all { it in 10.0..900.0 })
            assertTrue(p.max() / p.min() > 1.4)
        }
    }

    @Test fun `shares can be bought up to the limit and sold`() {
        val e = rich(1e9).with(0 to 10)
        val b = Market.buy(e, 2, 1e9, t0)
        assertEquals(Market.limit(e), b.shares[2].paid, 1e-6)
        assertSame(b, Market.buy(b, 2, 5.0, t0))
        val s = Market.sell(b, 2, t0)
        assertEquals(e.money, s.money, 1e-3)
        assertSame(e, Market.sell(e, 1, t0))
    }

    @Test fun `the paper has three jobs, counts them once and pays once`() {
        var e = Paper.newDay(new.with(0 to 5), 20_000)
        assertSame(e, Paper.newDay(e, 20_000))
        assertSame(e, Paper.newDay(e, 19_999))
        val jobs = Paper.tasks(e, 20_000)
        assertEquals(3, jobs.toSet().size)
        assertSame(e, Paper.claim(e, 0))
        e = e.work(jobs[0], jobs[0].need + 50)
        assertEquals(jobs[0].need, e.day.done[0])
        val paid = Paper.claim(e, 0)
        assertTrue(paid.money > e.money)
        assertSame(paid, Paper.claim(paid, 0))
        assertTrue(Paper.boom(e, 20_000) in 0 until PER_PLACE)
    }

    @Test fun `an heir starts over with stars, gifts and memories`() {
        assertSame(new, Rules.handOver(new, 0, t0))
        val e = rich(place = 3).with(0 to 9, 14 to 3).copy(earned = 1e16, awards = setOf(1, 2), treasures = setOf(0), generation = 1)
        val heirs = Rules.heirs(e)
        assertEquals(3, heirs.map { it.second }.toSet().size)
        assertEquals(3, heirs.map { it.first }.toSet().size)
        val n = Rules.handOver(e, 1, t0)
        assertEquals(Rules.starsFor(1e16), n.stars)
        assertEquals(heirs[1], n.leader to n.gift)
        assertEquals(0, n.allLevels)
        assertEquals(0, n.landmarks)
        assertEquals(setOf(1, 2), n.awards)
        assertEquals(setOf(0), n.treasures)
        assertEquals("You", n.family.single().name)
    }

    @Test fun `perks cost stars and stop at their limit`() {
        assertSame(new, Rules.learn(new, Perk.HANDS))
        var e = new.copy(stars = 1_000_000)
        repeat(40) { e = Rules.learn(e, Perk.HANDS) }
        assertEquals(Perk.HANDS.max, e.perk(Perk.HANDS))
        assertEquals((0 until 8).sumOf { Perk.HANDS.cost(it) }, e.spent)
        assertTrue(Rules.tapWorth(e, t0) > 200)
        assertTrue(Perk.entries.all { p -> (0 until p.max).all { p.cost(it) > 0 } })
    }

    @Test fun `the story comes in order, once`() {
        assertEquals(28, Story.scenes.size)
        assertEquals((0 until 28).toList(), Story.scenes.map { it.id })
        assertEquals(0, Story.next(new)!!.id)
        val a = Story.tell(new, 0)
        assertNull(Story.next(a))
        assertEquals(1, Story.next(a.with(0 to 1, 1 to 1, 2 to 1))!!.id)
        var e = a.copy(landmarks = 7)
        for (i in 1 until 28) { assertEquals(i, Story.next(e)!!.id); e = Story.tell(e, i) }
        assertNull(Story.next(e))
        assertTrue(Story.scenes.all { s -> s.lines.all { it.who in PEOPLE.indices } })
    }

    @Test fun `goals pay once they are done`() {
        assertSame(new, Goals.claim(new))
        var e = new
        repeat(10) { e = Rules.tap(e, t0) }
        assertTrue(Goals.done(e))
        assertEquals(1, Goals.claim(e).goal)
        assertNull(Goals.current(e.copy(goal = 999)))
        assertFalse(Goals.done(e.copy(goal = 999)))
    }

    @Test fun `an heir gets goals within reach`() {
        val airport = Goals.all.indexOfFirst { it.text == "Open the Airport" }
        val e = new.copy(goal = airport, generation = 2)
        assertEquals("On the way: buy the Clock Arcade", Goals.current(e)!!.text)
        assertFalse(Goals.done(e))
        assertSame(e, Goals.claim(e))
        assertEquals("Open the Airport", Goals.current(e.copy(landmarks = 3))!!.text)
    }

    @Test fun `awards are found when earned, and not twice`() {
        assertTrue(Awards.fresh(new).isEmpty())
        val e = Rules.tap(new, t0)
        assertEquals(listOf("First coin"), Awards.fresh(e).map { it.name })
        assertTrue(Awards.fresh(e.copy(awards = setOf(0))).isEmpty())
        assertEquals(Awards.all.indices.toList(), Awards.all.map { it.id })
    }

    @Test fun `numbers read well`() {
        assertEquals("0", Format.money(0.0))
        assertEquals("0", Format.money(Double.NaN))
        assertEquals("1.5", Format.money(1.55))
        assertEquals("999", Format.money(999.9))
        assertEquals("12,345", Format.money(12_345.6))
        assertEquals("999K", Format.money(999_999.0))
        assertEquals("1.23M", Format.money(1_234_567.0))
        assertEquals("1.23 million", Format.money(1_234_567.0, true))
        assertEquals("1.00B", Format.money(1e9))
        assertEquals("116\u00A0Oc", Format.money(1.16e29))
        assertEquals("1.00e70", Format.money(1e70))
        assertEquals("2h 5m", Format.time(7_500_000))
        assertEquals("1m 05s", Format.time(65_000))
    }

    @Test fun `every price grows from place to place and stays finite`() {
        val costs = Catalog.businesses.map { it.cost }
        assertEquals(costs.sorted(), costs)
        assertTrue(Catalog.places.all { it.price > Catalog.inPlace(it.id).last().cost && it.price.isFinite() })
        assertEquals(Catalog.homes.size, Catalog.homeHours.size)
        assertEquals(35, Catalog.businesses.map { it.name }.toSet().size)
    }

    @Test fun `everything survives being saved`() {
        val f = File.createTempFile("empire", ".json").also { it.delete() }
        val store = JsonStore(f, Empire.serializer(), new)
        val e = Deals.start(rich().with(0 to 20, 1 to 1, 2 to 1, 3 to 1, 4 to 1), t0).copy(
            managers = mapOf(0 to Skill.NIGHT), perks = mapOf(Perk.HANDS to 2), later = listOf(Later(100, t0)), boosts = listOf(Boost(2.0, t0, "x")), gift = Gift.SPARK,
            family = listOf(Ancestor("You", 0, null, 3, 1e9, 4, 0, 1)),
        )
        store.save(e)
        assertEquals(e, store.load())
        f.delete()
    }

    @Test fun `a crate gives cards of open places, ranks last, and an empty shelf gives nothing`() {
        assertSame(new, Crates.open(new, false).first)
        var e = new.copy(crates = 200, bigCrates = 1)
        repeat(200) {
            val (x, finds) = Crates.open(e, false)
            assertTrue(finds.isNotEmpty() && finds.all { it.business < PER_PLACE && it.copies > 0 })
            e = x
        }
        assertEquals(0, e.crates)
        assertEquals(200, e.opened)
        assertTrue(e.cards.drop(PER_PLACE).all { it == 0 })
        assertEquals(listOf(0, 1, 1, 2, 3), listOf(0, 1, 2, 3, 6).map(Crates::rank))
        val plain = new.with(0 to 10)
        assertEquals(Rules.rate(plain) * 2.25, Rules.rate(plain.copy(cards = List(35) { if (it == 0) 3 else 0 })), 1e-6)
        val heir = Rules.handOver(e.copy(landmarks = 3, earned = 1e16), 0, t0)
        assertEquals(e.cards, heir.cards)
    }

    @Test fun `powers open with their place, act and rest`() {
        assertSame(new, Powers.use(new, Power.FLYERS, t0))
        val e = rich(place = 6).with(0 to 10, 30 to 1, 31 to 1, 32 to 1)
        assertTrue(Power.entries.all { Powers.open(e, it) })
        val f = Powers.use(e, Power.FLYERS, t0)
        assertEquals(3.0, Rules.boost(f, t0), 0.0)
        assertSame(f, Powers.use(f, Power.FLYERS, t0 + 1000))
        assertTrue(Powers.rest(Powers.use(f, Power.NOON, t0), Power.FLYERS, t0) == 0L)
        val half = Powers.use(e, Power.EXPRESS, t0)
        assertEquals(Rules.cost(e, 0, 5) / 2, Rules.cost(half, 0, 5), 1e-6)
        assertEquals(Rules.cost(e, 0, 5), Rules.cost(Rules.advance(half, t0 + 25_000), 0, 5), 1e-6)
        assertEquals(Rules.tapWorth(e, t0) * 15, Rules.tapWorth(Powers.use(e, Power.FLOAT, t0), t0), 1e-3)
        assertEquals(1, Powers.use(e, Power.DROP, t0).crates)
        assertTrue(Powers.use(e.copy(money = 0.0), Power.SHIFT, t0).money > 0)
    }

    @Test fun `a race can be won and lost, and comes back later`() {
        assertSame(new, Duels.start(new, t0))
        val e = Duels.start(new.with(0 to 20).copy(landmarks = 1), t0)
        assertNull(Duels.result(e, t0 + 1000))
        val won = Duels.finish(Rules.pay(e, e.duel!!.target), t0 + 1000)
        assertEquals(1, won.bigCrates)
        assertEquals(1, won.counts.duels)
        assertFalse(Duels.ready(won, t0 + 60_000))
        assertTrue(Duels.target(won) > e.duel!!.target)
        val lost = Duels.finish(Rules.advance(e, t0 + 60_000), t0 + 60_000)
        assertNull(lost.duel)
        assertEquals(1, lost.crates)
    }

    @Test fun `small jobs go on for ever and never repeat at once`() {
        var e = Quests.next(rich(place = 1).with(0 to 5))
        repeat(60) {
            val q = e.quest!!
            assertSame(e, Quests.claim(e))
            val c = e.counts
            e = e.copy(counts = c.copy(taps = c.taps + 99, levels = c.levels + 99, gold = c.gold + 99, doubles = c.doubles + 9, rushes = c.rushes + 9, powers = c.powers + 9))
            e = Quests.claim(e)
            assertEquals(0, Quests.now(e))
            assertNotEquals(q.kind, e.quest!!.kind)
        }
        assertEquals(60, e.crates)
    }

    @Test fun `golden customers in a row are worth more, up to a limit`() {
        val e = new.with(0 to 10)
        assertTrue(Gold.worth(e, 5) > Gold.worth(e, 0))
        assertEquals(Gold.worth(e, 20), Gold.worth(e, 500), 0.0)
        assertEquals(4, Gold.take(e, 3).counts.bestRow)
    }

    @Test fun `upgrade everything spends well and never too much`() {
        val e = rich(1e6, 1).with(0 to 5, 1 to 5)
        val s = Rules.spread(e)
        assertTrue(s.money >= 0 && s.levels[0] >= 10 && s.levels[1] >= 10)
        assertSame(new, Rules.spread(new))
    }

    @Test fun `an old save without the new things still opens`() {
        val f = File.createTempFile("old", ".json")
        f.writeText("""{"clock":5,"seed":7,"money":12.0,"landmarks":2}""")
        val e = JsonStore(f, Empire.serializer(), new).load()
        assertEquals(12.0, e.money, 0.0)
        assertEquals(35, e.cards.size)
        f.delete()
    }
}
