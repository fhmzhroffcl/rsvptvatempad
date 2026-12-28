package com.tempadrsvp.eink.parse

import com.tempadrsvp.eink.rsvp.ChapterText
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File
import java.io.InputStream

/**
 * 32-bit-safe PDF text extraction via PdfBox-Android (pure Java, no .so files).
 * Pages are streamed one at a time to keep RAM low on Android 11 Go.
 */
object PdfParser {
    fun parse(file: File, id: String, fallbackTitle: String): BookDocument {
        PDDocument.load(file).use { doc ->
            val infoTitle = doc.documentInformation?.title?.trim().orEmpty()
            val title = infoTitle.ifBlank { fallbackTitle }
            val pages = doc.numberOfPages.coerceAtLeast(0)
            val stripper = PDFTextStripper()
            stripper.sortByPosition = true
            val chapters = ArrayList<ChapterText>()
            for (page in 1..pages) {
                stripper.startPage = page
                stripper.endPage = page
                val text = stripper.getText(doc)
                    .replace('\u00A0', ' ')
                    .replace(Regex("[ \\t]+"), " ")
                    .replace(Regex("\\n{3,}"), "\n\n")
                    .trim()
                if (text.isNotEmpty()) {
                    chapters.add(ChapterText("Page $page", text))
                }
            }
            if (chapters.isEmpty()) {
                throw IllegalArgumentException("PDF contains no extractable text")
            }
            return BookDocument(
                id = id,
                title = title,
                chapters = chapters,
                sourceType = SourceType.PDF,
                sourcePath = file.absolutePath,
                pageCount = pages.coerceAtLeast(1)
            )
        }
    }

    fun parse(stream: InputStream, cacheFile: File, id: String, fallbackTitle: String): BookDocument {
        cacheFile.outputStream().use { out -> stream.copyTo(out) }
        return parse(cacheFile, id, fallbackTitle)
    }
}
