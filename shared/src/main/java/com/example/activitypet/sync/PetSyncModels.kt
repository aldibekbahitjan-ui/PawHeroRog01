package com.example.activitypet.sync

import com.example.activitypet.engine.AppLanguage
import kotlinx.serialization.Serializable

object SyncPaths {
    const val PET_STATE = "/pet_state"
    const val QUICK_ACTION = "/quick_action"
    const val SYNC_REQUEST = "/sync_request"
    const val MOVEMENT = "/movement"
}

@Serializable
enum class QuickActionType {
    ADD_WATER,
    ADD_SLEEP,
    ADD_STEPS,
    ADD_MEAL,
    REQUEST_SYNC,
}

@Serializable
data class QuickActionPayload(
    val actionType: QuickActionType,
    val amount: Int = 0,
    val sentAtEpochMillis: Long = 0L,
    val caloriesEaten: Int = 0,
    val calorieTarget: Int = 2000,
    val proteinEaten: Int = 0,
    val carbsEaten: Int = 0,
    val fatEaten: Int = 0,
    val hunger: Int = 0,
)

@Serializable
data class WatchPetStatePayload(
    val language: AppLanguage = AppLanguage.EN,
    val petName: String = "Lumi",
    val level: Int = 1,
    val streak: Int = 0,
    val evolutionStage: Int = 1,
    val mood: Int = 70,
    val energy: Int = 70,
    val hydration: Int = 70,
    val hunger: Int = 70,
    val steps: Int = 0,
    val stepGoal: Int = 8000,
    val waterMl: Int = 0,
    val waterTargetMl: Int = 1800,
    val sleepHours: Float = 0f,
    val sleepGoalHours: Float = 8f,
    val caloriesEaten: Int = 0,
    val calorieTarget: Int = 2000,
    val proteinEaten: Int = 0,
    val fatEaten: Int = 0,
    val carbsEaten: Int = 0,
    val dailyScore: Int = 0,
    val sleepScore: Int = 50,
    val recoveryScore: Int = 50,
    val pawEnergyScore: Int = 50,
    val stressScore: Int = 50,
    val readinessScore: Int = 50,
    val hrvRmssdMs: Double? = null,
    val restingHeartRateBpm: Int? = null,
    val healthConfidence: String = "LOW",
    val trainingLoadToday: Int = 0,
    val acuteTrainingLoad7d: Int = 0,
    val trainingLoadStatus: String = "BALANCED",
    val recoveryTimeHours: Int = 0,
    val recommendedWorkout: String = "STANDARD_WORKOUT",
    val recommendedWorkoutMinutes: Int = 30,
    val updatedAtEpochMillis: Long = 0L,
    val lastLat: Double = 0.0,
    val lastLng: Double = 0.0
)
