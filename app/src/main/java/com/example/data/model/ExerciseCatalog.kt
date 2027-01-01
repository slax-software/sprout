package com.example.data.model

object ExerciseCatalog {
    val items: List<ExercisePreset> = listOf(
        ExercisePreset("walk_brisk", "Brisk Walking", ExerciseCategory.CARDIO, 3.8, 30),
        ExercisePreset("jogging", "Jogging", ExerciseCategory.CARDIO, 7.5, 30),
        ExercisePreset("running", "Running (moderate pace)", ExerciseCategory.CARDIO, 9.8, 30),
        ExercisePreset("cycling", "Cycling", ExerciseCategory.CARDIO, 6.8, 40),
        ExercisePreset("swimming", "Lap Swimming", ExerciseCategory.CARDIO, 7.0, 30),
        ExercisePreset("hiit", "HIIT Circuit", ExerciseCategory.CARDIO, 8.5, 25),
        ExercisePreset("strength", "Strength Training", ExerciseCategory.STRENGTH, 5.0, 45),
        ExercisePreset("bodyweight", "Bodyweight Workout", ExerciseCategory.STRENGTH, 4.5, 30),
        ExercisePreset("yoga", "Yoga Flow", ExerciseCategory.FLEXIBILITY, 3.0, 40),
        ExercisePreset("pilates", "Pilates", ExerciseCategory.FLEXIBILITY, 3.5, 35),
        ExercisePreset("stretching", "Mobility & Stretching", ExerciseCategory.FLEXIBILITY, 2.3, 20),
        ExercisePreset("hiking", "Hiking", ExerciseCategory.SPORTS, 6.0, 60),
        ExercisePreset("basketball", "Basketball", ExerciseCategory.SPORTS, 6.5, 45),
        ExercisePreset("tennis", "Tennis", ExerciseCategory.SPORTS, 7.3, 45),
        ExercisePreset("dancing", "Dance Workout", ExerciseCategory.SPORTS, 5.5, 35),
        ExercisePreset("rowing", "Rowing Machine", ExerciseCategory.CARDIO, 7.2, 25),
    )
}
