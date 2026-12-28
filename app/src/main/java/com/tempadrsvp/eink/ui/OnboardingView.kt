package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.tempadrsvp.eink.i18n.L10n
import com.tempadrsvp.eink.persist.AppSettings
import com.tempadrsvp.eink.rsvp.RsvpOptions

class OnboardingView(private val context: Context) {

    interface Host {
        fun currentSettings(): AppSettings
        fun applySettings(settings: AppSettings)
        fun storageGranted(): Boolean
        fun onGrantStorage()
        fun onFinished()
        fun onBootComplete()
    }

    val root: LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        visibility = View.GONE
        setPadding(dp(10), dp(8), dp(10), dp(8))
    }

    private lateinit var host: Host
    private var palette: Palette = Palette.LIGHT
    private var step = 1
    private val boot = TvaBootAnimView(context)
    private val body = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val nav = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
    }

    init {
        root.addView(body, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(nav, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
    }

    fun bind(host: Host) {
        this.host = host
    }

    fun show(palette: Palette, reset: Boolean = root.visibility != View.VISIBLE) {
        this.palette = palette
        if (reset) step = 1
        root.visibility = View.VISIBLE
        root.setBackgroundColor(palette.bg)
        rebuild()
        if (reset && step == 1) boot.start()
    }

    fun hide() {
        boot.stop()
        root.visibility = View.GONE
    }

    fun refreshStorage() {
        if (root.visibility == View.VISIBLE && step == 2) rebuild()
    }

    fun rebuild() {
        if (!::host.isInitialized) return
        body.removeAllViews()
        nav.removeAllViews()
        root.setBackgroundColor(palette.bg)
        body.setBackgroundColor(palette.bg)
        val s = host.currentSettings()

        body.addView(label(L10n.onboardingStep(step), 12f, true).apply { gravity = Gravity.CENTER })
        when (step) {
            1 -> stepWelcome()
            2 -> stepStorage()
            3 -> stepFeatures()
            else -> stepSetup(s)
        }

        nav.addView(TerminalChrome.hairline(context, palette))
        val strip = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        strip.addView(navBtn("< ${L10n.back()}", inverted = false) {
            boot.stop()
            if (step > 1) {
                step--
                rebuild()
            }
        }, LinearLayout.LayoutParams(0, dp(36), 1f))
        strip.addView(TerminalChrome.vrule(context, palette))
        strip.addView(navBtn(L10n.skip(), inverted = false) { finish() }, LinearLayout.LayoutParams(0, dp(36), 1f))
        strip.addView(TerminalChrome.vrule(context, palette))
        if (step < 4) {
            strip.addView(navBtn("${L10n.next()} >", inverted = true) {
                boot.stop()
                step++
                rebuild()
            }, LinearLayout.LayoutParams(0, dp(36), 1.2f))
        } else {
            strip.addView(navBtn(L10n.enterArchive(), inverted = true) { finish() }, LinearLayout.LayoutParams(0, dp(36), 1.4f))
        }
        nav.orientation = LinearLayout.VERTICAL
        nav.addView(strip, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(36)))
    }

    private fun stepWelcome() {
        body.addView(BrandMarkView(context).apply {
            kind = MarkKind.MARK
            palette = this@OnboardingView.palette
            layoutParams = LinearLayout.LayoutParams(dp(64), dp(48)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dp(2)
                bottomMargin = dp(2)
            }
        })
        body.addView(label(L10n.orgFull(), 16f, true).apply { gravity = Gravity.CENTER })
        body.addView(label(L10n.welcomeBody(), 12f, false).apply { gravity = Gravity.CENTER })
        boot.palette = palette
        boot.listener = TvaBootAnimView.Listener { host.onBootComplete() }
        body.addView(boot, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(108)))
        val lang = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val langNow = host.currentSettings().language
        lang.addView(navBtn(L10n.english(), inverted = langNow != L10n.BM) {
            host.applySettings(host.currentSettings().copy(language = L10n.EN))
        })
        lang.addView(navBtn(L10n.bahasa(), inverted = langNow == L10n.BM) {
            host.applySettings(host.currentSettings().copy(language = L10n.BM))
        })
        body.addView(lang)
        body.addView(label(L10n.builtByFooter(), 11f, false).apply { gravity = Gravity.CENTER })
    }

    private fun stepStorage() {
        body.addView(label(L10n.storageStepTitle(), 16f, true).apply { gravity = Gravity.CENTER })
        body.addView(label(L10n.storageStepBody(), 12f, false).apply { gravity = Gravity.CENTER })
        val status = if (host.storageGranted()) L10n.granted() else L10n.required()
        body.addView(label("${L10n.status()}  $status", 14f, true).apply { gravity = Gravity.CENTER })
        body.addView(TerminalChrome.hairline(context, palette))
        body.addView(navBtn(L10n.grantStorage(), inverted = true) { host.onGrantStorage() }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(40))
        })
    }

    private fun stepFeatures() {
        body.addView(label(L10n.featuresTitle(), 16f, true).apply { gravity = Gravity.CENTER })
        body.addView(label("·  ${L10n.featureRsvp()}", 12f, false))
        body.addView(label("·  ${L10n.featureTimeline()}", 12f, false))
        body.addView(label("·  ${L10n.featureSim()}", 12f, false))
    }

    private fun stepSetup(s: AppSettings) {
        body.addView(label(L10n.setupTitle(), 16f, true).apply { gravity = Gravity.CENTER })
        body.addView(cycle(L10n.wpm(), s.wpm.toString()) {
            val next = when (s.wpm) {
                220 -> 260
                260 -> 300
                else -> 220
            }
            host.applySettings(s.copy(wpm = next))
        })
        body.addView(cycle(L10n.mode(), RsvpOptions.modeLabel(s.rsvpMode)) {
            host.applySettings(s.copy(rsvpMode = RsvpOptions.cycle(s.rsvpMode, 4)))
        })
        body.addView(cycle(L10n.theme(), if (s.darkMode) L10n.dark() else L10n.light()) {
            host.applySettings(s.copy(darkMode = !s.darkMode))
        })
    }

    private fun finish() {
        boot.stop()
        host.onFinished()
    }

    private fun cycle(name: String, value: String, onClick: () -> Unit): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }
        row.addView(label(name, 13f, false), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(navBtn(value, inverted = true, onClick))
        return row
    }

    private fun label(text: String, sp: Float, bold: Boolean): TextView {
        return TextView(context).apply {
            this.text = text
            typeface = if (bold) Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) else Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
            setTextColor(palette.fg)
            setBackgroundColor(palette.bg)
            setPadding(0, dp(3), 0, dp(3))
        }
    }

    private fun navBtn(text: String, inverted: Boolean, onClick: () -> Unit): TextView {
        return TerminalChrome.command(context, text, palette, inverted, 12f, onClick)
    }

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
}
