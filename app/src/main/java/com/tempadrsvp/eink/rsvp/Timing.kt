package com.tempadrsvp.eink.rsvp

/**
 * Spritz-style pacing. Base period is 60000 / WPM milliseconds.
 * Punctuation, long words, and paragraph breaks stretch the display time.
 */
object Timing {
    const val MIN_WPM = 100
    const val MAX_WPM = 900
    const val DEFAULT_WPM = 260
    const val WPM_STEP = 20
    const val WARMUP_WORDS = 15

    fun clampWpm(wpm: Int): Int = wpm.coerceIn(MIN_WPM, MAX_WPM)

    fun clampStep(step: Int): Int = if (step in RsvpOptions.WPM_STEPS) step else WPM_STEP

    fun baseDelayMs(wpm: Int): Long = (60_000L / clampWpm(wpm)).coerceAtLeast(1L)

    fun letterCount(token: String): Int = token.count { it.isLetterOrDigit() }

    fun endsWithAny(token: String, chars: CharArray): Boolean {
        if (token.isEmpty()) return false
        val last = token.last()
        if (chars.contains(last)) return true
        if (token.length >= 2) {
            val prev = token[token.length - 2]
            val closer = last == '"' || last == '\'' || last == ')' || last == ']' || last == '”' || last == '’' ||
            last == '」' || last == '』' || last == '）' || last == '》'
            if (closer && chars.contains(prev)) return true
        }
        return false
    }

    fun isSentenceEnd(token: String): Boolean =
        endsWithAny(token, charArrayOf('.', '!', '?', '…', '。', '！', '？'))

    fun isClauseBreak(token: String): Boolean =
        endsWithAny(token, charArrayOf(',', ';', ':', '—', '–', '，', '、', '；', '：'))

    fun delayMultiplier(
        token: String,
        paragraphEnd: Boolean,
        chunkWords: Int = 1,
        pauseWeight: Int = RsvpOptions.PAUSE_NORMAL
    ): Float {
        if (pauseWeight == RsvpOptions.PAUSE_OFF) {
            return if (chunkWords >= 2) 1.10f else 1.0f
        }
        val scale = when (pauseWeight) {
            RsvpOptions.PAUSE_MILD -> 0.55f
            RsvpOptions.PAUSE_HEAVY -> 1.55f
            else -> 1.0f
        }
        var extra = 0f
        val letters = letterCount(token)
        if (letters > 13) extra += 0.6f
        else if (letters > 8) extra += 0.3f
        when {
            isSentenceEnd(token) -> extra += 1.2f
            isClauseBreak(token) -> extra += 0.5f
        }
        if (paragraphEnd) extra += 1.5f
        var m = 1.0f + extra * scale
        if (chunkWords >= 2) m *= 1.0f + 0.15f * scale
        return m
    }

    fun warmupWpm(targetWpm: Int, wordsIntoPlay: Int, enabled: Boolean): Int {
        val target = clampWpm(targetWpm)
        if (!enabled || wordsIntoPlay >= WARMUP_WORDS) return target
        val t = wordsIntoPlay.coerceAtLeast(0).toFloat() / WARMUP_WORDS.toFloat()
        val factor = 0.60f + 0.40f * t
        return clampWpm((target * factor).toInt())
    }

    fun delayMs(
        token: String,
        wpm: Int,
        paragraphEnd: Boolean,
        chunkWords: Int = 1,
        pauseWeight: Int = RsvpOptions.PAUSE_NORMAL
    ): Long {
        val raw = baseDelayMs(wpm) * delayMultiplier(token, paragraphEnd, chunkWords, pauseWeight)
        return raw.toLong().coerceAtLeast(40L)
    }
}
