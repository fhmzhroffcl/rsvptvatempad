package com.tempadrsvp.eink.input

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyMapTest {
    @Test
    fun leftAndRightSidesMapBothDirections() {
        assertEquals(KeyMap.Side.LEFT, KeyMap.side(KeyEvent.KEYCODE_DPAD_LEFT))
        assertEquals(KeyMap.Side.LEFT, KeyMap.side(KeyEvent.KEYCODE_PAGE_UP))
        assertEquals(KeyMap.Side.LEFT, KeyMap.side(KeyEvent.KEYCODE_VOLUME_UP))
        assertEquals(KeyMap.Side.LEFT, KeyMap.side(KeyEvent.KEYCODE_MEDIA_PREVIOUS))
        assertEquals(KeyMap.Side.RIGHT, KeyMap.side(KeyEvent.KEYCODE_DPAD_RIGHT))
        assertEquals(KeyMap.Side.RIGHT, KeyMap.side(KeyEvent.KEYCODE_PAGE_DOWN))
        assertEquals(KeyMap.Side.RIGHT, KeyMap.side(KeyEvent.KEYCODE_VOLUME_DOWN))
        assertEquals(KeyMap.Side.RIGHT, KeyMap.side(KeyEvent.KEYCODE_MEDIA_NEXT))
        assertTrue(KeyMap.isPrevious(KeyEvent.KEYCODE_DPAD_UP))
        assertTrue(KeyMap.isNext(KeyEvent.KEYCODE_DPAD_DOWN))
        assertEquals(KeyMap.Side.CONFIRM, KeyMap.side(KeyEvent.KEYCODE_DPAD_CENTER))
        assertEquals(KeyMap.Side.NONE, KeyMap.side(KeyEvent.KEYCODE_A))
    }
}
