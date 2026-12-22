package com.inkfernstudio.familybingo.logic

/**
 * SplitMix64. Our own generator, so a seed gives the same tickets and the same calls on every phone,
 * and in every later version. A ticket printed today has to be readable by next year's app.
 */
class Chance(private var state: Long) {
    fun next(): Long {
        state += -0x61c8864680b583ebL
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    /** An even chance for each of 0 until [bound]. */
    fun below(bound: Int): Int {
        require(bound > 0)
        val limit = Long.MAX_VALUE - Long.MAX_VALUE % bound
        while (true) {
            val value = next() and Long.MAX_VALUE
            if (value < limit) return (value % bound).toInt()
        }
    }

    fun <T> shuffle(items: Iterable<T>): List<T> {
        val list = items.toMutableList()
        for (i in list.lastIndex downTo 1) {
            val j = below(i + 1)
            val kept = list[i]
            list[i] = list[j]
            list[j] = kept
        }
        return list
    }
}

/** One seed out of two, for things that belong together but mustn't look alike. */
fun mix(a: Long, b: Long): Long = Chance(a * 31 + b).next()
