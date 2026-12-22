package com.inkfernstudio.drawinggrid.logic

import kotlin.math.*
import kotlinx.serialization.Serializable

val lessons = List(20) { 4 + it / 3 }

fun tone(value: Int, steps: Int): Int {
    require(steps == 2 || steps == 3 || steps == 5)
    val band = (value.coerceIn(0, 255) * (steps - 1) / 255f).roundToInt()
    return (band * 255f / (steps - 1)).roundToInt()
}

fun edge(value: Int, right: Int, below: Int, threshold: Int) =
    if (abs(value - right) + abs(value - below) >= threshold) 0 else 255

private fun channels(rgb: Int) = listOf(rgb shr 16 and 255, rgb shr 8 and 255, rgb and 255)

@Serializable
data class Effects(
    val angle: Int = 0,
    val contrast: Int = 100,
    val key: Int? = null,
    val tolerance: Int = 35,
    val tones: Int = 0,
    val line: Int = 0,
) {
    fun pixel(rgb: Int): Int {
        if (
            key != null &&
                abs((rgb and 255) - (key and 255)) <= tolerance &&
                abs((rgb shr 8 and 255) - (key shr 8 and 255)) <= tolerance &&
                abs((rgb shr 16 and 255) - (key shr 16 and 255)) <= tolerance
        )
            return -1
        fun adjust(n: Int) = (((n and 255) - 128) * contrast / 100 + 128).coerceIn(0, 255)
        val c =
            -0x1000000 or (adjust(rgb shr 16) shl 16) or (adjust(rgb shr 8) shl 8) or adjust(rgb)
        return if (tones == 0) c else -0x1000000 or (tone(grey(c), tones) * 0x010101)
    }
}

fun palette(samples: List<Int>) =
    samples
        .groupBy { it and 0xe0e0e0 }
        .values
        .sortedByDescending { it.size }
        .take(8)
        .map { it.first() }

fun mix(rgb: Int): Int {
    val (r, g, b) = channels(rgb)
    return when {
        maxOf(r, g, b) < 50 -> 0
        minOf(r, g, b) > 205 -> 1
        maxOf(r, g, b) - minOf(r, g, b) < 30 -> 7
        r >= g && g > b + 25 -> 3
        r > b && b > g + 25 -> 6
        r >= g && r >= b -> 2
        g >= b -> 5
        b > r && r > g + 25 -> 6
        else -> 4
    }
}
