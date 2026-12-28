package com.tempadrsvp.eink.parse

import com.tempadrsvp.eink.rsvp.ChapterText
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.parser.Parser
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.util.zip.ZipFile

/**
 * Lightweight EPUB 2/3 reader: ZIP container + OPF spine + optional NCX/NAV titles.
 * Pure JVM/Android — no native libraries.
 */
object EpubParser {
    fun parse(file: File, id: String, fallbackTitle: String): BookDocument {
        ZipFile(file).use { zip ->
            val containerXml = readZip(zip, "META-INF/container.xml")
                ?: throw IllegalArgumentException("EPUB missing META-INF/container.xml")
            val opfPath = parseRootfile(containerXml)
                ?: throw IllegalArgumentException("EPUB container has no rootfile")
            val opfXml = readZip(zip, opfPath)
                ?: throw IllegalArgumentException("EPUB missing OPF: $opfPath")
            val opfDir = opfPath.substringBeforeLast('/', missingDelimiterValue = "")
            val opf = Jsoup.parse(opfXml, "", Parser.xmlParser())
            val title = opf.selectFirst("metadata > dc|title, metadata > title, title")
                ?.text()
                ?.trim()
                .orEmpty()
                .ifBlank { fallbackTitle }

            val manifest = LinkedHashMap<String, ManifestItem>()
            opf.select("manifest > item").forEach { item ->
                val itemId = item.attr("id")
                val href = item.attr("href")
                val media = item.attr("media-type")
                val props = item.attr("properties")
                if (itemId.isNotBlank() && href.isNotBlank()) {
                    manifest[itemId] = ManifestItem(itemId, href, media, props)
                }
            }

            val spineIds = opf.select("spine > itemref").map { it.attr("idref") }.filter { it.isNotBlank() }
            val tocTitles = loadTocTitles(zip, opf, manifest, opfDir)

            val chapters = ArrayList<ChapterText>()
            val ids = if (spineIds.isNotEmpty()) spineIds else manifest.values
                .filter { it.isHtml() }
                .map { it.id }

            ids.forEachIndexed { index, idref ->
                val item = manifest[idref] ?: return@forEachIndexed
                if (!item.isHtml()) return@forEachIndexed
                val path = resolve(opfDir, item.href)
                val html = readZip(zip, path) ?: return@forEachIndexed
                val text = htmlToText(html)
                if (text.isBlank()) return@forEachIndexed
                val chapterTitle = tocTitles[normalizeHref(item.href)]
                    ?: tocTitles[normalizeHref(path)]
                    ?: firstHeading(html)
                    ?: "Chapter ${chapters.size + 1}"
                chapters.add(ChapterText(chapterTitle, text))
            }

            if (chapters.isEmpty()) {
                throw IllegalArgumentException("EPUB contains no readable spine text")
            }
            return BookDocument(id, title, chapters, SourceType.EPUB, sourcePath = file.absolutePath)
        }
    }

    /**
     * Cover lookup: OPF meta name=cover, properties=cover-image, then first image.
     */
    fun extractCoverBytes(file: File): ByteArray? {
        ZipFile(file).use { zip ->
            val containerXml = readZip(zip, "META-INF/container.xml") ?: return null
            val opfPath = parseRootfile(containerXml) ?: return null
            val opfXml = readZip(zip, opfPath) ?: return null
            val opfDir = opfPath.substringBeforeLast('/', missingDelimiterValue = "")
            val opf = Jsoup.parse(opfXml, "", Parser.xmlParser())
            val manifest = LinkedHashMap<String, ManifestItem>()
            opf.select("manifest > item").forEach { item ->
                val itemId = item.attr("id")
                val href = item.attr("href")
                if (itemId.isNotBlank() && href.isNotBlank()) {
                    manifest[itemId] = ManifestItem(itemId, href, item.attr("media-type"), item.attr("properties"))
                }
            }
            val coverId = opf.select("metadata > meta").firstOrNull {
                it.attr("name").equals("cover", true)
            }?.attr("content")
            val coverItem = when {
                !coverId.isNullOrBlank() -> manifest[coverId]
                else -> manifest.values.firstOrNull { it.properties.split(' ').contains("cover-image") }
                    ?: manifest.values.firstOrNull { it.mediaType.startsWith("image/") }
            } ?: return null
            val path = resolve(opfDir, coverItem.href)
            return readZipBytes(zip, path)
        }
    }

    fun parse(stream: InputStream, cacheFile: File, id: String, fallbackTitle: String): BookDocument {
        cacheFile.outputStream().use { out -> stream.copyTo(out) }
        return parse(cacheFile, id, fallbackTitle)
    }

    private data class ManifestItem(
        val id: String,
        val href: String,
        val mediaType: String,
        val properties: String
    ) {
        fun isHtml(): Boolean {
            val m = mediaType.lowercase()
            return m.contains("html") || href.endsWith(".xhtml", true) ||
                href.endsWith(".html", true) || href.endsWith(".htm", true)
        }
    }

    private fun parseRootfile(containerXml: String): String? {
        val doc = Jsoup.parse(containerXml, "", Parser.xmlParser())
        return doc.selectFirst("rootfile")?.attr("full-path")?.takeIf { it.isNotBlank() }
    }

    private fun loadTocTitles(
        zip: ZipFile,
        opf: Document,
        manifest: Map<String, ManifestItem>,
        opfDir: String
    ): Map<String, String> {
        val titles = LinkedHashMap<String, String>()
        // EPUB3 nav
        val navItem = manifest.values.firstOrNull { it.properties.split(' ').contains("nav") }
        if (navItem != null) {
            val navHtml = readZip(zip, resolve(opfDir, navItem.href))
            if (navHtml != null) {
                val nav = Jsoup.parse(navHtml)
                nav.select("nav a[href], a[href]").forEach { a ->
                    val href = normalizeHref(a.attr("href"))
                    val label = a.text().trim()
                    if (href.isNotBlank() && label.isNotBlank()) titles.putIfAbsent(href, label)
                }
            }
        }
        // EPUB2 NCX
        val ncxId = opf.selectFirst("spine")?.attr("toc")
        val ncxItem = when {
            !ncxId.isNullOrBlank() -> manifest[ncxId]
            else -> manifest.values.firstOrNull { it.mediaType.contains("ncx") || it.href.endsWith(".ncx", true) }
        }
        if (ncxItem != null) {
            val ncxXml = readZip(zip, resolve(opfDir, ncxItem.href))
            if (ncxXml != null) {
                val ncx = Jsoup.parse(ncxXml, "", Parser.xmlParser())
                ncx.select("navPoint").forEach { np ->
                    val label = np.selectFirst("navLabel > text, text")?.text()?.trim().orEmpty()
                    val src = np.selectFirst("content")?.attr("src").orEmpty()
                    val href = normalizeHref(src)
                    if (href.isNotBlank() && label.isNotBlank()) titles.putIfAbsent(href, label)
                }
            }
        }
        return titles
    }

    private fun htmlToText(html: String): String {
        val doc = Jsoup.parse(html)
        doc.select("script, style, noscript, svg, img").remove()
        doc.select("br").append("\\n")
        doc.select("p, div, h1, h2, h3, h4, h5, h6, li, tr, blockquote, section, article").prepend("\\n\\n")
        val raw = doc.body()?.wholeText() ?: doc.text()
        return raw.replace("\\n", "\n")
            .replace('\u00A0', ' ')
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex(" *\\n *"), "\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private fun firstHeading(html: String): String? {
        val doc = Jsoup.parse(html)
        val h = doc.selectFirst("h1, h2, h3, title")?.text()?.trim()
        return h?.takeIf { it.isNotBlank() && it.length < 120 }
    }

    private fun readZip(zip: ZipFile, path: String): String? {
        val entry = zip.getEntry(path)
            ?: zip.getEntry(path.trimStart('/'))
            ?: zip.entries().asSequence().firstOrNull { it.name.equals(path, ignoreCase = true) }
            ?: return null
        zip.getInputStream(entry).use { input ->
            val bytes = input.readBytes()
            return TxtParser.decode(bytes)
        }
    }

    private fun readZipBytes(zip: ZipFile, path: String): ByteArray? {
        val entry = zip.getEntry(path)
            ?: zip.getEntry(path.trimStart('/'))
            ?: zip.entries().asSequence().firstOrNull { it.name.equals(path, ignoreCase = true) }
            ?: return null
        zip.getInputStream(entry).use { return it.readBytes() }
    }

    private fun resolve(dir: String, href: String): String {
        val clean = href.substringBefore('#').substringBefore('?')
        val decoded = java.net.URLDecoder.decode(clean, "UTF-8")
        if (dir.isEmpty()) return decoded.trimStart('/')
        val joined = if (decoded.startsWith("/")) decoded.trimStart('/') else "$dir/$decoded"
        return normalizePath(joined)
    }

    private fun normalizePath(path: String): String {
        val parts = ArrayList<String>()
        path.split('/').forEach { p ->
            when (p) {
                "", "." -> {}
                ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
                else -> parts.add(p)
            }
        }
        return parts.joinToString("/")
    }

    private fun normalizeHref(href: String): String {
        val clean = href.substringBefore('#').substringBefore('?')
        return try {
            java.net.URLDecoder.decode(clean, "UTF-8").trimStart('/').lowercase()
        } catch (_: Exception) {
            clean.trimStart('/').lowercase()
        }
    }

    /** Visible for tests that feed raw bytes. */
    fun parseBytes(bytes: ByteArray, cacheFile: File, id: String, fallbackTitle: String): BookDocument {
        return parse(ByteArrayInputStream(bytes), cacheFile, id, fallbackTitle)
    }
}
