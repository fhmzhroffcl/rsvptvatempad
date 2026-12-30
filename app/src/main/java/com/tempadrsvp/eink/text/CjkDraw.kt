package com.tempadrsvp.eink.text

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface

/**
 * Draws Latin glyphs in the current UI face and CJK glyphs in the fallback face.
 * Strings without Chinese keep the original monospace/sans/serif path.
 */
object CjkDraw {
    fun measure(text: String, paint: Paint): Float {
        if (text.isEmpty()) return 0f
        if (!Cjk.containsMark(text)) return paint.measureText(text)
        val fallback = CjkFonts.typeface() ?: return paint.measureText(text)
        val saved = paint.typeface
        var width = 0f
        runs(text).forEach { run ->
            paint.typeface = if (run.cjk) fallback else saved
            width += paint.measureText(run.text)
        }
        paint.typeface = saved
        return width
    }

    fun draw(canvas: Canvas, text: String, x: Float, y: Float, paint: Paint) {
        if (text.isEmpty()) return
        if (!Cjk.containsMark(text) || CjkFonts.typeface() == null) {
            canvas.drawText(text, x, y, paint)
            return
        }
        val width = measure(text, paint)
        var cursor = when (paint.textAlign) {
            Paint.Align.CENTER -> x - width / 2f
            Paint.Align.RIGHT -> x - width
            else -> x
        }
        val savedAlign = paint.textAlign
        val savedFace = paint.typeface
        val fallback = CjkFonts.typeface()
        paint.textAlign = Paint.Align.LEFT
        runs(text).forEach { run ->
            paint.typeface = if (run.cjk && fallback != null) fallback else savedFace
            canvas.drawText(run.text, cursor, y, paint)
            cursor += paint.measureText(run.text)
        }
        paint.typeface = savedFace
        paint.textAlign = savedAlign
    }

    fun ellipsize(text: String, paint: Paint, maxWidth: Float, ellipsis: String = "."): String {
        if (measure(text, paint) <= maxWidth) return text
        var cut = text
        while (cut.isNotEmpty() && measure(cut + ellipsis, paint) > maxWidth) {
            cut = cut.dropLast(1)
        }
        return if (cut.isEmpty()) text.take(1) else cut + ellipsis
    }

    fun wrap(text: String, paint: Paint, maxWidth: Float, maxLines: Int = 2): List<String> {
        val clean = text.trim()
        if (clean.isEmpty()) return listOf("")
        if (measure(clean, paint) <= maxWidth) return listOf(clean)
        val lines = ArrayList<String>()
        var rest = clean
        while (rest.isNotEmpty() && lines.size < maxLines) {
            if (lines.size == maxLines - 1) {
                lines.add(ellipsize(rest, paint, maxWidth))
                break
            }
            var end = rest.length
            while (end > 1 && measure(rest.take(end), paint) > maxWidth) end--
            val window = rest.take(end)
            val breakAt = window.indexOfLast { it == ' ' || it == '　' }
            val take = if (breakAt >= 1 && !Cjk.contains(window)) breakAt else end
            lines.add(rest.take(take).trim())
            rest = rest.drop(take).trim()
        }
        return lines.ifEmpty { listOf(clean) }
    }

    private data class Run(val text: String, val cjk: Boolean)

    private fun runs(text: String): List<Run> {
        val out = ArrayList<Run>()
        val buf = StringBuilder()
        var cjk = Cjk.isCjkMark(text[0])
        text.forEach { ch ->
            val mark = Cjk.isCjkMark(ch)
            if (buf.isNotEmpty() && mark != cjk) {
                out.add(Run(buf.toString(), cjk))
                buf.setLength(0)
            }
            cjk = mark
            buf.append(ch)
        }
        if (buf.isNotEmpty()) out.add(Run(buf.toString(), cjk))
        return out
    }
}
