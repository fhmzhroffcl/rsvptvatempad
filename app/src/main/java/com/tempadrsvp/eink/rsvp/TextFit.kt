package com.tempadrsvp.eink.rsvp

/**
 * Shrink and wrap RSVP text so a long word or phrase stays inside the frame.
 * Measurement is injected so unit tests do not need Android Paint.
 */
object TextFit {
    const val MIN_PX = 16f

    fun fitSize(requested: Float, minPx: Float = MIN_PX, fits: (Float) -> Boolean): Float {
        var size = requested.coerceAtLeast(minPx)
        while (size > minPx && !fits(size)) {
            size -= 1f
        }
        return size.coerceAtLeast(minPx)
    }

    fun wrapPhrase(text: String, maxWidth: Float, measure: (String) -> Float): List<String> {
        if (text.isBlank()) return listOf(text)
        if (measure(text) <= maxWidth) return listOf(text)
        val words = text.split(' ').filter { it.isNotEmpty() }
        if (words.size <= 1) return listOf(text)
        val lines = ArrayList<String>()
        var current = StringBuilder()
        words.forEach { word ->
            val trial = if (current.isEmpty()) word else current.toString() + " " + word
            if (current.isNotEmpty() && measure(trial) > maxWidth) {
                lines.add(current.toString())
                current = StringBuilder(word)
            } else {
                current = StringBuilder(trial)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return if (lines.size <= 2) lines else listOf(lines.first(), lines.drop(1).joinToString(" "))
    }

    /** True when an ORP word, placed with its focal letter on [anchorX], stays inside the margins. */
    fun orpFits(
        text: String,
        focalIndex: Int,
        sizeIgnored: Float,
        anchorX: Float,
        width: Float,
        margin: Float,
        measure: (String) -> Float
    ): Boolean {
        if (text.isEmpty()) return true
        val idx = focalIndex.coerceIn(0, text.lastIndex)
        val before = measure(text.substring(0, idx))
        val focal = measure(text.substring(idx, idx + 1))
        val after = measure(text.substring(idx + 1))
        val start = anchorX - before - focal / 2f
        val end = start + before + focal + after
        return start >= margin && end <= width - margin
    }
}
