package com.tempadrsvp.eink.rsvp

/**
 * Word / phrase chunks. Chunks never cross a sentence, paragraph, or chapter.
 * PHRASE groups short consecutive words up to ~18 characters.
 */
object Chunker {
    const val PHRASE_MAX_CHARS = 18
    const val PHRASE_MAX_WORDS = 3

    data class Chunk(
        val display: String,
        val focalIndex: Int,
        val startWordIndex: Int,
        val endWordIndex: Int,
        val paragraphEnd: Boolean,
        val sentenceEnd: Boolean
    ) {
        val wordCount: Int get() = (endWordIndex - startWordIndex + 1).coerceAtLeast(1)
    }

    fun chunkAt(tokens: List<RsvpToken>, wordIndex: Int, chunkMode: Int): Chunk {
        if (tokens.isEmpty()) {
            return Chunk("", 0, 0, 0, true, true)
        }
        val i = wordIndex.coerceIn(0, tokens.lastIndex)
        val mode = RsvpOptions.clampChunk(chunkMode)
        return when (mode) {
            1 -> single(tokens[i])
            RsvpOptions.CHUNK_PHRASE -> phrase(tokens, i)
            else -> fixed(tokens, i, mode)
        }
    }

    fun nextIndex(tokens: List<RsvpToken>, wordIndex: Int, chunkMode: Int): Int {
        val chunk = chunkAt(tokens, wordIndex, chunkMode)
        return (chunk.endWordIndex + 1).coerceAtMost(tokens.size)
    }

    private fun fixed(tokens: List<RsvpToken>, start: Int, size: Int): Chunk {
        val first = tokens[start]
        if (first.sentenceEnd || first.paragraphEnd) return single(first)
        if (Timing.letterCount(first.text) > 10) return single(first)
        var end = start
        val parts = ArrayList<String>()
        parts.add(first.text)
        while (end + 1 < tokens.size && (end - start + 1) < size) {
            val next = tokens[end + 1]
            if (next.chapterIndex != first.chapterIndex) break
            if (Timing.letterCount(next.text) > 10) break
            parts.add(next.text)
            end++
            if (next.sentenceEnd || next.paragraphEnd) break
        }
        if (end == start) return single(first)
        val last = tokens[end]
        return Chunk(
            display = CjkSegmenter.join(parts),
            focalIndex = first.focalIndex,
            startWordIndex = start,
            endWordIndex = end,
            paragraphEnd = last.paragraphEnd,
            sentenceEnd = last.sentenceEnd
        )
    }

    private fun phrase(tokens: List<RsvpToken>, start: Int): Chunk {
        val first = tokens[start]
        if (first.sentenceEnd || first.paragraphEnd) return single(first)
        var end = start
        var display = first.text
        while (end + 1 < tokens.size && (end - start + 1) < PHRASE_MAX_WORDS) {
            val next = tokens[end + 1]
            if (next.chapterIndex != first.chapterIndex) break
            val candidate = CjkSegmenter.join(listOf(display, next.text))
            if (candidate.length > PHRASE_MAX_CHARS) break
            display = candidate
            end++
            if (next.sentenceEnd || next.paragraphEnd || Timing.isClauseBreak(next.text)) break
        }
        if (end == start) return single(first)
        val last = tokens[end]
        return Chunk(
            display = display,
            focalIndex = first.focalIndex,
            startWordIndex = start,
            endWordIndex = end,
            paragraphEnd = last.paragraphEnd,
            sentenceEnd = last.sentenceEnd
        )
    }

    private fun single(token: RsvpToken) = Chunk(
        display = token.text,
        focalIndex = token.focalIndex,
        startWordIndex = token.wordIndex,
        endWordIndex = token.wordIndex,
        paragraphEnd = token.paragraphEnd,
        sentenceEnd = token.sentenceEnd
    )
}
