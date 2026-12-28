package com.tempadrsvp.eink.rsvp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrpTimingTest {
    @Test
    fun orpTableMatchesSpritz() {
        assertEquals(0, Orp.focalIndex("I"))
        assertEquals(1, Orp.focalIndex("to"))
        assertEquals(1, Orp.focalIndex("read"))
        assertEquals(1, Orp.focalIndex("speed"))
        assertEquals(2, Orp.focalIndex("reader"))
        assertEquals(2, Orp.focalIndex("temporal"))
        assertEquals(2, Orp.focalIndex("variance!!"))
        assertEquals(4, Orp.focalIndex("extraordinarily"))
    }

    @Test
    fun orpSkipsLeadingPunctuation() {
        val word = "\"Hello"
        val idx = Orp.focalIndex(word)
        assertEquals('e', word[idx])
    }

    @Test
    fun defaultWpmAndClamp() {
        assertEquals(260, Timing.DEFAULT_WPM)
        assertEquals(100, Timing.clampWpm(10))
        assertEquals(900, Timing.clampWpm(1200))
        assertEquals(900, Timing.MAX_WPM)
        assertEquals(230L, Timing.baseDelayMs(260))
    }

    @Test
    fun punctuationAndLongWordsStretchDelay() {
        val base = Timing.delayMs("word", 260, paragraphEnd = false)
        val comma = Timing.delayMs("word,", 260, paragraphEnd = false)
        val stop = Timing.delayMs("word.", 260, paragraphEnd = false)
        val long = Timing.delayMs("extraordinary", 260, paragraphEnd = false)
        val para = Timing.delayMs("word.", 260, paragraphEnd = true)
        assertTrue(comma > base)
        assertTrue(stop > comma)
        assertTrue(long > base)
        assertTrue(para > stop)
    }
}
