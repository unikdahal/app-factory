package com.inkfernstudio.drawinggrid.logic

import kotlinx.serialization.Serializable

@Serializable
data class Paper(val w: Float, val h: Float) {
    val ratio
        get() = w / h
}

val papers =
    listOf(
        Paper(148f, 210f),
        Paper(210f, 297f),
        Paper(297f, 420f),
        Paper(215.9f, 279.4f),
        Paper(200f, 200f),
    )

fun paper(width: String, height: String): Paper? {
    val w = width.toFloatOrNull() ?: return null
    val h = height.toFloatOrNull() ?: return null
    return Paper(w, h).takeIf { w > 0 && h > 0 && w <= 10000 && h <= 10000 && it.ratio in .2f..5f }
}

data class Crop(val x: Float, val y: Float, val w: Float, val h: Float)

fun crop(source: Float, target: Float, x: Float = .5f, y: Float = .5f): Crop {
    val w = minOf(1f, target / source)
    val h = minOf(1f, source / target)
    return Crop((1 - w) * x.coerceIn(0f, 1f), (1 - h) * y.coerceIn(0f, 1f), w, h)
}

fun grey(rgb: Int) = ((rgb shr 16 and 255) + (rgb shr 8 and 255) + (rgb and 255)) / 3

@Serializable
data class Study(
    val id: String,
    val size: Paper = papers[1],
    val columns: Int = 6,
    val rows: Int = 8,
    val stroke: Int = 2,
    val ink: Int = 0,
    val labels: Boolean = true,
    val mono: Boolean = false,
    val locked: Boolean = false,
    val done: Set<Int> = emptySet(),
    val cell: Int? = null,
    val seconds: Long = 0,
    val x: Float = .5f,
    val y: Float = .5f,
    val effects: Effects = Effects(),
    val lesson: Int? = null,
    val after: String? = null,
    val blend: Int = 50,
    val notes: Items = Items(),
) {
    val cellRatio
        get() = size.ratio * rows / columns

    val count
        get() = columns * rows

    fun label(i: Int) = "${'A'+(i%columns)}${i/columns+1}"

    fun weight(n: Int) = copy(stroke = n.coerceIn(1, 6))

    fun resize(c: Int, r: Int) =
        if (c == columns && r == rows) this
        else
            copy(
                columns = c.coerceIn(1, 26),
                rows = r.coerceIn(1, 26),
                cell = null,
                done = emptySet(),
            )

    fun focus(i: Int) = if (locked) this else copy(cell = i.takeIf { it in 0 until count })

    fun tick(i: Int) =
        if (locked || i !in 0 until count) this
        else copy(done = if (i in done) done - i else done + i)

    fun elapsed(delta: Long) = copy(seconds = seconds + delta.coerceAtLeast(0))
}

@Serializable
data class Book(
    val version: Int = 1,
    val all: List<Study> = emptyList(),
    val stack: List<String> = listOf("Start"),
) {
    val recent
        get() = all.take(5)

    fun put(d: Study) = copy(all = listOf(d) + all.filterNot { it.id == d.id })
}
