package com.tempadrsvp.eink.cover

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Offline e-ink cover processing. Output pixels are only 0 or 255.
 */
object CoverProcessor {
    const val MAX_EDGE = 240

    fun downscale(srcW: Int, srcH: Int, maxEdge: Int = MAX_EDGE): Pair<Int, Int> {
        val edge = max(srcW, srcH).coerceAtLeast(1)
        if (edge <= maxEdge) return srcW.coerceAtLeast(1) to srcH.coerceAtLeast(1)
        val scale = maxEdge / edge.toFloat()
        return (srcW * scale).toInt().coerceAtLeast(1) to (srcH * scale).toInt().coerceAtLeast(1)
    }

    fun grayscale(argb: IntArray): IntArray {
        val out = IntArray(argb.size)
        for (i in argb.indices) {
            val p = argb[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            out[i] = (r * 30 + g * 59 + b * 11) / 100
        }
        return out
    }

    fun autoLevels(gray: IntArray): IntArray {
        if (gray.isEmpty()) return gray
        var lo = 255
        var hi = 0
        gray.forEach { v ->
            if (v < lo) lo = v
            if (v > hi) hi = v
        }
        if (hi - lo < 8) return gray
        val span = (hi - lo).coerceAtLeast(1)
        return IntArray(gray.size) { i ->
            (((gray[i] - lo) * 255) / span).coerceIn(0, 255)
        }
    }

    fun process(gray: IntArray, w: Int, h: Int, style: CoverStyle): IntArray {
        val leveled = autoLevels(gray)
        return when (style) {
            CoverStyle.ORIGINAL -> leveled
            CoverStyle.HALFTONE -> halftone(leveled, w, h)
            CoverStyle.DITHER -> bayer(leveled, w, h)
            CoverStyle.FS -> floyd(edgeBoost(leveled, w, h), w, h)
        }
    }

    fun isOneBit(pixels: IntArray): Boolean = pixels.all { it == 0 || it == 255 }

    private fun halftone(gray: IntArray, w: Int, h: Int): IntArray {
        val out = IntArray(gray.size)
        val angle = PI / 4.0
        val cell = 4.0
        val ca = cos(angle)
        val sa = sin(angle)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val rx = x * ca + y * sa
                val ry = -x * sa + y * ca
                val cx = ((rx / cell).toInt() + 0.5) * cell
                val cy = ((ry / cell).toInt() + 0.5) * cell
                val dist = hypot(rx - cx, ry - cy)
                val darkness = 1.0 - gray[y * w + x] / 255.0
                val radius = darkness * cell * 0.72
                out[y * w + x] = if (dist < radius) 0 else 255
            }
        }
        return out
    }

    private val BAYER = arrayOf(
        intArrayOf(0, 32, 8, 40, 2, 34, 10, 42),
        intArrayOf(48, 16, 56, 24, 50, 18, 58, 26),
        intArrayOf(12, 44, 4, 36, 14, 46, 6, 38),
        intArrayOf(60, 28, 52, 20, 62, 30, 54, 22),
        intArrayOf(3, 35, 11, 43, 1, 33, 9, 41),
        intArrayOf(51, 19, 59, 27, 49, 17, 57, 25),
        intArrayOf(15, 47, 7, 39, 13, 45, 5, 37),
        intArrayOf(63, 31, 55, 23, 61, 29, 53, 21)
    )

    private fun bayer(gray: IntArray, w: Int, h: Int): IntArray {
        val out = IntArray(gray.size)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val threshold = (BAYER[y and 7][x and 7] * 255) / 64
                out[y * w + x] = if (gray[y * w + x] < threshold) 0 else 255
            }
        }
        return out
    }

    private fun edgeBoost(gray: IntArray, w: Int, h: Int): IntArray {
        val out = gray.copyOf()
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val i = y * w + x
                val gx = gray[i + 1] - gray[i - 1]
                val gy = gray[i + w] - gray[i - w]
                val mag = abs(gx) + abs(gy)
                if (mag > 48) out[i] = (gray[i] - 28).coerceAtLeast(0)
            }
        }
        return out
    }

    private fun floyd(gray: IntArray, w: Int, h: Int): IntArray {
        val buf = FloatArray(gray.size) { gray[it].toFloat() }
        val out = IntArray(gray.size)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val i = y * w + x
                val old = buf[i]
                val neu = if (old < 128f) 0f else 255f
                out[i] = neu.toInt()
                val err = old - neu
                if (x + 1 < w) buf[i + 1] += err * 7f / 16f
                if (y + 1 < h) {
                    if (x > 0) buf[i + w - 1] += err * 3f / 16f
                    buf[i + w] += err * 5f / 16f
                    if (x + 1 < w) buf[i + w + 1] += err * 1f / 16f
                }
            }
        }
        return out
    }

    fun contrastBoost(gray: IntArray): IntArray {
        return IntArray(gray.size) { i ->
            val v = gray[i]
            min(255, max(0, ((v - 128) * 1.15f + 128).toInt()))
        }
    }
}
