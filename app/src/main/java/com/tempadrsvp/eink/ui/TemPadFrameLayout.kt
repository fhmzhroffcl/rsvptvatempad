package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.widget.FrameLayout

/**
 * Chamfered TVA TemPad outer frame with corner ticks.
 * Drawn as static chrome; children sit inside the inset.
 */
class TemPadFrameLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val path = Path()

    var palette: Palette = Palette.LIGHT
        set(value) {
            field = value
            setBackgroundColor(value.bg)
            invalidate()
        }

    init {
        setWillNotDraw(false)
        setBackgroundColor(palette.bg)
        val pad = (10 * resources.displayMetrics.density).toInt()
        setPadding(pad, pad, pad, pad)
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        drawFrame(canvas)
    }

    private fun drawFrame(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val inset = 3f
        val chamfer = 14f
        stroke.color = palette.fg
        fill.color = palette.fg

        path.reset()
        path.moveTo(inset + chamfer, inset)
        path.lineTo(w - inset - chamfer, inset)
        path.lineTo(w - inset, inset + chamfer)
        path.lineTo(w - inset, h - inset - chamfer)
        path.lineTo(w - inset - chamfer, h - inset)
        path.lineTo(inset + chamfer, h - inset)
        path.lineTo(inset, h - inset - chamfer)
        path.lineTo(inset, inset + chamfer)
        path.close()
        canvas.drawPath(path, stroke)

        // inner hairline
        val inset2 = 7f
        val chamfer2 = 10f
        path.reset()
        path.moveTo(inset2 + chamfer2, inset2)
        path.lineTo(w - inset2 - chamfer2, inset2)
        path.lineTo(w - inset2, inset2 + chamfer2)
        path.lineTo(w - inset2, h - inset2 - chamfer2)
        path.lineTo(w - inset2 - chamfer2, h - inset2)
        path.lineTo(inset2 + chamfer2, h - inset2)
        path.lineTo(inset2, h - inset2 - chamfer2)
        path.lineTo(inset2, inset2 + chamfer2)
        path.close()
        stroke.strokeWidth = 1f
        canvas.drawPath(path, stroke)
        stroke.strokeWidth = 2f

        // corner triangles
        drawCorner(canvas, inset + 2f, inset + 2f, 1, 1)
        drawCorner(canvas, w - inset - 2f, inset + 2f, -1, 1)
        drawCorner(canvas, inset + 2f, h - inset - 2f, 1, -1)
        drawCorner(canvas, w - inset - 2f, h - inset - 2f, -1, -1)
    }

    private fun drawCorner(canvas: Canvas, x: Float, y: Float, sx: Int, sy: Int) {
        path.reset()
        path.moveTo(x, y)
        path.lineTo(x + 10f * sx, y)
        path.lineTo(x, y + 10f * sy)
        path.close()
        canvas.drawPath(path, fill)
    }
}
