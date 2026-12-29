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
        assertEquals(EarthStatus.DESTROYED, EarthCatalog.byId("e616").catalogStatus)
        assertEquals(EarthStatus.DESTROYED, EarthCatalog.byId("e838").catalogStatus)
        assertEquals(EarthStatus.DESTROYED, EarthCatalog.byId("e828").catalogStatus)
        assertTrue(EarthCatalog.earths.size in 40..60)
        assertTrue(EarthCatalog.earths.any { it.canon == EarthCanon.COMICS })
        assertTrue(EarthCatalog.earths.any { it.designation.startsWith("UNNUMBERED") })
        assertTrue(EarthCatalog.matching(EarthFilter.PRUNED).isNotEmpty())
        EarthCatalog.earths.forEach { earth ->
            assertTrue(earth.citeUrl.startsWith("https://"))
            assertTrue(earth.charactersEn.isNotBlank())
            assertTrue(earth.canonLabel().startsWith("SOURCE:"))
        }
        assertTrue(EarthCatalog.byId("e-trn414").sourceNote.contains("Temporary") || EarthCatalog.byId("e-trn414").sourceNote.contains("temporary"))
    }

    @Test
    fun pruneRemovesActiveEarthAndLeavesSacredLines() {
        L10n.set(L10n.EN)
        val sim = TvaSimState()
        sim.setFilter(EarthFilter.MCU)
        val active = EarthCatalog.earths.first { it.canon == EarthCanon.MCU && !it.sacred && !it.lost() }
        sim.selectId(active.id)
        assertTrue(sim.pruneSelected())
        assertTrue(sim.isPruned(active.id))

        sim.selectId("e616")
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
    fun timeDoorBranchesEveryCanonEarth() {
        val scene = TimeDoorLayout.build(
            width = 800f,
            height = 480f,
            statusOf = { id -> EarthCatalog.byId(id).catalogStatus },
            date2012 = "2012 ENDGAME",
            date2022 = "2022 MULTIVERSE",
            date2026 = "2026 DOOMSDAY"
        )
        val ids = scene.branches.map { it.earthId }
        assertEquals(EarthCatalog.earths.map { it.id }.toSet(), ids.toSet())
        assertEquals(ids.size, ids.toSet().size)
        val sacred = TimeDoorLayout.branch(scene, "e616")!!
        assertTrue(sacred.reachesTop)
        assertTrue(sacred.points.first().y > sacred.points.last().y)
        assertFalse(TimeDoorLayout.branch(scene, "e96283")!!.reachesTop)
        assertFalse(TimeDoorLayout.branch(scene, "e82111")!!.reachesTop)
        assertFalse(TimeDoorLayout.branch(scene, "e838")!!.reachesTop)
        assertFalse(TimeDoorLayout.branch(scene, "e10005")!!.reachesTop)
        assertTrue(TimeDoorLayout.branch(scene, "e828")!!.incursionTip)
        assertTrue(scene.trunkTip.x < scene.incursionTip.x)
        assertTrue(scene.dates.any { it.first.contains("2012") })
        assertTrue(scene.dates.any { it.first.contains("2026") })
        assertTrue(scene.twigs.size >= 4)
        val tip = TimeDoorLayout.branch(scene, "e828")!!.points.last()
        val hit = TimeDoorLayout.hit(scene, tip.x, tip.y, radius = 24f)
        assertEquals("e828", hit)
    }

    @Test
    fun prunedEarthBecomesACutBranch() {
        val scene = TimeDoorLayout.build(
            width = 800f,
            height = 480f,
            statusOf = { id -> if (id == "e96283") EarthStatus.PRUNED else EarthCatalog.byId(id).catalogStatus },
            date2012 = "2012",
            date2022 = "2022",
            date2026 = "2026"
        )
        val raimi = TimeDoorLayout.branch(scene, "e96283")!!
        assertTrue(raimi.pruned)
        assertFalse(raimi.reachesTop)
        assertTrue(TimeDoorLayout.branch(scene, "e616")!!.reachesTop)
    }

    @Test
    fun archiveListsPrunedEarthsAndBackToRealityExits() {
        val sim = TvaSimState()
        val active = EarthCatalog.earths.first { !it.sacred && !it.lost() }
        sim.selectId(active.id)
        assertTrue(sim.pruneSelected())
        sim.openArchive()
        assertEquals(TvaScreen.ARCHIVE, sim.screen)
        assertTrue(sim.pruned().any { it.id == active.id })
        assertTrue(sim.prunedCount() > 1)
        sim.openDetail()
        assertEquals(TvaScreen.DETAIL, sim.screen)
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
        assertEquals("e616", pair.first.id)
        assertEquals("e828", pair.second.id)
        sim.backFromCollision()
        assertEquals(TvaScreen.MONITOR, sim.screen)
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
