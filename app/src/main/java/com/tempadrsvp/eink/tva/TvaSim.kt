package com.tempadrsvp.eink.tva

import com.tempadrsvp.eink.i18n.L10n
import com.tempadrsvp.eink.ui.Telemetry

enum class TvaScreen {
    SEARCH, MONITOR, LINEUP, ARCHIVE, INCURSION, TIMELINE, GUIDE, IDENTITY, CHRONO, DOWNLOAD, DETAIL
}

enum class DoorPhase { IDLE, OPENING, GROWING, LIVE, TRAVEL, CUT }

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
 * globe rotation, chronomonitor variance, and the screen the monitor is showing.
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
    var alertLevel: AlertLevel = AlertLevel.NONE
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
    var caseScroll: Int = 0
        private set
    var chronoUnits: Float = 0.42f
        private set
    val chronoHistory: FloatArray = FloatArray(28) { 0.42f }
    var chronoStep: Int = 0
        private set
    var pruneNow: Boolean = false
        private set
    var doorPhase: DoorPhase = DoorPhase.IDLE
        private set
    var doorStep: Int = 0
        private set
    var growFrac: Float = 1f
        private set
    var nowFrac: Float = 0.15f
        private set
    var converge: Float = 0f
        private set
    var flickerId: String = ""
        private set
    var travelStep: Int = 0
        private set
    var cutStep: Int = 0
        private set
    var selecting: Boolean = false
    private val prunedIds = LinkedHashSet<String>()
    var pruneListener: ((Set<String>) -> Unit)? = null
    val scheduler = IncursionScheduler()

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

    fun filterCount(which: EarthFilter = filter): Int =
        EarthCatalog.matching(which, prunedIds).size

    fun activeCount(): Int = catalog.count { statusOf(it) == EarthStatus.ACTIVE || statusOf(it) == EarthStatus.SACRED }

    fun statusOf(earth: EarthRecord): EarthStatus = when {
        earth.id in prunedIds -> EarthStatus.PRUNED
        else -> earth.catalogStatus
    }

    fun setFilter(next: EarthFilter) {
        filter = next
        selectedIndex = 0
        archiveScroll = 0
        caseScroll = 0
        exitRequested = false
        lastEvent = "${next.name}  ${filterCount(next)}"
    }

    fun cycleFilter(delta: Int = 1) {
        val order = listOf(EarthFilter.MCU, EarthFilter.COMICS, EarthFilter.PRUNED)
        val index = order.indexOf(filter).coerceAtLeast(0)
        setFilter(order[(index + delta).mod(order.size)])
    }

    fun select(index: Int) {
        val list = earths
        if (list.isEmpty()) return
        selectedIndex = index.coerceIn(0, list.lastIndex)
        exitRequested = false
        caseScroll = 0
        selecting = true
    }

    fun selectId(id: String) {
        val index = earths.indexOfFirst { it.id == id }
        if (index >= 0) select(index)
        else {
            val record = catalog.firstOrNull { it.id == id } ?: return
            filter = if (record.lost() || record.id in prunedIds) EarthFilter.PRUNED
            else if (record.canon == EarthCanon.COMICS) EarthFilter.COMICS
            else EarthFilter.MCU
            selectedIndex = earths.indexOfFirst { it.id == id }.coerceAtLeast(0)
            caseScroll = 0
        }
    }

    fun stepEarth(delta: Int) {
        val list = earths
        if (list.isEmpty()) return
        selectedIndex = (selectedIndex + delta).mod(list.size)
        rotate(delta)
        caseScroll = 0
        if (screen == TvaScreen.ARCHIVE || screen == TvaScreen.DETAIL) {
            archiveScroll = selectedIndex.coerceAtLeast(0)
        }
        selecting = true
    }

    fun rotate(delta: Int) {
        globeStep = (globeStep + delta).mod(GLOBE_STEPS)
        if (!reducedMotion) collisionStep = (collisionStep + 1).mod(8)
    }

    fun open(screen: TvaScreen) {
        this.screen = screen
        if (screen != TvaScreen.INCURSION) {
            alertShowing = alertLevel != AlertLevel.NONE && screen != TvaScreen.DETAIL && screen != TvaScreen.GUIDE
        }
        if (screen == TvaScreen.DETAIL || screen == TvaScreen.GUIDE) {
            // Reading screens hide the banner without clearing a pending badge.
        }
        exitRequested = false
        if (screen != TvaScreen.TIMELINE) doorPhase = if (screen == TvaScreen.TIMELINE) doorPhase else DoorPhase.IDLE
        selecting = false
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
        resetChrono()
        scheduler.resolve(System.currentTimeMillis())
        pruneNow = false
        alertLevel = AlertLevel.NONE
        alertShowing = false
        if (screen == TvaScreen.TIMELINE) {
            doorPhase = DoorPhase.CUT
            cutStep = 0
        }
        if (selectedIndex >= earths.size) selectedIndex = (earths.size - 1).coerceAtLeast(0)
        return true
    }

    fun openTimeDoor() {
        screen = TvaScreen.TIMELINE
        lastEvent = L10n.doorOpen()
        if (reducedMotion) {
            doorPhase = DoorPhase.LIVE
            doorStep = OPEN_STEPS
            growFrac = 1f
        } else {
            doorPhase = DoorPhase.OPENING
            doorStep = 0
            growFrac = 0.08f
        }
        travelStep = 0
        cutStep = 0
    }

    fun skipDoorToGrown() {
        doorPhase = DoorPhase.LIVE
        doorStep = OPEN_STEPS
        growFrac = 1f
    }

    fun openArchive() {
        filter = EarthFilter.PRUNED
        selectedIndex = 0
        archiveScroll = 0
        caseScroll = 0
        screen = TvaScreen.ARCHIVE
        lastEvent = "ARCHIVE  ${filterCount(EarthFilter.PRUNED)}"
    }

    fun openDetail() {
        screen = TvaScreen.DETAIL
        caseScroll = 0
        alertShowing = false
    }

    fun scrollCase(delta: Int) {
        caseScroll = (caseScroll + delta).coerceAtLeast(0)
    }

    fun backFromCollision() {
        screen = TvaScreen.MONITOR
        alertShowing = false
        alertLevel = AlertLevel.NONE
        scheduler.resolve(System.currentTimeMillis())
        resetChrono()
    }

    fun backToReality() {
        exitRequested = true
        screen = TvaScreen.MONITOR
        alertShowing = false
        alertLevel = AlertLevel.NONE
        scheduler.onClose()
    }

    fun popIncursion() {
        alertLevel = AlertLevel.BANNER
        alertShowing = true
    }

    fun showBadge() {
        alertLevel = AlertLevel.BADGE
        alertShowing = true
    }

    fun openIncursion() {
        alertShowing = false
        alertLevel = AlertLevel.NONE
        screen = TvaScreen.INCURSION
        collisionStep = 0
        scheduler.resolve(System.currentTimeMillis())
        resetChrono()
    }

    fun dismissAlert() {
        alertShowing = false
        alertLevel = AlertLevel.NONE
        scheduler.dismiss(System.currentTimeMillis())
    }

    fun applyAlert(level: AlertLevel) {
        alertLevel = level
        alertShowing = level != AlertLevel.NONE &&
            screen != TvaScreen.DETAIL &&
            screen != TvaScreen.GUIDE &&
            screen != TvaScreen.INCURSION
    }

    fun stepGuide(delta: Int) {
        val last = guideEntries().lastIndex
        guideIndex = (guideIndex + delta).coerceIn(0, last)
    }

    fun tickMotion(freq: IncursionFreq) {
        chronoStep++
        if (!reducedMotion || chronoStep % 2 == 0) {
            chronoUnits = (chronoUnits + IncursionScheduler.climbPerTick(freq, reducedMotion)).coerceAtMost(2.40f)
        }
        for (i in 0 until chronoHistory.lastIndex) chronoHistory[i] = chronoHistory[i + 1]
        chronoHistory[chronoHistory.lastIndex] = chronoUnits
        if (chronoUnits >= REDLINE) {
            pruneNow = true
            scheduler.markCrossed()
        }
        if (screen == TvaScreen.TIMELINE) tickDoor()
        if (alertShowing) alertLitFlip()
    }

    fun travelSelected() {
        if (screen != TvaScreen.TIMELINE) {
            openDetail()
            return
        }
        if (reducedMotion) {
            open(TvaScreen.MONITOR)
            lastEvent = "TRAVEL  ${selected().designation}"
            return
        }
        doorPhase = DoorPhase.TRAVEL
        travelStep = 0
    }

    fun timelineMag(): String {
        val earth = selected()
        val a = 3 + earth.globeSeed % 7
        val b = 10 + earth.globeSeed % 80
        val c = 1000 + earth.globeSeed % 8000
        val d = 1000 + (earth.globeSeed / 3) % 8000
        return "%02d.%02d.%04d.%04d".format(a, b, c, d)
    }

    fun timelineSegment(): String {
        val earth = selected()
        return "%03d.%03d".format(earth.globeSeed % 900, (earth.globeSeed / 5) % 900)
    }

    fun resetChrono() {
        chronoUnits = 0.42f
        pruneNow = false
        chronoStep = 0
        chronoHistory.fill(0.42f)
    }

    fun guideEntries(): List<GuideEntry> = ObGuidebook.entries + catalog.map { earth ->
        GuideEntry(
            earth.designation + "  " + earth.canonLabel(),
            earth.designation + "  " + earth.canonLabel(),
            CaseFiles.summary(earth, bm = false),
            CaseFiles.summary(earth, bm = true)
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

    private fun tickDoor() {
        when (doorPhase) {
            DoorPhase.OPENING -> {
                doorStep++
                if (doorStep >= OPEN_STEPS) {
                    doorPhase = DoorPhase.GROWING
                    doorStep = 0
                }
            }
            DoorPhase.GROWING -> {
                doorStep++
                growFrac = (doorStep / GROW_STEPS.toFloat()).coerceIn(0.08f, 1f)
                if (doorStep >= GROW_STEPS) {
                    doorPhase = DoorPhase.LIVE
                    growFrac = 1f
                }
            }
            DoorPhase.LIVE -> {
                if (!reducedMotion) {
                    nowFrac = (nowFrac + 0.04f).let { if (it > 1f) 0.08f else it }
                    converge = (converge + 0.015f).coerceAtMost(1f)
                    if (chronoStep % 7 == 0) {
                        flickerId = earths.getOrNull(chronoStep % earths.size.coerceAtLeast(1))?.id.orEmpty()
                    }
                }
            }
            DoorPhase.TRAVEL -> {
                travelStep++
                if (travelStep >= 6) {
                    doorPhase = DoorPhase.IDLE
                    open(TvaScreen.MONITOR)
                    lastEvent = "TRAVEL  ${selected().designation}"
                }
            }
            DoorPhase.CUT -> {
                cutStep++
                if (cutStep >= 5) {
                    doorPhase = DoorPhase.LIVE
                    lastEvent = L10n.branchPruned()
                }
            }
            DoorPhase.IDLE -> {}
        }
    }

    private fun alertLitFlip() {
        // View owns the blink; state only records that an alert is live.
    }

    private fun coords(earth: EarthRecord): String {
        val a = (earth.globeSeed % 90)
        val b = (earth.globeSeed / 7) % 180
        return "%02d.%02dN  %03d.%02dW".format(a, earth.globeSeed % 60, b, (earth.globeSeed / 3) % 60)
    }

    companion object {
        const val GLOBE_STEPS = 8
        const val REDLINE = 1.95f
        const val OPEN_STEPS = 6
        const val GROW_STEPS = 7
    }
}
