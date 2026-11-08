package com.example.activitypet.engine

/**
 * Fixed simulation steps driven by monotonic wall time. The original game's nominal
 * pace was 0.016 game seconds per 0.020 wall seconds; this preserves that pace while
 * preventing drawing/CPU stalls from changing it. Large gaps are deliberately dropped.
 */
class SurvivorStepClock {
    private var previous: Long? = null
    private var activeBefore = false
    private var remainder = 0L

    fun steps(nowNanos: Long, active: Boolean): Int {
        val old = previous
        previous = nowNanos
        if (!active || !activeBefore || old == null || nowNanos < old) {
            activeBefore = active
            remainder = 0L
            return 0
        }
        activeBefore = true
        // Subtract only after checking the sign; guard overflow for synthetic timestamps.
        val delta = (nowNanos.toDouble() - old.toDouble()).coerceIn(0.0, MAX_GAP_NANOS.toDouble()).toLong()
        remainder += delta
        val due = (remainder / WALL_STEP_NANOS).coerceAtMost(MAX_STEPS.toLong()).toInt()
        remainder -= due * WALL_STEP_NANOS
        if (remainder >= WALL_STEP_NANOS) remainder %= WALL_STEP_NANOS
        return due
    }

    companion object {
        const val GAME_DT = .016f
        const val WALL_STEP_NANOS = 20_000_000L
        const val MAX_STEPS = 5
        private const val MAX_GAP_NANOS = 250_000_000L
    }
}
