package com.example.data

import com.example.data.model.ActivityLevel
import com.example.data.model.BiologicalSex
import com.example.data.model.GoalType
import com.example.data.model.UnitSystem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt

data class NutritionTargets(
    val bmr: Int,
    val tdee: Int,
    val calorieTarget: Int,
    val proteinGoalG: Int,
    val carbsGoalG: Int,
    val fatGoalG: Int,
    val proteinPct: Int,
    val carbsPct: Int,
    val fatPct: Int,
)

data class BmiResult(
    val value: Double,
    val label: String,
)

object NutritionCalculator {
    const val KG_TO_LB = 2.2046226218
    const val CM_TO_INCH = 0.3937007874
    const val ML_TO_FL_OZ = 0.0338140227

    fun calculateTargets(
        age: Int,
        sex: BiologicalSex,
        heightCm: Double,
        weightKg: Double,
        activityLevel: ActivityLevel,
        goalType: GoalType,
        proteinPct: Int,
        carbsPct: Int,
        fatPct: Int,
        customCalories: Int? = null,
    ): NutritionTargets {
        val bmrRaw = (10.0 * weightKg) + (6.25 * heightCm) - (5.0 * age) + sex.mifflinOffset
        val bmr = bmrRaw.roundToInt().coerceAtLeast(900)
        val tdee = (bmrRaw * activityLevel.multiplier).roundToInt().coerceAtLeast(1000)

        val safeFloor = when (sex) {
            BiologicalSex.MALE -> 1500
            BiologicalSex.FEMALE -> 1200
            BiologicalSex.OTHER -> 1350
        }

        val targetCalories = (customCalories ?: (tdee + goalType.dailyCalorieDelta))
            .coerceIn(if (customCalories != null) 800 else safeFloor, 10000)

        val pPct = proteinPct.coerceIn(5, 80)
        val cPct = carbsPct.coerceIn(5, 80)
        val fPct = (100 - pPct - cPct).coerceIn(5, 80)

        val proteinG = ((targetCalories * (pPct / 100.0)) / 4.0).roundToInt().coerceIn(10, 600)
        val carbsG = ((targetCalories * (cPct / 100.0)) / 4.0).roundToInt().coerceIn(10, 1200)
        val fatG = ((targetCalories * (fPct / 100.0)) / 9.0).roundToInt().coerceIn(10, 400)

        return NutritionTargets(
            bmr = bmr,
            tdee = tdee,
            calorieTarget = targetCalories,
            proteinGoalG = proteinG,
            carbsGoalG = carbsG,
            fatGoalG = fatG,
            proteinPct = pPct,
            carbsPct = cPct,
            fatPct = fPct,
        )
    }

    fun remainingCalories(target: Int, foodConsumed: Int, exerciseBurned: Int): Int =
        target - foodConsumed + exerciseBurned

    fun netCalories(foodConsumed: Int, exerciseBurned: Int): Int =
        (foodConsumed - exerciseBurned).coerceAtLeast(0)

    fun estimateExerciseCalories(
        metValue: Double,
        weightKg: Double,
        durationMinutes: Int,
    ): Int {
        if (metValue <= 0.0 || weightKg <= 0.0 || durationMinutes <= 0) return 0
        val hours = durationMinutes / 60.0
        return (metValue * weightKg * hours).roundToInt().coerceIn(1, 5000)
    }

    fun calculateBmi(weightKg: Double, heightCm: Double): BmiResult {
        if (heightCm <= 0.0 || weightKg <= 0.0) return BmiResult(0.0, "—")
        val heightM = heightCm / 100.0
        val bmi = weightKg / heightM.pow(2.0)
        val label = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Healthy range"
            bmi < 30.0 -> "Overweight"
            else -> "Obese range"
        }
        return BmiResult(bmi, label)
    }

    // --- Hydration Conversions (Canonical ml <-> display fl oz) ---
    fun mlToFlOz(ml: Int): Double = ml * ML_TO_FL_OZ
    fun flOzToMl(flOz: Double): Int = (flOz / ML_TO_FL_OZ).roundToInt()

    fun formatWater(amountMl: Int, unit: UnitSystem): String {
        return if (unit == UnitSystem.IMPERIAL) {
            val oz = mlToFlOz(amountMl).roundToInt()
            "$oz fl oz"
        } else {
            if (amountMl >= 1000 && amountMl % 100 == 0) {
                String.format(Locale.US, "%.1f L", amountMl / 1000.0)
            } else {
                "$amountMl ml"
            }
        }
    }

    fun formatWaterNumber(amountMl: Int, unit: UnitSystem): String {
        return if (unit == UnitSystem.IMPERIAL) {
            mlToFlOz(amountMl).roundToInt().toString()
        } else {
            amountMl.toString()
        }
    }

    // --- Weight & Height Unit Conversions ---
    fun kgToLb(kg: Double): Double = kg * KG_TO_LB
    fun lbToKg(lb: Double): Double = lb / KG_TO_LB
    fun cmToTotalInches(cm: Double): Double = cm * CM_TO_INCH
    fun feetInchesToCm(feet: Int, inches: Double): Double = ((feet * 12.0) + inches) / CM_TO_INCH

    fun cmToFeetInches(cm: Double): Pair<Int, Int> {
        val totalInches = cmToTotalInches(cm).roundToInt().coerceAtLeast(36)
        return (totalInches / 12) to (totalInches % 12)
    }

    fun formatWeight(weightKg: Double, unit: UnitSystem, decimals: Int = 1): String {
        val value = if (unit == UnitSystem.IMPERIAL) kgToLb(weightKg) else weightKg
        return String.format(Locale.US, "%.${decimals}f %s", value, unit.weightUnit)
    }

    fun formatWeightNumber(weightKg: Double, unit: UnitSystem): String {
        val value = if (unit == UnitSystem.IMPERIAL) kgToLb(weightKg) else weightKg
        return String.format(Locale.US, "%.1f", value)
    }

    fun formatWeightDelta(deltaKg: Double, unit: UnitSystem): String {
        val value = if (unit == UnitSystem.IMPERIAL) kgToLb(deltaKg) else deltaKg
        val sign = if (value > 0.05) "+" else ""
        return String.format(Locale.US, "%s%.1f %s", sign, value, unit.weightUnit)
    }

    fun formatHeight(heightCm: Double, unit: UnitSystem): String {
        return if (unit == UnitSystem.IMPERIAL) {
            val (ft, inches) = cmToFeetInches(heightCm)
            "${ft}' ${inches}\""
        } else {
            "${heightCm.roundToInt()} cm"
        }
    }

    fun formatMacroGrams(grams: Double): String {
        val rounded = (grams * 10.0).roundToInt() / 10.0
        return if (rounded == floor(rounded)) "${rounded.toInt()}g"
        else String.format(Locale.US, "%.1fg", rounded)
    }

    // --- Date Key Utilities (API 24+ safe) ---
    private fun dateKeyFormatter(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayKey(): String = dateKeyFormatter().format(Date())

    fun shiftDateKey(dateKey: String, deltaDays: Int): String {
        val cal = parseCalendar(dateKey)
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return dateKeyFormatter().format(cal.time)
    }

    fun recentDateKeys(anchorDateKey: String, count: Int = 7): List<String> {
        return (count - 1 downTo 0).map { offset -> shiftDateKey(anchorDateKey, -offset) }
    }

    fun formatDisplayDate(dateKey: String): String {
        val today = todayKey()
        return when (dateKey) {
            today -> "Today"
            shiftDateKey(today, -1) -> "Yesterday"
            shiftDateKey(today, 1) -> "Tomorrow"
            else -> {
                val cal = parseCalendar(dateKey)
                SimpleDateFormat("EEE, MMM d", Locale.US).format(cal.time)
            }
        }
    }

    fun formatShortDay(dateKey: String): String {
        val cal = parseCalendar(dateKey)
        return SimpleDateFormat("EEE", Locale.US).format(cal.time).take(1)
    }

    fun formatShortMonthDay(dateKey: String): String {
        val cal = parseCalendar(dateKey)
        return SimpleDateFormat("MMM d", Locale.US).format(cal.time)
    }

    private fun parseCalendar(dateKey: String): Calendar {
        val cal = Calendar.getInstance()
        try {
            val parsed = dateKeyFormatter().parse(dateKey)
            if (parsed != null) cal.time = parsed
        } catch (_: Exception) {
            // Fallback to today if dateKey is malformed
        }
        return cal
    }
}
