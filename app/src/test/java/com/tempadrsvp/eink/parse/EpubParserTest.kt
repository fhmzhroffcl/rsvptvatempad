package com.tempadrsvp.eink.parse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class EpubParserTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun extractsSpineChaptersAndNcxTitles() {
        val epub = tmp.newFile("sample.epub")
        writeMinimalEpub(epub)
        val doc = EpubParser.parse(epub, "epub:1", "fallback")
        assertEquals(SourceType.EPUB, doc.sourceType)
        assertEquals("TemPad Archive", doc.title)
        assertEquals(2, doc.chapters.size)
        assertEquals("Standby", doc.chapters[0].title)
        assertTrue(doc.chapters[0].text.contains("Sacred Timeline"))
        assertTrue(doc.chapters[1].text.contains("Reset the branch"))
        assertEquals(epub.absolutePath, doc.sourcePath)
    }

    @Test
    fun extractsCoverFromMetaAndCoverImageProperty() {
        val epub = tmp.newFile("cover.epub")
        writeMinimalEpub(epub, withCover = true)
        val bytes = EpubParser.extractCoverBytes(epub)
        assertTrue(bytes != null && bytes!!.isNotEmpty())
        assertEquals(0x89, bytes!![0].toInt() and 0xFF)
    }

    private fun writeMinimalEpub(file: File, withCover: Boolean = false) {
        ZipOutputStream(file.outputStream()).use { zip ->
            fun put(name: String, body: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(body.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            fun putBytes(name: String, body: ByteArray) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(body)
                zip.closeEntry()
            }
            put("mimetype", "application/epub+zip")
            put(
                "META-INF/container.xml",
                """
                <?xml version="1.0"?>
                <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                  <rootfiles>
                    <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
                  </rootfiles>
                </container>
                """.trimIndent()
            )
            put(
                "OEBPS/content.opf",
                """
                <?xml version="1.0"?>
                <package xmlns="http://www.idpf.org/2007/opf" unique-identifier="id" version="2.0">
                  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                    <dc:title>TemPad Archive</dc:title>
                    <dc:identifier id="id">tempad-1</dc:identifier>
                    ${if (withCover) "<meta name=\"cover\" content=\"cover-img\"/>" else ""}
                  </metadata>
                  <manifest>
                    <item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
                    <item id="c1" href="ch1.xhtml" media-type="application/xhtml+xml"/>
                    <item id="c2" href="ch2.xhtml" media-type="application/xhtml+xml"/>
                    ${if (withCover) "<item id=\"cover-img\" href=\"cover.png\" media-type=\"image/png\" properties=\"cover-image\"/>" else ""}
                  </manifest>
                  <spine toc="ncx">
                    <itemref idref="c1"/>
                    <itemref idref="c2"/>
                  </spine>
                </package>
                """.trimIndent()
            )
            put(
                "OEBPS/toc.ncx",
                """
                <?xml version="1.0"?>
                <ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1">
                  <navMap>
                    <navPoint id="n1"><navLabel><text>Standby</text></navLabel><content src="ch1.xhtml"/></navPoint>
                    <navPoint id="n2"><navLabel><text>Reset</text></navLabel><content src="ch2.xhtml"/></navPoint>
                  </navMap>
                </ncx>
                """.trimIndent()
            )
            put(
                "OEBPS/ch1.xhtml",
                """
                <?xml version="1.0"?>
                <html xmlns="http://www.w3.org/1999/xhtml"><head><title>c1</title></head>
                <body><h1>Standby</h1><p>The Sacred Timeline is stable.</p></body></html>
                """.trimIndent()
            )
            put(
                "OEBPS/ch2.xhtml",
                """
                <?xml version="1.0"?>
                <html xmlns="http://www.w3.org/1999/xhtml"><head><title>c2</title></head>
                <body><h1>Reset</h1><p>Reset the branch and resume reading.</p></body></html>
                """.trimIndent()
            )
            if (withCover) {
                putBytes("OEBPS/cover.png", TINY_PNG)
            }
        }
    }

    companion object {
        // 1x1 PNG
        private val TINY_PNG = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
            0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
            0x08, 0x02, 0x00, 0x00, 0x00, 0x90.toByte(), 0x77, 0x53,
            0xDE.toByte(), 0x00, 0x00, 0x00, 0x0C, 0x49, 0x44, 0x41,
            0x54, 0x08, 0xD7.toByte(), 0x63, 0xF8.toByte(), 0xCF.toByte(), 0xC0.toByte(), 0x00,
            0x00, 0x00, 0x03, 0x00, 0x01, 0x18, 0xDD.toByte(), 0x8D.toByte(),
            0xB4.toByte(), 0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4E,
            0x44, 0xAE.toByte(), 0x42, 0x60, 0x82.toByte()
        )
    }
}
