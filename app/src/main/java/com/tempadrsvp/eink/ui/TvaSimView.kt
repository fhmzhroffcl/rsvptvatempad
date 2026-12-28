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
import com.tempadrsvp.eink.tva.ObGuidebook
import com.tempadrsvp.eink.tva.TvaSimState

class TvaSimView(private val context: Context) {

    interface Host {
        fun onCloseSim()
        fun onOpenGuidebookRsvp()
        fun onSimChanged()
    }

    val root: LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        visibility = View.GONE
        setPadding(dp(8), dp(4), dp(8), dp(4))
    }

    val state = TvaSimState()
    private lateinit var host: Host
    private var palette: Palette = Palette.LIGHT
    private var guidebook = false
    private var guideIndex = 0
    private val header = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val tabRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
    private val content = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val timeline = SacredTimelineView(context).apply { compact = true }
    private val actions = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val actionRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
    }

    init {
        header.addView(tabRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(34)))
        root.addView(header)
        root.addView(content, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(timeline)
        actions.addView(actionRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(40)))
        root.addView(actions)
    }

    fun bind(host: Host) {
        this.host = host
    }

    fun show(palette: Palette) {
        this.palette = palette
        guidebook = false
        root.visibility = View.VISIBLE
        rebuild()
    }

    fun hide() {
        root.visibility = View.GONE
    }

    fun rebuild() {
        if (!::host.isInitialized) return
        root.setBackgroundColor(palette.bg)
        header.removeAllViews()
        tabRow.removeAllViews()
        content.removeAllViews()
        actions.removeAllViews()
        actionRow.removeAllViews()
        tabRow.addView(tab(L10n.simTab(), !guidebook) {
            guidebook = false
            rebuild()
        }, weight())
        tabRow.addView(tab(L10n.guidebookTab(), guidebook) {
            guidebook = true
            rebuild()
        }, weight())
        tabRow.addView(tab(L10n.archive(), false) { host.onCloseSim() }, weight())
        header.addView(tabRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(34)))
        header.addView(TerminalChrome.hairline(context, palette))
        timeline.palette = palette
        actions.addView(TerminalChrome.hairline(context, palette))
        actions.addView(actionRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(40)))
        if (guidebook) drawGuide() else drawSim()
    }

    private fun drawSim() {
        val branch = state.selected()
        val tel = state.telemetry(branch)
        val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        state.branches.forEachIndexed { i, item ->
            val selected = i == state.selectedIndex
            val status = when {
                state.isPruned(item.id) -> L10n.pruned()
                item.sacred -> L10n.t("SACRED", "SUCI")
                else -> L10n.t("ACTIVE", "AKTIF")
            }
            list.addView(universeRow(item.name(), status, selected) {
                state.select(i)
                rebuild()
                host.onSimChanged()
            })
            if (!selected) list.addView(TerminalChrome.hairline(context, palette))
        }
        val scroll = ScrollView(context).apply {
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            addView(list)
        }
        val info = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, 0, 0)
        }
        info.addView(tv(branch.name(), 13f, true))
        info.addView(tv("${L10n.universeId()}  ${tel.universeId}", 11f, false))
        info.addView(tv("${L10n.nexusEvent()}  ${tel.nexusEvent}", 11f, false))
        info.addView(tv("${L10n.varianceEnergy()}  ${tel.varianceEnergy}", 11f, false))
        info.addView(tv("${L10n.coordinates()}  ${tel.coordinates}", 11f, false))
        info.addView(tv("${L10n.telemetry()}  ${tel.morse}", 10f, false))
        info.addView(tv(tel.binary + "  " + tel.status, 11f, true))
        if (state.lastEvent.isNotBlank()) info.addView(tv(state.lastEvent, 12f, true))
        val split = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        split.addView(scroll, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.15f))
        split.addView(TerminalChrome.vrule(context, palette))
        split.addView(info, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        row.addView(split, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT))
        content.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT))

        val pages = state.timelineActivePages()
        val page = state.timelineCurrentPage().coerceAtMost(pages)
        timeline.bind(
            wordIndex = (page - 1).coerceAtLeast(0),
            wordCount = pages.coerceAtLeast(1),
            chapterStarts = intArrayOf(0),
            etaLabel = L10n.org(),
            chapterLabel = branch.universeId,
            status = L10n.sacredTimeline(),
            pageLabel = L10n.pruneLabel(page, pages, (pages - page).coerceAtLeast(0)),
            percentLabel = tel.status,
            currentPage = page,
            pageCount = pages
        )
        timeline.visibility = View.VISIBLE
        command(L10n.prune(), inverted = true) {
            state.pruneSelected()
            rebuild()
            host.onSimChanged()
        }
        command(L10n.timeDoor(), inverted = false) {
            state.timeDoor()
            rebuild()
            host.onSimChanged()
        }
        command(L10n.archive(), inverted = false) { host.onCloseSim() }
    }

    private fun drawGuide() {
        timeline.visibility = View.GONE
        val entry = ObGuidebook.entries[guideIndex.coerceIn(0, ObGuidebook.entries.lastIndex)]
        content.addView(tv(L10n.guidebook(), 14f, true).apply { gravity = Gravity.CENTER })
        content.addView(tv(entry.title(), 13f, true))
        content.addView(tv(entry.body(), 12f, false))
        command("< ${L10n.prev()}", inverted = false) {
            guideIndex = (guideIndex - 1).coerceAtLeast(0)
            rebuild()
        }
        command("${L10n.next()} >", inverted = false) {
            guideIndex = (guideIndex + 1).coerceAtMost(ObGuidebook.entries.lastIndex)
            rebuild()
        }
        command(L10n.openInRsvp(), inverted = true) { host.onOpenGuidebookRsvp() }
    }

    private fun command(label: String, inverted: Boolean, onClick: () -> Unit) {
        if (actionRow.childCount > 0) actionRow.addView(TerminalChrome.vrule(context, palette))
        actionRow.addView(
            TerminalChrome.command(context, label, palette, inverted, 12f, onClick),
            weight()
        )
    }

    private fun universeRow(name: String, status: String, selected: Boolean, onClick: () -> Unit): LinearLayout {
        val ink = if (selected) palette.bg else palette.fg
        val paper = if (selected) palette.fg else palette.bg
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(paper)
            setPadding(dp(8), 0, dp(8), 0)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(30))
            setOnClickListener { onClick() }
        }
        row.addView(cell(name, 12f, true, ink, paper), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(cell(status, 10f, false, ink, paper))
        return row
    }

    private fun tab(label: String, active: Boolean, onClick: () -> Unit): TextView {
        return TerminalChrome.command(context, label, palette, active, 12f, onClick)
    }

    private fun cell(text: String, sp: Float, bold: Boolean, ink: Int, paper: Int): TextView {
        return TextView(context).apply {
            this.text = text
            typeface = if (bold) Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) else Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
            setTextColor(ink)
            setBackgroundColor(paper)
            gravity = Gravity.CENTER_VERTICAL
        }
    }

    private fun tv(text: String, sp: Float, bold: Boolean): TextView {
        return TextView(context).apply {
            this.text = text
            typeface = if (bold) Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) else Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
            setTextColor(palette.fg)
            setBackgroundColor(palette.bg)
            setPadding(0, dp(2), 0, dp(2))
        }
    }

    private fun weight(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)

    private fun dp(v: Int): Int = TerminalChrome.dp(context, v)
}
