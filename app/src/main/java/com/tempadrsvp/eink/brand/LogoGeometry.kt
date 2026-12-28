package com.tempadrsvp.eink.brand

/**
 * Direction A / B / C from rsvp-reader-brand/source/build.py.
 * Stroke widths are the e-ink hairline: master width 1.6 times 1.4, rounded
 * the same way build.py writes the 1-bit SVGs. No glow.
 */
object LogoGeometry {
    const val FRAME_MS = 400L

    data class Stroke(val path: String, val width: Float)

    private fun eink(multiplier: Double): Float {
        val raw = 1.6 * multiplier * 1.4
        return (kotlin.math.round(raw * 100.0) / 100.0).toFloat()
    }

    val MARK = listOf(
        Stroke("M6 57C24 57 32 50 50 50S76 43 94 43", eink(1.0)),
        Stroke("M72 46.5C78 45 82 38 92 30", eink(1.0)),
        Stroke("M28 53.5C36 54 40 62 44 68", eink(1.0)),
        Stroke("M46.6 71.8L48.4 74.6", eink(1.0)),
        Stroke("M50 33V42M50 58V67", eink(1.0)),
        Stroke("M50 50h.01", eink(2.4))
    )

    val LOOP = listOf(
        Stroke(
            "M6 62C24 62 38 62 47 54C58 44 62 30 52 26C42 22 34 32 40 42C46 52 56 58 72 60C76 60.5 79 60.8 82 61",
            eink(1.0)
        ),
        Stroke("M86.5 61.2h2.5M92.5 61.4h1", eink(1.0)),
        Stroke("M43.8 62V70", eink(1.0)),
        Stroke("M43.8 49.6h.01", eink(2.4))
    )

    val STREAM = listOf(
        Stroke("M8 50h7M20 50h10M35 50h8", eink(1.0)),
        Stroke("M50 34V43M50 57V66", eink(1.0)),
        Stroke("M46 50h8", eink(1.4)),
        Stroke("M58 50h9M72 50h6M83 50h4M91 50h1", eink(1.0)),
        Stroke("M8 58C30 58 40 62 50 62S74 58 92 58", eink(0.5))
    )

    val DIRECTIONS = listOf(MARK, LOOP, STREAM)

    fun walk(d: String): List<Op> {
        val tokens = tokenize(d)
        val ops = ArrayList<Op>()
        var i = 0
        var cx = 0f
        var cy = 0f
        var prev = ' '
        var ctrlX = 0f
        var ctrlY = 0f
        fun num(): Float = tokens[i++].toFloat()
        while (i < tokens.size) {
            val head = tokens[i]
            val explicit = head.length == 1 && head[0].isLetter()
            val cmd = if (explicit) {
                i++
                head[0]
            } else {
                if (prev == 'M') 'L' else prev
            }
            when (cmd) {
                'M' -> {
                    cx = num()
                    cy = num()
                    ops.add(Op.Move(cx, cy))
                }
                'L' -> {
                    cx = num()
                    cy = num()
                    ops.add(Op.Line(cx, cy))
                }
                'V' -> {
                    cy = num()
                    ops.add(Op.Line(cx, cy))
                }
                'h' -> {
                    cx += num()
                    ops.add(Op.Line(cx, cy))
                }
                'C' -> {
                    val x1 = num()
                    val y1 = num()
                    val x2 = num()
                    val y2 = num()
                    val x = num()
                    val y = num()
                    ops.add(Op.Cubic(x1, y1, x2, y2, x, y))
                    ctrlX = x2
                    ctrlY = y2
                    cx = x
                    cy = y
                }
                'S' -> {
                    val x2 = num()
                    val y2 = num()
                    val x = num()
                    val y = num()
                    val smooth = prev == 'C' || prev == 'S'
                    val x1 = if (smooth) 2f * cx - ctrlX else cx
                    val y1 = if (smooth) 2f * cy - ctrlY else cy
                    ops.add(Op.Cubic(x1, y1, x2, y2, x, y))
                    ctrlX = x2
                    ctrlY = y2
                    cx = x
                    cy = y
                }
                else -> error("unsupported path command $cmd")
            }
            prev = cmd
        }
        return ops
    }

    private fun tokenize(d: String): List<String> {
        val out = ArrayList<String>()
        var i = 0
        while (i < d.length) {
            val c = d[i]
            when {
                c.isWhitespace() || c == ',' -> i++
                c.isLetter() -> {
                    out.add(c.toString())
                    i++
                }
                else -> {
                    val start = i
                    if (c == '+' || c == '-') i++
                    var sawDot = c == '.'
                    var sawDigit = false
                    if (c == '.') i++
                    while (i < d.length) {
                        val ch = d[i]
                        when {
                            ch.isDigit() -> {
                                sawDigit = true
                                i++
                            }
                            ch == '.' && !sawDot -> {
                                sawDot = true
                                i++
                            }
                            else -> break
                        }
                    }
                    if (!sawDigit) error("bad number in $d")
                    out.add(d.substring(start, i))
                }
            }
        }
        return out
    }
}

sealed class Op {
    data class Move(val x: Float, val y: Float) : Op()
    data class Line(val x: Float, val y: Float) : Op()
    data class Cubic(
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float,
        val x: Float,
        val y: Float
    ) : Op()
}
