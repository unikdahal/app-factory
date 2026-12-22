package com.inkfernstudio.familybingo.logic

import kotlinx.serialization.Serializable

/** How quickly a phone player speaks up. All of them see the same calls as you, and none knows what comes next. */
@Serializable
enum class Pace(internal val slowest: Int) { SLEEPY(3), STEADY(1), SHARP(0) }

/** A place at the table. [pace] is null for a person. */
@Serializable
data class Seat(val name: String, val cup: Int, val tickets: List<TicketId>, val pace: Pace? = null)

/** Everyone who calls a prize on the same number shares it. */
@Serializable
data class Win(val prize: Prize, val seats: List<Int>, val call: Int)

enum class Answer { YES, NOT_YET, GONE }

/**
 * One game, from the first number to the full house. Nothing in it changes: every move gives a new round.
 * The same seed and the same moves always give the same game.
 */
@Serializable
data class Round(
    val kind: Kind,
    val seed: Long,
    val seats: List<Seat>,
    val prizes: List<Prize>,
    /** People hand the phone round, and numbers come in handfuls. */
    val passing: Boolean = false,
    val called: Int = 0,
    /** For each seat, for each of its tickets, the numbers stamped by hand. Phone players keep theirs empty. */
    val marks: List<List<Set<Int>>> = seats.map { seat -> seat.tickets.map { emptySet() } },
    val wins: List<Win> = emptyList(),
    val finished: Boolean = false,
    /** Whose turn it is to hold the phone, when [passing]. */
    val holder: Int = 0,
    /** How many of the calls had been made before this handful. */
    val handfulFrom: Int = 0,
    val daily: Long? = null,
) {
    init {
        require(seats.isNotEmpty() && prizes.isNotEmpty() && prizes.all { it.kind == kind })
    }

    /** The whole bag in the order it will come out. */
    fun order(): List<Int> = Chance(mix(seed, 7)).shuffle(1..kind.numbers)

    fun calls(): List<Int> = order().take(called)

    val current: Int? get() = if (called == 0) null else order()[called - 1]

    fun tickets(seat: Int): List<Ticket> = seats[seat].tickets.map { it.ticket(kind) }

    fun winOf(prize: Prize): Win? = wins.find { it.prize == prize }

    val houseCalled: Boolean get() = wins.size == prizes.size || wins.any { it.prize.last }

    fun flowers(seat: Int): Int = wins.filter { seat in it.seats }.sumOf { it.prize.flowers }

    /** The next number, or the end if the full house went on this one. */
    fun draw(): Round = when {
        finished -> this
        houseCalled || called == kind.numbers -> copy(finished = true)
        else -> copy(called = called + 1)
    }

    fun end(): Round = if (houseCalled) copy(finished = true) else this

    /** Only a number that was called takes ink, so a stamp can never be wrong. */
    fun stamp(seat: Int, ticket: Int, number: Int): Round {
        if (finished || number !in calls() || number !in tickets(seat)[ticket].numbers) return this
        if (number in marks[seat][ticket]) return this
        val mine = marks[seat].mapIndexed { i, set -> if (i == ticket) set + number else set }
        return copy(marks = marks.mapIndexed { i, list -> if (i == seat) mine else list })
    }

    /** Stamps everything that was called. For the "stamp for me" helper. */
    fun stampAll(seat: Int): Round {
        val out = calls().toSet()
        val mine = tickets(seat).mapIndexed { i, ticket -> marks[seat][i] + ticket.numbers.filter { it in out } }
        return if (mine == marks[seat]) this else copy(marks = marks.mapIndexed { i, list -> if (i == seat) mine else list })
    }

    /** Called numbers on this ticket that have no ink yet. */
    fun missed(seat: Int, ticket: Int): Set<Int> {
        val out = calls().toSet()
        return tickets(seat)[ticket].numbers.filter { it in out && it !in marks[seat][ticket] }.toSet()
    }

    private fun open(prize: Prize): Boolean = winOf(prize)?.let { it.call == called } ?: true

    /** Prizes this seat can call right now, from the ink on its tickets. */
    fun ready(seat: Int): List<Prize> {
        if (finished) return emptyList()
        val tickets = tickets(seat)
        return prizes.filter { prize ->
            open(prize) && seat !in winOf(prize)?.seats.orEmpty() &&
                tickets.indices.any { prize.done(tickets[it], marks[seat][it]) }
        }
    }

    fun answer(seat: Int, prize: Prize): Answer = when {
        prize in ready(seat) -> Answer.YES
        !open(prize) || finished -> Answer.GONE
        else -> Answer.NOT_YET
    }

    fun claim(seat: Int, prize: Prize): Round = if (answer(seat, prize) == Answer.YES) award(prize, listOf(seat), called) else this

    private fun award(prize: Prize, winners: List<Int>, call: Int): Round {
        val before = winOf(prize)
        return if (before == null) copy(wins = wins + Win(prize, winners, call))
        else copy(wins = wins.map { if (it === before) it.copy(seats = it.seats + winners) else it })
    }

    /** How many numbers a seat still needs for a prize, on its best ticket. */
    fun toGo(seat: Int, prize: Prize): Int {
        val out = if (seats[seat].pace != null) calls().toSet() else null
        return tickets(seat).withIndex().minOf { (i, ticket) -> prize.toGo(ticket, out ?: marks[seat][i]) }
    }

    /** The phone players speak up. They may be a call or more late, but never early. */
    fun rivalsSpeak(): Round {
        if (finished) return this
        var round = this
        val order = order()
        val out = calls().toSet()
        for (prize in prizes) {
            if (!open(prize)) continue
            val winners = seats.indices.filter { seat ->
                val pace = seats[seat].pace
                if (pace == null || seat in winOf(prize)?.seats.orEmpty()) return@filter false
                val done = tickets(seat).mapNotNull { prize.doneAt(it, out, order) }.minOrNull() ?: return@filter false
                called >= done + Chance(mix(seed + seat, prize.ordinal.toLong())).below(pace.slowest + 1)
            }
            if (winners.isNotEmpty()) round = round.award(prize, winners, called)
        }
        return round
    }

    // Passing the phone round

    val handful: List<Int> get() = calls().drop(handfulFrom)

    /** The next few numbers, all at once, and the phone goes back to the first person. */
    fun drawHandful(): Round = if (finished) this else copy(
        called = (called + HANDFUL).coerceAtMost(kind.numbers), handfulFrom = called, holder = 0,
    )

    /** Hands the phone on. After the last person, the prizes of this handful are settled. */
    fun passOn(): Round = when {
        finished -> this
        holder < seats.lastIndex -> copy(holder = holder + 1)
        else -> settle()
    }

    /** Whoever was complete on the earliest call wins. The same call means they share. */
    private fun settle(): Round {
        var round = this
        val order = order()
        for (prize in prizes) {
            if (winOf(prize) != null) continue
            val done = seats.indices.mapNotNull { seat ->
                tickets(seat).withIndex().mapNotNull { (i, ticket) -> prize.doneAt(ticket, marks[seat][i], order) }.minOrNull()?.let { seat to it }
            }
            // A prize seen late counts from this handful, or an old number would beat somebody who looked.
            val timed = done.map { (seat, call) -> seat to call.coerceAtLeast(handfulFrom + 1) }
            val first = timed.minOfOrNull { it.second } ?: continue
            round = round.award(prize, timed.filter { it.second == first }.map { it.first }, first)
        }
        round = round.copy(holder = seats.size)
        return if (round.houseCalled || called == kind.numbers) round.copy(finished = true) else round
    }

    /** True between two handfuls, when everyone looks at the table together. */
    val between: Boolean get() = passing && (called == 0 || holder >= seats.size)

    companion object {
        const val HANDFUL = 5

        /** Sits people and phone players down with tickets from fresh sheets. */
        fun deal(
            kind: Kind,
            seed: Long,
            people: List<String>,
            rivals: List<Pair<String, Pace>> = emptyList(),
            prizes: List<Prize> = Prize.usual(kind),
            each: Int = 1,
            daily: Long? = null,
        ): Round {
            val chance = Chance(mix(seed, 3))
            fun hand(): List<TicketId> {
                val sheet = chance.below(TicketId.SHEETS)
                return chance.shuffle(0 until Sheets.SIZE).take(each.coerceIn(1, Sheets.SIZE)).sorted().map { TicketId(sheet, it) }
            }
            val seats = people.mapIndexed { i, name -> Seat(name, i, hand()) } +
                rivals.mapIndexed { i, (name, pace) -> Seat(name, people.size + i, hand(), pace) }
            return Round(kind, seed, seats, prizes, passing = people.size > 1, daily = daily)
        }
    }
}
