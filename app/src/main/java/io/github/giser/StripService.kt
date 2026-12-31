package io.github.giser

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import kotlin.math.abs

class StripService : Service() {
    private val main = Handler(Looper.getMainLooper())
    private lateinit var store: Store
    private lateinit var ui: Context
    private lateinit var wm: WindowManager
    private lateinit var audio: AudioManager
    private lateinit var watcher: SensitiveWatcher

    private val strips = mutableMapOf<Side, View>()
    private var sensor: View? = null
    private var bar: VolumeBar? = null
    private var imeHeight = 0
    private var paused = false
    private var preview = false
    private var foreground = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        store = Store(this)
        val display = getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
        ui = createDisplayContext(display)
            .createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
        wm = ui.getSystemService(WindowManager::class.java)
        audio = getSystemService(AudioManager::class.java)
        watcher = SensitiveWatcher(this) { hit ->
            paused = hit
            TestLog.add(this, if (hit) "Jeda: aplikasi sensitif dibuka" else "Lanjut: aplikasi sensitif ditinggalkan")
            render()
        }
        registerReceiver(screenReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }, RECEIVER_NOT_EXPORTED)
        instance = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val bySystem = intent == null
        val reason = intent?.getStringExtra(EXTRA_REASON) ?: "dihidupkan lagi oleh sistem"
        val now = System.currentTimeMillis()

        if (bySystem) {
            logLastExit()
            val allowed = store.enabled && store.autostart && RestartGuard.allowed(store.restarts, now)
            store.restarts = RestartGuard.recent(store.restarts, now) + now
            if (!allowed) {
                TestLog.add(this, "Tidak dilanjutkan: autostart mati atau terlalu sering gagal")
                stopSelf()
                return START_NOT_STICKY
            }
        }
        // Strip dipasang sebelum layanan latar depan: Android 15+ mensyaratkan overlay yang terlihat.
        if (Settings.canDrawOverlays(this)) render()
        goForeground(reason, 0)
        if (!Settings.canDrawOverlays(this)) {
            TestLog.add(this, "Berhenti: izin tampil di atas aplikasi lain belum ada")
            stopSelf()
            return START_NOT_STICKY
        }
        if (getSystemService(PowerManager::class.java).isInteractive) watcher.start(store.sensitive)
        return if (store.autostart) START_STICKY else START_NOT_STICKY
    }

    private fun goForeground(reason: String, attempt: Int) {
        if (foreground) return
        try {
            startForeground(NOTIF_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            foreground = true
            TestLog.add(this, "Aktif: $reason (Android API ${android.os.Build.VERSION.SDK_INT})")
        } catch (e: ForegroundServiceStartNotAllowedException) {
            if (attempt < 3) main.postDelayed({ goForeground(reason, attempt + 1) }, 1_000)
            else {
                TestLog.add(this, "Gagal: Android menolak layanan latar depan")
                stopSelf()
            }
        }
    }

    private fun logLastExit() {
        val last = getSystemService(ActivityManager::class.java)
            .getHistoricalProcessExitReasons(packageName, 0, 1).firstOrNull() ?: return
        TestLog.add(this, "Terakhir mati: kode ${last.reason}, ${last.description ?: "tanpa keterangan"}")
    }

    private fun notification(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Status Giser", NotificationManager.IMPORTANCE_MIN).apply {
                setShowBadge(false)
            }
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_glyph)
            .setContentTitle("Giser aktif")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
    }

    /** Dipanggil layar pengaturan setelah setelan berubah. */
    fun refresh(showPreview: Boolean) {
        preview = showPreview
        render()
    }

    fun refreshSensitive() = watcher.start(store.sensitive)

    // ---- Jendela overlay ----

    private fun dp(v: Int) = (v * ui.resources.displayMetrics.density).toInt()

    private fun params(w: Int, h: Int, extraFlags: Int = 0) = WindowManager.LayoutParams(
        w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or extraFlags,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.LEFT
        fitInsetsTypes = 0
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun render() {
        if (paused) {
            removeAll()
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            TestLog.add(this, "Berhenti: izin tampil di atas aplikasi lain dicabut")
            stopSelf()
            return
        }
        addSensor()
        val screenH = wm.maximumWindowMetrics.bounds.height()
        for (side in Side.entries) {
            val c = store.side(side)
            if (!c.on) {
                strips.remove(side)?.let { wm.removeViewImmediate(it) }
                continue
            }
            val span = stripSpan(screenH, c.lengthPct, c.positionPct, imeHeight, dp(8))
            val lp = params(dp(c.thicknessDp), span.height).apply {
                gravity = edge(side) or Gravity.TOP
                y = span.top
                title = "Giser ${side.name}"
            }
            val view = strips[side]
            if (view == null) {
                strips[side] = View(ui).also {
                    it.setOnTouchListener(Gesture(side))
                    wm.addView(it, lp)
                }
            } else wm.updateViewLayout(view, lp)
            strips[side]?.setBackgroundColor(if (preview) PREVIEW_COLOR else Color.TRANSPARENT)
        }
    }

    // Kiri dan kanan fisik, bukan arah baca, karena strip mengikuti tepi layar.
    @SuppressLint("RtlHardcoded")
    private fun edge(side: Side) = if (side == Side.LEFT) Gravity.LEFT else Gravity.RIGHT

    internal fun stripView(side: Side): View? = strips[side]

    /** Jendela 1 piksel setinggi layar yang hanya membaca tinggi keyboard. */
    private fun addSensor() {
        if (sensor != null) return
        sensor = View(ui).also { v ->
            v.setOnApplyWindowInsetsListener { _, insets ->
                val h = if (insets.isVisible(WindowInsets.Type.ime()))
                    insets.getInsets(WindowInsets.Type.ime()).bottom else 0
                if (h != imeHeight) {
                    imeHeight = h
                    TestLog.add(this, if (h > 0) "Keyboard terdeteksi, tinggi $h px" else "Keyboard ditutup")
                    main.post { if (sensor != null) render() }
                }
                insets
            }
            wm.addView(v, params(
                1, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM
            ).apply { title = "Giser sensor" })
        }
    }

    private fun removeAll() {
        (strips.values + listOfNotNull(sensor, bar)).forEach { wm.removeViewImmediate(it) }
        strips.clear()
        sensor = null
        bar = null
        imeHeight = 0
    }

    // ---- Gestur dan volume ----

    /**
     * Urutan sentuhan: tahan selama jeda, getar, baru volume atau kecerahan bisa berubah.
     * Getar dan kesiapan strip terjadi bersamaan di [activate].
     */
    private inner class Gesture(private val side: Side) : View.OnTouchListener {
        private val slop = ViewConfiguration.get(ui).scaledTouchSlop
        private var startX = 0f
        private var startY = 0f
        private var lastY = 0f
        private var holdMs = 0
        private var active = false
        private var cancelled = false
        private var sound = Sound.MEDIA
        private var steps = StepCounter(1f)
        private val hold = Runnable { activate() }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouch(v: View, e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = e.rawX; startY = e.rawY; lastY = e.rawY
                    active = false; cancelled = false
                    sound = store.side(side).sound
                    holdMs = store.holdMs
                    steps = StepCounter(dp(18).toFloat())
                    if (holdMs > 0) main.postDelayed(hold, holdMs.toLong())
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = abs(e.rawX - startX)
                    val dy = abs(e.rawY - startY)
                    if (!active && !cancelled) {
                        // Usapan ke samping adalah gestur "kembali", bukan volume.
                        if (dx > slop && dx > dy) { cancelled = true; main.removeCallbacks(hold) }
                        else if (holdMs == 0 && dy > slop) activate()
                    } else if (active) {
                        val up = lastY - e.rawY
                        val stream = sound.stream
                        if (stream == null) changeBrightness(up) else change(sound, stream, steps.add(up))
                    }
                    lastY = e.rawY
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    main.removeCallbacks(hold)
                    if (active) main.postDelayed(hideBar, BAR_MS)
                    active = false
                }
            }
            return true
        }

        private fun activate() {
            if (active || strips[side] == null || !Settings.canDrawOverlays(this@StripService)) return
            if (sound == Sound.BRIGHTNESS) {
                if (!Settings.System.canWrite(this@StripService)) {
                    cancelled = true
                    TestLog.add(this@StripService, "Kecerahan: izin Ubah setelan sistem belum ada")
                    return
                }
                brightness = Brightness.toFraction(readBrightness())
            }
            active = true
            Haptics.play(this@StripService, store.vibration)
            showBar(side, sound)
        }
    }

    private var volumeTarget = 0
    private var problemLogged = false

    /**
     * Android 17 bisa mengabaikan perubahan volume tanpa error, jadi hasilnya diperiksa.
     * Pemeriksaan menunggu geseran berhenti supaya naik-turun cepat tidak dikira gagal.
     */
    private val checkVolume = Runnable {
        val now = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        val problem = now != volumeTarget
        if (problem) TestLog.add(this, "MASALAH: volume $now, seharusnya $volumeTarget")
        else if (problemLogged) TestLog.add(this, "Perubahan volume berhasil lagi ($now)")
        problemLogged = problem
    }

    private fun change(sound: Sound, stream: Int, steps: Int) {
        if (steps == 0) return
        val max = audio.getStreamMaxVolume(stream)
        val before = audio.getStreamVolume(stream)
        val target = (before + steps).coerceIn(audio.getStreamMinVolume(stream), max)
        if (target != before) {
            try {
                audio.setStreamVolume(stream, target, 0)
            } catch (e: SecurityException) {
                // Senyap atau keluar dari senyap memerlukan akses Jangan Ganggu.
                TestLog.add(this, "${sound.label}: butuh akses Jangan Ganggu untuk senyap")
                return
            }
            if (sound == Sound.MEDIA) {
                volumeTarget = target
                main.removeCallbacks(checkVolume)
                main.postDelayed(checkVolume, 300)
            }
        }
        bar?.fraction = audio.getStreamVolume(stream).toFloat() / max
    }

    /** Posisi bar 0..1, disimpan utuh supaya geseran pelan tidak hilang karena pembulatan. */
    private var brightness = 0f
    private var autoLogged: Boolean? = null

    private fun readBrightness() =
        Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, Brightness.MAX)

    private fun changeBrightness(upwardPx: Float) {
        val before = Brightness.toValue(brightness)
        brightness = (brightness + upwardPx / dp(BRIGHTNESS_TRAVEL_DP)).coerceIn(0f, 1f)
        bar?.fraction = brightness
        val target = Brightness.toValue(brightness)
        if (target == before) return
        try {
            Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, target)
        } catch (e: SecurityException) {
            TestLog.add(this, "Kecerahan: izin Ubah setelan sistem dicabut")
            return
        }
        // Mode otomatis tidak diubah, hanya dicatat karena bisa menyesuaikan kecerahan lagi.
        val auto = Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) ==
            Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        if (auto != autoLogged) {
            autoLogged = auto
            TestLog.add(this, "Kecerahan diubah, mode otomatis ${if (auto) "menyala" else "mati"}")
        }
    }

    private val hideBar = Runnable {
        bar?.let { wm.removeViewImmediate(it) }
        bar = null
    }

    private fun showBar(side: Side, sound: Sound) {
        main.removeCallbacks(hideBar)
        hideBar.run()
        val dark = when (store.theme) {
            1 -> false
            2 -> true
            else -> resources.configuration.isNightModeActive
        }
        bar = VolumeBar(ui, getDrawable(sound.icon)!!.mutate(), dark).also {
            it.fraction = sound.stream
                ?.let { s -> audio.getStreamVolume(s).toFloat() / audio.getStreamMaxVolume(s) } ?: brightness
            wm.addView(it, params(dp(28), dp(190), WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE).apply {
                gravity = edge(side) or Gravity.CENTER_VERTICAL
                x = dp(44)
                title = "Giser bar"
            })
        }
    }

    // ---- Siklus hidup ----

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_ON) watcher.start(store.sensitive) else watcher.stop()
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        main.post { if (sensor != null) render() }
    }

    override fun onTaskRemoved(rootIntent: Intent?) = TestLog.add(this, "Dihapus dari Recent Apps, layanan masih hidup")

    override fun onDestroy() {
        instance = null
        main.removeCallbacksAndMessages(null)
        unregisterReceiver(screenReceiver)
        watcher.stop()
        removeAll()
        if (foreground) TestLog.add(this, "Layanan berhenti")
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "status"
        private const val NOTIF_ID = 1
        private const val EXTRA_REASON = "reason"
        private const val PREVIEW_COLOR = 0xCC00A800.toInt()
        private const val BAR_MS = 700L
        /** Jarak geser dari paling redup ke paling terang. */
        private const val BRIGHTNESS_TRAVEL_DP = 270

        var instance: StripService? = null
            private set

        fun start(c: Context, reason: String) {
            try {
                c.startForegroundService(Intent(c, StripService::class.java).putExtra(EXTRA_REASON, reason))
            } catch (e: ForegroundServiceStartNotAllowedException) {
                TestLog.add(c, "Gagal mulai ($reason): ditolak Android")
            }
        }

        fun stop(c: Context) { c.stopService(Intent(c, StripService::class.java)) }
    }
}
