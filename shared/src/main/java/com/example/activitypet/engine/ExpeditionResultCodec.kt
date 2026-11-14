package com.example.activitypet.engine

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** An active marker is not a checkpoint: no actors, HP, seals, abilities or world position are saved. */
@Serializable
data class ExpeditionStoredResult(
    val schemaVersion: Int = 1,
    val activeRunId: String? = null,
    val generation: Long = 0,
    val levelId: Int = 1,
    val pending: ExpeditionResult? = null,
) {
    fun valid(): Boolean = schemaVersion == 1 && generation >= 0 && levelId in 1..ExpeditionRules.levels.size &&
        (activeRunId == null || activeRunId.matches(Regex("[A-Za-z0-9_-]{1,100}"))) &&
        (pending == null || pending.valid() && pending.runId == activeRunId &&
            pending.generation == generation && pending.levelId == levelId)
}

object ExpeditionResultCodec {
    const val MAX_BYTES = 64 * 1024
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = false; isLenient = false }
    fun encode(value: ExpeditionStoredResult): ByteArray {
        require(value.valid()) { "Invalid expedition result journal" }
        return json.encodeToString(value).toByteArray(Charsets.UTF_8).also { require(it.size <= MAX_BYTES) }
    }
    fun decode(bytes: ByteArray): ExpeditionStoredResult {
        require(bytes.size in 1..MAX_BYTES) { "Invalid expedition journal size" }
        val text = Charsets.UTF_8.newDecoder()
            .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
            .decode(java.nio.ByteBuffer.wrap(bytes)).toString()
        return json.decodeFromString<ExpeditionStoredResult>(text).also { require(it.valid()) }
    }
}

/** Immutable journal transitions, shared by the AtomicFile adapter and JVM verification.
 * A marker cannot replace an unfinished attempt; a staged result cannot change on retry.
 */
object ExpeditionJournalRules {
    private fun validId(id: String) = id.matches(Regex("[A-Za-z0-9_-]{1,100}"))

    fun start(current: ExpeditionStoredResult, runId: String, generation: Long,
        levelId: Int): ExpeditionStoredResult? {
        if (!current.valid() || current.activeRunId != null || current.pending != null ||
            !validId(runId) || generation < 0 || levelId !in 1..ExpeditionRules.levels.size) return null
        return ExpeditionStoredResult(activeRunId = runId, generation = generation, levelId = levelId)
    }

    fun stage(current: ExpeditionStoredResult, result: ExpeditionResult): ExpeditionStoredResult? {
        if (!current.valid() || !result.valid() || current.activeRunId != result.runId ||
            current.generation != result.generation || current.levelId != result.levelId) return null
        if (current.pending != null && current.pending != result) return null
        return current.copy(pending = result)
    }

    fun clear(current: ExpeditionStoredResult, runId: String): ExpeditionStoredResult? {
        if (!current.valid() || !validId(runId) ||
            current.activeRunId != null && current.activeRunId != runId) return null
        return current.copy(activeRunId = null, pending = null)
    }
}
