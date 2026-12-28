package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.View
import com.tempadrsvp.eink.brand.LogoGeometry
import com.tempadrsvp.eink.i18n.L10n

/**
 * Splash cycles Direction A, B, then C, then holds the Direction A lockup.
 * Frames step. There is no fade.
 */
class SplashView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val body = Paint().apply {
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
        isAntiAlias = false
    }
    private val fill = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = false
    }
    private val bitmapPaint = Paint().apply {
        isFilterBitmap = false
        isAntiAlias = false
    }
    private var lockup: Bitmap? = null
    private var lockupDark: Boolean? = null

    var palette: Palette = Palette.LIGHT
        set(value) {
            field = value
            invalidate()
        }

    /** Called after each stepped frame so the panel can refresh. */
    var onStep: (() -> Unit)? = null

    private val handler = Handler(Looper.getMainLooper())
    private var phase = 0
    private var running = false
    private var settled = false

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            if (phase >= 2) {
                running = false
                settled = true
                invalidate()
                onStep?.invoke()
                return
            }
            phase++
            invalidate()
            onStep?.invoke()
            handler.postDelayed(this, LogoGeometry.FRAME_MS)
        }
    }

    fun start() {
        stop()
        phase = 0
        settled = false
        running = true
        invalidate()
        handler.postDelayed(tick, LogoGeometry.FRAME_MS)
    }

    fun stop() {
        running = false
        handler.removeCallbacks(tick)
    }

    fun isSettled(): Boolean = settled

    override fun setVisibility(visibility: Int) {
        super.setVisibility(visibility)
        if (visibility == VISIBLE) start() else stop()
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(palette.bg)
        val w = width.toFloat()
        val h = height.toFloat()
        body.color = palette.fg
        fill.color = palette.fg

        if (settled) {
            val dark = palette.bg == Color.BLACK
            if (lockup == null || lockupDark != dark) {
                lockup = BrandIcons.bitmap(this, dark, MarkKind.LOCKUP)
                lockupDark = dark
            }
            lockup?.let { bmp ->
                val maxH = h * 0.46f
                val maxW = w * 0.62f
                val scale = minOf(maxW / bmp.width, maxH / bmp.height)
                val dw = bmp.width * scale
                val dh = bmp.height * scale
                val left = (w - dw) / 2f
                val top = h * 0.16f
                canvas.drawBitmap(bmp, null, RectF(left, top, left + dw, top + dh), bitmapPaint)
            }
        } else {
            val size = minOf(w, h) * 0.46f
            val left = (w - size) / 2f
            val top = h * 0.14f
            LogoMark.draw(
                canvas,
                LogoGeometry.DIRECTIONS[phase.coerceIn(0, 2)],
                RectF(left, top, left + size, top + size),
                palette.fg
            )
        }

        body.textSize = 13f
        canvas.drawText(L10n.tempadModel(), w / 2f, h * 0.70f, body)
        canvas.drawText(L10n.offlineTerminal(), w / 2f, h * 0.76f, body)

        var x = 80f
        while (x < w - 80f) {
            canvas.drawRect(x, h * 0.80f, x + 2f, h * 0.80f + 2f, fill)
            x += 6f
        }
        body.textSize = 11f
        canvas.drawText(L10n.builtByFooter(), w / 2f, h * 0.88f, body)
    }
}
