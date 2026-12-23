package com.inkfernstudio.balloonbubblepop.logic

/** A seeded number source. Its state is one number that is saved with the sky, so the same seed gives the same sky. */
internal class Dice(var state: Long) {
    private fun bits(): Long {
        state += -0x61c8864680b583ebL
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    fun unit(): Float = (bits() ushr 40).toFloat() / (1 shl 24)
    fun between(low: Float, high: Float): Float = low + (high - low) * unit()
    fun below(n: Int): Int = ((bits() ushr 1) % n).toInt()
}
