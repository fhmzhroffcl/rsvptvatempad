package com.tempadrsvp.eink.rsvp

import com.tempadrsvp.eink.text.Cjk
import java.text.BreakIterator
import java.util.Locale

/**
 * Splits Chinese into short RSVP groups. Latin words stay intact.
 * Paragraphs without Chinese keep the historical whitespace split.
 */
object CjkSegmenter {
    private const val MAX_GROUP = 4
    private const val PAIR = 2

    fun split(paragraph: String): List<String> {
        if (paragraph.isBlank()) return emptyList()
        if (!Cjk.contains(paragraph)) {
            return paragraph.split(Regex("\\s+")).filter { it.isNotEmpty() }
        }
        val out = ArrayList<String>()
        val latin = StringBuilder()
        fun flushLatin() {
            if (latin.isNotEmpty()) {
                out.add(latin.toString())
                latin.setLength(0)
            }
        }
        var i = 0
        while (i < paragraph.length) {
            val ch = paragraph[i]
            when {
                ch.isWhitespace() -> {
                    flushLatin()
                    i++
                }
                Cjk.isIdeograph(ch) -> {
                    flushLatin()
                    val start = i
                    while (i < paragraph.length && Cjk.isIdeograph(paragraph[i])) i++
                    out.addAll(groups(paragraph.substring(start, i)))
                    if (i < paragraph.length && isAttachable(paragraph[i])) {
                        val punct = takePunctuation(paragraph, i)
                        if (out.isNotEmpty()) {
                            out[out.lastIndex] = out.last() + punct
                        } else {
                            out.add(punct)
                        }
                        i += punct.length
                    }
                }
                isAttachable(ch) -> {
                    flushLatin()
                    val punct = takePunctuation(paragraph, i)
                    if (out.isNotEmpty()) out[out.lastIndex] = out.last() + punct
                    else out.add(punct)
                    i += punct.length
                }
                else -> {
                    latin.append(ch)
                    i++
                }
            }
        }
        flushLatin()
        return out.filter { it.isNotEmpty() }
    }

    fun join(parts: List<String>): String {
        if (parts.isEmpty()) return ""
        val sb = StringBuilder(parts.first())
        for (i in 1 until parts.size) {
            if (needsSpace(parts[i - 1], parts[i])) sb.append(' ')
            sb.append(parts[i])
        }
        return sb.toString()
    }

    fun needsSpace(left: String, right: String): Boolean {
        if (left.isEmpty() || right.isEmpty()) return false
        val a = left.last()
        val b = right.first()
        if (Cjk.isCjkMark(a) || Cjk.isCjkMark(b)) return false
        return true
    }

    private fun groups(run: String): List<String> {
        val words = dictionaryWords(run)
        val out = ArrayList<String>()
        words.forEach { word ->
            if (word.length <= MAX_GROUP) {
                out.add(word)
            } else {
                var i = 0
                while (i < word.length) {
                    val end = (i + PAIR).coerceAtMost(word.length)
                    // Keep a trailing single character with the previous pair when possible.
                    if (word.length - i == 3) {
                        out.add(word.substring(i, i + 3))
                        i += 3
                    } else {
                        out.add(word.substring(i, end))
                        i = end
                    }
                }
            }
        }
        return out
    }

    private fun dictionaryWords(run: String): List<String> {
        icuWords(run)?.let { return it }
        return breakWords(run)
    }

    private fun icuWords(run: String): List<String>? {
        return try {
            val clazz = Class.forName("android.icu.text.BreakIterator")
            val locale = Locale.SIMPLIFIED_CHINESE
            val iterator = clazz.getMethod("getWordInstance", Locale::class.java).invoke(null, locale)
            clazz.getMethod("setText", String::class.java).invoke(iterator, run)
            val next = clazz.getMethod("next")
            val first = clazz.getMethod("first")
            val done = clazz.getField("DONE").getInt(null)
            val words = ArrayList<String>()
            var start = first.invoke(iterator) as Int
            var end = next.invoke(iterator) as Int
            while (end != done) {
                val piece = run.substring(start, end).trim()
                if (piece.isNotEmpty() && piece.any { Cjk.isIdeograph(it) }) words.add(piece)
                start = end
                end = next.invoke(iterator) as Int
            }
            words.ifEmpty { null }
        } catch (_: Exception) {
            null
        }
    }

    private fun breakWords(run: String): List<String> {
        val iterator = BreakIterator.getWordInstance(Locale.SIMPLIFIED_CHINESE)
        iterator.setText(run)
        val words = ArrayList<String>()
        var start = iterator.first()
        var end = iterator.next()
        while (end != BreakIterator.DONE) {
            val piece = run.substring(start, end).trim()
            if (piece.isNotEmpty() && piece.any { Cjk.isIdeograph(it) }) words.add(piece)
            start = end
            end = iterator.next()
        }
        // A single undivided clause is not useful for RSVP; pair fallback handles it.
        if (words.size <= 1 && run.length > MAX_GROUP) {
            return listOf(run)
        }
        return words.ifEmpty { listOf(run) }
    }

    private fun isAttachable(ch: Char): Boolean =
        Cjk.isPunctuation(ch) || ch == '…' || ch == '.' || ch == '!' || ch == '?' || ch == ',' || ch == ';' || ch == ':'

    private fun takePunctuation(text: String, start: Int): String {
        var i = start
        while (i < text.length && isAttachable(text[i])) i++
        return text.substring(start, i)
    }
}
