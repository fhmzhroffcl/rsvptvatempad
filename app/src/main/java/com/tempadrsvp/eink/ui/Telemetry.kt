package com.tempadrsvp.eink.ui

object Telemetry {
    private val MORSE = mapOf(
        'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".",
        'F' to "..-.", 'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---",
        'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.", 'O' to "---",
        'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-",
        'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--",
        'Z' to "--..", '0' to "-----", '1' to ".----", '2' to "..---",
        '3' to "...--", '4' to "....-", '5' to ".....", '6' to "-....",
        '7' to "--...", '8' to "---..", '9' to "----."
    )

    fun morse(text: String): String =
        text.uppercase().mapNotNull { ch ->
            when {
                ch == ' ' -> "/"
                else -> MORSE[ch]
            }
        }.joinToString(" ")

    fun binaryTag(value: Int, bits: Int = 8): String {
        val v = value and ((1 shl bits) - 1)
        return v.toString(2).padStart(bits, '0')
    }

    fun statusLine(playing: Boolean, wpm: Int, wordIndex: Int, dark: Boolean): String {
        val state = if (playing) com.tempadrsvp.eink.i18n.L10n.play() else com.tempadrsvp.eink.i18n.L10n.hold()
        val mode = if (dark) "INV" else "LIT"
        val morse = morse(if (playing) "PLAY" else "HOLD")
        val bin = binaryTag(wordIndex % 256, 8)
        return "TEMPAD // RSVP-04  $state  $morse  $bin  ${wpm}WPM  $mode  800x480 E-INK"
    }
}
