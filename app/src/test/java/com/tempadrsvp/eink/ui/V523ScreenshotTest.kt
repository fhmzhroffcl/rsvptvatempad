package com.tempadrsvp.eink.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.tempadrsvp.eink.cover.CoverCache
import com.tempadrsvp.eink.cover.CoverExtractor
import com.tempadrsvp.eink.cover.CoverFrame
import com.tempadrsvp.eink.cover.CoverHttp
import com.tempadrsvp.eink.cover.CoverLookup
import com.tempadrsvp.eink.cover.CoverStamp
import com.tempadrsvp.eink.cover.CoverStyle
import com.tempadrsvp.eink.parse.BookDocument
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
class V523ScreenshotTest {
    @Test
    fun capturesV523Screens() {
        val out = File("/opt/cursor/artifacts")
        out.mkdirs()
        val docs = File("/agent/repos/rsvptvatempad/docs/screenshots")
        docs.mkdirs()

        val context = ApplicationProvider.getApplicationContext<Application>()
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
        save(monitor, File(out, "v524-monitor.png"), docs)

        sim.state.open(TvaScreen.CHRONO)
        sim.state.resetChrono()
        repeat(48) { sim.state.tickMotion(IncursionFreq.CHAOS) }
        save(monitor, File(out, "v524-redline.png"), docs)

        sim.state.openTimeDoor()
        sim.state.skipDoorToGrown()
        save(monitor, File(out, "v524-timedoor.png"), docs)

        sim.state.setFilter(EarthFilter.COMICS)
        sim.state.openTimeDoor()
        sim.state.skipDoorToGrown()
        save(monitor, File(out, "v524-timedoor-comics.png"), docs)
        sim.state.setFilter(EarthFilter.MCU)
        sim.state.selectId("e617")
        sim.state.openTimeDoor()
        sim.state.skipDoorToGrown()
        save(monitor, File(out, "v524-timedoor-window.png"), docs)
        sim.state.selectId("e616")

        sim.state.openArchive()
        sim.state.openDetail()
        save(monitor, File(out, "v524-casefile.png"), docs)
        com.tempadrsvp.eink.i18n.L10n.set(com.tempadrsvp.eink.i18n.L10n.BM)
        sim.show(Palette.LIGHT)
        save(monitor, File(out, "v524-casefile-bm.png"), docs)
        com.tempadrsvp.eink.i18n.L10n.set(com.tempadrsvp.eink.i18n.L10n.EN)
        sim.show(Palette.LIGHT)

        val shelf = BookShelfView(context)
        shelf.palette = Palette.LIGHT
        shelf.items = shelfItems(context)
        layout(shelf)
        save(shelf, File(out, "v524-shelf.png"), docs)

        assertTrue(File(out, "v524-monitor.png").length() > 100)
        assertTrue(File(out, "v524-redline.png").length() > 100)
        assertTrue(File(out, "v524-timedoor.png").length() > 100)
        assertTrue(File(out, "v524-casefile.png").length() > 100)
        assertTrue(File(out, "v524-shelf.png").length() > 100)
    }

    private fun shelfItems(context: Application): List<ShelfItem> {
        val cache = CoverCache(context, CoverLookup(object : CoverHttp {
            override fun get(url: String): ByteArray? = null
        }))
        val rows = listOf(
            Triple("The Disappearers", "Marlon James", "01.jpg"),
            Triple("Project Hail Mary", "Andy Weir", "02.jpg"),
            Triple("The Odyssey", "Homer", "05.jpg"),
            Triple("Dark Reign - Fantastic Four 01", "Marvel", "")
        )
        return rows.mapIndexed { index, (title, author, file) ->
            val cover = if (file.isBlank()) {
                CoverFrame.wrap(null, title, author, "BK-%03d".format(index + 1), CoverStamp.NEW, title.hashCode(), 107, 150)
            } else framedCover(cache, title, author, file, index)
            ShelfItem(
                ShelfBook("/tmp/$index", title, "EPUB", SourceType.EPUB, 1, 1),
                cover,
                if (index == 1) "12%  P3/40" else "NEW",
                author
            )
        }
    }

    private fun framedCover(cache: CoverCache, title: String, author: String, file: String, index: Int): Bitmap? {
        val src = File("/tmp/cover-src", file)
        if (!src.isFile) return null
        val decoded = CoverExtractor.decodeDownscaled(src.readBytes()) ?: return null
            val processed = cache.processArt(decoded, CoverStyle.FS, CoverFrame.artBoxW(107), CoverFrame.artBoxH(150))
        val framed = CoverFrame.wrap(processed, title, author, "BK-%03d".format(index + 1), CoverStamp.NEW, title.hashCode(), 107, 150)
        decoded.recycle()
        processed.recycle()
        return framed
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
