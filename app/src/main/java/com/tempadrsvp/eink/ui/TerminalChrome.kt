package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/** Borderless TemPad commands: hairlines and inverted highlights, no boxed buttons. */
object TerminalChrome {
    fun command(
        context: Context,
        text: String,
        palette: Palette,
        inverted: Boolean = false,
        sp: Float = 12f,
        onClick: (() -> Unit)? = null
    ): TextView {
        return TextView(context).apply {
            this.text = text
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
            isAllCaps = true
            includeFontPadding = false
            setTextColor(if (inverted) palette.bg else palette.fg)
            setBackgroundColor(if (inverted) palette.fg else palette.bg)
            val pad = dp(context, 8)
            setPadding(pad, dp(context, 6), pad, dp(context, 6))
            if (onClick != null) setOnClickListener { onClick() }
        }
    }

    fun hairline(context: Context, palette: Palette): View {
        return View(context).apply {
            setBackgroundColor(palette.fg)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(context, 1).coerceAtLeast(1)
            )
        }
    }

    fun vrule(context: Context, palette: Palette): View {
        return View(context).apply {
            setBackgroundColor(palette.fg)
            layoutParams = LinearLayout.LayoutParams(dp(context, 1).coerceAtLeast(1), LinearLayout.LayoutParams.MATCH_PARENT)
        }
    }

    fun dp(context: Context, v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
}
