package com.example.activitypet.watch

import android.content.Context
import com.example.activitypet.sync.QuickActionPayload
import com.example.activitypet.sync.QuickActionType
import com.example.activitypet.sync.WatchPetStatePayload
import com.example.activitypet.watch.sync.WatchWearSyncRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class WatchRepository private constructor(private val context: Context) {
    private val prefs = context.getSharedPreferences("watch_state", Context.MODE_PRIVATE)
    private val syncRepository = WatchWearSyncRepository(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _payload = MutableStateFlow(loadPayload())
    val payload: StateFlow<WatchPetStatePayload?> = _payload.asStateFlow()

    companion object {
        @Volatile private var INSTANCE: WatchRepository? = null
        fun get(context: Context): WatchRepository = INSTANCE ?: synchronized(this) {
            INSTANCE ?: WatchRepository(context.applicationContext).also { INSTANCE = it }
        }
    }

    fun requestSync() {
        scope.launch {
            syncRepository.sendQuickAction(QuickActionPayload(QuickActionType.REQUEST_SYNC, 0, System.currentTimeMillis()))
        }
    }

    fun addWater() {
        scope.launch {
            syncRepository.sendQuickAction(QuickActionPayload(QuickActionType.ADD_WATER, 200, System.currentTimeMillis()))
        }
    }

    fun saveAndPublish(payload: WatchPetStatePayload) {
        prefs.edit().putString("payload", syncRepository.encodePayload(payload)).apply()
        _payload.value = payload
    }

    fun refreshFromDisk() {
        _payload.value = loadPayload()
    }

    private fun loadPayload(): WatchPetStatePayload? {
        val raw = prefs.getString("payload", null) ?: return null
        return syncRepository.decodePayload(raw)
    }
}

class WatchViewModel(app: android.app.Application) : androidx.lifecycle.AndroidViewModel(app) {
    private val repository = WatchRepository.get(app)
    val payload: StateFlow<WatchPetStatePayload?> = repository.payload

    init {
        repository.requestSync()
    }

    fun addWater() = repository.addWater()
    fun refresh() = repository.refreshFromDisk()
    fun requestSync() = repository.requestSync()
}
