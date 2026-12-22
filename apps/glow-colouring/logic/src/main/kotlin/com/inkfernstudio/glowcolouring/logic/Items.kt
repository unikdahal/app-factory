package com.inkfernstudio.glowcolouring.logic

import kotlinx.serialization.Serializable

/** A picture on the shelf. The picture itself is in its own file. */
@Serializable
data class Entry(val id: String, val page: String = "", val changed: Long = 0, val done: Boolean = false)

@Serializable
data class Wishes(
    val sound: Boolean = true,
    /** The soft notes while a line is drawn. */
    val humming: Boolean = true,
    val buzz: Boolean = true,
    /** Lanterns and pictures keep still. */
    val calm: Boolean = false,
    /** Minutes until the moth gets sleepy. 0 means never. */
    val bedtime: Int = 0,
)

/** Everything the app remembers apart from the pictures. */
@Serializable
data class Shelf(
    val entries: List<Entry> = emptyList(),
    val trash: List<Entry> = emptyList(),
    /** Pages that were fully lit at least once. Each is a star in the sky, and a star never goes out. */
    val stars: Set<String> = emptySet(),
    val wishes: Wishes = Wishes(),
    val rest: Rest = Rest(),
    val brush: Brush = Brush.GLOW,
    val nib: Nib = Nib.MIDDLE,
    val mirror: Mirror = Mirror.ONE,
    val light: Int = 8,
    val version: Int = 1,
) {
    /** Newest first. */
    val hung: List<Entry> get() = entries.sortedByDescending { it.changed }

    /** Files the picture under its id. One without any light on it isn't kept. */
    fun file(picture: Picture, page: Page?): Shelf {
        val others = entries.filter { it.id != picture.id }
        if (picture.blank) return copy(entries = others)
        val done = page != null && picture.finished(page)
        return copy(
            entries = others + Entry(picture.id, picture.page, picture.changed, done),
            stars = if (done) stars + picture.page else stars,
        )
    }

    fun remove(id: String): Shelf {
        val entry = entries.find { it.id == id } ?: return this
        return copy(entries = entries - entry, trash = (trash + entry).takeLast(KEEP))
    }

    fun restore(id: String): Shelf {
        val entry = trash.find { it.id == id } ?: return this
        return copy(entries = entries + entry, trash = trash - entry)
    }

    /** The picture to go on with when a page is opened: the newest one that isn't finished. */
    fun open(page: String): Entry? = hung.find { it.page == page && !it.done }

    /** The picture that shows a page off in the book: the newest one. */
    fun latest(page: String): Entry? = hung.find { it.page == page }

    fun lit(world: World): Int = PageBook.of(world).count { it.id in stars }

    companion object {
        const val KEEP = 30
    }
}

/**
 * A bedtime that a grown-up can set. It counts the time the app is really used. After [NIGHT] without the app
 * the count starts again by itself.
 */
@Serializable
data class Rest(val used: Long = 0, val seen: Long = 0) {
    fun tick(passed: Long, now: Long): Rest {
        val fresh = seen > 0 && now - seen > NIGHT
        return Rest((if (fresh) 0 else used) + passed.coerceIn(0, 60_000), now)
    }

    fun asleep(minutes: Int, now: Long): Boolean =
        minutes > 0 && used >= minutes * 60_000L && now - seen <= NIGHT

    /** The last minute: the lights go down slowly, so that the end isn't sudden. 0 is day and 1 is night. */
    fun drowsy(minutes: Int): Float =
        if (minutes == 0) 0f else (1 - (minutes * 60_000L - used) / 60_000f).coerceIn(0f, 1f)

    fun wake(now: Long) = Rest(0, now)

    companion object {
        const val NIGHT = 8 * 60 * 60_000L
    }
}
