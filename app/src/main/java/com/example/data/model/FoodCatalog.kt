package com.example.data.model

object FoodCatalog {
    val categories: List<String> = listOf("All", "Breakfast", "Proteins", "Grains", "Produce", "Snacks")

    val items: List<CatalogFood> = listOf(
        // Breakfast
        CatalogFood("oats_bowl", "Rolled Oats (cooked)", "Breakfast", MealType.BREAKFAST, "1 bowl (230g)", 160, 5.8, 28.0, 3.0),
        CatalogFood("greek_yogurt", "Greek Yogurt, Plain 2%", "Breakfast", MealType.BREAKFAST, "1 cup (170g)", 130, 17.0, 6.0, 3.5),
        CatalogFood("eggs_two", "Scrambled Eggs", "Breakfast", MealType.BREAKFAST, "2 large eggs", 180, 12.6, 1.5, 13.5),
        CatalogFood("avocado_toast", "Avocado Toast", "Breakfast", MealType.BREAKFAST, "1 sourdough slice", 240, 6.5, 24.0, 13.5),
        CatalogFood("overnight_oats", "Berry Chia Overnight Oats", "Breakfast", MealType.BREAKFAST, "1 jar (260g)", 320, 12.0, 44.0, 10.5),
        CatalogFood("smoothie_green", "Green Protein Smoothie", "Breakfast", MealType.BREAKFAST, "1 glass (350ml)", 260, 22.0, 29.0, 6.0),
        CatalogFood("whole_wheat_bagel", "Whole Wheat Bagel", "Breakfast", MealType.BREAKFAST, "1 medium bagel", 250, 10.0, 48.0, 2.0),

        // Proteins
        CatalogFood("chicken_breast", "Grilled Chicken Breast", "Proteins", MealType.LUNCH, "150g cooked", 248, 46.5, 0.0, 5.4),
        CatalogFood("salmon_fillet", "Baked Salmon Fillet", "Proteins", MealType.DINNER, "150g cooked", 312, 33.0, 0.0, 19.5),
        CatalogFood("tofu_firm", "Pan-Seared Firm Tofu", "Proteins", MealType.DINNER, "150g serving", 180, 18.0, 4.5, 10.0),
        CatalogFood("turkey_wrap", "Turkey & Greens Wrap", "Proteins", MealType.LUNCH, "1 whole wrap", 340, 26.0, 34.0, 11.0),
        CatalogFood("tuna_salad", "Light Tuna Salad Bowl", "Proteins", MealType.LUNCH, "1 bowl (220g)", 275, 31.0, 8.0, 12.5),
        CatalogFood("lentil_dal", "Spiced Red Lentil Bowl", "Proteins", MealType.DINNER, "1 cup (240g)", 260, 16.5, 38.0, 4.5),
        CatalogFood("lean_beef", "Lean Steak Strips", "Proteins", MealType.DINNER, "140g cooked", 265, 38.0, 0.0, 11.5),
        CatalogFood("edamame", "Steamed Edamame Pods", "Proteins", MealType.SNACK, "1 cup (155g)", 188, 18.5, 13.8, 8.0),

        // Grains & Meals
        CatalogFood("quinoa", "Cooked Quinoa", "Grains", MealType.LUNCH, "1 cup (185g)", 222, 8.1, 39.4, 3.6),
        CatalogFood("brown_rice", "Steamed Brown Rice", "Grains", MealType.DINNER, "1 cup (195g)", 216, 5.0, 44.8, 1.8),
        CatalogFood("jasmine_rice", "Steamed Jasmine Rice", "Grains", MealType.DINNER, "1 cup (160g)", 205, 4.2, 44.5, 0.4),
        CatalogFood("sweet_potato", "Roasted Sweet Potato", "Grains", MealType.DINNER, "1 medium (150g)", 135, 3.0, 31.0, 0.2),
        CatalogFood("pasta_pesto", "Whole-Grain Pesto Pasta", "Grains", MealType.DINNER, "1 plate (220g)", 390, 13.0, 52.0, 14.5),
        CatalogFood("buddha_bowl", "Harvest Grain & Veggie Bowl", "Grains", MealType.LUNCH, "1 large bowl", 460, 18.0, 58.0, 17.5),
        CatalogFood("sourdough", "Sourdough Bread", "Grains", MealType.LUNCH, "1 thick slice (55g)", 150, 5.5, 29.0, 0.8),

        // Produce
        CatalogFood("banana", "Banana", "Produce", MealType.SNACK, "1 medium (118g)", 105, 1.3, 27.0, 0.4),
        CatalogFood("apple", "Crisp Apple", "Produce", MealType.SNACK, "1 medium (182g)", 95, 0.5, 25.1, 0.3),
        CatalogFood("berries", "Mixed Fresh Berries", "Produce", MealType.SNACK, "1 cup (145g)", 72, 1.1, 17.0, 0.5),
        CatalogFood("avocado_half", "Fresh Avocado", "Produce", MealType.LUNCH, "1/2 avocado (75g)", 120, 1.5, 6.4, 11.0),
        CatalogFood("garden_salad", "Mediterranean Side Salad", "Produce", MealType.LUNCH, "1 bowl (180g)", 165, 5.0, 12.0, 11.0),

        // Snacks
        CatalogFood("almonds", "Raw Almonds", "Snacks", MealType.SNACK, "1 handful (28g)", 164, 6.0, 6.1, 14.2),
        CatalogFood("peanut_butter", "Natural Peanut Butter", "Snacks", MealType.SNACK, "1 tbsp (16g)", 95, 4.0, 3.1, 8.0),
        CatalogFood("hummus_carrots", "Hummus & Carrot Sticks", "Snacks", MealType.SNACK, "1 snack pack", 155, 5.0, 18.0, 7.2),
        CatalogFood("cottage_cheese", "Cottage Cheese 2%", "Snacks", MealType.SNACK, "1/2 cup (113g)", 92, 12.5, 4.0, 2.5),
        CatalogFood("protein_bar", "Oat & Almond Protein Bar", "Snacks", MealType.SNACK, "1 bar (60g)", 220, 20.0, 22.0, 7.0),
        CatalogFood("dark_choc", "Dark Chocolate 75%", "Snacks", MealType.SNACK, "2 squares (20g)", 115, 1.8, 8.5, 8.4),
    )
}
