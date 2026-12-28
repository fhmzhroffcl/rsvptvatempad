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
 * Compact home command strip. One hairline, no boxed buttons.
 * ARCHIVE is the active tab and inverts.
 */
class MenuBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    fun interface Listener {
        fun onMenu(item: String)
    }

    private val paint = Paint().apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        isAntiAlias = false
        isFakeBoldText = true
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

    var palette: Palette = Palette.LIGHT
        set(value) {
            field = value
            invalidate()
        }

    var listener: Listener? = null
    var activeKey: String = "ARCHIVE"

    fun labels(): Array<String> = arrayOf(
        L10n.org(),
        L10n.archive(),
        L10n.importLabel(),
        L10n.resume(),
        L10n.set()
    )

    fun keys(): Array<String> = arrayOf("TVA", "ARCHIVE", "IMPORT", "RESUME", "SET")

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = (42 * resources.displayMetrics.density).toInt().coerceAtLeast(38)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(palette.bg)
        val w = width.toFloat()
        val h = height.toFloat()
        rule.color = palette.fg
        fill.color = palette.fg
        canvas.drawLine(0f, 1f, w, 1f, rule)
        val labels = labels()
        val keys = keys()
        val slot = w / labels.size
        val d = resources.displayMetrics.density
        labels.forEachIndexed { i, label ->
            val left = i * slot
            val right = left + slot
            val active = keys[i] == activeKey
            val ink = if (active) palette.bg else palette.fg
            if (active) canvas.drawRect(left, 2f, right, h, fill)
            if (i > 0) canvas.drawLine(left, 4f, left, h - 4f, rule)
            val icon = when (keys[i]) {
                "ARCHIVE" -> StrokeIcon.LIBRARY
                "SET" -> StrokeIcon.SETTINGS
                else -> null
            }
            paint.color = ink
            val maxLabel = slot - if (icon != null) 36f * d else 12f
            TextFit.sizeFor(paint, label, maxLabel, 12f * d, 8f * d)
            val labelW = paint.measureText(label)
            if (icon != null) {
                val iconSize = 16f * d
                val gap = 6f
                val group = iconSize + gap + labelW
                val start = (left + right) / 2f - group / 2f
                BrandIcons.draw(
                    this,
                    canvas,
                    icon,
                    RectF(start, (h - iconSize) / 2f, start + iconSize, (h + iconSize) / 2f),
                    ink
                )
                canvas.drawText(label, start + iconSize + gap + labelW / 2f, h * 0.66f, paint)
            } else {
                canvas.drawText(label, (left + right) / 2f, h * 0.66f, paint)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            val keys = keys()
            val slot = width / keys.size.toFloat()
            val idx = (event.x / slot).toInt().coerceIn(0, keys.lastIndex)
            listener?.onMenu(keys[idx])
            return true
        }
        return true
    }
}
