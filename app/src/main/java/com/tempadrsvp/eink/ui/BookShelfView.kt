package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.tempadrsvp.eink.cover.CoverFrame
import com.tempadrsvp.eink.storage.ShelfBook
import com.tempadrsvp.eink.text.CjkDraw
import com.tempadrsvp.eink.text.CjkFonts
import kotlin.math.abs
import kotlin.math.min

data class ShelfItem(
    val book: ShelfBook,
    val cover: Bitmap?,
    val progressLabel: String,
    val author: String = ""
)

/**
 * Horizontal cover shelf for the 800×480 landscape screen.
 * Left/right moves the selection and pages the row. Confirm or a second tap opens.
 */
class BookShelfView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    interface Listener {
        fun onOpen(book: ShelfBook)
        fun onPage(delta: Int)
        fun onBookMenu(book: ShelfBook) {}
        fun onSelect(book: ShelfBook) {}
    }

    private val stroke = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        isAntiAlias = false
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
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

    var listener: Listener? = null
    var items: List<ShelfItem> = emptyList()
        set(value) {
            field = value
            selected = selected.coerceIn(0, (value.size - 1).coerceAtLeast(0))
            revealSelected()
            invalidate()
        }
    var page: Int = 0
        set(value) {
            field = value.coerceIn(0, lastPage())
            invalidate()
        }
    var selected: Int = 0
        private set
    var emptyMessage: String = "NO BOOKS IN FOLDER  —  TAP BROWSE"

    private val hitRects = ArrayList<Pair<RectF, Int>>()
    private var downX = 0f
    private var downY = 0f
    private var downAt = 0L
    private var swiped = false

    fun visibleCount(): Int = if (width >= 720 || width == 0) 4 else 3

    fun lastPage(): Int {
        if (items.isEmpty()) return 0
        return ((items.size - 1) / visibleCount().coerceAtLeast(1))
    }

    fun positionLabel(): String {
        if (items.isEmpty()) return "0/0"
        return "${selected + 1}/${items.size}"
    }

    fun selectedBook(): ShelfBook? = items.getOrNull(selected)?.book

    fun coverPixelSize(viewH: Int = height): Pair<Int, Int> {
        val h = viewH.coerceAtLeast(160)
        val coverH = (h - LABEL_BAND - 18f).toInt().coerceIn(120, 280)
        val coverW = (coverH * (CoverFrame.W / CoverFrame.H.toFloat())).toInt().coerceAtLeast(80)
        // Keep shelf bitmaps off the framed 160×224 case-file size.
        val safeH = if (coverW == CoverFrame.W && coverH == CoverFrame.H) coverH - 1 else coverH
        return coverW to safeH
    }

    fun step(delta: Int) {
        if (items.isEmpty() || delta == 0) return
        selected = (selected + delta).coerceIn(0, items.lastIndex)
        revealSelected()
        listener?.onSelect(items[selected].book)
        listener?.onPage(0)
        invalidate()
    }

    fun pageBy(delta: Int) {
        if (items.isEmpty() || delta == 0) return
        step(delta * visibleCount())
    }

    fun confirm() {
        selectedBook()?.let { listener?.onOpen(it) }
    }

    fun openMenu() {
        selectedBook()?.let { listener?.onBookMenu(it) }
    }

    private fun bookIndexAt(x: Float): Int? {
        if (items.isEmpty() || width <= 0) return null
        val span = visibleCount().coerceAtLeast(1)
        val slot = (x / (width.toFloat() / span)).toInt()
        if (slot !in 0 until span) return null
        val index = page * span + slot
        return index.takeIf { it in items.indices }
    }

    private fun revealSelected() {
        val span = visibleCount().coerceAtLeast(1)
        val first = page * span
        val last = first + span - 1
        if (selected < first) page = selected / span
        else if (selected > last) page = selected / span
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(palette.bg)
        val w = width.toFloat()
        val h = height.toFloat()
        stroke.color = palette.fg
        text.color = palette.fg
        hitRects.clear()
        CjkFonts.ensure()

        if (items.isEmpty()) {
            text.textAlign = Paint.Align.CENTER
            text.textSize = 14f
            canvas.drawText(emptyMessage, w / 2f, h / 2f, text)
            return
        }

        val span = visibleCount()
        val start = page * span
        val end = min(items.size, start + span)
        val slot = w / span
        val (coverW, coverH) = coverSize(h, slot)
        val blockH = coverH + LABEL_BAND
        val top0 = ((h - 16f - blockH) / 2f).coerceAtLeast(6f)

        for (i in start until end) {
            val item = items[i]
            val slotIndex = i - start
            val cx = slot * slotIndex + slot / 2f
            val left = cx - coverW / 2f
            val top = top0
            val rect = RectF(left, top, left + coverW, top + coverH)
            canvas.drawRect(rect, stroke)
            val bmp = item.cover
            if (bmp != null && !bmp.isRecycled) {
                var dw = rect.height() * bmp.width / bmp.height.toFloat()
                var dh = rect.height()
                if (dw > rect.width()) {
                    dw = rect.width()
                    dh = rect.width() * bmp.height / bmp.width.toFloat()
                }
                val dst = Rect(
                    (rect.left + (rect.width() - dw) / 2f).toInt(),
                    (rect.top + (rect.height() - dh) / 2f).toInt(),
                    (rect.left + (rect.width() + dw) / 2f).toInt(),
                    (rect.top + (rect.height() + dh) / 2f).toInt()
                )
                canvas.save()
                canvas.clipRect(rect)
                canvas.drawBitmap(bmp, null, dst, bmpPaint)
                canvas.restore()
            }

            val chosen = i == selected
            if (chosen) {
                text.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                text.textSize = 22f
                text.textAlign = Paint.Align.CENTER
                canvas.drawText("[", rect.left - 10f, rect.centerY() + 8f, text)
                canvas.drawText("]", rect.right + 10f, rect.centerY() + 8f, text)
            }

            val labelW = slot - 16f
            text.typeface = Typeface.create(Typeface.MONOSPACE, if (chosen) Typeface.BOLD else Typeface.NORMAL)
            text.textSize = 13f
            val title = item.book.title.ifBlank { "UNTITLED" }
            val titleLines = CjkDraw.wrap(title, text, labelW, 2)
            var y = rect.bottom + 16f
            titleLines.forEach { line ->
                CjkDraw.draw(canvas, line, cx, y, text)
                y += 15f
            }
            if (titleLines.size < 2) y += 15f
            text.typeface = Typeface.MONOSPACE
            text.textSize = 12f
            val author = item.author.ifBlank { "UNKNOWN AUTHOR" }
            CjkDraw.draw(canvas, CjkDraw.ellipsize(author, text, labelW), cx, y, text)
            y += 14f
            text.textSize = 10f
            val progress = subtleProgress(item.progressLabel)
            if (progress.isNotBlank()) canvas.drawText(progress, cx, y, text)
            if (chosen) {
                canvas.drawLine(cx - 28f, y + 4f, cx + 28f, y + 4f, stroke)
            }
            hitRects.add(RectF(slot * slotIndex, 0f, slot * (slotIndex + 1), h) to i)
        }

        text.typeface = Typeface.MONOSPACE
        text.textSize = 12f
        text.textAlign = Paint.Align.CENTER
        canvas.drawText(positionLabel(), w / 2f, h - 4f, text)
    }

    private fun coverSize(viewH: Float, slot: Float): Pair<Float, Float> {
        val maxH = (viewH - LABEL_BAND - 16f).coerceAtLeast(120f)
        var coverH = maxH
        var coverW = coverH * (CoverFrame.W / CoverFrame.H.toFloat())
        val maxW = (slot - 28f).coerceAtLeast(72f)
        if (coverW > maxW) {
            coverW = maxW
            coverH = coverW * (CoverFrame.H / CoverFrame.W.toFloat())
        }
        return coverW to coverH
    }

    private fun subtleProgress(label: String): String {
        val trimmed = label.trim()
        if (trimmed.isEmpty() || trimmed == "NEW") return trimmed
        return trimmed.substringBefore("  ").ifBlank { trimmed }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                downAt = event.eventTime
                swiped = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (abs(event.x - downX) > 36f) swiped = true
                return true
            }
            MotionEvent.ACTION_UP -> {
                val held = event.eventTime - downAt
                val dx = event.x - downX
                if (swiped || abs(dx) > 48f) {
                    step(if (dx < 0f) 1 else -1)
                    return true
                }
                val index = bookIndexAt(event.x)
                if (index != null) {
                    selected = index
                    revealSelected()
                    invalidate()
                    if (held >= 450L) {
                        listener?.onBookMenu(items[index].book)
                    } else {
                        listener?.onSelect(items[index].book)
                        listener?.onOpen(items[index].book)
                    }
                }
                return true
            }
        }
        return true
    }

    companion object {
        private const val LABEL_BAND = 78f
    }
}
