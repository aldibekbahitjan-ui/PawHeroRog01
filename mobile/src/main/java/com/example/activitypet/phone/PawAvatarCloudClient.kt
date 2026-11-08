package com.example.activitypet.phone

import com.example.activitypet.engine.PawAvatarConfigEnvelope
import com.example.activitypet.engine.PawAvatarConfigResponse
import com.example.activitypet.engine.PawAvatarManifest
import com.example.activitypet.engine.PawAvatarRenderResponse
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class PawAvatarHttpException(val statusCode: Int, message: String) : IllegalStateException(message)

/** Avatar storage is a separate service, not an AI provider. HTTPS, finite payloads,
 * cancellable calls, and non-redirecting transport apply here too. Its server must
 * enforce avatar ownership; the assistant reference gateway does not implement it. */
class PawAvatarCloudClient(
    baseUrl: String,
    private val json: Json = Json { ignoreUnknownKeys = true; encodeDefaults = true },
    private val accessToken: () -> String? = { null },
) {
    private val root = runCatching { AiGatewayTransport.validatedRoot(baseUrl) }.getOrNull()
    val isConfigured: Boolean get() = root != null

    suspend fun getAvatarOrNull(avatarId: String): PawAvatarConfigResponse? {
        return try {
            json.decodeFromString(PawAvatarConfigResponse.serializer(), request("GET", avatarPath(avatarId)))
        } catch (error: PawAvatarHttpException) {
            if (error.statusCode == 404) null else throw error
        }
    }

    suspend fun putAvatar(envelope: PawAvatarConfigEnvelope): PawAvatarConfigResponse {
        val response = request("PUT", avatarPath(envelope.avatarId), json.encodeToString(envelope))
        return json.decodeFromString(PawAvatarConfigResponse.serializer(), response)
    }

    suspend fun requestRender(avatarId: String): PawAvatarRenderResponse {
        val response = request("POST", avatarPath(avatarId) + "/render", "{}")
        return json.decodeFromString(PawAvatarRenderResponse.serializer(), response)
    }

    suspend fun getManifest(avatarId: String): PawAvatarManifest {
        val response = request("GET", avatarPath(avatarId) + "/manifest")
        return json.decodeFromString(PawAvatarManifest.serializer(), response)
    }

    private fun avatarPath(avatarId: String): String {
        require(avatarId.matches(Regex("[A-Za-z0-9_-]{1,128}"))) { "Invalid avatar identifier" }
        return "/v1/avatars/$avatarId"
    }

    private suspend fun request(method: String, path: String, body: String? = null): String {
        val configuredRoot = checkNotNull(root) { "HTTPS PawAvatar endpoint is not configured" }
        val payload = body?.toByteArray(Charsets.UTF_8)
        require(payload == null || payload.size <= 65_536) { "Avatar request exceeds limit" }
        return try {
            AiGatewayTransport.request(
                configuredRoot + path, method, payload, accessToken(), maximumResponseBytes = 131_072,
            )
        } catch (error: GatewayHttpException) {
            // The repository displays this text: do not include remote response bodies.
            throw PawAvatarHttpException(error.status, "PawAvatar API HTTP ${error.status}")
        }
    }
}
