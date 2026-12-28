package com.tempadrsvp.eink.cover

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.tempadrsvp.eink.parse.EpubParser
import com.tempadrsvp.eink.parse.SourceType
import com.tempadrsvp.eink.storage.ShelfBook
import java.io.File
import java.io.FileOutputStream

object CoverCache {
    private const val COVER_W = 120
    private const val COVER_H = 168

    fun coverFile(context: Context, book: ShelfBook): File {
        val dir = File(context.cacheDir, "covers").apply { mkdirs() }
        val key = (book.path + ":" + book.modified).hashCode().toUInt().toString(16)
        return File(dir, "$key.png")
    }

    fun loadOrCreate(context: Context, book: ShelfBook): Bitmap {
        val cached = coverFile(context, book)
        if (cached.exists() && cached.length() > 32) {
            BitmapFactory.decodeFile(cached.absolutePath)?.let { return it }
        }
        val file = File(book.path)
        val bmp = try {
            when {
                !file.isFile -> dossier(book)
                book.sourceType == SourceType.EPUB -> epubCover(file) ?: dossier(book)
                book.sourceType == SourceType.PDF -> pdfCover(file) ?: dossier(book)
                else -> dossier(book)
            }
        } catch (_: Exception) {
            dossier(book)
        }
        val mono = toMono(bmp)
        try {
            FileOutputStream(cached).use { mono.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } catch (_: Exception) {
        }
        return mono
    }

    fun dossier(book: ShelfBook): Bitmap {
        val bmp = Bitmap.createBitmap(COVER_W, COVER_H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)
        val stroke = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val fill = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.FILL
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }
        c.drawRect(2f, 2f, COVER_W - 3f, COVER_H - 3f, stroke)
        c.drawRect(6f, 6f, COVER_W - 7f, COVER_H - 7f, stroke)
        // corner ticks
        c.drawLine(6f, 6f, 18f, 6f, fill)
        c.drawLine(6f, 6f, 6f, 18f, fill)
        text.textSize = 11f
        text.isFakeBoldText = true
        c.drawText("TVA", COVER_W / 2f, 28f, text)
        text.isFakeBoldText = false
        text.textSize = 9f
        c.drawText(book.format, COVER_W / 2f, 42f, text)
        // dither band
        for (y in 50 until 62) {
            for (x in 10 until COVER_W - 10) {
                if ((x + y) % 3 == 0) c.drawPoint(x.toFloat(), y.toFloat(), fill)
            }
        }
        text.textSize = 10f
        val title = book.title.uppercase()
        val lines = wrap(title, 12)
        var y = 82f
        lines.take(5).forEach { line ->
            c.drawText(line, COVER_W / 2f, y, text)
            y += 14f
        }
        text.textSize = 8f
        c.drawText("DOSSIER", COVER_W / 2f, COVER_H - 14f, text)
        return bmp
    }

    private fun epubCover(file: File): Bitmap? {
        val bytes = EpubParser.extractCoverBytes(file) ?: return null
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        return scale(decoded)
    }

    private fun pdfCover(file: File): Bitmap? {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                if (renderer.pageCount <= 0) return null
                renderer.openPage(0).use { page ->
                    val bmp = Bitmap.createBitmap(
                        COVER_W,
                        COVER_H,
                        Bitmap.Config.ARGB_8888
                    )
                    bmp.eraseColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    return bmp
                }
            }
        }
    }

    private fun scale(src: Bitmap): Bitmap {
        return Bitmap.createScaledBitmap(src, COVER_W, COVER_H, true)
    }

    fun toMono(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val p = pixels[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            val y = (r * 30 + g * 59 + b * 11) / 100
            // Atkinson-like threshold with a light dither bias
            val threshold = 128 + (((i % w) + (i / w)) % 3) * 8 - 8
            pixels[i] = if (y < threshold) Color.BLACK else Color.WHITE
        }
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun wrap(text: String, width: Int): List<String> {
        if (text.length <= width) return listOf(text)
        val words = text.split(' ')
        val lines = ArrayList<String>()
        var cur = StringBuilder()
        for (word in words) {
            if (cur.isEmpty()) {
                cur.append(word.take(width))
            } else if (cur.length + 1 + word.length <= width) {
                cur.append(' ').append(word)
            } else {
                lines.add(cur.toString())
                cur = StringBuilder(word.take(width))
            }
        }
        if (cur.isNotEmpty()) lines.add(cur.toString())
        return lines
    }
}
