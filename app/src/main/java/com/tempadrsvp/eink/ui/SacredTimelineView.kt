package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.tempadrsvp.eink.rsvp.Scrub
import com.tempadrsvp.eink.rsvp.TimelinePruner
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Thin-strand TVA Sacred Timeline with page pruning.
 *
 * Read pages behind the cursor collapse to a single bold spine. Unread pages
 * ahead keep delicate branching strands. The cursor marks the current page.
 */
class SacredTimelineView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    interface ScrubListener {
        fun onScrubStart()
        fun onScrub(ratio: Float)
        fun onScrubEnd(ratio: Float)
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.LEFT
    }
    private val stroke = Paint().apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
    }
    private val fill = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = false
    }
    private val spine = Path()
    private val branch = Path()

    var palette: Palette = Palette.LIGHT
        set(value) {
            field = value
            invalidate()
        }

    var compact: Boolean = false
        set(value) {
            field = value
            requestLayout()
            invalidate()
        }

    var progress: Float = 0f
    var wordIndex: Int = 0
    var wordCount: Int = 0
    var chapterStarts: IntArray = intArrayOf(0)
    var etaLabel: String = "ETA --:--"
    var chapterLabel: String = ""
    var status: String = "STANDBY"
    var pageLabel: String = "PAGE 1 / 1"
    var percentLabel: String = "0%"
    var currentPage: Int = 1
    var pageCount: Int = 1
    var scrubEnabled: Boolean = false
    var scrubListener: ScrubListener? = null

    private var scrubbing = false
    private var lastScrubAt = 0L
    private var lastScrubRatio = -1f

    fun bind(
        wordIndex: Int,
        wordCount: Int,
        chapterStarts: IntArray,
        etaLabel: String,
        chapterLabel: String,
        status: String,
        pageLabel: String = "",
        percentLabel: String = "",
        currentPage: Int = 1,
        pageCount: Int = 1
    ) {
        this.wordIndex = wordIndex
        this.wordCount = wordCount
        this.chapterStarts = if (chapterStarts.isEmpty()) intArrayOf(0) else chapterStarts
        this.progress = if (wordCount <= 1) 0f else wordIndex.toFloat() / (wordCount - 1).toFloat()
        this.etaLabel = etaLabel
        this.chapterLabel = chapterLabel
        this.status = status
        this.pageCount = pageCount.coerceAtLeast(1)
        this.currentPage = TimelinePruner.clampPage(currentPage, this.pageCount)
        this.pageLabel = pageLabel.ifBlank { TimelinePruner.pruneLabel(this.currentPage, this.pageCount) }
        this.percentLabel = percentLabel.ifBlank {
            val pct = if (wordCount <= 1) 0 else ((wordIndex.coerceAtLeast(0) * 100f) / (wordCount - 1).coerceAtLeast(1)).toInt()
            "$pct%"
        }
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val dp = resources.displayMetrics.density
        val h = if (compact) (42 * dp).toInt().coerceAtLeast(38) else (74 * dp).toInt().coerceAtLeast(66)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(palette.bg)
        val w = width.toFloat()
        val h = height.toFloat()
        val fg = palette.fg
        textPaint.color = fg
        stroke.color = fg
        fill.color = fg

        val left = 10f
        val right = w - 10f
        val span = (right - left).coerceAtLeast(1f)
        val headerY = if (compact) h * 0.26f else 14f
        textPaint.textSize = if (compact) h * 0.22f else 11f
        canvas.drawText(status, left, headerY, textPaint)
        textPaint.textAlign = Paint.Align.CENTER
        val center = if (pageLabel.isNotBlank()) {
            "$pageLabel   $percentLabel"
        } else if (compact) {
            "$pageLabel   $percentLabel"
        } else {
            "${TimelinePruner.pruneLabel(currentPage, pageCount)}   $percentLabel"
        }
        canvas.drawText(center, w / 2f, headerY, textPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(etaLabel, right, headerY, textPaint)
        textPaint.textAlign = Paint.Align.LEFT

        val footerReserve = if (compact) 4f else 16f
        val topRail = if (compact) h * 0.38f else 22f
        val botRail = h - footerReserve - if (compact) 4f else 6f
        val midY = (topRail + botRail) / 2f
        val amp = ((botRail - topRail) * 0.16f).coerceAtLeast(3f)

        stroke.strokeWidth = 1f
        canvas.drawLine(left, topRail, right, topRail, stroke)
        canvas.drawLine(left, botRail, right, botRail, stroke)

        buildSpine(left, span, midY, amp)
        stroke.strokeWidth = 1.2f
        canvas.drawPath(spine, stroke)

        val cursorT = if (wordCount > 1) {
            wordIndex.toFloat() / (wordCount - 1).toFloat()
        } else {
            TimelinePruner.pageProgress(currentPage, pageCount)
        }
        val filledX = left + span * cursorT.coerceIn(0f, 1f)
        canvas.save()
        canvas.clipRect(left, 0f, filledX + 0.5f, h)
        stroke.strokeWidth = if (compact) 2.4f else 3.0f
        canvas.drawPath(spine, stroke)
        canvas.restore()

        drawPrunedTicks(canvas, left, span, midY, amp)
        drawUnreadStrands(canvas, left, span, midY, amp, topRail, botRail)
        drawCurrentPageStub(canvas, left, span, midY, amp, topRail, botRail)

        val markerY = spineY(filledX, left, span, midY, amp)
        stroke.strokeWidth = 1.8f
        canvas.drawLine(filledX, markerY - 9f, filledX, markerY + 9f, stroke)
        fill.color = fg
        canvas.drawRect(filledX - 2.5f, markerY - 2.5f, filledX + 2.5f, markerY + 2.5f, fill)

        if (!compact) {
            // Footer sits strictly below the lower threshold line.
            textPaint.textSize = 10f
            val metaY = h - 3f
            val meta = "W ${wordIndex + 1}/${wordCount.coerceAtLeast(0)}   $chapterLabel"
            canvas.drawText(meta, left, metaY, textPaint)
            var x = right - 70f
            var i = 0
            stroke.strokeWidth = 1f
            while (x < right) {
                val tall = if (i % 3 == 0) 8f else 4f
                canvas.drawLine(x, h - tall - 1f, x, h - 1f, stroke)
                x += 3f
                i++
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!scrubEnabled) return super.onTouchEvent(event)
        val ratio = ratioForX(event.x)
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                scrubbing = true
                parent?.requestDisallowInterceptTouchEvent(true)
                scrubListener?.onScrubStart()
                emitScrub(ratio, force = true)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (scrubbing) emitScrub(ratio, force = false)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (scrubbing) {
                    scrubbing = false
                    emitScrub(ratio, force = true)
                    scrubListener?.onScrubEnd(ratio)
                }
                return true
            }
        }
        return true
    }

    private fun ratioForX(x: Float): Float {
        val left = 10f
        val right = (width - 10f).coerceAtLeast(left + 1f)
        return Scrub.clampRatio((x - left) / (right - left))
    }

    private fun emitScrub(ratio: Float, force: Boolean) {
        val now = SystemClock.uptimeMillis()
        val moved = kotlin.math.abs(ratio - lastScrubRatio) >= 0.012f
        if (!force && !moved && now - lastScrubAt < 90L) return
        if (!force && now - lastScrubAt < 70L) return
        lastScrubAt = now
        lastScrubRatio = ratio
        scrubListener?.onScrub(ratio)
    }

    private fun buildSpine(left: Float, span: Float, midY: Float, amp: Float) {
        spine.reset()
        val steps = 64
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = left + span * t
            val y = spineY(x, left, span, midY, amp)
            if (i == 0) spine.moveTo(x, y) else spine.lineTo(x, y)
        }
    }

    private fun spineY(x: Float, left: Float, span: Float, midY: Float, amp: Float): Float {
        val t = ((x - left) / span).coerceIn(0f, 1f)
        val wave = sin(t * PI * 2.15).toFloat()
        val ripple = sin(t * PI * 5.4 + 0.7).toFloat() * 0.28f
        return midY + (wave + ripple) * amp
    }

    /** Tiny inline ticks on the pruned (already-read) spine. No branches. */
    private fun drawPrunedTicks(canvas: Canvas, left: Float, span: Float, midY: Float, amp: Float) {
        if (currentPage <= 1) return
        stroke.strokeWidth = 1f
        val marks = (currentPage - 1).coerceAtMost(8)
        for (i in 1..marks) {
            val page = ((i.toFloat() / (marks + 1)) * (currentPage - 1)).toInt().coerceAtLeast(1)
            val t = TimelinePruner.pageProgress(page, pageCount)
            val x = left + span * t
            val y = spineY(x, left, span, midY, amp)
            canvas.drawLine(x, y - 2.5f, x, y + 2.5f, stroke)
        }
    }

    private fun drawUnreadStrands(
        canvas: Canvas,
        left: Float,
        span: Float,
        midY: Float,
        amp: Float,
        topRail: Float,
        botRail: Float
    ) {
        val pages = TimelinePruner.visibleUnreadPages(currentPage, pageCount)
        stroke.strokeWidth = if (compact) 1.0f else 1.15f
        pages.forEachIndexed { i, page ->
            val t = TimelinePruner.pageProgress(page, pageCount)
            val x = left + span * t
            val y = spineY(x, left, span, midY, amp)
            val up = page % 2 == 0
            val reach = if (page % 3 == 0) 0.90f else 0.52f
            val dir = if (up) -1f else 1f
            val rail = if (up) topRail else botRail
            val endY = y + dir * (abs(rail - y) * reach)
            val sway = if (i % 2 == 0) 12f else -11f
            val endX = (x + sway).coerceIn(left + 3f, left + span - 3f)
            branch.reset()
            branch.moveTo(x, y)
            branch.cubicTo(
                x + sway * 0.35f,
                y + dir * 4f,
                endX - sway * 0.2f,
                endY - dir * 3f,
                endX,
                endY
            )
            canvas.drawPath(branch, stroke)
        }
    }

    /** Current page strand, mid-prune: a short highlighted stub at the cursor. */
    private fun drawCurrentPageStub(
        canvas: Canvas,
        left: Float,
        span: Float,
        midY: Float,
        amp: Float,
        topRail: Float,
        botRail: Float
    ) {
        if (currentPage >= pageCount) return
        val t = TimelinePruner.pageProgress(currentPage, pageCount)
        val x = left + span * t
        val y = spineY(x, left, span, midY, amp)
        val up = currentPage % 2 == 0
        val dir = if (up) -1f else 1f
        val rail = if (up) topRail else botRail
        val endY = y + dir * (abs(rail - y) * 0.28f)
        stroke.strokeWidth = 1.6f
        branch.reset()
        branch.moveTo(x, y)
        branch.quadTo(x + 5f, y + dir * 3f, x + 8f, endY)
        canvas.drawPath(branch, stroke)
    }
}
