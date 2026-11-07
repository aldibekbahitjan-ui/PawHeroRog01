package com.example.activitypet.engine

import kotlin.math.floor

/** Deterministic visual math. These helpers never advance game time or change combat rules. */
object PresentationMotion {
    /**
     * True means a canonical right-facing sprite should be mirrored toward its target.
     * Keep the previous orientation inside [deadZone], so nearly coincident actors do not
     * alternate directions on successive frames. Subtract as Double to avoid Float overflow.
     */
    fun facingToward(
        actorX: Float,
        targetX: Float,
        previousFacingLeft: Boolean = false,
        deadZone: Float = .5f,
    ): Boolean {
        if (!actorX.isFinite() || !targetX.isFinite() || !deadZone.isFinite() || deadZone < 0f) {
            return previousFacingLeft
        }
        val delta = targetX.toDouble() - actorX.toDouble()
        return when {
            delta < -deadZone.toDouble() -> true
            delta > deadZone.toDouble() -> false
            else -> previousFacingLeft
        }
    }

    /**
     * Sample an action's normalized progress. A completed one-shot holds its last pose;
     * a looping action wraps. Sampling the same progress cannot advance an animation,
     * which lets callers freeze their visual clock while paused or in the background.
     */
    fun actionFrame(progress: Float, frameCount: Int = 8, holdLast: Boolean = true): Int {
        if (frameCount <= 1) return 0
        val value = if (progress.isNaN()) 0.0 else progress.toDouble()
        val phase = if (holdLast) {
            value.coerceIn(0.0, 1.0)
        } else {
            if (!value.isFinite() || value < 0.0) 0.0 else value - floor(value)
        }
        return (phase * frameCount).toInt().coerceIn(0, frameCount - 1)
    }

    /** Footfall phase follows actual nonnegative travel, never elapsed wall-clock time. */
    fun distanceWalkFrame(distance: Float, cycleDistance: Float = 160f, frameCount: Int = 8): Int {
        if (frameCount <= 1 || !distance.isFinite() || distance < 0f ||
            !cycleDistance.isFinite() || cycleDistance <= 0f) return 0
        val phase = (distance.toDouble() % cycleDistance.toDouble()) / cycleDistance.toDouble()
        return (phase * frameCount).toInt().coerceIn(0, frameCount - 1)
    }

    /**
     * Signed travel multiplier for an attack: a small backward load, forward strike,
     * brief follow-through and smooth return. Multiply by travel distance and facing
     * sign at the call site. The strike peaks at progress .5, matching pose 4 of 8.
     */
    fun attackOffset(progress: Float): Float {
        val p = if (progress.isNaN()) 0f else progress.coerceIn(0f, 1f)
        if (p <= 0f || p >= 1f) return 0f
        return when {
            p < .20f -> mix(0f, -.10f, smooth(p / .20f))
            p < .50f -> mix(-.10f, 1f, smooth((p - .20f) / .30f))
            p < .60f -> mix(1f, .94f, smooth((p - .50f) / .10f))
            else -> mix(.94f, 0f, smooth((p - .60f) / .40f))
        }
    }

    private fun smooth(value: Float): Float = value * value * (3f - 2f * value)
    private fun mix(from: Float, to: Float, amount: Float): Float = from + (to - from) * amount
}
