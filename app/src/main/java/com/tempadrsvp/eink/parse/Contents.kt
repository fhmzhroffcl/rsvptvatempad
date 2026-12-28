package com.tempadrsvp.eink.parse

import com.tempadrsvp.eink.rsvp.TokenizedBook

/** One contents row. [wordIndex] is filled when the book is tokenized. */
data class TocEntry(
    val title: String,
    val chapterIndex: Int,
    val level: Int = 0,
    val wordIndex: Int = -1,
    val page: Int = 0
)

object ContentsIndex {
    const val PERCENT_STEP = 10

    fun resolve(document: BookDocument, tokenized: TokenizedBook): List<TocEntry> {
        val raw = document.contents.ifEmpty { spineFallback(document) }
        val mapped = raw.map { entry ->
            val chapter = entry.chapterIndex.coerceIn(0, (document.chapters.size - 1).coerceAtLeast(0))
            val start = tokenized.chapterStarts.getOrElse(chapter) { 0 }
            entry.copy(
                chapterIndex = chapter,
                wordIndex = if (entry.wordIndex >= 0) entry.wordIndex else start
            )
        }
        if (mapped.size >= 2) return mapped
        if (document.sourceType == SourceType.TXT || document.sourceType == SourceType.PASTE || document.sourceType == SourceType.SAMPLE) {
            if (document.chapters.size <= 1) return percentSections(tokenized)
        }
        return mapped.ifEmpty { percentSections(tokenized) }
    }

    fun currentIndex(entries: List<TocEntry>, wordIndex: Int): Int {
        if (entries.isEmpty()) return 0
        var found = 0
        entries.forEachIndexed { i, entry ->
            if (entry.wordIndex <= wordIndex) found = i
        }
        return found
    }

    fun spineFallback(document: BookDocument): List<TocEntry> {
        return document.chapters.mapIndexed { index, chapter ->
            TocEntry(chapter.title.ifBlank { "Chapter ${index + 1}" }, index, page = chapter.page)
        }
    }

    fun percentSections(tokenized: TokenizedBook): List<TocEntry> {
        val count = tokenized.wordCount.coerceAtLeast(1)
        val out = ArrayList<TocEntry>()
        var pct = 0
        while (pct < 100) {
            val word = ((pct / 100f) * (count - 1)).toInt().coerceIn(0, count - 1)
            val chapter = tokenized.chapterIndexForWord(word)
            out.add(TocEntry("$pct%", chapter, wordIndex = word))
            pct += PERCENT_STEP
        }
        return out
    }

    fun pageRangeFallback(pageCount: Int, pagesPerSection: Int = 10): List<TocEntry> {
        val pages = pageCount.coerceAtLeast(1)
        val span = pagesPerSection.coerceAtLeast(1)
        val out = ArrayList<TocEntry>()
        var start = 1
        while (start <= pages) {
            val end = (start + span - 1).coerceAtMost(pages)
            val title = if (start == end) "PAGE $start" else "PAGES $start-$end"
            out.add(TocEntry(title, chapterIndex = start - 1, page = start))
            start = end + 1
        }
        return out
    }
}
