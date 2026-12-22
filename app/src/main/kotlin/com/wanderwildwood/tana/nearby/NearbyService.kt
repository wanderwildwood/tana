package com.wanderwildwood.tana.nearby

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import com.wanderwildwood.tana.BuildConfig
import com.wanderwildwood.tana.MainActivity
import com.wanderwildwood.tana.R
import com.wanderwildwood.tana.work.TransferService

/**
 * Keeps the app running while a Nearby send or receive is under way: without it, Android freezes
 * the app soon after the reader leaves it, and the transfer stalls until the other side gives up.
 * The transfer itself is [Nearby]'s; this only holds the notification, whose Stop is the
 * page's own ([Nearby.stopErrand]).
 */
class NearbyService : Service() {

    private var lastStart = 0
    /** Ended by [end], rather than taken down by Android with a transfer still going. */
    private var ended = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStart = startId
        if (intent?.action == ACTION_STOP) {
            Nearby.stopErrand()
        } else {
            ended = false
            // Always, even for a transfer over before this ran: a service started in the
            // foreground that does not call this takes the whole app down with it.
            TransferService.channel(this)
            startForeground(NOTIFICATION, notification(title ?: R.string.nearby_title))
        }
        if (title == null) end()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        running = null
        if (!ended) Nearby.stopErrand()
        super.onDestroy()
    }

    private fun end() {
        ended = true
        stopForeground(STOP_FOREGROUND_REMOVE)
        // By number: one started again meanwhile, for the next transfer, stays.
        stopSelf(lastStart)
    }

    private fun notification(title: Int): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, NearbyService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, TransferService.CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(getString(title))
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, getString(R.string.notify_stop), stop).build())
            .build()
    }

    companion object {
        /** Clear of TransferService's (1) and the unsent saves' (1000 on). */
        private const val NOTIFICATION = 2
        private const val ACTION_STOP = "com.wanderwildwood.tana.NEARBY_STOP"

        /** The notification's words while a transfer is under way; null when none is. */
        @Volatile private var title: Int? = null

        /** Only touched on the main thread. */
        private var running: NearbyService? = null
        private val main = Handler(Looper.getMainLooper())

        /** Called as a transfer starts, which is with the page in front, where Android allows it. */
        fun hold(context: Context, words: Int) {
            title = words
            // Refused if the reader left in that same moment: the transfer still runs, as it
            // did before there was a service, for as long as Android lets it.
            runCatching { context.startForegroundService(Intent(context, NearbyService::class.java)) }
                .onFailure { android.util.Log.w("tana.nearby", "no service for a transfer: " + if (BuildConfig.DEBUG) "$it" else it.javaClass.simpleName) }
        }

        /** Not stopService: before [onStartCommand] has run, that would crash the app. */
        fun letGo() {
            title = null
            main.post { if (title == null) running?.end() }
        }
    }
}
