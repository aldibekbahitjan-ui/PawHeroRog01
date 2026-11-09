package com.example.activitypet.phone

import com.example.activitypet.engine.CombatKit
import com.example.activitypet.engine.RpgMetaState
import com.example.activitypet.engine.WorkshopRules
import com.example.activitypet.engine.WorkshopRunPreparation
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.Test

/** Exercise real combat and saved bootstrap boundaries, including existing 0.11 saves. */
class RogWorkshopRulesTest {
    private val json = Json { encodeDefaults = true }
    private val bare = DailyBoosts.fromScores(0, 0, 0, 0)
    private val enemy = EnemyState(1, "Гоблин", "⚔", EncounterRank.NORMAL,
        RogSpriteKind.GOBLIN, hp = 1000, maxHp = 1000, damage = 50)
    private fun battle() = CombatState(100, 100, shield = 10, ultimate = 0, enemies = listOf(enemy))
    private fun bootstrap() = RogRunCheckpoint(mapLabel = "Древний замок", boosts = bare,
        runId = "workshop-rog-1", workshopPrepared = false,
        boardLayoutCode = "v15:" + List(57) { if (it in setOf(0, 27)) "CAMP" else "NORMAL" }.joinToString("|"),
        startChoices = listOf("keen_eye", "fox_agility"))

    @Test fun equippedProtectionChangesActualEnemyDamageBeforeShieldAbsorption() {
        val normal = resolveEnemyPhase(battle(), emptyList(), 1, bare)
        val frost = bare.withWorkshop(WorkshopRules.potionBonuses("frostguard_elixir"), CombatKit.SPIRIT_DEFAULT)
        val guarded = resolveEnemyPhase(battle(), emptyList(), 1, frost)
        assertEquals(60, normal.heroHp)
        assertEquals(66, guarded.heroHp)
        assertEquals(0, guarded.shield)
        assertEquals(34, guarded.visualEvents.single { it.actor == CombatVisualActor.HERO }.amount)
        assertEquals(battle().enemies, guarded.enemies)
    }

    @Test fun focusChargesTheRealUltimateAndMageAttacksUseCastPresentation() {
        val normal = resolveHeroTurn(battle(), emptyList(), 1, bare)
        val focus = bare.withWorkshop(WorkshopRules.potionBonuses("focus_potion"), CombatKit.MAGE_CASTER)
        val focused = resolveHeroTurn(battle(), emptyList(), 1, focus)
        assertEquals(20, normal.ultimate)
        assertEquals(24, focused.ultimate)
        assertEquals(RogSpriteAction.CAST, focused.visualEvents.first { it.actor == CombatVisualActor.HERO }.action)
        assertEquals(RogSpriteAction.ATTACK, normal.visualEvents.first { it.actor == CombatVisualActor.HERO }.action)
        assertTrue(focused.enemies.single().hp < enemy.hp)
    }

    @Test fun upgradedWeaponAndSelectedTonicIncreaseActualDamageAndCheckpointKeepsSnapshot() {
        val meta = RpgMetaState(workshopSchemaVersion = 1, forgeBuilt = true, forgeLevel = 7,
            storageBuilt = true, storageLevel = 7, ironScrap = 100, spiritShard = 100, wardenSeal = 100,
            brewedPotionIds = listOf("bloodroot_tonic"), selectedPotionId = "bloodroot_tonic")
        val made = WorkshopRules.craft(meta, "warden_breaker")
        val upgraded = WorkshopRules.upgrade(WorkshopRules.upgrade(made, "warden_breaker"), "warden_breaker")
        val started = WorkshopRules.beginRun(upgraded, "workshop-rog-1")
        val preparation = WorkshopRules.runPreparation(started, "workshop-rog-1")!!
        val boosted = bare.withWorkshop(preparation.bonuses, preparation.combatKit)
        val normal = resolveHeroTurn(battle(), emptyList(), 1, bare)
        val equipped = resolveHeroTurn(battle(), emptyList(), 1, boosted)
        // Even a normal equipped hit exceeds an unarmed critical hit.
        assertTrue(equipped.enemies.single().hp < normal.enemies.single().hp)
        assertEquals(15, boosted.attackBonus)
        assertEquals(12, boosted.maxHpBonus)
        val saved = bootstrap().copy(boosts = boosted, workshopPrepared = true, workshopPreparation = preparation,
            maxHp = 112, hp = 112)
        assertTrue(validRogCatalogCheckpoint(saved))
        val restored = json.decodeFromString<RogRunCheckpoint>(json.encodeToString(saved))
        assertEquals(saved.boosts, restored.boosts)
        assertEquals(preparation, restored.workshopPreparation)
        assertTrue(restored.workshopPrepared)
        assertEquals(started, WorkshopRules.beginRun(started, restored.runId))
        assertTrue(started.brewedPotionIds.isEmpty())
    }

    @Test fun oldCheckpointDefaultsToAlreadyPreparedWithoutClaimingCurrentInventory() {
        val original = bootstrap().copy(workshopPrepared = true)
        val oldTree = JsonObject(json.parseToJsonElement(json.encodeToString(original)).jsonObject
            .filterKeys { it != "workshopPrepared" && it != "workshopPreparation" })
        val old = json.decodeFromString<RogRunCheckpoint>(oldTree.toString())
        assertTrue(validRogCatalogCheckpoint(old))
        assertTrue(old.workshopPrepared)
        assertNull(old.workshopPreparation)
        assertEquals(bare, old.boosts)
    }

    @Test fun unpreparedBootstrapCannotResumeAsAnAlreadyAdvancedGame() {
        val initial = bootstrap()
        assertTrue(validRogCatalogCheckpoint(initial))
        assertFalse(initial.copy(rollCount = 1).structurallyValid())
        assertFalse(initial.copy(phase = "BOARD").structurallyValid())
        assertFalse(initial.copy(workshopPreparation = WorkshopRunPreparation(initial.runId)).structurallyValid())
        assertFalse(initial.copy(workshopPrepared = true,
            workshopPreparation = WorkshopRunPreparation("different-run")).structurallyValid())
    }

    @Test fun lootFeedbackReportsOnlyActualStoredDeltasIncludingCapacityLimits() {
        val before = RpgMetaState(wood = 25, ironScrap = 4)
        val after = WorkshopRules.addLoot(before, mapOf("wood" to 2, "ironScrap" to 1))
        val message = rogMaterialDeltaSummary(before, after)
        assertTrue(message.contains("Лунное железо +1"))
        assertFalse(message.contains("Лунная древесина"))
        assertEquals("Материалы уже на пределе хранилища.", rogMaterialDeltaSummary(after, after))
    }
}
