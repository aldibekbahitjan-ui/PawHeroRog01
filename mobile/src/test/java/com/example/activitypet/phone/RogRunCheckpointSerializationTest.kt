package com.example.activitypet.phone

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

/** Persisted play-state contract; Android IO itself is covered by the native restart smoke. */
class RogRunCheckpointSerializationTest {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = false }
    private val boosts = DailyBoosts.fromScores(83, 70, 91, 62)
    private val board = "v15:" + List(57) { if (it in setOf(0, 27)) "CAMP" else "NORMAL" }.joinToString("|")
    private val enemy = EnemyState(3, "Терновый разбойник", "⚔", EncounterRank.NORMAL, RogSpriteKind.GOBLIN, 22, 44, 5)
    private val base = RogRunCheckpoint(
        mapLabel = "Древний замок", boosts = boosts, phase = "BOARD", currentCell = 18,
        rollCount = 3, lastRoll = 9, lastDieOne = 3, lastDieTwo = 6,
        boardLayoutCode = board, ownedSkills = listOf(OwnedSkill("keen_eye", 2)),
        startChoices = listOf("keen_eye", "fox_agility"), runId = "saved-run-1", encounterIndex = 2,
    )

    @Test fun interruptedResolvedCombatKeepsExactOutcomeAndPresentation() {
        val sourceEvents = listOf(
            CombatVisualEvent(CombatVisualActor.HERO, action = RogSpriteAction.ATTACK),
            CombatVisualEvent(CombatVisualActor.ENEMY, 3, RogSpriteAction.HIT, 8, "Огненная волна"),
            CombatVisualEvent(CombatVisualActor.ENEMY, 3, RogSpriteAction.HIT, 4, "Пламя"),
        )
        val pending = CombatState(85, 100, 4, 37, listOf(enemy.copy(hp = 10)), serial = 9, visualEvents = sourceEvents)
        val active = compactCombatTimeline(sourceEvents).first()
        val original = base.copy(
            phase = "COMBAT", combatState = pending.copy(enemies = listOf(enemy), visualEvents = emptyList()),
            pendingResolvedTurn = pending, pendingEventIndex = 0, pendingEventStarted = true,
            activeCombatEvent = active, activeCombatEventToken = 13, activeCombatEventElapsedMs = 127,
            combatPaused = true, activeSeconds = 162, progressGeneration = 42L,
        )
        assertTrue(validRogCatalogCheckpoint(original))
        val restored = json.decodeFromString<RogRunCheckpoint>(json.encodeToString(original))
        assertEquals(original, restored)
        assertEquals(10, restored.pendingResolvedTurn!!.enemies.single().hp)
        assertEquals(22, restored.combatState!!.enemies.single().hp)
        assertEquals(RogSpriteAction.CAST, restored.activeCombatEvent!!.action)
        assertEquals(127L, restored.activeCombatEventElapsedMs)
        assertEquals(board, restored.boardLayoutCode)
        assertEquals(42L, restored.progressGeneration)
        assertTrue(validRogCatalogCheckpoint(restored))
    }

    @Test fun pendingSeedAndCompletionReceiptFlagsSurviveRoundTrip() {
        val victory = base.copy(phase = "VICTORY", victorySeedDropped = true, victoryXp = 26, victoryGold = 123)
        val restored = json.decodeFromString<RogRunCheckpoint>(json.encodeToString(victory))
        assertEquals(true, restored.victorySeedDropped)
        assertEquals("${victory.runId}:encounter:${victory.encounterIndex}", "${restored.runId}:encounter:${restored.encounterIndex}")
        assertEquals(victory, restored)
        val completed = restored.copy(phase = "RUN_COMPLETE", villageRewardGranted = true, rollCount = 40)
        assertTrue(validRogCatalogCheckpoint(completed))
        assertTrue(json.decodeFromString<RogRunCheckpoint>(json.encodeToString(completed)).villageRewardGranted)
    }

    @Test fun inconsistentOrMissingBattleCannotBeRestoredOverAnEmptyBuild() {
        assertFalse(validRogCatalogCheckpoint(base.copy(phase = "COMBAT")))
        val event = CombatVisualEvent(CombatVisualActor.HERO, action = RogSpriteAction.ATTACK)
        val pending = CombatState(100, 100, 0, 0, listOf(enemy), visualEvents = listOf(event))
        val valid = base.copy(phase = "COMBAT", combatState = pending, pendingResolvedTurn = pending,
            pendingEventStarted = true, activeCombatEvent = event)
        assertTrue(validRogCatalogCheckpoint(valid))
        assertFalse(validRogCatalogCheckpoint(valid.copy(activeCombatEvent = event.copy(action = RogSpriteAction.CAST))))
        assertFalse(validRogCatalogCheckpoint(valid.copy(pendingEventIndex = 1)))
        assertFalse(validRogCatalogCheckpoint(valid.copy(activeCombatEventElapsedMs = event.durationMs + 1)))
    }

    @Test fun incompatibleCatalogBoardAndSchemaAreRejected() {
        assertTrue(validRogCatalogCheckpoint(base))
        assertFalse(validRogCatalogCheckpoint(base.copy(schemaVersion = 2)))
        assertFalse(validRogCatalogCheckpoint(base.copy(ownedSkills = listOf(OwnedSkill("removed-skill", 1)))))
        assertFalse(validRogCatalogCheckpoint(base.copy(boardLayoutCode = board.replaceFirst("CAMP", "NORMAL"))))
        assertFalse(validRogCatalogCheckpoint(base.copy(mapLabel = "Dead Lake")))
        assertFalse(validRogCatalogCheckpoint(base.copy(phase = "LEVEL_UP", levelChoices = emptyList())))
        assertFalse(validRogCatalogCheckpoint(base.copy(phase = "BONUS_REWARD", pendingRewardSkillId = null)))
    }

    @Test fun corruptNumbersAndDuplicatedIdentitiesAreRejectedButEndgameIsAllowed() {
        assertFalse(base.copy(boosts = boosts.copy(damageMultiplier = Float.NaN)).structurallyValid())
        assertFalse(base.copy(hp = 101).structurallyValid())
        assertFalse(base.copy(progressGeneration = -1).structurallyValid())
        assertFalse(base.copy(ownedSkills = listOf(OwnedSkill("keen_eye"), OwnedSkill("keen_eye"))).structurallyValid())
        assertFalse(base.copy(combatState = CombatState(100, 100, 0, 0, listOf(enemy, enemy))).structurallyValid())
        assertTrue(validRogCatalogCheckpoint(base.copy(rollCount = 40, level = 35, maxHp = 320, hp = 246,
            ownedSkills = listOf(OwnedSkill("keen_eye", 5)), consecutiveBattles = 3, activeSeconds = 14_400)))
    }

    @Test fun abandonedOrOldGenerationCheckpointCannotResurrectProgress() {
        val current = base.copy(progressGeneration = 8L)
        assertTrue(current.canResumeAtGeneration(8L))
        assertFalse(current.canResumeAtGeneration(9L))
        val abandoned = json.decodeFromString<RogRunCheckpoint>(json.encodeToString(current.copy(abandoned = true)))
        assertTrue(abandoned.structurallyValid())
        assertFalse(abandoned.canResumeAtGeneration(8L))
        assertFalse(current.copy(phase = "RUN_COMPLETE", villageRewardGranted = true).canResumeAtGeneration(8L))
        assertFalse(current.copy(phase = "GAME_OVER", fallenRecorded = true).canResumeAtGeneration(8L))
        // A result waiting for its durable receipt still needs restoration/retry.
        assertTrue(current.copy(phase = "RUN_COMPLETE", villageRewardGranted = false).canResumeAtGeneration(8L))
    }

    @Test fun unknownFieldsAreNotSilentlyAcceptedByThePersistedFormat() {
        val encoded = json.encodeToString(base)
        assertThrows(kotlinx.serialization.SerializationException::class.java) {
            json.decodeFromString<RogRunCheckpoint>(encoded.dropLast(1) + ",\"futureBattleRules\":true}")
        }
    }
}
