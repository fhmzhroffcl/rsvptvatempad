package com.tempadrsvp.eink.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import com.tempadrsvp.eink.R

/** Official RSVP TemPad vectors, tinted to the e-ink ink color. */
object BrandIcons {
    private val cache = HashMap<Int, Drawable>()

    fun draw(view: View, canvas: Canvas, icon: StrokeIcon, box: RectF, color: Int) {
        val id = res(icon)
        val drawable = cache.getOrPut(id) {
            view.context.getDrawable(id)?.mutate()
                ?: return
        }
        drawable.setTint(color)
        drawable.setTintMode(PorterDuff.Mode.SRC_IN)
        val size = minOf(box.width(), box.height())
        val left = (box.centerX() - size / 2f).toInt()
        val top = (box.centerY() - size / 2f).toInt()
        drawable.setBounds(left, top, left + size.toInt(), top + size.toInt())
        drawable.draw(canvas)
    }

    fun bitmap(view: View, dark: Boolean, kind: MarkKind): Bitmap {
        val id = when (kind) {
            MarkKind.MARK -> if (dark) R.drawable.brand_mark_white else R.drawable.brand_mark_eink
            MarkKind.LOCKUP -> if (dark) R.drawable.brand_lockup_stacked_white else R.drawable.brand_lockup_stacked_black
            MarkKind.WORDMARK -> if (dark) R.drawable.brand_wordmark_white else R.drawable.brand_wordmark_black
        }
        val opts = BitmapFactory.Options().apply { inScaled = false }
        return BitmapFactory.decodeResource(view.resources, id, opts)
    }

    private fun res(icon: StrokeIcon): Int = when (icon) {
        StrokeIcon.PLAY -> R.drawable.ic_play
        StrokeIcon.PAUSE -> R.drawable.ic_pause
        StrokeIcon.FASTER -> R.drawable.ic_faster
        StrokeIcon.SLOWER -> R.drawable.ic_slower
        StrokeIcon.BACK_WORD -> R.drawable.ic_back_word
        StrokeIcon.CHAPTER -> R.drawable.ic_chapter
        StrokeIcon.BOOKMARK -> R.drawable.ic_bookmark
        StrokeIcon.SETTINGS -> R.drawable.ic_settings
        StrokeIcon.LIBRARY -> R.drawable.ic_library
    }
}

enum class MarkKind { MARK, LOCKUP, WORDMARK }

/** Draws a 1-bit mark with clear space and no frame. */
class BrandMarkView @JvmOverloads constructor(
    context: android.content.Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {
    var kind: MarkKind = MarkKind.MARK
    var palette: Palette = Palette.LIGHT
        set(value) {
            field = value
            bitmap = null
            invalidate()
        }
    private var bitmap: Bitmap? = null
    private val paint = Paint().apply {
        isFilterBitmap = false
        isAntiAlias = false
    }

    override fun onDraw(canvas: Canvas) {
        val bmp = bitmap ?: BrandIcons.bitmap(this, palette.bg == android.graphics.Color.BLACK, kind).also { bitmap = it }
        val pad = minOf(width, height) * 0.08f
        val availW = width - pad * 2
        val availH = height - pad * 2
        val scale = minOf(availW / bmp.width, availH / bmp.height)
        val dw = bmp.width * scale
        val dh = bmp.height * scale
        val left = (width - dw) / 2f
        val top = (height - dh) / 2f
        canvas.drawBitmap(bmp, null, RectF(left, top, left + dw, top + dh), paint)
    }
}
