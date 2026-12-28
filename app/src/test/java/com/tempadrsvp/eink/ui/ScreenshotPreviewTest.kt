package com.tempadrsvp.eink.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.tempadrsvp.eink.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w800dp-h480dp-land-mdpi", application = Application::class)
class ScreenshotPreviewTest {

    @Ignore("Preview PNGs are rendered separately; skip Robolectric screenshot jars.")
    @Test
    fun rendersLightAndDarkTemPadAtEinkSize() {
        val outDir = File("/opt/cursor/artifacts")
        outDir.mkdirs()
        capture(dark = false, File(outDir, "tempad-rsvp-light-800x480.png"))
        capture(dark = true, File(outDir, "tempad-rsvp-dark-800x480.png"))
    }

    private fun capture(dark: Boolean, dest: File) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("tempad_rsvp", 0).edit()
            .putBoolean("dark", dark)
            .putInt("wpm", 260)
            .commit()

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        shadowOf(Looper.getMainLooper()).idle()

        val width = 800
        val height = 480
        val root = activity.window.decorView
        root.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, width, height)
        shadowOf(Looper.getMainLooper()).idle()

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        root.draw(canvas)
        FileOutputStream(dest).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        controller.pause().stop().destroy()
        assertTrue("preview missing: ${dest.path}", dest.exists() && dest.length() > 1000)
    }
}
