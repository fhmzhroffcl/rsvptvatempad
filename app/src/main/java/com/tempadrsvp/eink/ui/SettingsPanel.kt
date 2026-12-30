package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.tempadrsvp.eink.i18n.L10n
import com.tempadrsvp.eink.persist.AppSettings
import com.tempadrsvp.eink.rsvp.RsvpOptions
import com.tempadrsvp.eink.rsvp.Timing

/**
 * Scrollable monochrome TVA settings terminal. Each row cycles instantly.
 */
class SettingsPanel(private val context: Context) {

    interface Host {
        fun currentSettings(): AppSettings
        fun applySettings(settings: AppSettings)
        fun booksFolderLabel(): String
        fun onGrantStorage()
        fun onCloseSettings()
        fun onRunOnboarding()
        fun onToggleLanguage()
        fun onRegenerateCovers()
        fun onExportCovers()
    }

    val root: LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        visibility = View.GONE
        setPadding(dp(8), dp(6), dp(8), dp(6))
    }

    private val hatch = HalftoneView(context)
    private val scroll = ScrollView(context).apply {
        overScrollMode = View.OVER_SCROLL_NEVER
        isVerticalScrollBarEnabled = false
    }
    private val list = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(6), dp(4), dp(6), dp(8))
    }
    private lateinit var host: Host
    private var palette: Palette = Palette.LIGHT

    init {
        scroll.addView(
            list,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        root.addView(hatch, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(8)))
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        )
    }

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
        list.removeAllViews()
        val s = host.currentSettings()
        root.setBackgroundColor(palette.bg)
        list.setBackgroundColor(palette.bg)
        hatch.palette = palette

        header(L10n.settingsTitle())
        section("// ${L10n.language()}")
        cycle(L10n.language(), if (s.language == "bm") L10n.bahasa() else L10n.english()) {
            host.onToggleLanguage()
        }

        section("// ${L10n.rsvpMode()}")
        cycle(L10n.mode(), RsvpOptions.modeLabel(s.rsvpMode)) {
            host.applySettings(s.copy(rsvpMode = RsvpOptions.cycle(s.rsvpMode, 4)))
        }
        cycle(L10n.chunk(), RsvpOptions.chunkLabel(s.chunkMode)) {
            val next = when (s.chunkMode) {
                1 -> 2
                2 -> 3
                3 -> 4
                4 -> RsvpOptions.CHUNK_PHRASE
                else -> 1
            }
            host.applySettings(s.copy(chunkMode = next, chunkSize = next))
        }
        cycle(L10n.focal(), RsvpOptions.focalLabel(s.focalStyle)) {
            host.applySettings(s.copy(focalStyle = RsvpOptions.cycle(s.focalStyle, 4)))
        }
        cycle(L10n.anchor(), "${s.anchorPct}%") {
            host.applySettings(s.copy(anchorPct = RsvpOptions.cycleValue(s.anchorPct, RsvpOptions.ANCHORS)))
        }

        section("// ${L10n.pacing()}")
        wpmRow(s)
        cycle(L10n.wpmStep(), s.wpmStep.toString()) {
            host.applySettings(s.copy(wpmStep = RsvpOptions.cycleValue(s.wpmStep, RsvpOptions.WPM_STEPS)))
        }
        cycle(L10n.pauseWeight(), RsvpOptions.pauseLabel(s.pauseWeight)) {
            host.applySettings(s.copy(pauseWeight = RsvpOptions.cycle(s.pauseWeight, 4)))
        }
        cycle(L10n.warmup(), if (s.warmupRamp) L10n.on() else L10n.off()) {
            host.applySettings(s.copy(warmupRamp = !s.warmupRamp))
        }
        cycle(L10n.rewind(), RsvpOptions.rewindLabel(s.rewindOnResume)) {
            host.applySettings(s.copy(rewindOnResume = RsvpOptions.cycle(s.rewindOnResume, 4)))
        }

        section("// ${L10n.display()}")
        cycle(L10n.font(), RsvpOptions.fontLabel(s.fontFamily)) {
            host.applySettings(s.copy(fontFamily = RsvpOptions.cycle(s.fontFamily, 3)))
        }
        cycle(L10n.fontSize() + "  -", RsvpOptions.FONT_SIZE_LABELS[s.fontStep.coerceIn(0, 5)]) {
            host.applySettings(s.copy(fontStep = (s.fontStep - 1).coerceAtLeast(0)))
        }
        cycle(L10n.fontSize() + "  +", RsvpOptions.FONT_SIZE_LABELS[s.fontStep.coerceIn(0, 5)]) {
            host.applySettings(s.copy(fontStep = (s.fontStep + 1).coerceAtMost(5)))
        }
        cycle(L10n.t("REDUCED MOTION", "GERAKAN DIKURANGKAN"), if (s.reducedMotion) L10n.on() else L10n.off()) {
            host.applySettings(s.copy(reducedMotion = !s.reducedMotion))
        }
        cycle(L10n.t("KEY DEBUG", "NYAHTANDA KEKUNCI"), if (s.keyDebug) L10n.on() else L10n.off()) {
            host.applySettings(s.copy(keyDebug = !s.keyDebug))
        }
        cycle(L10n.t("INCURSION FREQUENCY", "KEKERAPAN INKURSI"), s.incursionFreq) {
            val next = when (s.incursionFreq) {
                "OFF" -> "CALM"
                "CALM" -> "NORMAL"
                "NORMAL" -> "CHAOS"
                else -> "OFF"
            }
            host.applySettings(s.copy(incursionFreq = next))
        }
        cycle(L10n.t("COVER STYLE", "GAYA KULIT"), com.tempadrsvp.eink.cover.CoverStyle.parse(s.coverStyle).label()) {
            val next = com.tempadrsvp.eink.cover.CoverStyle.cycle(
                com.tempadrsvp.eink.cover.CoverStyle.parse(s.coverStyle)
            )
            host.applySettings(s.copy(coverStyle = next.name))
        }
        action(L10n.t("REGENERATE COVERS", "JANA SEMULA KULIT"), inverted = true) { host.onRegenerateCovers() }
        action(L10n.t("EXPORT COVERS", "EKSPORT KULIT"), inverted = true) { host.onExportCovers() }
        cycle(L10n.autoClear(), if (s.autoClearEvery == 0) L10n.off() else "${s.autoClearEvery}W") {
            host.applySettings(s.copy(autoClearEvery = RsvpOptions.cycleValue(s.autoClearEvery, RsvpOptions.AUTO_CLEAR)))
        }
        cycle(L10n.fastEpd(), if (s.rockchipFastEpd) L10n.on() else L10n.off()) {
            host.applySettings(s.copy(rockchipFastEpd = !s.rockchipFastEpd))
        }
        cycle(L10n.theme(), if (s.darkMode) L10n.dark() else L10n.light()) {
            host.applySettings(s.copy(darkMode = !s.darkMode))
        }

        section("// ${L10n.sectionKeys()}")
        cycle(L10n.keys(), RsvpOptions.keysLabel(s.volKeyMode)) {
            host.applySettings(s.copy(volKeyMode = RsvpOptions.cycle(s.volKeyMode, 3)))
        }
        cycle(L10n.jump(), RsvpOptions.jumpLabel(s.jumpSize)) {
            host.applySettings(s.copy(jumpSize = RsvpOptions.cycle(s.jumpSize, 3)))
        }

        section("// ${L10n.device()}")
        label("${L10n.books()}  ${host.booksFolderLabel()}")
        action(L10n.grantStorage(), inverted = true) { host.onGrantStorage() }
        action(L10n.runOnboarding(), inverted = true) { host.onRunOnboarding() }

        section("// ${L10n.about()}")
        list.addView(BrandMarkView(context).apply {
            kind = MarkKind.LOCKUP
            palette = this@SettingsPanel.palette
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(88)
            ).apply {
                topMargin = dp(8)
                bottomMargin = dp(8)
            }
        })
        label(L10n.versionLabel())
        label(L10n.builtBy())
        label(L10n.hardware())
        label(L10n.repo())
        label(L10n.credits())
        action(L10n.close(), inverted = false) { host.onCloseSettings() }
    }

    private fun header(text: String) {
        list.addView(textView(text, 15f, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(6))
        })
    }

    private fun section(text: String) {
        list.addView(textView(text, 12f, true).apply {
            setPadding(0, dp(10), 0, dp(2))
        })
    }

    private fun label(text: String) {
        list.addView(textView(text, 12f, false).apply {
            setPadding(0, dp(3), 0, dp(3))
        })
    }

    private fun cycle(name: String, value: String, onClick: () -> Unit) {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(3), 0, dp(3))
        }
        val title = textView(name, 12f, false)
        row.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(button(value, onClick, inverted = true))
        list.addView(row)
        list.addView(TerminalChrome.hairline(context, palette))
    }

    private fun wpmRow(s: AppSettings) {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(textView(L10n.wpm(), 12f, false), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(button("−", {
            host.applySettings(s.copy(wpm = Timing.clampWpm(s.wpm - s.wpmStep)))
        }, inverted = true))
        row.addView(textView(" ${s.wpm} ", 13f, true))
        row.addView(button("+", {
            host.applySettings(s.copy(wpm = Timing.clampWpm(s.wpm + s.wpmStep)))
        }, inverted = true))
        list.addView(row)
        list.addView(TerminalChrome.hairline(context, palette))
    }

    private fun action(label: String, inverted: Boolean, onClick: () -> Unit) {
        list.addView(TerminalChrome.hairline(context, palette))
        list.addView(button(label, onClick, inverted).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(36)
            )
        })
    }

    private fun textView(text: String, sp: Float, bold: Boolean): TextView {
        return TextView(context).apply {
            this.text = text
            typeface = if (bold) Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) else Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
            setTextColor(palette.fg)
            setBackgroundColor(palette.bg)
        }
    }

    private fun button(label: String, onClick: () -> Unit, inverted: Boolean = false): TextView {
        return TerminalChrome.command(context, label, palette, inverted, 12f) {
            onClick()
            rebuild()
        }
    }

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
}
