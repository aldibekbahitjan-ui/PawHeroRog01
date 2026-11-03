package com.example.activitypet.phone

import com.example.activitypet.engine.PawAvatarConfigEnvelope
import com.example.activitypet.engine.PawAvatarConfigResponse
import com.example.activitypet.engine.PawAvatarManifest
import com.example.activitypet.engine.PawAvatarRenderResponse
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

class PawAvatarHttpException(val statusCode: Int, message: String) : IllegalStateException(message)

class PawAvatarCloudClient(
    baseUrl: String,
    private val json: Json = Json { ignoreUnknownKeys = true; encodeDefaults = true },
) {
    private val root = baseUrl.trim().trimEnd('/')

    val isConfigured: Boolean get() = root.isNotBlank()

    fun getAvatarOrNull(avatarId: String): PawAvatarConfigResponse? {
        return try {
            val response = request(method = "GET", path = "/v1/avatars/$avatarId")
            json.decodeFromString(PawAvatarConfigResponse.serializer(), response)
        } catch (error: PawAvatarHttpException) {
            if (error.statusCode == 404) null else throw error
        }
    }

    fun putAvatar(envelope: PawAvatarConfigEnvelope): PawAvatarConfigResponse {
        val response = request(
            method = "PUT",
            path = "/v1/avatars/${envelope.avatarId}",
            body = json.encodeToString(envelope),
        )
        return json.decodeFromString(PawAvatarConfigResponse.serializer(), response)
    }

    fun requestRender(avatarId: String): PawAvatarRenderResponse {
        val response = request(
            method = "POST",
            path = "/v1/avatars/$avatarId/render",
            body = "{}",
        )
        return json.decodeFromString(PawAvatarRenderResponse.serializer(), response)
    }

    fun getManifest(avatarId: String): PawAvatarManifest {
        val response = request(method = "GET", path = "/v1/avatars/$avatarId/manifest")
        return json.decodeFromString(PawAvatarManifest.serializer(), response)
    }

    private fun request(method: String, path: String, body: String? = null): String {
        require(isConfigured) { "PAWAVATAR_API_BASE_URL is not configured" }
        val connection = (URL(root + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 8_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        try {
            if (body != null) {
                connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(body) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.let { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()
            if (code !in 200..299) {
                throw PawAvatarHttpException(code, "PawAvatar API HTTP $code: ${responseText.take(500)}")
            }
            return responseText
        } finally {
            connection.disconnect()
        }
    }
}
