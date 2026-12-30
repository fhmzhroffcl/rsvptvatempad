package com.tempadrsvp.eink.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.test.core.app.ApplicationProvider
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
        save(monitor, File(out, "v523-filters.png"), docs)

        sim.state.open(TvaScreen.CHRONO)
        sim.state.resetChrono()
        repeat(90) { sim.state.tickMotion(IncursionFreq.CHAOS) }
        save(monitor, File(out, "v523-redline.png"), docs)

        sim.state.openTimeDoor()
        sim.state.skipDoorToGrown()
        repeat(6) { sim.state.tickMotion(IncursionFreq.CALM) }
        save(monitor, File(out, "v523-timedoor.png"), docs)

        sim.state.openArchive()
        sim.state.openDetail()
        save(monitor, File(out, "v523-casefile.png"), docs)

        val shelf = BookShelfView(context)
        shelf.palette = Palette.LIGHT
        shelf.items = listOf(
            ShelfItem(ShelfBook("/tmp/a", "The Disappearers", "EPUB", SourceType.EPUB, 1, 1), null, "NEW", "Marlon James"),
            ShelfItem(ShelfBook("/tmp/b", "Project Hail Mary", "EPUB", SourceType.EPUB, 1, 1), null, "12%  P3/40", "Andy Weir"),
            ShelfItem(ShelfBook("/tmp/c", "The Odyssey", "EPUB", SourceType.EPUB, 1, 1), null, "NEW", "Homer"),
            ShelfItem(ShelfBook("/tmp/d", "Dark Reign - Fantastic Four 01", "EPUB", SourceType.EPUB, 1, 1), null, "NEW", "Marvel")
        )
        layout(shelf)
        save(shelf, File(out, "v523-shelf.png"), docs)

        assertTrue(File(out, "v523-filters.png").length() > 100)
        assertTrue(File(out, "v523-redline.png").length() > 100)
        assertTrue(File(out, "v523-timedoor.png").length() > 100)
        assertTrue(File(out, "v523-casefile.png").length() > 100)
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
