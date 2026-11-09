package com.example.activitypet.engine

import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class WorkshopRulesTest {
    private fun stocked() = RpgMetaState(
        workshopSchemaVersion = 1, storageBuilt = true, storageLevel = 7,
        forgeBuilt = true, forgeLevel = 7, alchemyBuilt = true, alchemyLevel = 7,
        wood = 100, slime = 100, stone = 100, ironScrap = 100, runeDust = 100,
        spiritShard = 100, toxicSpores = 100, graveBone = 100, wardenSeal = 100,
        swampHeart = 100, lichSigil = 100, moonHerb = 100, bloodHerb = 100, frostHerb = 100,
    )

    @Test fun bothClassesHaveTwoWeaponsAndTwoArmoursAndEveryRecipeIsReachable() {
        assertEquals(8, WorkshopRules.gear.size)
        for (heroClass in WorkshopClass.entries) for (slot in WorkshopSlot.entries) {
            assertEquals(2, WorkshopRules.gear.count { it.heroClass == heroClass && it.slot == slot })
        }
        assertEquals(5, WorkshopRules.potions.size)
        assertEquals(11, WorkshopRules.materials.size)
        assertEquals(11, WorkshopRules.materials.map { it.id }.distinct().size)
        assertTrue(WorkshopRules.gear.all { WorkshopRules.canAfford(stocked(), it.recipe) })
        assertTrue(WorkshopRules.potions.all { potion ->
            potion.recipe.keys.all { it in setOf("moonHerb", "bloodHerb", "frostHerb") } &&
                WorkshopRules.canBrew(stocked(), potion.id)
        })
    }

    @Test fun craftingPaysExactlyOnceAndAutoEquipsAnEmptySlot() {
        val before = stocked()
        val after = WorkshopRules.craft(before, "iron_sword")
        assertEquals(before.wood - 6, after.wood)
        assertEquals(before.ironScrap - 8, after.ironScrap)
        assertEquals(before.stone, after.stone)
        assertEquals(1, WorkshopRules.level(after, "iron_sword"))
        assertEquals(listOf("iron_sword"), after.equippedForgeItemIds)
        assertEquals(after, WorkshopRules.craft(after, "iron_sword"))
    }

    @Test fun spendingLastDiscoveryMaterialDoesNotRelockBuiltWorkshops() {
        assertFalse(WorkshopRules.forgeUnlocked(RpgMetaState()))
        assertFalse(WorkshopRules.alchemyUnlocked(RpgMetaState()))
        assertTrue(WorkshopRules.forgeUnlocked(RpgMetaState(graveBone = 1)))
        assertTrue(WorkshopRules.alchemyUnlocked(RpgMetaState(toxicSpores = 1)))
        val before = stocked().copy(graveBone = 4, toxicSpores = 4)
        val plated = WorkshopRules.craft(before, "guardian_plate")
        assertEquals(0, plated.graveBone)
        assertTrue(WorkshopRules.forgeUnlocked(plated))
        val robed = WorkshopRules.craft(plated, "astral_robe")
        assertEquals(0, robed.toxicSpores)
        assertTrue(WorkshopRules.alchemyUnlocked(robed))
    }

    @Test fun deniedCraftNeverPaysARecipePartially() {
        val noIron = stocked().copy(ironScrap = 7)
        assertFalse(WorkshopRules.canCraft(noIron, "iron_sword"))
        assertEquals(noIron, WorkshopRules.craft(noIron, "iron_sword"))
        val noForge = stocked().copy(forgeBuilt = false)
        assertEquals(noForge, WorkshopRules.craft(noForge, "iron_sword"))
        val locked = stocked().copy(forgeLevel = 1)
        assertFalse(WorkshopRules.canCraft(locked, "warden_breaker"))
        assertEquals(locked, WorkshopRules.craft(locked, "warden_breaker"))
        assertEquals(stocked(), WorkshopRules.craft(stocked(), "unknown"))
    }

    @Test fun upgradesImproveActualBonusesAndStopAtThreeWithoutExtraCost() {
        val first = WorkshopRules.craft(stocked(), "iron_sword")
        val second = WorkshopRules.upgrade(first, "iron_sword")
        assertEquals(first.wood - 12, second.wood)
        assertEquals(first.ironScrap - 16, second.ironScrap)
        assertEquals(2, WorkshopRules.level(second, "iron_sword"))
        assertEquals(4, WorkshopRules.equipmentBonuses(second).attackBonus)
        val third = WorkshopRules.upgrade(second, "iron_sword")
        assertEquals(3, WorkshopRules.level(third, "iron_sword"))
        assertEquals(6, WorkshopRules.equipmentBonuses(third).attackBonus)
        assertFalse(WorkshopRules.canUpgrade(third, "iron_sword"))
        assertEquals(third, WorkshopRules.upgrade(third, "iron_sword"))
    }

    @Test fun upgradeRequiresOwnershipAndEveryIngredient() {
        assertEquals(stocked(), WorkshopRules.upgrade(stocked(), "iron_sword"))
        val first = WorkshopRules.craft(stocked(), "iron_sword").copy(wood = 11)
        assertFalse(WorkshopRules.canUpgrade(first, "iron_sword"))
        assertEquals(first, WorkshopRules.upgrade(first, "iron_sword"))
    }

    @Test fun classLoadoutsKeepSeparateSlotsAndNeverStackTwoWeapons() {
        var state = stocked()
        for (id in listOf("iron_sword", "warden_breaker", "scout_armor", "ember_staff", "astral_robe")) state = WorkshopRules.craft(state, id)
        assertTrue("iron_sword" in state.equippedForgeItemIds)
        assertFalse("warden_breaker" in state.equippedForgeItemIds)
        state = WorkshopRules.equip(state, "warden_breaker")
        assertFalse("iron_sword" in state.equippedForgeItemIds)
        assertTrue("warden_breaker" in state.equippedForgeItemIds)
        assertEquals(4, state.equippedForgeItemIds.size)
        assertEquals(4, WorkshopRules.equipmentBonuses(state).attackBonus)
        assertEquals(10, WorkshopRules.equipmentBonuses(state).maxHpBonus)
        val mage = state.copy(activeCombatKit = CombatKit.MAGE_CASTER)
        assertEquals(3, WorkshopRules.equipmentBonuses(mage).attackBonus)
        assertEquals(2, WorkshopRules.equipmentBonuses(mage).ultimateGainBonus)
    }

    @Test fun unequippedItemDoesNotReappearOnNormalizationOrGrantBonuses() {
        val made = WorkshopRules.craft(stocked(), "iron_sword")
        val removed = WorkshopRules.equip(made, "iron_sword")
        assertTrue(removed.equippedForgeItemIds.isEmpty())
        assertEquals(removed, WorkshopRules.normalize(removed))
        assertEquals(WorkshopBonuses(), WorkshopRules.equipmentBonuses(removed))
        assertEquals(stocked(), WorkshopRules.equip(stocked(), "iron_sword"))
    }

    @Test fun oldSaveMigratesOwnedGearOnceAndKeepsUnrelatedLegacyItems() {
        val old = Json.decodeFromString<RpgMetaState>("""{"wood":17,"craftedForgeItemIds":["iron_sword","warden_breaker","boss_hunter_charm"]}""")
        val migrated = WorkshopRules.normalize(old)
        assertEquals(1, migrated.workshopSchemaVersion)
        assertEquals(17, migrated.wood)
        assertTrue("boss_hunter_charm" in migrated.craftedForgeItemIds)
        assertEquals(listOf("warden_breaker"), migrated.equippedForgeItemIds)
        assertEquals(1, WorkshopRules.level(migrated, "iron_sword"))
        assertEquals(migrated, WorkshopRules.normalize(migrated))
    }

    @Test fun everyNewPotionUsesHerbsAndBrewingDoesNotConsumeOtherPotions() {
        for (potion in WorkshopRules.potions) {
            val before = stocked().copy(brewedPotionIds = listOf("bloodroot_tonic"))
            val after = WorkshopRules.brew(before, potion.id)
            assertEquals(2, after.brewedPotionIds.size)
            assertEquals(potion.id, after.brewedPotionIds.last())
            for ((ingredient, amount) in potion.recipe) {
                assertEquals(WorkshopRules.count(before, ingredient) - amount, WorkshopRules.count(after, ingredient))
            }
            assertEquals(before.ironScrap, after.ironScrap)
            assertTrue(after.selectedPotionId.isEmpty())
        }
    }

    @Test fun noHerbsNoAlchemyAndFullPotionBagDoNotSpendAnything() {
        val noHerb = stocked().copy(moonHerb = 1)
        assertEquals(noHerb, WorkshopRules.brew(noHerb, "moonstep_potion"))
        val closed = stocked().copy(alchemyBuilt = false)
        assertEquals(closed, WorkshopRules.brew(closed, "moonstep_potion"))
        val full = stocked().copy(brewedPotionIds = List(WorkshopRules.MAX_POTIONS) { "moonstep_potion" })
        assertFalse(WorkshopRules.canBrew(full, "moonstep_potion"))
        assertEquals(full, WorkshopRules.brew(full, "moonstep_potion"))
    }

    @Test fun legacyPotionMigrationPreservesAllCountsAtEverySchemaVersion() {
        val old = stocked().copy(brewedPotionIds = listOf("minor_healing_flask", "minor_healing_flask", "swamp_walker_elixir", "thorn_guard_draught", "focus_potion"))
        val migrated = WorkshopRules.normalize(old)
        assertEquals(listOf("bloodroot_tonic", "bloodroot_tonic", "moonstep_potion", "frostguard_elixir", "focus_potion"), migrated.brewedPotionIds)
        assertEquals(migrated, WorkshopRules.normalize(migrated))
        assertTrue(migrated.selectedPotionId.isEmpty())
    }

    @Test fun explicitSelectionCanBeClearedAndCannotSelectUnownedPotion() {
        val before = stocked().copy(brewedPotionIds = listOf("bloodroot_tonic"))
        assertEquals(before, WorkshopRules.preparePotion(before, "focus_potion"))
        val selected = WorkshopRules.preparePotion(before, "bloodroot_tonic")
        assertEquals("bloodroot_tonic", selected.selectedPotionId)
        assertEquals(before, WorkshopRules.preparePotion(selected, "bloodroot_tonic"))
        assertEquals(before, WorkshopRules.preparePotion(selected, ""))
    }

    @Test fun startingRunConsumesOnlyOneSelectedBottleAndRetriesUseImmutableSnapshot() {
        val before = WorkshopRules.preparePotion(WorkshopRules.craft(stocked(), "iron_sword")
            .copy(brewedPotionIds = listOf("bloodroot_tonic", "bloodroot_tonic", "focus_potion")), "bloodroot_tonic")
        val started = WorkshopRules.beginRun(before, "rog:run-1")
        assertEquals(listOf("bloodroot_tonic", "focus_potion"), started.brewedPotionIds)
        assertTrue(started.selectedPotionId.isEmpty())
        val prepared = WorkshopRules.runPreparation(started, "rog:run-1")!!
        assertEquals("bloodroot_tonic", prepared.potionId)
        assertEquals(listOf("iron_sword"), prepared.gearIds)
        assertEquals(5, prepared.bonuses.attackBonus)
        val altered = WorkshopRules.upgrade(started, "iron_sword").copy(activeCombatKit = CombatKit.MAGE_CASTER)
        val retry = WorkshopRules.beginRun(altered, "rog:run-1")
        assertEquals(altered.brewedPotionIds, retry.brewedPotionIds)
        assertEquals(prepared, WorkshopRules.runPreparation(retry, "rog:run-1"))
        assertEquals(CombatKit.SPIRIT_DEFAULT, prepared.combatKit)
    }

    @Test fun unselectedStockIsNeverActivatedOrSpentAndInvalidRunHasNoSideEffects() {
        val before = stocked().copy(brewedPotionIds = listOf("focus_potion", "bloodroot_tonic"))
        val started = WorkshopRules.beginRun(before, "survivor-1")
        assertEquals(before.brewedPotionIds, started.brewedPotionIds)
        assertEquals("", WorkshopRules.runPreparation(started, "survivor-1")!!.potionId)
        assertEquals(WorkshopBonuses(), WorkshopRules.runPreparation(started, "survivor-1")!!.bonuses)
        assertEquals(before, WorkshopRules.beginRun(before, "../broken"))
        assertNull(WorkshopRules.startRun(before, ""))
    }

    @Test fun runReceiptsAreBoundedAndEachNewRunRequiresNewSelection() {
        var state = stocked().copy(brewedPotionIds = List(40) { "bloodroot_tonic" })
        state = WorkshopRules.preparePotion(state, "bloodroot_tonic")
        repeat(40) { state = WorkshopRules.beginRun(state, "run-$it") }
        assertEquals(39, state.brewedPotionIds.size)
        assertEquals(WorkshopRules.MAX_RUN_PREPARATIONS, state.workshopRunPreparations.size)
        assertTrue(state.workshopRunPreparations.all { it.potionId.isEmpty() })
    }

    @Test fun lootIsPositiveBoundedAndUnknownOrNegativeResourcesCannotMintOrSpend() {
        val before = RpgMetaState(wood = 24, ironScrap = 24, moonSeeds = 98)
        val after = WorkshopRules.addLoot(before, mapOf("wood" to Int.MAX_VALUE, "ironScrap" to -30, "moonSeeds" to 5, "fake" to 100))
        assertEquals(25, after.wood)
        assertEquals(24, after.ironScrap)
        assertEquals(99, after.moonSeeds)
        assertFalse(WorkshopRules.canAfford(stocked(), mapOf("wood" to -1)))
        assertFalse(WorkshopRules.canAfford(stocked(), mapOf("fake" to 1)))
        assertFalse(WorkshopRules.canAfford(stocked(), emptyMap()))
    }

    @Test fun portableBackupKeepsEquipmentStockAndSelectionButExcludesActiveRunReceipts() {
        var meta = WorkshopRules.craft(stocked(), "ember_staff").copy(activeCombatKit = CombatKit.MAGE_CASTER)
        meta = WorkshopRules.beginRun(meta, "run-1")
        meta = WorkshopRules.preparePotion(WorkshopRules.brew(meta, "focus_potion"), "focus_potion")
        val decoded = ProgressBackupCodec.decode(ProgressBackupCodec.encode(PhoneAppState(rpgMeta = meta), 1)).state.rpgMeta
        assertEquals(meta.forgeItemLevels, decoded.forgeItemLevels)
        assertEquals(meta.equippedForgeItemIds, decoded.equippedForgeItemIds)
        assertEquals(meta.brewedPotionIds, decoded.brewedPotionIds)
        assertEquals("focus_potion", decoded.selectedPotionId)
        assertTrue(decoded.workshopRunPreparations.isEmpty())
    }

    @Test fun importedBrokenEquipmentAndForgedPreparationAreRejected() {
        val owned = WorkshopRules.craft(stocked(), "iron_sword")
        assertThrows(IllegalArgumentException::class.java) {
            ProgressBackupCodec.validate(PhoneAppState(rpgMeta = owned.copy(forgeItemLevels = mapOf("iron_sword" to 4))))
        }
        assertThrows(IllegalArgumentException::class.java) {
            ProgressBackupCodec.validate(PhoneAppState(rpgMeta = owned.copy(equippedForgeItemIds = listOf("iron_sword", "warden_breaker"))))
        }
        assertFalse(WorkshopRules.validPreparation(WorkshopRunPreparation("run", potionId = "unknown")))
        assertFalse(WorkshopRules.validPreparation(WorkshopRunPreparation("run", bonuses = WorkshopBonuses(attackBonus = -1))))
        assertFalse(WorkshopRules.validPreparation(WorkshopRunPreparation("run", gearIds = listOf("iron_sword"), combatKit = CombatKit.MAGE_CASTER)))
        assertFalse(WorkshopRules.validPreparation(WorkshopRunPreparation("run", gearIds = listOf("iron_sword", "warden_breaker"))))
    }
}
