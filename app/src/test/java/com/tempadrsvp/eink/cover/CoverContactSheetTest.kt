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
            val fullW = 360
            val fullH = 504
            val processed = cache.processArt(decoded!!, CoverStyle.FS, CoverFrame.artBoxW(fullW), CoverFrame.artBoxH(fullH))
            val framed = CoverFrame.wrap(
                processed,
                title,
                author,
                "BK-%03d".format(index + 1),
                CoverStamp.NEW,
                title.hashCode(),
                fullW,
                fullH
            )
            full += title to framed
            val shelfProcessed = cache.processArt(decoded, CoverStyle.FS, CoverFrame.artBoxW(107), CoverFrame.artBoxH(150))
            shelf += title to CoverFrame.wrap(
                shelfProcessed,
                title,
                author,
                "BK-%03d".format(index + 1),
                CoverStamp.NEW,
                title.hashCode(),
                107,
                150
            )
            shelfProcessed.recycle()
            decoded.recycle()
            processed.recycle()
        }
        val out = File("/opt/cursor/artifacts")
        out.mkdirs()
        val fullSheet = sheet(full, 360, 504, 6)
        val shelfSheet = sheet(shelf, 214, 300, 6)
        save(fullSheet, File(out, "v524-tva-covers-full.png"))
        save(shelfSheet, File(out, "v524-tva-covers-shelf.png"))
        save(fullSheet, File(out, "v524-tva-covers-contact-sheet.png"))
        assertTrue(File(out, "v524-tva-covers-contact-sheet.png").length() > 1000)
    }

    private fun sheet(items: List<Pair<String, Bitmap>>, cellW: Int, cellH: Int, cols: Int): Bitmap {
        val pad = 8
        val labelH = 58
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
            textSize = 18f
            typeface = Typeface.MONOSPACE
            isAntiAlias = false
        }
        items.forEachIndexed { i, (title, image) ->
            val r = i / cols
            val c = i % cols
            val x = pad + c * (cellW + pad)
            val y = pad + r * (cellH + labelH + pad)
            canvas.drawBitmap(image, x + (cellW - image.width) / 2f, y.toFloat(), null)
            val caption = title.uppercase()
            val words = caption.split(' ')
            val first = StringBuilder()
            var index = 0
            while (index < words.size) {
                val next = if (first.isEmpty()) words[index] else first.toString() + " " + words[index]
                if (paint.measureText(next) > cellW - 4 && first.isNotEmpty()) break
                first.setLength(0)
                first.append(next)
                index++
            }
            canvas.drawText(first.toString(), x.toFloat(), (y + cellH + 20).toFloat(), paint)
            var rest = words.drop(index).joinToString(" ")
            if (rest.isNotBlank()) {
                while (rest.length > 1 && paint.measureText(rest) > cellW - 4) rest = rest.dropLast(1)
                canvas.drawText(rest, x.toFloat(), (y + cellH + 40).toFloat(), paint)
            }
        }
        return bmp
    }

    private fun save(bitmap: Bitmap, dest: File) {
        FileOutputStream(dest).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
