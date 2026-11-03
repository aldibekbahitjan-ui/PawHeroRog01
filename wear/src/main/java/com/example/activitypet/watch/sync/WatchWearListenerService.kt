package com.example.activitypet.watch.sync

import com.example.activitypet.sync.SyncPaths
import com.example.activitypet.sync.WatchPetStatePayload
import com.example.activitypet.watch.WatchRepository
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.serialization.json.Json

class WatchWearListenerService : WearableListenerService() {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        dataEvents.forEach { event ->
            if (event.dataItem.uri.path != SyncPaths.PET_STATE) return@forEach
            val payloadRaw = DataMapItem.fromDataItem(event.dataItem).dataMap.getString("payload") ?: return@forEach
            val payload = runCatching {
                json.decodeFromString(WatchPetStatePayload.serializer(), payloadRaw)
            }.getOrNull() ?: return@forEach
            WatchRepository.get(applicationContext).saveAndPublish(payload)
        }
    }
}
