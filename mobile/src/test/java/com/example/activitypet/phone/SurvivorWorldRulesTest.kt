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
}
