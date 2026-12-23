package com.inkfernstudio.shiftcalendar.alarm

import android.content.Context
import android.util.Log
import com.inkfernstudio.shiftcalendar.domain.AlarmEvent
import com.inkfernstudio.shiftcalendar.domain.AppJson
import com.inkfernstudio.shiftcalendar.domain.PlannedAlarm
import com.inkfernstudio.shiftcalendar.domain.Settings
import java.io.File
import java.io.IOException
import kotlinx.serialization.builtins.ListSerializer

/**
 * What the alarms need before the first unlock after a restart. It lives in storage that is readable then,
 * so it holds only shift names and times, nothing else.
 */
object AlarmBook {
    private const val TAG = "AlarmBook"
    private val alarms = ListSerializer(PlannedAlarm.serializer())
    private val events = ListSerializer(AlarmEvent.serializer())

    private fun folder(context: Context) = context.createDeviceProtectedStorageContext().filesDir

    private fun <T> read(file: File, read: (String) -> T): T? = try {
        if (file.exists()) read(file.readText()) else null
    } catch (e: IOException) {
        Log.w(TAG, "${file.name}: ${e.message}"); null
    } catch (e: IllegalArgumentException) {
        Log.w(TAG, "${file.name}: ${e.message}"); null
    }

    private fun write(file: File, text: String) {
        try {
            val temp = File(file.path + ".tmp")
            temp.writeText(text)
            if (!temp.renameTo(file)) file.writeText(text)
        } catch (e: IOException) {
            Log.e(TAG, "${file.name}: ${e.message}")
        }
    }

    @Synchronized
    fun planned(context: Context): List<PlannedAlarm> = read(File(folder(context), "alarms.json")) { AppJson.decodeFromString(alarms, it) }.orEmpty()

    @Synchronized
    fun savePlanned(context: Context, list: List<PlannedAlarm>) = write(File(folder(context), "alarms.json"), AppJson.encodeToString(alarms, list))

    /** Snoozed and test alarms. They don't come from the roster. */
    @Synchronized
    fun extra(context: Context): List<PlannedAlarm> = read(File(folder(context), "extra.json")) { AppJson.decodeFromString(alarms, it) }.orEmpty()

    @Synchronized
    fun saveExtra(context: Context, list: List<PlannedAlarm>) = write(File(folder(context), "extra.json"), AppJson.encodeToString(alarms, list))

    /** An alarm that has gone off is taken out. What is still here after its time was missed. */
    @Synchronized
    fun done(context: Context, id: String) {
        savePlanned(context, planned(context).filterNot { it.id == id })
        saveExtra(context, extra(context).filterNot { it.id == id })
    }

    @Synchronized
    fun saveSettings(context: Context, settings: Settings) =
        write(File(folder(context), "sound.json"), AppJson.encodeToString(Settings.serializer(), settings))

    @Synchronized
    fun settings(context: Context): Settings = read(File(folder(context), "sound.json")) { AppJson.decodeFromString(Settings.serializer(), it) } ?: Settings()

    @Synchronized
    fun note(context: Context, event: AlarmEvent) {
        val file = File(folder(context), "events.json")
        val list = read(file) { AppJson.decodeFromString(events, it) }.orEmpty()
        write(file, AppJson.encodeToString(events, list + event))
    }

    @Synchronized
    fun takeEvents(context: Context): List<AlarmEvent> {
        val file = File(folder(context), "events.json")
        val list = read(file) { AppJson.decodeFromString(events, it) }.orEmpty()
        file.delete()
        return list
    }

    fun readLog(text: String): List<AlarmEvent> = AppJson.decodeFromString(events, text)
    fun writeLog(list: List<AlarmEvent>): String = AppJson.encodeToString(events, list)
}
