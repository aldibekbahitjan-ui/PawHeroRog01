package com.example.activitypet.phone

import android.graphics.Bitmap
import android.util.Base64
import com.example.activitypet.engine.AppLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.SocketTimeoutException

@Serializable
data class FoodAiResponse(
    val dishName: String? = null,
    val servingGrams: Double? = null,
    val calories: Double? = null,
    val carbs: Double? = null,
    val fat: Double? = null,
    val protein: Double? = null,
    val isHealthy: Boolean? = null,
    val chatResponse: String? = null,
)

data class FoodAiConversationTurn(val text: String, val isUser: Boolean)

/** Source-compatible with the former direct-Gemini client. The legacy apiKey argument
 * is intentionally ignored: provider credentials must never be sent from an APK. */
@Suppress("UNUSED_PARAMETER")
class FoodAiService(apiKey: String, private val language: AppLanguage = AppLanguage.EN) {
    private val json = Json { ignoreUnknownKeys = true }
    private val ru get() = language == AppLanguage.RU

    suspend fun analyzeFoodCombined(
        bitmap: Bitmap?,
        userText: String?,
        conversation: List<FoodAiConversationTurn> = emptyList(),
    ): FoodAiResponse? {
        if (bitmap == null && userText.isNullOrBlank()) return null
        when (AiGatewayConfiguration.state()) {
            AiGatewayState.NOT_CONFIGURED -> return message(
                "Облачный AI пока не подключён. Фото и сообщения не отправлены. Питание можно записать вручную; камера и йога работают на устройстве.",
                "Cloud AI is not connected. Your photo and message were not sent. Log meals manually; camera workouts and yoga run on device.",
            )
            AiGatewayState.AUTH_REQUIRED -> return message(
                "Для облачного AI нужна действующая сессия. Фото и сообщения не отправлены. В этой версии вход в AI ещё не подключён; ручной дневник доступен.",
                "Cloud AI needs an authenticated session. Your photo and message were not sent. AI sign-in is not connected in this version; the manual diary is available.",
            )
            AiGatewayState.READY_UNVERIFIED -> Unit
        }
        if (userText != null && userText.length > 4000) return message(
            "Сообщение слишком длинное: максимум 4000 символов. Оно не отправлено.",
            "Message too long: use at most 4000 characters. It was not sent.",
        )
        return try {
            val body = withContext(Dispatchers.Default) {
                ensureActive()
                val request = JSONObject()
                    .put("language", language.name)
                    .put("message", userText?.trim().orEmpty())
                val turns = JSONArray()
                conversation.takeLast(8).forEach { turn ->
                    val text = turn.text.trim().take(1200)
                    if (text.isNotEmpty()) turns.put(JSONObject().put("text", text).put("isUser", turn.isUser))
                }
                request.put("conversation", turns)
                if (bitmap != null) {
                    request.put("image", JSONObject().put("mimeType", "image/jpeg").put("data", bitmap.toBoundedJpeg()))
                }
                ensureActive()
                request.toString().toByteArray(Charsets.UTF_8)
            }
            val response = AiGatewayTransport.post(
                BuildConfig.AI_GATEWAY_BASE_URL, AiGatewayConfiguration.accessToken(), body,
            )
            val root = JSONObject(response)
            val result = root.getJSONObject("result")
            val parsed = json.decodeFromString(FoodAiResponse.serializer(), result.toString())
            requireValidResponse(parsed)
            if (parsed.dishName != null && parsed.chatResponse.isNullOrBlank()) {
                parsed.copy(chatResponse = mealSummary(parsed))
            } else parsed
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: GatewayHttpException) {
            when (error.status) {
                401, 403 -> message("Сессия AI истекла или не принята сервером. Требуется повторный вход.", "The AI session expired or was rejected. Sign in again.")
                413, 422, 400 -> message("AI не принял запрос. Используйте короткое описание или другое фото.", "AI could not accept this request. Use a shorter description or another photo.")
                429 -> message("Лимит запросов AI исчерпан. Попробуйте через минуту.", "AI request limit reached. Try again in a minute.")
                503 -> message("AI на сервере пока недоступен. Используйте ручной дневник.", "Server AI is not available. Use the manual diary.")
                else -> message("AI не смог ответить. Запись питания не создана; попробуйте позже.", "AI could not answer. No meal entry was created; try again later.")
            }
        } catch (timeout: SocketTimeoutException) {
            message("Время ожидания AI истекло. Запись питания не создана.", "AI timed out. No meal entry was created.")
        } catch (tooLarge: GatewaySizeException) {
            message("Фото или ответ превышает допустимый размер. Запись питания не создана.", "The photo or response exceeds the size limit. No meal entry was created.")
        } catch (error: Exception) {
            // No prompt, image, response body, token, or provider error is logged.
            message("AI недоступен или вернул неподходящий ответ. Запись питания не создана; проверьте сеть или используйте ручной дневник.", "AI is unavailable or returned an invalid response. No meal entry was created; check the network or use the manual diary.")
        }
    }

    private fun message(russian: String, english: String) = FoodAiResponse(chatResponse = if (ru) russian else uiTranslate(language, english))

    private fun requireValidResponse(value: FoodAiResponse) {
        require(value.chatResponse == null || value.chatResponse.length in 1..6000)
        val hasMeal = value.dishName != null || listOf(value.calories, value.protein, value.carbs, value.fat, value.servingGrams).any { it != null }
        if (hasMeal) {
            require(!value.dishName.isNullOrBlank() && value.dishName.length <= 120)
            require(value.servingGrams?.let { it.isFinite() && it > 0 && it <= 10000 } == true)
            require(value.calories?.let { it.isFinite() && it in 0.0..20000.0 } == true)
            listOf(value.protein, value.carbs, value.fat).forEach { amount ->
                require(amount?.let { it.isFinite() && it in 0.0..10000.0 } == true)
            }
        } else require(!value.chatResponse.isNullOrBlank())
    }

    private fun mealSummary(value: FoodAiResponse): String {
        val portion = value.servingGrams!!.toInt()
        val kcal = value.calories!!.toInt()
        val protein = value.protein!!.toInt()
        val carbs = value.carbs!!.toInt()
        val fat = value.fat!!.toInt()
        return if (ru) "${value.dishName}\nОценка порции: $portion г · $kcal ккал\nБ: $protein г · У: $carbs г · Ж: $fat г\nЭто приблизительная оценка. Проверьте перед сохранением."
        else "${value.dishName}\nEstimated portion: ${portion}g · $kcal kcal\nProtein: ${protein}g · Carbs: ${carbs}g · Fat: ${fat}g\nThis is an estimate. Review before saving."
    }

    private fun Bitmap.toBoundedJpeg(): String {
        require(!isRecycled && width > 0 && height > 0)
        val ratio = minOf(1.0, 1024.0 / maxOf(width, height))
        val resized = if (ratio < 1.0) Bitmap.createScaledBitmap(this, maxOf(1, (width * ratio).toInt()), maxOf(1, (height * ratio).toInt()), true) else this
        try {
            val output = object : ByteArrayOutputStream() {
                override fun write(buffer: ByteArray, offset: Int, length: Int) {
                    if (size() + length > 800_000) throw GatewaySizeException()
                    super.write(buffer, offset, length)
                }
                override fun write(value: Int) {
                    if (size() >= 800_000) throw GatewaySizeException()
                    super.write(value)
                }
            }
            check(resized.compress(Bitmap.CompressFormat.JPEG, 80, output))
            if (output.size() > 800_000) throw GatewaySizeException()
            return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
        } finally {
            if (resized !== this) resized.recycle()
        }
    }
}
