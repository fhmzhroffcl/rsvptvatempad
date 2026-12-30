package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import com.tempadrsvp.eink.i18n.L10n
import com.tempadrsvp.eink.persist.Bookmark
import com.tempadrsvp.eink.text.Cjk
import com.tempadrsvp.eink.text.CjkDraw
import com.tempadrsvp.eink.text.CjkFonts
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Hairline bookmark list: jump, rename, delete. Volume keys step the selection. */
class BookmarksView(context: Context) : View(context) {

    interface Host {
        fun onJump(mark: Bookmark)
        fun onRename(mark: Bookmark)
        fun onDelete(mark: Bookmark)
        fun onCloseBookmarks()
    }

    var palette: Palette = Palette.LIGHT
    var host: Host? = null
    var bookTitle: String = ""
    var marks: List<Bookmark> = emptyList()
        set(value) {
            field = value
            selected = selected.coerceIn(0, (value.size - 1).coerceAtLeast(0))
            invalidate()
        }
    var selected: Int = 0
        private set

    private val paint = Paint().apply {
        typeface = Typeface.MONOSPACE
        isAntiAlias = false
    }
    private val hits = ArrayList<Pair<Float, Float>>()
    private var downY = 0f

    fun step(delta: Int) {
        if (marks.isEmpty()) return
        selected = (selected + delta).coerceIn(0, marks.lastIndex)
        invalidate()
    }

    fun selectedMark(): Bookmark? = marks.getOrNull(selected)

    fun confirm() {
        selectedMark()?.let { host?.onJump(it) }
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
        canvas.drawText(L10n.bookmarks(), 20f, 36f, paint)
        paint.typeface = Typeface.MONOSPACE
        paint.textSize = 12f
        val shownTitle = if (Cjk.contains(bookTitle)) bookTitle else bookTitle.uppercase()
        CjkDraw.draw(canvas, CjkDraw.ellipsize(shownTitle, paint, width - 40f), 20f, 54f, paint)
        canvas.drawLine(16f, 62f, width - 16f, 62f, paint)

        hits.clear()
        val top = 70f
        val rowH = 52f
        val bottomBar = height - 48f
        if (marks.isEmpty()) {
            canvas.drawText(L10n.noBookmarks(), 20f, top + 24f, paint)
        } else {
            val visible = ((bottomBar - top) / rowH).toInt().coerceAtLeast(1)
            val start = (selected - visible + 1).coerceAtLeast(0).coerceAtMost((marks.size - visible).coerceAtLeast(0))
            for (i in 0 until visible) {
                val index = start + i
                val mark = marks.getOrNull(index) ?: break
                val y = top + i * rowH
                hits.add(y to y + rowH)
                val active = index == selected
                if (active) {
                    paint.color = palette.fg
                    canvas.drawRect(16f, y, width - 16f, y + rowH - 4f, paint)
                    paint.color = palette.bg
                } else {
                    paint.color = palette.fg
                }
                paint.textSize = 13f
                paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                val label = mark.displayLabel()
                val shown = if (Cjk.contains(label)) label else label.uppercase()
                CjkDraw.draw(canvas, CjkDraw.ellipsize(shown, paint, width - 48f), 24f, y + 18f, paint)
                paint.typeface = Typeface.MONOSPACE
                paint.textSize = 11f
                val whenSaved = if (mark.timestamp > 0L) {
                    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(mark.timestamp))
                } else {
                    ""
                }
                val chapter = if (Cjk.contains(mark.chapterName)) mark.chapterName else mark.chapterName.uppercase()
                val meta = "${chapter}   ${mark.percent}%   W${mark.wordIndex + 1}   $whenSaved".trim()
                CjkDraw.draw(canvas, CjkDraw.ellipsize(meta, paint, width - 48f), 24f, y + 34f, paint)
                CjkDraw.draw(canvas, CjkDraw.ellipsize(mark.snippet, paint, width - 48f), 24f, y + 46f, paint)
                paint.color = palette.fg
            }
        }

        val labels = listOf(L10n.jumpTo(), L10n.rename(), L10n.delete(), L10n.close())
        val slot = (width - 24f) / labels.size
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 13f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        labels.forEachIndexed { i, label ->
            val cx = 12f + slot * i + slot / 2f
            if (i == 0) {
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
        if (event.action == MotionEvent.ACTION_DOWN) {
            downY = event.y
            return true
        }
        if (event.action != MotionEvent.ACTION_UP) return true
        if (event.y >= height - 48f) {
            val slot = (width - 24f) / 4f
            val idx = ((event.x - 12f) / slot).toInt().coerceIn(0, 3)
            val mark = selectedMark()
            when (idx) {
                0 -> mark?.let { host?.onJump(it) }
                1 -> mark?.let { host?.onRename(it) }
                2 -> mark?.let { host?.onDelete(it) }
                else -> host?.onCloseBookmarks()
            }
            return true
        }
        val top = 70f
        val rowH = 52f
        val visible = (((height - 48f) - top) / rowH).toInt().coerceAtLeast(1)
        val start = (selected - visible + 1).coerceAtLeast(0).coerceAtMost((marks.size - visible).coerceAtLeast(0))
        val row = ((event.y - top) / rowH).toInt()
        val index = start + row
        if (index in marks.indices) {
            if (index == selected) host?.onJump(marks[index]) else {
                selected = index
                invalidate()
            }
        }
        return true
    }
}
