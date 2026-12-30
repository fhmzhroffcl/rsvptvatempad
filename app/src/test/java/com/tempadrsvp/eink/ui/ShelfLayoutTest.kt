package com.tempadrsvp.eink.ui

import android.app.Application
import android.view.MotionEvent
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.tempadrsvp.eink.parse.SourceType
import com.tempadrsvp.eink.storage.ShelfBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w800dp-h480dp-land-mdpi", application = Application::class)
class ShelfLayoutTest {
    @Test
    fun horizontalShelfMovesSelectionPagesAndOpens() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val shelf = BookShelfView(context)
        shelf.items = (0 until 8).map { index ->
            ShelfItem(
                ShelfBook("/tmp/book-$index.txt", if (index == 2) "道德經" else "Book $index", "TXT", SourceType.TXT, 1, 1),
                null,
                if (index == 0) "NEW" else "12%  P2/9",
                if (index == 2) "老子" else "Author $index"
            )
        }
        var opened: String? = null
        var menu: String? = null
        shelf.listener = object : BookShelfView.Listener {
            override fun onOpen(book: ShelfBook) { opened = book.title }
            override fun onPage(delta: Int) {}
            override fun onBookMenu(book: ShelfBook) { menu = book.title }
        }
        layout(shelf)
        assertEquals(4, shelf.visibleCount())
        assertEquals("1/8", shelf.positionLabel())
        shelf.step(1)
        assertEquals(1, shelf.selected)
        shelf.step(1)
        assertEquals("道德經", shelf.selectedBook()?.title)
        shelf.step(3)
        assertTrue(shelf.page >= 1)
        shelf.confirm()
        assertEquals("Book 5", opened)
        shelf.openMenu()
        assertEquals("Book 5", menu)

        opened = null
        shelf.step(-5)
        tap(shelf, 100f, 70f)
        assertEquals(0, shelf.selected)
        assertEquals("Book 0", opened)

        swipe(shelf, 500f, 80f, 200f, 80f)
        assertTrue(shelf.selected > 0)
        val (coverW, coverH) = shelf.coverPixelSize(320)
        assertTrue(coverH > coverW)
        assertTrue(coverH >= 120)
    }

    private fun layout(view: View) {
        view.measure(
            View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, 800, 320)
    }

    private fun tap(view: View, x: Float, y: Float) {
        val down = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, x, y, 0)
        val up = MotionEvent.obtain(0, 16, MotionEvent.ACTION_UP, x, y, 0)
        view.dispatchTouchEvent(down)
        view.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }

    private fun swipe(view: View, x1: Float, y1: Float, x2: Float, y2: Float) {
        val down = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, x1, y1, 0)
        val move = MotionEvent.obtain(0, 10, MotionEvent.ACTION_MOVE, x2, y2, 0)
        val up = MotionEvent.obtain(0, 20, MotionEvent.ACTION_UP, x2, y2, 0)
        view.dispatchTouchEvent(down)
        view.dispatchTouchEvent(move)
        view.dispatchTouchEvent(up)
        down.recycle()
        move.recycle()
        up.recycle()
    }
}
