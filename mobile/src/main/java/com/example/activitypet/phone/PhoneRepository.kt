package com.example.activitypet.phone

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.permission.HealthPermission
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.activitypet.engine.FallenHeroSnapshot
import com.example.activitypet.engine.ExpeditionCampaignState
import com.example.activitypet.engine.ExpeditionEconomy
import com.example.activitypet.engine.ExpeditionResult
import com.example.activitypet.engine.ExpeditionRules
import com.example.activitypet.engine.MaterialRetentionRules
import com.example.activitypet.engine.EchoRules
import com.example.activitypet.engine.ProgressBackupCodec
import com.example.activitypet.engine.ProgressBackupPreview
import com.example.activitypet.engine.ProgressTransactions
import com.example.activitypet.engine.StoredProgress
import com.example.activitypet.engine.DailyStats
import com.example.activitypet.engine.DailyChallengeExercise
import com.example.activitypet.engine.DailyChallengeExerciseProgress
import com.example.activitypet.engine.DailyChallengeRules
import com.example.activitypet.engine.HabitInputRules
import com.example.activitypet.engine.DailyChallengeState
import com.example.activitypet.engine.DayRecord
import com.example.activitypet.engine.PetGameEngine
import com.example.activitypet.engine.PawHealthEngine
import com.example.activitypet.engine.PawHealthRawMetrics
import com.example.activitypet.engine.PawHealthSnapshot
import com.example.activitypet.engine.PawAvatar
import com.example.activitypet.engine.PawAvatarCloudState
import com.example.activitypet.engine.PawAvatarConfigEnvelope
import com.example.activitypet.engine.PawAvatarSyncStatus
import com.example.activitypet.engine.PawTrainingLoadEngine
import com.example.activitypet.engine.PhoneAppState
import com.example.activitypet.engine.ProgressState
import com.example.activitypet.engine.UserProfile
import com.example.activitypet.engine.TerritoryCell
import com.example.activitypet.engine.ChatMessagePayload
import com.example.activitypet.engine.MealDiaryEntry
import com.example.activitypet.engine.AppLanguage
import com.example.activitypet.engine.SpiritType
import com.example.activitypet.engine.RpgMetaState
import com.example.activitypet.engine.GardenPlotState
import com.example.activitypet.engine.CombatKit
import com.example.activitypet.engine.WorkshopRules
import com.example.activitypet.engine.WorkshopRunPreparation
import com.example.activitypet.engine.WorkshopMonsterLoot
import com.example.activitypet.sync.WatchPetStatePayload
import com.example.activitypet.phone.sync.PhoneWearSyncRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.*
import kotlin.math.roundToInt

class PhoneRepository private constructor(private val context: Context) {
    private val prefs = context.getSharedPreferences("phone_state_v3", Context.MODE_PRIVATE)
    private val progressStore = AtomicProgressStore(context)
    private var receiptIds: List<String> = emptyList()
    @Volatile var progressGeneration: Long = 0L
        private set
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncRepository = PhoneWearSyncRepository(context)
    private val json = Json { 
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }
    private val pawAvatarCloudClient by lazy {
        PawAvatarCloudClient(BuildConfig.PAWAVATAR_API_BASE_URL, json)
    }
    
    private val healthConnectClient by lazy { 
        try {
            if (HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE) {
                HealthConnectClient.getOrCreate(context)
            } else {
                Log.w("PhoneRepository", "Health Connect SDK not available")
                null
            }
        } catch (e: Exception) {
            Log.e("PhoneRepository", "Error initializing Health Connect: ${e.message}")
            null
        }
    }

    private val stepsHealthPermission = HealthPermission.getReadPermission(StepsRecord::class)
    private val sleepHealthPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
    private val hrvHealthPermission = HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class)
    private val restingHrHealthPermission = HealthPermission.getReadPermission(RestingHeartRateRecord::class)

    private val requiredHealthPermissions = setOf(
        stepsHealthPermission,
        sleepHealthPermission,
        hrvHealthPermission,
        restingHrHealthPermission
    )

    private val _state = MutableStateFlow(
        migrateLegacyMealDiary(normalizeStateForToday(loadState()))
            .let { it.copy(rpgMeta = clampMaterialResources(it.rpgMeta)) }
            .let(::ensurePawAvatarCloudIdentity)
    )
    val state: StateFlow<PhoneAppState> = _state.asStateFlow()

    companion object {
        @Volatile private var INSTANCE: PhoneRepository? = null
        fun get(context: Context): PhoneRepository = INSTANCE ?: synchronized(this) {
            INSTANCE ?: PhoneRepository(context.applicationContext).also { INSTANCE = it }
        }
    }

    private fun ensurePawAvatarCloudIdentity(state: PhoneAppState): PhoneAppState {
        val cloud = state.avatarCloud
        if (cloud.pawId.isNotBlank() && cloud.avatarId.isNotBlank()) return state
        val generatedPawId = cloud.pawId.ifBlank { "paw_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
        val generatedAvatarId = cloud.avatarId.ifBlank { "avatar_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
        return state.copy(
            avatarCloud = cloud.copy(
                pawId = generatedPawId,
                avatarId = generatedAvatarId,
                localVersion = cloud.localVersion.coerceAtLeast(1),
                syncStatus = if (cloud.cloudVersion > 0) cloud.syncStatus else PawAvatarSyncStatus.LOCAL_ONLY,
            )
        )
    }

    init {
        checkDayChanged()
        cleanupOldMessages()
        if (saveState(_state.value)) {
            // The new blob already contains the migrated echo; old preferences are no longer a source.
            if (prefs.edit().remove("full_state").putBoolean("atomic_migrated", true).commit()) {
                context.getSharedPreferences("pawhero_survivor_legacy_v1", Context.MODE_PRIVATE).edit().clear().commit()
            }
        }
    }

    private fun getTodayDate(): String = LocalDate.now().toString()

    private fun normalizeRewardedActionCounter(meta: RpgMetaState): RpgMetaState {
        val today = getTodayDate()
        return if (meta.rewardedActionDate == today) {
            meta.copy(rewardedActionsWatchedToday = meta.rewardedActionsWatchedToday.coerceIn(0, 50))
        } else {
            meta.copy(rewardedActionDate = today, rewardedActionsWatchedToday = 0)
        }
    }

    private fun markRewardedActionWatched(meta: RpgMetaState): RpgMetaState {
        val normalized = normalizeRewardedActionCounter(meta)
        return normalized.copy(
            rewardedActionDate = getTodayDate(),
            rewardedActionsWatchedToday = (normalized.rewardedActionsWatchedToday + 1).coerceAtMost(50)
        )
    }


    private fun dailyCrystalReward(score: Int): Int = when (score) {
        in 96..100 -> 100
        in 90..95 -> 75
        in 80..89 -> 50
        in 70..79 -> 25
        else -> 0
    }

    private fun applyCrystalRewardsForArchivedDay(meta: RpgMetaState, date: String, dailyScore: Int, streak: Int, evolutionStage: Int): RpgMetaState {
        if (date.isBlank() || meta.lastCrystalRewardDate == date) return meta

        var crystalsToAdd = dailyCrystalReward(dailyScore)
        val claimedStreaks = meta.claimedStreakCrystalMilestones.toMutableSet()
        val streakRewards = listOf(3 to 25, 7 to 75, 15 to 150, 30 to 300, 45 to 500, 60 to 750)
        streakRewards.forEach { (days, reward) ->
            if (streak >= days && days !in claimedStreaks) {
                crystalsToAdd += reward
                claimedStreaks += days
            }
        }

        val claimedTails = meta.claimedTailCrystalRewards.toMutableSet()
        val tailRewards = mapOf(2 to 100, 3 to 150, 4 to 200, 5 to 250, 6 to 300, 7 to 400, 8 to 500, 9 to 750)
        tailRewards.forEach { (tail, reward) ->
            if (evolutionStage >= tail && tail !in claimedTails) {
                crystalsToAdd += reward
                claimedTails += tail
            }
        }

        return meta.copy(
            crystals = meta.crystals + crystalsToAdd,
            lastCrystalRewardDate = date,
            claimedStreakCrystalMilestones = claimedStreaks.sorted(),
            claimedTailCrystalRewards = claimedTails.sorted(),
        )
    }

    private fun upsertStatSnapshot(history: List<DailyStats>, stats: DailyStats): List<DailyStats> {
        if (stats.date.isBlank()) return history
        val next = history.toMutableList()
        val index = next.indexOfFirst { it.date == stats.date }
        if (index >= 0) {
            next[index] = stats
        } else {
            next.add(stats)
        }
        return next.sortedBy { it.date }.takeLast(400)
    }


    private fun mealPhotoDirectory(): File = File(context.filesDir, "meal_photos").apply { mkdirs() }

    private fun persistMealPhoto(base64: String?, entryId: String): String? {
        if (base64.isNullOrBlank()) return null
        return runCatching {
            val safeId = entryId.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val fileName = "$safeId.jpg"
            if (base64.length > 12 * 1024 * 1024) return@runCatching null
            val target = File(mealPhotoDirectory(), fileName)
            if (!target.exists() || target.length() == 0L) {
                val bytes = Base64.decode(base64, Base64.DEFAULT)
                target.writeBytes(bytes)
            }
            fileName
        }.onFailure { Log.w("PhoneRepository", "Could not persist meal photo: ${it.message}") }
            .getOrNull()
    }

    fun loadMealPhoto(fileName: String?): Bitmap? {
        if (fileName.isNullOrBlank() || !Regex("[A-Za-z0-9_-]+\\.jpg").matches(fileName)) return null
        return runCatching {
            val file = File(mealPhotoDirectory(), fileName)
            if (file.exists() && file.length() in 1..(8L * 1024L * 1024L)) BitmapFactory.decodeFile(file.absolutePath) else null
        }.getOrNull()
    }

    fun mealsForDate(date: String): List<MealDiaryEntry> =
        _state.value.mealDiary.filter { it.date == date }.sortedBy { it.savedAt }

    private fun parseFoodAnalysis(jsonText: String?): FoodAiResponse? {
        if (jsonText.isNullOrBlank()) return null
        return runCatching { json.decodeFromString<FoodAiResponse>(jsonText) }.getOrNull()
    }

    private fun diaryImageForMessage(history: List<ChatMessagePayload>, index: Int): String? {
        val message = history.getOrNull(index) ?: return null
        message.imageDataBase64?.let { return it }
        return history.take(index).asReversed().firstOrNull { previous ->
            previous.isUser &&
                !previous.imageDataBase64.isNullOrBlank() &&
                kotlin.math.abs(message.timestamp - previous.timestamp) <= 10 * 60 * 1000L
        }?.imageDataBase64
    }

    private fun mealEntryFromMessage(
        history: List<ChatMessagePayload>,
        index: Int,
        response: FoodAiResponse,
        savedAtOverride: Long? = null,
    ): MealDiaryEntry {
        val message = history[index]
        val savedAt = savedAtOverride ?: message.diarySavedAt ?: System.currentTimeMillis()
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(savedAt))
        val id = "meal_${message.timestamp}"
        val photoFileName = persistMealPhoto(diaryImageForMessage(history, index), id)
        return MealDiaryEntry(
            id = id,
            sourceMessageTimestamp = message.timestamp,
            date = date,
            savedAt = savedAt,
            dishName = response.dishName?.takeIf { it.isNotBlank() } ?: "Meal",
            servingGrams = response.servingGrams?.roundToInt()?.coerceAtLeast(0) ?: 0,
            calories = response.calories?.roundToInt()?.coerceAtLeast(0) ?: 0,
            proteinG = response.protein?.roundToInt()?.coerceAtLeast(0) ?: 0,
            carbsG = response.carbs?.roundToInt()?.coerceAtLeast(0) ?: 0,
            fatG = response.fat?.roundToInt()?.coerceAtLeast(0) ?: 0,
            isHealthy = response.isHealthy,
            photoFileName = photoFileName,
        )
    }

    private fun mergeMealFallbackIntoStats(state: PhoneAppState): PhoneAppState {
        if (state.mealDiary.isEmpty()) return state
        val totalsByDate = state.mealDiary.groupBy { it.date }.mapValues { (_, meals) ->
            DailyStats(
                date = meals.firstOrNull()?.date.orEmpty(),
                caloriesEaten = meals.sumOf { it.calories },
                proteinG = meals.sumOf { it.proteinG },
                carbsG = meals.sumOf { it.carbsG },
                fatG = meals.sumOf { it.fatG },
            )
        }
        fun merge(snapshot: DailyStats): DailyStats {
            val fallback = totalsByDate[snapshot.date] ?: return snapshot
            return snapshot.copy(
                caloriesEaten = if (snapshot.caloriesEaten > 0) snapshot.caloriesEaten else fallback.caloriesEaten,
                proteinG = if (snapshot.proteinG > 0) snapshot.proteinG else fallback.proteinG,
                carbsG = if (snapshot.carbsG > 0) snapshot.carbsG else fallback.carbsG,
                fatG = if (snapshot.fatG > 0) snapshot.fatG else fallback.fatG,
            )
        }
        val mergedToday = merge(state.stats)
        val mergedHistory = state.statHistory.map(::merge).toMutableList()
        totalsByDate.forEach { (date, fallback) ->
            if (mergedHistory.none { it.date == date } && date != mergedToday.date) mergedHistory += fallback
        }
        return state.copy(
            stats = mergedToday,
            statHistory = mergedHistory.sortedBy { it.date }.takeLast(400)
        )
    }

    private fun migrateLegacyMealDiary(state: PhoneAppState): PhoneAppState {
        val existingIds = state.mealDiary.map { it.id }.toMutableSet()
        val migrated = state.mealDiary.toMutableList()
        state.chatHistory.forEachIndexed { index, message ->
            if (!message.isAddedToDiary || message.foodAnalysisJson.isNullOrBlank()) return@forEachIndexed
            val id = "meal_${message.timestamp}"
            if (id in existingIds) return@forEachIndexed
            val response = parseFoodAnalysis(message.foodAnalysisJson) ?: return@forEachIndexed
            migrated += mealEntryFromMessage(state.chatHistory, index, response, message.diarySavedAt)
            existingIds += id
        }
        return mergeMealFallbackIntoStats(state.copy(mealDiary = migrated.sortedBy { it.savedAt }.takeLast(1000)))
    }

    private fun normalizeStateForToday(state: PhoneAppState): PhoneAppState {
        val today = getTodayDate()
        val normalizedChallenge = normalizeDailyChallengeForToday(state.dailyChallenge, today)
        val migratedProgress = PetGameEngine.refreshRestAllowance(
            PetGameEngine.normalizeProgress(state.progress),
            today
        )
        val migratedState = state.copy(
            progress = migratedProgress,
            dailyChallenge = normalizedChallenge,
            expedition = ExpeditionRules.normalizeCampaign(state.expedition),
        )
        val statsDate = migratedState.stats.date

        val normalized = when {
            statsDate.isBlank() -> {
                val todayStats = migratedState.stats.copy(date = today)
                migratedState.copy(
                    stats = todayStats,
                    statHistory = upsertStatSnapshot(migratedState.statHistory, todayStats)
                )
            }

            statsDate != today -> {
                val archivedStats = migratedState.stats
                val result = PetGameEngine.evaluateDay(migratedState.profile, archivedStats, migratedState.progress, finalizeDay = true)
                val archivedRecord = DayRecord(statsDate, result.scores.dailyScore)
                val historyWithoutDuplicate = migratedState.history.filterNot { it.date == statsDate }
                val rewardedMeta = applyCrystalRewardsForArchivedDay(
                    meta = migratedState.rpgMeta,
                    date = statsDate,
                    dailyScore = result.scores.dailyScore,
                    streak = result.progress.streak,
                    evolutionStage = result.progress.evolutionStage,
                )
                val skippedCalendarDays = runCatching {
                    ChronoUnit.DAYS.between(LocalDate.parse(statsDate), LocalDate.parse(today))
                }.getOrDefault(1L)
                var rolloverProgress = result.progress
                if (skippedCalendarDays > 1L) {
                    val archivedDate = LocalDate.parse(statsDate)
                    for (offset in 1 until skippedCalendarDays) {
                        val missedDate = archivedDate.plusDays(offset).toString()
                        rolloverProgress = PetGameEngine.finalizeInactiveDay(
                            rolloverProgress,
                            missedDate
                        )
                    }
                }
                rolloverProgress = PetGameEngine.refreshRestAllowance(rolloverProgress, today)
                migratedState.copy(
                    stats = DailyStats(date = today),
                    history = (historyWithoutDuplicate + archivedRecord).sortedBy { it.date }.takeLast(400),
                    statHistory = upsertStatSnapshot(migratedState.statHistory, archivedStats),
                    progress = rolloverProgress,
                    rpgMeta = rewardedMeta
                )
            }

            else -> migratedState.copy(
                statHistory = upsertStatSnapshot(migratedState.statHistory, migratedState.stats)
            )
        }

        val healthNormalized = when {
            normalized.pawHealth.date.isNotBlank() && normalized.pawHealth.date != today -> {
                normalized.copy(
                    pawHealthHistory = PawHealthEngine.upsertHistory(normalized.pawHealthHistory, normalized.pawHealth),
                    pawHealth = PawHealthSnapshot(date = today),
                )
            }
            normalized.pawHealth.date.isBlank() -> normalized.copy(pawHealth = PawHealthSnapshot(date = today))
            else -> normalized
        }

        // Hard migration guard: older builds could write inflated material values.
        // Clamp every normalization path, not only app startup, so the lobby cannot display legacy inflated resources.
        return healthNormalized.copy(rpgMeta = clampMaterialResources(healthNormalized.rpgMeta))
    }

    private fun normalizeDailyChallengeForToday(
        challenge: DailyChallengeState,
        today: String,
    ): DailyChallengeState = DailyChallengeRules.forDate(challenge, today)

    fun updateProfile(profile: UserProfile): ProgressWriteResult = updateDurably(null) {
        it.copy(profile = profile.copy(
            name = profile.name.take(100), age = profile.age.coerceIn(12, 99),
            heightCm = profile.heightCm.coerceIn(120, 230),
            weightKg = profile.weightKg.takeIf { value -> value.isFinite() }?.coerceIn(20f, 500f) ?: 60f,
            manualWaterMl = profile.manualWaterMl?.takeIf { value -> value in 500..6000 },
            manualStepGoal = profile.manualStepGoal?.takeIf { value -> value in 500..50000 },
            manualSleepHours = profile.manualSleepHours?.takeIf { value -> value.isFinite() && value in 4f..12f },
        ))
    }

    fun updateAvatar(avatar: PawAvatar) = updateState { state ->
        val normalized = ensurePawAvatarCloudIdentity(state)
        val cloud = normalized.avatarCloud
        val nextVersion = (maxOf(cloud.localVersion, cloud.cloudVersion) + 1).coerceAtLeast(2)
        normalized.copy(
            avatar = avatar,
            avatarCloud = cloud.copy(
                localVersion = nextVersion,
                syncStatus = if (pawAvatarCloudClient.isConfigured) PawAvatarSyncStatus.DIRTY else PawAvatarSyncStatus.LOCAL_ONLY,
                lastError = null,
            )
        )
    }

    private sealed interface PawAvatarSyncResult {
        data class Pulled(
            val response: com.example.activitypet.engine.PawAvatarConfigResponse,
            val manifest: com.example.activitypet.engine.PawAvatarManifest,
        ) : PawAvatarSyncResult

        data class Pushed(
            val response: com.example.activitypet.engine.PawAvatarConfigResponse,
            val render: com.example.activitypet.engine.PawAvatarRenderResponse,
            val manifest: com.example.activitypet.engine.PawAvatarManifest,
        ) : PawAvatarSyncResult

        data class Current(
            val response: com.example.activitypet.engine.PawAvatarConfigResponse,
            val manifest: com.example.activitypet.engine.PawAvatarManifest,
        ) : PawAvatarSyncResult
    }

    @Synchronized
    fun syncPawAvatarCloud() {
        val identityState = ensurePawAvatarCloudIdentity(_state.value)
        if (identityState != _state.value && saveState(identityState)) _state.value = identityState
        if (!pawAvatarCloudClient.isConfigured) {
            updateState { state ->
                state.copy(avatarCloud = state.avatarCloud.copy(syncStatus = PawAvatarSyncStatus.LOCAL_ONLY, lastError = null))
            }
            return
        }

        val snapshot = _state.value
        val cloudSnapshot = snapshot.avatarCloud
        val syncGeneration = progressGeneration
        updateState { state ->
            state.copy(avatarCloud = state.avatarCloud.copy(syncStatus = PawAvatarSyncStatus.SYNCING, lastError = null))
        }

        scope.launch {
            runCatching {
                val remote = pawAvatarCloudClient.getAvatarOrNull(cloudSnapshot.avatarId)
                when {
                    remote == null -> {
                        val response = pawAvatarCloudClient.putAvatar(
                            PawAvatarConfigEnvelope(
                                pawId = cloudSnapshot.pawId,
                                avatarId = cloudSnapshot.avatarId,
                                version = cloudSnapshot.localVersion,
                                avatar = snapshot.avatar,
                            )
                        )
                        val render = pawAvatarCloudClient.requestRender(cloudSnapshot.avatarId)
                        val manifest = pawAvatarCloudClient.getManifest(cloudSnapshot.avatarId)
                        PawAvatarSyncResult.Pushed(response, render, manifest)
                    }
                    remote.version > cloudSnapshot.localVersion && cloudSnapshot.syncStatus != PawAvatarSyncStatus.DIRTY -> {
                        val manifest = pawAvatarCloudClient.getManifest(cloudSnapshot.avatarId)
                        PawAvatarSyncResult.Pulled(remote, manifest)
                    }
                    remote.version > cloudSnapshot.localVersion && cloudSnapshot.syncStatus == PawAvatarSyncStatus.DIRTY -> {
                        error("PawAvatar conflict: website is v${remote.version}, phone has unsynced v${cloudSnapshot.localVersion}. Resolve before overwriting either side.")
                    }
                    cloudSnapshot.localVersion > remote.version || cloudSnapshot.syncStatus == PawAvatarSyncStatus.DIRTY -> {
                        val response = pawAvatarCloudClient.putAvatar(
                            PawAvatarConfigEnvelope(
                                pawId = cloudSnapshot.pawId,
                                avatarId = cloudSnapshot.avatarId,
                                version = cloudSnapshot.localVersion,
                                avatar = snapshot.avatar,
                            )
                        )
                        val render = pawAvatarCloudClient.requestRender(cloudSnapshot.avatarId)
                        val manifest = pawAvatarCloudClient.getManifest(cloudSnapshot.avatarId)
                        PawAvatarSyncResult.Pushed(response, render, manifest)
                    }
                    else -> {
                        val manifest = pawAvatarCloudClient.getManifest(cloudSnapshot.avatarId)
                        PawAvatarSyncResult.Current(remote, manifest)
                    }
                }
            }.onSuccess { result ->
                if (syncGeneration != progressGeneration) return@onSuccess
                updateState { current ->
                    if (syncGeneration != progressGeneration) return@updateState current
                    when (result) {
                        is PawAvatarSyncResult.Pulled -> current.copy(
                            avatar = result.response.avatar,
                            avatarCloud = current.avatarCloud.copy(
                                pawId = result.response.pawId,
                                avatarId = result.response.avatarId,
                                localVersion = result.response.version,
                                cloudVersion = result.response.version,
                                syncStatus = PawAvatarSyncStatus.SYNCED,
                                renderStatus = result.manifest.renderStatus,
                                manifest = result.manifest,
                                lastSyncAtEpochMillis = System.currentTimeMillis(),
                                lastError = null,
                            )
                        )
                        is PawAvatarSyncResult.Pushed -> {
                            val editedDuringSync = current.avatarCloud.localVersion > result.response.version
                            current.copy(
                                avatarCloud = current.avatarCloud.copy(
                                    cloudVersion = result.response.version,
                                    syncStatus = if (editedDuringSync) PawAvatarSyncStatus.DIRTY else PawAvatarSyncStatus.SYNCED,
                                    renderStatus = result.render.renderStatus,
                                    manifest = result.manifest,
                                    lastSyncAtEpochMillis = System.currentTimeMillis(),
                                    lastError = null,
                                )
                            )
                        }
                        is PawAvatarSyncResult.Current -> current.copy(
                            avatarCloud = current.avatarCloud.copy(
                                cloudVersion = result.response.version,
                                syncStatus = PawAvatarSyncStatus.SYNCED,
                                renderStatus = result.manifest.renderStatus,
                                manifest = result.manifest,
                                lastSyncAtEpochMillis = System.currentTimeMillis(),
                                lastError = null,
                            )
                        )
                    }
                }
            }.onFailure { error ->
                if (error is CancellationException) throw error
                if (syncGeneration != progressGeneration) return@onFailure
                Log.e("PawAvatarCloud", "Sync failed")
                updateState { current ->
                    if (syncGeneration != progressGeneration) return@updateState current
                    current.copy(
                        avatarCloud = current.avatarCloud.copy(
                            syncStatus = PawAvatarSyncStatus.ERROR,
                            lastError = error.message?.take(240) ?: "Unknown PawAvatar sync error",
                        )
                    )
                }
            }
        }
    }

    fun updateLanguage(language: AppLanguage) = updateState { it.copy(language = language) }

    fun completeOnboarding(profile: UserProfile, language: AppLanguage) = updateState {
        it.copy(profile = profile, language = language, onboardingCompleted = true)
    }
    
    fun updateAppearance(name: String, color: String, accessory: String) = updateState { 
        it.copy(appearance = it.appearance.copy(name = name, colorLabel = color, accessory = accessory)) 
    }

    fun addWater(amount: Int = 250) = updateState {
        it.copy(stats = it.stats.copy(waterMl = HabitInputRules.addWater(it.stats.waterMl, amount)))
    }
    fun addSteps(amount: Int = 1000) = updateState { it.copy(stats = it.stats.copy(steps = boundedAdd(it.stats.steps, amount, 1_000_000))) }
    fun addSleep(hours: Float = 0.5f) = updateState {
        val added = hours.takeIf { value -> value.isFinite() }?.coerceIn(0f, 12f) ?: 0f
        it.copy(stats = it.stats.copy(sleepHours = (it.stats.sleepHours.takeIf { value -> value.isFinite() }?.coerceIn(0f, 12f)?.plus(added) ?: added).coerceAtMost(12f)))
    }

    fun setSleepHours(hours: Float) = updateState { state ->
        state.copy(stats = state.stats.copy(sleepHours = hours.takeIf { it.isFinite() }?.coerceIn(0f, 12f) ?: state.stats.sleepHours))
    }

    fun completeDailyEnergyTask(taskId: String, reward: Int) = updateState { state ->
        val normalizedId = taskId.trim()
        if (normalizedId.isBlank() || normalizedId.length > 100 || normalizedId in state.stats.completedTaskIds || state.stats.completedTaskIds.size >= 100) {
            state
        } else {
            val remaining = (50 - state.stats.taskEnergy).coerceAtLeast(0)
            val appliedReward = reward.coerceIn(0, remaining)
            state.copy(
                stats = state.stats.copy(
                    taskEnergy = (state.stats.taskEnergy + appliedReward).coerceIn(0, 50),
                    completedTaskIds = (state.stats.completedTaskIds + normalizedId).distinct(),
                )
            )
        }
    }

    fun addActiveMinute(amount: Int = 1) = updateState {
        it.copy(stats = it.stats.copy(activeMinutes = boundedAdd(it.stats.activeMinutes, amount, 1_440)))
    }

    fun addWarmupMinute(amount: Int = 1) = updateState { state ->
        val safeAmount = amount.coerceAtLeast(0)
        state.copy(
            stats = state.stats.copy(
                activeMinutes = boundedAdd(state.stats.activeMinutes, safeAmount, 1_440),
                warmupMinutes = boundedAdd(state.stats.warmupMinutes, safeAmount, 60),
            )
        )
    }

    fun acceptDailyChallenge(exercises: List<DailyChallengeExercise>) = updateState { state ->
        val selected = exercises.distinct()
        val challenge = state.dailyChallenge
        if (challenge.accepted || selected.size != DailyChallengeRules.REQUIRED_EXERCISES) {
            state
        } else {
            state.copy(
                dailyChallenge = challenge.copy(
                    date = getTodayDate(),
                    accepted = true,
                    exercises = selected.map { exercise ->
                        DailyChallengeExerciseProgress(
                            exercise = exercise,
                            target = DailyChallengeRules.targetFor(exercise, state.progress.level),
                        )
                    },
                    completed = false,
                    rewardClaimed = false,
                )
            )
        }
    }

    private fun awardChallengeProtection(progress: ProgressState): ProgressState {
        val normalized = PetGameEngine.normalizeProgress(progress)
        val capacity = DailyChallengeRules.protectionCapacity(normalized.level)
        return PetGameEngine.normalizeProgress(
            if (normalized.post100RestModeUnlocked) {
                normalized.copy(
                    weeklyRestDaysRemaining = (normalized.weeklyRestDaysRemaining + 1).coerceAtMost(capacity)
                )
            } else {
                normalized.copy(
                    restDaysRemaining = (normalized.restDaysRemaining + 1).coerceAtMost(capacity)
                )
            }
        )
    }

    fun addExerciseRep(exerciseType: String) = updateState { state ->
        val normalizedExerciseType = exerciseType.uppercase(Locale.getDefault())
        val pointsPerRep = when (normalizedExerciseType) {
            "PUSH_UP" -> 16
            "PULL_UP" -> 22
            "WARM_UP" -> 6
            "SQUAT" -> 14
            "ABS" -> 12
            "DUMBBELL" -> 10
            else -> 10
        }
        val updatedStats = state.stats.copy(
            exerciseReps = (state.stats.exerciseReps + 1).coerceAtMost(1_000),
            exercisePoints = (state.stats.exercisePoints + pointsPerRep).coerceAtMost(3_000)
        )
        var updatedProgress = state.progress.copy(
            // Exercise contributes to activity, but pet level is controlled only by day streaks.
            experience = (state.progress.experience + 1).coerceAtMost(999_999)
        )
        val updatedMeta = state.rpgMeta.copy(
            crystals = state.rpgMeta.crystals + HabitInputRules.exerciseCrystalReward(
                state.stats.exerciseReps, updatedStats.exerciseReps
            )
        )
        val challengeExercise = runCatching {
            DailyChallengeExercise.valueOf(normalizedExerciseType)
        }.getOrNull()
        var updatedChallenge = state.dailyChallenge
        var rewardedStats = updatedStats
        if (challengeExercise != null) {
            updatedChallenge = DailyChallengeRules.recordRep(updatedChallenge, challengeExercise)
            if (updatedChallenge.rewardClaimed && !state.dailyChallenge.rewardClaimed) {
                rewardedStats = updatedStats.copy(
                    bonusActivitySteps = updatedStats.bonusActivitySteps + DailyChallengeRules.BONUS_ACTIVITY_STEPS
                )
                updatedProgress = awardChallengeProtection(updatedProgress)
            }
        }
        state.copy(
            stats = rewardedStats,
            progress = updatedProgress,
            rpgMeta = updatedMeta,
            dailyChallenge = updatedChallenge,
        )
    }

    fun recordYogaSession(verifiedHoldSeconds: Int, completedPoses: Int) = updateState { state ->
        val safeSeconds = verifiedHoldSeconds.coerceIn(0, 30 * 60)
        val safePoses = completedPoses.coerceIn(0, 20)
        if (safeSeconds < 30 || safePoses == 0) {
            state
        } else {
            val verifiedMinutes = (safeSeconds / 60).coerceAtLeast(1)
            val yogaPoints = (safePoses * 20 + verifiedMinutes * 5).coerceAtMost(200)
            state.copy(
                stats = state.stats.copy(
                    activeMinutes = (state.stats.activeMinutes + verifiedMinutes).coerceIn(0, 1_440),
                    exercisePoints = (state.stats.exercisePoints + yogaPoints).coerceAtMost(3_000),
                    yogaHoldSeconds = (state.stats.yogaHoldSeconds + safeSeconds).coerceAtMost(24 * 60 * 60),
                    yogaPosesCompleted = (state.stats.yogaPosesCompleted + safePoses).coerceAtMost(1_000),
                    yogaSessions = (state.stats.yogaSessions + 1).coerceAtMost(100),
                ),
                progress = state.progress.copy(
                    experience = (state.progress.experience + safePoses).coerceAtMost(999_999),
                ),
            )
        }
    }
    
    fun saveChatMessage(msg: ChatMessagePayload) = updateState { 
        val newList = (it.chatHistory + msg).takeLast(500)
        it.copy(chatHistory = newList)
    }

    fun clearChatHistory() = updateState { it.copy(chatHistory = emptyList()) }

    fun saveMealToDiary(timestamp: Long, response: FoodAiResponse) = updateState { state ->
        val index = state.chatHistory.indexOfFirst { it.timestamp == timestamp }
        if (index < 0) return@updateState state

        val entryId = "meal_$timestamp"
        val alreadySaved = state.mealDiary.any { it.id == entryId || it.sourceMessageTimestamp == timestamp }
        val savedAt = System.currentTimeMillis()
        val markedHistory = state.chatHistory.map {
            if (it.timestamp == timestamp) it.copy(isAddedToDiary = true, diarySavedAt = savedAt) else it
        }
        if (alreadySaved) return@updateState state.copy(chatHistory = markedHistory)

        val entry = mealEntryFromMessage(markedHistory, index, response, savedAt)
        val updatedStats = state.stats.copy(
            caloriesEaten = (state.stats.caloriesEaten + entry.calories).coerceAtLeast(0),
            proteinG = (state.stats.proteinG + entry.proteinG).coerceAtLeast(0),
            carbsG = (state.stats.carbsG + entry.carbsG).coerceAtLeast(0),
            fatG = (state.stats.fatG + entry.fatG).coerceAtLeast(0),
        )
        state.copy(
            stats = updatedStats,
            chatHistory = markedHistory,
            mealDiary = (state.mealDiary + entry).sortedBy { it.savedAt }.takeLast(1000),
        )
    }

    fun markMessageAsAdded(timestamp: Long) {
        val message = _state.value.chatHistory.firstOrNull { it.timestamp == timestamp }
        val response = parseFoodAnalysis(message?.foodAnalysisJson)
        if (response != null) {
            saveMealToDiary(timestamp, response)
        } else {
            updateState { state ->
                val savedAt = System.currentTimeMillis()
                state.copy(chatHistory = state.chatHistory.map {
                    if (it.timestamp == timestamp) it.copy(isAddedToDiary = true, diarySavedAt = savedAt) else it
                })
            }
        }
    }

    private fun cleanupOldMessages() {
        val thirtyDaysAgo = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)
        updateState { state ->
            state.copy(chatHistory = state.chatHistory.filter { it.timestamp > thirtyDaysAgo })
        }
    }

    suspend fun checkHealthPermissions(): Boolean {
        val client = healthConnectClient ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            Log.d("HealthConnect", "Granted: $granted")
            // Do not require every Health Connect data type to be granted. On Android 13
            // users often enable only Steps first, while Sleep may remain disabled because
            // there is no sleep source or it was not selected in Health Connect. Sync works
            // with partial grants below via canReadSteps/canReadSleep checks.
            requiredHealthPermissions.any { permission -> granted.contains(permission) }
        } catch (e: Exception) {
            Log.e("HealthConnect", "Error checking permissions", e)
            false
        }
    }

    suspend fun syncHealthConnectData() {
        checkDayChanged()
        val client = healthConnectClient ?: return
        val granted = try {
            client.permissionController.getGrantedPermissions()
        } catch (e: Exception) {
            emptySet()
        }

        try {
            val now = Instant.now()
            val zoneId = TimeZone.getDefault().toZoneId()
            val startOfDay = now.atZone(zoneId).toLocalDate().atStartOfDay(zoneId).toInstant()
            val sleepWindowStart = startOfDay.minus(Duration.ofHours(12))
            val vitalsWindowStart = now.minus(Duration.ofHours(36))

            var updatedSteps = _state.value.stats.steps
            var updatedSleep = _state.value.stats.sleepHours
            var sleepEfficiency: Float? = null
            var awakeMinutes: Int? = null
            var sleepStartEpochMillis: Long? = null
            var sleepEndEpochMillis: Long? = null
            var hrvRmssdMs: Double? = null
            var restingHeartRateBpm: Int? = null

            val canReadSteps = granted.contains(stepsHealthPermission)
            val canReadSleep = granted.contains(sleepHealthPermission)
            val canReadHrv = granted.contains(hrvHealthPermission)
            val canReadRestingHr = granted.contains(restingHrHealthPermission)

            if (!canReadSteps && !canReadSleep && !canReadHrv && !canReadRestingHr) {
                Log.w("HealthConnect", "No Health Connect permissions granted. Skipping sync.")
                return
            }

            if (canReadSteps) {
                try {
                    // Health Connect applies user-selected data-origin priorities and
                    // deduplicates overlapping phone/watch records for aggregated steps.
                    val aggregate = client.aggregate(
                        AggregateRequest(
                            metrics = setOf(StepsRecord.COUNT_TOTAL),
                            timeRangeFilter = TimeRangeFilter.between(startOfDay, now)
                        )
                    )
                    updatedSteps = (aggregate[StepsRecord.COUNT_TOTAL] ?: 0L)
                        .coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
                } catch (e: SecurityException) {
                    Log.w("HealthConnect", "Steps permission was not available during read", e)
                } catch (e: Exception) {
                    Log.w("HealthConnect", "Steps sync failed: ${e.message}")
                }
            }

            if (canReadSleep) {
                try {
                    // Use the provider's deduplicated duration, never a sum of raw
                    // sleep sessions contributed by multiple trackers.
                    val aggregate = client.aggregate(
                        AggregateRequest(
                            metrics = setOf(SleepSessionRecord.SLEEP_DURATION_TOTAL),
                            timeRangeFilter = TimeRangeFilter.between(sleepWindowStart, now)
                        )
                    )
                    // No tracker record is different from a measured zero. Preserve
                    // a manual sleep check-in when Health Connect has no source.
                    aggregate[SleepSessionRecord.SLEEP_DURATION_TOTAL]?.let { duration ->
                        updatedSleep = (duration.toMinutes() / 60f).coerceIn(0f, 12f)
                    }
                } catch (e: SecurityException) {
                    Log.w("HealthConnect", "Sleep permission was not available during read", e)
                } catch (e: Exception) {
                    Log.w("HealthConnect", "Sleep sync failed: ${e.message}")
                }

                // Stages are optional metadata. Derive efficiency from one latest
                // session, so overlapping watch/phone sessions cannot inflate it.
                // A failure here must not discard a successful aggregate above.
                try {
                    val sessions = mutableListOf<SleepSessionRecord>()
                    var token: String? = null
                    do {
                        val page = client.readRecords(
                            ReadRecordsRequest(
                                recordType = SleepSessionRecord::class,
                                timeRangeFilter = TimeRangeFilter.between(sleepWindowStart, now),
                                pageToken = token,
                            )
                        )
                        sessions += page.records
                        token = page.pageToken
                    } while (token != null)
                    val latest = sessions.maxWithOrNull(
                        compareBy<SleepSessionRecord> { it.endTime }.thenBy {
                            Duration.between(it.startTime, it.endTime).toMillis()
                        }
                    )
                    latest?.let { session ->
                        val totalMinutes = Duration.between(session.startTime, session.endTime)
                            .toMinutes().coerceAtLeast(0)
                        val awake = session.stages.filter { stage ->
                            stage.stage == SleepSessionRecord.STAGE_TYPE_AWAKE ||
                                stage.stage == SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED ||
                                stage.stage == SleepSessionRecord.STAGE_TYPE_OUT_OF_BED
                        }.sumOf { stage ->
                            Duration.between(stage.startTime, stage.endTime).toMinutes().coerceAtLeast(0)
                        }.coerceAtMost(totalMinutes)
                        if (totalMinutes > 0 && session.stages.isNotEmpty()) {
                            sleepEfficiency = ((totalMinutes - awake) * 100f / totalMinutes).coerceIn(0f, 100f)
                            awakeMinutes = awake.toInt()
                        }
                        sleepStartEpochMillis = session.startTime.toEpochMilli()
                        sleepEndEpochMillis = session.endTime.toEpochMilli()
                    }
                } catch (e: SecurityException) {
                    Log.w("HealthConnect", "Sleep detail permission unavailable", e)
                } catch (e: Exception) {
                    Log.w("HealthConnect", "Sleep details unavailable: ${e.message}")
                }
            }

            if (canReadHrv) {
                try {
                    val hrvResponse = client.readRecords(
                        ReadRecordsRequest(
                            recordType = HeartRateVariabilityRmssdRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(vitalsWindowStart, now)
                        )
                    )
                    val values = hrvResponse.records
                        .map { it.heartRateVariabilityMillis }
                        .filter { it in 5.0..300.0 }
                    if (values.isNotEmpty()) hrvRmssdMs = values.average()
                } catch (e: SecurityException) {
                    Log.w("HealthConnect", "HRV permission was not available during read", e)
                } catch (e: Exception) {
                    Log.w("HealthConnect", "HRV sync failed: ${e.message}")
                }
            }

            if (canReadRestingHr) {
                try {
                    val rhrResponse = client.readRecords(
                        ReadRecordsRequest(
                            recordType = RestingHeartRateRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(vitalsWindowStart, now)
                        )
                    )
                    val values = rhrResponse.records
                        .map { it.beatsPerMinute.toInt() }
                        .filter { it in 30..220 }
                    if (values.isNotEmpty()) restingHeartRateBpm = values.average().roundToInt()
                } catch (e: SecurityException) {
                    Log.w("HealthConnect", "Resting HR permission was not available during read", e)
                } catch (e: Exception) {
                    Log.w("HealthConnect", "Resting HR sync failed: ${e.message}")
                }
            }

            updateState { state ->
                // A slow sync crossing local midnight must not write yesterday's
                // activity into the newly reset day.
                if (state.stats.date != now.atZone(zoneId).toLocalDate().toString()) return@updateState state
                val updatedStats = state.stats.copy(
                    steps = updatedSteps,
                    sleepHours = updatedSleep.coerceAtMost(12f)
                )
                val healthDate = updatedStats.date.ifBlank { getTodayDate() }
                val updatedStatHistory = upsertStatSnapshot(state.statHistory, updatedStats.copy(date = healthDate))
                val trainingSummary = PawTrainingLoadEngine.summarize(
                    profile = state.profile,
                    date = healthDate,
                    todayStats = updatedStats.copy(date = healthDate),
                    history = updatedStatHistory,
                )
                val snapshot = PawHealthEngine.evaluate(
                    profile = state.profile,
                    date = healthDate,
                    raw = PawHealthRawMetrics(
                        sleepHours = updatedStats.sleepHours,
                        sleepEfficiencyPercent = sleepEfficiency,
                        awakeMinutes = awakeMinutes,
                        sleepStartEpochMillis = sleepStartEpochMillis,
                        sleepEndEpochMillis = sleepEndEpochMillis,
                        hrvRmssdMs = hrvRmssdMs,
                        restingHeartRateBpm = restingHeartRateBpm,
                    ),
                    history = state.pawHealthHistory,
                    activeMinutesToday = updatedStats.activeMinutes,
                    training = trainingSummary,
                )
                state.copy(
                    stats = updatedStats,
                    statHistory = updatedStatHistory,
                    pawHealth = snapshot,
                    pawHealthHistory = PawHealthEngine.upsertHistory(state.pawHealthHistory, snapshot),
                )
            }
        } catch (e: Exception) {
            Log.e("PhoneRepository", "Health Connect Sync Error: ${e.message}")
        }
    }

    fun recordMovementFromWatch(lat: Double, lng: Double) = updateState { state ->
        if (!lat.isFinite() || !lng.isFinite() || lat !in -90.0..90.0 || lng !in -180.0..180.0 || (lat == 0.0 && lng == 0.0)) return@updateState state

        val gridSize = 0.0005 
        val q = (lat / gridSize).toInt()
        val r = (lng / gridSize).toInt()
        val newCell = TerritoryCell(q, r, state.appearance.name, state.appearance.name)
        val isNew = state.territories.none { it.q == q && it.r == r }
        
        state.copy(
            territories = if (isNew) (state.territories + newCell).takeLast(10000) else state.territories,
            lastLat = lat,
            lastLng = lng,
            progress = state.progress
        )
    }

    fun syncNow() {
        checkDayChanged()
        scope.launch {
            try {
                syncRepository.pushState(buildPayload(_state.value))
            } catch (e: Exception) {
                Log.e("Sync", "Wearable API not ready", e)
            }
        }
    }

    fun addMeal(
        calories: Int, protein: Int, carbs: Int, fat: Int, isHealthy: Boolean,
        dishName: String = "",
    ) = updateState { state ->
        val savedAt = System.currentTimeMillis()
        val entry = MealDiaryEntry(
            id = "manual_${UUID.randomUUID()}",
            date = getTodayDate(),
            savedAt = savedAt,
            dishName = dishName.trim().take(160).ifBlank {
                uiTranslate(state.language, "Meal")
            },
            calories = calories.coerceIn(0, 10_000),
            proteinG = protein.coerceIn(0, 1_000),
            carbsG = carbs.coerceIn(0, 2_000),
            fatG = fat.coerceIn(0, 1_000),
            isHealthy = isHealthy,
        )
        state.copy(
            stats = state.stats.copy(
                caloriesEaten = (state.stats.caloriesEaten.toLong() + entry.calories).coerceIn(0L, 100_000L).toInt(),
                proteinG = (state.stats.proteinG.toLong() + entry.proteinG).coerceIn(0L, 10_000L).toInt(),
                carbsG = (state.stats.carbsG.toLong() + entry.carbsG).coerceIn(0L, 20_000L).toInt(),
                fatG = (state.stats.fatG.toLong() + entry.fatG).coerceIn(0L, 10_000L).toInt(),
            ),
            mealDiary = (state.mealDiary + entry).sortedBy { it.savedAt }.takeLast(1000),
        )
    }

    fun selectSpirit(spiritType: SpiritType) = updateState {
        it.copy(rpgMeta = it.rpgMeta.copy(selectedSpirit = spiritType))
    }

    // A getter is safe during _state initialization, before later property initializers run.
    private val maxBuildingLevel get() = 7

    private fun tribeCostMultiplier(level: Int): Int = when (level.coerceIn(1, maxBuildingLevel)) {
        1 -> 1
        2 -> 5
        3 -> 10
        4 -> 20
        5 -> 40
        6 -> 80
        else -> 150
    }

    private fun storageCapacityForLevel(level: Int): Int = when (level.coerceIn(0, maxBuildingLevel)) {
        0 -> 25
        1 -> 100
        2 -> 250
        3 -> 500
        4 -> 1_000
        5 -> 2_000
        6 -> 4_000
        else -> 7_500
    }

    private fun materialCapacity(meta: RpgMetaState): Int = storageCapacityForLevel(if (meta.storageBuilt) meta.storageLevel else 0)

    private fun clampMaterialResources(meta: RpgMetaState): RpgMetaState {
        val capacity = materialCapacity(meta)
        return MaterialRetentionRules.normalize(meta).copy(
            hunterTrainingLevel = meta.hunterTrainingLevel.coerceIn(0, 5),
            rewardedActionsWatchedToday = meta.rewardedActionsWatchedToday.coerceIn(0, 50),
            moonSeeds = meta.moonSeeds.coerceIn(0, 99),
            bloodSeeds = meta.bloodSeeds.coerceIn(0, 99),
            frostSeeds = meta.frostSeeds.coerceIn(0, 99),
            moonHerb = meta.moonHerb.coerceIn(0, capacity),
            bloodHerb = meta.bloodHerb.coerceIn(0, capacity),
            frostHerb = meta.frostHerb.coerceIn(0, capacity),
            gardenPlots = meta.gardenPlots.take(6).let { plots ->
                if (plots.size >= 6) plots else plots + List(6 - plots.size) { GardenPlotState() }
            },
        ).let { normalizeRewardedActionCounter(it) }.let(WorkshopRules::normalize)
    }

    /** A run owns one immutable loadout and at most one potion, committed together. */
    @Synchronized
    fun beginWorkshopRun(runId: String): WorkshopRunPreparation? {
        checkDayChanged()
        val current = clampMaterialResources(_state.value.rpgMeta)
        WorkshopRules.runPreparation(current, runId)?.let { return it }
        val next = WorkshopRules.startRun(current, runId) ?: return null
        val preparation = WorkshopRules.runPreparation(next, runId) ?: return null
        val result = updateDurably("workshop:$runId:prepare") { it.copy(rpgMeta = next) }
        if (result == ProgressWriteResult.FAILED) return null
        // A receipt without a retained snapshot must never reconstruct a free potion.
        return WorkshopRules.runPreparation(_state.value.rpgMeta, runId)
            ?.takeIf { it == preparation }
    }

    @Synchronized
    private fun updateWorkshop(transform: (RpgMetaState) -> RpgMetaState): ProgressWriteResult {
        checkDayChanged()
        val current = clampMaterialResources(_state.value.rpgMeta)
        val next = clampMaterialResources(transform(current))
        if (next == current) return ProgressWriteResult.FAILED
        return updateDurably(null) { it.copy(rpgMeta = next) }
    }

    fun upgradeForgeItem(itemId: String): ProgressWriteResult = updateWorkshop { WorkshopRules.upgrade(it, itemId) }
    fun equipForgeItem(itemId: String): ProgressWriteResult = updateWorkshop { WorkshopRules.equip(it, itemId) }
    fun preparePotion(potionId: String): ProgressWriteResult = updateWorkshop { WorkshopRules.preparePotion(it, potionId) }
    fun selectWorkshopClass(combatKit: CombatKit): ProgressWriteResult = updateWorkshop { it.copy(activeCombatKit = combatKit) }

    private val workshopGearIds = setOf(
        "iron_sword", "warden_breaker", "scout_armor", "guardian_plate",
        "ember_staff", "lunar_wand", "astral_robe", "frostweave_mantle",
    )

    private fun canonicalPotionId(id: String): String = WorkshopRules.canonicalPotionId(id)

    private fun removeConsumedPotions(source: List<String>, consumedPotionIds: List<String>): List<String> {
        if (consumedPotionIds.isEmpty()) return source
        val remaining = source.toMutableList()
        consumedPotionIds.forEach { potionId -> remaining.remove(potionId) }
        return remaining
    }

    fun saveRpgRun(
        bestTimeSeconds: Int,
        kills: Int,
        crystals: Int,
        highestWave: Int,
        wood: Int = 0,
        slime: Int = 0,
        stone: Int = 0,
        ironScrap: Int = 0,
        runeDust: Int = 0,
        spiritShard: Int = 0,
        toxicSpores: Int = 0,
        graveBone: Int = 0,
        wardenSeal: Int = 0,
        swampHeart: Int = 0,
        lichSigil: Int = 0,
        ratLordDefeated: Boolean = false,
        moonfangHunterDefeated: Boolean = false,
        consumedPotionIds: List<String> = emptyList(),
        rewardId: String? = null,
        fallenHero: FallenHeroSnapshot? = null,
        defeatedEchoId: String? = null,
    ): ProgressWriteResult = updateDurably(rewardId) { state ->
        val current = clampMaterialResources(state.rpgMeta)
        val capacity = MaterialRetentionRules.limit(current)
        fun safeDelta(value: Int): Int = value.coerceIn(0, capacity)
        val runId = rewardId?.removeSuffix(":complete")
        val hasWorkshopPreparation = runId != null && WorkshopRules.runPreparation(current, runId) != null
        // Old completed 0.11 results can still await delivery during an update. Only
        // those results consume their old actually-used stock at delivery time.
        val oldConsumedPotions = if (hasWorkshopPreparation) emptyList()
            else consumedPotionIds.map(::canonicalPotionId)
        val seedDrops = WorkshopMonsterLoot.seedCounts(kills, current.totalKills)
        val updatedMeta = current.copy(
            bestTimeSeconds = maxOf(current.bestTimeSeconds, bestTimeSeconds.coerceIn(0, 100_000_000)),
            totalRuns = boundedAdd(current.totalRuns, 1, 1_000_000_000),
            totalKills = boundedAdd(current.totalKills, kills, 1_000_000_000),
            crystals = boundedAdd(current.crystals, crystals, 1_000_000_000),
            highestWave = maxOf(current.highestWave, highestWave.coerceIn(0, 100_000_000)),
            wood = (current.wood + safeDelta(wood)).coerceAtMost(capacity),
            slime = (current.slime + safeDelta(slime)).coerceAtMost(capacity),
            stone = (current.stone + safeDelta(stone)).coerceAtMost(capacity),
            ironScrap = (current.ironScrap + safeDelta(ironScrap)).coerceAtMost(capacity),
            runeDust = (current.runeDust + safeDelta(runeDust)).coerceAtMost(capacity),
            spiritShard = (current.spiritShard + safeDelta(spiritShard)).coerceAtMost(capacity),
            toxicSpores = (current.toxicSpores + safeDelta(toxicSpores)).coerceAtMost(capacity),
            graveBone = (current.graveBone + safeDelta(graveBone)).coerceAtMost(capacity),
            wardenSeal = (current.wardenSeal + safeDelta(wardenSeal)).coerceAtMost(capacity),
            swampHeart = (current.swampHeart + safeDelta(swampHeart)).coerceAtMost(capacity),
            lichSigil = (current.lichSigil + safeDelta(lichSigil)).coerceAtMost(capacity),
            ratLordDefeated = current.ratLordDefeated || ratLordDefeated,
            moonfangHunterDefeated = current.moonfangHunterDefeated || moonfangHunterDefeated,
            brewedPotionIds = removeConsumedPotions(current.brewedPotionIds, oldConsumedPotions),
            moonSeeds = boundedAdd(current.moonSeeds, seedDrops["moonSeeds"] ?: 0, 99),
            bloodSeeds = boundedAdd(current.bloodSeeds, seedDrops["bloodSeeds"] ?: 0, 99),
            frostSeeds = boundedAdd(current.frostSeeds, seedDrops["frostSeeds"] ?: 0, 99),
            hunterScoutBuffActive = false,
        )
        state.copy(
            rpgMeta = updatedMeta,
            fallenHero = fallenHero?.let(EchoRules::normalize) ?: state.fallenHero,
            defeatedEchoId = defeatedEchoId?.take(128) ?: state.defeatedEchoId,
        )
    }

    /** Select only already unlocked maps; selecting never creates or resumes a live run. */
    @Synchronized
    fun selectExpeditionLevel(levelId: Int): ProgressWriteResult {
        val campaign = ExpeditionRules.normalizeCampaign(_state.value.expedition)
        if (levelId !in 1..campaign.unlockedLevelId) return ProgressWriteResult.FAILED
        if (campaign.selectedLevelId == levelId) return ProgressWriteResult.ALREADY_APPLIED
        return updateDurably(null) { it.copy(expedition = campaign.copy(selectedLevelId = levelId)) }
    }

    /** Rewards, latest echo, unlocks and both receipt ledgers commit in the same atomic blob. */
    @Synchronized
    fun finishExpedition(result: ExpeditionResult): ProgressWriteResult {
        if (!result.valid() || result.generation != progressGeneration) return ProgressWriteResult.FAILED
        val campaign = ExpeditionRules.normalizeCampaign(_state.value.expedition)
        if (result.levelId > campaign.unlockedLevelId) return ProgressWriteResult.FAILED
        if (result.runId in campaign.appliedResultIds) return ProgressWriteResult.ALREADY_APPLIED
        return try {
            // Validate inventory limits before the transform; an overflowing result remains pending.
            ExpeditionEconomy.apply(_state.value, result)
            updateDurably("expedition:${result.runId}:complete") { ExpeditionEconomy.apply(it, result) }
        } catch (_: IllegalArgumentException) {
            ProgressWriteResult.FAILED
        }
    }

    /** Echo retirement survives a process close without becoming an in-map checkpoint. */
    @Synchronized
    fun retireExpeditionEcho(echoId: String, expectedGeneration: Long = progressGeneration): ProgressWriteResult {
        if (expectedGeneration != progressGeneration || !echoId.matches(Regex("[A-Za-z0-9_-]{1,128}"))) return ProgressWriteResult.FAILED
        val campaign = ExpeditionRules.normalizeCampaign(_state.value.expedition)
        if (campaign.latestEcho?.id != echoId) return ProgressWriteResult.ALREADY_APPLIED
        return updateDurably("expedition:echo:$echoId:defeated") {
            if (it.expedition.latestEcho?.id == echoId) it.copy(expedition = it.expedition.copy(latestEcho = null)) else it
        }
    }

    fun saveFallenHero(snapshot: FallenHeroSnapshot): ProgressWriteResult {
        val normalized = EchoRules.normalize(snapshot)
        if (normalized.id.isBlank()) return ProgressWriteResult.FAILED
        return updateDurably("fallen:${normalized.id}") { it.copy(fallenHero = normalized, defeatedEchoId = "") }
    }

    fun retireFallenHero(id: String): ProgressWriteResult {
        if (id.isBlank() || id.length > 128) return ProgressWriteResult.FAILED
        return updateDurably("echo:$id:defeated") { it.copy(defeatedEchoId = id) }
    }

    fun grantRogStageMaterials(
        mapLabel: String,
        rare: Boolean,
        rewardId: String? = null,
        enemyIds: List<String> = emptyList(),
    ): ProgressWriteResult = updateDurably(rewardId) { state ->
        val meta = clampMaterialResources(state.rpgMeta)
        val capacity = MaterialRetentionRules.limit(meta)
        val loot = WorkshopMonsterLoot.forEnemies(enemyIds, rare)
        fun gain(current: Int, id: String) = boundedAdd(current, loot[id] ?: 0, capacity)
        val updated = meta.copy(
            totalKills = boundedAdd(meta.totalKills, enemyIds.take(32).count(WorkshopMonsterLoot::isKnownEnemy), 1_000_000_000),
            wood = gain(meta.wood, "wood"), slime = gain(meta.slime, "slime"),
            stone = gain(meta.stone, "stone"), ironScrap = gain(meta.ironScrap, "ironScrap"),
            runeDust = gain(meta.runeDust, "runeDust"), spiritShard = gain(meta.spiritShard, "spiritShard"),
            toxicSpores = gain(meta.toxicSpores, "toxicSpores"), graveBone = gain(meta.graveBone, "graveBone"),
            wardenSeal = gain(meta.wardenSeal, "wardenSeal"), swampHeart = gain(meta.swampHeart, "swampHeart"),
            lichSigil = gain(meta.lichSigil, "lichSigil"),
        )
        state.copy(rpgMeta = clampMaterialResources(updated))
    }

    fun grantRogSeedDrop(mapLabel: String, rare: Boolean, rewardId: String? = null): ProgressWriteResult = updateDurably(rewardId) { state ->
        val meta = clampMaterialResources(state.rpgMeta)
        val normalizedMap = mapLabel.lowercase(Locale.getDefault())
        val amount = if (rare) 2 else 1
        val seedType = when {
            "dead" in normalizedMap || "lake" in normalizedMap -> "frost"
            "nightmare" in normalizedMap || "forest" in normalizedMap -> if ((meta.totalRuns + meta.totalKills) % 2 == 0) "blood" else "moon"
            else -> listOf("moon", "blood", "frost")[(meta.totalRuns + meta.totalKills) % 3]
        }
        val updated = when (seedType) {
            "blood" -> meta.copy(bloodSeeds = (meta.bloodSeeds + amount).coerceAtMost(99))
            "frost" -> meta.copy(frostSeeds = (meta.frostSeeds + amount).coerceAtMost(99))
            else -> meta.copy(moonSeeds = (meta.moonSeeds + amount).coerceAtMost(99))
        }
        state.copy(rpgMeta = clampMaterialResources(updated))
    }

    fun completeRogBoardRun(mapLabel: String, heroLevel: Int, rewardId: String? = null): ProgressWriteResult = updateDurably(rewardId) { state ->
        val meta = clampMaterialResources(state.rpgMeta)
        val capacity = MaterialRetentionRules.limit(meta)
        val nextRun = boundedAdd(meta.totalRuns, 1, 1_000_000_000)
        val levelBonus = heroLevel.coerceIn(1, 12)
        val harvestBonus = if (meta.druidBlessingId == "harvest") 1 else 0
        val normalizedMap = mapLabel.lowercase(Locale.getDefault())
        val seedType = when {
            "dead" in normalizedMap || "lake" in normalizedMap -> "frost"
            "nightmare" in normalizedMap || "forest" in normalizedMap -> if (nextRun % 2 == 0) "blood" else "moon"
            else -> listOf("moon", "blood", "frost")[nextRun % 3]
        }
        var updated = meta.copy(
            totalRuns = nextRun,
            highestWave = maxOf(meta.highestWave, levelBonus),
            wood = (meta.wood + 3 + levelBonus / 3).coerceAtMost(capacity),
            stone = (meta.stone + 2 + levelBonus / 4).coerceAtMost(capacity),
            ironScrap = (meta.ironScrap + 1 + levelBonus / 5).coerceAtMost(capacity),
            druidBlessingId = "",
            hunterScoutBuffActive = false,
        )
        val seedAmount = 1 + harvestBonus
        updated = when (seedType) {
            "blood" -> updated.copy(bloodSeeds = (updated.bloodSeeds + seedAmount).coerceAtMost(99))
            "frost" -> updated.copy(frostSeeds = (updated.frostSeeds + seedAmount).coerceAtMost(99))
            else -> updated.copy(moonSeeds = (updated.moonSeeds + seedAmount).coerceAtMost(99))
        }
        state.copy(rpgMeta = clampMaterialResources(updated))
    }

    fun plantGardenSeed(plotIndex: Int, seedId: String) = updateState { state ->
        val meta = clampMaterialResources(state.rpgMeta)
        if (plotIndex !in 0..5) return@updateState state
        val plots = meta.gardenPlots.toMutableList()
        if (plots.getOrNull(plotIndex)?.seedId?.isNotBlank() == true) return@updateState state
        val growthRuns = when (seedId) {
            "moon" -> 1
            "blood" -> 2
            "frost" -> 2
            else -> return@updateState state
        }
        val hasSeed = when (seedId) {
            "moon" -> meta.moonSeeds > 0
            "blood" -> meta.bloodSeeds > 0
            else -> meta.frostSeeds > 0
        }
        if (!hasSeed) return@updateState state
        plots[plotIndex] = GardenPlotState(seedId = seedId, plantedAtRun = meta.totalRuns, readyAtRun = meta.totalRuns + growthRuns)
        val updated = when (seedId) {
            "moon" -> meta.copy(moonSeeds = meta.moonSeeds - 1, gardenPlots = plots)
            "blood" -> meta.copy(bloodSeeds = meta.bloodSeeds - 1, gardenPlots = plots)
            else -> meta.copy(frostSeeds = meta.frostSeeds - 1, gardenPlots = plots)
        }
        state.copy(rpgMeta = clampMaterialResources(updated))
    }

    fun harvestGardenPlot(plotIndex: Int) = updateState { state ->
        val meta = clampMaterialResources(state.rpgMeta)
        if (plotIndex !in 0..5) return@updateState state
        val plot = meta.gardenPlots.getOrNull(plotIndex) ?: return@updateState state
        if (plot.seedId.isBlank() || meta.totalRuns < plot.readyAtRun) return@updateState state
        val cropCount = when (plot.seedId) {
            "moon" -> meta.moonHerb
            "blood" -> meta.bloodHerb
            "frost" -> meta.frostHerb
            else -> return@updateState state
        }
        if (cropCount >= materialCapacity(meta)) return@updateState state
        val plots = meta.gardenPlots.toMutableList().also { it[plotIndex] = GardenPlotState() }
        val yield = 2
        val updated = when (plot.seedId) {
            "moon" -> meta.copy(moonHerb = meta.moonHerb + yield, gardenPlots = plots)
            "blood" -> meta.copy(bloodHerb = meta.bloodHerb + yield, gardenPlots = plots)
            "frost" -> meta.copy(frostHerb = meta.frostHerb + yield, gardenPlots = plots)
            else -> meta.copy(gardenPlots = plots)
        }
        state.copy(rpgMeta = clampMaterialResources(updated))
    }

    fun brewGardenPotion(potionId: String): ProgressWriteResult =
        updateWorkshop { WorkshopRules.brew(it, canonicalPotionId(potionId)) }

    fun startHunterMission(missionId: String) = updateState { state ->
        val meta = clampMaterialResources(state.rpgMeta)
        if (!meta.ratLordDefeated || meta.hunterMissionId.isNotBlank()) return@updateState state
        val durationMs = when (missionId) {
            "forest" -> 60L * 60L * 1000L
            "quarry" -> 4L * 60L * 60L * 1000L
            "deep_hunt" -> 8L * 60L * 60L * 1000L
            else -> return@updateState state
        }
        state.copy(rpgMeta = meta.copy(hunterMissionId = missionId, hunterMissionEndAt = System.currentTimeMillis() + durationMs))
    }

    fun claimHunterMission() = updateState { state ->
        val meta = clampMaterialResources(state.rpgMeta)
        if (meta.hunterMissionId.isBlank() || System.currentTimeMillis() < meta.hunterMissionEndAt) return@updateState state
        val capacity = MaterialRetentionRules.limit(meta)
        val level = meta.hunterTrainingLevel.coerceIn(0, 5)
        val updated = when (meta.hunterMissionId) {
            "forest" -> meta.copy(
                wood = (meta.wood + 8 + level * 2).coerceAtMost(capacity),
                toxicSpores = (meta.toxicSpores + 2 + level).coerceAtMost(capacity),
                moonSeeds = (meta.moonSeeds + if (level >= 2) 1 else 0).coerceAtMost(99),
            )
            "quarry" -> meta.copy(
                stone = (meta.stone + 12 + level * 3).coerceAtMost(capacity),
                ironScrap = (meta.ironScrap + 6 + level * 2).coerceAtMost(capacity),
            )
            "deep_hunt" -> meta.copy(
                wood = (meta.wood + 10 + level * 2).coerceAtMost(capacity),
                ironScrap = (meta.ironScrap + 8 + level * 2).coerceAtMost(capacity),
                spiritShard = (meta.spiritShard + 1 + level / 2).coerceAtMost(capacity),
                bloodSeeds = (meta.bloodSeeds + if (level >= 3) 1 else 0).coerceAtMost(99),
            )
            else -> meta
        }.copy(hunterMissionId = "", hunterMissionEndAt = 0L)
        state.copy(rpgMeta = clampMaterialResources(updated))
    }

    fun selectDruidBlessing(blessingId: String) = updateState { state ->
        val meta = clampMaterialResources(state.rpgMeta)
        if (!meta.moonfangHunterDefeated) return@updateState state
        val safeId = blessingId.takeIf { it in setOf("life", "power", "wind", "harvest") } ?: ""
        state.copy(rpgMeta = meta.copy(druidBlessingId = safeId))
    }

    fun buildStorage() = updateState { state ->
        val meta = clampMaterialResources(state.rpgMeta)
        val nextLevel = if (meta.storageBuilt) meta.storageLevel + 1 else 1
        if (nextLevel > maxBuildingLevel) return@updateState state.copy(rpgMeta = meta)
        val mul = tribeCostMultiplier(nextLevel)
        val woodCost = 10 * mul
        val slimeCost = 5 * mul
        if (meta.wood < woodCost || meta.slime < slimeCost) return@updateState state.copy(rpgMeta = meta)
        state.copy(
            rpgMeta = clampMaterialResources(
                meta.copy(
                    storageBuilt = true,
                    storageLevel = nextLevel,
                    wood = meta.wood - woodCost,
                    slime = meta.slime - slimeCost,
                )
            )
        )
    }

    fun buildForge() = updateState { state ->
        val meta = clampMaterialResources(state.rpgMeta)
        val blacksmithRescued = com.example.activitypet.engine.WorkshopRules.forgeUnlocked(meta)
        val nextLevel = if (meta.forgeBuilt) meta.forgeLevel + 1 else 1
        if (!blacksmithRescued || nextLevel > maxBuildingLevel) return@updateState state.copy(rpgMeta = meta)
        val mul = tribeCostMultiplier(nextLevel)
        val woodCost = 25 * mul
        val stoneCost = 10 * mul
        val ironCost = 5 * mul
        if (meta.wood < woodCost || meta.stone < stoneCost || meta.ironScrap < ironCost) {
            return@updateState state.copy(rpgMeta = meta)
        }
        state.copy(
            rpgMeta = clampMaterialResources(
                meta.copy(
                    forgeBuilt = true,
                    forgeLevel = nextLevel,
                    wood = meta.wood - woodCost,
                    stone = meta.stone - stoneCost,
                    ironScrap = meta.ironScrap - ironCost,
                )
            )
        )
    }

    fun buildAlchemy() = updateState { state ->
        val meta = clampMaterialResources(state.rpgMeta)
        val alchemistRescued = com.example.activitypet.engine.WorkshopRules.alchemyUnlocked(meta)
        val nextLevel = if (meta.alchemyBuilt) meta.alchemyLevel + 1 else 1
        if (!alchemistRescued || nextLevel > maxBuildingLevel) return@updateState state.copy(rpgMeta = meta)
        val mul = tribeCostMultiplier(nextLevel)
        val woodCost = 20 * mul
        val slimeCost = 10 * mul
        val sporeCost = 5 * mul
        if (meta.wood < woodCost || meta.slime < slimeCost || meta.toxicSpores < sporeCost) {
            return@updateState state.copy(rpgMeta = meta)
        }
        state.copy(
            rpgMeta = clampMaterialResources(
                meta.copy(
                    alchemyBuilt = true,
                    alchemyLevel = nextLevel,
                    wood = meta.wood - woodCost,
                    slime = meta.slime - slimeCost,
                    toxicSpores = meta.toxicSpores - sporeCost,
                )
            )
        )
    }

    fun buildEnchanter() = updateState { state ->
        val meta = clampMaterialResources(state.rpgMeta)
        val enchanterRescued = meta.lichSigil > 0
        val nextLevel = if (meta.enchanterBuilt) meta.enchanterLevel + 1 else 1
        if (!enchanterRescued || nextLevel > maxBuildingLevel) return@updateState state.copy(rpgMeta = meta)
        val mul = tribeCostMultiplier(nextLevel)
        val woodCost = 30 * mul
        val stoneCost = 15 * mul
        val runeCost = 10 * mul
        if (meta.wood < woodCost || meta.stone < stoneCost || meta.runeDust < runeCost) {
            return@updateState state.copy(rpgMeta = meta)
        }
        state.copy(
            rpgMeta = clampMaterialResources(
                meta.copy(
                    enchanterBuilt = true,
                    enchanterLevel = nextLevel,
                    wood = meta.wood - woodCost,
                    stone = meta.stone - stoneCost,
                    runeDust = meta.runeDust - runeCost,
                )
            )
        )
    }

    private fun hasMaterials(
        meta: RpgMetaState,
        wood: Int = 0,
        slime: Int = 0,
        stone: Int = 0,
        ironScrap: Int = 0,
        runeDust: Int = 0,
        spiritShard: Int = 0,
        toxicSpores: Int = 0,
        wardenSeal: Int = 0,
        swampHeart: Int = 0,
        lichSigil: Int = 0,
    ): Boolean = meta.wood >= wood &&
        meta.slime >= slime &&
        meta.stone >= stone &&
        meta.ironScrap >= ironScrap &&
        meta.runeDust >= runeDust &&
        meta.spiritShard >= spiritShard &&
        meta.toxicSpores >= toxicSpores &&
        meta.wardenSeal >= wardenSeal &&
        meta.swampHeart >= swampHeart &&
        meta.lichSigil >= lichSigil

    private fun spendMaterials(
        meta: RpgMetaState,
        wood: Int = 0,
        slime: Int = 0,
        stone: Int = 0,
        ironScrap: Int = 0,
        runeDust: Int = 0,
        spiritShard: Int = 0,
        toxicSpores: Int = 0,
        wardenSeal: Int = 0,
        swampHeart: Int = 0,
        lichSigil: Int = 0,
    ): RpgMetaState = meta.copy(
        wood = meta.wood - wood,
        slime = meta.slime - slime,
        stone = meta.stone - stone,
        ironScrap = meta.ironScrap - ironScrap,
        runeDust = meta.runeDust - runeDust,
        spiritShard = meta.spiritShard - spiritShard,
        toxicSpores = meta.toxicSpores - toxicSpores,
        wardenSeal = meta.wardenSeal - wardenSeal,
        swampHeart = meta.swampHeart - swampHeart,
        lichSigil = meta.lichSigil - lichSigil,
    )

    fun craftForgeItem(itemId: String): ProgressWriteResult {
        if (itemId in workshopGearIds) return updateWorkshop { WorkshopRules.craft(it, itemId) }
        return updateWorkshop { meta ->
            // Existing passive charms remain owned and craftable; class gear uses slots.
            if (!meta.forgeBuilt || itemId in meta.craftedForgeItemIds) return@updateWorkshop meta
            val canCraft = when (itemId) {
                "boss_hunter_charm" -> meta.forgeLevel >= 1 && hasMaterials(meta, ironScrap = 10, spiritShard = 2, wardenSeal = 1)
                "iron_fang_ring" -> meta.forgeLevel >= 2 && hasMaterials(meta, stone = 25, ironScrap = 16, spiritShard = 3)
                "champion_mark" -> meta.forgeLevel >= 4 && hasMaterials(meta, ironScrap = 48, runeDust = 14, spiritShard = 8)
                else -> false
            }
            if (!canCraft) return@updateWorkshop meta
            val paid = when (itemId) {
                "boss_hunter_charm" -> spendMaterials(meta, ironScrap = 10, spiritShard = 2, wardenSeal = 1)
                "iron_fang_ring" -> spendMaterials(meta, stone = 25, ironScrap = 16, spiritShard = 3)
                "champion_mark" -> spendMaterials(meta, ironScrap = 48, runeDust = 14, spiritShard = 8)
                else -> meta
            }
            paid.copy(craftedForgeItemIds = (paid.craftedForgeItemIds + itemId).distinct())
        }
    }

    fun brewAlchemyItem(itemId: String): ProgressWriteResult =
        updateWorkshop { WorkshopRules.brew(it, canonicalPotionId(itemId)) }

    fun enchantSkillUpgrade(upgradeId: String) = updateState { state ->
        val meta = clampMaterialResources(state.rpgMeta)
        if (!meta.enchanterBuilt) return@updateState state.copy(rpgMeta = meta)
        if (upgradeId in meta.enchantedSkillIds) return@updateState state.copy(rpgMeta = meta)

        val canEnchant = when (upgradeId) {
            "spirit_skill_echo" -> meta.enchanterLevel >= 1 && hasMaterials(meta, runeDust = 10, spiritShard = 2)
            "flame_rune_amplifier" -> meta.enchanterLevel >= 2 && hasMaterials(meta, runeDust = 18, spiritShard = 4)
            "frost_rune_binding" -> meta.enchanterLevel >= 3 && hasMaterials(meta, runeDust = 26, spiritShard = 6, toxicSpores = 8)
            "focus_channel" -> meta.enchanterLevel >= 4 && hasMaterials(meta, runeDust = 36, spiritShard = 10, lichSigil = 1)
            "arcane_overload" -> meta.enchanterLevel >= 5 && hasMaterials(meta, runeDust = 52, spiritShard = 14, lichSigil = 2)
            else -> false
        }
        if (!canEnchant) return@updateState state.copy(rpgMeta = meta)

        val paid = when (upgradeId) {
            "spirit_skill_echo" -> spendMaterials(meta, runeDust = 10, spiritShard = 2)
            "flame_rune_amplifier" -> spendMaterials(meta, runeDust = 18, spiritShard = 4)
            "frost_rune_binding" -> spendMaterials(meta, runeDust = 26, spiritShard = 6, toxicSpores = 8)
            "focus_channel" -> spendMaterials(meta, runeDust = 36, spiritShard = 10, lichSigil = 1)
            "arcane_overload" -> spendMaterials(meta, runeDust = 52, spiritShard = 14, lichSigil = 2)
            else -> meta
        }
        state.copy(rpgMeta = clampMaterialResources(paid.copy(enchantedSkillIds = (paid.enchantedSkillIds + upgradeId).distinct())))
    }


    fun trainHunter() = updateState { state ->
        val meta = clampMaterialResources(state.rpgMeta)
        if (!meta.ratLordDefeated) return@updateState state.copy(rpgMeta = meta)
        val nextLevel = (meta.hunterTrainingLevel + 1).coerceAtMost(5)
        if (meta.hunterTrainingLevel >= 5) return@updateState state.copy(rpgMeta = meta.copy(hunterTrainingLevel = 5))

        val canTrain = when (nextLevel) {
            1 -> hasMaterials(meta, wood = 18, stone = 8)
            2 -> hasMaterials(meta, wood = 28, ironScrap = 10)
            3 -> hasMaterials(meta, toxicSpores = 10, spiritShard = 3)
            4 -> hasMaterials(meta, runeDust = 18, toxicSpores = 14)
            5 -> hasMaterials(meta, ironScrap = 38, spiritShard = 8, wardenSeal = 1)
            else -> false
        }
        if (!canTrain) return@updateState state.copy(rpgMeta = meta)

        val paid = when (nextLevel) {
            1 -> spendMaterials(meta, wood = 18, stone = 8)
            2 -> spendMaterials(meta, wood = 28, ironScrap = 10)
            3 -> spendMaterials(meta, toxicSpores = 10, spiritShard = 3)
            4 -> spendMaterials(meta, runeDust = 18, toxicSpores = 14)
            5 -> spendMaterials(meta, ironScrap = 38, spiritShard = 8, wardenSeal = 1)
            else -> meta
        }
        state.copy(rpgMeta = clampMaterialResources(paid.copy(hunterTrainingLevel = nextLevel)))
    }

    fun activateHunterScoutBuff() = updateState { state ->
        val meta = clampMaterialResources(state.rpgMeta)
        if (!meta.ratLordDefeated) return@updateState state.copy(rpgMeta = meta)
        val watched = markRewardedActionWatched(meta)
        state.copy(rpgMeta = clampMaterialResources(watched.copy(hunterScoutBuffActive = true)))
    }

    fun recordAiRewardedAnalysisWatched() = updateState { state ->
        val meta = clampMaterialResources(state.rpgMeta)
        state.copy(rpgMeta = clampMaterialResources(markRewardedActionWatched(meta)))
    }

    fun craftAndEquipMageSet() = updateState { state ->
        val meta = clampMaterialResources(state.rpgMeta)
        val mageSetIds = listOf("mage_hood", "mage_robe", "mage_gloves", "arcane_focus")
        val hasFullMageSet = mageSetIds.all { it in meta.craftedEquipmentIds }
        // TEST ACCESS: Mage Caster is temporarily available without Forge Lv.3.
        // Final progression rule: require meta.forgeBuilt && meta.forgeLevel >= 3.
        val canUseForge = true
        if (!canUseForge) return@updateState state.copy(rpgMeta = meta)

        val updatedMeta = if (hasFullMageSet) {
            meta.copy(
                equippedEquipmentIds = mageSetIds,
                activeCombatKit = CombatKit.MAGE_CASTER
            )
        } else {
            // TEST ACCESS: unlock and equip the full set without consuming resources.
            meta.copy(
                craftedEquipmentIds = (meta.craftedEquipmentIds + mageSetIds).distinct(),
                equippedEquipmentIds = mageSetIds,
                activeCombatKit = CombatKit.MAGE_CASTER
            )
        }
        state.copy(rpgMeta = clampMaterialResources(updatedMeta))
    }

    fun equipDefaultCombatKit() = updateState { state ->
        state.copy(
            rpgMeta = state.rpgMeta.copy(
                equippedEquipmentIds = emptyList(),
                activeCombatKit = CombatKit.SPIRIT_DEFAULT
            )
        )
    }

    fun grantTestResources() = updateState { state ->
        val meta = clampMaterialResources(state.rpgMeta)
        val capacity = storageCapacityForLevel(7)
        val mageSetIds = listOf("mage_hood", "mage_robe", "mage_gloves", "arcane_focus")
        val forgeItemIds = listOf(
            "iron_sword",
            "scout_armor",
            "boss_hunter_charm",
            "iron_fang_ring",
            "guardian_plate",
            "champion_mark",
            "warden_breaker",
        )
        val potionIds = listOf(
            "moonstep_potion",
            "bloodroot_tonic",
            "frostguard_elixir",
            "minor_healing_flask",
            "swamp_walker_elixir",
            "thorn_guard_draught",
            "hunters_brew",
            "focus_potion",
        )
        val enchantmentIds = listOf(
            "spirit_skill_echo",
            "flame_rune_amplifier",
            "frost_rune_binding",
            "focus_channel",
            "arcane_overload",
        )
        state.copy(
            rpgMeta = meta.copy(
                crystals = maxOf(meta.crystals, 10_000),
                wood = capacity,
                slime = capacity,
                stone = capacity,
                ironScrap = capacity,
                runeDust = capacity,
                spiritShard = capacity,
                toxicSpores = capacity,
                graveBone = capacity,
                wardenSeal = capacity,
                swampHeart = capacity,
                lichSigil = capacity,
                storageBuilt = true,
                storageLevel = 7,
                forgeBuilt = true,
                forgeLevel = 7,
                alchemyBuilt = true,
                alchemyLevel = 7,
                enchanterBuilt = true,
                enchanterLevel = 7,
                craftedEquipmentIds = (meta.craftedEquipmentIds + mageSetIds).distinct(),
                equippedEquipmentIds = mageSetIds,
                craftedForgeItemIds = (meta.craftedForgeItemIds + forgeItemIds).distinct(),
                brewedPotionIds = (meta.brewedPotionIds + potionIds).distinct(),
                activeCombatKit = CombatKit.MAGE_CASTER,
                enchantedSkillIds = (meta.enchantedSkillIds + enchantmentIds).distinct(),
                ratLordDefeated = true,
                moonfangHunterDefeated = true,
                hunterTrainingLevel = 5,
                hunterScoutBuffActive = true,
                moonSeeds = 6,
                bloodSeeds = 6,
                frostSeeds = 6,
                moonHerb = 12,
                bloodHerb = 12,
                frostHerb = 12,
            )
        )
    }

    @Synchronized
    fun checkDayChanged() {
        val normalized = normalizeStateForToday(_state.value)
        if (normalized != _state.value) {
            if (saveState(normalized)) _state.value = normalized
        }
    }

    private fun updateState(transform: (PhoneAppState) -> PhoneAppState) {
        updateDurably(null, transform)
    }

    private fun boundedAdd(current: Int, delta: Int, maximum: Int): Int =
        (current.toLong().coerceAtLeast(0) + delta.toLong().coerceAtLeast(0)).coerceAtMost(maximum.toLong()).toInt()

    @Synchronized
    fun withProgressGeneration(expected: Long, action: () -> Boolean): Boolean =
        expected == progressGeneration && action()

    @Synchronized
    private fun updateDurably(rewardId: String?, transform: (PhoneAppState) -> PhoneAppState): ProgressWriteResult {
        checkDayChanged()
        val currentState = _state.value
        if (currentState.stats.date != getTodayDate()) return ProgressWriteResult.FAILED
        if (rewardId != null && rewardId in receiptIds) return ProgressWriteResult.ALREADY_APPLIED
        val today = getTodayDate()
        var newState = transform(currentState)
        val statsForToday = if (newState.stats.date.isBlank()) newState.stats.copy(date = today) else newState.stats
        newState = newState.copy(stats = statsForToday)
        
        val result = PetGameEngine.evaluateDay(newState.profile, newState.stats, newState.progress)
        val todayScore = result.scores.dailyScore
        val newHistory = newState.history.toMutableList()
        val index = newHistory.indexOfFirst { it.date == today }
        if (index != -1) {
            newHistory[index] = DayRecord(today, todayScore)
        } else {
            newHistory.add(DayRecord(today, todayScore))
        }
        val newStatHistory = upsertStatSnapshot(newState.statHistory, newState.stats)
        val previousHealth = newState.pawHealth
        val healthDate = newState.stats.date.ifBlank { today }
        val trainingSummary = PawTrainingLoadEngine.summarize(
            profile = newState.profile,
            date = healthDate,
            todayStats = newState.stats.copy(date = healthDate),
            history = newStatHistory,
        )
        val healthSnapshot = PawHealthEngine.evaluate(
            profile = newState.profile,
            date = healthDate,
            raw = PawHealthRawMetrics(
                sleepHours = newState.stats.sleepHours,
                sleepEfficiencyPercent = previousHealth.sleepEfficiencyPercent,
                awakeMinutes = previousHealth.awakeMinutes,
                hrvRmssdMs = previousHealth.hrvRmssdMs,
                restingHeartRateBpm = previousHealth.restingHeartRateBpm,
            ),
            history = newState.pawHealthHistory,
            activeMinutesToday = newState.stats.activeMinutes,
            training = trainingSummary,
        )
        
        newState = newState.copy(
            history = newHistory.sortedBy { it.date }.takeLast(400),
            statHistory = newStatHistory,
            progress = result.progress,
            pawHealth = healthSnapshot,
            pawHealthHistory = PawHealthEngine.upsertHistory(newState.pawHealthHistory, healthSnapshot),
            rpgMeta = clampMaterialResources(newState.rpgMeta)
        )
        val commit = ProgressTransactions.apply(
            StoredProgress(state = currentState, receipts = receiptIds, generation = progressGeneration),
            rewardId, { newState }, progressStore::write,
        )
        if (commit.result != ProgressWriteResult.APPLIED) return commit.result
        receiptIds = commit.snapshot.receipts
        _state.value = commit.snapshot.state

        val committedGeneration = progressGeneration
        val payload = buildPayload(newState)
        scope.launch {
            try {
                if (committedGeneration != progressGeneration) return@launch
                syncRepository.pushState(payload)
            } catch (e: Exception) {
                Log.e("Sync", "Wearable API not ready (updateState)", e)
            }
        }
        return ProgressWriteResult.APPLIED
    }

    private fun buildPayload(state: PhoneAppState): WatchPetStatePayload {
        val result = PetGameEngine.evaluateDay(state.profile, state.stats, state.progress)
        return WatchPetStatePayload(
            language = state.language,
            petName = state.appearance.name,
            level = state.progress.level,
            streak = state.progress.streak,
            evolutionStage = state.progress.evolutionStage,
            mood = result.petState.mood,
            energy = result.petState.energy,
            hydration = result.petState.hydration,
            hunger = result.petState.hunger,
            steps = state.stats.steps,
            stepGoal = result.targets.stepGoal,
            waterMl = state.stats.waterMl,
            waterTargetMl = result.targets.waterMl,
            sleepHours = state.stats.sleepHours,
            sleepGoalHours = result.targets.sleepGoalHours,
            caloriesEaten = state.stats.caloriesEaten,
            calorieTarget = result.targets.calories,
            carbsEaten = state.stats.carbsG,
            fatEaten = state.stats.fatG,
            proteinEaten = state.stats.proteinG,
            dailyScore = result.scores.dailyScore,
            sleepScore = state.pawHealth.sleepScore,
            recoveryScore = state.pawHealth.recoveryScore,
            pawEnergyScore = state.pawHealth.pawEnergyScore,
            stressScore = state.pawHealth.stressScore,
            readinessScore = state.pawHealth.readinessScore,
            hrvRmssdMs = state.pawHealth.hrvRmssdMs,
            restingHeartRateBpm = state.pawHealth.restingHeartRateBpm,
            healthConfidence = state.pawHealth.confidence.name,
            trainingLoadToday = state.pawHealth.trainingLoadToday,
            acuteTrainingLoad7d = state.pawHealth.acuteTrainingLoad7d,
            trainingLoadStatus = state.pawHealth.trainingLoadStatus.name,
            recoveryTimeHours = state.pawHealth.recoveryTimeHours,
            recommendedWorkout = state.pawHealth.recommendedWorkout.name,
            recommendedWorkoutMinutes = state.pawHealth.recommendedWorkoutMinutes,
            updatedAtEpochMillis = System.currentTimeMillis(),
            lastLat = state.lastLat,
            lastLng = state.lastLng
        )
    }

    private fun loadState(): PhoneAppState {
        progressStore.load()?.let {
            receiptIds = it.receipts
            progressGeneration = it.generation
            return it.state
        }
        // Never resurrect pre-reset state or an old boss after this installation was migrated.
        if (prefs.getBoolean("atomic_migrated", false)) return PhoneAppState()
        val legacyState = runCatching {
            prefs.getString("full_state", null)?.let { json.decodeFromString<PhoneAppState>(it) }
        }.getOrNull() ?: PhoneAppState()
        val (fallen, defeated) = SurvivorLegacyStore.readLegacy(context)
        return legacyState.copy(
            fallenHero = legacyState.fallenHero ?: fallen,
            defeatedEchoId = legacyState.defeatedEchoId.ifBlank { defeated.orEmpty() },
        )
    }

    private fun saveState(state: PhoneAppState): Boolean = progressStore.write(
        StoredProgress(state = state, receipts = receiptIds, generation = progressGeneration)
    )

    @Synchronized
    fun exportProgressBackup(): ByteArray = ProgressBackupCodec.encode(_state.value)

    fun previewProgressBackup(bytes: ByteArray): ProgressBackupPreview = ProgressBackupCodec.preview(bytes)

    @Synchronized
    fun importProgressBackup(bytes: ByteArray): ProgressWriteResult {
        val imported = runCatching { ProgressBackupCodec.decode(bytes).state }.getOrNull()
            ?: return ProgressWriteResult.FAILED
        val normalized = runCatching {
            ensurePawAvatarCloudIdentity(normalizeStateForToday(imported))
                .let { it.copy(rpgMeta = clampMaterialResources(it.rpgMeta)) }
        }.getOrNull() ?: return ProgressWriteResult.FAILED
        return replaceProgress(normalized)
    }

    @Synchronized
    fun resetLocalProgress(): ProgressWriteResult = replaceProgress(
        ensurePawAvatarCloudIdentity(normalizeStateForToday(PhoneAppState(language = _state.value.language)))
    )

    private fun replaceProgress(next: PhoneAppState): ProgressWriteResult {
        if (progressGeneration == Long.MAX_VALUE) return ProgressWriteResult.FAILED
        val nextGeneration = progressGeneration + 1
        if (!prefs.edit().remove("full_state").putBoolean("atomic_migrated", true).commit()) return ProgressWriteResult.FAILED
        if (!progressStore.replace(StoredProgress(state = next, generation = nextGeneration))) return ProgressWriteResult.FAILED
        receiptIds = emptyList()
        progressGeneration = nextGeneration
        _state.value = next
        // Only a durable replacement can invalidate the previous local run and images.
        RogCheckpointStore.get(context).clear()
        SurvivorResultStore.clearAll(context)
        ExpeditionResultStore.clearAll(context)
        context.getSharedPreferences("pawhero_survivor_legacy_v1", Context.MODE_PRIVATE).edit().clear().commit()
        File(context.filesDir, "meal_photos").deleteRecursively()
        AiGatewaySession.clear()
        WaterReminderScheduler.setEnabled(context, false)
        scope.launch { runCatching { syncRepository.pushState(buildPayload(next)) } }
        return ProgressWriteResult.APPLIED
    }

}

class PhoneViewModel(app: android.app.Application) : AndroidViewModel(app) {
    private val repository = PhoneRepository.get(app)
    val state: StateFlow<PhoneAppState> = repository.state

    private val _selectedDateDetails = MutableStateFlow<DayDetails?>(null)
    val selectedDateDetails: StateFlow<DayDetails?> = _selectedDateDetails.asStateFlow()

    init {
        repository.checkDayChanged()
        repository.syncNow()
        startHealthSyncLoop()
    }

    private fun startHealthSyncLoop() {
        viewModelScope.launch {
            while (true) {
                refreshHealthData()
                delay(60000) 
            }
        }
    }

    fun saveChatMessage(
        text: String?,
        isUser: Boolean,
        imageData: String?,
        analysisJson: String?,
        isAddedToDiary: Boolean = false
    ) {
        repository.saveChatMessage(
            ChatMessagePayload(
                text = text,
                isUser = isUser,
                imageDataBase64 = imageData,
                foodAnalysisJson = analysisJson,
                isAddedToDiary = isAddedToDiary
            )
        )
    }

    fun confirmMeal(timestamp: Long, response: FoodAiResponse) {
        repository.saveMealToDiary(timestamp, response)
    }

    fun markMessageAsAdded(timestamp: Long) {
        repository.markMessageAsAdded(timestamp)
    }

    fun clearChatHistory() {
        repository.clearChatHistory()
    }

    fun selectDate(dateString: String) {
        val currentState = repository.state.value
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)

        val dedicatedMeals = repository.mealsForDate(dateString).map { entry ->
            MealArchiveDetails(
                id = entry.id,
                dishName = entry.dishName,
                servingGrams = entry.servingGrams,
                calories = entry.calories,
                proteinG = entry.proteinG,
                carbsG = entry.carbsG,
                fatG = entry.fatG,
                photo = repository.loadMealPhoto(entry.photoFileName),
            )
        }

        val history = currentState.chatHistory
        val legacyImages = history.mapIndexedNotNull { index, msg ->
            val diaryDate = msg.diarySavedAt?.let { fmt.format(Date(it)) }
            val msgDate = fmt.format(Date(msg.timestamp))
            val effectiveDate = diaryDate ?: msgDate
            if (effectiveDate != dateString || !msg.isAddedToDiary) return@mapIndexedNotNull null

            val directImage = msg.imageDataBase64
            val previousUserImage = history
                .take(index)
                .asReversed()
                .firstOrNull { previous ->
                    previous.isUser &&
                        previous.imageDataBase64 != null &&
                        kotlin.math.abs(msg.timestamp - previous.timestamp) <= 10 * 60 * 1000L
                }
                ?.imageDataBase64

            directImage ?: previousUserImage
        }.distinct().mapNotNull { base64ToBitmap(it) }

        val stats = when {
            currentState.stats.date == dateString -> currentState.stats
            else -> currentState.statHistory.lastOrNull { it.date == dateString } ?: DailyStats(date = dateString)
        }
        val mealCalories = dedicatedMeals.sumOf { it.calories }
        val mealProtein = dedicatedMeals.sumOf { it.proteinG }
        val mealCarbs = dedicatedMeals.sumOf { it.carbsG }
        val mealFat = dedicatedMeals.sumOf { it.fatG }
        val dedicatedImages = dedicatedMeals.mapNotNull { it.photo }

        _selectedDateDetails.value = DayDetails(
            date = dateString,
            steps = stats.steps,
            waterMl = stats.waterMl,
            sleepMinutes = (stats.sleepHours * 60).toInt(),
            calories = if (stats.caloriesEaten > 0) stats.caloriesEaten else mealCalories,
            proteinG = if (stats.proteinG > 0) stats.proteinG else mealProtein,
            carbsG = if (stats.carbsG > 0) stats.carbsG else mealCarbs,
            fatG = if (stats.fatG > 0) stats.fatG else mealFat,
            activeMinutes = stats.activeMinutes,
            exerciseReps = stats.exerciseReps,
            yogaHoldSeconds = stats.yogaHoldSeconds,
            yogaPosesCompleted = stats.yogaPosesCompleted,
            yogaSessions = stats.yogaSessions,
            meals = dedicatedMeals,
            foodImages = (dedicatedImages + legacyImages).distinctBy { bitmap ->
                "${bitmap.width}x${bitmap.height}:${bitmap.byteCount}"
            }
        )
    }

    fun clearSelectedDate() {
        _selectedDateDetails.value = null
    }

    private fun base64ToBitmap(base64: String): Bitmap? {
        return try {
            val decodedBytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
        } catch (e: Exception) { null }
    }

    fun refreshHealthData() {
        viewModelScope.launch {
            try {
                repository.syncHealthConnectData()
            } catch (e: Exception) {
                Log.e("PhoneViewModel", "Failed to sync health data: ${e.message}")
            }
        }
    }
    
    suspend fun checkHealthPermissions() = repository.checkHealthPermissions()

    fun addWater() = repository.addWater()
    fun addSteps() = repository.addSteps()
    fun addSleep() = repository.addSleep()
    fun setSleepHours(hours: Float) = repository.setSleepHours(hours)
    fun completeDailyEnergyTask(taskId: String, reward: Int) = repository.completeDailyEnergyTask(taskId, reward)
    fun addActiveMinute() = repository.addActiveMinute()
    fun addWarmupMinute() = repository.addWarmupMinute()
    fun acceptDailyChallenge(exercises: List<DailyChallengeExercise>) =
        repository.acceptDailyChallenge(exercises)
    fun addExerciseRep(exerciseType: String) = repository.addExerciseRep(exerciseType)
    fun recordYogaSession(verifiedHoldSeconds: Int, completedPoses: Int) =
        repository.recordYogaSession(verifiedHoldSeconds, completedPoses)
    fun addMeal(calories: Int, protein: Int, carbs: Int, fat: Int, isHealthy: Boolean, dishName: String = "") =
        repository.addMeal(calories, protein, carbs, fat, isHealthy, dishName)

    fun selectSpirit(spiritType: SpiritType) = repository.selectSpirit(spiritType)

    private val maxBuildingLevel get() = 7

    private fun tribeCostMultiplier(level: Int): Int = when (level.coerceIn(1, maxBuildingLevel)) {
        1 -> 1
        2 -> 5
        3 -> 10
        4 -> 20
        5 -> 40
        6 -> 80
        else -> 150
    }

    private fun storageCapacityForLevel(level: Int): Int = when (level.coerceIn(0, maxBuildingLevel)) {
        0 -> 25
        1 -> 100
        2 -> 250
        3 -> 500
        4 -> 1_000
        5 -> 2_000
        6 -> 4_000
        else -> 7_500
    }

    private fun materialCapacity(meta: RpgMetaState): Int = storageCapacityForLevel(if (meta.storageBuilt) meta.storageLevel else 0)

    private fun clampMaterialResources(meta: RpgMetaState): RpgMetaState {
        return MaterialRetentionRules.normalize(meta).copy(
            hunterTrainingLevel = meta.hunterTrainingLevel.coerceIn(0, 5),
            rewardedActionsWatchedToday = meta.rewardedActionsWatchedToday.coerceIn(0, 50),
        )
    }

    fun saveRpgRun(
        bestTimeSeconds: Int,
        kills: Int,
        crystals: Int,
        highestWave: Int,
        wood: Int = 0,
        slime: Int = 0,
        stone: Int = 0,
        ironScrap: Int = 0,
        runeDust: Int = 0,
        spiritShard: Int = 0,
        toxicSpores: Int = 0,
        graveBone: Int = 0,
        wardenSeal: Int = 0,
        swampHeart: Int = 0,
        lichSigil: Int = 0,
        ratLordDefeated: Boolean = false,
        moonfangHunterDefeated: Boolean = false,
        consumedPotionIds: List<String> = emptyList(),
    ) = repository.saveRpgRun(bestTimeSeconds, kills, crystals, highestWave, wood, slime, stone, ironScrap, runeDust, spiritShard, toxicSpores, graveBone, wardenSeal, swampHeart, lichSigil, ratLordDefeated, moonfangHunterDefeated, consumedPotionIds)

    fun buildStorage() = repository.buildStorage()
    fun buildForge() = repository.buildForge()
    fun buildAlchemy() = repository.buildAlchemy()
    fun buildEnchanter() = repository.buildEnchanter()
    fun craftAndEquipMageSet() = repository.craftAndEquipMageSet()
    fun craftForgeItem(itemId: String) = repository.craftForgeItem(itemId)
    fun upgradeForgeItem(itemId: String) = repository.upgradeForgeItem(itemId)
    fun equipForgeItem(itemId: String) = repository.equipForgeItem(itemId)
    fun preparePotion(potionId: String) = repository.preparePotion(potionId)
    fun selectWorkshopClass(combatKit: CombatKit) = repository.selectWorkshopClass(combatKit)
    fun brewAlchemyItem(itemId: String) = repository.brewAlchemyItem(itemId)
    fun enchantSkillUpgrade(upgradeId: String) = repository.enchantSkillUpgrade(upgradeId)
    fun trainHunter() = repository.trainHunter()
    fun activateHunterScoutBuff() = repository.activateHunterScoutBuff()
    fun plantGardenSeed(plotIndex: Int, seedId: String) = repository.plantGardenSeed(plotIndex, seedId)
    fun harvestGardenPlot(plotIndex: Int) = repository.harvestGardenPlot(plotIndex)
    fun brewGardenPotion(potionId: String) = repository.brewGardenPotion(potionId)
    fun startHunterMission(missionId: String) = repository.startHunterMission(missionId)
    fun claimHunterMission() = repository.claimHunterMission()
    fun selectDruidBlessing(blessingId: String) = repository.selectDruidBlessing(blessingId)
    fun recordAiRewardedAnalysisWatched() = repository.recordAiRewardedAnalysisWatched()
    fun equipDefaultCombatKit() = repository.equipDefaultCombatKit()
    fun grantTestResources() = repository.grantTestResources()

    fun updateProfile(profile: UserProfile) = repository.updateProfile(profile)
    fun updateAvatar(avatar: PawAvatar) = repository.updateAvatar(avatar)
    fun syncPawAvatarCloud() = repository.syncPawAvatarCloud()
    fun updateLanguage(language: AppLanguage) = repository.updateLanguage(language)
    fun completeOnboarding(profile: UserProfile, language: AppLanguage) = repository.completeOnboarding(profile, language)
    fun updateAppearance(name: String, color: String, accessory: String) = repository.updateAppearance(name, color, accessory)
    fun syncNow() = repository.syncNow()
}
