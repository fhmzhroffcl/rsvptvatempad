package com.tempadrsvp.eink.persist

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingStoreTest {
    @Test
    fun roundTripProgressAndSettings() {
        val store = ReadingStore(MemoryStore())
        store.saveSettings(
            AppSettings(
                wpm = 300,
                fontStep = 3,
                chunkSize = 2,
                chunkMode = 2,
                darkMode = true,
                autoClearEvery = 100,
                lastBookId = "book-1",
                booksFolder = "/storage/emulated/0/Books",
                lastBookTitle = "Field Notes",
                storagePromptShown = true,
                rsvpMode = 2,
                pauseWeight = 3,
                warmupRamp = true,
                wpmStep = 25,
                fontFamily = 1,
                language = "bm",
                onboardingCompleted = true
            )
        )
        val settings = store.loadSettings()
        assertEquals(300, settings.wpm)
        assertEquals(3, settings.fontStep)
        assertEquals(2, settings.chunkSize)
        assertEquals(2, settings.chunkMode)
        assertTrue(settings.darkMode)
        assertEquals(100, settings.autoClearEvery)
        assertEquals(2, settings.rsvpMode)
        assertEquals(3, settings.pauseWeight)
        assertTrue(settings.warmupRamp)
        assertEquals(25, settings.wpmStep)
        assertEquals(1, settings.fontFamily)
        assertEquals("/storage/emulated/0/Books", settings.booksFolder)
        assertEquals("Field Notes", settings.lastBookTitle)
        assertTrue(settings.storagePromptShown)
        assertEquals("bm", settings.language)
        assertTrue(settings.onboardingCompleted)

        store.saveProgress(ReadingProgress("book-1", 42, 2, 300, wordCount = 900, pageCount = 0))
        val progress = store.loadProgress("book-1")
        assertNotNull(progress)
        assertEquals(42, progress!!.wordIndex)
        assertEquals(2, progress.chapterIndex)
        assertEquals(300, progress.wpm)
        assertEquals(900, progress.wordCount)

        store.saveBookmark("book-1", 42)
        assertEquals(42, store.loadBookmark("book-1"))
        assertEquals(-1, store.loadBookmark("missing"))
    }

    @Test
    fun recentsKeepMostRecentFirstAndEscapePipes() {
        val store = ReadingStore(MemoryStore())
        store.addRecent(RecentFile("a", "Alpha", "content://a", "TXT"))
        store.addRecent(RecentFile("b", "Beta|File", "content://b", "EPUB"))
        store.addRecent(RecentFile("a", "Alpha 2", "content://a", "TXT"))
        val recents = store.loadRecents()
        assertEquals(2, recents.size)
        assertEquals("a", recents[0].id)
        assertEquals("Alpha 2", recents[0].title)
        assertEquals("Beta|File", recents[1].title)
    }
}
