package com.tempadrsvp.eink.rsvp

/**
 * Maps a 0..1 timeline scrub ratio onto a word index and page.
 * 0.0 is the first word, 1.0 is the last word; values outside are clamped.
 */
object Scrub {
    fun clampRatio(ratio: Float): Float = ratio.coerceIn(0f, 1f)

    fun wordIndex(ratio: Float, wordCount: Int): Int {
        if (wordCount <= 1) return 0
        val r = clampRatio(ratio)
        return (r * (wordCount - 1)).toInt().coerceIn(0, wordCount - 1)
    }

    fun page(ratio: Float, wordCount: Int, explicitPageCount: Int = 0): Int {
        val words = wordCount.coerceAtLeast(1)
        val index = wordIndex(ratio, words)
        return Pages.currentPage(index, words, explicitPageCount)
    }
}
