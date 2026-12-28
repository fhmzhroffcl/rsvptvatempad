package com.tempadrsvp.eink.ui

import android.graphics.Paint

/** Shrink monospace labels so EN/BM strings stay fully visible at 800×480. */
object TextFit {
    fun sizeFor(paint: Paint, text: String, maxWidth: Float, preferred: Float, min: Float = 8f): Float {
        var size = preferred
        paint.textSize = size
        while (size > min && paint.measureText(text) > maxWidth) {
            size -= 0.5f
            paint.textSize = size
        }
        return size
    }

    fun fits(paint: Paint, text: String, maxWidth: Float, size: Float): Boolean {
        paint.textSize = size
        return paint.measureText(text) <= maxWidth
    }
}
