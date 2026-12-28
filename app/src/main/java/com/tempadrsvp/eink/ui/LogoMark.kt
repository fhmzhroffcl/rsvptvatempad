package com.tempadrsvp.eink.ui

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.tempadrsvp.eink.brand.LogoGeometry
import com.tempadrsvp.eink.brand.Op

/** Draws one logo direction as a crisp 1-bit stroke. Anti-alias stays off. */
object LogoMark {
    private val paint = Paint().apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        isAntiAlias = false
        isDither = false
        isFilterBitmap = false
    }
    private val cache = HashMap<String, Path>()

    fun draw(canvas: Canvas, strokes: List<LogoGeometry.Stroke>, box: RectF, color: Int) {
        val size = minOf(box.width(), box.height())
        if (size <= 0f) return
        val scale = size / 100f
        canvas.save()
        canvas.translate(box.centerX() - size / 2f, box.centerY() - size / 2f)
        canvas.scale(scale, scale)
        paint.color = color
        for (stroke in strokes) {
            paint.strokeWidth = stroke.width
            canvas.drawPath(path(stroke.path), paint)
        }
        canvas.restore()
    }

    private fun path(d: String): Path {
        return cache.getOrPut(d) {
            val path = Path()
            for (op in LogoGeometry.walk(d)) {
                when (op) {
                    is Op.Move -> path.moveTo(op.x, op.y)
                    is Op.Line -> path.lineTo(op.x, op.y)
                    is Op.Cubic -> path.cubicTo(op.x1, op.y1, op.x2, op.y2, op.x, op.y)
                }
            }
            path
        }
    }
}
