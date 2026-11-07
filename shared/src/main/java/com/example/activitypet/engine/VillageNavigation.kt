package com.example.activitypet.engine

import java.util.PriorityQueue
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Coordinates refer to the 1000 by 1400 village illustration, not screen pixels. */
data class VillagePoint(val x: Float, val y: Float)

/** A closed rectangle: touching a building's footprint also counts as a collision. */
data class VillageObstacle(val left: Float, val top: Float, val right: Float, val bottom: Float)

/** Small, Android-independent walking planner for the village courtyard. */
object VillageNavigation {
    const val worldWidth = 1000f
    const val worldHeight = 1400f
    const val minX = 90f
    const val maxX = 910f
    const val minY = 150f
    const val maxY = 1270f
    const val gridSize = 25f

    private const val epsilon = 0.0001f
    private val columns = ceil((maxX - minX) / gridSize).toInt() + 1
    private val rows = ceil((maxY - minY) / gridSize).toInt() + 1

    /**
     * Returns waypoints after [start], or an empty list when a safe target cannot
     * be reached. A zero-length successful route contains the target once so an
     * arrival action can still run. [start] must already be safe; it is never
     * teleported out of a building or into the world.
     *
     * Outside taps are clamped to the courtyard. A tap inside a footprint is
     * snapped to the nearest reachable free grid point. The planner checks both
     * grid edges and the exact endpoint connections against closed rectangles.
     */
    fun route(
        start: VillagePoint,
        target: VillagePoint,
        obstacles: List<VillageObstacle>,
    ): List<VillagePoint> {
        if (!start.isFinite() || !target.isFinite() || obstacles.any { !it.isValid() }) return emptyList()
        if (!isInBounds(start) || obstacles.any { it.contains(start) }) return emptyList()

        val boundedTarget = VillagePoint(target.x.coerceIn(minX, maxX), target.y.coerceIn(minY, maxY))
        val targetBlocked = obstacles.any { it.contains(boundedTarget) }
        if (!targetBlocked && segmentIsClear(start, boundedTarget, obstacles)) return listOf(boundedTarget)

        val points = List(columns * rows) { index ->
            VillagePoint(
                (minX + (index % columns) * gridSize).coerceAtMost(maxX),
                (minY + (index / columns) * gridSize).coerceAtMost(maxY),
            )
        }
        val free = BooleanArray(points.size) { index -> obstacles.none { it.contains(points[index]) } }

        fun nearestNode(origin: VillagePoint, requireConnection: Boolean): Int? =
            points.indices.asSequence()
                .filter { free[it] && (!requireConnection || segmentIsClear(origin, points[it], obstacles)) }
                .minWithOrNull(compareBy<Int> { squaredDistance(points[it], origin) }
                    .thenBy { squaredDistance(points[it], start) })

        val first = nearestNode(start, requireConnection = true) ?: return emptyList()
        val requestedLast = nearestNode(boundedTarget, requireConnection = !targetBlocked) ?: return emptyList()
        val costs = FloatArray(points.size) { Float.POSITIVE_INFINITY }
        val previous = IntArray(points.size) { -1 }
        val closed = BooleanArray(points.size)
        val open = PriorityQueue(compareBy<Frontier> { it.estimate }.thenBy { it.index })
        costs[first] = 0f
        open.add(Frontier(first, distanceBetween(points[first], points[requestedLast]), 0f))

        while (open.isNotEmpty()) {
            val current = open.remove()
            if (closed[current.index] || current.cost > costs[current.index] + epsilon) continue
            closed[current.index] = true
            if (current.index == requestedLast) break
            val column = current.index % columns
            val row = current.index / columns
            for (dy in -1..1) for (dx in -1..1) {
                if (dx == 0 && dy == 0) continue
                val nextColumn = column + dx
                val nextRow = row + dy
                if (nextColumn !in 0 until columns || nextRow !in 0 until rows) continue
                val next = nextRow * columns + nextColumn
                if (!free[next] || closed[next]) continue
                // An occupied cardinal neighbour blocks diagonal corner cutting.
                if (dx != 0 && dy != 0 &&
                    (!free[row * columns + nextColumn] || !free[nextRow * columns + column])) continue
                if (!segmentIsClear(points[current.index], points[next], obstacles)) continue
                val candidateCost = costs[current.index] + distanceBetween(points[current.index], points[next])
                if (candidateCost + epsilon < costs[next]) {
                    costs[next] = candidateCost
                    previous[next] = current.index
                    open.add(Frontier(next, candidateCost + distanceBetween(points[next], points[requestedLast]), candidateCost))
                }
            }
        }

        val last = if (costs[requestedLast].isFinite()) {
            requestedLast
        } else if (targetBlocked) {
            // A blocked tap may lie next to another disconnected region. Snap
            // within the region actually reachable from this hero instead.
            points.indices.asSequence().filter { costs[it].isFinite() }
                .minWithOrNull(compareBy<Int> { squaredDistance(points[it], boundedTarget) }
                    .thenBy { costs[it] }) ?: return emptyList()
        } else {
            return emptyList()
        }

        val reversed = mutableListOf<VillagePoint>()
        var cursor = last
        while (cursor != -1) {
            reversed.add(points[cursor])
            cursor = previous[cursor]
        }
        val result = reversed.asReversed().toMutableList()
        if (result.firstOrNull() == start) result.removeAt(0)
        val destination = if (targetBlocked) points[last] else boundedTarget
        if (result.lastOrNull() != destination) result.add(destination)
        return result
    }

    /** Moves at most [distance] world units, preserving speed on diagonal paths. */
    fun moveTowards(from: VillagePoint, to: VillagePoint, distance: Float): VillagePoint {
        if (!from.isFinite() || !to.isFinite() || !distance.isFinite() || distance <= 0f) return from
        val length = distanceBetween(from, to)
        if (length <= distance || length <= epsilon) return to
        val fraction = distance / length
        return VillagePoint(from.x + (to.x - from.x) * fraction, from.y + (to.y - from.y) * fraction)
    }

    private data class Frontier(val index: Int, val estimate: Float, val cost: Float)

    private fun VillagePoint.isFinite() = x.isFinite() && y.isFinite()

    private fun VillageObstacle.isValid() =
        left.isFinite() && top.isFinite() && right.isFinite() && bottom.isFinite() && left <= right && top <= bottom

    private fun VillageObstacle.contains(point: VillagePoint) = point.x in left..right && point.y in top..bottom

    private fun isInBounds(point: VillagePoint) = point.x in minX..maxX && point.y in minY..maxY

    private fun squaredDistance(a: VillagePoint, b: VillagePoint): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return dx * dx + dy * dy
    }

    private fun distanceBetween(a: VillagePoint, b: VillagePoint) = sqrt(squaredDistance(a, b))

    private fun segmentIsClear(a: VillagePoint, b: VillagePoint, obstacles: List<VillageObstacle>): Boolean =
        obstacles.none { segmentIntersects(a, b, it) }

    /** Slab intersection includes boundary and single-corner contact. */
    private fun segmentIntersects(a: VillagePoint, b: VillagePoint, obstacle: VillageObstacle): Boolean {
        var enter = 0.0
        var exit = 1.0
        fun intersectsAxis(origin: Double, delta: Double, low: Double, high: Double): Boolean {
            if (delta == 0.0) return origin >= low && origin <= high
            val first = (low - origin) / delta
            val second = (high - origin) / delta
            enter = max(enter, min(first, second))
            exit = min(exit, max(first, second))
            return enter <= exit
        }
        return intersectsAxis(a.x.toDouble(), (b.x - a.x).toDouble(), obstacle.left.toDouble(), obstacle.right.toDouble()) &&
            intersectsAxis(a.y.toDouble(), (b.y - a.y).toDouble(), obstacle.top.toDouble(), obstacle.bottom.toDouble())
    }
}
