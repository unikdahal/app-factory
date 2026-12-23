package com.inkfernstudio.shiftcalendar.data

import android.content.Context
import android.os.UserManager
import android.util.Log
import com.inkfernstudio.shiftcalendar.alarm.AlarmBook
import com.inkfernstudio.shiftcalendar.alarm.Planner
import com.inkfernstudio.shiftcalendar.domain.AppData
import com.inkfernstudio.shiftcalendar.domain.Backup
import com.inkfernstudio.shiftcalendar.domain.FileRefused
import com.inkfernstudio.shiftcalendar.domain.History
import com.inkfernstudio.shiftcalendar.domain.Removed
import com.inkfernstudio.shiftcalendar.domain.Roster
import com.inkfernstudio.shiftcalendar.domain.Settings
import com.inkfernstudio.shiftcalendar.domain.add
import com.inkfernstudio.shiftcalendar.domain.only
import com.inkfernstudio.shiftcalendar.domain.readBackup
import com.inkfernstudio.shiftcalendar.domain.record
import com.inkfernstudio.shiftcalendar.domain.removeJob
import com.inkfernstudio.shiftcalendar.domain.tidySkipped
import com.inkfernstudio.shiftcalendar.domain.writeBackup
import com.inkfernstudio.shiftcalendar.widget.Widgets
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Instant
import java.time.LocalDate
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The one place that holds the user's data. It is a single document with a checksum: small, because patterns are
 * calculated and never written out day by day. The same file is what Android backs up.
 */
object Store {
    private const val TAG = "Store"
    private const val DAY = 24 * 60 * 60_000L
    private lateinit var app: Context
    private val writer = Executors.newSingleThreadScheduledExecutor()
    private val _data = MutableStateFlow(AppData())
    private val _history = MutableStateFlow(History(Roster()))
    private var opened = false

    val data: StateFlow<AppData> = _data
    val history: StateFlow<History> = _history
    val now: AppData get() = _data.value

    /** True when Android put back a backup before the first start on this phone. */
    var restored = false
        private set

    private val file get() = File(app.filesDir, "roster.json")
    private val previous get() = File(app.filesDir, "roster.previous.json")
    private val safety get() = File(app.filesDir, "before-restore.json")
    private val prefs get() = app.getSharedPreferences("phone", Context.MODE_PRIVATE)

    fun unlocked(context: Context): Boolean = context.getSystemService(UserManager::class.java).isUserUnlocked

    /** Reads the file once. Does nothing while the phone is still locked after a restart. */
    @Synchronized
    fun open(context: Context): Boolean {
        if (opened) return true
        if (!unlocked(context)) return false
        app = context.applicationContext
        val loaded = read(file) ?: read(previous)
        restored = loaded != null && !prefs.getBoolean("opened", false)
        prefs.edit().putBoolean("opened", true).apply()
        val time = System.currentTimeMillis()
        val clean = (loaded ?: AppData()).let { d ->
            d.copy(
                roster = d.roster.tidySkipped(LocalDate.now()),
                removed = d.removed.filter { time - it.at < 30 * DAY },
                log = logFile.takeIf { it.exists() }?.let { runCatching { AlarmBook.readLog(it.readText()) }.getOrNull() }.orEmpty(),
            )
        }
        _data.value = if (restored) clean.copy(settings = clean.settings.copy(alarmsReady = false)) else clean
        _history.value = History(clean.roster)
        opened = true
        return true
    }

    private val logFile get() = File(app.filesDir, "alarm-log.json")

    private fun read(from: File): AppData? {
        if (!from.exists()) return null
        return try {
            readBackup(from.readText()).data
        } catch (e: FileRefused) {
            Log.w(TAG, "${from.name}: ${e.problem}")
            from.copyTo(File(from.path + ".bad"), overwrite = true)
            null
        } catch (e: IOException) {
            Log.w(TAG, "${from.name}: ${e.message}")
            null
        }
    }

    /** Changes the roster. Saved, planned and shown in widgets at once, and it can be undone. */
    @Synchronized
    fun edit(change: (Roster) -> Roster) {
        val next = change(now.roster)
        if (next == now.roster) return
        _history.value = _history.value.copy(now = now.roster).push(next)
        put(now.copy(roster = next))
    }

    @Synchronized
    fun undo() {
        _history.value = _history.value.undo()
        put(now.copy(roster = _history.value.now))
    }

    @Synchronized
    fun redo() {
        _history.value = _history.value.redo()
        put(now.copy(roster = _history.value.now))
    }

    /** Goes back to an earlier roster, and can itself be undone. */
    fun back(to: Roster) = edit { to }

    @Synchronized
    fun settings(change: (Settings) -> Settings) = put(now.copy(settings = change(now.settings)))

    @Synchronized
    fun removeJob(jobId: Long) {
        val job = now.roster.job(jobId) ?: return
        val piece = Removed(job.name, System.currentTimeMillis(), now.roster.only(jobId))
        edit { it.removeJob(jobId) }
        put(now.copy(removed = now.removed + piece))
    }

    @Synchronized
    fun bringBack(item: Removed) {
        // Its ids are still free, because ids are never used twice.
        edit { r ->
            r.copy(
                jobs = r.jobs + item.piece.jobs, types = r.types + item.piece.types, patterns = r.patterns + item.piece.patterns,
                uses = r.uses + item.piece.uses, changes = (r.changes + item.piece.changes).sortedBy { it.date },
                pay = r.pay + item.piece.pay, payslips = r.payslips + item.piece.payslips,
            )
        }
        put(now.copy(removed = now.removed - item))
    }

    @Synchronized
    fun restore(backup: Backup, replace: Boolean) {
        safety.writeText(writeBackup(now, Instant.now()))
        val data = if (replace) backup.data.copy(log = now.log, settings = backup.data.settings.copy(alarmsReady = false, setUp = true))
        else now.copy(roster = now.roster.add(backup.data.roster), settings = now.settings.copy(setUp = true))
        _history.value = History(data.roster)
        put(data)
    }

    /** The data from before the last restore, for seven days. */
    fun safetyCopy(): Backup? =
        safety.takeIf { it.exists() && System.currentTimeMillis() - it.lastModified() < 7 * DAY }
            ?.let { runCatching { readBackup(it.readText()) }.getOrNull() }

    @Synchronized
    fun undoRestore() {
        val old = safetyCopy() ?: return
        safety.delete()
        _history.value = History(old.data.roster)
        put(old.data.copy(log = now.log))
    }

    fun backupText(): String = writeBackup(now, Instant.now())

    @Synchronized
    fun backedUp() = put(now.copy(lastBackup = System.currentTimeMillis()))

    @Synchronized
    fun deleteAll() {
        listOf(safety, logFile, previous).forEach { it.delete() }
        _history.value = History(Roster())
        put(AppData())
    }

    /** Takes over what the alarms wrote down, also before the phone was unlocked. */
    @Synchronized
    fun collectLog(context: Context) {
        if (!open(context)) return
        val events = AlarmBook.takeEvents(context)
        if (events.isEmpty()) return
        val log = events.fold(now.log) { list, e -> list.record(e) }
        _data.value = now.copy(log = log)
        writer.execute { runCatching { logFile.writeText(AlarmBook.writeLog(log)) } }
    }

    private fun put(next: AppData) {
        val rosterChanged = next.roster != now.roster || next.settings != now.settings
        _data.value = next
        writer.execute(::write)
        if (rosterChanged) planSoon()
    }

    private var written: AppData? = null

    private fun write() {
        val value = now
        if (value === written) return
        try {
            val temp = File(file.path + ".tmp")
            temp.writeText(writeBackup(value, Instant.now()))
            if (file.exists()) file.copyTo(previous, overwrite = true)
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            written = value
        } catch (e: IOException) {
            Log.e(TAG, "Couldn't save", e)
        }
    }

    private var planning: java.util.concurrent.ScheduledFuture<*>? = null

    /** Painting makes many small changes, so alarms and widgets follow a moment later, together. */
    private fun planSoon() {
        planning?.cancel(false)
        planning = writer.schedule({
            Planner.plan(app)
            Widgets.update(app)
        }, 250, TimeUnit.MILLISECONDS)
    }
}
