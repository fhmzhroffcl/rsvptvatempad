package com.tempadrsvp.eink.cover

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tempadrsvp.eink.parse.EpubParser
import com.tempadrsvp.eink.parse.SourceType
import com.tempadrsvp.eink.storage.ShelfBook
import org.jsoup.Jsoup
import org.jsoup.parser.Parser
import java.io.File
import java.util.zip.ZipFile

data class BookIdentity(
    val title: String,
    val author: String,
    val isbn: String
)

object BookIdentityReader {
    fun read(book: ShelfBook): BookIdentity {
        val file = File(book.path)
        val fallbackTitle = book.title.ifBlank { file.nameWithoutExtension }
        if (!file.isFile) return BookIdentity(fallbackTitle, "", "")
        return try {
            when (book.sourceType) {
                SourceType.EPUB -> epub(file, fallbackTitle)
                SourceType.PDF -> pdf(file, fallbackTitle)
                else -> fromFilename(fallbackTitle)
            }
        } catch (_: Exception) {
            fromFilename(fallbackTitle)
        }
    }

    fun fromFilename(name: String): BookIdentity {
        val clean = name.replace('_', ' ').replace(Regex("\\s+"), " ").trim()
        val parts = clean.split(" - ", limit = 2)
        return if (parts.size == 2) BookIdentity(parts[1].trim(), parts[0].trim(), isbnIn(clean))
        else BookIdentity(clean, "", isbnIn(clean))
    }

    private fun epub(file: File, fallbackTitle: String): BookIdentity {
        ZipFile(file).use { zip ->
            val container = zip.getEntry("META-INF/container.xml") ?: return fromFilename(fallbackTitle)
            val containerXml = zip.getInputStream(container).bufferedReader().readText()
            val opfPath = Jsoup.parse(containerXml, "", Parser.xmlParser())
                .selectFirst("rootfile")?.attr("full-path").orEmpty()
            if (opfPath.isBlank()) return fromFilename(fallbackTitle)
            val opfEntry = zip.getEntry(opfPath) ?: return fromFilename(fallbackTitle)
            val opf = Jsoup.parse(zip.getInputStream(opfEntry).bufferedReader().readText(), "", Parser.xmlParser())
            val title = opf.selectFirst("metadata > dc|title, metadata > title, title")?.text()?.trim()
                .orEmpty().ifBlank { fallbackTitle }
            val author = opf.selectFirst("metadata > dc|creator, metadata > creator, creator")?.text()?.trim().orEmpty()
            val isbn = opf.select("metadata > dc|identifier, metadata > identifier, identifier")
                .map { it.text() }
                .firstOrNull { isbnIn(it).isNotBlank() }
                ?.let { isbnIn(it) }
                .orEmpty()
            return BookIdentity(title, author.ifBlank { EpubParser.extractAuthor(file) }, isbn)
        }
    }

    private fun pdf(file: File, fallbackTitle: String): BookIdentity {
        PDDocument.load(file).use { doc ->
            val info = doc.documentInformation
            val title = info?.title?.trim().orEmpty().ifBlank { fallbackTitle }
            val author = info?.author?.trim().orEmpty()
            val isbn = isbnIn(listOfNotNull(info?.keywords, info?.subject, info?.title, fallbackTitle).joinToString(" "))
            return BookIdentity(title, author, isbn)
        }
    }

    fun isbnIn(text: String): String {
        val compact = text.uppercase().replace("-", "").replace(" ", "")
        val match = Regex("(?:ISBN)?(97[89]\\d{10}|\\d{9}[\\dX])").find(compact)
        return match?.groupValues?.get(1).orEmpty()
    }
}
