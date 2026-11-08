package com.example.activitypet.engine

import org.junit.Assert.*
import org.junit.Test

class ProgressTransactionsTest {
    private val initial = StoredProgress(state = PhoneAppState(rpgMeta = RpgMetaState(crystals = 10)), generation = 2)
    private val reward: (PhoneAppState) -> PhoneAppState = { it.copy(rpgMeta = it.rpgMeta.copy(crystals = it.rpgMeta.crystals + 7)) }

    @Test fun rewardAndReceiptAreCommittedTogetherAndReplayAfterRestartDoesNothing() {
        var disk = initial
        val first = ProgressTransactions.apply(initial, "run:abc:complete", reward) { disk = it; true }
        assertEquals(ProgressWriteResult.APPLIED, first.result)
        assertEquals(17, disk.state.rpgMeta.crystals)
        assertEquals(listOf("run:abc:complete"), disk.receipts)
        var repeatedTransform = false
        var repeatedWrite = false
        val afterRestart = ProgressTransactions.apply(disk, "run:abc:complete", { repeatedTransform = true; reward(it) }) { repeatedWrite = true; true }
        assertEquals(ProgressWriteResult.ALREADY_APPLIED, afterRestart.result)
        assertFalse(repeatedTransform)
        assertFalse(repeatedWrite)
        assertEquals(disk, afterRestart.snapshot)
    }

    @Test fun diskFailureDoesNotPublishRewardOrReceiptAndRetryCanSucceed() {
        val failed = ProgressTransactions.apply(initial, "run:one:materials", reward) { false }
        assertEquals(ProgressWriteResult.FAILED, failed.result)
        assertEquals(initial, failed.snapshot)
        val retry = ProgressTransactions.apply(failed.snapshot, "run:one:materials", reward) { true }
        assertEquals(ProgressWriteResult.APPLIED, retry.result)
        assertEquals(17, retry.snapshot.state.rpgMeta.crystals)
    }

    @Test fun rejectedReceiptCannotMutateStateOrReachDisk() {
        for (id in listOf("", "../run", "x".repeat(181))) {
            var called = false
            val result = ProgressTransactions.apply(initial, id, { called = true; reward(it) }) { called = true; true }
            assertEquals(ProgressWriteResult.FAILED, result.result)
            assertFalse(called)
            assertEquals(initial, result.snapshot)
        }
    }

    @Test fun failedTransformAndIoExceptionLeaveSnapshotUntouched() {
        val transformFailure = ProgressTransactions.apply(initial, "run:test", { error("invalid result") }) { true }
        assertEquals(ProgressWriteResult.FAILED, transformFailure.result)
        assertEquals(initial, transformFailure.snapshot)
        val ioFailure = ProgressTransactions.apply(initial, "run:test", reward) { throw java.io.IOException("full disk") }
        assertEquals(ProgressWriteResult.FAILED, ioFailure.result)
        assertEquals(initial, ioFailure.snapshot)
    }

    @Test fun separateRewardsOnSameRunRemainIndependent() {
        val materials = ProgressTransactions.apply(initial, "run:id:materials", reward) { true }
        val seed = ProgressTransactions.apply(materials.snapshot, "run:id:seed", reward) { true }
        assertEquals(24, seed.snapshot.state.rpgMeta.crystals)
        assertEquals(2, seed.snapshot.receipts.size)
        val replay = ProgressTransactions.apply(seed.snapshot, "run:id:materials", reward) { true }
        assertEquals(24, replay.snapshot.state.rpgMeta.crystals)
    }
}
