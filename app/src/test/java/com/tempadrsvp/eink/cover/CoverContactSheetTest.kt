package com.tempadrsvp.eink.cover

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the 23 verified library covers through the same FS + TVA frame
 * path the S4 uses. Source JPEGs stay in /tmp and are not committed.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class CoverContactSheetTest {
    @Test
    fun writesDefaultPresetContactSheet() {
        val srcDir = File("/tmp/cover-src")
        assumeTrue("cover sources not downloaded", srcDir.isDirectory)
        val context = ApplicationProvider.getApplicationContext<Application>()
        val cache = CoverCache(context, CoverLookup(object : CoverHttp {
            override fun get(url: String): ByteArray? = null
        }))
        val rows = listOf(
            Triple("The Disappearers", "Marlon James", "01.jpg"),
            Triple("Project Hail Mary", "Andy Weir", "02.jpg"),
            Triple("No Longer Human", "Osamu Dazai", "03.jpg"),
            Triple("Nineteen Eighty-Four", "George Orwell", "04.jpg"),
            Triple("The Odyssey", "Homer", "05.jpg"),
            Triple("Crime and Punishment", "Fyodor Dostoyevsky", "06.jpg"),
            Triple("Wuthering Heights", "Emily Bronte", "07.jpg"),
            Triple("The Financier", "Theodore Dreiser", "08.jpg"),
            Triple("The Prince", "Niccolo Machiavelli", "09.jpg"),
            Triple("The Art of War", "Sunzi", "10.jpg"),
            Triple("Frankenstein", "Mary Shelley", "11.jpg"),
            Triple("Jekyll and Hyde", "R. L. Stevenson", "12.jpg"),
            Triple("Murder Must Advertise", "Dorothy L. Sayers", "13.jpg"),
            Triple("The Turn of the Screw", "Henry James", "14.jpg"),
            Triple("The Man Who Was Thursday", "G. K. Chesterton", "15.jpg"),
            Triple("Free Culture", "Lawrence Lessig", "16.jpg"),
            Triple("Brave New World Revisited", "Aldous Huxley", "17.jpg"),
            Triple("Finnegans Wake", "James Joyce", "18.jpg"),
            Triple("The War of the Worlds", "H. G. Wells", "19.jpg"),
            Triple("The Time Machine", "H. G. Wells", "20.jpg"),
            Triple("The Fall of the House of Usher", "Edgar Allan Poe", "21.jpg"),
            Triple("Utopia", "Thomas More", "22.jpg"),
            Triple("The Beginning of Infinity", "David Deutsch", "23.jpg")
        )
        val full = ArrayList<Pair<String, Bitmap>>()
        val shelf = ArrayList<Pair<String, Bitmap>>()
        rows.forEachIndexed { index, (title, author, file) ->
            val bytes = File(srcDir, file).readBytes()
            val decoded = CoverExtractor.decodeDownscaled(bytes)
            assertTrue(title, decoded != null)
            val processed = cache.processArt(decoded!!, CoverStyle.FS)
            val framed = CoverFrame.wrap(
                processed,
                title,
                author,
                "BK-%03d".format(index + 1),
                CoverStamp.NEW,
                title.hashCode()
            )
            full += title to framed
            shelf += title to Bitmap.createScaledBitmap(framed, 72, 102, false)
            decoded.recycle()
            processed.recycle()
        }
        val out = File("/opt/cursor/artifacts")
        out.mkdirs()
        val fullSheet = sheet(full, 160, 224, 6)
        val shelfSheet = sheet(shelf, 88, 102, 8)
        save(fullSheet, File(out, "v523-tva-covers-full.png"))
        save(shelfSheet, File(out, "v523-tva-covers-shelf.png"))
        val combo = Bitmap.createBitmap(
            maxOf(fullSheet.width, shelfSheet.width),
            fullSheet.height + shelfSheet.height + 40,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(combo)
        canvas.drawColor(Color.WHITE)
        val paint = Paint().apply {
            color = Color.BLACK
            textSize = 16f
            typeface = Typeface.MONOSPACE
            isAntiAlias = false
        }
        canvas.drawText("TVA COVERS  FULL SIZE  FS", 8f, 18f, paint)
        canvas.drawBitmap(fullSheet, 0f, 24f, null)
        canvas.drawText("TVA COVERS  SHELF SIZE  FS", 8f, fullSheet.height + 42f, paint)
        canvas.drawBitmap(shelfSheet, 0f, fullSheet.height + 48f, null)
        save(combo, File(out, "v523-tva-covers-contact-sheet.png"))
        assertTrue(File(out, "v523-tva-covers-contact-sheet.png").length() > 1000)
    }

    private fun sheet(items: List<Pair<String, Bitmap>>, cellW: Int, cellH: Int, cols: Int): Bitmap {
        val pad = 8
        val labelH = 28
        val rows = (items.size + cols - 1) / cols
        val bmp = Bitmap.createBitmap(
            cols * (cellW + pad) + pad,
            rows * (cellH + labelH + pad) + pad,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        val paint = Paint().apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.MONOSPACE
            isAntiAlias = false
        }
        items.forEachIndexed { i, (title, image) ->
            val r = i / cols
            val c = i % cols
            val x = pad + c * (cellW + pad)
            val y = pad + r * (cellH + labelH + pad)
            canvas.drawBitmap(image, x + (cellW - image.width) / 2f, y.toFloat(), null)
            canvas.drawText(title.take(18), x.toFloat(), (y + cellH + 14).toFloat(), paint)
        }
        return bmp
    }

    private fun save(bitmap: Bitmap, dest: File) {
        FileOutputStream(dest).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
