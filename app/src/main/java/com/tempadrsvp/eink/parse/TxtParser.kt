package com.tempadrsvp.eink.parse

import com.tempadrsvp.eink.rsvp.ChapterText
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets

object TxtParser {
    fun parse(bytes: ByteArray, title: String, id: String, sourcePath: String? = null): BookDocument {
        val text = decode(bytes).replace("\u0000", "")
        val chapters = splitChapters(text)
        val contents = chapters.mapIndexed { index, chapter -> TocEntry(chapter.title, index) }
        return BookDocument(
            id = id,
            title = title.ifBlank { "TEXT" },
            chapters = chapters,
            sourceType = SourceType.TXT,
            sourcePath = sourcePath,
            contents = contents
        )
    }

    fun parse(stream: InputStream, title: String, id: String): BookDocument {
        return parse(stream.readBytes(), title, id)
    }

    fun decode(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        // BOM detection
        if (bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()
        ) {
            return String(bytes, 3, bytes.size - 3, StandardCharsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charset.forName("UTF-16LE"))
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charset.forName("UTF-16BE"))
        }
        if (isValidUtf8(bytes)) {
            val utf = String(bytes, StandardCharsets.UTF_8)
            if (!looksLikeLegacyChinese(bytes, utf)) return utf
        }
        val chinese = bestChinese(bytes)
        if (chinese != null) return chinese
        return try {
            String(bytes, Charset.forName("windows-1252"))
        } catch (_: Exception) {
            String(bytes, StandardCharsets.ISO_8859_1)
        }
    }

    private fun looksLikeLegacyChinese(bytes: ByteArray, utf: String): Boolean {
        if (bytes.none { it < 0 }) return false
        if (com.tempadrsvp.eink.text.Cjk.contains(utf)) return false
        return bestChinese(bytes) != null
    }

    private fun bestChinese(bytes: ByteArray): String? {
        val names = listOf("GB18030", "GBK", "Big5")
        var best: String? = null
        var bestScore = 0
        for (name in names) {
            val decoded = decodeStrict(bytes, name) ?: continue
            val score = chineseScore(decoded)
            if (score > bestScore) {
                bestScore = score
                best = decoded
            }
        }
        return if (bestScore >= 8) best else null
    }

    private fun decodeStrict(bytes: ByteArray, name: String): String? {
        return try {
            val decoder = Charset.forName(name).newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decoder.decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: Exception) {
            null
        }
    }

    private fun chineseScore(text: String): Int {
        var cjk = 0
        var bad = 0
        text.forEach { ch ->
            when {
                com.tempadrsvp.eink.text.Cjk.isIdeograph(ch) -> cjk++
                ch == '\uFFFD' -> bad += 4
                ch.code < 0x09 -> bad += 2
            }
        }
        return cjk * 3 - bad
    }

    private fun isValidUtf8(bytes: ByteArray): Boolean {
        return try {
            val decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decoder.decode(ByteBuffer.wrap(bytes))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun splitChapters(text: String): List<ChapterText> {
        val normalized = text.replace("\r\n", "\n").replace('\r', '\n').trim()
        if (normalized.isEmpty()) {
            return listOf(ChapterText("TEXT", ""))
        }
        val heading = Regex(
            "(?im)^\\s*(chapter\\s+[0-9ivxlcdm]+\\b.*|part\\s+[0-9ivxlcdm]+\\b.*|" +
                "第[0-9０-９零〇○一二三四五六七八九十百千万萬两兩]+[章回節节卷部篇集].*|" +
                "序章|楔子|前言|后记|後記|尾声|尾聲)$"
        )
        val lines = normalized.split('\n')
        val chapters = ArrayList<ChapterText>()
        var currentTitle = "TEXT"
        val buf = StringBuilder()
        fun flush() {
            val body = buf.toString().trim()
            if (body.isNotEmpty() || chapters.isEmpty()) {
                chapters.add(ChapterText(currentTitle, body.ifEmpty { normalized }))
            }
            buf.setLength(0)
        }
        var sawHeading = false
        for (line in lines) {
            if (heading.matches(line.trim()) && line.trim().length < 80) {
                if (sawHeading || buf.isNotBlank()) flush()
                currentTitle = line.trim()
                sawHeading = true
            } else {
                buf.append(line).append('\n')
            }
        }
        flush()
        return if (chapters.isEmpty()) listOf(ChapterText("TEXT", normalized)) else chapters
    }
}
