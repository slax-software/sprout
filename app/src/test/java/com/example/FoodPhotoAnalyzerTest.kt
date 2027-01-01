package com.example

import com.example.data.firebase.FoodPhotoAnalyzer
import com.example.data.firebase.ScanConfidence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FoodPhotoAnalyzerTest {

    @Test
    fun `parseFoodScanJson parses complete meal breakdown accurately`() {
        val raw = """
            {
              "isFood": true,
              "mealName": "Grilled salmon with rice and broccoli",
              "servingLabel": "1 dinner plate",
              "totalCalories": 560,
              "proteinG": 42.5,
              "carbsG": 46.0,
              "fatG": 21.5,
              "confidence": "high",
              "friendlyNote": "Looks balanced and hearty! Olive oil on the broccoli could add a little extra.",
              "items": [
                {
                  "name": "Grilled salmon fillet",
                  "estimatedPortion": "5 oz",
                  "calories": 290,
                  "proteinG": 34.0,
                  "carbsG": 0.0,
                  "fatG": 17.0
                },
                {
                  "name": "Steamed white rice",
                  "estimatedPortion": "1 cup",
                  "calories": 205,
                  "proteinG": 4.5,
                  "carbsG": 44.0,
                  "fatG": 0.5
                },
                {
                  "name": "Roasted broccoli",
                  "estimatedPortion": "1 cup",
                  "calories": 65,
                  "proteinG": 4.0,
                  "carbsG": 2.0,
                  "fatG": 4.0
                }
              ]
            }
        """.trimIndent()

        val result = FoodPhotoAnalyzer.parseFoodScanJson(raw)
        assertTrue(result.isFood)
        assertEquals("Grilled salmon with rice and broccoli", result.mealName)
        assertEquals("1 dinner plate", result.servingLabel)
        assertEquals(560, result.totalCalories)
        assertEquals(42.5, result.proteinG, 0.01)
        assertEquals(46.0, result.carbsG, 0.01)
        assertEquals(21.5, result.fatG, 0.01)
        assertEquals(ScanConfidence.HIGH, result.confidence)
        assertEquals(3, result.items.size)
        assertEquals("Grilled salmon fillet", result.items[0].name)
    }

    @Test
    fun `parseFoodScanJson handles non-food photo gracefully`() {
        val raw = """
            {
              "isFood": false,
              "mealName": "No food detected",
              "servingLabel": "None",
              "totalCalories": 0,
              "proteinG": 0,
              "carbsG": 0,
              "fatG": 0,
              "confidence": "low",
              "friendlyNote": "It looks like there isn't any food in this picture. Please snap a photo of your plate!",
              "items": []
            }
        """.trimIndent()

        val result = FoodPhotoAnalyzer.parseFoodScanJson(raw)
        assertFalse(result.isFood)
        assertEquals(0, result.totalCalories)
        assertTrue(result.items.isEmpty())
        assertEquals(ScanConfidence.LOW, result.confidence)
    }

    @Test
    fun `scaled adjusts total and item calories and macros accurately`() {
        val raw = """
            {
              "isFood": true,
              "mealName": "Oatmeal with berries",
              "servingLabel": "1 bowl",
              "totalCalories": 320,
              "proteinG": 10.0,
              "carbsG": 56.0,
              "fatG": 6.0,
              "confidence": "medium",
              "friendlyNote": "A cozy breakfast bowl.",
              "items": [
                {
                  "name": "Cooked oats",
                  "estimatedPortion": "1 cup",
                  "calories": 260,
                  "proteinG": 9.0,
                  "carbsG": 42.0,
                  "fatG": 5.5
                },
                {
                  "name": "Fresh blueberries",
                  "estimatedPortion": "1/2 cup",
                  "calories": 60,
                  "proteinG": 1.0,
                  "carbsG": 14.0,
                  "fatG": 0.5
                }
              ]
            }
        """.trimIndent()

        val half = FoodPhotoAnalyzer.parseFoodScanJson(raw).scaled(0.5)
        assertEquals(160, half.totalCalories)
        assertEquals(5.0, half.proteinG, 0.01)
        assertEquals(28.0, half.carbsG, 0.01)
        assertEquals(3.0, half.fatG, 0.01)
        assertEquals(130, half.items[0].calories)
        assertEquals(30, half.items[1].calories)

        val larger = FoodPhotoAnalyzer.parseFoodScanJson(raw).scaled(1.5)
        assertEquals(480, larger.totalCalories)
        assertEquals(15.0, larger.proteinG, 0.01)
        assertEquals(390, larger.items[0].calories)
    }
}
