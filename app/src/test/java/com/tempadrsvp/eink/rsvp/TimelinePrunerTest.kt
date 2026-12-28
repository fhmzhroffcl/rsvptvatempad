package com.tempadrsvp.eink.rsvp

import com.tempadrsvp.eink.i18n.L10n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelinePrunerTest {
    @Test
    fun strandCountDecreasesAsCurrentPageAdvances() {
        val pages = 48
        val atStart = TimelinePruner.unreadCount(1, pages)
        val mid = TimelinePruner.unreadCount(12, pages)
        val nearEnd = TimelinePruner.unreadCount(47, pages)
        val atEnd = TimelinePruner.unreadCount(48, pages)

        // Page 1: every later page still has a strand (all unread branches present).
        assertEquals(pages - 1, atStart)
        assertEquals(pages - 1, TimelinePruner.unreadPages(1, pages).size)
        assertEquals(2, TimelinePruner.unreadPages(1, pages).first())
        assertEquals(pages, TimelinePruner.unreadPages(1, pages).last())

        assertTrue(mid < atStart)
        assertTrue(nearEnd < mid)
        assertEquals(1, nearEnd)
        assertEquals(0, atEnd)
        assertEquals(0, TimelinePruner.unreadPages(48, pages).size)
        assertEquals(0, TimelinePruner.visibleUnreadPages(48, pages).size)
    }

    @Test
    fun visibleStrandsStayBehindTheCapAndAheadOfTheCursor() {
        val visible = TimelinePruner.visibleUnreadPages(10, 400)
        assertTrue(visible.size <= TimelinePruner.MAX_VISIBLE_STRANDS)
        assertTrue(visible.isNotEmpty())
        assertTrue(visible.all { it > 10 })
        assertEquals(400, visible.last())
        assertEquals(0, TimelinePruner.visibleUnreadPages(400, 400).size)
    }

    @Test
    fun pruneLabelReportsRemainingBranches() {
        L10n.set(L10n.EN)
        assertEquals("PAGE 12 / 48 · 36 BRANCHES", TimelinePruner.pruneLabel(12, 48))
        assertEquals("PAGE 48 / 48 · 0 BRANCHES", TimelinePruner.pruneLabel(48, 48))
        L10n.set(L10n.BM)
        assertEquals("MUKA 12 / 48 · 36 CABANG", TimelinePruner.pruneLabel(12, 48))
        L10n.set(L10n.EN)
    }
}
