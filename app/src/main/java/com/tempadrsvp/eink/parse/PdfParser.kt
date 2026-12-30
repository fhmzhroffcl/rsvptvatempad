package com.tempadrsvp.eink.parse

import com.tempadrsvp.eink.rsvp.ChapterText
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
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
            val pageToChapter = HashMap<Int, Int>()
            for (page in 1..pages) {
                stripper.startPage = page
                stripper.endPage = page
                val text = stripper.getText(doc)
                    .replace('\u00A0', ' ')
                    .replace(Regex("[ \\t]+"), " ")
                    .replace(Regex("\\n{3,}"), "\n\n")
                    .trim()
                if (text.isNotEmpty()) {
                    pageToChapter[page] = chapters.size
                    chapters.add(ChapterText("Page $page", text, page = page))
                }
            }
            if (chapters.isEmpty()) {
                throw IllegalArgumentException("PDF contains no extractable text")
            }
            val outline = readOutline(doc, pageToChapter)
            val contents = outline.ifEmpty {
                ContentsIndex.pageRangeFallback(pages.coerceAtLeast(1)).map { entry ->
                    val chapter = pageToChapter[entry.page]
                        ?: pageToChapter.entries.firstOrNull { it.key >= entry.page }?.value
                        ?: 0
                    entry.copy(chapterIndex = chapter)
                }
            }
            return BookDocument(
                id = id,
                title = title,
                chapters = chapters,
                sourceType = SourceType.PDF,
                sourcePath = file.absolutePath,
                pageCount = pages.coerceAtLeast(1),
                contents = contents
            )
        }
    }

    private fun readOutline(doc: PDDocument, pageToChapter: Map<Int, Int>): List<TocEntry> {
        val root = doc.documentCatalog?.documentOutline ?: return emptyList()
        val out = ArrayList<TocEntry>()
        fun walk(item: PDOutlineItem?, level: Int) {
            var cursor = item
            while (cursor != null) {
                val title = cursor.title?.trim().orEmpty()
                val page = pageNumber(doc, cursor)
                if (title.isNotBlank() && page > 0) {
                    val chapter = pageToChapter[page]
                        ?: pageToChapter.entries.filter { it.key <= page }.maxByOrNull { it.key }?.value
                        ?: 0
                    out.add(TocEntry(title, chapter, level, page = page))
                }
                walk(cursor.firstChild, level + 1)
                cursor = cursor.nextSibling
            }
        }
        walk(root.firstChild, 0)
        return out
    }

    private fun pageNumber(doc: PDDocument, item: PDOutlineItem): Int {
        return try {
            val page: PDPage = item.findDestinationPage(doc) ?: return 0
            for (i in 0 until doc.numberOfPages) {
                if (doc.getPage(i).cosObject == page.cosObject) return i + 1
            }
            0
        } catch (_: Exception) {
            0
        }
    }

    fun parse(stream: InputStream, cacheFile: File, id: String, fallbackTitle: String): BookDocument {
        cacheFile.outputStream().use { out -> stream.copyTo(out) }
        return parse(cacheFile, id, fallbackTitle)
    }
}
