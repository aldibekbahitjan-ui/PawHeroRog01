package com.example.activitypet.engine

import kotlinx.serialization.Serializable

@Serializable
enum class PawAvatarSyncStatus {
    LOCAL_ONLY,
    DIRTY,
    SYNCING,
    SYNCED,
    ERROR,
}

@Serializable
enum class PawAvatarRenderStatus {
    NOT_REQUESTED,
    QUEUED,
    RENDERING,
    BASE_READY,
    READY,
    FAILED,
}

@Serializable
data class PawAvatarAssetRef(
    val url: String,
    val version: Int,
    val contentType: String = "application/octet-stream",
    val byteSize: Long? = null,
    val sha256: String? = null,
)

@Serializable
data class PawAvatarRpgAssetRef(
    val atlas: PawAvatarAssetRef,
    val metadata: PawAvatarAssetRef,
)

@Serializable
data class PawAvatarManifest(
    val avatarId: String,
    val version: Int,
    val renderStatus: PawAvatarRenderStatus = PawAvatarRenderStatus.NOT_REQUESTED,
    val mobile3d: PawAvatarAssetRef? = null,
    val watch3d: PawAvatarAssetRef? = null,
    val rpg: PawAvatarRpgAssetRef? = null,
    val preview: PawAvatarAssetRef? = null,
    val updatedAtEpochMillis: Long = 0L,
)

@Serializable
data class PawAvatarCloudState(
    val pawId: String = "",
    val avatarId: String = "",
    val localVersion: Int = 1,
    val cloudVersion: Int = 0,
    val syncStatus: PawAvatarSyncStatus = PawAvatarSyncStatus.LOCAL_ONLY,
    val renderStatus: PawAvatarRenderStatus = PawAvatarRenderStatus.NOT_REQUESTED,
    val manifest: PawAvatarManifest? = null,
    val lastSyncAtEpochMillis: Long = 0L,
    val lastError: String? = null,
)

@Serializable
data class PawAvatarConfigEnvelope(
    val pawId: String,
    val avatarId: String,
    val version: Int,
    val avatar: PawAvatar,
)

@Serializable
data class PawAvatarConfigResponse(
    val pawId: String,
    val avatarId: String,
    val version: Int,
    val avatar: PawAvatar,
    val updatedAtEpochMillis: Long = 0L,
)

@Serializable
data class PawAvatarRenderResponse(
    val avatarId: String,
    val version: Int,
    val renderStatus: PawAvatarRenderStatus,
)
