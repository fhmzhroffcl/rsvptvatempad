package com.tempadrsvp.eink.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.tempadrsvp.eink.rsvp.Orp
import com.tempadrsvp.eink.rsvp.RsvpOptions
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
class V522ScreenshotTest {
    @Test
    fun capturesV522Screens() {
        val out = File("/opt/cursor/artifacts")
        out.mkdirs()
        val docs = File("/agent/repos/rsvptvatempad/docs/screenshots")
        docs.mkdirs()

        captureViewport("INTERNATIONALIZATION", RsvpOptions.MODE_ORP, File(out, "v522-orp-max.png"), docs)
        captureViewport("INTERNATIONALIZATION", RsvpOptions.MODE_BIONIC, File(out, "v522-bionic-max.png"), docs)
        captureViewport("INTERNATIONALIZATION EXTRAORDINARY PHRASE", RsvpOptions.MODE_CENTER, File(out, "v522-phrase-max.png"), docs)

        val context = ApplicationProvider.getApplicationContext<Application>()
        val sim = TvaSimView(context)
        sim.bind(object : TvaSimView.Host {
            override fun onCloseSim() {}
            override fun onOpenGuidebookRsvp() {}
            override fun onOpenCaseRsvp(document: com.tempadrsvp.eink.parse.BookDocument) {}
            override fun onSimChanged() {}
        })
        sim.show(Palette.LIGHT)
        val monitor = sim.root.getChildAt(0)
        layout(monitor)
        sim.state.open(TvaScreen.TIMELINE)
        save(monitor, File(out, "v522-selection-after.png"), docs)

        sim.state.open(TvaScreen.MONITOR)
        sim.state.popIncursion()
        save(monitor, File(out, "v522-alert.png"), docs)
        sim.state.openIncursion()
        save(monitor, File(out, "v522-collision.png"), docs)

        sim.state.openArchive()
        save(monitor, File(out, "v522-archive.png"), docs)
        assertTrue(File(out, "v522-archive.png").length() > 100)
    }

    private fun captureViewport(text: String, mode: Int, dest: File, docs: File) {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val view = RsvpViewportView(context)
        view.palette = Palette.LIGHT
        view.fontPx = 52f
        view.rsvpMode = mode
        view.showWord(text, Orp.focalIndex(text), false)
        layout(view)
        view.draw(Canvas(Bitmap.createBitmap(800, 480, Bitmap.Config.ARGB_8888)))
        assertTrue(view.fittedFontPx <= 52f)
        save(view, dest, docs)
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
