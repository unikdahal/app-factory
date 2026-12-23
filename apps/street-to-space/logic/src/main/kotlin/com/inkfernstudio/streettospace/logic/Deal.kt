package com.inkfernstudio.streettospace.logic

import kotlin.math.min
import kotlinx.serialization.Serializable

/** What the owner feels right now. Their words give it away. */
enum class Mood { PROUD, WORRIED, RUSHED, GREEDY }

enum class Move(val title: String, val line: String, val suits: Mood) {
    PRAISE("Praise it", "Works on someone proud", Mood.PROUD),
    PROMISE("Promise care", "Works on someone worried", Mood.WORRIED),
    TODAY("Pay today", "Works on someone in a hurry", Mood.RUSHED),
    WALK("Walk away", "Works on someone greedy", Mood.GREEDY),
}

/** A talk with the owner of a landmark. Read the mood, answer it, and shake hands before their patience is gone. */
@Serializable
data class Deal(val place: Int, val seed: Long, val part: Double = 1.0, val patience: Int = 3, val most: Int = 3, val round: Int = 0, val last: Int = 0) {
    val mood: Mood get() = Mood.entries[(chance(seed, round.toLong(), 1) * 4).toInt()]
    val words: String get() = LINES.getValue(mood).let { it[(chance(seed, round.toLong(), 2) * it.size).toInt()] }
    val price: Double get() = Catalog.places[place].price * part
    val done: Boolean get() = round >= ROUNDS

    companion object {
        const val ROUNDS = 6
        const val REST = 120_000L

        val LINES = mapOf(
            Mood.PROUD to listOf(
                "My grandfather laid the first stone. With his own hands!",
                "There is nothing like it anywhere. People write poems about it.",
                "Did you see the ceiling? Nobody ever mentions the ceiling.",
                "I won a prize for this. A real one, with a ribbon.",
                "Take your time. A masterpiece deserves a long look.",
            ),
            Mood.WORRIED to listOf(
                "And what happens to the people who work here?",
                "I don't sleep well. What if you knock it all down?",
                "My cat lives in the basement. She's old, you know.",
                "Everyone will say I let the place down.",
                "You do know how to look after old things, don't you?",
            ),
            Mood.RUSHED to listOf(
                "My train leaves at four. Where were we?",
                "Quickly, please. I have three more meetings.",
                "Papers, papers. Can't somebody just finish this?",
                "I've packed already. The taxi is outside.",
                "Is that the time? Oh dear, oh dear.",
            ),
            Mood.GREEDY to listOf(
                "Two others called this morning. Both very rich.",
                "Did I say that price? I meant a bigger one.",
                "I could wait another year. It only goes up.",
                "Nice shoes. You can afford more than that.",
                "I like you. I like money better.",
            ),
        )
    }
}

object Deals {
    fun ready(e: Empire): Boolean = !e.won && e.owned(e.landmarks) == PER_PLACE

    private fun patience(e: Empire) = 3 + e.perk(Perk.TONGUE) + if (e.gift == Gift.TALKER) 1 else 0

    fun start(e: Empire, now: Long): Empire {
        if (!ready(e) || now < e.dealRest || e.deal != null) return e
        val p = patience(e)
        return e.copy(deal = Deal(e.landmarks, (chance(e.seed, now) * Long.MAX_VALUE).toLong(), patience = p, most = p))
    }

    /** The right answer lowers the price. A wrong one costs patience and a little money. */
    fun answer(e: Empire, move: Move, now: Long): Empire {
        val d = e.deal ?: return e
        if (d.done) return e
        val next = if (move.suits == d.mood) {
            d.copy(part = d.part * if (e.gift == Gift.TALKER) .84 else .88, round = d.round + 1, last = 1)
        } else {
            d.copy(part = min(1.25, d.part * 1.04), patience = d.patience - 1, round = d.round + 1, last = -1)
        }
        return if (next.patience <= 0) e.copy(deal = null, dealRest = now + Deal.REST) else e.copy(deal = next)
    }

    fun shake(e: Empire): Empire {
        val d = e.deal ?: return e
        if (d.price > e.money) return e
        val p = Catalog.places[d.place]
        return e.copy(
            money = e.money - d.price, deal = null, landmarks = e.landmarks + 1, bigCrates = e.bigCrates + 1, duelDue = maxOf(e.duelDue, e.clock + 120_000),
            counts = e.counts.copy(deals = e.counts.deals + 1, bestDeal = min(e.counts.bestDeal, d.part)),
        ).note("Bought the ${p.landmark.removePrefix("The ")} from ${PEOPLE[p.owner]}")
    }

    /** Leaving the table costs nothing, but the haggling starts again. */
    fun leave(e: Empire): Empire = e.copy(deal = null)
}
