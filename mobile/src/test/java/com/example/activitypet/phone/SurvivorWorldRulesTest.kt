package com.example.activitypet.phone

import org.junit.Assert.*
import org.junit.Test

class SurvivorWorldRulesTest {
    @Test fun everyPracticeAndMalformedPracticeIsRewardFree() {
        assertTrue(SurvivorWorldRules.rewardsAllowed(null))
        for (id in SurvivorWorldRules.bossIds + "UNKNOWN") assertFalse(SurvivorWorldRules.rewardsAllowed(id))
        assertNull(SurvivorWorldRules.validPracticeBoss("UNKNOWN"))
        assertEquals(6, SurvivorWorldRules.bossIds.distinct().size)
    }

    @Test fun practiceShortensBossEnduranceWithoutTouchingHeroState() {
        assertEquals(260f, SurvivorWorldRules.practiceBossHp(1000f), .001f)
        assertEquals(180f, SurvivorWorldRules.practiceBossHp(100f), .001f)
    }

    @Test fun allSolidFootprintsStayInsideTheirVisibleSquareAndCanBeWalkedBehind() {
        for (kind in SurvivorWorldRules.propIds.filterNot { it.startsWith("DEAD_LAKE_") }) {
            val g = SurvivorWorldRules.objectGeometry(kind, 100f, 200f, 180f, 110f)
            assertEquals(g.width, g.height, .001f)
            assertTrue(g.contains(g.centerX, g.centerY))
            assertTrue(g.centerX - g.radiusX >= g.left)
            assertTrue(g.centerX + g.radiusX <= g.left + g.width)
            assertTrue(g.centerY - g.radiusY >= g.top)
            assertTrue(g.centerY + g.radiusY <= g.top + g.height)
            assertFalse("Tall crown of $kind must not be an invisible wall", g.contains(g.centerX, g.top + g.height * .25f))
            assertFalse(g.contains(Float.NaN, g.centerY))
        }
    }

    @Test fun waterBlocksItsVisiblePoolRatherThanTheWholeShoreRectangle() {
        for (kind in listOf("DEAD_LAKE_1", "DEAD_LAKE_2", "DEAD_LAKE_3")) {
            val g = SurvivorWorldRules.objectGeometry(kind, 0f, 0f, 180f, 110f)
            assertTrue(g.water)
            assertTrue(g.contains(g.centerX, g.centerY))
            assertFalse(g.contains(g.left + 2f, g.centerY))
            assertFalse(g.contains(g.left + g.width - 2f, g.centerY))
            assertFalse(g.contains(g.centerX, g.top + 2f))
        }
    }

    @Test fun practiceCourtyardKeepsHeroAndBossSpawnClear() {
        val props = SurvivorWorldRules.practiceProps(1408f, 2112f)
        assertEquals(6, props.size)
        for (p in props) {
            val g = SurvivorWorldRules.objectGeometry(p.kind, p.x, p.y, p.width, p.height)
            assertFalse(g.contains(1408f, 2112f))
            assertFalse(g.contains(1408f, 2112f - 310f))
            assertTrue(p.kind in SurvivorWorldRules.propIds)
        }
    }

    @Test fun everyPersistentPaintedPropAndSoulHasASolidBaseButAltarDoesNot() {
        for (kind in SurvivorWorldRules.propIds + "SOUL") {
            val g = if (kind in listOf("CRYSTAL_CLUSTER", "SUPPLY_CRATE", "HERB_PATCH", "SOUL")) {
                SurvivorWorldRules.decorGeometry(kind, 500f, 500f, 70f)
            } else SurvivorWorldRules.objectGeometry(kind, 400f, 400f, 180f, 110f)
            val objects = listOf(SurvivorSolidObject(kind, g))
            assertNotNull("$kind must block the hero", SurvivorCollisionRules.firstBlocking(g.centerX, g.centerY, 14f, objects, emptyList()))
            assertNotNull("The hero's feet have width", SurvivorCollisionRules.firstBlocking(g.centerX + g.radiusX + 10f, g.centerY, 14f, objects, emptyList()))
        }
        val altar = SurvivorSolidObject("HEALING_ALTAR", shape(500f, 500f, 60f, 45f))
        val crossed = move(350f, 500f, 650f, 500f, listOf(altar))
        assertEquals(650f, crossed.x, .01f)
        assertEquals(500f, crossed.y, .01f)
        assertNull(crossed.blockedKind)
    }

    @Test fun smallPropsUseTheirExactRenderedSquareWithoutAnEnlargedInvisibleWall() {
        for (kind in listOf("CRYSTAL_CLUSTER", "SUPPLY_CRATE", "HERB_PATCH")) {
            val g = SurvivorWorldRules.decorGeometry(kind, 500f, 500f, 80f)
            assertEquals(60f, g.width, .001f)
            assertEquals(470f, g.left, .001f)
            assertEquals(447.2f, g.top, .001f)
            assertFalse(g.blocksActor(g.centerX, g.top - 20f))
            assertTrue(g.centerY - g.radiusY >= g.top)
            assertTrue(g.centerY + g.radiusY <= g.top + g.height)
        }
    }

    @Test fun dashCannotCrossAThinCrateEvenWhenItsEndpointIsFree() {
        val g = SurvivorWorldRules.decorGeometry("SUPPLY_CRATE", 500f, 500f, 20f)
        val solid = listOf(SurvivorSolidObject("SUPPLY_CRATE", g))
        for (distance in listOf(220f, 300f)) {
            val fromX = 400f
            val desiredX = fromX + distance
            assertNull(SurvivorCollisionRules.firstBlocking(desiredX, g.centerY, 14f, solid, emptyList()))
            val result = move(fromX, g.centerY, desiredX, g.centerY, solid)
            assertEquals("SUPPLY_CRATE", result.blockedKind)
            assertTrue(result.x < g.centerX - g.radiusX - 14f)
            assertTrue(result.x > fromX)
            assertFalse(g.blocksActor(result.x, result.y))
        }
    }

    @Test fun sweepAlsoCatchesAPropBetweenTwoSubstepEndpoints() {
        val g = shape(503.7f, 500f, 1f, 2f)
        val result = SurvivorCollisionRules.move(490f, 500f, 530f, 500f, 1200f, 1200f,
            listOf(SurvivorSolidObject("STAKE", g)), bodyRadius = 0f)
        assertEquals("STAKE", result.blockedKind)
        assertTrue(result.x < g.centerX - g.radiusX)
    }

    @Test fun diagonalWalkingSlidesAlongTheWallWithoutCrossingIt() {
        val wall = shape(500f, 500f, 12f, 180f)
        val result = move(450f, 350f, 650f, 600f, listOf(SurvivorSolidObject("RUINS", wall)))
        assertEquals("RUINS", result.blockedKind)
        assertTrue(result.y > 590f)
        assertTrue(result.x < 500f)
        assertFalse(wall.blocksActor(result.x, result.y))
    }

    @Test fun adjacentPropsDoNotLetDiagonalSlidingTeleportThroughTheirCorner() {
        val first = shape(500f, 500f, 12f, 180f)
        val second = shape(400f, 650f, 100f, 12f)
        val result = move(450f, 550f, 650f, 750f,
            listOf(SurvivorSolidObject("RUINS", first), SurvivorSolidObject("CRYPT", second)))
        assertNotNull(result.blockedKind)
        assertTrue(result.x < 500f)
        assertTrue(result.y < 650f)
        assertFalse(first.blocksActor(result.x, result.y))
        assertFalse(second.blocksActor(result.x, result.y))
    }

    @Test fun destroyedSoulStopsBlockingImmediatelyAndLootDoesNotEnterTheField() {
        val soul = SurvivorSolidObject("SOUL", SurvivorWorldRules.decorGeometry("SOUL", 500f, 510f, 20f), decorIndex = 7)
        val before = move(350f, 500f, 650f, 500f, listOf(soul))
        assertEquals("SOUL", before.blockedKind)
        val after = SurvivorCollisionRules.move(350f, 500f, 650f, 500f, 1200f, 1200f, listOf(soul), listOf(7))
        assertNull(after.blockedKind)
        assertEquals(650f, after.x, .01f)
        val noScenery = move(350f, 500f, 650f, 500f, emptyList())
        assertEquals(650f, noScenery.x, .01f)
    }

    @Test fun overlappingLargePoolCanBeEscapedBeyondTheOldFixedSearchRadius() {
        val pool = shape(600f, 600f, 300f, 170f)
        val result = move(600f, 600f, 600f, 600f, listOf(SurvivorSolidObject("DEAD_LAKE_1", pool)))
        assertFalse(pool.blocksActor(result.x, result.y))
        assertTrue(kotlin.math.abs(result.y - 600f) > 88f)
    }

    @Test fun newlySolidDecorKeepsHeroAndPracticeBossSpawnFree() {
        assertFalse(SurvivorWorldRules.decorSpawnClear(SurvivorWorldRules.decorGeometry("SUPPLY_CRATE", 500f, 500f, 80f), 500f, 500f))
        assertFalse(SurvivorWorldRules.decorSpawnClear(SurvivorWorldRules.decorGeometry("HERB_PATCH", 500f, 190f, 80f), 500f, 500f))
        assertTrue(SurvivorWorldRules.decorSpawnClear(SurvivorWorldRules.decorGeometry("CRYSTAL_CLUSTER", 800f, 700f, 80f), 500f, 500f))
    }

    private fun shape(x: Float, y: Float, rx: Float, ry: Float) =
        SurvivorObjectGeometry(x - rx, y - ry, rx * 2f, ry * 2f, x, y, rx, ry, false)

    private fun move(x: Float, y: Float, targetX: Float, targetY: Float, solids: List<SurvivorSolidObject>) =
        SurvivorCollisionRules.move(x, y, targetX, targetY, 1200f, 1200f, solids)
}
