package com.tempadrsvp.eink.tva

import com.tempadrsvp.eink.i18n.L10n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TvaSimTest {
    @Test
    fun pruneRemovesActiveBranchAndLeavesSacredLines() {
        L10n.set(L10n.EN)
        val sim = TvaSimState()
        sim.select(1) // Earth-838
        assertTrue(sim.pruneSelected())
        assertTrue(sim.isPruned("e838"))
        assertEquals(sim.branches.size - 1, sim.activeCount())

        sim.select(0) // Earth-616 sacred
        assertFalse(sim.pruneSelected())
        assertFalse(sim.isPruned("e616"))
    }

    @Test
    fun timeDoorJumpsToAnotherActiveBranch() {
        val sim = TvaSimState()
        val start = sim.selected().id
        val next = sim.timeDoor()
        assertTrue(next != null)
        assertTrue(sim.doorOpen)
        assertTrue(sim.selected().id != start || sim.activeCount() == 1)
    }

    @Test
    fun guidebookHasEnglishAndMalayEntries() {
        assertEquals(6, ObGuidebook.entries.size)
        val en = ObGuidebook.document(false)
        val bm = ObGuidebook.document(true)
        assertTrue(en.chapters.first().title.contains("SACRED"))
        assertTrue(bm.chapters.first().title.contains("GARIS MASA"))
        assertEquals(6, en.chapters.size)
        assertEquals(6, bm.chapters.size)
    }
}
