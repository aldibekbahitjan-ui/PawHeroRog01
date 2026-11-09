package com.example.activitypet.engine

import kotlin.math.abs
import kotlin.math.sqrt

/** A route is planned once, outside the render loop. Only true stops have a dwell. */
data class HavenResidentWaypoint(val point: VillagePoint, val dwellSeconds: Float = 0f)

data class HavenResidentPlan(
    val id: String,
    val waypoints: List<HavenResidentWaypoint>,
    val speed: Float,
    val initialPause: Float = 0f,
)

/**
 * Four cosmetic villagers at most. No gameplay RNG, wall clock or per-step collection
 * creation: the foreground scene supplies its already-paused visual delta.
 */
class HavenResidentMotion(plans: List<HavenResidentPlan>) {
    val size: Int = plans.size
    private val ids: Array<String>
    private val pathX: Array<FloatArray>
    private val pathY: Array<FloatArray>
    private val dwell: Array<FloatArray>
    private val speed: FloatArray
    private val next: IntArray
    private val px: FloatArray
    private val py: FloatArray
    private val distance: FloatArray
    private val pause: FloatArray
    private val walking: BooleanArray
    private val left: BooleanArray

    init {
        require(plans.size in 1..4 && plans.map { it.id }.distinct().size == plans.size)
        require(plans.all { plan ->
            plan.id.matches(Regex("[a-z_]{1,24}")) && plan.waypoints.size in 1..128 &&
                plan.speed.isFinite() && plan.speed in 8f..80f &&
                plan.initialPause.isFinite() && plan.initialPause in 0f..12f &&
                plan.waypoints.all { waypoint ->
                    waypoint.point.x.isFinite() && waypoint.point.x in 0f..VillageNavigation.worldWidth &&
                        waypoint.point.y.isFinite() && waypoint.point.y in 0f..VillageNavigation.worldHeight &&
                        waypoint.dwellSeconds.isFinite() && waypoint.dwellSeconds in 0f..12f
                }
        })
        ids = Array(size) { plans[it].id }
        pathX = Array(size) { index -> plans[index].waypoints.map { it.point.x }.toFloatArray() }
        pathY = Array(size) { index -> plans[index].waypoints.map { it.point.y }.toFloatArray() }
        dwell = Array(size) { index -> plans[index].waypoints.map { it.dwellSeconds }.toFloatArray() }
        speed = FloatArray(size) { plans[it].speed }
        next = IntArray(size) { if (pathX[it].size > 1) 1 else 0 }
        px = FloatArray(size) { pathX[it][0] }
        py = FloatArray(size) { pathY[it][0] }
        distance = FloatArray(size)
        pause = FloatArray(size) { plans[it].initialPause }
        walking = BooleanArray(size)
        left = BooleanArray(size) { it % 2 == 1 }
    }

    fun x(index: Int): Float = px[index]
    fun y(index: Int): Float = py[index]
    fun isMoving(index: Int): Boolean = walking[index]
    fun facesLeft(index: Int): Boolean = left[index]
    fun travelled(index: Int): Float = distance[index]
    fun walkFrame(index: Int): Int = if (walking[index]) ((distance[index] / 12f).toInt() % 8) else 0

    /** A long rendering stall cannot teleport a resident or consume an entire conversation. */
    fun advance(
        deltaSeconds: Float,
        heroX: Float,
        heroY: Float,
        active: Boolean = true,
        focusedId: String? = null,
    ) {
        if (!active || !deltaSeconds.isFinite() || deltaSeconds <= 0f || !heroX.isFinite() || !heroY.isFinite()) return
        val dt = deltaSeconds.coerceAtMost(.1f)
        for (index in 0 until size) {
            walking[index] = false
            val toHeroX = heroX - px[index]
            val toHeroY = heroY - py[index]
            if (ids[index] == focusedId || toHeroX * toHeroX + toHeroY * toHeroY < 104f * 104f) {
                if (abs(toHeroX) > 6f) left[index] = toHeroX < 0f
                continue
            }
            if (pause[index] > 0f) {
                pause[index] = (pause[index] - dt).coerceAtLeast(0f)
                continue
            }
            if (pathX[index].size == 1) continue
            var budget = speed[index] * dt
            var segments = 0
            while (budget > .0001f && segments++ < 128) {
                val target = next[index]
                val dx = pathX[index][target] - px[index]
                val dy = pathY[index][target] - py[index]
                val length = sqrt(dx * dx + dy * dy)
                val travel = minOf(length, budget)
                if (length > .0001f) {
                    val fraction = travel / length
                    px[index] += dx * fraction
                    py[index] += dy * fraction
                    distance[index] = (distance[index] + travel) % 96_000f
                    if (abs(dx) > .05f) left[index] = dx < 0f
                    walking[index] = travel > 0f
                    budget -= travel
                }
                if (length > travel + .0001f) break
                // Exact endpoints avoid drift when a short job route loops for hours.
                px[index] = pathX[index][target]
                py[index] = pathY[index][target]
                next[index] = (target + 1) % pathX[index].size
                pause[index] = dwell[index][target]
                if (pause[index] > 0f) break
            }
        }
    }
}
