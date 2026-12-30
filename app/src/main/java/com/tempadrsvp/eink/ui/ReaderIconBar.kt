package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.tempadrsvp.eink.i18n.L10n

/**
 * Borderless reader instrument strip. Hairlines bound the row; vertical rules
 * split Archive | transport | chapter | mode.
 */
class ReaderIconBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    interface Listener {
        fun onAction(id: String)
        fun onLongAction(id: String) {}
    }

    private val rule = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        isAntiAlias = false
    }
    private val fill = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = false
    }
    private val text = Paint().apply {
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
        isAntiAlias = false
    }

    var palette: Palette = Palette.LIGHT
        set(value) {
            field = value
            invalidate()
        }
    var listener: Listener? = null
    var playing: Boolean = false
        set(value) {
            field = value
            invalidate()
        }
    var bookmarked: Boolean = false
        set(value) {
            field = value
            invalidate()
        }
    var wpm: Int = 260
        set(value) {
            field = value
            invalidate()
        }
    var modeBadge: String = "ORP·1W"
        set(value) {
            field = value
            invalidate()
        }

    private data class Slot(
        val id: String,
        val icon: StrokeIcon?,
        val label: String,
        val group: Int,
        val active: Boolean
    )

    private fun slots(): List<Slot> = listOf(
        Slot("ARCHIVE", StrokeIcon.LIBRARY, L10n.archive(), 0, false),
        Slot("PLAY", if (playing) StrokeIcon.PAUSE else StrokeIcon.PLAY, if (playing) L10n.pause() else L10n.play(), 1, playing),
        Slot("SLOWER", StrokeIcon.SLOWER, L10n.t("SLOW", "LAMBAT"), 1, false),
        Slot("WPM", null, wpm.toString(), 1, false),
        Slot("FASTER", StrokeIcon.FASTER, L10n.t("FAST", "LAJU"), 1, false),
        Slot("BACK", StrokeIcon.BACK_WORD, L10n.t("BACK", "BALIK"), 1, false),
        Slot("CHAPTER", StrokeIcon.CHAPTER, L10n.t("CHAP", "BAB"), 2, false),
        Slot("MARK", StrokeIcon.BOOKMARK, L10n.bookmarks(), 2, bookmarked),
        Slot("MODE", null, modeBadge, 3, false),
        Slot("CLR", null, "CLR", 3, false),
        Slot("SET", StrokeIcon.SETTINGS, L10n.set(), 3, false)
    )

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = (46 * resources.displayMetrics.density).toInt().coerceAtLeast(42)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(palette.bg)
        rule.color = palette.fg
        fill.color = palette.fg
        val items = slots()
        val h = height.toFloat()
        val slot = width / items.size.toFloat()
        val d = resources.displayMetrics.density
        canvas.drawLine(0f, 1f, width.toFloat(), 1f, rule)
        canvas.drawLine(0f, h - 1.5f, width.toFloat(), h - 1.5f, rule)
        items.forEachIndexed { i, item ->
            val left = i * slot
            val right = left + slot
            val ink = if (item.active) palette.bg else palette.fg
            if (item.active) canvas.drawRect(left, 2f, right, h - 2f, fill)
            text.color = ink
            if (item.icon != null) {
                val iconBox = RectF(left + 6f, 3f, right - 6f, h * 0.62f)
                BrandIcons.draw(this, canvas, item.icon, iconBox, ink)
                TextFit.sizeFor(text, item.label, slot - 4f, 8.5f * d, 6.5f * d)
                canvas.drawText(item.label, (left + right) / 2f, h - 5f, text)
            } else {
                TextFit.sizeFor(text, item.label, slot - 4f, 11f * d, 7.5f * d)
                canvas.drawText(item.label, (left + right) / 2f, h * 0.58f, text)
            }
            val next = items.getOrNull(i + 1)
            if (next != null && next.group != item.group) {
                canvas.drawLine(right, 4f, right, h - 4f, rule)
            }
        }
    }

    private var downAt = 0L
    private var downId = ""

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val items = slots()
        val slot = width / items.size.toFloat()
        val idx = (event.x / slot).toInt().coerceIn(0, items.lastIndex)
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                downAt = event.eventTime
                downId = items[idx].id
            }
            MotionEvent.ACTION_UP -> {
                val id = items[idx].id
                val held = event.eventTime - downAt
                if (held >= 450L && (id == "MARK" || id == "CHAPTER")) {
                    listener?.onLongAction(id)
                } else {
                    listener?.onAction(id)
                }
            }
        }
        return true
    }
}
