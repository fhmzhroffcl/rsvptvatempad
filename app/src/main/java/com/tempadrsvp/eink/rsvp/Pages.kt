package com.tempadrsvp.eink.rsvp

object Pages {
    const val WORDS_PER_PAGE = 250

    fun estimatedPages(wordCount: Int): Int {
        if (wordCount <= 0) return 1
        return ((wordCount + WORDS_PER_PAGE - 1) / WORDS_PER_PAGE).coerceAtLeast(1)
    }

    fun currentPage(wordIndex: Int, wordCount: Int, explicitPageCount: Int = 0): Int {
        val pages = if (explicitPageCount > 0) explicitPageCount else estimatedPages(wordCount)
        if (wordCount <= 1) return 1
        val ratio = wordIndex.coerceIn(0, wordCount - 1).toFloat() / (wordCount - 1).toFloat()
        return (1 + (ratio * (pages - 1)).toInt()).coerceIn(1, pages)
    }

    fun pageCount(wordCount: Int, explicitPageCount: Int = 0): Int =
        if (explicitPageCount > 0) explicitPageCount else estimatedPages(wordCount)

    fun percent(wordIndex: Int, wordCount: Int): Int {
        if (wordCount <= 1) return if (wordCount == 1) 100 else 0
        return ((wordIndex.coerceIn(0, wordCount - 1) * 100f) / (wordCount - 1)).toInt().coerceIn(0, 100)
    }
}
