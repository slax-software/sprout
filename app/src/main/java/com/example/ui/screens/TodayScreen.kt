package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BakeryDining
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.DinnerDining
import androidx.compose.material.icons.outlined.LunchDining
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.NutritionCalculator
import com.example.data.model.ExerciseLogEntry
import com.example.data.model.FoodLogEntry
import com.example.data.model.MealType
import com.example.data.model.UnitSystem
import com.example.data.model.UserProfile
import com.example.ui.DailyNutritionSummary
import com.example.ui.components.CalorieRing
import com.example.ui.components.HydrationProgressBar
import com.example.ui.components.MacroProgressBar
import com.example.ui.theme.SproutThemeExtras

@Composable
fun TodayScreen(
    profile: UserProfile,
    summary: DailyNutritionSummary,
    isCloudSynced: Boolean,
    onShiftDate: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onAddFood: (MealType) -> Unit,
    onEditFood: (FoodLogEntry) -> Unit,
    onDeleteFood: (FoodLogEntry) -> Unit,
    onScanMeal: () -> Unit,
    onCopyYesterday: () -> Unit,
    onAddWater: (Int) -> Unit,
    onRemoveLastWater: () -> Unit,
    onAddExercise: () -> Unit,
    onEditExercise: (ExerciseLogEntry) -> Unit,
    onDeleteExercise: (ExerciseLogEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isToday = summary.dateKey == NutritionCalculator.todayKey()
    val hasAnyMeals = summary.mealsByType.values.any { it.isNotEmpty() }
    val macroColors = SproutThemeExtras.colors
    val unit = profile.unitEnum

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Greeting + Sync Status Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hi, ${profile.displayName.substringBefore(' ').ifBlank { "there" }}",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${profile.goalEnum.label} • ${NutritionCalculator.formatWeight(profile.currentWeightKg, unit)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = if (isCloudSynced) Icons.Outlined.CloudDone else Icons.Outlined.CloudSync,
                                    contentDescription = if (isCloudSynced) "Synced to cloud" else "Syncing",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = if (isCloudSynced) "Synced" else "Syncing",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                if (!isToday) {
                    TextButton(
                        onClick = onJumpToToday,
                        modifier = Modifier.testTag("jump_today_button"),
                    ) {
                        Text("Today")
                    }
                }
            }
        }

        // Date Stepper
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = { onShiftDate(-1) },
                        modifier = Modifier.testTag("prev_day_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous day",
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = NutritionCalculator.formatDisplayDate(summary.dateKey),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = NutritionCalculator.formatShortMonthDay(summary.dateKey),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = { onShiftDate(1) },
                        modifier = Modifier.testTag("next_day_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next day",
                        )
                    }
                }
            }
        }

        // Hero Net Calorie & Macro Card
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        CalorieRing(
                            consumed = summary.totalCalories,
                            burned = summary.totalBurnedCalories,
                            target = profile.calorieTarget.toInt(),
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            KcalStatPill(
                                label = "Target",
                                value = "${profile.calorieTarget} kcal",
                                valueColor = MaterialTheme.colorScheme.onSurface,
                            )
                            KcalStatPill(
                                label = "Food",
                                value = "${summary.totalCalories} kcal",
                                valueColor = MaterialTheme.colorScheme.onSurface,
                            )
                            KcalStatPill(
                                label = "Exercise",
                                value = "+${summary.totalBurnedCalories} kcal",
                                valueColor = macroColors.exercise,
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        MacroProgressBar(
                            label = "Protein",
                            currentG = summary.totalProteinG,
                            goalG = profile.proteinGoalG.toInt(),
                            accentColor = macroColors.protein,
                            trackColor = macroColors.proteinContainer,
                            modifier = Modifier.weight(1f),
                        )
                        MacroProgressBar(
                            label = "Carbs",
                            currentG = summary.totalCarbsG,
                            goalG = profile.carbsGoalG.toInt(),
                            accentColor = macroColors.carbs,
                            trackColor = macroColors.carbsContainer,
                            modifier = Modifier.weight(1f),
                        )
                        MacroProgressBar(
                            label = "Fat",
                            currentG = summary.totalFatG,
                            goalG = profile.fatGoalG.toInt(),
                            accentColor = macroColors.fat,
                            trackColor = macroColors.fatContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Mom-friendly AI Meal Photo Scanner Card
        item {
            ScanMealBanner(onScanClick = onScanMeal)
        }

        // Hydration Tracking Card
        item {
            HydrationCard(
                currentMl = summary.waterTotalMl,
                goalMl = profile.safeWaterGoalMl,
                unit = unit,
                hasEntries = summary.waterEntries.isNotEmpty(),
                onAddWater = onAddWater,
                onRemoveLast = onRemoveLastWater,
            )
        }

        // Empty-day welcoming illustration + Copy Yesterday button
        if (!hasAnyMeals) {
            item {
                EmptyDayBanner(
                    yesterdayMealCount = summary.yesterdayMeals.size,
                    onCopyYesterday = onCopyYesterday,
                )
            }
        }

        // Meal Sections
        MealType.entries.forEach { mealType ->
            item(key = "meal_section_${mealType.name}") {
                val items = summary.mealsByType[mealType].orEmpty()
                val sectionKcal = summary.caloriesByMeal[mealType] ?: 0
                MealSectionCard(
                    mealType = mealType,
                    entries = items,
                    totalCalories = sectionKcal,
                    onAddClick = { onAddFood(mealType) },
                    onEditEntry = onEditFood,
                    onDeleteEntry = onDeleteFood,
                )
            }
        }

        // Exercise Section Card
        item(key = "exercise_section") {
            ExerciseSectionCard(
                entries = summary.exercises,
                totalBurned = summary.totalBurnedCalories,
                totalMinutes = summary.totalActiveMinutes,
                onAddClick = onAddExercise,
                onEditEntry = onEditExercise,
                onDeleteEntry = onDeleteExercise,
            )
        }
    }
}

@Composable
private fun KcalStatPill(
    label: String,
    value: String,
    valueColor: Color,
) {
    Column {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
        )
    }
}

@Composable
private fun ScanMealBanner(
    onScanClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today_scan_meal_card")
            .clickable(onClick = onScanClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoCamera,
                    contentDescription = "Scan meal photo",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.scan_banner_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = stringResource(R.string.scan_banner_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun HydrationCard(
    currentMl: Int,
    goalMl: Int,
    unit: UnitSystem,
    hasEntries: Boolean,
    onAddWater: (Int) -> Unit,
    onRemoveLast: () -> Unit,
) {
    val waterColor = SproutThemeExtras.colors.water
    val waterContainer = SproutThemeExtras.colors.waterContainer
    val cupMl = if (unit == UnitSystem.IMPERIAL) 237 else 250 // 8 fl oz / 250 ml
    val bottleMl = if (unit == UnitSystem.IMPERIAL) 473 else 500 // 16 fl oz / 500 ml
    val cupLabel = if (unit == UnitSystem.IMPERIAL) "+8 oz" else "+250 ml"
    val bottleLabel = if (unit == UnitSystem.IMPERIAL) "+16 oz" else "+500 ml"
    val pct = if (goalMl > 0) ((currentMl * 100f) / goalMl).toInt().coerceAtMost(999) else 0

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(waterContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WaterDrop,
                            contentDescription = null,
                            tint = waterColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text("Water", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${NutritionCalculator.formatWater(currentMl, unit)} of ${NutritionCalculator.formatWater(goalMl, unit)} ($pct%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (hasEntries) {
                    IconButton(
                        onClick = onRemoveLast,
                        modifier = Modifier.testTag("water_undo_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Remove,
                            contentDescription = "Undo last water entry",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            HydrationProgressBar(currentMl = currentMl, goalMl = goalMl)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = { onAddWater(cupMl) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("water_add_cup_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(cupLabel)
                }
                FilledTonalButton(
                    onClick = { onAddWater(bottleMl) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("water_add_bottle_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(bottleLabel)
                }
            }
        }
    }
}

@Composable
private fun EmptyDayBanner(
    yesterdayMealCount: Int,
    onCopyYesterday: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_meals)
    } else null

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SproutThemeExtras.colors.softMintSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AsyncImage(
                    model = R.drawable.img_empty_meals,
                    contentDescription = "Minimal ceramic plate surrounded by olive sprigs",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(88.dp)
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(16.dp)),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.empty_meals_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.empty_meals_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (yesterdayMealCount > 0) {
                FilledTonalButton(
                    onClick = onCopyYesterday,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("copy_yesterday_button"),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Copy $yesterdayMealCount meal${if (yesterdayMealCount == 1) "" else "s"} from yesterday")
                }
            }
        }
    }
}

@Composable
private fun MealSectionCard(
    mealType: MealType,
    entries: List<FoodLogEntry>,
    totalCalories: Int,
    onAddClick: () -> Unit,
    onEditEntry: (FoodLogEntry) -> Unit,
    onDeleteEntry: (FoodLogEntry) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = mealIcon(mealType),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text(
                            text = mealType.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (entries.isEmpty()) "No items yet" else "$totalCalories kcal",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = onAddClick,
                    modifier = Modifier.testTag("add_${mealType.name.lowercase()}_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add to ${mealType.label}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (entries.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                entries.forEachIndexed { idx, entry ->
                    FoodLogRow(
                        entry = entry,
                        onEdit = { onEditEntry(entry) },
                        onDelete = { onDeleteEntry(entry) },
                    )
                    if (idx < entries.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodLogRow(
    entry: FoodLogEntry,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${formatServings(entry.servings)} × ${entry.servingLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "P ${NutritionCalculator.formatMacroGrams(entry.proteinG)}  •  C ${NutritionCalculator.formatMacroGrams(entry.carbsG)}  •  F ${NutritionCalculator.formatMacroGrams(entry.fatG)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${entry.calories}",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.End,
        )
        Text(
            text = " kcal",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete ${entry.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ExerciseSectionCard(
    entries: List<ExerciseLogEntry>,
    totalBurned: Int,
    totalMinutes: Int,
    onAddClick: () -> Unit,
    onEditEntry: (ExerciseLogEntry) -> Unit,
    onDeleteEntry: (ExerciseLogEntry) -> Unit,
) {
    val exerciseColor = SproutThemeExtras.colors.exercise
    val exerciseContainer = SproutThemeExtras.colors.exerciseContainer

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(exerciseContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.DirectionsRun,
                            contentDescription = null,
                            tint = exerciseColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Exercise",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (entries.isEmpty()) "No workouts logged"
                            else "$totalMinutes min • +$totalBurned kcal burned",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = onAddClick,
                    modifier = Modifier.testTag("add_exercise_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(exerciseContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Log workout",
                            tint = exerciseColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (entries.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                entries.forEachIndexed { idx, entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditEntry(entry) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${entry.categoryEnum.label} • ${entry.durationMinutes} min",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "+${entry.caloriesBurned}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = exerciseColor,
                        )
                        Text(
                            text = " kcal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        IconButton(onClick = { onDeleteEntry(entry) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete ${entry.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (idx < entries.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}

private fun mealIcon(type: MealType): ImageVector = when (type) {
    MealType.BREAKFAST -> Icons.Outlined.BakeryDining
    MealType.LUNCH -> Icons.Outlined.LunchDining
    MealType.DINNER -> Icons.Outlined.DinnerDining
    MealType.SNACK -> Icons.Outlined.Cookie
}

private fun formatServings(servings: Double): String {
    return if (servings == kotlin.math.floor(servings)) servings.toInt().toString()
    else String.format(java.util.Locale.US, "%.1f", servings)
}
