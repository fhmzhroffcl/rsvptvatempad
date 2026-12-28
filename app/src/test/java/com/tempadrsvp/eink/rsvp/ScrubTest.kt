package com.tempadrsvp.eink.rsvp

import org.junit.Assert.assertEquals
import org.junit.Test

class ScrubTest {
    @Test
    fun ratioMapsToFirstAndLastWordAndClamps() {
        assertEquals(0, Scrub.wordIndex(0.0f, 430))
        assertEquals(429, Scrub.wordIndex(1.0f, 430))
        assertEquals(0, Scrub.wordIndex(-0.4f, 430))
        assertEquals(429, Scrub.wordIndex(1.8f, 430))
        assertEquals(0, Scrub.wordIndex(0.5f, 1))
        assertEquals(214, Scrub.wordIndex(0.5f, 430))
    }

    @Test
    fun ratioMapsToFirstAndLastPage() {
        assertEquals(1, Scrub.page(0.0f, 430, 48))
        assertEquals(48, Scrub.page(1.0f, 430, 48))
        assertEquals(1, Scrub.page(-1f, 430, 48))
        assertEquals(48, Scrub.page(2f, 430, 48))
    }
}
