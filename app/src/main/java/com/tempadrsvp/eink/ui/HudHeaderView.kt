package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.tempadrsvp.eink.i18n.L10n
import com.tempadrsvp.eink.text.CjkDraw
import com.tempadrsvp.eink.text.CjkFonts

class HudHeaderView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
    }
    private val linePaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
    }

    var palette: Palette = Palette.LIGHT
        set(value) {
            field = value
            invalidate()
        }

    fun interface LangListener {
        fun onToggleLanguage()
    }

    var langListener: LangListener? = null
    var title: String = "TIME VARIANCE AUTHORITY"
    var subtitle: String = "TEMPAD // RSVP-04"
    var telemetry: String = "STANDBY  800x480 E-INK"

    fun bind(title: String, subtitle: String, telemetry: String) {
        this.title = title
        this.subtitle = subtitle
        this.telemetry = telemetry
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = (52 * resources.displayMetrics.density).toInt().coerceAtLeast(48)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(palette.bg)
        CjkFonts.ensure()
        val w = width.toFloat()
        val h = height.toFloat()
        titlePaint.color = palette.fg
        subPaint.color = palette.fg
        linePaint.color = palette.fg
        titlePaint.textSize = h * 0.32f
        subPaint.textSize = h * 0.20f
        TextFit.sizeFor(titlePaint, title, w - 90f, h * 0.32f, 10f)

        CjkDraw.draw(canvas, title, w / 2f, h * 0.34f, titlePaint)
        subPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("[${L10n.langToggle()}]", w - 8f, h * 0.28f, subPaint)
        subPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(subtitle, w / 2f, h * 0.60f, subPaint)
        canvas.drawText(telemetry, w / 2f, h * 0.86f, subPaint)

        canvas.drawLine(8f, h - 2f, w - 8f, h - 2f, linePaint)
        // side ticks
        var x = 12f
        while (x < 48f) {
            canvas.drawLine(x, 4f, x, 12f, linePaint)
            canvas.drawLine(w - x, 4f, w - x, 12f, linePaint)
            x += 6f
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP && event.x > width - 72f && event.y < height * 0.45f) {
            langListener?.onToggleLanguage()
            return true
        }
        return super.onTouchEvent(event)
    }
}
