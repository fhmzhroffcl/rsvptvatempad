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
            date2026 = "2026 DOOMSDAY",
            selectedId = "e616"
        )
        val ids = scene.branches.map { it.earthId }
        assertTrue(ids.size in 12..15)
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.contains("e616"))
        assertTrue(ids.contains("e828"))
        val sacred = TimeDoorLayout.branch(scene, "e616")!!
        assertTrue(sacred.reachesTop)
        assertTrue(sacred.points.first().y > sacred.points.last().y)
        assertTrue(TimeDoorLayout.branch(scene, "e96283")!!.reachesTop)
        assertTrue(TimeDoorLayout.branch(scene, "e82111")!!.reachesTop)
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
        val later = TimeDoorLayout.windowIds(EarthCatalog.earths.map { it.id }, "e617")
        assertTrue(later.contains("e617"))
        assertTrue(later.size in 12..15)
        val paged = TimeDoorLayout.build(
            width = 800f,
            height = 480f,
            statusOf = { id -> EarthCatalog.byId(id).catalogStatus },
            date2012 = "2012 ENDGAME",
            date2022 = "2022 MULTIVERSE",
            date2026 = "2026 DOOMSDAY",
            earthIds = later,
            selectedId = "e617"
        )
        assertTrue(paged.branches.any { it.earthId == "e617" })
        assertTrue(paged.branches.size in 12..15)
        assertTrue(crossingReport(paged), crossingPairs(paged) == 0)
        paged.branches.forEach { branch ->
            assertTrue(branch.label.x in 40f..770f)
            assertTrue(branch.label.y in 90f..360f)
        }
        scene.branches.forEach { branch ->
            assertTrue(branch.earthId + " label", branch.label.x in 40f..770f)
            assertTrue(branch.earthId + " label", branch.label.y in 90f..360f)
        }
        assertTrue(crossingReport(scene), crossingPairs(scene) == 0)
        assertLabelsClear(scene)
        assertLabelsClear(paged)
    }

    private fun assertLabelsClear(scene: TimeDoorLayout.Scene) {
        val boxes = scene.branches.map { branch ->
            val text = labelText(branch.earthId)
            val w = text.length.coerceAtLeast(3) * 8.6f + 10f
            val left = if (branch.leftLabel) branch.label.x - w else branch.label.x
            floatArrayOf(left, branch.label.y - 13f, left + w, branch.label.y + 4f, branch.earthId.hashCode().toFloat())
        }
        for (i in boxes.indices) {
            for (j in i + 1 until boxes.size) {
                val a = boxes[i]
                val b = boxes[j]
                val hit = a[0] < b[2] && a[2] > b[0] && a[1] < b[3] && a[3] > b[1]
                assertFalse(
                    scene.branches[i].earthId + " overlaps " + scene.branches[j].earthId,
                    hit
                )
            }
        }
    }

    private fun labelText(earthId: String): String {
        val earth = EarthCatalog.earths.first { it.id == earthId }
        val raw = earth.designation.removePrefix("EARTH-")
        if (!raw.startsWith("UNNUMBERED")) return raw.take(10)
        return earth.nameEn.split(' ').firstOrNull()?.take(10) ?: "UNNUM"
    }

    private fun crossingPairs(scene: TimeDoorLayout.Scene): Int =
        crossingReport(scene).split(',').count { it.isNotBlank() }

    private fun crossingReport(scene: TimeDoorLayout.Scene): String {
        val hits = ArrayList<String>()
        val branches = scene.branches
        for (i in branches.indices) {
            for (j in i + 1 until branches.size) {
                if (branchesCross(branches[i].points, branches[j].points)) {
                    hits += branches[i].earthId + "x" + branches[j].earthId
                }
            }
        }
        return hits.joinToString(",")
    }

    private fun branchesCross(a: List<TimeDoorLayout.Pt>, b: List<TimeDoorLayout.Pt>): Boolean {
        for (i in 0 until a.lastIndex) {
            for (j in 0 until b.lastIndex) {
                if (properCross(a[i], a[i + 1], b[j], b[j + 1])) return true
            }
        }
        return false
    }

    private fun properCross(
        a: TimeDoorLayout.Pt,
        b: TimeDoorLayout.Pt,
        c: TimeDoorLayout.Pt,
        d: TimeDoorLayout.Pt
    ): Boolean {
        fun near(p: TimeDoorLayout.Pt, q: TimeDoorLayout.Pt) =
            kotlin.math.hypot(p.x - q.x, p.y - q.y) < 3f
        if (near(a, c) || near(a, d) || near(b, c) || near(b, d)) return false
        fun orient(p: TimeDoorLayout.Pt, q: TimeDoorLayout.Pt, r: TimeDoorLayout.Pt) =
            (q.x - p.x) * (r.y - p.y) - (q.y - p.y) * (r.x - p.x)
        val o1 = orient(a, b, c)
        val o2 = orient(a, b, d)
        val o3 = orient(c, d, a)
        val o4 = orient(c, d, b)
        return o1 * o2 < 0f && o3 * o4 < 0f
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
