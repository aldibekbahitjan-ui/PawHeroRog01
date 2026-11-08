package com.example.activitypet.phone.sync

import com.example.activitypet.phone.PhoneRepository
import com.example.activitypet.sync.QuickActionPayload
import com.example.activitypet.sync.QuickActionType
import com.example.activitypet.sync.SyncPaths
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.serialization.json.Json

class PhoneWearListenerService : WearableListenerService() {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    override fun onMessageReceived(messageEvent: MessageEvent) {
        // Malformed/stale watch messages must not poison persistent counters or coordinates.
        if (messageEvent.data.size > 16_384) return
        val repository = PhoneRepository.get(applicationContext)

        when (messageEvent.path) {
            SyncPaths.QUICK_ACTION -> {
                val payload = runCatching {
                    json.decodeFromString(QuickActionPayload.serializer(), messageEvent.data.decodeToString())
                }.getOrNull() ?: return

                when (payload.actionType) {
                    QuickActionType.ADD_WATER -> repository.addWater(if (payload.amount > 0) payload.amount.coerceAtMost(2000) else 200)
                    QuickActionType.ADD_SLEEP -> repository.addSleep(0.5f)
                    QuickActionType.ADD_STEPS -> repository.addSteps(if (payload.amount > 0) payload.amount.coerceAtMost(50_000) else 1000)
                    QuickActionType.ADD_MEAL -> repository.addMeal(
                        calories = payload.caloriesEaten.coerceIn(0, 20_000),
                        protein = payload.proteinEaten.coerceIn(0, 3000),
                        carbs = payload.carbsEaten.coerceIn(0, 3000),
                        fat = payload.fatEaten.coerceIn(0, 3000),
                        isHealthy = true
                    )
                    QuickActionType.REQUEST_SYNC -> repository.syncNow()
                }
            }
            SyncPaths.MOVEMENT -> {
                val data = messageEvent.data.decodeToString().split(",")
                if (data.size == 2) {
                    val lat = data[0].toDoubleOrNull() ?: return
                    val lng = data[1].toDoubleOrNull() ?: return
                    if (!lat.isFinite() || !lng.isFinite() || lat !in -90.0..90.0 || lng !in -180.0..180.0) return
                    repository.recordMovementFromWatch(lat, lng)
                }
            }
        }
    }
}
