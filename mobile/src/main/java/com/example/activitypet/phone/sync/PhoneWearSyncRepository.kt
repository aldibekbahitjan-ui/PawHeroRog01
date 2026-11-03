package com.example.activitypet.phone.sync

import android.content.Context
import com.example.activitypet.sync.SyncPaths
import com.example.activitypet.sync.WatchPetStatePayload
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.Json

class PhoneWearSyncRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dataClient = Wearable.getDataClient(appContext)
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    suspend fun pushState(payload: WatchPetStatePayload) {
        val request = PutDataMapRequest.create(SyncPaths.PET_STATE).apply {
            dataMap.putString("payload", json.encodeToString(WatchPetStatePayload.serializer(), payload))
            dataMap.putLong("updated_at", payload.updatedAtEpochMillis)
        }.asPutDataRequest().setUrgent()
        dataClient.putDataItem(request).await()
    }
}
