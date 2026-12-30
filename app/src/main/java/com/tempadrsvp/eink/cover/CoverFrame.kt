package com.tempadrsvp.eink.cover

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import com.tempadrsvp.eink.text.Cjk
import com.tempadrsvp.eink.text.CjkDraw
import com.tempadrsvp.eink.text.CjkFonts
import kotlin.math.abs

object CoverFrame {
    const val W = 160
    const val H = 224
    const val ART_LEFT = 8
    const val ART_TOP = 22
    const val ART_RIGHT = W - 8
    const val ART_BOTTOM = H - 42

    fun fileNumber(path: String, modified: Long, size: Long): String {
        val hash = abs((path + ":" + modified + ":" + size).hashCode())
        return "BK-%03d".format(hash % 1000)
    }

    fun wrap(
        art: Bitmap?,
        title: String,
        author: String,
        fileNo: String,
        stamp: CoverStamp,
        titleHash: Int,
        outW: Int = W,
        outH: Int = H
    ): Bitmap {
        val width = outW.coerceAtLeast(48)
        val height = outH.coerceAtLeast(68)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        drawFrame(c, art, title, author, fileNo, stamp, titleHash, width, height)
        return bmp
    }

    fun artBoxW(frameW: Int = W): Int = ((ART_RIGHT - ART_LEFT) * frameW / W.toFloat()).toInt().coerceAtLeast(24)
    fun artBoxH(frameH: Int = H): Int = ((ART_BOTTOM - ART_TOP) * frameH / H.toFloat()).toInt().coerceAtLeast(28)

    fun shelfThumb(frameW: Int, frameH: Int): Boolean = frameW != W || frameH != H

    /** Shelf thumbnail: art fills the row height. The list already shows the title. */
    fun shelf(
        art: Bitmap?,
        title: String,
        titleHash: Int,
        outW: Int,
        outH: Int
    ): Bitmap {
        val width = outW.coerceAtLeast(24)
        val height = outH.coerceAtLeast(28)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)
        val stroke = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1f
            isAntiAlias = false
        }
        if (art != null && !art.isRecycled) {
            val fitted = fitHeight(art.width, art.height, width - 2, height - 2)
            val left = 1 + (width - 2 - fitted.width()) / 2
            val top = 1 + (height - 2 - fitted.height()) / 2
            fitted.offset(left, top)
            c.drawBitmap(art, null, fitted, Paint().apply { isFilterBitmap = false })
        } else {
            val ink = Paint().apply {
                color = Color.BLACK
                isAntiAlias = false
                style = Paint.Style.FILL
            }
            val text = Paint().apply {
                color = Color.BLACK
                typeface = Typeface.MONOSPACE
                isAntiAlias = false
            }
            typographic(c, ink, text, title, titleHash, Rect(2, 2, width - 2, height - 2), 1f, showTitle = false)
        }
        c.drawRect(0.5f, 0.5f, width - 0.5f, height - 0.5f, stroke)
        return bmp
    }

    private fun fitHeight(srcW: Int, srcH: Int, boxW: Int, boxH: Int): Rect {
        val sw = srcW.coerceAtLeast(1)
        val sh = srcH.coerceAtLeast(1)
        var h = boxH.coerceAtLeast(1)
        var w = (sw * (h / sh.toFloat())).toInt().coerceAtLeast(1)
        if (w > boxW) {
            w = boxW.coerceAtLeast(1)
            h = (sh * (w / sw.toFloat())).toInt().coerceAtLeast(1)
        }
        return Rect(0, 0, w, h)
    }

    private fun drawFrame(
        c: Canvas,
        art: Bitmap?,
        title: String,
        author: String,
        fileNo: String,
        stamp: CoverStamp,
        titleHash: Int,
        frameW: Int,
        frameH: Int
    ) {
        val sx = frameW / W.toFloat()
        val sy = frameH / H.toFloat()
        val s = minOf(sx, sy)
        c.drawColor(Color.WHITE)
        val ink = Paint().apply {
            color = Color.BLACK
            isAntiAlias = false
            style = Paint.Style.FILL
        }
        val stroke = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1f
            isAntiAlias = false
        }
        val text = Paint().apply {
            color = Color.BLACK
            typeface = Typeface.MONOSPACE
            isAntiAlias = false
            textAlign = Paint.Align.LEFT
        }
        // grid-paper border
        val grid = (8f * s).coerceAtLeast(6f)
        var gx = 4f * sx
        while (gx < frameW - 4f * sx) {
            var gy = 4f * sy
            while (gy < frameH - 4f * sy) {
                c.drawPoint(gx, gy, ink)
                gy += grid
            }
            gx += grid
        }
        tick(c, ink, 3f * sx, 3f * sy, 1, 1, s)
        tick(c, ink, frameW - 4f * sx, 3f * sy, -1, 1, s)
        tick(c, ink, 3f * sx, frameH - 4f * sy, 1, -1, s)
        tick(c, ink, frameW - 4f * sx, frameH - 4f * sy, -1, -1, s)

        val compact = frameW < 140
        val header = if (compact) 10f else (11f * s).coerceAtLeast(10f)
        text.textSize = header
        text.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        CjkDraw.draw(c, if (compact) "TVA" else "TVA // CASE FILE", 8f * sx, 14f * sy, text)
        text.typeface = Typeface.MONOSPACE
        if (!compact) c.drawText(fileNo, frameW - 8f * sx - text.measureText(fileNo), 14f * sy, text)
        c.drawLine(6f * sx, 18f * sy, frameW - 6f * sx, 18f * sy, stroke)

        val artRect = Rect(
            (ART_LEFT * sx).toInt(),
            (ART_TOP * sy).toInt(),
            (ART_RIGHT * sx).toInt(),
            if (compact) frameH - 50 else (ART_BOTTOM * sy).toInt()
        )
        if (art != null && !art.isRecycled) {
            val fitted = fitRect(art.width, art.height, artRect)
            c.drawBitmap(art, null, fitted, Paint().apply { isFilterBitmap = false })
        } else {
            typographic(c, ink, text, title, titleHash, artRect, s)
        }

        val titleBand = frameH - (if (compact) 46f else 40f) * sy
        c.drawLine(6f * sx, titleBand, frameW - 6f * sx, titleBand, stroke)
        text.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        val minTitle = if (compact) 11f else if (frameH >= 140) 12f else 11f
        val titleMax = if (compact) frameW - 12f else frameW - 28f * sx
        CjkFonts.ensure()
        val shownTitle = if (Cjk.contains(title)) title else title.uppercase()
        val shownAuthor = if (Cjk.contains(author)) author else author.uppercase()
        val titleLines = fitTitle(shownTitle, text, titleMax, if (compact) 12f else (15f * s).coerceAtLeast(minTitle), minTitle)
        text.textSize = titleLines.third
        val titleX = if (compact) 6f else 8f * sx
        CjkDraw.draw(c, titleLines.first, titleX, frameH - (if (compact) 24f else 26f * sy), text)
        if (titleLines.second.isNotBlank()) CjkDraw.draw(c, titleLines.second, titleX, frameH - (if (compact) 10f else 12f * sy), text)
        else {
            text.typeface = Typeface.MONOSPACE
            text.textSize = if (compact) 11f else (13f * s).coerceAtLeast(11f)
            CjkDraw.draw(c, fitLine(shownAuthor.ifBlank { "UNKNOWN" }, text, titleMax), titleX, frameH - (if (compact) 10f else 12f * sy), text)
        }
        if (!compact) {
            c.drawRect(frameW - 22f * sx, frameH - 36f * sy, frameW - 8f * sx, frameH - 22f * sy, stroke)
            text.textSize = (9f * s).coerceAtLeast(8f)
            text.textAlign = Paint.Align.CENTER
            c.drawText("TVA", frameW - 15f * sx, frameH - 26f * sy, text)
            text.textAlign = Paint.Align.LEFT
        }
        text.textSize = (9f * s).coerceAtLeast(8f)
        text.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        c.drawText(stamp.name, 8f * sx, 30f * sy, text)
    }

    fun artFromGray(pixels: IntArray, w: Int, h: Int, oneBit: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val argb = IntArray(pixels.size) { i ->
            val v = pixels[i].coerceIn(0, 255)
            val g = if (oneBit) if (v < 128) 0 else 255 else v
            (0xFF shl 24) or (g shl 16) or (g shl 8) or g
        }
        bmp.setPixels(argb, 0, w, 0, 0, w, h)
        return bmp
    }

    private fun typographic(
        c: Canvas,
        ink: Paint,
        text: Paint,
        title: String,
        hash: Int,
        art: Rect,
        s: Float,
        showTitle: Boolean = true
    ) {
        c.drawRect(art, Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 2f
        })
        ink.strokeWidth = 2f
        // unique branch motif from title hash
        val cx = art.exactCenterX()
        var y = art.top + 18f
        val branches = 3 + abs(hash) % 4
        for (i in 0 until branches) {
            val side = if ((hash + i) % 2 == 0) -1 else 1
            val reach = 18f + ((hash shr (i + 2)) and 15)
            c.drawLine(cx, y, cx + side * reach, y - 10f - (i * 3), ink)
            y += 16f
        }
        c.drawLine(cx, art.top + 12f, cx, art.bottom - 28f, ink)
        ink.strokeWidth = 1f
        if (!showTitle) {
            text.textAlign = Paint.Align.LEFT
            return
        }
        text.textAlign = Paint.Align.CENTER
        text.textSize = (13f * s).coerceAtLeast(11f)
        text.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        text.color = Color.BLACK
        CjkFonts.ensure()
        val shown = if (Cjk.contains(title)) title else title.uppercase()
        val lines = coverLines(shown, 4)
        var ty = art.bottom - 22f * s
        lines.reversed().forEach { line ->
            CjkDraw.draw(c, line, cx, ty, text)
            ty -= 16f * s
        }
        text.textAlign = Paint.Align.LEFT
    }

    private fun coverLines(title: String, maxLines: Int): List<String> {
        if (!Cjk.contains(title)) {
            return title.split(' ').filter { it.isNotBlank() }.take(maxLines).map { it.take(14) }
        }
        val chars = title.filter { !it.isWhitespace() }
        if (chars.isEmpty()) return emptyList()
        val width = 6
        val lines = ArrayList<String>()
        var i = 0
        while (i < chars.length && lines.size < maxLines) {
            val end = (i + width).coerceAtMost(chars.length)
            lines.add(chars.substring(i, end))
            i = end
        }
        return lines
    }

    private fun fitRect(srcW: Int, srcH: Int, box: Rect): Rect {
        val (w, h) = CoverProcessor.fitInside(srcW, srcH, box.width(), box.height())
        val left = box.left + (box.width() - w) / 2
        val top = box.top + (box.height() - h) / 2
        return Rect(left, top, left + w, top + h)
    }

    private fun fitTitle(
        title: String,
        paint: Paint,
        maxW: Float,
        start: Float = 15f,
        minSize: Float = 12f
    ): Triple<String, String, Float> {
        var size = start
        while (size >= minSize) {
            paint.textSize = size
            if (CjkDraw.measure(title, paint) <= maxW) return Triple(title, "", size)
            if (Cjk.contains(title) || !title.contains(' ')) {
                val lines = CjkDraw.wrap(title, paint, maxW, 2)
                return Triple(lines.getOrElse(0) { title }, lines.getOrElse(1) { "" }, size)
            }
            val words = title.split(' ').filter { it.isNotBlank() }
            val first = StringBuilder()
            var i = 0
            while (i < words.size) {
                val next = if (first.isEmpty()) words[i] else first.toString() + " " + words[i]
                if (CjkDraw.measure(next, paint) > maxW && first.isNotEmpty()) break
                first.setLength(0)
                first.append(next)
                i++
            }
            val rest = words.drop(i).joinToString(" ")
            if (rest.isBlank() || (CjkDraw.measure(first.toString(), paint) <= maxW && CjkDraw.measure(rest, paint) <= maxW)) {
                return Triple(first.toString(), rest, size)
            }
            size -= 1f
        }
        paint.textSize = minSize
        val words = title.split(' ').filter { it.isNotBlank() }
        if (words.size > 1) {
            val mid = (words.size + 1) / 2
            val first = words.take(mid).joinToString(" ")
            val rest = words.drop(mid).joinToString(" ")
            return Triple(fitWords(first, paint, maxW), fitWords(rest, paint, maxW), minSize)
        }
        return Triple(fitLine(title, paint, maxW), "", minSize)
    }

    private fun fitLine(text: String, paint: Paint, maxW: Float): String {
        if (CjkDraw.measure(text, paint) <= maxW) return text
        var end = text.length
        while (end > 1 && CjkDraw.measure(text.take(end), paint) > maxW) end--
        return text.take(end)
    }

    private fun fitWords(text: String, paint: Paint, maxW: Float): String {
        if (CjkDraw.measure(text, paint) <= maxW) return text
        val words = text.split(' ').filter { it.isNotBlank() }
        val kept = StringBuilder()
        words.forEach { word ->
            val next = if (kept.isEmpty()) word else kept.toString() + " " + word
            if (CjkDraw.measure(next, paint) > maxW) return@forEach
            kept.setLength(0)
            kept.append(next)
        }
        return kept.toString().ifBlank { fitLine(text, paint, maxW) }
    }

    private fun tick(c: Canvas, ink: Paint, x: Float, y: Float, sx: Int, sy: Int, scale: Float = 1f) {
        c.drawLine(x, y, x + 8f * scale * sx, y, ink)
        c.drawLine(x, y, x, y + 8f * scale * sy, ink)
    }
}
