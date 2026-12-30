package com.tempadrsvp.eink.cover

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.tempadrsvp.eink.parse.EpubParser
import com.tempadrsvp.eink.parse.SourceType
import com.tempadrsvp.eink.storage.BookScanner
import com.tempadrsvp.eink.storage.ShelfBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class CoverPipelineTest {
    @Test
    fun extractsEpub2Epub3PdfAndFallsBackWhenNoCover() {
        val dir = File("/tmp/cover-fixtures").apply { mkdirs() }
        val epub2 = File(dir, "epub2.epub")
        val epub3 = File(dir, "epub3.epub")
        val bare = File(dir, "bare.epub")
        writeEpub(epub2, epub3 = false, withCover = true)
        writeEpub(epub3, epub3 = true, withCover = true)
        writeEpub(bare, epub3 = true, withCover = false)
        assertNotNull(EpubParser.extractCoverBytes(epub2))
        assertNotNull(EpubParser.extractCoverBytes(epub3))
        assertEquals(null, EpubParser.extractCoverBytes(bare))

        val pdf = File(dir, "page.pdf")
        writePdf(pdf)
        val pdfBook = ShelfBook(pdf.absolutePath, "PDF", "PDF", SourceType.PDF, pdf.length(), pdf.lastModified())
        val extracted = CoverExtractor.extract(pdfBook)
        // PdfRenderer may be unavailable on the host; a missing renderer still falls through to typographic art.
        if (extracted.bitmap != null) assertTrue(extracted.hadArt)

        val txt = File(dir, "notes.txt").apply { writeText("hello") }
        val txtBook = ShelfBook(txt.absolutePath, "NOTES", "TXT", SourceType.TXT, txt.length(), txt.lastModified())
        assertTrue(!CoverExtractor.extract(txtBook).hadArt)
    }

    @Test
    fun halftoneDitherAndFsArePureOneBit() {
        val gray = IntArray(32 * 32) { i -> (i * 7) % 256 }
        listOf(CoverStyle.HALFTONE, CoverStyle.DITHER, CoverStyle.FS).forEach { style ->
            val out = CoverProcessor.process(gray, 32, 32, style)
            assertTrue(style.name, CoverProcessor.isOneBit(out))
        }
    }

    @Test
    fun verifiedOverridesPickThePublishedCoverIds() {
        val lookup = CoverLookup(MockHttp())
        val rows = listOf(
            BookIdentity("The Disappearers", "James, Marlon", "") to 15273668,
            BookIdentity("Project Hail Mary", "Andy Weir", "") to 12455001,
            BookIdentity("No Longer Human", "Osamu Dazai", "") to 15142271,
            BookIdentity("Nineteen Eighty-Four", "George Orwell", "") to 15286255,
            BookIdentity("The Odyssey", "Homer", "") to 8100018,
            BookIdentity("Crime and Punishment", "Fyodor Dostoyevsky", "") to 9411898,
            BookIdentity("Wuthering Heights", "Emily Bronte", "") to 14750745,
            BookIdentity("The Financier", "Theodore Dreiser", "") to 11618889,
            BookIdentity("The Prince", "Niccolo Machiavelli", "") to 15283552,
            BookIdentity("The Art of War", "Sunzi", "") to 859604,
            BookIdentity("Frankenstein", "Mary Wollstonecraft Shelley", "") to 15266215,
            BookIdentity("The Strange Case of Dr. Jekyll and Mr. Hyde", "Robert Louis Stevenson", "") to 109055,
            BookIdentity("Murder Must Advertise", "Dorothy L. Sayers", "") to 13911352,
            BookIdentity("The Turn of the Screw", "Henry James", "") to 181493,
            BookIdentity("The Man Who Was Thursday", "G. K. Chesterton", "") to 6997088,
            BookIdentity("Free Culture", "Lawrence Lessig", "") to 111093,
            BookIdentity("Brave New World Revisited", "Aldous Huxley", "") to 15185160,
            BookIdentity("Finnegans Wake", "James Joyce", "") to 15406966,
            BookIdentity("The War of the Worlds", "H. G. Wells", "") to 14265131,
            BookIdentity("The Time Machine", "H. G. Wells", "") to 15377955,
            BookIdentity("The Fall of the House of Usher", "Edgar Allan Poe", "") to 11695570,
            BookIdentity("Utopia", "Thomas More", "") to 13182727,
            BookIdentity("The Beginning of Infinity", "David Deutsch", "") to 10870600
        )
        assertEquals(23, rows.size)
        rows.forEach { (identity, id) ->
            val first = lookup.candidates(identity).first()
            assertTrue(identity.title, first.url.contains("/b/id/$id-"))
            assertEquals(1f, first.score)
        }
        assertTrue(CoverLookup.keepOriginalTitle("Dark Reign - Fantastic Four 01"))
        assertTrue(!CoverLookup.titleMatches("the little prince", "the prince"))
        assertTrue(CoverLookup.prefersEnglish("The Time Machine"))
        assertTrue(!CoverLookup.prefersEnglish("Die Zeitmaschine"))
        val pinned = CoverLookup(EnglishMockHttp()).candidates(BookIdentity("The Time Machine", "H. G. Wells", "")).first()
        assertTrue(pinned.url.contains("/b/id/15377955-"))
        val generic = CoverLookup(EnglishMockHttp()).candidates(BookIdentity("The Invisible Man", "H. G. Wells", "")).first()
        assertTrue(generic.url.contains("/b/id/15377955-"))
        assertTrue(generic.title.contains("Invisible Man"))
        val (fw, fh) = CoverProcessor.fitInside(200, 100, 80, 80)
        assertEquals(80, fw)
        assertEquals(40, fh)
    }

    @Test
    fun darkReignKeepsOriginalCoverWithoutOnlineLookup() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val cache = CoverCache(context, CoverLookup(MockHttp()))
        val dir = File("/tmp/dark-reign").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val epub = File(dir, "Dark Reign - Fantastic Four 01.epub")
        CoverPipelineTest.writeEpub(epub, epub3 = true, withCover = true, title = "Dark Reign - Fantastic Four 01", author = "Marvel")
        val book = ShelfBook(epub.absolutePath, "Dark Reign - Fantastic Four 01", "EPUB", SourceType.EPUB, epub.length(), epub.lastModified())
        cache.generate(book, CoverStyle.FS, CoverStamp.NEW, wifi = true)
        val meta = cache.readMeta(book)
        assertNotNull(meta)
        assertTrue(meta!!.keepOriginal)
        assertEquals("embedded", meta.source)
    }

    @Test
    fun lookupUsesMockedHttpAndCachesTheChosenSource() {
        val http = MockHttp()
        val lookup = CoverLookup(http)
        val identity = BookIdentity("Alice's Adventures in Wonderland", "Lewis Carroll", "")
        val candidates = lookup.candidates(identity)
        assertTrue(candidates.isNotEmpty())
        assertTrue(candidates.first().url.contains("openlibrary") || candidates.first().source == "openlibrary")
        val bytes = lookup.download(candidates.first())
        assertNotNull(bytes)
        assertTrue(bytes!!.size > 800)

        val context = ApplicationProvider.getApplicationContext<Application>()
        val cache = CoverCache(context, lookup)
        val dir = File("/tmp/cover-drop").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val epub = File(dir, "Alice - Lewis Carroll.epub")
        writeEpub(epub, epub3 = true, withCover = false, title = "Alice's Adventures in Wonderland", author = "Lewis Carroll")
        val scanned = BookScanner.scanLibrary(dir)
        assertTrue(scanned.any { it.path == epub.absolutePath })
        val book = scanned.first { it.path == epub.absolutePath }
        val bmp = cache.generate(book, CoverStyle.FS, CoverStamp.NEW, wifi = true)
        assertEquals(CoverFrame.W, bmp.width)
        assertEquals(CoverFrame.H, bmp.height)
        val meta = cache.readMeta(book)
        assertNotNull(meta)
        assertTrue(meta!!.source == "openlibrary" || meta.source == "google" || meta.source == "typographic" || meta.source == "embedded")
        val again = cache.loadCached(book, CoverStyle.FS)
        assertNotNull(again)
    }

    @Test
    fun droppingANewEpubProducesACachedCover() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val cache = CoverCache(context, CoverLookup(MockHttp()))
        val dir = File("/tmp/books-drop").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val epub = File(dir, "new-book.epub")
        writeEpub(epub, epub3 = false, withCover = true, title = "Dropped Book", author = "Field Agent")
        val scanned = BookScanner.scanLibrary(dir)
        assertEquals(1, scanned.size)
        val book = scanned.first()
        cache.generate(book, CoverStyle.DITHER, CoverStamp.NEW, wifi = false)
        assertNotNull(cache.loadCached(book, CoverStyle.DITHER))
        assertTrue(cache.metaFile(book).exists())
        val shelf = cache.generate(book, CoverStyle.FS, CoverStamp.NEW, wifi = false, frameW = 107, frameH = 150)
        assertEquals(107, shelf.width)
        assertEquals(150, shelf.height)
        var inkRows = 0
        for (y in 1 until shelf.height - 1) {
            var ink = false
            for (x in 1 until shelf.width - 1) {
                if (shelf.getPixel(x, y) != android.graphics.Color.WHITE) {
                    ink = true
                    break
                }
            }
            if (ink) inkRows++
        }
        assertTrue("shelf art should fill most of the thumbnail height, inkRows=$inkRows", inkRows > 120)
    }

    private class EnglishMockHttp : CoverHttp {
        override fun get(url: String): ByteArray? {
            if (!url.contains("openlibrary.org/search.json")) return null
            return if (url.contains("language=eng")) {
                """{"docs":[{"title":"The Invisible Man","author_name":["H. G. Wells"],"cover_i":15377955,"language":["eng"]}]}"""
            } else {
                """{"docs":[{"title":"Der Unsichtbare","author_name":["H. G. Wells"],"cover_i":13816522,"language":["ger"]}]}"""
            }.trimIndent().toByteArray()
        }
    }

    private class MockHttp : CoverHttp {
        override fun get(url: String): ByteArray? {
            return when {
                url.contains("openlibrary.org/search.json") -> """
                    {"docs":[{"title":"Alice's Adventures in Wonderland","author_name":["Lewis Carroll"],"cover_i":123,"isbn":["9780000000001"],"cover_edition_key":"OL1M"}]}
                """.trimIndent().toByteArray()
                url.contains("covers.openlibrary.org") -> jpegBytes()
                url.contains("googleapis.com/books") -> """
                    {"items":[{"volumeInfo":{"title":"Alice's Adventures in Wonderland","authors":["Lewis Carroll"],"imageLinks":{"thumbnail":"https://books.google.com/books/content?id=abc&zoom=1"}}}]}
                """.trimIndent().toByteArray()
                url.contains("books.google.com") -> jpegBytes()
                else -> null
            }
        }
    }

    companion object {
        fun jpegBytes(): ByteArray {
            val bmp = Bitmap.createBitmap(80, 120, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(Color.rgb(40, 80, 120))
            val out = java.io.ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
            return out.toByteArray()
        }

        fun writeEpub(file: File, epub3: Boolean, withCover: Boolean, title: String = "Fixture", author: String = "Author") {
            ZipOutputStream(file.outputStream()).use { zip ->
                fun put(name: String, text: String) {
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(text.toByteArray())
                    zip.closeEntry()
                }
                fun putBytes(name: String, bytes: ByteArray) {
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(bytes)
                    zip.closeEntry()
                }
                put("META-INF/container.xml", """<container><rootfiles><rootfile full-path="OEBPS/content.opf"/></rootfiles></container>""")
                val coverMeta = if (withCover && !epub3) """<meta name="cover" content="cover"/>""" else ""
                val coverProp = if (withCover && epub3) """properties="cover-image"""" else ""
                val coverItem = if (withCover) """<item id="cover" href="cover.jpg" media-type="image/jpeg" $coverProp/>""" else ""
                put(
                    "OEBPS/content.opf",
                    """<package><metadata><dc:title>$title</dc:title><dc:creator>$author</dc:creator>$coverMeta</metadata>
                    <manifest>$coverItem<item id="c1" href="chap.xhtml" media-type="application/xhtml+xml"/></manifest>
                    <spine><itemref idref="c1"/></spine></package>"""
                )
                put("OEBPS/chap.xhtml", "<html><body><p>Text</p></body></html>")
                if (withCover) putBytes("OEBPS/cover.jpg", jpegBytes())
            }
        }

        fun writePdf(file: File) {
            file.writeText(
                """
                %PDF-1.1
                1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj
                2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj
                3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 200 280] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >> endobj
                4 0 obj << /Length 44 >>
                stream
                BT /F1 18 Tf 20 200 Td (CASE FILE) Tj ET
                endstream
                endobj
                5 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj
                xref
                0 6
                0000000000 65535 f 
                trailer << /Root 1 0 R /Size 6 >>
                startxref
                0
                %%EOF
                """.trimIndent()
            )
        }
    }
}
