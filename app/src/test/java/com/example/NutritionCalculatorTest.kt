package com.example

import com.example.data.NutritionCalculator
import com.example.data.model.ActivityLevel
import com.example.data.model.BiologicalSex
import com.example.data.model.GoalType
import com.example.data.model.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionCalculatorTest {

    @Test
    fun `calculateTargets computes BMR, TDEE, and macros for male maintenance`() {
        val result = NutritionCalculator.calculateTargets(
            age = 30,
            sex = BiologicalSex.MALE,
            heightCm = 180.0,
            weightKg = 80.0,
            activityLevel = ActivityLevel.MODERATE,
            goalType = GoalType.MAINTAIN,
            proteinPct = 30,
            carbsPct = 40,
            fatPct = 30,
        )
        // BMR = 10*80 + 6.25*180 - 5*30 + 5 = 800 + 1125 - 150 + 5 = 1780
        assertEquals(1780, result.bmr)
        assertEquals(2759, result.tdee)
        assertEquals(2759, result.calorieTarget)
        assertEquals(30, result.proteinPct)
        assertEquals(40, result.carbsPct)
        assertEquals(30, result.fatPct)
        assertTrue(result.proteinGoalG in 200..215)
        assertTrue(result.carbsGoalG in 270..285)
        assertTrue(result.fatGoalG in 88..96)
    }

    @Test
    fun `calculateTargets respects safe calorie floor for female weight loss`() {
        val result = NutritionCalculator.calculateTargets(
            age = 60,
            sex = BiologicalSex.FEMALE,
            heightCm = 150.0,
            weightKg = 45.0,
            activityLevel = ActivityLevel.SEDENTARY,
            goalType = GoalType.LOSE,
            proteinPct = 30,
            carbsPct = 40,
            fatPct = 30,
        )
        assertEquals(1200, result.calorieTarget)
    }

    @Test
    fun `calculateTargets honors custom calorie override`() {
        val result = NutritionCalculator.calculateTargets(
            age = 28,
            sex = BiologicalSex.OTHER,
            heightCm = 170.0,
            weightKg = 70.0,
            activityLevel = ActivityLevel.LIGHT,
            goalType = GoalType.GAIN,
            proteinPct = 25,
            carbsPct = 50,
            fatPct = 25,
            customCalories = 2100,
        )
        assertEquals(2100, result.calorieTarget)
        assertEquals(131, result.proteinGoalG)
        assertEquals(263, result.carbsGoalG)
        assertEquals(58, result.fatGoalG)
    }

    @Test
    fun `remainingCalories and netCalories account for exercise burn`() {
        assertEquals(900, NutritionCalculator.remainingCalories(target = 2000, foodConsumed = 1400, exerciseBurned = 300))
        assertEquals(1100, NutritionCalculator.netCalories(foodConsumed = 1400, exerciseBurned = 300))
        assertEquals(0, NutritionCalculator.netCalories(foodConsumed = 100, exerciseBurned = 350))
    }

    @Test
    fun `estimateExerciseCalories uses MET times kg times hours`() {
        // 8.0 MET * 75 kg * 0.5 hr = 300 kcal
        assertEquals(300, NutritionCalculator.estimateExerciseCalories(metValue = 8.0, weightKg = 75.0, durationMinutes = 30))
        assertEquals(0, NutritionCalculator.estimateExerciseCalories(metValue = 0.0, weightKg = 75.0, durationMinutes = 30))
        assertEquals(0, NutritionCalculator.estimateExerciseCalories(metValue = 5.0, weightKg = 75.0, durationMinutes = 0))
    }

    @Test
    fun `calculateBmi returns correct ranges`() {
        val healthy = NutritionCalculator.calculateBmi(weightKg = 70.0, heightCm = 175.0)
        assertEquals("Healthy range", healthy.label)
        assertEquals(22.86, healthy.value, 0.05)

        assertEquals("Underweight", NutritionCalculator.calculateBmi(50.0, 175.0).label)
        assertEquals("Overweight", NutritionCalculator.calculateBmi(85.0, 175.0).label)
        assertEquals("Obese range", NutritionCalculator.calculateBmi(105.0, 175.0).label)
    }

    @Test
    fun `hydration conversions and formatting support metric and imperial`() {
        assertEquals("2.5 L", NutritionCalculator.formatWater(2500, UnitSystem.METRIC))
        assertEquals("250 ml", NutritionCalculator.formatWater(250, UnitSystem.METRIC))
        assertEquals("2500", NutritionCalculator.formatWaterNumber(2500, UnitSystem.METRIC))

        assertEquals("85 fl oz", NutritionCalculator.formatWater(2500, UnitSystem.IMPERIAL))
        assertEquals("85", NutritionCalculator.formatWaterNumber(2500, UnitSystem.IMPERIAL))

        val roundTripMl = NutritionCalculator.flOzToMl(NutritionCalculator.mlToFlOz(2000))
        assertEquals(2000, roundTripMl)
    }

    @Test
    fun `weight and height conversions round trip accurately`() {
        val lb = NutritionCalculator.kgToLb(70.0)
        assertEquals(70.0, NutritionCalculator.lbToKg(lb), 0.01)

        val (ft, inches) = NutritionCalculator.cmToFeetInches(180.0)
        assertEquals(5, ft)
        assertEquals(11, inches)
        assertEquals(180.34, NutritionCalculator.feetInchesToCm(5, 11.0), 0.1)
    }

    @Test
    fun `date key shifting and recent window are ordered chronologically`() {
        assertEquals("2027-01-01", NutritionCalculator.shiftDateKey("2026-12-31", 1))
        assertEquals("2026-12-31", NutritionCalculator.shiftDateKey("2027-01-01", -1))

        val window = NutritionCalculator.recentDateKeys("2027-01-05", 7)
        assertEquals(7, window.size)
        assertEquals("2026-12-30", window.first())
        assertEquals("2027-01-05", window.last())
    }
}
