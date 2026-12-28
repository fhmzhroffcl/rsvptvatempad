package com.tempadrsvp.eink.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class BookScannerTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun scansEpubPdfTxtAndIgnoresOtherFiles() {
        val books = tmp.newFolder("Books")
        File(books, "alpha.epub").writeText("x")
        File(books, "beta.PDF").writeText("x")
        File(books, "notes.txt").writeText("hello")
        File(books, "skip.md").writeText("no")
        File(books, ".hidden.txt").writeText("no")
        val nested = File(books, "series").apply { mkdirs() }
        File(nested, "gamma.epub").writeText("x")

        val found = BookScanner.scanLibrary(books)
        val titles = found.map { it.title }.toSet()
        assertTrue(titles.contains("alpha"))
        assertTrue(titles.contains("beta"))
        assertTrue(titles.contains("notes"))
        assertTrue(titles.contains("gamma"))
        assertEquals(4, found.size)
        assertEquals("EPUB", found.first { it.title == "alpha" }.format)
        assertEquals("PDF", found.first { it.title == "beta" }.format)
        assertEquals("TXT", found.first { it.title == "notes" }.format)
    }

    @Test
    fun browserListsFoldersThenBooks() {
        val dir = tmp.newFolder("shelf")
        File(dir, "zeta.txt").writeText("z")
        File(dir, "alpha.epub").writeText("a")
        File(dir, "nested").mkdirs()
        File(dir, "readme.md").writeText("no")
        val listed = BookScanner.listBrowser(dir)
        assertEquals(listOf("nested", "alpha.epub", "zeta.txt"), listed.map { it.name })
    }
}
