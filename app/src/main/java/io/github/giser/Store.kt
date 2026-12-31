package io.github.giser

import android.content.Context
import android.content.SharedPreferences
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/** Semua setelan, tersimpan hanya di penyimpanan privat aplikasi. */
class Store(context: Context) {
    private val p: SharedPreferences = context.getSharedPreferences("giser", Context.MODE_PRIVATE)

    var enabled by bool("enabled", false)
    var autostart by bool("autostart", false)
    var holdMs by int("hold", 150)
    /** 0 = getar mati. */
    var vibration by int("vibration", if (p.getBoolean("haptic", true)) 40 else 0)
    /** Nilai UiModeManager: 0 ikut HP, 1 terang, 2 gelap. */
    var theme by int("theme", 0)

    fun side(s: Side): SideConfig {
        val k = s.name
        val right = s == Side.RIGHT
        // Setelan strip tunggal dari versi 0.1 diteruskan ke sisi kanan.
        val length = p.getInt("$k.length", if (right) p.getInt("length", 30) else 30)
        val oldCenter = p.getInt("center", 40)
        val oldPosition = ((oldCenter - length / 2f) * 100 / (100 - length)).toInt().coerceIn(0, 100)
        return SideConfig(
            on = p.getBoolean("$k.on", right),
            sound = when (val name = p.getString("$k.sound", null)) {
                "ALARM" -> Sound.BRIGHTNESS // Alarm diganti Kecerahan sejak versi 0.3.
                else -> Sound.entries.firstOrNull { it.name == name } ?: Sound.MEDIA
            },
            thicknessDp = p.getInt("$k.thickness", if (right) p.getInt("thickness", 10) else 10),
            lengthPct = length,
            positionPct = p.getInt("$k.position", if (right) oldPosition else 35),
        )
    }

    fun setSide(s: Side, c: SideConfig) = p.edit()
        .putBoolean("${s.name}.on", c.on)
        .putString("${s.name}.sound", c.sound.name)
        .putInt("${s.name}.thickness", c.thicknessDp)
        .putInt("${s.name}.length", c.lengthPct)
        .putInt("${s.name}.position", c.positionPct)
        .apply()

    var sensitive: Set<String>
        get() = p.getStringSet("sensitive", emptySet())!!.toSet()
        set(v) = p.edit().putStringSet("sensitive", v).apply()

    var restarts: List<Long>
        get() = p.getString("restarts", "")!!.split(',').mapNotNull { it.toLongOrNull() }
        set(v) = p.edit().putString("restarts", v.joinToString(",")).apply()

    private fun bool(key: String, def: Boolean) = object : ReadWriteProperty<Any, Boolean> {
        override fun getValue(thisRef: Any, property: KProperty<*>) = p.getBoolean(key, def)
        override fun setValue(thisRef: Any, property: KProperty<*>, value: Boolean) =
            p.edit().putBoolean(key, value).apply()
    }

    private fun int(key: String, def: Int) = object : ReadWriteProperty<Any, Int> {
        override fun getValue(thisRef: Any, property: KProperty<*>) = p.getInt(key, def)
        override fun setValue(thisRef: Any, property: KProperty<*>, value: Int) =
            p.edit().putInt(key, value).apply()
    }
}

/** Log uji lokal. Tidak pernah mencatat nama aplikasi yang dibuka. */
object TestLog {
    private const val MAX_LINES = 300

    private fun file(c: Context) = File(c.filesDir, "log.txt")

    @Synchronized
    fun add(c: Context, text: String) {
        val time = SimpleDateFormat("dd/MM HH:mm:ss.SSS", Locale.US).format(Date())
        val lines = (read(c).lines().filter { it.isNotBlank() } + "$time  $text").takeLast(MAX_LINES)
        file(c).writeText(lines.joinToString("\n"))
    }

    @Synchronized
    fun read(c: Context): String = file(c).takeIf { it.exists() }?.readText().orEmpty()

    @Synchronized
    fun clear(c: Context) { file(c).delete() }
}
