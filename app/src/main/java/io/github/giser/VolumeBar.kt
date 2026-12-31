package io.github.giser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.view.View

/** Bar kecil yang tampil sebentar saat digeser, dengan ikon volume atau kecerahan. */
@SuppressLint("ViewConstructor")
class VolumeBar(context: Context, private val icon: Drawable, dark: Boolean) : View(context) {
    private val d = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val back = if (dark) 0xF01B221B.toInt() else 0xF0FFFFFF.toInt()
    private val track = if (dark) 0xFF3A463A.toInt() else 0xFFCBD6CB.toInt()

    init { icon.setTint(if (dark) 0xFFEDF4ED.toInt() else 0xFF132013.toInt()) }

    var fraction = 0f
        set(v) { field = v; invalidate() }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        paint.color = back
        canvas.drawRoundRect(0f, 0f, w, h, w / 2, w / 2, paint)

        val left = w / 2 - 3 * d
        val right = w / 2 + 3 * d
        val top = 14 * d
        val bottom = h - 34 * d
        paint.color = track
        canvas.drawRoundRect(left, top, right, bottom, 3 * d, 3 * d, paint)
        if (fraction > 0f) {
            paint.color = 0xFF00A800.toInt()
            canvas.drawRoundRect(left, bottom - (bottom - top) * fraction, right, bottom, 3 * d, 3 * d, paint)
        }
        val size = (16 * d).toInt()
        val x = ((w - size) / 2).toInt()
        val y = (h - 10 * d - size).toInt()
        icon.setBounds(x, y, x + size, y + size)
        icon.draw(canvas)
    }
}
