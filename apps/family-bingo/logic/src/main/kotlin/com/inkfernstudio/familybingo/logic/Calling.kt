package com.inkfernstudio.familybingo.logic

import kotlinx.serialization.Serializable

/** Somebody at the real table who won something. */
@Serializable
data class PaperWin(val prize: Prize, val name: String, val call: Int)

/** The caller for paper tickets. The bag is shuffled once, so a step back and forward gives the same number. */
@Serializable
data class Calling(val kind: Kind, val seed: Long, val called: Int = 0, val wins: List<PaperWin> = emptyList()) {
    fun order(): List<Int> = Chance(mix(seed, 11)).shuffle(1..kind.numbers)

    fun calls(): List<Int> = order().take(called)

    val current: Int? get() = if (called == 0) null else order()[called - 1]

    val empty: Boolean get() = called == kind.numbers

    fun draw(): Calling = if (empty) this else copy(called = called + 1)

    /** Takes back a number that was drawn by accident, and what was won on it. */
    fun back(): Calling = if (called == 0) this else copy(called = called - 1, wins = wins.filter { it.call < called })

    fun note(prize: Prize, name: String): Calling = copy(wins = wins + PaperWin(prize, name.trim(), called))

    fun check(ticket: Ticket, prize: Prize): Check {
        val out = calls().toSet()
        val missing = prize.missing(ticket, out)
        return Check(missing.isEmpty(), missing.sorted(), prize.doneAt(ticket, out, order()))
    }

    /** For a ticket from a shop: the numbers somebody reads out. */
    fun checkNumbers(numbers: Set<Int>): Check {
        val order = order()
        val missing = numbers.filter { it !in calls() }.sorted()
        val at = if (numbers.isEmpty() || missing.isNotEmpty()) null else numbers.maxOf { order.indexOf(it) + 1 }
        return Check(numbers.isNotEmpty() && missing.isEmpty(), missing, at)
    }
}

/** [call] is when the ticket was complete. A caller can see at once if somebody was slow to speak up. */
data class Check(val good: Boolean, val missing: List<Int>, val call: Int?)

/** Tickets on this phone while somebody else calls. Any number takes ink here, and it can be wiped off again. */
@Serializable
data class Hand(val kind: Kind, val ids: List<TicketId>, val marks: List<Set<Int>> = ids.map { emptySet() }, val before: List<List<Set<Int>>> = emptyList()) {
    fun toggle(ticket: Int, number: Int): Hand {
        if (number !in ids[ticket].ticket(kind).numbers) return this
        val next = marks.mapIndexed { i, set -> if (i != ticket) set else if (number in set) set - number else set + number }
        return copy(marks = next, before = (before + listOf(marks)).takeLast(40))
    }

    fun undo(): Hand = if (before.isEmpty()) this else copy(marks = before.last(), before = before.dropLast(1))

    fun wipe(): Hand = if (marks.all { it.isEmpty() }) this else copy(marks = ids.map { emptySet() }, before = (before + listOf(marks)).takeLast(40))
}
