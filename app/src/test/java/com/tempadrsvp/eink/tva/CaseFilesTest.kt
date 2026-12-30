package com.tempadrsvp.eink.tva

import org.junit.Assert.assertTrue
import org.junit.Test

class CaseFilesTest {
    @Test
    fun everyEarthHasAReadableCaseFile() {
        EarthCatalog.earths.forEach { earth ->
            val en = CaseFiles.summary(earth, bm = false)
            val bm = CaseFiles.summary(earth, bm = true)
            assertTrue(earth.id + " EN too short: " + en.length, en.length >= CaseFiles.MIN_SUMMARY)
            assertTrue(earth.id + " BM empty", bm.length >= 80)
            assertTrue(en.contains(earth.designation) || en.contains(earth.nameEn))
            assertTrue(en.contains("http"))
            assertTrue(earth.id + " needs several paragraphs", CaseFiles.paragraphs(earth, bm = false).size >= 4)
            assertTrue(CaseFiles.lines(earth, "ACTIVE").size >= 12)
        }
    }
}
