package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.View

/** Full-screen invert used for a 1-frame e-ink ghosting clear. */
class FlashOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var flashColor: Int = 0xFF000000.toInt()
        set(value) {
            field = value
            invalidate()
        }

    init {
        visibility = GONE
        isClickable = false
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(flashColor)
    }
}
