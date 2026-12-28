package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import com.tempadrsvp.eink.i18n.L10n

/** Typographic shelf pager. No button boxes. */
class ShelfPagerBar(context: Context) {
    fun interface Listener {
        fun onPage(delta: Int)
    }

    var listener: Listener? = null

    private val view = PagerView(context)
    val root: View = view

    fun bind(page: Int, lastPage: Int, palette: Palette) {
        view.page = page
        view.last = lastPage
        view.palette = palette
        view.invalidate()
    }

    private inner class PagerView(context: Context) : View(context) {
        var page: Int = 0
        var last: Int = 0
        var palette: Palette = Palette.LIGHT
        private val text = Paint().apply {
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
            isAntiAlias = false
            isFakeBoldText = true
        }
        private val rule = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            isAntiAlias = false
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val w = MeasureSpec.getSize(widthMeasureSpec)
            val h = (28 * resources.displayMetrics.density).toInt().coerceAtLeast(24)
            setMeasuredDimension(w, h)
        }

        override fun onDraw(canvas: Canvas) {
            canvas.drawColor(palette.bg)
            text.color = palette.fg
            rule.color = palette.fg
            val w = width.toFloat()
            val h = height.toFloat()
            canvas.drawLine(0f, 1f, w, 1f, rule)
            val d = resources.displayMetrics.density
            text.textSize = 12f * d
            val prev = "< ${L10n.prev()}"
            val next = "${L10n.next()} >"
            val mid = "${page + 1} / ${last + 1}"
            canvas.drawText(prev, w * 0.18f, h * 0.68f, text)
            canvas.drawText(mid, w * 0.50f, h * 0.68f, text)
            canvas.drawText(next, w * 0.82f, h * 0.68f, text)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action != MotionEvent.ACTION_UP) return true
            when {
                event.x < width * 0.34f && page > 0 -> listener?.onPage(-1)
                event.x > width * 0.66f && page < last -> listener?.onPage(1)
            }
            return true
        }
    }
}
