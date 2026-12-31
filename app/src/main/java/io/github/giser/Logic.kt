package io.github.giser

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

enum class Side(val label: String) { LEFT("Sisi kiri"), RIGHT("Sisi kanan") }

/** Yang diatur sebuah strip. [stream] sama dengan AudioManager.STREAM_*, atau null untuk kecerahan layar. */
enum class Sound(val label: String, val stream: Int?, val icon: Int, val needsDnd: Boolean) {
    MEDIA("Media", 3, R.drawable.ic_music, false),
    RING("Dering", 2, R.drawable.ic_ring, true),
    NOTIFICATION("Notifikasi", 5, R.drawable.ic_bell, true),
    BRIGHTNESS("Kecerahan", null, R.drawable.ic_sun, false),
    SYSTEM("Sistem", 1, R.drawable.ic_system, true),
    CALL("Panggilan", 0, R.drawable.ic_call, false),
}

data class SideConfig(
    val on: Boolean,
    val sound: Sound,
    val thicknessDp: Int,
    val lengthPct: Int,
    /** 0 = paling atas, 100 = paling bawah. */
    val positionPct: Int,
)

/** Posisi vertikal strip dalam piksel. */
data class Span(val top: Int, val height: Int)

/**
 * Menghitung letak strip. Saat keyboard tampil, strip digeser ke atas,
 * dan dipendekkan bila ruang di atas keyboard tidak cukup.
 */
fun stripSpan(screenH: Int, lengthPct: Int, positionPct: Int, imeH: Int, margin: Int): Span {
    val usable = max(1, if (imeH > 0) screenH - imeH - margin else screenH)
    val wanted = screenH * lengthPct / 100
    val height = min(wanted, usable)
    val top = ((screenH - wanted) * positionPct / 100).coerceIn(0, usable - height)
    return Span(top, height)
}

fun positionLabel(pct: Int) = if (pct < 34) "Atas" else if (pct < 67) "Tengah" else "Bawah"

fun touchSummary(holdMs: Int, vibration: Int): String {
    val begin = if (holdMs == 0) "Mulai geser" else "Tahan $holdMs ms"
    val sign = if (vibration == 0) "bar muncul" else "terasa getar"
    return "$begin, $sign, lalu geser untuk mengatur."
}

/** Amplitudo getar Android 1..255. Nilai terkecil dibuat tetap terasa. */
fun vibrationAmplitude(pct: Int) = (30 + 225 * pct.coerceIn(1, 100) / 100f).roundToInt()

/** Mengubah gerakan jari menjadi langkah volume utuh; sisa gerakan disimpan. */
class StepCounter(private val pxPerStep: Float) {
    private var rest = 0f

    fun add(upwardPx: Float): Int {
        rest += upwardPx
        val steps = (rest / pxPerStep).toInt()
        rest -= steps * pxPerStep
        return steps
    }
}

/**
 * Kecerahan layar Android 1..255. Mata lebih peka saat layar redup, jadi posisi bar
 * dibuat melengkung supaya bagian redup bergerak lebih halus.
 */
object Brightness {
    /** Batas paling redup, supaya layar tetap terbaca. */
    const val MIN = 3
    const val MAX = 255
    private const val CURVE = 2.2

    fun toValue(fraction: Float) =
        (MIN + (MAX - MIN) * fraction.coerceIn(0f, 1f).toDouble().pow(CURVE)).roundToInt()

    fun toFraction(value: Int) =
        ((value.coerceIn(MIN, MAX) - MIN) / (MAX - MIN).toDouble()).pow(1 / CURVE).toFloat()
}

/** Mencegah autostart berputar terus bila aplikasi gagal berulang kali. */
object RestartGuard {
    const val MAX = 5
    const val WINDOW_MS = 10 * 60_000L

    fun recent(times: List<Long>, now: Long) = times.filter { now - it in 0 until WINDOW_MS }
    fun allowed(times: List<Long>, now: Long) = recent(times, now).size < MAX
}
