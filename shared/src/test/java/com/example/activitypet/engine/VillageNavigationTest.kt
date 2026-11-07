package com.example.activitypet.engine

import kotlin.math.ceil
import kotlin.math.sqrt
import org.junit.Assert.*
import org.junit.Test

class VillageNavigationTest {
    @Test fun `open courtyard has one exact destination without grid jitter`() {
        val target = VillagePoint(503.5f, 233.75f)
        assertEquals(listOf(target), VillageNavigation.route(VillagePoint(500f, 1030f), target, emptyList()))
        assertEquals(listOf(target), VillageNavigation.route(target, target, emptyList()))
    }

    @Test fun `hero goes around a building rather than crossing its footprint`() {
        val start = VillagePoint(500f, 1030f)
        val target = VillagePoint(500f, 250f)
        val obstacles = listOf(VillageObstacle(400f, 400f, 600f, 800f))
        val route = VillageNavigation.route(start, target, obstacles)
        assertFalse(route.isEmpty())
        assertEquals(target, route.last())
        assertTrue(route.any { it.x < 400f || it.x > 600f })
        assertSafeSegments(start, route, obstacles)
    }

    @Test fun `tap in a building snaps to safe reachable ground`() {
        val start = VillagePoint(500f, 1030f)
        val target = VillagePoint(500f, 500f)
        val obstacles = listOf(VillageObstacle(380f, 380f, 620f, 620f))
        val route = VillageNavigation.route(start, target, obstacles)
        assertFalse(route.isEmpty())
        assertNotEquals(target, route.last())
        assertTrue(length(route.last(), target) < 150f)
        assertSafeSegments(start, route, obstacles)
    }

    @Test fun `blocked target snaps on hero side when nearest free area is disconnected`() {
        val start = VillagePoint(250f, 700f)
        val target = VillagePoint(555f, 700f)
        val obstacles = listOf(VillageObstacle(440f, 150f, 560f, 1270f))
        val route = VillageNavigation.route(start, target, obstacles)
        assertFalse(route.isEmpty())
        assertTrue(route.last().x < 440f)
        assertSafeSegments(start, route, obstacles)
    }

    @Test fun `outside tap clamps to courtyard bounds including partial grid edge`() {
        val start = VillagePoint(500f, 1030f)
        for ((tap, expected) in listOf(
            VillagePoint(-100f, 2000f) to VillagePoint(90f, 1270f),
            VillagePoint(2000f, -100f) to VillagePoint(910f, 150f),
        )) {
            val route = VillageNavigation.route(start, tap, emptyList())
            assertEquals(expected, route.last())
            assertSafeSegments(start, route, emptyList())
        }
    }

    @Test fun `solid wall gives no route to a free target in another region`() {
        val wall = VillageObstacle(440f, 150f, 560f, 1270f)
        assertTrue(VillageNavigation.route(VillagePoint(250f, 700f), VillagePoint(750f, 700f), listOf(wall)).isEmpty())
    }

    @Test fun `diagonal does not cut the touching corners of two buildings`() {
        val start = VillagePoint(340f, 400f)
        val target = VillagePoint(365f, 425f)
        val obstacles = listOf(
            VillageObstacle(350f, 390f, 380f, 410f),
            VillageObstacle(330f, 410f, 350f, 440f),
        )
        val route = VillageNavigation.route(start, target, obstacles)
        assertTrue(route.size > 1)
        assertEquals(target, route.last())
        assertSafeSegments(start, route, obstacles)
    }

    @Test fun `thin obstacle near an exact off grid endpoint cannot be skipped`() {
        val start = VillagePoint(505f, 800f)
        val target = VillagePoint(505f, 495f)
        val obstacles = listOf(VillageObstacle(500f, 497f, 510f, 500f))
        val route = VillageNavigation.route(start, target, obstacles)
        assertFalse(route.isEmpty())
        assertEquals(target, route.last())
        assertSafeSegments(start, route, obstacles)
    }

    @Test fun `movement keeps distance on diagonal and does not overshoot`() {
        val start = VillagePoint(0f, 0f)
        val target = VillagePoint(3f, 4f)
        val moved = VillageNavigation.moveTowards(start, target, 2f)
        assertEquals(1.2f, moved.x, 0.0001f)
        assertEquals(1.6f, moved.y, 0.0001f)
        assertEquals(2f, length(start, moved), 0.0001f)
        assertEquals(target, VillageNavigation.moveTowards(start, target, 8f))
        assertEquals(target, VillageNavigation.moveTowards(target, target, 8f))
        assertEquals(start, VillageNavigation.moveTowards(start, target, 0f))
        assertEquals(start, VillageNavigation.moveTowards(start, target, -1f))
        assertEquals(start, VillageNavigation.moveTowards(start, target, Float.NaN))
    }

    @Test fun `invalid positions or footprint never create unsafe waypoints`() {
        val start = VillagePoint(500f, 1030f)
        assertTrue(VillageNavigation.route(VillagePoint(0f, 0f), start, emptyList()).isEmpty())
        assertTrue(VillageNavigation.route(start, VillagePoint(Float.NaN, 200f), emptyList()).isEmpty())
        assertTrue(VillageNavigation.route(start, VillagePoint(500f, 200f), listOf(VillageObstacle(490f, 1000f, 510f, 1050f))).isEmpty())
        assertTrue(VillageNavigation.route(start, VillagePoint(500f, 200f), listOf(VillageObstacle(600f, 100f, 400f, 300f))).isEmpty())
    }

    /** Check the actual travelled segments, including off-grid start and end connectors. */
    private fun assertSafeSegments(start: VillagePoint, route: List<VillagePoint>, obstacles: List<VillageObstacle>) {
        assertFalse(route.isEmpty())
        for ((a, b) in (listOf(start) + route).zipWithNext()) {
            // Subpixel samples also catch the deliberately thin endpoint obstacle.
            val samples = ceil(length(a, b) * 4f).toInt().coerceAtLeast(1)
            for (step in 0..samples) {
                val fraction = step.toFloat() / samples
                val point = VillagePoint(a.x + (b.x - a.x) * fraction, a.y + (b.y - a.y) * fraction)
                assertTrue("Outside courtyard: $point", point.x in 90f..910f && point.y in 150f..1270f)
                assertTrue("Path enters a footprint at $point", obstacles.none { point.x in it.left..it.right && point.y in it.top..it.bottom })
            }
        }
    }

    private fun length(a: VillagePoint, b: VillagePoint): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return sqrt(dx * dx + dy * dy)
    }
}
