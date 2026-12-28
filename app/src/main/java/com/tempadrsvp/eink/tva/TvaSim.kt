package com.tempadrsvp.eink.tva

import com.tempadrsvp.eink.i18n.L10n
import com.tempadrsvp.eink.ui.Telemetry

data class TvaBranch(
    val id: String,
    val nameEn: String,
    val nameBm: String,
    val universeId: String,
    val nexusEn: String,
    val nexusBm: String,
    val variance: Int,
    val coords: String,
    val sacred: Boolean
) {
    fun name(): String = if (L10n.isBm) nameBm else nameEn
    fun nexus(): String = if (L10n.isBm) nexusBm else nexusEn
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
 * Pure TVA TemPad simulation state. Branches can be selected, pruned, and
 * jumped with a Time Door. Sacred Timeline pruning mirrors remaining branches.
 */
class TvaSimState(
    val branches: List<TvaBranch> = defaultBranches()
) {
    var selectedIndex: Int = 0
        private set
    private val prunedIds = LinkedHashSet<String>()
    var lastEvent: String = ""
        private set
    var doorOpen: Boolean = false
        private set

    fun selected(): TvaBranch = branches[selectedIndex.coerceIn(0, branches.lastIndex)]

    fun isPruned(id: String): Boolean = id in prunedIds

    fun prunedCount(): Int = prunedIds.size

    fun activeCount(): Int = branches.count { it.id !in prunedIds }

    fun select(index: Int) {
        if (branches.isEmpty()) return
        selectedIndex = index.coerceIn(0, branches.lastIndex)
        doorOpen = false
    }

    fun pruneSelected(): Boolean {
        val branch = selected()
        if (branch.sacred) {
            lastEvent = L10n.sacredHold()
            return false
        }
        if (branch.id in prunedIds) {
            lastEvent = L10n.pruned()
            return false
        }
        prunedIds.add(branch.id)
        lastEvent = L10n.branchPruned()
        doorOpen = false
        return true
    }

    fun timeDoor(): TvaBranch? {
        val next = branches.indices.firstOrNull { i ->
            i != selectedIndex && branches[i].id !in prunedIds
        } ?: branches.indices.firstOrNull { branches[it].id !in prunedIds }
        if (next == null) {
            lastEvent = L10n.sacredHold()
            return null
        }
        selectedIndex = next
        doorOpen = true
        lastEvent = L10n.doorOpen()
        return selected()
    }

    fun timelinePageCount(): Int = branches.size.coerceAtLeast(1)

    fun timelineCurrentPage(): Int {
        val active = branches.mapIndexedNotNull { i, b -> if (b.id !in prunedIds) i else null }
        if (active.isEmpty()) return timelinePageCount()
        val pos = active.indexOf(selectedIndex).let { if (it < 0) 0 else it }
        return (pos + 1).coerceIn(1, active.size.coerceAtLeast(1))
    }

    fun timelineActivePages(): Int = activeCount().coerceAtLeast(1)

    fun telemetry(branch: TvaBranch = selected()): TvaTelemetry {
        val status = when {
            branch.id in prunedIds -> L10n.pruned()
            branch.sacred -> L10n.sacredHold()
            else -> L10n.active()
        }
        return TvaTelemetry(
            universeId = branch.universeId,
            nexusEvent = branch.nexus(),
            varianceEnergy = "${branch.variance} VE",
            coordinates = branch.coords,
            morse = Telemetry.morse(branch.universeId.replace("-", " ")),
            binary = Telemetry.binaryTag(branch.variance, 8),
            status = status
        )
    }

    companion object {
        fun defaultBranches(): List<TvaBranch> = listOf(
            TvaBranch(
                "e616", "EARTH-616  SACRED", "BUMI-616  SUCI",
                "EARTH-616", "PRIME SACRED LINE", "GARIS SUCI UTAMA",
                12, "616.00.01", true
            ),
            TvaBranch(
                "e838", "EARTH-838", "BUMI-838",
                "EARTH-838", "ILLUMINATI VARIANT", "VARIAN ILLUMINATI",
                47, "838.14.22", false
            ),
            TvaBranch(
                "b1949", "STEVE ROGERS 1949", "STEVE ROGERS 1949",
                "BRANCH-1949", "POST-WAR BRANCH", "CABANG PASCA PERANG",
                63, "1949.07.04", false
            ),
            TvaBranch(
                "lam1", "LAMENTIS-1", "LAMENTIS-1",
                "LAMENTIS-1", "MOON COLLISION", "PERLANGGARAN BULAN",
                81, "LAM.01.77", false
            ),
            TvaBranch(
                "void", "VOID AT END OF TIME", "KEHAMPAAN HUJUNG MASA",
                "VOID-EOT", "ALIOTH THRESHOLD", "AMBANG ALIOTH",
                99, "END.00.00", false
            ),
            TvaBranch(
                "e199999", "EARTH-199999", "BUMI-199999",
                "EARTH-199999", "NEW YORK 2012 BRANCH", "CABANG NEW YORK 2012",
                38, "199999.12.05", false
            ),
            TvaBranch(
                "tva", "TVA HEADQUARTERS", "IBU PEJABAT PVM",
                "TVA-HQ", "OUTSIDE TIME", "DI LUAR MASA",
                4, "TVA.00.HQ", true
            )
        )
    }
}
