package com.tempadrsvp.eink.tva

/** Incursion alert pops on a fixed 10 second interval while the TemPad is open. */
object IncursionClock {
    const val INTERVAL_MS = 10_000L

    fun shouldPop(elapsedMs: Long, alertShowing: Boolean): Boolean {
        return !alertShowing && elapsedMs >= INTERVAL_MS
    }
}
