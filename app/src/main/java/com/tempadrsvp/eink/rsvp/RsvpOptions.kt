package com.tempadrsvp.eink.rsvp

import com.tempadrsvp.eink.i18n.L10n

object RsvpOptions {
    const val MODE_ORP = 0
    const val MODE_CENTER = 1
    const val MODE_BIONIC = 2
    const val MODE_CONTEXT = 3

    const val CHUNK_PHRASE = 5

    const val FOCAL_BOLD_TICKS = 0
    const val FOCAL_INVERT = 1
    const val FOCAL_UNDERLINE = 2
    const val FOCAL_NONE = 3

    const val PAUSE_OFF = 0
    const val PAUSE_MILD = 1
    const val PAUSE_NORMAL = 2
    const val PAUSE_HEAVY = 3

    const val REWIND_OFF = 0
    const val REWIND_3 = 1
    const val REWIND_5 = 2
    const val REWIND_SENTENCE = 3

    const val FONT_MONO = 0
    const val FONT_SANS = 1
    const val FONT_SERIF = 2

    const val KEYS_SENTENCE = 0
    const val KEYS_WPM = 1
    const val KEYS_PLAY = 2

    const val JUMP_SENTENCE = 0
    const val JUMP_WORDS = 1
    const val JUMP_PARAGRAPH = 2

    val WPM_STEPS = intArrayOf(10, 20, 25, 50)
    val ANCHORS = intArrayOf(30, 36, 42, 50)
    val AUTO_CLEAR = intArrayOf(0, 25, 50, 100, 200)
    val FONT_SIZE_LABELS = arrayOf("XS", "S", "M", "L", "XL", "XXL")

    fun modeLabel(mode: Int): String = when (mode) {
        MODE_CENTER -> "CENTER"
        MODE_BIONIC -> "BIONIC"
        MODE_CONTEXT -> "CONTEXT"
        else -> "ORP"
    }

    fun chunkLabel(chunkMode: Int): String = when (chunkMode) {
        2 -> "2W"
        3 -> "3W"
        4 -> "4W"
        CHUNK_PHRASE -> L10n.phrase()
        else -> "1W"
    }

    fun focalLabel(style: Int): String = when (style) {
        FOCAL_INVERT -> L10n.focalInvert()
        FOCAL_UNDERLINE -> L10n.focalUnderline()
        FOCAL_NONE -> L10n.focalNone()
        else -> L10n.focalBold()
    }

    fun pauseLabel(weight: Int): String = when (weight) {
        PAUSE_OFF -> L10n.pauseOff()
        PAUSE_MILD -> L10n.pauseMild()
        PAUSE_HEAVY -> L10n.pauseHeavy()
        else -> L10n.pauseNormal()
    }

    fun rewindLabel(mode: Int): String = when (mode) {
        REWIND_3 -> L10n.rewind3()
        REWIND_5 -> L10n.rewind5()
        REWIND_SENTENCE -> L10n.rewindSentence()
        else -> L10n.rewindOff()
    }

    fun fontLabel(family: Int): String = when (family) {
        FONT_SANS -> "SANS"
        FONT_SERIF -> "SERIF"
        else -> "MONO"
    }

    fun keysLabel(mode: Int): String = when (mode) {
        KEYS_WPM -> L10n.keysWpm()
        KEYS_PLAY -> L10n.keysPlay()
        else -> L10n.keysSentence()
    }

    fun jumpLabel(mode: Int): String = when (mode) {
        JUMP_WORDS -> L10n.jumpWords()
        JUMP_PARAGRAPH -> L10n.jumpParagraph()
        else -> L10n.jumpSentence()
    }

    fun cycle(current: Int, count: Int): Int = (current + 1).mod(count)

    fun cycleValue(current: Int, options: IntArray): Int {
        val idx = options.indexOf(current).let { if (it < 0) 0 else it }
        return options[(idx + 1) % options.size]
    }

    fun clampChunk(mode: Int): Int = when (mode) {
        2, 3, 4, CHUNK_PHRASE -> mode
        else -> 1
    }

    fun badge(mode: Int, chunkMode: Int): String =
        "${modeLabel(mode)}·${chunkLabel(chunkMode)}"
}
