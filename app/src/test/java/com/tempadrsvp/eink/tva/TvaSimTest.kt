package com.tempadrsvp.eink.tva

import com.tempadrsvp.eink.i18n.L10n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TvaSimTest {
    @Test
    fun earthCatalogUsesVerifiedDesignations() {
        L10n.set(L10n.EN)
        val ids = EarthCatalog.earths.map { it.designation }
        assertTrue(ids.contains("EARTH-616"))
        assertTrue(ids.contains("EARTH-838"))
        assertTrue(ids.contains("EARTH-828"))
        assertTrue(ids.contains("EARTH-199999"))
        assertTrue(ids.contains("EARTH-10005"))
        assertTrue(ids.contains("EARTH-TRN414"))
        assertEquals(EarthCatalog.earths.size, EarthCatalog.earths.map { it.id }.toSet().size)
        EarthCatalog.earths.forEach { earth ->
            assertTrue(earth.designation.isNotBlank())
            assertTrue(earth.nameEn.isNotBlank())
            assertTrue(earth.sourceEn.isNotBlank())
            assertTrue(earth.nexusEn.isNotBlank())
            assertTrue(earth.sourceNote.length > 40)
        }
        val e838 = EarthCatalog.byId("e838")
        assertTrue(e838.nameEn.contains("ILLUMINATI"))
        assertFalse(e838.nameEn.contains("FIRST STEPS"))
        assertTrue(e838.sourceNote.contains("Multiverse of Madness"))
        assertEquals("EARTH-828", EarthCatalog.byId("e828").designation)
        assertTrue(EarthCatalog.byId("e828").sourceEn.contains("First Steps"))
        assertEquals(EarthStatus.SACRED, EarthCatalog.byId("e616").catalogStatus)
        assertEquals(EarthStatus.PRUNED, EarthCatalog.byId("e838").catalogStatus)
        assertEquals(EarthStatus.INCURSION, EarthCatalog.byId("e828").catalogStatus)
        assertTrue(EarthCatalog.byId("e-trn414").sourceNote.contains("Temporary") || EarthCatalog.byId("e-trn414").sourceNote.contains("temporary"))
    }

    @Test
    fun pruneRemovesActiveEarthAndLeavesSacredLines() {
        L10n.set(L10n.EN)
        val sim = TvaSimState()
        sim.select(EarthCatalog.indexOf("e96283"))
        assertTrue(sim.pruneSelected())
        assertTrue(sim.isPruned("e96283"))
        assertEquals(sim.earths.size - 1, sim.activeCount())

        sim.select(0)
        assertFalse(sim.pruneSelected())
        assertFalse(sim.isPruned("e616"))
    }

    @Test
    fun timeDoorOpensVerticalTimeline() {
        val sim = TvaSimState()
        sim.openTimeDoor()
        assertEquals(TvaScreen.TIMELINE, sim.screen)
        assertTrue(sim.lastEvent.isNotBlank())
    }

    @Test
    fun archiveListsPrunedEarthsAndBackToRealityExits() {
        val sim = TvaSimState()
        sim.select(EarthCatalog.indexOf("e688"))
        assertTrue(sim.pruneSelected())
        sim.openArchive()
        assertEquals(TvaScreen.ARCHIVE, sim.screen)
        assertEquals(listOf("e688"), sim.pruned().map { it.id })
        sim.backToReality()
        assertTrue(sim.exitRequested)
    }

    @Test
    fun swipeAndKeysStepEarthsAndRotateGlobe() {
        val sim = TvaSimState()
        val start = sim.selectedIndex
        val step = sim.globeStep
        sim.stepEarth(1)
        assertEquals((start + 1) % sim.earths.size, sim.selectedIndex)
        assertEquals((step + 1) % TvaSimState.GLOBE_STEPS, sim.globeStep)
        sim.stepEarth(-1)
        assertEquals(start, sim.selectedIndex)
    }

    @Test
    fun incursionClockPopsEveryTenSeconds() {
        assertEquals(10_000L, IncursionClock.INTERVAL_MS)
        assertFalse(IncursionClock.shouldPop(9_999L, alertShowing = false))
        assertTrue(IncursionClock.shouldPop(10_000L, alertShowing = false))
        assertFalse(IncursionClock.shouldPop(10_000L, alertShowing = true))
        val sim = TvaSimState()
        sim.popIncursion()
        assertTrue(sim.alertShowing)
        sim.openIncursion()
        assertEquals(TvaScreen.INCURSION, sim.screen)
        assertFalse(sim.alertShowing)
        val pair = sim.incursionPair()
        assertTrue(pair.first.id != pair.second.id)
    }

    @Test
    fun guidebookHasEnglishAndMalaySourceNotes() {
        assertEquals(9, ObGuidebook.entries.size)
        val en = ObGuidebook.document(false)
        val bm = ObGuidebook.document(true)
        assertTrue(en.chapters.first().title.contains("SOURCE NOTE"))
        assertTrue(en.chapters[1].text.contains("every desk"))
        assertTrue(bm.chapters.first().title.contains("NOTA SUMBER"))
        assertEquals(9, en.chapters.size)
        assertEquals(9, bm.chapters.size)
    }
}
