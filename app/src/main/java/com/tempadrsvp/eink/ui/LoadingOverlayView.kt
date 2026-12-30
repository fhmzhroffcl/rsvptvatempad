package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.View
import com.tempadrsvp.eink.brand.LogoGeometry
import com.tempadrsvp.eink.i18n.L10n
import com.tempadrsvp.eink.text.Cjk
import com.tempadrsvp.eink.text.CjkDraw
import com.tempadrsvp.eink.text.CjkFonts

/** Framed TVA book-load / archive-scan overlay. Instant steps, no fades. */
class LoadingOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val stroke = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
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
    }
    private val bmpPaint = Paint().apply {
        isFilterBitmap = false
        isAntiAlias = false
    }

    var palette: Palette = Palette.LIGHT
        set(value) {
            field = value
            invalidate()
        }

    var cover: Bitmap? = null
    var title: String = ""
    var format: String = ""
    var stepLabel: String = L10n.calibrating()
    var progress: Float = 0.15f
    var archiveScan: Boolean = false

    /** Called after each stepped logo frame so the panel can refresh. */
    var onStep: (() -> Unit)? = null

    private val handler = Handler(Looper.getMainLooper())
    private var phase = 0
    private var running = false
    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            phase = (phase + 1) % LogoGeometry.DIRECTIONS.size
            invalidate()
            onStep?.invoke()
            handler.postDelayed(this, LogoGeometry.FRAME_MS)
        }
    }

    private fun startCycle() {
        if (running) return
        phase = 0
        running = true
        invalidate()
        handler.postDelayed(tick, LogoGeometry.FRAME_MS)
    }

    private fun stopCycle() {
        running = false
        handler.removeCallbacks(tick)
    }

    override fun setVisibility(visibility: Int) {
        val was = getVisibility()
        super.setVisibility(visibility)
        if (visibility == VISIBLE) {
            if (was != VISIBLE) startCycle()
        } else {
            stopCycle()
        }
    }

    override fun onDetachedFromWindow() {
        stopCycle()
        super.onDetachedFromWindow()
    }

    fun bindBook(title: String, format: String, cover: Bitmap?, step: Int) {
        archiveScan = false
        this.title = title
        this.format = format
        this.cover = cover
        when (step) {
            0 -> {
                stepLabel = L10n.calibrating()
                progress = 0.22f
            }
            1 -> {
                stepLabel = L10n.extracting()
                progress = 0.58f
            }
            else -> {
                stepLabel = L10n.indexing()
                progress = 0.88f
            }
        }
        visibility = VISIBLE
        invalidate()
    }

    fun bindArchive() {
        archiveScan = true
        title = L10n.archive()
        format = L10n.org()
        cover = null
        stepLabel = L10n.scanningArchive()
        progress = 0.45f
        visibility = VISIBLE
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(palette.bg)
        val w = width.toFloat()
        val h = height.toFloat()
        stroke.color = palette.fg
        fill.color = palette.fg
        text.color = palette.fg
        canvas.drawRect(24f, 36f, w - 24f, h - 36f, stroke)
        canvas.drawRect(30f, 42f, w - 30f, h - 42f, stroke)

        text.isFakeBoldText = true
        text.textSize = 16f
        canvas.drawText(if (archiveScan) L10n.scanningArchive() else L10n.loading(), w / 2f, 72f, text)
        text.isFakeBoldText = false

        val coverBox = RectF(w * 0.12f, 96f, w * 0.12f + 120f, 96f + 168f)
        canvas.drawRect(coverBox, stroke)
        val bmp = cover
        if (bmp != null && !bmp.isRecycled) {
            canvas.drawBitmap(
                bmp,
                null,
                Rect(
                    (coverBox.left + 3).toInt(),
                    (coverBox.top + 3).toInt(),
                    (coverBox.right - 3).toInt(),
                    (coverBox.bottom - 3).toInt()
                ),
                bmpPaint
            )
        } else {
            text.textSize = 14f
            canvas.drawText(L10n.org(), coverBox.centerX(), coverBox.centerY(), text)
        }

        text.textAlign = Paint.Align.LEFT
        text.textSize = 14f
        text.isFakeBoldText = true
        CjkFonts.ensure()
        val shown = if (Cjk.contains(title)) title else title.uppercase()
        CjkDraw.draw(canvas, CjkDraw.ellipsize(shown, text, width - coverBox.right - 28f), coverBox.right + 18f, 140f, text)
        text.isFakeBoldText = false
        text.textSize = 12f
        canvas.drawText(format, coverBox.right + 18f, 164f, text)
        canvas.drawText(stepLabel, coverBox.right + 18f, 196f, text)
        text.textAlign = Paint.Align.CENTER

        val mark = 112f
        val markLeft = coverBox.right + 24f
        val markTop = 214f
        LogoMark.draw(
            canvas,
            LogoGeometry.DIRECTIONS[phase],
            RectF(markLeft, markTop, markLeft + mark, markTop + mark),
            palette.fg
        )

        val barL = 56f
        val barR = w - 56f
        val barT = h - 92f
        val barB = barT + 16f
        canvas.drawRect(barL, barT, barR, barB, stroke)
        val segs = 16
        val filled = (progress.coerceIn(0f, 1f) * segs).toInt()
        val slot = (barR - barL) / segs
        for (i in 0 until filled) {
            canvas.drawRect(barL + i * slot + 2f, barT + 3f, barL + (i + 1) * slot - 2f, barB - 3f, fill)
        }
        text.textSize = 11f
        canvas.drawText(L10n.builtByFooter(), w / 2f, h - 52f, text)
    }
}
