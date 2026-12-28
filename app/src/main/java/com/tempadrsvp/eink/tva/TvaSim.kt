package com.tempadrsvp.eink.tva

import com.tempadrsvp.eink.i18n.L10n
import com.tempadrsvp.eink.ui.Telemetry

enum class TvaScreen {
    SEARCH, MONITOR, LINEUP, ARCHIVE, INCURSION, TIMELINE, GUIDE, IDENTITY, CHRONO, DOWNLOAD
}

data class TvaTelemetry(
    val universeId: String,
    val nexusEvent: String,
    val varianceEnergy: String,
    val coordinates: String,
    val morse: String,
    val binary: String,
    val status: String
)

/**
 * TVA TemPad state: named Earths, prune archive, Time Door timeline,
 * globe rotation, and the screen the monitor is showing.
 */
class TvaSimState(
    val earths: List<EarthRecord> = EarthCatalog.earths
) {
    var selectedIndex: Int = 0
        private set
    var globeStep: Int = 0
        private set
    var screen: TvaScreen = TvaScreen.MONITOR
        private set
    var guideIndex: Int = 0
        private set
    var alertShowing: Boolean = false
        private set
    var exitRequested: Boolean = false
        private set
    var lastEvent: String = ""
        private set
    private val prunedIds = LinkedHashSet<String>()

    fun selected(): EarthRecord = earths[selectedIndex.coerceIn(0, earths.lastIndex)]

    fun isPruned(id: String): Boolean = id in prunedIds

    fun pruned(): List<EarthRecord> = earths.filter { it.id in prunedIds }

    fun prunedCount(): Int = prunedIds.size

    fun activeCount(): Int = earths.count { it.id !in prunedIds }

    fun statusOf(earth: EarthRecord): EarthStatus = when {
        earth.id in prunedIds -> EarthStatus.PRUNED
        else -> earth.catalogStatus
    }

    fun select(index: Int) {
        if (earths.isEmpty()) return
        selectedIndex = index.coerceIn(0, earths.lastIndex)
        exitRequested = false
    }

    fun stepEarth(delta: Int) {
        if (earths.isEmpty()) return
        val next = (selectedIndex + delta).mod(earths.size)
        selectedIndex = next
        rotate(delta)
    }

    fun rotate(delta: Int) {
        globeStep = (globeStep + delta).mod(GLOBE_STEPS)
    }

    fun open(screen: TvaScreen) {
        this.screen = screen
        if (screen != TvaScreen.INCURSION) alertShowing = false
        exitRequested = false
    }

    fun pruneSelected(): Boolean {
        val earth = selected()
        if (earth.sacred) {
            lastEvent = L10n.sacredHold()
            return false
        }
        if (earth.id in prunedIds) {
            lastEvent = L10n.pruned()
            return false
        }
        prunedIds.add(earth.id)
        lastEvent = L10n.branchPruned()
        return true
    }

    fun openTimeDoor() {
        screen = TvaScreen.TIMELINE
        lastEvent = L10n.doorOpen()
    }

    fun openArchive() {
        screen = TvaScreen.ARCHIVE
    }

    fun backToReality() {
        exitRequested = true
        screen = TvaScreen.MONITOR
        alertShowing = false
    }

    fun popIncursion() {
        alertShowing = true
    }

    fun openIncursion() {
        alertShowing = false
        screen = TvaScreen.INCURSION
    }

    fun dismissAlert() {
        alertShowing = false
    }

    fun stepGuide(delta: Int) {
        val last = ObGuidebook.entries.lastIndex
        guideIndex = (guideIndex + delta).coerceIn(0, last)
    }

    /** Collision pair: the selected Earth and the next catalog Earth. */
    fun incursionPair(): Pair<EarthRecord, EarthRecord> {
        val a = selected()
        val b = earths[(selectedIndex + 1) % earths.size]
        return a to b
    }

    fun telemetry(earth: EarthRecord = selected()): TvaTelemetry {
        val status = statusLabel(statusOf(earth))
        val variance = (earth.globeSeed % 90) + 8
        return TvaTelemetry(
            universeId = earth.designation,
            nexusEvent = earth.nexus(),
            varianceEnergy = "$variance VE",
            coordinates = coords(earth),
            morse = Telemetry.morse(earth.designation.replace("-", " ")),
            binary = Telemetry.binaryTag(variance, 8),
            status = status
        )
    }

    fun statusLabel(status: EarthStatus): String = when (status) {
        EarthStatus.SACRED -> L10n.t("SACRED", "SUCI")
        EarthStatus.ACTIVE -> L10n.t("ACTIVE", "AKTIF")
        EarthStatus.PRUNED -> L10n.pruned()
        EarthStatus.INCURSION -> L10n.t("INCURSION", "INKURSI")
    }

    private fun coords(earth: EarthRecord): String {
        val a = (earth.globeSeed % 90)
        val b = (earth.globeSeed / 7) % 180
        return "%02d.%02dN  %03d.%02dW".format(a, earth.globeSeed % 60, b, (earth.globeSeed / 3) % 60)
    }

    companion object {
        const val GLOBE_STEPS = 8
    }
}
