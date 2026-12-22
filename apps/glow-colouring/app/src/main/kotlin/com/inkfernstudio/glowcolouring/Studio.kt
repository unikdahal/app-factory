package com.inkfernstudio.glowcolouring

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.inkfernstudio.glowcolouring.logic.Entry
import com.inkfernstudio.glowcolouring.logic.Page
import com.inkfernstudio.glowcolouring.logic.PageBook
import com.inkfernstudio.glowcolouring.logic.Picture
import com.inkfernstudio.glowcolouring.logic.Rest
import com.inkfernstudio.glowcolouring.logic.Shelf
import com.inkfernstudio.glowcolouring.logic.Wishes
import com.inkfernstudio.glowcolouring.logic.World
import dev.factory.core.JsonStore
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface Route {
    data object Home : Route

    data class Book(val world: World) : Route

    data object Easel : Route

    /** [fresh] when the picture was finished a moment ago. [from] is where the way back leads. */
    data class Show(val fresh: Boolean, val from: Route) : Route

    data object Wall : Route

    data object GrownUps : Route
}

/** Holds what is on the screen and keeps it on the phone. Every change is saved at once. */
class Studio(app: Application) : AndroidViewModel(app) {
    private val folder = File(app.filesDir, "pictures")
    private val shelfStore = JsonStore(File(app.filesDir, "shelf.json"), Shelf.serializer(), Shelf())
    private val saving = Dispatchers.IO.limitedParallelism(1)

    var shelf by mutableStateOf(shelfStore.load())
        private set
    var route by mutableStateOf<Route>(Route.Home)
        private set
    var picture by mutableStateOf(Picture(""))
        private set

    /** The picture that was just taken down, until something else happens. */
    var removed by mutableStateOf<Entry?>(null)
        private set

    val chimes = Chimes(app, viewModelScope)
    val page: Page? get() = PageBook.find(picture.page)
    private val thumbs = LruCache<String, Bitmap>(60)

    init {
        chimes.on = shelf.wishes.sound
        val keep = (shelf.entries + shelf.trash).map { "${it.id}.json" }.toSet()
        viewModelScope.launch(saving) {
            folder.listFiles().orEmpty().filter { it.name.endsWith(".json") && it.name !in keep }.forEach { it.delete() }
        }
    }

    fun go(to: Route) {
        if (to !is Route.Wall) removed = null
        route = to
    }

    /** One step back, and false on the first screen. */
    fun back(): Boolean {
        val book = page?.let { Route.Book(it.world) }
        go(
            when (val here = route) {
                Route.Home -> return false
                is Route.Book, Route.Wall, Route.GrownUps -> Route.Home
                Route.Easel -> book ?: Route.Home
                is Route.Show -> here.from
            },
        )
        return true
    }

    fun draw() {
        picture = Picture(newId())
        go(Route.Easel)
    }

    /** Goes on with a page where it was left, or starts it. */
    fun color(page: Page) {
        val open = shelf.open(page.id)
        picture = if (open == null) Picture(newId(), page.id) else load(open)
        go(Route.Easel)
    }

    /** A clean copy of a page. The earlier picture stays on the wall. */
    fun again(page: Page) {
        picture = Picture(newId(), page.id)
        go(Route.Easel)
    }

    /** From the wall, to look at. */
    fun show(entry: Entry) {
        picture = load(entry)
        go(Route.Show(fresh = false, from = Route.Wall))
    }

    /** From the book: a finished page opens to be looked at, any other to go on with. */
    fun open(entry: Entry) {
        picture = load(entry)
        go(if (entry.done) Route.Show(fresh = false, from = route) else Route.Easel)
    }

    /** The end of the work: the picture as a whole. */
    fun finish(fresh: Boolean) = go(Route.Show(fresh, page?.let { Route.Book(it.world) } ?: Route.Wall))

    /** Returns true when this change was the one that finished the page. */
    fun change(next: Picture): Boolean {
        if (next === picture) return false
        val page = page
        val before = page != null && picture.finished(page)
        picture = next
        keep(shelf.file(next, page))
        viewModelScope.launch(saving) { write { store(next.id).save(next) } }
        return page != null && !before && next.finished(page)
    }

    fun remove(entry: Entry) {
        removed = entry
        keep(shelf.remove(entry.id))
    }

    fun restore(entry: Entry) {
        removed = null
        keep(shelf.restore(entry.id))
    }

    fun wish(change: Wishes.() -> Wishes) {
        keep(shelf.copy(wishes = shelf.wishes.change()))
        chimes.on = shelf.wishes.sound
    }

    fun tools(change: Shelf.() -> Shelf) = keep(shelf.change())

    fun rest(change: Rest.() -> Rest) = keep(shelf.copy(rest = shelf.rest.change()))

    private fun keep(next: Shelf) {
        shelf = next
        viewModelScope.launch(saving) { write { shelfStore.save(next) } }
    }

    private inline fun write(save: () -> Unit) {
        try {
            save()
        } catch (_: IOException) {
            // The phone is full. The picture stays on the screen, and the next change tries again.
        }
    }

    private fun store(id: String) = JsonStore(File(folder, "$id.json"), Picture.serializer(), Picture(id))

    private fun load(entry: Entry): Picture =
        if (picture.id == entry.id) picture else store(entry.id).load().copy(id = entry.id, page = entry.page)

    /** A small painting of a picture on the wall, or of a page nobody has touched yet. */
    fun thumb(page: Page?, entry: Entry?, size: Int): Bitmap? = thumbs[key(page, entry, size)]

    suspend fun paint(page: Page?, entry: Entry?, size: Int): Bitmap {
        val open = picture
        return withContext(Dispatchers.Default) {
            val source = when {
                entry == null -> null
                open.id == entry.id -> open
                else -> store(entry.id).load()
            }
            Glow.picture(page, source, size).also { thumbs.put(key(page, entry, size), it) }
        }
    }

    private fun key(page: Page?, entry: Entry?, size: Int) = "${page?.id} ${entry?.id} ${entry?.changed} $size"

    /** Opens the share sheet. Only ever called after a grown-up has answered. */
    fun share(context: Context, title: String) {
        val page = page
        val now = picture
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                try {
                    val out = File(context.cacheDir, "share").apply { mkdirs() }
                    File(out, "glow-coloring.png").also { target ->
                        val image = Glow.picture(page, now, 1600)
                        target.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    }
                } catch (_: IOException) {
                    null
                }
            } ?: return@launch
            val uri = FileProvider.getUriForFile(context, context.packageName + ".pictures", file)
            val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(Intent.createChooser(send, title))
        }
    }

    override fun onCleared() = chimes.close()

    private fun newId() = "p" + System.currentTimeMillis().toString(36)
}
