package com.tempadrsvp.eink.text

import com.tempadrsvp.eink.cover.BookIdentity
import com.tempadrsvp.eink.cover.CoverLookup
import com.tempadrsvp.eink.parse.TxtParser
import com.tempadrsvp.eink.rsvp.ChapterText
import com.tempadrsvp.eink.rsvp.Chunker
import com.tempadrsvp.eink.rsvp.ProgressMap
import com.tempadrsvp.eink.rsvp.RsvpOptions
import com.tempadrsvp.eink.rsvp.Timing
import com.tempadrsvp.eink.rsvp.Tokenizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.Charset

class ChineseSupportTest {
    private val dao = "道可道，非常道。名可名，非常名。"
    private val analects = "學而時習之，不亦說乎？"

    @Test
    fun segmentsChineseIntoShortGroupsAndKeepsEnglishWords() {
        val book = Tokenizer.tokenize(
            listOf(ChapterText("道德經", "道可道，非常道。 Hello world."))
        )
        assertTrue(book.wordCount > 3)
        assertTrue(book.tokens.all { it.text.length <= 8 })
        assertTrue(book.tokens.any { it.text.contains("道") })
        assertTrue(book.tokens.any { it.text == "Hello" })
        assertTrue(book.tokens.any { it.text == "world." })
        assertTrue(book.tokens.any { Timing.isSentenceEnd(it.text) && it.text.contains("道") })
        assertTrue(book.tokens.any { Timing.isClauseBreak(it.text) })
        val chunk = Chunker.chunkAt(book.tokens, 0, 2)
        assertFalse(chunk.display.contains("  "))
        assertTrue(chunk.display.any { Cjk.isIdeograph(it) })
    }

    @Test
    fun englishTokenizationStaysWhitespaceStable() {
        val book = Tokenizer.tokenize(listOf(ChapterText("One", "Hello world. Next sentence here.")))
        assertEquals(5, book.wordCount)
        assertEquals("Hello", book.tokens[0].text)
        assertEquals("world.", book.tokens[1].text)
    }

    @Test
    fun traditionalPunctuationPauses() {
        val book = Tokenizer.tokenize(listOf(ChapterText("論語", analects)))
        assertTrue(book.tokens.any { Timing.isClauseBreak(it.text) })
        assertTrue(book.tokens.last().sentenceEnd)
        val phrase = Chunker.chunkAt(book.tokens, 0, RsvpOptions.CHUNK_PHRASE)
        assertTrue(phrase.display.isNotBlank())
    }

    @Test
    fun decodesUtf8GbkGb18030AndBig5() {
        val simplified = "第一章\n$dao\n"
        val traditional = "第一回\n$analects\n"
        assertEquals(simplified.trim(), TxtParser.decode(simplified.toByteArray(Charsets.UTF_8)).trim())
        assertTrue(TxtParser.decode(simplified.toByteArray(Charset.forName("GBK"))).contains("非常道"))
        assertTrue(TxtParser.decode(simplified.toByteArray(Charset.forName("GB18030"))).contains("道可道"))
        assertTrue(TxtParser.decode(traditional.toByteArray(Charset.forName("Big5"))).contains("學而時習之"))
    }

    @Test
    fun splitsChineseChapterHeadings() {
        val text = "第一章 開端\n$dao\n\n第二章 無名\n名可名，非常名。\n"
        val doc = TxtParser.parse(text.toByteArray(Charsets.UTF_8), "道德經", "txt:dao")
        assertEquals(2, doc.chapters.size)
        assertTrue(doc.chapters[0].title.contains("第一章"))
        assertTrue(doc.chapters[1].title.contains("第二章"))
        assertTrue(doc.contents[1].title.contains("第二章"))
    }

    @Test
    fun legacyChineseProgressMapsOntoTheSamePassage() {
        val chapters = listOf(ChapterText("道德經", "道可道，非常道。\n\n名可名，非常名。"))
        val legacyCount = chapters.sumOf { chapter ->
            Tokenizer.splitParagraphs(chapter.text).sumOf { Tokenizer.splitWordsLegacy(it).size }
        }
        val book = Tokenizer.tokenize(chapters)
        assertTrue(book.wordCount > legacyCount)
        val mapped = ProgressMap.restore(chapters, book, 1, legacyCount, "")
        assertTrue(mapped > 0)
        assertTrue(book.tokens[mapped].text.contains("名"))
        val stable = ProgressMap.restore(chapters, book, 2, book.wordCount, ProgressMap.TOKENIZER)
        assertEquals(2, stable)
        val english = Tokenizer.tokenize(listOf(ChapterText("A", "Hello world again.")))
        assertEquals(1, ProgressMap.restore(listOf(ChapterText("A", "Hello world again.")), english, 1, 3, ""))
    }

    @Test
    fun coverLookupKeepsChineseTitlesAndAuthors() {
        assertFalse(CoverLookup.prefersEnglish("道德經"))
        assertTrue(CoverLookup.normalize("道德經").contains("道德經"))
        val score = CoverLookup.similarity(BookIdentity("道德經", "老子", ""), "道德經", "老子")
        assertTrue(score > 0.6f)
        val miss = CoverLookup.similarity(BookIdentity("道德經", "老子", ""), "論語", "孔子")
        assertTrue(miss < score)
        assertTrue(CoverLookup.prefersEnglish("The Time Machine"))
    }
}
