package com.example.activitypet.phone

import com.example.activitypet.engine.WorkshopBonuses
import com.example.activitypet.engine.WorkshopRules
import org.junit.Assert.*
import org.junit.Test

class SurvivorWorkshopRulesTest {
    @Test fun eachGardenPotionChangesActualSimulationUnits() {
        val modifiers = WorkshopRules.potions.associate { it.id to SurvivorWorkshopModifiers.from(it.bonuses) }
        assertEquals(5, modifiers.size)
        assertTrue(modifiers.getValue("moonstep_potion").moveSpeedMultiplier > 1f)
        assertTrue(modifiers.getValue("moonstep_potion").dodgeChance > 0f)
        assertTrue(modifiers.getValue("bloodroot_tonic").attackBonus > 0f)
        assertTrue(modifiers.getValue("bloodroot_tonic").maxHpBonus > 0f)
        assertTrue(modifiers.getValue("frostguard_elixir").incomingDamageMultiplier < 1f)
        assertTrue(modifiers.getValue("hunters_brew").critChanceBonus > 0f)
        assertTrue(modifiers.getValue("focus_potion").cooldownMultiplier < 1f)
    }

    @Test fun everyNormalMonsterLeavesUsefulMaterialEvenWithoutRareRoll() {
        for (kind in listOf("SCOUT", "CASTER", "TANK", "ELITE", "CHAMPION")) {
            for (roll in listOf(0, 499, 998, 999)) {
                assertNotEquals("$kind at $roll", "no materials", survivorMonsterLoot(kind, null, "BALANCED", roll).summary())
            }
        }
    }

    @Test fun bossAndBiomeDropsCoverAllElevenExistingStoredMaterials() {
        var total = ResourceBundle()
        for (kind in listOf("SCOUT", "CASTER", "TANK", "ELITE", "CHAMPION")) {
            total += survivorMonsterLoot(kind, null, "SWAMP", 0)
            total += survivorMonsterLoot(kind, null, "DEAD_LAKE", 1)
        }
        for (boss in listOf("BANSHI", "GRAVE_WARDEN", "SWAMP_MATRIARCH", "RAT_LORD", "RUNE_LICH", "MOONFANG_HUNTER")) {
            total += survivorMonsterLoot("BOSS", boss, "BALANCED", 999)
        }
        assertTrue(listOf(total.wood,total.slime,total.stone,total.ironScrap,total.runeDust,total.spiritShard,
            total.toxicSpores,total.graveBone,total.wardenSeal,total.swampHeart,total.lichSigil).all { it > 0 })
    }

    @Test fun workshopLimitsNeverInvertDamageOrRecovery() {
        val extreme = SurvivorWorkshopModifiers.from(WorkshopBonuses(damageReductionPercent = 999, ultimateGainBonus = 999, dodgePercent = 999))
        assertTrue(extreme.incomingDamageMultiplier in .34f..1f)
        assertTrue(extreme.cooldownMultiplier in .5f..1f)
        assertTrue(extreme.dodgeChance <= .4f)
        val normal = SurvivorWorkshopModifiers.from(WorkshopBonuses())
        assertEquals(1f, normal.incomingDamageMultiplier, .0001f)
        assertEquals(1f, normal.cooldownMultiplier, .0001f)
    }
}
