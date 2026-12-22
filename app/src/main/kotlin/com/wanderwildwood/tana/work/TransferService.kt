package com.wanderwildwood.tana.work

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import com.wanderwildwood.tana.MainActivity
import com.wanderwildwood.tana.R
import com.wanderwildwood.tana.store.Brought
import com.wanderwildwood.tana.store.BroughtStore
import com.wanderwildwood.tana.store.Entry
import com.wanderwildwood.tana.store.LocalStore
import com.wanderwildwood.tana.store.Loc
import com.wanderwildwood.tana.store.Stores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/** What a fetched file is for, once it is on the phone. */
enum class Purpose { OPEN, OPEN_WITH, SHARE, INSTALL, BROWSE, VIEW, PICK, PRINT }

/** One piece of work for the service. */
sealed interface Job {
    data class Paste(val sources: List<Entry>, val dest: Loc, val mode: Mode, val clash: Clash) : Job
    data class Delete(val entries: List<Entry>) : Job
    data class Fetch(val entries: List<Entry>, val purpose: Purpose) : Job
    data class Compress(val sources: List<Entry>, val dest: Loc, val name: String) : Job
    /** Files picked in Android's file picker, into [dest]; names already there are kept and the new ones numbered. */
    data class Bring(val picks: List<Brought>, val dest: Loc) : Job
    /** An archive's contents beside it: its one top folder as it is, or several things in a folder named after it. */
    data class Extract(val archive: Entry, val dest: Loc) : Job
}

sealed interface Work {
    data object Idle : Work
    data class Running(val job: Job, val progress: Progress?) : Work
    data class Finished(val job: Job, val outcome: Outcome, val fetched: List<File> = emptyList()) : Work
    data class Failed(val job: Job, val problem: Throwable) : Work
    data class Stopped(val job: Job) : Work
}

/**
 * The one piece of work under way, where the screens can see it.
 *
 * One at a time. A second copy started while the first is running would halve the speed of
 * both and double the ways the two could trip over each other's files, for no gain the
 * reader would notice on a phone.
 */
object Transfers {
    private val _work = MutableStateFlow<Work>(Work.Idle)
    val work: StateFlow<Work> = _work

    private val cancelled = AtomicBoolean(false)
    @Volatile private var pending: Job? = null

    /** False when something is already running; the screen says so rather than queueing. */
    fun start(context: Context, job: Job): Boolean {
        synchronized(this) {
            if (_work.value is Work.Running) return false
            cancelled.set(false)
            pending = job
            _work.value = Work.Running(job, null)
        }
        context.startForegroundService(Intent(context, TransferService::class.java))
        return true
    }

    fun stop() = cancelled.set(true)

    /** The screen has shown the result; back to nothing. */
    fun seen() {
        synchronized(this) {
            if (_work.value !is Work.Running) _work.value = Work.Idle
        }
    }

    internal fun take(): Job? = synchronized(this) { pending.also { pending = null } }
    internal fun isCancelled() = cancelled.get()
    internal fun post(work: Work) { _work.value = work }
}

/**
 * Runs the work in [Transfers] with a notification up, so it carries on with the screen off
 * or the app put away, and can be stopped from the notification as well as the app.
 */
class TransferService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            Transfers.stop()
            return START_NOT_STICKY
        }
        // Before anything that might return early: a service started in the foreground that
        // does not call this within a few seconds takes the whole app down with it.
        val manager = getSystemService(NotificationManager::class.java)
        channel(this)
        startForeground(NOTIFICATION, notification(getString(R.string.notify_starting), null))

        val job = Transfers.take()
        if (job == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        Thread({ run(job, manager) }, "tana-transfer").start()
        return START_NOT_STICKY
    }

    private fun run(job: Job, manager: NotificationManager) {
        var lastShown = 0L
        // Where a job made of several copies is, as a whole: each copy knows only its own file.
        var shift: (Progress) -> Progress = { it }
        // What a killed process left behind, before this one starts making its own.
        runCatching { PartJournal.sweepLeftovers(this) }
        val transfer = Transfer(
            resolve = Stores::get,
            trash = Trash(Volumes.sharedRoots(this).map(::File)),
            isCancelled = Transfers::isCancelled,
            onPart = { loc, started ->
                if (started) PartJournal.started(this, loc) else PartJournal.done(this, loc)
            },
            onProgress = { reported ->
                val progress = shift(reported)
                // An e-ink panel and a notification shade both pay for every redraw. Once a
                // second, or when a file finishes, is as often as anyone reads it.
                val now = System.currentTimeMillis()
                if (now - lastShown >= 1000) {
                    lastShown = now
                    Transfers.post(Work.Running(job, progress))
                    manager.notify(NOTIFICATION, notification(title(job), progress))
                }
            },
        )
        val result: Work = try {
            when (job) {
                is Job.Paste -> Work.Finished(job, transfer.paste(job.sources, job.dest, job.mode, job.clash))
                is Job.Delete -> Work.Finished(job, transfer.delete(job.entries))
                is Job.Bring -> bring(job, transfer) { shift = it }
                is Job.Fetch -> {
                    val folder = File(cacheDir, "fetched/${System.currentTimeMillis()}")
                    // Two picked from different folders may share a name; each needs its own file.
                    val names = Names.eachUnique(job.entries.map { it.name })
                    val files = job.entries.zip(names).map { (entry, name) ->
                        File(folder, name).also { transfer.fetch(entry, it) }
                    }
                    Work.Finished(job, Outcome(files.size, 0), files)
                }
                is Job.Compress -> {
                    transfer.compress(job.sources, job.dest, job.name)
                    Work.Finished(job, Outcome(job.sources.size, 0))
                }
                is Job.Extract -> {
                    // An archive that is not on the phone is fetched first: a zip has to be
                    // read from the end, which a stream from a server cannot do.
                    val file = if (job.archive.loc.store == LocalStore.ID) {
                        Stores.phone.file(job.archive.loc.path)
                    } else {
                        File(cacheDir, "fetched/${System.currentTimeMillis()}/${job.archive.name}").also { transfer.fetch(job.archive, it) }
                    }
                    val zip = Stores.zip(file)
                    val top = zip.list("")
                    val outcome = if (top.size == 1) {
                        // One thing at the top — most archives are a folder zipped whole — goes
                        // straight beside the archive, numbered if its name is taken, rather than
                        // into a second folder of the same name around it.
                        transfer.paste(top, job.dest, Mode.COPY, Clash.KEEP_BOTH)
                    } else {
                        val to = Stores.get(job.dest.store)
                        val stem = job.archive.name.substringBeforeLast('.', job.archive.name)
                        val folder = job.dest.child(Names.unique(stem) { to.stat(job.dest.child(it).path) != null })
                        to.makeFolder(folder.path)
                        transfer.paste(top, folder, Mode.COPY, Clash.KEEP_BOTH)
                    }
                    Work.Finished(job, outcome)
                }
            }
        } catch (e: Cancelled) {
            Work.Stopped(job)
        } catch (e: Exception) {
            Work.Failed(job, e)
        }
        Transfers.post(result)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun title(job: Job): String = when (job) {
        is Job.Paste -> getString(if (job.mode == Mode.MOVE) R.string.notify_moving else R.string.notify_copying)
        is Job.Delete -> getString(R.string.notify_deleting)
        is Job.Fetch -> getString(R.string.notify_fetching)
        is Job.Compress -> getString(R.string.notify_compressing)
        is Job.Extract -> getString(R.string.notify_extracting)
        is Job.Bring -> getString(R.string.notify_bringing)
    }

    /**
     * Each picked file is its own copy through [transfer], so one that cannot be read does not
     * cost the rest: the others arrive, and the ones that did not are counted. A file whose
     * name is taken in the folder is kept beside it, numbered. Nothing here is kept past the
     * copy: the one-time read the picker gave is used now, in this process, and let go.
     */
    private fun bring(job: Job.Bring, transfer: Transfer, setShift: ((Progress) -> Progress) -> Unit): Work {
        // A file that did not say how big it is is measured first: the copy checks what it
        // wrote against the size, and an unknown one would never match.
        val picks = job.picks.map { pick ->
            if (pick.size >= 0) pick else pick.copy(size = measure(pick))
        }
        val store = BroughtStore(contentResolver, picks)
        Stores.setBrought(store)
        var brought = 0
        var failed = 0
        var firstProblem: Exception? = null
        val filesTotal = picks.size
        val bytesTotal = picks.sumOf { it.size }
        // The transfer counts what it has done across every copy it makes; only the totals are
        // ours to give, and a file that failed is passed over, not forgotten.
        setShift { p -> p.copy(filesDone = p.filesDone + failed, filesTotal = filesTotal, bytesTotal = bytesTotal) }
        try {
            for (entry in store.list("")) {
                try {
                    transfer.paste(listOf(entry), job.dest, Mode.COPY, Clash.KEEP_BOTH)
                    brought++
                } catch (e: Cancelled) {
                    throw e
                } catch (e: Exception) {
                    failed++
                    if (firstProblem == null) firstProblem = e
                }
            }
        } finally {
            Stores.setBrought(null)
            setShift { it }
        }
        return if (Bringing.verdict(brought, failed) == Bringing.Verdict.NONE) {
            Work.Failed(job, firstProblem ?: IllegalStateException())
        } else {
            Work.Finished(job, Outcome(brought, failed))
        }
    }

    /** Reads [pick] through once to count its bytes; for the files whose owner gave no size. */
    private fun measure(pick: Brought): Long = try {
        contentResolver.openInputStream(pick.uri)?.use { input ->
            val buffer = ByteArray(64 * 1024)
            var total = 0L
            while (true) {
                if (Transfers.isCancelled()) throw Cancelled()
                val n = input.read(buffer)
                if (n < 0) break
                total += n
            }
            total
        } ?: 0L
    } catch (e: Cancelled) {
        throw e
    } catch (e: Exception) {
        // Unreadable: the copy meets the same and says so, by name.
        0L
    }

    private fun notification(title: String, progress: Progress?): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, TransferService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(title)
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, getString(R.string.notify_stop), stop).build())
        if (progress != null) {
            builder.setContentText(getString(R.string.notify_progress, progress.filesDone, progress.filesTotal))
            if (progress.bytesTotal > 0) {
                builder.setProgress(1000, (progress.bytesDone * 1000 / progress.bytesTotal).toInt(), false)
            }
        }
        return builder.build()
    }

    companion object {
        /** NearbyService's notification goes here too. */
        const val CHANNEL = "transfers"
        private const val NOTIFICATION = 1
        private const val ACTION_STOP = "com.wanderwildwood.tana.STOP"

        /** Made here, and by MainActivity before anything is copied. */
        fun channel(context: Context) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, context.getString(R.string.notify_channel), NotificationManager.IMPORTANCE_LOW),
            )
        }
    }
}
