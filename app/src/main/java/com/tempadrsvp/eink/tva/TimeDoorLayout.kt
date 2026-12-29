package com.tempadrsvp.eink.tva

import kotlin.math.hypot

/**
 * Bottom-to-top Sacred Timeline geometry for the Time Door.
 * Coordinates are in the 800×480 TemPad frame and scale with the view.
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
        date2026: String
    ): Scene {
        val sx = width / 800f
        val sy = height / 480f
        fun p(x: Float, y: Float) = Pt(x * sx, y * sy)
        fun status(id: String) = statusOf(id)

        val trunk = densify(listOf(p(392f, 368f), p(386f, 300f), p(398f, 220f), p(388f, 150f), p(392f, 64f)))
        val specs = listOf(
            spec("e199999", 1.6f, listOf(p(376f, 368f), p(370f, 290f), p(384f, 210f), p(372f, 130f), p(376f, 64f)), top = true),
            spec("e96283", 2.6f, listOf(p(392f, 340f), p(320f, 318f), p(250f, 270f), p(210f, 190f), p(188f, 110f), p(176f, 64f)), top = true),
            spec("e120703", 1.8f, listOf(p(250f, 270f), p(190f, 240f), p(140f, 170f), p(118f, 100f), p(108f, 64f)), top = true),
            spec("e688", 2.4f, listOf(p(390f, 308f), p(330f, 286f), p(286f, 220f), p(262f, 140f), p(248f, 64f)), top = true),
            spec("e121698", 1.7f, listOf(p(286f, 220f), p(230f, 190f), p(200f, 120f), p(188f, 64f)), top = true),
            spec("e82111", 2.2f, listOf(p(394f, 268f), p(348f, 240f), p(322f, 170f), p(308f, 110f), p(300f, 64f)), top = true),
            spec("e21818", 1.6f, listOf(p(322f, 170f), p(290f, 140f), p(274f, 100f), p(266f, 64f)), top = true),
            spec("e89521", 1.6f, listOf(p(348f, 240f), p(310f, 200f), p(292f, 130f), p(284f, 64f)), top = true),
            spec("e-trn414", 2.1f, listOf(p(396f, 196f), p(480f, 170f), p(548f, 120f), p(590f, 80f), p(640f, 64f)), top = true),
            spec("e838", 2.2f, listOf(p(392f, 328f), p(470f, 312f), p(560f, 296f), p(640f, 284f)), top = false),
            spec("e10005", 2.2f, listOf(p(394f, 292f), p(490f, 274f), p(590f, 256f), p(680f, 242f)), top = false),
            spec("e1127", 2.2f, listOf(p(396f, 248f), p(510f, 228f), p(620f, 210f), p(710f, 196f)), top = false),
            spec("e1438", 2.1f, listOf(p(394f, 210f), p(520f, 188f), p(630f, 168f), p(730f, 150f)), top = false),
            spec("e828", 2.8f, listOf(p(392f, 168f), p(456f, 142f), p(500f, 112f), p(468f, 92f), p(430f, 84f)), top = false, incursion = true),
            spec("e616", 5.4f, listOf(p(392f, 368f), p(386f, 300f), p(398f, 220f), p(388f, 150f), p(392f, 64f)), top = true)
        )

        val branches = specs.map { item ->
            val pruned = status(item.id) == EarthStatus.PRUNED
            val raw = densify(item.controls)
            val points = if (pruned && item.id != "e616" && item.id != "e199999") cut(raw, 0.62f) else raw
            Branch(
                earthId = item.id,
                points = points,
                thickness = item.thickness,
                pruned = pruned,
                reachesTop = !pruned && item.top,
                incursionTip = !pruned && item.incursion,
                label = labelFor(item.id, points, pruned, sx)
            )
        }

        val twigs = listOf(
            densify(listOf(p(392f, 356f), p(330f, 346f), p(280f, 336f), p(240f, 328f))),
            densify(listOf(p(210f, 190f), p(168f, 176f), p(132f, 168f))),
            densify(listOf(p(262f, 140f), p(228f, 122f), p(204f, 104f))),
            densify(listOf(p(308f, 110f), p(336f, 96f), p(354f, 80f))),
            densify(listOf(p(392f, 340f), p(456f, 332f), p(510f, 340f))),
            densify(listOf(p(528f, 288f), p(584f, 300f), p(636f, 292f))),
            densify(listOf(p(572f, 208f), p(630f, 220f), p(684f, 210f))),
            densify(listOf(p(580f, 168f), p(650f, 180f), p(710f, 168f))),
            densify(listOf(p(548f, 120f), p(620f, 108f), p(690f, 92f))),
            densify(listOf(p(460f, 308f), p(520f, 324f), p(576f, 316f))),
            densify(listOf(p(176f, 110f), p(140f, 96f), p(104f, 84f))),
            densify(listOf(p(610f, 88f), p(670f, 78f), p(730f, 68f))),
            densify(listOf(p(108f, 100f), p(80f, 112f), p(62f, 130f))),
            densify(listOf(p(248f, 140f), p(220f, 156f), p(188f, 168f)))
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
            incursionTip = p(430f, 84f)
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

    private data class Spec(
        val id: String,
        val thickness: Float,
        val controls: List<Pt>,
        val top: Boolean,
        val incursion: Boolean
    )

    private fun spec(id: String, thickness: Float, controls: List<Pt>, top: Boolean, incursion: Boolean = false) =
        Spec(id, thickness, controls, top, incursion)

    private fun labelFor(id: String, points: List<Pt>, pruned: Boolean, sx: Float): Pt {
        val frac = if (pruned) 0.72f else (LABEL_FRAC[id] ?: 0.7f)
        val at = points[(points.lastIndex * frac).toInt().coerceIn(0, points.lastIndex)]
        val left = id in LEFT_LABELS
        val dx = (if (id == "e199999") -22f else if (left) -10f else 10f) * sx
        val dy = if (pruned) -10f * sx else 0f
        return Pt(at.x + dx, at.y + dy)
    }

    private fun densify(controls: List<Pt>): List<Pt> {
        if (controls.size < 2) return controls
        val out = ArrayList<Pt>()
        out.add(controls.first())
        for (i in 0 until controls.lastIndex) {
            val a = controls[i]
            val b = controls[i + 1]
            val cx = (a.x + b.x) / 2f + if (i % 2 == 0) 6f else -5f
            val cy = (a.y + b.y) / 2f
            for (step in 1..7) {
                val t = step / 7f
                val u = 1f - t
                out.add(
                    Pt(
                        u * u * a.x + 2f * u * t * cx + t * t * b.x,
                        u * u * a.y + 2f * u * t * cy + t * t * b.y
                    )
                )
            }
        }
        return out
    }

    private fun cut(points: List<Pt>, fraction: Float): List<Pt> {
        val count = (points.size * fraction).toInt().coerceIn(3, points.size)
        return points.take(count)
    }

    private fun distance(points: List<Pt>, x: Float, y: Float): Float {
        var best = Float.MAX_VALUE
        for (i in 0 until points.lastIndex) {
            val a = points[i]
            val b = points[i + 1]
            best = minOf(best, segmentDistance(a, b, x, y))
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

    private val LEFT_LABELS = setOf(
        "e96283", "e120703", "e688", "e121698", "e82111", "e21818", "e89521", "e199999"
    )

    private val LABEL_FRAC = mapOf(
        "e120703" to 0.42f,
        "e96283" to 0.55f,
        "e121698" to 0.48f,
        "e688" to 0.62f,
        "e89521" to 0.50f,
        "e21818" to 0.40f,
        "e82111" to 0.58f,
        "e199999" to 0.28f,
        "e616" to 0.38f,
        "e828" to 0.55f,
        "e-trn414" to 0.72f
    )
}
