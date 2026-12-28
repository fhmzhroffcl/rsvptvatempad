package com.tempadrsvp.eink.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.tempadrsvp.eink.i18n.L10n

/** Top TVA terminal header for the book-cover archive. */
class HomeHeaderView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    fun interface LangListener {
        fun onToggleLanguage()
    }

    private val logoPaint = Paint().apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
        isAntiAlias = false
        isFakeBoldText = true
    }
    private val titlePaint = Paint().apply {
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.LEFT
        isAntiAlias = false
    }
    private val bar = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = false
    }
    private val stroke = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        isAntiAlias = false
    }

    var palette: Palette = Palette.LIGHT
        set(value) {
            field = value
            invalidate()
        }

    var langListener: LangListener? = null
    var folderLabel: String = "/storage/emulated/0/Books"
    var countLabel: String = "0 FILES"

    fun bind(folder: String, count: Int) {
        folderLabel = folder
        countLabel = L10n.files(count)
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = (38 * resources.displayMetrics.density).toInt().coerceAtLeast(34)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(palette.bg)
        val w = width.toFloat()
        val h = height.toFloat()
        logoPaint.color = palette.fg
        titlePaint.color = palette.fg
        bar.color = palette.fg
        stroke.color = palette.fg
        logoPaint.textSize = h * 0.42f
        titlePaint.textSize = h * 0.26f

        canvas.drawText(L10n.org(), 8f, h * 0.48f, logoPaint)
        val logoW = logoPaint.measureText(L10n.org())
        val tag = "[${L10n.langToggle()}]"
        titlePaint.textAlign = Paint.Align.RIGHT
        titlePaint.textSize = h * 0.28f
        val tagW = titlePaint.measureText(tag)
        canvas.drawText(tag, w - 8f, h * 0.42f, titlePaint)
        titlePaint.textAlign = Paint.Align.LEFT
        canvas.drawRect(16f + logoW, h * 0.22f, w - tagW - 20f, h * 0.40f, bar)

        val archive = "${L10n.archive()}  $countLabel"
        TextFit.sizeFor(titlePaint, archive, w * 0.55f, h * 0.26f, 9f)
        canvas.drawText(archive, 8f, h * 0.88f, titlePaint)
        titlePaint.textAlign = Paint.Align.RIGHT
        val folder = folderLabel.takeLast(28)
        TextFit.sizeFor(titlePaint, folder, w * 0.42f, h * 0.26f, 8f)
        canvas.drawText(folder, w - 8f, h * 0.88f, titlePaint)
        titlePaint.textAlign = Paint.Align.LEFT
        canvas.drawLine(6f, h - 1.5f, w - 6f, h - 1.5f, stroke)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP && event.x > width - 96f && event.y < height * 0.62f) {
            langListener?.onToggleLanguage()
            return true
        }
        return true
    }
}
