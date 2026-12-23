package com.inkfernstudio.streettospace

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.SoundPool
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.staticCompositionLocalOf
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

val LocalFeel = staticCompositionLocalOf<Feel> { error("no Feel") }

private enum class Tone { COIN, BUY, STEP, TAP, NO, YES, WHOOSH, FANFARE, RUSH, KNOCK, PAGE }

/** Sound, music and touch. Everything is worked out in code, and all of it is quiet while the phone plays something else. */
class Feel(private val view: View) {
    var sound = true
    var touch = true
    var music = true
        set(value) {
            field = value
            if (value) play() else hush()
        }

    private val context: Context = view.context.applicationContext
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val game = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    private val pool = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(game).build()
    private val ids = IntArray(Tone.entries.size)
    private var track: AudioTrack? = null
    private var awake = false
    private var last = 0L
    private var run = 0

    init {
        scope.launch {
            for (tone in Tone.entries) {
                try {
                    val file = File(context.cacheDir, "s2s-1-${tone.name.lowercase()}.wav")
                    if (!file.exists()) file.writeBytes(Synth.wav(Synth.make(tone.ordinal)))
                    ids[tone.ordinal] = pool.load(file.path, 1)
                } catch (_: IOException) {
                    // No room for the sound: the game goes on without it.
                }
            }
        }
    }

    private fun play(tone: Tone, loud: Float = .6f, rate: Float = 1f) {
        val id = ids[tone.ordinal]
        if (sound && id != 0) pool.play(id, loud, loud, 1, 0, rate.coerceIn(.5f, 2f))
    }

    private fun buzz(kind: Int) {
        if (touch) view.performHapticFeedback(kind)
    }

    /** Fast taps climb a scale, so a good rhythm turns into a tune. */
    fun coin() {
        val now = System.currentTimeMillis()
        run = if (now - last < 450) run + 1 else 0
        last = now
        val scale = intArrayOf(0, 2, 4, 7, 9, 12, 14, 16, 19, 16, 14, 12, 9, 7, 4, 2)
        play(Tone.COIN, .34f, 2f.pow(scale[run % scale.size] / 12f) * .8f)
        buzz(HapticFeedbackConstants.KEYBOARD_TAP)
    }
    fun buy() { play(Tone.BUY, .6f, .94f + Random.nextFloat() * .12f); buzz(HapticFeedbackConstants.VIRTUAL_KEY) }
    fun step() { play(Tone.STEP, .6f); buzz(HapticFeedbackConstants.LONG_PRESS) }
    fun tap() { play(Tone.TAP, .4f); buzz(HapticFeedbackConstants.KEYBOARD_TAP) }
    fun no() { play(Tone.NO, .5f); buzz(HapticFeedbackConstants.CLOCK_TICK) }
    fun yes() { play(Tone.YES, .6f); buzz(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY) }
    fun whoosh() = play(Tone.WHOOSH, .6f)
    fun fanfare() { play(Tone.FANFARE, .8f); buzz(HapticFeedbackConstants.LONG_PRESS) }
    fun rush() { play(Tone.RUSH, .7f); buzz(HapticFeedbackConstants.LONG_PRESS) }
    fun knock() { play(Tone.KNOCK, .7f); buzz(HapticFeedbackConstants.VIRTUAL_KEY) }
    fun page() = play(Tone.PAGE, .4f)

    /** The tune hurries along with a rush. */
    fun tempo(fast: Boolean) { try { track?.playbackRate = if (fast) (Synth.RATE * 1.26f).toInt() else Synth.RATE } catch (_: IllegalStateException) { } }
    fun gold(row: Int) { play(Tone.COIN, .6f, (.8f + row * .05f).coerceAtMost(2f)); buzz(HapticFeedbackConstants.VIRTUAL_KEY) }

    fun wake() { awake = true; play() }
    fun sleep() { awake = false; hush() }

    private fun play() {
        if (!awake || !music || audio.isMusicActive) return
        track?.let { it.play(); return }
        scope.launch {
            val tune = Synth.tune()
            val pcm = ShortArray(tune.size) { (tune[it] * Short.MAX_VALUE).toInt().toShort() }
            val made = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(Synth.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.size * 2).build()
            made.write(pcm, 0, pcm.size)
            if (made.state != AudioTrack.STATE_INITIALIZED) { made.release(); return@launch }
            made.setLoopPoints(0, pcm.size, -1)
            made.setVolume(.20f)
            view.post { if (track == null) { track = made; if (awake && music) made.play() } else made.release() }
        }
    }

    private fun hush() { track?.pause() }

    fun close() {
        scope.cancel()
        pool.release()
        track?.release()
        track = null
    }
}

private object Synth {
    const val RATE = 22_050
    private fun f(note: Int) = 440f * 2f.pow((note - 69) / 12f)

    fun make(tone: Int): FloatArray = when (Tone.entries[tone]) {
        Tone.COIN -> song(.32f) { mix(it, bell(.3f, 1050f, 13f), 0f, .7f); mix(it, bell(.26f, 1575f, 15f), .035f, .5f) }
        Tone.BUY -> song(.3f) { mix(it, thud(.16f, 170f), 0f, .9f); mix(it, bell(.24f, 660f, 12f), .03f, .4f); mix(it, bell(.22f, 990f, 14f), .07f, .4f) }
        Tone.STEP -> song(.9f) { o -> listOf(67, 71, 74, 79).forEachIndexed { i, n -> mix(o, bell(.6f, f(n), 6f), i * .07f, .55f) } }
        Tone.TAP -> thud(.06f, 420f)
        Tone.NO -> song(.24f) { mix(it, thud(.1f, 210f), 0f, .8f); mix(it, thud(.1f, 170f), .1f, .8f) }
        Tone.YES -> song(.55f) { mix(it, bell(.4f, f(72), 8f), 0f, .6f); mix(it, bell(.42f, f(79), 7f), .1f, .6f) }
        Tone.WHOOSH -> { val r = Random(4); var low = 0f; FloatArray((RATE * 1.1f).toInt()) { i -> val t = i / (RATE * 1.1f); low += ((r.nextFloat() * 2 - 1) - low) * (.03f + .22f * sin(PI.toFloat() * t)); low * sin(PI.toFloat() * t).pow(1.5f) * 1.6f } }
        Tone.FANFARE -> song(2.4f) { o -> listOf(60 to 0f, 64 to .14f, 67 to .28f, 72 to .42f, 71 to .74f, 72 to .9f, 76 to 1.06f, 79 to 1.06f, 84 to 1.22f).forEach { (n, at) -> mix(o, brass(.9f, f(n)), at, .42f) }; mix(o, thud(.3f, 90f), .42f, .8f); mix(o, thud(.3f, 90f), 1.06f, .9f) }
        Tone.RUSH -> song(.9f) { o -> for (i in 0..7) mix(o, bell(.3f, f(67 + intArrayOf(0, 4, 7, 12, 16, 19, 24, 28)[i]), 10f), i * .05f, .45f) }
        Tone.KNOCK -> song(.5f) { o -> for (at in listOf(0f, .15f, .3f)) mix(o, thud(.12f, 240f), at, .9f) }
        Tone.PAGE -> { val r = Random(2); FloatArray((RATE * .16f).toInt()) { i -> val t = i / (RATE * .16f); (r.nextFloat() * 2 - 1) * sin(PI.toFloat() * t).pow(2) * (1 - t) * .5f } }
    }

    /** A calm tune of eight bars that goes round: soft plucked chords, a bass and a wandering melody. */
    fun tune(): FloatArray {
        val beat = .5f
        val bars = listOf(intArrayOf(48, 60, 64, 67, 71), intArrayOf(45, 57, 60, 64, 67), intArrayOf(41, 57, 60, 65, 69), intArrayOf(43, 59, 62, 67, 71))
        val total = (RATE * beat * 4 * 16).toInt()
        val out = FloatArray(total)
        val r = Random(21)
        val high = intArrayOf(72, 74, 76, 79, 81, 84)
        var at = 2
        for (bar in 0 until 16) {
            val c = bars[bar % 4]
            val t0 = bar * 4 * beat
            loop(out, soft(1.9f, f(c[0] - 12)), t0, .55f)
            loop(out, soft(1.2f, f(c[0] - 5)), t0 + 2 * beat, .3f)
            for (i in 0 until 8) loop(out, bell(.9f, f(c[1 + intArrayOf(0, 2, 1, 3, 2, 1, 3, 2)[i]]), 4.5f), t0 + i * beat / 2, if (i % 2 == 0) .16f else .10f)
            if (bar % 8 !in 6..7) for (i in 0 until 4) if (r.nextFloat() < .62f) {
                at = (at + r.nextInt(-1, 2) * (1 + r.nextInt(2))).coerceIn(0, high.lastIndex)
                loop(out, bell(1.2f, f(high[at]), 3.4f), t0 + i * beat + if (r.nextFloat() < .3f) beat / 2 else 0f, .20f)
            }
        }
        val peak = out.maxOf { abs(it) }.coerceAtLeast(.01f)
        for (i in out.indices) out[i] = out[i] / peak * .85f
        return out
    }

    private fun song(seconds: Float, fill: (FloatArray) -> Unit) = FloatArray((RATE * seconds).toInt()).also(fill)
    private fun bell(seconds: Float, pitch: Float, fade: Float) = FloatArray((RATE * seconds).toInt()) { i ->
        val t = i / RATE.toFloat(); val w = 2 * PI.toFloat() * pitch * t
        (sin(w) + .35f * sin(w * 2.01f) * exp(-t * fade) + .16f * sin(w * 4.1f) * exp(-t * fade * 2)) * exp(-t * fade) * (t * 400).coerceAtMost(1f) * .6f
    }
    private fun soft(seconds: Float, pitch: Float) = FloatArray((RATE * seconds).toInt()) { i -> val t = i / RATE.toFloat(); val w = 2 * PI.toFloat() * pitch * t; (sin(w) + .3f * sin(2 * w)) * exp(-t * 1.6f) * (t * 60).coerceAtMost(1f) * .7f }
    private fun brass(seconds: Float, pitch: Float) = FloatArray((RATE * seconds).toInt()) { i -> val t = i / RATE.toFloat(); val w = 2 * PI.toFloat() * pitch * t; var s = 0f; for (h in 1..5) s += sin(w * h) / h; s * (t * 40).coerceAtMost(1f) * exp(-t * 2.6f) * .5f }
    private fun thud(seconds: Float, pitch: Float): FloatArray { val r = Random(pitch.toInt()); return FloatArray((RATE * seconds).toInt()) { i -> val t = i / RATE.toFloat(); (sin(2 * PI.toFloat() * pitch * t * (1 - t)) * exp(-t * 26) + (r.nextFloat() * 2 - 1) * exp(-t * 220) * .5f) * .8f } }
    private fun mix(out: FloatArray, add: FloatArray, at: Float, loud: Float) { val s = (at * RATE).toInt(); for (i in add.indices) if (s + i < out.size) out[s + i] += add[i] * loud }
    private fun loop(out: FloatArray, add: FloatArray, at: Float, loud: Float) { val s = (at * RATE).toInt(); for (i in add.indices) out[(s + i) % out.size] += add[i] * loud }

    fun wav(samples: FloatArray): ByteArray {
        val peak = samples.maxOf { abs(it) }.coerceAtLeast(.01f)
        val bytes = ByteBuffer.allocate(44 + samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        bytes.put("RIFF".toByteArray()).putInt(36 + samples.size * 2).put("WAVEfmt ".toByteArray())
        bytes.putInt(16).putShort(1).putShort(1).putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
        bytes.put("data".toByteArray()).putInt(samples.size * 2)
        for (s in samples) bytes.putShort((s / peak * .85f * Short.MAX_VALUE).toInt().toShort())
        return bytes.array()
    }
}
