package com.tempadrsvp.eink.cover

enum class CoverStyle {
    ORIGINAL,
    HALFTONE,
    DITHER,
    FS;

    fun label(): String = when (this) {
        ORIGINAL -> "ORIGINAL GRAYSCALE"
        HALFTONE -> "TVA HALFTONE"
        DITHER -> "TVA DITHER"
        FS -> "TVA FS"
    }

    companion object {
        /** Floyd-Steinberg with edge boost keeps faces and titles readable at shelf size. */
        val DEFAULT = FS

        fun parse(raw: String?): CoverStyle = when (raw?.uppercase()) {
            "ORIGINAL" -> ORIGINAL
            "HALFTONE" -> HALFTONE
            "DITHER" -> DITHER
            else -> FS
        }

        fun cycle(current: CoverStyle): CoverStyle = when (current) {
            ORIGINAL -> HALFTONE
            HALFTONE -> DITHER
            DITHER -> FS
            FS -> ORIGINAL
        }
    }
}

enum class CoverStamp { NEW, READING, FINISHED }
