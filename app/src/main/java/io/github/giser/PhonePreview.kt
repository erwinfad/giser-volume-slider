package io.github.giser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Gambar HP yang sekaligus menjadi kontrol: ketuk untuk memilih sisi, seret untuk memindahkan strip. */
@SuppressLint("ViewConstructor")
class PhonePreview(
    context: Context,
    private val config: (Side) -> SideConfig,
    private val onSelect: (Side) -> Unit,
    private val onMove: (Side, Int, Boolean) -> Unit,
) : View(context) {
    var selected = Side.RIGHT
        set(v) { field = v; invalidate() }

    private val d = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 13 * resources.displayMetrics.scaledDensityCompat()
        textAlign = Paint.Align.CENTER
        color = context.getColor(R.color.ink_soft)
    }
    private val dash = DashPathEffect(floatArrayOf(4 * d, 3 * d), 0f)

    private val phoneW get() = 170 * d
    private val phoneL get() = (width - phoneW) / 2
    private val top get() = 6 * d
    private val phoneH get() = height - 12 * d

    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(MeasureSpec.getSize(w), (320 * d).toInt())

    override fun onDraw(c: Canvas) {
        val l = phoneL
        val r = l + phoneW
        paint.pathEffect = null
        paint.style = Paint.Style.FILL
        paint.color = context.getColor(R.color.page)
        c.drawRoundRect(l, top, r, top + phoneH, 24 * d, 24 * d, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2 * d
        paint.color = context.getColor(R.color.ink_soft)
        c.drawRoundRect(l, top, r, top + phoneH, 24 * d, 24 * d, paint)

        val mid = height / 2f
        listOf("Seret strip", "untuk", "memindahkan").forEachIndexed { i, s ->
            c.drawText(s, width / 2f, mid + (i - 1) * text.textSize * 1.4f + text.textSize / 3, text)
        }

        for (side in Side.entries) {
            val s = config(side)
            val w = max(4f, s.thicknessDp * 0.6f) * d
            val h = phoneH * s.lengthPct / 100
            val y = top + (phoneH - h) * s.positionPct / 100
            val x = if (side == Side.LEFT) l else r - w
            val round = min(w / 2, 4 * d)
            if (s.on) {
                paint.style = Paint.Style.FILL
                paint.color = context.getColor(R.color.brand)
                c.drawRoundRect(x, y, x + w, y + h, round, round, paint)
            } else {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.5f * d
                paint.pathEffect = dash
                paint.color = context.getColor(R.color.ink_soft)
                c.drawRoundRect(x, y, x + w, y + h, round, round, paint)
                paint.pathEffect = null
            }
            if (side == selected) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2 * d
                paint.color = context.getColor(R.color.ink)
                val g = 4 * d
                c.drawRoundRect(x - g, y - g, x + w + g, y + h + g, round + g, round + g, paint)
            }
        }
    }

    private var downY = 0f
    private var startPosition = 0

    // Kontrol yang sama tersedia lewat tab sisi dan slider Posisi untuk pembaca layar.
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (e.x < phoneL - 40 * d || e.x > phoneL + phoneW + 40 * d) return false
                val side = if (e.x < width / 2f) Side.LEFT else Side.RIGHT
                if (side != selected) { selected = side; onSelect(side) }
                downY = e.y
                startPosition = config(side).positionPct
                // Area strip untuk menyeret; bagian tengah tetap bisa menggulir layar.
                val x = if (side == Side.LEFT) e.x - phoneL else phoneL + phoneW - e.x
                if (x > 56 * d) return false
                parent.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> onMove(selected, position(e.y), false)
            MotionEvent.ACTION_UP -> onMove(selected, position(e.y), true)
            MotionEvent.ACTION_CANCEL -> onMove(selected, config(selected).positionPct, true)
        }
        return true
    }

    private fun position(y: Float): Int {
        val free = phoneH * (100 - config(selected).lengthPct) / 100
        return (startPosition + (y - downY) / free * 100).roundToInt().coerceIn(0, 100)
    }
}

private fun android.util.DisplayMetrics.scaledDensityCompat() =
    android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, 1f, this)
