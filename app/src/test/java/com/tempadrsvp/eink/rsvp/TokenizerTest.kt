package com.tempadrsvp.eink.rsvp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenizerTest {
    @Test
    fun splitsWordsAndTracksSentences() {
        val book = Tokenizer.tokenize(
            listOf(
                ChapterText("One", "Hello world. Next sentence here."),
                ChapterText("Two", "Chapter two starts.")
            )
        )
        assertEquals(8, book.wordCount)
        assertEquals("Hello", book.tokens[0].text)
        assertEquals(0, book.tokens[0].sentenceIndex)
        assertEquals(1, book.tokens[2].sentenceIndex)
        assertEquals(5, book.chapterStarts[1])
        assertTrue(book.tokens[1].sentenceEnd)
        assertEquals(1, book.chapterIndexForWord(7))
    }

    @Test
    fun paragraphBreaksAreMarked() {
        val book = Tokenizer.tokenize(
            listOf(ChapterText("P", "First para.\n\nSecond para."))
        )
        assertTrue(book.tokens[1].paragraphEnd)
        assertEquals("Second", book.tokens[2].text)
    }

    @Test
    fun twoWordChunkDoesNotCrossSentence() {
        val book = Tokenizer.tokenize(listOf(ChapterText("C", "Stay here. Go now.")))
        val chunk = Chunker.chunkAt(book.tokens, 1, 2)
        assertEquals("here.", chunk.display)
        val next = Chunker.chunkAt(book.tokens, 2, 2)
        assertEquals("Go now.", next.display)
    }

    @Test
    fun contextSentenceReturnsSurroundingText() {
        val book = Tokenizer.tokenize(listOf(ChapterText("C", "Alpha beta gamma. Delta epsilon.")))
        val ctx = Tokenizer.contextSentence(book.tokens, 1)
        assertTrue(ctx.contains("Alpha"))
        assertTrue(ctx.contains("gamma"))
    }
}
