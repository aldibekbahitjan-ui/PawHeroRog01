package com.example.activitypet.phone

import android.content.Context
import android.util.AtomicFile
import com.example.activitypet.engine.WorkshopRules
import com.example.activitypet.engine.WorkshopRunPreparation
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicLong

/** One bounded, versioned record: no separately restored battle or economy fragments. */
@Serializable
internal data class RogRunCheckpoint(
    val schemaVersion: Int = 1,
    val progressGeneration: Long = 0L,
    val abandoned: Boolean = false,
    val mapLabel: String,
    val boosts: DailyBoosts,
    val phase: String = "START_SKILL",
    val currentCell: Int = 0,
    val isBoardMoving: Boolean = false,
    val isTurnLocked: Boolean = false,
    val moveStepsRemaining: Int = 0,
    val rollCount: Int = 0,
    val level: Int = 1,
    val xp: Int = 0,
    val maxHp: Int = 100,
    val hp: Int = 100,
    val lastRoll: Int = 0,
    val lastDieOne: Int = 0,
    val lastDieTwo: Int = 0,
    val message: String = "",
    val gold: Int = 0,
    val consecutiveBattles: Int = 0,
    val foresightBattles: Int = 0,
    val deferredEncounterRankName: String? = null,
    val deferredEncounterCell: Int = -1,
    val completeAfterLevelUp: Boolean = false,
    val boardLayoutCode: String = "",
    val exercise: String = "SQUATS",
    val lastExerciseName: String? = null,
    val reps: Int = 0,
    val targetReps: Int = 1,
    val secondsLeft: Int = 90,
    val timerRunning: Boolean = false,
    val bonusDieRoll: Int = 0,
    val rewardRarity: String = "BASIC",
    val pendingRewardSkillId: String? = null,
    val ownedSkills: List<OwnedSkill> = emptyList(),
    val levelChoices: List<String> = emptyList(),
    val startChoices: List<String> = emptyList(),
    val mythicChoices: List<String> = emptyList(),
    val shopChoices: List<String> = emptyList(),
    val showSkillBook: Boolean = false,
    val villageRewardGranted: Boolean = false,
    val combatState: CombatState? = null,
    val activeCombatEvent: CombatVisualEvent? = null,
    val activeCombatEventToken: Int = 0,
    val activeCombatEventElapsedMs: Long = 0L,
    val combatPaused: Boolean = false,
    val currentEncounterRank: EncounterRank = EncounterRank.NORMAL,
    val defeatedEnemyNames: String = "",
    val victoryXp: Int = 0,
    val victoryHeal: Int = 0,
    val victoryGold: Int = 0,
    val pendingResolvedTurn: CombatState? = null,
    val pendingEventIndex: Int = 0,
    val pendingEventStarted: Boolean = false,
    val runId: String = "",
    val fallenRecorded: Boolean = false,
    val activeSeconds: Int = 0,
    val encounterIndex: Int = 0,
    val victorySeedDropped: Boolean? = null,
    // Missing fields are an already-running pre-workshop expedition, never a new
    // invitation to consume the inventory's currently selected potion.
    val workshopPrepared: Boolean = true,
    val workshopPreparation: WorkshopRunPreparation? = null,
) {
    /** Completed/abandoned runs never prevent choosing a new map from the hub. */
    fun canResumeAtGeneration(expected: Long): Boolean = progressGeneration == expected && !abandoned &&
        !(phase == "RUN_COMPLETE" && villageRewardGranted) && !(phase == "GAME_OVER" && fallenRecorded)

    fun structurallyValid(): Boolean {
        if (schemaVersion != 1 || progressGeneration < 0L || mapLabel.length !in 1..100 || runId.length !in 1..100) return false
        if (currentCell !in 0..127 || moveStepsRemaining !in 0..12 || rollCount !in 0..40 || level !in 1..1000 ||
            xp !in 0..1_000_000 || maxHp !in 1..1_000_000 || hp !in 0..maxHp || gold !in 0..10_000_000 ||
            lastRoll !in 0..12 || lastDieOne !in 0..6 || lastDieTwo !in 0..6 || consecutiveBattles !in 0..3 ||
            foresightBattles !in 0..10 || deferredEncounterCell !in -1..127 || reps !in 0..10_000 || targetReps !in 1..10_000 ||
            secondsLeft !in 0..3600 || bonusDieRoll !in 0..6 || activeCombatEventToken < 0 || activeSeconds !in 0..10_000_000 ||
            encounterIndex !in 0..1000 || victoryXp !in 0..1_000_000 || victoryHeal !in 0..1_000_000 || victoryGold !in 0..1_000_000 ||
            activeCombatEventElapsedMs !in 0L..5000L || pendingEventIndex !in 0..256) return false
        if (message.length > 2000 || boardLayoutCode.length > 2500 || defeatedEnemyNames.length > 1000 ||
            ownedSkills.size > 100 || ownedSkills.any { it.id.length !in 1..100 || it.level !in 1..5 } ||
            ownedSkills.map { it.id }.distinct().size != ownedSkills.size ||
            listOf(levelChoices, startChoices, mythicChoices, shopChoices).any { it.size > 10 || it.any { id -> id.length !in 1..100 } }) return false
        if (listOf(boosts.dodgeBonus, boosts.chainBonus, boosts.startingShieldPercent, boosts.counterBonus, boosts.damageMultiplier).any { !it.isFinite() || it !in 0f..2f } ||
            listOf(boosts.activityScore, boosts.hydrationScore, boosts.nutritionScore, boosts.energyScore).any { it !in 0..100 } ||
            boosts.maxHpBonus !in 0..1000 || boosts.attackBonus !in 0..1000 || boosts.ultimateGainBonus !in 0..100) return false
        if (boosts.damageReductionPercent !in 0..60 || boosts.critBonusPercent !in 0..40 || boosts.moveSpeedBonusPercent !in 0..100) return false
        if (workshopPreparation != null && (!workshopPrepared || workshopPreparation.runId != runId || !WorkshopRules.validPreparation(workshopPreparation))) return false
        if (!workshopPrepared && (phase != "START_SKILL" || rollCount != 0 || combatState != null)) return false
        if (!combatValid(combatState) || !combatValid(pendingResolvedTurn) || !eventValid(activeCombatEvent)) return false
        val pendingEvents = pendingResolvedTurn?.let { compactCombatTimeline(it.visualEvents) }.orEmpty()
        if (pendingEventIndex > pendingEvents.size || (pendingEventStarted && (pendingEventIndex >= pendingEvents.size || activeCombatEvent != pendingEvents[pendingEventIndex]))) return false
        if (activeCombatEvent != null && activeCombatEventElapsedMs > activeCombatEvent.durationMs) return false
        return true
    }

    private fun eventValid(event: CombatVisualEvent?): Boolean = event == null ||
        (event.label.length <= 1000 && event.amount in 0..1_000_000 && event.durationMs in 1L..5000L)

    private fun combatValid(state: CombatState?): Boolean {
        if (state == null) return true
        if (state.heroMaxHp !in 1..1_000_000 || state.heroHp !in 0..state.heroMaxHp || state.shield !in 0..1_000_000 ||
            state.ultimate !in 0..200 || state.round !in 1..100_000 || state.serial < 0 || state.enemies.size !in 1..8 ||
            state.enemies.map { it.id }.distinct().size != state.enemies.size || state.log.size > 200 || state.log.any { it.length > 2000 } ||
            state.visualEvents.size > 256 || state.visualEvents.any { !eventValid(it) }) return false
        return state.enemies.all { enemy ->
            enemy.name.length in 1..100 && enemy.icon.length <= 32 && enemy.maxHp in 1..1_000_000 && enemy.hp in 0..enemy.maxHp &&
                enemy.damage in 0..1_000_000 && listOf(enemy.bleed, enemy.poison, enemy.burn, enemy.frost, enemy.stunnedTurns, enemy.stunImmunityRounds, enemy.staggeredTurns).all { it in 0..1000 }
        }
    }
}

internal object RogSpriteKindCodec : KSerializer<RogSpriteKind> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("RogSpriteKind", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: RogSpriteKind) = encoder.encodeString(value.name)
    override fun deserialize(decoder: Decoder): RogSpriteKind = RogSpriteKind.valueOf(decoder.decodeString())
}
internal object RogSpriteActionCodec : KSerializer<RogSpriteAction> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("RogSpriteAction", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: RogSpriteAction) = encoder.encodeString(value.name)
    override fun deserialize(decoder: Decoder): RogSpriteAction = RogSpriteAction.valueOf(decoder.decodeString())
}

internal data class RogCheckpointWrite(val order: Long, val checkpoint: RogRunCheckpoint)

/** All instances in this process share one lock, so a late async write cannot replace onStop's newer state. */
internal class RogCheckpointStore private constructor(context: Context) {
    private val file = AtomicFile(File(context.noBackupFilesDir, "rog_run_checkpoint_v1.json"))
    private val sequence = AtomicLong()
    private var writtenOrder = 0L
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = false; isLenient = false }
    var lastReadFailed: Boolean = false
        private set

    @Synchronized fun read(): RogRunCheckpoint? {
        lastReadFailed = false
        if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists()) return null
        return runCatching {
            val data = file.openRead().use { input ->
                val bytes = ByteArray(MAX_BYTES + 1)
                var used = 0
                while (used < bytes.size) {
                    val count = input.read(bytes, used, bytes.size - used)
                    if (count < 0) break
                    used += count
                }
                require(used <= MAX_BYTES)
                bytes.copyOf(used).toString(Charsets.UTF_8)
            }
            json.decodeFromString<RogRunCheckpoint>(data).also { require(it.structurallyValid()) }
        }.getOrElse { lastReadFailed = true; null }
    }

    @Synchronized fun clear() {
        // Any snapshot already queued on IO is older than this invalidation.
        writtenOrder = sequence.incrementAndGet()
        file.delete()
        lastReadFailed = false
    }

    fun capture(checkpoint: RogRunCheckpoint) = RogCheckpointWrite(sequence.incrementAndGet(), checkpoint)
    fun writeNow(checkpoint: RogRunCheckpoint): Boolean = write(capture(checkpoint))

    @Synchronized fun write(record: RogCheckpointWrite): Boolean {
        if (record.order <= writtenOrder) return true
        if (!record.checkpoint.structurallyValid()) return false
        var stream: FileOutputStream? = null
        return try {
            val bytes = json.encodeToString(record.checkpoint).toByteArray(Charsets.UTF_8)
            if (bytes.size > MAX_BYTES) return false
            stream = file.startWrite()
            stream.write(bytes)
            // AtomicFile logs certain fsync/rename failures instead of throwing.
            // Confirm the exact committed bytes before advancing any reward UI.
            stream.fd.sync()
            file.finishWrite(stream)
            val confirmed = file.openRead().use { input ->
                val actual = ByteArray(bytes.size)
                var used = 0
                while (used < actual.size) {
                    val count = input.read(actual, used, actual.size - used)
                    if (count < 0) break
                    used += count
                }
                used == bytes.size && input.read() == -1 && actual.contentEquals(bytes)
            }
            check(confirmed)
            writtenOrder = record.order
            true
        } catch (_: Exception) {
            stream?.let { runCatching { file.failWrite(it) } }
            false
        }
    }

    companion object {
        private const val MAX_BYTES = 256 * 1024
        @Volatile private var instance: RogCheckpointStore? = null
        fun get(context: Context): RogCheckpointStore = instance ?: synchronized(this) {
            instance ?: RogCheckpointStore(context.applicationContext).also { instance = it }
        }
    }
}
