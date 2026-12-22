package com.inkfernstudio.logicbox.logic.puzzles

data class Proof(val count: Int, val answer: List<Int> = emptyList())

// -1 means the node budget expired. Only an exhausted search can certify uniqueness.
fun solve(p: Puzzle, budget: Int = 12000, check: () -> Unit = {}): Proof {
    val c = p.fixed.toMutableList()
    var left = budget
    var count = 0
    var answer = emptyList<Int>()
    fun visit() {
        if (left-- <= 0) return
        if (left % 32 == 0) check()
        if (!valid(p, c)) return
        val i = c.indexOf(0)
        if (i < 0) {
            count++
            answer = c.toList()
            return
        }
        for (v in 1..p.max) {
            c[i] = v
            visit()
            if (count >= 2 || left < 0) break
        }
        c[i] = 0
    }
    visit()
    return Proof(if (left < 0) -1 else count, answer)
}
