package com.example.activitypet.engine

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

@Serializable
enum class PawHealthConfidence { LOW, MEDIUM, HIGH }

@Serializable
enum class PawHealthRecommendation { REST, EASY, MODERATE, HARD }

@Serializable
enum class PawTrainingLoadStatus { LOW, BALANCED, HIGH, VERY_HIGH }

@Serializable
enum class PawRecommendedWorkout {
    REST,
    RECOVERY_YOGA,
    EASY_WALK,
    EASY_CARDIO,
    STANDARD_WORKOUT,
    STRENGTH,
    INTERVAL_CARDIO,
}

@Serializable
data class PawTrainingLoadSummary(
    val todayLoad: Int = 0,
    val acuteLoad7d: Int = 0,
    val baselineWeeklyLoad28d: Double? = null,
    val loadBalanceScore: Int = 100,
    val status: PawTrainingLoadStatus = PawTrainingLoadStatus.BALANCED,
)

@Serializable
data class PawHealthRawMetrics(
    val sleepHours: Float = 0f,
    val sleepEfficiencyPercent: Float? = null,
    val awakeMinutes: Int? = null,
    val sleepStartEpochMillis: Long? = null,
    val sleepEndEpochMillis: Long? = null,
    val hrvRmssdMs: Double? = null,
    val restingHeartRateBpm: Int? = null,
)

@Serializable
data class PawHealthDailyRecord(
    val date: String,
    val sleepHours: Float = 0f,
    val sleepScore: Int = 50,
    val hrvRmssdMs: Double? = null,
    val restingHeartRateBpm: Int? = null,
    val recoveryScore: Int = 50,
    val pawEnergyScore: Int = 50,
    val stressScore: Int = 50,
    val readinessScore: Int = 50,
    val trainingLoadToday: Int = 0,
    val acuteTrainingLoad7d: Int = 0,
)

@Serializable
data class PawHealthSnapshot(
    val date: String = "",
    val algorithmVersion: String = PawHealthEngine.ALGORITHM_VERSION,
    val sleepScore: Int = 50,
    val recoveryScore: Int = 50,
    val pawEnergyScore: Int = 50,
    val stressScore: Int = 50,
    val readinessScore: Int = 50,
    val recommendation: PawHealthRecommendation = PawHealthRecommendation.MODERATE,
    val confidence: PawHealthConfidence = PawHealthConfidence.LOW,
    val baselineDays: Int = 0,
    val baselineHrvRmssdMs: Double? = null,
    val baselineRestingHeartRateBpm: Double? = null,
    val baselineSleepHours: Double? = null,
    val hrvRmssdMs: Double? = null,
    val restingHeartRateBpm: Int? = null,
    val sleepHours: Float = 0f,
    val sleepEfficiencyPercent: Float? = null,
    val awakeMinutes: Int? = null,
    val trainingLoadToday: Int = 0,
    val acuteTrainingLoad7d: Int = 0,
    val baselineWeeklyTrainingLoad28d: Double? = null,
    val loadBalanceScore: Int = 100,
    val trainingLoadStatus: PawTrainingLoadStatus = PawTrainingLoadStatus.BALANCED,
    val recoveryTimeHours: Int = 0,
    val recommendedWorkout: PawRecommendedWorkout = PawRecommendedWorkout.STANDARD_WORKOUT,
    val recommendedWorkoutMinutes: Int = 30,
    val updatedAtEpochMillis: Long = 0L,
)

/**
 * Training load v1 works with the aggregate activity fields that PawHero already stores.
 * It deliberately does not pretend to be HR-zone/TRIMP until continuous workout HR exists.
 */
object PawTrainingLoadEngine {
    private const val HISTORY_DAYS = 28L

    fun dailyLoad(stats: DailyStats, stepGoal: Int): Int {
        val activeLoad = stats.activeMinutes.coerceAtLeast(0) * 2.0
        val strengthLoad = (stats.exercisePoints.coerceAtLeast(0) / 5.0).coerceAtMost(55.0)
        val yogaMinutes = stats.yogaHoldSeconds.coerceAtLeast(0) / 60.0
        val yogaLoad = (yogaMinutes * 0.8 + stats.yogaPosesCompleted.coerceAtLeast(0) * 1.2).coerceAtMost(35.0)
        val extraSteps = (stats.steps - (stepGoal * 0.60).roundToInt()).coerceAtLeast(0)
        val walkingLoad = (extraSteps / 1000.0 * 4.0).coerceAtMost(30.0)
        return (activeLoad + strengthLoad + yogaLoad + walkingLoad)
            .roundToInt()
            .coerceIn(0, 300)
    }

    fun summarize(
        profile: UserProfile,
        date: String,
        todayStats: DailyStats,
        history: List<DailyStats>,
    ): PawTrainingLoadSummary {
        val targetDate = runCatching { LocalDate.parse(date) }.getOrNull()
        val targets = PetGameEngine.buildTargets(profile)
        val merged = (history.filterNot { it.date == date } + todayStats.copy(date = date))
            .filter { it.date.isNotBlank() }
            .associateBy { it.date }
            .values
            .toList()

        val todayLoad = dailyLoad(todayStats, targets.stepGoal)
        if (targetDate == null) {
            return PawTrainingLoadSummary(todayLoad = todayLoad, acuteLoad7d = todayLoad)
        }

        fun ageInDays(stats: DailyStats): Long? = runCatching {
            ChronoUnit.DAYS.between(LocalDate.parse(stats.date), targetDate)
        }.getOrNull()

        val acuteLoads = merged.mapNotNull { stats ->
            val age = ageInDays(stats) ?: return@mapNotNull null
            if (age in 0L..6L) dailyLoad(stats, targets.stepGoal) else null
        }
        val acute7d = acuteLoads.sum().coerceAtLeast(todayLoad)

        val baselineRecords = merged.mapNotNull { stats ->
            val age = ageInDays(stats) ?: return@mapNotNull null
            if (age in 1L..HISTORY_DAYS) stats else null
        }
        val baselineWeekly = if (baselineRecords.size >= 7) {
            baselineRecords.sumOf { dailyLoad(it, targets.stepGoal) }.toDouble() /
                baselineRecords.size.toDouble() * 7.0
        } else null

        val fallbackWeekly = (targets.activityMinutesGoal * 2.0 * 5.0).coerceAtLeast(180.0)
        val reference = (baselineWeekly ?: fallbackWeekly).coerceAtLeast(1.0)
        val ratio = acute7d / reference
        val status = when {
            ratio < 0.60 -> PawTrainingLoadStatus.LOW
            ratio <= 1.25 -> PawTrainingLoadStatus.BALANCED
            ratio <= 1.60 -> PawTrainingLoadStatus.HIGH
            else -> PawTrainingLoadStatus.VERY_HIGH
        }
        val balance = when {
            ratio <= 1.10 -> 100
            ratio <= 1.25 -> (100 - (ratio - 1.10) * 100).roundToInt()
            ratio <= 1.60 -> (85 - (ratio - 1.25) * 100).roundToInt()
            else -> (50 - (ratio - 1.60) * 45).roundToInt()
        }.coerceIn(25, 100)

        return PawTrainingLoadSummary(
            todayLoad = todayLoad,
            acuteLoad7d = acute7d,
            baselineWeeklyLoad28d = baselineWeekly,
            loadBalanceScore = balance,
            status = status,
        )
    }
}

object PawHealthEngine {
    const val ALGORITHM_VERSION = "0.3.0"
    private const val BASELINE_WINDOW_DAYS = 21

    fun evaluate(
        profile: UserProfile,
        date: String,
        raw: PawHealthRawMetrics,
        history: List<PawHealthDailyRecord>,
        activeMinutesToday: Int = 0,
        training: PawTrainingLoadSummary = PawTrainingLoadSummary(),
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): PawHealthSnapshot {
        val prior = history
            .filter { it.date.isNotBlank() && it.date != date }
            .sortedBy { it.date }
            .takeLast(BASELINE_WINDOW_DAYS)

        val baselineHrv = median(prior.mapNotNull { it.hrvRmssdMs }.filter { it > 0.0 })
        val baselineRhr = median(prior.mapNotNull { it.restingHeartRateBpm?.toDouble() }.filter { it > 0.0 })
        val baselineSleep = median(prior.map { it.sleepHours.toDouble() }.filter { it > 0.0 })
        val baselineDays = prior.size.coerceAtMost(BASELINE_WINDOW_DAYS)

        val targetSleep = PetGameEngine.buildTargets(profile).sleepGoalHours.toDouble().coerceAtLeast(6.0)
        val sleepScore = calculateSleepScore(raw, targetSleep, baselineSleep)
        val hrvScore = relativeHigherIsBetter(raw.hrvRmssdMs, baselineHrv)
        val rhrScore = relativeLowerIsBetter(raw.restingHeartRateBpm?.toDouble(), baselineRhr)

        val recoveryInputs = mutableListOf<Pair<Int, Double>>()
        recoveryInputs += sleepScore to 0.45
        if (raw.hrvRmssdMs != null && baselineHrv != null) recoveryInputs += hrvScore to 0.35
        if (raw.restingHeartRateBpm != null && baselineRhr != null) recoveryInputs += rhrScore to 0.20
        val recovery = weightedAverage(recoveryInputs, fallback = sleepScore).coerceIn(0, 100)

        val activityStrain = (activeMinutesToday * 0.55).roundToInt().coerceIn(0, 30)
        val loadStrain = (training.todayLoad / 7).coerceIn(0, 30)
        val stress = (100 - recovery + activityStrain + loadStrain).coerceIn(0, 100)

        val sleepRecharge = ((sleepScore - 50) * 0.40).roundToInt()
        val recoveryRecharge = ((recovery - 50) * 0.50).roundToInt()
        val dailyDrain = (activeMinutesToday * 0.30 + training.todayLoad * 0.08)
            .roundToInt()
            .coerceAtMost(35)
        val pawEnergy = (55 + sleepRecharge + recoveryRecharge - dailyDrain).coerceIn(0, 100)

        val readiness = (
            recovery * 0.50 +
                pawEnergy * 0.20 +
                training.loadBalanceScore * 0.20 +
                (100 - stress) * 0.10
            ).roundToInt().coerceIn(0, 100)

        val signalCount = listOf(
            raw.sleepHours.takeIf { it > 0f },
            raw.hrvRmssdMs,
            raw.restingHeartRateBpm,
        ).count { it != null }
        val confidence = when {
            signalCount >= 3 && baselineDays >= 14 -> PawHealthConfidence.HIGH
            signalCount >= 2 || (signalCount >= 1 && baselineDays >= 7) -> PawHealthConfidence.MEDIUM
            else -> PawHealthConfidence.LOW
        }

        val recommendation = when {
            readiness >= 80 && training.status != PawTrainingLoadStatus.VERY_HIGH -> PawHealthRecommendation.HARD
            readiness >= 60 && training.status != PawTrainingLoadStatus.VERY_HIGH -> PawHealthRecommendation.MODERATE
            readiness >= 40 -> PawHealthRecommendation.EASY
            else -> PawHealthRecommendation.REST
        }
        val recoveryTimeHours = calculateRecoveryTimeHours(
            todayLoad = training.todayLoad,
            recovery = recovery,
            sleepScore = sleepScore,
            stress = stress,
        )
        val workout = chooseWorkout(profile, readiness, training.status)

        return PawHealthSnapshot(
            date = date,
            algorithmVersion = ALGORITHM_VERSION,
            sleepScore = sleepScore,
            recoveryScore = recovery,
            pawEnergyScore = pawEnergy,
            stressScore = stress,
            readinessScore = readiness,
            recommendation = recommendation,
            confidence = confidence,
            baselineDays = baselineDays,
            baselineHrvRmssdMs = baselineHrv,
            baselineRestingHeartRateBpm = baselineRhr,
            baselineSleepHours = baselineSleep,
            hrvRmssdMs = raw.hrvRmssdMs,
            restingHeartRateBpm = raw.restingHeartRateBpm,
            sleepHours = raw.sleepHours,
            sleepEfficiencyPercent = raw.sleepEfficiencyPercent,
            awakeMinutes = raw.awakeMinutes,
            trainingLoadToday = training.todayLoad,
            acuteTrainingLoad7d = training.acuteLoad7d,
            baselineWeeklyTrainingLoad28d = training.baselineWeeklyLoad28d,
            loadBalanceScore = training.loadBalanceScore,
            trainingLoadStatus = training.status,
            recoveryTimeHours = recoveryTimeHours,
            recommendedWorkout = workout.first,
            recommendedWorkoutMinutes = workout.second,
            updatedAtEpochMillis = nowEpochMillis,
        )
    }

    fun toDailyRecord(snapshot: PawHealthSnapshot): PawHealthDailyRecord = PawHealthDailyRecord(
        date = snapshot.date,
        sleepHours = snapshot.sleepHours,
        sleepScore = snapshot.sleepScore,
        hrvRmssdMs = snapshot.hrvRmssdMs,
        restingHeartRateBpm = snapshot.restingHeartRateBpm,
        recoveryScore = snapshot.recoveryScore,
        pawEnergyScore = snapshot.pawEnergyScore,
        stressScore = snapshot.stressScore,
        readinessScore = snapshot.readinessScore,
        trainingLoadToday = snapshot.trainingLoadToday,
        acuteTrainingLoad7d = snapshot.acuteTrainingLoad7d,
    )

    fun upsertHistory(
        history: List<PawHealthDailyRecord>,
        snapshot: PawHealthSnapshot,
        maxDays: Int = 120,
    ): List<PawHealthDailyRecord> {
        if (snapshot.date.isBlank()) return history
        val next = history.filterNot { it.date == snapshot.date } + toDailyRecord(snapshot)
        return next.sortedBy { it.date }.takeLast(maxDays)
    }

    private fun calculateRecoveryTimeHours(
        todayLoad: Int,
        recovery: Int,
        sleepScore: Int,
        stress: Int,
    ): Int {
        if (todayLoad <= 5) return 0
        var hours = when {
            todayLoad < 35 -> 4
            todayLoad < 70 -> 8
            todayLoad < 110 -> 12
            todayLoad < 160 -> 18
            todayLoad < 220 -> 24
            else -> 30
        }
        hours += when {
            recovery < 35 -> 8
            recovery < 55 -> 4
            recovery > 85 -> -3
            else -> 0
        }
        if (sleepScore < 50) hours += 3
        if (stress > 70) hours += 3
        return hours.coerceIn(0, 48)
    }

    private fun chooseWorkout(
        profile: UserProfile,
        readiness: Int,
        loadStatus: PawTrainingLoadStatus,
    ): Pair<PawRecommendedWorkout, Int> {
        if (loadStatus == PawTrainingLoadStatus.VERY_HIGH) {
            return if (readiness < 35) PawRecommendedWorkout.REST to 0
            else PawRecommendedWorkout.RECOVERY_YOGA to 20
        }
        if (loadStatus == PawTrainingLoadStatus.HIGH && readiness < 70) {
            return PawRecommendedWorkout.EASY_WALK to 25
        }
        return when {
            readiness < 30 -> PawRecommendedWorkout.REST to 0
            readiness < 45 -> PawRecommendedWorkout.RECOVERY_YOGA to 20
            readiness < 60 -> PawRecommendedWorkout.EASY_CARDIO to 25
            readiness < 80 -> PawRecommendedWorkout.STANDARD_WORKOUT to 35
            profile.goalType == GoalType.GAIN -> PawRecommendedWorkout.STRENGTH to 45
            profile.goalType == GoalType.LOSS -> PawRecommendedWorkout.INTERVAL_CARDIO to 35
            else -> PawRecommendedWorkout.STANDARD_WORKOUT to 40
        }
    }

    private fun calculateSleepScore(
        raw: PawHealthRawMetrics,
        targetSleepHours: Double,
        baselineSleepHours: Double?,
    ): Int {
        if (raw.sleepHours <= 0f) return 50
        val actual = raw.sleepHours.toDouble()
        val effectiveTarget = baselineSleepHours
            ?.takeIf { it in 6.0..10.0 }
            ?.let { (it * 0.35 + targetSleepHours * 0.65) }
            ?: targetSleepHours

        val deviationHours = abs(actual - effectiveTarget)
        val durationScore = (100 - deviationHours * 18).roundToInt().coerceIn(20, 100)
        val efficiencyScore = raw.sleepEfficiencyPercent
            ?.roundToInt()
            ?.coerceIn(45, 100)
            ?: 80
        val continuityScore = raw.awakeMinutes?.let { awake ->
            (100 - awake.coerceAtLeast(0) * 1.2).roundToInt().coerceIn(35, 100)
        } ?: 80

        return (
            durationScore * 0.55 +
                efficiencyScore * 0.25 +
                continuityScore * 0.20
            ).roundToInt().coerceIn(0, 100)
    }

    private fun relativeHigherIsBetter(current: Double?, baseline: Double?): Int {
        if (current == null || baseline == null || baseline <= 0.0) return 50
        val ratio = current / baseline
        return (50 + (ratio - 1.0) * 180.0).roundToInt().coerceIn(0, 100)
    }

    private fun relativeLowerIsBetter(current: Double?, baseline: Double?): Int {
        if (current == null || baseline == null || baseline <= 0.0) return 50
        val ratio = baseline / current.coerceAtLeast(1.0)
        return (50 + (ratio - 1.0) * 180.0).roundToInt().coerceIn(0, 100)
    }

    private fun weightedAverage(values: List<Pair<Int, Double>>, fallback: Int): Int {
        if (values.isEmpty()) return fallback
        val totalWeight = values.sumOf { it.second }
        if (totalWeight <= 0.0) return fallback
        return (values.sumOf { it.first * it.second } / totalWeight).roundToInt()
    }

    private fun median(values: List<Double>): Double? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[middle - 1] + sorted[middle]) / 2.0
        } else {
            sorted[middle]
        }
    }
}
