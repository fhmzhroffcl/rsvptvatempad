package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.tempadrsvp.eink.i18n.L10n

class ImportModalView(private val context: Context) {

    interface Host {
        fun onBrowseFolders()
        fun onPasteText()
        fun onCloseImport()
    }

    val root: LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        visibility = View.GONE
        setPadding(dp(18), dp(16), dp(18), dp(16))
    }

    private lateinit var host: Host
    private var palette: Palette = Palette.LIGHT

    fun bind(host: Host) {
        this.host = host
    }

    fun show(palette: Palette) {
        this.palette = palette
        root.visibility = View.VISIBLE
        rebuild()
    }

    fun hide() {
        root.visibility = View.GONE
    }

    fun rebuild() {
        if (!::host.isInitialized) return
        root.removeAllViews()
        root.setBackgroundColor(palette.bg)
        root.addView(label(L10n.importLabel(), 18f, true))
        root.addView(TerminalChrome.hairline(context, palette))
        root.addView(row(L10n.browseFolders(), inverted = true) { host.onBrowseFolders() })
        root.addView(TerminalChrome.hairline(context, palette))
        root.addView(row(L10n.pasteText(), inverted = false) { host.onPasteText() })
        root.addView(TerminalChrome.hairline(context, palette))
        root.addView(row(L10n.close(), inverted = false) { host.onCloseImport() })
        root.addView(TerminalChrome.hairline(context, palette))
    }

    private fun label(text: String, sp: Float, bold: Boolean): TextView {
        return TextView(context).apply {
            this.text = text
            gravity = Gravity.CENTER
            typeface = if (bold) Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) else Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
            setTextColor(palette.fg)
            setPadding(0, dp(8), 0, dp(10))
        }
    }

    private fun row(text: String, inverted: Boolean, onClick: () -> Unit): TextView {
        return TerminalChrome.command(context, text, palette, inverted, 14f, onClick).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44))
        }
    }

    private fun dp(v: Int): Int = TerminalChrome.dp(context, v)
}
