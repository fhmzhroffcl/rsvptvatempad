package com.tempadrsvp.eink.tva

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class IncursionSchedulerTest {
    @Test
    fun noAlertInTheFirstThirtySeconds() {
        val s = IncursionScheduler(Random(1))
        s.onOpen(0L)
        s.markCrossed()
        assertEquals(AlertLevel.NONE, s.tick(29_000L, true, TvaScreen.MONITOR, false, true))
        assertEquals(AlertLevel.BADGE, s.tick(30_000L, true, TvaScreen.MONITOR, false, true))
    }

    @Test
    fun badgeEscalatesAfterTenSecondsAndDismissSnoozes() {
        val s = IncursionScheduler(Random(2))
        s.freq = IncursionFreq.CALM
        s.onOpen(0L)
        s.markCrossed()
        assertEquals(AlertLevel.BADGE, s.tick(30_000L, true, TvaScreen.MONITOR, false, true))
        assertEquals(AlertLevel.BANNER, s.tick(40_000L, true, TvaScreen.MONITOR, false, true))
        s.dismiss(40_000L)
        assertEquals(AlertLevel.NONE, s.level)
        s.markCrossed()
        assertEquals(AlertLevel.NONE, s.tick(40_000L + 119_000L, true, TvaScreen.MONITOR, false, true))
        assertEquals(AlertLevel.BADGE, s.tick(40_000L + 120_000L, true, TvaScreen.MONITOR, false, true))
    }

    @Test
    fun neverFiresOutsideTvaOrWhileReading() {
        val s = IncursionScheduler(Random(3))
        s.onOpen(0L)
        s.markCrossed()
        assertEquals(AlertLevel.NONE, s.tick(40_000L, false, TvaScreen.MONITOR, false, true))
        assertEquals(AlertLevel.NONE, s.tick(40_000L, true, TvaScreen.DETAIL, false, true))
        assertEquals(AlertLevel.NONE, s.tick(40_000L, true, TvaScreen.GUIDE, false, true))
        assertEquals(AlertLevel.NONE, s.tick(40_000L, true, TvaScreen.MONITOR, true, true))
        s.freq = IncursionFreq.OFF
        assertEquals(AlertLevel.NONE, s.tick(40_000L, true, TvaScreen.MONITOR, false, true))
    }

    @Test
    fun cooldownIsRandomizedBetweenFortyFiveAndOneTwenty() {
        val s = IncursionScheduler(Random(4))
        s.freq = IncursionFreq.NORMAL
        repeat(20) {
            val ms = s.nextCooldownMs()
            assertTrue(ms in 45_000L..120_000L)
        }
        s.resolve(1000L)
        assertTrue(s.cooldownUntil >= 1000L + 45_000L)
    }

    @Test
    fun chronoClimbCanCrossRedline() {
        val sim = TvaSimState()
        sim.resetChrono()
        repeat(200) { sim.tickMotion(IncursionFreq.CHAOS) }
        assertTrue(sim.chronoUnits >= TvaSimState.REDLINE)
        assertTrue(sim.pruneNow)
        assertFalse(sim.timelineMag().isBlank())
    }
}
