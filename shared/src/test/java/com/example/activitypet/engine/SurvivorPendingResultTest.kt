package com.example.activitypet.engine

import org.junit.Assert.*
import org.junit.Test

class SurvivorPendingResultTest {
    private fun result() = SurvivorPendingResult(
        runId = "12345678-1234-1234-1234-123456789abc", generation = 7,
        bestTimeSeconds = 90, kills = 31, crystals = 0, wave = 5,
        resources = listOf(3, 4, 5, 6, 7, 8, 9, 10, 0, 1, 2),
        ratLordDefeated = true, moonfangHunterDefeated = false,
        consumedPotionIds = listOf("minor_healing_flask", "focus_potion"),
        defeatedEchoId = "previous-hero",
        fallenHero = FallenHeroSnapshot("fallen-hero", "Эхо героя", 4, 150f, 20f, 180f, 2, 3, 1, 90),
    )

    @Test fun `completed handoff preserves every reward and previous build`() {
        val original = SurvivorStoredResult(activeRunId = result().runId, generation = 7, pending = result())
        assertEquals(original, SurvivorResultCodec.decode(SurvivorResultCodec.encode(original)))
        assertEquals(11, SurvivorResultCodec.decode(SurvivorResultCodec.encode(original)).pending!!.resources.size)
    }

    @Test fun `an interrupted active run has no inferred result`() {
        val original = SurvivorStoredResult(activeRunId = "unfinished-run", generation = 7)
        val restored = SurvivorResultCodec.decode(SurvivorResultCodec.encode(original))
        assertEquals("unfinished-run", restored.activeRunId)
        assertNull(restored.pending)
    }

    @Test fun `a pending result must belong to exactly the active run and data generation`() {
        val good = SurvivorStoredResult(activeRunId = result().runId, generation = 7, pending = result())
        assertFalse(good.copy(activeRunId = "another-run").valid())
        assertFalse(good.copy(generation = 8).valid())
        assertFalse(good.copy(activeRunId = null).valid())
    }

    @Test fun `invalid reward values and nonfinite builds cannot enter a pending record`() {
        assertFalse(result().copy(resources = listOf(1, 2)).valid())
        assertFalse(result().copy(resources = List(11) { -1 }).valid())
        assertFalse(result().copy(resources = List(11) { 7501 }).valid())
        assertFalse(result().copy(consumedPotionIds = listOf("focus_potion", "focus_potion")).valid())
        assertFalse(result().copy(consumedPotionIds = listOf("invented-potion")).valid())
        assertFalse(result().copy(fallenHero = result().fallenHero.copy(damage = Float.NaN)).valid())
        assertFalse(result().copy(kills = -1).valid())
    }

    @Test fun `oversized corrupt and future files fail closed`() {
        assertThrows(IllegalArgumentException::class.java) { SurvivorResultCodec.decode(ByteArray(SurvivorResultCodec.MAX_BYTES + 1)) }
        assertThrows(Exception::class.java) { SurvivorResultCodec.decode("not-json".toByteArray()) }
        assertThrows(IllegalArgumentException::class.java) { SurvivorResultCodec.decode("{\"schemaVersion\":2}".toByteArray()) }
        assertThrows(Exception::class.java) { SurvivorResultCodec.decode("{\"unexpected\":true}".toByteArray()) }
    }
}
