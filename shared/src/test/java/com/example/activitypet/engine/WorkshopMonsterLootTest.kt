package com.example.activitypet.engine

import org.junit.Assert.*
import org.junit.Test

class WorkshopMonsterLootTest {
    @Test fun noCreatureOrUnknownCreatureProducesNoLoot() {
        assertTrue(WorkshopMonsterLoot.forEnemies(emptyList(), rare = true).isEmpty())
        assertTrue(WorkshopMonsterLoot.forEnemies(listOf("menu", "forest"), rare = true).isEmpty())
    }

    @Test fun aGroupCreditsEveryDefeatedCreatureIncludingRepeatedSpecies() {
        assertEquals(mapOf("wood" to 4, "ironScrap" to 2, "slime" to 2, "stone" to 1),
            WorkshopMonsterLoot.forEnemies(listOf("GOBLIN", "SLIME", "GOBLIN"), rare = false))
    }

    @Test fun strongerEncountersImproveResourcesWithoutDuplicatingBossTrophies() {
        val normal = WorkshopMonsterLoot.forEnemies(listOf("WARDEN"), false)
        val rare = WorkshopMonsterLoot.forEnemies(listOf("WARDEN"), true)
        assertEquals(1, rare["wardenSeal"])
        assertTrue(rare.getValue("ironScrap") > normal.getValue("ironScrap"))
    }

    @Test fun theCreatureRosterCanSupplyEveryExistingMaterial() {
        val roster = listOf("GOBLIN", "WOLF", "SLIME", "ANT", "RAT_LORD", "ZOMBIE", "SKELETON", "BANSHI", "WARDEN", "LICH")
        val all = WorkshopMonsterLoot.forEnemies(roster, false)
        assertEquals(setOf("wood", "slime", "stone", "ironScrap", "runeDust", "spiritShard", "toxicSpores", "graveBone", "wardenSeal", "swampHeart", "lichSigil"), all.keys)
        assertTrue(all.values.all { it > 0 })
    }

    @Test fun deterministicLootIsSafeToRetryBeforeTheReceiptCommits() {
        val enemies = listOf("BANSHI", "ANT", "SKELETON")
        assertEquals(WorkshopMonsterLoot.forEnemies(enemies, true), WorkshopMonsterLoot.forEnemies(enemies, true))
    }

    @Test fun seedDropsNeedRealKillsAndRotateAllThreeCrops() {
        assertTrue(WorkshopMonsterLoot.seedCounts(0, 0).isEmpty())
        assertTrue(WorkshopMonsterLoot.seedCounts(-4, 0).isEmpty())
        assertEquals(mapOf("moonSeeds" to 1), WorkshopMonsterLoot.seedCounts(1, 0))
        assertEquals(mapOf("bloodSeeds" to 1), WorkshopMonsterLoot.seedCounts(1, 1))
        assertEquals(mapOf("frostSeeds" to 1), WorkshopMonsterLoot.seedCounts(1, 2))
        assertEquals(setOf("moonSeeds", "bloodSeeds", "frostSeeds"), WorkshopMonsterLoot.seedCounts(24, 0).keys)
    }

    @Test fun extremeImportedCountersCannotOverflowOrGenerateUnboundedSeeds() {
        val seeds = WorkshopMonsterLoot.seedCounts(Int.MAX_VALUE, Int.MAX_VALUE)
        assertEquals(12, seeds.values.sum())
        assertTrue(seeds.values.all { it in 1..4 })
    }
}
