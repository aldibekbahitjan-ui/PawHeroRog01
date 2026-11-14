package com.example.activitypet.engine

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import kotlin.math.roundToInt

enum class Gender { MALE, FEMALE }
@Serializable
enum class AppLanguage { EN, RU, KK, ZH, ES, JA, FR }
enum class GoalType { LOSS, MAINTAIN, GAIN }
enum class PetMoodState { ECSTATIC, HAPPY, NEUTRAL, SAD }

@Serializable
data class PetAppearance(
    val name: String = "Lumi",
    val colorLabel: String = "Pink",
    val accessory: String = "Star bow",
    val emoji: String = "🦊"
)

@Serializable
data class UserProfile(
    val name: String = "User",
    val gender: Gender = Gender.FEMALE,
    val age: Int = 25,
    val heightCm: Int = 170,
    val weightKg: Float = 60f,
    val goalType: GoalType = GoalType.MAINTAIN,
    val manualWaterMl: Int? = null,
    val manualStepGoal: Int? = null,
    val manualSleepHours: Float? = null,
)

@Serializable
data class Targets(
    val calories: Int = 2000,
    val proteinG: Int = 100,
    val fatG: Int = 60,
    val carbsG: Int = 250,
    val waterMl: Int = 2000,
    val stepGoal: Int = 8000,
    val activityMinutesGoal: Int = 30,
    val sleepGoalHours: Float = 8f,
)

@Serializable
data class DailyStats(
    val steps: Int = 0,
    // Awarded by the large daily challenge. It contributes to readiness and pet
    // progression, but is deliberately kept separate from Health Connect steps.
    val bonusActivitySteps: Int = 0,
    val sleepHours: Float = 0f,
    val waterMl: Int = 0,
    val caloriesEaten: Int = 0,
    val proteinG: Int = 0,
    val fatG: Int = 0,
    val carbsG: Int = 0,
    val exerciseReps: Int = 0,
    val exercisePoints: Int = 0,
    val activeMinutes: Int = 0,
    val warmupMinutes: Int = 0,
    val yogaHoldSeconds: Int = 0,
    val yogaPosesCompleted: Int = 0,
    val yogaSessions: Int = 0,
    val taskEnergy: Int = 0,
    val completedTaskIds: List<String> = emptyList(),
    val date: String = ""
)

@Serializable
data class ProgressState(
    val level: Int = 1,
    val experience: Int = 0,
    val levelProgress: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val evolutionStage: Int = 1,
    val lastScore: Int = 0,
    val lastCompletedDate: String = "",
    val lastFinalizedDate: String = "",
    val restDaysRemaining: Int = 0,
    val restDaysUsed: Int = 0,
    val post100RestModeUnlocked: Boolean = false,
    val weeklyRestDaysRemaining: Int = 0,
    val weeklyRestWeekKey: String = "",
    val lastRestDayDate: String = "",
    val lastLevelDropDate: String = "",
)

@Serializable
enum class DailyChallengeExercise {
    PUSH_UP,
    SQUAT,
    PULL_UP,
    ABS,
    DUMBBELL,
}

@Serializable
data class DailyChallengeExerciseProgress(
    val exercise: DailyChallengeExercise,
    val target: Int,
    val completedReps: Int = 0,
)

@Serializable
data class DailyChallengeState(
    val date: String = "",
    val accepted: Boolean = false,
    val exercises: List<DailyChallengeExerciseProgress> = emptyList(),
    val completed: Boolean = false,
    val rewardClaimed: Boolean = false,
    // A failed accepted challenge activates the non-stacking RPG curse only on
    // the following local calendar day. Completing that day's challenge clears it.
    val curseActiveDate: String = "",
)

object DailyChallengeRules {
    const val REQUIRED_EXERCISES: Int = 3
    const val BONUS_ACTIVITY_STEPS: Int = 2_000

    val selectableExercises: List<DailyChallengeExercise> = DailyChallengeExercise.entries

    // These are small daily sets, not a prescription or a maximum capacity test.
    // The existing level is retained, so saved challenges remain compatible.
    fun targetFor(exercise: DailyChallengeExercise, petLevel: Int): Int {
        val growth = petLevel.coerceIn(1, PetGameEngine.PET_MAX_LEVEL) - 1
        return when (exercise) {
            DailyChallengeExercise.PUSH_UP -> 6 + growth * 2
            DailyChallengeExercise.SQUAT -> 10 + growth * 3
            DailyChallengeExercise.PULL_UP -> 1 + growth / 2
            DailyChallengeExercise.ABS -> 8 + growth * 2
            DailyChallengeExercise.DUMBBELL -> 8 + growth * 2
        }
    }

    /** Advance only a valid chosen set. Completion claims its reward once. */
    fun recordRep(state: DailyChallengeState, exercise: DailyChallengeExercise): DailyChallengeState {
        if (!state.accepted || state.completed || state.rewardClaimed) return state
        if (state.exercises.size != REQUIRED_EXERCISES ||
            state.exercises.map { it.exercise }.distinct().size != REQUIRED_EXERCISES ||
            state.exercises.any { it.target <= 0 }
        ) return state
        if (state.exercises.none { it.exercise == exercise }) return state
        val exercises = state.exercises.map { item ->
            if (item.exercise == exercise) {
                item.copy(completedReps = (item.completedReps.toLong() + 1)
                    .coerceIn(0L, item.target.toLong()).toInt())
            } else item
        }
        val completed = exercises.all { it.completedReps >= it.target }
        return state.copy(
            exercises = exercises,
            completed = completed,
            rewardClaimed = completed,
            curseActiveDate = if (completed) "" else state.curseActiveDate,
        )
    }

    fun forDate(challenge: DailyChallengeState, today: String): DailyChallengeState {
        if (challenge.date == today) {
            return challenge.copy(curseActiveDate = challenge.curseActiveDate.takeIf { it == today }.orEmpty())
        }
        if (challenge.date.isBlank()) {
            return DailyChallengeState(date = today,
                curseActiveDate = challenge.curseActiveDate.takeIf { it == today }.orEmpty())
        }
        val elapsed = runCatching {
            ChronoUnit.DAYS.between(LocalDate.parse(challenge.date), LocalDate.parse(today))
        }.getOrDefault(Long.MAX_VALUE)
        val failedYesterday = elapsed == 1L && challenge.accepted && !challenge.completed
        return DailyChallengeState(date = today, curseActiveDate = if (failedYesterday) today else "")
    }

    fun protectionCapacity(petLevel: Int): Int = if (petLevel >= PetGameEngine.PET_MAX_LEVEL) 3 else 2
}

/** Validation limits for diary input; these limits are not drinking targets. */
object HabitInputRules {
    const val MAX_WATER_ENTRY_ML = 2_000
    const val MAX_DAILY_WATER_ML = 10_000

    fun addWater(currentMl: Int, amountMl: Int): Int {
        if (amountMl !in 1..MAX_WATER_ENTRY_ML) return currentMl.coerceIn(0, MAX_DAILY_WATER_ML)
        return (currentMl.toLong().coerceAtLeast(0L) + amountMl)
            .coerceAtMost(MAX_DAILY_WATER_ML.toLong()).toInt()
    }

    // Do not mint another crystal when the daily rep counter has saturated.
    fun exerciseCrystalReward(previousReps: Int, nextReps: Int): Int =
        ((nextReps.coerceIn(0, 1_000) / 10) - (previousReps.coerceIn(0, 1_000) / 10))
            .coerceAtLeast(0)
}

@Serializable
data class PetState(
    val mood: Int = 70,
    val hunger: Int = 70,
    val energy: Int = 70,
    val hydration: Int = 70,
    val moodState: PetMoodState = PetMoodState.NEUTRAL,
)

@Serializable
data class DayRecord(val date: String, val score: Int)


@Serializable
data class TerritoryCell(
    val q: Int, 
    val r: Int, 
    val owner: String,
    val ownerName: String = ""
)



@Serializable
enum class SpiritType { FOX, DRAGON, WUKONG }

@Serializable
enum class CombatKit { SPIRIT_DEFAULT, MAGE_CASTER }

@Serializable
data class GardenPlotState(
    val seedId: String = "",
    val plantedAtRun: Int = 0,
    val readyAtRun: Int = 0,
)

@Serializable
data class RpgMetaState(
    val selectedSpirit: SpiritType = SpiritType.FOX,
    val bestTimeSeconds: Int = 0,
    val totalRuns: Int = 0,
    val totalKills: Int = 0,
    val crystals: Int = 0,
    val highestWave: Int = 0,
    val wood: Int = 0,
    val slime: Int = 0,
    val stone: Int = 0,
    val ironScrap: Int = 0,
    val runeDust: Int = 0,
    val spiritShard: Int = 0,
    val toxicSpores: Int = 0,
    val graveBone: Int = 0,
    val wardenSeal: Int = 0,
    val swampHeart: Int = 0,
    val lichSigil: Int = 0,
    // Expedition rewards are never discarded because an older warehouse was small.
    val expeditionMaterialsProtected: Boolean = false,
    val storageBuilt: Boolean = false,
    val storageLevel: Int = 0,
    val forgeBuilt: Boolean = false,
    val forgeLevel: Int = 0,
    val alchemyBuilt: Boolean = false,
    val alchemyLevel: Int = 0,
    val enchanterBuilt: Boolean = false,
    val enchanterLevel: Int = 0,
    val craftedEquipmentIds: List<String> = emptyList(),
    val equippedEquipmentIds: List<String> = emptyList(),
    val craftedForgeItemIds: List<String> = emptyList(),
    // Equipment has one weapon and one armour slot for each combat class.
    val workshopSchemaVersion: Int = 0,
    val forgeItemLevels: Map<String, Int> = emptyMap(),
    val equippedForgeItemIds: List<String> = emptyList(),
    val selectedPotionId: String = "",
    val workshopRunPreparations: List<WorkshopRunPreparation> = emptyList(),
    val brewedPotionIds: List<String> = emptyList(),
    val activeCombatKit: CombatKit = CombatKit.SPIRIT_DEFAULT,
    val enchantedSkillIds: List<String> = emptyList(),
    val ratLordDefeated: Boolean = false,
    val moonfangHunterDefeated: Boolean = false,
    val hunterTrainingLevel: Int = 0,
    val hunterScoutBuffActive: Boolean = false,
    val rewardedActionDate: String = "",
    val rewardedActionsWatchedToday: Int = 0,
    val lastCrystalRewardDate: String = "",
    val claimedStreakCrystalMilestones: List<Int> = emptyList(),
    val claimedTailCrystalRewards: List<Int> = emptyList(),
    // Village farming MVP: seeds drop from Rog runs, grow after future runs, and become Alchemy herbs.
    val moonSeeds: Int = 0,
    val bloodSeeds: Int = 0,
    val frostSeeds: Int = 0,
    val moonHerb: Int = 0,
    val bloodHerb: Int = 0,
    val frostHerb: Int = 0,
    val gardenPlots: List<GardenPlotState> = List(6) { GardenPlotState() },
    // Hunter passive expedition MVP.
    val hunterMissionId: String = "",
    val hunterMissionEndAt: Long = 0L,
    // One Druid blessing is consumed when the next Rog run finishes.
    val druidBlessingId: String = "",
)

@Serializable
data class ChatMessagePayload(
    val text: String? = null,
    val isUser: Boolean,
    val imageDataBase64: String? = null,
    val foodAnalysisJson: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val isAddedToDiary: Boolean = false,
    val diarySavedAt: Long? = null
)

@Serializable
data class MealDiaryEntry(
    val id: String,
    val sourceMessageTimestamp: Long = 0L,
    val date: String,
    val savedAt: Long,
    val dishName: String = "Meal",
    val servingGrams: Int = 0,
    val calories: Int = 0,
    val proteinG: Int = 0,
    val carbsG: Int = 0,
    val fatG: Int = 0,
    val isHealthy: Boolean? = null,
    val photoFileName: String? = null,
)

@Serializable
data class PhoneAppState(
    val profile: UserProfile = UserProfile(),
    val stats: DailyStats = DailyStats(),
    val progress: ProgressState = ProgressState(),
    val appearance: PetAppearance = PetAppearance(),
    val history: List<DayRecord> = emptyList(),
    val statHistory: List<DailyStats> = emptyList(),
    val territories: List<TerritoryCell> = emptyList(),
    val lastLat: Double = 0.0,
    val lastLng: Double = 0.0,
    val chatHistory: List<ChatMessagePayload> = emptyList(),
    val mealDiary: List<MealDiaryEntry> = emptyList(),
    val rpgMeta: RpgMetaState = RpgMetaState(),
    val fallenHero: FallenHeroSnapshot? = null,
    val defeatedEchoId: String = "",
    val expedition: ExpeditionCampaignState = ExpeditionCampaignState(),
    val dailyChallenge: DailyChallengeState = DailyChallengeState(),
    val pawHealth: PawHealthSnapshot = PawHealthSnapshot(),
    val pawHealthHistory: List<PawHealthDailyRecord> = emptyList(),
    val avatar: PawAvatar = PawAvatar(),
    val avatarCloud: PawAvatarCloudState = PawAvatarCloudState(),
    val language: AppLanguage = AppLanguage.RU,
    val onboardingCompleted: Boolean = false
)

data class EngineResult(
    val targets: Targets,
    val scores: ScoreBreakdown,
    val progress: ProgressState,
    val petState: PetState,
)

data class ScoreBreakdown(
    val activityScore: Int,
    val sleepScore: Int,
    val hydrationScore: Int,
    val nutritionScore: Int,
    val dailyScore: Int,
)

object PetGameEngine {
    fun buildTargets(profile: UserProfile): Targets {
        val age = profile.age.coerceIn(12, 99)
        val heightCm = profile.heightCm.coerceIn(120, 230)
        val weight = profile.weightKg.coerceIn(35f, 250f)

        // Adult Mifflin-St Jeor estimate. For profiles under 18 the app keeps
        // a neutral maintenance target and never applies a calorie deficit.
        val bmr = when (profile.gender) {
            Gender.MALE -> 10f * weight + 6.25f * heightCm - 5f * age + 5f
            Gender.FEMALE -> 10f * weight + 6.25f * heightCm - 5f * age - 161f
        }
        val activityFactor = when {
            age < 18 -> 1.50f
            age >= 65 -> 1.35f
            else -> 1.40f
        }
        val maintenance = (bmr * activityFactor).toInt()
        val calories = when {
            age < 18 -> maintenance.coerceIn(1_600, 3_200)
            profile.goalType == GoalType.LOSS -> {
                val safeFloor = if (profile.gender == Gender.MALE) 1_600 else 1_400
                (maintenance - 250).coerceAtLeast(safeFloor)
            }
            profile.goalType == GoalType.GAIN -> (maintenance + 250).coerceAtMost(4_200)
            else -> maintenance.coerceIn(1_400, 4_000)
        }

        val activityMinutesGoal = when {
            age < 18 -> 60
            age >= 65 -> 30
            profile.goalType == GoalType.LOSS -> 35
            else -> 30
        }

        val baseSteps = when {
            age < 18 -> 10_000
            age < 40 -> 8_500
            age < 65 -> 8_000
            else -> 7_000
        }
        val goalStepAdjustment = when {
            age < 18 -> 0
            profile.goalType == GoalType.LOSS -> 1_000
            else -> 0
        }
        val stepGoal = roundToNearest(baseSteps + goalStepAdjustment, 500)
            .coerceIn(6_000, 12_000)

        val waterPerKg = when {
            age < 18 -> 32f
            profile.gender == Gender.MALE -> 35f
            else -> 32f
        }
        val activityWaterBonus = if (activityMinutesGoal >= 45) 200 else 0
        val waterMl = roundToNearest((weight * waterPerKg).toInt() + activityWaterBonus, 100)
            .coerceIn(1_500, 3_800)

        val proteinG = (weight * if (profile.goalType == GoalType.GAIN) 1.6f else 1.4f)
            .toInt().coerceIn(50, 220)
        val fatG = (weight * 0.8f).toInt().coerceIn(40, 140)
        val remainingCalories = (calories - proteinG * 4 - fatG * 9).coerceAtLeast(400)
        val carbsG = (remainingCalories / 4).coerceIn(100, 500)
        val sleepGoalHours = when {
            age < 18 -> 8.5f
            age >= 65 -> 7.5f
            else -> 8f
        }

        return Targets(
            calories = calories,
            proteinG = proteinG,
            fatG = fatG,
            carbsG = carbsG,
            waterMl = profile.manualWaterMl?.takeIf { it in 500..6000 } ?: waterMl,
            stepGoal = profile.manualStepGoal?.takeIf { it in 500..50000 } ?: stepGoal,
            activityMinutesGoal = activityMinutesGoal,
            sleepGoalHours = profile.manualSleepHours?.takeIf { it.isFinite() && it in 4f..12f } ?: sleepGoalHours
        )
    }

    private fun roundToNearest(value: Int, step: Int): Int {
        if (step <= 0) return value
        return ((value + step / 2) / step) * step
    }

    fun sleepEnergyContribution(profile: UserProfile, stats: DailyStats): Int {
        if (stats.sleepHours <= 0f) return 25
        val target = buildTargets(profile).sleepGoalHours.coerceAtLeast(0.1f)
        return (ratioScore(stats.sleepHours, target) / 2f).roundToInt().coerceIn(0, 50)
    }

    fun taskEnergyContribution(stats: DailyStats): Int = stats.taskEnergy.coerceIn(0, 50)

    fun evaluateDay(
        profile: UserProfile,
        stats: DailyStats,
        currentProgress: ProgressState,
        finalizeDay: Boolean = false,
    ): EngineResult {
        val targets = buildTargets(profile)
        val activitySteps = (stats.steps.toLong() + stats.bonusActivitySteps).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        val stepScore = ratioScore(activitySteps.toFloat(), targets.stepGoal.toFloat())
        val activeMinuteScore = ratioScore(
            stats.activeMinutes.toFloat(),
            targets.activityMinutesGoal.toFloat()
        )
        val exercisePointBonus = (stats.exercisePoints / 80).coerceIn(0, 10)
        val activity = ((stepScore * 0.70f) + (activeMinuteScore * 0.30f)).toInt()
            .plus(exercisePointBonus)
            .coerceIn(0, 100)
        // Energy has two independent daily sources:
        // up to 50 points from sleep/recovery and up to 50 points from completed tasks.
        // When no sleep data exists, a neutral 25/50 prevents wearable ownership from
        // becoming mandatory. A manual sleep check-in or Health Connect can replace it.
        val sleepEnergy = sleepEnergyContribution(profile, stats)
        val taskEnergy = taskEnergyContribution(stats)
        val energy = (sleepEnergy + taskEnergy).coerceIn(0, 100)
        val hydration = ratioScore(stats.waterMl.toFloat(), targets.waterMl.toFloat())
        val nutrition = ratioScore(stats.caloriesEaten.toFloat(), targets.calories.toFloat())
        val daily = (activity + hydration + nutrition + energy) / 4

        val dateKey = stats.date
        val dayCompleted = dateKey.isNotBlank() && daily >= 60
        var normalizedProgress = normalizeProgress(currentProgress)
        if (dateKey.isNotBlank()) {
            normalizedProgress = refreshRestAllowance(normalizedProgress, dateKey)
        }

        val alreadyCountedToday = normalizedProgress.lastCompletedDate == dateKey
        val alreadyFinalizedToday = normalizedProgress.lastFinalizedDate == dateKey

        val updatedProgress = when {
            dayCompleted && !alreadyCountedToday -> {
                val nextStreak = (normalizedProgress.streak.toLong() + 1).coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
                val counted = normalizeProgress(
                    normalizedProgress.copy(
                        streak = nextStreak,
                        bestStreak = maxOf(normalizedProgress.bestStreak, nextStreak),
                        lastScore = daily,
                        lastCompletedDate = dateKey,
                        lastFinalizedDate = if (finalizeDay) dateKey else normalizedProgress.lastFinalizedDate,
                    )
                )
                refreshRestAllowance(counted, dateKey)
            }

            dayCompleted && alreadyCountedToday -> {
                normalizeProgress(
                    normalizedProgress.copy(
                        bestStreak = maxOf(normalizedProgress.bestStreak, normalizedProgress.streak),
                        lastScore = daily,
                        lastFinalizedDate = if (finalizeDay) dateKey else normalizedProgress.lastFinalizedDate,
                    )
                )
            }

            finalizeDay && dateKey.isNotBlank() && !alreadyFinalizedToday -> {
                finalizeInactiveDay(normalizedProgress.copy(lastScore = daily), dateKey)
            }

            else -> normalizeProgress(normalizedProgress.copy(lastScore = daily))
        }

        return EngineResult(
            targets = targets,
            scores = ScoreBreakdown(activity, energy, hydration, nutrition, daily),
            progress = updatedProgress,
            petState = PetState(mood = daily, hydration = hydration, hunger = nutrition, energy = energy)
        )
    }

    const val PET_MAX_LEVEL: Int = 9
    const val PET_MAX_LEVEL_STREAK: Int = 100
    const val PRE_MAX_REST_DAYS: Int = 2
    const val POST_MAX_WEEKLY_REST_DAYS: Int = 3

    // Level-up days. A new level is reached exactly on day 7, 14, 28, 42,
    // 56, 70, 84 and 100. Level 9 is the permanent maximum.
    private val petLevelMilestones = intArrayOf(0, 7, 14, 28, 42, 56, 70, 84, 100)

    fun petLevelFromStreak(streakDays: Int): Int {
        val safeStreak = streakDays.coerceAtLeast(0)
        return petLevelMilestones.indexOfLast { safeStreak >= it }
            .plus(1)
            .coerceIn(1, PET_MAX_LEVEL)
    }

    fun tailStageFromStreak(streakDays: Int): Int = petLevelFromStreak(streakDays)

    fun nextPetLevelAt(streakDays: Int): Int? {
        val level = petLevelFromStreak(streakDays)
        return if (level >= PET_MAX_LEVEL) null else petLevelMilestones[level]
    }

    fun petLevelProgressPercent(streakDays: Int): Int {
        val safeStreak = streakDays.coerceAtLeast(0)
        val level = petLevelFromStreak(safeStreak)
        if (level >= PET_MAX_LEVEL) return 100
        val currentStart = petLevelMilestones[level - 1]
        val nextAt = petLevelMilestones[level]
        val range = (nextAt - currentStart).coerceAtLeast(1)
        return (((safeStreak - currentStart).coerceAtLeast(0) * 100f) / range)
            .toInt()
            .coerceIn(0, 100)
    }

    fun isPetMaxLevel(streakDays: Int): Boolean = streakDays >= PET_MAX_LEVEL_STREAK

    // Reserved integration point for the future RPG strength system. For now
    // it exposes only the unlocked level tier and does not modify combat power.
    fun petPowerTierFromLevel(level: Int): Int = level.coerceIn(1, PET_MAX_LEVEL)

    fun normalizeProgress(progress: ProgressState): ProgressState {
        val safeStreak = progress.streak.coerceAtLeast(0)
        val computedLevel = petLevelFromStreak(safeStreak)
        val unlockedWeeklyMode = progress.post100RestModeUnlocked || safeStreak >= PET_MAX_LEVEL_STREAK
        val safePreMaxRemaining = progress.restDaysRemaining.coerceIn(0, PRE_MAX_REST_DAYS)
        val safePreMaxUsed = progress.restDaysUsed.coerceIn(0, PRE_MAX_REST_DAYS)
        return progress.copy(
            level = computedLevel,
            levelProgress = petLevelProgressPercent(safeStreak),
            streak = safeStreak,
            bestStreak = maxOf(progress.bestStreak, safeStreak),
            evolutionStage = computedLevel,
            restDaysRemaining = safePreMaxRemaining,
            restDaysUsed = maxOf(safePreMaxUsed, PRE_MAX_REST_DAYS - safePreMaxRemaining),
            post100RestModeUnlocked = unlockedWeeklyMode,
            weeklyRestDaysRemaining = progress.weeklyRestDaysRemaining.coerceIn(0, POST_MAX_WEEKLY_REST_DAYS),
        )
    }

    fun refreshRestAllowance(progress: ProgressState, dateKey: String): ProgressState {
        val normalized = normalizeProgress(progress)
        if (!normalized.post100RestModeUnlocked || dateKey.isBlank()) return normalized
        val weekKey = isoWeekKey(dateKey) ?: return normalized
        return if (normalized.weeklyRestWeekKey == weekKey) normalized
        else normalized.copy(weeklyRestWeekKey = weekKey)
    }

    fun currentRestDaysRemaining(progress: ProgressState): Int =
        if (progress.post100RestModeUnlocked) {
            progress.weeklyRestDaysRemaining.coerceIn(0, POST_MAX_WEEKLY_REST_DAYS)
        } else {
            progress.restDaysRemaining.coerceIn(0, PRE_MAX_REST_DAYS)
        }

    fun currentRestDaysTotal(progress: ProgressState): Int =
        if (progress.post100RestModeUnlocked) POST_MAX_WEEKLY_REST_DAYS else PRE_MAX_REST_DAYS

    fun finalizeInactiveDay(currentProgress: ProgressState, dateKey: String): ProgressState {
        if (dateKey.isBlank()) return normalizeProgress(currentProgress)
        val refreshed = refreshRestAllowance(currentProgress, dateKey)
        if (refreshed.lastFinalizedDate == dateKey) return refreshed

        val protected = if (refreshed.post100RestModeUnlocked) {
            if (refreshed.weeklyRestDaysRemaining > 0) {
                refreshed.copy(
                    weeklyRestDaysRemaining = refreshed.weeklyRestDaysRemaining - 1,
                    lastRestDayDate = dateKey,
                    lastFinalizedDate = dateKey,
                )
            } else {
                downgradeOneLevel(refreshed, dateKey).copy(lastFinalizedDate = dateKey)
            }
        } else {
            if (refreshed.restDaysRemaining > 0) {
                refreshed.copy(
                    restDaysRemaining = refreshed.restDaysRemaining - 1,
                    restDaysUsed = (refreshed.restDaysUsed + 1).coerceAtMost(PRE_MAX_REST_DAYS),
                    lastRestDayDate = dateKey,
                    lastFinalizedDate = dateKey,
                )
            } else {
                downgradeOneLevel(refreshed, dateKey).copy(lastFinalizedDate = dateKey)
            }
        }
        return normalizeProgress(protected)
    }

    fun midpointStreakForLevel(level: Int): Int {
        val safeLevel = level.coerceIn(1, PET_MAX_LEVEL - 1)
        val start = petLevelMilestones[safeLevel - 1]
        val endExclusive = petLevelMilestones[safeLevel]
        return start + ((endExclusive - start) / 2)
    }

    fun downgradeOneLevel(progress: ProgressState, dateKey: String): ProgressState {
        val normalized = normalizeProgress(progress)
        val currentLevel = petLevelFromStreak(normalized.streak)
        val targetStreak = if (currentLevel <= 1) {
            minOf(normalized.streak, midpointStreakForLevel(1))
        } else {
            midpointStreakForLevel(currentLevel - 1)
        }
        return normalizeProgress(
            normalized.copy(
                streak = targetStreak,
                lastLevelDropDate = dateKey,
            )
        )
    }

    fun resetCurrentStreak(progress: ProgressState): ProgressState = downgradeOneLevel(
        progress = progress,
        dateKey = progress.lastFinalizedDate,
    )

    private fun isoWeekKey(dateKey: String): String? = runCatching {
        val date = LocalDate.parse(dateKey)
        val fields = WeekFields.ISO
        val weekYear = date.get(fields.weekBasedYear())
        val week = date.get(fields.weekOfWeekBasedYear())
        "%04d-W%02d".format(weekYear, week)
    }.getOrNull()

    private fun daysBetween(fromDate: String, toDate: String): Long? {
        if (fromDate.isBlank() || toDate.isBlank()) return null
        return runCatching {
            ChronoUnit.DAYS.between(LocalDate.parse(fromDate), LocalDate.parse(toDate))
        }.getOrNull()
    }

    private fun ratioScore(value: Float, target: Float): Int {
        if (target <= 0f) return 0
        return ((value / target) * 100).toInt().coerceIn(0, 100)
    }

    fun foxCatEmoji(stage: Int): String = when (stage) {
        1 -> "🐱"
        2 -> "🦊"
        3 -> "🦊✨"
        else -> "九🐱"
    }
}
