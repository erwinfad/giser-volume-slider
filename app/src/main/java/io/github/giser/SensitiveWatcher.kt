package io.github.giser

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.Process

/**
 * Memeriksa aplikasi terdepan hanya saat layar menyala dan daftar sensitif terisi.
 * Nama aplikasi dibandingkan di memori, tidak disimpan.
 */
class SensitiveWatcher(private val context: Context, private val onChange: (Boolean) -> Unit) {
    private val usage = context.getSystemService(UsageStatsManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var thread: HandlerThread? = null
    private var session = 0
    @Volatile private var packages: Set<String> = emptySet()
    private var reported = false

    fun start(sensitive: Set<String>) {
        stop()
        packages = sensitive
        if (sensitive.isEmpty() || !hasAccess(context)) {
            if (reported) { reported = false; onChange(false) }
            return
        }
        val t = HandlerThread("giser-watch").also { it.start() }
        thread = t
        Handler(t.looper).let { it.post(Poll(it, session)) }
    }

    fun stop() {
        session++
        thread?.quit()
        thread = null
    }

    /** Satu objek per sesi, supaya sesi lama tidak pernah ikut memantau. */
    private inner class Poll(private val worker: Handler, private val id: Int) : Runnable {
        private var since = System.currentTimeMillis() - LOOKBACK_MS
        private var current: String? = null

        override fun run() {
            val now = System.currentTimeMillis()
            val events = usage.queryEvents(since, now)
            val e = UsageEvents.Event()
            while (events != null && events.getNextEvent(e)) {
                if (e.eventType == UsageEvents.Event.ACTIVITY_RESUMED) current = e.packageName
            }
            // Tumpang tindih sedikit karena sebagian event datang terlambat.
            since = now - OVERLAP_MS
            // Bila aplikasi terdepan belum diketahui, status terakhir dipertahankan.
            current?.let { app ->
                val hit = app in packages
                main.post { if (id == session && hit != reported) { reported = hit; onChange(hit) } }
            }
            worker.postDelayed(this, POLL_MS)
        }
    }

    companion object {
        private const val POLL_MS = 400L
        private const val OVERLAP_MS = 2_000L
        private const val LOOKBACK_MS = 60 * 60_000L

        fun hasAccess(c: Context): Boolean =
            c.getSystemService(AppOpsManager::class.java).unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName
            ) == AppOpsManager.MODE_ALLOWED
    }
}
