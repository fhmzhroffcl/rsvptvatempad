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
            val toc = loadToc(zip, opf, manifest, opfDir)
            val tocTitles = LinkedHashMap<String, String>()
            toc.forEach { entry ->
                if (entry.href.isNotBlank() && entry.title.isNotBlank()) {
                    tocTitles.putIfAbsent(entry.href, entry.title)
                }
            }

            val chapters = ArrayList<ChapterText>()
            val hrefToChapter = LinkedHashMap<String, Int>()
            val ids = if (spineIds.isNotEmpty()) spineIds else manifest.values
                .filter { it.isHtml() }
                .map { it.id }

            ids.forEach { idref ->
                val item = manifest[idref] ?: return@forEach
                if (!item.isHtml()) return@forEach
                val path = resolve(opfDir, item.href)
                val html = readZip(zip, path) ?: return@forEach
                val text = htmlToText(html)
                if (text.isBlank()) return@forEach
                val chapterTitle = tocTitles[normalizeHref(item.href)]
                    ?: tocTitles[normalizeHref(path)]
                    ?: firstHeading(html)
                    ?: "Chapter ${chapters.size + 1}"
                val chapterIndex = chapters.size
                chapters.add(ChapterText(chapterTitle, text))
                hrefToChapter[normalizeHref(item.href)] = chapterIndex
                hrefToChapter[normalizeHref(path)] = chapterIndex
                hrefToChapter[normalizeHref(path.substringAfterLast('/'))] = chapterIndex
            }

            if (chapters.isEmpty()) {
                throw IllegalArgumentException("EPUB contains no readable spine text")
            }
            val contents = toc.mapNotNull { entry ->
                val chapter = hrefToChapter[entry.href]
                    ?: hrefToChapter[entry.href.substringAfterLast('/')]
                    ?: return@mapNotNull null
                TocEntry(entry.title, chapter, entry.level)
            }.ifEmpty {
                chapters.mapIndexed { index, chapter -> TocEntry(chapter.title, index) }
            }
            return BookDocument(
                id, title, chapters, SourceType.EPUB,
                sourcePath = file.absolutePath,
                contents = contents
            )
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
            val named = when {
                !coverId.isNullOrBlank() -> manifest[coverId]
                else -> manifest.values.firstOrNull { it.properties.split(' ').contains("cover-image") }
            }
            if (named != null) {
                readZipBytes(zip, resolve(opfDir, named.href))?.let { return it }
            }
            val spineFirst = opf.select("spine > itemref").map { it.attr("idref") }.firstOrNull { it.isNotBlank() }
            val spineItem = spineFirst?.let { manifest[it] }
            if (spineItem != null) {
                val htmlPath = resolve(opfDir, spineItem.href)
                val html = readZip(zip, htmlPath)
                val src = html?.let { firstImageSrc(it) }
                if (!src.isNullOrBlank()) {
                    val imgDir = htmlPath.substringBeforeLast('/', missingDelimiterValue = "")
                    readZipBytes(zip, resolve(imgDir, src))?.let { return it }
                }
            }
            val fallback = manifest.values.firstOrNull { it.mediaType.startsWith("image/") } ?: return null
            return readZipBytes(zip, resolve(opfDir, fallback.href))
        }
    }

    fun extractAuthor(file: File): String {
        return try {
            ZipFile(file).use { zip ->
                val containerXml = readZip(zip, "META-INF/container.xml") ?: return ""
                val opfPath = parseRootfile(containerXml) ?: return ""
                val opfXml = readZip(zip, opfPath) ?: return ""
                val opf = Jsoup.parse(opfXml, "", Parser.xmlParser())
                opf.selectFirst("metadata > dc|creator, metadata > creator, creator")
                    ?.text()
                    ?.trim()
                    .orEmpty()
            }
        } catch (_: Exception) {
            ""
        }
    }

    private fun firstImageSrc(html: String): String? {
        val doc = Jsoup.parse(html)
        val img = doc.selectFirst("img[src], image")
        val src = img?.attr("src")?.ifBlank { img.attr("xlink:href") }?.ifBlank { img.attr("href") }
        return src?.takeIf { it.isNotBlank() }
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

    private data class TocHit(val title: String, val href: String, val level: Int)

    /** EPUB 3 nav first, then EPUB 2 NCX. Order follows the document. */
    internal fun parseNavToc(html: String): List<Pair<String, String>> {
        return parseNavTocLeveled(html).map { it.first to it.second }
    }

    internal fun parseNcxToc(xml: String): List<Pair<String, String>> {
        return parseNcxTocLeveled(xml).map { it.first to it.second }
    }

    private fun parseNavTocLeveled(html: String): List<Triple<String, String, Int>> {
        val nav = Jsoup.parse(html)
        val root = nav.selectFirst("nav[*|type=toc], nav[epub\\:type=toc], nav#toc, nav") ?: nav
        val out = ArrayList<Triple<String, String, Int>>()
        root.select("a[href]").forEach { a ->
            val href = normalizeHref(a.attr("href"))
            val label = a.text().trim()
            if (href.isBlank() || label.isBlank()) return@forEach
            var level = 0
            var parent = a.parent()
            while (parent != null) {
                if (parent.tagName().equals("ol", true) || parent.tagName().equals("ul", true)) level++
                parent = parent.parent()
            }
            out.add(Triple(label, href, (level - 1).coerceAtLeast(0)))
        }
        return out
    }

    private fun parseNcxTocLeveled(xml: String): List<Triple<String, String, Int>> {
        val ncx = Jsoup.parse(xml, "", Parser.xmlParser())
        val out = ArrayList<Triple<String, String, Int>>()
        fun walk(node: org.jsoup.nodes.Element, level: Int) {
            node.children().filter { it.tagName().equals("navPoint", true) }.forEach { np ->
                val label = np.selectFirst("navLabel > text, text")?.text()?.trim().orEmpty()
                val src = np.selectFirst("content")?.attr("src").orEmpty()
                val href = normalizeHref(src)
                if (href.isNotBlank() && label.isNotBlank()) out.add(Triple(label, href, level))
                walk(np, level + 1)
            }
        }
        val map = ncx.selectFirst("navMap") ?: ncx
        walk(map, 0)
        return out
    }

    private fun loadToc(
        zip: ZipFile,
        opf: Document,
        manifest: Map<String, ManifestItem>,
        opfDir: String
    ): List<TocHit> {
        val navItem = manifest.values.firstOrNull { it.properties.split(' ').contains("nav") }
        if (navItem != null) {
            val navHtml = readZip(zip, resolve(opfDir, navItem.href))
            if (navHtml != null) {
                val hits = parseNavTocLeveled(navHtml).map { TocHit(it.first, it.second, it.third) }
                if (hits.isNotEmpty()) return hits
            }
        }
        val ncxId = opf.selectFirst("spine")?.attr("toc")
        val ncxItem = when {
            !ncxId.isNullOrBlank() -> manifest[ncxId]
            else -> manifest.values.firstOrNull { it.mediaType.contains("ncx") || it.href.endsWith(".ncx", true) }
        }
        if (ncxItem != null) {
            val ncxXml = readZip(zip, resolve(opfDir, ncxItem.href))
            if (ncxXml != null) {
                return parseNcxTocLeveled(ncxXml).map { TocHit(it.first, it.second, it.third) }
            }
        }
        return emptyList()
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
