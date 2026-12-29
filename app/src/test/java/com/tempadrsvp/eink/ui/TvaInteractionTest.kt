package com.tempadrsvp.eink.ui

import android.app.Application
import android.view.MotionEvent
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.tempadrsvp.eink.tva.TvaScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w800dp-h480dp-land-mdpi", application = Application::class)
class TvaInteractionTest {
    @Test
    fun alertTapAndConfirmOpenTheCollisionView() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val sim = TvaSimView(context)
        sim.bind(object : TvaSimView.Host {
            override fun onCloseSim() {}
            override fun onOpenGuidebookRsvp() {}
            override fun onSimChanged() {}
        })
        sim.show(Palette.LIGHT)
        val monitor = sim.root.getChildAt(0)
        monitor.measure(
            View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(480, View.MeasureSpec.EXACTLY)
        )
        monitor.layout(0, 0, 800, 480)
        sim.state.open(TvaScreen.MONITOR)
        sim.state.popIncursion()
        val y = 480f * 0.38f + 10f
        tap(monitor, 400f, y)
        assertEquals(TvaScreen.INCURSION, sim.state.screen)

        sim.state.open(TvaScreen.MONITOR)
        sim.state.popIncursion()
        sim.handleConfirm()
        assertEquals(TvaScreen.INCURSION, sim.state.screen)
        assertTrue(sim.handleBack())
        assertEquals(TvaScreen.MONITOR, sim.state.screen)
    }

    @Test
    fun archiveListsLostEarthsAndOpensAFile() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val sim = TvaSimView(context)
        sim.bind(object : TvaSimView.Host {
            override fun onCloseSim() {}
            override fun onOpenGuidebookRsvp() {}
            override fun onSimChanged() {}
        })
        sim.show(Palette.LIGHT)
        sim.state.openArchive()
        assertTrue(sim.state.prunedCount() > 0)
        sim.state.openDetail()
        assertEquals(TvaScreen.DETAIL, sim.state.screen)
        assertTrue(sim.state.selected().citeUrl.startsWith("https://"))
    }

    private fun tap(view: View, x: Float, y: Float) {
        val down = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, x, y, 0)
        val up = MotionEvent.obtain(0, 16, MotionEvent.ACTION_UP, x, y, 0)
        view.dispatchTouchEvent(down)
        view.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }
}
