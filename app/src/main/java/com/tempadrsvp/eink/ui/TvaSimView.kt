package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import com.tempadrsvp.eink.i18n.L10n
import com.tempadrsvp.eink.tva.EarthRecord
import com.tempadrsvp.eink.tva.IncursionClock
import com.tempadrsvp.eink.tva.ObGuidebook
import com.tempadrsvp.eink.tva.TimeDoorLayout
import com.tempadrsvp.eink.tva.TvaScreen
import com.tempadrsvp.eink.tva.TvaSimState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * 1-bit TVA TemPad monitor. Frame-stepped globe, 10s incursion alert,
 * vertical Time Door, and the O.B. guidebook.
 */
class TvaSimView(private val context: Context) {

    interface Host {
        fun onCloseSim()
        fun onOpenGuidebookRsvp()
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

    private val tick = object : Runnable {
        override fun run() {
            if (!visible) return
            val elapsed = System.currentTimeMillis() - openedAt
            if (state.screen == TvaScreen.SEARCH || state.screen == TvaScreen.DOWNLOAD) {
                progress = (progress + 1).coerceAtMost(8)
                if (progress >= 8) {
                    state.open(if (state.screen == TvaScreen.DOWNLOAD) TvaScreen.GUIDE else TvaScreen.MONITOR)
                    progress = 0
                }
            }
            if (IncursionClock.shouldPop(elapsed, state.alertShowing) &&
                state.screen != TvaScreen.INCURSION &&
                state.screen != TvaScreen.SEARCH
            ) {
                state.popIncursion()
                openedAt = System.currentTimeMillis()
            }
            if (state.alertShowing) alertLit = !alertLit
            canvasView.invalidate()
            handler.postDelayed(this, 700L)
        }
    }

    init {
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
            handler.removeCallbacks(tick)
            handler.post(tick)
        }
        canvasView.invalidate()
    }

    fun hide() {
        visible = false
        handler.removeCallbacks(tick)
        root.visibility = View.GONE
    }

    fun rebuild() {
        canvasView.palette = palette
        canvasView.invalidate()
    }

    fun handleKey(up: Boolean) {
        when (state.screen) {
            TvaScreen.GUIDE -> state.stepGuide(if (up) -1 else 1)
            TvaScreen.TIMELINE, TvaScreen.ARCHIVE, TvaScreen.LINEUP, TvaScreen.MONITOR, TvaScreen.IDENTITY, TvaScreen.CHRONO ->
                state.stepEarth(if (up) -1 else 1)
            TvaScreen.INCURSION -> state.open(TvaScreen.MONITOR)
            else -> {}
        }
        changed()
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
            }
            if (state.alertShowing && state.screen != TvaScreen.INCURSION) drawAlert(canvas, fg, bg)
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
            paint.textSize = 13f
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            tabs.forEachIndexed { i, label ->
                val left = 48f + i * slot
                val active = (i == 0 && state.screen != TvaScreen.GUIDE && state.screen != TvaScreen.ARCHIVE) ||
                    (i == 1 && state.screen == TvaScreen.GUIDE) ||
                    (i == 2 && state.screen == TvaScreen.ARCHIVE)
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

        private fun drawStrip(canvas: Canvas, fg: Int, bg: Int) {
            paint.color = fg
            paint.style = Paint.Style.STROKE
            canvas.drawRect(10f, 42f, 40f, height - 52f, paint)
            paint.style = Paint.Style.FILL
            val icons = listOf("MON", "ERN", "ID", "CHR", "LIN")
            icons.forEachIndexed { i, label ->
                val top = 50f + i * 52f
                paint.textAlign = Paint.Align.CENTER
                paint.textSize = 9f
                paint.color = fg
                canvas.drawText(label, 25f, top + 28f, paint)
                paint.style = Paint.Style.STROKE
                canvas.drawRect(14f, top, 36f, top + 36f, paint)
                paint.style = Paint.Style.FILL
            }
            paint.textAlign = Paint.Align.LEFT
        }

        private fun drawMonitor(canvas: Canvas, fg: Int, bg: Int) {
            val earth = state.selected()
            paint.color = fg
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 16f
            canvas.drawText(L10n.selectProgram(), 52f, 58f, paint)
            paint.typeface = Typeface.MONOSPACE
            paint.textSize = 11f
            val programs = listOf(
                L10n.t("1  EARTH MONITOR", "1  MONITOR BUMI"),
                L10n.t("2  CONFIRM IDENTITY", "2  SAHKAN IDENTITI"),
                L10n.t("3  CHRONOMONITOR", "3  KRONOMONITOR"),
                L10n.t("4  EARTH LINEUP", "4  BARISAN BUMI"),
                L10n.t("5  GUIDEBOOK", "5  BUKU PANDUAN")
            )
            programs.forEachIndexed { i, label ->
                canvas.drawText(label, 52f, 78f + i * 16f, paint)
            }
            paint.style = Paint.Style.STROKE
            canvas.drawRect(48f, 164f, width * 0.52f, height - 78f, paint)
            paint.style = Paint.Style.FILL
            val tel = state.telemetry(earth)
            val lines = listOf(
                earth.designation,
                earth.name(),
                "${L10n.status()}  ${state.statusLabel(state.statusOf(earth))}",
                earth.source(),
                earth.nexus(),
                "${L10n.coordinates()}  ${tel.coordinates}",
                "${L10n.varianceEnergy()}  ${tel.varianceEnergy}"
            )
            paint.textSize = 11f
            lines.forEachIndexed { i, line ->
                paint.typeface = if (i == 0) Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) else Typeface.MONOSPACE
                canvas.drawText(line.take(36), 56f, 184f + i * 18f, paint)
            }
            if (state.lastEvent.isNotBlank()) {
                paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                canvas.drawText(state.lastEvent, 56f, height - 88f, paint)
            }
            paint.style = Paint.Style.STROKE
            canvas.drawRect(width * 0.54f, 48f, width - 12f, height - 78f, paint)
            paint.style = Paint.Style.FILL
            drawGlobe(canvas, width * 0.76f, height * 0.46f, min(width, height) * 0.22f, state.globeStep, earth.globeSeed, fg, bg)
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 13f
            canvas.drawText(earth.designation, width * 0.76f, height - 92f, paint)
            paint.textAlign = Paint.Align.LEFT
        }

        private fun drawLineup(canvas: Canvas, fg: Int, bg: Int) {
            paint.color = fg
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 16f
            canvas.drawText(L10n.earthLineup(), 52f, 58f, paint)
            val shown = state.earths.take(5)
            val slot = (width - 64f) / shown.size
            shown.forEachIndexed { i, earth ->
                val cx = 52f + slot * i + slot / 2f
                val selected = state.earths.indexOf(earth) == state.selectedIndex
                drawGlobe(canvas, cx, 180f, 36f, state.globeStep + i, earth.globeSeed, fg, bg)
                paint.textAlign = Paint.Align.CENTER
                paint.textSize = 10f
                paint.color = fg
                if (selected) {
                    canvas.drawRect(cx - slot / 2f + 4f, 230f, cx + slot / 2f - 4f, 268f, paint)
                    paint.color = bg
                }
                canvas.drawText(earth.designation, cx, 246f, paint)
                canvas.drawText(state.statusLabel(state.statusOf(earth)), cx, 260f, paint)
                paint.color = fg
            }
            paint.textAlign = Paint.Align.LEFT
            val earth = state.selected()
            paint.textSize = 12f
            canvas.drawText(earth.name() + "  //  " + earth.nexus().take(48), 52f, 300f, paint)
        }

        private fun drawArchive(canvas: Canvas, fg: Int, bg: Int) {
            paint.color = fg
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 16f
            canvas.drawText(L10n.prunedEarths(), 52f, 58f, paint)
            val pruned = state.pruned()
            paint.typeface = Typeface.MONOSPACE
            paint.textSize = 13f
            if (pruned.isEmpty()) {
                canvas.drawText(L10n.t("NO PRUNED EARTHS", "TIADA BUMI DIPANGKAS"), 52f, 90f, paint)
            } else {
                pruned.forEachIndexed { i, earth ->
                    canvas.drawText("${earth.designation}   ${earth.name()}", 52f, 88f + i * 22f, paint)
                }
            }
            paint.textSize = 11f
            canvas.drawText(L10n.t("CATALOG PRUNED", "DIPANGKAS DALAM KATALOG"), 52f, 250f, paint)
            state.earths.filter { it.catalogStatus == com.tempadrsvp.eink.tva.EarthStatus.PRUNED }.forEachIndexed { i, earth ->
                canvas.drawText("${earth.designation}  ${earth.name()}", 52f, 272f + i * 16f, paint)
            }
        }

        private fun drawIncursion(canvas: Canvas, fg: Int, bg: Int) {
            val pair = state.incursionPair()
            paint.color = fg
            canvas.drawRect(48f, 44f, width - 12f, 68f, paint)
            paint.color = bg
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 14f
            canvas.drawText(L10n.collisionWarning(), width / 2f, 62f, paint)
            paint.color = fg
            drawGlobe(canvas, width * 0.32f, height * 0.46f, 70f, state.globeStep, pair.first.globeSeed, fg, bg)
            drawGlobe(canvas, width * 0.68f, height * 0.46f, 70f, state.globeStep + 3, pair.second.globeSeed, fg, bg)
            paint.strokeWidth = 1.5f
            for (i in -2..2) {
                canvas.drawLine(width * 0.32f + 70f, height * 0.46f + i * 10f, width * 0.68f - 70f, height * 0.46f - i * 8f, paint)
            }
            paint.textSize = 14f
            canvas.drawText(pair.first.designation, width * 0.32f, height * 0.46f + 96f, paint)
            canvas.drawText(pair.second.designation, width * 0.68f, height * 0.46f + 96f, paint)
            paint.textAlign = Paint.Align.LEFT
        }

        private var timelineScene: TimeDoorLayout.Scene? = null

        private fun timelineScene(): TimeDoorLayout.Scene {
            val scene = TimeDoorLayout.build(
                width.toFloat(),
                height.toFloat(),
                statusOf = { id -> state.statusOf(state.earths.first { it.id == id }) },
                date2012 = L10n.t("2012 ENDGAME", "2012 ENDGAME"),
                date2022 = L10n.t("2022 MULTIVERSE", "2022 MULTIVERSE"),
                date2026 = L10n.t("2026 DOOMSDAY", "2026 DOOMSDAY")
            )
            timelineScene = scene
            return scene
        }

        private fun drawTimeline(canvas: Canvas, fg: Int, bg: Int) {
            val scene = timelineScene()
            val selectedId = state.selected().id
            paint.color = fg
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 13f
            paint.textAlign = Paint.Align.LEFT
            canvas.drawText(L10n.timeDoor() + "  //  " + L10n.sacredTimeline(), 52f, 54f, paint)

            scene.twigs.forEach { stroke(canvas, it, 1f, fg) }
            scene.branches.filter { it.earthId != selectedId }.forEach { branch ->
                stroke(canvas, branch.points, branch.thickness, fg)
                dither(canvas, branch.points, branch.thickness, fg)
            }
            scene.branches.firstOrNull { it.earthId == selectedId }?.let { branch ->
                stroke(canvas, branch.points, branch.thickness + 2.4f, fg)
                dither(canvas, branch.points, branch.thickness + 2f, fg)
            }
            scene.branches.forEach { branch ->
                if (branch.pruned) drawBurn(canvas, branch.points.last(), fg)
                drawBranchLabel(canvas, branch, branch.earthId == selectedId, fg, bg)
            }
            drawIncursionTips(canvas, scene, fg)
            paint.color = fg
            paint.textAlign = Paint.Align.LEFT
            paint.textSize = 10f
            paint.typeface = Typeface.MONOSPACE
            val trunkX = scene.trunk[scene.trunk.size / 2].x
            scene.dates.forEach { (label, at) ->
                canvas.drawText(label, at.x, at.y, paint)
                if (at.x < trunkX) {
                    canvas.drawLine(at.x + paint.measureText(label) + 6f, at.y - 3f, trunkX - 10f, at.y - 3f, paint)
                }
            }
            drawTimelineDetails(canvas, fg, bg)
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
            for (i in 0..5) {
                val dx = ((i * 3) % 7) - 3
                val dy = ((i * 5) % 7) - 2
                if ((i and 1) == 0) canvas.drawPoint(tip.x + dx * 2f, tip.y + dy * 2f, paint)
            }
        }

        private fun drawBranchLabel(
            canvas: Canvas,
            branch: TimeDoorLayout.Branch,
            selected: Boolean,
            fg: Int,
            bg: Int
        ) {
            val earth = state.earths.first { it.id == branch.earthId }
            val text = earth.designation.removePrefix("EARTH-")
            paint.textSize = if (selected) 11f else 9f
            paint.typeface = Typeface.create(Typeface.MONOSPACE, if (selected) Typeface.BOLD else Typeface.NORMAL)
            val left = branch.earthId in setOf("e96283", "e120703", "e688", "e121698", "e82111", "e21818", "e89521", "e199999")
            paint.textAlign = if (left) Paint.Align.RIGHT else Paint.Align.LEFT
            val w = paint.measureText(text) + 4f
            val x = branch.label.x
            val y = branch.label.y
            if (selected) {
                paint.color = fg
                val boxLeft = if (left) x - w else x - 2f
                canvas.drawRect(boxLeft, y - 10f, boxLeft + w, y + 3f, paint)
                paint.color = bg
            } else {
                paint.color = fg
            }
            canvas.drawText(text, x, y, paint)
            paint.textAlign = Paint.Align.LEFT
        }

        private fun drawIncursionTips(canvas: Canvas, scene: TimeDoorLayout.Scene, fg: Int) {
            val pair = scene.branches.filter { it.earthId == "e616" || it.earthId == "e828" }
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
            paint.textSize = 12f
            val status = state.statusLabel(state.statusOf(earth))
            canvas.drawText("${earth.designation}  ${earth.name()}  $status", 56f, top + 18f, paint)
            paint.typeface = Typeface.MONOSPACE
            paint.textSize = 11f
            canvas.drawText(earth.nexus().take(78), 56f, top + 36f, paint)
        }

        private fun drawGuide(canvas: Canvas, fg: Int, bg: Int) {
            val entry = ObGuidebook.entries[state.guideIndex.coerceIn(0, ObGuidebook.entries.lastIndex)]
            paint.color = fg
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 14f
            canvas.drawText(L10n.guidebook(), 52f, 56f, paint)
            canvas.drawText(entry.title(), 52f, 78f, paint)
            paint.typeface = Typeface.MONOSPACE
            paint.textSize = 12f
            wrap(entry.body(), 52).forEachIndexed { i, line ->
                canvas.drawText(line, 52f, 104f + i * 16f, paint)
            }
            paint.textSize = 11f
            canvas.drawText("${state.guideIndex + 1} / ${ObGuidebook.entries.size}", 52f, height - 88f, paint)
        }

        private fun drawIdentity(canvas: Canvas, fg: Int, bg: Int) {
            val earth = state.selected()
            paint.color = fg
            paint.style = Paint.Style.STROKE
            canvas.drawRect(56f, 52f, width - 20f, height - 86f, paint)
            paint.style = Paint.Style.FILL
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 16f
            canvas.drawText(L10n.confirmIdentity(), 72f, 78f, paint)
            canvas.drawText(L10n.variantDetected(), 72f, 102f, paint)
            drawGlobe(canvas, 150f, 210f, 54f, state.globeStep, earth.globeSeed, fg, bg)
            paint.textSize = 13f
            canvas.drawText(earth.designation, 230f, 170f, paint)
            paint.typeface = Typeface.MONOSPACE
            canvas.drawText(earth.name(), 230f, 192f, paint)
            canvas.drawText(state.statusLabel(state.statusOf(earth)), 230f, 214f, paint)
            canvas.drawText(earth.source().take(40), 230f, 236f, paint)
            canvas.drawText("FILE  TVA-${earth.globeSeed}", 230f, 258f, paint)
        }

        private fun drawChrono(canvas: Canvas, fg: Int, bg: Int) {
            paint.color = fg
            canvas.drawRect(48f, 44f, width - 12f, 66f, paint)
            paint.color = bg
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 13f
            canvas.drawText("LINE IMMINENT    ${L10n.redline()}", width / 2f, 60f, paint)
            paint.color = fg
            paint.textAlign = Paint.Align.LEFT
            paint.textSize = 22f
            canvas.drawText("1.95", 60f, 110f, paint)
            paint.textSize = 11f
            canvas.drawText("UNITS", 60f, 126f, paint)
            paint.style = Paint.Style.STROKE
            canvas.drawRect(56f, 140f, width - 24f, height - 110f, paint)
            paint.style = Paint.Style.FILL
            val left = 70f
            val right = width - 40f
            val base = height - 130f
            canvas.drawLine(left, base, right, base, paint)
            var x = left
            var prevY = base - 20f
            var step = 0
            while (x < right) {
                val y = base - 18f - (step * 7 + state.selected().globeSeed % 9)
                canvas.drawLine(x, prevY, x + 18f, y, paint)
                prevY = y
                x += 18f
                step++
            }
            paint.textSize = 11f
            canvas.drawText("TIMELINE MAG: 03.55.8671.1122", 56f, height - 96f, paint)
            canvas.drawText("TIMELINE SEGMENT: 617.432", 56f, height - 82f, paint)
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

        private fun drawBottom(canvas: Canvas, fg: Int, bg: Int) {
            val labels = when (state.screen) {
                TvaScreen.GUIDE -> listOf("< ${L10n.prev()}", "${L10n.next()} >", L10n.openInRsvp())
                else -> listOf(L10n.prune(), L10n.timeDoor(), L10n.backToReality())
            }
            val top = height - 48f
            paint.color = fg
            canvas.drawLine(10f, top, width - 10f, top, paint)
            val slot = (width - 20f) / labels.size
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 12f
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
            paint.textSize = 10f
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
            paint.strokeWidth = 1.5f
            canvas.drawCircle(cx, cy, r, paint)
            val shift = (step % TvaSimState.GLOBE_STEPS) / TvaSimState.GLOBE_STEPS.toFloat()
            for (i in 0..4) {
                val lat = -0.7f + i * 0.35f
                val yy = cy + lat * r
                val half = kotlin.math.sqrt((r * r - (yy - cy) * (yy - cy)).coerceAtLeast(0f))
                canvas.drawLine(cx - half, yy, cx + half, yy, paint)
            }
            for (m in 0 until 6) {
                val phase = (m / 6f + shift) * Math.PI * 2.0
                val path = android.graphics.Path()
                var started = false
                for (a in -16..16) {
                    val lat = a / 16.0 * Math.PI / 2.0
                    val x = cx + (r * cos(lat) * sin(phase)).toFloat()
                    val y = cy + (r * sin(lat)).toFloat()
                    if (!started) {
                        path.moveTo(x, y)
                        started = true
                    } else path.lineTo(x, y)
                }
                canvas.drawPath(path, paint)
            }
            paint.style = Paint.Style.FILL
            // Dithered land, shifted by rotation step. No gray.
            var py = (cy - r + 4f).toInt()
            while (py < cy + r - 4f) {
                var px = (cx - r + 4f).toInt()
                while (px < cx + r - 4f) {
                    val dx = px - cx
                    val dy = py - cy
                    if (dx * dx + dy * dy < (r - 3f) * (r - 3f)) {
                        val n = (px * 13 + py * 7 + seed + step * 17) and 7
                        if (n == 0 || n == 3) canvas.drawPoint(px.toFloat(), py.toFloat(), paint)
                    }
                    px += 3
                }
                py += 3
            }
            paint.style = Paint.Style.STROKE
        }

        private fun wrap(text: String, widthChars: Int): List<String> {
            val words = text.split(' ')
            val lines = ArrayList<String>()
            val cur = StringBuilder()
            words.forEach { word ->
                if (cur.length + word.length + 1 > widthChars) {
                    lines.add(cur.toString())
                    cur.setLength(0)
                }
                if (cur.isNotEmpty()) cur.append(' ')
                cur.append(word)
            }
            if (cur.isNotEmpty()) lines.add(cur.toString())
            return lines.take(14)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action == MotionEvent.ACTION_DOWN) {
                downX = event.x
                downY = event.y
                return true
            }
            if (event.action != MotionEvent.ACTION_UP) return true
            val dx = event.x - downX
            if (kotlin.math.abs(dx) > 40f && state.screen != TvaScreen.GUIDE) {
                state.stepEarth(if (dx < 0) 1 else -1)
                changed()
                return true
            }
            handleTap(event.x, event.y)
            return true
        }

        private fun handleTap(x: Float, y: Float) {
            if (state.alertShowing && y in height * 0.38f..(height * 0.38f + 46f) && x in width * 0.28f..width * 0.78f) {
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
            if (x < 42f && y > 42f) {
                val idx = ((y - 50f) / 52f).toInt()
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
            if (y > height - 48f) {
                val labels = if (state.screen == TvaScreen.GUIDE) 3 else 3
                val slot = (width - 20f) / labels
                val idx = ((x - 10f) / slot).toInt().coerceIn(0, 2)
                if (state.screen == TvaScreen.GUIDE) {
                    when (idx) {
                        0 -> state.stepGuide(-1)
                        1 -> state.stepGuide(1)
                        else -> if (::host.isInitialized) host.onOpenGuidebookRsvp()
                    }
                } else {
                    when (idx) {
                        0 -> state.pruneSelected()
                        1 -> state.openTimeDoor()
                        else -> state.backToReality()
                    }
                }
                changed()
                return
            }
            if (state.screen == TvaScreen.MONITOR && y in 70f..150f) {
                val row = ((y - 70f) / 16f).toInt()
                when (row) {
                    0 -> state.open(TvaScreen.MONITOR)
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
            if (state.screen == TvaScreen.TIMELINE && y < height - 110f) {
                val scene = timelineScene ?: timelineScene()
                val id = TimeDoorLayout.hit(scene, x, y)
                if (id != null) {
                    state.select(state.earths.indexOfFirst { it.id == id })
                    changed()
                }
                return
            }
            if (state.screen == TvaScreen.LINEUP) {
                val shown = state.earths.take(5)
                val slot = (width - 64f) / shown.size
                val i = ((x - 52f) / slot).toInt()
                if (i in shown.indices) {
                    state.select(state.earths.indexOf(shown[i]))
                    changed()
                }
            }
        }
    }
}
