package com.inkfernstudio.shiftcalendar.alarm

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import com.inkfernstudio.shiftcalendar.data.Store
import com.inkfernstudio.shiftcalendar.domain.AlarmEvent
import com.inkfernstudio.shiftcalendar.domain.AlarmResult
import com.inkfernstudio.shiftcalendar.domain.AppJson
import com.inkfernstudio.shiftcalendar.domain.PlannedAlarm
import java.io.IOException
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Rings until the user stops or snoozes it, or ten minutes are over. */
class RingService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var tone: Tone? = null
    private var wake: PowerManager.WakeLock? = null
    private var attempt = 0
    private var startedAt = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            START -> {
                val alarm = intent.getStringExtra(Planner.ALARM)
                    ?.let { runCatching { AppJson.decodeFromString(PlannedAlarm.serializer(), it) }.getOrNull() }
                if (alarm != null) ring(alarm, intent.getIntExtra(Planner.ATTEMPT, 0)) else if (_ringing.value == null) stopSelf()
            }
            STOP -> finish(AlarmResult.STOPPED)
            SNOOZE -> snooze(intent.getIntExtra(MINUTES, AlarmBook.settings(this).snoozeMinutes))
            else -> if (_ringing.value == null) stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun ring(alarm: PlannedAlarm, attempt: Int) {
        // A second alarm while one is ringing takes its place. The first one did wake the user.
        _ringing.value?.let { note(it, AlarmResult.STOPPED) }
        this.attempt = attempt
        startedAt = System.currentTimeMillis()
        val notice = Notices.ringing(this, alarm)
        if (Build.VERSION.SDK_INT >= 34) startForeground(Notices.RINGING_ID, notice, ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED)
        else startForeground(Notices.RINGING_ID, notice)
        _ringing.value = alarm
        note(alarm, AlarmResult.RINGING)
        if (wake == null) {
            wake = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "shift:ringing").apply { acquire(LENGTH + 60_000) }
        }
        quiet()
        makeNoise()
        handler.postDelayed(::nobodyThere, LENGTH)
    }

    private val inCall: Boolean
        get() = getSystemService(AudioManager::class.java).mode.let { it == AudioManager.MODE_IN_CALL || it == AudioManager.MODE_IN_COMMUNICATION }

    private fun makeNoise() {
        val settings = AlarmBook.settings(this)
        if (settings.vibrate || inCall) vibrate()
        if (inCall) {
            // Only buzz during a call, and look again every few seconds.
            handler.postDelayed({ if (_ringing.value != null) makeNoise() }, 4_000)
            return
        }
        val uri = settings.soundUri
        if (uri == null || !playFile(Uri.parse(uri))) tone = Tone(settings.sound).also { it.play(loop = true) }
        rise(SystemClock.elapsedRealtime())
    }

    private fun playFile(uri: Uri): Boolean = try {
        player = MediaPlayer().apply {
            setAudioAttributes(ALARM_SOUND)
            setDataSource(this@RingService, uri)
            isLooping = true
            setVolume(0.1f, 0.1f)
            prepare()
            start()
        }
        true
    } catch (e: IOException) {
        Log.w(TAG, "The chosen sound can't be played", e); false
    } catch (e: SecurityException) {
        Log.w(TAG, "The chosen sound can't be opened", e); false
    } catch (e: IllegalStateException) {
        Log.w(TAG, "The chosen sound can't be played", e); false
    }

    /** From quiet to full in twenty seconds. */
    private fun rise(since: Long) {
        val part = ((SystemClock.elapsedRealtime() - since) / 20_000f).coerceIn(0f, 1f)
        val volume = 0.12f + 0.88f * part * part
        tone?.volume(volume)
        runCatching { player?.setVolume(volume, volume) }
        if (part < 1f) handler.postDelayed({ rise(since) }, 250)
    }

    private fun vibrate() {
        val vibrator = getSystemService(Vibrator::class.java) ?: return
        val effect = VibrationEffect.createWaveform(longArrayOf(0, 500, 400, 500, 1200), 0)
        if (Build.VERSION.SDK_INT >= 33) vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        else @Suppress("DEPRECATION") vibrator.vibrate(effect, ALARM_SOUND)
    }

    private fun nobodyThere() {
        val alarm = _ringing.value ?: return
        if (attempt < 3) {
            Planner.addExtra(this, again(alarm, 5, attempt + 1))
        } else {
            Notices.missed(this, alarm, phoneOff = false)
        }
        finish(AlarmResult.MISSED)
    }

    private fun again(alarm: PlannedAlarm, minutes: Int, attempt: Int) =
        alarm.copy(id = alarm.id.substringBefore("|try") + "|try$attempt", at = System.currentTimeMillis() + minutes * 60_000L)

    private fun snooze(minutes: Int) {
        val alarm = _ringing.value ?: return stopSelf()
        // Snoozing shows that somebody is awake, so the count of missed tries starts again.
        Planner.addExtra(this, again(alarm, minutes, 0))
        finish(AlarmResult.SNOOZED)
    }

    private fun finish(result: AlarmResult) {
        _ringing.value?.let { note(it, result) }
        _ringing.value = null
        quiet()
        stopForeground(STOP_FOREGROUND_REMOVE)
        getSystemService(NotificationManager::class.java).cancel(Notices.RINGING_ID)
        val app = applicationContext
        thread { Store.collectLog(app) }
        stopSelf()
    }

    private fun note(alarm: PlannedAlarm, result: AlarmResult) =
        AlarmBook.note(this, AlarmEvent(alarm.id, alarm.title, alarm.kind, alarm.at, startedAt, result))

    private fun quiet() {
        handler.removeCallbacksAndMessages(null)
        runCatching { player?.release() }
        player = null
        tone?.stop()
        tone = null
        getSystemService(Vibrator::class.java)?.cancel()
    }

    override fun onDestroy() {
        quiet()
        wake?.takeIf { it.isHeld }?.release()
        wake = null
        _ringing.value = null
        super.onDestroy()
    }

    companion object {
        const val START = "com.inkfernstudio.shiftcalendar.START"
        const val STOP = "com.inkfernstudio.shiftcalendar.STOP"
        const val SNOOZE = "com.inkfernstudio.shiftcalendar.SNOOZE"
        const val MINUTES = "minutes"
        private const val TAG = "RingService"
        private const val LENGTH = 10 * 60_000L
        val ALARM_SOUND: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()

        private val _ringing = MutableStateFlow<PlannedAlarm?>(null)
        val ringing: StateFlow<PlannedAlarm?> = _ringing

        fun start(context: Context, alarm: PlannedAlarm, attempt: Int) {
            val intent = Intent(context, RingService::class.java).setAction(START)
                .putExtra(Planner.ALARM, AppJson.encodeToString(PlannedAlarm.serializer(), alarm)).putExtra(Planner.ATTEMPT, attempt)
            try {
                context.startForegroundService(intent)
            } catch (e: IllegalStateException) {
                // Android refused to start it. A loud notification is better than nothing.
                Log.e(TAG, "Couldn't start ringing", e)
                Notices.missed(context, alarm, phoneOff = false)
            }
        }

        fun act(context: Context, action: String, minutes: Int? = null) {
            context.startService(Intent(context, RingService::class.java).setAction(action).apply { minutes?.let { putExtra(MINUTES, it) } })
        }
    }
}
