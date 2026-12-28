package com.tempadrsvp.eink.persist

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BookmarkStoreTest {
    @Test
    fun savesMultipleBookmarksAndRestoresThem() {
        val kv = MemoryStore()
        val store = ReadingStore(kv)
        store.addBookmark(mark("a", 12, "STANDBY", 10, "the eye stays still", 1000L, "OPENING"))
        store.addBookmark(mark("b", 40, "SACRED TIMELINE", 44, "a branch is a deviation", 2000L, ""))
        val loaded = store.loadBookmarks("book-1")
        assertEquals(2, loaded.size)
        assertEquals(12, loaded[0].wordIndex)
        assertEquals("OPENING", loaded[0].label)
        assertEquals("SACRED TIMELINE", loaded[1].chapterName)
        assertEquals(44, loaded[1].percent)
        assertTrue(loaded[1].snippet.contains("branch"))
        assertEquals(2000L, loaded[1].timestamp)
        val again = ReadingStore(kv).loadBookmarks("book-1")
        assertEquals(2, again.size)
        assertEquals("OPENING", again[0].label)
    }

    @Test
    fun jumpRenameAndDelete() {
        val store = ReadingStore(MemoryStore())
        store.addBookmark(mark("a", 12, "STANDBY", 10, "snippet one", 1L, ""))
        store.addBookmark(mark("b", 40, "FIELD USE", 80, "snippet two", 2L, ""))
        val jump = store.loadBookmarks("book-1").first { it.id == "b" }
        assertEquals(40, jump.wordIndex)
        store.renameBookmark("book-1", "b", "FIELD")
        assertEquals("FIELD", store.loadBookmarks("book-1").first { it.id == "b" }.label)
        store.deleteBookmark("book-1", "a")
        val left = store.loadBookmarks("book-1")
        assertEquals(1, left.size)
        assertEquals("b", left[0].id)
    }

    @Test
    fun migratesLegacySingleBookmark() {
        val kv = MemoryStore()
        val bookId = "legacy-book"
        kv.putInt("bookmark:" + bookId.hashCode().toUInt().toString(16), 27)
        val store = ReadingStore(kv)
        val marks = store.loadBookmarks(bookId)
        assertEquals(1, marks.size)
        assertEquals(27, marks[0].wordIndex)
        assertEquals("MIGRATED", marks[0].label)
        assertEquals(27, store.loadBookmark(bookId))
        assertEquals(-1, kv.getInt("bookmark:" + bookId.hashCode().toUInt().toString(16), -1))
    }

    private fun mark(
        id: String,
        word: Int,
        chapter: String,
        percent: Int,
        snippet: String,
        time: Long,
        label: String
    ) = Bookmark(id, "book-1", word, chapter, percent, snippet, time, label)
}
