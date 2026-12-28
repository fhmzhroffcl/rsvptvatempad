package com.tempadrsvp.eink.ui

import android.graphics.Color

data class Palette(
    val bg: Int,
    val fg: Int,
    val muted: Int
) {
    companion object {
        val LIGHT = Palette(Color.WHITE, Color.BLACK, Color.BLACK)
        val DARK = Palette(Color.BLACK, Color.WHITE, Color.WHITE)

        fun of(dark: Boolean): Palette = if (dark) DARK else LIGHT
    }
}
