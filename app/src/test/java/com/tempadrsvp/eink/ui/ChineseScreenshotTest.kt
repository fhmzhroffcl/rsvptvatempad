package com.tempadrsvp.eink.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.widget.LinearLayout
import androidx.test.core.app.ApplicationProvider
import com.tempadrsvp.eink.cover.CoverFrame
import com.tempadrsvp.eink.i18n.L10n
import com.tempadrsvp.eink.parse.SourceType
import com.tempadrsvp.eink.parse.TocEntry
import com.tempadrsvp.eink.rsvp.ChapterText
import com.tempadrsvp.eink.rsvp.Chunker
import com.tempadrsvp.eink.rsvp.RsvpOptions
import com.tempadrsvp.eink.rsvp.Tokenizer
import com.tempadrsvp.eink.storage.ShelfBook
import com.tempadrsvp.eink.text.CjkFonts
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
class ChineseScreenshotTest {
    @Test
    fun capturesChineseReaderChaptersAndShelf() {
        val out = File("/opt/cursor/artifacts")
        out.mkdirs()
        val context = ApplicationProvider.getApplicationContext<Application>()
        CjkFonts.install(context)
        L10n.set(L10n.EN)

        val book = Tokenizer.tokenize(
            listOf(ChapterText("第一章", "道可道，非常道。名可名，非常名。"))
        )
        val chunk = Chunker.chunkAt(book.tokens, 0, RsvpOptions.CHUNK_PHRASE)
        val reader = RsvpViewportView(context)
        reader.palette = Palette.LIGHT
        reader.fontPx = 52f
        reader.rsvpMode = RsvpOptions.MODE_BIONIC
        reader.showWord(chunk.display, chunk.focalIndex, false, previous = "道德經", next = "非常道")
        layout(reader, 800, 480)
        save(reader, File(out, "s4-rsvp-chinese.png"))

        val chapters = ChaptersView(context)
        chapters.palette = Palette.LIGHT
        chapters.bind(
            listOf(
                TocEntry("第一章 道可道", 0),
                TocEntry("第二章 天下皆知", 1),
                TocEntry("第三章 不尚賢", 2),
                TocEntry("學而第一", 3)
            ),
            0,
            "道德經"
        )
        layout(chapters, 800, 480)
        save(chapters, File(out, "s4-chapters-chinese.png"))

        val shelf = shelfScreen(context)
        save(shelf, File(out, "s4-shelf-chinese.png"))
        val row = (shelf as LinearLayout).getChildAt(1) as BookShelfView
        row.step(4)
        save(shelf, File(out, "s4-shelf-horizontal.png"))

        assertTrue(File(out, "s4-rsvp-chinese.png").length() > 100)
        assertTrue(File(out, "s4-chapters-chinese.png").length() > 100)
        assertTrue(File(out, "s4-shelf-chinese.png").length() > 100)
    }

    private fun shelfScreen(context: Application): View {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
        }
        val header = HomeHeaderView(context).apply {
            palette = Palette.LIGHT
            bind("/storage/emulated/0/Books", 6)
        }
        val shelf = BookShelfView(context).apply {
            palette = Palette.LIGHT
            items = listOf(
                item("道德經", "老子", "NEW", 0),
                item("論語集注詳解與學而篇章句", "孔子", "18%", 1),
                item("紅樓夢", "曹雪芹", "42%", 2),
                item("A Very Long English Title That Must Wrap", "H. G. Wells", "12%", 3),
                item("孫子兵法", "孫武", "NEW", 4),
                item("The Time Machine", "H. G. Wells", "7%", 5)
            )
            step(0)
        }
        val menu = MenuBarView(context).apply {
            palette = Palette.LIGHT
            activeKey = "ARCHIVE"
        }
        root.addView(header, LinearLayout.LayoutParams(800, 52))
        root.addView(shelf, LinearLayout.LayoutParams(800, 0, 1f))
        root.addView(menu, LinearLayout.LayoutParams(800, 42))
        layout(root, 800, 480)
        shelf.step(1)
        shelf.step(-1)
        return root
    }

    private fun item(title: String, author: String, progress: String, seed: Int): ShelfItem {
        val art = Bitmap.createBitmap(120, 168, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(art)
        canvas.drawColor(Color.WHITE)
        val ink = android.graphics.Paint().apply {
            color = Color.BLACK
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRect(6f, 6f, 114f, 162f, ink)
        canvas.drawLine(20f, 40f + seed * 4f, 100f, 120f, ink)
        val cover = CoverFrame.shelf(art, title, title.hashCode(), 132, 186)
        art.recycle()
        return ShelfItem(
            ShelfBook("/tmp/zh-$seed.txt", title, "TXT", SourceType.TXT, 1, 1),
            cover,
            progress,
            author
        )
    }

    private fun layout(view: View, w: Int, h: Int) {
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, w, h)
    }

    private fun save(view: View, dest: File) {
        val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(800), view.height.coerceAtLeast(480), Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        FileOutputStream(dest).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
