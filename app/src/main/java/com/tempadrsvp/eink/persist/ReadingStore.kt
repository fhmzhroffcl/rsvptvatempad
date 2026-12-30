package com.tempadrsvp.eink.persist

import com.tempadrsvp.eink.rsvp.RsvpOptions
import com.tempadrsvp.eink.rsvp.Timing

data class ReadingProgress(
    val bookId: String,
    val wordIndex: Int,
    val chapterIndex: Int,
    val wpm: Int,
    val wordCount: Int = 0,
    val pageCount: Int = 0,
    val tokenizer: String = ""
)

data class RecentFile(
    val id: String,
    val title: String,
    val uri: String,
    val sourceType: String
)

data class AppSettings(
    val wpm: Int = Timing.DEFAULT_WPM,
    val fontStep: Int = 2,
    val chunkSize: Int = 1,
    val darkMode: Boolean = false,
    val autoClearEvery: Int = 0,
    val lastBookId: String = "",
    val booksFolder: String = "",
    val lastBookTitle: String = "",
    val storagePromptShown: Boolean = false,
    val rsvpMode: Int = RsvpOptions.MODE_ORP,
    val chunkMode: Int = 1,
    val focalStyle: Int = RsvpOptions.FOCAL_BOLD_TICKS,
    val anchorPct: Int = 36,
    val wpmStep: Int = Timing.WPM_STEP,
    val pauseWeight: Int = RsvpOptions.PAUSE_NORMAL,
    val warmupRamp: Boolean = false,
    val rewindOnResume: Int = RsvpOptions.REWIND_OFF,
    val fontFamily: Int = RsvpOptions.FONT_MONO,
    val rockchipFastEpd: Boolean = true,
    val volKeyMode: Int = RsvpOptions.KEYS_SENTENCE,
    val jumpSize: Int = RsvpOptions.JUMP_SENTENCE,
    val language: String = "en",
    val onboardingCompleted: Boolean = false,
    val reducedMotion: Boolean = false,
    val keyDebug: Boolean = false,
    val prunedEarthIds: String = "",
    val incursionFreq: String = "CALM",
    val coverStyle: String = "FS"
)

/**
 * Local reading-state persistence. Uses a compact escaped text format so it
 * can be unit-tested on the JVM without Android org.json stubs.
 */
class ReadingStore(private val kv: KeyValueStore) {

    fun loadSettings(): AppSettings = AppSettings(
        wpm = Timing.clampWpm(kv.getInt(KEY_WPM, Timing.DEFAULT_WPM)),
        fontStep = kv.getInt(KEY_FONT, 2).coerceIn(0, 5),
        chunkSize = RsvpOptions.clampChunk(kv.getInt(KEY_CHUNK, 1)).let { if (it == RsvpOptions.CHUNK_PHRASE) 1 else it.coerceAtMost(4) },
        darkMode = kv.getBoolean(KEY_DARK, false),
        autoClearEvery = kv.getInt(KEY_AUTOCLEAR, 0).let { if (it in AUTO_CLEAR_OPTIONS) it else 0 },
        lastBookId = kv.getString(KEY_LAST_BOOK, "") ?: "",
        booksFolder = kv.getString(KEY_BOOKS_FOLDER, "") ?: "",
        lastBookTitle = kv.getString(KEY_LAST_TITLE, "") ?: "",
        storagePromptShown = kv.getBoolean(KEY_STORAGE_PROMPT, false),
        rsvpMode = kv.getInt(KEY_MODE, RsvpOptions.MODE_ORP).coerceIn(0, 3),
        chunkMode = RsvpOptions.clampChunk(kv.getInt(KEY_CHUNK, 1)),
        focalStyle = kv.getInt(KEY_FOCAL, RsvpOptions.FOCAL_BOLD_TICKS).coerceIn(0, 3),
        anchorPct = kv.getInt(KEY_ANCHOR, 36).let { if (it in RsvpOptions.ANCHORS) it else 36 },
        wpmStep = Timing.clampStep(kv.getInt(KEY_WPM_STEP, Timing.WPM_STEP)),
        pauseWeight = kv.getInt(KEY_PAUSE, RsvpOptions.PAUSE_NORMAL).coerceIn(0, 3),
        warmupRamp = kv.getBoolean(KEY_WARMUP, false),
        rewindOnResume = kv.getInt(KEY_REWIND, RsvpOptions.REWIND_OFF).coerceIn(0, 3),
        fontFamily = kv.getInt(KEY_FONT_FAMILY, RsvpOptions.FONT_MONO).coerceIn(0, 2),
        rockchipFastEpd = kv.getBoolean(KEY_FAST_EPD, true),
        volKeyMode = kv.getInt(KEY_VOL, RsvpOptions.KEYS_SENTENCE).coerceIn(0, 2),
        jumpSize = kv.getInt(KEY_JUMP, RsvpOptions.JUMP_SENTENCE).coerceIn(0, 2),
        language = kv.getString(KEY_LANG, "en").let { if (it == "bm") "bm" else "en" },
        onboardingCompleted = kv.getBoolean(KEY_ONBOARDING, false),
        reducedMotion = kv.getBoolean(KEY_REDUCED_MOTION, false),
        keyDebug = kv.getBoolean(KEY_KEY_DEBUG, false),
        prunedEarthIds = kv.getString(KEY_PRUNED_EARTHS, "") ?: "",
        incursionFreq = kv.getString(KEY_INCURSION_FREQ, "CALM") ?: "CALM",
        coverStyle = kv.getString(KEY_COVER_STYLE, "FS") ?: "FS"
    )

    fun saveSettings(settings: AppSettings) {
        kv.putInt(KEY_WPM, Timing.clampWpm(settings.wpm))
        kv.putInt(KEY_FONT, settings.fontStep.coerceIn(0, 5))
        kv.putInt(
            KEY_CHUNK,
            RsvpOptions.clampChunk(if (settings.chunkMode != 1) settings.chunkMode else settings.chunkSize)
        )
        kv.putBoolean(KEY_DARK, settings.darkMode)
        kv.putInt(KEY_AUTOCLEAR, if (settings.autoClearEvery in AUTO_CLEAR_OPTIONS) settings.autoClearEvery else 0)
        kv.putString(KEY_LAST_BOOK, settings.lastBookId)
        kv.putString(KEY_BOOKS_FOLDER, settings.booksFolder)
        kv.putString(KEY_LAST_TITLE, settings.lastBookTitle)
        kv.putBoolean(KEY_STORAGE_PROMPT, settings.storagePromptShown)
        kv.putInt(KEY_MODE, settings.rsvpMode.coerceIn(0, 3))
        kv.putInt(KEY_FOCAL, settings.focalStyle.coerceIn(0, 3))
        kv.putInt(KEY_ANCHOR, if (settings.anchorPct in RsvpOptions.ANCHORS) settings.anchorPct else 36)
        kv.putInt(KEY_WPM_STEP, Timing.clampStep(settings.wpmStep))
        kv.putInt(KEY_PAUSE, settings.pauseWeight.coerceIn(0, 3))
        kv.putBoolean(KEY_WARMUP, settings.warmupRamp)
        kv.putInt(KEY_REWIND, settings.rewindOnResume.coerceIn(0, 3))
        kv.putInt(KEY_FONT_FAMILY, settings.fontFamily.coerceIn(0, 2))
        kv.putBoolean(KEY_FAST_EPD, settings.rockchipFastEpd)
        kv.putInt(KEY_VOL, settings.volKeyMode.coerceIn(0, 2))
        kv.putInt(KEY_JUMP, settings.jumpSize.coerceIn(0, 2))
        kv.putString(KEY_LANG, if (settings.language == "bm") "bm" else "en")
        kv.putBoolean(KEY_ONBOARDING, settings.onboardingCompleted)
        kv.putBoolean(KEY_REDUCED_MOTION, settings.reducedMotion)
        kv.putBoolean(KEY_KEY_DEBUG, settings.keyDebug)
        kv.putString(KEY_PRUNED_EARTHS, settings.prunedEarthIds)
        kv.putString(KEY_INCURSION_FREQ, settings.incursionFreq)
        kv.putString(KEY_COVER_STYLE, settings.coverStyle)
    }

    fun saveProgress(progress: ReadingProgress) {
        val payload = listOf(
            escape(progress.bookId),
            progress.wordIndex.coerceAtLeast(0).toString(),
            progress.chapterIndex.coerceAtLeast(0).toString(),
            Timing.clampWpm(progress.wpm).toString(),
            progress.wordCount.coerceAtLeast(0).toString(),
            progress.pageCount.coerceAtLeast(0).toString(),
            progress.tokenizer
        ).joinToString("|")
        kv.putString(progressKey(progress.bookId), payload)
        kv.putString(KEY_LAST_BOOK, progress.bookId)
        kv.putInt(KEY_WPM, Timing.clampWpm(progress.wpm))
    }

    fun loadProgress(bookId: String): ReadingProgress? {
        val raw = kv.getString(progressKey(bookId), null) ?: return null
        val parts = splitEscaped(raw)
        if (parts.size < 4) return null
        return try {
            ReadingProgress(
                bookId = unescape(parts[0]).ifBlank { bookId },
                wordIndex = parts[1].toInt().coerceAtLeast(0),
                chapterIndex = parts[2].toInt().coerceAtLeast(0),
                wpm = Timing.clampWpm(parts[3].toInt()),
                wordCount = parts.getOrNull(4)?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                pageCount = parts.getOrNull(5)?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                tokenizer = parts.getOrNull(6).orEmpty()
            )
        } catch (_: Exception) {
            null
        }
    }

    fun addRecent(file: RecentFile) {
        val list = loadRecents().toMutableList()
        list.removeAll { it.id == file.id }
        list.add(0, file)
        while (list.size > MAX_RECENTS) list.removeAt(list.lastIndex)
        val encoded = list.joinToString("\n") { item ->
            listOf(escape(item.id), escape(item.title), escape(item.uri), escape(item.sourceType))
                .joinToString("|")
        }
        kv.putString(KEY_RECENTS, encoded)
    }

    fun loadRecents(): List<RecentFile> {
        val raw = kv.getString(KEY_RECENTS, null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return raw.split('\n').mapNotNull { line ->
            val parts = splitEscaped(line)
            if (parts.size < 4) null
            else RecentFile(
                id = unescape(parts[0]),
                title = unescape(parts[1]),
                uri = unescape(parts[2]),
                sourceType = unescape(parts[3])
            )
        }
    }

    /** Legacy single-slot write. Adds or replaces the bookmark at [wordIndex]. */
    fun saveBookmark(bookId: String, wordIndex: Int) {
        val existing = loadBookmarks(bookId)
        if (existing.any { it.wordIndex == wordIndex }) {
            kv.putInt(bookmarkKey(bookId), wordIndex.coerceAtLeast(0))
            return
        }
        addBookmark(
            Bookmark(
                id = "legacy-$wordIndex",
                bookId = bookId,
                wordIndex = wordIndex.coerceAtLeast(0),
                chapterName = "",
                percent = 0,
                snippet = "",
                timestamp = 0L,
                label = ""
            )
        )
    }

    /** Latest bookmark word index, or the migrated legacy slot. */
    fun loadBookmark(bookId: String): Int {
        val marks = loadBookmarks(bookId)
        if (marks.isNotEmpty()) return marks.maxBy { it.timestamp }.wordIndex
        return kv.getInt(bookmarkKey(bookId), -1)
    }

    fun loadBookmarks(bookId: String): List<Bookmark> {
        migrateLegacyBookmark(bookId)
        val raw = kv.getString(bookmarksKey(bookId), null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return raw.split('\n').mapNotNull { line -> decodeBookmark(bookId, line) }
            .sortedBy { it.wordIndex }
    }

    fun addBookmark(mark: Bookmark): List<Bookmark> {
        val list = loadBookmarks(mark.bookId).toMutableList()
        list.removeAll { it.id == mark.id || it.wordIndex == mark.wordIndex }
        list.add(mark)
        saveBookmarks(mark.bookId, list)
        return loadBookmarks(mark.bookId)
    }

    fun deleteBookmark(bookId: String, id: String): List<Bookmark> {
        val list = loadBookmarks(bookId).filterNot { it.id == id }
        saveBookmarks(bookId, list)
        if (list.isEmpty()) kv.remove(bookmarkKey(bookId))
        return list
    }

    fun renameBookmark(bookId: String, id: String, label: String): List<Bookmark> {
        val list = loadBookmarks(bookId).map {
            if (it.id == id) it.copy(label = label.trim()) else it
        }
        saveBookmarks(bookId, list)
        return list
    }

    fun bookmarkAt(bookId: String, wordIndex: Int): Bookmark? =
        loadBookmarks(bookId).firstOrNull { it.wordIndex == wordIndex }

    private fun saveBookmarks(bookId: String, marks: List<Bookmark>) {
        val encoded = marks.sortedBy { it.wordIndex }.joinToString("\n") { encodeBookmark(it) }
        kv.putString(bookmarksKey(bookId), encoded)
    }

    private fun migrateLegacyBookmark(bookId: String) {
        val legacy = kv.getInt(bookmarkKey(bookId), -1)
        if (legacy < 0) return
        val raw = kv.getString(bookmarksKey(bookId), null)
        if (!raw.isNullOrBlank()) {
            kv.remove(bookmarkKey(bookId))
            return
        }
        val mark = Bookmark(
            id = "migrated-$legacy",
            bookId = bookId,
            wordIndex = legacy,
            chapterName = "",
            percent = 0,
            snippet = "",
            timestamp = 0L,
            label = "MIGRATED"
        )
        kv.putString(bookmarksKey(bookId), encodeBookmark(mark))
        kv.remove(bookmarkKey(bookId))
    }

    private fun encodeBookmark(mark: Bookmark): String = listOf(
        ReadingStore.escape(mark.id),
        mark.wordIndex.coerceAtLeast(0).toString(),
        ReadingStore.escape(mark.chapterName),
        mark.percent.coerceIn(0, 100).toString(),
        ReadingStore.escape(mark.snippet),
        mark.timestamp.toString(),
        ReadingStore.escape(mark.label),
        mark.tokenizer
    ).joinToString("|")

    private fun decodeBookmark(bookId: String, line: String): Bookmark? {
        val parts = ReadingStore.splitEscaped(line)
        if (parts.size < 6) return null
        return try {
            Bookmark(
                id = ReadingStore.unescape(parts[0]),
                bookId = bookId,
                wordIndex = parts[1].toInt().coerceAtLeast(0),
                chapterName = ReadingStore.unescape(parts[2]),
                percent = parts[3].toInt().coerceIn(0, 100),
                snippet = ReadingStore.unescape(parts[4]),
                timestamp = parts[5].toLong(),
                label = parts.getOrNull(6)?.let { ReadingStore.unescape(it) }.orEmpty(),
                tokenizer = parts.getOrNull(7).orEmpty()
            )
        } catch (_: Exception) {
            null
        }
    }

    fun savePasteText(text: String) {
        kv.putString(KEY_PASTE, text)
    }

    fun loadPasteText(): String = kv.getString(KEY_PASTE, "") ?: ""

    private fun progressKey(bookId: String): String =
        "progress:" + bookId.hashCode().toUInt().toString(16)

    private fun bookmarkKey(bookId: String): String =
        "bookmark:" + bookId.hashCode().toUInt().toString(16)

    private fun bookmarksKey(bookId: String): String =
        "bookmarks:" + bookId.hashCode().toUInt().toString(16)

    companion object {
        const val KEY_WPM = "wpm"
        const val KEY_FONT = "font"
        const val KEY_CHUNK = "chunk"
        const val KEY_DARK = "dark"
        const val KEY_AUTOCLEAR = "autoclear"
        const val KEY_LAST_BOOK = "lastBook"
        const val KEY_RECENTS = "recents"
        const val KEY_PASTE = "paste"
        const val KEY_BOOKS_FOLDER = "booksFolder"
        const val KEY_LAST_TITLE = "lastTitle"
        const val KEY_STORAGE_PROMPT = "storagePromptShown"
        const val KEY_MODE = "rsvpMode"
        const val KEY_FOCAL = "focalStyle"
        const val KEY_ANCHOR = "anchorPct"
        const val KEY_WPM_STEP = "wpmStep"
        const val KEY_PAUSE = "pauseWeight"
        const val KEY_WARMUP = "warmupRamp"
        const val KEY_REWIND = "rewindOnResume"
        const val KEY_FONT_FAMILY = "fontFamily"
        const val KEY_FAST_EPD = "rockchipFastEpd"
        const val KEY_VOL = "volKeyMode"
        const val KEY_JUMP = "jumpSize"
        const val KEY_LANG = "language"
        const val KEY_ONBOARDING = "onboarding_completed"
        const val KEY_REDUCED_MOTION = "reducedMotion"
        const val KEY_KEY_DEBUG = "keyDebug"
        const val KEY_PRUNED_EARTHS = "prunedEarthIds"
        const val KEY_INCURSION_FREQ = "incursionFreq"
        const val KEY_COVER_STYLE = "coverStyle"
        const val MAX_RECENTS = 12
        val AUTO_CLEAR_OPTIONS = RsvpOptions.AUTO_CLEAR

        fun escape(value: String): String =
            value.replace("\\", "\\\\").replace("|", "\\|").replace("\n", "\\n")

        fun unescape(value: String): String {
            val out = StringBuilder()
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '\\' && i + 1 < value.length) {
                    when (value[i + 1]) {
                        '\\' -> out.append('\\')
                        '|' -> out.append('|')
                        'n' -> out.append('\n')
                        else -> out.append(value[i + 1])
                    }
                    i += 2
                } else {
                    out.append(c)
                    i++
                }
            }
            return out.toString()
        }

        fun splitEscaped(line: String): List<String> {
            val parts = ArrayList<String>()
            val cur = StringBuilder()
            var i = 0
            while (i < line.length) {
                val c = line[i]
                if (c == '\\' && i + 1 < line.length) {
                    cur.append(c).append(line[i + 1])
                    i += 2
                } else if (c == '|') {
                    parts.add(cur.toString())
                    cur.setLength(0)
                    i++
                } else {
                    cur.append(c)
                    i++
                }
            }
            parts.add(cur.toString())
            return parts
        }
    }
}
