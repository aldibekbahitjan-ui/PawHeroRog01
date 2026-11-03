package com.example.activitypet.watch.sync

import android.content.Context
import android.util.Log
import com.example.activitypet.sync.QuickActionPayload
import com.example.activitypet.sync.SyncPaths
import com.example.activitypet.sync.WatchPetStatePayload
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.Json

class WatchWearSyncRepository(context: Context) {
    private val appContext = context.applicationContext
    private val nodeClient = Wearable.getNodeClient(appContext)
    private val messageClient = Wearable.getMessageClient(appContext)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun sendQuickAction(payload: QuickActionPayload) {
        val data = json.encodeToString(QuickActionPayload.serializer(), payload).encodeToByteArray()
        try {
            val nodes = nodeClient.connectedNodes.await()
            nodes.forEach { node ->
                messageClient.sendMessage(node.id, SyncPaths.QUICK_ACTION, data).await()
            }
        } catch (e: Exception) {
            Log.e("WatchSync", "Failed to send quick action", e)
        }
    }

    fun encodePayload(payload: WatchPetStatePayload): String =
        json.encodeToString(WatchPetStatePayload.serializer(), payload)

    fun decodePayload(raw: String): WatchPetStatePayload? =
        runCatching { json.decodeFromString(WatchPetStatePayload.serializer(), raw) }.getOrNull()
}
