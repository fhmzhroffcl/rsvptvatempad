package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.View
import com.tempadrsvp.eink.i18n.L10n

/**
 * Playdate-style 1-bit TemPad boot. Discrete frames at ~4.5 FPS.
 * No alpha, no grayscale, no anti-aliased blur.
 */
class TvaBootAnimView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    fun interface Listener {
        fun onBootComplete()
    }

    private val stroke = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        isAntiAlias = false
    }
    private val fill = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = false
    }
    private val text = Paint().apply {
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
        isAntiAlias = false
        isFakeBoldText = true
    }

    var palette: Palette = Palette.LIGHT
        set(value) {
            field = value
            invalidate()
        }
    var listener: Listener? = null

    private val handler = Handler(Looper.getMainLooper())
    private var frame = 0
    private var running = false
    private var completed = false

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            frame++
            invalidate()
            if (frame >= LAST_FRAME) {
                running = false
                completed = true
                listener?.onBootComplete()
                return
            }
            handler.postDelayed(this, FRAME_MS)
        }
    }

    fun start() {
        stop()
        frame = 0
        completed = false
        running = true
        invalidate()
        handler.postDelayed(tick, FRAME_MS)
    }

    fun stop() {
        running = false
        handler.removeCallbacks(tick)
    }

    fun isComplete(): Boolean = completed

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(palette.bg)
        val w = width.toFloat()
        val h = height.toFloat()
        val fg = palette.fg
        val bg = palette.bg
        stroke.color = fg
        fill.color = fg
        text.color = fg

        val left = 16f
        val right = w - 16f
        val midY = h * 0.52f

        // Frame lock / scan
        val scan = (frame.coerceAtMost(3) / 3f)
        canvas.drawRect(left, 10f, right, h - 10f, stroke)
        val scanY = 14f + (h - 28f) * scan
        canvas.drawLine(left + 4f, scanY, right - 4f, scanY, stroke)
        ditherBar(canvas, left + 8f, 16f, right - 8f, 24f)

        // Sacred Timeline sweep
        val sweepT = ((frame - 3).coerceIn(0, 5) / 5f)
        val sweepX = left + (right - left) * sweepT
        canvas.drawLine(left, midY, right, midY, stroke)
        if (frame >= 3) {
            stroke.strokeWidth = 3f
            canvas.drawLine(left, midY, sweepX, midY, stroke)
            stroke.strokeWidth = 1.5f
        }

        // Rogue branch
        if (frame in 8..12) {
            val grow = ((frame - 8).coerceAtMost(3) / 3f)
            val bx = left + (right - left) * 0.62f
            val by = midY - 28f * grow
            canvas.drawLine(bx, midY, bx + 18f, by, stroke)
            canvas.drawLine(bx + 18f, by, bx + 34f, by - 10f * grow, stroke)
        }

        // Reset charge flash / grid prune
        if (frame == 11 || frame == 12) {
            canvas.drawColor(fg)
            stroke.color = bg
            fill.color = bg
            text.color = bg
            var gx = left
            while (gx < right) {
                canvas.drawLine(gx, 12f, gx, h - 12f, stroke)
                gx += 10f
            }
            var gy = 12f
            while (gy < h - 12f) {
                canvas.drawLine(left, gy, right, gy, stroke)
                gy += 10f
            }
        }

        if (frame >= 13) {
            // Branch collapsed back into the spine
            canvas.drawLine(left, midY, right, midY, stroke)
            stroke.strokeWidth = 3f
            canvas.drawLine(left, midY, right, midY, stroke)
            stroke.strokeWidth = 1.5f
        }

        text.textSize = 13f
        val status = when {
            frame < 3 -> L10n.t("FRAME LOCK", "KUNCI BINGKAI")
            frame < 8 -> L10n.sacredTimeline()
            frame < 11 -> L10n.t("NEXUS BRANCH", "CABANG NEXUS")
            frame < 13 -> L10n.t("RESET CHARGE", "CAJ TETAPAN SEMULA")
            else -> L10n.tempadReady()
        }
        canvas.drawText(status, w / 2f, h - 18f, text)
        text.textSize = 11f
        canvas.drawText(L10n.org(), w / 2f, 40f, text)
    }

    private fun ditherBar(canvas: Canvas, l: Float, t: Float, r: Float, b: Float) {
        var y = t.toInt()
        while (y < b) {
            var x = l.toInt() + if (y % 2 == 0) 0 else 2
            while (x < r) {
                canvas.drawRect(x.toFloat(), y.toFloat(), x + 1f, y + 1f, fill)
                x += 3
            }
            y++
        }
    }

    companion object {
        const val FRAME_MS = 220L
        const val LAST_FRAME = 16
    }
}
