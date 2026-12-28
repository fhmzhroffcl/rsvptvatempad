package com.tempadrsvp.eink.rsvp

import org.junit.Assert.assertEquals
import org.junit.Test

class PagesTest {
    @Test
    fun estimatesPagesAt250Words() {
        assertEquals(1, Pages.estimatedPages(0))
        assertEquals(1, Pages.estimatedPages(250))
        assertEquals(2, Pages.estimatedPages(251))
        assertEquals(4, Pages.estimatedPages(1000))
    }

    @Test
    fun usesExplicitPdfPageCount() {
        assertEquals(12, Pages.pageCount(800, 12))
        assertEquals(1, Pages.currentPage(0, 800, 12))
        assertEquals(12, Pages.currentPage(799, 800, 12))
    }

    @Test
    fun percentTracksWordIndex() {
        assertEquals(0, Pages.percent(0, 101))
        assertEquals(50, Pages.percent(50, 101))
        assertEquals(100, Pages.percent(100, 101))
    }
}
