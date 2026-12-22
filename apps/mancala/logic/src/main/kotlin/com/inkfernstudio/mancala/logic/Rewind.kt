package com.inkfernstudio.mancala.logic

/** Return to the decision before a move, including any replies or chained phone turns. */
fun Match.rewind(): Match {
    if (recorded || board.over || moves.isEmpty()) return this
    var prior = start
    var index = 0
    var state = start
    for ((i, pit) in moves.withIndex()) {
        if (!solo || state.turn == 0) {
            prior = state
            index = i
        }
        if (i < moves.lastIndex) state = state.play(pit)
    }
    return copy(moves = moves.take(index), board = prior)
}
