package com.tempadrsvp.eink.rsvp

import com.tempadrsvp.eink.text.Cjk

/**
 * Keeps bookmarks and progress on the same place in the book when Chinese
 * tokenization changes the word count. English books keep their old indices.
 */
object ProgressMap {
    const val TOKENIZER = "cjk1"

    fun restore(
        chapters: List<ChapterText>,
        book: TokenizedBook,
        savedIndex: Int,
        savedWordCount: Int,
        tokenizer: String
    ): Int {
        val last = (book.wordCount - 1).coerceAtLeast(0)
        if (book.wordCount == 0) return 0
        if (tokenizer == TOKENIZER || savedWordCount == book.wordCount || !hasCjk(chapters)) {
            return savedIndex.coerceIn(0, last)
        }
        return mapLegacy(chapters, book, savedIndex).coerceIn(0, last)
    }

    fun mapLegacy(chapters: List<ChapterText>, book: TokenizedBook, legacyIndex: Int): Int {
        val legacy = places(chapters, legacy = true)
        if (legacy.isEmpty()) return 0
        val target = legacy[legacyIndex.coerceIn(0, legacy.lastIndex)]
        val current = places(chapters, legacy = false)
        if (current.isEmpty()) return 0
        val hit = current.indexOfFirst { place ->
            place.chapter == target.chapter && place.start >= target.start
        }
        if (hit >= 0) return hit
        return current.lastIndex
    }

    private fun hasCjk(chapters: List<ChapterText>): Boolean =
        chapters.any { Cjk.contains(it.title) || Cjk.contains(it.text) }

    private data class Place(val chapter: Int, val start: Int)

    private fun places(chapters: List<ChapterText>, legacy: Boolean): List<Place> {
        val out = ArrayList<Place>()
        chapters.forEachIndexed { chapterIndex, chapter ->
            Tokenizer.splitParagraphs(chapter.text).forEachIndexed { paragraphIndex, paragraph ->
                val words = if (legacy) Tokenizer.splitWordsLegacy(paragraph) else Tokenizer.splitWords(paragraph)
                var from = 0
                words.forEach { word ->
                    val at = paragraph.indexOf(word, from).let { if (it >= 0) it else from }
                    out.add(Place(chapterIndex, paragraphIndex * 10_000 + at))
                    from = at + word.length
                }
            }
        }
        return out
    }
}
