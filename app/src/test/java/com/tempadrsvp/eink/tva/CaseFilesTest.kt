package com.tempadrsvp.eink.tva

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaseFilesTest {
    @Test
    fun everyEarthHasAReadableCaseFile() {
        val banned = listOf(
            "this catalog does not merge",
            "Status stamp",
            "Cop status",
            "Desk note",
            "Nota meja",
            "PRUNE OR DESTROY REASON",
            "SEBAB FAIL",
            "http://",
            "https://",
            "Source of record",
            "Sumber rekod",
            "The Archive",
            "The file closes",
            "Fail ini ditutup",
            "this file",
            "catalog row",
            "Sacred Timeline flag",
            "field prune",
            "Bendera Garis Masa Suci",
            "No Doomsday scene"
        )
        EarthCatalog.earths.forEach { earth ->
            val en = CaseFiles.summary(earth, bm = false)
            val bm = CaseFiles.summary(earth, bm = true)
            val enParas = CaseFiles.paragraphs(earth, bm = false)
            val bmParas = CaseFiles.paragraphs(earth, bm = true)
            assertTrue(earth.id + " EN too short: " + en.length, en.length >= CaseFiles.MIN_SUMMARY)
            assertTrue(earth.id + " BM too short: " + bm.length, bm.length >= 200)
            assertTrue(en.contains(earth.designation) || en.contains(earth.nameEn) || en.contains("Source:"))
            assertTrue(earth.id + " EN paragraphs " + enParas.size, enParas.size in 2..3)
            assertTrue(earth.id + " BM paragraphs " + bmParas.size, bmParas.size in 2..3)
            assertTrue(CaseFiles.lines(earth, "ACTIVE").size >= 8)
            banned.forEach { phrase ->
                assertFalse(earth.id + " EN contains $phrase", en.contains(phrase, ignoreCase = true))
                assertFalse(earth.id + " BM contains $phrase", bm.contains(phrase, ignoreCase = true))
            }
            val words = en.split(Regex("\\s+")).count { it.isNotBlank() }
            assertTrue(earth.id + " EN words $words", words >= 120)
            val bmWords = bm.split(Regex("\\s+")).count { it.isNotBlank() }
            assertTrue(earth.id + " BM words $bmWords", bmWords >= 120)
        }
        assertTrue(EarthCatalog.earths.size == 52)
    }
}
