package com.tempadrsvp.eink.input

import android.view.KeyEvent

/**
 * Left-side keys mean previous / back. Right-side keys mean next / forward.
 * Volume up stays previous because the S4 maps the upper rocker that way in this app.
 */
object KeyMap {
    enum class Side { LEFT, RIGHT, CONFIRM, BACK, NONE }

    fun side(keyCode: Int): Side = when (keyCode) {
        KeyEvent.KEYCODE_DPAD_LEFT,
        KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_VOLUME_UP,
        KeyEvent.KEYCODE_PAGE_UP,
        KeyEvent.KEYCODE_MEDIA_PREVIOUS,
        KeyEvent.KEYCODE_MEDIA_REWIND,
        KeyEvent.KEYCODE_NAVIGATE_PREVIOUS,
        KeyEvent.KEYCODE_BUTTON_L1,
        KeyEvent.KEYCODE_BUTTON_L2,
        KeyEvent.KEYCODE_MOVE_HOME -> Side.LEFT

        KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_VOLUME_DOWN,
        KeyEvent.KEYCODE_PAGE_DOWN,
        KeyEvent.KEYCODE_MEDIA_NEXT,
        KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
        KeyEvent.KEYCODE_NAVIGATE_NEXT,
        KeyEvent.KEYCODE_BUTTON_R1,
        KeyEvent.KEYCODE_BUTTON_R2,
        KeyEvent.KEYCODE_MOVE_END -> Side.RIGHT

        KeyEvent.KEYCODE_DPAD_CENTER,
        KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_SPACE,
        KeyEvent.KEYCODE_BUTTON_A,
        KeyEvent.KEYCODE_NUMPAD_ENTER -> Side.CONFIRM

        KeyEvent.KEYCODE_BACK,
        KeyEvent.KEYCODE_ESCAPE -> Side.BACK

        else -> Side.NONE
    }

    fun isPrevious(keyCode: Int): Boolean = side(keyCode) == Side.LEFT
    fun isNext(keyCode: Int): Boolean = side(keyCode) == Side.RIGHT
}
