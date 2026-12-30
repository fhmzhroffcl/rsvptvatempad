package com.tempadrsvp.eink.rsvp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextFitTest {
    @Test
    fun shrinksUntilTheWordFitsAndStopsAtTheFloor() {
        val fitted = TextFit.fitSize(52f, 16f) { size -> size <= 28f }
        assertEquals(28f, fitted)
        val floored = TextFit.fitSize(52f, 16f) { false }
        assertEquals(16f, floored)
    }

    @Test
    fun wrapsALongPhraseOntoTwoLines() {
        val lines = TextFit.wrapPhrase("INTERNATIONALIZATION EXTRAORDINARY PHRASE", 80f) { it.length * 8f }
        assertTrue(lines.size == 2)
        assertTrue(lines[0].isNotBlank())
        assertTrue(lines[1].isNotBlank())
    }

    @Test
    fun orpKeepsTheFocalLetterInsideTheFrame() {
        val word = "INTERNATIONALIZATION"
        val fits = TextFit.orpFits(word, 5, 22f, 288f, 800f, 16f) { it.length * 12f }
        assertTrue(fits)
        val clipped = TextFit.orpFits(word, 5, 52f, 288f, 800f, 16f) { it.length * 40f }
        assertTrue(!clipped)
    }
}
