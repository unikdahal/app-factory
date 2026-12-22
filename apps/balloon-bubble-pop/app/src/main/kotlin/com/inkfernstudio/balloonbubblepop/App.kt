package com.inkfernstudio.balloonbubblepop

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.inkfernstudio.balloonbubblepop.logic.Journey
import com.inkfernstudio.balloonbubblepop.logic.Light
import com.inkfernstudio.balloonbubblepop.logic.Page
import com.inkfernstudio.balloonbubblepop.logic.Place
import com.inkfernstudio.balloonbubblepop.logic.Settings
import com.inkfernstudio.balloonbubblepop.logic.Sheet
import com.inkfernstudio.balloonbubblepop.logic.Sky
import com.inkfernstudio.balloonbubblepop.logic.Sticker
import dev.factory.core.JsonStore
import java.io.IOException
import kotlin.math.abs

enum class Route { HOME, PLAY, BOOK, GROWN_UPS, GOOD_NIGHT }

/** What the screens share. The journey is the only thing that is saved. */
@Stable
class App(private val store: JsonStore<Journey>, val feel: Feel, val paints: Paints) {
    var journey by mutableStateOf(store.load())
        private set
    var route by mutableStateOf(Route.HOME)
        private set
    var place by mutableStateOf(Place.BALLOONS)
        private set
    var page by mutableStateOf(Page.GARDEN)

    /** The stickers that are drawn on the book on the home screen. Before the first one is found, two shadows. */
    val shownOnBook: List<Sticker> get() = journey.earned.takeLast(2).ifEmpty { listOf(Sticker.DUCK, Sticker.STAR) }

    /** The sky that is open. It changes with every picture, so it's kept beside the journey until it's saved. */
    var sky by mutableStateOf<Sky?>(null)

    /** The light as it's seen now. It follows the real one slowly, so that evening comes softly. */
    var light by mutableFloatStateOf(-1f)
        private set

    /** Milliseconds played since the last morning, for the sunset that a grown-up can set. */
    private var played = 0L
    private var saved: Journey? = journey

    init {
        feel.settings = journey.settings
    }

    fun change(next: Journey) {
        journey = next
        feel.settings = next.settings
    }

    fun set(settings: Settings) = change(journey.copy(settings = settings))
    fun sheet(sheet: Sheet) = change(journey.with(page, sheet))

    fun open(place: Place) {
        this.place = place
        route = Route.PLAY
        if (place == Place.LETTERS || place == Place.NUMBERS || place == Place.SHAPES) feel.warmVoice()
    }

    fun go(next: Route) {
        leavePlay()
        if (route == Route.GOOD_NIGHT) played = 0
        if (next == Route.BOOK) feel.warmVoice()
        feel.hush()
        route = next
    }

    private fun leavePlay() {
        val s = sky ?: return
        change(journey.copy(skies = journey.skies + (s.place to s)))
        sky = null
    }

    /** Moves the light on, and the sunset if one is set. Returns true when it's bedtime. */
    fun passTime(millis: Long, playing: Boolean, dark: Boolean): Boolean {
        val minutes = journey.settings.sunset
        if (playing) played += millis
        val real = if (minutes > 0) Light.ofClock(played, minutes) else Light.ofPops(journey.pops)
        val want = when {
            route == Route.GOOD_NIGHT || (route == Route.PLAY && place == Place.NIGHT) -> Light.NIGHT
            dark -> Light.dimmed(real)
            else -> real
        }
        light = if (light < 0f) want else {
            val way = (want - light + 3.5f).mod(7f) - 3.5f
            if (abs(way) < 0.002f) want else (light + way * (millis / 1000f * 1.3f).coerceAtMost(1f)).mod(7f)
        }
        return playing && Light.isBedtime(played, minutes)
    }

    /** Safe to call from any thread, and cheap when nothing has changed. */
    fun save() {
        val now = journey.let { j -> sky?.let { j.copy(skies = j.skies + (it.place to it)) } ?: j }
        synchronized(store) {
            if (now == saved) return
            try {
                store.save(now)
                saved = now
            } catch (_: IOException) {
                // The disk is full. The game goes on, and the next save tries again.
            }
        }
    }
}
