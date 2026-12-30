package com.tempadrsvp.eink.tva

import kotlin.math.hypot

/**
 * Bottom-to-top Sacred Timeline geometry for the Time Door.
 * Every catalog Earth gets a branch. Coordinates scale with the 800×480 frame.
 */
object TimeDoorLayout {
    data class Pt(val x: Float, val y: Float)

    data class Branch(
        val earthId: String,
        val points: List<Pt>,
        val thickness: Float,
        val pruned: Boolean,
        val reachesTop: Boolean,
        val incursionTip: Boolean,
        val label: Pt
    )

    data class Scene(
        val trunk: List<Pt>,
        val branches: List<Branch>,
        val twigs: List<List<Pt>>,
        val dates: List<Pair<String, Pt>>,
        val trunkTip: Pt,
        val incursionTip: Pt
    )

    fun build(
        width: Float,
        height: Float,
        statusOf: (String) -> EarthStatus,
        date2012: String,
        date2022: String,
        date2026: String,
        earthIds: List<String> = EarthCatalog.earths.map { it.id },
        grow: Float = 1f,
        converge: Float = 0f
    ): Scene {
        val sx = width / 800f
        val sy = height / 480f
        fun p(x: Float, y: Float) = Pt(x * sx, y * sy)
        val grown = grow.coerceIn(0.05f, 1f)
        val pull = converge.coerceIn(0f, 1f)

        val trunk = densify(listOf(p(392f, 368f), p(386f, 300f), p(398f, 220f), p(388f, 150f), p(392f, 64f)))
        val branches = earthIds.mapIndexed { index, id ->
            val status = statusOf(id)
            val hold = id == "e616" || id == "e199999"
            val lost = !hold && (status == EarthStatus.PRUNED || status == EarthStatus.DESTROYED)
            val side = if (index % 2 == 0) -1f else 1f
            val lane = 28f + (index % 9) * 16f
            val startY = 350f - (index % 11) * 18f
            var endX = 392f + side * lane * 2.4f
            var endY = if (lost) 150f + (index % 5) * 16f else 64f
            if (id == "e828") {
                endX += (392f - endX) * pull * 0.55f
                endY += (80f - endY) * pull * 0.35f
            }
            val controls = listOf(
                p(392f, startY.coerceIn(120f, 360f)),
                p(392f + side * lane, (startY - 40f).coerceAtLeast(90f)),
                p(endX, endY + 28f),
                p(endX, endY)
            )
            val raw = densify(controls)
            val cutPts = if (lost && id != "e616" && id != "e199999") cut(raw, 0.62f) else raw
            val points = growPoints(cutPts, grown)
            val tip = points.last()
            Branch(
                earthId = id,
                points = points,
                thickness = if (id == "e616") 4.2f else 1.6f,
                pruned = lost,
                reachesTop = !lost,
                incursionTip = id == "e828",
                label = Pt(tip.x + if (side < 0) -8f * sx else 8f * sx, tip.y)
            )
        }

        val twigs = listOf(
            densify(listOf(p(392f, 356f), p(330f, 346f), p(280f, 336f))),
            densify(listOf(p(392f, 300f), p(450f, 292f), p(500f, 286f))),
            densify(listOf(p(392f, 240f), p(340f, 228f), p(300f, 220f))),
            densify(listOf(p(392f, 180f), p(448f, 168f), p(500f, 160f)))
        )

        return Scene(
            trunk = trunk,
            branches = branches,
            twigs = twigs,
            dates = listOf(
                date2012 to p(52f, 360f),
                date2022 to p(52f, 230f),
                date2026 to p(520f, 58f)
            ),
            trunkTip = p(392f, 80f),
            incursionTip = p(430f - 18f * pull, 84f - 4f * pull)
        )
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

    private fun densify(controls: List<Pt>): List<Pt> {
        if (controls.size < 2) return controls
        val out = ArrayList<Pt>()
        out.add(controls.first())
        for (i in 0 until controls.lastIndex) {
            val a = controls[i]
            val b = controls[i + 1]
            val cx = (a.x + b.x) / 2f
            val cy = (a.y + b.y) / 2f
            for (step in 1..6) {
                val t = step / 6f
                val u = 1f - t
                out.add(Pt(u * u * a.x + 2f * u * t * cx + t * t * b.x, u * u * a.y + 2f * u * t * cy + t * t * b.y))
            }
        }
        return out
    }

    fun nowPoint(scene: Scene, frac: Float): Pt {
        val trunk = scene.trunk
        if (trunk.isEmpty()) return Pt(0f, 0f)
        val t = frac.coerceIn(0f, 1f)
        val idx = ((trunk.size - 1) * (1f - t)).toInt().coerceIn(0, trunk.lastIndex)
        return trunk[idx]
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
}
