package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import com.tempadrsvp.eink.i18n.L10n
import com.tempadrsvp.eink.parse.TocEntry
import com.tempadrsvp.eink.text.Cjk
import com.tempadrsvp.eink.text.CjkDraw
import com.tempadrsvp.eink.text.CjkFonts

/** Contents list. Current chapter stays inverted. Tap or confirm jumps. */
class ChaptersView(context: Context) : View(context) {

    interface Host {
        fun onJumpChapter(entry: TocEntry)
        fun onPrevChapter()
        fun onNextChapter()
        fun onCloseChapters()
    }

    var palette: Palette = Palette.LIGHT
    var host: Host? = null
    var bookTitle: String = ""
    var entries: List<TocEntry> = emptyList()
        set(value) {
            field = value
            selected = selected.coerceIn(0, (value.size - 1).coerceAtLeast(0))
            invalidate()
        }
    var currentIndex: Int = 0
    var selected: Int = 0
        private set

    private val paint = Paint().apply {
        typeface = Typeface.MONOSPACE
        isAntiAlias = false
    }

    fun bind(entries: List<TocEntry>, current: Int, title: String) {
        this.entries = entries
        currentIndex = current.coerceIn(0, (entries.size - 1).coerceAtLeast(0))
        selected = currentIndex
        bookTitle = title
        invalidate()
    }

    fun step(delta: Int) {
        if (entries.isEmpty()) return
        selected = (selected + delta).coerceIn(0, entries.lastIndex)
        invalidate()
    }

    fun confirm() {
        entries.getOrNull(selected)?.let { host?.onJumpChapter(it) }
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(palette.bg)
        CjkFonts.ensure()
        paint.color = palette.fg
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        canvas.drawRect(8f, 8f, width - 8f, height - 8f, paint)
        paint.style = Paint.Style.FILL
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        paint.textSize = 18f
        canvas.drawText(L10n.contents(), 20f, 36f, paint)
        paint.typeface = Typeface.MONOSPACE
        paint.textSize = 12f
        val shownTitle = if (Cjk.contains(bookTitle)) bookTitle else bookTitle.uppercase()
        CjkDraw.draw(canvas, CjkDraw.ellipsize(shownTitle, paint, width - 40f), 20f, 54f, paint)
        canvas.drawLine(16f, 62f, width - 16f, 62f, paint)

        val top = 70f
        val rowH = 28f
        val bottomBar = height - 48f
        val visible = ((bottomBar - top) / rowH).toInt().coerceAtLeast(1)
        val start = (selected - visible + 1).coerceAtLeast(0).coerceAtMost((entries.size - visible).coerceAtLeast(0))
        for (i in 0 until visible) {
            val index = start + i
            val entry = entries.getOrNull(index) ?: break
            val y = top + i * rowH
            val current = index == currentIndex
            val active = index == selected
            if (active || current) {
                paint.color = palette.fg
                canvas.drawRect(16f, y, width - 16f, y + rowH - 2f, paint)
                paint.color = palette.bg
            } else {
                paint.color = palette.fg
            }
            paint.textSize = 13f
            val mark = if (current) "> " else "  "
            val indent = "  ".repeat(entry.level.coerceIn(0, 3))
            val row = mark + indent + entry.title
            CjkDraw.draw(canvas, CjkDraw.ellipsize(row, paint, width - 48f), 24f, y + 19f, paint)
            paint.color = palette.fg
        }

        val labels = listOf(L10n.prevChapter(), L10n.nextChapter(), L10n.jumpTo(), L10n.close())
        val slot = (width - 24f) / labels.size
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        labels.forEachIndexed { i, label ->
            val cx = 12f + slot * i + slot / 2f
            if (i == 2) {
                paint.color = palette.fg
                canvas.drawRect(12f + slot * i, height - 42f, 12f + slot * (i + 1), height - 14f, paint)
                paint.color = palette.bg
            } else {
                paint.color = palette.fg
            }
            canvas.drawText(label, cx, height - 22f, paint)
            if (i > 0) {
                paint.color = palette.fg
                canvas.drawLine(12f + slot * i, height - 40f, 12f + slot * i, height - 16f, paint)
            }
        }
        paint.textAlign = Paint.Align.LEFT
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return true
        if (event.y >= height - 48f) {
            val slot = (width - 24f) / 4f
            when (((event.x - 12f) / slot).toInt().coerceIn(0, 3)) {
                0 -> host?.onPrevChapter()
                1 -> host?.onNextChapter()
                2 -> confirm()
                else -> host?.onCloseChapters()
            }
            return true
        }
        val top = 70f
        val rowH = 28f
        val visible = (((height - 48f) - top) / rowH).toInt().coerceAtLeast(1)
        val start = (selected - visible + 1).coerceAtLeast(0).coerceAtMost((entries.size - visible).coerceAtLeast(0))
        val index = start + ((event.y - top) / rowH).toInt()
        if (index in entries.indices) {
            if (index == selected) host?.onJumpChapter(entries[index]) else {
                selected = index
                invalidate()
            }
        }
        return true
    }
}
