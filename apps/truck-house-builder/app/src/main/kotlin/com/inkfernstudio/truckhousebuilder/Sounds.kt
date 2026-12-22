package com.inkfernstudio.truckhousebuilder

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.SoundPool
import android.util.Log
import com.inkfernstudio.truckhousebuilder.logic.Truck
import com.inkfernstudio.truckhousebuilder.sound.Sfx
import com.inkfernstudio.truckhousebuilder.sound.Synth
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** Works out every sound once, off the main thread, and plays them. */
class Sounds(private val context: Context) {
    var sound = true
        set(on) { field = on; if (!on) motor(0f) }
    var music = true
        set(on) { field = on; if (on) startMusic() else stopMusic() }

    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    private val pool = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(attributes).build()
    private val worker: ExecutorService = Executors.newSingleThreadExecutor()
    private val ready = ConcurrentHashMap<Any, Int>()
    private var engine = 0
    private var tune: AudioTrack? = null
    @Volatile private var awake = false

    init {
        worker.execute {
            try {
                Sfx.entries.forEach { load(it, it.name, Synth.make(it)) }
                Truck.entries.forEach { load(it, "horn${it.name}", Synth.horn(it)) }
                load(MOTOR, "motor", Synth.motor())
            } catch (e: IOException) {
                Log.w(TAG, "No sound: ${e.message}")
            }
        }
    }

    private fun load(key: Any, name: String, samples: ShortArray) {
        val folder = File(context.cacheDir, "sounds$VERSION").apply { mkdirs() }
        val file = File(folder, "$name.wav")
        if (!file.exists()) {
            val part = File(folder, "$name.part")
            part.writeBytes(wav(samples))
            part.renameTo(file)
        }
        ready[key] = pool.load(file.path, 1)
    }

    fun play(s: Sfx, pitch: Float, loud: Float) {
        if (sound) ready[s]?.let { pool.play(it, 0.7f * loud, 0.7f * loud, 1, 0, pitch.coerceIn(0.5f, 2f)) }
    }

    fun honk(t: Truck) {
        if (sound) ready[t]?.let { pool.play(it, 0.7f, 0.7f, 2, 0, 1f) }
    }

    fun motor(speed: Float) {
        if (speed <= 0f || !sound || !awake) {
            if (engine != 0) pool.stop(engine)
            engine = 0
            return
        }
        if (engine == 0) engine = ready[MOTOR]?.let { pool.play(it, 0.2f, 0.2f, 0, -1, 0.7f) } ?: 0
        if (engine != 0) {
            pool.setRate(engine, 0.6f + speed * 0.75f)
            pool.setVolume(engine, 0.1f + 0.16f * speed, 0.1f + 0.16f * speed)
        }
    }

    fun wake() {
        awake = true
        pool.autoResume()
        startMusic()
    }

    fun sleep() {
        awake = false
        motor(0f)
        pool.autoPause()
        stopMusic()
    }

    /** Never plays over music that is already on. */
    private fun startMusic() {
        if (!music || !awake || context.getSystemService(AudioManager::class.java)?.isMusicActive == true) return
        worker.execute {
            try {
                val track = tune ?: tape(Synth.music()).also { tune = it }
                if (awake && music) { track.setVolume(0.32f); track.play() }
            } catch (e: IllegalStateException) {
                Log.w(TAG, "No music: ${e.message}")
            } catch (e: UnsupportedOperationException) {
                Log.w(TAG, "No music: ${e.message}")
            }
        }
    }

    private fun stopMusic() {
        if (!worker.isShutdown) worker.execute { tune?.let { if (it.playState == AudioTrack.PLAYSTATE_PLAYING) it.pause() } }
    }

    private fun tape(samples: ShortArray): AudioTrack = AudioTrack.Builder()
        .setAudioAttributes(attributes)
        .setAudioFormat(AudioFormat.Builder().setSampleRate(Synth.RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
        .setTransferMode(AudioTrack.MODE_STATIC)
        .setBufferSizeInBytes(samples.size * 2)
        .build()
        .apply { write(samples, 0, samples.size); setLoopPoints(0, samples.size, -1) }

    fun close() {
        awake = false
        worker.execute { tune?.release(); tune = null }
        worker.shutdown()
        pool.release()
    }

    private fun wav(samples: ShortArray): ByteArray {
        val size = samples.size * 2
        val b = ByteBuffer.allocate(44 + size).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()).putInt(36 + size).put("WAVEfmt ".toByteArray()).putInt(16)
            .putShort(1).putShort(1).putInt(Synth.RATE).putInt(Synth.RATE * 2).putShort(2).putShort(16)
            .put("data".toByteArray()).putInt(size)
        samples.forEach { b.putShort(it) }
        return b.array()
    }

    private companion object {
        const val TAG = "Sounds"
        const val MOTOR = "motor"

        /** Goes up when a sound changes, so an old file isn't played. */
        const val VERSION = 1
    }
}
