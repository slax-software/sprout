package com.example.data.firebase

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.roundToInt

enum class ScanConfidence(val label: String) {
    HIGH("High confidence"),
    MEDIUM("Good estimate"),
    LOW("Rough estimate");

    companion object {
        fun fromRaw(raw: String?): ScanConfidence = when (raw?.lowercase()) {
            "high" -> HIGH
            "medium" -> MEDIUM
            else -> LOW
        }
    }
}

data class ScannedFoodItem(
    val name: String,
    val estimatedPortion: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
)

data class FoodScanResult(
    val isFood: Boolean,
    val mealName: String,
    val servingLabel: String,
    val totalCalories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val confidence: ScanConfidence,
    val friendlyNote: String,
    val items: List<ScannedFoodItem>,
) {
    fun scaled(multiplier: Double): FoodScanResult {
        val factor = multiplier.coerceIn(0.25, 5.0)
        return copy(
            totalCalories = (totalCalories * factor).roundToInt().coerceAtLeast(0),
            proteinG = roundOneDecimal(proteinG * factor),
            carbsG = roundOneDecimal(carbsG * factor),
            fatG = roundOneDecimal(fatG * factor),
            items = items.map { item ->
                item.copy(
                    calories = (item.calories * factor).roundToInt().coerceAtLeast(0),
                    proteinG = roundOneDecimal(item.proteinG * factor),
                    carbsG = roundOneDecimal(item.carbsG * factor),
                    fatG = roundOneDecimal(item.fatG * factor),
                )
            },
        )
    }

    companion object {
        private fun roundOneDecimal(value: Double): Double =
            (value * 10.0).roundToInt() / 10.0
    }
}

class FoodPhotoAnalyzer {
    private val itemSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Name of the individual food item visible on the plate"),
            "estimatedPortion" to Schema.string(description = "Human-readable portion estimate, e.g. '1 cup', '4 oz', '2 slices'"),
            "calories" to Schema.integer(description = "Estimated calories (kcal) for this item"),
            "proteinG" to Schema.double(description = "Estimated protein in grams"),
            "carbsG" to Schema.double(description = "Estimated carbohydrates in grams"),
            "fatG" to Schema.double(description = "Estimated fat in grams"),
        ),
    )

    private val mealScanSchema = Schema.obj(
        properties = mapOf(
            "isFood" to Schema.boolean(description = "True if the photo clearly shows food or a drink; false otherwise"),
            "mealName" to Schema.string(description = "Short, friendly name for the overall meal (e.g. 'Grilled chicken salad with avocado')"),
            "servingLabel" to Schema.string(description = "Overall portion description (e.g. '1 plate (~350g)' or '1 bowl')"),
            "totalCalories" to Schema.integer(description = "Total estimated calories (kcal) for the entire pictured meal"),
            "proteinG" to Schema.double(description = "Total estimated protein in grams"),
            "carbsG" to Schema.double(description = "Total estimated carbohydrates in grams"),
            "fatG" to Schema.double(description = "Total estimated fat in grams"),
            "confidence" to Schema.enumeration(
                values = listOf("high", "medium", "low"),
                description = "How confident you are in the calorie estimate based on photo clarity and visible ingredients",
            ),
            "friendlyNote" to Schema.string(description = "Warm, plain-language 1-2 sentence explanation of what you saw and any hidden calorie tips (like dressing or cooking oil). If isFood is false, kindly ask for a clear meal photo."),
            "items" to Schema.array(
                items = itemSchema,
                description = "Breakdown of each visible food item on the plate (empty if isFood is false)",
            ),
        ),
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = mealScanSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(SYSTEM_INSTRUCTION) },
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(SYSTEM_INSTRUCTION) },
        )
    }

    suspend fun analyzeMealPhoto(bitmap: Bitmap): FoodScanResult {
        val prompt = content {
            image(bitmap)
            text(
                "Please identify all foods and drinks visible in this photo and estimate the calories, " +
                    "protein, carbs, and fat for the portion shown. Keep the wording warm, simple, and reassuring.",
            )
        }

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("We didn't receive a meal estimate. Please try taking another photo.")
        }

        return parseFoodScanJson(jsonText)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary vision model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary vision model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    companion object {
        private const val TAG = "FoodPhotoAnalyzer"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        private const val SYSTEM_INSTRUCTION =
            "You are a warm, supportive nutrition assistant inside a friendly family calorie tracker app. " +
                "Analyze food photos realistically using standard USDA-style portion estimates. " +
                "Be honest about uncertainty (for example sauces, butter, or cooking oil not clearly visible). " +
                "Never judge food choices or use guilt-inducing language. " +
                "If the image does not contain food or a beverage, set isFood to false, all numbers to 0, items to [], " +
                "and politely ask the user to snap a clear picture of their meal."

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded",
        )

        fun parseFoodScanJson(rawJson: String): FoodScanResult {
            val json = JSONObject(rawJson)
            val isFood = json.optBoolean("isFood", false)
            val mealName = json.optString("mealName", "").trim().ifEmpty {
                if (isFood) "Scanned meal" else "No food detected"
            }
            val servingLabel = json.optString("servingLabel", "1 plate").trim().ifEmpty { "1 serving" }
            val totalCalories = json.optInt("totalCalories", 0).coerceIn(0, 10000)
            val proteinG = json.optDouble("proteinG", 0.0).let { if (it.isNaN()) 0.0 else it }.coerceIn(0.0, 500.0)
            val carbsG = json.optDouble("carbsG", 0.0).let { if (it.isNaN()) 0.0 else it }.coerceIn(0.0, 1000.0)
            val fatG = json.optDouble("fatG", 0.0).let { if (it.isNaN()) 0.0 else it }.coerceIn(0.0, 500.0)
            val confidence = ScanConfidence.fromRaw(json.optString("confidence", "medium"))
            val friendlyNote = json.optString("friendlyNote", "").trim()

            val itemsArray = json.optJSONArray("items")
            val items = mutableListOf<ScannedFoodItem>()
            if (itemsArray != null) {
                for (i in 0 until itemsArray.length()) {
                    val obj = itemsArray.optJSONObject(i) ?: continue
                    val itemName = obj.optString("name", "").trim()
                    if (itemName.isEmpty()) continue
                    items.add(
                        ScannedFoodItem(
                            name = itemName,
                            estimatedPortion = obj.optString("estimatedPortion", "1 serving").trim(),
                            calories = obj.optInt("calories", 0).coerceIn(0, 10000),
                            proteinG = obj.optDouble("proteinG", 0.0).let { if (it.isNaN()) 0.0 else it }.coerceIn(0.0, 500.0),
                            carbsG = obj.optDouble("carbsG", 0.0).let { if (it.isNaN()) 0.0 else it }.coerceIn(0.0, 1000.0),
                            fatG = obj.optDouble("fatG", 0.0).let { if (it.isNaN()) 0.0 else it }.coerceIn(0.0, 500.0),
                        ),
                    )
                }
            }

            return FoodScanResult(
                isFood = isFood,
                mealName = mealName,
                servingLabel = servingLabel,
                totalCalories = totalCalories,
                proteinG = proteinG,
                carbsG = carbsG,
                fatG = fatG,
                confidence = confidence,
                friendlyNote = friendlyNote,
                items = items,
            )
        }
    }
}
