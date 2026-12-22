package com.inkfernstudio.glowcolouring

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.SystemClock
import com.inkfernstudio.glowcolouring.logic.Voice
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * The app's sounds. They're worked out once, kept in the cache folder and played from memory. While the family's own
 * music is playing, the app stays quiet.
 */
class Chimes(context: Context, scope: CoroutineScope) {
    private val manager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val pool = SoundPool.Builder()
        .setMaxStreams(10)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .build()
    private val ready = ConcurrentHashMap<Int, Voice.Kind>()
    private val sounds = ConcurrentHashMap<Pair<Int, Voice.Kind>, Int>()
    private var last = 0L
    private var others = false

    var on = true

    init {
        pool.setOnLoadCompleteListener { _, id, status -> if (status == 0) ready[id] = Voice.Kind.PLUCK }
        val folder = File(context.cacheDir, "sounds-1")
        scope.launch(Dispatchers.IO) {
            try {
                folder.mkdirs()
                for (kind in Voice.Kind.entries) for (step in 0 until STEPS) {
                    val note = com.inkfernstudio.glowcolouring.logic.Tune.scale(step)
                    val file = File(folder, "${kind.name}-$note.wav")
                    if (!file.exists()) {
                        val fresh = File(folder, file.name + ".tmp")
                        fresh.writeBytes(wav(Voice.render(note, kind)))
                        fresh.renameTo(file)
                    }
                    sounds[note to kind] = pool.load(file.path, 1)
                }
            } catch (_: IOException) {
                // No room for sounds. The app works without them.
            }
        }
    }

    fun play(note: Int, kind: Voice.Kind = Voice.Kind.PLUCK, volume: Float = 1f) {
        if (!on) return
        val now = SystemClock.elapsedRealtime()
        // Our own notes count as music too, so only ask after a quiet moment.
        if (now - last > 2500) others = manager.isMusicActive
        if (others) return
        val id = sounds[note to kind] ?: return
        if (id !in ready) return
        last = now
        pool.play(id, volume, volume, 1, 0, 1f)
    }

    fun close() = pool.release()

    private fun wav(sound: ShortArray): ByteArray {
        val bytes = sound.size * 2
        val out = ByteBuffer.allocate(44 + bytes).order(ByteOrder.LITTLE_ENDIAN)
        out.put("RIFF".toByteArray()).putInt(36 + bytes).put("WAVEfmt ".toByteArray())
        out.putInt(16).putShort(1).putShort(1).putInt(Voice.RATE).putInt(Voice.RATE * 2).putShort(2).putShort(16)
        out.put("data".toByteArray()).putInt(bytes)
        for (value in sound) out.putShort(value)
        return out.array()
    }

    private companion object {
        const val STEPS = 16
    }
}
