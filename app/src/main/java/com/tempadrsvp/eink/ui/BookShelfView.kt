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
import com.tempadrsvp.eink.storage.ShelfBook
import kotlin.math.min

data class ShelfItem(
    val book: ShelfBook,
    val cover: Bitmap?,
    val progressLabel: String
)

/**
 * Horizontal monochrome book-cover shelf. Instant page jumps, no scrolling animation.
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
            text.textSize = 14f
            canvas.drawText(emptyMessage, w / 2f, h / 2f, text)
            return
        }

        val gutter = 10f
        val side = 28f
        val usable = w - side * 2f
        pageSize = when {
            usable > 700f -> 5
            usable > 520f -> 4
            else -> 3
        }
        val slot = (usable - gutter * (pageSize - 1)) / pageSize
        val coverH = min(h * 0.68f, slot * 1.35f)
        val coverW = min(slot - 4f, coverH * 0.72f)
        val top = 8f
        val start = page * pageSize
        val end = min(items.size, start + pageSize)

        for (i in start until end) {
            val item = items[i]
            val col = i - start
            val cx = side + col * (slot + gutter) + slot / 2f
            val left = cx - coverW / 2f
            val rect = RectF(left, top, left + coverW, top + coverH)
            canvas.drawRect(rect, stroke)
            val bmp = item.cover
            if (bmp != null && !bmp.isRecycled) {
                val dst = Rect(
                    (rect.left + 2).toInt(),
                    (rect.top + 2).toInt(),
                    (rect.right - 2).toInt(),
                    (rect.bottom - 2).toInt()
                )
                canvas.drawBitmap(bmp, null, dst, bmpPaint)
            } else {
                canvas.drawRect(rect.left + 4, rect.top + 4, rect.right - 4, rect.bottom - 4, stroke)
            }
            text.textSize = 11f
            val title = item.book.title.uppercase().let { if (it.length > 14) it.take(13) + "." else it }
            canvas.drawText(title, cx, top + coverH + 16f, text)
            text.textSize = 10f
            canvas.drawText("${item.book.format}  ${item.progressLabel}", cx, top + coverH + 30f, text)
            hitRects.add(RectF(cx - slot / 2f, 0f, cx + slot / 2f, h) to item.book)
        }

        text.textSize = 10f
        canvas.drawText("${page + 1}/${lastPage() + 1}", w / 2f, h - 4f, text)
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
            hitRects.firstOrNull { it.first.contains(event.x, event.y) }?.let {
                listener?.onBookMenu(it.second)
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
        hitRects.firstOrNull { it.first.contains(x, event.y) }?.let {
            listener?.onOpen(it.second)
        }
        return true
    }
}
