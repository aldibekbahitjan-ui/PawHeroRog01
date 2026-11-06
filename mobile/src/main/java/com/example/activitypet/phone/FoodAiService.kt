package com.example.activitypet.phone

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.activitypet.engine.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class FoodAiResponse(
    val dishName: String? = null,
    val servingGrams: Double? = null,
    val calories: Double? = null,
    val carbs: Double? = null,
    val fat: Double? = null,
    val protein: Double? = null,
    val isHealthy: Boolean? = null,
    val chatResponse: String? = null
)

data class FoodAiConversationTurn(
    val text: String,
    val isUser: Boolean,
)

class FoodAiService(private val apiKey: String, private val language: AppLanguage = AppLanguage.EN) {
    private val json = Json { ignoreUnknownKeys = true }

    private val endpoint =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"

    private val responseLanguageName: String = when (language) {
        AppLanguage.EN -> "English"
        AppLanguage.RU -> "Russian"
        AppLanguage.KK -> "Kazakh"
        AppLanguage.ZH -> "Simplified Chinese"
        AppLanguage.ES -> "Spanish"
        AppLanguage.JA -> "Japanese"
        AppLanguage.FR -> "French"
    }

    private val systemPrompt = """
        You are a nutrition expert and a friendly food assistant inside a fitness RPG pet app.
        Always communicate in $responseLanguageName. For JSON meal analysis, localize dishName to $responseLanguageName.

        Response rules:
        1. If the user sends a food photo or asks to analyze a specific meal, return valid JSON only, without markdown or extra text:
           {"dishName":"Localized dish name","servingGrams":250,"calories":123,"protein":10.5,"carbs":20.0,"fat":5.2,"isHealthy":true}
           Use the key calories. servingGrams is required; estimate it when unknown.
        2. If the user changes the portion, recalculate using the new grams and return the same JSON structure.
        3. For normal conversation, answer briefly and warmly in $responseLanguageName without JSON.
        4. Estimate calories and macros realistically and clearly indicate estimated servingGrams.
        5. If the user asks for a meal plan, menu, diet, or personalized nutrition schedule, do not create it until the conversation confirms all of the following: food allergies, food intolerances, medically required dietary restrictions, dietary pattern, and the user's goal. If anything is missing, ask for all missing details in one concise message and clearly say that a personalized plan has not been generated yet. After the details are confirmed, provide an informational plan, identify likely allergens in each meal, remind the user to check product labels, and never claim that a meal is guaranteed allergen-free.
        6. Do not diagnose, prescribe treatment, or replace advice from a physician or registered dietitian. For medical conditions, pregnancy, eating disorders, or severe allergies, keep the guidance general and recommend professional review.
    """.trimIndent()

    suspend fun analyzeFoodCombined(
        bitmap: Bitmap?,
        userText: String?,
        conversation: List<FoodAiConversationTurn> = emptyList(),
    ): FoodAiResponse? {
        if (bitmap == null && userText.isNullOrBlank()) return null

        val cleanApiKey = apiKey.trim()
        if (cleanApiKey.isBlank()) {
            return FoodAiResponse(
                chatResponse = if (language == AppLanguage.RU) "Облачный AI пока не подключён. Фото и сообщения не отправлены. Питание можно записать вручную на главном экране; тренировки с камерой и йога работают без AI‑сервиса." else "Cloud AI is not connected. Your photo and message were not sent. Log meals manually from Home; camera workouts and yoga work on device."
            )
        }

        return withContext(Dispatchers.IO) {
            try {
                val requestBody = buildRequestBody(bitmap, userText, conversation)
                val responseBody = postGenerateContent(cleanApiKey, requestBody)
                val responseText = extractGeminiText(responseBody)?.trim()

                if (responseText.isNullOrBlank()) {
                    Log.w("Gemini", "Empty model response")
                    FoodAiResponse(chatResponse = uiTranslate(language, extractGeminiError(responseBody) ?: "Gemini returned an empty response."))
                } else {
                    parseFoodOrChat(responseText)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Gemini", "Request failed: ${e.javaClass.simpleName}")
                FoodAiResponse(
                    chatResponse = uiTranslate(language, "Gemini request failed: ${e.message ?: "unknown error"}")
                )
            }
        }
    }

    private fun buildRequestBody(
        bitmap: Bitmap?,
        userText: String?,
        conversation: List<FoodAiConversationTurn>,
    ): String {
        val parts = JSONArray()

        if (bitmap != null) {
            parts.put(
                JSONObject().put(
                    "inline_data",
                    JSONObject()
                        .put("mime_type", "image/jpeg")
                        .put("data", bitmap.toJpegBase64())
                )
            )
        }

        val promptText = when {
            !userText.isNullOrBlank() -> userText.trim()
            bitmap != null -> "Analyze this meal photo. Estimate dish name, servingGrams, calories, protein, carbs, fat, and healthiness. Return JSON only."
            else -> ""
        }

        if (promptText.isNotBlank()) {
            parts.put(JSONObject().put("text", promptText))
        }

        val contents = JSONArray()
        conversation
            .takeLast(8)
            .forEach { turn ->
                val text = turn.text.trim().take(1_200)
                if (text.isNotBlank()) {
                    contents.put(
                        JSONObject()
                            .put("role", if (turn.isUser) "user" else "model")
                            .put("parts", JSONArray().put(JSONObject().put("text", text)))
                    )
                }
            }
        contents.put(
            JSONObject()
                .put("role", "user")
                .put("parts", parts)
        )

        return JSONObject()
            .put(
                "system_instruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemPrompt))
                )
            )
            .put(
                "contents",
                contents
            )
            .put(
                "generationConfig",
                JSONObject()
                    .put("temperature", 0.25)
                    .put("topP", 0.9)
                    .put("maxOutputTokens", 1024)
                    .put("responseMimeType", "text/plain")
            )
            .toString()
    }

    private fun postGenerateContent(apiKey: String, requestBody: String): String {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 25_000
            readTimeout = 45_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("x-goog-api-key", apiKey)
        }

        return try {
            connection.outputStream.use { output ->
                output.write(requestBody.toByteArray(Charsets.UTF_8))
            }

            val stream = if (connection.responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream ?: connection.inputStream
            }
            val response = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }

            if (connection.responseCode !in 200..299) {
                val message = extractGeminiError(response) ?: "HTTP ${connection.responseCode}"
                throw IllegalStateException(message)
            }

            response
        } finally {
            connection.disconnect()
        }
    }

    private fun extractGeminiText(responseBody: String): String? {
        val root = JSONObject(responseBody)
        if (root.has("error")) return null

        val candidates = root.optJSONArray("candidates") ?: return null
        val texts = mutableListOf<String>()

        for (i in 0 until candidates.length()) {
            val parts = candidates
                .optJSONObject(i)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?: continue

            for (j in 0 until parts.length()) {
                val text = parts.optJSONObject(j)?.optString("text").orEmpty()
                if (text.isNotBlank()) texts.add(text)
            }
        }

        return texts.joinToString(separator = "\n").takeIf { it.isNotBlank() }
    }

    private fun extractGeminiError(responseBody: String): String? {
        return runCatching {
            val error = JSONObject(responseBody).optJSONObject("error") ?: return@runCatching null
            val message = error.optString("message")
            val status = error.optString("status")
            when {
                message.isNotBlank() && status.isNotBlank() -> "$status: $message"
                message.isNotBlank() -> message
                else -> null
            }
        }.getOrNull()
    }

    private fun parseFoodOrChat(responseText: String): FoodAiResponse {
        val jsonPart = extractJsonObject(responseText)
        if (jsonPart != null) {
            parseFoodJson(jsonPart)?.let { return it.copy(chatResponse = prettyMealResponse(it)) }
        }
        parseLooseFoodJson(responseText)?.let { return it.copy(chatResponse = prettyMealResponse(it)) }
        return FoodAiResponse(chatResponse = responseText)
    }

    private fun parseFoodJson(jsonText: String): FoodAiResponse? {
        return try {
            val obj = JSONObject(jsonText)
            FoodAiResponse(
                dishName = obj.optStringOrNull("dishName")
                    ?: obj.optStringOrNull("name")
                    ?: obj.optStringOrNull("meal")
                    ?: obj.optStringOrNull("dish"),
                servingGrams = obj.optDoubleOrNull("servingGrams", "servingGram", "grams", "portionGrams", "weightGrams", "estimatedGrams"),
                calories = obj.optDoubleOrNull("calories", "calorie", "kcal", "colories"),
                protein = obj.optDoubleOrNull("protein", "proteinG", "proteins"),
                carbs = obj.optDoubleOrNull("carbs", "carbohydrates", "carbsG"),
                fat = obj.optDoubleOrNull("fat", "fats", "fatG"),
                isHealthy = obj.optBooleanOrNull("isHealthy", "healthy")
            ).takeIf { it.hasMealData() }
        } catch (jsonException: Exception) {
            try {
                json.decodeFromString<FoodAiResponse>(jsonText).takeIf { it.hasMealData() }
            } catch (serializationException: Exception) {
                Log.e("Gemini", "Parse error: ${serializationException.message}")
                null
            }
        }
    }

    private fun FoodAiResponse.hasMealData(): Boolean =
        !dishName.isNullOrBlank() || calories != null || protein != null || carbs != null || fat != null

    private fun parseLooseFoodJson(text: String): FoodAiResponse? {
        val response = FoodAiResponse(
            dishName = findStringField(text, "dishName", "name", "meal", "dish"),
            servingGrams = findNumberField(text, "servingGrams", "servingGram", "grams", "portionGrams", "weightGrams", "estimatedGrams"),
            calories = findNumberField(text, "calories", "calorie", "kcal", "colories"),
            protein = findNumberField(text, "protein", "proteinG", "proteins"),
            carbs = findNumberField(text, "carbs", "carbohydrates", "carbsG"),
            fat = findNumberField(text, "fat", "fats", "fatG"),
            isHealthy = findBooleanField(text, "isHealthy", "healthy")
        )
        return response.takeIf { it.hasMealData() }
    }

    private fun prettyMealResponse(response: FoodAiResponse): String {
        val dish = response.dishName?.takeIf { it.isNotBlank() } ?: "Estimated meal"
        val grams = response.servingGrams?.toInt() ?: 0
        val calories = response.calories?.toInt() ?: 0
        val protein = response.protein?.toInt() ?: 0
        val carbs = response.carbs?.toInt() ?: 0
        val fat = response.fat?.toInt() ?: 0
        val gramsText = if (grams > 0) "⚖️ Estimated portion: ${grams}g\n" else "⚖️ Estimated portion: not specified\n"
        return uiTranslate(
            language,
            "🍽️ $dish\n${gramsText}🔥 $calories kcal • 💪 ${protein}g protein • 🍞 ${carbs}g carbs • 🥑 ${fat}g fat\n🦊 Review, then save as pet food fuel."
        )
    }

    private fun findStringField(text: String, vararg keys: String): String? {
        for (key in keys) {
            val keyRegex = Regex.escape(key)
            val match = Regex("\"$keyRegex\"\\s*:\\s*\"([^\\\"]+)\"", RegexOption.IGNORE_CASE).find(text)
            val value = match?.groupValues?.getOrNull(1)?.trim()
            if (!value.isNullOrBlank()) return value
        }
        return null
    }

    private fun findNumberField(text: String, vararg keys: String): Double? {
        for (key in keys) {
            val keyRegex = Regex.escape(key)
            val match = Regex("\"$keyRegex\"\\s*:\\s*\"?(-?\\d+(?:[.,]\\d*)?)", RegexOption.IGNORE_CASE).find(text)
            val raw = match?.groupValues?.getOrNull(1)
                ?.replace(',', '.')
                ?.trimEnd('.')
                ?.trim()
            raw?.toDoubleOrNull()?.let { return it }
        }
        return null
    }

    private fun findBooleanField(text: String, vararg keys: String): Boolean? {
        for (key in keys) {
            val keyRegex = Regex.escape(key)
            val match = Regex("\"$keyRegex\"\\s*:\\s*\"?(true|false|1|0|yes|no|healthy|unhealthy)\"?", RegexOption.IGNORE_CASE).find(text)
            when (match?.groupValues?.getOrNull(1)?.lowercase()) {
                "true", "1", "yes", "healthy" -> return true
                "false", "0", "no", "unhealthy" -> return false
            }
        }
        return null
    }

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (has(key) && !isNull(key)) optString(key).trim().takeIf { it.isNotBlank() } else null

    private fun JSONObject.optDoubleOrNull(vararg keys: String): Double? {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val raw = optString(key).replace(",", ".").trim()
                raw.toDoubleOrNull()?.let { return it }
            }
        }
        return null
    }

    private fun JSONObject.optBooleanOrNull(vararg keys: String): Boolean? {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                return when (optString(key).trim().lowercase()) {
                    "true", "1", "yes", "healthy" -> true
                    "false", "0", "no", "unhealthy" -> false
                    else -> optBoolean(key)
                }
            }
        }
        return null
    }

    private fun extractJsonObject(text: String): String? {
        val cleaned = text
            .replace("```json", "```")
            .substringAfter("```", text)
            .substringBefore("```", text)
            .trim()

        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        return if (start >= 0 && end > start) cleaned.substring(start, end + 1) else null
    }

    private fun Bitmap.toJpegBase64(): String {
        val output = ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.JPEG, 86, output)
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }
}
