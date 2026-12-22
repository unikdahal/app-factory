package com.inkfernstudio.babyphoneanimals

import android.content.Context
import android.provider.Settings.Global
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.inkfernstudio.babyphoneanimals.logic.Animal
import com.inkfernstudio.babyphoneanimals.logic.Home
import com.inkfernstudio.babyphoneanimals.logic.NapClock
import com.inkfernstudio.babyphoneanimals.logic.PhoneBook
import com.inkfernstudio.babyphoneanimals.logic.Settings
import dev.factory.core.JsonStore
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** The places in the app. The first five have a picture in the row at the bottom. */
enum class Room { PHONE, MEADOW, MUSIC, PEEK, NIGHT, FRIEND, CALL, GROWN_UPS }

/** Everything that is going on. One for the whole process, so turning the phone changes nothing. */
@OptIn(ExperimentalCoroutinesApi::class)
class Den private constructor(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val clerk = Dispatchers.IO.limitedParallelism(1)
    private val store = JsonStore(File(context.filesDir, "home.json"), Home.serializer(), Home())
    val speaker = Speaker(context, scope)

    var home by mutableStateOf(store.load())
        private set
    var room by mutableStateOf(Room.entries.take(5).find { it.name == home.room } ?: Room.PHONE)
        private set

    /** Where the grown-ups' page goes back to. */
    private var before = Room.PHONE
    var clock by mutableStateOf(NapClock(home.settings.napMinutes))
        private set
    var caller by mutableStateOf(Animal.COW)
        private set

    /** True while someone else's music keeps the app quiet. */
    var hushed by mutableStateOf(false)
        private set

    /** Seconds since the start, moved on by the screen's own frames. */
    val time = mutableFloatStateOf(0f)

    /** 0 when the phone or a grown-up asked for less movement. */
    val alive: Float get() = if (home.settings.calm || still) 0f else 1f
    private var still by mutableStateOf(false)
    private var here = false

    val friend: Animal get() = Home.animal(home.friend)

    init {
        tune()
    }

    /** Called whenever the app comes to the front. */
    fun arrive() {
        here = true
        still = Global.getFloat(context.contentResolver, Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        hushed = speaker.othersPlaying()
        tune()
        speaker.resume()
    }

    fun leave() {
        here = false
        speaker.pause()
        save(home)
    }

    fun update(change: (Home) -> Home) {
        val next = change(home)
        if (next == home) return
        home = next
        tune()
        save(next)
    }

    fun choose(change: (Settings) -> Settings) {
        val nap = home.settings.napMinutes
        update { it.copy(settings = change(it.settings)) }
        if (home.settings.napMinutes != nap) clock = NapClock(home.settings.napMinutes)
    }

    fun unhush() {
        hushed = false
        tune()
    }

    private fun tune() {
        speaker.gain = if (hushed) 0f else home.settings.gain
    }

    private fun save(value: Home) {
        scope.launch(clerk) {
            try {
                store.save(value)
            } catch (e: IOException) {
                Log.w("Den", "Not saved: ${e.message}")
            }
        }
    }

    fun go(to: Room) {
        if (to == room) return
        if (to == Room.GROWN_UPS) before = room
        room = to
        if (to.ordinal < 5) update { it.copy(room = to.name) }
    }

    fun meet(animal: Animal) {
        update { it.copy(friend = animal.name) }
        room = Room.FRIEND
    }

    fun show(animal: Animal) = update { it.copy(friend = animal.name) }

    /** Rings the number that was tapped in, or gives everyone a turn when there is none. */
    fun ring() {
        caller = PhoneBook.friend(home.number) ?: PhoneBook.surprise(home.calls)
        room = Room.CALL
    }

    fun leaveGrownUps() {
        room = if (before == Room.CALL || before == Room.GROWN_UPS) Room.PHONE else before
    }

    fun tick(millis: Long) {
        if (!here || room == Room.GROWN_UPS || home.settings.napMinutes == 0) return
        clock = clock.tick(millis)
        if (clock.asleep && room != Room.NIGHT) go(Room.NIGHT)
    }

    fun playMore() {
        clock = NapClock(home.settings.napMinutes)
    }

    fun touch(view: View) {
        if (home.settings.touch) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    companion object {
        @Volatile private var only: Den? = null
        fun of(context: Context): Den = only ?: synchronized(this) { only ?: Den(context.applicationContext).also { only = it } }
    }
}

val LocalDen = staticCompositionLocalOf<Den> { error("no den") }

/** True in the evening, when the phone is in dark mode: the felt gets deep and the lamp low. */
val LocalEvening = staticCompositionLocalOf { false }
