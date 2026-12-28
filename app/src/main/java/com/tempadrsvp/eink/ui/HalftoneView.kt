package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

/** Static dithered accent strip. Never animates. */
class HalftoneView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    var palette: Palette = Palette.LIGHT
        set(value) {
            field = value
            invalidate()
        }

    init {
        setWillNotDraw(false)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width
        val h = height
        if (w <= 0 || h <= 0) return
        canvas.drawColor(palette.bg)
        paint.color = palette.fg
        val step = 3
        var y = 0
        while (y < h) {
            var x = if ((y / step) % 2 == 0) 0 else step / 2
            while (x < w) {
                canvas.drawRect(x.toFloat(), y.toFloat(), (x + 1).toFloat(), (y + 1).toFloat(), paint)
                x += step
            }
            y += step
        }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas.drawLine(0f, 0.5f, w.toFloat(), 0.5f, paint)
        canvas.drawLine(0f, h - 0.5f, w.toFloat(), h - 0.5f, paint)
        paint.style = Paint.Style.FILL
    }
}
