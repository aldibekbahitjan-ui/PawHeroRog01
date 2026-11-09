package com.example.activitypet.engine

import kotlin.math.ceil
import kotlin.math.hypot
import org.junit.Assert.*
import org.junit.Test

class MoonHavenLayoutTest {
    @Test fun `every service remains reachable from spawn and can return without touching water or buildings`() {
        assertTrue(MoonHavenLayout.isWalkable(MoonHavenLayout.spawn))
        assertEquals(10, MoonHavenLayout.places.map { it.id }.toSet().size)
        assertEquals((0..9).toSet(), MoonHavenLayout.places.map { it.tile }.toSet())
        assertRoute(MoonHavenLayout.spawn, MoonHavenLayout.plazaCenter)
        for (place in MoonHavenLayout.places) {
            assertTrue("Entrance blocked: ${place.id}", MoonHavenLayout.isWalkable(place.entrance))
            assertRoute(MoonHavenLayout.spawn, place.entrance)
            assertRoute(place.entrance, MoonHavenLayout.spawn)
        }
    }

    @Test fun `cross bank journeys really pass across the bridge rather than through the stream`() {
        val north = MoonHavenLayout.place("guild")!!.entrance
        val route = assertRoute(MoonHavenLayout.spawn, north)
        val riverMiddle = (MoonHavenLayout.riverTop + MoonHavenLayout.riverBottom) / 2f
        var crossed = false
        for ((a, b) in (listOf(MoonHavenLayout.spawn) + route).zipWithNext()) {
            if ((a.y - riverMiddle) * (b.y - riverMiddle) > 0 || a.y == b.y) continue
            val fraction = (riverMiddle - a.y) / (b.y - a.y)
            val crossingX = a.x + (b.x - a.x) * fraction
            assertTrue("Crossed water at x=$crossingX", crossingX > MoonHavenLayout.bridgeLeft && crossingX < MoonHavenLayout.bridgeRight)
            crossed = true
        }
        assertTrue("No real bank crossing", crossed)
    }

    @Test fun `water taps resolve to reachable dry ground instead of stopping the fox inside water`() {
        for (target in listOf(VillagePoint(250f, 870f), VillagePoint(780f, 870f))) {
            assertFalse(MoonHavenLayout.isWalkable(target))
            val route = VillageNavigation.route(MoonHavenLayout.spawn, target, MoonHavenLayout.obstacles)
            assertFalse(route.isEmpty())
            assertNotEquals(target, route.last())
            assertSafeSegments(MoonHavenLayout.spawn, route)
        }
        assertTrue(MoonHavenLayout.isWalkable(MoonHavenLayout.bridgeCenter))
    }

    @Test fun `residents patrol short safe paths without needing to cross the bridge`() {
        assertEquals(setOf("rabbit", "badger", "owl", "raccoon"), MoonHavenLayout.residentPatrols.map { it.id }.toSet())
        for (patrol in MoonHavenLayout.residentPatrols) {
            assertNotNull(MoonHavenLayout.place(patrol.homeId))
            assertRoute(patrol.start, patrol.end)
            assertRoute(patrol.end, patrol.start)
            assertEquals(patrol.start.y < MoonHavenLayout.riverTop, patrol.end.y < MoonHavenLayout.riverTop)
            assertTrue(hypot(patrol.end.x - patrol.start.x, patrol.end.y - patrol.start.y) in 50f..180f)
        }
    }

    @Test fun `full building sprites remain separate and clear of the stream`() {
        val bounds = MoonHavenLayout.places.map {
            it to VillageObstacle(it.x - it.height / 2, it.foot - it.height * .88f,
                it.x + it.height / 2, it.foot + it.height * .12f)
        }
        for ((index, item) in bounds.withIndex()) {
            val (place, box) = item
            assertTrue("Building over stream: ${place.id}", box.bottom < MoonHavenLayout.riverTop || box.top > MoonHavenLayout.riverBottom)
            for ((other, target) in bounds.drop(index + 1)) {
                val overlap = box.left < target.right && box.right > target.left && box.top < target.bottom && box.bottom > target.top
                assertFalse("Overlapping sprites: ${place.id}/${other.id}", overlap)
            }
        }
    }

    @Test fun `invalid old positions are rejected while a valid restored position is preserved`() {
        assertFalse(MoonHavenLayout.isWalkable(VillagePoint(Float.NaN, 900f)))
        assertFalse(MoonHavenLayout.isWalkable(VillagePoint(500f, Float.POSITIVE_INFINITY)))
        assertFalse(MoonHavenLayout.isWalkable(VillagePoint(0f, 0f)))
        assertFalse(MoonHavenLayout.isWalkable(VillagePoint(120f, 875f)))
        assertFalse(MoonHavenLayout.isWalkable(VillagePoint(230f, 700f)))
        assertTrue(MoonHavenLayout.isWalkable(VillagePoint(500f, 1030f)))
    }

    private fun assertRoute(start: VillagePoint, end: VillagePoint): List<VillagePoint> {
        val route = VillageNavigation.route(start, end, MoonHavenLayout.obstacles)
        assertFalse("No route $start -> $end", route.isEmpty())
        assertEquals(end, route.last())
        assertSafeSegments(start, route)
        return route
    }

    private fun assertSafeSegments(start: VillagePoint, route: List<VillagePoint>) {
        for ((a, b) in (listOf(start) + route).zipWithNext()) {
            val count = ceil(hypot(b.x - a.x, b.y - a.y) * 2).toInt().coerceAtLeast(1)
            for (sample in 0..count) {
                val t = sample.toFloat() / count
                val point = VillagePoint(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
                assertTrue("Unsafe actual segment at $point", MoonHavenLayout.isWalkable(point))
            }
        }
    }
}
