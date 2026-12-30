package com.tempadrsvp.eink.rsvp

data class RsvpToken(
    val text: String,
    val focalIndex: Int,
    val wordIndex: Int,
    val sentenceIndex: Int,
    val chapterIndex: Int,
    val paragraphEnd: Boolean,
    val sentenceEnd: Boolean
)

data class ChapterText(
    val title: String,
    val text: String,
    val page: Int = 0
)

data class TokenizedBook(
    val tokens: List<RsvpToken>,
    val chapterStarts: IntArray,
    val sentenceStarts: IntArray
) {
    val wordCount: Int get() = tokens.size

    fun chapterIndexForWord(wordIndex: Int): Int {
        if (tokens.isEmpty()) return 0
        val i = wordIndex.coerceIn(0, tokens.lastIndex)
        return tokens[i].chapterIndex
    }

    fun sentenceStart(sentenceIndex: Int): Int {
        if (sentenceStarts.isEmpty()) return 0
        val i = sentenceIndex.coerceIn(0, sentenceStarts.lastIndex)
        return sentenceStarts[i]
    }

    fun sentenceIndexForWord(wordIndex: Int): Int {
        if (tokens.isEmpty()) return 0
        return tokens[wordIndex.coerceIn(0, tokens.lastIndex)].sentenceIndex
    }
}

object Tokenizer {
    private val sentenceEndChars = charArrayOf('.', '!', '?', '…')

    fun tokenize(chapters: List<ChapterText>): TokenizedBook {
        val tokens = ArrayList<RsvpToken>(4096)
        val chapterStarts = IntArray(chapters.size.coerceAtLeast(1))
        val sentenceStarts = ArrayList<Int>()
        var sentenceIndex = 0
        var wordIndex = 0
        sentenceStarts.add(0)

        chapters.forEachIndexed { chapterIndex, chapter ->
            chapterStarts[chapterIndex] = wordIndex
            val paragraphs = splitParagraphs(chapter.text)
            paragraphs.forEachIndexed { pIdx, paragraph ->
                val words = splitWords(paragraph)
                words.forEachIndexed { wIdx, raw ->
                    val paragraphEnd = wIdx == words.lastIndex
                    val sentenceEnd = Timing.isSentenceEnd(raw)
                    tokens.add(
                        RsvpToken(
                            text = raw,
                            focalIndex = Orp.focalIndex(raw),
                            wordIndex = wordIndex,
                            sentenceIndex = sentenceIndex,
                            chapterIndex = chapterIndex,
                            paragraphEnd = paragraphEnd,
                            sentenceEnd = sentenceEnd
                        )
                    )
                    wordIndex++
                    if (sentenceEnd && !(paragraphEnd && pIdx == paragraphs.lastIndex && chapterIndex == chapters.lastIndex && wIdx == words.lastIndex)) {
                        sentenceIndex++
                        sentenceStarts.add(wordIndex)
                    } else if (sentenceEnd) {
                        // last word of book still ends a sentence; keep index
                    }
                }
                if (words.isNotEmpty() && pIdx != paragraphs.lastIndex) {
                    // paragraph boundary starts a new sentence if the last word did not already
                    val last = tokens.last()
                    if (!last.sentenceEnd) {
                        sentenceIndex++
                        sentenceStarts.add(wordIndex)
                    }
                }
            }
            if (chapterIndex != chapters.lastIndex && tokens.isNotEmpty()) {
                val last = tokens.last()
                if (!last.sentenceEnd) {
                    sentenceIndex++
                    sentenceStarts.add(wordIndex)
                }
            }
        }

        if (sentenceStarts.isEmpty()) sentenceStarts.add(0)
        // Drop a trailing empty sentence start if we overshot
        while (sentenceStarts.size > 1 && sentenceStarts.last() >= tokens.size && tokens.isNotEmpty()) {
            sentenceStarts.removeAt(sentenceStarts.lastIndex)
        }

        return TokenizedBook(
            tokens = tokens,
            chapterStarts = chapterStarts,
            sentenceStarts = sentenceStarts.toIntArray()
        )
    }

    fun splitParagraphs(text: String): List<String> {
        return text.replace("\r\n", "\n")
            .replace('\r', '\n')
            .split(Regex("\n\\s*\n+"))
            .map { it.replace('\n', ' ').trim() }
            .filter { it.isNotEmpty() }
    }

    fun splitWords(paragraph: String): List<String> {
        if (paragraph.isBlank()) return emptyList()
        return CjkSegmenter.split(paragraph)
    }

    /** Pre-5.3 whitespace split, used to keep old Chinese bookmarks in place. */
    fun splitWordsLegacy(paragraph: String): List<String> {
        if (paragraph.isBlank()) return emptyList()
        return paragraph.split(Regex("\\s+")).filter { it.isNotEmpty() }
    }

    fun contextSentence(tokens: List<RsvpToken>, wordIndex: Int, maxChars: Int = 92): String {
        if (tokens.isEmpty()) return ""
        val i = wordIndex.coerceIn(0, tokens.lastIndex)
        val s = tokens[i].sentenceIndex
        val start = tokens.indexOfFirst { it.sentenceIndex == s }.coerceAtLeast(0)
        var end = start
        while (end < tokens.size && tokens[end].sentenceIndex == s) end++
        val sentence = CjkSegmenter.join(tokens.subList(start, end).map { it.text })
        if (sentence.length <= maxChars) return sentence
        // Keep a window around the current word
        val current = tokens[i].text
        val pos = sentence.indexOf(current).coerceAtLeast(0)
        val from = (pos - maxChars / 3).coerceAtLeast(0)
        val to = (from + maxChars).coerceAtMost(sentence.length)
        val slice = sentence.substring(from, to).trim()
        val prefix = if (from > 0) "..." else ""
        val suffix = if (to < sentence.length) "..." else ""
        return prefix + slice + suffix
    }
}
