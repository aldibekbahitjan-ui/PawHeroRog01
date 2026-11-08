package com.example.activitypet.phone

import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.Future
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.net.ssl.HttpsURLConnection
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** A session credential supplied by the app's real identity flow, never a provider key.
 * It is intentionally memory-only: clear it on sign-out. No sign-in is simulated here. */
object AiGatewaySession {
    @Volatile private var bearer: String = ""
    fun setAccessToken(token: String) {
        require(token.length <= 4096 && token.none { it == '\r' || it == '\n' })
        bearer = token.trim()
    }
    fun clear() { bearer = "" }
    internal fun accessToken(): String = bearer
}

enum class AiGatewayState { NOT_CONFIGURED, AUTH_REQUIRED, READY_UNVERIFIED }

object AiGatewayConfiguration {
    fun state(): AiGatewayState = when {
        BuildConfig.AI_GATEWAY_BASE_URL.isBlank() -> AiGatewayState.NOT_CONFIGURED
        runCatching { AiGatewayTransport.validatedRoot(BuildConfig.AI_GATEWAY_BASE_URL) }.isFailure -> AiGatewayState.NOT_CONFIGURED
        accessToken().isBlank() -> AiGatewayState.AUTH_REQUIRED
        else -> AiGatewayState.READY_UNVERIFIED
    }

    internal fun accessToken(): String = AiGatewaySession.accessToken().ifBlank {
        if (BuildConfig.DEBUG) BuildConfig.AI_GATEWAY_DEV_TOKEN.trim() else ""
    }
}

internal class GatewayHttpException(val status: Int) : Exception("Gateway HTTP $status")
internal class GatewaySizeException : Exception("Gateway payload exceeds limit")

/** Strict HTTPS; no redirect can forward an Authorization header to another host.
 * Requests run in a bounded pool. Cancellation/deadline disconnect the active socket;
 * connect/read timeouts remain a second bound on platforms where disconnect is delayed. */
internal object AiGatewayTransport {
    const val MAX_REQUEST_BYTES = 1_500_000
    const val MAX_RESPONSE_BYTES = 32_768
    private const val DEADLINE_MS = 35_000L
    private val daemonFactory = ThreadFactory { task ->
        Thread(task, "pawhero-gateway").apply { isDaemon = true }
    }
    private val workers = ThreadPoolExecutor(
        2, 2, 30, TimeUnit.SECONDS, ArrayBlockingQueue(4), daemonFactory,
        ThreadPoolExecutor.AbortPolicy(),
    )
    private val deadlines = ScheduledThreadPoolExecutor(1, daemonFactory).apply {
        removeOnCancelPolicy = true
    }

    fun validatedRoot(baseUrl: String): String {
        val root = baseUrl.trim().trimEnd('/')
        val parsed = URL(root)
        require(parsed.protocol == "https" && parsed.host.isNotBlank()) { "HTTPS gateway required" }
        require(parsed.userInfo == null && parsed.query == null && parsed.ref == null) { "Invalid gateway URL" }
        return root
    }

    suspend fun post(baseUrl: String, token: String, request: ByteArray): String {
        val endpoint = URL(validatedRoot(baseUrl) + "/v1/assistant")
        require(token.isNotBlank() && token.length <= 4096 && token.none { it == '\r' || it == '\n' })
        return request(endpoint.toString(), "POST", request, token)
    }

    suspend fun request(
        endpoint: String,
        method: String,
        body: ByteArray? = null,
        token: String? = null,
        maximumResponseBytes: Int = MAX_RESPONSE_BYTES,
    ): String {
        val target = URL(validatedRoot(endpoint))
        require(method in setOf("GET", "PUT", "POST"))
        require(maximumResponseBytes in 1..131_072)
        require(token == null || (token.length <= 4096 && token.none { it == '\r' || it == '\n' }))
        if (body != null && body.size > MAX_REQUEST_BYTES) throw GatewaySizeException()
        return suspendCancellableCoroutine { continuation ->
            val finished = AtomicBoolean(false)
            val connection = AtomicReference<HttpURLConnection?>()
            val future = AtomicReference<Future<*>?>()
            val timer = deadlines.schedule({
                if (finished.compareAndSet(false, true)) {
                    connection.get()?.disconnect()
                    future.get()?.cancel(true)
                    continuation.resumeWithException(SocketTimeoutException("Gateway deadline exceeded"))
                }
            }, DEADLINE_MS, TimeUnit.MILLISECONDS)
            continuation.invokeOnCancellation {
                finished.set(true)
                timer.cancel(false)
                connection.get()?.disconnect()
                future.get()?.cancel(true)
            }
            try {
                val task = workers.submit {
                    try {
                        if (finished.get()) return@submit
                        val active = (target.openConnection() as HttpsURLConnection).apply {
                            requestMethod = method
                            instanceFollowRedirects = false
                            connectTimeout = 8_000
                            // The server may spend up to 25 seconds generating an answer.
                            // A separate 35-second wall deadline also bounds trickling reads.
                            readTimeout = 30_000
                            if (body != null) {
                                doOutput = true
                                setFixedLengthStreamingMode(body.size)
                            }
                            if (!token.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $token")
                            setRequestProperty("Content-Type", "application/json; charset=utf-8")
                            setRequestProperty("Accept", "application/json")
                            setRequestProperty("Accept-Encoding", "identity")
                        }
                        connection.set(active)
                        if (finished.get()) return@submit
                        if (body != null) active.outputStream.use { it.write(body) }
                        val code = active.responseCode
                        // Error bodies can contain prompt/provider details: never surface or log them.
                        if (code !in 200..299) throw GatewayHttpException(code)
                        if (active.contentLengthLong > maximumResponseBytes) throw GatewaySizeException()
                        val response = active.inputStream.use { readBounded(it, maximumResponseBytes) }
                        if (finished.compareAndSet(false, true)) continuation.resume(response)
                    } catch (error: Exception) {
                        if (finished.compareAndSet(false, true)) continuation.resumeWithException(error)
                    } finally {
                        timer.cancel(false)
                        connection.getAndSet(null)?.disconnect()
                    }
                }
                future.set(task)
                if (finished.get()) task.cancel(true)
            } catch (error: Exception) {
                timer.cancel(false)
                if (finished.compareAndSet(false, true)) continuation.resumeWithException(error)
            }
        }
    }

    fun readBounded(input: InputStream, maximum: Int): String {
        val output = ByteArrayOutputStream(minOf(maximum, 8192))
        val buffer = ByteArray(4096)
        while (true) {
            if (Thread.currentThread().isInterrupted) throw InterruptedException()
            val count = input.read(buffer)
            if (count == -1) break
            if (output.size() + count > maximum) throw GatewaySizeException()
            output.write(buffer, 0, count)
        }
        return output.toString(Charsets.UTF_8.name())
    }
}
