package com.example.activitypet.engine

import org.junit.Assert.*
import org.junit.Test

class ExpeditionJournalTest {
    private fun result() = ExpeditionResult("run_1", 4, 1, ExpeditionOutcome.VICTORY,
        resources = List(11) { it + 1 }, crystals = 3, kills = 9, elapsedSeconds = 1300)

    @Test fun activeMarkerHasNoLiveCheckpointAndCannotOverwriteAnUnfinishedRun() {
        val active = ExpeditionJournalRules.start(ExpeditionStoredResult(), "run_1", 4, 1)!!
        assertNull(active.pending)
        assertEquals(active, ExpeditionResultCodec.decode(ExpeditionResultCodec.encode(active)))
        val encoded = ExpeditionResultCodec.encode(active).toString(Charsets.UTF_8)
        assertFalse(encoded.contains("seals"))
        assertFalse(encoded.contains("heroHp"))
        assertFalse(encoded.contains("abilityLevels"))
        assertNull(ExpeditionJournalRules.start(active, "run_2", 4, 1))
        assertNull(ExpeditionJournalRules.start(ExpeditionStoredResult(), "bad id", 4, 1))
        assertNull(ExpeditionJournalRules.start(ExpeditionStoredResult(), "run_1", -1, 1))
        assertNull(ExpeditionJournalRules.start(ExpeditionStoredResult(), "run_1", 4, 0))
    }

    @Test fun stageRequiresExactRunGenerationAndLevelAndSamePayloadOnRetry() {
        val active = ExpeditionJournalRules.start(ExpeditionStoredResult(), "run_1", 4, 1)!!
        assertNull(ExpeditionJournalRules.stage(active, result().copy(runId = "run_2")))
        assertNull(ExpeditionJournalRules.stage(active, result().copy(generation = 5)))
        assertNull(ExpeditionJournalRules.stage(active, result().copy(levelId = 2)))
        val pending = ExpeditionJournalRules.stage(active, result())!!
        assertEquals(pending, ExpeditionJournalRules.stage(pending, result()))
        assertNull(ExpeditionJournalRules.stage(pending, result().copy(crystals = 4)))
        assertEquals(pending, ExpeditionResultCodec.decode(ExpeditionResultCodec.encode(pending)))
    }

    @Test fun clearingAnotherRunCannotErasePendingDeliveryAndTheDeliveredRunCanStartFresh() {
        val active = ExpeditionJournalRules.start(ExpeditionStoredResult(), "run_1", 4, 1)!!
        val pending = ExpeditionJournalRules.stage(active, result())!!
        assertNull(ExpeditionJournalRules.clear(pending, "run_2"))
        val cleared = ExpeditionJournalRules.clear(pending, "run_1")!!
        assertNull(cleared.activeRunId)
        assertNull(cleared.pending)
        val next = ExpeditionJournalRules.start(cleared, "run_2", 5, 2)!!
        assertEquals(5L, next.generation)
        assertEquals(2, next.levelId)
        assertNull(ExpeditionJournalRules.stage(next, result()))
    }

    @Test fun codecRejectsCorruptionUnknownSchemaAndInvalidOrWronglyScopedRewards() {
        val active = ExpeditionJournalRules.start(ExpeditionStoredResult(), "run_1", 4, 1)!!
        val pending = ExpeditionJournalRules.stage(active, result())!!
        val json = ExpeditionResultCodec.encode(pending).toString(Charsets.UTF_8)
        reject(json.replace("\"schemaVersion\":1", "\"schemaVersion\":2").toByteArray())
        reject(json.replaceFirst("{", "{\"future\":true,").toByteArray())
        reject(json.replaceFirst("\"generation\":4", "\"generation\":5").toByteArray())
        reject(json.replace("\"crystals\":3", "\"crystals\":-3").toByteArray())
        reject(byteArrayOf(0xc3.toByte(), 0x28))
        reject(ByteArray(ExpeditionResultCodec.MAX_BYTES + 1))
        reject(byteArrayOf())
        assertFalse(pending.copy(pending = result().copy(resources = listOf(1))).valid())
        assertFalse(pending.copy(pending = result().copy(outcome = ExpeditionOutcome.DEATH)).valid())
    }

    private fun reject(bytes: ByteArray) {
        assertThrows(Exception::class.java) { ExpeditionResultCodec.decode(bytes) }
    }
}
