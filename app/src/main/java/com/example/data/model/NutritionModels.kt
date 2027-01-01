package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class BiologicalSex(val label: String, val mifflinOffset: Double) {
    MALE("Male", 5.0),
    FEMALE("Female", -161.0),
    OTHER("Other / Prefer not to say", -78.0);

    companion object {
        fun fromRaw(raw: String?): BiologicalSex =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class ActivityLevel(val label: String, val shortLabel: String, val description: String, val multiplier: Double) {
    SEDENTARY("Sedentary", "Sedentary", "Little or no exercise, desk job", 1.2),
    LIGHT("Lightly active", "Light", "Light exercise 1–3 days a week", 1.375),
    MODERATE("Moderately active", "Moderate", "Moderate exercise 3–5 days a week", 1.55),
    VERY_ACTIVE("Very active", "Active", "Hard exercise 6–7 days a week", 1.725),
    EXTRA_ACTIVE("Extra active", "Athlete", "Physical job or twice-daily training", 1.9);

    companion object {
        fun fromRaw(raw: String?): ActivityLevel =
            entries.firstOrNull { it.name == raw } ?: MODERATE
    }
}

enum class GoalType(val label: String, val description: String, val dailyCalorieDelta: Int) {
    LOSE("Lose weight", "Steady ~0.45 kg / 1 lb per week", -500),
    MAINTAIN("Maintain weight", "Stay balanced at current weight", 0),
    GAIN("Gain weight", "Gentle surplus for muscle & energy", 300);

    companion object {
        fun fromRaw(raw: String?): GoalType =
            entries.firstOrNull { it.name == raw } ?: MAINTAIN
    }
}

enum class UnitSystem(val label: String, val weightUnit: String, val heightUnit: String, val waterUnit: String) {
    METRIC("Metric (kg, cm, ml)", "kg", "cm", "ml"),
    IMPERIAL("Imperial (lb, ft, oz)", "lb", "ft / in", "fl oz");

    companion object {
        fun fromRaw(raw: String?): UnitSystem =
            entries.firstOrNull { it.name == raw } ?: METRIC
    }
}

enum class MealType(val label: String, val sortOrder: Int) {
    BREAKFAST("Breakfast", 0),
    LUNCH("Lunch", 1),
    DINNER("Dinner", 2),
    SNACK("Snacks", 3);

    companion object {
        fun fromRaw(raw: String?): MealType =
            entries.firstOrNull { it.name == raw } ?: SNACK
    }
}

enum class ExerciseCategory(val label: String) {
    CARDIO("Cardio"),
    STRENGTH("Strength"),
    FLEXIBILITY("Flexibility"),
    SPORTS("Sports"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): ExerciseCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class MacroPreset(
    val label: String,
    val proteinPct: Int,
    val carbsPct: Int,
    val fatPct: Int,
) {
    BALANCED("Balanced", 30, 40, 30),
    HIGH_PROTEIN("High Protein", 35, 35, 30),
    LOWER_CARB("Lower Carb", 35, 25, 40),
    PLANT_FORWARD("Higher Carb", 25, 50, 25);

    companion object {
        fun match(proteinPct: Int, carbsPct: Int, fatPct: Int): MacroPreset? =
            entries.firstOrNull {
                it.proteinPct == proteinPct && it.carbsPct == carbsPct && it.fatPct == fatPct
            }
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val age: Long = 28L,
    val sex: String = BiologicalSex.OTHER.name,
    val heightCm: Double = 170.0,
    val currentWeightKg: Double = 70.0,
    val targetWeightKg: Double = 68.0,
    val activityLevel: String = ActivityLevel.MODERATE.name,
    val goalType: String = GoalType.MAINTAIN.name,
    val preferredUnit: String = UnitSystem.METRIC.name,
    val useCustomTargets: Boolean = false,
    val calorieTarget: Long = 2000L,
    val proteinPct: Long = 30L,
    val carbsPct: Long = 40L,
    val fatPct: Long = 30L,
    val proteinGoalG: Long = 150L,
    val carbsGoalG: Long = 200L,
    val fatGoalG: Long = 67L,
    val dailyWaterGoalMl: Long = 2500L,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val sexEnum: BiologicalSex get() = BiologicalSex.fromRaw(sex)
    val activityEnum: ActivityLevel get() = ActivityLevel.fromRaw(activityLevel)
    val goalEnum: GoalType get() = GoalType.fromRaw(goalType)
    val unitEnum: UnitSystem get() = UnitSystem.fromRaw(preferredUnit)
    val safeWaterGoalMl: Int get() = dailyWaterGoalMl.toInt().coerceIn(500, 10000)
}

@Keep
@IgnoreExtraProperties
data class FoodLogEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val mealType: String = MealType.BREAKFAST.name,
    val name: String = "",
    val servingLabel: String = "1 serving",
    val servings: Double = 1.0,
    val calories: Long = 0L,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val mealEnum: MealType get() = MealType.fromRaw(mealType)
}

@Keep
@IgnoreExtraProperties
data class WeightLogEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val weightKg: Double = 70.0,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WaterLogEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val amountMl: Long = 250L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ExerciseLogEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val name: String = "",
    val category: String = ExerciseCategory.CARDIO.name,
    val durationMinutes: Long = 30L,
    val caloriesBurned: Long = 150L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: ExerciseCategory get() = ExerciseCategory.fromRaw(category)
}

data class CatalogFood(
    val id: String,
    val name: String,
    val category: String,
    val suggestedMeal: MealType,
    val servingLabel: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
)

data class ExercisePreset(
    val id: String,
    val name: String,
    val category: ExerciseCategory,
    val metValue: Double,
    val defaultDurationMinutes: Int,
)
