package com.tempadrsvp.eink.storage

import com.tempadrsvp.eink.parse.SourceType
import java.io.File
import java.util.Locale

data class ShelfBook(
    val path: String,
    val title: String,
    val format: String,
    val sourceType: SourceType,
    val sizeBytes: Long,
    val modified: Long
)

object BookScanner {
    private val BOOK_EXT = setOf("epub", "pdf", "txt")

    fun isBookFile(file: File): Boolean {
        if (!file.isFile) return false
        val ext = file.extension.lowercase(Locale.US)
        return ext in BOOK_EXT
    }

    fun sourceTypeFor(file: File): SourceType {
        return when (file.extension.lowercase(Locale.US)) {
            "epub" -> SourceType.EPUB
            "pdf" -> SourceType.PDF
            else -> SourceType.TXT
        }
    }

    fun formatTag(type: SourceType): String = when (type) {
        SourceType.EPUB -> "EPUB"
        SourceType.PDF -> "PDF"
        SourceType.TXT -> "TXT"
        SourceType.PASTE -> "PASTE"
        SourceType.SAMPLE -> "SAMPLE"
    }

    /**
     * Scan the preferred Books folder first. If it is missing or empty, also
     * scan Download / Documents / eBooks / SD Books, matching KOReader's
     * habit of starting from a Books home folder.
     */
    fun scanLibrary(preferredDir: File?): List<ShelfBook> {
        val found = LinkedHashMap<String, ShelfBook>()
        val preferred = preferredDir ?: StorageAccess.defaultBooksDir()
        collect(preferred, found, recursive = true)
        if (found.isEmpty()) {
            StorageAccess.candidateBookDirs(preferred.absolutePath).forEach { dir ->
                if (dir.absolutePath != preferred.absolutePath) {
                    collect(dir, found, recursive = dir.name.equals("Books", true) || dir.name.equals("eBooks", true))
                }
            }
        }
        return found.values.sortedBy { it.title.lowercase(Locale.US) }
    }

    fun listBrowser(dir: File): List<File> {
        val files = dir.listFiles()?.toList().orEmpty()
        val folders = files.filter { it.isDirectory && !it.name.startsWith(".") }
            .sortedBy { it.name.lowercase(Locale.US) }
        val books = files.filter { isBookFile(it) }
            .sortedBy { it.name.lowercase(Locale.US) }
        return folders + books
    }

    private fun collect(dir: File, out: MutableMap<String, ShelfBook>, recursive: Boolean) {
        if (!dir.exists() || !dir.isDirectory || !dir.canRead()) return
        val children = dir.listFiles() ?: return
        for (child in children) {
            if (child.name.startsWith(".")) continue
            if (child.isDirectory && recursive) {
                collect(child, out, recursive = true)
            } else if (isBookFile(child)) {
                val type = sourceTypeFor(child)
                out[child.absolutePath] = ShelfBook(
                    path = child.absolutePath,
                    title = child.nameWithoutExtension,
                    format = formatTag(type),
                    sourceType = type,
                    sizeBytes = child.length(),
                    modified = child.lastModified()
                )
            }
        }
    }
}
