package com.example.activitypet.engine

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.encodeToString
import org.junit.Assert.*
import org.junit.Test

/** Verifies the real result transform and progress transaction, without an Android storage mock. */
class ExpeditionPersistenceTest {
    private fun campaign() = ExpeditionCampaignState(unlockedLevelId = 3, selectedLevelId = 3,
        completedLevelIds = listOf(1, 2), latestEcho = echo("old_echo"))

    private fun echo(id: String = "new_echo") = ExpeditionRules.normalizeEcho(ExpeditionEcho(id = id, levelId = 3,
        zoneId = 1, x = 1800f, y = 2400f, heroLevel = 8, maxHp = 240f, damage = 31f,
        abilityLevels = mapOf("blade" to 4, "fireball" to 2)))

    private fun death() = ExpeditionResult("death_3", 7, 3, ExpeditionOutcome.DEATH,
        resources = List(11) { 8000 + it }, crystals = 12, kills = 17, elapsedSeconds = 1200,
        latestEcho = echo())

    @Test fun deathKeepsEveryMaterialAndCurrentUnlockedLevelWhileReplacingOnlyTheLatestEcho() {
        val before = PhoneAppState(expedition = campaign(), rpgMeta = RpgMetaState(wood = 24,
            totalRuns = 2, totalKills = 30, crystals = 4))
        val after = ExpeditionEconomy.apply(before, death())
        assertEquals(8024, after.rpgMeta.wood)
        assertEquals(List(10) { 8001 + it }, MaterialRetentionRules.counts(after.rpgMeta).drop(1))
        assertTrue(after.rpgMeta.expeditionMaterialsProtected)
        assertEquals(3, after.rpgMeta.totalRuns)
        assertEquals(47, after.rpgMeta.totalKills)
        assertEquals(16, after.rpgMeta.crystals)
        assertEquals(3, after.expedition.unlockedLevelId)
        assertEquals(3, after.expedition.selectedLevelId)
        assertEquals(listOf(1, 2), after.expedition.completedLevelIds)
        assertEquals(echo(), after.expedition.latestEcho)
        assertEquals(1800f, after.expedition.latestEcho!!.x)
        assertEquals(2400f, after.expedition.latestEcho!!.y)
        assertEquals(listOf("death_3"), after.expedition.appliedResultIds)
        assertEquals(after, ExpeditionEconomy.apply(after, death()))
    }

    @Test fun failedDeliveryCanRetryAndNeverPublishesAReceiptWithoutTheInventory() {
        val before = StoredProgress(state = PhoneAppState(expedition = campaign()), generation = 7)
        val result = death()
        val receipt = "expedition:${result.runId}:complete"
        val failed = ProgressTransactions.apply(before, receipt, { ExpeditionEconomy.apply(it, result) }, { false })
        assertEquals(ProgressWriteResult.FAILED, failed.result)
        assertEquals(before, failed.snapshot)
        val applied = ProgressTransactions.apply(failed.snapshot, receipt, { ExpeditionEconomy.apply(it, result) }, { true })
        assertEquals(ProgressWriteResult.APPLIED, applied.result)
        assertEquals(listOf(receipt), applied.snapshot.receipts)
        assertEquals(8000, applied.snapshot.state.rpgMeta.wood)
        var duplicateTransformCalled = false
        val duplicate = ProgressTransactions.apply(applied.snapshot, receipt, {
            duplicateTransformCalled = true; ExpeditionEconomy.apply(it, result)
        }, { fail("A duplicate must not write again"); false })
        assertEquals(ProgressWriteResult.ALREADY_APPLIED, duplicate.result)
        assertFalse(duplicateTransformCalled)
        assertEquals(applied.snapshot, duplicate.snapshot)
    }

    @Test fun overflowRejectsTheWholeDeliveryWithoutTruncatingLootOrConsumingThePendingResult() {
        val result = death()
        val before = StoredProgress(state = PhoneAppState(expedition = campaign(), rpgMeta = RpgMetaState(
            expeditionMaterialsProtected = true, wood = MaterialRetentionRules.MAX_RETAINED)), generation = 7)
        val marker = ExpeditionJournalRules.start(ExpeditionStoredResult(), result.runId, 7, 3)!!
        val pending = ExpeditionJournalRules.stage(marker, result)!!
        val failed = ProgressTransactions.apply(before, "expedition:${result.runId}:complete",
            { ExpeditionEconomy.apply(it, result) }, { fail("Overflow must fail before persistence"); false })
        assertEquals(ProgressWriteResult.FAILED, failed.result)
        assertEquals(before, failed.snapshot)
        assertEquals(result, ExpeditionResultCodec.decode(ExpeditionResultCodec.encode(pending)).pending)
        assertFalse(result.runId in failed.snapshot.state.expedition.appliedResultIds)
    }

    @Test fun onlyVictoryUnlocksTheNextMapAndMatchedEchoRetiresInTheSameResult() {
        val before = PhoneAppState(expedition = campaign())
        val victory = death().copy(runId = "victory_3", outcome = ExpeditionOutcome.VICTORY,
            latestEcho = null, defeatedEchoId = "old_echo")
        val after = ExpeditionEconomy.apply(before, victory)
        assertEquals(4, after.expedition.unlockedLevelId)
        assertEquals(4, after.expedition.selectedLevelId)
        assertEquals(listOf(1, 2, 3), after.expedition.completedLevelIds)
        assertNull(after.expedition.latestEcho)
        assertEquals(8000, after.rpgMeta.wood)
        assertEquals(after, ExpeditionEconomy.apply(after, victory))
    }

    @Test fun abandonedAttemptDoesNotAwardCollectedLootOrCreateANewEcho() {
        val before = PhoneAppState(expedition = campaign(), rpgMeta = RpgMetaState(wood = 12, crystals = 5))
        val result = death().copy(runId = "abandon_3", outcome = ExpeditionOutcome.ABANDON)
        val after = ExpeditionEconomy.apply(before, result)
        assertEquals(before.rpgMeta, after.rpgMeta)
        assertEquals(before.expedition.latestEcho, after.expedition.latestEcho)
        assertEquals(before.expedition.completedLevelIds, after.expedition.completedLevelIds)
        assertEquals(3, after.expedition.unlockedLevelId)
        assertEquals(listOf("abandon_3"), after.expedition.appliedResultIds)
    }

    @Test fun realKillsGrantGardenSeedsOnceEvenAfterDeathAndRespectExistingSeedCapacity() {
        val before = PhoneAppState(expedition = campaign(), rpgMeta = RpgMetaState(totalKills = 1,
            moonSeeds = 98, bloodSeeds = 99))
        val result = death().copy(kills = 25)
        val after = ExpeditionEconomy.apply(before, result)
        assertEquals(26, after.rpgMeta.totalKills)
        assertEquals(99, after.rpgMeta.moonSeeds)
        assertEquals(99, after.rpgMeta.bloodSeeds)
        assertEquals(1, after.rpgMeta.frostSeeds)
        assertEquals(after, ExpeditionEconomy.apply(after, result))
        assertEquals(before.rpgMeta, ExpeditionEconomy.apply(before,
            result.copy(runId = "abandon_seeds", outcome = ExpeditionOutcome.ABANDON)).rpgMeta)
        val noKills = ExpeditionEconomy.apply(before, result.copy(runId = "no_kills", kills = 0)).rpgMeta
        assertEquals(before.rpgMeta.moonSeeds, noKills.moonSeeds)
        assertEquals(before.rpgMeta.bloodSeeds, noKills.bloodSeeds)
        assertEquals(before.rpgMeta.frostSeeds, noKills.frostSeeds)
    }

    @Test fun onlyExplicitCombatAchievementsUpdateBadgesAndHighestWaveNeverFalls() {
        val before = PhoneAppState(expedition = campaign(), rpgMeta = RpgMetaState(highestWave = 4))
        val untouched = ExpeditionEconomy.apply(before, death())
        assertFalse(untouched.rpgMeta.ratLordDefeated)
        assertFalse(untouched.rpgMeta.moonfangHunterDefeated)
        assertEquals(4, untouched.rpgMeta.highestWave)
        val actual = death().copy(runId = "actual_boss_kills", highestWave = 7,
            ratLordDefeated = true, moonfangHunterDefeated = true, bossDefeated = true)
        val awarded = ExpeditionEconomy.apply(before, actual)
        assertEquals(7, awarded.rpgMeta.highestWave)
        assertTrue(awarded.rpgMeta.ratLordDefeated)
        assertTrue(awarded.rpgMeta.moonfangHunterDefeated)
        assertEquals(4, awarded.expedition.unlockedLevelId)
        assertEquals(3, awarded.expedition.selectedLevelId)
        assertEquals(listOf(1, 2, 3), awarded.expedition.completedLevelIds)
        assertEquals(echo(), awarded.expedition.latestEcho)
        assertEquals(awarded, ExpeditionEconomy.apply(awarded, actual))
        assertEquals(before.rpgMeta, ExpeditionEconomy.apply(before,
            actual.copy(runId = "abandon_boss_flags", outcome = ExpeditionOutcome.ABANDON)).rpgMeta)
    }

    @Test fun protectedMaterialsSurviveRepeatedNormalizationAndRemainSpendableAtTheForge() {
        val initial = MaterialRetentionRules.withCounts(RpgMetaState(expeditionMaterialsProtected = true,
            workshopSchemaVersion = 1, forgeBuilt = true, forgeLevel = 1), List(11) { 9000 + it })
        var normalized = initial
        repeat(5) { normalized = MaterialRetentionRules.normalize(WorkshopRules.normalize(normalized)) }
        assertEquals(MaterialRetentionRules.counts(initial), MaterialRetentionRules.counts(normalized))
        val crafted = WorkshopRules.craft(normalized, "iron_sword")
        assertEquals(initial.wood - 6, crafted.wood)
        assertEquals(initial.ironScrap - 8, crafted.ironScrap)
        assertTrue(crafted.expeditionMaterialsProtected)
        assertEquals(1, WorkshopRules.level(crafted, "iron_sword"))
        assertEquals(crafted, MaterialRetentionRules.normalize(crafted))
        assertFalse(RpgMetaState().expeditionMaterialsProtected)
        assertEquals(25, MaterialRetentionRules.normalize(RpgMetaState(wood = 9000)).wood)
    }

    @Test fun backupRoundTripPreservesCampaignEchoAndProtectedInventory() {
        val state = ExpeditionEconomy.apply(PhoneAppState(expedition = campaign()), death())
        assertEquals(state, ProgressBackupCodec.decode(ProgressBackupCodec.encode(state, 42)).state)
    }

    @Test fun storedProgressRoundTripKeepsGenerationAndBothReceiptLedgersWithTheAward() {
        val result = death()
        val stored = StoredProgress(state = ExpeditionEconomy.apply(PhoneAppState(expedition = campaign()), result),
            receipts = listOf("expedition:${result.runId}:complete"), generation = result.generation)
        val json = Json { encodeDefaults = true }
        assertEquals(stored, json.decodeFromString<StoredProgress>(json.encodeToString(stored)))
        val old = json.decodeFromString<StoredProgress>("""{"state":{}}""")
        assertEquals(0L, old.generation)
        assertEquals(ExpeditionCampaignState(), old.state.expedition)
        assertFalse(old.state.rpgMeta.expeditionMaterialsProtected)
    }

    @Test fun olderBackupAndProfileDefaultsDoNotInventCampaignProgressOrProtectedCapacity() {
        val source = Json.parseToJsonElement(ProgressBackupCodec.encode(PhoneAppState(), 42).toString(Charsets.UTF_8)).jsonObject
        val state = source.getValue("state").jsonObject
        val oldMeta = JsonObject(state.getValue("rpgMeta").jsonObject.filterKeys { it != "expeditionMaterialsProtected" })
        val oldState = JsonObject(state.filterKeys { it != "expedition" } + ("rpgMeta" to oldMeta))
        val oldBackup = JsonObject(source + ("state" to oldState)).toString().toByteArray()
        val restored = ProgressBackupCodec.decode(oldBackup).state
        assertEquals(ExpeditionCampaignState(), restored.expedition)
        assertFalse(restored.rpgMeta.expeditionMaterialsProtected)
    }

    @Test fun backupRejectsMalformedNewEchoAndCampaignRatherThanSilentlyRepairingThem() {
        val state = PhoneAppState(expedition = campaign())
        assertThrows(IllegalArgumentException::class.java) {
            ProgressBackupCodec.encode(state.copy(expedition = campaign().copy(latestEcho = echo().copy(damage = -1f))), 42)
        }
        assertThrows(IllegalArgumentException::class.java) {
            ProgressBackupCodec.encode(state.copy(expedition = campaign().copy(selectedLevelId = 9)), 42)
        }
    }
}
