package com.tempadrsvp.eink.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class L10nTest {
    @Test
    fun englishAndMalayCoreLabels() {
        L10n.set(L10n.EN)
        assertEquals("TVA", L10n.org())
        assertEquals("TIME VARIANCE AUTHORITY", L10n.orgFull())
        assertEquals("SACRED TIMELINE", L10n.sacredTimeline())
        assertEquals("ARCHIVE", L10n.archive())
        assertEquals("IMPORT", L10n.importLabel())
        assertEquals("RESUME", L10n.resume())
        assertEquals("SET", L10n.set())
        assertEquals("PLAY", L10n.play())
        assertEquals("PAUSE", L10n.pause())
        assertEquals("RUN ONBOARDING", L10n.runOnboarding())
        assertEquals("Built by wartaai.com", L10n.builtBy())

        L10n.set(L10n.BM)
        assertEquals("PVM", L10n.org())
        assertEquals("PENGUATKUASA VARIASI MASA", L10n.orgFull())
        assertEquals("GARIS MASA SUCI", L10n.sacredTimeline())
        assertEquals("ARKIB", L10n.archive())
        assertEquals("MUAT", L10n.importLabel())
        assertEquals("SAMBUNG", L10n.resume())
        assertEquals("TETAPAN", L10n.set())
        assertEquals("MAIN", L10n.play())
        assertEquals("JEDA", L10n.pause())
        assertEquals("MUKA", L10n.page())
        assertEquals("SEBELUM", L10n.prev())
        assertEquals("SETERUS", L10n.next())
        assertEquals("PANGKAS", L10n.prune())
        assertEquals("DIPANGKAS", L10n.pruned())
        assertEquals("CABANG", L10n.branches())
        assertEquals("BUKU PANDUAN PVM", L10n.guidebook())
        assertEquals("ULANG PANDUAN MULA", L10n.runOnboarding())
        assertEquals("Dibina oleh wartaai.com", L10n.builtBy())
        assertEquals("MUKA 1 / 3", L10n.pageOf(1, 3))
        L10n.set(L10n.EN)
    }

    @Test
    fun malayLabelsStayShortEnoughForEinkBar() {
        L10n.set(L10n.BM)
        val labels = listOf(
            L10n.org(), L10n.archive(), L10n.importLabel(), L10n.resume(), L10n.set(),
            L10n.prev(), L10n.next(), L10n.play(), L10n.pause(), L10n.runOnboarding()
        )
        labels.forEach { assertTrue("$it too long", it.length <= 22) }
        assertTrue(L10n.orgFull().length <= 28)
        L10n.set(L10n.EN)
    }
}
