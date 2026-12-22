package com.wanderwildwood.tana.work

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import java.util.concurrent.CompletableFuture

/**
 * Keeps the app running, and on the network, while another app's save to a server is written and
 * sent (see ServersProvider). Nothing of this app is in front then, so Android may freeze it once
 * the other app has closed the file, with the upload half done. A foreground service may not be
 * started from there; a job may.
 *
 * The job does no work of its own: the upload runs as it always has, and the job lasts as long as
 * it does. Refused or stopped, the upload is only as unprotected as it would be without one.
 */
class SaveJob : JobService() {

    override fun onStartJob(params: JobParameters): Boolean =
        saves.started { jobFinished(params, false) }

    /** True asks Android to run it again later, which thaws an upload that is still not done. */
    override fun onStopJob(params: JobParameters): Boolean = saves.stopped()

    companion object {
        /** The app's only job. */
        private const val ID = 1
        private val saves = HeldSaves()

        /**
         * Holds the app until [save] is done. Called as the file is opened and again as it is
         * closed: a file kept open for long can outlast the first job.
         */
        fun hold(context: Context, save: CompletableFuture<Unit>) {
            if (!saves.add(save)) return
            runCatching { schedule(context) }
                .onFailure { android.util.Log.w("tana.save", "no job for a save: ${it.javaClass.simpleName}") }
        }

        private fun schedule(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            // Naming a network is what lets a job use it in the background. Any network, not
            // only one that reaches the internet: the server may be on a Wi-Fi that does not, or
            // behind a VPN.
            fun job() = JobInfo.Builder(ID, ComponentName(context, SaveJob::class.java)).setRequiredNetwork(
                NetworkRequest.Builder().removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN).build(),
            )
            // Expedited starts at once, but only so much of it is allowed in a day; past that it
            // is refused, and an ordinary job is asked for instead.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                scheduler.schedule(job().setExpedited(true).build()) == JobScheduler.RESULT_SUCCESS
            ) return
            scheduler.schedule(job().build())
        }
    }
}

/** The saves under way, and the job running for them: one job for all, ended with the last. */
internal class HeldSaves {
    private val saves = mutableSetOf<CompletableFuture<Unit>>()
    private var finish: (() -> Unit)? = null

    /** True when a job is needed: [save] is not done, and none is running. */
    fun add(save: CompletableFuture<Unit>): Boolean {
        val fresh = synchronized(this) { saves.add(save) }
        // At once if it is done already.
        if (fresh) save.whenComplete { _, _ -> remove(save) }
        return synchronized(this) { save in saves && finish == null }
    }

    private fun remove(save: CompletableFuture<Unit>) {
        val over = synchronized(this) {
            saves.remove(save)
            if (saves.isEmpty()) finish.also { finish = null } else null
        }
        over?.invoke()
    }

    /** A job has started, ended by [finish]. False when every save was done before it came. */
    fun started(finish: () -> Unit): Boolean = synchronized(this) {
        if (saves.isEmpty()) return false
        this.finish = finish
        true
    }

    /** Android stopped the job. True when a save still needs one. */
    fun stopped(): Boolean = synchronized(this) {
        finish = null
        saves.isNotEmpty()
    }
}
