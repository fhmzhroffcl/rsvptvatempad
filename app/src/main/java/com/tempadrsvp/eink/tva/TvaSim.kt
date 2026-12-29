package com.tempadrsvp.eink.tva

import com.tempadrsvp.eink.i18n.L10n
import com.tempadrsvp.eink.ui.Telemetry

enum class TvaScreen {
    SEARCH, MONITOR, LINEUP, ARCHIVE, INCURSION, TIMELINE, GUIDE, IDENTITY, CHRONO, DOWNLOAD, DETAIL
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
 * TVA TemPad state: sourced Earths, filters, prune archive, Time Door,
 * globe rotation, and the screen the monitor is showing.
 */
class TvaSimState(
    private val catalog: List<EarthRecord> = EarthCatalog.earths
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
    var filter: EarthFilter = EarthFilter.MCU
        private set
    var archiveScroll: Int = 0
        private set
    var collisionStep: Int = 0
        private set
    var reducedMotion: Boolean = false
    private val prunedIds = LinkedHashSet<String>()
    var pruneListener: ((Set<String>) -> Unit)? = null

    val earths: List<EarthRecord>
        get() = EarthCatalog.matching(filter, prunedIds).ifEmpty { catalog }

    fun selected(): EarthRecord {
        val list = earths
        if (list.isEmpty()) return catalog.first()
        return list[selectedIndex.coerceIn(0, list.lastIndex)]
    }

    fun isPruned(id: String): Boolean = id in prunedIds

    fun sessionPruned(): Set<String> = prunedIds.toSet()

    fun restorePrunes(ids: Collection<String>) {
        prunedIds.clear()
        ids.filter { id -> catalog.any { it.id == id && !it.sacred } }.forEach { prunedIds.add(it) }
    }

    fun pruned(): List<EarthRecord> = catalog.filter { it.id in prunedIds || it.lost() }

    fun prunedCount(): Int = pruned().size

    fun activeCount(): Int = catalog.count { statusOf(it) == EarthStatus.ACTIVE || statusOf(it) == EarthStatus.SACRED }

    fun statusOf(earth: EarthRecord): EarthStatus = when {
        earth.id in prunedIds -> EarthStatus.PRUNED
        else -> earth.catalogStatus
    }

    fun setFilter(next: EarthFilter) {
        filter = next
        selectedIndex = 0
        archiveScroll = 0
        exitRequested = false
    }

    fun cycleFilter() {
        setFilter(
            when (filter) {
                EarthFilter.MCU -> EarthFilter.COMICS
                EarthFilter.COMICS -> EarthFilter.PRUNED
                EarthFilter.PRUNED -> EarthFilter.MCU
            }
        )
    }

    fun select(index: Int) {
        val list = earths
        if (list.isEmpty()) return
        selectedIndex = index.coerceIn(0, list.lastIndex)
        exitRequested = false
    }

    fun selectId(id: String) {
        val index = earths.indexOfFirst { it.id == id }
        if (index >= 0) select(index)
        else {
            val record = catalog.firstOrNull { it.id == id } ?: return
            filter = if (record.lost()) EarthFilter.PRUNED else if (record.canon == EarthCanon.COMICS) EarthFilter.COMICS else EarthFilter.MCU
            selectedIndex = earths.indexOfFirst { it.id == id }.coerceAtLeast(0)
        }
    }

    fun stepEarth(delta: Int) {
        val list = earths
        if (list.isEmpty()) return
        selectedIndex = (selectedIndex + delta).mod(list.size)
        rotate(delta)
        if (screen == TvaScreen.ARCHIVE) {
            archiveScroll = selectedIndex.coerceAtLeast(0)
        }
    }

    fun rotate(delta: Int) {
        globeStep = (globeStep + delta).mod(GLOBE_STEPS)
        if (!reducedMotion) collisionStep = (collisionStep + 1).mod(8)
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
        if (earth.id in prunedIds || earth.lost()) {
            lastEvent = L10n.pruned()
            return false
        }
        prunedIds.add(earth.id)
        lastEvent = L10n.branchPruned()
        pruneListener?.invoke(prunedIds.toSet())
        return true
    }

    fun openTimeDoor() {
        screen = TvaScreen.TIMELINE
        lastEvent = L10n.doorOpen()
    }

    fun openArchive() {
        filter = EarthFilter.PRUNED
        selectedIndex = 0
        archiveScroll = 0
        screen = TvaScreen.ARCHIVE
    }

    fun openDetail() {
        screen = TvaScreen.DETAIL
    }

    fun backFromCollision() {
        screen = TvaScreen.MONITOR
        alertShowing = false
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
        collisionStep = 0
    }

    fun dismissAlert() {
        alertShowing = false
    }

    fun stepGuide(delta: Int) {
        val last = guideEntries().lastIndex
        guideIndex = (guideIndex + delta).coerceIn(0, last)
    }

    fun guideEntries(): List<GuideEntry> = ObGuidebook.entries + catalog.map { earth ->
        GuideEntry(
            earth.designation + "  " + earth.canonLabel(),
            earth.designation + "  " + earth.canonLabel(),
            earth.nameEn + ". " + earth.nexusEn + " " + earth.charactersEn + ". " + earth.citeUrl,
            earth.nameBm + ". " + earth.nexusBm + " " + earth.charactersBm + ". " + earth.citeUrl
        )
    }

    /** Doomsday collision: Earth-616 and Earth-828. */
    fun incursionPair(): Pair<EarthRecord, EarthRecord> {
        val a = catalog.firstOrNull { it.id == "e616" } ?: selected()
        val b = catalog.firstOrNull { it.id == "e828" } ?: catalog.getOrElse(1) { a }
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
        EarthStatus.DESTROYED -> L10n.t("DESTROYED", "MUSNAH")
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
