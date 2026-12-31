package io.github.giser

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.NotificationManager
import android.app.UiModeManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowInsets
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var store: Store
    private lateinit var page: LinearLayout
    private var selected = Side.RIGHT
    private var showLog = false

    private lateinit var status: TextView

    /** Memperbarui kartu strip tanpa membangun ulang layar. */
    private var refreshSide: () -> Unit = {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store(this)
        savedInstanceState?.getString("side")?.let { selected = Side.valueOf(it) }
        page = column()
        setContentView(ScrollView(this).apply {
            clipToPadding = false
            isVerticalScrollBarEnabled = false
            addView(page)
            setOnApplyWindowInsetsListener { v, i ->
                val b = i.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                v.setPadding(b.left + dp(20), b.top + dp(12), b.right + dp(20), b.bottom + dp(24))
                i
            }
        })
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putString("side", selected.name)
    }

    override fun onResume() {
        super.onResume()
        build()
        StripService.instance?.refreshSensitive()
    }

    override fun onPause() {
        super.onPause()
        StripService.instance?.refresh(false)
    }

    override fun onRequestPermissionsResult(code: Int, names: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, names, results)
        build()
    }

    private fun build() {
        page.removeAllViews()
        header()
        setupStep()
        sideCard()
        touchCard()
        autostartCard()
        sensitiveCard()
        themeCard()
        moreCard()
    }

    // ---- Bagian layar ----

    private fun header() {
        val running = store.enabled && StripService.instance != null
        val row = row()
        row.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_glyph)
            background = shape(R.color.brand, 12)
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }, LinearLayout.LayoutParams(dp(44), dp(44)))
        row.addView(column().apply {
            setPadding(dp(12), 0, dp(12), 0)
            addView(label("Giser", 22f, bold = true))
            addView(label("", 14f, R.color.ink_soft).also { status = it })
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        row.addView(switch("Nyalakan Giser", running) { on ->
            if (on && !Settings.canDrawOverlays(this)) { openOverlay(); return@switch }
            store.enabled = on
            store.restarts = emptyList()
            if (on) StripService.start(this, "dinyalakan manual") else StripService.stop(this)
            page.postDelayed({ if (!isDestroyed) build() }, 400)
        })
        page.addView(row)
    }

    /** Hanya menampilkan satu langkah yang benar-benar diperlukan, lalu hilang. */
    private fun setupStep() {
        if (Settings.canDrawOverlays(this)) return
        val c = card(R.color.brand_soft)
        c.addView(label("Satu langkah sebelum mulai", 16f, R.color.brand_text, true))
        c.addView(note("Izinkan Giser tampil di atas aplikasi lain, supaya strip bisa ada di tepi layar."))
        c.addView(button("Beri izin", primary = true) { openOverlay() })
        c.addView(note("Kalau pilihannya abu-abu: buka Info aplikasi, ketuk titik tiga, lalu Izinkan setelan terbatas."))
        c.addView(button("Buka Info aplikasi") { openDetails() })
    }

    private fun sideCard() {
        val c = card()
        val preview = PhonePreview(this, store::side, { selected = it; refreshSide() }) { side, position, done ->
            store.setSide(side, store.side(side).copy(positionPct = position))
            refreshSide()
            live(done)
        }
        c.addView(preview)

        val tabs = segments(Side.entries.map { it.label }) { selected = Side.entries[it]; refreshSide() }
        c.addView(tabs.first)

        val title = label("", 16f, bold = true)
        val toggle = switch("", false) { on -> edit { copy(on = on) } }
        c.addView(row().apply {
            setPadding(0, dp(8), 0, 0)
            addView(title, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(toggle)
        })

        c.addView(label("Geser untuk mengatur", 14f, R.color.ink_soft).apply { setPadding(0, dp(8), 0, dp(4)) })
        val chips = Sound.entries.map { sound ->
            chip(sound.label, sound.icon) {
                edit { copy(sound = sound) }
                if (sound.needsDnd) offerDnd(sound)
                if (needsWriteAccess(sound)) offerBrightness()
            }
        }
        chips.chunked(3).forEach { group ->
            c.addView(row().apply {
                group.forEach { addView(it, LinearLayout.LayoutParams(0, dp(64), 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) }) }
            })
        }

        val access = button("Izinkan ubah kecerahan", primary = true) { openWriteSettings() }
        c.addView(access)

        val thickness = slider(c, "Tebal", 4, 40, { "$it dp" }) { v, done -> edit(done) { copy(thicknessDp = v) } }
        val warning = note("Di atas 24 dp, strip bisa menutupi tombol di tepi layar.")
        c.addView(warning)
        val length = slider(c, "Panjang", 10, 80, { "$it% layar" }) { v, done -> edit(done) { copy(lengthPct = v) } }
        val position = slider(c, "Posisi", 0, 100, ::positionLabel) { v, done -> edit(done) { copy(positionPct = v) } }

        val copy = button("") {
            val other = store.side(Side.entries[1 - selected.ordinal])
            edit { other.copy(on = on) }
        }
        c.addView(copy)

        refreshSide = {
            status.text = when {
                !store.enabled || StripService.instance == null -> "Belum aktif"
                Side.entries.none { store.side(it).on } -> "Nyalakan minimal satu sisi"
                else -> "Aktif, siap digeser"
            }
            val s = store.side(selected)
            preview.selected = selected
            tabs.second(selected.ordinal)
            title.text = "${selected.label} ${if (s.on) "aktif" else "mati"}"
            toggle.contentDescription = "Aktifkan ${selected.label.lowercase()}"
            if (toggle.isChecked != s.on) { toggle.tag = true; toggle.isChecked = s.on; toggle.tag = null }
            chips.forEachIndexed { i, v -> select(v, Sound.entries[i] == s.sound) }
            access.visibility = if (needsWriteAccess(s.sound)) View.VISIBLE else View.GONE
            thickness(s.thicknessDp)
            warning.visibility = if (s.thicknessDp > 24) View.VISIBLE else View.GONE
            length(s.lengthPct)
            position(s.positionPct)
            copy.text = "Samakan dengan ${Side.entries[1 - selected.ordinal].label.lowercase()}"
        }
        refreshSide()
    }

    private fun edit(done: Boolean = true, change: SideConfig.() -> SideConfig) {
        store.setSide(selected, store.side(selected).change())
        refreshSide()
        live(done)
    }

    private val hidePreview = Runnable { StripService.instance?.refresh(false) }

    /** Strip asli ikut berwarna selama setelan diubah, lalu transparan lagi. */
    private fun live(done: Boolean) {
        page.removeCallbacks(hidePreview)
        StripService.instance?.refresh(true)
        if (done) page.postDelayed(hidePreview, 1_500)
    }

    private fun touchCard() {
        val c = card()
        c.addView(label("Rasa sentuhan", 16f, bold = true))
        val summary = label("", 14f, R.color.brand_text)
        fun update() { summary.text = touchSummary(store.holdMs, store.vibration) }
        slider(c, "Tahan sebelum aktif", 0, 60, { if (it == 0) "Langsung" else "${it * 10} ms" }) { v, _ ->
            store.holdMs = v * 10; update()
        }(store.holdMs / 10)
        slider(c, "Kuat getar", 0, 20, { if (it == 0) "Mati" else "${it * 5}%" }) { v, done ->
            store.vibration = v * 5; update()
            if (done) Haptics.play(this, store.vibration)
        }(store.vibration / 5)
        c.addView(summary.apply { setPadding(0, dp(12), 0, 0) })
        update()
    }

    private fun autostartCard() {
        val c = card()
        c.addView(switchRow("Jalan otomatis", "Aktif lagi setelah HP menyala atau aplikasi ditutup sistem.", store.autostart) {
            store.autostart = it
            // Mode autostart ditentukan saat layanan menerima perintah, jadi kirim ulang.
            if (StripService.instance != null) StripService.start(this, "setelan autostart berubah")
            build()
        })
        if (!store.autostart) return
        when (Build.MANUFACTURER.lowercase()) {
            "samsung" -> {
                c.addView(note("Sekali saja di Samsung: tambahkan Giser ke Never sleeping apps."))
                c.addView(button("Buka setelan baterai Samsung") {
                    open(Intent("com.samsung.android.sm.ACTION_OPEN_CHECKABLE_LISTACTIVITY")
                        .setPackage("com.samsung.android.lool").putExtra("activity_type", 2)) || openDetails()
                })
            }
            "vivo", "iqoo" -> {
                c.addView(note("Sekali saja di iQOO: cari \"Autostart\" di Pengaturan dan nyalakan untuk Giser. Di Info aplikasi, izinkan pemakaian baterai di latar."))
                c.addView(button("Buka Info aplikasi") { openDetails() })
            }
        }
    }

    private fun sensitiveCard() {
        val c = card()
        val count = store.sensitive.size
        c.addView(label("Jeda di aplikasi bank", 16f, bold = true))
        c.addView(note(
            if (count == 0) "Strip hilang saat aplikasi pilihanmu dibuka, lalu kembali saat ditutup."
            else "Strip dijeda di $count aplikasi pilihanmu."
        ))
        if (!SensitiveWatcher.hasAccess(this)) {
            c.addView(note("Butuh Akses Penggunaan supaya Giser tahu kapan aplikasi itu dibuka. Tidak disimpan, dan Giser tidak punya akses internet."))
            c.addView(button("Beri Akses Penggunaan") {
                open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, packageUri())) || open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            })
        }
        c.addView(button("Pilih aplikasi") { pickApps() })
    }

    private fun themeCard() {
        val c = card()
        c.addView(label("Tampilan", 16f, bold = true))
        val s = segments(listOf("Ikuti HP", "Terang", "Gelap")) { i ->
            store.theme = i
            getSystemService(UiModeManager::class.java).setApplicationNightMode(
                when (i) {
                    1 -> UiModeManager.MODE_NIGHT_NO
                    2 -> UiModeManager.MODE_NIGHT_YES
                    else -> UiModeManager.MODE_NIGHT_AUTO
                }
            )
            build()
        }
        c.addView(s.first)
        s.second(store.theme)
    }

    private fun moreCard() {
        val c = card()
        c.addView(label("Lainnya", 16f, bold = true))
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            c.addView(note("Notifikasi bersifat opsional, hanya menampilkan status secara senyap."))
            c.addView(button("Izinkan notifikasi") { requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1) })
        }
        c.addView(button(if (showLog) "Tutup log uji" else "Lihat log uji") { showLog = !showLog; build() })
        if (!showLog) return
        c.addView(button("Salin log") {
            getSystemService(ClipboardManager::class.java)
                .setPrimaryClip(ClipData.newPlainText("Log Giser", TestLog.read(this)))
        })
        c.addView(button("Hapus log") { TestLog.clear(this); build() })
        c.addView(label(
            TestLog.read(this).lines().takeLast(40).reversed().joinToString("\n").ifBlank { "Masih kosong" }, 12f, R.color.ink_soft
        ))
    }

    // ---- Dialog dan setelan sistem ----

    private fun offerDnd(sound: Sound) {
        if (getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted) return
        AlertDialog.Builder(this)
            .setTitle("Boleh sampai senyap?")
            .setMessage("${sound.label} sudah bisa diatur. Untuk menurunkannya sampai senyap, Android meminta akses Jangan Ganggu. Ini opsional.")
            .setPositiveButton("Beri akses") { _, _ -> open(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
            .setNegativeButton("Lewati", null)
            .show()
    }

    private fun needsWriteAccess(sound: Sound) = sound == Sound.BRIGHTNESS && !Settings.System.canWrite(this)

    private fun offerBrightness() {
        AlertDialog.Builder(this)
            .setTitle("Izinkan ubah kecerahan?")
            .setMessage("Android meminta izin Ubah setelan sistem. Izin ini mencakup setelan lain juga, tapi Giser hanya mengubah kecerahan layar.")
            .setPositiveButton("Beri izin") { _, _ -> openWriteSettings() }
            .setNegativeButton("Nanti", null)
            .show()
    }

    private fun pickApps() {
        val pm = packageManager
        val chosen = store.sensitive.toMutableSet()
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .distinctBy { it.first }.filter { it.first != packageName }
            .sortedWith(compareBy({ it.first !in chosen }, { it.second.lowercase() }))
        AlertDialog.Builder(this)
            .setTitle("Jeda strip di aplikasi ini")
            .setMultiChoiceItems(
                apps.map { it.second }.toTypedArray(),
                BooleanArray(apps.size) { apps[it].first in chosen }
            ) { _, i, on -> if (on) chosen += apps[i].first else chosen -= apps[i].first }
            .setPositiveButton("Simpan") { _, _ ->
                store.sensitive = chosen
                StripService.instance?.refreshSensitive()
                build()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun packageUri() = Uri.fromParts("package", packageName, null)
    private fun openOverlay() { open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri())) }
    private fun openWriteSettings() { open(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, packageUri())) }
    private fun openDetails() = open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri()))

    private fun open(i: Intent): Boolean = try {
        startActivity(i); true
    } catch (e: ActivityNotFoundException) { false } catch (e: SecurityException) { false }

    // ---- Komponen tampilan ----

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun row() = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }

    private fun shape(fill: Int, radius: Int, line: Int? = null) = GradientDrawable().apply {
        setColor(getColor(fill))
        cornerRadius = dp(radius).toFloat()
        line?.let { setStroke(dp(1), getColor(it)) }
    }

    private fun tappable(fill: Int, line: Int?) =
        RippleDrawable(ColorStateList.valueOf(0x3300A800), shape(fill, 12, line), null)

    private fun card(fill: Int = R.color.card) = column().also {
        it.background = shape(fill, 16)
        it.setPadding(dp(16), dp(16), dp(16), dp(16))
        page.addView(it, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(14) })
    }

    private fun label(s: String, size: Float, color: Int = R.color.ink, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(getColor(color))
        if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    private fun note(s: String) = label(s, 14f, R.color.ink_soft).apply { setPadding(0, dp(6), 0, dp(2)) }

    private fun button(s: String, primary: Boolean = false, action: () -> Unit) = label(
        s, 15f, if (primary) R.color.card else R.color.brand_text, true
    ).apply {
        gravity = Gravity.CENTER
        minHeight = dp(48)
        setPadding(dp(12), dp(8), dp(12), dp(8))
        background = if (primary) tappable(R.color.brand_text, null) else tappable(R.color.card, R.color.line)
        accessibilityDelegate = asButton
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(10) }
    }

    private val asButton = object : View.AccessibilityDelegate() {
        override fun onInitializeAccessibilityNodeInfo(v: View, info: android.view.accessibility.AccessibilityNodeInfo) {
            super.onInitializeAccessibilityNodeInfo(v, info)
            info.className = "android.widget.Button"
        }
    }

    private fun select(v: TextView, on: Boolean) {
        v.isSelected = on
        val color = getColor(if (on) R.color.brand_text else R.color.ink)
        v.setTextColor(color)
        v.compoundDrawableTintList = ColorStateList.valueOf(color)
        v.background = if (on) tappable(R.color.brand_soft, R.color.brand) else tappable(R.color.card, R.color.line)
    }

    private fun chip(s: String, icon: Int, action: () -> Unit) = label(s, 13f).apply {
        gravity = Gravity.CENTER
        maxLines = 1
        setCompoundDrawablesRelativeWithIntrinsicBounds(0, icon, 0, 0)
        setPadding(dp(2), dp(9), dp(2), dp(5))
        accessibilityDelegate = asButton
        setOnClickListener { action() }
    }

    /** Mengembalikan tampilan dan fungsi untuk menandai pilihan. */
    private fun segments(names: List<String>, action: (Int) -> Unit): Pair<View, (Int) -> Unit> {
        val views = names.mapIndexed { i, n ->
            label(n, 14f, bold = true).apply {
                gravity = Gravity.CENTER
                accessibilityDelegate = asButton
                setOnClickListener { action(i) }
            }
        }
        val r = row().apply {
            setPadding(0, dp(10), 0, 0)
            views.forEach { addView(it, LinearLayout.LayoutParams(0, dp(48), 1f).apply { setMargins(dp(3), 0, dp(3), 0) }) }
        }
        return r to { on -> views.forEachIndexed { i, v -> select(v, i == on) } }
    }

    private fun switch(name: String, on: Boolean, action: (Boolean) -> Unit) = Switch(this).apply {
        contentDescription = name
        isChecked = on
        minHeight = dp(48)
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        thumbTintList = ColorStateList(states, intArrayOf(getColor(R.color.brand), getColor(R.color.ink_soft)))
        trackTintList = ColorStateList(states, intArrayOf(getColor(R.color.brand), getColor(R.color.line)))
        // tag terisi saat posisi diubah dari kode, bukan oleh jari.
        setOnCheckedChangeListener { v, value -> if (v.tag == null) action(value) }
    }

    private fun switchRow(name: String, why: String, on: Boolean, action: (Boolean) -> Unit) = row().apply {
        addView(column().apply {
            addView(label(name, 16f, bold = true))
            addView(note(why))
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginEnd = dp(12) })
        addView(switch(name, on, action))
    }

    /** Mengembalikan fungsi untuk menyetel nilai dari kode. */
    private fun slider(
        parent: LinearLayout, name: String, lo: Int, hi: Int,
        format: (Int) -> String, change: (Int, Boolean) -> Unit,
    ): (Int) -> Unit {
        val value = label("", 14f, R.color.ink_soft)
        parent.addView(row().apply {
            setPadding(0, dp(14), 0, 0)
            addView(label(name, 15f), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(value)
        })
        val bar = SeekBar(this).apply {
            min = lo; max = hi
            contentDescription = name
            minimumHeight = dp(44)
            setPadding(dp(10), dp(12), dp(10), dp(12))
            progressTintList = ColorStateList.valueOf(getColor(R.color.brand))
            thumbTintList = ColorStateList.valueOf(getColor(R.color.brand))
            progressBackgroundTintList = ColorStateList.valueOf(getColor(R.color.ink_soft))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                private var dragging = false
                override fun onProgressChanged(b: SeekBar, v: Int, user: Boolean) {
                    value.text = format(v)
                    b.stateDescription = format(v)
                    if (user) change(v, !dragging)
                }
                override fun onStartTrackingTouch(b: SeekBar) { dragging = true }
                override fun onStopTrackingTouch(b: SeekBar) { dragging = false; change(b.progress, true) }
            })
        }
        parent.addView(bar, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        return { v -> bar.progress = v; value.text = format(v); bar.stateDescription = format(v) }
    }
}
