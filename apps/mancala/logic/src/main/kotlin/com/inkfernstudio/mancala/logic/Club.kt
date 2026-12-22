package com.inkfernstudio.mancala.logic

import kotlinx.serialization.Serializable

@Serializable
data class Match(
    val start: Board = Board(),
    val board: Board = start,
    val moves: List<Int> = emptyList(),
    val solo: Boolean = true,
    val level: Int = 2,
    val seed: Long = 1,
    val recorded: Boolean = false,
    val acknowledged: Boolean = false,
    val field: List<Int> = emptyList(),
    val country: Int? = null,
) {
    fun move(i: Int) = copy(board = board.play(i), moves = moves + i)

    fun at(n: Int) = moves.take(n).fold(start, Board::play)

    val phone
        get() = solo && board.turn == 1
}

@Serializable
data class Club(
    val cups: Int = 0,
    val stamps: Set<Int> = emptySet(),
    val solved: Set<Int> = emptySet(),
    val badges: Set<Int> = emptySet(),
    val wood: Int = 0,
    val seedType: Int = 0,
    val sound: Boolean = false,
    val notes: Items = Items(),
    val version: Int = 1,
    val stack: List<String> = listOf("Home"),
    val match: Match? = null,
    val wins: Map<String, Int> = emptyMap(),
    val rule: Rule = Rule.KALAH,
    val strength: Int = 2,
    val speed: Int = 90,
    val serial: Long = 1,
) {
    val level
        get() = 1 + (wins.values.sum() * 2 + solved.size) / 10

    fun register(m: Match, i: Int): Club {
        val after = m.move(i)
        val gain = after.board.score(m.board.turn) - m.board.score(m.board.turn)
        val earned =
            if (m.phone) badges
            else
                badges +
                    listOfNotNull(
                        if (gain >= 5) 0 else null,
                        if (after.board.turn == m.board.turn && !after.board.over) 1 else null,
                        if (gain >= 8) 2 else null,
                    )
        return copy(badges = earned).finish(after)
    }

    fun finish(m: Match): Club {
        if (!m.board.over || m.recorded) return copy(match = m)
        val key = m.start.rule.name + m.level
        val won = m.solo && m.board.winner == 0
        return copy(
            cups = cups + (if (won && m.field.size == 1) 1 else 0),
            stamps = if (won && m.country != null) stamps + m.country else stamps,
            match = m.copy(recorded = true),
            wins = if (won) wins + (key to (wins.getOrDefault(key, 0) + 1)) else wins,
        )
    }
}
