package com.tempadrsvp.eink.cover

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.tempadrsvp.eink.parse.EpubParser
import com.tempadrsvp.eink.parse.SourceType
import com.tempadrsvp.eink.storage.ShelfBook
import java.io.File

object CoverExtractor {
    data class Source(
        val bitmap: Bitmap?,
        val author: String,
        val hadArt: Boolean
    )

    fun extract(book: ShelfBook): Source {
        val file = File(book.path)
        if (!file.isFile) return Source(null, "", false)
        return try {
            when (book.sourceType) {
                SourceType.EPUB -> {
                    val author = EpubParser.extractAuthor(file)
                    val bytes = EpubParser.extractCoverBytes(file)
                    val bmp = bytes?.let { decodeDownscaled(it) }
                    Source(bmp, author, bmp != null)
                }
                SourceType.PDF -> {
                    val page = pdfPage(file)
                    Source(page, "", page != null)
                }
                else -> Source(null, "", false)
            }
        } catch (_: Exception) {
            Source(null, "", false)
        }
    }

    fun decodeDownscaled(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val edge = maxOf(bounds.outWidth, bounds.outHeight)
        while (edge / sample > CoverProcessor.MAX_EDGE * 2) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        val (w, h) = CoverProcessor.downscale(decoded.width, decoded.height)
        if (w == decoded.width && h == decoded.height) return decoded
        val scaled = Bitmap.createScaledBitmap(decoded, w, h, true)
        if (scaled != decoded) decoded.recycle()
        return scaled
    }

    private fun pdfPage(file: File): Bitmap? {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                if (renderer.pageCount <= 0) return null
                renderer.openPage(0).use { page ->
                    val (w, h) = CoverProcessor.downscale(page.width.coerceAtLeast(1), page.height.coerceAtLeast(1))
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    return bmp
                }
            }
        }
    }
}
