package com.tempadrsvp.eink.parse

import com.tempadrsvp.eink.rsvp.ChapterText

object SampleText {
    const val ID = "builtin:sample"
    const val TITLE = "TVA FIELD BRIEFING"

    val document: BookDocument = BookDocument(
        id = ID,
        title = TITLE,
        sourceType = SourceType.SAMPLE,
        chapters = listOf(
            ChapterText(
                title = "01  STANDBY",
                text = """
                    TEMPAD RSVP is a portable reader for the Time Variance Authority field kit.
                    Words arrive one at a time, locked to a single focal letter, so the eye stays still while the text moves.
                    This briefing is stored on the device. No network is required.
                """.trimIndent()
            ),
            ChapterText(
                title = "02  SACRED TIMELINE",
                text = """
                    The Sacred Timeline is the record of every approved event.
                    A branch is a deviation. A reset returns the line to its intended course.
                    Analysts read case files at speed, then pause to inspect the surrounding sentence.
                    Keep your place. The archive remembers the last word you cleared.
                """.trimIndent()
            ),
            ChapterText(
                title = "03  FIELD USE",
                text = """
                    Open a TXT, EPUB, or PDF from local storage, or paste a short passage from the clipboard.
                    Tap the center viewport to play or pause. Tap the left or right zone to jump by sentence.
                    Use CLR when the e-ink panel ghosts. Adjust WPM until the cadence feels exact.
                    End of briefing. Resume whenever you are ready.
                """.trimIndent()
            )
        )
    )
}
