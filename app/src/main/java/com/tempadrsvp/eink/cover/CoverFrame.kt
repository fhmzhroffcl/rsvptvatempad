package com.tempadrsvp.eink.cover

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import kotlin.math.abs

object CoverFrame {
    const val W = 160
    const val H = 224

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
        titleHash: Int
    ): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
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
        var gx = 4
        while (gx < W - 4) {
            var gy = 4
            while (gy < H - 4) {
                c.drawPoint(gx.toFloat(), gy.toFloat(), ink)
                gy += 8
            }
            gx += 8
        }
        // corner ticks
        tick(c, ink, 3f, 3f, 1, 1)
        tick(c, ink, W - 4f, 3f, -1, 1)
        tick(c, ink, 3f, H - 4f, 1, -1)
        tick(c, ink, W - 4f, H - 4f, -1, -1)

        text.textSize = 8f
        text.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        c.drawText("TVA // CASE FILE", 8f, 14f, text)
        text.typeface = Typeface.MONOSPACE
        c.drawText(fileNo, W - 8f - text.measureText(fileNo), 14f, text)
        c.drawLine(6f, 18f, W - 6f, 18f, stroke)

        val artTop = 22
        val artBottom = H - 36
        val artRect = Rect(8, artTop, W - 8, artBottom)
        if (art != null && !art.isRecycled) {
            c.drawBitmap(art, null, artRect, Paint().apply { isFilterBitmap = false })
        } else {
            typographic(c, ink, text, title, titleHash, artRect)
        }

        c.drawLine(6f, (H - 34).toFloat(), W - 6f, (H - 34).toFloat(), stroke)
        text.textSize = 8f
        text.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        c.drawText(title.uppercase().take(22), 8f, H - 22f, text)
        text.typeface = Typeface.MONOSPACE
        text.textSize = 7f
        c.drawText(author.uppercase().take(22).ifBlank { "UNKNOWN" }, 8f, H - 12f, text)
        // TVA mark
        c.drawRect(W - 22f, H - 30f, W - 8f, H - 16f, stroke)
        text.textSize = 7f
        text.textAlign = Paint.Align.CENTER
        c.drawText("TVA", W - 15f, H - 20f, text)
        text.textAlign = Paint.Align.LEFT
        // status stamp
        text.textSize = 7f
        text.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        c.drawText(stamp.name, 8f, 30f, text)
        return bmp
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

    private fun typographic(c: Canvas, ink: Paint, text: Paint, title: String, hash: Int, art: Rect) {
        c.drawRect(art, Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1f
        })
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
        text.textAlign = Paint.Align.CENTER
        text.textSize = 9f
        text.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        val words = title.uppercase().split(' ')
        var ty = art.bottom - 36f
        words.take(4).reversed().forEach { word ->
            c.drawText(word.take(16), cx, ty, text)
            ty -= 12f
        }
        text.textAlign = Paint.Align.LEFT
    }

    private fun tick(c: Canvas, ink: Paint, x: Float, y: Float, sx: Int, sy: Int) {
        c.drawLine(x, y, x + 8f * sx, y, ink)
        c.drawLine(x, y, x, y + 8f * sy, ink)
    }
}
