package com.tempadrsvp.eink.parse

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class PdfParserTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Before
    fun setup() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        PDFBoxResourceLoader.init(app)
    }

    @Test
    fun extractsTextFromPdfPages() {
        val pdf = tmp.newFile("brief.pdf")
        PDDocument().use { doc ->
            val page = PDPage()
            doc.addPage(page)
            PDPageContentStream(doc, page).use { cs ->
                cs.beginText()
                cs.setFont(PDType1Font.COURIER, 12f)
                cs.newLineAtOffset(50f, 700f)
                cs.showText("TemPad RSVP field note")
                cs.endText()
            }
            doc.documentInformation.title = "Field Note"
            doc.save(pdf)
        }
        val parsed = PdfParser.parse(pdf, "pdf:1", "fallback")
        assertEquals(SourceType.PDF, parsed.sourceType)
        assertEquals("Field Note", parsed.title)
        assertTrue(parsed.plainText.contains("TemPad RSVP field note"))
    }
}
