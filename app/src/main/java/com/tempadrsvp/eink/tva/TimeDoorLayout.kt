package com.tempadrsvp.eink.tva

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/**
 * Bottom-to-top Sacred Timeline geometry for the Time Door.
 * The classic MCU window restores the 5.2.1 tree: a thick trunk and smooth
 * curved branches that rise without crossing. Other filters page about 14
 * branches around the selection.
 */
object TimeDoorLayout {
    const val WINDOW = 14

    data class Pt(val x: Float, val y: Float)

    data class Branch(
        val earthId: String,
        val points: List<Pt>,
        val thickness: Float,
        val pruned: Boolean,
        val reachesTop: Boolean,
        val incursionTip: Boolean,
        val label: Pt,
        val leftLabel: Boolean
    )

    data class Scene(
        val trunk: List<Pt>,
        val branches: List<Branch>,
        val twigs: List<List<Pt>>,
        val dates: List<Pair<String, Pt>>,
        val trunkTip: Pt,
        val incursionTip: Pt,
        val visibleIds: List<String>
    )

    fun build(
        width: Float,
        height: Float,
        statusOf: (String) -> EarthStatus,
        date2012: String,
        date2022: String,
        date2026: String,
        earthIds: List<String> = EarthCatalog.earths.map { it.id },
        selectedId: String = earthIds.firstOrNull().orEmpty(),
        grow: Float = 1f,
        converge: Float = 0f
    ): Scene {
        val sx = width / 800f
        val sy = height / 480f
        fun p(x: Float, y: Float) = Pt(x * sx, y * sy)
        val grown = grow.coerceIn(0.05f, 1f)
        val pull = converge.coerceIn(0f, 1f)
        val visible = windowIds(earthIds, selectedId)
        val classicWindow = visible.size >= 12 && visible.all { it in CLASSIC }
        val comicsWindow = !classicWindow && visible.isNotEmpty() && visible.all { it in COMICS }
        val trunkId = when {
            "e616" in visible -> "e616"
            "c616" in visible -> "c616"
            else -> visible.firstOrNull().orEmpty()
        }

        val trunk = densify(
            listOf(p(392f, 368f), p(386f, 300f), p(398f, 220f), p(388f, 150f), p(392f, 64f))
        )
        val built = if (!classicWindow && !comicsWindow) {
            treeBranches(visible, trunkId, statusOf, grown, pull, sx, sy)
        } else {
            val specs = if (classicWindow) classicSpecs(visible) else comicsSpecs(visible)
            specs.map { item ->
                val status = statusOf(item.id)
                val hold = item.id == "e616" || item.id == "e199999" || item.id == trunkId
                val cutBranch = !hold && status == EarthStatus.PRUNED
                val lost = cutBranch || (!hold && !item.top && status == EarthStatus.DESTROYED)
                val controls = item.controls.map { p(it.first, it.second) }.toMutableList()
                if (item.incursion && pull > 0f) {
                    val tip = controls.last()
                    val target = p(424f - 10f * pull, 78f)
                    controls[controls.lastIndex] = Pt(
                        tip.x + (target.x - tip.x) * pull,
                        tip.y + (target.y - tip.y) * pull
                    )
                }
                val raw = densify(controls, wobble = false)
                val cutPts = if (cutBranch) cut(raw, 0.62f) else raw
                val points = growPoints(cutPts, grown)
                Branch(
                    earthId = item.id,
                    points = points,
                    thickness = if (item.id == trunkId || item.id == "e616") 5.4f else item.thickness,
                    pruned = lost,
                    reachesTop = !cutBranch && item.top,
                    incursionTip = item.incursion && !cutBranch,
                    label = labelFor(item, points, lost, sx, sy, classicWindow, comicsWindow),
                    leftLabel = item.leftLabel
                )
            }
        }
        val labeled = if (classicWindow || comicsWindow) built else placePagedLabels(built)
        val branches = clearLabelHits(
            separateLabels(labeled, sx, sy, selectedId),
            sx,
            sy
        ).let { separateLabels(it, sx, sy, selectedId) }

        val twigs = (when {
            classicWindow -> CLASSIC_TWIGS
            comicsWindow -> COMICS_TWIGS
            else -> emptyList()
        }).map { twig ->
            densify(twig.map { p(it.first, it.second) }, wobble = classicWindow)
        }

        return Scene(
            trunk = trunk,
            branches = branches,
            twigs = twigs,
            dates = listOf(
                date2012 to p(52f, 360f),
                date2022 to p(52f, 230f),
                date2026 to p(548f, 58f)
            ),
            trunkTip = p(392f, 80f),
            incursionTip = p(430f - 10f * pull, 84f),
            visibleIds = visible
        )
    }

    fun windowIds(earthIds: List<String>, selectedId: String, size: Int = WINDOW): List<String> {
        if (earthIds.isEmpty()) return emptyList()
        val selected = selectedId.takeIf { it in earthIds } ?: earthIds.first()
        val classic = CLASSIC_ORDER.filter { it in earthIds || (it == "e-trn414" && earthIds.any { id -> id in CLASSIC }) }
        if (selected in classic && classic.size >= 12) {
            return classic.take(15)
        }
        if (earthIds.size <= size) return earthIds
        val sel = earthIds.indexOf(selected).coerceAtLeast(0)
        var start = (sel - size / 2).coerceAtLeast(0)
        if (start + size > earthIds.size) start = (earthIds.size - size).coerceAtLeast(0)
        val window = earthIds.subList(start, (start + size).coerceAtMost(earthIds.size)).toMutableList()
        listOf("e616", "e828").forEach { prime ->
            if (prime in earthIds && prime !in window) {
                val far = window
                    .filter { it != selected && it != "e616" && it != "e828" }
                    .maxByOrNull { abs(earthIds.indexOf(it) - sel) }
                if (far != null) window[window.indexOf(far)] = prime
            }
        }
        if (selected !in window) window[window.lastIndex] = selected
        return window.distinct()
    }

    fun hit(scene: Scene, x: Float, y: Float, radius: Float = 16f): String? {
        var bestId: String? = null
        var best = radius
        scene.branches.forEach { branch ->
            val d = distance(branch.points, x, y)
            if (d < best) {
                best = d
                bestId = branch.earthId
            }
        }
        return bestId
    }

    fun branch(scene: Scene, earthId: String): Branch? = scene.branches.firstOrNull { it.earthId == earthId }

    fun nowPoint(scene: Scene, frac: Float): Pt {
        val trunk = scene.trunk
        if (trunk.isEmpty()) return Pt(0f, 0f)
        val t = frac.coerceIn(0f, 1f)
        val idx = ((trunk.size - 1) * (1f - t)).toInt().coerceIn(0, trunk.lastIndex)
        return trunk[idx]
    }

    private data class Spec(
        val id: String,
        val thickness: Float,
        val controls: List<Pair<Float, Float>>,
        val top: Boolean,
        val incursion: Boolean = false,
        val leftLabel: Boolean = false,
        val labelFrac: Float = 0.70f,
        val labelX: Float? = null,
        val labelY: Float? = null
    )

    private fun classicSpecs(visible: List<String>): List<Spec> =
        CLASSIC_ORDER.filter { it in visible }.map { CLASSIC.getValue(it) }

    private fun comicsSpecs(visible: List<String>): List<Spec> =
        COMICS_ORDER.filter { it in visible }.map { COMICS.getValue(it) }

    /**
     * Paged windows use the same tree language as the 5.2.1 Sacred Timeline:
     * a thick trunk, nested curves that rise on the left, and staggered
     * branches that leave to the right without stacking their tips.
     */
    private fun treeBranches(
        visible: List<String>,
        trunkId: String,
        statusOf: (String) -> EarthStatus,
        grown: Float,
        pull: Float,
        sx: Float,
        sy: Float
    ): List<Branch> {
        val others = visible.filter { it != trunkId }
        val incursion = others.firstOrNull { it == "e828" }
        val rest = others.filter { it != incursion }
        val leftCount = ((rest.size + 1) / 2).coerceAtLeast(0)
        val left = rest.take(leftCount)
        val right = rest.drop(leftCount)
        val out = ArrayList<Branch>()
        left.forEachIndexed { index, id ->
            out += finishBranch(
                id = id,
                raw = risingPoints(index, left.size, sx, sy),
                thickness = 2.0f,
                top = true,
                leftLabel = true,
                statusOf = statusOf,
                trunkId = trunkId,
                grown = grown,
                label = null
            )
        }
        right.forEachIndexed { index, id ->
            out += finishBranch(
                id = id,
                raw = outwardPoints(index, right.size, sx, sy),
                thickness = 2.1f,
                top = false,
                leftLabel = false,
                statusOf = statusOf,
                trunkId = trunkId,
                grown = grown,
                label = null
            )
        }
        if (incursion != null) {
            val controls = listOf(392f to 168f, 456f to 142f, 500f to 112f, 468f to 92f, 430f to 84f)
                .map { Pt(it.first * sx, it.second * sy) }
                .toMutableList()
            if (pull > 0f) {
                val tip = controls.last()
                val target = Pt((424f - 10f * pull) * sx, 78f * sy)
                controls[controls.lastIndex] = Pt(
                    tip.x + (target.x - tip.x) * pull,
                    tip.y + (target.y - tip.y) * pull
                )
            }
            out += finishBranch(
                id = incursion,
                raw = densify(controls, wobble = false),
                thickness = 2.8f,
                top = false,
                leftLabel = false,
                statusOf = statusOf,
                trunkId = trunkId,
                grown = grown,
                incursion = true,
                label = Pt(512f * sx, 128f * sy)
            )
        }
        if (trunkId.isNotBlank() && trunkId in visible) {
            out += finishBranch(
                id = trunkId,
                raw = densify(
                    listOf(392f to 368f, 386f to 300f, 398f to 220f, 388f to 150f, 392f to 64f)
                        .map { Pt(it.first * sx, it.second * sy) },
                    wobble = false
                ),
                thickness = 5.4f,
                top = true,
                leftLabel = false,
                statusOf = statusOf,
                trunkId = trunkId,
                grown = grown,
                label = Pt(448f * sx, 338f * sy)
            )
        }
        visible.forEach { id ->
            if (out.none { it.earthId == id }) {
                out += finishBranch(
                    id = id,
                    raw = risingPoints(out.size, visible.size.coerceAtLeast(1), sx, sy),
                    thickness = 2.0f,
                    top = true,
                    leftLabel = true,
                    statusOf = statusOf,
                    trunkId = trunkId,
                    grown = grown,
                    label = null
                )
            }
        }
        return out
    }

    private fun finishBranch(
        id: String,
        raw: List<Pt>,
        thickness: Float,
        top: Boolean,
        leftLabel: Boolean,
        statusOf: (String) -> EarthStatus,
        trunkId: String,
        grown: Float,
        incursion: Boolean = false,
        label: Pt?
    ): Branch {
        val status = statusOf(id)
        val hold = id == "e616" || id == "e199999" || id == trunkId
        val cutBranch = !hold && status == EarthStatus.PRUNED
        val lost = cutBranch || (!hold && !top && status == EarthStatus.DESTROYED)
        val cutPts = if (cutBranch) cut(raw, 0.62f) else raw
        val points = growPoints(cutPts, grown)
        val placed = label ?: labelOnBranch(points, leftLabel, lost)
        return Branch(
            earthId = id,
            points = points,
            thickness = thickness,
            pruned = lost,
            reachesTop = !cutBranch && top,
            incursionTip = incursion && !cutBranch,
            label = placed,
            leftLabel = leftLabel
        )
    }

    private fun labelOnBranch(points: List<Pt>, leftLabel: Boolean, pruned: Boolean): Pt {
        if (points.isEmpty()) return Pt(0f, 0f)
        val frac = if (pruned) 0.58f else if (leftLabel) 0.48f else 0.62f
        val at = points[(points.lastIndex * frac).toInt().coerceIn(0, points.lastIndex)]
        return if (leftLabel) Pt(at.x - 8f, at.y - 12f) else Pt(at.x + 10f, at.y - 14f)
    }

    /** Keep paged-window labels in open columns so long names cannot collide. */
    private fun placePagedLabels(branches: List<Branch>): List<Branch> {
        val left = branches.filter { it.leftLabel && it.thickness < 4f && !it.incursionTip }
            .sortedBy { it.points.getOrNull(it.points.size / 2)?.y ?: 0f }
        val right = branches.filter { !it.leftLabel && it.thickness < 4f && !it.incursionTip && it.points.size >= 2 }
            .sortedBy { it.points.last().y }
        val leftY = stackY(left.size, 118f, 328f)
        val rightTop = if (branches.any { it.incursionTip }) 156f else 118f
        val rightY = stackY(right.size, rightTop, 328f)
        val leftAt = left.mapIndexed { index, branch -> branch.earthId to leftY[index] }.toMap()
        val rightAt = right.mapIndexed { index, branch -> branch.earthId to rightY[index] }.toMap()
        return branches.map { branch ->
            if (branch.points.size < 2) return@map branch
            if (branch.incursionTip) return@map branch.copy(label = Pt(528f, 124f), leftLabel = false)
            if (branch.thickness >= 4f) return@map branch.copy(label = Pt(468f, 346f), leftLabel = false)
            if (branch.leftLabel) {
                var y = leftAt[branch.earthId] ?: 160f
                if (y in 214f..246f) y = if (y < 230f) 206f else 254f
                branch.copy(label = Pt(156f, y))
            } else {
                var y = rightAt[branch.earthId] ?: 180f
                if (y in 214f..246f) y = if (y < 230f) 206f else 254f
                branch.copy(label = Pt(548f, y.coerceIn(118f, 336f)))
            }
        }
    }

    private fun stackY(count: Int, top: Float, bottom: Float): List<Float> {
        if (count <= 0) return emptyList()
        if (count == 1) return listOf(((top + bottom) / 2f).coerceIn(top, bottom))
        val gap = ((bottom - top) / (count - 1)).coerceIn(20f, 28f)
        val span = gap * (count - 1)
        val start = (top + ((bottom - top) - span) / 2f).coerceAtLeast(top)
        return (0 until count).map { (start + it * gap).coerceAtMost(bottom) }
    }

    private fun smooth(s: Float): Float = s * s * (3f - 2f * s)

    private fun risingPoints(index: Int, count: Int, sx: Float, sy: Float): List<Pt> {
        val n = count.coerceAtLeast(1)
        val t = if (n == 1) 0.45f else index / (n - 1).toFloat()
        val leaveY = 350f - t * 156f
        val tipX = 86f + t * 220f
        val tipY = 68f
        val steps = 28
        return (0..steps).map { i ->
            val s = i / steps.toFloat()
            val u = smooth(s)
            val y = leaveY + (tipY - leaveY) * u.pow(0.72f)
            val travel = smooth((s / 0.78f).coerceAtMost(1f))
            var x = 384f + (tipX - 384f) * travel
            x -= sin(Math.PI * s).toFloat() * (10f + (1f - t) * 8f)
            Pt(x * sx, y * sy)
        }
    }

    private fun outwardPoints(index: Int, count: Int, sx: Float, sy: Float): List<Pt> {
        val n = count.coerceAtLeast(1)
        val t = if (n == 1) 0.35f else index / (n - 1).toFloat()
        val leaveY = 338f - t * 148f
        val endY = 286f - t * 132f
        val endX = 628f + t * 96f
        val steps = 28
        return (0..steps).map { i ->
            val s = i / steps.toFloat()
            val u = smooth(s)
            val x = 402f + (endX - 402f) * u
            val rise = smooth((s / 0.62f).coerceAtMost(1f))
            val y = leaveY + (endY - leaveY) * rise - sin(Math.PI * s).toFloat() * 10f
            Pt(x * sx, y * sy)
        }
    }

    private fun labelFor(
        spec: Spec,
        points: List<Pt>,
        pruned: Boolean,
        sx: Float,
        sy: Float,
        classic: Boolean,
        comics: Boolean
    ): Pt {
        val anchor = when {
            comics -> COMICS_ANCHOR[spec.id]
            classic -> LABEL_ANCHOR[spec.id]
            else -> null
        }
        if (anchor != null) return Pt(anchor.x * sx, anchor.y * sy)
        if (spec.labelX != null && spec.labelY != null) {
            return Pt(spec.labelX * sx, spec.labelY * sy)
        }
        if (points.isEmpty()) return Pt(0f, 0f)
        val frac = if (pruned) spec.labelFrac.coerceAtMost(0.62f) else spec.labelFrac
        val at = points[(points.lastIndex * frac).toInt().coerceIn(0, points.lastIndex)]
        val dx = (if (spec.id == "e199999") -22f else if (spec.leftLabel) -12f else 12f) * sx
        val dy = (if (pruned) -10f else 0f) * sy
        return Pt(at.x + dx, at.y + dy)
    }

    private fun separateLabels(branches: List<Branch>, sx: Float, sy: Float, selectedId: String): List<Branch> {
        val placed = branches.toMutableList()
        val order = placed.indices.sortedWith(
            compareByDescending<Int> { placed[it].earthId == selectedId }.thenBy { placed[it].label.y }
        )
        val boxes = ArrayList<FloatArray>()
        order.forEach { index ->
            val branch = placed[index]
            val text = labelText(branch.earthId)
            val w = (text.length.coerceAtLeast(3) * 8.6f + 10f) * sx
            var x = branch.label.x
            var y = branch.label.y
            val originY = y
            var guard = 0
            while (guard < 10) {
                val left = if (branch.leftLabel) x - w else x
                val right = left + w
                val top = y - 13f * sy
                val bottom = y + 4f * sy
                val hit = boxes.any { box ->
                    left < box[2] && right > box[0] && top < box[3] && bottom > box[1]
                }
                if (!hit) break
                val step = 14f * sy
                y = if (guard % 2 == 0) originY - step * (guard / 2 + 1) else originY + step * (guard / 2 + 1)
                if (y < 114f * sy || y > 346f * sy) {
                    x += if (branch.leftLabel) -12f * sx else 12f * sx
                    y = originY
                }
                guard++
            }
            y = y.coerceIn(114f * sy, 346f * sy)
            x = if (branch.leftLabel) x.coerceIn(72f * sx, 360f * sx) else x.coerceIn(430f * sx, 740f * sx)
            placed[index] = branch.copy(label = Pt(x, y))
            val left = if (branch.leftLabel) x - w else x
            boxes += floatArrayOf(left, y - 13f * sy, left + w, y + 4f * sy)
        }
        return placed
    }

    /** Slide a label off any branch stroke or date line so the number stays readable. */
    private fun clearLabelHits(branches: List<Branch>, sx: Float, sy: Float): List<Branch> {
        val placed = branches.toMutableList()
        val dateBands = listOf(230f * sy, 360f * sy)
        placed.indices.forEach { index ->
            val branch = placed[index]
            val text = labelText(branch.earthId)
            val w = (text.length.coerceAtLeast(3) * 8.6f + 12f) * sx
            var x = branch.label.x
            var y = branch.label.y
            repeat(16) { step ->
                val left = if (branch.leftLabel) x - w else x - 3f * sx
                val right = left + w
                val top = y - 14f * sy
                val bottom = y + 4f * sy
                val strokeHit = placed.any { other ->
                    other.points.zipWithNext().any { (a, b) -> segmentHitsBox(a, b, left, top, right, bottom) }
                }
                val dateHit = dateBands.any { band -> top < band + 4f * sy && bottom > band - 14f * sy && left < 210f * sx }
                if (!strokeHit && !dateHit) return@repeat
                if (dateHit && !strokeHit) {
                    y = if (y < 240f * sy) 206f * sy else 348f * sy
                } else if (branch.leftLabel) {
                    x -= 7f * sx
                    y += if (step % 2 == 0) -6f * sy else 6f * sy
                } else {
                    y -= 8f * sy
                    if (y < 108f * sy) {
                        x += 6f * sx
                        y = branch.label.y
                    }
                }
                y = y.coerceIn(104f * sy, 350f * sy)
            }
            x = if (branch.leftLabel) x.coerceIn(w + 54f * sx, 360f * sx) else x.coerceIn(500f * sx, 748f * sx - w)
            placed[index] = branch.copy(label = Pt(x, y.coerceIn(114f * sy, 346f * sy)))
        }
        return placed
    }

    private fun labelText(earthId: String): String {
        val earth = EarthCatalog.earths.firstOrNull { it.id == earthId } ?: return earthId.uppercase()
        val raw = earth.designation.removePrefix("EARTH-")
        if (!raw.startsWith("UNNUMBERED")) return raw.take(10)
        val en = earth.nameEn.split(' ').firstOrNull()?.take(10).orEmpty()
        val bm = earth.nameBm.split(' ').firstOrNull()?.take(10).orEmpty()
        return if (bm.length > en.length) bm.uppercase() else en.uppercase().ifBlank { "UNNUM" }
    }

    private fun segmentHitsBox(a: Pt, b: Pt, left: Float, top: Float, right: Float, bottom: Float): Boolean {
        val steps = 8
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = a.x + (b.x - a.x) * t
            val y = a.y + (b.y - a.y) * t
            if (x in left..right && y in top..bottom) return true
        }
        return false
    }

    private fun densify(controls: List<Pt>, wobble: Boolean = true): List<Pt> {
        if (controls.size < 2) return controls
        val out = ArrayList<Pt>()
        out.add(controls.first())
        for (i in 0 until controls.lastIndex) {
            val a = controls[i]
            val b = controls[i + 1]
            val bend = if (wobble) if (i % 2 == 0) 6f else -5f else 0f
            val cx = (a.x + b.x) / 2f + bend
            val cy = (a.y + b.y) / 2f
            val steps = if (wobble) 7 else 10
            for (step in 1..steps) {
                val t = step / steps.toFloat()
                val u = 1f - t
                out.add(Pt(u * u * a.x + 2f * u * t * cx + t * t * b.x, u * u * a.y + 2f * u * t * cy + t * t * b.y))
            }
        }
        return out
    }

    private fun growPoints(points: List<Pt>, grow: Float): List<Pt> {
        if (points.size < 2) return points
        val count = (points.size * grow).toInt().coerceIn(2, points.size)
        return points.take(count)
    }

    private fun cut(points: List<Pt>, fraction: Float): List<Pt> {
        val count = (points.size * fraction).toInt().coerceIn(3, points.size)
        return points.take(count)
    }

    private fun distance(points: List<Pt>, x: Float, y: Float): Float {
        var best = Float.MAX_VALUE
        for (i in 0 until points.lastIndex) {
            best = minOf(best, segmentDistance(points[i], points[i + 1], x, y))
        }
        return best
    }

    private fun segmentDistance(a: Pt, b: Pt, x: Float, y: Float): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val len = dx * dx + dy * dy
        if (len < 0.001f) return hypot(x - a.x, y - a.y)
        val t = (((x - a.x) * dx + (y - a.y) * dy) / len).coerceIn(0f, 1f)
        return hypot(x - (a.x + t * dx), y - (a.y + t * dy))
    }

    private fun spec(
        id: String,
        thickness: Float,
        controls: List<Pair<Float, Float>>,
        top: Boolean,
        incursion: Boolean = false,
        leftLabel: Boolean = false,
        labelFrac: Float = 0.70f,
        labelX: Float? = null,
        labelY: Float? = null
    ) = Spec(id, thickness, controls, top, incursion, leftLabel, labelFrac, labelX, labelY)

    private val CLASSIC_ORDER = listOf(
        "e199999", "e96283", "e120703", "e688", "e121698", "e82111", "e21818", "e89521",
        "e-trn414", "e838", "e10005", "e1127", "e1438", "e828", "e616"
    )

    private val CLASSIC = listOf(
        spec("e199999", 1.6f, listOf(384f to 366f, 352f to 356f, 322f to 348f), top = false, leftLabel = true, labelFrac = 0.70f),
        spec("e96283", 2.6f, listOf(384f to 340f, 320f to 318f, 250f to 270f, 210f to 190f, 188f to 110f, 176f to 64f), top = true, leftLabel = true, labelFrac = 0.55f),
        spec("e120703", 1.8f, listOf(250f to 270f, 190f to 240f, 140f to 170f, 118f to 100f, 108f to 64f), top = true, leftLabel = true, labelFrac = 0.42f),
        spec("e688", 2.4f, listOf(384f to 308f, 330f to 286f, 286f to 220f, 262f to 140f, 248f to 64f), top = true, leftLabel = true, labelFrac = 0.62f),
        spec("e121698", 1.7f, listOf(286f to 220f, 230f to 190f, 200f to 120f, 188f to 64f), top = true, leftLabel = true, labelFrac = 0.48f),
        spec("e82111", 2.2f, listOf(384f to 268f, 348f to 240f, 322f to 170f, 308f to 110f, 300f to 64f), top = true, leftLabel = true, labelFrac = 0.58f),
        spec("e21818", 1.6f, listOf(322f to 170f, 290f to 140f, 274f to 100f, 266f to 64f), top = true, leftLabel = true, labelFrac = 0.40f),
        spec("e89521", 1.6f, listOf(348f to 240f, 310f to 200f, 292f to 130f, 284f to 64f), top = true, leftLabel = true, labelFrac = 0.50f),
        spec("e-trn414", 2.1f, listOf(406f to 196f, 480f to 170f, 548f to 120f, 590f to 80f, 640f to 64f), top = true, labelFrac = 0.72f),
        spec("e838", 2.2f, listOf(406f to 328f, 470f to 312f, 560f to 296f, 640f to 284f), top = false, labelFrac = 0.62f),
        spec("e10005", 2.2f, listOf(406f to 292f, 490f to 274f, 590f to 256f, 680f to 242f), top = false, labelFrac = 0.64f),
        spec("e1127", 2.2f, listOf(406f to 248f, 510f to 228f, 620f to 210f, 710f to 196f), top = false, labelFrac = 0.56f),
        spec("e1438", 2.1f, listOf(406f to 210f, 520f to 188f, 630f to 168f, 730f to 150f), top = false, labelFrac = 0.60f),
        spec("e828", 2.8f, listOf(406f to 168f, 456f to 142f, 500f to 112f, 468f to 92f, 430f to 84f), top = false, incursion = true, labelFrac = 0.55f),
        spec("e616", 5.4f, listOf(392f to 368f, 386f to 300f, 398f to 220f, 388f to 150f, 392f to 64f), top = true, labelFrac = 0.38f)
    ).associateBy { it.id }

    private val COMICS_ORDER = listOf(
        "e-trn414", "c1610", "c65", "c928", "c311", "c15513", "c4290001", "c616"
    )

    private val COMICS = listOf(
        spec("e-trn414", 2.0f, listOf(392f to 332f, 300f to 300f, 220f to 230f, 168f to 150f, 132f to 78f), top = true, leftLabel = true),
        spec("c1610", 2.2f, listOf(390f to 300f, 318f to 268f, 262f to 196f, 228f to 120f, 206f to 72f), top = true, leftLabel = true),
        spec("c65", 1.8f, listOf(394f to 262f, 340f to 228f, 300f to 160f, 276f to 100f, 262f to 70f), top = true, leftLabel = true),
        spec("c928", 1.7f, listOf(392f to 228f, 348f to 196f, 322f to 140f, 308f to 88f, 300f to 68f), top = true, leftLabel = true),
        spec("c311", 2.0f, listOf(396f to 196f, 500f to 168f, 610f to 132f, 700f to 108f), top = false),
        spec("c15513", 2.1f, listOf(394f to 248f, 510f to 228f, 620f to 206f, 710f to 188f), top = false),
        spec("c4290001", 2.0f, listOf(392f to 308f, 500f to 292f, 610f to 276f, 700f to 262f), top = false),
        spec("c616", 5.4f, listOf(392f to 368f, 386f to 300f, 398f to 220f, 388f to 150f, 392f to 64f), top = true)
    ).associateBy { it.id }

    private val LABEL_ANCHOR = mapOf(
        "e120703" to Pt(112f, 158f),
        "e96283" to Pt(128f, 278f),
        "e121698" to Pt(150f, 118f),
        "e688" to Pt(178f, 206f),
        "e82111" to Pt(214f, 156f),
        "e21818" to Pt(268f, 116f),
        "e89521" to Pt(318f, 176f),
        "e199999" to Pt(300f, 346f),
        "e616" to Pt(486f, 346f),
        "e-trn414" to Pt(556f, 116f),
        "e828" to Pt(528f, 142f),
        "e1438" to Pt(648f, 148f),
        "e1127" to Pt(640f, 196f),
        "e10005" to Pt(616f, 252f),
        "e838" to Pt(580f, 300f),
        "c1610" to Pt(214f, 188f),
        "c65" to Pt(268f, 148f),
        "c928" to Pt(292f, 118f),
        "c311" to Pt(612f, 128f),
        "c15513" to Pt(628f, 206f),
        "c4290001" to Pt(612f, 286f),
        "c616" to Pt(456f, 334f)
    )

    private val COMICS_ANCHOR = mapOf(
        "e-trn414" to Pt(108f, 156f),
        "c1610" to Pt(148f, 214f),
        "c65" to Pt(196f, 128f),
        "c928" to Pt(268f, 116f),
        "c311" to Pt(600f, 124f),
        "c15513" to Pt(612f, 196f),
        "c4290001" to Pt(596f, 278f),
        "c616" to Pt(486f, 346f)
    )

    private val CLASSIC_TWIGS = listOf(
        listOf(392f to 356f, 340f to 348f, 292f to 340f),
        listOf(210f to 190f, 176f to 178f, 148f to 170f),
        listOf(262f to 148f, 236f to 132f, 214f to 120f),
        listOf(392f to 340f, 448f to 334f, 498f to 340f),
        listOf(548f to 120f, 604f to 108f, 656f to 96f),
        listOf(176f to 118f, 148f to 106f, 122f to 98f),
        listOf(248f to 148f, 224f to 160f, 200f to 170f)
    )

    private val COMICS_TWIGS = listOf(
        listOf(392f to 350f, 330f to 340f, 280f to 332f),
        listOf(220f to 230f, 176f to 214f, 140f to 206f),
        listOf(300f to 160f, 268f to 142f, 240f to 128f),
        listOf(392f to 280f, 450f to 270f, 500f to 264f),
        listOf(560f to 150f, 620f to 140f, 680f to 132f),
        listOf(540f to 250f, 600f to 262f, 656f to 252f)
    )

}
