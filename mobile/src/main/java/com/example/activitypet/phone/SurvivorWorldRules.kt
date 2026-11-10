package com.example.activitypet.phone

/** Geometry is shared by the visible prop and movement; tall artwork never becomes a hidden wall. */
internal data class SurvivorObjectGeometry(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val centerX: Float,
    val centerY: Float,
    val radiusX: Float,
    val radiusY: Float,
    val water: Boolean,
) {
    fun contains(x: Float, y: Float): Boolean {
        if (!x.isFinite() || !y.isFinite() || radiusX <= 0f || radiusY <= 0f) return false
        val dx = (x - centerX) / radiusX
        val dy = (y - centerY) / radiusY
        return dx * dx + dy * dy <= 1f
    }
}

internal object SurvivorWorldRules {
    val bossIds = listOf("BANSHI", "GRAVE_WARDEN", "SWAMP_MATRIARCH", "RAT_LORD", "RUNE_LICH", "MOONFANG_HUNTER")
    val propIds = listOf("CRYPT", "RUINS", "STAKE", "DEAD_TREE_LANTERN", "DEATH_STATUE", "ANGEL_STATUE", "DEAD_LAKE_1", "DEAD_LAKE_2", "DEAD_LAKE_3")

    fun validPracticeBoss(id: String?): String? = id?.takeIf { it in bossIds }
    fun rewardsAllowed(practiceBoss: String?): Boolean = practiceBoss == null

    // A duel is a short, reward-free way to learn the same six normal boss attacks.
    // Only the opponent's endurance is shortened; hero HP, damage and controls stay normal.
    fun practiceBossHp(normalHp: Float): Float = (normalHp * .26f).coerceAtLeast(180f)

    data class PracticeProp(val kind: String, val x: Float, val y: Float, val width: Float, val height: Float)

    /** The real practice courtyard keeps its middle free for dodging and routes. */
    fun practiceProps(centerX: Float, centerY: Float): List<PracticeProp> = listOf(
        PracticeProp("CRYPT", centerX - 440f, centerY - 290f, 180f, 120f),
        PracticeProp("RUINS", centerX + 260f, centerY - 300f, 170f, 110f),
        PracticeProp("DEAD_TREE_LANTERN", centerX - 440f, centerY + 330f, 150f, 110f),
        PracticeProp("ANGEL_STATUE", centerX + 290f, centerY + 340f, 140f, 110f),
        PracticeProp("DEAD_LAKE_1", centerX - 450f, centerY + 60f, 140f, 100f),
        PracticeProp("DEATH_STATUE", centerX + 300f, centerY + 60f, 130f, 100f),
    )

    fun objectGeometry(kind: String, x: Float, y: Float, width: Float, height: Float): SurvivorObjectGeometry {
        val w = width.coerceAtLeast(1f)
        val h = height.coerceAtLeast(1f)
        val water = kind.startsWith("DEAD_LAKE_")
        val widthScale = when (kind) {
            "DEAD_TREE_LANTERN" -> 1.5f
            "RUINS" -> 1.4f
            "DEATH_STATUE", "ANGEL_STATUE" -> 1.25f
            else -> 1.35f
        }
        val heightScale = when (kind) {
            "DEAD_TREE_LANTERN" -> 2.4f
            "DEATH_STATUE", "ANGEL_STATUE" -> 2.2f
            "STAKE" -> 1.15f
            "RUINS" -> 1.8f
            else -> if (water) 1.2f else 2f
        }
        // New atlas cells are square; use the same square in drawing and physics.
        val visualW = maxOf(w * widthScale, h * heightScale)
        val visualH = visualW
        val left = x + w * .5f - visualW * .5f
        val top = y + h - visualH
        return SurvivorObjectGeometry(
            left, top, visualW, visualH,
            centerX = left + visualW * .5f,
            centerY = top + visualH * if (water) .70f else .85f,
            radiusX = visualW * if (water) .33f else if (kind == "DEAD_TREE_LANTERN") .22f else .30f,
            radiusY = visualH * if (water) .17f else .085f,
            water = water,
        )
    }
}
