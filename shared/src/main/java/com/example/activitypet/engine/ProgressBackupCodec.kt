package com.example.activitypet.engine

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.time.LocalDate

@Serializable
data class ProgressBackupEnvelope(
    val format: String = "PawHero.progress",
    val version: Int = 1,
    val exportedAtEpochMillis: Long,
    val state: PhoneAppState,
)

data class ProgressBackupPreview(val profileName: String, val exportedAtEpochMillis: Long, val dayCount: Int)

/** Portable progress only: no camera frames, device identity, location or executable URLs. */
object ProgressBackupCodec {
    const val MAX_BYTES = 2 * 1024 * 1024
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = false; coerceInputValues = false }

    fun portableState(state: PhoneAppState): PhoneAppState = state.copy(
        rpgMeta = state.rpgMeta.copy(workshopRunPreparations = emptyList()),
        lastLat = 0.0, lastLng = 0.0, territories = emptyList(), avatarCloud = PawAvatarCloudState(),
        chatHistory = state.chatHistory.map { it.copy(imageDataBase64 = null) },
        mealDiary = state.mealDiary.map { it.copy(photoFileName = null) },
    )

    fun encode(state: PhoneAppState, now: Long = System.currentTimeMillis()): ByteArray {
        val portable = portableState(state)
        validate(portable)
        val bytes = json.encodeToString(ProgressBackupEnvelope(exportedAtEpochMillis = now, state = portable)).toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_BYTES) { "Backup is too large" }
        return bytes
    }

    fun decode(bytes: ByteArray): ProgressBackupEnvelope {
        require(bytes.isNotEmpty() && bytes.size <= MAX_BYTES) { "Invalid backup size" }
        val text = Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString()
        // Reject excessive nesting before constructing a JSON tree/recursive serializer.
        var depth = 0; var quoted = false; var escaped = false
        for (c in text) {
            if (quoted) {
                if (escaped) escaped = false else if (c == '\\') escaped = true else if (c == '"') quoted = false
            } else when (c) {
                '"' -> quoted = true
                '{', '[' -> { depth++; require(depth <= 40) { "Backup nesting is too deep" } }
                '}', ']' -> { depth--; require(depth >= 0) { "Invalid backup" } }
            }
        }
        require(depth == 0 && !quoted) { "Incomplete backup" }
        val backup = json.decodeFromString<ProgressBackupEnvelope>(text)
        require(backup.format == "PawHero.progress" && backup.version == 1) { "Unsupported backup version" }
        require(backup.exportedAtEpochMillis >= 0) { "Invalid backup timestamp" }
        validate(backup.state)
        // Ignore even syntactically valid imports of identity, image paths or coordinates.
        return backup.copy(state = portableState(backup.state))
    }

    fun preview(bytes: ByteArray): ProgressBackupPreview = decode(bytes).let {
        ProgressBackupPreview(it.state.profile.name, it.exportedAtEpochMillis, it.state.history.size)
    }

    fun validate(state: PhoneAppState) {
        val p = state.profile
        require(p.name.length <= 100 && p.age in 12..120 && p.heightCm in 80..260 && p.weightKg.isFinite() && p.weightKg in 20f..500f)
        require(p.manualWaterMl == null || p.manualWaterMl in 500..6000)
        require(p.manualStepGoal == null || p.manualStepGoal in 500..50000)
        require(p.manualSleepHours == null || (p.manualSleepHours.isFinite() && p.manualSleepHours in 4f..12f))
        require(state.appearance.name.length <= 100 && state.appearance.colorLabel.length <= 100 && state.appearance.accessory.length <= 100 && state.appearance.emoji.length <= 30)
        require(state.history.size <= 1000 && state.statHistory.size <= 1000 && state.pawHealthHistory.size <= 1000)
        require(state.chatHistory.size <= 1000 && state.mealDiary.size <= 5000 && state.territories.size <= 10000)
        fun date(s: String) { require(s.isEmpty() || (s.length == 10 && runCatching { LocalDate.parse(s) }.isSuccess)) }
        fun stats(s: DailyStats) {
            date(s.date)
            require(s.steps in 0..1_000_000 && s.bonusActivitySteps in 0..1_000_000 && s.waterMl in 0..100_000)
            require(s.sleepHours.isFinite() && s.sleepHours in 0f..24f)
            require(listOf(s.caloriesEaten,s.proteinG,s.fatG,s.carbsG,s.exerciseReps,s.exercisePoints,s.activeMinutes,s.warmupMinutes,s.yogaHoldSeconds,s.yogaPosesCompleted,s.yogaSessions,s.taskEnergy).all { it in 0..10_000_000 })
            require(s.completedTaskIds.size <= 100 && s.completedTaskIds.all { it.length <= 100 })
        }
        stats(state.stats); state.statHistory.forEach(::stats)
        state.history.forEach { date(it.date); require(it.score in 0..100) }
        require(state.progress.level in 1..1000 && state.progress.evolutionStage in 1..100)
        require(listOf(state.progress.experience,state.progress.levelProgress,state.progress.streak,state.progress.bestStreak,state.progress.restDaysRemaining,state.progress.restDaysUsed,state.progress.weeklyRestDaysRemaining).all { it in 0..100_000_000 })
        listOf(state.progress.lastCompletedDate,state.progress.lastFinalizedDate,state.progress.lastRestDayDate,state.progress.lastLevelDropDate).forEach(::date)
        val m = state.rpgMeta
        require(m.workshopSchemaVersion in 0..1)
        require(m.forgeItemLevels.size <= WorkshopRules.gear.size && m.forgeItemLevels.all { (id, level) -> WorkshopRules.item(id) != null && level in 1..WorkshopRules.MAX_GEAR_LEVEL && id in m.craftedForgeItemIds })
        require(m.equippedForgeItemIds.size <= 4 && m.equippedForgeItemIds.distinct().size == m.equippedForgeItemIds.size)
        require(m.equippedForgeItemIds.all { WorkshopRules.item(it) != null && it in m.craftedForgeItemIds })
        require(m.equippedForgeItemIds.map { WorkshopRules.item(it)!!.let { gear -> gear.heroClass to gear.slot } }.distinct().size == m.equippedForgeItemIds.size)
        require(m.selectedPotionId.isEmpty() || (WorkshopRules.potion(m.selectedPotionId) != null && m.selectedPotionId in m.brewedPotionIds))
        require(m.workshopRunPreparations.size <= WorkshopRules.MAX_RUN_PREPARATIONS && m.workshopRunPreparations.all(WorkshopRules::validPreparation))
        require(m.workshopRunPreparations.distinctBy { it.runId }.size == m.workshopRunPreparations.size)
        require(listOf(m.bestTimeSeconds,m.totalRuns,m.totalKills,m.crystals,m.highestWave,m.wood,m.slime,m.stone,m.ironScrap,m.runeDust,m.spiritShard,m.toxicSpores,m.graveBone,m.wardenSeal,m.swampHeart,m.lichSigil,m.moonSeeds,m.bloodSeeds,m.frostSeeds,m.moonHerb,m.bloodHerb,m.frostHerb).all { it in 0..1_000_000_000 })
        require(listOf(m.storageLevel,m.forgeLevel,m.alchemyLevel,m.enchanterLevel,m.hunterTrainingLevel).all { it in 0..100 })
        listOf(m.craftedEquipmentIds,m.equippedEquipmentIds,m.craftedForgeItemIds,m.brewedPotionIds,m.enchantedSkillIds).forEach { ids -> require(ids.size <= 1000 && ids.all { it.length <= 100 }) }
        require(m.gardenPlots.size <= 6 && m.hunterMissionId.length <= 100 && m.druidBlessingId.length <= 100)
        state.chatHistory.forEach { require((it.text?.length ?: 0) <= 32_000 && (it.foodAnalysisJson?.length ?: 0) <= 64_000 && it.timestamp >= 0) }
        state.mealDiary.forEach {
            date(it.date)
            require(it.id.length in 1..180 && it.dishName.length <= 300 && it.savedAt >= 0)
            require(listOf(it.servingGrams,it.calories,it.proteinG,it.carbsG,it.fatG).all { v -> v in 0..100_000 })
        }
        require(state.defeatedEchoId.length <= 128)
        state.fallenHero?.let { hero ->
            require(hero.id.length in 1..128 && hero.name.length <= 80 && hero.level in 1..1000)
            require(hero.maxHp.isFinite() && hero.maxHp in 1f..10000f)
            require(hero.damage.isFinite() && hero.damage in 1f..1000f)
            require(hero.moveSpeed.isFinite() && hero.moveSpeed in 1f..1000f)
            require(listOf(hero.bladeLevel,hero.fireballLevel,hero.riftLevel).all { it in 1..10 })
            require(hero.survivedSeconds in 0..86400)
        }
        require(ExpeditionRules.normalizeCampaign(state.expedition) == state.expedition) {
            "Invalid expedition campaign or fallen hero"
        }
        require(state.dailyChallenge.exercises.size <= 5)
        state.dailyChallenge.exercises.forEach { require(it.target in 1..10000 && it.completedReps in 0..100000) }
        date(state.dailyChallenge.date); date(state.dailyChallenge.curseActiveDate)
        fun hrv(value: Double?) { require(value == null || (value.isFinite() && value in 0.0..1000.0)) }
        fun heart(value: Int?) { require(value == null || value in 1..300) }
        val health = state.pawHealth
        date(health.date)
        require(health.sleepHours.isFinite() && health.sleepHours in 0f..24f)
        require(listOf(health.sleepScore,health.recoveryScore,health.pawEnergyScore,health.stressScore,health.readinessScore,health.loadBalanceScore).all { it in 0..100 })
        require(health.algorithmVersion.length <= 100 && health.recommendedWorkoutMinutes in 0..1440 && health.recoveryTimeHours in 0..10000)
        hrv(health.hrvRmssdMs); hrv(health.baselineHrvRmssdMs); heart(health.restingHeartRateBpm)
        require(health.baselineSleepHours == null || (health.baselineSleepHours.isFinite() && health.baselineSleepHours in 0.0..24.0))
        require(health.baselineRestingHeartRateBpm == null || (health.baselineRestingHeartRateBpm.isFinite() && health.baselineRestingHeartRateBpm in 1.0..300.0))
        state.pawHealthHistory.forEach { record ->
            date(record.date)
            require(record.sleepHours.isFinite() && record.sleepHours in 0f..24f)
            require(listOf(record.sleepScore,record.recoveryScore,record.pawEnergyScore,record.stressScore,record.readinessScore).all { it in 0..100 })
            hrv(record.hrvRmssdMs); heart(record.restingHeartRateBpm)
        }
        // All remaining nested floating values must also be finite.
        json.encodeToString(state)
    }
}
