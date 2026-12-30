package com.tempadrsvp.eink.rsvp

/**
 * Optimal Recognition Point (ORP) using the Spritz TABLE I mapping
 * from US 20140016867 A1, applied to the letter/digit core of a token.
 *
 * Length (letters+digits) → 0-based ORP within that core:
 * 1 → 0, 2–5 → 1, 6–9 → 2, 10–13 → 3, 14+ → 4
 */
object Orp {
    fun letterCoreRange(token: String): IntRange {
        if (token.isEmpty()) return 0 until 0
        var start = 0
        var end = token.length
        while (start < end && !token[start].isLetterOrDigit()) start++
        while (end > start && !token[end - 1].isLetterOrDigit()) end--
        return start until end
    }

    fun indexInCore(coreLength: Int): Int {
        return when {
            coreLength <= 1 -> 0
            coreLength <= 5 -> 1
            coreLength <= 9 -> 2
            coreLength <= 13 -> 3
            else -> 4
        }
    }

    /** Absolute character index of the focal letter inside [token]. */
    fun focalIndex(token: String): Int {
        if (token.isEmpty()) return 0
        if (token.any { com.tempadrsvp.eink.text.Cjk.isIdeograph(it) }) {
            return (token.length / 2).coerceAtMost(token.lastIndex)
        }
        val core = letterCoreRange(token)
        if (core.isEmpty()) {
            return (token.length / 2).coerceAtMost(token.lastIndex)
        }
        val coreLen = core.last - core.first + 1
        val inCore = indexInCore(coreLen).coerceAtMost(coreLen - 1)
        return core.first + inCore
    }
}
