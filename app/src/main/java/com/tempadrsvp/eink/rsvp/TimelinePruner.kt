package com.tempadrsvp.eink.rsvp

import com.tempadrsvp.eink.i18n.L10n

/**
 * Page-pruning model for the Sacred Timeline.
 *
 * Pages behind the cursor are pruned (no strands). Unread pages ahead of
 * the cursor keep one thin branch each, sampled evenly when a book is long.
 */
object TimelinePruner {
    const val MAX_VISIBLE_STRANDS = 72

    fun clampPage(currentPage: Int, pageCount: Int): Int {
        val pages = pageCount.coerceAtLeast(1)
        return currentPage.coerceIn(1, pages)
    }

    /** Unread pages strictly ahead of the cursor. Zero on the final page. */
    fun unreadCount(currentPage: Int, pageCount: Int): Int {
        val pages = pageCount.coerceAtLeast(1)
        val current = clampPage(currentPage, pages)
        return (pages - current).coerceAtLeast(0)
    }

    fun unreadPages(currentPage: Int, pageCount: Int): IntArray {
        val pages = pageCount.coerceAtLeast(1)
        val current = clampPage(currentPage, pages)
        if (current >= pages) return IntArray(0)
        return IntArray(pages - current) { current + 1 + it }
    }

    /**
     * Deterministic even sample of unread pages, capped so 800×480 stays
     * readable instead of filling into a solid block.
     */
    fun visibleUnreadPages(
        currentPage: Int,
        pageCount: Int,
        maxVisible: Int = MAX_VISIBLE_STRANDS
    ): IntArray {
        val unread = unreadPages(currentPage, pageCount)
        val cap = maxVisible.coerceAtLeast(1)
        if (unread.size <= cap) return unread
        val out = IntArray(cap)
        val last = unread.lastIndex
        for (i in 0 until cap) {
            val idx = ((i.toLong() * last) / (cap - 1).coerceAtLeast(1)).toInt()
            out[i] = unread[idx]
        }
        // Keep uniqueness if rounding collided.
        var write = 0
        for (i in out.indices) {
            if (write == 0 || out[i] != out[write - 1]) {
                out[write++] = out[i]
            }
        }
        return if (write == out.size) out else out.copyOf(write)
    }

    fun pageProgress(page: Int, pageCount: Int): Float {
        val pages = pageCount.coerceAtLeast(1)
        if (pages <= 1) return 0f
        return ((page.coerceIn(1, pages) - 1).toFloat() / (pages - 1).toFloat()).coerceIn(0f, 1f)
    }

    fun pruneLabel(currentPage: Int, pageCount: Int): String {
        val pages = pageCount.coerceAtLeast(1)
        val current = clampPage(currentPage, pages)
        val unread = unreadCount(current, pages)
        return L10n.pruneLabel(current, pages, unread)
    }
}
