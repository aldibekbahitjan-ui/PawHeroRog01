package com.example.activitypet.engine

import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class PresentationMotionTest {
    @Test fun `separated opponents face one another regardless of their side of the arena`() {
        for ((hero, enemy) in listOf(100f to 500f, 500f to 100f, -900f to -100f, 1500f to 2500f)) {
            val heroLeft = PresentationMotion.facingToward(hero, enemy)
            val enemyLeft = PresentationMotion.facingToward(enemy, hero)
            assertEquals(hero > enemy, heroLeft)
            assertEquals(enemy > hero, enemyLeft)
            assertNotEquals(heroLeft, enemyLeft)
        }
        assertFalse(PresentationMotion.facingToward(-Float.MAX_VALUE, Float.MAX_VALUE))
        assertTrue(PresentationMotion.facingToward(Float.MAX_VALUE, -Float.MAX_VALUE))
    }

    @Test fun `crossing a target keeps orientation through contact jitter then turns`() {
        var facing = true
        for (target in listOf(100f, 99.8f, 100.4f, 99.5f, 100.5f)) {
            facing = PresentationMotion.facingToward(100f, target, facing)
            assertTrue(facing)
        }
        facing = PresentationMotion.facingToward(100f, 100.6f, facing)
        assertFalse(facing)
        for (target in listOf(100.1f, 99.6f, 100f)) {
            facing = PresentationMotion.facingToward(100f, target, facing)
            assertFalse(facing)
        }
        assertTrue(PresentationMotion.facingToward(100f, 99.4f, facing))
    }

    @Test fun `invalid positions and invalid hysteresis cannot randomly flip the actor`() {
        for (previous in listOf(false, true)) {
            for (invalid in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
                assertEquals(previous, PresentationMotion.facingToward(invalid, 100f, previous))
                assertEquals(previous, PresentationMotion.facingToward(100f, invalid, previous))
                assertEquals(previous, PresentationMotion.facingToward(100f, 500f, previous, invalid))
            }
            assertEquals(previous, PresentationMotion.facingToward(100f, 500f, previous, -1f))
        }
    }

    @Test fun `one shot frames advance monotonically and a completed defeat holds`() {
        for (count in listOf(2, 4, 8, 12)) {
            var previous = -1
            for (step in 0..120) {
                val frame = PresentationMotion.actionFrame(step / 100f, count)
                assertTrue(frame in 0 until count)
                assertTrue(frame >= previous)
                previous = frame
            }
            assertEquals(0, PresentationMotion.actionFrame(-1f, count))
            assertEquals(count - 1, PresentationMotion.actionFrame(1f, count))
            assertEquals(count - 1, PresentationMotion.actionFrame(500f, count))
            assertEquals(count - 1, PresentationMotion.actionFrame(Float.POSITIVE_INFINITY, count))
        }
    }

    @Test fun `loop playback wraps at exact action boundaries`() {
        assertEquals(0, PresentationMotion.actionFrame(0f, holdLast = false))
        assertEquals(1, PresentationMotion.actionFrame(.125f, holdLast = false))
        assertEquals(7, PresentationMotion.actionFrame(.999f, holdLast = false))
        assertEquals(0, PresentationMotion.actionFrame(1f, holdLast = false))
        assertEquals(1, PresentationMotion.actionFrame(1.125f, holdLast = false))
        assertEquals(4, PresentationMotion.actionFrame(12.5f, holdLast = false))
    }

    @Test fun `sampling a frozen clock preserves strike and final poses`() {
        val progress = .53f
        val heldFrame = PresentationMotion.actionFrame(progress)
        val heldOffset = PresentationMotion.attackOffset(progress)
        repeat(50) {
            // Other actors may advance while this actor's clock is paused.
            PresentationMotion.actionFrame(it / 31f)
            assertEquals(heldFrame, PresentationMotion.actionFrame(progress))
            assertEquals(heldOffset, PresentationMotion.attackOffset(progress), 0f)
            assertEquals(7, PresentationMotion.actionFrame(1f))
        }
    }

    @Test fun `walk frames follow distance and repeat after a full stride`() {
        for (frame in 0..7) {
            val distance = frame * 20f + 3f
            assertEquals(frame, PresentationMotion.distanceWalkFrame(distance))
            assertEquals(frame, PresentationMotion.distanceWalkFrame(distance + 160f))
            assertEquals(frame, PresentationMotion.distanceWalkFrame(distance + 1600f))
        }
        assertEquals(0, PresentationMotion.distanceWalkFrame(0f))
        assertEquals(0, PresentationMotion.distanceWalkFrame(160f))
        assertEquals(2, PresentationMotion.distanceWalkFrame(32f, cycleDistance = 192f, frameCount = 12))
    }

    @Test fun `invalid playback data always selects an existing pose`() {
        for (count in listOf(-5, 0, 1, 8, Int.MAX_VALUE)) {
            for (value in listOf(Float.NaN, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY, -1f)) {
                val held = PresentationMotion.actionFrame(value, count)
                val looped = PresentationMotion.actionFrame(value, count, holdLast = false)
                assertTrue(held in 0 until count.coerceAtLeast(1))
                assertEquals(0, looped)
                assertEquals(0, PresentationMotion.distanceWalkFrame(value, frameCount = count))
            }
        }
        for (cycle in listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY)) {
            assertEquals(0, PresentationMotion.distanceWalkFrame(30f, cycle))
        }
    }

    @Test fun `attack has a load strike and complete settle without an end snap`() {
        assertEquals(0f, PresentationMotion.attackOffset(0f), 0f)
        assertTrue(PresentationMotion.attackOffset(.1f) < 0f)
        assertEquals(1f, PresentationMotion.attackOffset(.5f), .00001f)
        assertTrue(PresentationMotion.attackOffset(.6f) > .9f)
        assertTrue(PresentationMotion.attackOffset(.99f) < .01f)
        assertEquals(0f, PresentationMotion.attackOffset(1f), 0f)
        assertEquals(0f, PresentationMotion.attackOffset(50f), 0f)
        assertEquals(0f, PresentationMotion.attackOffset(Float.NaN), 0f)
        assertEquals(0f, PresentationMotion.attackOffset(Float.POSITIVE_INFINITY), 0f)
        for (step in 0..1000) {
            val offset = PresentationMotion.attackOffset(step / 1000f)
            assertTrue(offset.isFinite())
            assertTrue(offset >= -.10001f && offset <= 1.00001f)
        }
        for (boundary in listOf(.2f, .5f, .6f)) {
            val before = PresentationMotion.attackOffset(boundary - .00001f)
            val after = PresentationMotion.attackOffset(boundary + .00001f)
            assertTrue(abs(after - before) < .00001f)
        }
    }

    @Test fun `mirrored attack travel brings opponents together and windup moves them apart`() {
        val hero = 100f
        val enemy = 500f
        val heroSign = if (PresentationMotion.facingToward(hero, enemy)) -1f else 1f
        val enemySign = if (PresentationMotion.facingToward(enemy, hero)) -1f else 1f
        fun separation(progress: Float): Float {
            val travel = 48f * PresentationMotion.attackOffset(progress)
            return (enemy + enemySign * travel) - (hero + heroSign * travel)
        }
        assertTrue(separation(.1f) > enemy - hero)
        assertTrue(separation(.5f) < enemy - hero)
        assertEquals(enemy - hero, separation(1f), .0001f)
    }
}
