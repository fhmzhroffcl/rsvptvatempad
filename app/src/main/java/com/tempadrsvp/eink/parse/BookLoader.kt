package com.tempadrsvp.eink.parse

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.util.Locale

object BookLoader {
    fun loadSample(): BookDocument = SampleText.document

    fun loadPaste(text: String): BookDocument {
        val trimmed = text.trim()
        val id = "paste:" + trimmed.hashCode().toUInt().toString(16)
        val chapters = TxtParser.splitChapters(trimmed)
        val contents = chapters.mapIndexed { index, chapter -> TocEntry(chapter.title, index) }
        return BookDocument(id, "PASTED TEXT", chapters, SourceType.PASTE, contents = contents)
    }

    fun loadFile(file: File): BookDocument {
        val id = file.absolutePath
        val title = file.nameWithoutExtension
        val lower = file.name.lowercase(Locale.US)
        return when {
            lower.endsWith(".epub") -> EpubParser.parse(file, id, title)
            lower.endsWith(".pdf") -> PdfParser.parse(file, id, title)
            else -> TxtParser.parse(file.readBytes(), title, id, file.absolutePath)
        }
    }

    fun loadUri(context: Context, uri: Uri): BookDocument {
        if (uri.scheme == "file") {
            val path = uri.path ?: throw IllegalArgumentException("Missing file path")
            return loadFile(File(path))
        }
        val resolver = context.contentResolver
        val name = queryDisplayName(resolver, uri) ?: uri.lastPathSegment ?: "document"
        val mime = resolver.getType(uri)?.lowercase(Locale.US).orEmpty()
        val lower = name.lowercase(Locale.US)
        val id = uri.toString()
        val cacheDir = File(context.cacheDir, "books").apply { mkdirs() }

        return when {
            mime.contains("epub") || lower.endsWith(".epub") -> {
                val cache = File(cacheDir, "current.epub")
                resolver.openInputStream(uri).use { input ->
                    requireNotNull(input) { "Unable to open EPUB" }
                    EpubParser.parse(input, cache, id, name.substringBeforeLast('.'))
                }
            }
            mime.contains("pdf") || lower.endsWith(".pdf") -> {
                val cache = File(cacheDir, "current.pdf")
                resolver.openInputStream(uri).use { input ->
                    requireNotNull(input) { "Unable to open PDF" }
                    PdfParser.parse(input, cache, id, name.substringBeforeLast('.'))
                }
            }
            else -> {
                resolver.openInputStream(uri).use { input ->
                    requireNotNull(input) { "Unable to open text" }
                    TxtParser.parse(input, name.substringBeforeLast('.'), id)
                }
            }
        }
    }

    fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return c.getString(idx)
            }
        }
        return null
    }
}
