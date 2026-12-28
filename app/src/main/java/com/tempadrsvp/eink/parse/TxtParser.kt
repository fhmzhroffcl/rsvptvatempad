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
            return String(bytes, StandardCharsets.UTF_8)
        }
        return try {
            String(bytes, Charset.forName("windows-1252"))
        } catch (_: Exception) {
            String(bytes, StandardCharsets.ISO_8859_1)
        }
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
        val heading = Regex("(?im)^\\s*(chapter\\s+[0-9ivxlcdm]+\\b.*|part\\s+[0-9ivxlcdm]+\\b.*)$")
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
