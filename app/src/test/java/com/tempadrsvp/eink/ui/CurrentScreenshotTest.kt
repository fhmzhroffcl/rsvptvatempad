package com.tempadrsvp.eink.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import android.widget.LinearLayout
import androidx.test.core.app.ApplicationProvider
import com.tempadrsvp.eink.cover.CoverFrame
import com.tempadrsvp.eink.i18n.L10n
import com.tempadrsvp.eink.parse.BookDocument
import com.tempadrsvp.eink.parse.TocEntry
import com.tempadrsvp.eink.persist.AppSettings
import com.tempadrsvp.eink.persist.Bookmark
import com.tempadrsvp.eink.rsvp.Orp
import com.tempadrsvp.eink.rsvp.RsvpOptions
import com.tempadrsvp.eink.storage.ShelfBook
import com.tempadrsvp.eink.parse.SourceType
import com.tempadrsvp.eink.tva.EarthFilter
import com.tempadrsvp.eink.tva.IncursionFreq
import com.tempadrsvp.eink.tva.TvaScreen
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w800dp-h480dp-land-mdpi", application = Application::class)
class CurrentScreenshotTest {
    @Test
    fun capturesCurrentScreens() {
        val out = File("/opt/cursor/artifacts")
        out.mkdirs()
        val docs = File("/agent/repos/rsvptvatempad/docs/screenshots")
        docs.mkdirs()
        L10n.set(L10n.EN)

        val context = ApplicationProvider.getApplicationContext<Application>()
        save(home(context), File(out, "s4-archive.png"), docs)
        save(reader(context, "TIMELINE", RsvpOptions.MODE_ORP), File(out, "s4-reader.png"), docs)
        save(reader(context, "INTERNATIONALIZATION", RsvpOptions.MODE_BIONIC), File(out, "s4-reader-bionic.png"), docs)
        save(bookmarks(context), File(out, "s4-bookmarks.png"), docs)
        save(chapters(context), File(out, "s4-chapters.png"), docs)
        save(settings(context), File(out, "s4-settings.png"), docs)

        val sim = TvaSimView(context)
        sim.bind(object : TvaSimView.Host {
            override fun onCloseSim() {}
            override fun onOpenGuidebookRsvp() {}
            override fun onOpenCaseRsvp(document: BookDocument) {}
            override fun onSimChanged() {}
        })
        sim.show(Palette.LIGHT)
        val monitor = sim.root.getChildAt(0)
        layout(monitor)

        sim.state.open(TvaScreen.MONITOR)
        sim.state.setFilter(EarthFilter.MCU)
        save(monitor, File(out, "s4-tva-monitor.png"), docs)

        sim.state.openTimeDoor()
        sim.state.skipDoorToGrown()
        save(monitor, File(out, "s4-tva-timedoor.png"), docs)

        sim.state.openArchive()
        sim.state.openDetail()
        save(monitor, File(out, "s4-tva-casefile.png"), docs)

        sim.state.open(TvaScreen.MONITOR)
        sim.state.popIncursion()
        save(monitor, File(out, "s4-tva-alert.png"), docs)
        sim.state.openIncursion()
        save(monitor, File(out, "s4-tva-incursion.png"), docs)

        sim.state.open(TvaScreen.CHRONO)
        sim.state.resetChrono()
        repeat(48) { sim.state.tickMotion(IncursionFreq.CHAOS) }
        save(monitor, File(out, "s4-tva-redline.png"), docs)

        sim.state.open(TvaScreen.GUIDE)
        save(monitor, File(out, "s4-tva-guidebook.png"), docs)

        L10n.set(L10n.BM)
        sim.show(Palette.LIGHT)
        sim.state.openArchive()
        sim.state.openDetail()
        save(monitor, File(out, "s4-tva-casefile-bm.png"), docs)
        L10n.set(L10n.EN)

        assertTrue(File(docs, "s4-archive.png").length() > 100)
        assertTrue(File(docs, "s4-tva-timedoor.png").length() > 100)
    }

    private fun home(context: Application): View {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
        }
        val header = HomeHeaderView(context).apply {
            palette = Palette.LIGHT
            bind("/storage/emulated/0/Books", 4)
        }
        val shelf = BookShelfView(context).apply {
            palette = Palette.LIGHT
            items = shelfItems()
        }
        val pager = ShelfPagerBar(context).apply { bind(0, 1, Palette.LIGHT) }
        val menu = MenuBarView(context).apply {
            palette = Palette.LIGHT
            activeKey = "ARCHIVE"
        }
        root.addView(header, LinearLayout.LayoutParams(800, 52))
        root.addView(shelf, LinearLayout.LayoutParams(800, 0, 1f))
        root.addView(pager.root, LinearLayout.LayoutParams(800, 28))
        root.addView(menu, LinearLayout.LayoutParams(800, 42))
        layout(root)
        return root
    }

    private fun shelfItems(): List<ShelfItem> {
        val rows = listOf(
            Triple("Alice's Adventures in Wonderland", "Lewis Carroll", "NEW"),
            Triple("The Time Machine", "H. G. Wells", "12%  P3/40"),
            Triple("Pride and Prejudice", "Jane Austen", "NEW"),
            Triple("Frankenstein", "Mary Shelley", "NEW")
        )
        return rows.mapIndexed { index, (title, author, progress) ->
            ShelfItem(
                ShelfBook("/tmp/pd-$index.epub", title, "EPUB", SourceType.EPUB, 1, 1),
                shelfCover(title, index),
                progress,
                author
            )
        }
    }

    private fun shelfCover(title: String, seed: Int): Bitmap {
        val art = Bitmap.createBitmap(90, 140, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(art)
        canvas.drawColor(Color.WHITE)
        val ink = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 3f
            isAntiAlias = false
        }
        val fill = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.FILL
            isAntiAlias = false
        }
        canvas.drawRect(4f, 4f, 86f, 136f, ink)
        when (seed % 4) {
            0 -> {
                canvas.drawCircle(45f, 62f, 26f, ink)
                canvas.drawLine(45f, 88f, 45f, 122f, ink)
                canvas.drawLine(28f, 108f, 62f, 108f, ink)
            }
            1 -> {
                canvas.drawRect(20f, 28f, 70f, 118f, ink)
                canvas.drawLine(20f, 48f, 70f, 48f, ink)
                canvas.drawLine(28f, 64f, 62f, 64f, ink)
                canvas.drawLine(28f, 78f, 62f, 78f, ink)
            }
            2 -> {
                canvas.drawCircle(45f, 70f, 32f, ink)
                canvas.drawCircle(45f, 70f, 12f, fill)
            }
            else -> {
                canvas.drawLine(16f, 28f, 74f, 118f, ink)
                canvas.drawLine(74f, 28f, 16f, 118f, ink)
                canvas.drawRect(30f, 52f, 60f, 94f, ink)
            }
        }
        val shelf = CoverFrame.shelf(art, title, title.hashCode(), 107, 150)
        art.recycle()
        return shelf
    }

    private fun reader(context: Application, word: String, mode: Int): View {
        val view = RsvpViewportView(context)
        view.palette = Palette.LIGHT
        view.fontPx = 52f
        view.rsvpMode = mode
        view.showWord(word, Orp.focalIndex(word), false, previous = "SACRED", next = "HOLDS")
        layout(view)
        return view
    }

    private fun bookmarks(context: Application): View {
        val view = BookmarksView(context)
        view.palette = Palette.LIGHT
        view.bookTitle = "The Time Machine"
        view.marks = listOf(
            Bookmark("1", "tm", 120, "Chapter 1", 12, "The Time Traveller", 1_767_000_000_000L, "OPENING"),
            Bookmark("2", "tm", 840, "Chapter 4", 41, "The palace of Green Porcelain", 1_767_086_400_000L, "PALACE"),
            Bookmark("3", "tm", 1600, "Chapter 10", 78, "Further vision", 1_767_172_800_000L, "ENDING")
        )
        layout(view)
        return view
    }

    private fun chapters(context: Application): View {
        val view = ChaptersView(context)
        view.palette = Palette.LIGHT
        view.bind(
            listOf(
                TocEntry("Chapter 1", 0),
                TocEntry("Chapter 2", 1),
                TocEntry("Chapter 3", 2),
                TocEntry("Chapter 4", 3)
            ),
            1,
            "The Time Machine"
        )
        layout(view)
        return view
    }

    private fun settings(context: Application): View {
        val panel = SettingsPanel(context)
        panel.bind(object : SettingsPanel.Host {
            override fun currentSettings(): AppSettings = AppSettings(onboardingCompleted = true)
            override fun applySettings(settings: AppSettings) {}
            override fun booksFolderLabel(): String = "/storage/emulated/0/Books"
            override fun onGrantStorage() {}
            override fun onCloseSettings() {}
            override fun onRunOnboarding() {}
            override fun onToggleLanguage() {}
            override fun onRegenerateCovers() {}
            override fun onExportCovers() {}
        })
        panel.show(Palette.LIGHT)
        layout(panel.root)
        return panel.root
    }

    private fun layout(view: View) {
        view.measure(
            View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(480, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, 800, 480)
    }

    private fun save(view: View, dest: File, docs: File) {
        val bitmap = Bitmap.createBitmap(800, 480, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        FileOutputStream(dest).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        dest.copyTo(File(docs, dest.name), overwrite = true)
    }
}
