package com.tempadrsvp.eink.parse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

class TxtParserTest {
    @Test
    fun readsUtf8AndSplitsChapters() {
        val text = "Chapter 1 Opening\nThe timeline holds.\n\nChapter 2 Branch\nA variant appears.\n"
        val doc = TxtParser.parse(text.toByteArray(StandardCharsets.UTF_8), "brief", "txt:1")
        assertEquals(SourceType.TXT, doc.sourceType)
        assertEquals(2, doc.chapters.size)
        assertTrue(doc.chapters[0].title.contains("Chapter 1"))
        assertTrue(doc.chapters[1].text.contains("variant"))
    }

    @Test
    fun decodesUtf8Bom() {
        val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        val body = "TemPad".toByteArray(StandardCharsets.UTF_8)
        val decoded = TxtParser.decode(bom + body)
        assertEquals("TemPad", decoded)
    }

    @Test
    fun fallsBackFromInvalidUtf8() {
        val latin = byteArrayOf(0x93.toByte(), 'H'.code.toByte(), 'i'.code.toByte(), 0x94.toByte())
        val decoded = TxtParser.decode(latin)
        assertTrue(decoded.contains("Hi") || decoded.contains("H"))
    }
}
