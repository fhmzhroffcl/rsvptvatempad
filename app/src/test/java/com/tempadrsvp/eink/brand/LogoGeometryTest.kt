package com.tempadrsvp.eink.brand

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LogoGeometryTest {
    @Test
    fun einkWeightsMatchTheOneBitSvgs() {
        assertEquals(2.24f, LogoGeometry.MARK[0].width)
        assertEquals(2.24f, LogoGeometry.LOOP[0].width)
        assertEquals(5.38f, LogoGeometry.MARK[5].width)
        assertEquals(5.38f, LogoGeometry.LOOP[3].width)
        assertEquals(3.14f, LogoGeometry.STREAM[2].width)
        assertEquals(1.12f, LogoGeometry.STREAM[4].width)
    }

    @Test
    fun pathsAreTheBuildScriptGeometry() {
        assertEquals("M6 57C24 57 32 50 50 50S76 43 94 43", LogoGeometry.MARK[0].path)
        assertEquals("M72 46.5C78 45 82 38 92 30", LogoGeometry.MARK[1].path)
        assertEquals("M28 53.5C36 54 40 62 44 68", LogoGeometry.MARK[2].path)
        assertEquals("M46.6 71.8L48.4 74.6", LogoGeometry.MARK[3].path)
        assertEquals("M50 33V42M50 58V67", LogoGeometry.MARK[4].path)
        assertEquals("M50 50h.01", LogoGeometry.MARK[5].path)
        assertEquals(
            "M6 62C24 62 38 62 47 54C58 44 62 30 52 26C42 22 34 32 40 42C46 52 56 58 72 60C76 60.5 79 60.8 82 61",
            LogoGeometry.LOOP[0].path
        )
        assertEquals("M86.5 61.2h2.5M92.5 61.4h1", LogoGeometry.LOOP[1].path)
        assertEquals("M8 50h7M20 50h10M35 50h8", LogoGeometry.STREAM[0].path)
        assertEquals("M58 50h9M72 50h6M83 50h4M91 50h1", LogoGeometry.STREAM[3].path)
        assertEquals("M8 58C30 58 40 62 50 62S74 58 92 58", LogoGeometry.STREAM[4].path)
        assertEquals(3, LogoGeometry.DIRECTIONS.size)
    }

    @Test
    fun frameIntervalIsEinkStepped() {
        assertTrue(LogoGeometry.FRAME_MS in 350L..450L)
    }

    @Test
    fun smoothCubicReflectsThePreviousControl() {
        val ops = LogoGeometry.walk(LogoGeometry.MARK[0].path)
        val smooth = ops[2] as Op.Cubic
        assertEquals(68f, smooth.x1)
        assertEquals(50f, smooth.y1)
        assertEquals(76f, smooth.x2)
        assertEquals(43f, smooth.y2)
        assertEquals(94f, smooth.x)
        assertEquals(43f, smooth.y)

        val stream = LogoGeometry.walk(LogoGeometry.STREAM[4].path)
        val base = stream[2] as Op.Cubic
        assertEquals(60f, base.x1)
        assertEquals(62f, base.y1)
        assertEquals(92f, base.x)
        assertEquals(58f, base.y)
    }

    @Test
    fun focalDotAndRelativeDashesStayCrisp() {
        val dot = LogoGeometry.walk("M50 50h.01")
        assertEquals(Op.Move(50f, 50f), dot[0])
        val line = dot[1] as Op.Line
        assertEquals(50.01f, line.x, 0.001f)
        assertEquals(50f, line.y)

        val dashes = LogoGeometry.walk(LogoGeometry.STREAM[0].path)
        assertEquals(6, dashes.size)
        assertEquals(Op.Line(15f, 50f), dashes[1])
        assertEquals(Op.Move(20f, 50f), dashes[2])
        assertEquals(Op.Line(30f, 50f), dashes[3])
    }
}
