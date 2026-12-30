package com.tempadrsvp.eink.cover

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Offline e-ink cover processing. Output pixels are only 0 or 255.
 */
object CoverProcessor {
    const val MAX_EDGE = 480

    fun downscale(srcW: Int, srcH: Int, maxEdge: Int = MAX_EDGE): Pair<Int, Int> {
        val edge = max(srcW, srcH).coerceAtLeast(1)
        if (edge <= maxEdge) return srcW.coerceAtLeast(1) to srcH.coerceAtLeast(1)
        val scale = maxEdge / edge.toFloat()
        return (srcW * scale).toInt().coerceAtLeast(1) to (srcH * scale).toInt().coerceAtLeast(1)
    }

    fun fitInside(srcW: Int, srcH: Int, boxW: Int, boxH: Int): Pair<Int, Int> {
        val sw = srcW.coerceAtLeast(1)
        val sh = srcH.coerceAtLeast(1)
        val scale = min(boxW / sw.toFloat(), boxH / sh.toFloat())
        return (sw * scale).toInt().coerceAtLeast(1) to (sh * scale).toInt().coerceAtLeast(1)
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

    /**
     * Red, gold, and cream lettering. On a dark ground the ink is lifted so it
     * stays visible. On a light ground the same ink is darkened so the letters
     * do not wash out into the paper.
     */
    fun chromaticInk(argb: IntArray, gray: IntArray, w: Int, h: Int): IntArray {
        if (w < 3 || h < 3) return gray
        val out = gray.copyOf()
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val i = y * w + x
                val p = argb[i]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                val red = r > 120 && r > g + 18 && r > b + 18
                val warm = min(r, g) > 140 && b < min(r, g) - 18
                if (!red && !warm) continue
                var sum = 0
                for (dy in -1..1) for (dx in -1..1) sum += gray[(y + dy) * w + (x + dx)]
                val local = sum / 9
                out[i] = if (local < 118) {
                    max(gray[i], if (red) (r - 8).coerceAtMost(255) else ((r + g) / 2 + 12).coerceAtMost(255))
                } else {
                    min(gray[i], if (red) 48 else 64)
                }
            }
        }
        return out
    }

    fun autoLevels(gray: IntArray): IntArray {
        if (gray.isEmpty()) return gray
        val hist = IntArray(256)
        gray.forEach { hist[it.coerceIn(0, 255)]++ }
        val cut = (gray.size * 0.02f).toInt().coerceAtLeast(1)
        var lo = 0
        var hi = 255
        var seen = 0
        while (lo < 255 && seen < cut) {
            seen += hist[lo]
            lo++
        }
        seen = 0
        while (hi > 0 && seen < cut) {
            seen += hist[hi]
            hi--
        }
        if (hi - lo < 8) return gray
        val span = (hi - lo).coerceAtLeast(1)
        return IntArray(gray.size) { i ->
            (((gray[i] - lo) * 255) / span).coerceIn(0, 255)
        }
    }

    fun gammaLift(gray: IntArray): IntArray {
        if (gray.isEmpty()) return gray
        val mean = gray.sum() / gray.size.toFloat()
        val gamma = when {
            mean < 78f -> 0.55f
            mean < 110f -> 0.68f
            mean < 138f -> 0.82f
            mean > 200f -> 1.12f
            else -> 1f
        }
        if (gamma == 1f) return gray
        return IntArray(gray.size) { i ->
            ((gray[i] / 255f).pow(gamma) * 255f).roundToInt().coerceIn(0, 255)
        }
    }

    fun localEqualize(gray: IntArray, w: Int, h: Int, tiles: Int = 8, clip: Float = 2.4f): IntArray {
        if (w < 8 || h < 8) return gray
        val tw = tiles.coerceAtLeast(2)
        val th = tiles.coerceAtLeast(2)
        val maps = Array(th) { Array(tw) { IntArray(256) } }
        for (ty in 0 until th) {
            for (tx in 0 until tw) {
                val x0 = tx * w / tw
                val x1 = ((tx + 1) * w / tw).coerceAtLeast(x0 + 1)
                val y0 = ty * h / th
                val y1 = ((ty + 1) * h / th).coerceAtLeast(y0 + 1)
                val hist = IntArray(256)
                var count = 0
                for (y in y0 until y1) {
                    for (x in x0 until x1) {
                        hist[gray[y * w + x].coerceIn(0, 255)]++
                        count++
                    }
                }
                val limit = (clip * count / 256f).toInt().coerceAtLeast(1)
                var overflow = 0
                for (i in 0..255) {
                    if (hist[i] > limit) {
                        overflow += hist[i] - limit
                        hist[i] = limit
                    }
                }
                val bonus = overflow / 256
                val rest = overflow % 256
                for (i in 0..255) hist[i] += bonus
                for (i in 0 until rest) hist[i]++
                val cdf = IntArray(256)
                var run = 0
                for (i in 0..255) {
                    run += hist[i]
                    cdf[i] = run
                }
                val denom = count.coerceAtLeast(1)
                maps[ty][tx] = IntArray(256) { v -> ((cdf[v] * 255f) / denom).roundToInt().coerceIn(0, 255) }
            }
        }
        val out = IntArray(gray.size)
        for (y in 0 until h) {
            val gy = ((y + 0.5f) * th / h) - 0.5f
            val y0 = gy.toInt().coerceIn(0, th - 1)
            val y1 = (y0 + 1).coerceAtMost(th - 1)
            val fy = (gy - y0).coerceIn(0f, 1f)
            for (x in 0 until w) {
                val gx = ((x + 0.5f) * tw / w) - 0.5f
                val x0 = gx.toInt().coerceIn(0, tw - 1)
                val x1 = (x0 + 1).coerceAtMost(tw - 1)
                val fx = (gx - x0).coerceIn(0f, 1f)
                val v = gray[y * w + x].coerceIn(0, 255)
                val a = maps[y0][x0][v]
                val b = maps[y0][x1][v]
                val c = maps[y1][x0][v]
                val d = maps[y1][x1][v]
                val top = a + (b - a) * fx
                val bot = c + (d - c) * fx
                out[y * w + x] = (top + (bot - top) * fy).roundToInt().coerceIn(0, 255)
            }
        }
        return out
    }

    fun sharpen(gray: IntArray, w: Int, h: Int, amount: Float = 0.38f): IntArray {
        if (w < 3 || h < 3) return gray
        val out = gray.copyOf()
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val i = y * w + x
                val blur = (
                    gray[i - w - 1] + gray[i - w] + gray[i - w + 1] +
                        gray[i - 1] + gray[i] + gray[i + 1] +
                        gray[i + w - 1] + gray[i + w] + gray[i + w + 1]
                    ) / 9f
                out[i] = (gray[i] + (gray[i] - blur) * amount).roundToInt().coerceIn(0, 255)
            }
        }
        return out
    }

    fun preserveFlat(gray: IntArray, w: Int, h: Int): IntArray {
        if (w < 3 || h < 3) return gray
        val out = gray.copyOf()
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val i = y * w + x
                var lo = 255
                var hi = 0
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        val v = gray[(y + dy) * w + (x + dx)].coerceIn(0, 255)
                        if (v < lo) lo = v
                        if (v > hi) hi = v
                    }
                }
                if (hi - lo > 26) continue
                val v = gray[i]
                out[i] = when {
                    v < 108 -> 18
                    v > 168 -> 242
                    else -> v
                }
            }
        }
        return out
    }

    fun prepare(gray: IntArray, w: Int, h: Int): IntArray {
        val leveled = autoLevels(gray)
        val lifted = gammaLift(leveled)
        val mean = if (lifted.isEmpty()) 128f else lifted.sum() / lifted.size.toFloat()
        val local = localEqualize(lifted, w, h, tiles = 6, clip = if (mean > 168f) 1.1f else 1.35f)
        val localWeight = if (mean < 120f) 0.28f else if (mean > 168f) 0.14f else 0.20f
        val blended = IntArray(lifted.size) { i ->
            ((local[i] * localWeight) + (lifted[i] * (1f - localWeight))).roundToInt().coerceIn(0, 255)
        }
        val inked = keepInk(blended, w, h)
        val contrasted = contrastBoost(inked, if (mean > 168f) 1.10f else if (mean < 120f) 1.28f else 1.18f)
        val sharp = sharpen(contrasted, w, h, amount = 0.30f)
        return IntArray(sharp.size) { i ->
            val v = sharp[i]
            when {
                v < 28 -> 0
                v > 228 -> 255
                else -> v
            }
        }
    }

    fun keepInk(gray: IntArray, w: Int, h: Int): IntArray {
        if (w < 3 || h < 3) return gray
        val out = gray.copyOf()
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val i = y * w + x
                var sum = 0
                for (dy in -1..1) {
                    for (dx in -1..1) sum += gray[(y + dy) * w + (x + dx)]
                }
                val local = sum / 9
                if (gray[i] + 26 < local) out[i] = (gray[i] - 18).coerceAtLeast(0)
                else if (gray[i] > local + 30) out[i] = (gray[i] + 12).coerceAtMost(255)
            }
        }
        return out
    }

    fun process(gray: IntArray, w: Int, h: Int, style: CoverStyle): IntArray {
        val ready = prepare(gray, w, h)
        return when (style) {
            CoverStyle.ORIGINAL -> ready
            CoverStyle.HALFTONE -> halftone(ready, w, h)
            CoverStyle.DITHER -> bayer(ready, w, h)
            CoverStyle.FS -> {
                val bits = when {
                    titlePage(ready) -> despeckle(threshold(ready, 140), w, h)
                    paperIllustration(ready) -> despeckle(paperBits(ready, w, h), w, h)
                    graphicCover(ready, w, h) || letteringCover(ready, w, h) ->
                        despeckle(adaptive(ready, w, h, radius = 5, bias = 6), w, h)
                    else -> floyd(edgeBoost(sharpen(ready, w, h, 0.22f), w, h), w, h)
                }
                snapInk(bits, ready)
            }
        }
    }

    /**
     * Poster covers have large flat ink or paper fields. Portrait and landscape
     * covers keep midtones, so they stay on Floyd-Steinberg.
     */
    fun graphicCover(gray: IntArray, w: Int = 0, h: Int = 0): Boolean {
        if (gray.isEmpty()) return false
        var mid = 0
        gray.forEach { if (it in 46..210) mid++ }
        if (mid > gray.size * 0.40f) return false
        if (w < 4 || h < 4) return true
        var flat = 0
        var seen = 0
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val i = y * w + x
                var lo = 255
                var hi = 0
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        val v = gray[(y + dy) * w + (x + dx)]
                        if (v < lo) lo = v
                        if (v > hi) hi = v
                    }
                }
                seen++
                if (hi - lo < 18) flat++
            }
        }
        return flat > seen * 0.42f
    }

    /**
     * Covers whose readable content is lettering. Floyd-Steinberg turns thin
     * strokes into noise at the shelf size, so these stay on a tight adaptive cut.
     */
    fun letteringCover(gray: IntArray, w: Int, h: Int): Boolean {
        if (w < 8 || h < 8 || gray.isEmpty()) return false
        var edges = 0
        var seen = 0
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val i = y * w + x
                val mag = abs(gray[i + 1] - gray[i - 1]) + abs(gray[i + w] - gray[i - w])
                seen++
                if (mag > 48) edges++
            }
        }
        return edges > seen * 0.16f && edges < seen * 0.42f
    }

    /**
     * Illustrated covers on cream or white paper. Floyd-Steinberg turns that
     * paper into noise, so the light field stays white and only the drawing is dithered.
     */
    fun paperIllustration(gray: IntArray): Boolean {
        if (gray.isEmpty()) return false
        var light = 0
        var dark = 0
        gray.forEach {
            if (it > 168) light++
            if (it < 92) dark++
        }
        val mean = gray.sum() / gray.size.toFloat()
        return mean > 142f && light > gray.size * 0.34f && dark > gray.size * 0.04f
    }

    fun paperBits(gray: IntArray, w: Int, h: Int): IntArray {
        val prepared = IntArray(gray.size) { i ->
            val v = gray[i]
            when {
                v > 178 -> 255
                v < 78 -> 0
                else -> v
            }
        }
        return floyd(prepared, w, h)
    }

    /** Cream title pages keep dark lettering on a light field. */
    fun titlePage(gray: IntArray): Boolean {
        if (gray.isEmpty()) return false
        var dark = 0
        var light = 0
        var mid = 0
        gray.forEach {
            when {
                it < 96 -> dark++
                it > 176 -> light++
                else -> mid++
            }
        }
        return light > gray.size * 0.52f && dark > gray.size * 0.03f && mid < gray.size * 0.34f
    }

    fun threshold(gray: IntArray, cut: Int): IntArray =
        IntArray(gray.size) { i -> if (gray[i] < cut) 0 else 255 }

    fun snapInk(bits: IntArray, ready: IntArray): IntArray {
        val out = bits.copyOf()
        for (i in out.indices) {
            val v = ready[i]
            if (v < 32) out[i] = 0
            else if (v > 228) out[i] = 255
        }
        return out
    }

    fun adaptive(gray: IntArray, w: Int, h: Int, radius: Int = 6, bias: Int = 7): IntArray {
        if (w < 3 || h < 3) return IntArray(gray.size) { if (gray[it] < 128) 0 else 255 }
        val integral = LongArray((w + 1) * (h + 1))
        for (y in 1..h) {
            var row = 0L
            for (x in 1..w) {
                row += gray[(y - 1) * w + (x - 1)].coerceIn(0, 255)
                integral[y * (w + 1) + x] = integral[(y - 1) * (w + 1) + x] + row
            }
        }
        val out = IntArray(gray.size)
        for (y in 0 until h) {
            val y0 = (y - radius).coerceAtLeast(0)
            val y1 = (y + radius).coerceAtMost(h - 1)
            for (x in 0 until w) {
                val x0 = (x - radius).coerceAtLeast(0)
                val x1 = (x + radius).coerceAtMost(w - 1)
                val area = (x1 - x0 + 1) * (y1 - y0 + 1)
                val sum = integral[(y1 + 1) * (w + 1) + (x1 + 1)] -
                    integral[y0 * (w + 1) + (x1 + 1)] -
                    integral[(y1 + 1) * (w + 1) + x0] +
                    integral[y0 * (w + 1) + x0]
                val mean = (sum / area).toInt()
                out[y * w + x] = if (gray[y * w + x] < mean - bias) 0 else 255
            }
        }
        return out
    }

    fun despeckle(bits: IntArray, w: Int, h: Int): IntArray {
        if (w < 3 || h < 3) return bits
        val out = bits.copyOf()
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val i = y * w + x
                var ink = 0
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        if (dx == 0 && dy == 0) continue
                        if (bits[(y + dy) * w + (x + dx)] == 0) ink++
                    }
                }
                if (bits[i] == 0 && ink == 0) out[i] = 255
                if (bits[i] == 255 && ink >= 8) out[i] = 0
            }
        }
        return out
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
                if (mag > 42) out[i] = (gray[i] - 22).coerceAtLeast(0)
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

    fun contrastBoost(gray: IntArray, amount: Float = 1.15f): IntArray {
        return IntArray(gray.size) { i ->
            val v = gray[i]
            min(255, max(0, ((v - 128) * amount + 128).toInt()))
        }
    }
}
