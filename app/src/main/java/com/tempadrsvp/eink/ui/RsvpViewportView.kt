package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.tempadrsvp.eink.rsvp.RsvpOptions
import com.tempadrsvp.eink.rsvp.TextFit
import com.tempadrsvp.eink.text.Cjk
import com.tempadrsvp.eink.text.CjkDraw
import com.tempadrsvp.eink.text.CjkFonts
import kotlin.math.ceil
import kotlin.math.max

/**
 * RSVP viewport supporting ORP, CENTER, BIONIC, and CONTEXT modes.
 * During playback this is the only view that invalidates.
 */
class RsvpViewportView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    interface Listener {
        fun onCenterTap()
        fun onLeftTap()
        fun onRightTap()
    }

    private val wordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.LEFT
    }
    private val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
        isFakeBoldText = true
    }
    private val invertPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
        isFakeBoldText = true
    }
    private val tickPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    private val guidePaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
    }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
    }
    private val contextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
    }
    private val fill = Paint().apply { style = Paint.Style.FILL }

    var palette: Palette = Palette.LIGHT
        set(value) {
            field = value
            invalidate()
        }

    var listener: Listener? = null
    var fontPx: Float = 48f
        set(value) {
            field = value
            invalidate()
        }

    var rsvpMode: Int = RsvpOptions.MODE_ORP
    var focalStyle: Int = RsvpOptions.FOCAL_BOLD_TICKS
    var anchorPct: Int = 36
    var fontFamily: Int = RsvpOptions.FONT_MONO
    var holdLabel: String = "HOLD"

    private var word: String = ""
    private var focalIndex: Int = 0
    private var playing: Boolean = false
    private var prevWord: String = ""
    private var nextWord: String = ""
    var emptyHint: String = "TAP CENTER OR [PLAY]"

    fun showWord(
        text: String,
        focal: Int,
        isPlaying: Boolean,
        previous: String = "",
        next: String = ""
    ) {
        word = text
        focalIndex = focal.coerceIn(0, (text.length - 1).coerceAtLeast(0))
        playing = isPlaying
        prevWord = previous
        nextWord = next
        invalidate()
    }

    fun applyTypeface() {
        val base = when (fontFamily) {
            RsvpOptions.FONT_SANS -> Typeface.SANS_SERIF
            RsvpOptions.FONT_SERIF -> Typeface.SERIF
            else -> Typeface.MONOSPACE
        }
        wordPaint.typeface = base
        boldPaint.typeface = Typeface.create(base, Typeface.BOLD)
        invertPaint.typeface = Typeface.create(base, Typeface.BOLD)
        hintPaint.typeface = base
        contextPaint.typeface = base
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(palette.bg)
        val w = width.toFloat()
        val h = height.toFloat()
        tickPaint.color = palette.fg
        guidePaint.color = palette.fg
        wordPaint.color = palette.fg
        boldPaint.color = palette.fg
        invertPaint.color = palette.bg
        hintPaint.color = palette.fg
        contextPaint.color = palette.fg
        fill.color = palette.fg
        CjkFonts.ensure()
        val cjkChunk = Cjk.contains(word)
        val useOrp = !cjkChunk && (rsvpMode == RsvpOptions.MODE_ORP || rsvpMode == RsvpOptions.MODE_BIONIC)
        val anchorX = if (useOrp) w * (anchorPct / 100f) else w * 0.50f
        val baseline = h * 0.58f
        val fitted = TextFit.fitSize(fontPx) { size ->
            wordPaint.textSize = size
            boldPaint.textSize = size
            textFits(word, size, useOrp, anchorX, w)
        }
        wordPaint.textSize = fitted
        boldPaint.textSize = fitted
        invertPaint.textSize = fitted
        hintPaint.textSize = fitted * 0.28f
        contextPaint.textSize = fitted * 0.32f
        fittedFontPx = fitted

        canvas.drawLine(16f, h * 0.22f, w - 16f, h * 0.22f, guidePaint)
        canvas.drawLine(16f, h * 0.82f, w - 16f, h * 0.82f, guidePaint)

        var y = h * 0.30f
        while (y < h * 0.74f) {
            canvas.drawLine(8f, y, 16f, y, tickPaint)
            canvas.drawLine(w - 16f, y, w - 8f, y, tickPaint)
            y += 10f
        }

        if (word.isEmpty()) {
            canvas.drawText(emptyHint, w / 2f, baseline, hintPaint)
            return
        }

        if (rsvpMode == RsvpOptions.MODE_CONTEXT) {
            if (prevWord.isNotBlank()) CjkDraw.draw(canvas, prevWord, w / 2f, h * 0.34f, contextPaint)
            if (nextWord.isNotBlank()) CjkDraw.draw(canvas, nextWord, w / 2f, h * 0.78f, contextPaint)
        }

        val phraseLines = if (word.contains(' ') && CjkDraw.measure(word, wordPaint) > w - 32f) {
            TextFit.wrapPhrase(word, w - 32f) { CjkDraw.measure(it, wordPaint) }
        } else {
            listOf(word)
        }
        if (phraseLines.size > 1) {
            drawWrappedPhrase(canvas, phraseLines, w, baseline)
        } else if (cjkChunk || rsvpMode == RsvpOptions.MODE_CENTER || rsvpMode == RsvpOptions.MODE_CONTEXT) {
            drawCentered(canvas, w, baseline)
        } else when (rsvpMode) {
            RsvpOptions.MODE_BIONIC -> drawBionic(canvas, anchorX, baseline, useOrp)
            else -> drawOrp(canvas, anchorX, baseline)
        }

        if (!playing) {
            hintPaint.textSize = fontPx * 0.24f
            canvas.drawText(holdLabel, w / 2f, h * 0.16f, hintPaint)
        }
    }

    var fittedFontPx: Float = 48f
        private set

    private fun textFits(text: String, size: Float, useOrp: Boolean, anchorX: Float, width: Float): Boolean {
        if (text.isEmpty()) return true
        wordPaint.textSize = size
        boldPaint.textSize = size
        if (text.contains(' ')) {
            val lines = TextFit.wrapPhrase(text, width - 32f) { CjkDraw.measure(it, wordPaint) }
            return lines.all { CjkDraw.measure(it, wordPaint) <= width - 32f } && size * 2.4f < height * 0.5f
        }
        if (!useOrp) return CjkDraw.measure(text, wordPaint) <= width - 32f
        if (rsvpMode == RsvpOptions.MODE_BIONIC) {
            val parts = text.split(' ')
            var total = 0f
            parts.forEachIndexed { i, part ->
                val letters = part.count { it.isLetterOrDigit() }.coerceAtLeast(1)
                val cut = kotlin.math.ceil(letters * 0.40).toInt().coerceAtLeast(1).coerceAtMost(part.length)
                total += boldPaint.measureText(part.take(cut)) + wordPaint.measureText(part.drop(cut))
                if (i < parts.lastIndex) total += wordPaint.measureText(" ")
            }
            val idx = focalIndex.coerceIn(0, text.lastIndex)
            val start = anchorX - measureBionicPrefix(text.substring(0, idx)) * 1.2f
            return start >= 16f && start + total * 1.2f <= width - 16f
        }
            val idx = focalIndex.coerceIn(0, text.lastIndex)
            val before = CjkDraw.measure(text.substring(0, idx), wordPaint) * 1.15f
            val focal = CjkDraw.measure(text.substring(idx, idx + 1), boldPaint) * 1.15f
            val after = CjkDraw.measure(text.substring(idx + 1), wordPaint) * 1.15f
            val start = anchorX - before - focal / 2f
            return start >= 16f && start + before + focal + after <= width - 16f
    }

    private fun drawWrappedPhrase(canvas: Canvas, lines: List<String>, w: Float, baseline: Float) {
        val gap = fittedFontPx * 1.15f
        val top = baseline - gap * (lines.size - 1) / 2f
        lines.forEachIndexed { i, line ->
            CjkDraw.draw(canvas, line, w / 2f, top + i * gap, boldPaint)
        }
    }

    private fun drawOrp(canvas: Canvas, anchorX: Float, baseline: Float) {
        val idx = focalIndex.coerceIn(0, word.lastIndex)
        val before = word.substring(0, idx)
        val focal = word.substring(idx, idx + 1)
        val after = word.substring(idx + 1)
        val beforeW = CjkDraw.measure(before, wordPaint)
        val focalW = CjkDraw.measure(focal, boldPaint)
        val startX = anchorX - beforeW - focalW / 2f
        CjkDraw.draw(canvas, before, startX, baseline, wordPaint)
        drawFocal(canvas, focal, startX + beforeW, baseline, focalW, anchorX)
        CjkDraw.draw(canvas, after, startX + beforeW + focalW, baseline, wordPaint)
        drawTicks(canvas, anchorX, baseline)
    }

    private fun drawCentered(canvas: Canvas, w: Float, baseline: Float) {
        val paint = if (focalStyle == RsvpOptions.FOCAL_NONE) wordPaint else boldPaint
        val textW = CjkDraw.measure(word, paint)
        val startX = (w - textW) / 2f
        CjkDraw.draw(canvas, word, startX, baseline, paint)
        if (focalStyle == RsvpOptions.FOCAL_UNDERLINE) {
            canvas.drawLine(startX, baseline + 4f, startX + textW, baseline + 4f, tickPaint)
        }
    }

    private fun drawBionic(canvas: Canvas, anchorX: Float, baseline: Float, useOrp: Boolean) {
        val parts = word.split(' ')
        val boldLens = parts.map { part ->
            val letters = part.count { it.isLetterOrDigit() }.coerceAtLeast(1)
            ceil(letters * 0.40).toInt().coerceAtLeast(1)
        }
        var total = 0f
        parts.forEachIndexed { i, part ->
            total += boldPaint.measureText(part.take(boldLens[i])) + wordPaint.measureText(part.drop(boldLens[i]))
            if (i < parts.lastIndex) total += wordPaint.measureText(" ")
        }
        var x = if (useOrp) {
            val idx = focalIndex.coerceIn(0, word.lastIndex)
            val before = word.substring(0, idx)
            anchorX - measureBionicPrefix(before)
        } else {
            (width - total) / 2f
        }
        parts.forEachIndexed { i, part ->
            val cut = boldLens[i].coerceAtMost(part.length)
            val head = part.take(cut)
            val tail = part.drop(cut)
            canvas.drawText(head, x, baseline, boldPaint)
            x += boldPaint.measureText(head)
            canvas.drawText(tail, x, baseline, wordPaint)
            x += wordPaint.measureText(tail)
            if (i < parts.lastIndex) {
                canvas.drawText(" ", x, baseline, wordPaint)
                x += wordPaint.measureText(" ")
            }
        }
        if (useOrp) drawTicks(canvas, anchorX, baseline)
    }

    private fun measureBionicPrefix(prefix: String): Float {
        // Approximate prefix width using the same 40% bold split per word.
        var w = 0f
        val parts = prefix.split(' ')
        parts.forEachIndexed { i, part ->
            val letters = part.count { it.isLetterOrDigit() }.coerceAtLeast(1)
            val cut = ceil(letters * 0.40).toInt().coerceAtLeast(1).coerceAtMost(part.length)
            w += boldPaint.measureText(part.take(cut)) + wordPaint.measureText(part.drop(cut))
            if (i < parts.lastIndex) w += wordPaint.measureText(" ")
        }
        return w
    }

    private fun drawFocal(
        canvas: Canvas,
        focal: String,
        x: Float,
        baseline: Float,
        focalW: Float,
        anchorX: Float
    ) {
        when (focalStyle) {
            RsvpOptions.FOCAL_INVERT -> {
                val top = baseline - fittedFontPx * 0.92f
                val bot = baseline + fittedFontPx * 0.18f
                canvas.drawRect(x - 2f, top, x + focalW + 2f, bot, fill)
                CjkDraw.draw(canvas, focal, x, baseline, invertPaint)
            }
            RsvpOptions.FOCAL_UNDERLINE -> {
                CjkDraw.draw(canvas, focal, x, baseline, boldPaint)
                canvas.drawLine(x, baseline + 4f, x + focalW, baseline + 4f, tickPaint)
            }
            RsvpOptions.FOCAL_NONE -> CjkDraw.draw(canvas, focal, x, baseline, wordPaint)
            else -> CjkDraw.draw(canvas, focal, x, baseline, boldPaint)
        }
    }

    private fun drawTicks(canvas: Canvas, anchorX: Float, baseline: Float) {
        if (focalStyle != RsvpOptions.FOCAL_BOLD_TICKS) return
        val tickTop = baseline - fittedFontPx * 1.05f
        val tickBot = baseline + fittedFontPx * 0.28f
        val tickLen = max(10f, fittedFontPx * 0.28f)
        canvas.drawLine(anchorX, tickTop, anchorX, tickTop + tickLen, tickPaint)
        canvas.drawLine(anchorX, tickBot, anchorX, tickBot + tickLen, tickPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            val x = event.x
            val w = width.toFloat().coerceAtLeast(1f)
            when {
                x < w * 0.22f -> listener?.onLeftTap()
                x > w * 0.78f -> listener?.onRightTap()
                else -> listener?.onCenterTap()
            }
            return true
        }
        return true
    }
}
