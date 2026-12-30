package com.tempadrsvp.eink.parse

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.tempadrsvp.eink.rsvp.Tokenizer
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ContentsTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Before
    fun setup() {
        PDFBoxResourceLoader.init(ApplicationProvider.getApplicationContext<Application>())
    }

    @Test
    fun epubNavAndNcxTitlesBecomeContents() {
        val nav = """
            <html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">
            <body><nav epub:type="toc"><ol>
              <li><a href="ch1.xhtml">Standby</a></li>
              <li><a href="ch2.xhtml">Reset</a></li>
            </ol></nav></body></html>
        """.trimIndent()
        val navToc = EpubParser.parseNavToc(nav)
        assertEquals(listOf("Standby", "Reset"), navToc.map { it.first })

        val ncx = """
            <ncx><navMap>
              <navPoint><navLabel><text>Standby</text></navLabel><content src="ch1.xhtml"/></navPoint>
              <navPoint><navLabel><text>Reset</text></navLabel><content src="ch2.xhtml#top"/></navPoint>
            </navMap></ncx>
        """.trimIndent()
        assertEquals("ch2.xhtml", EpubParser.parseNcxToc(ncx)[1].second)

        val epub = tmp.newFile("toc.epub")
        writeEpub(epub)
        val doc = EpubParser.parse(epub, "epub:toc", "fallback")
        assertEquals(listOf("Standby", "Reset"), doc.contents.map { it.title })
        val tokenized = Tokenizer.tokenize(doc.chapters)
        val resolved = ContentsIndex.resolve(doc, tokenized)
        assertEquals(0, resolved[0].wordIndex)
        assertTrue(resolved[1].wordIndex > resolved[0].wordIndex)
    }

    @Test
    fun epubWithoutTocFallsBackToSpine() {
        val epub = tmp.newFile("spine.epub")
        writeEpub(epub, withNcx = false)
        val doc = EpubParser.parse(epub, "epub:spine", "fallback")
        assertEquals(2, doc.contents.size)
        assertTrue(doc.contents[0].title.isNotBlank())
    }

    @Test
    fun pdfOutlineBecomesContentsAndMissingOutlineUsesPageRanges() {
        val outlined = tmp.newFile("outline.pdf")
        PDDocument().use { doc ->
            val page1 = PDPage()
            val page2 = PDPage()
            doc.addPage(page1)
            doc.addPage(page2)
            writePage(doc, page1, "Opening page")
            writePage(doc, page2, "Second page")
            val outline = PDDocumentOutline()
            doc.documentCatalog.documentOutline = outline
            val first = PDOutlineItem()
            first.title = "Opening"
            first.setDestination(page1)
            outline.addLast(first)
            val second = PDOutlineItem()
            second.title = "Second"
            second.setDestination(page2)
            outline.addLast(second)
            doc.save(outlined)
        }
        val parsed = PdfParser.parse(outlined, "pdf:outline", "fallback")
        assertEquals(listOf("Opening", "Second"), parsed.contents.map { it.title })

        val plain = tmp.newFile("plain.pdf")
        PDDocument().use { doc ->
            repeat(12) { i ->
                val page = PDPage()
                doc.addPage(page)
                writePage(doc, page, "Page body $i")
            }
            doc.save(plain)
        }
        val fallback = PdfParser.parse(plain, "pdf:plain", "fallback")
        assertTrue(fallback.contents.isNotEmpty())
        assertTrue(fallback.contents.first().title.startsWith("PAGE"))
    }

    @Test
    fun txtHeadingsAndPercentFallback() {
        val headed = TxtParser.parse(
            "Chapter 1 Opening\nThe timeline holds.\n\nChapter 2 Branch\nA variant appears.\n"
                .toByteArray(StandardCharsets.UTF_8),
            "brief",
            "txt:1"
        )
        assertEquals(2, headed.contents.size)
        assertTrue(headed.contents[0].title.contains("Chapter 1"))

        val plain = TxtParser.parse(
            "Just a field note with no heading at all. ".repeat(40).toByteArray(StandardCharsets.UTF_8),
            "note",
            "txt:2"
        )
        val tokenized = Tokenizer.tokenize(plain.chapters)
        val sections = ContentsIndex.resolve(plain, tokenized)
        assertTrue(sections.size >= 5)
        assertEquals("0%", sections.first().title)
        assertEquals(0, ContentsIndex.currentIndex(sections, 0))
        assertTrue(ContentsIndex.currentIndex(sections, tokenized.wordCount - 1) > 0)
    }

    private fun writePage(doc: PDDocument, page: PDPage, text: String) {
        PDPageContentStream(doc, page).use { cs ->
            cs.beginText()
            cs.setFont(PDType1Font.COURIER, 12f)
            cs.newLineAtOffset(50f, 700f)
            cs.showText(text)
            cs.endText()
        }
    }

    private fun writeEpub(file: File, withNcx: Boolean = true) {
        ZipOutputStream(file.outputStream()).use { zip ->
            fun put(name: String, body: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(body.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            put("mimetype", "application/epub+zip")
            put(
                "META-INF/container.xml",
                """<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>"""
            )
            val ncxItem = if (withNcx) """<item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>""" else ""
            val spineToc = if (withNcx) """ toc="ncx"""" else ""
            put(
                "OEBPS/content.opf",
                """<?xml version="1.0"?><package xmlns="http://www.idpf.org/2007/opf" version="2.0"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>TemPad Archive</dc:title></metadata><manifest>$ncxItem<item id="c1" href="ch1.xhtml" media-type="application/xhtml+xml"/><item id="c2" href="ch2.xhtml" media-type="application/xhtml+xml"/></manifest><spine$spineToc><itemref idref="c1"/><itemref idref="c2"/></spine></package>"""
            )
            if (withNcx) {
                put(
                    "OEBPS/toc.ncx",
                    """<ncx xmlns="http://www.daisy.org/z3986/2005/ncx/"><navMap><navPoint id="n1"><navLabel><text>Standby</text></navLabel><content src="ch1.xhtml"/></navPoint><navPoint id="n2"><navLabel><text>Reset</text></navLabel><content src="ch2.xhtml"/></navPoint></navMap></ncx>"""
                )
            }
            put("OEBPS/ch1.xhtml", """<html xmlns="http://www.w3.org/1999/xhtml"><body><h1>Standby</h1><p>The Sacred Timeline is stable.</p></body></html>""")
            put("OEBPS/ch2.xhtml", """<html xmlns="http://www.w3.org/1999/xhtml"><body><h1>Reset</h1><p>Reset the branch and resume reading.</p></body></html>""")
        }
    }
}
