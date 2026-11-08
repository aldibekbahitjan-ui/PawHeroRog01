package com.example.activitypet.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SurvivorStepClockTest {
    @Test fun `nominal pace does not depend on render polling frequency`() {
        fun count(poll: Long): Int {
            val clock = SurvivorStepClock()
            var count = clock.steps(0L, true)
            var now = poll
            while (now <= 1_000_000_000L) { count += clock.steps(now, true); now += poll }
            return count
        }
        assertEquals(50, count(4_000_000L))
        assertEquals(50, count(20_000_000L))
        assertEquals(50, count(50_000_000L))
        assertEquals(.8f, 50 * SurvivorStepClock.GAME_DT, .00001f)
    }

    @Test fun `pause and resume discard elapsed background time`() {
        val clock = SurvivorStepClock()
        clock.steps(0, true)
        assertEquals(1, clock.steps(20_000_000, true))
        assertEquals(0, clock.steps(30_000_000, false))
        assertEquals(0, clock.steps(60_000_000_000, true))
        assertEquals(1, clock.steps(60_020_000_000, true))
    }

    @Test fun `large stall has bounded catchup and cannot leave a spiral of debt`() {
        val clock = SurvivorStepClock()
        clock.steps(0, true)
        assertEquals(SurvivorStepClock.MAX_STEPS, clock.steps(10_000_000_000, true))
        assertEquals(0, clock.steps(10_000_000_000, true))
        assertEquals(1, clock.steps(10_020_000_000, true))
    }

    @Test fun `backward timestamps reset safely and fractional steps are retained`() {
        val clock = SurvivorStepClock()
        clock.steps(100_000_000, true)
        assertEquals(0, clock.steps(10_000_000, true))
        assertEquals(0, clock.steps(20_000_000, true))
        assertEquals(1, clock.steps(30_000_000, true))
        assertTrue(clock.steps(Long.MAX_VALUE, true) in 0..SurvivorStepClock.MAX_STEPS)
    }
}
