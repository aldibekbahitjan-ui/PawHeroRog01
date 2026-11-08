package com.example.activitypet.engine

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Only a completed result is recoverable; this never claims to restore a live simulation. */
@Serializable
data class SurvivorPendingResult(
    val runId: String,
    val generation: Long,
    val bestTimeSeconds: Int,
    val kills: Int,
    val crystals: Int,
    val wave: Int,
    // wood, slime, stone, iron, rune, shard, spores, bone, seal, heart, sigil
    val resources: List<Int>,
    val ratLordDefeated: Boolean,
    val moonfangHunterDefeated: Boolean,
    val consumedPotionIds: List<String>,
    val defeatedEchoId: String? = null,
    val fallenHero: FallenHeroSnapshot,
) {
    fun valid(): Boolean = runId.matches(Regex("[A-Za-z0-9_-]{1,100}")) && generation >= 0 &&
        bestTimeSeconds in 0..86_400 && kills in 0..1_000_000 && crystals in 0..1_000_000 && wave in 1..10_000 &&
        resources.size == 11 && resources.all { it in 0..7_500 } && consumedPotionIds.size <= 5 &&
        consumedPotionIds.distinct().size == consumedPotionIds.size && consumedPotionIds.all { it in POTION_IDS } &&
        (defeatedEchoId == null || defeatedEchoId.length in 1..128) &&
        fallenHero == EchoRules.normalize(fallenHero) && fallenHero.id.isNotBlank() && fallenHero.name.isNotBlank()

    companion object {
        private val POTION_IDS = setOf("minor_healing_flask", "swamp_walker_elixir", "thorn_guard_draught", "hunters_brew", "focus_potion")
    }
}

@Serializable
data class SurvivorStoredResult(
    val schemaVersion: Int = 1,
    val activeRunId: String? = null,
    val generation: Long = 0,
    val pending: SurvivorPendingResult? = null,
) {
    fun valid(): Boolean = schemaVersion == 1 && generation >= 0 &&
        (activeRunId == null || activeRunId.matches(Regex("[A-Za-z0-9_-]{1,100}"))) &&
        (pending == null || pending.valid() && pending.runId == activeRunId && pending.generation == generation)
}

object SurvivorResultCodec {
    const val MAX_BYTES = 32 * 1024
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = false; isLenient = false }
    fun encode(value: SurvivorStoredResult): ByteArray {
        require(value.valid()) { "Invalid survivor result" }
        return json.encodeToString(value).toByteArray(Charsets.UTF_8).also { require(it.size <= MAX_BYTES) }
    }
    fun decode(bytes: ByteArray): SurvivorStoredResult {
        require(bytes.size <= MAX_BYTES) { "Survivor result too large" }
        return json.decodeFromString<SurvivorStoredResult>(bytes.toString(Charsets.UTF_8)).also { require(it.valid()) }
    }
}
