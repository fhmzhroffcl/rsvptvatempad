package com.tempadrsvp.eink.tva

import kotlin.random.Random

enum class IncursionFreq { OFF, CALM, NORMAL, CHAOS }

enum class AlertLevel { NONE, BADGE, BANNER }

/**
 * Event-driven incursion alerts. The Chronomonitor meter must cross the
 * redline before a badge can appear. A fixed 10 second timer is not used.
 */
class IncursionScheduler(
    private val random: Random = Random.Default
) {
    var freq: IncursionFreq = IncursionFreq.CALM
    var openedAt: Long = 0L
        private set
    var snoozeUntil: Long = 0L
        private set
    var cooldownUntil: Long = 0L
        private set
    var badgeAt: Long = 0L
        private set
    var level: AlertLevel = AlertLevel.NONE
        private set
    var crossed: Boolean = false
        private set

    fun onOpen(now: Long) {
        openedAt = now
        snoozeUntil = 0L
        cooldownUntil = 0L
        badgeAt = 0L
        level = AlertLevel.NONE
        crossed = false
    }

    fun onClose() {
        level = AlertLevel.NONE
        badgeAt = 0L
        crossed = false
    }

    fun markCrossed() {
        crossed = true
    }

    fun dismiss(now: Long) {
        level = AlertLevel.NONE
        badgeAt = 0L
        snoozeUntil = now + SNOOZE_MS
        crossed = false
    }

    fun resolve(now: Long) {
        level = AlertLevel.NONE
        badgeAt = 0L
        crossed = false
        cooldownUntil = now + nextCooldownMs()
    }

    fun tick(
        now: Long,
        tvaOpen: Boolean,
        screen: TvaScreen,
        selecting: Boolean,
        varianceCrossed: Boolean
    ): AlertLevel {
        if (!tvaOpen || freq == IncursionFreq.OFF) {
            level = AlertLevel.NONE
            return level
        }
        if (varianceCrossed) crossed = true
        if (blocks(screen, selecting)) {
            return level
        }
        if (level == AlertLevel.BADGE && now - badgeAt >= ESCALATE_MS) {
            level = AlertLevel.BANNER
            return level
        }
        if (level != AlertLevel.NONE) return level
        if (!crossed) return level
        if (now - openedAt < GRACE_MS) return level
        if (now < snoozeUntil || now < cooldownUntil) return level
        level = AlertLevel.BADGE
        badgeAt = now
        return level
    }

    fun nextCooldownMs(): Long {
        val span = when (freq) {
            IncursionFreq.OFF -> return Long.MAX_VALUE / 4
            IncursionFreq.CALM -> 90_000L to 120_000L
            IncursionFreq.NORMAL -> 60_000L to 100_000L
            IncursionFreq.CHAOS -> 45_000L to 70_000L
        }
        val width = (span.second - span.first).toInt().coerceAtLeast(1)
        return span.first + random.nextInt(width + 1)
    }

    companion object {
        const val GRACE_MS = 30_000L
        const val ESCALATE_MS = 10_000L
        const val SNOOZE_MS = 120_000L
        const val COOLDOWN_MIN_MS = 45_000L
        const val COOLDOWN_MAX_MS = 120_000L

        fun blocks(screen: TvaScreen, selecting: Boolean): Boolean {
            if (selecting) return true
            return screen == TvaScreen.DETAIL ||
                screen == TvaScreen.GUIDE ||
                screen == TvaScreen.SEARCH ||
                screen == TvaScreen.DOWNLOAD ||
                screen == TvaScreen.INCURSION
        }

        fun parse(raw: String?): IncursionFreq = when (raw?.uppercase()) {
            "OFF" -> IncursionFreq.OFF
            "NORMAL" -> IncursionFreq.NORMAL
            "CHAOS" -> IncursionFreq.CHAOS
            else -> IncursionFreq.CALM
        }

        fun climbPerTick(freq: IncursionFreq, reducedMotion: Boolean): Float {
            val base = when (freq) {
                IncursionFreq.OFF -> 0.004f
                IncursionFreq.CALM -> 0.012f
                IncursionFreq.NORMAL -> 0.020f
                IncursionFreq.CHAOS -> 0.034f
            }
            return if (reducedMotion) base * 0.7f else base
        }
    }
}
