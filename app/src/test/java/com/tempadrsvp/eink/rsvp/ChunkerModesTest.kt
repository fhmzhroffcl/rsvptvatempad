package com.tempadrsvp.eink.rsvp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChunkerModesTest {
    @Test
    fun threeAndFourWordChunksStayInsideSentence() {
        val book = Tokenizer.tokenize(listOf(ChapterText("C", "Stay right here now. Go far.")))
        val three = Chunker.chunkAt(book.tokens, 0, 3)
        assertEquals("Stay right here", three.display)
        val four = Chunker.chunkAt(book.tokens, 0, 4)
        assertTrue(four.display.startsWith("Stay"))
        assertTrue(!four.display.contains("Go"))
    }

    @Test
    fun phraseModeBreaksOnPunctuationAndLength() {
        val book = Tokenizer.tokenize(listOf(ChapterText("C", "In the dark, a longwordappears here.")))
        val phrase = Chunker.chunkAt(book.tokens, 0, RsvpOptions.CHUNK_PHRASE)
        assertTrue(phrase.display.length <= Chunker.PHRASE_MAX_CHARS + 2)
        assertTrue(phrase.wordCount in 1..3)
        val afterComma = Chunker.chunkAt(book.tokens, 2, RsvpOptions.CHUNK_PHRASE)
        assertTrue(afterComma.display.startsWith("dark"))
    }

    @Test
    fun pauseOffIgnoresPunctuationStretch() {
        val plain = Timing.delayMs("word", 260, false, pauseWeight = RsvpOptions.PAUSE_OFF)
        val stop = Timing.delayMs("word.", 260, false, pauseWeight = RsvpOptions.PAUSE_OFF)
        assertEquals(plain, stop)
        val heavy = Timing.delayMs("word.", 260, false, pauseWeight = RsvpOptions.PAUSE_HEAVY)
        val normal = Timing.delayMs("word.", 260, false, pauseWeight = RsvpOptions.PAUSE_NORMAL)
        assertTrue(heavy > normal)
    }

    @Test
    fun warmupStartsSlowerThanTarget() {
        assertTrue(Timing.warmupWpm(300, 0, true) < 300)
        assertEquals(300, Timing.warmupWpm(300, 15, true))
        assertEquals(300, Timing.warmupWpm(300, 0, false))
    }
}
