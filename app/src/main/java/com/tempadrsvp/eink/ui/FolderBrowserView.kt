package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.tempadrsvp.eink.i18n.L10n
import com.tempadrsvp.eink.storage.BookScanner
import java.io.File

/**
 * Pure B&W in-app directory browser. Instant page jumps, no fling animation.
 */
class FolderBrowserView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    interface Listener {
        fun onOpenBook(file: File)
        fun onEnterDir(dir: File)
        fun onUp()
        fun onSetFolder()
        fun onSafFallback()
        fun onClose()
    }

    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.LEFT
    }
    private val stroke = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
    }
    private val fill = Paint().apply { style = Paint.Style.FILL }

    var palette: Palette = Palette.LIGHT
        set(value) {
            field = value
            invalidate()
        }

    var listener: Listener? = null
    var directory: File = File("/storage/emulated/0/Books")
        set(value) {
            field = value
            entries = BookScanner.listBrowser(value)
            page = 0
            invalidate()
        }
    var entries: List<File> = emptyList()
    var page: Int = 0
    var status: String = ""

    private val rowH = 28f
    private val headerH = 36f
    private val footerH = 34f

    private fun rowsPerPage(): Int {
        val usable = (height - headerH - footerH).coerceAtLeast(rowH)
        return (usable / rowH).toInt().coerceAtLeast(1)
    }

    private fun lastPage(): Int {
        if (entries.isEmpty()) return 0
        return ((entries.size - 1) / rowsPerPage())
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(palette.bg)
        val w = width.toFloat()
        val h = height.toFloat()
        text.color = palette.fg
        stroke.color = palette.fg
        fill.color = palette.fg
        text.textSize = 13f
        text.isFakeBoldText = true
        canvas.drawText("${L10n.browse()}  ${directory.absolutePath.takeLast(42)}", 10f, 24f, text)
        text.isFakeBoldText = false
        canvas.drawLine(6f, headerH, w - 6f, headerH, stroke)

        val rpp = rowsPerPage()
        page = page.coerceIn(0, lastPage())
        val start = page * rpp
        val end = minOf(entries.size, start + rpp)
        text.textSize = 13f
        if (entries.isEmpty()) {
            canvas.drawText(status.ifBlank { L10n.emptyFolder() }, 12f, headerH + 28f, text)
        }
        for (i in start until end) {
            val file = entries[i]
            val y = headerH + (i - start) * rowH
            val label = if (file.isDirectory) "[DIR]  ${file.name}" else "${file.extension.uppercase()}  ${file.name}"
            canvas.drawText(label.take(64), 12f, y + 20f, text)
            canvas.drawLine(8f, y + rowH, w - 8f, y + rowH, stroke)
        }

        val fy = h - footerH
        canvas.drawLine(6f, fy, w - 6f, fy, stroke)
        text.textSize = 12f
        text.textAlign = Paint.Align.CENTER
        val labels = arrayOf(
            L10n.up(),
            L10n.setFolder(),
            "SAF",
            "< ${L10n.prev()}",
            "${L10n.next()} >",
            L10n.close()
        )
        val slot = w / labels.size
        labels.forEachIndexed { i, lab ->
            canvas.drawText(lab, slot * i + slot / 2f, fy + 22f, text)
        }
        text.textAlign = Paint.Align.LEFT
        if (lastPage() > 0) {
            text.textAlign = Paint.Align.RIGHT
            canvas.drawText("${page + 1}/${lastPage() + 1}", w - 10f, 24f, text)
            text.textAlign = Paint.Align.LEFT
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return true
        val y = event.y
        val h = height.toFloat()
        if (y >= h - footerH) {
            val labels = 6
            val idx = (event.x / (width / labels.toFloat())).toInt().coerceIn(0, labels - 1)
            when (idx) {
                0 -> listener?.onUp()
                1 -> listener?.onSetFolder()
                2 -> listener?.onSafFallback()
                3 -> {
                    page = (page - 1).coerceAtLeast(0)
                    invalidate()
                }
                4 -> {
                    page = (page + 1).coerceAtMost(lastPage())
                    invalidate()
                }
                5 -> listener?.onClose()
            }
            return true
        }
        if (y < headerH) return true
        val rpp = rowsPerPage()
        val row = ((y - headerH) / rowH).toInt()
        val index = page * rpp + row
        val file = entries.getOrNull(index) ?: return true
        if (file.isDirectory) listener?.onEnterDir(file) else listener?.onOpenBook(file)
        return true
    }
}
