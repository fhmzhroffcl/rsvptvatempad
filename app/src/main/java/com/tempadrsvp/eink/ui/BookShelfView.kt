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
import kotlin.math.min

data class ShelfItem(
    val book: ShelfBook,
    val cover: Bitmap?,
    val progressLabel: String,
    val author: String = ""
)

/**
 * S4-style library list: large cover, title, and author on each row.
 * Instant page jumps, no scrolling animation.
 */
class BookShelfView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    interface Listener {
        fun onOpen(book: ShelfBook)
        fun onPage(delta: Int)
        fun onBookMenu(book: ShelfBook) {}
    }

    private val stroke = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
    }
    private val fill = Paint().apply { style = Paint.Style.FILL }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.LEFT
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
            page = page.coerceIn(0, lastPage())
            invalidate()
        }
    var page: Int = 0
        set(value) {
            field = value.coerceIn(0, lastPage())
            invalidate()
        }
    var emptyMessage: String = "NO BOOKS IN FOLDER  —  TAP BROWSE"

    private val hitRects = ArrayList<Pair<RectF, ShelfBook>>()
    private var pageSize: Int = 4
    private var downX = 0f
    private var downY = 0f
    private var downAt = 0L

    fun lastPage(): Int {
        if (items.isEmpty()) return 0
        return ((items.size - 1) / pageSize.coerceAtLeast(1))
    }

    private fun rowsForHeight(h: Float): Int = when {
        h > 360f -> 3
        h > 220f -> 2
        else -> 2
    }

    fun coverPixelSize(viewH: Int = height): Pair<Int, Int> {
        val rows = rowsForHeight(viewH.toFloat().coerceAtLeast(1f))
        val rowH = viewH.toFloat().coerceAtLeast(1f) / rows
        val coverH = (rowH - 10f).coerceAtLeast(56f).toInt()
        val coverW = (coverH * (CoverFrame.W / CoverFrame.H.toFloat())).toInt().coerceAtLeast(40)
        return coverW to coverH
    }

    private fun bookAt(x: Float, y: Float): ShelfBook? {
        if (items.isEmpty() || height <= 0) return null
        pageSize = rowsForHeight(height.toFloat())
        val rowH = height.toFloat() / pageSize
        val row = (y / rowH).toInt()
        val index = page * pageSize + row
        if (row !in 0 until pageSize || index !in items.indices) return null
        return items[index].book
    }

    fun pageBy(delta: Int) {
        page = (page + delta).coerceIn(0, lastPage())
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(palette.bg)
        val w = width.toFloat()
        val h = height.toFloat()
        stroke.color = palette.fg
        fill.color = palette.fg
        text.color = palette.fg
        hitRects.clear()

        if (items.isEmpty()) {
            text.textAlign = Paint.Align.CENTER
            text.textSize = 14f
            canvas.drawText(emptyMessage, w / 2f, h / 2f, text)
            text.textAlign = Paint.Align.LEFT
            return
        }

        pageSize = rowsForHeight(h)
        val rowH = h / pageSize
        val coverH = (rowH - 10f).coerceAtLeast(56f)
        val coverW = coverH * (com.tempadrsvp.eink.cover.CoverFrame.W / com.tempadrsvp.eink.cover.CoverFrame.H.toFloat())
        val start = page * pageSize
        val end = min(items.size, start + pageSize)

        for (i in start until end) {
            val item = items[i]
            val row = i - start
            val top = row * rowH + 4f
            val left = 10f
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
            } else {
                canvas.drawRect(rect.left + 4, rect.top + 4, rect.right - 4, rect.bottom - 4, stroke)
            }
            val textLeft = rect.right + 12f
            text.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            text.textSize = 15f
            val title = item.book.title.ifBlank { "UNTITLED" }
            canvas.drawText(ellipsize(title, w - textLeft - 12f), textLeft, top + 22f, text)
            text.typeface = Typeface.MONOSPACE
            text.textSize = 14f
            val author = item.author.ifBlank { "UNKNOWN AUTHOR" }
            canvas.drawText(ellipsize(author, w - textLeft - 12f), textLeft, top + 42f, text)
            text.textSize = 14f
            canvas.drawText("${item.book.format}   ${item.progressLabel}", textLeft, top + 60f, text)
            canvas.drawLine(8f, top + rowH - 4f, w - 8f, top + rowH - 4f, stroke)
            hitRects.add(RectF(0f, row * rowH, w, (row + 1) * rowH) to item.book)
        }

        text.textAlign = Paint.Align.CENTER
        text.textSize = 14f
        canvas.drawText("${page + 1}/${lastPage() + 1}", w / 2f, h - 4f, text)
        text.textAlign = Paint.Align.LEFT
    }

    private fun ellipsize(value: String, maxWidth: Float): String {
        if (text.measureText(value) <= maxWidth) return value
        var cut = value
        while (cut.isNotEmpty() && text.measureText("$cut.") > maxWidth) {
            cut = cut.dropLast(1)
        }
        return if (cut.isEmpty()) value.take(1) else "$cut."
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            downX = event.x
            downY = event.y
            downAt = event.eventTime
            return true
        }
        if (event.action != MotionEvent.ACTION_UP) return true
        val held = event.eventTime - downAt
        if (held >= 450L) {
            bookAt(event.x, event.y)?.let {
                listener?.onBookMenu(it)
                return true
            }
        }
        val x = event.x
        if (x < 24f && page > 0) {
            pageBy(-1)
            listener?.onPage(-1)
            return true
        }
        if (x > width - 24f && page < lastPage()) {
            pageBy(1)
            listener?.onPage(1)
            return true
        }
        bookAt(x, event.y)?.let {
            listener?.onOpen(it)
        }
        return true
    }
}
