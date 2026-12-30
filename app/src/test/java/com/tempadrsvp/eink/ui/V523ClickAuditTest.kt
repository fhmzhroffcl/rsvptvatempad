package com.tempadrsvp.eink.ui

import android.app.Application
import android.view.MotionEvent
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.tempadrsvp.eink.parse.BookDocument
import com.tempadrsvp.eink.parse.TocEntry
import com.tempadrsvp.eink.persist.Bookmark
import com.tempadrsvp.eink.tva.EarthFilter
import com.tempadrsvp.eink.tva.TvaScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w800dp-h480dp-land-mdpi", application = Application::class)
class V523ClickAuditTest {
    @Test
    fun filtersChangeTheVisibleEarthListAndCount() {
        val sim = sim()
        val monitor = layout(sim)
        sim.state.open(TvaScreen.ARCHIVE)
        val pruned = sim.state.earths.size
        tap(monitor, TvaSimView.FILTER_LEFT + 20f, 50f)
        assertEquals(EarthFilter.MCU, sim.state.filter)
        assertTrue(sim.state.earths.size != pruned || sim.state.filterCount(EarthFilter.MCU) > 0)
        tap(monitor, TvaSimView.FILTER_LEFT + TvaSimView.FILTER_SLOT + 20f, 50f)
        assertEquals(EarthFilter.COMICS, sim.state.filter)
        assertTrue(sim.state.earths.all { it.canon.name == "COMICS" })
        tap(monitor, TvaSimView.FILTER_LEFT + TvaSimView.FILTER_SLOT * 2 + 20f, 50f)
        assertEquals(EarthFilter.PRUNED, sim.state.filter)
        sim.handleKey(up = false)
        // Archive left/right steps files; monitor left/right cycles filters.
        sim.state.open(TvaScreen.MONITOR)
        val before = sim.state.filter
        sim.handleKey(up = false)
        assertNotEquals(before, sim.state.filter)
    }

    @Test
    fun topBarStripProgramsAndBottomButtonsChangeScreen() {
        val sim = sim()
        val monitor = layout(sim)
        sim.state.open(TvaScreen.MONITOR)
        tap(monitor, 200f, 20f)
        assertEquals(TvaScreen.MONITOR, sim.state.screen)
        tap(monitor, 450f, 20f)
        assertEquals(TvaScreen.DOWNLOAD, sim.state.screen)
        sim.state.open(TvaScreen.MONITOR)
        tap(monitor, 700f, 20f)
        assertEquals(TvaScreen.ARCHIVE, sim.state.screen)

        sim.state.open(TvaScreen.MONITOR)
        tap(monitor, 25f, TvaSimView.STRIP_TOP + 10f)
        assertEquals(TvaScreen.MONITOR, sim.state.screen)
        tap(monitor, 25f, TvaSimView.STRIP_TOP + TvaSimView.STRIP_SLOT + 10f)
        assertEquals(TvaScreen.LINEUP, sim.state.screen)
        tap(monitor, 25f, TvaSimView.STRIP_TOP + TvaSimView.STRIP_SLOT * 2 + 10f)
        assertEquals(TvaScreen.IDENTITY, sim.state.screen)
        tap(monitor, 25f, TvaSimView.STRIP_TOP + TvaSimView.STRIP_SLOT * 3 + 10f)
        assertEquals(TvaScreen.CHRONO, sim.state.screen)
        tap(monitor, 25f, TvaSimView.STRIP_TOP + TvaSimView.STRIP_SLOT * 4 + 10f)
        assertEquals(TvaScreen.LINEUP, sim.state.screen)

        sim.state.open(TvaScreen.MONITOR)
        tap(monitor, 80f, 96f)
        assertEquals(TvaScreen.MONITOR, sim.state.screen)
        tap(monitor, 80f, 112f)
        assertEquals(TvaScreen.IDENTITY, sim.state.screen)
        sim.state.open(TvaScreen.MONITOR)
        tap(monitor, 80f, 128f)
        assertEquals(TvaScreen.CHRONO, sim.state.screen)
        sim.state.open(TvaScreen.MONITOR)
        tap(monitor, 80f, 144f)
        assertEquals(TvaScreen.LINEUP, sim.state.screen)
        sim.state.open(TvaScreen.MONITOR)
        tap(monitor, 80f, 160f)
        assertEquals(TvaScreen.DOWNLOAD, sim.state.screen)

        sim.state.open(TvaScreen.MONITOR)
        val earth = sim.state.selected().id
        tap(monitor, 400f, 450f)
        assertEquals(TvaScreen.TIMELINE, sim.state.screen)
        sim.state.open(TvaScreen.MONITOR)
        var closed = false
        sim.bind(object : TvaSimView.Host {
            override fun onCloseSim() { closed = true }
            override fun onOpenGuidebookRsvp() {}
            override fun onOpenCaseRsvp(document: BookDocument) {}
            override fun onSimChanged() {}
        })
        tap(monitor, 700f, 450f)
        assertTrue(closed || sim.state.exitRequested)
        sim.state.open(TvaScreen.MONITOR)
        sim.state.setFilter(EarthFilter.MCU)
        val active = sim.state.earths.first { !it.sacred && !it.lost() }
        sim.state.selectId(active.id)
        tap(monitor, 80f, 450f)
        assertTrue(sim.state.isPruned(active.id) || sim.state.lastEvent.isNotBlank())
        assertTrue(earth.isNotBlank())
    }

    @Test
    fun animationRedrawDoesNotDropATap() {
        val sim = sim()
        val monitor = layout(sim)
        sim.state.open(TvaScreen.MONITOR)
        val down = android.view.MotionEvent.obtain(0, 0, android.view.MotionEvent.ACTION_DOWN, 400f, 450f, 0)
        monitor.dispatchTouchEvent(down)
        monitor.invalidate()
        val up = android.view.MotionEvent.obtain(10, 16, android.view.MotionEvent.ACTION_UP, 400f, 450f, 0)
        monitor.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
        assertEquals(TvaScreen.TIMELINE, sim.state.screen)
    }

    @Test
    fun archiveDetailChronoAndHomeControlsFire() {
        val sim = sim()
        val monitor = layout(sim)
        sim.state.openArchive()
        tap(monitor, 80f, 304f)
        tap(monitor, 80f, 100f)
        assertEquals(TvaScreen.DETAIL, sim.state.screen)
        tap(monitor, 400f, 450f)
        tap(monitor, 80f, 450f)
        assertEquals(TvaScreen.ARCHIVE, sim.state.screen)

        sim.state.open(TvaScreen.CHRONO)
        sim.state.resetChrono()
        repeat(220) { sim.state.tickMotion(com.tempadrsvp.eink.tva.IncursionFreq.CHAOS) }
        assertTrue(sim.state.pruneNow)
        val before = sim.state.selected().id
        sim.handleKey(false)
        assertTrue(sim.state.selected().id != before || sim.state.earths.size == 1)

        val context = ApplicationProvider.getApplicationContext<Application>()
        var menu = ""
        val bar = MenuBarView(context)
        bar.listener = MenuBarView.Listener { menu = it }
        layoutView(bar)
        tap(bar, 80f, 20f)
        assertEquals("TVA", menu)
        tap(bar, 240f, 20f)
        assertEquals("ARCHIVE", menu)
        tap(bar, 400f, 20f)
        assertEquals("IMPORT", menu)
        tap(bar, 560f, 20f)
        assertEquals("RESUME", menu)
        tap(bar, 740f, 20f)
        assertEquals("SET", menu)

        var page = 0
        val pager = ShelfPagerBar(context)
        pager.listener = ShelfPagerBar.Listener { page += it }
        pager.bind(1, 3, Palette.LIGHT)
        layoutView(pager.root)
        tap(pager.root, 40f, 12f)
        assertEquals(-1, page)
        tap(pager.root, 760f, 12f)
        assertEquals(0, page)

        var opened = false
        val shelf = BookShelfView(context)
        val book = com.tempadrsvp.eink.storage.ShelfBook("/tmp/a.epub", "The Disappearers", "EPUB", com.tempadrsvp.eink.parse.SourceType.EPUB, 1, 1)
        shelf.items = listOf(ShelfItem(book, null, "NEW", "Marlon James"))
        shelf.listener = object : BookShelfView.Listener {
            override fun onOpen(book: com.tempadrsvp.eink.storage.ShelfBook) { opened = true }
            override fun onPage(delta: Int) {}
        }
        layoutView(shelf)
        tap(shelf, 200f, 40f)
        assertTrue(opened)
    }

    @Test
    fun lineupArchiveGuideChronoAndTimelineRespond() {
        val sim = sim()
        val monitor = layout(sim)
        sim.state.open(TvaScreen.LINEUP)
        val first = sim.state.selectedIndex
        tap(monitor, 400f, 180f)
        assertTrue(sim.state.selectedIndex >= 0)
        swipe(monitor, 500f, 200f, 200f, 200f)
        assertNotEquals(first, sim.state.selectedIndex)

        sim.state.openArchive()
        tap(monitor, 80f, 100f)
        assertEquals(TvaScreen.DETAIL, sim.state.screen)
        val file = sim.state.selectedIndex
        sim.handleKey(false)
        assertNotEquals(file, sim.state.selectedIndex)

        sim.state.open(TvaScreen.GUIDE)
        val g = sim.state.guideIndex
        tap(monitor, 500f, 450f)
        assertEquals(g + 1, sim.state.guideIndex)
        tap(monitor, 80f, 450f)
        assertEquals(g, sim.state.guideIndex)

        sim.state.open(TvaScreen.CHRONO)
        val chronoEarth = sim.state.selectedIndex
        sim.handleKey(false)
        assertNotEquals(chronoEarth, sim.state.selectedIndex)
        assertTrue(sim.state.timelineSegment().isNotBlank())

        sim.state.openTimeDoor()
        sim.state.skipDoorToGrown()
        val before = sim.state.selected().id
        sim.handleKey(false)
        assertNotEquals(before, sim.state.selected().id)
        sim.state.travelSelected()
        assertTrue(sim.state.doorPhase.name == "TRAVEL" || sim.state.screen == TvaScreen.MONITOR)
    }

    @Test
    fun bookmarksChaptersAndReaderBarFire() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        var jumped = false
        var closed = false
        val marks = BookmarksView(context)
        marks.host = object : BookmarksView.Host {
            override fun onJump(mark: Bookmark) { jumped = true }
            override fun onRename(mark: Bookmark) {}
            override fun onDelete(mark: Bookmark) {}
            override fun onCloseBookmarks() { closed = true }
        }
        marks.marks = listOf(Bookmark("1", "b", 3, "CH", 10, "snip", 1L, "A"))
        layoutView(marks)
        tap(marks, 40f, 450f)
        assertTrue(jumped)
        tap(marks, 700f, 450f)
        assertTrue(closed)

        var chap = false
        val chapters = ChaptersView(context)
        chapters.host = object : ChaptersView.Host {
            override fun onJumpChapter(entry: TocEntry) { chap = true }
            override fun onPrevChapter() {}
            override fun onNextChapter() {}
            override fun onCloseChapters() {}
        }
        chapters.bind(listOf(TocEntry("One", 0, 0)), 0, "Book")
        layoutView(chapters)
        tap(chapters, 500f, 450f)
        assertTrue(chap)

        var action = ""
        val bar = ReaderIconBar(context)
        bar.listener = object : ReaderIconBar.Listener {
            override fun onAction(id: String) { action = id }
        }
        layoutView(bar)
        tap(bar, 20f, 20f)
        assertEquals("ARCHIVE", action)
        tap(bar, 400f, 20f)
        assertTrue(action.isNotBlank())
    }

    @Test
    fun chronoPruneTimeDoorTravelAndCaseButtonsFire() {
        val sim = sim()
        val monitor = layout(sim)
        sim.state.setFilter(EarthFilter.MCU)
        val active = sim.state.earths.first { !it.sacred && !it.lost() }
        sim.state.selectId(active.id)
        sim.state.open(TvaScreen.CHRONO)
        sim.state.resetChrono()
        repeat(220) { sim.state.tickMotion(com.tempadrsvp.eink.tva.IncursionFreq.CHAOS) }
        assertTrue(sim.state.pruneNow)
        tap(monitor, 80f, 450f)
        assertTrue(sim.state.isPruned(active.id))

        sim.state.setFilter(EarthFilter.MCU)
        sim.state.openTimeDoor()
        sim.state.skipDoorToGrown()
        val scene = com.tempadrsvp.eink.tva.TimeDoorLayout.build(
            800f,
            480f,
            statusOf = { id -> sim.state.statusOf(com.tempadrsvp.eink.tva.EarthCatalog.byId(id)) },
            date2012 = "2012",
            date2022 = "2022",
            date2026 = "2026",
            earthIds = sim.state.earths.map { it.id },
            selectedId = sim.state.selected().id
        )
        val other = scene.branches.first { it.earthId != sim.state.selected().id }
        val tip = other.points.first { it.y < 350f }
        tap(monitor, tip.x, tip.y)
        assertEquals(other.earthId, sim.state.selected().id)
        tap(monitor, tip.x, tip.y)
        assertTrue(sim.state.doorPhase.name == "TRAVEL" || sim.state.screen == TvaScreen.MONITOR)

        var opened = ""
        sim.bind(object : TvaSimView.Host {
            override fun onCloseSim() {}
            override fun onOpenGuidebookRsvp() {}
            override fun onOpenCaseRsvp(document: BookDocument) { opened = document.id }
            override fun onSimChanged() {}
        })
        sim.state.openArchive()
        sim.state.openDetail()
        tap(monitor, 400f, 450f)
        assertTrue(opened.startsWith("case:"))
        opened = ""
        tap(monitor, 700f, 450f)
        assertEquals("case:archive-all", opened)

        val context = ApplicationProvider.getApplicationContext<Application>()
        var freq = "CALM"
        val panel = SettingsPanel(context)
        panel.bind(object : SettingsPanel.Host {
            override fun currentSettings() = com.tempadrsvp.eink.persist.AppSettings(incursionFreq = freq)
            override fun applySettings(settings: com.tempadrsvp.eink.persist.AppSettings) { freq = settings.incursionFreq }
            override fun booksFolderLabel() = "/Books"
            override fun onGrantStorage() {}
            override fun onCloseSettings() {}
            override fun onRunOnboarding() {}
            override fun onToggleLanguage() {}
            override fun onRegenerateCovers() {}
            override fun onExportCovers() {}
        })
        panel.show(Palette.LIGHT)
        layoutView(panel.root)
        val button = findText(panel.root, "CALM")
        assertTrue(button != null)
        button!!.performClick()
        assertEquals("NORMAL", freq)
    }

    private fun findText(view: View, label: String): android.widget.TextView? {
        if (view is android.widget.TextView && view.text?.toString() == label) return view
        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) {
                findText(view.getChildAt(i), label)?.let { return it }
            }
        }
        return null
    }

    private fun sim(): TvaSimView {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val sim = TvaSimView(context)
        sim.bind(object : TvaSimView.Host {
            override fun onCloseSim() {}
            override fun onOpenGuidebookRsvp() {}
            override fun onOpenCaseRsvp(document: BookDocument) {}
            override fun onSimChanged() {}
        })
        sim.show(Palette.LIGHT)
        sim.state.open(TvaScreen.MONITOR)
        return sim
    }

    private fun layout(sim: TvaSimView): View {
        val monitor = sim.monitor()
        layoutView(monitor)
        return monitor
    }

    private fun layoutView(view: View) {
        view.measure(
            View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(480, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, 800, 480)
    }

    private fun tap(view: View, x: Float, y: Float) {
        val down = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, x, y, 0)
        val up = MotionEvent.obtain(10, 16, MotionEvent.ACTION_UP, x, y, 0)
        view.dispatchTouchEvent(down)
        view.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }

    private fun swipe(view: View, x1: Float, y1: Float, x2: Float, y2: Float) {
        val down = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, x1, y1, 0)
        val up = MotionEvent.obtain(10, 16, MotionEvent.ACTION_UP, x2, y2, 0)
        view.dispatchTouchEvent(down)
        view.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }
}
