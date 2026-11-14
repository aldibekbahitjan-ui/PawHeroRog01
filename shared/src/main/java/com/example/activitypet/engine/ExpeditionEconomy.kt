package com.example.activitypet.engine

/** Whole-result transform used inside the existing atomic progress/receipt transaction. */
object ExpeditionEconomy {
    fun apply(state: PhoneAppState, result: ExpeditionResult): PhoneAppState {
        require(result.valid()) { "Invalid expedition result" }
        val campaign = ExpeditionRules.normalizeCampaign(state.expedition)
        require(result.levelId <= campaign.unlockedLevelId) { "Expedition level is locked" }
        if (result.runId in campaign.appliedResultIds) return state
        val nextCampaign = ExpeditionRules.applyResult(campaign, result)
        require(result.runId in nextCampaign.appliedResultIds) { "Expedition result was not accepted" }
        if (result.outcome == ExpeditionOutcome.ABANDON) return state.copy(expedition = nextCampaign)
        val current = state.rpgMeta
        fun plus(old: Int, delta: Int): Int {
            val value = old.toLong().coerceAtLeast(0) + delta.toLong()
            require(value in 0..MaterialRetentionRules.MAX_RETAINED.toLong()) { "Expedition reward inventory is full" }
            return value.toInt()
        }
        val rewarded = MaterialRetentionRules.addAll(current, result.resources).copy(
            bestTimeSeconds = maxOf(current.bestTimeSeconds, result.elapsedSeconds),
            totalRuns = plus(current.totalRuns, 1), totalKills = plus(current.totalKills, result.kills),
            crystals = plus(current.crystals, result.crystals),
            hunterScoutBuffActive = false,
        )
        return state.copy(rpgMeta = rewarded, expedition = nextCampaign)
    }
}
