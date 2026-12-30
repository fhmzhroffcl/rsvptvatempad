package com.tempadrsvp.eink.persist

/**
 * One saved place in a book. Mark and Bookmark were the same single-slot
 * control; both now write this record.
 */
data class Bookmark(
    val id: String,
    val bookId: String,
    val wordIndex: Int,
    val chapterName: String,
    val percent: Int,
    val snippet: String,
    val timestamp: Long,
    val label: String,
    val tokenizer: String = ""
) {
    fun displayLabel(): String = label.ifBlank { chapterName.ifBlank { "BOOKMARK" } }
}
