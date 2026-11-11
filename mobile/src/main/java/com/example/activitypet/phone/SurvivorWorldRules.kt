package com.example.activitypet.phone

import kotlin.math.ceil
import kotlin.math.sqrt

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

    /** The actor's feet have a small ellipse; artwork above the base is not a wall. */
    fun blocksActor(x: Float, y: Float, bodyRadius: Float = 14f): Boolean {
        if (!x.isFinite() || !y.isFinite() || !bodyRadius.isFinite() || bodyRadius < 0f) return false
        val rx = radiusX + bodyRadius
        val ry = radiusY + bodyRadius * .6f
        if (rx <= 0f || ry <= 0f || x < centerX - rx || x > centerX + rx || y < centerY - ry || y > centerY + ry) return false
        val dx = (x - centerX) / rx
        val dy = (y - centerY) / ry
        return dx * dx + dy * dy <= 1f
    }

    /** A free endpoint does not make a dash through a thin object legal. */
    fun crossesSegment(x1: Float, y1: Float, x2: Float, y2: Float, bodyRadius: Float): Boolean {
        val rx = radiusX + bodyRadius
        val ry = radiusY + bodyRadius * .6f
        if (rx <= 0f || ry <= 0f || maxOf(x1, x2) < centerX - rx || minOf(x1, x2) > centerX + rx ||
            maxOf(y1, y2) < centerY - ry || minOf(y1, y2) > centerY + ry) return false
        val sx = (x1 - centerX) / rx
        val sy = (y1 - centerY) / ry
        val dx = (x2 - x1) / rx
        val dy = (y2 - y1) / ry
        val a = dx * dx + dy * dy
        val c = sx * sx + sy * sy - 1f
        if (c <= 0f) return true
        if (a < .0000001f) return false
        val b = 2f * (sx * dx + sy * dy)
        val discriminant = b * b - 4f * a * c
        if (discriminant < 0f) return false
        val entry = (-b - sqrt(discriminant)) / (2f * a)
        return entry in 0f..1f
    }
}

internal data class SurvivorSolidObject(val kind: String, val geometry: SurvivorObjectGeometry, val decorIndex: Int = -1)
internal data class SurvivorCollisionMove(val x: Float, val y: Float, val blockedKind: String? = null)

/** Pure, bounded movement used by walking, the ordinary dash and enemy ground movement. */
internal object SurvivorCollisionRules {
    fun blocks(kind: String): Boolean = kind != "HEALING_ALTAR"

    fun firstBlocking(
        x: Float, y: Float, bodyRadius: Float, solids: List<SurvivorSolidObject>, destroyed: Collection<Int>,
    ): SurvivorSolidObject? = solids.firstOrNull {
        blocks(it.kind) && (it.decorIndex < 0 || it.decorIndex !in destroyed) && it.geometry.blocksActor(x, y, bodyRadius)
    }

    private fun firstCrossing(
        x1: Float, y1: Float, x2: Float, y2: Float, bodyRadius: Float,
        solids: List<SurvivorSolidObject>, destroyed: Collection<Int>,
    ): SurvivorSolidObject? = solids.firstOrNull {
        blocks(it.kind) && (it.decorIndex < 0 || it.decorIndex !in destroyed) &&
            it.geometry.crossesSegment(x1, y1, x2, y2, bodyRadius)
    }

    fun move(
        fromX: Float, fromY: Float, desiredX: Float, desiredY: Float,
        worldWidth: Float, worldHeight: Float, solids: List<SurvivorSolidObject>,
        destroyed: Collection<Int> = emptyList(), bodyRadius: Float = 14f,
    ): SurvivorCollisionMove {
        if (!fromX.isFinite() || !fromY.isFinite() || !desiredX.isFinite() || !desiredY.isFinite()) return SurvivorCollisionMove(fromX, fromY)
        val maxX = (worldWidth - 40f).coerceAtLeast(40f)
        val maxY = (worldHeight - 40f).coerceAtLeast(40f)
        var x = fromX.coerceIn(40f, maxX)
        var y = fromY.coerceIn(40f, maxY)
        var blockedKind: String? = null
        // Recover from a stale/overlapping spawn without a fixed 88px search limit.
        var recoverySteps = 0
        while (recoverySteps++ < 12) {
            val overlap = firstBlocking(x, y, bodyRadius, solids, destroyed) ?: break
            blockedKind = overlap.kind
            val g = overlap.geometry
            val rx = g.radiusX + bodyRadius + .25f
            val ry = g.radiusY + bodyRadius * .6f + .25f
            val candidates = arrayOf(
                floatArrayOf(g.centerX - rx, y), floatArrayOf(g.centerX + rx, y),
                floatArrayOf(x, g.centerY - ry), floatArrayOf(x, g.centerY + ry),
            ).sortedBy { (it[0] - x) * (it[0] - x) + (it[1] - y) * (it[1] - y) }
            val clear = candidates.firstOrNull {
                it[0] in 40f..maxX && it[1] in 40f..maxY && firstBlocking(it[0], it[1], bodyRadius, solids, destroyed) == null
            }
            if (clear != null) { x = clear[0]; y = clear[1] } else break
        }
        val targetX = desiredX.coerceIn(40f, maxX)
        val targetY = desiredY.coerceIn(40f, maxY)
        val dx = targetX - x
        val dy = targetY - y
        val length = sqrt(dx * dx + dy * dy)
        if (length < .001f) return SurvivorCollisionMove(x, y, blockedKind)
        val steps = ceil(length / 8f).toInt().coerceIn(1, 4096)
        val stepX = dx / steps
        val stepY = dy / steps
        repeat(steps) {
            val nextX = x + stepX
            val nextY = y + stepY
            val hit = firstCrossing(x, y, nextX, nextY, bodyRadius, solids, destroyed)
            if (hit == null) {
                x = nextX; y = nextY
            } else {
                blockedKind = hit.kind
                // Slide only a short swept component; a full-distance tangent can tunnel too.
                val beforeX = x
                val beforeY = y
                if (kotlin.math.abs(stepX) > .0001f && firstCrossing(x, y, nextX, y, bodyRadius, solids, destroyed) == null) x = nextX
                if (kotlin.math.abs(stepY) > .0001f && firstCrossing(x, y, x, nextY, bodyRadius, solids, destroyed) == null) y = nextY
                if (x == beforeX && y == beforeY) {
                    // At a curved base both positive axis components can be blocked.
                    // Follow its tangent instead of sticking to the widening ellipse.
                    val g = hit.geometry
                    val rx = g.radiusX + bodyRadius
                    val ry = g.radiusY + bodyRadius * .6f
                    var nx = (x - g.centerX) / (rx * rx)
                    var ny = (y - g.centerY) / (ry * ry)
                    val normalLength = sqrt(nx * nx + ny * ny)
                    if (normalLength > .000001f) {
                        nx /= normalLength; ny /= normalLength
                        val inward = minOf(0f, stepX * nx + stepY * ny)
                        val tangentX = stepX - nx * inward
                        val tangentY = stepY - ny * inward
                        val tangentLength = sqrt(tangentX * tangentX + tangentY * tangentY)
                        val stepLength = sqrt(stepX * stepX + stepY * stepY)
                        if (tangentLength > .0001f && tangentX * stepX + tangentY * stepY > .00001f) {
                            val slideX = (x + tangentX / tangentLength * stepLength + nx * .05f).coerceIn(40f, maxX)
                            val slideY = (y + tangentY / tangentLength * stepLength + ny * .05f).coerceIn(40f, maxY)
                            if (firstCrossing(x, y, slideX, slideY, bodyRadius, solids, destroyed) == null) {
                                x = slideX; y = slideY
                            }
                        }
                    }
                }
            }
        }
        return SurvivorCollisionMove(x, y, blockedKind)
    }
}

internal object SurvivorWorldRules {
    val bossIds = listOf("BANSHI", "GRAVE_WARDEN", "SWAMP_MATRIARCH", "RAT_LORD", "RUNE_LICH", "MOONFANG_HUNTER")
    val propIds = listOf("CRYPT", "RUINS", "STAKE", "DEAD_TREE_LANTERN", "DEATH_STATUE", "ANGEL_STATUE", "DEAD_LAKE_1", "DEAD_LAKE_2", "DEAD_LAKE_3", "CRYSTAL_CLUSTER", "HERB_PATCH", "SUPPLY_CRATE")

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

    fun decorKind(index: Int, soul: Boolean): String = if (soul) "SOUL" else when (index % 7) {
        0 -> "CRYSTAL_CLUSTER"
        1 -> "SUPPLY_CRATE"
        else -> "HERB_PATCH"
    }

    /** Exactly the square used by the three small painted props; no second enlargement. */
    fun decorGeometry(kind: String, anchorX: Float, anchorY: Float, worldHeight: Float): SurvivorObjectGeometry {
        if (kind == "SOUL") return SurvivorObjectGeometry(anchorX - 8f, anchorY - 18f, 16f, 16f,
            anchorX, anchorY - 10f, 8f, 8f, false)
        val side = (worldHeight * .75f).coerceIn(38f, 96f)
        val left = anchorX - side * .5f
        val top = anchorY - side * .88f
        return SurvivorObjectGeometry(left, top, side, side, anchorX, top + side * .85f,
            side * .30f, side * .12f, false)
    }

    fun decorSpawnClear(geometry: SurvivorObjectGeometry, centerX: Float, centerY: Float): Boolean =
        !geometry.blocksActor(centerX, centerY, 90f) && !geometry.blocksActor(centerX, centerY - 310f, 90f)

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
