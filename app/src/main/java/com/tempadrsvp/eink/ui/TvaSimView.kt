package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import com.tempadrsvp.eink.i18n.L10n
import com.tempadrsvp.eink.parse.BookDocument
import com.tempadrsvp.eink.tva.AlertLevel
import com.tempadrsvp.eink.tva.CaseFiles
import com.tempadrsvp.eink.tva.DoorPhase
import com.tempadrsvp.eink.tva.EarthFilter
import com.tempadrsvp.eink.tva.EarthRecord
import com.tempadrsvp.eink.tva.IncursionFreq
import com.tempadrsvp.eink.tva.TimeDoorLayout
import com.tempadrsvp.eink.tva.TvaScreen
import com.tempadrsvp.eink.tva.TvaSimState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * 1-bit TVA TemPad monitor. Filters, case files, chronomonitor, and Time Door
 * share one canvas so taps are not dropped by a parent overlay.
 */
class TvaSimView(private val context: Context) {

    interface Host {
        fun onCloseSim()
        fun onOpenGuidebookRsvp()
        fun onOpenCaseRsvp(document: BookDocument)
        fun onSimChanged()
    }

    val root: FrameLayout = FrameLayout(context).apply { visibility = View.GONE }
    val state = TvaSimState()
    private lateinit var host: Host
    private var palette: Palette = Palette.LIGHT
    private val canvasView = MonitorView(context)
    private val handler = Handler(Looper.getMainLooper())
    private var openedAt = 0L
    private var progress = 0
    private var alertLit = false
    private var visible = false
    var incursionFreq: IncursionFreq = IncursionFreq.CALM

    private val tick = object : Runnable {
        override fun run() {
            if (!visible) return
            if (state.screen == TvaScreen.SEARCH || state.screen == TvaScreen.DOWNLOAD) {
                progress = (progress + 1).coerceAtMost(8)
                if (progress >= 8) {
                    state.open(if (state.screen == TvaScreen.DOWNLOAD) TvaScreen.GUIDE else TvaScreen.MONITOR)
                    progress = 0
                }
            }
            state.scheduler.freq = incursionFreq
            state.tickMotion(incursionFreq)
            val level = state.scheduler.tick(
                now = System.currentTimeMillis(),
                tvaOpen = visible,
                screen = state.screen,
                selecting = state.selecting,
                varianceCrossed = state.chronoUnits >= TvaSimState.REDLINE
            )
            if (state.alertLevel != AlertLevel.BANNER || level != AlertLevel.NONE) {
                if (level != AlertLevel.NONE) state.applyAlert(level)
            }
            if (state.alertShowing) alertLit = !alertLit
            canvasView.invalidate()
            if (!state.reducedMotion) state.rotate(1)
            state.selecting = false
            handler.postDelayed(this, if (state.reducedMotion) 700L else 160L)
        }
    }

    init {
        canvasView.isClickable = true
        canvasView.isFocusable = true
        root.addView(
            canvasView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
    }

    fun bind(host: Host) {
        this.host = host
    }

    fun show(palette: Palette) {
        this.palette = palette
        canvasView.palette = palette
        root.visibility = View.VISIBLE
        if (!visible) {
            visible = true
            state.open(TvaScreen.SEARCH)
            progress = 0
            openedAt = System.currentTimeMillis()
            state.scheduler.freq = incursionFreq
            state.scheduler.onOpen(openedAt)
            state.resetChrono()
            handler.removeCallbacks(tick)
            handler.post(tick)
        }
        canvasView.invalidate()
    }

    fun hide() {
        visible = false
        handler.removeCallbacks(tick)
        state.scheduler.onClose()
        root.visibility = View.GONE
    }

    /** Stop the monitor clock while the activity is paused. TVA state stays open. */
    fun pauseTicks() {
        handler.removeCallbacks(tick)
    }

    fun resumeTicks() {
        if (!visible) return
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    fun rebuild() {
        canvasView.palette = palette
        canvasView.invalidate()
    }

    fun monitor(): View = canvasView

    fun handleKey(up: Boolean) {
        if (state.alertShowing) {
            if (up) {
                state.dismissAlert()
            } else {
                state.openIncursion()
            }
            changed()
            return
        }
        when (state.screen) {
            TvaScreen.GUIDE -> state.stepGuide(if (up) -1 else 1)
            TvaScreen.INCURSION -> if (up) state.backFromCollision()
            TvaScreen.DETAIL -> state.stepEarth(if (up) -1 else 1)
            TvaScreen.MONITOR -> state.cycleFilter(if (up) -1 else 1)
            TvaScreen.TIMELINE, TvaScreen.ARCHIVE, TvaScreen.LINEUP, TvaScreen.IDENTITY, TvaScreen.CHRONO ->
                state.stepEarth(if (up) -1 else 1)
            else -> {}
        }
        changed()
    }

    fun handleConfirm() {
        if (state.alertShowing) {
            state.openIncursion()
        } else if (state.screen == TvaScreen.ARCHIVE) {
            state.openDetail()
        } else if (state.screen == TvaScreen.DETAIL) {
            openCaseRsvp()
        } else if (state.screen == TvaScreen.INCURSION) {
            state.backFromCollision()
        } else if (state.screen == TvaScreen.TIMELINE) {
            state.travelSelected()
        } else if (state.screen == TvaScreen.CHRONO && state.pruneNow) {
            state.pruneSelected()
        } else if (state.screen == TvaScreen.LINEUP || state.screen == TvaScreen.MONITOR) {
            state.openDetail()
        }
        changed()
    }

    fun handleBack(): Boolean {
        if (state.screen == TvaScreen.INCURSION) {
            state.backFromCollision()
            changed()
            return true
        }
        if (state.screen == TvaScreen.DETAIL) {
            state.openArchive()
            changed()
            return true
        }
        if (state.alertShowing) {
            state.dismissAlert()
            changed()
            return true
        }
        if (state.screen == TvaScreen.TIMELINE || state.screen == TvaScreen.CHRONO ||
            state.screen == TvaScreen.LINEUP || state.screen == TvaScreen.IDENTITY ||
            state.screen == TvaScreen.GUIDE || state.screen == TvaScreen.ARCHIVE
        ) {
            state.open(TvaScreen.MONITOR)
            changed()
            return true
        }
        return false
    }

    fun cycleFilter() {
        state.cycleFilter()
        changed()
    }

    private fun openCaseRsvp() {
        if (::host.isInitialized) host.onOpenCaseRsvp(CaseFiles.document(state.selected()))
    }

    private fun openArchiveRsvp() {
        val files = if (state.filter == EarthFilter.PRUNED) state.pruned() else state.earths
        if (::host.isInitialized) host.onOpenCaseRsvp(CaseFiles.archiveDocument(files))
    }

    private fun changed() {
        canvasView.invalidate()
        if (::host.isInitialized) host.onSimChanged()
        if (state.exitRequested && ::host.isInitialized) {
            state.open(TvaScreen.MONITOR)
            host.onCloseSim()
        }
    }

    private inner class MonitorView(context: Context) : View(context) {
        var palette: Palette = Palette.LIGHT
        private val paint = Paint().apply {
            typeface = Typeface.MONOSPACE
            isAntiAlias = false
        }
        private var downX = 0f
        private var downY = 0f
        private var downAt = 0L

        override fun onDraw(canvas: Canvas) {
            val fg = palette.fg
            val bg = palette.bg
            canvas.drawColor(bg)
            drawGrid(canvas, fg)
            paint.color = fg
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            canvas.drawRect(6f, 6f, width - 6f, height - 6f, paint)
            paint.style = Paint.Style.FILL
            drawTop(canvas, fg, bg)
            drawFilters(canvas, fg, bg)
            drawStrip(canvas, fg, bg)
            when (state.screen) {
                TvaScreen.SEARCH -> drawProgress(canvas, L10n.searching(), fg, bg)
                TvaScreen.DOWNLOAD -> drawProgress(canvas, L10n.downloading(), fg, bg)
                TvaScreen.MONITOR -> drawMonitor(canvas, fg, bg)
                TvaScreen.LINEUP -> drawLineup(canvas, fg, bg)
                TvaScreen.ARCHIVE -> drawArchive(canvas, fg, bg)
                TvaScreen.INCURSION -> drawIncursion(canvas, fg, bg)
                TvaScreen.TIMELINE -> drawTimeline(canvas, fg, bg)
                TvaScreen.GUIDE -> drawGuide(canvas, fg, bg)
                TvaScreen.IDENTITY -> drawIdentity(canvas, fg, bg)
                TvaScreen.CHRONO -> drawChrono(canvas, fg, bg)
                TvaScreen.DETAIL -> drawDetail(canvas, fg, bg)
            }
            if (state.alertLevel == AlertLevel.BANNER && state.alertShowing &&
                state.screen != TvaScreen.INCURSION
            ) {
                drawAlert(canvas, fg, bg)
            }
            if (state.alertLevel == AlertLevel.BADGE && state.alertShowing) drawBadge(canvas, fg, bg)
            drawBottom(canvas, fg, bg)
            drawFooter(canvas, fg)
        }

        private fun drawGrid(canvas: Canvas, fg: Int) {
            paint.color = fg
            paint.strokeWidth = 1f
            var x = 18f
            while (x < width - 12f) {
                var y = 18f
                while (y < height - 12f) {
                    canvas.drawPoint(x, y, paint)
                    y += 12f
                }
                x += 12f
            }
        }

        private fun drawTop(canvas: Canvas, fg: Int, bg: Int) {
            val tabs = listOf(L10n.simTab(), L10n.guidebookTab(), L10n.archive())
            val slot = (width - 56f) / 3f
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 15f
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            tabs.forEachIndexed { i, label ->
                val left = 48f + i * slot
                val active = (i == 0 && state.screen != TvaScreen.GUIDE && state.screen != TvaScreen.ARCHIVE && state.screen != TvaScreen.DETAIL) ||
                    (i == 1 && state.screen == TvaScreen.GUIDE) ||
                    (i == 2 && (state.screen == TvaScreen.ARCHIVE || state.screen == TvaScreen.DETAIL))
                if (active) {
                    paint.color = fg
                    canvas.drawRect(left, 10f, left + slot - 4f, 32f, paint)
                    paint.color = bg
                } else {
                    paint.color = fg
                }
                canvas.drawText(label, left + slot / 2f, 26f, paint)
            }
            paint.textAlign = Paint.Align.LEFT
            paint.color = fg
            canvas.drawLine(10f, 36f, width - 10f, 36f, paint)
        }

        private fun drawFilters(canvas: Canvas, fg: Int, bg: Int) {
            if (state.screen == TvaScreen.SEARCH || state.screen == TvaScreen.DOWNLOAD) return
            val labels = listOf(EarthFilter.MCU, EarthFilter.COMICS, EarthFilter.PRUNED)
            paint.textSize = 14f
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textAlign = Paint.Align.CENTER
            labels.forEachIndexed { i, filter ->
                val left = FILTER_LEFT + i * FILTER_SLOT
                val right = left + FILTER_SLOT - 6f
                val active = state.filter == filter
                val text = filter.name
                if (active) {
                    paint.color = fg
                    canvas.drawRect(left, FILTER_TOP, right, FILTER_BOTTOM, paint)
                    paint.color = bg
                } else {
                    paint.color = fg
                    paint.style = Paint.Style.STROKE
                    canvas.drawRect(left, FILTER_TOP, right, FILTER_BOTTOM, paint)
                    paint.style = Paint.Style.FILL
                }
                canvas.drawText(text, (left + right) / 2f, FILTER_TOP + 15f, paint)
            }
            paint.textAlign = Paint.Align.LEFT
            paint.color = fg
        }

        private fun drawStrip(canvas: Canvas, fg: Int, bg: Int) {
            paint.color = fg
            paint.style = Paint.Style.STROKE
            canvas.drawRect(10f, 62f, 40f, height - 52f, paint)
            paint.style = Paint.Style.FILL
            val icons = listOf("MON", "ERN", "ID", "CHR", "LIN")
            icons.forEachIndexed { i, label ->
                val top = STRIP_TOP + i * STRIP_SLOT
                paint.textAlign = Paint.Align.CENTER
                paint.textSize = 14f
                paint.color = fg
                canvas.drawText(label, 25f, top + 26f, paint)
                paint.style = Paint.Style.STROKE
                canvas.drawRect(14f, top, 36f, top + 34f, paint)
                paint.style = Paint.Style.FILL
            }
            paint.textAlign = Paint.Align.LEFT
        }

        private fun drawMonitor(canvas: Canvas, fg: Int, bg: Int) {
            val earth = state.selected()
            paint.color = fg
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 16f
            canvas.drawText(L10n.selectProgram(), 52f, 78f, paint)
            paint.typeface = Typeface.MONOSPACE
            paint.textSize = 14f
            val programs = listOf(
                L10n.t("1  EARTH MONITOR", "1  MONITOR BUMI"),
                L10n.t("2  CONFIRM IDENTITY", "2  SAHKAN IDENTITI"),
                L10n.t("3  CHRONOMONITOR", "3  KRONOMONITOR"),
                L10n.t("4  EARTH LINEUP", "4  BARISAN BUMI"),
                L10n.t("5  GUIDEBOOK", "5  BUKU PANDUAN")
            )
            programs.forEachIndexed { i, label ->
                canvas.drawText(label, 52f, 96f + i * 16f, paint)
            }
            val list = state.earths
            val start = (state.selectedIndex - 1).coerceIn(0, (list.size - 4).coerceAtLeast(0))
            list.drop(start).take(4).forEachIndexed { i, row ->
                val selected = start + i == state.selectedIndex
                val mark = if (selected) "> " else "  "
                paint.textSize = 14f
                val line = "$mark${row.designation}  ${row.name()}"
                canvas.drawText(clipTo(line, 258f), 52f, 188f + i * 16f, paint)
                if (selected) canvas.drawLine(52f, 191f + i * 16f, 300f, 191f + i * 16f, paint)
            }
            paint.style = Paint.Style.STROKE
            canvas.drawRect(318f, 68f, width - 12f, height - 78f, paint)
            paint.style = Paint.Style.FILL
            val tel = state.telemetry(earth)
            val detailX = 330f
            paint.textAlign = Paint.Align.LEFT
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 14f
            canvas.drawText(earth.designation, detailX, 90f, paint)
            paint.typeface = Typeface.MONOSPACE
            paint.textSize = 14f
            canvas.drawText(earth.name().take(24), detailX, 108f, paint)
            canvas.drawText("${L10n.status()}  ${state.statusLabel(state.statusOf(earth))}", detailX, 126f, paint)
            CaseFiles.wrap(earth.source(), 26).take(2).forEachIndexed { i, line ->
                canvas.drawText(line, detailX, 146f + i * 16f, paint)
            }
            CaseFiles.wrap(earth.nexus(), 26).take(4).forEachIndexed { i, line ->
                canvas.drawText(line, detailX, 182f + i * 16f, paint)
            }
            canvas.drawText(L10n.coordinates(), detailX, 256f, paint)
            canvas.drawText(tel.coordinates, detailX, 274f, paint)
            canvas.drawText("${L10n.varianceEnergy()}  ${tel.varianceEnergy}", detailX, 292f, paint)
            drawGlobe(canvas, 688f, 198f, 78f, state.globeStep, earth.globeSeed, fg, bg)
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 14f
            canvas.drawText(earth.designation, 688f, 296f, paint)
            paint.textAlign = Paint.Align.LEFT
        }

        private fun clipTo(text: String, maxWidth: Float): String {
            if (paint.measureText(text) <= maxWidth) return text
            var end = text.length
            while (end > 1 && paint.measureText(text.take(end) + "...") > maxWidth) end--
            return text.take(end) + "..."
        }

        private fun drawLineup(canvas: Canvas, fg: Int, bg: Int) {
            paint.color = fg
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 16f
            canvas.drawText(L10n.earthLineup(), 52f, 78f, paint)
            val window = lineupWindow()
            val shown = window.second
            val slot = (width - 64f) / shown.size.coerceAtLeast(1)
            shown.forEachIndexed { i, earth ->
                val cx = 52f + slot * i + slot / 2f
                val selected = window.first + i == state.selectedIndex
                drawGlobe(canvas, cx, 180f, 36f, state.globeStep + i, earth.globeSeed, fg, bg)
                paint.textAlign = Paint.Align.CENTER
                paint.textSize = 14f
                paint.color = fg
                canvas.drawText(earth.designation.take(14), cx, 246f, paint)
                canvas.drawText(state.statusLabel(state.statusOf(earth)), cx, 262f, paint)
                if (selected) {
                    canvas.drawLine(cx - 28f, 266f, cx + 28f, 266f, paint)
                    canvas.drawText("[", cx - 36f, 246f, paint)
                    canvas.drawText("]", cx + 36f, 246f, paint)
                }
                paint.color = fg
            }
            paint.textAlign = Paint.Align.LEFT
            val earth = state.selected()
            paint.textSize = 14f
            canvas.drawText(earth.name() + "  //  " + earth.nexus().take(46), 52f, 300f, paint)
            paint.textSize = 14f
            canvas.drawText(earth.canonLabel() + "  " + earth.characters().take(42), 52f, 320f, paint)
        }

        private fun lineupWindow(): Pair<Int, List<EarthRecord>> {
            val list = state.earths
            if (list.isEmpty()) return 0 to emptyList()
            val start = (state.selectedIndex - 2).coerceIn(0, (list.size - 5).coerceAtLeast(0))
            return start to list.drop(start).take(5)
        }

        private fun drawArchive(canvas: Canvas, fg: Int, bg: Int) {
            paint.color = fg
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 16f
            canvas.drawText(L10n.archive(), 52f, 78f, paint)
            val rows = state.earths
            paint.typeface = Typeface.MONOSPACE
            paint.textSize = 14f
            if (rows.isEmpty()) {
                canvas.drawText(L10n.t("NO FILES", "TIADA FAIL"), 52f, 110f, paint)
            } else {
                val start = state.selectedIndex.coerceIn(0, (rows.size - 1).coerceAtLeast(0))
                val pageStart = (start - 2).coerceAtLeast(0)
                rows.drop(pageStart).take(8).forEachIndexed { i, earth ->
                    val selected = pageStart + i == state.selectedIndex
                    val mark = if (selected) "> " else "  "
                    canvas.drawText(
                        "$mark${earth.designation}  ${earth.name()}  ${state.statusLabel(state.statusOf(earth))}".take(56),
                        52f,
                        100f + i * 22f,
                        paint
                    )
                    if (selected) canvas.drawLine(52f, 104f + i * 22f, 460f, 104f + i * 22f, paint)
                }
                paint.textSize = 14f
                canvas.drawText(L10n.t("OK OPENS CASE FILE", "OK BUKA FAIL KES"), 52f, 286f, paint)
                canvas.drawText(L10n.t("READ ALL FILES", "BACA SEMUA FAIL"), 52f, 304f, paint)
            }
        }

        private fun drawDetail(canvas: Canvas, fg: Int, bg: Int) {
            val earth = state.selected()
            paint.color = fg
            paint.typeface = Typeface.MONOSPACE
            paint.textSize = 16f
            val charW = paint.measureText("M").coerceAtLeast(8f)
            val cols = ((width - 72f) / charW).toInt().coerceIn(64, 90)
            val lines = CaseFiles.lines(earth, state.statusLabel(state.statusOf(earth)), cols)
            val visible = 15
            val start = state.caseScroll.coerceIn(0, (lines.size - 1).coerceAtLeast(0))
            lines.drop(start).take(visible).forEachIndexed { i, line ->
                paint.typeface = if (i + start <= 2) Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) else Typeface.MONOSPACE
                canvas.drawText(line, 40f, 76f + i * 20f, paint)
            }
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 14f
            canvas.drawText(L10n.openInRsvp(), 48f, height - 78f, paint)
            canvas.drawText(L10n.t("READ ALL FILES", "BACA SEMUA FAIL"), 250f, height - 78f, paint)
            paint.typeface = Typeface.MONOSPACE
            canvas.drawText(L10n.t("L/R NEXT FILE   TAP TO SCROLL", "KIRI/KANAN FAIL  KETIK SKROL"), 48f, height - 62f, paint)
        }

        private fun drawIncursion(canvas: Canvas, fg: Int, bg: Int) {
            val pair = state.incursionPair()
            val shift = if (state.reducedMotion) 0f else state.collisionStep * 4f
            paint.color = fg
            canvas.drawRect(48f, 64f, width - 12f, 88f, paint)
            paint.color = bg
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 14f
            canvas.drawText(L10n.collisionWarning(), width / 2f, 82f, paint)
            paint.color = fg
            drawGlobe(canvas, width * 0.32f + shift, height * 0.50f, 70f, state.globeStep, pair.first.globeSeed, fg, bg)
            drawGlobe(canvas, width * 0.68f - shift, height * 0.50f, 70f, state.globeStep + 3, pair.second.globeSeed, fg, bg)
            paint.strokeWidth = 1.5f
            for (i in -2..2) {
                canvas.drawLine(width * 0.32f + 70f, height * 0.50f + i * 10f, width * 0.68f - 70f, height * 0.50f - i * 8f, paint)
            }
            paint.textSize = 14f
            canvas.drawText(pair.first.designation, width * 0.32f, height * 0.50f + 96f, paint)
            canvas.drawText(pair.second.designation, width * 0.68f, height * 0.50f + 96f, paint)
            paint.textSize = 14f
            canvas.drawText(L10n.t("LEFT / BACK RETURNS", "KIRI / BACK KEMBALI"), width / 2f, height * 0.50f + 118f, paint)
            paint.textAlign = Paint.Align.LEFT
        }

        private var timelineScene: TimeDoorLayout.Scene? = null

        private fun timelineScene(): TimeDoorLayout.Scene {
            val grow = if (state.doorPhase == DoorPhase.OPENING) 0.08f else state.growFrac
            val scene = TimeDoorLayout.build(
                width.toFloat(),
                height.toFloat(),
                statusOf = { id -> state.statusOf(com.tempadrsvp.eink.tva.EarthCatalog.byId(id)) },
                date2012 = L10n.t("2012 ENDGAME", "2012 ENDGAME"),
                date2022 = L10n.t("2022 MULTIVERSE", "2022 MULTIVERSE"),
                date2026 = L10n.t("2026 DOOMSDAY", "2026 DOOMSDAY"),
                earthIds = state.earths.map { it.id },
                selectedId = state.selected().id,
                grow = grow,
                converge = state.converge
            )
            timelineScene = scene
            return scene
        }

        private fun drawTimeline(canvas: Canvas, fg: Int, bg: Int) {
            if (state.doorPhase == DoorPhase.OPENING || state.doorPhase == DoorPhase.TRAVEL) {
                drawDoorPortal(canvas, fg, bg)
                return
            }
            val scene = timelineScene()
            val selectedId = state.selected().id
            paint.color = fg
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 14f
            paint.textAlign = Paint.Align.LEFT
            canvas.drawText(L10n.timeDoor() + "  //  " + L10n.sacredTimeline(), 52f, 76f, paint)

            stroke(canvas, scene.trunk, 5.4f, fg)
            dither(canvas, scene.trunk, 5.4f, fg)
            scene.twigs.forEach { stroke(canvas, it, 1f, fg) }
            scene.branches.filter { it.earthId != selectedId }.forEach { branch ->
                val flicker = branch.earthId == state.flickerId && state.chronoStep % 2 == 0
                if (!flicker) {
                    stroke(canvas, branch.points, branch.thickness, fg)
                    dither(canvas, branch.points, branch.thickness, fg)
                }
            }
            scene.branches.firstOrNull { it.earthId == selectedId }?.let { branch ->
                stroke(canvas, branch.points, branch.thickness + 2.4f, fg)
                dither(canvas, branch.points, branch.thickness + 2f, fg)
            }
            scene.branches.forEach { branch ->
                val flicker = branch.earthId == state.flickerId && state.chronoStep % 2 == 0 && branch.earthId != selectedId
                if (flicker) return@forEach
                if (branch.pruned) drawBurn(canvas, branch.points.last(), fg)
                drawBranchLabel(canvas, branch, branch.earthId == selectedId, fg, bg)
            }
            paint.typeface = Typeface.MONOSPACE
            paint.textSize = 14f
            paint.textAlign = Paint.Align.LEFT
            scene.dates.forEach { (label, at) ->
                val textW = paint.measureText(label)
                paint.color = bg
                canvas.drawRect(at.x - 2f, at.y - 13f, at.x + textW + 3f, at.y + 3f, paint)
                paint.color = fg
                canvas.drawText(label, at.x, at.y, paint)
            }
            val now = TimeDoorLayout.nowPoint(scene, state.nowFrac)
            paint.color = fg
            paint.style = Paint.Style.STROKE
            canvas.drawCircle(now.x + 16f, now.y, 6f, paint)
            paint.style = Paint.Style.FILL
            paint.textSize = 14f
            canvas.drawText("NOW", now.x + 26f, now.y + 4f, paint)
            drawIncursionTips(canvas, scene, fg)
            if (state.doorPhase == DoorPhase.CUT) {
                paint.textSize = 14f
                paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                canvas.drawText("CUT  ${state.selected().designation}", 52f, 96f, paint)
                paint.strokeWidth = 3f
                val slash = 40f + state.cutStep * 28f
                canvas.drawLine(width * 0.35f, 120f, width * 0.35f + slash, 120f + slash, paint)
                canvas.drawLine(width * 0.65f, 120f, width * 0.65f - slash, 120f + slash, paint)
                paint.strokeWidth = 1f
            }
            drawTimelineDetails(canvas, fg, bg)
        }

        private fun drawDoorPortal(canvas: Canvas, fg: Int, bg: Int) {
            val step = if (state.doorPhase == DoorPhase.TRAVEL) state.travelStep else state.doorStep
            val maxStep = if (state.doorPhase == DoorPhase.TRAVEL) 6 else TvaSimState.OPEN_STEPS
            val frac = (step / maxStep.toFloat()).coerceIn(0.08f, 1f)
            val cx = width / 2f
            val cy = height / 2f
            val hw = 20f + frac * (width * 0.38f)
            val hh = 12f + frac * (height * 0.32f)
            paint.color = fg
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f
            canvas.drawRect(cx - hw, cy - hh, cx + hw, cy + hh, paint)
            canvas.drawRect(cx - hw + 8f, cy - hh + 8f, cx + hw - 8f, cy + hh - 8f, paint)
            paint.style = Paint.Style.FILL
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 14f
            val label = if (state.doorPhase == DoorPhase.TRAVEL) "TRAVEL  ${state.selected().designation}" else "TIME DOOR"
            canvas.drawText(label, cx, cy, paint)
            paint.textAlign = Paint.Align.LEFT
        }

        private fun stroke(canvas: Canvas, points: List<TimeDoorLayout.Pt>, widthPx: Float, fg: Int) {
            paint.color = fg
            paint.strokeWidth = widthPx
            paint.style = Paint.Style.STROKE
            for (i in 0 until points.lastIndex) {
                val a = points[i]
                val b = points[i + 1]
                canvas.drawLine(a.x, a.y, b.x, b.y, paint)
            }
            paint.style = Paint.Style.FILL
        }

        private fun dither(canvas: Canvas, points: List<TimeDoorLayout.Pt>, widthPx: Float, fg: Int) {
            if (widthPx < 2f) return
            paint.color = fg
            paint.strokeWidth = 1f
            points.forEachIndexed { i, pt ->
                if (i % 2 != 0) return@forEachIndexed
                val reach = (widthPx / 2f).toInt().coerceAtLeast(1)
                for (d in -reach..reach step 2) {
                    if (((pt.x.toInt() + pt.y.toInt() + d) and 1) == 0) {
                        canvas.drawPoint(pt.x + d, pt.y, paint)
                        canvas.drawPoint(pt.x, pt.y + d, paint)
                    }
                }
            }
        }

        private fun drawBurn(canvas: Canvas, tip: TimeDoorLayout.Pt, fg: Int) {
            paint.color = fg
            paint.strokeWidth = 1.5f
            canvas.drawLine(tip.x - 5f, tip.y - 5f, tip.x + 5f, tip.y + 5f, paint)
            canvas.drawLine(tip.x - 5f, tip.y + 5f, tip.x + 5f, tip.y - 5f, paint)
            paint.strokeWidth = 1f
        }

        private fun drawBranchLabel(
            canvas: Canvas,
            branch: TimeDoorLayout.Branch,
            selected: Boolean,
            fg: Int,
            bg: Int
        ) {
            val earth = state.earths.firstOrNull { it.id == branch.earthId }
                ?: com.tempadrsvp.eink.tva.EarthCatalog.earths.firstOrNull { it.id == branch.earthId }
                ?: return
            val text = shortBranchLabel(earth)
            paint.textSize = if (selected) 15f else 14f
            paint.typeface = Typeface.create(Typeface.MONOSPACE, if (selected) Typeface.BOLD else Typeface.NORMAL)
            val left = branch.leftLabel
            paint.textAlign = if (left) Paint.Align.RIGHT else Paint.Align.LEFT
            val w = paint.measureText(text) + 6f
            var x = branch.label.x
            var y = branch.label.y.coerceIn(112f, height - 128f)
            if (left) x = x.coerceAtLeast(w + 52f) else x = x.coerceAtMost(width - w - 18f)
            val boxLeft = if (left) x - w else x - 3f
            paint.color = if (selected) fg else bg
            canvas.drawRect(boxLeft, y - 12f, boxLeft + w, y + 3f, paint)
            paint.color = if (selected) bg else fg
            canvas.drawText(text, x, y, paint)
            paint.textAlign = Paint.Align.LEFT
            paint.color = fg
        }

        private fun drawIncursionTips(canvas: Canvas, scene: TimeDoorLayout.Scene, fg: Int) {
            val pair = scene.branches.filter { it.earthId == "e616" || it.earthId == "e828" }
            if (pair.size < 2) return
            if (pair.any { it.pruned && it.earthId == "e828" }) return
            paint.color = fg
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f
            listOf(scene.trunkTip, scene.incursionTip).forEach { tip ->
                canvas.drawCircle(tip.x, tip.y, 8f, paint)
                canvas.drawLine(tip.x, tip.y - 22f, tip.x, tip.y + 16f, paint)
            }
            val a = scene.trunkTip
            val b = scene.incursionTip
            for (i in -1..1) {
                canvas.drawLine(a.x + 8f, a.y + i * 4f, b.x - 8f, b.y - i * 4f, paint)
            }
            paint.style = Paint.Style.FILL
        }

        private fun drawTimelineDetails(canvas: Canvas, fg: Int, bg: Int) {
            val earth = state.selected()
            val top = height - 108f
            val bottom = height - 54f
            paint.color = bg
            canvas.drawRect(48f, top, width - 12f, bottom, paint)
            paint.color = fg
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f
            canvas.drawRect(48f, top, width - 12f, bottom, paint)
            paint.style = Paint.Style.FILL
            paint.textAlign = Paint.Align.LEFT
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 14f
            val status = state.statusLabel(state.statusOf(earth))
            canvas.drawText("${earth.designation}  ${earth.name()}  $status", 56f, top + 18f, paint)
            paint.typeface = Typeface.MONOSPACE
            paint.textSize = 14f
            CaseFiles.wrap(earth.nexus(), 68).take(1).forEachIndexed { i, line ->
                canvas.drawText(line, 56f, top + 34f + i * 14f, paint)
            }
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            canvas.drawText(L10n.t("TAP BRANCH  ·  TAP AGAIN TO TRAVEL", "KETIK CABANG  ·  KETIK LAGI UNTUK TRAVEL"), 56f, top + 48f, paint)
        }

        private fun drawGuide(canvas: Canvas, fg: Int, bg: Int) {
            val entries = state.guideEntries()
            val entry = entries[state.guideIndex.coerceIn(0, entries.lastIndex)]
            paint.color = fg
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 15f
            canvas.drawText(L10n.guidebook(), 52f, 76f, paint)
            canvas.drawText(entry.title().take(52), 52f, 96f, paint)
            paint.typeface = Typeface.MONOSPACE
            paint.textSize = 14f
            CaseFiles.wrap(entry.body(), 58).take(12).forEachIndexed { i, line ->
                canvas.drawText(line, 52f, 118f + i * 17f, paint)
            }
            paint.textSize = 14f
            canvas.drawText("${state.guideIndex + 1} / ${entries.size}", 52f, height - 88f, paint)
        }

        private fun drawIdentity(canvas: Canvas, fg: Int, bg: Int) {
            val earth = state.selected()
            paint.color = fg
            paint.style = Paint.Style.STROKE
            canvas.drawRect(56f, 68f, width - 20f, height - 86f, paint)
            paint.style = Paint.Style.FILL
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 16f
            canvas.drawText(L10n.confirmIdentity(), 72f, 92f, paint)
            canvas.drawText(L10n.variantDetected(), 72f, 114f, paint)
            drawGlobe(canvas, 150f, 220f, 54f, state.globeStep, earth.globeSeed, fg, bg)
            paint.textSize = 14f
            canvas.drawText(earth.designation, 230f, 180f, paint)
            paint.typeface = Typeface.MONOSPACE
            canvas.drawText(earth.name(), 230f, 202f, paint)
            canvas.drawText(state.statusLabel(state.statusOf(earth)), 230f, 224f, paint)
            canvas.drawText(earth.source().take(42), 230f, 246f, paint)
            canvas.drawText(earth.canonLabel(), 230f, 268f, paint)
        }

        private fun drawChrono(canvas: Canvas, fg: Int, bg: Int) {
            val earth = state.selected()
            paint.color = fg
            canvas.drawRect(48f, 64f, width - 12f, 90f, paint)
            paint.color = bg
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 15f
            canvas.drawText(L10n.redline(), width / 2f, 82f, paint)
            paint.color = fg
            paint.textAlign = Paint.Align.LEFT
            paint.textSize = 26f
            canvas.drawText("%.2f".format(state.chronoUnits), 58f, 122f, paint)
            paint.textSize = 14f
            canvas.drawText("UNITS  ${earth.designation}", 58f, 140f, paint)

            val plotLeft = 96f
            val plotRight = width - 28f
            val plotTop = 152f
            val plotBottom = height - 112f
            val base = plotBottom - 10f
            val topUnit = 2.50f
            fun yFor(units: Float): Float {
                val t = (units / topUnit).coerceIn(0f, 1f)
                return base - t * (base - plotTop - 16f)
            }
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f
            canvas.drawRect(52f, plotTop, width - 16f, plotBottom, paint)
            paint.style = Paint.Style.FILL
            paint.textSize = 14f
            paint.typeface = Typeface.MONOSPACE
            listOf(0.0f, 0.5f, 1.0f, 1.5f, 2.0f, 2.5f).forEach { mark ->
                val y = yFor(mark)
                canvas.drawLine(plotLeft - 8f, y, plotLeft, y, paint)
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText("%.1f".format(mark), plotLeft - 12f, y + 4f, paint)
                paint.textAlign = Paint.Align.LEFT
            }
            paint.strokeWidth = 2.6f
            canvas.drawLine(plotLeft, base, plotRight, base, paint)

            val redLow = yFor(2.08f)
            val redHigh = yFor(2.46f)
            paint.color = fg
            paint.style = Paint.Style.FILL
            canvas.drawRect(plotLeft, redHigh, plotRight, redLow, paint)
            paint.color = bg
            var hx = plotLeft + 2f
            while (hx < plotRight - 2f) {
                canvas.drawLine(hx, redLow - 2f, hx + 10f, redHigh + 2f, paint)
                hx += 9f
            }
            paint.color = fg
            paint.textSize = 14f
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            canvas.drawText("REDLINE", plotRight - 78f, redHigh - 6f, paint)

            // Loki chronomonitor: a long baseline, then one steep branch to the live units.
            val kink = plotLeft + (plotRight - plotLeft) * 0.74f
            val tipX = plotRight - 22f
            val tipY = yFor(state.chronoUnits)
            paint.strokeWidth = 4.2f
            paint.style = Paint.Style.STROKE
            canvas.drawLine(plotLeft, base, kink, base, paint)
            canvas.drawLine(kink, base, tipX, tipY, paint)
            paint.strokeWidth = 2.2f
            canvas.drawCircle(tipX, tipY, 6f, paint)
            paint.style = Paint.Style.FILL
            paint.strokeWidth = 1f
            paint.textSize = 14f
            paint.typeface = Typeface.MONOSPACE
            canvas.drawText("TIMELINE MAG: ${state.timelineMag()}", 56f, height - 94f, paint)
            canvas.drawText("TIMELINE SEGMENT: ${state.timelineSegment()}", 56f, height - 76f, paint)
        }

        private fun drawProgress(canvas: Canvas, label: String, fg: Int, bg: Int) {
            paint.color = fg
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 18f
            canvas.drawText(label, width / 2f, height * 0.42f, paint)
            paint.style = Paint.Style.STROKE
            val left = width * 0.22f
            val right = width * 0.78f
            val top = height * 0.48f
            canvas.drawRect(left, top, right, top + 16f, paint)
            paint.style = Paint.Style.FILL
            val fill = left + 2f + (right - left - 4f) * (progress / 8f)
            canvas.drawRect(left + 2f, top + 2f, fill, top + 14f, paint)
            paint.textAlign = Paint.Align.LEFT
        }

        private fun drawAlert(canvas: Canvas, fg: Int, bg: Int) {
            val left = width * 0.28f
            val top = height * 0.38f
            val right = width * 0.78f
            val bottom = top + 46f
            if (alertLit) {
                paint.color = fg
                canvas.drawRect(left, top, right, bottom, paint)
                paint.color = bg
            } else {
                paint.color = fg
                paint.style = Paint.Style.STROKE
                canvas.drawRect(left, top, right, bottom, paint)
                paint.style = Paint.Style.FILL
            }
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 14f
            canvas.drawText(L10n.incursionAlert(), (left + right) / 2f, top + 28f, paint)
            paint.textAlign = Paint.Align.LEFT
            paint.color = fg
        }

        private fun drawBadge(canvas: Canvas, fg: Int, bg: Int) {
            if (!alertLit && !state.reducedMotion) return
            paint.color = fg
            canvas.drawRect(width - 118f, 64f, width - 16f, 86f, paint)
            paint.color = bg
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 14f
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            canvas.drawText("INCURSION", width - 67f, 79f, paint)
            paint.textAlign = Paint.Align.LEFT
            paint.color = fg
        }

        private fun drawBottom(canvas: Canvas, fg: Int, bg: Int) {
            val labels = when (state.screen) {
                TvaScreen.GUIDE -> listOf("< ${L10n.prev()}", "${L10n.next()} >", L10n.openInRsvp())
                TvaScreen.DETAIL -> listOf(L10n.t("BACK", "KEMBALI"), L10n.openInRsvp(), L10n.t("READ ALL", "BACA SEMUA"))
                else -> listOf(L10n.prune(), L10n.timeDoor(), L10n.backToReality())
            }
            val top = height - 48f
            paint.color = fg
            canvas.drawLine(10f, top, width - 10f, top, paint)
            val slot = (width - 20f) / labels.size
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 14f
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            labels.forEachIndexed { i, label ->
                val left = 10f + i * slot
                if (i == 0) {
                    canvas.drawRect(left, top + 2f, left + slot, height - 18f, paint)
                    paint.color = bg
                } else {
                    paint.color = fg
                }
                canvas.drawText(label, left + slot / 2f, top + 20f, paint)
                paint.color = fg
                if (i > 0) canvas.drawLine(left, top + 4f, left, height - 20f, paint)
            }
            paint.textAlign = Paint.Align.LEFT
        }

        private fun drawFooter(canvas: Canvas, fg: Int) {
            paint.color = fg
            paint.textSize = 14f
            paint.typeface = Typeface.MONOSPACE
            val date = SimpleDateFormat("MM.dd.yyyy", Locale.US).format(Date())
            val coords = state.telemetry().coordinates
            canvas.drawText("$date   $coords", 12f, height - 8f, paint)
            paint.textAlign = Paint.Align.RIGHT
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            canvas.drawText(L10n.org(), width - 14f, height - 8f, paint)
            paint.textAlign = Paint.Align.LEFT
        }

        private fun drawGlobe(canvas: Canvas, cx: Float, cy: Float, r: Float, step: Int, seed: Int, fg: Int, bg: Int) {
            paint.color = fg
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.6f
            canvas.drawCircle(cx, cy, r, paint)
            val rot = (step % TvaSimState.GLOBE_STEPS) / TvaSimState.GLOBE_STEPS.toFloat() * 360f + (seed % 40)
            paint.strokeWidth = 1f
            listOf(-60f, -30f, 0f, 30f, 60f).forEach { lat ->
                val path = android.graphics.Path()
                var started = false
                for (lon in 0..360 step 8) {
                    val pt = projectGlobe(cx, cy, r, lat, lon.toFloat(), rot) ?: continue
                    if (!started) {
                        path.moveTo(pt.first, pt.second)
                        started = true
                    } else path.lineTo(pt.first, pt.second)
                }
                if (started) canvas.drawPath(path, paint)
            }
            for (m in 0 until 8) {
                val lon = m * 45f
                val path = android.graphics.Path()
                var started = false
                for (a in -80..80 step 6) {
                    val pt = projectGlobe(cx, cy, r, a.toFloat(), lon, rot) ?: continue
                    if (!started) {
                        path.moveTo(pt.first, pt.second)
                        started = true
                    } else path.lineTo(pt.first, pt.second)
                }
                if (started) canvas.drawPath(path, paint)
            }
            paint.strokeWidth = 1.8f
            CONTINENTS.forEach { coast ->
                val path = android.graphics.Path()
                var started = false
                coast.forEach { (lat, lon) ->
                    val pt = projectGlobe(cx, cy, r, lat, lon, rot)
                    if (pt == null) {
                        started = false
                    } else if (!started) {
                        path.moveTo(pt.first, pt.second)
                        started = true
                    } else {
                        path.lineTo(pt.first, pt.second)
                    }
                }
                canvas.drawPath(path, paint)
            }
            paint.style = Paint.Style.FILL
            paint.strokeWidth = 1f
        }

        private fun projectGlobe(cx: Float, cy: Float, r: Float, latDeg: Float, lonDeg: Float, rotDeg: Float): Pair<Float, Float>? {
            val lat = Math.toRadians(latDeg.toDouble())
            val lon = Math.toRadians((lonDeg + rotDeg).toDouble())
            val x = cos(lat) * sin(lon)
            val z = cos(lat) * cos(lon)
            if (z < 0.02) return null
            val y = sin(lat)
            return (cx + (x * r).toFloat()) to (cy - (y * r).toFloat())
        }

        private fun shortBranchLabel(earth: EarthRecord): String {
            val raw = earth.designation.removePrefix("EARTH-")
            if (!raw.startsWith("UNNUMBERED")) return raw.take(10)
            return earth.name().split(' ').firstOrNull()?.take(10) ?: "UNNUM"
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    downY = event.y
                    downAt = event.eventTime
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    val dx = event.x - downX
                    val dy = event.y - downY
                    val held = event.eventTime - downAt
                    val sloppy = abs(dx) > 28f || abs(dy) > 28f
                    if (state.screen == TvaScreen.TIMELINE && held >= 480L && !sloppy) {
                        val scene = timelineScene ?: timelineScene()
                        val id = TimeDoorLayout.hit(scene, downX, downY, radius = 22f)
                        if (id != null) {
                            state.selectId(id)
                            state.pruneSelected()
                            changed()
                            return true
                        }
                    }
                    val onControl = hitsControl(downX, downY)
                    if (!onControl && abs(dx) > 48f && abs(dx) > abs(dy) * 1.4f && state.screen != TvaScreen.GUIDE) {
                        if (state.screen == TvaScreen.DETAIL) {
                            state.stepEarth(if (dx < 0) 1 else -1)
                        } else {
                            state.stepEarth(if (dx < 0) 1 else -1)
                        }
                        changed()
                        return true
                    }
                    handleTap(downX, downY)
                    return true
                }
                else -> return true
            }
        }

        private fun hitsControl(x: Float, y: Float): Boolean {
            if (y < 36f && x > 48f) return true
            if (y in FILTER_TOP..FILTER_BOTTOM && x >= FILTER_LEFT) return true
            if (x < 44f && y > 60f) return true
            if (y >= height - 48f) return true
            if (state.alertShowing) return true
            if (state.screen == TvaScreen.MONITOR && y in 88f..270f) return true
            if (state.screen == TvaScreen.ARCHIVE && y in 88f..310f) return true
            if (state.screen == TvaScreen.LINEUP) return true
            if (state.screen == TvaScreen.DETAIL) return true
            if (state.screen == TvaScreen.TIMELINE) return true
            return false
        }

        private fun handleTap(x: Float, y: Float) {
            if (state.alertShowing && state.alertLevel == AlertLevel.BANNER &&
                y in height * 0.34f..(height * 0.38f + 54f) && x in width * 0.24f..width * 0.82f
            ) {
                state.openIncursion()
                changed()
                return
            }
            if (state.alertShowing && state.alertLevel == AlertLevel.BADGE &&
                x > width - 124f && y in 60f..90f
            ) {
                state.openIncursion()
                changed()
                return
            }
            if (y < 36f && x > 48f) {
                val slot = (width - 56f) / 3f
                val tab = ((x - 48f) / slot).toInt()
                when (tab) {
                    0 -> state.open(TvaScreen.MONITOR)
                    1 -> {
                        state.open(TvaScreen.DOWNLOAD)
                        progress = 0
                    }
                    2 -> state.openArchive()
                }
                changed()
                return
            }
            if (state.screen != TvaScreen.SEARCH && state.screen != TvaScreen.DOWNLOAD &&
                y in FILTER_TOP..FILTER_BOTTOM && x >= FILTER_LEFT
            ) {
                val slot = ((x - FILTER_LEFT) / FILTER_SLOT).toInt()
                when (slot) {
                    0 -> state.setFilter(EarthFilter.MCU)
                    1 -> state.setFilter(EarthFilter.COMICS)
                    2 -> state.setFilter(EarthFilter.PRUNED)
                }
                changed()
                return
            }
            if (x < 44f && y > 60f) {
                val idx = ((y - STRIP_TOP) / STRIP_SLOT).toInt()
                when (idx) {
                    0 -> state.open(TvaScreen.MONITOR)
                    1 -> state.open(TvaScreen.LINEUP)
                    2 -> state.open(TvaScreen.IDENTITY)
                    3 -> state.open(TvaScreen.CHRONO)
                    4 -> state.open(TvaScreen.LINEUP)
                }
                changed()
                return
            }
            if (y >= height - 48f) {
                val slot = (width - 20f) / 3f
                val idx = ((x - 10f) / slot).toInt().coerceIn(0, 2)
                when (state.screen) {
                    TvaScreen.GUIDE -> when (idx) {
                        0 -> state.stepGuide(-1)
                        1 -> state.stepGuide(1)
                        else -> if (::host.isInitialized) host.onOpenGuidebookRsvp()
                    }
                    TvaScreen.DETAIL -> when (idx) {
                        0 -> state.openArchive()
                        1 -> openCaseRsvp()
                        else -> openArchiveRsvp()
                    }
                    else -> when (idx) {
                        0 -> state.pruneSelected()
                        1 -> state.openTimeDoor()
                        else -> state.backToReality()
                    }
                }
                changed()
                return
            }
            if (state.screen == TvaScreen.MONITOR && y in 88f..168f) {
                val row = ((y - 88f) / 16f).toInt()
                when (row) {
                    0 -> {
                        state.open(TvaScreen.MONITOR)
                        state.select(state.selectedIndex)
                    }
                    1 -> state.open(TvaScreen.IDENTITY)
                    2 -> state.open(TvaScreen.CHRONO)
                    3 -> state.open(TvaScreen.LINEUP)
                    4 -> {
                        state.open(TvaScreen.DOWNLOAD)
                        progress = 0
                    }
                }
                changed()
                return
            }
            if (state.screen == TvaScreen.MONITOR && y in 176f..260f && x < 318f) {
                val list = state.earths
                val start = (state.selectedIndex - 1).coerceIn(0, (list.size - 4).coerceAtLeast(0))
                val row = ((y - 176f) / 16f).toInt()
                val index = start + row
                if (index in list.indices) {
                    state.select(index)
                    changed()
                }
                return
            }
            if (state.screen == TvaScreen.MONITOR && x > 318f) {
                state.stepEarth(1)
                changed()
                return
            }
            if (state.screen == TvaScreen.TIMELINE && y < height - 110f) {
                if (state.doorPhase == DoorPhase.OPENING) {
                    state.skipDoorToGrown()
                    changed()
                    return
                }
                val scene = timelineScene ?: timelineScene()
                val id = TimeDoorLayout.hit(scene, x, y, radius = 22f)
                if (id != null) {
                    if (state.selected().id == id) {
                        state.travelSelected()
                    } else {
                        state.selectId(id)
                    }
                    changed()
                }
                return
            }
            if (state.screen == TvaScreen.LINEUP) {
                val window = lineupWindow()
                val shown = window.second
                val slot = (width - 64f) / shown.size.coerceAtLeast(1)
                val i = ((x - 52f) / slot).toInt()
                if (i in shown.indices) {
                    state.select(window.first + i)
                    changed()
                }
                return
            }
            if (state.screen == TvaScreen.ARCHIVE && y in 88f..286f) {
                val rows = state.earths
                val start = state.selectedIndex.coerceIn(0, (rows.size - 1).coerceAtLeast(0))
                val pageStart = (start - 2).coerceAtLeast(0)
                val row = ((y - 88f) / 22f).toInt()
                val index = pageStart + row
                if (index in rows.indices) {
                    state.select(index)
                    state.openDetail()
                    changed()
                }
                return
            }
            if (state.screen == TvaScreen.ARCHIVE && y in 290f..316f) {
                openArchiveRsvp()
                changed()
                return
            }
            if (state.screen == TvaScreen.DETAIL) {
                if (y > height - 86f && x < 200f) {
                    openCaseRsvp()
                } else if (y > height - 86f) {
                    openArchiveRsvp()
                } else if (y > height * 0.55f) {
                    state.scrollCase(4)
                } else {
                    state.scrollCase(-4)
                }
                changed()
                return
            }
            if (state.screen == TvaScreen.CHRONO && state.pruneNow && y > height - 120f) {
                state.pruneSelected()
                changed()
                return
            }
            if (state.screen == TvaScreen.INCURSION && y > height - 90f) {
                state.backFromCollision()
                changed()
            }
        }
    }

    companion object {
        const val FILTER_LEFT = 48f
        const val FILTER_SLOT = 128f
        const val FILTER_TOP = 40f
        const val FILTER_BOTTOM = 60f
        const val STRIP_TOP = 68f
        const val STRIP_SLOT = 48f

        private val CONTINENTS = listOf(
            listOf(70f to -140f, 72f to -100f, 68f to -80f, 60f to -70f, 52f to -56f, 48f to -54f, 45f to -64f, 42f to -70f, 30f to -82f, 25f to -80f, 18f to -88f, 15f to -92f, 22f to -106f, 32f to -117f, 48f to -124f, 58f to -136f, 70f to -140f),
            listOf(12f to -72f, 8f to -62f, 4f to -52f, -5f to -35f, -15f to -39f, -23f to -42f, -35f to -58f, -46f to -68f, -54f to -68f, -52f to -74f, -40f to -73f, -18f to -70f, -5f to -80f, 8f to -77f, 12f to -72f),
            listOf(36f to -6f, 32f to 10f, 31f to 32f, 22f to 36f, 12f to 44f, 2f to 42f, -12f to 40f, -26f to 33f, -34f to 26f, -34f to 18f, -18f to 12f, -5f to 9f, 5f to 2f, 6f to -4f, 14f to -17f, 21f to -17f, 28f to -13f, 36f to -6f),
            listOf(36f to -6f, 43f to -9f, 48f to -5f, 51f to 2f, 54f to 8f, 58f to 12f, 62f to 28f, 70f to 40f, 72f to 70f, 70f to 100f, 66f to 140f, 60f to 160f, 52f to 142f, 42f to 132f, 35f to 128f, 22f to 114f, 10f to 106f, 8f to 98f, 16f to 96f, 22f to 88f, 22f to 70f, 25f to 62f, 26f to 56f, 30f to 48f, 36f to 36f, 41f to 28f, 36f to 22f, 38f to 16f, 41f to 12f, 44f to 8f, 43f to 3f, 36f to -6f),
            listOf(-12f to 132f, -14f to 142f, -18f to 146f, -28f to 153f, -38f to 148f, -38f to 140f, -32f to 128f, -22f to 114f, -16f to 124f, -12f to 132f)
        )
    }
}
