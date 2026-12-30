package com.tempadrsvp.eink.cover

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.tempadrsvp.eink.storage.ShelfBook
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

data class CoverMeta(
    val source: String,
    val candidateIndex: Int,
    val style: String,
    val pendingOnline: Boolean,
    val keepOriginal: Boolean = false
)

/**
 * App-storage cover cache keyed by book hash, mtime, style, and candidate.
 */
class CoverCache(
    private val context: Context,
    private val lookup: CoverLookup = CoverLookup(UrlCoverHttp())
) {
    fun dir(): File = File(context.filesDir, "tva-covers").apply { mkdirs() }

    fun key(book: ShelfBook, style: CoverStyle, candidate: Int, embedded: Boolean, frameW: Int = CoverFrame.W, frameH: Int = CoverFrame.H): String {
        val layout = if (CoverFrame.shelfThumb(frameW, frameH)) "shelf" else "frame"
        val raw = "${book.path}|${book.modified}|${book.sizeBytes}|${style.name}|$candidate|$embedded|${frameW}x$frameH|$layout"
        val digest = MessageDigest.getInstance("SHA-1").digest(raw.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun pngFile(book: ShelfBook, style: CoverStyle, candidate: Int, embedded: Boolean, frameW: Int = CoverFrame.W, frameH: Int = CoverFrame.H): File =
        File(dir(), key(book, style, candidate, embedded, frameW, frameH) + ".png")

    fun metaFile(book: ShelfBook): File = File(dir(), bookKey(book) + ".meta")

    fun loadCached(book: ShelfBook, style: CoverStyle, frameW: Int = CoverFrame.W, frameH: Int = CoverFrame.H): Bitmap? {
        val meta = readMeta(book) ?: return null
        val held = meta.keepOriginal || CoverLookup.keepOriginalTitle(book.title)
        if (!held && meta.style != style.name) return null
        val file = if (held) {
            pngFile(book, CoverStyle.parse(meta.style), meta.candidateIndex, true, frameW, frameH)
        } else {
            pngFile(book, style, meta.candidateIndex, meta.source == "embedded", frameW, frameH)
        }
        if (!file.exists() || file.length() < 32) return null
        return BitmapFactory.decodeFile(file.absolutePath)
    }

    fun readMeta(book: ShelfBook): CoverMeta? {
        val file = metaFile(book)
        if (!file.exists()) return null
        val parts = file.readText().split('|')
        if (parts.size < 4) return null
        return CoverMeta(
            parts[0],
            parts[1].toIntOrNull() ?: 0,
            parts[2],
            parts[3] == "1",
            parts.getOrNull(4) == "1"
        )
    }

    fun writeMeta(book: ShelfBook, meta: CoverMeta) {
        metaFile(book).writeText(
            "${meta.source}|${meta.candidateIndex}|${meta.style}|${if (meta.pendingOnline) 1 else 0}|${if (meta.keepOriginal) 1 else 0}"
        )
    }

    fun keepOriginal(book: ShelfBook): Boolean {
        if (CoverLookup.keepOriginalTitle(book.title)) return true
        return readMeta(book)?.keepOriginal == true
    }

    fun setKeepOriginal(book: ShelfBook, keep: Boolean) {
        val meta = readMeta(book)
        writeMeta(
            book,
            CoverMeta(
                source = meta?.source ?: "embedded",
                candidateIndex = meta?.candidateIndex ?: 0,
                style = meta?.style ?: CoverStyle.DEFAULT.name,
                pendingOnline = false,
                keepOriginal = keep
            )
        )
    }

    fun generate(
        book: ShelfBook,
        style: CoverStyle,
        stamp: CoverStamp,
        wifi: Boolean,
        candidateIndex: Int = 0,
        forceEmbedded: Boolean = false,
        keepOriginal: Boolean = keepOriginal(book),
        frameW: Int = CoverFrame.W,
        frameH: Int = CoverFrame.H
    ): Bitmap {
        val identity = BookIdentityReader.read(book)
        val fileNo = CoverFrame.fileNumber(book.path, book.modified, book.sizeBytes)
        var source = "typographic"
        var art: Bitmap? = null
        var pending = false
        var usedIndex = candidateIndex
        val holdOriginal = keepOriginal || CoverLookup.keepOriginalTitle(book.title) || CoverLookup.keepOriginalTitle(identity.title)

        if (holdOriginal) {
            val extracted = CoverExtractor.extract(book)
            art = extracted.bitmap
            val shelf = CoverFrame.shelfThumb(frameW, frameH)
            val framed = when {
                shelf -> CoverFrame.shelf(
                    art,
                    identity.title.ifBlank { book.title },
                    book.title.hashCode(),
                    frameW,
                    frameH
                )
                art != null -> art
                else -> CoverFrame.wrap(
                    null,
                    identity.title.ifBlank { book.title },
                    identity.author.ifBlank { extracted.author },
                    fileNo,
                    stamp,
                    book.title.hashCode(),
                    frameW,
                    frameH
                )
            }
            val out = pngFile(book, style, 0, true, frameW, frameH)
            FileOutputStream(out).use { framed.compress(Bitmap.CompressFormat.PNG, 100, it) }
            writeMeta(book, CoverMeta(if (art != null) "embedded" else "typographic", 0, style.name, false, true))
            return framed
        }

        if (!forceEmbedded) {
            if (wifi) {
                val candidates = lookup.candidates(identity)
                if (candidates.isNotEmpty()) {
                    usedIndex = candidateIndex.mod(candidates.size)
                    val bytes = lookup.download(candidates[usedIndex])
                    art = bytes?.let { CoverExtractor.decodeDownscaled(it) }
                    if (art != null) source = candidates[usedIndex].source
                }
            } else {
                pending = true
            }
        }

        if (art == null) {
            val extracted = CoverExtractor.extract(book)
            art = extracted.bitmap
            if (art != null) source = "embedded"
        }

        val shelf = CoverFrame.shelfThumb(frameW, frameH)
        val processed = art?.let {
            if (shelf) processArt(it, style, (frameW - 2).coerceAtLeast(16), (frameH - 2).coerceAtLeast(16))
            else processArt(it, style, CoverFrame.artBoxW(frameW), CoverFrame.artBoxH(frameH))
        }
        val framed = if (shelf) {
            CoverFrame.shelf(
                processed,
                identity.title.ifBlank { book.title },
                book.title.hashCode(),
                frameW,
                frameH
            )
        } else {
            CoverFrame.wrap(
                processed,
                identity.title.ifBlank { book.title },
                identity.author,
                fileNo,
                stamp,
                (book.title.hashCode()),
                frameW,
                frameH
            )
        }
        val embedded = source == "embedded" || forceEmbedded
        val out = pngFile(book, style, usedIndex, embedded, frameW, frameH)
        FileOutputStream(out).use { framed.compress(Bitmap.CompressFormat.PNG, 100, it) }
        writeMeta(book, CoverMeta(source, usedIndex, style.name, pending && source != "openlibrary" && source != "google", false))
        art?.recycle()
        processed?.recycle()
        return framed
    }

    fun processArt(
        src: Bitmap,
        style: CoverStyle,
        boxW: Int = CoverFrame.artBoxW(),
        boxH: Int = CoverFrame.artBoxH()
    ): Bitmap {
        val (fw, fh) = CoverProcessor.fitInside(src.width, src.height, boxW, boxH)
        val fitted = if (fw != src.width || fh != src.height) {
            Bitmap.createScaledBitmap(src, fw, fh, true)
        } else src
        val w = fitted.width
        val h = fitted.height
        val argb = IntArray(w * h)
        fitted.getPixels(argb, 0, w, 0, 0, w, h)
        val gray = CoverProcessor.chromaticInk(argb, CoverProcessor.grayscale(argb), w, h)
        val processed = CoverProcessor.process(gray, w, h, style)
        val oneBit = style != CoverStyle.ORIGINAL
        val out = CoverFrame.artFromGray(processed, w, h, oneBit)
        if (fitted !== src) fitted.recycle()
        return out
    }

    fun sweep(live: List<ShelfBook>) {
        val keep = live.map { bookKey(it) }.toSet()
        dir().listFiles()?.forEach { file ->
            val stem = file.name.substringBefore('.')
            val metaMatch = live.any { bookKey(it) == stem }
            val pngMatch = live.any { book ->
                CoverStyle.values().any { style ->
                    (0..6).any { idx ->
                        key(book, style, idx, true).startsWith(stem) || key(book, style, idx, false) == stem
                    }
                }
            }
            if (!metaMatch && !pngMatch && file.name.endsWith(".meta") && stem !in keep) {
                file.delete()
            }
        }
        // Drop pngs whose meta no longer matches a live book hash prefix by rewriting live set.
        val livePrefixes = live.map { bookKey(it) }.toSet()
        dir().listFiles()?.filter { it.name.endsWith(".meta") }?.forEach { meta ->
            if (meta.name.substringBefore('.') !in livePrefixes) meta.delete()
        }
    }

    fun clearAll() {
        dir().listFiles()?.forEach { it.delete() }
    }

    fun export(book: ShelfBook, style: CoverStyle, destDir: File, frameW: Int = CoverFrame.W, frameH: Int = CoverFrame.H): File? {
        val bmp = loadCached(book, style, frameW, frameH) ?: return null
        destDir.mkdirs()
        val dest = File(destDir, book.title.replace(Regex("[^A-Za-z0-9._-]+"), "_") + ".png")
        FileOutputStream(dest).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return dest
    }

    private fun bookKey(book: ShelfBook): String {
        val digest = MessageDigest.getInstance("SHA-1").digest("${book.path}|${book.modified}|${book.sizeBytes}".toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
