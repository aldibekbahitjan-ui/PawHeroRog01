package com.example.activitypet.engine

import org.junit.Assert.*
import org.junit.Test

class HavenResidentMotionTest {
    private fun plan(id: String = "rabbit", dwell: Float = 2f) = HavenResidentPlan(
        id,
        listOf(HavenResidentWaypoint(VillagePoint(200f, 200f), dwell),
            HavenResidentWaypoint(VillagePoint(300f, 200f), dwell)),
        speed = 40f,
    )

    @Test fun `a resident reaches a job exactly and idles before walking back`() {
        val motion = HavenResidentMotion(listOf(plan()))
        repeat(25) { motion.advance(.1f, 900f, 1200f) }
        assertEquals(300f, motion.x(0), .001f)
        repeat(10) { motion.advance(.1f, 900f, 1200f) }
        assertEquals(300f, motion.x(0), .001f)
        assertFalse(motion.isMoving(0))
        repeat(13) { motion.advance(.1f, 900f, 1200f) }
        assertTrue(motion.x(0) < 300f)
        assertTrue(motion.facesLeft(0))
    }

    @Test fun `frozen foreground and bad deltas preserve position and animation phase`() {
        val motion = HavenResidentMotion(listOf(plan()))
        motion.advance(.1f, 900f, 1200f)
        val x = motion.x(0); val frame = motion.walkFrame(0)
        repeat(10) { motion.advance(8f, 900f, 1200f, active = false) }
        for (dt in listOf(Float.NaN, Float.POSITIVE_INFINITY, -1f, 0f)) motion.advance(dt, 900f, 1200f)
        motion.advance(.1f, Float.NaN, 900f)
        assertEquals(x, motion.x(0), 0f)
        assertEquals(frame, motion.walkFrame(0))
    }

    @Test fun `nearby hero is greeted without consuming patrol or creating catchup`() {
        val motion = HavenResidentMotion(listOf(plan()))
        repeat(100) { motion.advance(.1f, 150f, 200f) }
        assertEquals(200f, motion.x(0), 0f)
        assertTrue(motion.facesLeft(0))
        assertFalse(motion.isMoving(0))
        motion.advance(.1f, 900f, 1200f)
        assertEquals(204f, motion.x(0), .001f)
        assertFalse(motion.facesLeft(0))
    }

    @Test fun `focused conversation pauses only the selected resident`() {
        val motion = HavenResidentMotion(listOf(plan("rabbit"), plan("badger")))
        repeat(10) { motion.advance(.1f, 900f, 1200f, focusedId = "rabbit") }
        assertEquals(200f, motion.x(0), .001f)
        assertEquals(240f, motion.x(1), .001f)
    }

    @Test fun `large render gap stays bounded and frames follow real displacement`() {
        val motion = HavenResidentMotion(listOf(plan()))
        motion.advance(60f, 900f, 1200f)
        assertEquals(204f, motion.x(0), .001f)
        repeat(2) { motion.advance(.1f, 900f, 1200f) }
        assertEquals(1, motion.walkFrame(0))
    }

    @Test fun `intermediate navigation nodes spend distance without artificial job pauses`() {
        val motion = HavenResidentMotion(listOf(HavenResidentPlan("rabbit", listOf(
            HavenResidentWaypoint(VillagePoint(200f, 200f), 1f),
            HavenResidentWaypoint(VillagePoint(201f, 200f)),
            HavenResidentWaypoint(VillagePoint(202f, 200f)),
            HavenResidentWaypoint(VillagePoint(300f, 200f), 1f),
        ), 40f)))
        motion.advance(.1f, 900f, 1200f)
        assertEquals(204f, motion.x(0), .001f)
        assertTrue(motion.isMoving(0))
    }

    @Test fun `unbounded duplicate or malformed resident definitions are rejected`() {
        for (plans in listOf(emptyList(), listOf("one", "two", "three", "four", "five").map { plan(it) }, listOf(plan(), plan()),
            listOf(plan().copy(speed = Float.NaN)),
            listOf(plan().copy(waypoints = listOf(HavenResidentWaypoint(VillagePoint(-1f, 20f))))))) {
            assertTrue(runCatching { HavenResidentMotion(plans) }.isFailure)
        }
    }
}
