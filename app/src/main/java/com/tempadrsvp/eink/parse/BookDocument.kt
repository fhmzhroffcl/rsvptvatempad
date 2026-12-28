package com.tempadrsvp.eink.parse

import com.tempadrsvp.eink.rsvp.ChapterText

enum class SourceType { TXT, EPUB, PDF, PASTE, SAMPLE }

data class BookDocument(
    val id: String,
    val title: String,
    val chapters: List<ChapterText>,
    val sourceType: SourceType,
    val sourcePath: String? = null,
    val pageCount: Int = 0,
    val contents: List<TocEntry> = emptyList()
) {
    val plainText: String
        get() = chapters.joinToString("\n\n") { it.text }
}
